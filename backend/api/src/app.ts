import crypto from "node:crypto";
import cors from "@fastify/cors";
import multipart from "@fastify/multipart";
import Fastify, { FastifyInstance, FastifyReply, FastifyRequest } from "fastify";
import { z } from "zod";
import { AppConfig } from "./config";
import { hashPassword, isValidAdminKey, signAccessToken, verifyAccessToken, verifyPassword } from "./auth";
import { LocalArtworkStorage } from "./files";
import {
  ADMIN_COOKIE_NAME,
  SlidingWindowLimiter,
  buildAdminCookie,
  parseCookie,
  signAdminSessionToken,
  verifyAdminSessionToken
} from "./security";
import { ArtworkRecord, BackendStore, ShowcaseItem, Visibility } from "./store";

declare module "fastify" {
  interface FastifyRequest {
    authParent?: { sub: string; email: string };
  }
}

const registerSchema = z.object({
  email: z.string().email(),
  password: z.string().min(6).max(128),
  displayName: z.string().trim().min(1).max(60),
  parentConsent: z.literal(true, {
    errorMap: () => ({ message: "Parental consent is required" })
  })
});

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1)
});

const adminLoginSchema = z.object({
  adminKey: z.string().min(1)
});

const childSchema = z.object({
  nickname: z.string().trim().min(1).max(30),
  avatarEmoji: z.string().trim().min(1).max(8).default("🎨"),
  avatarBgHex: z.string().regex(/^#[0-9A-Fa-f]{6}$/).default("#FFE8CC"),
  ageMode: z.enum(["TODDLER_2_4", "EXPLORER_5_8"]).default("TODDLER_2_4"),
  preferredLang: z.enum(["VI", "EN", "BILINGUAL"]).default("BILINGUAL")
});

const reactionSchema = z.object({
  reactionType: z.enum(["LIKE", "AWESOME", "CREATIVE", "LOVE"])
});

const decisionSchema = z.object({
  decision: z.enum(["APPROVED", "REJECTED"])
});

const publicDeleteSchema = z.object({
  email: z.string().email(),
  password: z.string().optional()
});

export function buildApp(deps: {
  config: AppConfig;
  store: BackendStore;
  storage: LocalArtworkStorage;
}): FastifyInstance {
  const { config, store, storage } = deps;
  const app = Fastify({ logger: false, trustProxy: true });

  const adminLoginLimiter = new SlidingWindowLimiter(8, 15 * 60 * 1000);
  const authLimiter = new SlidingWindowLimiter(20, 15 * 60 * 1000);

  app.register(cors, {
    origin: config.corsOrigin === "*" ? true : config.corsOrigin.split(",").map((s) => s.trim()),
    credentials: true
  });

  app.register(multipart, {
    limits: {
      fileSize: 5 * 1024 * 1024,
      files: 3,
      fields: 10
    }
  });

  // Defensive security headers on all API responses
  app.addHook("onSend", async (request, reply, payload) => {
    reply.header("X-Content-Type-Options", "nosniff");
    reply.header("X-Frame-Options", "DENY");
    if (request.url.startsWith("/api/v1/admin") || request.url.startsWith("/api/v1/auth")) {
      reply.header("Cache-Control", "no-store");
    }
    return payload;
  });

  // Sanitize unexpected internal errors so stack traces never leak
  app.setErrorHandler((error, _request, reply) => {
    const status = typeof (error as { statusCode?: number }).statusCode === "number"
      ? (error as { statusCode: number }).statusCode
      : 500;
    if (status >= 500) {
      return reply.code(500).send({ error: "Internal server error" });
    }
    const msg = error instanceof Error ? error.message : "Bad request";
    return reply.code(status).send({ error: msg });
  });

  const mediaUrl = (relPath: string | null) =>
    relPath ? `${config.publicMediaBaseUrl}/${relPath}` : null;

  const serializeArtwork = (art: ArtworkRecord) => ({
    ...art,
    compositeUrl: mediaUrl(art.compositePath),
    fillUrl: mediaUrl(art.fillPath),
    overlayUrl: mediaUrl(art.overlayPath)
  });

  const serializeShowcase = (item: ShowcaseItem) => ({
    ...item,
    compositeUrl: mediaUrl(item.compositePath),
    fillUrl: mediaUrl(item.fillPath),
    overlayUrl: mediaUrl(item.overlayPath)
  });

  function isSecureRequest(request: FastifyRequest): boolean {
    if (config.cookieSecureMode === "true") return true;
    if (config.cookieSecureMode === "false") return false;
    const proto = request.headers["x-forwarded-proto"];
    return proto === "https" || request.protocol === "https";
  }

  function applyRateLimit(
    limiter: SlidingWindowLimiter,
    request: FastifyRequest,
    reply: FastifyReply
  ): boolean {
    const result = limiter.consume(request.ip || "unknown");
    if (!result.allowed) {
      reply.header("Retry-After", String(result.retryAfterSec));
      reply.code(429).send({
        error: `Too many attempts. Try again in ${result.retryAfterSec}s.`
      });
      return false;
    }
    return true;
  }

  async function requireAuth(request: FastifyRequest, reply: FastifyReply) {
    const header = request.headers.authorization;
    if (!header?.startsWith("Bearer ")) {
      return reply.code(401).send({ error: "Missing authorization token" });
    }
    const token = header.slice(7).trim();
    const payload = verifyAccessToken(token, config.jwtSecret);
    if (!payload) {
      return reply.code(401).send({ error: "Invalid or expired token" });
    }
    const parent = await store.findParentById(payload.sub);
    if (!parent) {
      return reply.code(401).send({ error: "Account not found" });
    }
    request.authParent = payload;
  }

  async function requireAdmin(request: FastifyRequest, reply: FastifyReply) {
    // Option 1: HttpOnly signed session cookie from Admin Portal login
    const sessionCookie = parseCookie(request.headers.cookie, ADMIN_COOKIE_NAME);
    if (sessionCookie && verifyAdminSessionToken(sessionCookie, config.jwtSecret)) {
      return;
    }
    // Option 2: Direct header key for CLI/automation
    const key = request.headers["x-admin-key"];
    const provided = Array.isArray(key) ? key[0] : key;
    if (isValidAdminKey(provided, config.adminKey)) {
      return;
    }
    return reply.code(401).send({ error: "Admin authentication required" });
  }

  // ---- Health ----
  app.get("/api/v1/health", async () => ({
    ok: true,
    service: "betapto-api"
  }));

  // ---- Parent Auth ----
  app.post("/api/v1/auth/register", async (request, reply) => {
    if (!applyRateLimit(authLimiter, request, reply)) return;
    const parsed = registerSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Validation failed", details: parsed.error.flatten() });
    }
    const { email, password, displayName } = parsed.data;
    const existing = await store.findParentByEmail(email);
    if (existing) {
      return reply.code(409).send({ error: "Email is already registered" });
    }
    const parent = await store.createParent({
      email,
      passwordHash: hashPassword(password),
      displayName
    });
    const token = signAccessToken({ sub: parent.id, email: parent.email }, config.jwtSecret);
    return reply.code(201).send({
      token,
      parent: {
        id: parent.id,
        email: parent.email,
        displayName: parent.displayName,
        consentVerifiedAt: parent.consentVerifiedAt
      }
    });
  });

  app.post("/api/v1/auth/login", async (request, reply) => {
    if (!applyRateLimit(authLimiter, request, reply)) return;
    const parsed = loginSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Validation failed" });
    }
    const { email, password } = parsed.data;
    const parent = await store.findParentByEmail(email);
    if (!parent || !verifyPassword(password, parent.passwordHash)) {
      return reply.code(401).send({ error: "Invalid email or password" });
    }
    const token = signAccessToken({ sub: parent.id, email: parent.email }, config.jwtSecret);
    return {
      token,
      parent: {
        id: parent.id,
        email: parent.email,
        displayName: parent.displayName,
        consentVerifiedAt: parent.consentVerifiedAt
      }
    };
  });

  app.get("/api/v1/auth/me", { preHandler: requireAuth }, async (request) => {
    const parent = await store.findParentById(request.authParent!.sub);
    const children = await store.listChildren(request.authParent!.sub);
    return {
      parent: parent
        ? { id: parent.id, email: parent.email, displayName: parent.displayName }
        : null,
      children
    };
  });

  // ---- Account Deletion (In-App & Web Form) ----
  app.delete("/api/v1/account", { preHandler: requireAuth }, async (request) => {
    const parentId = request.authParent!.sub;
    await store.deleteParentCascade(parentId, "IN_APP");
    await storage.deleteParentFolder(parentId);
    return { deleted: true };
  });

  app.post("/api/v1/public/delete-account", async (request, reply) => {
    if (!applyRateLimit(authLimiter, request, reply)) return;
    const parsed = publicDeleteSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Vui lòng nhập email hợp lệ / Valid email required" });
    }
    const { email, password } = parsed.data;
    const parent = await store.findParentByEmail(email);

    if (parent && password && verifyPassword(password, parent.passwordHash)) {
      await store.deleteParentCascade(parent.id, "WEB_FORM");
      await storage.deleteParentFolder(parent.id);
      return {
        status: "COMPLETED",
        message: "Tài khoản, hồ sơ bé và toàn bộ tranh trên máy chủ đã được xóa vĩnh viễn."
      };
    }

    if (parent && password && !verifyPassword(password, parent.passwordHash)) {
      return reply.code(401).send({
        error: "Mật khẩu không đúng. Nếu quên mật khẩu, hãy bỏ trống ô mật khẩu để gửi yêu cầu hỗ trợ."
      });
    }

    await store.logDeletionRequest(email, "PENDING_SUPPORT", "WEB_FORM");
    return {
      status: "PENDING_SUPPORT",
      message: "Đã ghi nhận yêu cầu xóa dữ liệu. Đội ngũ hỗ trợ sẽ xử lý và phản hồi qua email trong vòng 48 giờ."
    };
  });

  // ---- Child Profiles (No PII!) ----
  app.get("/api/v1/children", { preHandler: requireAuth }, async (request) => {
    const children = await store.listChildren(request.authParent!.sub);
    return { children };
  });

  app.post("/api/v1/children", { preHandler: requireAuth }, async (request, reply) => {
    const parsed = childSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Validation failed", details: parsed.error.flatten() });
    }
    const existing = await store.listChildren(request.authParent!.sub);
    if (existing.length >= 8) {
      return reply.code(400).send({ error: "Maximum 8 child profiles per parent account" });
    }
    const child = await store.createChild({
      parentId: request.authParent!.sub,
      ...parsed.data
    });
    return reply.code(201).send({ child });
  });

  app.delete("/api/v1/children/:id", { preHandler: requireAuth }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const child = await store.findChildById(id);
    if (!child || child.parentId !== request.authParent!.sub) {
      return reply.code(404).send({ error: "Child profile not found" });
    }
    const deletedArtworkIds = await store.deleteChild(request.authParent!.sub, id);
    await Promise.all(
      deletedArtworkIds.map((artId) => storage.deleteArtworkFolder(request.authParent!.sub, artId))
    );
    return { deleted: true };
  });

  // ---- Artworks Upload & Cloud Sync ----
  app.get("/api/v1/artworks/mine", { preHandler: requireAuth }, async (request) => {
    const rows = await store.listParentArtworks(request.authParent!.sub);
    return { artworks: rows.map(serializeArtwork) };
  });

  app.post("/api/v1/artworks", { preHandler: requireAuth }, async (request, reply) => {
    const fields: Record<string, string> = {};
    const files: Record<string, Buffer> = {};

    const parts = request.parts();
    for await (const part of parts) {
      if (part.type === "file") {
        if (part.fieldname === "composite" || part.fieldname === "fill" || part.fieldname === "overlay") {
          files[part.fieldname] = await part.toBuffer();
        }
      } else {
        fields[part.fieldname] = String(part.value);
      }
    }

    const metaSchema = z.object({
      childId: z.string().min(1),
      pageId: z.string().trim().min(1).max(60),
      titleVi: z.string().trim().min(1).max(80),
      titleEn: z.string().trim().min(1).max(80)
    });
    const parsedMeta = metaSchema.safeParse(fields);
    if (!parsedMeta.success) {
      return reply.code(400).send({ error: "Invalid artwork metadata", details: parsedMeta.error.flatten() });
    }
    if (!files.composite) {
      return reply.code(400).send({ error: "Missing composite PNG file" });
    }

    const child = await store.findChildById(parsedMeta.data.childId);
    if (!child || child.parentId !== request.authParent!.sub) {
      return reply.code(403).send({ error: "Child profile does not belong to your account" });
    }

    const parentId = request.authParent!.sub;
    const artworkId = crypto.randomUUID();

    try {
      const compositePath = await storage.savePng(parentId, artworkId, "composite", files.composite);
      const fillPath = files.fill
        ? await storage.savePng(parentId, artworkId, "fill", files.fill)
        : null;
      const overlayPath = files.overlay
        ? await storage.savePng(parentId, artworkId, "overlay", files.overlay)
        : null;

      const artwork = await store.createArtwork({
        id: artworkId,
        childId: child.id,
        pageId: parsedMeta.data.pageId,
        titleVi: parsedMeta.data.titleVi,
        titleEn: parsedMeta.data.titleEn,
        compositePath,
        fillPath,
        overlayPath
      });
      return reply.code(201).send({ artwork: serializeArtwork(artwork) });
    } catch (err) {
      await storage.deleteArtworkFolder(parentId, artworkId);
      const message = err instanceof Error ? err.message : "Upload failed";
      return reply.code(400).send({ error: message });
    }
  });

  app.post("/api/v1/artworks/:id/submit", { preHandler: requireAuth }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const found = await store.findArtworkOwner(id);
    if (!found || found.parentId !== request.authParent!.sub) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    const updated = await store.updateArtworkVisibility(id, "PENDING_REVIEW");
    return { artwork: updated ? serializeArtwork(updated) : null };
  });

  app.delete("/api/v1/artworks/:id", { preHandler: requireAuth }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const found = await store.findArtworkOwner(id);
    if (!found || found.parentId !== request.authParent!.sub) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    await store.deleteArtwork(id);
    await storage.deleteArtworkFolder(found.parentId, id);
    return { deleted: true };
  });

  // ---- Showcase (Approved Community Artworks) & Reactions ----
  app.get("/api/v1/showcase", async (request) => {
    const query = request.query as { pageId?: string; sort?: string };
    const authHeader = request.headers.authorization;
    const viewer = authHeader?.startsWith("Bearer ")
      ? verifyAccessToken(authHeader.slice(7).trim(), config.jwtSecret)
      : null;

    const sort = query.sort === "recent" ? "recent" : "popular";
    const items = await store.listShowcase({
      pageId: query.pageId || undefined,
      sort,
      viewerParentId: viewer?.sub
    });
    return { items: items.map(serializeShowcase) };
  });

  app.post("/api/v1/artworks/:id/react", { preHandler: requireAuth }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const parsed = reactionSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Invalid reaction type" });
    }
    const result = await store.toggleOrAddReaction(id, request.authParent!.sub, parsed.data.reactionType);
    if (!result) {
      return reply.code(404).send({ error: "Approved artwork not found" });
    }
    return result;
  });

  // ---- Admin Session Auth (HttpOnly Cookie) ----
  app.post("/api/v1/admin/login", async (request, reply) => {
    if (!applyRateLimit(adminLoginLimiter, request, reply)) return;
    const parsed = adminLoginSchema.safeParse(request.body);
    if (!parsed.success || !isValidAdminKey(parsed.data.adminKey, config.adminKey)) {
      return reply.code(401).send({ error: "Invalid admin key" });
    }
    const sessionJwt = signAdminSessionToken(config.jwtSecret);
    reply.header("Set-Cookie", buildAdminCookie(sessionJwt, 8 * 3600, isSecureRequest(request)));
    return { authenticated: true };
  });

  app.post("/api/v1/admin/logout", async (request, reply) => {
    reply.header("Set-Cookie", buildAdminCookie("", 0, isSecureRequest(request)));
    return { authenticated: false };
  });

  app.get("/api/v1/admin/me", { preHandler: requireAdmin }, async () => ({
    authenticated: true
  }));

  // ---- Admin Moderation & Deletion Audit ----
  app.get("/api/v1/admin/stats", { preHandler: requireAdmin }, async () => {
    return store.getStats();
  });

  app.get("/api/v1/admin/artworks", { preHandler: requireAdmin }, async (request) => {
    const query = request.query as { visibility?: string };
    const validVis: Visibility[] = ["PRIVATE", "PENDING_REVIEW", "APPROVED", "REJECTED"];
    const visibility = validVis.includes(query.visibility as Visibility)
      ? (query.visibility as Visibility)
      : undefined;
    const items = await store.listModerationQueue(visibility);
    return { items: items.map(serializeShowcase) };
  });

  app.post("/api/v1/admin/artworks/:id/decision", { preHandler: requireAdmin }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const parsed = decisionSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Invalid decision" });
    }
    const updated = await store.updateArtworkVisibility(id, parsed.data.decision);
    if (!updated) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    return { artwork: serializeArtwork(updated) };
  });

  app.delete("/api/v1/admin/artworks/:id", { preHandler: requireAdmin }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const found = await store.findArtworkOwner(id);
    if (!found) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    await store.deleteArtwork(id);
    await storage.deleteArtworkFolder(found.parentId, id);
    return { deleted: true };
  });

  app.get("/api/v1/admin/deletions", { preHandler: requireAdmin }, async () => {
    const requests = await store.listDeletionRequests();
    return { requests };
  });

  app.post("/api/v1/admin/deletions/:id/complete", { preHandler: requireAdmin }, async (request, reply) => {
    const { id } = request.params as { id: string };
    const res = await store.completeDeletionRequest(id);
    if (!res) {
      return reply.code(404).send({ error: "Deletion request not found" });
    }
    if (res.deletedParentId) {
      await storage.deleteParentFolder(res.deletedParentId);
    }
    return { log: res.log };
  });

  return app;
}
