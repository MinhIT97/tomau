package vn.tomau.kids.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ArtworkFrame
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColorPalette
import vn.tomau.kids.data.ColorThemePack
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.RegionInfo
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.StickerType
import vn.tomau.kids.data.StudioPlayMode
import vn.tomau.kids.data.TracingGuide
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.components.ArtistMixerDialog
import vn.tomau.kids.ui.components.ArtistPaletteTray
import vn.tomau.kids.ui.components.ColoringCanvasController
import vn.tomau.kids.ui.components.DrawingCanvas
import vn.tomau.kids.ui.theme.KidColors
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ColoringStudioScreen(
    page: ColoringPage,
    initialArtworkId: String?,
    initialFill: Bitmap?,
    initialOverlay: Bitmap?,
    initialSelectedColor: ColorItem?,
    settings: AppSettings,
    soundManager: SoundManager,
    onSave: suspend (artworkId: String?, page: ColoringPage, fill: Bitmap?, overlay: Bitmap?) -> String,
    onShareCurrent: suspend (artworkId: String?, page: ColoringPage, fill: Bitmap?, overlay: Bitmap?) -> String,
    onSaveCustomColor: (ColorItem) -> Unit,
    onToggleSmartBumper: (Boolean) -> Unit,
    onPageCompleted: (String) -> Unit = {},
    onQuestWin: () -> Unit = {},
    onColorByNumberWin: () -> Unit = {},
    onStickerUsed: () -> Unit = {},
    onSelectColorTheme: (ColorThemePack) -> Unit = {},
    onSelectFrame: (ArtworkFrame) -> Unit = {},
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val lang = settings.language
    val isToddler = settings.ageMode == AgeMode.TODDLER_2_4

    val controller = remember(page.id, initialArtworkId) {
        ColoringCanvasController(page, initialFill, initialOverlay)
    }

    var currentArtworkId by remember { mutableStateOf(initialArtworkId) }
    var activeBrush by remember(page.id) {
        mutableStateOf(if (page.isFreeDraw) BrushType.CRAYON else BrushType.FILL_BUCKET)
    }
    var activeTheme by remember(settings.selectedColorTheme) { mutableStateOf(settings.selectedColorTheme) }
    var activeFrame by remember(settings.selectedFrame) { mutableStateOf(settings.selectedFrame) }
    var activeTracingGuide by remember(page.id) { mutableStateOf(TracingGuide.NONE) }
    var showTracingMenu by remember(page.id) { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showFramePicker by remember { mutableStateOf(false) }

    val palette = remember(activeTheme, isToddler, settings.customMixedColors) {
        val base = when (activeTheme) {
            ColorThemePack.CLASSIC -> if (isToddler) ColorPalette.toddlerColors else ColorPalette.defaultColors
            ColorThemePack.CANDY_PASTEL -> ColorPalette.candyPastelColors
            ColorThemePack.GALAXY_NEON -> ColorPalette.galaxyNeonColors
        }
        settings.customMixedColors + base
    }
    var selectedColorItem by remember(page.id, initialArtworkId, initialSelectedColor) {
        mutableStateOf(initialSelectedColor ?: palette.first())
    }
    var brushSize by remember(isToddler) { mutableFloatStateOf(if (isToddler) 32f else 22f) }
    var selectedSticker by remember { mutableStateOf(StickerType.STAR) }
    var smartBumper by remember(settings.smartBumperEnabled) { mutableStateOf(settings.smartBumperEnabled) }
    var isDrawingActive by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var feedbackChip by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showFactDialog by remember { mutableStateOf(false) }
    var showArtistMixer by remember { mutableStateOf(false) }
    var showSamplePeek by remember { mutableStateOf(false) }
    var isAnimatingLivingArt by remember { mutableStateOf(false) }
    val bounceAnim = remember { Animatable(0f) }
    val confettiAnim = remember { Animatable(0f) }

    var playMode by remember(page.id) { mutableStateOf(StudioPlayMode.FREE) }
    var questSteps by remember(page.id) { mutableStateOf<List<Pair<RegionInfo, ColorItem>>>(emptyList()) }
    var questIndex by remember(page.id) { mutableIntStateOf(0) }
    var questWonOnce by remember(page.id) { mutableStateOf(false) }
    var numberWonOnce by remember(page.id) { mutableStateOf(false) }
    var hasRecordedCompletion by remember(page.id, initialArtworkId) {
        mutableStateOf(settings.completedPageIds.contains(page.id))
    }

    val numberPalette = remember(isToddler) {
        val targetIds = if (isToddler) {
            listOf("coral", "yellow", "green", "sky")
        } else {
            listOf("coral", "orange", "yellow", "green", "sky", "purple")
        }
        val byId = ColorPalette.defaultColors.associateBy { it.id }
        targetIds.mapNotNull { byId[it] }.ifEmpty { ColorPalette.defaultColors.take(targetIds.size) }
    }
    val numberBadgesMap = remember(numberPalette) {
        numberPalette.mapIndexed { idx, item -> item.id to (idx + 1) }.toMap()
    }
    val questColorPool = remember(isToddler) {
        val pool = (if (isToddler) ColorPalette.toddlerColors else ColorPalette.defaultColors)
            .filter { it.id != "white" && it.id != "dark" }
        pool.ifEmpty { ColorPalette.defaultColors.take(6) }
    }
    val activeQuestStep = if (playMode == StudioPlayMode.COLOR_QUEST) {
        questSteps.getOrNull(questIndex)
    } else {
        null
    }
    val selectedNumberSlot = remember(playMode, selectedColorItem, numberPalette) {
        val idx = numberPalette.indexOfFirst { it.id == selectedColorItem.id }
        if (idx >= 0) idx else 0
    }

    fun flashTip(text: String) {
        feedbackChip = text
    }

    fun startColorQuest(ignoreAlreadyColored: Boolean = false) {
        val uncolored = controller.interiorRegions
            .filter {
                it.pixelCount >= 260 &&
                    (ignoreAlreadyColored || !controller.coloredRegionIds.contains(it.id))
            }
        val preferredMin = if (isToddler) 1200 else 650
        val largeFirst = uncolored.filter { it.pixelCount >= preferredMin }
        val candidates = (if (largeFirst.size >= 2) largeFirst else uncolored)
            .sortedByDescending { it.pixelCount }
        playMode = StudioPlayMode.COLOR_QUEST
        activeBrush = BrushType.FILL_BUCKET
        controller.isPanMode = false
        if (candidates.isEmpty()) {
            questSteps = emptyList()
            questIndex = 0
            val msgVi = "Tranh tô gần kín rồi! Bấm Xóa hoặc chọn tranh mới nhé."
            val msgEn = "Almost colored! Clear or open a new page to play."
            flashTip(lang.pick(msgVi, msgEn))
            soundManager.speak(msgVi, msgEn, lang)
            return
        }
        val stepTargetCount = if (isToddler) 3 else 5
        val pickedRegions = candidates.take(10).shuffled().take(stepTargetCount)
        val shuffledColors = questColorPool.shuffled()
        val steps = pickedRegions.mapIndexed { idx, reg ->
            reg to shuffledColors[idx % shuffledColors.size]
        }
        questSteps = steps
        questIndex = 0
        questWonOnce = false
        val firstColor = steps.first().second
        soundManager.playClick()
        soundManager.speak(
            "Tìm và tô! Đầu tiên chọn màu ${firstColor.nameVi}, rồi chạm vào phần hình đang phát sáng nhé!",
            "Find and color! First pick ${firstColor.nameEn}, then tap the glowing part!",
            lang
        )
    }

    fun startColorByNumber() {
        playMode = StudioPlayMode.COLOR_BY_NUMBER
        activeBrush = BrushType.FILL_BUCKET
        controller.isPanMode = false
        if (numberPalette.none { it.id == selectedColorItem.id } && numberPalette.isNotEmpty()) {
            selectedColorItem = numberPalette.first()
        }
        soundManager.playClick()
        soundManager.speak(
            "Chế độ tô theo số! Bé hãy chọn màu theo số 1 đến ${numberPalette.size} nhé!",
            "Color by number! Match numbers 1 to ${numberPalette.size} on the picture!",
            lang
        )
    }

    LaunchedEffect(controller, isToddler) {
        controller.configureNumberPuzzle(
            maxColors = if (isToddler) 4 else 6,
            minPixels = if (isToddler) 600 else 260
        )
    }

    suspend fun saveSnapshot(
        saver: suspend (String?, ColoringPage, Bitmap?, Bitmap?) -> String
    ): String {
        val fillSnap = if (!controller.isDisposed && !controller.fillBitmap.isRecycled) {
            controller.fillBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            null
        }
        val overlaySnap = if (!controller.isDisposed && !controller.overlayBitmap.isRecycled) {
            controller.overlayBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            null
        }
        return try {
            saver(currentArtworkId, page, fillSnap, overlaySnap)
        } finally {
            fillSnap?.recycle()
            overlaySnap?.recycle()
        }
    }

    fun triggerSaveAndBack() {
        if (isSaving) return
        isSaving = true
        soundManager.playClick()
        scope.launch {
            try {
                if (controller.isDirty) {
                    currentArtworkId = saveSnapshot(onSave)
                    controller.isDirty = false
                }
                onBack()
            } finally {
                isSaving = false
            }
        }
    }

    BackHandler(enabled = !isSaving) {
        triggerSaveAndBack()
    }

    LaunchedEffect(feedbackChip) {
        if (feedbackChip != null) {
            delay(1800)
            feedbackChip = null
        }
    }

    LaunchedEffect(controller.progressPercent, page.id) {
        if (!page.isFreeDraw && controller.progressPercent >= 85 && !hasRecordedCompletion) {
            hasRecordedCompletion = true
            onPageCompleted(page.id)
            isAnimatingLivingArt = true
            flashTip(
                lang.pick(
                    "Hoàn thành bức tranh! +3 Sao!",
                    "Masterpiece complete! +3 Stars!"
                )
            )
        }
    }

    LaunchedEffect(controller.coloredRegionIds, playMode, page.id) {
        if (
            playMode == StudioPlayMode.COLOR_BY_NUMBER &&
            !page.isFreeDraw &&
            controller.colorByNumberMap.isNotEmpty() &&
            controller.colorByNumberMap.keys.all { controller.coloredRegionIds.contains(it) } &&
            !numberWonOnce
        ) {
            numberWonOnce = true
            onColorByNumberWin()
            isAnimatingLivingArt = true
            flashTip(
                lang.pick(
                    "Tuyệt vời! Hoàn thành Tô theo số!",
                    "Awesome! Color by Number done!"
                )
            )
        }
    }

    LaunchedEffect(isAnimatingLivingArt) {
        if (isAnimatingLivingArt) {
            soundManager.playCelebrate()
            soundManager.speak(page.factVi, page.factEn, lang)
            launch {
                confettiAnim.snapTo(0f)
                confettiAnim.animateTo(1f, tween(2400))
            }
            bounceAnim.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(420, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            bounceAnim.snapTo(0f)
            confettiAnim.snapTo(0f)
        }
    }

    LaunchedEffect(isAnimatingLivingArt) {
        if (isAnimatingLivingArt) {
            delay(2800)
            isAnimatingLivingArt = false
        }
    }

    val confettiSeeds = remember {
        List(30) { Triple(Random.nextFloat(), Random.nextFloat() * 0.4f, it) }
    }
    val confettiColors = listOf(
        KidColors.Coral, KidColors.Sunny, KidColors.Teal,
        KidColors.Sky, KidColors.Grape, Color(0xFFFF75B5)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(page.cardTintColor, KidColors.PaperCream)
                )
            )
    ) {
        // Spacious Top Bar (title never gets squeezed!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isDrawingActive) 0.4f else 1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(
                    enabled = !isSaving,
                    onClick = { triggerSaveAndBack() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = KidColors.InkSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Full readable title pill
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clickable {
                        soundManager.playPop()
                        soundManager.speak(page.titleVi, page.titleEn, lang)
                        showFactDialog = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = page.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lang.primary(page.titleVi, page.titleEn),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KidColors.InkSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Undo
            Surface(
                shape = CircleShape,
                color = if (controller.canUndo) KidColors.SoftYellow else Color(0xFFECEFF1),
                shadowElevation = if (controller.canUndo) 2.dp else 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                IconButton(
                    enabled = controller.canUndo && !controller.isRestoring,
                    onClick = {
                        scope.launch {
                            if (controller.undo()) soundManager.playUndo()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (controller.canUndo) KidColors.InkSlate else Color(0xFFB0BEC5),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!isToddler) {
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = if (controller.canRedo) KidColors.SoftYellow else Color(0xFFECEFF1),
                    shadowElevation = if (controller.canRedo) 2.dp else 0.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(
                        enabled = controller.canRedo && !controller.isRestoring,
                        onClick = {
                            scope.launch {
                                if (controller.redo()) soundManager.playClick()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            tint = if (controller.canRedo) KidColors.InkSlate else Color(0xFFB0BEC5),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(5.dp))

            // Animate Living Art
            Surface(
                shape = CircleShape,
                color = KidColors.SoftLavender,
                shadowElevation = 2.dp,
                modifier = Modifier.size(40.dp)
            ) {
                IconButton(onClick = { isAnimatingLivingArt = true }) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = "Animate",
                        tint = KidColors.Grape,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(5.dp))

            // Save button
            Surface(
                shape = CircleShape,
                color = KidColors.Leaf,
                shadowElevation = 3.dp,
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            try {
                                currentArtworkId = saveSnapshot(onSave)
                                controller.isDirty = false
                                soundManager.playCelebrate()
                                flashTip(lang.primary("Đã lưu vào Phòng tranh!", "Saved to Gallery!"))
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = "Save",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (!page.isFreeDraw) {
            // Compact Learning Mode Bar + Progress % & Stars badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isDrawingActive) 0.4f else 1f)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeModeChip(
                        label = lang.primary("Tự do", "Free"),
                        selected = playMode == StudioPlayMode.FREE,
                        activeColor = KidColors.Teal,
                        onClick = {
                            playMode = StudioPlayMode.FREE
                            soundManager.playClick()
                        }
                    )
                    ModeModeChip(
                        label = lang.primary("Tìm & Tô", "Quest"),
                        selected = playMode == StudioPlayMode.COLOR_QUEST,
                        activeColor = Color(0xFFFF8C2B),
                        onClick = { startColorQuest() }
                    )
                    ModeModeChip(
                        label = lang.primary("Số 1·2·3", "1·2·3"),
                        selected = playMode == StudioPlayMode.COLOR_BY_NUMBER,
                        activeColor = KidColors.Grape,
                        onClick = { startColorByNumber() }
                    )
                }

                val stars = controller.starsEarned
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (stars >= 3) KidColors.SoftYellow else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .border(
                            width = 1.5.dp,
                            color = if (stars >= 3) KidColors.Sunny else Color(0xFFE7DBC8),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            soundManager.playPop()
                            flashTip(
                                lang.pick(
                                    "Đã tô ${controller.progressPercent}% (${stars}/3 sao)",
                                    "${controller.progressPercent}% colored (${stars}/3 stars)"
                                )
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (idx < stars) Color(0xFFFFB300) else Color(0xFFD7DEE6),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${controller.progressPercent}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate
                        )
                    }
                }
            }

            if (playMode == StudioPlayMode.COLOR_QUEST) {
                val step = activeQuestStep
                val hasRightColor = step != null &&
                    selectedColorItem.id == step.second.id &&
                    activeBrush != BrushType.ERASER
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (hasRightColor) KidColors.SoftMint else Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .border(
                            2.dp,
                            when {
                                hasRightColor -> KidColors.Teal
                                step != null -> step.second.color
                                else -> KidColors.Leaf
                            },
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            if (step != null) {
                                if (!hasRightColor) {
                                    selectedColorItem = step.second
                                    activeBrush = BrushType.FILL_BUCKET
                                    controller.isPanMode = false
                                    soundManager.playPop()
                                    soundManager.speak(
                                        "Đã chọn ${step.second.nameVi}! Giờ chạm vào phần hình đang sáng nhé!",
                                        "Picked ${step.second.nameEn}! Now tap the glowing part on the picture!",
                                        lang
                                    )
                                } else {
                                    soundManager.speak(
                                        "Chạm vào phần hình đang phát sáng ngôi sao trên tranh nhé!",
                                        "Tap the glowing starred shape on the picture!",
                                        lang
                                    )
                                }
                            } else {
                                startColorQuest()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = step.second.color.copy(alpha = 0.16f),
                                modifier = Modifier.border(
                                    1.5.dp,
                                    step.second.color,
                                    RoundedCornerShape(12.dp)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(step.second.color)
                                            .border(1.5.dp, KidColors.InkSlate, CircleShape)
                                    )
                                    if (!hasRightColor) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = lang.primary("Chọn", "Pick"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasRightColor) {
                                    lang.pick(
                                        "${questIndex + 1}/${questSteps.size} · Đúng màu rồi! Giờ chạm vào hình đang sáng ★",
                                        "${questIndex + 1}/${questSteps.size} · Great! Now tap the glowing shape ★"
                                    )
                                } else {
                                    lang.pick(
                                        "${questIndex + 1}/${questSteps.size} · Chọn màu ${step.second.nameVi} (bấm ở đây hoặc khay dưới)",
                                        "${questIndex + 1}/${questSteps.size} · Pick ${step.second.nameEn} (tap chip or tray)"
                                    )
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Repeat hint",
                                tint = page.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (questSteps.isNotEmpty() && questIndex >= questSteps.size) {
                                    lang.pick("Hoan hô! Hoàn thành thử thách! Chạm để chơi tiếp", "Yay! Quest complete! Tap to play more")
                                } else {
                                    lang.pick("Chạm để bắt đầu Tìm & Tô vùng mới!", "Tap to start a new Color Quest!")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else if (playMode == StudioPlayMode.COLOR_BY_NUMBER) {
                val totalNums = controller.colorByNumberMap.size
                val solvedNums = controller.colorByNumberMap.keys.count {
                    controller.coloredRegionIds.contains(it)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KidColors.SoftLavender,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .border(1.5.dp, KidColors.Grape.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = lang.pick(
                                "Chọn màu số 1–${numberPalette.size} rồi chạm đúng vùng sáng trên tranh",
                                "Pick well 1–${numberPalette.size} and tap glowing numbers"
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = KidColors.InkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$solvedNums/$totalNums",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.Grape
                        )
                    }
                }
            }
        }

        // Responsive workspace: Portrait (Canvas top + Dock bottom) OR Landscape (Canvas left + Dock right)
        val easelContent: @Composable (Modifier) -> Unit = { boxMod ->
            Box(
                modifier = boxMod,
                contentAlignment = Alignment.Center
            ) {
                val b = bounceAnim.value
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 10.dp,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .border(3.dp, Color.White, RoundedCornerShape(28.dp))
                        .graphicsLayer {
                            if (isAnimatingLivingArt) {
                                val s = 1f + b * 0.045f
                                scaleX = s
                                scaleY = s
                                rotationZ = (b - 0.5f) * 3.5f
                                translationY = -b * 18f
                            }
                        }
                ) {
                    DrawingCanvas(
                        controller = controller,
                        brush = activeBrush,
                        selectedColor = selectedColorItem.color,
                        brushSize = brushSize,
                        selectedSticker = selectedSticker,
                        smartBumper = smartBumper,
                        onFillFeedback = { soundManager.playPop() },
                        onStrokeSound = { soundManager.playClick() },
                        onStickerFeedback = { st ->
                            onStickerUsed()
                            soundManager.playSticker()
                            soundManager.speak(st.labelVi, st.labelEn, lang)
                            flashTip(lang.pick(st.labelVi, st.labelEn))
                        },
                        onDrawingActiveChanged = { active -> isDrawingActive = active },
                        playMode = playMode,
                        questTargetRegionId = activeQuestStep?.first?.id,
                        questTargetColor = activeQuestStep?.second?.color,
                        onQuestMatch = {
                            val nextIdx = questIndex + 1
                            questIndex = nextIdx
                            if (nextIdx >= questSteps.size) {
                                if (!questWonOnce) {
                                    questWonOnce = true
                                    onQuestWin()
                                }
                                isAnimatingLivingArt = true
                                flashTip(
                                    lang.pick(
                                        "Hoan hô! Bé giải xong Tìm & Tô!",
                                        "Hooray! Color Quest Complete!"
                                    )
                                )
                            } else {
                                soundManager.playSparkle()
                                val nextColor = questSteps[nextIdx].second
                                flashTip(
                                    lang.pick(
                                        "Đúng rồi! Giờ tìm màu ${nextColor.nameVi}",
                                        "Great! Next: ${nextColor.nameEn}"
                                    )
                                )
                                soundManager.speak(
                                    "Giỏi lắm! Giờ chọn màu ${nextColor.nameVi}, rồi chạm vào hình phát sáng ngôi sao nhé!",
                                    "Awesome! Next pick ${nextColor.nameEn}, then tap the glowing starred shape!",
                                    lang
                                )
                            }
                        },
                        onQuestWrongColor = {
                            val targetColor = activeQuestStep?.second ?: return@DrawingCanvas
                            soundManager.playUndo()
                            flashTip(
                                lang.pick(
                                    "Hãy chọn màu ${targetColor.nameVi} nhé!",
                                    "Pick ${targetColor.nameEn}!"
                                )
                            )
                            soundManager.speak(
                                "Ôi chưa đúng màu rồi! Bé hãy chọn màu ${targetColor.nameVi} nhé!",
                                "Almost! Try picking ${targetColor.nameEn}!",
                                lang
                            )
                        },
                        onQuestWrongRegion = {
                            val targetColor = activeQuestStep?.second
                            val hasRightColor = targetColor != null && selectedColorItem.id == targetColor.id
                            soundManager.playUndo()
                            if (targetColor != null && !hasRightColor) {
                                flashTip(
                                    lang.pick(
                                        "Bước 1: Chọn màu ${targetColor.nameVi} trước nhé!",
                                        "Step 1: Pick ${targetColor.nameEn} first!"
                                    )
                                )
                                soundManager.speak(
                                    "Bé chọn màu ${targetColor.nameVi} trước, rồi chạm vào hình phát sáng nhé!",
                                    "Pick ${targetColor.nameEn} first, then tap the glowing shape!",
                                    lang
                                )
                            } else {
                                flashTip(
                                    lang.pick(
                                        "Chạm vào vùng ĐANG PHÁT SÁNG ★ trên tranh nhé!",
                                        "Tap the GLOWING starred shape ★ on the picture!"
                                    )
                                )
                                soundManager.speak(
                                    "Hãy chạm vào phần hình đang phát sáng ngôi sao kia kìa bé!",
                                    "Tap the glowing starred shape on the picture!",
                                    lang
                                )
                            }
                        },
                        selectedNumberSlot = selectedNumberSlot,
                        onNumberMatch = { matchedNum ->
                            soundManager.playSparkle()
                            flashTip(lang.pick("Đúng số $matchedNum rồi!", "Number $matchedNum matched!"))
                        },
                        onNumberMismatch = { neededNum ->
                            val neededColor = numberPalette.getOrNull(neededNum - 1)
                            soundManager.playUndo()
                            val msgVi = if (neededColor != null) {
                                "Số $neededNum dùng màu ${neededColor.nameVi} nha bé!"
                            } else {
                                "Hãy chọn màu số $neededNum nhé!"
                            }
                            val msgEn = if (neededColor != null) {
                                "Number $neededNum needs ${neededColor.nameEn}!"
                            } else {
                                "Pick color number $neededNum!"
                            }
                            flashTip(lang.pick(msgVi, msgEn))
                            soundManager.speak(msgVi, msgEn, lang)
                        },
                        tracingGuide = activeTracingGuide,
                        activeFrame = if (isToddler) ArtworkFrame.NONE else activeFrame,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isAnimatingLivingArt) {
                    val p = confettiAnim.value
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        confettiSeeds.forEach { (rx, delayFrac, idx) ->
                            val localP = ((p - delayFrac) / (1f - delayFrac)).coerceIn(0f, 1f)
                            if (localP > 0f && localP < 1f) {
                                val cx = size.width * rx + sin(localP * 10f + idx) * 28f
                                val cy = size.height * localP * 0.95f
                                drawCircle(
                                    color = confettiColors[idx % confettiColors.size].copy(alpha = 1f - localP * 0.6f),
                                    radius = 9f + (idx % 4) * 3f,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = feedbackChip != null && !isDrawingActive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = KidColors.InkSlate.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = feedbackChip.orEmpty(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }

                // Reference Sample Color Peek (non-blocking mini preview card on top-end of canvas)
                if (!page.isFreeDraw && page.previewResId != 0) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isDrawingActive && !isAnimatingLivingArt,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        if (showSamplePeek) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .width(128.dp)
                                    .border(2.5.dp, page.accentColor, RoundedCornerShape(20.dp))
                                    .clickable {
                                        showSamplePeek = false
                                        soundManager.playClick()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lang.primary("Mẫu gợi ý", "Sample"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close sample",
                                            tint = KidColors.MutedInk,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Image(
                                        painter = painterResource(id = page.previewResId),
                                        contentDescription = page.titleVi,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xE6FFFFFF),
                                shadowElevation = 5.dp,
                                modifier = Modifier
                                    .border(1.5.dp, page.accentColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        showSamplePeek = true
                                        soundManager.playPop()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 5.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = page.previewResId),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = lang.primary("Mẫu", "Sample"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KidColors.InkSlate
                                    )
                                }
                            }
                        }
                    }
                } else if (page.isFreeDraw) {
                    // Guided Tracing Overlay Picker in Free Draw (uses TopEnd slot cleanly without extra bars)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isDrawingActive && !isAnimatingLivingArt,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        if (showTracingMenu) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .width(150.dp)
                                    .border(2.dp, KidColors.Grape, RoundedCornerShape(18.dp))
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lang.primary("Nét tập vẽ", "Trace Guide"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = KidColors.MutedInk,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { showTracingMenu = false }
                                        )
                                    }
                                    TracingGuide.entries.forEach { guide ->
                                        val selected = activeTracingGuide == guide
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) KidColors.SoftLavender else KidColors.PaperCream,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    activeTracingGuide = guide
                                                    showTracingMenu = false
                                                    soundManager.playPop()
                                                    if (guide != TracingGuide.NONE) {
                                                        soundManager.speak(guide.labelVi, guide.labelEn, lang)
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = lang.primary(guide.labelVi, guide.labelEn),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) KidColors.Grape else KidColors.InkSlate,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (activeTracingGuide == TracingGuide.NONE) Color(0xE6FFFFFF) else KidColors.SoftLavender,
                                shadowElevation = 5.dp,
                                modifier = Modifier
                                    .border(1.5.dp, KidColors.Grape.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        showTracingMenu = true
                                        soundManager.playPop()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = KidColors.Grape,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (activeTracingGuide == TracingGuide.NONE) {
                                            lang.primary("Nét mẫu", "Trace")
                                        } else {
                                            lang.primary(activeTracingGuide.labelVi, activeTracingGuide.labelEn)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KidColors.InkSlate
                                    )
                                }
                            }
                        }
                    }
                }

                // Kid-friendly Zoom & Pan floating controls (hidden while actively drawing)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isDrawingActive && !isAnimatingLivingArt,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    val isZoomed = controller.zoomScale > 1.02f
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xE6FFFFFF),
                        shadowElevation = 6.dp,
                        modifier = Modifier.border(1.5.dp, Color(0xFFE5D7C3), RoundedCornerShape(22.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            if (isZoomed) {
                                // 1-finger Pan toggle so toddlers can drag zoomed canvas easily
                                Surface(
                                    shape = CircleShape,
                                    color = if (controller.isPanMode) KidColors.Teal else KidColors.SoftPeach,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable {
                                            val next = !controller.isPanMode
                                            controller.isPanMode = next
                                            soundManager.playClick()
                                            if (next) {
                                                flashTip(
                                                    lang.primary(
                                                        "Kéo 1 ngón để di chuyển tranh",
                                                        "Drag with 1 finger to move"
                                                    )
                                                )
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PanTool,
                                            contentDescription = lang.primary("Di chuyển", "Pan"),
                                            tint = if (controller.isPanMode) Color.White else KidColors.InkSlate,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                // Zoom Out
                                Surface(
                                    shape = CircleShape,
                                    color = KidColors.PaperCream,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable {
                                            controller.zoomBy(1f / 1.45f)
                                            soundManager.playClick()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = lang.primary("Thu nhỏ", "Zoom out"),
                                            tint = KidColors.InkSlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Zoom ratio pill (tap to reset to 1x)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = KidColors.SoftYellow,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clickable {
                                            controller.resetZoom()
                                            soundManager.playClick()
                                            flashTip(lang.primary("Về cỡ 1×", "Reset 1×"))
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 9.dp)
                                    ) {
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f×", controller.zoomScale),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                    }
                                }

                                // Zoom In
                                val canZoomIn = controller.zoomScale < ColoringCanvasController.MAX_ZOOM - 0.05f
                                Surface(
                                    shape = CircleShape,
                                    color = if (canZoomIn) KidColors.SoftMint else Color(0xFFECEFF1),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable(enabled = canZoomIn) {
                                            controller.zoomBy(1.45f)
                                            soundManager.playClick()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = lang.primary("Phóng to", "Zoom in"),
                                            tint = if (canZoomIn) Color(0xFF0E8074) else KidColors.MutedInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clickable {
                                            controller.zoomBy(1.8f)
                                            soundManager.playPop()
                                            flashTip(
                                                lang.primary(
                                                    "Đã phóng to · Chạm ✋ hoặc dùng 2 ngón để kéo",
                                                    "Zoomed in · Tap ✋ or use 2 fingers to move"
                                                )
                                            )
                                        }
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = lang.primary("Phóng to", "Zoom in"),
                                        tint = Color(0xFF0E8074),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = lang.primary("Phóng to", "Zoom"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KidColors.InkSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val dockContent: @Composable (Modifier) -> Unit = { dockMod ->
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFFFFFCF6),
                shadowElevation = 14.dp,
                modifier = dockMod.alpha(if (isDrawingActive) 0.45f else 1f)
            ) {
                Column(modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)) {
                    // Active Color Pill + Brush Size + Smart Bumper strip (scrollable on narrow screens)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF5EBD8),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable {
                                    soundManager.playClick()
                                    showArtistMixer = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (activeBrush == BrushType.ERASER) Color.White else selectedColorItem.color)
                                        .border(1.5.dp, KidColors.InkSlate, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeBrush == BrushType.ERASER) {
                                        lang.primary("Cục tẩy", "Eraser")
                                    } else {
                                        lang.primary(selectedColorItem.nameVi, selectedColorItem.nameEn)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!isToddler && activeBrush != BrushType.FILL_BUCKET) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(12f to 11.dp, 24f to 17.dp, 38f to 23.dp).forEach { (sz, dotDp) ->
                                    val active = brushSize == sz
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (active) KidColors.SoftLavender else Color.Transparent)
                                            .clickable {
                                                brushSize = sz
                                                soundManager.playClick()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(dotDp)
                                                .clip(CircleShape)
                                                .background(if (activeBrush == BrushType.ERASER) KidColors.MutedInk else selectedColorItem.color)
                                                .border(1.dp, KidColors.InkSlate.copy(alpha = 0.5f), CircleShape)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFE5EEFF),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable(enabled = !isSaving) {
                                        soundManager.playClick()
                                        isSaving = true
                                        scope.launch {
                                            try {
                                                currentArtworkId = saveSnapshot(onShareCurrent)
                                                controller.isDirty = false
                                            } finally {
                                                isSaving = false
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = Color(0xFF2D6BFF),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = lang.primary("Khoe tranh", "Share"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF2D6BFF)
                                    )
                                }
                            }

                            if (!page.isFreeDraw && playMode == StudioPlayMode.FREE) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (smartBumper) KidColors.SoftMint else Color(0xFFECEFF1),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .border(
                                            width = if (smartBumper) 1.5.dp else 0.dp,
                                            color = if (smartBumper) KidColors.Teal else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            val next = !smartBumper
                                            smartBumper = next
                                            onToggleSmartBumper(next)
                                            soundManager.playClick()
                                            flashTip(
                                                if (next) lang.pick("Giữ nét không lem: BẬT", "Stay in lines: ON")
                                                else lang.pick("Vẽ tự do: TẮT giữ nét", "Stay in lines: OFF")
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = if (smartBumper) Color(0xFF0E8074) else KidColors.MutedInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = lang.primary("Giữ nét", "Safe"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (smartBumper) Color(0xFF0E8074) else KidColors.MutedInk
                                        )
                                    }
                                }
                            }

                            if (!isToddler && playMode == StudioPlayMode.FREE) {
                                // Theme Palette Pack Picker Chip
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (activeTheme == ColorThemePack.CLASSIC) Color(0xFFFFF4D6) else KidColors.SoftLavender,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clickable {
                                            soundManager.playClick()
                                            showThemePicker = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = null,
                                            tint = KidColors.Grape,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = lang.primary(activeTheme.labelVi, activeTheme.labelEn),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                    }
                                }

                                // Decorative Frame Picker Chip
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (activeFrame == ArtworkFrame.NONE) Color(0xFFECEFF1) else Color(0xFFFFF0C2),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clickable {
                                            soundManager.playClick()
                                            showFramePicker = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Collections,
                                            contentDescription = null,
                                            tint = Color(0xFF9C5E00),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (activeFrame == ArtworkFrame.NONE) {
                                                lang.primary("Khung", "Frame")
                                            } else {
                                                lang.primary(activeFrame.labelVi, activeFrame.labelEn)
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.InkSlate
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!isToddler && activeBrush == BrushType.STICKER) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StickerType.entries.forEach { st ->
                                val active = selectedSticker == st
                                val stickerUnlocked = PageUnlockManager.isStickerUnlocked(st, settings)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        !stickerUnlocked -> Color(0xFFECEFF1)
                                        active -> KidColors.SoftYellow
                                        else -> KidColors.PaperCream
                                    },
                                    modifier = Modifier
                                        .height(34.dp)
                                        .border(
                                            width = if (active && stickerUnlocked) 2.dp else 0.dp,
                                            color = if (active && stickerUnlocked) KidColors.Sunny else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            if (stickerUnlocked) {
                                                selectedSticker = st
                                                soundManager.playClick()
                                                soundManager.speak(st.labelVi, st.labelEn, lang)
                                            } else {
                                                soundManager.playUndo()
                                                val msg = lang.pick(
                                                    "Ghép mở 1 Tranh Đặc Biệt để nhận Sticker ${st.labelVi}!",
                                                    "Unlock 1 Special Page for ${st.labelEn} sticker!"
                                                )
                                                flashTip(msg)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!stickerUnlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = KidColors.MutedInk,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = lang.primary(st.labelVi, st.labelEn),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (stickerUnlocked) KidColors.InkSlate else KidColors.MutedInk
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tools = if (playMode != StudioPlayMode.FREE && !page.isFreeDraw) {
                            listOf(
                                ToolItem(BrushType.FILL_BUCKET, Icons.Rounded.FormatColorFill, lang.primary("Đổ màu", "Fill"), Color(0xFF1CC5B7)),
                                ToolItem(BrushType.ERASER, Icons.Rounded.CleaningServices, lang.primary("Tẩy", "Eraser"), Color(0xFF607D8B))
                            )
                        } else if (isToddler) {
                            buildList {
                                if (page.isFreeDraw) {
                                    add(ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)))
                                    add(ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5)))
                                    if (PageUnlockManager.isBrushUnlocked(BrushType.RAINBOW, settings)) {
                                        add(ToolItem(BrushType.RAINBOW, Icons.Rounded.Palette, lang.primary("Cầu vồng", "Rainbow"), Color(0xFFFF5A8A)))
                                    }
                                    add(ToolItem(BrushType.ERASER, Icons.Rounded.CleaningServices, lang.primary("Tẩy", "Eraser"), Color(0xFF607D8B)))
                                } else {
                                    add(ToolItem(BrushType.FILL_BUCKET, Icons.Rounded.FormatColorFill, lang.primary("Đổ màu", "Fill"), Color(0xFF1CC5B7)))
                                    add(ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)))
                                    add(ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5)))
                                    if (PageUnlockManager.isBrushUnlocked(BrushType.RAINBOW, settings)) {
                                        add(ToolItem(BrushType.RAINBOW, Icons.Rounded.Palette, lang.primary("Cầu vồng", "Rainbow"), Color(0xFFFF5A8A)))
                                    }
                                }
                            }
                        } else {
                            buildList {
                                if (!page.isFreeDraw && playMode == StudioPlayMode.FREE) {
                                    add(ToolItem(BrushType.FILL_BUCKET, Icons.Rounded.FormatColorFill, lang.primary("Đổ màu", "Fill"), Color(0xFF1CC5B7)))
                                }
                                add(ToolItem(BrushType.MARKER, Icons.Rounded.Brush, lang.primary("Bút lông", "Marker"), Color(0xFFFF5A5F)))
                                add(ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)))
                                add(ToolItem(BrushType.WATERCOLOR, Icons.Rounded.WaterDrop, lang.primary("Màu nước", "Water"), Color(0xFF3F8CFF)))
                                add(ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5)))
                                add(ToolItem(BrushType.RAINBOW, Icons.Rounded.Palette, lang.primary("Cầu vồng", "Rainbow"), Color(0xFFFF5A8A)))
                                add(ToolItem(BrushType.GLITTER, Icons.Rounded.Star, lang.primary("Kim tuyến", "Glitter"), Color(0xFFE68A00)))
                                add(ToolItem(BrushType.STICKER, Icons.Rounded.Star, lang.primary("Sticker", "Stamp"), Color(0xFFE5A000)))
                                add(ToolItem(BrushType.ERASER, Icons.Rounded.CleaningServices, lang.primary("Tẩy", "Eraser"), Color(0xFF607D8B)))
                            }
                        }

                        tools.forEach { tool ->
                            val selected = activeBrush == tool.type
                            val unlocked = PageUnlockManager.isBrushUnlocked(tool.type, settings)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    !unlocked -> Color(0xFFECEFF1)
                                    selected -> tool.badgeColor
                                    else -> KidColors.PaperCream
                                },
                                shadowElevation = if (selected && unlocked) 3.dp else 0.dp,
                                modifier = Modifier
                                    .height(if (isToddler) 46.dp else 42.dp)
                                    .clickable {
                                        if (unlocked) {
                                            activeBrush = tool.type
                                            controller.isPanMode = false
                                            soundManager.playClick()
                                        } else {
                                            soundManager.playUndo()
                                            val hint = PageUnlockManager.brushUnlockHint(tool.type, lang)
                                            flashTip(hint)
                                            soundManager.speak(hint, hint, lang)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (isToddler) 14.dp else 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    !unlocked -> Color(0xFFDADEE2)
                                                    selected -> Color.White.copy(alpha = 0.25f)
                                                    else -> tool.badgeColor.copy(alpha = 0.16f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (unlocked) tool.icon else Icons.Rounded.Lock,
                                            contentDescription = tool.label,
                                            tint = when {
                                                !unlocked -> KidColors.MutedInk
                                                selected -> Color.White
                                                else -> tool.badgeColor
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tool.label,
                                        fontSize = if (isToddler) 13.sp else 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            !unlocked -> KidColors.MutedInk
                                            selected -> Color.White
                                            else -> KidColors.InkSlate
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFEBEE),
                            modifier = Modifier.size(if (isToddler) 46.dp else 42.dp)
                        ) {
                            IconButton(onClick = { showClearConfirm = true }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = KidColors.Coral)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val activePalette = when {
                        playMode == StudioPlayMode.COLOR_BY_NUMBER && !page.isFreeDraw -> numberPalette
                        playMode == StudioPlayMode.COLOR_QUEST && activeQuestStep != null -> {
                            val targetColor = activeQuestStep.second
                            listOf(targetColor) + palette.filter { it.id != targetColor.id }
                        }
                        else -> palette
                    }
                    val activeSelectedColor = if (
                        playMode == StudioPlayMode.COLOR_BY_NUMBER &&
                        activePalette.none { it.id == selectedColorItem.id }
                    ) {
                        activePalette.firstOrNull() ?: selectedColorItem
                    } else {
                        selectedColorItem
                    }

                    ArtistPaletteTray(
                        palette = activePalette,
                        selectedColor = activeSelectedColor,
                        isEraserActive = activeBrush == BrushType.ERASER,
                        isToddler = isToddler,
                        language = lang,
                        numberBadges = if (playMode == StudioPlayMode.COLOR_BY_NUMBER && !page.isFreeDraw) {
                            numberBadgesMap
                        } else {
                            emptyMap()
                        },
                        highlightedColorId = if (playMode == StudioPlayMode.COLOR_QUEST) {
                            activeQuestStep?.second?.id
                        } else {
                            null
                        },
                        showMixerButton = playMode != StudioPlayMode.COLOR_BY_NUMBER,
                        onSelectColor = { item ->
                            selectedColorItem = item
                            controller.isPanMode = false
                            if (activeBrush == BrushType.ERASER) {
                                activeBrush = if (page.isFreeDraw) BrushType.CRAYON else BrushType.FILL_BUCKET
                            }
                            soundManager.playPop()
                            soundManager.speak(item.nameVi, item.nameEn, lang)
                            flashTip(lang.pick(item.nameVi, item.nameEn))
                        },
                        onOpenMixer = {
                            soundManager.playClick()
                            showArtistMixer = true
                        }
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isLandscape = maxWidth > maxHeight * 1.15f
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    easelContent(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    Column(
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        dockContent(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    easelContent(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    dockContent(Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showArtistMixer) {
        ArtistMixerDialog(
            initialColor = selectedColorItem,
            language = lang,
            onPlayPop = { soundManager.playPop() },
            onPickColor = { customColor ->
                selectedColorItem = customColor
                controller.isPanMode = false
                if (activeBrush == BrushType.ERASER) {
                    activeBrush = if (page.isFreeDraw) BrushType.CRAYON else BrushType.FILL_BUCKET
                }
                onSaveCustomColor(customColor)
                soundManager.playCelebrate()
                flashTip(lang.pick(customColor.nameVi, customColor.nameEn))
                showArtistMixer = false
            },
            onDismiss = { showArtistMixer = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KidColors.PaperCream,
            title = {
                Text(lang.primary("Làm mới bức tranh?", "Start Fresh?"), style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    lang.primary(
                        "Bé có muốn xóa hết màu để tô lại từ đầu không? (Có thể bấm Hoàn tác)",
                        "Clear all colors to start again? (You can still press Undo)"
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.clearAll()
                        numberWonOnce = false
                        if (playMode == StudioPlayMode.COLOR_QUEST) {
                            startColorQuest(ignoreAlreadyColored = true)
                        }
                        soundManager.playUndo()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Coral),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(lang.primary("Xóa hết", "Clear"), color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearConfirm = false },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(lang.primary("Giữ lại", "Keep"), color = KidColors.InkSlate)
                }
            }
        )
    }

    if (showFactDialog) {
        AlertDialog(
            onDismissRequest = { showFactDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KidColors.PaperCream,
            title = {
                Text(lang.pick(page.titleVi, page.titleEn), style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (lang) {
                        AppLanguage.VI -> {
                            Text(page.factVi, style = MaterialTheme.typography.bodyLarge, color = KidColors.InkSlate)
                        }
                        AppLanguage.EN -> {
                            Text(page.factEn, style = MaterialTheme.typography.bodyLarge, color = KidColors.InkSlate)
                        }
                        AppLanguage.BILINGUAL -> {
                            Text(page.factVi, style = MaterialTheme.typography.bodyLarge, color = KidColors.InkSlate)
                            Text(page.factEn, style = MaterialTheme.typography.bodyMedium, color = KidColors.MutedInk)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        soundManager.speak(page.factVi, page.factEn, lang)
                        showFactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Teal),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(lang.primary("Nghe & Vẽ tiếp", "Listen & Draw"), color = Color.White)
                }
            }
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KidColors.PaperCream,
            title = {
                Text(lang.primary("Chọn Bộ Màu", "Color Palette Packs"), style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorThemePack.entries.forEach { pack ->
                        val unlocked = PageUnlockManager.isColorThemeUnlocked(pack, settings)
                        val selected = activeTheme == pack
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                !unlocked -> Color(0xFFECEFF1)
                                selected -> KidColors.SoftMint
                                else -> Color.White
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) KidColors.Teal else Color(0xFFE0D7C6),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (unlocked) {
                                        activeTheme = pack
                                        onSelectColorTheme(pack)
                                        val firstInPack = when (pack) {
                                            ColorThemePack.CLASSIC -> ColorPalette.defaultColors.first()
                                            ColorThemePack.CANDY_PASTEL -> ColorPalette.candyPastelColors.first()
                                            ColorThemePack.GALAXY_NEON -> ColorPalette.galaxyNeonColors.first()
                                        }
                                        selectedColorItem = firstInPack
                                        soundManager.playCelebrate()
                                        showThemePicker = false
                                    } else {
                                        val hint = PageUnlockManager.colorThemeUnlockHint(pack, lang)
                                        soundManager.playUndo()
                                        flashTip(hint)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.primary(pack.labelVi, pack.labelEn),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (unlocked) KidColors.InkSlate else KidColors.MutedInk
                                    )
                                    if (!unlocked) {
                                        Text(
                                            text = PageUnlockManager.colorThemeUnlockHint(pack, lang),
                                            fontSize = 11.sp,
                                            color = KidColors.MutedInk
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = when {
                                        !unlocked -> Icons.Rounded.Lock
                                        selected -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.Palette
                                    },
                                    contentDescription = null,
                                    tint = if (selected) KidColors.Teal else KidColors.MutedInk
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showThemePicker = false }) {
                    Text(lang.primary("Đóng", "Close"), color = KidColors.InkSlate)
                }
            }
        )
    }

    if (showFramePicker) {
        AlertDialog(
            onDismissRequest = { showFramePicker = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KidColors.PaperCream,
            title = {
                Text(lang.primary("Khung Tranh Trang Trí", "Artwork Frames"), style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArtworkFrame.entries.forEach { frame ->
                        val unlocked = PageUnlockManager.isFrameUnlocked(frame, settings)
                        val selected = activeFrame == frame
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                !unlocked -> Color(0xFFECEFF1)
                                selected -> KidColors.SoftYellow
                                else -> Color.White
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(0xFFFFB300) else Color(0xFFE0D7C6),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (unlocked) {
                                        activeFrame = frame
                                        onSelectFrame(frame)
                                        controller.isDirty = true
                                        soundManager.playPop()
                                        showFramePicker = false
                                    } else {
                                        val hint = PageUnlockManager.frameUnlockHint(frame, lang)
                                        soundManager.playUndo()
                                        flashTip(hint)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.primary(frame.labelVi, frame.labelEn),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (unlocked) KidColors.InkSlate else KidColors.MutedInk
                                    )
                                    if (!unlocked) {
                                        Text(
                                            text = PageUnlockManager.frameUnlockHint(frame, lang),
                                            fontSize = 11.sp,
                                            color = KidColors.MutedInk
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = when {
                                        !unlocked -> Icons.Rounded.Lock
                                        selected -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.Collections
                                    },
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFFE68A00) else KidColors.MutedInk
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showFramePicker = false }) {
                    Text(lang.primary("Đóng", "Close"), color = KidColors.InkSlate)
                }
            }
        )
    }
}

private data class ToolItem(
    val type: BrushType,
    val icon: ImageVector,
    val label: String,
    val badgeColor: Color
)

@Composable
private fun ModeModeChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeColor else Color.White,
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = if (selected) activeColor else Color(0xFFE5DAC8),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) Color.White else KidColors.InkSlate,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
