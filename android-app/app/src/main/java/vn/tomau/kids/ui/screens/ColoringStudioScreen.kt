package vn.tomau.kids.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColorPalette
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.StickerType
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
    val palette = remember(isToddler, settings.customMixedColors) {
        val base = if (isToddler) ColorPalette.toddlerColors else ColorPalette.defaultColors
        settings.customMixedColors + base
    }
    var selectedColorItem by remember {
        mutableStateOf(initialSelectedColor ?: palette.first())
    }
    var brushSize by remember { mutableFloatStateOf(if (isToddler) 32f else 22f) }
    var selectedSticker by remember { mutableStateOf(StickerType.STAR) }
    var smartBumper by remember(settings.smartBumperEnabled) { mutableStateOf(settings.smartBumperEnabled) }
    var isDrawingActive by remember { mutableStateOf(false) }

    var feedbackChip by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showFactDialog by remember { mutableStateOf(false) }
    var showArtistMixer by remember { mutableStateOf(false) }
    var isAnimatingLivingArt by remember { mutableStateOf(false) }
    val bounceAnim = remember { Animatable(0f) }
    val confettiAnim = remember { Animatable(0f) }

    fun flashTip(text: String) {
        feedbackChip = text
    }

    LaunchedEffect(feedbackChip) {
        if (feedbackChip != null) {
            delay(1800)
            feedbackChip = null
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
                IconButton(onClick = {
                    soundManager.playClick()
                    scope.launch {
                        if (controller.isDirty) {
                            currentArtworkId = onSave(
                                currentArtworkId,
                                page,
                                controller.fillBitmap,
                                controller.overlayBitmap
                            )
                            controller.isDirty = false
                        }
                        onBack()
                    }
                }) {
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
                    enabled = controller.canUndo,
                    onClick = { if (controller.undo()) soundManager.playUndo() }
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
                        enabled = controller.canRedo,
                        onClick = { if (controller.redo()) soundManager.playClick() }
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
                IconButton(onClick = {
                    scope.launch {
                        currentArtworkId = onSave(
                            currentArtworkId,
                            page,
                            controller.fillBitmap,
                            controller.overlayBitmap
                        )
                        controller.isDirty = false
                        soundManager.playCelebrate()
                        flashTip(lang.primary("Đã lưu vào Phòng tranh!", "Saved to Gallery!"))
                    }
                }) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = "Save",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Paper Easel Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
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
                        soundManager.playSticker()
                        soundManager.speak(st.labelVi, st.labelEn, lang)
                        flashTip(lang.pick(st.labelVi, st.labelEn))
                    },
                    onDrawingActiveChanged = { active -> isDrawingActive = active },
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
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Art Desk Bottom Dock (Tools + Wooden Art-Student Palette)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color(0xFFFFFCF6),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isDrawingActive) 0.45f else 1f)
        ) {
            Column(modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)) {
                // Active Color Pill + Brush Size + Smart Bumper strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Active selected color indicator pill (tapping opens Artist Mixer!)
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
                                maxLines = 1
                            )
                        }
                    }

                    // Size selector for Explorer mode when using stroke brushes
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

                    // Share / Khoe tranh chip + Smart Bumper chip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFE5EEFF),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable {
                                    soundManager.playClick()
                                    scope.launch {
                                        currentArtworkId = onShareCurrent(
                                            currentArtworkId,
                                            page,
                                            controller.fillBitmap,
                                            controller.overlayBitmap
                                        )
                                        controller.isDirty = false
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

                        if (!page.isFreeDraw) {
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
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Sticker picker row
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) KidColors.SoftYellow else KidColors.PaperCream,
                                modifier = Modifier
                                    .height(34.dp)
                                    .border(
                                        width = if (active) 2.dp else 0.dp,
                                        color = if (active) KidColors.Sunny else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedSticker = st
                                        soundManager.playClick()
                                        soundManager.speak(st.labelVi, st.labelEn, lang)
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.primary(st.labelVi, st.labelEn),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KidColors.InkSlate
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Brush tools row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tools = if (isToddler) {
                        if (page.isFreeDraw) {
                            listOf(
                                ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)),
                                ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5)),
                                ToolItem(BrushType.ERASER, Icons.Rounded.CleaningServices, lang.primary("Tẩy", "Eraser"), Color(0xFF607D8B))
                            )
                        } else {
                            listOf(
                                ToolItem(BrushType.FILL_BUCKET, Icons.Rounded.FormatColorFill, lang.primary("Đổ màu", "Fill"), Color(0xFF1CC5B7)),
                                ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)),
                                ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5))
                            )
                        }
                    } else {
                        buildList {
                            if (!page.isFreeDraw) {
                                add(ToolItem(BrushType.FILL_BUCKET, Icons.Rounded.FormatColorFill, lang.primary("Đổ màu", "Fill"), Color(0xFF1CC5B7)))
                            }
                            add(ToolItem(BrushType.MARKER, Icons.Rounded.Brush, lang.primary("Bút lông", "Marker"), Color(0xFFFF5A5F)))
                            add(ToolItem(BrushType.CRAYON, Icons.Rounded.Edit, lang.primary("Bút sáp", "Crayon"), Color(0xFFFF8C2B)))
                            add(ToolItem(BrushType.WATERCOLOR, Icons.Rounded.WaterDrop, lang.primary("Màu nước", "Water"), Color(0xFF3F8CFF)))
                            add(ToolItem(BrushType.GLOW, Icons.Rounded.AutoAwesome, lang.primary("Phát sáng", "Glow"), Color(0xFF8E5FF5)))
                            add(ToolItem(BrushType.STICKER, Icons.Rounded.Star, lang.primary("Sticker", "Stamp"), Color(0xFFE5A000)))
                            add(ToolItem(BrushType.ERASER, Icons.Rounded.CleaningServices, lang.primary("Tẩy", "Eraser"), Color(0xFF607D8B)))
                        }
                    }

                    tools.forEach { tool ->
                        val selected = activeBrush == tool.type
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) tool.badgeColor else KidColors.PaperCream,
                            shadowElevation = if (selected) 3.dp else 0.dp,
                            modifier = Modifier
                                .height(if (isToddler) 46.dp else 42.dp)
                                .clickable {
                                    activeBrush = tool.type
                                    soundManager.playClick()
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
                                        .background(if (selected) Color.White.copy(alpha = 0.25f) else tool.badgeColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (selected) Color.White else tool.badgeColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tool.label,
                                    fontSize = if (isToddler) 13.sp else 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color.White else KidColors.InkSlate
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

                // Wooden Art-Student Palette Tray with Mix Button + Recessed Paint Wells!
                ArtistPaletteTray(
                    palette = palette,
                    selectedColor = selectedColorItem,
                    isEraserActive = activeBrush == BrushType.ERASER,
                    isToddler = isToddler,
                    language = lang,
                    onSelectColor = { item ->
                        selectedColorItem = item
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

    if (showArtistMixer) {
        ArtistMixerDialog(
            initialColor = selectedColorItem,
            language = lang,
            onPlayPop = { soundManager.playPop() },
            onPickColor = { customColor ->
                selectedColorItem = customColor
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
                    Text(page.factVi, style = MaterialTheme.typography.bodyLarge, color = KidColors.InkSlate)
                    Text(page.factEn, style = MaterialTheme.typography.bodyMedium, color = KidColors.MutedInk)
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
}

private data class ToolItem(
    val type: BrushType,
    val icon: ImageVector,
    val label: String,
    val badgeColor: Color
)
