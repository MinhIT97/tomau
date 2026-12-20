package vn.tomau.kids.data

import androidx.compose.ui.graphics.Color
import vn.tomau.kids.R

object ColoringPagesRepository {

    val freeDrawPage = ColoringPage(
        id = "free_draw",
        category = PageCategory.NATURE,
        titleVi = "Vẽ tự do",
        titleEn = "Free Draw",
        factVi = "Hãy tự tay sáng tạo thế giới sắc màu của riêng bé!",
        factEn = "Create your very own colorful world from scratch!",
        accentColor = Color(0xFF8E5FF5),
        cardTintColor = Color(0xFFEDE6FF),
        isFreeDraw = true
    )

    val pages: List<ColoringPage> = listOf(
        ColoringPage(
            id = "fish",
            category = PageCategory.ANIMALS,
            titleVi = "Chú Cá Nhỏ",
            titleEn = "Happy Fish",
            factVi = "Cá thở dưới nước bằng mang và vẫy đuôi để bơi thật nhanh!",
            factEn = "Fish breathe underwater with gills and wag their tail to swim!",
            lineResId = R.drawable.page_fish_line,
            previewResId = R.drawable.page_fish_preview,
            accentColor = Color(0xFF1CC5B7),
            cardTintColor = Color(0xFFE0F7F5)
        ),
        ColoringPage(
            id = "butterfly",
            category = PageCategory.ANIMALS,
            titleVi = "Bạn Bướm Xinh",
            titleEn = "Pretty Butterfly",
            factVi = "Hai đôi cánh bướm đối xứng nhau như chiếc gương diệu kỳ!",
            factEn = "Butterfly wings match symmetrically like a magic mirror!",
            lineResId = R.drawable.page_butterfly_line,
            previewResId = R.drawable.page_butterfly_preview,
            accentColor = Color(0xFFFF75B5),
            cardTintColor = Color(0xFFFFEAF3)
        ),
        ColoringPage(
            id = "cat",
            category = PageCategory.ANIMALS,
            titleVi = "Chú Mèo Ngoan",
            titleEn = "Cute Kitty",
            factVi = "Mèo dùng bộ ria để đo xem lối đi có đủ rộng không đấy!",
            factEn = "Cats use their whiskers to measure if a gap is wide enough!",
            lineResId = R.drawable.page_cat_line,
            previewResId = R.drawable.page_cat_preview,
            accentColor = Color(0xFFFF8C2B),
            cardTintColor = Color(0xFFFFEFE0)
        ),
        ColoringPage(
            id = "elephant",
            category = PageCategory.ANIMALS,
            titleVi = "Voi Con Đáng Yêu",
            titleEn = "Baby Elephant",
            factVi = "Voi là loài động vật trên cạn lớn nhất và có trí nhớ rất giỏi!",
            factEn = "Elephants are the largest land animals with amazing memory!",
            lineResId = R.drawable.page_elephant_line,
            previewResId = R.drawable.page_elephant_preview,
            accentColor = Color(0xFF3F8CFF),
            cardTintColor = Color(0xFFE5F2FF)
        ),
        ColoringPage(
            id = "nonla",
            category = PageCategory.VIETNAM,
            titleVi = "Nón Lá & Hoa Sen",
            titleEn = "Conical Hat & Lotus",
            factVi = "Nón lá và hoa sen là những biểu tượng thân thương của Việt Nam!",
            factEn = "The conical hat and lotus flower are beloved icons of Vietnam!",
            lineResId = R.drawable.page_nonla_line,
            previewResId = R.drawable.page_nonla_preview,
            accentColor = Color(0xFFFF5A8A),
            cardTintColor = Color(0xFFFFEBF2)
        ),
        ColoringPage(
            id = "lantern",
            category = PageCategory.VIETNAM,
            titleVi = "Đèn Ông Sao",
            titleEn = "Star Lantern",
            factVi = "Tết Trung Thu, thiếu nhi Việt Nam rước đèn ông sao dưới ánh trăng rằm!",
            factEn = "During Mid-Autumn Festival, kids carry star lanterns under the moon!",
            lineResId = R.drawable.page_lantern_line,
            previewResId = R.drawable.page_lantern_preview,
            accentColor = Color(0xFFFFB703),
            cardTintColor = Color(0xFFFFF5D6)
        ),
        ColoringPage(
            id = "house",
            category = PageCategory.NATURE,
            titleVi = "Ngôi Nhà Nhỏ",
            titleEn = "Cozy House",
            factVi = "Ngôi nhà là nơi gia đình quây quần, yêu thương và cùng vẽ tranh!",
            factEn = "Home is where families gather with love and draw together!",
            lineResId = R.drawable.page_house_line,
            previewResId = R.drawable.page_house_preview,
            accentColor = Color(0xFFFF5A5F),
            cardTintColor = Color(0xFFFFE8E8)
        ),
        ColoringPage(
            id = "car",
            category = PageCategory.NATURE,
            titleVi = "Ô Tô Vui Vẻ",
            titleEn = "Friendly Car",
            factVi = "Khi qua đường, bé nhớ nhìn đèn xanh – đỏ – vàng nhé!",
            factEn = "Remember red, yellow, and green traffic lights when crossing!",
            lineResId = R.drawable.page_car_line,
            previewResId = R.drawable.page_car_preview,
            accentColor = Color(0xFF3F6AF8),
            cardTintColor = Color(0xFFE7EEFF)
        ),
        ColoringPage(
            id = "sunflower",
            category = PageCategory.NATURE,
            titleVi = "Hoa Hướng Dương",
            titleEn = "Happy Sunflower",
            factVi = "Hoa hướng dương luôn vươn mình quay về phía ánh mặt trời!",
            factEn = "Sunflowers love turning their bright faces toward the sun!",
            lineResId = R.drawable.page_sunflower_line,
            previewResId = R.drawable.page_sunflower_preview,
            accentColor = Color(0xFFF5A600),
            cardTintColor = Color(0xFFFFF3D1)
        ),
        ColoringPage(
            id = "rainbow",
            category = PageCategory.NATURE,
            titleVi = "Cầu Vồng Sau Mưa",
            titleEn = "Sunny Rainbow",
            factVi = "Cầu vồng có 7 sắc màu rực rỡ: đỏ, cam, vàng, lục, lam, chàm, tím!",
            factEn = "Rainbows shine with 7 colors after rain meets sunshine!",
            lineResId = R.drawable.page_rainbow_line,
            previewResId = R.drawable.page_rainbow_preview,
            accentColor = Color(0xFF28B463),
            cardTintColor = Color(0xFFE3F9EC)
        ),
        ColoringPage(
            id = "letter_a",
            category = PageCategory.LETTERS_NUMBERS,
            titleVi = "Chữ A · Quả Táo",
            titleEn = "Letter A · Apple",
            factVi = "Chữ A đứng đầu bảng chữ cái! A is for Apple (Quả táo).",
            factEn = "A is the very first letter! A is for Apple (Quả táo).",
            lineResId = R.drawable.page_letter_a_line,
            previewResId = R.drawable.page_letter_a_preview,
            accentColor = Color(0xFFFF4D5A),
            cardTintColor = Color(0xFFFFE9EC)
        ),
        ColoringPage(
            id = "numbers_123",
            category = PageCategory.LETTERS_NUMBERS,
            titleVi = "Số 1 · 2 · 3",
            titleEn = "Numbers 1 · 2 · 3",
            factVi = "Hãy vừa tô màu vừa đếm cùng bé: Một, Hai, Ba — One, Two, Three!",
            factEn = "Count while coloring: One, Two, Three — Một, Hai, Ba!",
            lineResId = R.drawable.page_numbers_123_line,
            previewResId = R.drawable.page_numbers_123_preview,
            accentColor = Color(0xFF8E5FF5),
            cardTintColor = Color(0xFFEDE6FF)
        )
    )

    fun findById(id: String): ColoringPage =
        if (id == freeDrawPage.id) freeDrawPage else pages.find { it.id == id } ?: pages.first()
}
