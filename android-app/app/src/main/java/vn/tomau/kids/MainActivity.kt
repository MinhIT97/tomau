package vn.tomau.kids

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.tomau.kids.data.AchievementsRepository
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ArtworkStorage
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.DailyQuestManager
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.SettingsStore
import vn.tomau.kids.data.ShowcaseEntry
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.VoiceStyle
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.components.EyeRestOverlay
import vn.tomau.kids.ui.components.ParentalGateDialog
import vn.tomau.kids.ui.components.ShareArtworkDialog
import vn.tomau.kids.ui.screens.ColorLabScreen
import vn.tomau.kids.ui.screens.ColoringStudioScreen
import vn.tomau.kids.ui.screens.GalleryScreen
import vn.tomau.kids.ui.screens.HomeScreen
import vn.tomau.kids.ui.screens.PageDetailScreen
import vn.tomau.kids.ui.screens.ParentCornerScreen
import vn.tomau.kids.ui.screens.StickerAlbumScreen
import vn.tomau.kids.ui.theme.BeTapToTheme
import vn.tomau.kids.ui.theme.KidColors

private sealed class AppScreen {
    data object Home : AppScreen()
    data class PageDetail(val page: ColoringPage) : AppScreen()
    data class Studio(
        val page: ColoringPage,
        val artworkId: String? = null,
        val initialFill: Bitmap? = null,
        val initialOverlay: Bitmap? = null,
        val initialSelectedColor: ColorItem? = null
    ) : AppScreen()
    data object ColorLab : AppScreen()
    data object Gallery : AppScreen()
    data object StickerAlbum : AppScreen()
    data object ParentCorner : AppScreen()
}

private enum class GateActionType {
    OPEN_PARENT_CORNER,
    EXPORT_ARTWORK,
    PRINT_ARTWORK,
    DELETE_ARTWORK,
    SHARE_EXTERNAL_ARTWORK
}

private data class PendingGateAction(
    val type: GateActionType,
    val artwork: SavedArtwork? = null,
    val shareImagePath: String? = null,
    val shareTitle: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            BeTapToTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = KidColors.PaperCream
                ) {
                    BeTapToApp()
                }
            }
        }
    }
}

@Composable
private fun BeTapToApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settingsStore = remember { SettingsStore(context) }
    val artworkStorage = remember { ArtworkStorage(context) }
    val soundManager = remember { SoundManager(context) }

    val settings by settingsStore.settings.collectAsState(initial = AppSettings())
    var savedArtworks by remember { mutableStateOf<List<SavedArtwork>>(emptyList()) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var pendingGate by remember { mutableStateOf<PendingGateAction?>(null) }
    var shareTargetArtwork by remember { mutableStateOf<SavedArtwork?>(null) }
    var pendingPermissionExport by remember { mutableStateOf<SavedArtwork?>(null) }
    var showEyeRest by remember { mutableStateOf(false) }

    val exportPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingPermissionExport
        pendingPermissionExport = null
        if (granted && target != null) {
            scope.launch {
                val ok = artworkStorage.exportToGallery(target)
                val msg = if (ok) {
                    settings.language.primary(
                        "Đã lưu ảnh vào Thư viện (Pictures/BeTapTo)!",
                        "Saved to Photos (Pictures/BeTapTo)!"
                    )
                } else {
                    settings.language.primary(
                        "Không thể xuất ảnh lúc này.",
                        "Could not export image."
                    )
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        } else if (!granted && target != null) {
            Toast.makeText(
                context,
                settings.language.primary(
                    "Cần cấp quyền lưu trữ để xuất ảnh ra Thư viện.",
                    "Storage permission is needed to save to Photos."
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(
        settings.soundEnabled,
        settings.voiceEnabled,
        settings.voiceStyle,
        settings.preferredViVoiceName,
        settings.preferredEnVoiceName
    ) {
        soundManager.soundEnabled = settings.soundEnabled
        soundManager.voiceEnabled = settings.voiceEnabled
        soundManager.applyVoicePreferences(
            style = settings.voiceStyle,
            viVoiceName = settings.preferredViVoiceName,
            enVoiceName = settings.preferredEnVoiceName
        )
    }

    LaunchedEffect(settings.activeProfileId) {
        artworkStorage.activeProfileId = settings.activeProfileId
        savedArtworks = artworkStorage.loadAllArtworks()
        settingsStore.syncDailyQuestDate(DailyQuestManager.currentDateIso())
    }

    LaunchedEffect(
        settings.completedPageIds,
        settings.questWinsCount,
        settings.colorByNumberWinsCount,
        settings.mixedColorsCount,
        settings.customMixedColors.size,
        settings.stickerUsedCount,
        settings.unlockedBadgeIds
    ) {
        val newlyUnlocked = AchievementsRepository.newlyUnlockedBadges(settings)
        if (newlyUnlocked.isNotEmpty()) {
            settingsStore.unlockBadges(newlyUnlocked.map { it.id }.toSet())
            val firstBadge = newlyUnlocked.first()
            soundManager.playCelebrate()
            Toast.makeText(
                context,
                settings.language.primary(
                    "Mở khóa huy hiệu: ${firstBadge.emoji} ${firstBadge.titleVi}!",
                    "Badge unlocked: ${firstBadge.emoji} ${firstBadge.titleEn}!"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(settings.eyeRestMinutes, showEyeRest) {
        if (settings.eyeRestMinutes > 0 && !showEyeRest) {
            delay(settings.eyeRestMinutes * 60_000L)
            showEyeRest = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { soundManager.shutdown() }
    }

    BackHandler(enabled = currentScreen !is AppScreen.Home && currentScreen !is AppScreen.Studio) {
        soundManager.playClick()
        currentScreen = AppScreen.Home
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        when (val screen = currentScreen) {
            AppScreen.Home -> {
                HomeScreen(
                    settings = settings,
                    savedArtworks = savedArtworks,
                    onSelectPage = { page ->
                        soundManager.playPop()
                        soundManager.speak(page.titleVi, page.titleEn, settings.language)
                        currentScreen = AppScreen.PageDetail(page)
                    },
                    onOpenFreeDraw = {
                        soundManager.playPop()
                        currentScreen = AppScreen.Studio(page = ColoringPagesRepository.freeDrawPage)
                    },
                    onOpenColorLab = {
                        soundManager.playPop()
                        currentScreen = AppScreen.ColorLab
                    },
                    onOpenGallery = {
                        soundManager.playClick()
                        scope.launch {
                            savedArtworks = artworkStorage.loadAllArtworks()
                        }
                        currentScreen = AppScreen.Gallery
                    },
                    onOpenStickerAlbum = {
                        soundManager.playPop()
                        currentScreen = AppScreen.StickerAlbum
                    },
                    onOpenParentCorner = {
                        pendingGate = PendingGateAction(GateActionType.OPEN_PARENT_CORNER)
                    },
                    onAssembleSpecialPage = { pageId ->
                        scope.launch { settingsStore.unlockSpecialPage(pageId) }
                    },
                    onSelectProfile = { profile ->
                        if (profile.id != settings.activeProfileId) {
                            soundManager.playCelebrate()
                            scope.launch { settingsStore.switchProfile(profile.id) }
                            Toast.makeText(
                                context,
                                settings.language.primary(
                                    "Đã chuyển sang góc vẽ ${profile.emoji} ${profile.nameVi}!",
                                    "Switched to ${profile.emoji} ${profile.nameEn}'s studio!"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onClaimDailyReward = {
                        val todayIso = DailyQuestManager.currentDateIso()
                        if (DailyQuestManager.isRewardReady(settings, todayIso)) {
                            soundManager.playCelebrate()
                            scope.launch { settingsStore.claimDailyReward(todayIso) }
                            Toast.makeText(
                                context,
                                settings.language.primary(
                                    "🔑 Nhận +1 Chìa Khóa Sao! Dùng để mở tranh hoặc thêm mảnh ghép!",
                                    "🔑 +1 Star Key claimed! Use it to unlock pages or puzzle pieces!"
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onUseStarKeyUnlockPage = { pageId ->
                        soundManager.playCelebrate()
                        scope.launch { settingsStore.spendStarKeyUnlockPage(pageId) }
                        Toast.makeText(
                            context,
                            settings.language.primary(
                                "🔓 Đã dùng 1 Chìa Khóa Sao mở tranh ngay!",
                                "🔓 Used 1 Star Key to unlock this page!"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onUseStarKeyBonusPiece = { category ->
                        soundManager.playCelebrate()
                        scope.launch { settingsStore.spendStarKeyAddBonusPiece(category) }
                        Toast.makeText(
                            context,
                            settings.language.primary(
                                "🧩 Đã thêm +1 Mảnh Vàng cho chủ đề này!",
                                "🧩 Added +1 Golden Piece to this theme!"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onPlaySoundPop = { soundManager.playPop() },
                    onPlaySoundCelebrate = { soundManager.playCelebrate() },
                    onSpeakLockedHint = { vi, en -> soundManager.speak(vi, en, settings.language) },
                    onSelectAgeMode = { mode ->
                        if (settings.ageMode != mode) {
                            soundManager.playPop()
                            if (mode == AgeMode.TODDLER_2_4) {
                                soundManager.speak(
                                    "Chế độ Bé Nhỏ 2 đến 4 tuổi! Hình thật to và 3 bút đơn giản!",
                                    "Toddler mode 2 to 4! Large cards and 3 easy tools!",
                                    settings.language
                                )
                            } else {
                                soundManager.speak(
                                    "Chế độ Khám Phá 5 đến 8 tuổi! Đầy đủ 7 bút vẽ và 19 sắc màu!",
                                    "Explorer mode 5 to 8! Full 7 brushes and 19 artist colors!",
                                    settings.language
                                )
                            }
                            scope.launch { settingsStore.setAgeMode(mode) }
                        }
                    },
                    onCycleLanguage = {
                        val next = when (settings.language) {
                            AppLanguage.BILINGUAL -> AppLanguage.VI
                            AppLanguage.VI -> AppLanguage.EN
                            AppLanguage.EN -> AppLanguage.BILINGUAL
                        }
                        soundManager.playClick()
                        scope.launch { settingsStore.setLanguage(next) }
                    },
                    onToggleSound = {
                        scope.launch { settingsStore.setSoundEnabled(!settings.soundEnabled) }
                    }
                )
            }

            is AppScreen.PageDetail -> {
                PageDetailScreen(
                    page = screen.page,
                    settings = settings,
                    soundManager = soundManager,
                    onStartColoring = {
                        currentScreen = AppScreen.Studio(page = screen.page)
                    },
                    onToggleFavoritePage = {
                        scope.launch { settingsStore.toggleFavoritePage(screen.page.id) }
                    },
                    onSharePageRequest = {
                        val existing = savedArtworks.firstOrNull { it.pageId == screen.page.id }
                        if (existing != null) {
                            shareTargetArtwork = existing
                        } else {
                            scope.launch {
                                val tempPath = artworkStorage.prepareBlankShareFile(screen.page)
                                if (tempPath != null) {
                                    pendingGate = PendingGateAction(
                                        type = GateActionType.SHARE_EXTERNAL_ARTWORK,
                                        shareImagePath = tempPath,
                                        shareTitle = settings.language.primary(
                                            "Tranh tô màu cho bé: ${screen.page.titleVi}",
                                            "KidColor Page: ${screen.page.titleEn}"
                                        )
                                    )
                                }
                            }
                        }
                    },
                    onToggleLikeShowcase = { showcaseId ->
                        scope.launch { settingsStore.toggleLikeShowcase(showcaseId) }
                    },
                    onAddCheer = { showcaseId ->
                        scope.launch {
                            settingsStore.addCheer(showcaseId)
                            Toast.makeText(
                                context,
                                settings.language.primary("Đã gửi lời khen!", "Cheer sent!"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onBack = { currentScreen = AppScreen.Home }
                )
            }

            is AppScreen.Studio -> {
                ColoringStudioScreen(
                    page = screen.page,
                    initialArtworkId = screen.artworkId,
                    initialFill = screen.initialFill,
                    initialOverlay = screen.initialOverlay,
                    initialSelectedColor = screen.initialSelectedColor,
                    settings = settings,
                    soundManager = soundManager,
                    onSave = { id, page, fill, overlay ->
                        val saved = artworkStorage.saveArtwork(id, page, fill, overlay, frame = settings.selectedFrame)
                        savedArtworks = artworkStorage.loadAllArtworks()
                        saved.id
                    },
                    onShareCurrent = { id, page, fill, overlay ->
                        val saved = artworkStorage.saveArtwork(id, page, fill, overlay, frame = settings.selectedFrame)
                        savedArtworks = artworkStorage.loadAllArtworks()
                        shareTargetArtwork = saved
                        saved.id
                    },
                    onSaveCustomColor = { custom ->
                        scope.launch { settingsStore.addCustomMixedColor(custom) }
                    },
                    onSelectColorTheme = { pack ->
                        scope.launch { settingsStore.setColorTheme(pack) }
                    },
                    onSelectFrame = { frame ->
                        scope.launch { settingsStore.setArtworkFrame(frame) }
                    },
                    onToggleSmartBumper = { enabled ->
                        scope.launch { settingsStore.setSmartBumper(enabled) }
                    },
                    onPageCompleted = { completedPageId ->
                        val simulatedAfter = settings.copy(
                            completedPageIds = settings.completedPageIds + completedPageId
                        )
                        val newlyReadySpecial = PageUnlockManager.newlyUnlockedSpecialReadyPages(settings, simulatedAfter)
                        val newlyUnlockedStd = PageUnlockManager.newlyUnlockedStandardPages(settings, simulatedAfter)
                        scope.launch { settingsStore.markPageCompleted(completedPageId) }
                        when {
                            newlyReadySpecial.isNotEmpty() -> {
                                val sp = newlyReadySpecial.first()
                                Toast.makeText(
                                    context,
                                    settings.language.primary(
                                        "🧩 Đủ 3 mảnh! Về Trang chủ để ghép mở ${sp.titleVi}!",
                                        "🧩 3/3 pieces ready! Assemble ${sp.titleEn} on Home!"
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            newlyUnlockedStd.isNotEmpty() -> {
                                Toast.makeText(
                                    context,
                                    settings.language.primary(
                                        "🔓 Mở khóa thêm ${newlyUnlockedStd.size} tranh mới!",
                                        "🔓 Unlocked ${newlyUnlockedStd.size} new page(s)!"
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onQuestWin = {
                        scope.launch { settingsStore.recordQuestWin() }
                    },
                    onColorByNumberWin = {
                        scope.launch { settingsStore.recordColorByNumberWin() }
                    },
                    onStickerUsed = {
                        scope.launch { settingsStore.recordStickerUsed() }
                    },
                    onBack = {
                        currentScreen = if (screen.page.isFreeDraw) {
                            AppScreen.Home
                        } else {
                            AppScreen.PageDetail(screen.page)
                        }
                    }
                )
            }

            AppScreen.ColorLab -> {
                ColorLabScreen(
                    language = settings.language,
                    soundManager = soundManager,
                    onUseMixedColor = { mixed ->
                        scope.launch {
                            settingsStore.addCustomMixedColor(mixed)
                            currentScreen = AppScreen.Studio(
                                page = ColoringPagesRepository.pages.first(),
                                initialSelectedColor = mixed
                            )
                        }
                    },
                    onBack = { currentScreen = AppScreen.Home }
                )
            }

            AppScreen.Gallery -> {
                GalleryScreen(
                    language = settings.language,
                    artworks = savedArtworks,
                    onContinueArtwork = { art ->
                        scope.launch {
                            val page = ColoringPagesRepository.findById(art.pageId)
                            val fill = artworkStorage.loadMutableBitmap(art.fillPath)
                            val overlay = artworkStorage.loadMutableBitmap(art.overlayPath)
                            currentScreen = AppScreen.Studio(
                                page = page,
                                artworkId = art.id,
                                initialFill = fill,
                                initialOverlay = overlay
                            )
                        }
                    },
                    onRequestShare = { art ->
                        shareTargetArtwork = art
                    },
                    onRequestExport = { art ->
                        pendingGate = PendingGateAction(GateActionType.EXPORT_ARTWORK, art)
                    },
                    onRequestPrint = { art ->
                        pendingGate = PendingGateAction(GateActionType.PRINT_ARTWORK, art)
                    },
                    onRequestDelete = { art ->
                        pendingGate = PendingGateAction(GateActionType.DELETE_ARTWORK, art)
                    },
                    onSpeakArtworkTitle = { titleVi, titleEn ->
                        soundManager.speak(titleVi, titleEn, settings.language)
                    },
                    onBack = { currentScreen = AppScreen.Home }
                )
            }

            AppScreen.StickerAlbum -> {
                StickerAlbumScreen(
                    settings = settings,
                    savedArtworks = savedArtworks,
                    soundManager = soundManager,
                    onOpenUnlockedPage = { page ->
                        soundManager.playClick()
                        currentScreen = AppScreen.PageDetail(page)
                    },
                    onBack = { currentScreen = AppScreen.Home }
                )
            }

            AppScreen.ParentCorner -> {
                ParentCornerScreen(
                    settings = settings,
                    savedCount = savedArtworks.size,
                    soundManager = soundManager,
                    onSetAgeMode = { mode -> scope.launch { settingsStore.setAgeMode(mode) } },
                    onSetLanguage = { lang -> scope.launch { settingsStore.setLanguage(lang) } },
                    onSetSound = { en -> scope.launch { settingsStore.setSoundEnabled(en) } },
                    onSetVoice = { en -> scope.launch { settingsStore.setVoiceEnabled(en) } },
                    onSetVoiceStyle = { style -> scope.launch { settingsStore.setVoiceStyle(style) } },
                    onSetPreferredViVoice = { v -> scope.launch { settingsStore.setPreferredViVoice(v) } },
                    onSetPreferredEnVoice = { v -> scope.launch { settingsStore.setPreferredEnVoice(v) } },
                    onSetSmartBumper = { en -> scope.launch { settingsStore.setSmartBumper(en) } },
                    onSetUnlockAllPages = { en -> scope.launch { settingsStore.setUnlockAllPages(en) } },
                    onSetPreviewTetEvent = { en -> scope.launch { settingsStore.setPreviewTetEvent(en) } },
                    onSetEyeRestMinutes = { m -> scope.launch { settingsStore.setEyeRestMinutes(m) } },
                    onPrintBlankPage = { p -> artworkStorage.printBlankLineArt(p, context) },
                    onPrintColoringPack = { packTitle, packPages ->
                        artworkStorage.printColoringPack(packTitle, packPages, settings.language, context)
                    },
                    onDeleteAllData = {
                        scope.launch {
                            artworkStorage.deleteAllArtworks()
                            settingsStore.clearCustomColors()
                            savedArtworks = emptyList()
                            Toast.makeText(
                                context,
                                settings.language.primary("Đã xóa toàn bộ dữ liệu!", "All local data deleted!"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onBack = { currentScreen = AppScreen.Home }
                )
            }
        }

        // Kid-Safe Share Artwork Dialog (Post to Showcase OR Send Externally behind Parental Gate)
        shareTargetArtwork?.let { art ->
            ShareArtworkDialog(
                language = settings.language,
                onPostToShowcase = { name, emoji, bgHex ->
                    scope.launch {
                        val post = ShowcaseEntry(
                            id = "user_${art.id}",
                            pageId = art.pageId,
                            authorName = name,
                            avatarEmoji = emoji,
                            avatarBgHex = bgHex,
                            style = null,
                            baseLikes = 1,
                            createdAtMillis = System.currentTimeMillis(),
                            customImagePath = art.thumbnailPath,
                            isUserPost = true
                        )
                        settingsStore.addUserShowcasePost(post)
                        soundManager.playCelebrate()
                        Toast.makeText(
                            context,
                            settings.language.primary(
                                "Đã đăng tranh lên Bảng Tranh Bé!",
                                "Posted to Kids Showcase!"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                        shareTargetArtwork = null
                    }
                },
                onShareExternalWithGate = {
                    val target = art
                    shareTargetArtwork = null
                    pendingGate = PendingGateAction(GateActionType.SHARE_EXTERNAL_ARTWORK, target)
                },
                onDismiss = { shareTargetArtwork = null }
            )
        }

        pendingGate?.let { gate ->
            ParentalGateDialog(
                language = settings.language,
                onSuccess = {
                    val action = gate
                    pendingGate = null
                    when (action.type) {
                        GateActionType.OPEN_PARENT_CORNER -> {
                            currentScreen = AppScreen.ParentCorner
                        }

                        GateActionType.EXPORT_ARTWORK -> {
                            action.artwork?.let { art ->
                                val needsLegacyWritePerm =
                                    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        ) != PackageManager.PERMISSION_GRANTED
                                if (needsLegacyWritePerm) {
                                    pendingPermissionExport = art
                                    exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                } else {
                                    scope.launch {
                                        val ok = artworkStorage.exportToGallery(art)
                                        val msg = if (ok) {
                                            settings.language.primary(
                                                "Đã lưu ảnh vào Thư viện (Pictures/BeTapTo)!",
                                                "Saved to Photos (Pictures/BeTapTo)!"
                                            )
                                        } else {
                                            settings.language.primary(
                                                "Không thể xuất ảnh lúc này.",
                                                "Could not export image."
                                            )
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }

                        GateActionType.PRINT_ARTWORK -> {
                            action.artwork?.let { art ->
                                artworkStorage.printArtwork(art, context)
                            }
                        }

                        GateActionType.DELETE_ARTWORK -> {
                            action.artwork?.let { art ->
                                scope.launch {
                                    artworkStorage.deleteArtwork(art.id)
                                    settingsStore.removeUserShowcasePost("user_${art.id}")
                                    savedArtworks = artworkStorage.loadAllArtworks()
                                    Toast.makeText(
                                        context,
                                        settings.language.primary("Đã xóa bức tranh.", "Artwork deleted."),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }

                        GateActionType.SHARE_EXTERNAL_ARTWORK -> {
                            val art = action.artwork
                            val path = art?.thumbnailPath ?: action.shareImagePath
                            val title = if (art != null) {
                                settings.language.primary(
                                    "Tranh tô màu của bé: ${art.titleVi}",
                                    "KidColor Artwork: ${art.titleEn}"
                                )
                            } else {
                                action.shareTitle.orEmpty()
                            }
                            if (path != null) {
                                artworkStorage.shareImageFile(path, title, context)
                            }
                        }
                    }
                },
                onDismiss = { pendingGate = null }
            )
        }

        if (showEyeRest && settings.eyeRestMinutes > 0) {
            BackHandler(enabled = true) {
                showEyeRest = false
            }
            EyeRestOverlay(
                language = settings.language,
                minutesPlayed = settings.eyeRestMinutes,
                onContinue = { showEyeRest = false }
            )
        }
    }
}
