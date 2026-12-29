package vn.tomau.kids.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class AgeMode {
    TODDLER_2_4,
    EXPLORER_5_8
}

enum class AppLanguage {
    VI,
    EN,
    BILINGUAL
}

enum class VoiceStyle(
    val labelVi: String,
    val labelEn: String,
    val rate: Float,
    val pitch: Float
) {
    NATURAL("Tự nhiên", "Natural", 0.96f, 1.00f),
    GENTLE("Chậm dịu", "Gentle", 0.85f, 1.01f),
    PLAYFUL("Vui tươi", "Playful", 1.02f, 1.05f)
}

enum class StudioPlayMode(val labelVi: String, val labelEn: String) {
    FREE("Tự do", "Free"),
    COLOR_QUEST("Tìm & Tô", "Find & Color"),
    COLOR_BY_NUMBER("Theo số 1·2·3", "By Number")
}

enum class BrushType {
    FILL_BUCKET,
    MARKER,
    CRAYON,
    WATERCOLOR,
    GLOW,
    RAINBOW,
    GLITTER,
    STICKER,
    ERASER
}

enum class StickerType(val labelVi: String, val labelEn: String) {
    STAR("Ngôi sao", "Star"),
    HEART("Trái tim", "Heart"),
    FLOWER("Bông hoa", "Flower"),
    SPARKLE("Lấp lánh", "Sparkle"),
    SMILE("Mặt cười", "Smile"),
    SUN("Mặt trời", "Sun"),
    DROP("Giọt nước", "Drop"),
    LEAF("Chiếc lá", "Leaf"),
    CROWN("Vương miện", "Crown"),
    RAINBOW_ICON("Cầu vồng", "Rainbow"),
    PAW("Chân mèo", "Kitty Paw")
}

enum class ColorThemePack(val labelVi: String, val labelEn: String) {
    CLASSIC("Cơ bản", "Classic"),
    CANDY_PASTEL("Kẹo Ngọt", "Candy"),
    GALAXY_NEON("Vũ Trụ Neon", "Neon")
}

enum class ArtworkFrame(val labelVi: String, val labelEn: String) {
    NONE("Không khung", "None"),
    WOOD("Khung gỗ", "Wood"),
    GOLDEN_STARS("Sao vàng", "Gold Stars"),
    FAIRYTALE("Cổ tích", "Fairytale")
}

enum class TracingGuide(val labelVi: String, val labelEn: String) {
    NONE("Giấy trơn", "Blank"),
    LETTER_A("Chữ A", "Letter A"),
    NUMBERS_123("Số 1·2·3", "1·2·3"),
    FISH("Chú Cá", "Fish"),
    HOUSE("Ngôi Nhà", "House"),
    FLOWER("Bông Hoa", "Flower"),
    ROCKET("Tên Lửa", "Rocket")
}

enum class KidProfile(
    val id: String,
    val emoji: String,
    val nameVi: String,
    val nameEn: String,
    val bgHex: Long
) {
    CAT("cat", "🐱", "Bé Mèo", "Kitty", 0xFFFFE4EC),
    DINO("dino", "🦖", "Khủng Long", "Dino", 0xFFE3F9EC),
    UNICORN("unicorn", "🦄", "Kỳ Lân", "Unicorn", 0xFFEDE6FF);

    companion object {
        fun fromId(id: String?): KidProfile = entries.find { it.id == id } ?: CAT
    }
}

enum class DailyTaskKind {
    COLOR_PAGES,
    WIN_QUEST,
    WIN_NUMBERS,
    MIX_COLORS,
    USE_STICKERS
}

data class DailyTask(
    val id: String,
    val kind: DailyTaskKind,
    val titleVi: String,
    val titleEn: String,
    val targetCount: Int
)

enum class PageCategory(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    SPECIAL("Đặc biệt", "Special"),
    FAVORITES("Yêu thích", "Favorites"),
    ANIMALS("Động vật", "Animals"),
    VIETNAM("Việt Nam", "Vietnam"),
    ZODIAC("12 Con Giáp", "12 Zodiac"),
    TET_DONG_HO("Tết & Đông Hồ", "Tet & Folk"),
    VEHICLES("Xe & Vũ trụ", "Vehicles"),
    NATURE("Thiên nhiên", "Nature"),
    LETTERS_NUMBERS("Chữ & Số", "ABC & 123")
}

enum class ShowcaseStyle(val labelVi: String, val labelEn: String) {
    SUNNY_PASTEL("Nắng ấm", "Sunny"),
    MAGIC_NIGHT("Đêm phép thuật", "Night Glow"),
    FESTIVE_SPARKLE("Lễ hội lung linh", "Sparkle"),
    POP_ART("Sắc màu nổi bật", "Pop Art")
}

enum class CheerType(val emoji: String, val labelVi: String, val labelEn: String) {
    AWESOME("👏", "Đẹp quá!", "Awesome!"),
    CREATIVE("🌟", "Sáng tạo!", "Creative!"),
    LOVE("💖", "Yêu thích!", "Love it!")
}

data class ShowcaseEntry(
    val id: String,
    val pageId: String,
    val authorName: String,
    val avatarEmoji: String,
    val avatarBgHex: Long,
    val style: ShowcaseStyle?,
    val baseLikes: Int,
    val createdAtMillis: Long,
    val customImagePath: String? = null,
    val isUserPost: Boolean = false
)

data class ColorItem(
    val id: String,
    val color: Color,
    val nameVi: String,
    val nameEn: String,
    val isCustom: Boolean = false
)

data class ColorMixResult(
    val color: Color,
    val nameVi: String,
    val nameEn: String,
    val hintVi: String,
    val hintEn: String
)

data class ColoringPage(
    val id: String,
    val category: PageCategory,
    val titleVi: String,
    val titleEn: String,
    val factVi: String,
    val factEn: String,
    @DrawableRes val lineResId: Int = 0,
    @DrawableRes val previewResId: Int = 0,
    val accentColor: Color = Color(0xFFFFB703),
    val cardTintColor: Color = Color(0xFFFFF2C2),
    val isFreeDraw: Boolean = false,
    val isFree: Boolean = true
)

data class SavedArtwork(
    val id: String,
    val pageId: String,
    val titleVi: String,
    val titleEn: String,
    val updatedAtMillis: Long,
    val thumbnailPath: String,
    val fillPath: String?,
    val overlayPath: String?
)

data class AchievementBadge(
    val id: String,
    val emoji: String,
    val titleVi: String,
    val titleEn: String,
    val descVi: String,
    val descEn: String,
    val accentHex: Long,
    val bgHex: Long,
    val targetCount: Int = 1
)

data class AppSettings(
    val activeProfileId: String = KidProfile.CAT.id,
    val ageMode: AgeMode = AgeMode.TODDLER_2_4,
    val language: AppLanguage = AppLanguage.BILINGUAL,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val voiceStyle: VoiceStyle = VoiceStyle.NATURAL,
    val preferredViVoiceName: String = "",
    val preferredEnVoiceName: String = "",
    val smartBumperEnabled: Boolean = true,
    val eyeRestMinutes: Int = 20,
    val customMixedColors: List<ColorItem> = emptyList(),
    val favoritePageIds: Set<String> = emptySet(),
    val likedShowcaseIds: Set<String> = emptySet(),
    val cheerCounts: Map<String, Int> = emptyMap(),
    val userShowcasePosts: List<ShowcaseEntry> = emptyList(),
    val completedPageIds: Set<String> = emptySet(),
    val unlockedBadgeIds: Set<String> = emptySet(),
    val questWinsCount: Int = 0,
    val colorByNumberWinsCount: Int = 0,
    val mixedColorsCount: Int = 0,
    val stickerUsedCount: Int = 0,
    val unlockedSpecialPageIds: Set<String> = emptySet(),
    val unlockAllPages: Boolean = false,
    val previewTetEvent: Boolean = false,
    val starKeys: Int = 0,
    val bonusPuzzlePieces: Map<String, Int> = emptyMap(),
    val forceUnlockedPageIds: Set<String> = emptySet(),
    val dailyQuestDate: String = "",
    val dailyRewardClaimedDate: String = "",
    val dailyStartCompletedCount: Int = 0,
    val dailyStartQuestWins: Int = 0,
    val dailyStartNumberWins: Int = 0,
    val dailyStartMixedCount: Int = 0,
    val dailyStartStickerCount: Int = 0,
    val selectedColorTheme: ColorThemePack = ColorThemePack.CLASSIC,
    val selectedFrame: ArtworkFrame = ArtworkFrame.NONE
)

fun AppLanguage.pick(vi: String, en: String): String = when (this) {
    AppLanguage.VI -> vi
    AppLanguage.EN -> en
    AppLanguage.BILINGUAL -> "$vi · $en"
}

fun AppLanguage.primary(vi: String, en: String): String = when (this) {
    AppLanguage.EN -> en
    else -> vi
}

fun AppLanguage.secondary(vi: String, en: String): String? = when (this) {
    AppLanguage.BILINGUAL -> en
    else -> null
}
