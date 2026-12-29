package vn.tomau.kids.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.tomau.kids.R
import vn.tomau.kids.data.AchievementsRepository
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.DailyQuestManager
import vn.tomau.kids.data.KidProfile
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.TetEventManager
import vn.tomau.kids.data.UnlockStatus
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.data.secondary
import vn.tomau.kids.ui.components.DailyQuestDialog
import vn.tomau.kids.ui.components.MissionLockedDialog
import vn.tomau.kids.ui.components.ProfileSwitcherDialog
import vn.tomau.kids.ui.components.SpecialPuzzleDialog
import vn.tomau.kids.ui.components.TetEventDialog
import vn.tomau.kids.ui.theme.KidColors
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    settings: AppSettings,
    savedArtworks: List<SavedArtwork>,
    onSelectPage: (ColoringPage) -> Unit,
    onOpenFreeDraw: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenStickerAlbum: () -> Unit,
    onOpenParentCorner: () -> Unit,
    onAssembleSpecialPage: (String) -> Unit = {},
    onSelectProfile: (KidProfile) -> Unit = {},
    onClaimDailyReward: () -> Unit = {},
    onUseStarKeyUnlockPage: (String) -> Unit = {},
    onUseStarKeyBonusPiece: (PageCategory) -> Unit = {},
    onPlaySoundPop: () -> Unit = {},
    onPlaySoundCelebrate: () -> Unit = {},
    onSpeakLockedHint: (String, String) -> Unit = { _, _ -> },
    onSelectAgeMode: (AgeMode) -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleSound: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(PageCategory.ALL) }
    var specialPuzzleDialogPage by remember { mutableStateOf<ColoringPage?>(null) }
    var missionLockedDialogPage by remember { mutableStateOf<ColoringPage?>(null) }
    var tetEventDialogPage by remember { mutableStateOf<ColoringPage?>(null) }
    var showDailyQuestDialog by remember { mutableStateOf(false) }
    var showProfileSwitcher by remember { mutableStateOf(false) }
    val todayIso = remember(settings.dailyQuestDate) { DailyQuestManager.currentDateIso() }
    val tetWindow = remember(todayIso, settings.previewTetEvent) {
        TetEventManager.eventWindow(previewOverride = settings.previewTetEvent)
    }
    val activeProfile = KidProfile.fromId(settings.activeProfileId)
    val lang = settings.language
    val isToddler = settings.ageMode == AgeMode.TODDLER_2_4

    val filteredPages = remember(
        selectedCategory,
        settings.favoritePageIds,
        settings.completedPageIds,
        settings.unlockedSpecialPageIds,
        settings.forceUnlockedPageIds,
        settings.bonusPuzzlePieces,
        settings.unlockAllPages,
        settings.previewTetEvent,
        settings.mixedColorsCount,
        settings.questWinsCount,
        settings.colorByNumberWinsCount,
        settings.stickerUsedCount,
        settings.dailyRewardClaimedDate,
        settings.starKeys
    ) {
        val raw = when (selectedCategory) {
            PageCategory.ALL -> ColoringPagesRepository.pages
            PageCategory.SPECIAL -> PageUnlockManager.specialPages()
            PageCategory.FAVORITES -> ColoringPagesRepository.pages.filter {
                settings.favoritePageIds.contains(it.id)
            }
            else -> ColoringPagesRepository.pages.filter { it.category == selectedCategory }
        }
        raw.sortedBy { page ->
            when (val status = PageUnlockManager.unlockStatus(page, settings)) {
                is UnlockStatus.SpecialPuzzle -> if (status.readyToAssemble) 0 else 4
                UnlockStatus.Unlocked -> when {
                    page.category == PageCategory.TET_DONG_HO -> 1
                    PageUnlockManager.isSpecialPage(page.id) -> 1
                    PageUnlockManager.isMilestonePage(page.id) -> 2
                    else -> 3
                }
                is UnlockStatus.TetQuestLocked -> 4
                is UnlockStatus.NeedCategoryCompletions -> 5
                is UnlockStatus.SeasonalEventClosed -> 6
            }
        }
    }

    val latestByPageId = remember(savedArtworks) {
        savedArtworks.groupBy { it.pageId }.mapValues { (_, list) -> list.maxByOrNull { it.updatedAtMillis } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isToddler) {
                        listOf(Color(0xFFFFEDE6), Color(0xFFFFF6DF), Color(0xFFFFFDF6))
                    } else {
                        listOf(Color(0xFFE7F3FF), Color(0xFFF1EBFF), Color(0xFFFFFDF8))
                    }
                )
            )
    ) {
        // Clean airy brand bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "Bé Tập Tô",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .border(2.dp, Color(0xFFFFC95C), RoundedCornerShape(15.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.primary("Bé Tập Tô", "KidColor Studio"),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = lang.secondary("Bé Tập Tô", "KidColor Studio")
                if (sub != null) {
                    Text(
                        text = sub,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = KidColors.MutedInk,
                        maxLines = 1
                    )
                }
            }

            // Profile avatar switcher (offline emoji preset, COPPA safe)
            val profileBorder = when (activeProfile) {
                KidProfile.CAT -> Color(0xFFF48FB1)
                KidProfile.DINO -> Color(0xFF81C784)
                KidProfile.UNICORN -> Color(0xFFB39DDB)
            }
            Surface(
                shape = CircleShape,
                color = Color(activeProfile.bgHex),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(40.dp)
                    .border(2.dp, profileBorder, CircleShape)
                    .clickable {
                        onPlaySoundPop()
                        showProfileSwitcher = true
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = activeProfile.emoji, fontSize = 19.sp)
                }
            }
            Spacer(modifier = Modifier.width(6.dp))

            // Sound button
            TactileCircleIconButton(
                icon = if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                bg = if (settings.soundEnabled) KidColors.SoftMint else Color(0xFFECEFF1),
                tint = if (settings.soundEnabled) Color(0xFF0E8074) else KidColors.MutedInk,
                onClick = onToggleSound
            )
            Spacer(modifier = Modifier.width(8.dp))

            // Compact language pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KidColors.SoftYellow,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .height(42.dp)
                    .clickable(onClick = onCycleLanguage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = Color(0xFF9C5E00),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.VI -> "VI"
                            AppLanguage.EN -> "EN"
                            AppLanguage.BILINGUAL -> "VI·EN"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KidColors.InkSlate
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Parent Lock button
            TactileCircleIconButton(
                icon = Icons.Rounded.Lock,
                bg = KidColors.SoftLavender,
                tint = KidColors.Grape,
                onClick = onOpenParentCorner
            )
        }

        // Clean segmented Age Switcher (zero clipping)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF3E7D2),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(46.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AgeSegmentTab(
                    label = lang.primary("Bé Nhỏ · 2–4", "Toddlers · 2–4"),
                    selected = isToddler,
                    activeColor = KidColors.Coral,
                    onClick = { onSelectAgeMode(AgeMode.TODDLER_2_4) },
                    modifier = Modifier.weight(1f)
                )
                AgeSegmentTab(
                    label = lang.primary("Khám Phá · 5–8", "Explorers · 5–8"),
                    selected = !isToddler,
                    activeColor = KidColors.Sky,
                    onClick = { onSelectAgeMode(AgeMode.EXPLORER_5_8) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Age-tailored capability strip (clearly distinguishes 2–4 vs 5–8)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isToddler) Color(0xFFFFECE8) else Color(0xFFE6F3FF),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(
                    width = 1.dp,
                    color = if (isToddler) Color(0xFFFFACA2) else Color(0xFF91C8FF),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Text(
                text = if (isToddler) {
                    lang.pick(
                        "🍼 Bé 2–4t: Tranh cỡ lớn 2 cột · 12 màu to · 3 bút dễ · Số 1–4",
                        "🍼 Ages 2–4: Big 2-col cards · 12 wells · 3 easy tools · Numbers 1–4"
                    )
                } else {
                    lang.pick(
                        "🚀 Bé 5–8t: Lưới 3 cột · 19 sắc màu · 7 cọ & Sticker · Số 1–6",
                        "🚀 Ages 5–8: Explorer grid · 19 colors · 7 brushes & Stickers · 1–6"
                    )
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isToddler) Color(0xFF8C2D25) else Color(0xFF14528A),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Three chunky 3D-lip Toy Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyActionButton(
                title = lang.primary("Vẽ tự do", "Free Draw"),
                subtitle = lang.secondary("Sáng tạo", "Free Draw") ?: lang.primary("Sáng tạo", "Create"),
                icon = Icons.Rounded.Brush,
                topColor = Color(0xFFF1E8FF),
                lipColor = Color(0xFFD1BFFF),
                iconBg = KidColors.Grape,
                onClick = onOpenFreeDraw,
                modifier = Modifier.weight(1f)
            )
            ToyActionButton(
                title = lang.primary("Pha màu", "Color Lab"),
                subtitle = lang.secondary("Học màu", "Mix Colors") ?: lang.primary("Học màu", "Mix"),
                icon = Icons.Rounded.Science,
                topColor = Color(0xFFFFF2CC),
                lipColor = Color(0xFFF2D074),
                iconBg = Color(0xFFE68A00),
                onClick = onOpenColorLab,
                modifier = Modifier.weight(1f)
            )
            ToyActionButton(
                title = lang.primary("Phòng tranh", "Gallery"),
                subtitle = "${savedArtworks.size} ${lang.primary("bức", "saved")}",
                icon = Icons.Rounded.Collections,
                topColor = Color(0xFFDFF7F4),
                lipColor = Color(0xFF9BE3DA),
                iconBg = Color(0xFF0E9487),
                onClick = onOpenGallery,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact 1-row dual pill: Star Album (left) + Daily Quests & Star Keys (right)
        val totalStars = AchievementsRepository.totalStars(settings)
        val dailyDone = DailyQuestManager.completedTaskCount(settings, todayIso)
        val dailyReady = DailyQuestManager.isRewardReady(settings, todayIso)
        val dailyClaimed = DailyQuestManager.isRewardClaimedToday(settings, todayIso)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFFF5D1),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .border(1.5.dp, Color(0xFFF2CC66), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenStickerAlbum)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFB300)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lang.primary("Thành Tích", "Showcase"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$totalStars★ • ${PageUnlockManager.unlockedRewardCount(settings)}/${PageUnlockManager.totalRewardCount()} ${lang.primary("mở", "open")} • ${settings.unlockedBadgeIds.size}/${AchievementsRepository.badges.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7B5608),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    dailyReady -> Color(0xFFFFE082)
                    dailyClaimed -> Color(0xFFE8F5E9)
                    else -> Color(0xFFE3F2FD)
                },
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .border(
                        1.5.dp,
                        when {
                            dailyReady -> Color(0xFFFF8F00)
                            dailyClaimed -> Color(0xFF66BB6A)
                            else -> Color(0xFF64B5F6)
                        },
                        RoundedCornerShape(18.dp)
                    )
                    .clickable {
                        onPlaySoundPop()
                        showDailyQuestDialog = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    dailyReady -> Color(0xFFFF8F00)
                                    dailyClaimed -> Color(0xFF2E7D32)
                                    else -> Color(0xFF1976D2)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (dailyReady) Icons.Rounded.Key else Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (dailyReady) {
                                lang.primary("Nhận Chìa Khóa!", "Claim Key!")
                            } else {
                                lang.primary("Hôm Nay", "Daily Quest")
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lang.pick(
                                "$dailyDone/3 xong • ${settings.starKeys} chìa",
                                "$dailyDone/3 done • ${settings.starKeys} keys"
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                dailyReady -> Color(0xFFBF360C)
                                dailyClaimed -> Color(0xFF1B5E20)
                                else -> Color(0xFF0D47A1)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category pills with playful icons (clean, never cut awkwardly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PageCategory.entries.forEach { cat ->
                val active = selectedCategory == cat
                val icon = when (cat) {
                    PageCategory.ALL -> Icons.Rounded.Apps
                    PageCategory.SPECIAL -> Icons.Rounded.AutoAwesome
                    PageCategory.FAVORITES -> Icons.Rounded.Favorite
                    PageCategory.ANIMALS -> Icons.Rounded.Pets
                    PageCategory.VIETNAM -> Icons.Rounded.Star
                    PageCategory.ZODIAC -> Icons.Rounded.EmojiEvents
                    PageCategory.TET_DONG_HO -> Icons.Rounded.Celebration
                    PageCategory.VEHICLES -> Icons.Rounded.RocketLaunch
                    PageCategory.NATURE -> Icons.Rounded.Park
                    PageCategory.LETTERS_NUMBERS -> Icons.Rounded.Abc
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) KidColors.InkSlate else Color.White,
                    shadowElevation = if (active) 3.dp else 1.dp,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable { selectedCategory = cat }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) KidColors.Sunny else KidColors.MutedInk,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val catCount = when (cat) {
                            PageCategory.ALL -> ColoringPagesRepository.pages.size
                            PageCategory.SPECIAL -> PageUnlockManager.specialPages().size
                            PageCategory.FAVORITES -> settings.favoritePageIds.size
                            else -> ColoringPagesRepository.pages.count { it.category == cat }
                        }
                        Text(
                            text = "${lang.primary(cat.labelVi, cat.labelEn)} ($catCount)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else KidColors.InkSlate
                        )
                    }
                }
            }

            // Surprise Me random coloring page pill
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = KidColors.SoftPeach,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clickable {
                        val pool = ColoringPagesRepository.pages.filter {
                            PageUnlockManager.isUnlocked(it, settings)
                        }
                        if (pool.isNotEmpty()) {
                            val uncolored = pool.filter { latestByPageId[it.id] == null }
                            val pick = (if (uncolored.isNotEmpty()) uncolored else pool).random()
                            onSelectPage(pick)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = KidColors.Coral,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lang.primary("Ngẫu nhiên", "Surprise"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = KidColors.InkSlate
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedCategory == PageCategory.TET_DONG_HO || tetWindow.isOpen) {
            val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM") }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (tetWindow.isOpen) Color(0xFFFFF3CD) else Color(0xFFFFECEE),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    .border(
                        1.5.dp,
                        if (tetWindow.isOpen) Color(0xFFFF9800) else Color(0xFFEF9A9A),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        onPlaySoundPop()
                        selectedCategory = PageCategory.TET_DONG_HO
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🏮", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (tetWindow.isOpen) {
                            val previewNote = if (tetWindow.isPreviewMode) {
                                lang.primary(" (Xem thử)", " (Preview)")
                            } else ""
                            lang.primary(
                                "Sự kiện Tết & Đông Hồ đang mở$previewNote · Ngày ${tetWindow.dayIndex}/20 · Hoàn thành nhiệm vụ để mở khóa!",
                                "Tet & Dong Ho Event Open$previewNote · Day ${tetWindow.dayIndex}/20 · Complete missions to unlock!"
                            )
                        } else {
                            lang.primary(
                                "Sự kiện Tết ${tetWindow.lunarYear}: Mở 20 ngày (${tetWindow.openStartDate.format(dateFmt)}–${tetWindow.openEndInclusive.format(dateFmt)}) · Còn ${tetWindow.daysUntilOpen} ngày!",
                                "Tet ${tetWindow.lunarYear} Event: Opens 20 days (${tetWindow.openStartDate.format(dateFmt)}–${tetWindow.openEndInclusive.format(dateFmt)}) · In ${tetWindow.daysUntilOpen} days!"
                            )
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (tetWindow.isOpen) Color(0xFF8D4000) else Color(0xFF9F1239),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Vibrant Storybook Coloring Grid
        if (filteredPages.isEmpty() && selectedCategory == PageCategory.FAVORITES) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = KidColors.Coral,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = lang.primary(
                            "Bé chưa thả tim bức tranh nào!",
                            "No favorite pages yet!"
                        ),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KidColors.InkSlate,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lang.primary(
                            "Mở một bức tranh bất kỳ và chạm biểu tượng Trái tim ở góc trên nhé!",
                            "Open any page and tap the Heart at the top-right!"
                        ),
                        fontSize = 13.sp,
                        color = KidColors.MutedInk,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = if (isToddler) GridCells.Fixed(2) else GridCells.Adaptive(minSize = 114.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isToddler) 14.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isToddler) 16.dp else 11.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPages, key = { it.id }) { page ->
                    val status = PageUnlockManager.unlockStatus(page, settings)
                    val isSpecial = PageUnlockManager.isSpecialPage(page.id)
                    val isMilestone = PageUnlockManager.isMilestonePage(page.id)
                    StorybookPageCard(
                        page = page,
                        savedArtwork = latestByPageId[page.id],
                        isFavorite = settings.favoritePageIds.contains(page.id),
                        isCompleted = settings.completedPageIds.contains(page.id),
                        isSpecial = isSpecial,
                        isMilestone = isMilestone,
                        isToddler = isToddler,
                        unlockStatus = status,
                        language = lang,
                        onClick = {
                            when (status) {
                                UnlockStatus.Unlocked -> onSelectPage(page)
                                is UnlockStatus.SpecialPuzzle -> {
                                    onPlaySoundPop()
                                    if (status.readyToAssemble) {
                                        onSpeakLockedHint(
                                            "Đủ 3 mảnh rồi! Bấm ghép để mở tranh Đặc Biệt ${page.titleVi}!",
                                            "3 pieces ready! Assemble to unlock ${page.titleEn}!"
                                        )
                                    } else {
                                        onSpeakLockedHint(
                                            "Cần tô ${status.piecesRequired} tranh ${status.category.labelVi} để ghép mở ${page.titleVi}!",
                                            "Complete ${status.piecesRequired} ${status.category.labelEn} pages to unlock ${page.titleEn}!"
                                        )
                                    }
                                    specialPuzzleDialogPage = page
                                }
                                is UnlockStatus.NeedCategoryCompletions -> {
                                    onPlaySoundPop()
                                    onSpeakLockedHint(
                                        "Hoàn thành ${status.requiredCount} tranh ${status.category.labelVi} để mở ${page.titleVi}!",
                                        "Finish ${status.requiredCount} ${status.category.labelEn} pages to unlock ${page.titleEn}!"
                                    )
                                    missionLockedDialogPage = page
                                }
                                is UnlockStatus.SeasonalEventClosed -> {
                                    onPlaySoundPop()
                                    onSpeakLockedHint(
                                        "Sự kiện Tết Nguyên Đán còn ${status.window.daysUntilOpen} ngày nữa mới mở nhé!",
                                        "Lunar New Year event opens in ${status.window.daysUntilOpen} days!"
                                    )
                                    tetEventDialogPage = page
                                }
                                is UnlockStatus.TetQuestLocked -> {
                                    onPlaySoundPop()
                                    onSpeakLockedHint(
                                        "Hoàn thành nhiệm vụ Tết để mở bức ${page.titleVi}!",
                                        "Complete the Tet mission to unlock ${page.titleEn}!"
                                    )
                                    tetEventDialogPage = page
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    tetEventDialogPage?.let { tetPage ->
        val st = PageUnlockManager.unlockStatus(tetPage, settings)
        val reqs = (st as? UnlockStatus.TetQuestLocked)?.requirements
        val win = when (st) {
            is UnlockStatus.TetQuestLocked -> st.window
            is UnlockStatus.SeasonalEventClosed -> st.window
            else -> tetWindow
        }
        if (st is UnlockStatus.Unlocked) {
            tetEventDialogPage = null
        } else {
            TetEventDialog(
                page = tetPage,
                window = win,
                requirements = reqs,
                suggestedPage = PageUnlockManager.suggestedPageToUnlock(PageCategory.TET_DONG_HO, settings),
                language = lang,
                onGoColorSuggested = { nextPage ->
                    tetEventDialogPage = null
                    onSelectPage(nextPage)
                },
                onOpenColorLab = {
                    tetEventDialogPage = null
                    onOpenColorLab()
                },
                onOpenDailyQuest = {
                    tetEventDialogPage = null
                    showDailyQuestDialog = true
                },
                onDismiss = { tetEventDialogPage = null }
            )
        }
    }

    specialPuzzleDialogPage?.let { sp ->
        val collected = PageUnlockManager.completedPagesInCategory(sp.category, settings)
        val totalPieces = PageUnlockManager.totalPiecesInCategory(sp.category, settings)
        val rule = PageUnlockManager.ruleFor(sp.id)
        SpecialPuzzleDialog(
            specialPage = sp,
            collectedPages = collected,
            totalPiecesHave = totalPieces,
            piecesRequired = rule.requiredCategoryCount.coerceAtLeast(3),
            starKeys = settings.starKeys,
            language = lang,
            suggestedPage = PageUnlockManager.suggestedPageToUnlock(sp.category, settings),
            onPlaySoundPop = onPlaySoundPop,
            onPlaySoundCelebrate = onPlaySoundCelebrate,
            onAssembleUnlocked = { onAssembleSpecialPage(sp.id) },
            onUseStarKeyPiece = { onUseStarKeyBonusPiece(sp.category) },
            onOpenUnlockedSpecial = {
                specialPuzzleDialogPage = null
                onSelectPage(sp)
            },
            onGoColorSuggested = { nextPage ->
                specialPuzzleDialogPage = null
                onSelectPage(nextPage)
            },
            onDismiss = { specialPuzzleDialogPage = null }
        )
    }

    missionLockedDialogPage?.let { locked ->
        val st = PageUnlockManager.unlockStatus(locked, settings)
        if (st is UnlockStatus.NeedCategoryCompletions) {
            MissionLockedDialog(
                page = locked,
                requiredCount = st.requiredCount,
                currentCount = st.currentCount,
                category = st.category,
                suggestedPage = PageUnlockManager.suggestedPageToUnlock(st.category, settings),
                starKeys = settings.starKeys,
                language = lang,
                onGoColorSuggested = { nextPage ->
                    missionLockedDialogPage = null
                    onSelectPage(nextPage)
                },
                onUseStarKeyUnlock = {
                    onUseStarKeyUnlockPage(locked.id)
                    missionLockedDialogPage = null
                    onSelectPage(locked)
                },
                onDismiss = { missionLockedDialogPage = null }
            )
        } else {
            missionLockedDialogPage = null
        }
    }

    if (showDailyQuestDialog) {
        DailyQuestDialog(
            settings = settings,
            todayIso = todayIso,
            language = lang,
            onClaimReward = {
                onClaimDailyReward()
            },
            onDismiss = { showDailyQuestDialog = false }
        )
    }

    if (showProfileSwitcher) {
        ProfileSwitcherDialog(
            activeProfileId = settings.activeProfileId,
            language = lang,
            onSelectProfile = { profile ->
                showProfileSwitcher = false
                onSelectProfile(profile)
            },
            onDismiss = { showProfileSwitcher = false }
        )
    }
}

@Composable
private fun TactileCircleIconButton(
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bg,
        shadowElevation = 2.dp,
        modifier = Modifier.size(42.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun AgeSegmentTab(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeColor else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.ChildCare else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (selected) Color.White else KidColors.MutedInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else KidColors.MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToyActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    topColor: Color,
    lipColor: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(lipColor)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(topColor)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KidColors.MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StorybookPageCard(
    page: ColoringPage,
    savedArtwork: SavedArtwork?,
    isFavorite: Boolean,
    isCompleted: Boolean,
    isSpecial: Boolean,
    isMilestone: Boolean,
    isToddler: Boolean,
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

    val isLocked = unlockStatus != UnlockStatus.Unlocked
    val isReadySpecial = unlockStatus is UnlockStatus.SpecialPuzzle && unlockStatus.readyToAssemble
    val isUnlockedSpecial = isSpecial && !isLocked
    val isUnlockedMilestone = isMilestone && !isLocked
    val cardBorderColor = when {
        isSpecial -> Color(0xFFFFB300)
        isUnlockedMilestone -> Color(0xFF10B981)
        else -> page.cardTintColor
    }
    val cardFillColor = when {
        isLocked -> Color(0xFFFAF6EC)
        isUnlockedSpecial -> Color(0xFFFFFCEF)
        isUnlockedMilestone -> Color(0xFFF2FCF7)
        else -> Color.White
    }
    val lipBg = when {
        isReadySpecial || isUnlockedSpecial -> Color(0xFFFFC107)
        isUnlockedMilestone -> Color(0xFF6EE7B7)
        isLocked -> Color(0xFFD5CCB8)
        else -> page.accentColor.copy(alpha = 0.35f)
    }

    // 3D storybook card with pastel/unlocked frame & tactile bottom lip
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(lipBg)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(cardFillColor)
                .border(
                    width = if (isSpecial || isUnlockedMilestone) 2.5.dp else 2.dp,
                    color = cardBorderColor,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(if (isToddler) 8.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(page.cardTintColor)
            ) {
                val imgAlpha = when (unlockStatus) {
                    UnlockStatus.Unlocked -> 1f
                    is UnlockStatus.SpecialPuzzle -> if (unlockStatus.readyToAssemble) 0.56f else 0.30f
                    is UnlockStatus.TetQuestLocked -> 0.40f
                    is UnlockStatus.NeedCategoryCompletions -> 0.34f
                    is UnlockStatus.SeasonalEventClosed -> 0.24f
                }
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
                } else if (savedArtwork == null && page.previewResId != 0) {
                    Image(
                        painter = painterResource(id = page.previewResId),
                        contentDescription = page.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(imgAlpha)
                    )
                }

                if (isSpecial) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isUnlockedSpecial) Color(0xFFFF8F00) else Color(0xFFFFB300),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = language.primary("Đặc biệt", "Special"),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (isUnlockedMilestone) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF059669),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = language.primary("Đã mở", "Unlocked"),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (isFavorite && !isLocked) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = KidColors.Coral,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (isFavorite && (isUnlockedSpecial || isUnlockedMilestone)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = KidColors.Coral,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                if (!isLocked && (isCompleted || savedArtwork != null)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCompleted) Color(0xFFFFB300) else KidColors.Leaf,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Rounded.Star else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isCompleted) {
                                    language.primary("3★ Xong", "3★ Done")
                                } else {
                                    language.primary("Đã tô", "Saved")
                                },
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (isUnlockedSpecial) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF059669),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = language.primary("Đã mở!", "Opened!"),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (isUnlockedMilestone) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFF8F00),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = language.primary("✨ Mới", "✨ New"),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (unlockStatus is UnlockStatus.SpecialPuzzle) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (unlockStatus.readyToAssemble) Color(0xFFFFB300) else Color(0xF0FFFFFF),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = if (unlockStatus.readyToAssemble) Color.White else Color(0xFFE68A00),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (unlockStatus.readyToAssemble) {
                                    language.primary("Đủ 3/3! Ghép ngay", "3/3! Assemble!")
                                } else {
                                    language.primary(
                                        "${unlockStatus.piecesCollected}/${unlockStatus.piecesRequired} mảnh",
                                        "${unlockStatus.piecesCollected}/${unlockStatus.piecesRequired} pcs"
                                    )
                                },
                                color = if (unlockStatus.readyToAssemble) Color.White else KidColors.InkSlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                } else if (unlockStatus is UnlockStatus.SeasonalEventClosed) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xF5FFF5F5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xEB9F1239)
                        ) {
                            Text(
                                text = language.primary(
                                    "Mở sau ${unlockStatus.window.daysUntilOpen} ngày",
                                    "In ${unlockStatus.window.daysUntilOpen}d"
                                ),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (unlockStatus is UnlockStatus.TetQuestLocked) {
                    val doneCount = unlockStatus.requirements.count { it.isDone }
                    val totalCount = unlockStatus.requirements.size
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xF5FFF8E1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xEBC62828)
                        ) {
                            Text(
                                text = language.primary(
                                    "Nhiệm vụ $doneCount/$totalCount",
                                    "Quest $doneCount/$totalCount"
                                ),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (unlockStatus is UnlockStatus.NeedCategoryCompletions) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xF2FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = KidColors.InkSlate,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xEB2B3448)
                        ) {
                            Text(
                                text = language.primary(
                                    "Tô ${unlockStatus.currentCount}/${unlockStatus.requiredCount} ${unlockStatus.category.labelVi}",
                                    "${unlockStatus.currentCount}/${unlockStatus.requiredCount} ${unlockStatus.category.labelEn}"
                                ),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isToddler) 8.dp else 6.dp))
            Text(
                text = language.primary(page.titleVi, page.titleEn),
                fontSize = if (isToddler) 16.sp else 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val secondary = if (isToddler) null else language.secondary(page.titleVi, page.titleEn)
            if (secondary != null) {
                Text(
                    text = secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
