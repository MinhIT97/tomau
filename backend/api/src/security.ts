import jwt from "jsonwebtoken";

export const ADMIN_COOKIE_NAME = "betapto_admin_session";
const ADMIN_ISSUER = "betapto-admin";

export class SlidingWindowLimiter {
  private hits = new Map<string, number[]>();

  constructor(
    private readonly maxAttempts: number,
    private readonly windowMs: number
  ) {}

  consume(key: string, now = Date.now()): { allowed: boolean; retryAfterSec: number } {
    const cutoff = now - this.windowMs;
    const prev = (this.hits.get(key) ?? []).filter((t) => t > cutoff);
    if (prev.length >= this.maxAttempts) {
      const oldest = prev[0] ?? now;
      const retryAfterSec = Math.max(1, Math.ceil((oldest + this.windowMs - now) / 1000));
      this.hits.set(key, prev);
      return { allowed: false, retryAfterSec };
    }
    prev.push(now);
    this.hits.set(key, prev);
    // Prevent unbounded growth on long-running servers
    if (this.hits.size > 5000) {
      for (const [k, list] of this.hits.entries()) {
        if (list.every((t) => t <= cutoff)) this.hits.delete(k);
      }
    }
    return { allowed: true, retryAfterSec: 0 };
  }
}

export function signAdminSessionToken(secret: string): string {
  return jwt.sign({ role: "admin" }, secret, {
    issuer: ADMIN_ISSUER,
    expiresIn: "8h"
  });
}

export function verifyAdminSessionToken(token: string, secret: string): boolean {
  try {
    const decoded = jwt.verify(token, secret, { issuer: ADMIN_ISSUER });
    return typeof decoded === "object" && decoded !== null && decoded.role === "admin";
  } catch {
    return false;
  }
}

export function parseCookie(cookieHeader: string | undefined, name: string): string | undefined {
  if (!cookieHeader) return undefined;
  const pairs = cookieHeader.split(";");
  for (const part of pairs) {
    const idx = part.indexOf("=");
    if (idx === -1) continue;
    const k = part.slice(0, idx).trim();
    if (k === name) {
      return decodeURIComponent(part.slice(idx + 1).trim());
    }
  }
  return undefined;
}

export function buildAdminCookie(value: string, maxAgeSec: number, secure: boolean): string {
  const attrs = [
    `${ADMIN_COOKIE_NAME}=${encodeURIComponent(value)}`,
    "HttpOnly",
    "Path=/api/v1/admin",
    "SameSite=Strict",
    `Max-Age=${maxAgeSec}`
  ];
  if (secure) attrs.push("Secure");
  return attrs.join("; ");
}
