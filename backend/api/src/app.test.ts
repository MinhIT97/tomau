import assert from "node:assert/strict";
import fs from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { buildApp } from "./app";
import { loadConfig } from "./config";
import { LocalArtworkStorage } from "./files";
import { InMemoryBackendStore } from "./store";

// Valid minimal 1x1 PNG header + bytes for testing upload validation
const VALID_PNG = Buffer.from([
  0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
  0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52
]);

function buildMultipartPayload(fields: Record<string, string>, files: Record<string, Buffer>) {
  const boundary = "----BeTapToTestBoundary123";
  const chunks: Buffer[] = [];
  for (const [k, v] of Object.entries(fields)) {
    chunks.push(
      Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="${k}"\r\n\r\n${v}\r\n`)
    );
  }
  for (const [k, buf] of Object.entries(files)) {
    chunks.push(
      Buffer.from(
        `--${boundary}\r\nContent-Disposition: form-data; name="${k}"; filename="${k}.png"\r\nContent-Type: image/png\r\n\r\n`
      )
    );
    chunks.push(buf);
    chunks.push(Buffer.from("\r\n"));
  }
  chunks.push(Buffer.from(`--${boundary}--\r\n`));
  return {
    contentType: `multipart/form-data; boundary=${boundary}`,
    body: Buffer.concat(chunks)
  };
}

test("Full family flow: consent registration, child profile, PNG upload, moderation, reactions, and full account deletion", async () => {
  const tempDir = await fs.mkdtemp(path.join(os.tmpdir(), "betapto-test-"));
  const config = {
    ...loadConfig(),
    jwtSecret: "test_secret_key_for_jwt_verification_123",
    adminKey: "test_admin_key_123",
    uploadDir: tempDir
  };
  const storage = new LocalArtworkStorage(tempDir);
  await storage.ensureRoot();
  const store = new InMemoryBackendStore();
  const app = buildApp({ config, store, storage });

  try {
    // 1. Health check
    const health = await app.inject({ method: "GET", url: "/api/v1/health" });
    assert.equal(health.statusCode, 200);

    // 2. Reject register without parentConsent: true
    const noConsent = await app.inject({
      method: "POST",
      url: "/api/v1/auth/register",
      payload: { email: "mom@example.com", password: "password123", displayName: "Mẹ Na", parentConsent: false }
    });
    assert.equal(noConsent.statusCode, 400);

    // 3. Register parent with verified consent
    const reg = await app.inject({
      method: "POST",
      url: "/api/v1/auth/register",
      payload: { email: "mom@example.com", password: "password123", displayName: "Mẹ Na", parentConsent: true }
    });
    assert.equal(reg.statusCode, 201);
    const { token, parent } = reg.json();
    assert.ok(token);

    // 4. Create anonymous child profile
    const childRes = await app.inject({
      method: "POST",
      url: "/api/v1/children",
      headers: { authorization: `Bearer ${token}` },
      payload: { nickname: "Bé Na", avatarEmoji: "🐱", ageMode: "TODDLER_2_4" }
    });
    assert.equal(childRes.statusCode, 201);
    const childId = childRes.json().child.id;

    // 5. Reject non-PNG fake upload
    const badForm = buildMultipartPayload(
      { childId, pageId: "fish", titleVi: "Cá", titleEn: "Fish" },
      { composite: Buffer.from("not a png file") }
    );
    const badUpload = await app.inject({
      method: "POST",
      url: "/api/v1/artworks",
      headers: { authorization: `Bearer ${token}`, "content-type": badForm.contentType },
      payload: badForm.body
    });
    assert.equal(badUpload.statusCode, 400);

    // 6. Upload valid PNG artwork
    const goodForm = buildMultipartPayload(
      { childId, pageId: "fish", titleVi: "Chú Cá Nhỏ", titleEn: "Happy Fish" },
      { composite: VALID_PNG, fill: VALID_PNG }
    );
    const upload = await app.inject({
      method: "POST",
      url: "/api/v1/artworks",
      headers: { authorization: `Bearer ${token}`, "content-type": goodForm.contentType },
      payload: goodForm.body
    });
    assert.equal(upload.statusCode, 201);
    const artwork = upload.json().artwork;
    assert.equal(artwork.visibility, "PRIVATE");

    // Verify file exists on disk
    const compositeDiskPath = path.join(tempDir, parent.id, artwork.id, "composite.png");
    await fs.access(compositeDiskPath);

    // 7. Showcase should NOT show PRIVATE or PENDING_REVIEW artworks
    let showcase = await app.inject({ method: "GET", url: "/api/v1/showcase" });
    assert.equal(showcase.json().items.length, 0);

    const submit = await app.inject({
      method: "POST",
      url: `/api/v1/artworks/${artwork.id}/submit`,
      headers: { authorization: `Bearer ${token}` }
    });
    assert.equal(submit.statusCode, 200);
    assert.equal(submit.json().artwork.visibility, "PENDING_REVIEW");

    showcase = await app.inject({ method: "GET", url: "/api/v1/showcase" });
    assert.equal(showcase.json().items.length, 0);

    // 8. Admin auth via HttpOnly cookie + security headers + rate limiting
    const unauthAdmin = await app.inject({ method: "GET", url: "/api/v1/admin/stats" });
    assert.equal(unauthAdmin.statusCode, 401);
    assert.equal(unauthAdmin.headers["x-content-type-options"], "nosniff");
    assert.equal(unauthAdmin.headers["x-frame-options"], "DENY");
    assert.equal(unauthAdmin.headers["cache-control"], "no-store");

    const badLogin = await app.inject({
      method: "POST",
      url: "/api/v1/admin/login",
      payload: { adminKey: "wrong_key" }
    });
    assert.equal(badLogin.statusCode, 401);

    const adminLogin = await app.inject({
      method: "POST",
      url: "/api/v1/admin/login",
      payload: { adminKey: "test_admin_key_123" }
    });
    assert.equal(adminLogin.statusCode, 200);
    const setCookie = String(adminLogin.headers["set-cookie"] || "");
    assert.ok(setCookie.includes("HttpOnly"));
    assert.ok(setCookie.includes("SameSite=Strict"));
    const cookiePair = setCookie.split(";")[0];

    const adminMe = await app.inject({
      method: "GET",
      url: "/api/v1/admin/me",
      headers: { cookie: cookiePair }
    });
    assert.equal(adminMe.statusCode, 200);

    const approve = await app.inject({
      method: "POST",
      url: `/api/v1/admin/artworks/${artwork.id}/decision`,
      headers: { cookie: cookiePair },
      payload: { decision: "APPROVED" }
    });
    assert.equal(approve.statusCode, 200);

    showcase = await app.inject({
      method: "GET",
      url: "/api/v1/showcase",
      headers: { authorization: `Bearer ${token}` }
    });
    assert.equal(showcase.json().items.length, 1);

    // 9. Like & Cheer reaction
    const like1 = await app.inject({
      method: "POST",
      url: `/api/v1/artworks/${artwork.id}/react`,
      headers: { authorization: `Bearer ${token}` },
      payload: { reactionType: "LIKE" }
    });
    assert.equal(like1.statusCode, 200);
    assert.equal(like1.json().likesCount, 1);

    const cheer = await app.inject({
      method: "POST",
      url: `/api/v1/artworks/${artwork.id}/react`,
      headers: { authorization: `Bearer ${token}` },
      payload: { reactionType: "AWESOME" }
    });
    assert.equal(cheer.json().cheersCount, 1);

    // 10. Support deletion request (without password) -> Admin completes deletion & wipes files
    const reqDel = await app.inject({
      method: "POST",
      url: "/api/v1/public/delete-account",
      payload: { email: "mom@example.com" }
    });
    assert.equal(reqDel.statusCode, 200);
    assert.equal(reqDel.json().status, "PENDING_SUPPORT");

    const delList = await app.inject({
      method: "GET",
      url: "/api/v1/admin/deletions",
      headers: { cookie: cookiePair }
    });
    assert.equal(delList.statusCode, 200);
    const reqId = delList.json().requests[0].id;

    const completeDel = await app.inject({
      method: "POST",
      url: `/api/v1/admin/deletions/${reqId}/complete`,
      headers: { cookie: cookiePair }
    });
    assert.equal(completeDel.statusCode, 200);
    assert.equal(completeDel.json().log.status, "COMPLETED");

    // Verify file folder was wiped from disk
    await assert.rejects(fs.access(compositeDiskPath));

    // Verify login fails after deletion
    const loginAfter = await app.inject({
      method: "POST",
      url: "/api/v1/auth/login",
      payload: { email: "mom@example.com", password: "password123" }
    });
    assert.equal(loginAfter.statusCode, 401);

    // 11. Brute-force protection triggers 429 after repeated admin login attempts
    let hit429 = false;
    for (let i = 0; i < 10; i++) {
      const attempt = await app.inject({
        method: "POST",
        url: "/api/v1/admin/login",
        payload: { adminKey: "wrong" }
      });
      if (attempt.statusCode === 429) {
        hit429 = true;
        break;
      }
    }
    assert.equal(hit429, true);
  } finally {
    await app.close();
    await fs.rm(tempDir, { recursive: true, force: true });
  }
});
