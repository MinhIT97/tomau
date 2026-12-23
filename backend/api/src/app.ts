import crypto from "node:crypto";
import cors from "@fastify/cors";
import multipart from "@fastify/multipart";
import Fastify, { FastifyInstance, FastifyReply, FastifyRequest } from "fastify";
import { z } from "zod";
import { AppConfig } from "./config";
import {
  generateAnonymousSyncCode,
  hashSyncCode,
  isValidAdminKey,
  signFamilyToken,
  verifyFamilyToken
} from "./auth";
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
    authFamilyId?: string;
  }
}

const uuidSchema = z.string().uuid();

const syncCodeSchema = z.object({
  syncCode: z.string().trim().regex(/^TOMAU-[A-Z0-9]{4}-[A-Z0-9]{4}$/i, "Mã đồng bộ có dạng TOMAU-XXXX-XXXX")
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

export function buildApp(deps: {
  config: AppConfig;
  store: BackendStore;
  storage: LocalArtworkStorage;
}): FastifyInstance {
  const { config, store, storage } = deps;
  const app = Fastify({ logger: false, trustProxy: true });

  const adminLoginLimiter = new SlidingWindowLimiter(8, 15 * 60 * 1000);
  const publicLimiter = new SlidingWindowLimiter(25, 15 * 60 * 1000);
  const writeLimiter = new SlidingWindowLimiter(60, 15 * 60 * 1000);

  const allowedOrigins =
    config.corsOrigin === "*"
      ? null
      : config.corsOrigin.split(",").map((s) => s.trim()).filter(Boolean);

  app.register(cors, {
    origin: allowedOrigins === null ? (config.isProduction ? false : true) : allowedOrigins,
    credentials: true
  });

  app.register(multipart, {
    limits: {
      fileSize: 5 * 1024 * 1024,
      files: 3,
      fields: 10
    }
  });

  app.addHook("onSend", async (request, reply, payload) => {
    reply.header("X-Content-Type-Options", "nosniff");
    reply.header("X-Frame-Options", "DENY");
    if (request.url.startsWith("/api/v1/admin") || request.url.startsWith("/api/v1/family")) {
      reply.header("Cache-Control", "no-store");
    }
    return payload;
  });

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

  const serializeAdminShowcase = (item: ShowcaseItem) => ({
    ...item,
    compositeUrl: `/api/v1/admin/artworks/${item.id}/image`,
    fillUrl: null,
    overlayUrl: null
  });

  function isValidUuid(id: string): boolean {
    return uuidSchema.safeParse(id).success;
  }

  function enforceAdminOrigin(request: FastifyRequest, reply: FastifyReply): boolean {
    const originHeader = request.headers.origin;
    const origin = Array.isArray(originHeader) ? originHeader[0] : originHeader;
    if (!origin) return true;
    if (allowedOrigins && allowedOrigins.includes(origin)) return true;
    const hostHeader = request.headers.host;
    const host = Array.isArray(hostHeader) ? hostHeader[0] : hostHeader;
    if (host && (origin === `https://${host}` || origin === `http://${host}`)) {
      return true;
    }
    reply.code(403).send({ error: "Cross-origin admin mutation blocked" });
    return false;
  }

  async function sendMediaFile(
    reply: FastifyReply,
    familyId: string,
    artworkId: string,
    slot: "composite" | "fill" | "overlay",
    isPublicApproved: boolean
  ) {
    reply.header(
      "Cache-Control",
      isPublicApproved ? "public, max-age=604800" : "private, no-store"
    );
    if (config.xAccelMediaPrefix) {
      reply.header("Content-Type", "image/png");
      reply.header(
        "X-Accel-Redirect",
        `${config.xAccelMediaPrefix}/${familyId}/${artworkId}/${slot}.png`
      );
      return reply.code(200).send();
    }
    const buf = await storage.readPng(familyId, artworkId, slot);
    if (!buf) {
      return reply.code(404).send({ error: "Media file not found" });
    }
    return reply.type("image/png").send(buf);
  }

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

  async function requireFamily(request: FastifyRequest, reply: FastifyReply) {
    const header = request.headers.authorization;
    if (!header?.startsWith("Bearer ")) {
      return reply.code(401).send({ error: "Missing authorization token" });
    }
    const token = header.slice(7).trim();
    const payload = verifyFamilyToken(token, config.jwtSecret);
    if (!payload) {
      return reply.code(401).send({ error: "Invalid or expired token" });
    }
    const family = await store.findFamilyById(payload.sub);
    if (!family) {
      return reply.code(401).send({ error: "Family space not found" });
    }
    request.authFamilyId = payload.sub;
  }

  async function requireAdmin(request: FastifyRequest, reply: FastifyReply) {
    const sessionCookie = parseCookie(request.headers.cookie, ADMIN_COOKIE_NAME);
    if (sessionCookie && verifyAdminSessionToken(sessionCookie, config.jwtSecret)) {
      return;
    }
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
    service: "betapto-api",
    privacyMode: "zero-pii-anonymous"
  }));

  // ---- Anonymous Family Sync (NO email, NO phone, NO name!) ----
  app.post("/api/v1/family/create", async (request, reply) => {
    if (!applyRateLimit(publicLimiter, request, reply)) return;
    const syncCode = generateAnonymousSyncCode();
    const family = await store.createFamily(hashSyncCode(syncCode));
    const token = signFamilyToken(family.id, config.jwtSecret);
    return reply.code(201).send({
      token,
      syncCode,
      familyId: family.id
    });
  });

  app.post("/api/v1/family/connect", async (request, reply) => {
    if (!applyRateLimit(publicLimiter, request, reply)) return;
    const parsed = syncCodeSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Invalid sync code format" });
    }
    const family = await store.findFamilyBySyncHash(hashSyncCode(parsed.data.syncCode));
    if (!family) {
      return reply.code(404).send({ error: "Sync code not found" });
    }
    const token = signFamilyToken(family.id, config.jwtSecret);
    const children = await store.listChildren(family.id);
    return {
      token,
      familyId: family.id,
      children
    };
  });

  app.get("/api/v1/family/me", { preHandler: requireFamily }, async (request) => {
    const children = await store.listChildren(request.authFamilyId!);
    return {
      familyId: request.authFamilyId,
      children
    };
  });

  app.delete("/api/v1/family", { preHandler: requireFamily }, async (request) => {
    const familyId = request.authFamilyId!;
    await store.deleteFamilyCascade(familyId);
    await storage.deleteParentFolder(familyId);
    return { deleted: true };
  });

  // Public web deletion endpoint using anonymous sync code (Zero-PII!)
  app.post("/api/v1/public/delete-family", async (request, reply) => {
    if (!applyRateLimit(publicLimiter, request, reply)) return;
    const parsed = syncCodeSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Mã đồng bộ phải có dạng TOMAU-XXXX-XXXX" });
    }
    const family = await store.findFamilyBySyncHash(hashSyncCode(parsed.data.syncCode));
    if (family) {
      await store.deleteFamilyCascade(family.id);
      await storage.deleteParentFolder(family.id);
    }
    // Generic response regardless of existence to avoid enumeration
    return {
      status: "COMPLETED",
      message: "Nếu mã đồng bộ tồn tại trên máy chủ, toàn bộ dữ liệu tranh và hồ sơ gắn với mã đó đã được xóa vĩnh viễn."
    };
  });

  // ---- Anonymous Child Profiles (No PII!) ----
  app.get("/api/v1/children", { preHandler: requireFamily }, async (request) => {
    const children = await store.listChildren(request.authFamilyId!);
    return { children };
  });

  app.post("/api/v1/children", { preHandler: requireFamily }, async (request, reply) => {
    if (!applyRateLimit(writeLimiter, request, reply)) return;
    const parsed = childSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Validation failed", details: parsed.error.flatten() });
    }
    const existing = await store.listChildren(request.authFamilyId!);
    if (existing.length >= 8) {
      return reply.code(400).send({ error: "Maximum 8 child profiles per family space" });
    }
    const child = await store.createChild({
      familyId: request.authFamilyId!,
      ...parsed.data
    });
    return reply.code(201).send({ child });
  });

  app.delete("/api/v1/children/:id", { preHandler: requireFamily }, async (request, reply) => {
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid child ID format" });
    }
    const child = await store.findChildById(id);
    if (!child || child.familyId !== request.authFamilyId) {
      return reply.code(404).send({ error: "Child profile not found" });
    }
    const deletedArtworkIds = await store.deleteChild(request.authFamilyId!, id);
    await Promise.all(
      deletedArtworkIds.map((artId) => storage.deleteArtworkFolder(request.authFamilyId!, artId))
    );
    return { deleted: true };
  });

  // ---- Artworks Upload & Cloud Sync ----
  app.get("/api/v1/artworks/mine", { preHandler: requireFamily }, async (request) => {
    const rows = await store.listFamilyArtworks(request.authFamilyId!);
    return { artworks: rows.map(serializeArtwork) };
  });

  app.post("/api/v1/artworks", { preHandler: requireFamily }, async (request, reply) => {
    if (!applyRateLimit(writeLimiter, request, reply)) return;
    const fields: Record<string, string> = {};
    const files: Record<string, Buffer> = {};

    const parts = request.parts();
    for await (const part of parts) {
      if (part.type === "file") {
        if (part.fieldname === "composite" || part.fieldname === "fill" || part.fieldname === "overlay") {
          files[part.fieldname] = await part.toBuffer();
        } else {
          await part.toBuffer();
        }
      } else {
        fields[part.fieldname] = String(part.value);
      }
    }

    const metaSchema = z.object({
      childId: uuidSchema,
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
    if (!child || child.familyId !== request.authFamilyId) {
      return reply.code(403).send({ error: "Child profile does not belong to this family space" });
    }

    const familyId = request.authFamilyId!;
    const artworkId = crypto.randomUUID();

    try {
      const compositePath = await storage.savePng(familyId, artworkId, "composite", files.composite);
      const fillPath = files.fill
        ? await storage.savePng(familyId, artworkId, "fill", files.fill)
        : null;
      const overlayPath = files.overlay
        ? await storage.savePng(familyId, artworkId, "overlay", files.overlay)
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
      await storage.deleteArtworkFolder(familyId, artworkId);
      const message = err instanceof Error ? err.message : "Upload failed";
      return reply.code(400).send({ error: message });
    }
  });

  app.post("/api/v1/artworks/:id/submit", { preHandler: requireFamily }, async (request, reply) => {
    if (!applyRateLimit(writeLimiter, request, reply)) return;
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const found = await store.findArtworkOwner(id);
    if (!found || found.familyId !== request.authFamilyId) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    const updated = await store.updateArtworkVisibility(id, "PENDING_REVIEW");
    return { artwork: updated ? serializeArtwork(updated) : null };
  });

  app.delete("/api/v1/artworks/:id", { preHandler: requireFamily }, async (request, reply) => {
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const found = await store.findArtworkOwner(id);
    if (!found || found.familyId !== request.authFamilyId) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    await store.deleteArtwork(id);
    await storage.deleteArtworkFolder(found.familyId, id);
    return { deleted: true };
  });

  // ---- Showcase (Approved Community Artworks) & Reactions ----
  app.get("/api/v1/showcase", async (request) => {
    const query = request.query as { pageId?: string; sort?: string };
    const authHeader = request.headers.authorization;
    const viewer = authHeader?.startsWith("Bearer ")
      ? verifyFamilyToken(authHeader.slice(7).trim(), config.jwtSecret)
      : null;

    const sort = query.sort === "recent" ? "recent" : "popular";
    const items = await store.listShowcase({
      pageId: query.pageId || undefined,
      sort,
      viewerFamilyId: viewer?.sub
    });
    return { items: items.map(serializeShowcase) };
  });

  app.post("/api/v1/artworks/:id/react", { preHandler: requireFamily }, async (request, reply) => {
    if (!applyRateLimit(writeLimiter, request, reply)) return;
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const parsed = reactionSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Invalid reaction type" });
    }
    const result = await store.toggleOrAddReaction(id, request.authFamilyId!, parsed.data.reactionType);
    if (!result) {
      return reply.code(404).send({ error: "Approved artwork not found" });
    }
    return result;
  });

  // ---- Protected Media Gate (APPROVED public composite OR owner family OR admin) ----
  app.get("/media/:familyId/:artworkId/:file", async (request, reply) => {
    const { familyId, artworkId, file } = request.params as {
      familyId: string;
      artworkId: string;
      file: string;
    };
    const slot =
      file === "composite.png" ? "composite" :
      file === "fill.png" ? "fill" :
      file === "overlay.png" ? "overlay" :
      null;

    if (!isValidUuid(familyId) || !isValidUuid(artworkId) || !slot) {
      return reply.code(400).send({ error: "Invalid media path" });
    }

    const found = await store.findArtworkOwner(artworkId);
    if (!found || found.familyId !== familyId) {
      return reply.code(404).send({ error: "Artwork not found" });
    }

    const isPublicApproved = found.artwork.visibility === "APPROVED" && slot === "composite";
    if (!isPublicApproved) {
      const authHeader = request.headers.authorization;
      const viewer = authHeader?.startsWith("Bearer ")
        ? verifyFamilyToken(authHeader.slice(7).trim(), config.jwtSecret)
        : null;
      const isOwner = viewer?.sub === familyId;
      const key = request.headers["x-admin-key"];
      const providedKey = Array.isArray(key) ? key[0] : key;
      const isAdmin = isValidAdminKey(providedKey, config.adminKey);
      if (!isOwner && !isAdmin) {
        return reply.code(403).send({ error: "Access denied for private artwork media" });
      }
    }

    return sendMediaFile(reply, familyId, artworkId, slot, isPublicApproved);
  });

  // ---- Admin Session Auth (HttpOnly Cookie) ----
  app.post("/api/v1/admin/login", async (request, reply) => {
    if (!enforceAdminOrigin(request, reply)) return;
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
    if (!enforceAdminOrigin(request, reply)) return;
    reply.header("Set-Cookie", buildAdminCookie("", 0, isSecureRequest(request)));
    return { authenticated: false };
  });

  app.get("/api/v1/admin/me", { preHandler: requireAdmin }, async () => ({
    authenticated: true
  }));

  // ---- Admin Moderation ----
  app.get("/api/v1/admin/stats", { preHandler: requireAdmin }, async () => {
    return store.getStats();
  });

  app.get("/api/v1/admin/artworks", { preHandler: requireAdmin }, async (request) => {
    const query = request.query as { visibility?: string };
    const validVis: Visibility[] = ["PENDING_REVIEW", "APPROVED", "REJECTED"];
    const visibility = validVis.includes(query.visibility as Visibility)
      ? (query.visibility as Visibility)
      : undefined;
    const items = await store.listModerationQueue(visibility);
    return { items: items.map(serializeAdminShowcase) };
  });

  app.get("/api/v1/admin/artworks/:id/image", { preHandler: requireAdmin }, async (request, reply) => {
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const found = await store.findArtworkOwner(id);
    if (!found || found.artwork.visibility === "PRIVATE") {
      return reply.code(404).send({ error: "Submitted artwork not found" });
    }
    return sendMediaFile(reply, found.familyId, id, "composite", false);
  });

  app.post("/api/v1/admin/artworks/:id/decision", { preHandler: requireAdmin }, async (request, reply) => {
    if (!enforceAdminOrigin(request, reply)) return;
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const parsed = decisionSchema.safeParse(request.body);
    if (!parsed.success) {
      return reply.code(400).send({ error: "Invalid decision" });
    }
    const found = await store.findArtworkOwner(id);
    if (!found) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    if (found.artwork.visibility === "PRIVATE") {
      return reply.code(400).send({ error: "Cannot moderate a private artwork not submitted for review" });
    }
    const updated = await store.updateArtworkVisibility(id, parsed.data.decision);
    if (!updated) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    return { artwork: serializeArtwork(updated) };
  });

  app.delete("/api/v1/admin/artworks/:id", { preHandler: requireAdmin }, async (request, reply) => {
    if (!enforceAdminOrigin(request, reply)) return;
    const { id } = request.params as { id: string };
    if (!isValidUuid(id)) {
      return reply.code(400).send({ error: "Invalid artwork ID format" });
    }
    const found = await store.findArtworkOwner(id);
    if (!found) {
      return reply.code(404).send({ error: "Artwork not found" });
    }
    await store.deleteArtwork(id);
    await storage.deleteArtworkFolder(found.familyId, id);
    return { deleted: true };
  });

  return app;
}
