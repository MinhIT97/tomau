package vn.tomau.kids

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ArtworkStorage
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.SettingsStore
import vn.tomau.kids.data.ShowcaseEntry
import vn.tomau.kids.data.SoundManager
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
    val artwork: SavedArtwork? = null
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
    var showEyeRest by remember { mutableStateOf(false) }

    LaunchedEffect(settings.soundEnabled, settings.voiceEnabled) {
        soundManager.soundEnabled = settings.soundEnabled
        soundManager.voiceEnabled = settings.voiceEnabled
    }

    LaunchedEffect(Unit) {
        savedArtworks = artworkStorage.loadAllArtworks()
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

    BackHandler(enabled = currentScreen !is AppScreen.Home) {
        soundManager.playClick()
        currentScreen = when (val s = currentScreen) {
            is AppScreen.Studio -> {
                if (s.page.isFreeDraw) AppScreen.Home else AppScreen.PageDetail(s.page)
            }
            else -> AppScreen.Home
        }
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
                    onOpenParentCorner = {
                        pendingGate = PendingGateAction(GateActionType.OPEN_PARENT_CORNER)
                    },
                    onSelectAgeMode = { mode ->
                        if (settings.ageMode != mode) {
                            soundManager.playClick()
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
                                val blankSaved = artworkStorage.saveArtwork(null, screen.page, null, null)
                                savedArtworks = artworkStorage.loadAllArtworks()
                                pendingGate = PendingGateAction(GateActionType.SHARE_EXTERNAL_ARTWORK, blankSaved)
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
                        val saved = artworkStorage.saveArtwork(id, page, fill, overlay)
                        savedArtworks = artworkStorage.loadAllArtworks()
                        saved.id
                    },
                    onShareCurrent = { id, page, fill, overlay ->
                        val saved = artworkStorage.saveArtwork(id, page, fill, overlay)
                        savedArtworks = artworkStorage.loadAllArtworks()
                        shareTargetArtwork = saved
                        saved.id
                    },
                    onSaveCustomColor = { custom ->
                        scope.launch { settingsStore.addCustomMixedColor(custom) }
                    },
                    onToggleSmartBumper = { enabled ->
                        scope.launch { settingsStore.setSmartBumper(enabled) }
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
                    onBack = { currentScreen = AppScreen.Home }
                )
            }

            AppScreen.ParentCorner -> {
                ParentCornerScreen(
                    settings = settings,
                    savedCount = savedArtworks.size,
                    onSetAgeMode = { mode -> scope.launch { settingsStore.setAgeMode(mode) } },
                    onSetLanguage = { lang -> scope.launch { settingsStore.setLanguage(lang) } },
                    onSetSound = { en -> scope.launch { settingsStore.setSoundEnabled(en) } },
                    onSetVoice = { en -> scope.launch { settingsStore.setVoiceEnabled(en) } },
                    onSetSmartBumper = { en -> scope.launch { settingsStore.setSmartBumper(en) } },
                    onSetEyeRestMinutes = { m -> scope.launch { settingsStore.setEyeRestMinutes(m) } },
                    onPrintBlankPage = { p -> artworkStorage.printBlankLineArt(p, context) },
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

                        GateActionType.PRINT_ARTWORK -> {
                            action.artwork?.let { art ->
                                artworkStorage.printArtwork(art, context)
                            }
                        }

                        GateActionType.DELETE_ARTWORK -> {
                            action.artwork?.let { art ->
                                scope.launch {
                                    artworkStorage.deleteArtwork(art.id)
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
                            action.artwork?.let { art ->
                                artworkStorage.shareImageFile(
                                    art.thumbnailPath,
                                    settings.language.primary(
                                        "Tranh tô màu của bé: ${art.titleVi}",
                                        "KidColor Artwork: ${art.titleEn}"
                                    ),
                                    context
                                )
                            }
                        }
                    }
                },
                onDismiss = { pendingGate = null }
            )
        }

        if (showEyeRest && settings.eyeRestMinutes > 0) {
            EyeRestOverlay(
                language = settings.language,
                minutesPlayed = settings.eyeRestMinutes,
                onContinue = { showEyeRest = false }
            )
        }
    }
}
