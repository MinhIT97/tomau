package vn.tomau.kids.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.tomau.kids.BuildConfig
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.SettingsStore
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.TetEventManager
import vn.tomau.kids.data.VoiceStyle
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors
import java.time.format.DateTimeFormatter

@Composable
fun ParentCornerScreen(
    settings: AppSettings,
    savedCount: Int,
    soundManager: SoundManager,
    onSetAgeMode: (AgeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetVoice: (Boolean) -> Unit,
    onSetVoiceStyle: (VoiceStyle) -> Unit = {},
    onSetPreferredViVoice: (String) -> Unit = {},
    onSetPreferredEnVoice: (String) -> Unit = {},
    onSetSmartBumper: (Boolean) -> Unit,
    onSetUnlockAllPages: (Boolean) -> Unit = {},
    onSetPreviewTetEvent: (Boolean) -> Unit = {},
    onSetEyeRestMinutes: (Int) -> Unit,
    onPrintBlankPage: (ColoringPage) -> Unit,
    onPrintColoringPack: (String, List<ColoringPage>) -> Unit,
    onDeleteAllData: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = settings.language
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KidColors.PaperCream)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = KidColors.CardWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.size(46.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = KidColors.InkSlate)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = lang.primary("Góc Phụ Huynh", "Parent Corner"),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = lang.primary(
                        "Phiên bản ${BuildConfig.VERSION_NAME} · Miễn phí & Không quảng cáo",
                        "Version ${BuildConfig.VERSION_NAME} · Free & Ad-Free"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Age mode card
        SectionCard(title = lang.primary("Chế độ độ tuổi", "Age Mode")) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChoicePill(
                    text = lang.primary("Bé Nhỏ (2–4)", "Toddlers (2–4)"),
                    active = settings.ageMode == AgeMode.TODDLER_2_4,
                    onClick = { onSetAgeMode(AgeMode.TODDLER_2_4) },
                    modifier = Modifier.weight(1f)
                )
                ChoicePill(
                    text = lang.primary("Khám Phá (5–8)", "Explorers (5–8)"),
                    active = settings.ageMode == AgeMode.EXPLORER_5_8,
                    onClick = { onSetAgeMode(AgeMode.EXPLORER_5_8) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Language mode & Natural Voice card
        SectionCard(title = lang.primary("Ngôn ngữ & Giọng đọc tự nhiên", "Language & Natural Voice")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(
                    text = "Tiếng Việt",
                    active = settings.language == AppLanguage.VI,
                    onClick = { onSetLanguage(AppLanguage.VI) },
                    modifier = Modifier.weight(1f)
                )
                ChoicePill(
                    text = "English",
                    active = settings.language == AppLanguage.EN,
                    onClick = { onSetLanguage(AppLanguage.EN) },
                    modifier = Modifier.weight(1f)
                )
                ChoicePill(
                    text = "Song ngữ",
                    active = settings.language == AppLanguage.BILINGUAL,
                    onClick = { onSetLanguage(AppLanguage.BILINGUAL) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = lang.primary("Nhịp & sắc thái giọng đọc:", "Voice Style & Pacing:"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = KidColors.MutedInk
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceStyle.entries.forEach { style ->
                    ChoicePill(
                        text = lang.primary(style.labelVi, style.labelEn),
                        active = settings.voiceStyle == style,
                        onClick = { onSetVoiceStyle(style) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val viVoices = remember { soundManager.availableVoicesFor(isVietnamese = true) }
            val enVoices = remember { soundManager.availableVoicesFor(isVietnamese = false) }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lang.primary(
                    "Giọng Việt đang dùng: ${soundManager.activeVoiceSummary(true, lang, settings.preferredViVoiceName)} · Giọng Anh: ${soundManager.activeVoiceSummary(false, lang, settings.preferredEnVoiceName)}",
                    "Active VI voice: ${soundManager.activeVoiceSummary(true, lang, settings.preferredViVoiceName)} · EN: ${soundManager.activeVoiceSummary(false, lang, settings.preferredEnVoiceName)}"
                ),
                fontSize = 11.sp,
                color = KidColors.MutedInk
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KidColors.Teal,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            soundManager.speak(
                                "Xin chào bé! Hôm nay chúng mình cùng tô bức tranh thật đẹp nhé!",
                                "Hello little artist! Let's color a beautiful picture together!",
                                settings.language
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lang.primary("Nghe thử giọng", "Test Voice"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                if (viVoices.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KidColors.SoftYellow,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val idx = viVoices.indexOfFirst { it.name == settings.preferredViVoiceName }
                                val next = viVoices[(idx + 1) % viVoices.size]
                                onSetPreferredViVoice(next.name)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.primary("Đổi giọng Việt (${viVoices.size})", "Switch VI (${viVoices.size})"),
                                color = Color(0xFF6E4B0B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (enVoices.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KidColors.SoftLavender,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val idx = enVoices.indexOfFirst { it.name == settings.preferredEnVoiceName }
                                val next = enVoices[(idx + 1) % enVoices.size]
                                onSetPreferredEnVoice(next.name)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.primary("Đổi giọng Anh (${enVoices.size})", "Switch EN (${enVoices.size})"),
                                color = KidColors.Grape,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!soundManager.hasHighQualityViVoice() || !soundManager.isUsingGoogleTts()) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                        val settingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                        runCatching { context.startActivity(settingsIntent) }
                            .onFailure { runCatching { context.startActivity(installIntent) } }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lang.primary(
                            "Mở cài đặt Giọng đọc Google HD trên điện thoại",
                            "Open Device TTS Settings for HD Voices"
                        ),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Audio & Drawing toggles
        SectionCard(title = lang.primary("Trải nghiệm & Âm thanh", "Experience & Audio")) {
            ToggleRow(
                label = lang.primary("Âm thanh vui nhộn", "Sound Effects"),
                checked = settings.soundEnabled,
                onCheckedChange = onSetSound
            )
            ToggleRow(
                label = lang.primary("Giọng đọc từ vựng Việt–Anh", "Bilingual Voice Pronunciation"),
                checked = settings.voiceEnabled,
                onCheckedChange = onSetVoice
            )
            ToggleRow(
                label = lang.primary("Giữ nét thông minh mặc định", "Smart Bumper Default"),
                checked = settings.smartBumperEnabled,
                onCheckedChange = onSetSmartBumper
            )
            ToggleRow(
                label = lang.primary(
                    "Mở khóa tất cả ${ColoringPagesRepository.pages.size} tranh (bỏ qua nhiệm vụ)",
                    "Unlock All ${ColoringPagesRepository.pages.size} Pages (Skip Missions)"
                ),
                checked = settings.unlockAllPages,
                onCheckedChange = onSetUnlockAllPages
            )
            val tetWindow = remember(settings.previewTetEvent) {
                TetEventManager.eventWindow(previewOverride = settings.previewTetEvent)
            }
            val tetDateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
            ToggleRow(
                label = lang.primary(
                    "Xem thử Sự kiện Tết & Đông Hồ (Mở lịch ${tetWindow.openStartDate.format(tetDateFmt)} – ${tetWindow.openEndInclusive.format(tetDateFmt)})",
                    "Preview Tet & Dong Ho Event (Window ${tetWindow.openStartDate.format(tetDateFmt)} – ${tetWindow.openEndInclusive.format(tetDateFmt)})"
                ),
                checked = settings.previewTetEvent,
                onCheckedChange = onSetPreviewTetEvent
            )
        }

        // Eye-rest timer
        SectionCard(title = lang.primary("Hẹn giờ nhắc nghỉ mắt", "Eye-Break Reminder")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to lang.primary("Tắt", "Off"), 10 to "10p", 15 to "15p", 20 to "20p", 30 to "30p").forEach { (mins, label) ->
                    ChoicePill(
                        text = label,
                        active = settings.eyeRestMinutes == mins,
                        onClick = { onSetEyeRestMinutes(mins) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Off-screen bridge: print any of the 24 blank coloring sheets with visual preview
        SectionCard(title = lang.primary("In tranh giấy cho bé tô ngoài đời", "Print Blank Coloring Sheets")) {
            Text(
                text = lang.primary(
                    "Giúp bé giảm thời gian nhìn màn hình bằng cách in trực tiếp mẫu tranh đen trắng (vuốt ngang để chọn đủ ${ColoringPagesRepository.pages.size} mẫu):",
                    "Reduce screen time by printing clean black-and-white sheets straight from the app (scroll for all ${ColoringPagesRepository.pages.size}):"
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KidColors.Teal,
                    modifier = Modifier.clickable {
                        onPrintColoringPack(
                            lang.primary("TronBo${ColoringPagesRepository.pages.size}Tranh", "All${ColoringPagesRepository.pages.size}Pages"),
                            ColoringPagesRepository.pages
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Print,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.primary(
                                "In/PDF cả ${ColoringPagesRepository.pages.size} tranh",
                                "Print / PDF All ${ColoringPagesRepository.pages.size}"
                            ),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                listOf(
                    PageCategory.ANIMALS,
                    PageCategory.VIETNAM,
                    PageCategory.ZODIAC,
                    PageCategory.TET_DONG_HO,
                    PageCategory.VEHICLES,
                    PageCategory.NATURE,
                    PageCategory.LETTERS_NUMBERS
                ).forEach { cat ->
                    val catPages = ColoringPagesRepository.pages.filter { it.category == cat }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KidColors.SoftYellow,
                        modifier = Modifier.clickable {
                            onPrintColoringPack(
                                lang.primary(cat.labelVi, cat.labelEn),
                                catPages
                            )
                        }
                    ) {
                        Text(
                            text = "${lang.primary(cat.labelVi, cat.labelEn)} (${catPages.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF6E4B0B),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColoringPagesRepository.pages.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KidColors.PaperCream,
                        modifier = Modifier
                            .width(104.dp)
                            .border(1.5.dp, p.cardTintColor, RoundedCornerShape(16.dp))
                            .clickable { onPrintBlankPage(p) }
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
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
                                if (p.lineResId != 0) {
                                    Image(
                                        painter = painterResource(id = p.lineResId),
                                        contentDescription = p.titleVi,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = KidColors.InkSlate
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = lang.primary(p.titleVi, p.titleEn),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KidColors.InkSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean single-language Privacy Commitment card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = KidColors.SoftMint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF0E8074))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lang.primary("Cam kết An toàn & Quyền riêng tư", "Child Privacy Commitment"),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF0B5C54)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = lang.primary(
                        "• Không quảng cáo, không theo dõi hành vi, không yêu cầu tài khoản.\n" +
                            "• Ứng dụng hoạt động hoàn toàn offline và không xin quyền INTERNET, vị trí, danh bạ hay micro.\n" +
                            "• Toàn bộ tranh bé vẽ chỉ lưu cục bộ trên máy, tuân thủ Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15, COPPA & Google Play Families Policy.",
                        "• Zero ads, zero behavioral tracking, zero accounts required.\n" +
                            "• Works 100% offline with no INTERNET, location, contacts, or microphone permissions.\n" +
                            "• All artwork stays locally on this device, aligned with Google Play Families Policy, COPPA & Vietnam PDP Law 91/2025/QH15."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KidColors.InkSlate
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SettingsStore.PRIVACY_POLICY_URL))
                            context.startActivity(intent)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Teal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lang.primary("Xem Chính sách bảo mật", "Open Privacy Policy"),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Future roadmap note (clean single-language paragraph!)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = KidColors.SoftYellow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = lang.primary("Gói mở rộng tương lai", "Future Expansions"),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lang.primary(
                        "Hiện tại toàn bộ ${ColoringPagesRepository.pages.size} bộ tranh, Phòng Pha Màu và chế độ Vẽ Tự Do đều miễn phí 100%. Trong tương lai, nếu bổ sung gói chủ đề nâng cao sẽ chỉ mở khóa tại Góc Phụ Huynh qua Google Play Billing.",
                        "All ${ColoringPagesRepository.pages.size} coloring pages, Color Lab, and Free Draw are 100% free right now. Any future optional themed packs will stay strictly behind this Parent Corner via Google Play Billing."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KidColors.InkSlate
                )
            }
        }

        // Delete all local data control
        OutlinedButton(
            onClick = { showResetConfirm = true },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = KidColors.Coral)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = lang.primary(
                    "Xóa toàn bộ tranh & màu pha ($savedCount tranh)",
                    "Delete All Artworks & Colors ($savedCount)"
                ),
                color = KidColors.Coral,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = KidColors.PaperCream,
            title = { Text(lang.primary("Xóa toàn bộ dữ liệu?", "Delete All Local Data?")) },
            text = {
                Text(
                    lang.primary(
                        "Tất cả tranh đã lưu trong app và màu pha tùy chỉnh trên máy này sẽ bị xóa vĩnh viễn.",
                        "All saved artworks and custom mixed colors on this device will be permanently removed."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KidColors.Coral)
                ) {
                    Text(lang.primary("Xóa hết", "Delete"), color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetConfirm = false }) {
                    Text(lang.primary("Hủy", "Cancel"), color = KidColors.InkSlate)
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = KidColors.CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ChoicePill(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) KidColors.InkSlate else KidColors.PaperCream,
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else KidColors.InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
