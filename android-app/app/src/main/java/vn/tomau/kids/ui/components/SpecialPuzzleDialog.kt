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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WbSunny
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
import vn.tomau.kids.data.TetEventWindow
import vn.tomau.kids.data.TetQuestAction
import vn.tomau.kids.data.TetQuestRequirement
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors
import java.time.format.DateTimeFormatter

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

@Composable
fun TetEventDialog(
    page: ColoringPage,
    window: TetEventWindow,
    requirements: List<TetQuestRequirement>?,
    suggestedPage: ColoringPage?,
    language: AppLanguage,
    onGoColorSuggested: (ColoringPage) -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenDailyQuest: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val isSeasonalClosed = requirements == null || !window.isOpen

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = KidColors.PaperCream,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(3.dp, Color(0xFFD32F2F), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSeasonalClosed) Color(0xFFFFEBEE) else Color(0xFFFFF3CD)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSeasonalClosed) Icons.Rounded.CalendarMonth else Icons.Rounded.Celebration,
                            contentDescription = null,
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isSeasonalClosed) {
                                language.primary("SỰ KIỆN TẾT NGUYÊN ĐÁN", "LUNAR NEW YEAR EVENT")
                            } else {
                                val previewTag = if (window.isPreviewMode) " · ${language.primary("Xem thử", "Preview")}" else ""
                                language.primary(
                                    "TẾT ĐANG MỞ · CÒN ${window.daysRemainingOpen}/20 NGÀY$previewTag",
                                    "TET OPEN · ${window.daysRemainingOpen}/20 DAYS LEFT$previewTag"
                                )
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFB71C1C)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(page.cardTintColor)
                        .border(2.dp, page.accentColor, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (page.previewResId != 0) {
                        Image(
                            painter = painterResource(id = page.previewResId),
                            contentDescription = page.titleVi,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (isSeasonalClosed) 0.30f else 0.45f)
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
                            imageVector = if (isSeasonalClosed) Icons.Rounded.CalendarMonth else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFFC62828),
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

                Spacer(modifier = Modifier.height(8.dp))

                if (isSeasonalClosed) {
                    val justClosed = window.justClosedDaysAgo
                    Text(
                        text = if (justClosed != null) {
                            language.pick(
                                "Sự kiện Tết vừa khép lại sau 20 ngày mở! Hẹn bé quay lại ở mùa Tết tiếp theo sau ${window.daysUntilOpen} ngày nữa.",
                                "The 20-day Tet event just closed! See you next Lunar New Year in ${window.daysUntilOpen} days."
                            )
                        } else {
                            language.pick(
                                "Bộ tranh Tết & Đông Hồ chỉ mở trong 20 ngày (bắt đầu trước Mùng 1 Tết 10 ngày). Còn ${window.daysUntilOpen} ngày nữa sẽ mở!",
                                "Tet & Dong Ho pages open for 20 days starting 10 days before Lunar New Year. Opens in ${window.daysUntilOpen} days!"
                            )
                        },
                        fontSize = 13.sp,
                        color = KidColors.MutedInk,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFF5E6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFFFCC80), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = language.primary(
                                    "🗓 Mùng 1 Tết ${window.lunarYear}: ${window.tetDate.format(dateFmt)}",
                                    "🗓 Lunar New Year ${window.lunarYear}: ${window.tetDate.format(dateFmt)}"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = KidColors.InkSlate
                            )
                            Text(
                                text = language.primary(
                                    "🔓 Thời gian mở (20 ngày): ${window.openStartDate.format(dateFmt)} – ${window.openEndInclusive.format(dateFmt)}",
                                    "🔓 Open window (20 days): ${window.openStartDate.format(dateFmt)} – ${window.openEndInclusive.format(dateFmt)}"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E6E46)
                            )
                            Text(
                                text = language.primary(
                                    "🔒 Tự động đóng lại ngày: ${window.closeDate.format(dateFmt)}",
                                    "🔒 Closes on: ${window.closeDate.format(dateFmt)}"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB71C1C)
                            )
                        }
                    }
                } else {
                    Text(
                        text = language.pick(
                            "Hoàn thành đủ các nhiệm vụ bên dưới để mở khóa bức tranh Tết đặc sắc này:",
                            "Complete the creative missions below to unlock this festive page:"
                        ),
                        fontSize = 12.sp,
                        color = KidColors.MutedInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        requirements!!.forEach { req ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (req.isDone) Color(0xFFE7FAEF) else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.5.dp,
                                        if (req.isDone) KidColors.Leaf else Color(0xFFE5DAC8),
                                        RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = language.primary(req.titleVi, req.titleEn),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KidColors.InkSlate,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (req.isDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = KidColors.Leaf,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFFFECE8)
                                        ) {
                                            Text(
                                                text = "${req.currentCount}/${req.targetCount}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFC62828),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val nextReq = requirements.firstOrNull { !it.isDone }
                    if (nextReq != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val (btnLabel, btnIcon, onAction) = when (nextReq.action) {
                            TetQuestAction.MIX_COLOR -> Triple(
                                language.primary("Mở Phòng Pha Màu Ngay", "Open Color Lab"),
                                Icons.Rounded.Science,
                                { onOpenColorLab() }
                            )
                            TetQuestAction.OPEN_DAILY_QUEST -> Triple(
                                language.primary("Mở Thử Thách Hôm Nay", "Open Daily Quests"),
                                Icons.Rounded.WbSunny,
                                { onOpenDailyQuest() }
                            )
                            TetQuestAction.PLAY_STUDIO_QUEST,
                            TetQuestAction.PLAY_COLOR_BY_NUMBER,
                            TetQuestAction.USE_STICKERS,
                            TetQuestAction.COLOR_PAGE -> Triple(
                                language.primary("Đi Làm Nhiệm Vụ Ngay", "Go Complete Mission"),
                                Icons.Rounded.Brush,
                                {
                                    if (suggestedPage != null) {
                                        onGoColorSuggested(suggestedPage)
                                    } else {
                                        onDismiss()
                                    }
                                }
                            )
                        }
                        Button(
                            onClick = onAction,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(btnIcon, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = btnLabel,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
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
