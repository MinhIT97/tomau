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

enum class BrushType {
    FILL_BUCKET,
    MARKER,
    CRAYON,
    WATERCOLOR,
    GLOW,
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
    LEAF("Chiếc lá", "Leaf")
}

enum class PageCategory(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    FAVORITES("Yêu thích", "Favorites"),
    ANIMALS("Động vật", "Animals"),
    VIETNAM("Việt Nam", "Vietnam"),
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

data class AppSettings(
    val ageMode: AgeMode = AgeMode.TODDLER_2_4,
    val language: AppLanguage = AppLanguage.BILINGUAL,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val smartBumperEnabled: Boolean = true,
    val eyeRestMinutes: Int = 20,
    val customMixedColors: List<ColorItem> = emptyList(),
    val favoritePageIds: Set<String> = emptySet(),
    val likedShowcaseIds: Set<String> = emptySet(),
    val cheerCounts: Map<String, Int> = emptyMap(),
    val userShowcasePosts: List<ShowcaseEntry> = emptyList()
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
