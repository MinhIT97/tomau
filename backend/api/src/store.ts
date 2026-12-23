import crypto from "node:crypto";
import type { PrismaClient } from "@prisma/client";

export type AgeMode = "TODDLER_2_4" | "EXPLORER_5_8";
export type AppLanguage = "VI" | "EN" | "BILINGUAL";
export type Visibility = "PRIVATE" | "PENDING_REVIEW" | "APPROVED" | "REJECTED";
export type ReactionType = "LIKE" | "AWESOME" | "CREATIVE" | "LOVE";

export interface FamilyRecord {
  id: string;
  syncCodeHash: string;
  createdAt: Date;
}

export interface ChildRecord {
  id: string;
  familyId: string;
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
  familyId: string;
  childNickname: string;
  childAvatarEmoji: string;
  childAvatarBgHex: string;
  viewerLiked: boolean;
}

export interface BackendStore {
  findFamilyBySyncHash(syncCodeHash: string): Promise<FamilyRecord | null>;
  findFamilyById(id: string): Promise<FamilyRecord | null>;
  createFamily(syncCodeHash: string): Promise<FamilyRecord>;
  deleteFamilyCascade(familyId: string): Promise<boolean>;

  listChildren(familyId: string): Promise<ChildRecord[]>;
  findChildById(childId: string): Promise<ChildRecord | null>;
  createChild(input: {
    familyId: string;
    nickname: string;
    avatarEmoji: string;
    avatarBgHex: string;
    ageMode: AgeMode;
    preferredLang: AppLanguage;
  }): Promise<ChildRecord>;
  deleteChild(familyId: string, childId: string): Promise<string[]>;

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
  listFamilyArtworks(familyId: string): Promise<ArtworkRecord[]>;
  findArtworkOwner(artworkId: string): Promise<{ artwork: ArtworkRecord; familyId: string } | null>;
  updateArtworkVisibility(artworkId: string, visibility: Visibility): Promise<ArtworkRecord | null>;
  deleteArtwork(artworkId: string): Promise<void>;

  listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerFamilyId?: string }): Promise<ShowcaseItem[]>;
  toggleOrAddReaction(
    artworkId: string,
    familyId: string,
    reactionType: ReactionType
  ): Promise<{ liked: boolean; likesCount: number; cheersCount: number } | null>;

  listModerationQueue(visibility?: Visibility): Promise<ShowcaseItem[]>;
  getStats(): Promise<{
    familiesCount: number;
    childrenCount: number;
    artworksCount: number;
    pendingReviewCount: number;
    approvedCount: number;
  }>;
}

export class PrismaBackendStore implements BackendStore {
  constructor(private readonly prisma: PrismaClient) {}

  findFamilyBySyncHash(syncCodeHash: string) {
    return this.prisma.familySpace.findUnique({ where: { syncCodeHash } });
  }

  findFamilyById(id: string) {
    return this.prisma.familySpace.findUnique({ where: { id } });
  }

  createFamily(syncCodeHash: string) {
    return this.prisma.familySpace.create({ data: { syncCodeHash } });
  }

  async deleteFamilyCascade(familyId: string) {
    const existing = await this.prisma.familySpace.findUnique({ where: { id: familyId } });
    if (!existing) return false;
    await this.prisma.familySpace.delete({ where: { id: familyId } });
    return true;
  }

  listChildren(familyId: string) {
    return this.prisma.childProfile.findMany({
      where: { familyId },
      orderBy: { createdAt: "asc" }
    });
  }

  findChildById(childId: string) {
    return this.prisma.childProfile.findUnique({ where: { id: childId } });
  }

  createChild(input: {
    familyId: string;
    nickname: string;
    avatarEmoji: string;
    avatarBgHex: string;
    ageMode: AgeMode;
    preferredLang: AppLanguage;
  }) {
    return this.prisma.childProfile.create({ data: input });
  }

  async deleteChild(familyId: string, childId: string): Promise<string[]> {
    const child = await this.prisma.childProfile.findFirst({
      where: { id: childId, familyId },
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

  listFamilyArtworks(familyId: string) {
    return this.prisma.artwork.findMany({
      where: { child: { familyId } },
      orderBy: { updatedAt: "desc" }
    });
  }

  async findArtworkOwner(artworkId: string) {
    const found = await this.prisma.artwork.findUnique({
      where: { id: artworkId },
      include: { child: { select: { familyId: true } } }
    });
    if (!found) return null;
    const { child, ...artwork } = found;
    return { artwork, familyId: child.familyId };
  }

  async updateArtworkVisibility(artworkId: string, visibility: Visibility) {
    try {
      return await this.prisma.artwork.update({
        where: { id: artworkId },
        data: { visibility }
      });
    } catch (err) {
      if ((err as { code?: string }).code === "P2025") return null;
      throw err;
    }
  }

  async deleteArtwork(artworkId: string) {
    try {
      await this.prisma.artwork.delete({ where: { id: artworkId } });
    } catch (err) {
      if ((err as { code?: string }).code !== "P2025") throw err;
    }
  }

  async listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerFamilyId?: string }): Promise<ShowcaseItem[]> {
    const rows = await this.prisma.artwork.findMany({
      where: {
        visibility: "APPROVED",
        ...(params.pageId ? { pageId: params.pageId } : {})
      },
      include: {
        child: {
          select: {
            familyId: true,
            nickname: true,
            avatarEmoji: true,
            avatarBgHex: true
          }
        },
        reactions: params.viewerFamilyId
          ? { where: { familyId: params.viewerFamilyId, reactionType: "LIKE" }, select: { id: true } }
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
      familyId: child.familyId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: Array.isArray(reactions) && reactions.length > 0
    }));
  }

  async toggleOrAddReaction(artworkId: string, familyId: string, reactionType: ReactionType) {
    return this.prisma.$transaction(async (tx) => {
      const artwork = await tx.artwork.findUnique({ where: { id: artworkId } });
      if (!artwork || artwork.visibility !== "APPROVED") return null;

      const existing = await tx.artworkReaction.findUnique({
        where: { artworkId_familyId_reactionType: { artworkId, familyId, reactionType } }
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
          await tx.artworkReaction.create({ data: { artworkId, familyId, reactionType } });
          const updated = await tx.artwork.update({
            where: { id: artworkId },
            data: { likesCount: { increment: 1 } }
          });
          return { liked: true, likesCount: updated.likesCount, cheersCount: updated.cheersCount };
        }
      } else {
        if (!existing) {
          await tx.artworkReaction.create({ data: { artworkId, familyId, reactionType } });
          const updated = await tx.artwork.update({
            where: { id: artworkId },
            data: { cheersCount: { increment: 1 } }
          });
          const hasLike = await tx.artworkReaction.findUnique({
            where: { artworkId_familyId_reactionType: { artworkId, familyId, reactionType: "LIKE" } }
          });
          return { liked: Boolean(hasLike), likesCount: updated.likesCount, cheersCount: updated.cheersCount };
        }
        const hasLike = await tx.artworkReaction.findUnique({
          where: { artworkId_familyId_reactionType: { artworkId, familyId, reactionType: "LIKE" } }
        });
        return { liked: Boolean(hasLike), likesCount: artwork.likesCount, cheersCount: artwork.cheersCount };
      }
    });
  }

  async listModerationQueue(visibility?: Visibility): Promise<ShowcaseItem[]> {
    const allowedVis: Visibility[] = ["PENDING_REVIEW", "APPROVED", "REJECTED"];
    const whereClause =
      visibility && allowedVis.includes(visibility)
        ? { visibility }
        : { visibility: { in: allowedVis } };

    const rows = await this.prisma.artwork.findMany({
      where: whereClause,
      include: {
        child: {
          select: {
            familyId: true,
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
      familyId: child.familyId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: false
    }));
  }

  async getStats() {
    const [familiesCount, childrenCount, artworksCount, pendingReviewCount, approvedCount] = await Promise.all([
      this.prisma.familySpace.count(),
      this.prisma.childProfile.count(),
      this.prisma.artwork.count(),
      this.prisma.artwork.count({ where: { visibility: "PENDING_REVIEW" } }),
      this.prisma.artwork.count({ where: { visibility: "APPROVED" } })
    ]);
    return { familiesCount, childrenCount, artworksCount, pendingReviewCount, approvedCount };
  }
}

export class InMemoryBackendStore implements BackendStore {
  private families = new Map<string, FamilyRecord>();
  private children = new Map<string, ChildRecord>();
  private artworks = new Map<string, ArtworkRecord>();
  private reactions = new Set<string>();

  async findFamilyBySyncHash(syncCodeHash: string) {
    for (const f of this.families.values()) {
      if (f.syncCodeHash === syncCodeHash) return f;
    }
    return null;
  }

  async findFamilyById(id: string) {
    return this.families.get(id) ?? null;
  }

  async createFamily(syncCodeHash: string) {
    const rec: FamilyRecord = {
      id: crypto.randomUUID(),
      syncCodeHash,
      createdAt: new Date()
    };
    this.families.set(rec.id, rec);
    return rec;
  }

  async deleteFamilyCascade(familyId: string) {
    if (!this.families.has(familyId)) return false;
    const childIds = [...this.children.values()].filter((c) => c.familyId === familyId).map((c) => c.id);
    for (const cid of childIds) this.children.delete(cid);
    const artIds = [...this.artworks.values()].filter((a) => childIds.includes(a.childId)).map((a) => a.id);
    for (const aid of artIds) this.artworks.delete(aid);
    for (const key of [...this.reactions]) {
      const [aid, fid] = key.split(":");
      if (fid === familyId || artIds.includes(aid)) this.reactions.delete(key);
    }
    this.families.delete(familyId);
    return true;
  }

  async listChildren(familyId: string) {
    return [...this.children.values()].filter((c) => c.familyId === familyId);
  }

  async findChildById(childId: string) {
    return this.children.get(childId) ?? null;
  }

  async createChild(input: {
    familyId: string;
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

  async deleteChild(familyId: string, childId: string) {
    const child = this.children.get(childId);
    if (!child || child.familyId !== familyId) return [];
    const artIds = [...this.artworks.values()].filter((a) => a.childId === childId).map((a) => a.id);
    artIds.forEach((id) => this.artworks.delete(id));
    for (const key of [...this.reactions]) {
      const [aid] = key.split(":");
      if (artIds.includes(aid)) this.reactions.delete(key);
    }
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

  async listFamilyArtworks(familyId: string) {
    const childIds = new Set([...this.children.values()].filter((c) => c.familyId === familyId).map((c) => c.id));
    return [...this.artworks.values()]
      .filter((a) => childIds.has(a.childId))
      .sort((a, b) => b.updatedAt.getTime() - a.updatedAt.getTime());
  }

  async findArtworkOwner(artworkId: string) {
    const artwork = this.artworks.get(artworkId);
    if (!artwork) return null;
    const child = this.children.get(artwork.childId);
    if (!child) return null;
    return { artwork, familyId: child.familyId };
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

  private toShowcaseItem(art: ArtworkRecord, viewerFamilyId?: string): ShowcaseItem | null {
    const child = this.children.get(art.childId);
    if (!child) return null;
    return {
      ...art,
      familyId: child.familyId,
      childNickname: child.nickname,
      childAvatarEmoji: child.avatarEmoji,
      childAvatarBgHex: child.avatarBgHex,
      viewerLiked: viewerFamilyId ? this.reactions.has(`${art.id}:${viewerFamilyId}:LIKE`) : false
    };
  }

  async listShowcase(params: { pageId?: string; sort: "popular" | "recent"; viewerFamilyId?: string }) {
    const list = [...this.artworks.values()]
      .filter((a) => a.visibility === "APPROVED" && (!params.pageId || a.pageId === params.pageId))
      .map((a) => this.toShowcaseItem(a, params.viewerFamilyId))
      .filter((x): x is ShowcaseItem => x !== null);

    return list.sort((a, b) => {
      if (params.sort === "popular" && b.likesCount !== a.likesCount) {
        return b.likesCount - a.likesCount;
      }
      return b.createdAt.getTime() - a.createdAt.getTime();
    });
  }

  async toggleOrAddReaction(artworkId: string, familyId: string, reactionType: ReactionType) {
    const art = this.artworks.get(artworkId);
    if (!art || art.visibility !== "APPROVED") return null;
    const key = `${artworkId}:${familyId}:${reactionType}`;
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
      const hasLike = this.reactions.has(`${artworkId}:${familyId}:LIKE`);
      return { liked: hasLike, likesCount: art.likesCount, cheersCount: art.cheersCount };
    }
  }

  async listModerationQueue(visibility?: Visibility) {
    const allowedVis: Visibility[] = ["PENDING_REVIEW", "APPROVED", "REJECTED"];
    return [...this.artworks.values()]
      .filter((a) => (visibility ? allowedVis.includes(visibility) && a.visibility === visibility : allowedVis.includes(a.visibility)))
      .sort((a, b) => b.createdAt.getTime() - a.createdAt.getTime())
      .map((a) => this.toShowcaseItem(a))
      .filter((x): x is ShowcaseItem => x !== null);
  }

  async getStats() {
    const arts = [...this.artworks.values()];
    return {
      familiesCount: this.families.size,
      childrenCount: this.children.size,
      artworksCount: arts.length,
      pendingReviewCount: arts.filter((a) => a.visibility === "PENDING_REVIEW").length,
      approvedCount: arts.filter((a) => a.visibility === "APPROVED").length
    };
  }
}
