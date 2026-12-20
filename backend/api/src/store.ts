import crypto from "node:crypto";
import type { PrismaClient } from "@prisma/client";

export type AgeMode = "TODDLER_2_4" | "EXPLORER_5_8";
export type AppLanguage = "VI" | "EN" | "BILINGUAL";
export type Visibility = "PRIVATE" | "PENDING_REVIEW" | "APPROVED" | "REJECTED";
export type ReactionType = "LIKE" | "AWESOME" | "CREATIVE" | "LOVE";

export interface ParentRecord {
  id: string;
  email: string;
  passwordHash: string;
  displayName: string;
  consentVerifiedAt: Date;
  createdAt: Date;
}

export interface ChildRecord {
  id: string;
  parentId: string;
  nickname: string;
  avatarEmoji: string;
  avatarBgHex: string;
  ageMode: AgeMode;
  preferredLang: AppLanguage;
  createdAt: Date;
}

export interface ArtworkRecord {
  id: string;
  childId: string;
  pageId: string;
  titleVi: string;
  titleEn: string;
  compositePath: string;
  fillPath: string | null;
  overlayPath: string | null;
  visibility: Visibility;
  likesCount: number;
  cheersCount: number;
  createdAt: Date;
  updatedAt: Date;
}

export interface ShowcaseItem extends ArtworkRecord {
  parentId: string;
  childNickname: string;
  childAvatarEmoji: string;
  childAvatarBgHex: string;
  viewerLiked: boolean;
}

export interface DeletionLogRecord {
  id: string;
  parentEmail: string;
  status: string;
  source: string;
  requestedAt: Date;
  completedAt: Date | null;
}

export interface BackendStore {
  findParentByEmail(email: string): Promise<ParentRecord | null>;
  findParentById(id: string): Promise<ParentRecord | null>;
  createParent(input: { email: string; passwordHash: string; displayName: string }): Promise<ParentRecord>;
  deleteParentCascade(parentId: string, source: string): Promise<DeletionLogRecord | null>;
  logDeletionRequest(email: string, status: string, source: string): Promise<DeletionLogRecord>;
  listDeletionRequests(): Promise<DeletionLogRecord[]>;
  completeDeletionRequest(id: string): Promise<{ log: DeletionLogRecord; deletedParentId: string | null } | null>;

  listChildren(parentId: string): Promise<ChildRecord[]>;
  findChildById(childId: string): Promise<ChildRecord | null>;
  createChild(input: {
    parentId: string;
    nickname: string;
    avatarEmoji: string;
    avatarBgHex: string;
    ageMode: AgeMode;
    preferredLang: AppLanguage;
  }): Promise<ChildRecord>;
  deleteChild(parentId: string, childId: string): Promise<string[]>;

  createArtwork(input: {
    id: string;
    childId: string;
    pageId: string;
    titleVi: string;
    titleEn: string;
    compositePath: string;
    fillPath: string | null;
    overlayPath: string | null;
  }): Promise<ArtworkRecord>;
  listParentArtworks(parentId: string): Promise<ArtworkRecord[]>;
  findArtworkOwner(artworkId: string): Promise<{ artwork: ArtworkRecord; parentId: string } | null>;
  updateArtworkVisibility(artworkId: string, visibility: Visibility): Promise<ArtworkRecord | null>;
  deleteArtwork(artworkId: string): Promise<void>;

  listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerParentId?: string }): Promise<ShowcaseItem[]>;
  toggleOrAddReaction(
    artworkId: string,
    parentId: string,
    reactionType: ReactionType
  ): Promise<{ liked: boolean; likesCount: number; cheersCount: number } | null>;

  listModerationQueue(visibility?: Visibility): Promise<ShowcaseItem[]>;
  getStats(): Promise<{
    parentsCount: number;
    childrenCount: number;
    artworksCount: number;
    pendingReviewCount: number;
    approvedCount: number;
  }>;
}

export class PrismaBackendStore implements BackendStore {
  constructor(private readonly prisma: PrismaClient) {}

  findParentByEmail(email: string) {
    return this.prisma.parent.findUnique({ where: { email: email.toLowerCase() } });
  }

  findParentById(id: string) {
    return this.prisma.parent.findUnique({ where: { id } });
  }

  createParent(input: { email: string; passwordHash: string; displayName: string }) {
    return this.prisma.parent.create({
      data: {
        email: input.email.toLowerCase(),
        passwordHash: input.passwordHash,
        displayName: input.displayName,
        consentVerifiedAt: new Date()
      }
    });
  }

  async deleteParentCascade(parentId: string, source: string) {
    const parent = await this.prisma.parent.findUnique({ where: { id: parentId } });
    if (!parent) return null;
    const now = new Date();
    const [, log] = await this.prisma.$transaction([
      this.prisma.parent.delete({ where: { id: parentId } }),
      this.prisma.deletionRequest.create({
        data: {
          parentEmail: parent.email,
          status: "COMPLETED",
          source,
          completedAt: now
        }
      })
    ]);
    return log;
  }

  logDeletionRequest(email: string, status: string, source: string) {
    return this.prisma.deletionRequest.create({
      data: {
        parentEmail: email.toLowerCase(),
        status,
        source,
        completedAt: status === "COMPLETED" ? new Date() : null
      }
    });
  }

  listDeletionRequests() {
    return this.prisma.deletionRequest.findMany({
      orderBy: { requestedAt: "desc" },
      take: 100
    });
  }

  async completeDeletionRequest(id: string) {
    const req = await this.prisma.deletionRequest.findUnique({ where: { id } });
    if (!req) return null;
    const parent = await this.prisma.parent.findUnique({ where: { email: req.parentEmail } });
    const now = new Date();
    if (parent) {
      await this.prisma.$transaction([
        this.prisma.parent.delete({ where: { id: parent.id } }),
        this.prisma.deletionRequest.update({
          where: { id },
          data: { status: "COMPLETED", completedAt: now }
        })
      ]);
      const updated = await this.prisma.deletionRequest.findUnique({ where: { id } });
      return updated ? { log: updated, deletedParentId: parent.id } : null;
    }
    const updated = await this.prisma.deletionRequest.update({
      where: { id },
      data: { status: "COMPLETED", completedAt: now }
    });
    return { log: updated, deletedParentId: null };
  }

  listChildren(parentId: string) {
    return this.prisma.childProfile.findMany({
      where: { parentId },
      orderBy: { createdAt: "asc" }
    });
  }

  findChildById(childId: string) {
    return this.prisma.childProfile.findUnique({ where: { id: childId } });
  }

  createChild(input: {
    parentId: string;
    nickname: string;
    avatarEmoji: string;
    avatarBgHex: string;
    ageMode: AgeMode;
    preferredLang: AppLanguage;
  }) {
    return this.prisma.childProfile.create({ data: input });
  }

  async deleteChild(parentId: string, childId: string): Promise<string[]> {
    const child = await this.prisma.childProfile.findFirst({
      where: { id: childId, parentId },
      include: { artworks: { select: { id: true } } }
    });
    if (!child) return [];
    const artworkIds = child.artworks.map((a) => a.id);
    await this.prisma.childProfile.delete({ where: { id: childId } });
    return artworkIds;
  }

  createArtwork(input: {
    id: string;
    childId: string;
    pageId: string;
    titleVi: string;
    titleEn: string;
    compositePath: string;
    fillPath: string | null;
    overlayPath: string | null;
  }) {
    return this.prisma.artwork.create({ data: input });
  }

  listParentArtworks(parentId: string) {
    return this.prisma.artwork.findMany({
      where: { child: { parentId } },
      orderBy: { updatedAt: "desc" }
    });
  }

  async findArtworkOwner(artworkId: string) {
    const found = await this.prisma.artwork.findUnique({
      where: { id: artworkId },
      include: { child: { select: { parentId: true } } }
    });
    if (!found) return null;
    const { child, ...artwork } = found;
    return { artwork, parentId: child.parentId };
  }

  async updateArtworkVisibility(artworkId: string, visibility: Visibility) {
    return this.prisma.artwork.update({
      where: { id: artworkId },
      data: { visibility }
    });
  }

  async deleteArtwork(artworkId: string) {
    await this.prisma.artwork.delete({ where: { id: artworkId } });
  }

  async listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerParentId?: string }): Promise<ShowcaseItem[]> {
    const rows = await this.prisma.artwork.findMany({
      where: {
        visibility: "APPROVED",
        ...(params.pageId ? { pageId: params.pageId } : {})
      },
      include: {
        child: {
          select: {
            parentId: true,
            nickname: true,
            avatarEmoji: true,
            avatarBgHex: true
          }
        },
        reactions: params.viewerParentId
          ? { where: { parentId: params.viewerParentId, reactionType: "LIKE" }, select: { id: true } }
          : false
      },
      orderBy:
        params.sort === "popular"
          ? [{ likesCount: "desc" }, { createdAt: "desc" }]
          : [{ createdAt: "desc" }],
      take: 60
    });

    return rows.map(({ child, reactions, ...art }) => ({
      ...art,
      parentId: child.parentId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: Array.isArray(reactions) && reactions.length > 0
    }));
  }

  async toggleOrAddReaction(artworkId: string, parentId: string, reactionType: ReactionType) {
    return this.prisma.$transaction(async (tx) => {
      const artwork = await tx.artwork.findUnique({ where: { id: artworkId } });
      if (!artwork || artwork.visibility !== "APPROVED") return null;

      const existing = await tx.artworkReaction.findUnique({
        where: { artworkId_parentId_reactionType: { artworkId, parentId, reactionType } }
      });

      if (reactionType === "LIKE") {
        if (existing) {
          await tx.artworkReaction.delete({ where: { id: existing.id } });
          const updated = await tx.artwork.update({
            where: { id: artworkId },
            data: { likesCount: { decrement: 1 } }
          });
          return { liked: false, likesCount: Math.max(0, updated.likesCount), cheersCount: updated.cheersCount };
        } else {
          await tx.artworkReaction.create({ data: { artworkId, parentId, reactionType } });
          const updated = await tx.artwork.update({
            where: { id: artworkId },
            data: { likesCount: { increment: 1 } }
          });
          return { liked: true, likesCount: updated.likesCount, cheersCount: updated.cheersCount };
        }
      } else {
        if (!existing) {
          await tx.artworkReaction.create({ data: { artworkId, parentId, reactionType } });
          const updated = await tx.artwork.update({
            where: { id: artworkId },
            data: { cheersCount: { increment: 1 } }
          });
          return { liked: true, likesCount: updated.likesCount, cheersCount: updated.cheersCount };
        }
        return { liked: true, likesCount: artwork.likesCount, cheersCount: artwork.cheersCount };
      }
    });
  }

  async listModerationQueue(visibility?: Visibility): Promise<ShowcaseItem[]> {
    const rows = await this.prisma.artwork.findMany({
      where: visibility ? { visibility } : {},
      include: {
        child: {
          select: {
            parentId: true,
            nickname: true,
            avatarEmoji: true,
            avatarBgHex: true
          }
        }
      },
      orderBy: [{ createdAt: "desc" }],
      take: 100
    });

    return rows.map(({ child, ...art }) => ({
      ...art,
      parentId: child.parentId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: false
    }));
  }

  async getStats() {
    const [parentsCount, childrenCount, artworksCount, pendingReviewCount, approvedCount] = await Promise.all([
      this.prisma.parent.count(),
      this.prisma.childProfile.count(),
      this.prisma.artwork.count(),
      this.prisma.artwork.count({ where: { visibility: "PENDING_REVIEW" } }),
      this.prisma.artwork.count({ where: { visibility: "APPROVED" } })
    ]);
    return { parentsCount, childrenCount, artworksCount, pendingReviewCount, approvedCount };
  }
}

/**
 * Clean in-memory store mirroring Prisma behavior for fast integration testing without requiring a live Postgres instance.
 */
export class InMemoryBackendStore implements BackendStore {
  private parents = new Map<string, ParentRecord>();
  private children = new Map<string, ChildRecord>();
  private artworks = new Map<string, ArtworkRecord>();
  private reactions = new Set<string>();
  private deletionLogs: DeletionLogRecord[] = [];

  async findParentByEmail(email: string) {
    const lower = email.toLowerCase();
    for (const p of this.parents.values()) {
      if (p.email === lower) return p;
    }
    return null;
  }

  async findParentById(id: string) {
    return this.parents.get(id) ?? null;
  }

  async createParent(input: { email: string; passwordHash: string; displayName: string }) {
    const now = new Date();
    const rec: ParentRecord = {
      id: crypto.randomUUID(),
      email: input.email.toLowerCase(),
      passwordHash: input.passwordHash,
      displayName: input.displayName,
      consentVerifiedAt: now,
      createdAt: now
    };
    this.parents.set(rec.id, rec);
    return rec;
  }

  async deleteParentCascade(parentId: string, source: string) {
    const parent = this.parents.get(parentId);
    if (!parent) return null;

    const childIds = [...this.children.values()].filter((c) => c.parentId === parentId).map((c) => c.id);
    for (const cid of childIds) this.children.delete(cid);

    const artIds = [...this.artworks.values()].filter((a) => childIds.includes(a.childId)).map((a) => a.id);
    for (const aid of artIds) this.artworks.delete(aid);

    for (const key of [...this.reactions]) {
      const [aid, pid] = key.split(":");
      if (pid === parentId || artIds.includes(aid)) this.reactions.delete(key);
    }

    this.parents.delete(parentId);
    return this.logDeletionRequest(parent.email, "COMPLETED", source);
  }

  async logDeletionRequest(email: string, status: string, source: string) {
    const now = new Date();
    const log: DeletionLogRecord = {
      id: crypto.randomUUID(),
      parentEmail: email.toLowerCase(),
      status,
      source,
      requestedAt: now,
      completedAt: status === "COMPLETED" ? now : null
    };
    this.deletionLogs.push(log);
    return log;
  }

  async listDeletionRequests() {
    return [...this.deletionLogs].sort(
      (a, b) => b.requestedAt.getTime() - a.requestedAt.getTime()
    );
  }

  async completeDeletionRequest(id: string) {
    const idx = this.deletionLogs.findIndex((d) => d.id === id);
    if (idx === -1) return null;
    const target = this.deletionLogs[idx];
    const parent = await this.findParentByEmail(target.parentEmail);
    let deletedParentId: string | null = null;
    if (parent) {
      deletedParentId = parent.id;
      const childIds = [...this.children.values()].filter((c) => c.parentId === parent.id).map((c) => c.id);
      for (const cid of childIds) this.children.delete(cid);
      const artIds = [...this.artworks.values()].filter((a) => childIds.includes(a.childId)).map((a) => a.id);
      for (const aid of artIds) this.artworks.delete(aid);
      this.parents.delete(parent.id);
    }
    const updated: DeletionLogRecord = {
      ...target,
      status: "COMPLETED",
      completedAt: new Date()
    };
    this.deletionLogs[idx] = updated;
    return { log: updated, deletedParentId };
  }

  async listChildren(parentId: string) {
    return [...this.children.values()].filter((c) => c.parentId === parentId);
  }

  async findChildById(childId: string) {
    return this.children.get(childId) ?? null;
  }

  async createChild(input: {
    parentId: string;
    nickname: string;
    avatarEmoji: string;
    avatarBgHex: string;
    ageMode: AgeMode;
    preferredLang: AppLanguage;
  }) {
    const rec: ChildRecord = {
      id: crypto.randomUUID(),
      ...input,
      createdAt: new Date()
    };
    this.children.set(rec.id, rec);
    return rec;
  }

  async deleteChild(parentId: string, childId: string) {
    const child = this.children.get(childId);
    if (!child || child.parentId !== parentId) return [];
    const artIds = [...this.artworks.values()].filter((a) => a.childId === childId).map((a) => a.id);
    artIds.forEach((id) => this.artworks.delete(id));
    this.children.delete(childId);
    return artIds;
  }

  async createArtwork(input: {
    id: string;
    childId: string;
    pageId: string;
    titleVi: string;
    titleEn: string;
    compositePath: string;
    fillPath: string | null;
    overlayPath: string | null;
  }) {
    const now = new Date();
    const rec: ArtworkRecord = {
      ...input,
      visibility: "PRIVATE",
      likesCount: 0,
      cheersCount: 0,
      createdAt: now,
      updatedAt: now
    };
    this.artworks.set(rec.id, rec);
    return rec;
  }

  async listParentArtworks(parentId: string) {
    const childIds = new Set([...this.children.values()].filter((c) => c.parentId === parentId).map((c) => c.id));
    return [...this.artworks.values()]
      .filter((a) => childIds.has(a.childId))
      .sort((a, b) => b.updatedAt.getTime() - a.updatedAt.getTime());
  }

  async findArtworkOwner(artworkId: string) {
    const artwork = this.artworks.get(artworkId);
    if (!artwork) return null;
    const child = this.children.get(artwork.childId);
    if (!child) return null;
    return { artwork, parentId: child.parentId };
  }

  async updateArtworkVisibility(artworkId: string, visibility: Visibility) {
    const art = this.artworks.get(artworkId);
    if (!art) return null;
    const updated = { ...art, visibility, updatedAt: new Date() };
    this.artworks.set(artworkId, updated);
    return updated;
  }

  async deleteArtwork(artworkId: string) {
    this.artworks.delete(artworkId);
  }

  private toShowcaseItem(art: ArtworkRecord, viewerParentId?: string): ShowcaseItem | null {
    const child = this.children.get(art.childId);
    if (!child) return null;
    return {
      ...art,
      parentId: child.parentId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: viewerParentId ? this.reactions.has(`${art.id}:${viewerParentId}:LIKE`) : false
    };
  }

  async listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerParentId?: string }) {
    const list = [...this.artworks.values()]
      .filter((a) => a.visibility === "APPROVED" && (!params.pageId || a.pageId === params.pageId))
      .map((a) => this.toShowcaseItem(a, params.viewerParentId))
      .filter((x): x is ShowcaseItem => x !== null);

    return list.sort((a, b) => {
      if (params.sort === "popular" && b.likesCount !== a.likesCount) {
        return b.likesCount - a.likesCount;
      }
      return b.createdAt.getTime() - a.createdAt.getTime();
    });
  }

  async toggleOrAddReaction(artworkId: string, parentId: string, reactionType: ReactionType) {
    const art = this.artworks.get(artworkId);
    if (!art || art.visibility !== "APPROVED") return null;
    const key = `${artworkId}:${parentId}:${reactionType}`;
    const exists = this.reactions.has(key);

    if (reactionType === "LIKE") {
      if (exists) {
        this.reactions.delete(key);
        art.likesCount = Math.max(0, art.likesCount - 1);
        return { liked: false, likesCount: art.likesCount, cheersCount: art.cheersCount };
      } else {
        this.reactions.add(key);
        art.likesCount += 1;
        return { liked: true, likesCount: art.likesCount, cheersCount: art.cheersCount };
      }
    } else {
      if (!exists) {
        this.reactions.add(key);
        art.cheersCount += 1;
      }
      return { liked: true, likesCount: art.likesCount, cheersCount: art.cheersCount };
    }
  }

  async listModerationQueue(visibility?: Visibility) {
    return [...this.artworks.values()]
      .filter((a) => !visibility || a.visibility === visibility)
      .sort((a, b) => b.createdAt.getTime() - a.createdAt.getTime())
      .map((a) => this.toShowcaseItem(a))
      .filter((x): x is ShowcaseItem => x !== null);
  }

  async getStats() {
    const arts = [...this.artworks.values()];
    return {
      parentsCount: this.parents.size,
      childrenCount: this.children.size,
      artworksCount: arts.length,
      pendingReviewCount: arts.filter((a) => a.visibility === "PENDING_REVIEW").length,
      approvedCount: arts.filter((a) => a.visibility === "APPROVED").length
    };
  }
}
