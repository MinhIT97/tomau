package vn.tomau.kids.ui.components

import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColorPalette
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Wooden art-student palette tray at the bottom of the Coloring Studio:
 * - Thumb hole + live Mix/Wheel launcher well on the left
 * - Recessed ceramic/wood paint wells with glossy 3D paint blobs
 */
@Composable
fun ArtistPaletteTray(
    palette: List<ColorItem>,
    selectedColor: ColorItem,
    isEraserActive: Boolean,
    isToddler: Boolean,
    language: AppLanguage,
    onSelectColor: (ColorItem) -> Unit,
    onOpenMixer: () -> Unit,
    modifier: Modifier = Modifier,
    numberBadges: Map<String, Int> = emptyMap(),
    highlightedColorId: String? = null,
    showMixerButton: Boolean = true
) {
    val wellSize = if (isToddler) 58.dp else 50.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF6E3C2), Color(0xFFEBD0A4))
                )
            )
            .border(2.dp, Color(0xFFD5B17C), RoundedCornerShape(24.dp))
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showMixerButton) {
                // Iconic painter's palette thumb hole + Mix button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onOpenMixer)
                ) {
                    Box(
                        modifier = Modifier
                            .size(wellSize)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFFF4D5A),
                                        Color(0xFFFFB703),
                                        Color(0xFF28B463),
                                        Color(0xFF3F8CFF),
                                        Color(0xFF8E5FF5),
                                        Color(0xFFFF4D5A)
                                    )
                                )
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFF8EC)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ColorLens,
                            contentDescription = language.primary("Pha màu", "Mix"),
                            tint = KidColors.InkSlate,
                            modifier = Modifier.size(if (isToddler) 28.dp else 24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = language.primary("Pha màu", "Mix"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF5D4023)
                    )
                }

                // Subtle wooden divider
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(42.dp)
                        .background(Color(0xFFD0AC77), RoundedCornerShape(2.dp))
                )
            }

            // Recessed paint wells
            palette.forEach { item ->
                val selected = selectedColor.id == item.id && !isEraserActive
                PaintWellSwatch(
                    item = item,
                    selected = selected,
                    wellSize = wellSize,
                    numberBadge = numberBadges[item.id],
                    isHighlighted = highlightedColorId == item.id,
                    onClick = { onSelectColor(item) }
                )
            }
        }
    }
}

@Composable
private fun PaintWellSwatch(
    item: ColorItem,
    selected: Boolean,
    wellSize: Dp,
    numberBadge: Int? = null,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
) {
    val isLight = item.color.luminance() > 0.72f
    Box(
        modifier = Modifier
            .size(wellSize)
            .scale(
                when {
                    selected -> 1.13f
                    isHighlighted -> 1.12f
                    else -> 1f
                }
            )
            // Outer recessed wooden/ceramic rim
            .clip(CircleShape)
            .background(
                when {
                    selected -> KidColors.InkSlate
                    isHighlighted -> Color(0xFFFFB300)
                    else -> Color(0xFFD9BC8C)
                }
            )
            .padding(if (selected || isHighlighted) 3.5.dp else 2.5.dp)
            // Paint well cup
            .clip(CircleShape)
            .background(Color(0xFFFFFAF2))
            .padding(2.dp)
            // Glossy paint blob inside well
            .clip(CircleShape)
            .background(item.color)
            .clickable(onClick = onClick)
    ) {
        // Glossy specular shine arc
        Box(
            modifier = Modifier
                .offset(x = wellSize * 0.16f, y = wellSize * 0.12f)
                .size(width = wellSize * 0.24f, height = wellSize * 0.15f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isLight) 0.75f else 0.52f))
        )

        if (numberBadge != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color(0xF5FFFFFF))
                    .border(1.5.dp, KidColors.InkSlate, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = numberBadge.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate
                )
            }
        } else if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (isLight) KidColors.InkSlate else Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.Center)
            )
        } else if (item.isCustom) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isLight) KidColors.InkSlate.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(14.dp)
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 4.dp)
            )
        }
    }
}

/**
 * Interactive Art-Student Palette & Color Mixing Dialog inside Coloring Studio.
 * Offers both:
 * 1) Dual-pigment live paint mixing tray with mix-ratio slider + Tint/Shade
 * 2) Smooth HSV Artist Color Wheel + Brightness/Value slider
 */
@Composable
fun ArtistMixerDialog(
    initialColor: ColorItem,
    language: AppLanguage,
    onPlayPop: () -> Unit,
    onPickColor: (ColorItem) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Mix Tray, 1 = Color Wheel

    // Mix Tray state
    var pigmentA by remember { mutableStateOf(ColorPalette.labBaseColors[0]) } // Red
    var pigmentB by remember { mutableStateOf(ColorPalette.labBaseColors[1]) } // Yellow
    var mixRatio by remember { mutableFloatStateOf(0.5f) } // 0f = more A, 1f = more B
    var selectingSlot by remember { mutableIntStateOf(1) } // 1 or 2

    val baseMixResult = remember(pigmentA, pigmentB) { ColorPalette.mix(pigmentA, pigmentB) }
    val trayMixedColor = remember(pigmentA, pigmentB, mixRatio, baseMixResult) {
        if (kotlin.math.abs(mixRatio - 0.5f) < 0.08f) {
            baseMixResult.color
        } else if (mixRatio < 0.5f) {
            lerp(pigmentA.color, baseMixResult.color, mixRatio * 2f)
        } else {
            lerp(baseMixResult.color, pigmentB.color, (mixRatio - 0.5f) * 2f)
        }
    }

    // Color Wheel state
    var wheelHue by remember { mutableFloatStateOf(30f) }
    var wheelSat by remember { mutableFloatStateOf(0.85f) }
    var wheelVal by remember { mutableFloatStateOf(0.95f) }
    val wheelColor = remember(wheelHue, wheelSat, wheelVal) {
        Color.hsv(wheelHue, wheelSat.coerceIn(0f, 1f), wheelVal.coerceIn(0.08f, 1f))
    }

    val previewColor by animateColorAsState(
        targetValue = if (activeTab == 0) trayMixedColor else wheelColor,
        animationSpec = tween(180),
        label = "artistPreview"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFFFFF8EC),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(3.dp, Color(0xFFD5B17C), RoundedCornerShape(30.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(KidColors.SoftYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = Color(0xFFD47B00)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = language.primary("Bảng Pha Màu Họa Sĩ", "Artist Paint Palette"),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate
                            )
                            Text(
                                text = language.primary("Tự pha sắc màu riêng của bé", "Mix & craft your own shade"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = KidColors.MutedInk
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFECEFF1),
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = KidColors.InkSlate)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2 Mode Tabs: Mix Tray | Color Wheel
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0DFC2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        MixerTabButton(
                            label = language.primary("Khay Pha Màu", "Paint Mixer"),
                            icon = Icons.Rounded.Science,
                            selected = activeTab == 0,
                            onClick = { activeTab = 0; onPlayPop() },
                            modifier = Modifier.weight(1f)
                        )
                        MixerTabButton(
                            label = language.primary("Bánh Xe Màu", "Color Wheel"),
                            icon = Icons.Rounded.Colorize,
                            selected = activeTab == 1,
                            onClick = { activeTab = 1; onPlayPop() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (activeTab == 0) {
                    // --- TAB 1: WOODEN PALETTE DUAL-PIGMENT MIXER ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFF6E3C2), Color(0xFFE9CB9A))
                                )
                            )
                            .border(2.dp, Color(0xFFD2AD74), RoundedCornerShape(24.dp))
                            .padding(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                // Slot 1
                                MixSlotWell(
                                    label = language.primary("Màu 1", "Color 1"),
                                    item = pigmentA,
                                    active = selectingSlot == 1,
                                    onClick = { selectingSlot = 1; onPlayPop() }
                                )

                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "+",
                                    tint = Color(0xFF6B4C28),
                                    modifier = Modifier.size(26.dp)
                                )

                                // Slot 2
                                MixSlotWell(
                                    label = language.primary("Màu 2", "Color 2"),
                                    item = pigmentB,
                                    active = selectingSlot == 2,
                                    onClick = { selectingSlot = 2; onPlayPop() }
                                )

                                // Equals -> Big Mixing Bowl
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFFAF2))
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(previewColor)
                                            .border(2.dp, Color(0xFF2C3E50).copy(alpha = 0.2f), CircleShape)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 16.dp, y = 12.dp)
                                                .size(width = 22.dp, height = 12.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.45f))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = language.primary("Kết quả", "Result"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF5D4023)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Mix name + ratio slider
                            Text(
                                text = language.pick(baseMixResult.nameVi, baseMixResult.nameEn),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate
                            )
                            Text(
                                text = language.primary(baseMixResult.hintVi, baseMixResult.hintEn),
                                fontSize = 12.sp,
                                color = Color(0xFF5D4023),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(pigmentA.color)
                                        .border(1.dp, KidColors.InkSlate, CircleShape)
                                )
                                Slider(
                                    value = mixRatio,
                                    onValueChange = { mixRatio = it },
                                    colors = SliderDefaults.colors(
                                        thumbColor = previewColor,
                                        activeTrackColor = pigmentA.color,
                                        inactiveTrackColor = pigmentB.color
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(pigmentB.color)
                                        .border(1.dp, KidColors.InkSlate, CircleShape)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (selectingSlot == 1) {
                            language.primary("Chạm màu để bỏ vào Ô 1:", "Tap a paint for Slot 1:")
                        } else {
                            language.primary("Chạm màu để bỏ vào Ô 2:", "Tap a paint for Slot 2:")
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = KidColors.MutedInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Base pigment wells
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ColorPalette.labBaseColors.forEach { pig ->
                            val isSelectedInSlot =
                                (selectingSlot == 1 && pigmentA.id == pig.id) ||
                                (selectingSlot == 2 && pigmentB.id == pig.id)
                            PaintWellSwatch(
                                item = pig,
                                selected = isSelectedInSlot,
                                wellSize = 48.dp,
                                onClick = {
                                    onPlayPop()
                                    if (selectingSlot == 1) {
                                        pigmentA = pig
                                        selectingSlot = 2
                                    } else {
                                        pigmentB = pig
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // --- TAB 2: SMOOTH ARTIST HSV COLOR WHEEL ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ColorWheelPicker(
                            hue = wheelHue,
                            saturation = wheelSat,
                            onChange = { h, s ->
                                wheelHue = h
                                wheelSat = s
                            },
                            modifier = Modifier.size(196.dp)
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .shadow(6.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(previewColor)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = language.primary("Màu đã chọn", "Picked Shade"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = KidColors.InkSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Brightness / Value slider (Pastel/Dark)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = language.primary("Đậm", "Dark"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = KidColors.MutedInk
                        )
                        Slider(
                            value = wheelVal,
                            onValueChange = { wheelVal = it },
                            valueRange = 0.2f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = wheelColor,
                                activeTrackColor = wheelColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(
                            text = language.primary("Tươi", "Bright"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = KidColors.MutedInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Confirm & Use mixed color
                Button(
                    onClick = {
                        val finalItem = if (activeTab == 0) {
                            ColorItem(
                                id = "mix_${pigmentA.id}_${pigmentB.id}_${(mixRatio * 10).toInt()}",
                                color = previewColor,
                                nameVi = if (kotlin.math.abs(mixRatio - 0.5f) < 0.08f) {
                                    baseMixResult.nameVi
                                } else {
                                    "Màu pha (${baseMixResult.nameVi})"
                                },
                                nameEn = baseMixResult.nameEn,
                                isCustom = true
                            )
                        } else {
                            ColorItem(
                                id = "wheel_${wheelHue.toInt()}_${(wheelSat * 10).toInt()}_${(wheelVal * 10).toInt()}",
                                color = previewColor,
                                nameVi = "Màu tự chọn",
                                nameEn = "Custom Shade",
                                isCustom = true
                            )
                        }
                        onPickColor(finalItem)
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Coral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = language.primary("Vẽ với màu này!", "Paint With This!"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MixerTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (selected) KidColors.InkSlate else Color.Transparent,
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) KidColors.Sunny else KidColors.InkSlate,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else KidColors.InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MixSlotWell(
    label: String,
    item: ColorItem,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) KidColors.Coral else Color(0xFFD5B17C))
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFFAF2))
                .padding(3.dp)
                .clip(CircleShape)
                .background(item.color)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (active) KidColors.Coral else Color(0xFF5D4023)
        )
    }
}

@Composable
private fun ColorWheelPicker(
    hue: Float,
    saturation: Float,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    fun updateFromOffset(pos: Offset, width: Int, height: Int) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(cx, cy).coerceAtLeast(1f)
        val dx = pos.x - cx
        val dy = pos.y - cy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val sat = (dist / radius).coerceIn(0f, 1f)
        var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        if (angle < 0f) angle += 360f
        onChange(angle, sat)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromOffset(offset, size.width, size.height)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(change.position, size.width, size.height)
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(cx, cy) - 6f

        drawIntoCanvas { canvas ->
            val sweepColors = intArrayOf(
                Color.Red.toArgb(),
                Color.Yellow.toArgb(),
                Color.Green.toArgb(),
                Color.Cyan.toArgb(),
                Color.Blue.toArgb(),
                Color.Magenta.toArgb(),
                Color.Red.toArgb()
            )
            val sweep = SweepGradient(cx, cy, sweepColors, null)
            val radial = RadialGradient(
                cx, cy, radius,
                android.graphics.Color.WHITE,
                android.graphics.Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            val sweepPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                shader = sweep
            }
            val radialPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                shader = radial
            }
            canvas.nativeCanvas.drawCircle(cx, cy, radius, sweepPaint)
            canvas.nativeCanvas.drawCircle(cx, cy, radius, radialPaint)
        }

        // Crisp wooden ring border
        drawCircle(
            color = Color(0xFFD5B17C),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 6f)
        )

        // Thumb indicator
        val rad = Math.toRadians(hue.toDouble())
        val tx = cx + (radius * saturation * cos(rad)).toFloat()
        val ty = cy + (radius * saturation * sin(rad)).toFloat()
        drawCircle(
            color = Color.White,
            radius = 16f,
            center = Offset(tx, ty)
        )
        drawCircle(
            color = Color.hsv(hue, saturation, 1f),
            radius = 11f,
            center = Offset(tx, ty)
        )
        drawCircle(
            color = Color(0xFF2C3E50),
            radius = 16f,
            center = Offset(tx, ty),
            style = Stroke(width = 3.5f)
        )
    }
}
