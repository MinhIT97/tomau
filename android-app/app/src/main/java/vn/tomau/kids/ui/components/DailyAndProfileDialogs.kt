package vn.tomau.kids.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.DailyQuestManager
import vn.tomau.kids.data.KidProfile
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun DailyQuestDialog(
    settings: AppSettings,
    todayIso: String,
    language: AppLanguage,
    onClaimReward: () -> Unit,
    onDismiss: () -> Unit
) {
    val tasks = DailyQuestManager.tasksForDate(todayIso)
    val isReady = DailyQuestManager.isRewardReady(settings, todayIso)
    val isClaimed = DailyQuestManager.isRewardClaimedToday(settings, todayIso)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = KidColors.PaperCream,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.5.dp, KidColors.Sunny, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                                .background(Color(0xFFFFB300)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = language.primary("Thử Thách Hôm Nay", "Daily Quests"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KidColors.InkSlate
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF0B8)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = Color(0xFF9C5E00),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${settings.starKeys}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF8A5100)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = language.pick(
                        "Hoàn thành 3 thử thách nhẹ nhàng để nhận 1 Chìa Khóa Sao dùng mở tranh hoặc ghép mảnh Tranh Đặc Biệt!",
                        "Complete 3 joyful tasks today to earn a Star Key for unlocking pages or puzzle pieces!"
                    ),
                    fontSize = 12.sp,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tasks.forEach { task ->
                        val prog = DailyQuestManager.progressForTask(task, settings, todayIso)
                        val done = prog >= task.targetCount
                        val frac = (prog.toFloat() / task.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (done) Color(0xFFE7FAEF) else Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.5.dp,
                                    if (done) KidColors.Leaf else Color(0xFFE5DAC8),
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = language.primary(task.titleVi, task.titleEn),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KidColors.InkSlate,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (done) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = KidColors.Leaf,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "$prog/${task.targetCount}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KidColors.Grape
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFECE5D5))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (done) KidColors.Leaf else Color(0xFFFFB300))
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    isClaimed -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KidColors.SoftMint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = language.pick(
                                    "✨ Bé đã nhận Chìa Khóa Sao hôm nay! Hẹn ngày mai nhé!",
                                    "✨ Today's Star Key collected! Come back tomorrow!"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0B5C54),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    isReady -> {
                        Button(
                            onClick = onClaimReward,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE68A00)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = language.primary("Nhận 1 Chìa Khóa Sao!", "Claim 1 Star Key!"),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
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

@Composable
fun ProfileSwitcherDialog(
    activeProfileId: String,
    language: AppLanguage,
    onSelectProfile: (KidProfile) -> Unit,
    onDismiss: () -> Unit
) {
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
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = KidColors.Grape,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = language.primary("Chọn Hồ Sơ Bé", "Choose Artist Profile"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate
                )
                Text(
                    text = language.pick(
                        "Mỗi bé giữ riêng tiến độ mở tranh, Phòng tranh & Sao thưởng trên máy!",
                        "Each profile keeps separate unlocked pages, gallery & stars offline!"
                    ),
                    fontSize = 12.sp,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KidProfile.entries.forEach { profile ->
                        val active = profile.id == activeProfileId
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) Color(profile.bgHex) else Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) KidColors.Grape else Color(0xFFE0D7C6),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onSelectProfile(profile) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(profile.bgHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = profile.emoji, fontSize = 24.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = language.pick(profile.nameVi, profile.nameEn),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = KidColors.Leaf
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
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
