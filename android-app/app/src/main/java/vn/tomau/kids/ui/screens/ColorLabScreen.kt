package vn.tomau.kids.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.ColorItem
import vn.tomau.kids.data.ColorPalette
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun ColorLabScreen(
    language: AppLanguage,
    soundManager: SoundManager,
    onUseMixedColor: (ColorItem) -> Unit,
    onBack: () -> Unit
) {
    var firstColor by remember { mutableStateOf(ColorPalette.labBaseColors[0]) } // Red
    var secondColor by remember { mutableStateOf(ColorPalette.labBaseColors[1]) } // Yellow
    val result = remember(firstColor, secondColor) { ColorPalette.mix(firstColor, secondColor) }

    val animatedMixColor by animateColorAsState(
        targetValue = result.color,
        animationSpec = tween(420),
        label = "mixedColor"
    )
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(firstColor, secondColor) {
        popScale.snapTo(0.84f)
        popScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        soundManager.playSparkle()
        soundManager.speak(result.nameVi, result.nameEn, language)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KidColors.PaperCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = KidColors.CardWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(onClick = {
                    soundManager.playClick()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = KidColors.InkSlate)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = language.primary("Phòng Pha Màu", "Color Mixing Lab"),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = KidColors.CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Equation: Drop 1 + Drop 2
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ColorDropPreview(firstColor, language)
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "+",
                        tint = KidColors.InkSlate,
                        modifier = Modifier.size(34.dp)
                    )
                    ColorDropPreview(secondColor, language)
                }

                Spacer(modifier = Modifier.height(18.dp))
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = KidColors.Sunny,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Big resulting mixing bowl swatch
                Box(
                    modifier = Modifier
                        .size(154.dp)
                        .scale(popScale.value)
                        .clip(CircleShape)
                        .background(animatedMixColor)
                        .border(6.dp, KidColors.InkSlate.copy(alpha = 0.14f), CircleShape)
                        .clickable {
                            soundManager.playSparkle()
                            soundManager.speak(result.nameVi, result.nameEn, language)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = language.pick(result.nameVi, result.nameEn),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = language.primary(result.hintVi, result.hintEn),
                    style = MaterialTheme.typography.bodyLarge,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        val custom = ColorItem(
                            id = "mix_${firstColor.id}_${secondColor.id}",
                            color = result.color,
                            nameVi = result.nameVi,
                            nameEn = result.nameEn,
                            isCustom = true
                        )
                        soundManager.playCelebrate()
                        onUseMixedColor(custom)
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Coral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = language.primary("Dùng màu này để vẽ!", "Save & Paint With This!"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = language.primary("Chọn giọt màu thứ nhất:", "Pick the 1st color drop:"),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        DropSelectorRow(
            selected = firstColor,
            onSelect = {
                firstColor = it
                soundManager.playPop()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = language.primary("Chọn giọt màu thứ hai:", "Pick the 2nd color drop:"),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        DropSelectorRow(
            selected = secondColor,
            onSelect = {
                secondColor = it
                soundManager.playPop()
            }
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ColorDropPreview(item: ColorItem, language: AppLanguage) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(item.color)
                .border(3.dp, KidColors.InkSlate.copy(alpha = 0.25f), CircleShape)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = language.primary(item.nameVi, item.nameEn),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = KidColors.InkSlate
        )
    }
}

@Composable
private fun DropSelectorRow(
    selected: ColorItem,
    onSelect: (ColorItem) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ColorPalette.labBaseColors.forEach { item ->
            val active = item.id == selected.id
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .scale(if (active) 1.1f else 1f)
                    .clip(CircleShape)
                    .background(item.color)
                    .border(
                        width = if (active) 4.dp else 2.dp,
                        color = if (active) KidColors.InkSlate else Color(0xFFD5DBDB),
                        shape = CircleShape
                    )
                    .clickable { onSelect(item) }
            )
        }
    }
}
