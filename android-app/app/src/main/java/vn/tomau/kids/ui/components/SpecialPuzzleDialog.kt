package vn.tomau.kids.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun SpecialPuzzleDialog(
    specialPage: ColoringPage,
    collectedPages: List<ColoringPage>,
    totalPiecesHave: Int,
    piecesRequired: Int,
    starKeys: Int = 0,
    language: AppLanguage,
    suggestedPage: ColoringPage?,
    onPlaySoundPop: () -> Unit,
    onPlaySoundCelebrate: () -> Unit,
    onUseStarKeyPiece: () -> Unit = {},
    onAssembleUnlocked: () -> Unit,
    onOpenUnlockedSpecial: () -> Unit,
    onGoColorSuggested: (ColoringPage) -> Unit,
    onDismiss: () -> Unit
) {
    val piecesCollected = totalPiecesHave.coerceAtMost(piecesRequired)
    val readyToAssemble = piecesCollected >= piecesRequired
    var assembledNow by remember(specialPage.id) { mutableStateOf(false) }

    val revealScale = remember { Animatable(1f) }
    val pieceMergeOffset = remember { Animatable(0f) }

    LaunchedEffect(assembledNow) {
        if (assembledNow) {
            onPlaySoundCelebrate()
            pieceMergeOffset.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            revealScale.snapTo(0.84f)
            revealScale.animateTo(
                1f,
                spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
            )
            onAssembleUnlocked()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = KidColors.PaperCream,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(3.dp, Color(0xFFFFC107), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF0B8)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = Color(0xFF9C5E00),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (assembledNow) {
                                language.primary("MỞ KHÓA THÀNH CÔNG!", "MASTERPIECE UNLOCKED!")
                            } else {
                                language.primary("GHÉP MẢNH TRANH ĐẶC BIỆT", "SPECIAL PUZZLE UNLOCK")
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF8A5100)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = language.pick(specialPage.titleVi, specialPage.titleEn),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mystery / Revealed Special Frame
                Box(
                    modifier = Modifier
                        .size(146.dp)
                        .scale(revealScale.value)
                        .clip(RoundedCornerShape(22.dp))
                        .background(specialPage.cardTintColor)
                        .border(2.5.dp, specialPage.accentColor, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (specialPage.previewResId != 0) {
                        Image(
                            painter = painterResource(id = specialPage.previewResId),
                            contentDescription = specialPage.titleVi,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (assembledNow) 1f else if (readyToAssemble) 0.48f else 0.25f)
                        )
                    }
                    if (!assembledNow) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xE8FFFFFF),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (readyToAssemble) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (readyToAssemble) Color(0xFFFF8C00) else KidColors.InkSlate,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$piecesCollected / $piecesRequired",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Theme Puzzle Pieces Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(piecesRequired) { idx ->
                        val earnedPage = collectedPages.getOrNull(idx)
                        val isWildcard = earnedPage == null && idx < piecesCollected
                        val earned = earnedPage != null || isWildcard
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (earned) Color(0xFFE7FAEF) else Color(0xFFF3ECE0),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.5.dp,
                                    if (earned) KidColors.Leaf else Color(0xFFD5CBB8),
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (earnedPage != null && earnedPage.previewResId != 0) {
                                        Image(
                                            painter = painterResource(id = earnedPage.previewResId),
                                            contentDescription = earnedPage.titleVi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = KidColors.Leaf,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(16.dp)
                                        )
                                    } else if (isWildcard) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            tint = Color(0xFFE68A00),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Extension,
                                            contentDescription = null,
                                            tint = Color(0xFFB5AA97),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        earnedPage != null -> language.primary(earnedPage.titleVi, earnedPage.titleEn)
                                        isWildcard -> language.primary("Mảnh Vàng", "Star Key")
                                        else -> language.primary("Mảnh ${idx + 1}", "Piece ${idx + 1}")
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (earned) Color(0xFF0E6E46) else KidColors.MutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        assembledNow -> language.pick(
                            "Hoan hô! Bé đã ghép đủ mảnh và mở khóa tranh Đặc Biệt!",
                            "Hooray! You assembled the puzzle and unlocked this special page!"
                        )
                        readyToAssemble -> language.pick(
                            "Bé đã tô đủ $piecesRequired tranh ${specialPage.category.labelVi}! Bấm nút bên dưới để ghép tranh ngay!",
                            "All $piecesRequired ${specialPage.category.labelEn} pieces collected! Tap below to assemble!"
                        )
                        else -> language.pick(
                            "Tô hoàn thành thêm ${piecesRequired - piecesCollected} tranh nhóm ${specialPage.category.labelVi} (đạt 3★ / 85%) để thu thập đủ $piecesRequired mảnh ghép!",
                            "Finish ${piecesRequired - piecesCollected} more ${specialPage.category.labelEn} page(s) (85% / 3★) to collect all $piecesRequired puzzle pieces!"
                        )
                    },
                    fontSize = 12.sp,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    assembledNow -> {
                        Button(
                            onClick = {
                                onPlaySoundPop()
                                onOpenUnlockedSpecial()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KidColors.Teal),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = language.primary("Tô Tranh Đặc Biệt Ngay!", "Color Masterpiece Now!"),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    readyToAssemble -> {
                        Button(
                            onClick = { assembledNow = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE68A00)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Extension, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = language.primary("Ghép $piecesRequired Mảnh Mở Tranh!", "Assemble & Unlock!"),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    suggestedPage != null -> {
                        if (starKeys > 0) {
                            Button(
                                onClick = {
                                    onPlaySoundCelebrate()
                                    onUseStarKeyPiece()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE68A00)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = language.primary(
                                        "Dùng 1 Chìa Khóa ghép 1 mảnh ($starKeys)",
                                        "Use Star Key +1 Piece ($starKeys)"
                                    ),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Button(
                            onClick = {
                                onPlaySoundPop()
                                onGoColorSuggested(suggestedPage)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KidColors.Coral),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = language.primary(
                                    "Tô ${specialPage.category.labelVi} Tìm Mảnh Ghép",
                                    "Color ${specialPage.category.labelEn} Page"
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = language.primary("Đóng", "Close"),
                        color = KidColors.InkSlate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MissionLockedDialog(
    page: ColoringPage,
    requiredCount: Int,
    currentCount: Int,
    category: PageCategory,
    suggestedPage: ColoringPage?,
    starKeys: Int = 0,
    language: AppLanguage,
    onUseStarKeyUnlock: () -> Unit = {},
    onGoColorSuggested: (ColoringPage) -> Unit,
    onDismiss: () -> Unit
) {
    val remaining = (requiredCount - currentCount).coerceAtLeast(1)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = KidColors.PaperCream,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, KidColors.SoftLavender, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(page.cardTintColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (page.previewResId != 0) {
                        Image(
                            painter = painterResource(id = page.previewResId),
                            contentDescription = page.titleVi,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.32f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = KidColors.Grape,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = language.pick(page.titleVi, page.titleEn),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = language.pick(
                        "Nhiệm vụ mở khóa ($currentCount/$requiredCount): Tô hoàn thành thêm $remaining tranh ${category.labelVi} (từ 85% / 3★) nhé!",
                        "Mission ($currentCount/$requiredCount): Complete $remaining more ${category.labelEn} page(s) (85% / 3★) to unlock!"
                    ),
                    fontSize = 13.sp,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))
                if (starKeys > 0) {
                    Button(
                        onClick = onUseStarKeyUnlock,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE68A00)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = language.primary(
                                "Dùng 1 Chìa Khóa Sao Mở Luôn ($starKeys)",
                                "Use Star Key Unlock ($starKeys)"
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (suggestedPage != null) {
                    Button(
                        onClick = { onGoColorSuggested(suggestedPage) },
                        colors = ButtonDefaults.buttonColors(containerColor = KidColors.Grape),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = language.primary(
                                "Tô Tranh ${category.labelVi} Ngay",
                                "Color ${category.labelEn} Now"
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = language.primary("Để sau", "Later"),
                        color = KidColors.InkSlate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
