package vn.tomau.kids.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.tomau.kids.data.AchievementBadge
import vn.tomau.kids.data.AchievementsRepository
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ArtworkFrame
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColorThemePack
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.StickerType
import vn.tomau.kids.data.UnlockStatus
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.data.secondary
import vn.tomau.kids.ui.theme.KidColors

private enum class AlbumTab(val labelVi: String, val labelEn: String) {
    SHOWCASE("🖼️ Trưng bày", "🖼️ Showcase"),
    BADGES("🏅 Huy hiệu", "🏅 Badges"),
    REWARDS("🎁 Đồ thưởng", "🎁 Rewards")
}

private data class MagicRewardItem(
    val id: String,
    val emoji: String,
    val categoryVi: String,
    val categoryEn: String,
    val titleVi: String,
    val titleEn: String,
    val unlocked: Boolean,
    val hintText: String,
    val accentColor: Color
)

@Composable
fun StickerAlbumScreen(
    settings: AppSettings,
    savedArtworks: List<SavedArtwork> = emptyList(),
    soundManager: SoundManager,
    onOpenUnlockedPage: (ColoringPage) -> Unit = {},
    onBack: () -> Unit
) {
    val lang = settings.language
    val totalStars = AchievementsRepository.totalStars(settings)
    val unlockedBadgesCount = settings.unlockedBadgeIds.size
    val totalBadges = AchievementsRepository.badges.size
    val unlockedRewardPagesCount = PageUnlockManager.unlockedRewardCount(settings)
    val totalRewardPagesCount = PageUnlockManager.totalRewardCount()
    val completedPagesCount = settings.completedPageIds.size
    val totalPagesCount = ColoringPagesRepository.pages.size

    var activeTab by remember { mutableStateOf(AlbumTab.SHOWCASE) }

    val latestByPageId = remember(savedArtworks) {
        savedArtworks.groupBy { it.pageId }.mapValues { (_, list) -> list.maxByOrNull { it.updatedAtMillis } }
    }
    val specialPages = remember { PageUnlockManager.specialPages() }
    val sortedMilestonePages = remember(
        settings.completedPageIds,
        settings.forceUnlockedPageIds,
        settings.unlockAllPages
    ) {
        PageUnlockManager.milestonePages().sortedBy { page ->
            if (PageUnlockManager.isUnlocked(page, settings)) 0 else 1
        }
    }
    val magicRewards = remember(
        settings.completedPageIds,
        settings.unlockedSpecialPageIds,
        settings.unlockAllPages,
        lang
    ) {
        buildMagicRewardItems(settings, lang)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF6DA), KidColors.PaperCream)
                )
            )
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(onClick = {
                    soundManager.playClick()
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = KidColors.InkSlate
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.primary("Thành Tích & Trưng Bày", "Trophy & Showcase"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                lang.secondary("Tranh đã mở khóa, huy hiệu & phần thưởng", "Unlocked art, badges & rewards")?.let { sub ->
                    Text(
                        text = sub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = KidColors.MutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Trophy & Unlock Hero Summary Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(2.dp, Color(0xFFF3CF6B), RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFB300)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lang.pick(
                                "$totalStars Sao · 🔑 ${settings.starKeys} Chìa Khóa",
                                "$totalStars Stars · 🔑 ${settings.starKeys} Star Keys"
                            ),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lang.pick(
                                "Theo dõi tranh đã mở, mảnh ghép Đặc biệt và huy hiệu của bé",
                                "Track unlocked pages, Special pieces, and earned rewards"
                            ),
                            fontSize = 11.sp,
                            color = KidColors.MutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlbumStatPill(
                        label = lang.primary("Đã mở khóa", "Unlocked"),
                        value = "$unlockedRewardPagesCount/$totalRewardPagesCount",
                        bgColor = Color(0xFFDFF7EC),
                        accentColor = Color(0xFF059669),
                        modifier = Modifier.weight(1f)
                    )
                    AlbumStatPill(
                        label = lang.primary("Tranh xong", "Completed"),
                        value = "$completedPagesCount/$totalPagesCount",
                        bgColor = KidColors.SoftMint,
                        accentColor = KidColors.Teal,
                        modifier = Modifier.weight(1f)
                    )
                    AlbumStatPill(
                        label = lang.primary("Huy hiệu", "Badges"),
                        value = "$unlockedBadgesCount/$totalBadges",
                        bgColor = KidColors.SoftLavender,
                        accentColor = KidColors.Grape,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clean 3-tab Switcher (Showcase / Badges / Rewards)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlbumTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) KidColors.InkSlate else Color.White,
                    shadowElevation = if (selected) 3.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            1.5.dp,
                            if (selected) KidColors.InkSlate else Color(0xFFE2D9C5),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            soundManager.playPop()
                            activeTab = tab
                        }
                ) {
                    Text(
                        text = lang.primary(tab.labelVi, tab.labelEn),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) Color.White else KidColors.InkSlate,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            AlbumTab.SHOWCASE -> {
                val specialUnlockedCount = specialPages.count { PageUnlockManager.isUnlocked(it, settings) }
                val milestoneUnlockedCount = sortedMilestonePages.count { PageUnlockManager.isUnlocked(it, settings) }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ThemeProgressTrackerCard(
                            settings = settings,
                            language = lang
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeaderRow(
                            title = lang.primary(
                                "👑 Bộ Sưu Tập Siêu Phẩm Đặc Biệt",
                                "👑 Special Masterpiece Showcase"
                            ),
                            countText = "$specialUnlockedCount/${specialPages.size}",
                            pillBg = Color(0xFFFFF3C4),
                            pillFg = Color(0xFFB45309)
                        )
                    }

                    items(specialPages, key = { "sp_${it.id}" }) { page ->
                        val status = PageUnlockManager.unlockStatus(page, settings)
                        val unlocked = status == UnlockStatus.Unlocked
                        ShowcasePageCard(
                            page = page,
                            savedArtwork = latestByPageId[page.id],
                            isCompleted = settings.completedPageIds.contains(page.id),
                            isSpecial = true,
                            unlockStatus = status,
                            language = lang,
                            onClick = {
                                if (unlocked) {
                                    soundManager.playCelebrate()
                                    onOpenUnlockedPage(page)
                                } else {
                                    soundManager.playPop()
                                    val pieces = (status as? UnlockStatus.SpecialPuzzle)?.piecesCollected ?: 0
                                    soundManager.speak(
                                        "${page.titleVi}. Đã có $pieces trên 3 mảnh ghép chủ đề ${page.category.labelVi}.",
                                        "${page.titleEn}. $pieces of 3 ${page.category.labelEn} pieces collected.",
                                        lang
                                    )
                                }
                            }
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeaderRow(
                            title = lang.primary(
                                "🔓 Tranh Nhiệm Vụ Đã Mở Khóa",
                                "🔓 Unlocked Milestone Pages"
                            ),
                            countText = "$milestoneUnlockedCount/${sortedMilestonePages.size}",
                            pillBg = Color(0xFFD1FAE5),
                            pillFg = Color(0xFF047857)
                        )
                    }

                    items(sortedMilestonePages, key = { "ms_${it.id}" }) { page ->
                        val status = PageUnlockManager.unlockStatus(page, settings)
                        val unlocked = status == UnlockStatus.Unlocked
                        ShowcasePageCard(
                            page = page,
                            savedArtwork = latestByPageId[page.id],
                            isCompleted = settings.completedPageIds.contains(page.id),
                            isSpecial = false,
                            unlockStatus = status,
                            language = lang,
                            onClick = {
                                if (unlocked) {
                                    soundManager.playClick()
                                    onOpenUnlockedPage(page)
                                } else if (status is UnlockStatus.NeedCategoryCompletions) {
                                    soundManager.playPop()
                                    soundManager.speak(
                                        "Tô ${status.requiredCount} tranh ${status.category.labelVi} để mở ${page.titleVi}.",
                                        "Finish ${status.requiredCount} ${status.category.labelEn} pages to unlock ${page.titleEn}.",
                                        lang
                                    )
                                }
                            }
                        )
                    }
                }
            }

            AlbumTab.BADGES -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(AchievementsRepository.badges, key = { it.id }) { badge ->
                        val unlocked = settings.unlockedBadgeIds.contains(badge.id)
                        val progress = AchievementsRepository.progressForBadge(badge, settings)
                        BadgeCard(
                            badge = badge,
                            unlocked = unlocked,
                            progress = progress,
                            language = lang,
                            onClick = {
                                if (unlocked) soundManager.playCelebrate() else soundManager.playPop()
                                soundManager.speak(
                                    "${badge.titleVi}. ${badge.descVi}",
                                    "${badge.titleEn}. ${badge.descEn}",
                                    lang
                                )
                            }
                        )
                    }
                }
            }

            AlbumTab.REWARDS -> {
                val unlockedItemsCount = magicRewards.count { it.unlocked }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeaderRow(
                            title = lang.primary(
                                "🎁 Cọ Vẽ, Bảng Màu & Khung Tranh Thưởng",
                                "🎁 Magic Brushes, Palettes & Frames"
                            ),
                            countText = "$unlockedItemsCount/${magicRewards.size}",
                            pillBg = KidColors.SoftLavender,
                            pillFg = KidColors.Grape
                        )
                    }
                    items(magicRewards, key = { it.id }) { item ->
                        MagicRewardCard(
                            item = item,
                            language = lang,
                            onClick = {
                                if (item.unlocked) soundManager.playCelebrate() else soundManager.playPop()
                                soundManager.speak(
                                    if (item.unlocked) "${item.titleVi} đã mở khóa!" else item.hintText,
                                    if (item.unlocked) "${item.titleEn} unlocked!" else item.hintText,
                                    lang
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    countText: String,
    pillBg: Color,
    pillFg: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = KidColors.InkSlate,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = pillBg
        ) {
            Text(
                text = countText,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = pillFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ThemeProgressTrackerCard(
    settings: AppSettings,
    language: AppLanguage
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, Color(0xFFE7DEC9), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = language.primary("📊 Theo Dõi Mở Khóa Theo Chủ Đề", "📊 Theme Unlock Tracker"),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate
            )
            Spacer(modifier = Modifier.height(10.dp))

            PageUnlockManager.themeCategories.forEachIndexed { idx, category ->
                val catPages = ColoringPagesRepository.pages.filter { it.category == category }
                val unlockedCount = catPages.count { PageUnlockManager.isUnlocked(it, settings) }
                val completedCount = catPages.count { settings.completedPageIds.contains(it.id) }
                val specialPage = catPages.firstOrNull { PageUnlockManager.isSpecialPage(it.id) }
                val specialUnlocked = specialPage != null && PageUnlockManager.isUnlocked(specialPage, settings)
                val pieces = PageUnlockManager.totalPiecesInCategory(category, settings).coerceAtMost(3)
                val catEmoji = when (category) {
                    PageCategory.ANIMALS -> "🐾"
                    PageCategory.VIETNAM -> "🇻🇳"
                    PageCategory.ZODIAC -> "🐉"
                    PageCategory.TET_DONG_HO -> "🏮"
                    PageCategory.VEHICLES -> "🚀"
                    PageCategory.NATURE -> "🌻"
                    PageCategory.LETTERS_NUMBERS -> "🔤"
                    else -> "🎨"
                }
                val barColor = when (category) {
                    PageCategory.ANIMALS -> Color(0xFFFB7185)
                    PageCategory.VIETNAM -> Color(0xFFF59E0B)
                    PageCategory.ZODIAC -> Color(0xFFEC4899)
                    PageCategory.TET_DONG_HO -> Color(0xFFE53935)
                    PageCategory.VEHICLES -> Color(0xFF3B82F6)
                    PageCategory.NATURE -> Color(0xFF10B981)
                    PageCategory.LETTERS_NUMBERS -> Color(0xFF8B5CF6)
                    else -> KidColors.Teal
                }
                val frac = (unlockedCount.toFloat() / catPages.size.coerceAtLeast(1)).coerceIn(0f, 1f)

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$catEmoji ${language.primary(category.labelVi, category.labelEn)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEFF6FF)
                        ) {
                            Text(
                                text = "$unlockedCount/${catPages.size} ${language.primary("mở", "open")} · $completedCount★",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (specialUnlocked) Color(0xFFFEF3C7) else Color(0xFFF3F4F6)
                        ) {
                            Text(
                                text = if (specialUnlocked) {
                                    language.primary("👑 Mở!", "👑 Open")
                                } else {
                                    "🧩 $pieces/3"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (specialUnlocked) Color(0xFFB45309) else KidColors.MutedInk,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFEDE8DC))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                    }
                    if (idx < PageUnlockManager.themeCategories.lastIndex) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowcasePageCard(
    page: ColoringPage,
    savedArtwork: SavedArtwork?,
    isCompleted: Boolean,
    isSpecial: Boolean,
    unlockStatus: UnlockStatus,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val thumbBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        savedArtwork?.thumbnailPath,
        savedArtwork?.updatedAtMillis
    ) {
        val path = savedArtwork?.thumbnailPath
        value = if (path != null) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }

    val isUnlocked = unlockStatus == UnlockStatus.Unlocked
    val borderColor = when {
        isSpecial && isUnlocked -> Color(0xFFFFB300)
        !isSpecial && isUnlocked -> Color(0xFF10B981)
        isSpecial -> Color(0xFFF3CF6B)
        else -> Color(0xFFE0D7C6)
    }
    val cardBg = when {
        isSpecial && isUnlocked -> Color(0xFFFFFCEF)
        !isSpecial && isUnlocked -> Color(0xFFF2FCF7)
        else -> Color(0xFFF6F2E9)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = if (isUnlocked) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isUnlocked) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(page.cardTintColor)
            ) {
                val imgAlpha = if (isUnlocked) 1f else 0.32f
                val loadedThumb = thumbBitmap
                if (loadedThumb != null) {
                    Image(
                        bitmap = loadedThumb,
                        contentDescription = page.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(imgAlpha)
                    )
                } else if (page.previewResId != 0) {
                    Image(
                        painter = painterResource(id = page.previewResId),
                        contentDescription = page.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(imgAlpha)
                    )
                }

                // Top status pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isSpecial && isUnlocked -> Color(0xFFFF8F00)
                        !isSpecial && isUnlocked -> Color(0xFF059669)
                        else -> Color(0xEB2B3448)
                    },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                isSpecial && isUnlocked -> Icons.Rounded.AutoAwesome
                                isUnlocked -> Icons.Rounded.LockOpen
                                isSpecial -> Icons.Rounded.Extension
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = when {
                                isSpecial && isUnlocked -> language.primary("👑 Đã mở", "👑 Unlocked")
                                isUnlocked -> language.primary("Đã mở", "Unlocked")
                                unlockStatus is UnlockStatus.SpecialPuzzle ->
                                    "${unlockStatus.piecesCollected}/${unlockStatus.piecesRequired}"
                                unlockStatus is UnlockStatus.NeedCategoryCompletions ->
                                    "${unlockStatus.currentCount}/${unlockStatus.requiredCount}"
                                else -> ""
                            },
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (isUnlocked && (isCompleted || savedArtwork != null)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCompleted) Color(0xFFFFB300) else KidColors.Leaf,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = if (isCompleted) "3★" else language.primary("Đã tô", "Art"),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                } else if (isUnlocked) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEEFFFFFF),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = language.primary(page.titleVi, page.titleEn),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    isUnlocked -> language.pick(
                        "${page.category.labelVi} · Chạm để tô",
                        "${page.category.labelEn} · Tap to paint"
                    )
                    unlockStatus is UnlockStatus.SpecialPuzzle -> language.pick(
                        "Ghép ${unlockStatus.piecesCollected}/3 mảnh ${page.category.labelVi}",
                        "${unlockStatus.piecesCollected}/3 ${page.category.labelEn} pcs"
                    )
                    unlockStatus is UnlockStatus.NeedCategoryCompletions -> language.pick(
                        "Cần ${unlockStatus.requiredCount} tranh ${unlockStatus.category.labelVi}",
                        "Need ${unlockStatus.requiredCount} ${unlockStatus.category.labelEn}"
                    )
                    else -> ""
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isUnlocked) Color(0xFF047857) else KidColors.MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MagicRewardCard(
    item: MagicRewardItem,
    language: AppLanguage,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = if (item.unlocked) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                if (item.unlocked) 2.dp else 1.5.dp,
                if (item.unlocked) item.accentColor else Color(0xFFE0D7C6),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (item.unlocked) item.accentColor.copy(alpha = 0.08f) else Color(0xFFF6F2E9))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.primary(item.categoryVi, item.categoryEn),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = KidColors.MutedInk
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (item.unlocked) Color(0xFF059669) else Color(0xFFE3DCCB)
                ) {
                    Text(
                        text = if (item.unlocked) {
                            language.primary("Đã mở", "Unlocked")
                        } else {
                            language.primary("Khóa", "Locked")
                        },
                        color = if (item.unlocked) Color.White else Color(0xFF6B655B),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(if (item.unlocked) Color.White else Color(0xFFECE6D8))
                    .border(2.dp, if (item.unlocked) item.accentColor else Color(0xFFD5CCB8), CircleShape)
                    .alpha(if (item.unlocked) 1f else 0.45f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = item.emoji, fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = language.primary(item.titleVi, item.titleEn),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (item.unlocked) {
                    language.primary("Sẵn sàng trong Phòng Tô!", "Ready in Coloring Studio!")
                } else {
                    item.hintText
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.unlocked) Color(0xFF047857) else KidColors.MutedInk,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildMagicRewardItems(settings: AppSettings, language: AppLanguage): List<MagicRewardItem> = listOf(
    MagicRewardItem(
        id = "brush_rainbow",
        emoji = "🌈",
        categoryVi = "Cọ vẽ",
        categoryEn = "Brush",
        titleVi = "Bút Cầu Vồng",
        titleEn = "Rainbow Brush",
        unlocked = PageUnlockManager.isBrushUnlocked(BrushType.RAINBOW, settings),
        hintText = PageUnlockManager.brushUnlockHint(BrushType.RAINBOW, language),
        accentColor = Color(0xFFEC4899)
    ),
    MagicRewardItem(
        id = "brush_glitter",
        emoji = "✨",
        categoryVi = "Cọ vẽ",
        categoryEn = "Brush",
        titleVi = "Bút Kim Tuyến",
        titleEn = "Glitter Brush",
        unlocked = PageUnlockManager.isBrushUnlocked(BrushType.GLITTER, settings),
        hintText = PageUnlockManager.brushUnlockHint(BrushType.GLITTER, language),
        accentColor = Color(0xFFF59E0B)
    ),
    MagicRewardItem(
        id = "palette_pastel",
        emoji = "🍬",
        categoryVi = "Bảng màu",
        categoryEn = "Palette",
        titleVi = ColorThemePack.CANDY_PASTEL.labelVi,
        titleEn = ColorThemePack.CANDY_PASTEL.labelEn,
        unlocked = PageUnlockManager.isColorThemeUnlocked(ColorThemePack.CANDY_PASTEL, settings),
        hintText = PageUnlockManager.colorThemeUnlockHint(ColorThemePack.CANDY_PASTEL, language),
        accentColor = Color(0xFFF472B6)
    ),
    MagicRewardItem(
        id = "palette_neon",
        emoji = "🌌",
        categoryVi = "Bảng màu",
        categoryEn = "Palette",
        titleVi = ColorThemePack.GALAXY_NEON.labelVi,
        titleEn = ColorThemePack.GALAXY_NEON.labelEn,
        unlocked = PageUnlockManager.isColorThemeUnlocked(ColorThemePack.GALAXY_NEON, settings),
        hintText = PageUnlockManager.colorThemeUnlockHint(ColorThemePack.GALAXY_NEON, language),
        accentColor = Color(0xFF6366F1)
    ),
    MagicRewardItem(
        id = "frame_wood",
        emoji = "🪵",
        categoryVi = "Khung tranh",
        categoryEn = "Frame",
        titleVi = ArtworkFrame.WOOD.labelVi,
        titleEn = ArtworkFrame.WOOD.labelEn,
        unlocked = PageUnlockManager.isFrameUnlocked(ArtworkFrame.WOOD, settings),
        hintText = PageUnlockManager.frameUnlockHint(ArtworkFrame.WOOD, language),
        accentColor = Color(0xFFA16207)
    ),
    MagicRewardItem(
        id = "frame_stars",
        emoji = "🌟",
        categoryVi = "Khung tranh",
        categoryEn = "Frame",
        titleVi = ArtworkFrame.GOLDEN_STARS.labelVi,
        titleEn = ArtworkFrame.GOLDEN_STARS.labelEn,
        unlocked = PageUnlockManager.isFrameUnlocked(ArtworkFrame.GOLDEN_STARS, settings),
        hintText = PageUnlockManager.frameUnlockHint(ArtworkFrame.GOLDEN_STARS, language),
        accentColor = Color(0xFFEAB308)
    ),
    MagicRewardItem(
        id = "frame_fairy",
        emoji = "🏰",
        categoryVi = "Khung tranh",
        categoryEn = "Frame",
        titleVi = ArtworkFrame.FAIRYTALE.labelVi,
        titleEn = ArtworkFrame.FAIRYTALE.labelEn,
        unlocked = PageUnlockManager.isFrameUnlocked(ArtworkFrame.FAIRYTALE, settings),
        hintText = PageUnlockManager.frameUnlockHint(ArtworkFrame.FAIRYTALE, language),
        accentColor = Color(0xFF8B5CF6)
    ),
    MagicRewardItem(
        id = "sticker_crown",
        emoji = "👑",
        categoryVi = "Sticker",
        categoryEn = "Sticker",
        titleVi = StickerType.CROWN.labelVi,
        titleEn = StickerType.CROWN.labelEn,
        unlocked = PageUnlockManager.isStickerUnlocked(StickerType.CROWN, settings),
        hintText = language.pick("Mở 1 Tranh Đặc Biệt để nhận!", "Unlock 1 Special Page!"),
        accentColor = Color(0xFFF59E0B)
    ),
    MagicRewardItem(
        id = "sticker_rainbow",
        emoji = "🌈",
        categoryVi = "Sticker",
        categoryEn = "Sticker",
        titleVi = StickerType.RAINBOW_ICON.labelVi,
        titleEn = StickerType.RAINBOW_ICON.labelEn,
        unlocked = PageUnlockManager.isStickerUnlocked(StickerType.RAINBOW_ICON, settings),
        hintText = language.pick("Mở 1 Tranh Đặc Biệt để nhận!", "Unlock 1 Special Page!"),
        accentColor = Color(0xFF06B6D4)
    ),
    MagicRewardItem(
        id = "sticker_paw",
        emoji = "🐾",
        categoryVi = "Sticker",
        categoryEn = "Sticker",
        titleVi = StickerType.PAW.labelVi,
        titleEn = StickerType.PAW.labelEn,
        unlocked = PageUnlockManager.isStickerUnlocked(StickerType.PAW, settings),
        hintText = language.pick("Mở 1 Tranh Đặc Biệt để nhận!", "Unlock 1 Special Page!"),
        accentColor = Color(0xFF10B981)
    )
)

@Composable
private fun AlbumStatPill(
    label: String,
    value: String,
    bgColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = KidColors.InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BadgeCard(
    badge: AchievementBadge,
    unlocked: Boolean,
    progress: Int,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val accent = Color(badge.accentHex)
    val cardBg = if (unlocked) Color(badge.bgHex) else Color(0xFFF7F4EC)
    val borderColor = if (unlocked) accent else Color(0xFFE0D7C6)
    val frac = (progress.toFloat() / badge.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = if (unlocked) 5.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (unlocked) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg.copy(alpha = if (unlocked) 0.55f else 0.7f))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (unlocked) Color(0xFFFFB300) else Color(0xFFE3DCCB)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.Star else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) Color.White else Color(0xFF7D776B),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (unlocked) {
                                language.primary("Đạt được", "Earned")
                            } else {
                                "$progress/${badge.targetCount}"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) Color.White else Color(0xFF6B655B)
                        )
                    }
                }
                if (unlocked) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = KidColors.Leaf,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFB5AE9E),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) Color.White else Color(0xFFECE6D8))
                    .border(2.dp, borderColor, CircleShape)
                    .alpha(if (unlocked) 1f else 0.5f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = badge.emoji, fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = language.primary(badge.titleVi, badge.titleEn),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = language.primary(badge.descVi, badge.descEn),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = KidColors.MutedInk,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFE5DEC9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (unlocked) KidColors.Leaf else accent)
                )
            }
        }
    }
}
