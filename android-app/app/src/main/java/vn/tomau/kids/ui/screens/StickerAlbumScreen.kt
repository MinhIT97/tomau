package vn.tomau.kids.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.tomau.kids.data.AchievementBadge
import vn.tomau.kids.data.AchievementsRepository
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.data.secondary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun StickerAlbumScreen(
    settings: AppSettings,
    soundManager: SoundManager,
    onBack: () -> Unit
) {
    val lang = settings.language
    val totalStars = AchievementsRepository.totalStars(settings)
    val unlockedCount = settings.unlockedBadgeIds.size
    val totalBadges = AchievementsRepository.badges.size
    val completedPagesCount = settings.completedPageIds.size
    val totalPagesCount = ColoringPagesRepository.pages.size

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
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                    text = lang.primary("Sổ Tay Sao Thưởng", "Star & Badge Album"),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                lang.secondary("Sổ tay huy hiệu của bé", "Your Creative Badges")?.let { sub ->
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

        // Trophy & Star Hero Summary Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(2.dp, Color(0xFFF3CF6B), RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFB300)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lang.pick("$totalStars Sao lấp lánh", "$totalStars Shining Stars"),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate
                        )
                        Text(
                            text = lang.pick(
                                "Tô hoàn thành tranh, chơi Tìm & Tô và Tô theo số để sưu tầm sao nhé!",
                                "Finish pages, Color Quests, and 1·2·3 puzzles to collect stars!"
                            ),
                            fontSize = 12.sp,
                            color = KidColors.MutedInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlbumStatPill(
                        label = lang.primary("Huy hiệu", "Badges"),
                        value = "$unlockedCount/$totalBadges",
                        bgColor = KidColors.SoftLavender,
                        accentColor = KidColors.Grape,
                        modifier = Modifier.weight(1f)
                    )
                    AlbumStatPill(
                        label = lang.primary("Tranh xong", "Pages"),
                        value = "$completedPagesCount/$totalPagesCount",
                        bgColor = KidColors.SoftMint,
                        accentColor = KidColors.Teal,
                        modifier = Modifier.weight(1f)
                    )
                    AlbumStatPill(
                        label = lang.primary("Trò chơi", "Quests"),
                        value = "${settings.questWinsCount + settings.colorByNumberWinsCount}",
                        bgColor = KidColors.SoftPeach,
                        accentColor = KidColors.Coral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Badge Collection Grid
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
}

@Composable
private fun AlbumStatPill(
    label: String,
    value: String,
    bgColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 11.sp,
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

            // Smooth rounded local progress bar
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
