import fs from "node:fs/promises";
import path from "node:path";

const PNG_MAGIC = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
const SAFE_ID_REGEX = /^[a-zA-Z0-9_-]{4,64}$/;

export function isPngBuffer(buf: Buffer): boolean {
  return buf.length >= 8 && buf.subarray(0, 8).equals(PNG_MAGIC);
}

function assertSafeSegment(segment: string): void {
  if (!SAFE_ID_REGEX.test(segment)) {
    throw new Error(`Unsafe path segment: ${segment}`);
  }
}

export class LocalArtworkStorage {
  constructor(private readonly rootDir: string) {}

  async ensureRoot(): Promise<void> {
    await fs.mkdir(this.rootDir, { recursive: true });
  }

  /**
   * Saves a validated PNG under `<rootDir>/<parentId>/<artworkId>/<slot>.png`
   * and returns the clean relative URL path (`<parentId>/<artworkId>/<slot>.png`).
   */
  async savePng(
    parentId: string,
    artworkId: string,
    slot: "composite" | "fill" | "overlay",
    buffer: Buffer
  ): Promise<string> {
    assertSafeSegment(parentId);
    assertSafeSegment(artworkId);
    if (!isPngBuffer(buffer)) {
      throw new Error("Only valid PNG files are allowed");
    }

    const relPath = `${parentId}/${artworkId}/${slot}.png`;
    const fullPath = path.resolve(this.rootDir, parentId, artworkId, `${slot}.png`);
    if (!fullPath.startsWith(path.resolve(this.rootDir) + path.sep)) {
      throw new Error("Path traversal blocked");
    }

    await fs.mkdir(path.dirname(fullPath), { recursive: true });
    await fs.writeFile(fullPath, buffer);
    return relPath;
  }

  async readPng(
    parentId: string,
    artworkId: string,
    slot: "composite" | "fill" | "overlay"
  ): Promise<Buffer | null> {
    assertSafeSegment(parentId);
    assertSafeSegment(artworkId);
    const fullPath = path.resolve(this.rootDir, parentId, artworkId, `${slot}.png`);
    if (!fullPath.startsWith(path.resolve(this.rootDir) + path.sep)) {
      throw new Error("Path traversal blocked");
    }
    try {
      return await fs.readFile(fullPath);
    } catch (err) {
      if ((err as { code?: string }).code === "ENOENT") return null;
      throw err;
    }
  }

  async deleteArtworkFolder(parentId: string, artworkId: string): Promise<void> {
    assertSafeSegment(parentId);
    assertSafeSegment(artworkId);
    const dir = path.resolve(this.rootDir, parentId, artworkId);
    if (dir.startsWith(path.resolve(this.rootDir) + path.sep)) {
      await fs.rm(dir, { recursive: true, force: true });
    }
  }

  async deleteParentFolder(parentId: string): Promise<void> {
    assertSafeSegment(parentId);
    const dir = path.resolve(this.rootDir, parentId);
    if (dir.startsWith(path.resolve(this.rootDir) + path.sep)) {
      await fs.rm(dir, { recursive: true, force: true });
    }
  }
}
