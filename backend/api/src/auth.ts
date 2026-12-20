import crypto from "node:crypto";
import jwt from "jsonwebtoken";

export interface FamilyTokenPayload {
  sub: string;
}

const SYNC_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export function generateAnonymousSyncCode(): string {
  const randomGroup = (len: number) => {
    const bytes = crypto.randomBytes(len);
    let out = "";
    for (let i = 0; i < len; i++) {
      out += SYNC_ALPHABET[bytes[i] % SYNC_ALPHABET.length];
    }
    return out;
  };
  return `TOMAU-${randomGroup(4)}-${randomGroup(4)}`;
}

export function normalizeSyncCode(code: string): string {
  return code.trim().toUpperCase();
}

export function hashSyncCode(code: string): string {
  return crypto.createHash("sha256").update(normalizeSyncCode(code)).digest("hex");
}

export function signFamilyToken(familyId: string, secret: string): string {
  return jwt.sign({ sub: familyId }, secret, { expiresIn: "90d" });
}

export function verifyFamilyToken(token: string, secret: string): FamilyTokenPayload | null {
  try {
    const decoded = jwt.verify(token, secret);
    if (typeof decoded === "object" && decoded !== null && typeof decoded.sub === "string") {
      return { sub: decoded.sub };
    }
    return null;
  } catch {
    return null;
  }
}

export function isValidAdminKey(provided: string | undefined, expected: string): boolean {
  if (!provided || !expected) return false;
  const a = Buffer.from(provided);
  const b = Buffer.from(expected);
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}
