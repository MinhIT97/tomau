package vn.tomau.kids.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object ColorPalette {
    val defaultColors: List<ColorItem> = listOf(
        ColorItem("crimson", Color(0xFFE63946), "Đỏ thắm", "Crimson"),
        ColorItem("coral", Color(0xFFFF5A5F), "Đỏ san hô", "Coral Red"),
        ColorItem("orange", Color(0xFFFF7B29), "Cam tươi", "Tangerine"),
        ColorItem("marigold", Color(0xFFFFB703), "Vàng nghệ", "Marigold"),
        ColorItem("yellow", Color(0xFFFFE14D), "Vàng chanh", "Lemon"),
        ColorItem("lime", Color(0xFF90D838), "Xanh cốm", "Lime"),
        ColorItem("green", Color(0xFF28B463), "Xanh lá", "Emerald"),
        ColorItem("mint", Color(0xFF4CD7B0), "Xanh bạc hà", "Mint"),
        ColorItem("teal", Color(0xFF14B8C4), "Xanh ngọc", "Teal"),
        ColorItem("sky", Color(0xFF4CC3FF), "Xanh trời", "Sky Blue"),
        ColorItem("blue", Color(0xFF3366FF), "Xanh dương", "Cobalt"),
        ColorItem("indigo", Color(0xFF5148C8), "Chàm", "Indigo"),
        ColorItem("purple", Color(0xFF8E5FF5), "Tím", "Violet"),
        ColorItem("magenta", Color(0xFFE048B8), "Hồng cánh sen", "Magenta"),
        ColorItem("pink", Color(0xFFFF85B8), "Hồng phấn", "Rose Pink"),
        ColorItem("peach", Color(0xFFFFCBA4), "Màu da", "Peach"),
        ColorItem("brown", Color(0xFF9C6644), "Nâu gỗ", "Sienna"),
        ColorItem("white", Color(0xFFFFFFFF), "Trắng", "Titanium White"),
        ColorItem("dark", Color(0xFF2C3E50), "Than chì", "Charcoal")
    )

    val toddlerColors: List<ColorItem> = listOf(
        defaultColors[1],  // Coral Red
        defaultColors[2],  // Orange
        defaultColors[4],  // Lemon Yellow
        defaultColors[6],  // Emerald Green
        defaultColors[9],  // Sky Blue
        defaultColors[10], // Cobalt Blue
        defaultColors[12], // Violet
        defaultColors[14], // Rose Pink
        defaultColors[16], // Brown
        defaultColors[15], // Peach
        defaultColors[17], // White
        defaultColors[18]  // Charcoal
    )

    val candyPastelColors: List<ColorItem> = listOf(
        ColorItem("candy_strawberry", Color(0xFFFF9EB5), "Kem dâu", "Strawberry"),
        ColorItem("candy_peach", Color(0xFFFFBC99), "Đào sữa", "Peach Milk"),
        ColorItem("candy_lemon", Color(0xFFFFF08A), "Chanh kem", "Lemon Cream"),
        ColorItem("candy_melon", Color(0xFFA6E89E), "Dưa lưới", "Melon"),
        ColorItem("candy_mint", Color(0xFF98F0DC), "Bạc hà", "Sweet Mint"),
        ColorItem("candy_sky", Color(0xFF99D8FF), "Mây xanh", "Baby Sky"),
        ColorItem("candy_periwinkle", Color(0xFFB3BAFF), "Oải hương", "Periwinkle"),
        ColorItem("candy_lilac", Color(0xFFD5A6FF), "Tím khoai môn", "Taro"),
        ColorItem("candy_bubblegum", Color(0xFFFFADE7), "Kẹo hồng", "Bubblegum"),
        ColorItem("candy_caramel", Color(0xFFD9A377), "Bánh quy", "Cookie"),
        ColorItem("white", Color(0xFFFFFFFF), "Trắng", "White"),
        ColorItem("dark", Color(0xFF566573), "Xám dịu", "Soft Slate")
    )

    val galaxyNeonColors: List<ColorItem> = listOf(
        ColorItem("neon_ruby", Color(0xFFFF1F6E), "Hồng Neon", "Neon Rose"),
        ColorItem("neon_flame", Color(0xFFFF6E1A), "Cam Rực", "Blaze Orange"),
        ColorItem("neon_sun", Color(0xFFFFEA00), "Vàng Chói", "Solar Gold"),
        ColorItem("neon_lime", Color(0xFF76FF03), "Xanh Lân Tinh", "Laser Lime"),
        ColorItem("neon_jade", Color(0xFF00E676), "Ngọc Sáng", "Neon Jade"),
        ColorItem("neon_cyan", Color(0xFF00E5FF), "Xanh Băng", "Cyber Cyan"),
        ColorItem("neon_electric", Color(0xFF2979FF), "Xanh Tia Chớp", "Electric Blue"),
        ColorItem("neon_violet", Color(0xFFA64DFF), "Tím Vũ Trụ", "Cosmic Violet"),
        ColorItem("neon_magenta", Color(0xFFFF40FF), "Hồng Ngân Hà", "Plasma Pink"),
        ColorItem("neon_star", Color(0xFFFFD166), "Ánh Sao", "Starlight"),
        ColorItem("white", Color(0xFFFFFFFF), "Trắng Sáng", "Pure Glow"),
        ColorItem("dark", Color(0xFF1B2340), "Đêm Sao", "Deep Space")
    )

    val labBaseColors: List<ColorItem> = listOf(
        ColorItem("red", Color(0xFFFF4D5A), "Đỏ", "Red"),
        ColorItem("yellow", Color(0xFFFFD426), "Vàng", "Yellow"),
        ColorItem("blue", Color(0xFF3F6AF8), "Xanh dương", "Blue"),
        ColorItem("white", Color(0xFFFFFFFF), "Trắng", "White"),
        ColorItem("green", Color(0xFF28B463), "Xanh lá", "Green"),
        ColorItem("orange", Color(0xFFFF8C2B), "Cam", "Orange"),
        ColorItem("purple", Color(0xFF8E5FF5), "Tím", "Purple"),
        ColorItem("pink", Color(0xFFFF75B5), "Hồng", "Pink"),
        ColorItem("dark", Color(0xFF2C3E50), "Đen", "Black")
    )

    private val exactMixes: Map<Pair<String, String>, ColorMixResult> = mapOf(
        pair("red", "yellow") to ColorMixResult(
            Color(0xFFFF8C2B), "Màu cam", "Orange",
            "Đỏ pha vàng ra màu cam rực rỡ như quả cam!",
            "Red and yellow make bright orange!"
        ),
        pair("blue", "yellow") to ColorMixResult(
            Color(0xFF28B463), "Xanh lá", "Green",
            "Xanh dương pha vàng ra màu xanh lá cây!",
            "Blue and yellow make leafy green!"
        ),
        pair("red", "blue") to ColorMixResult(
            Color(0xFF8E5FF5), "Màu tím", "Purple",
            "Đỏ pha xanh dương ra màu tím mộng mơ!",
            "Red and blue make lovely purple!"
        ),
        pair("red", "white") to ColorMixResult(
            Color(0xFFFF8AC2), "Màu hồng", "Pink",
            "Đỏ thêm trắng dịu lại thành màu hồng ngọt ngào!",
            "Red and white make sweet pink!"
        ),
        pair("blue", "white") to ColorMixResult(
            Color(0xFF7CD4FF), "Xanh trời", "Sky Blue",
            "Xanh dương thêm trắng sáng như bầu trời!",
            "Blue and white make bright sky blue!"
        ),
        pair("green", "yellow") to ColorMixResult(
            Color(0xFF9DE041), "Xanh cốm", "Lime Green",
            "Xanh lá pha vàng tươi như lá non!",
            "Green and yellow make fresh lime!"
        ),
        pair("orange", "yellow") to ColorMixResult(
            Color(0xFFFFB526), "Vàng cam", "Amber",
            "Cam pha vàng ấm áp như ánh mặt trời!",
            "Orange and yellow make sunny amber!"
        ),
        pair("red", "orange") to ColorMixResult(
            Color(0xFFFF643A), "Đỏ san hô", "Coral",
            "Đỏ pha cam rực rỡ như rặng san hô!",
            "Red and orange make glowing coral!"
        ),
        pair("red", "green") to ColorMixResult(
            Color(0xFF9C6644), "Màu nâu", "Brown",
            "Đỏ pha xanh lá tạo thành màu nâu đất!",
            "Red and green make earthy brown!"
        ),
        pair("blue", "green") to ColorMixResult(
            Color(0xFF1CC5B7), "Xanh ngọc", "Teal",
            "Xanh dương pha xanh lá ra màu nước biển ngọc!",
            "Blue and green make ocean teal!"
        ),
        pair("white", "dark") to ColorMixResult(
            Color(0xFF9AA5B1), "Màu xám", "Gray",
            "Trắng pha đen ra màu xám như đám mây mưa!",
            "White and black make soft gray!"
        ),
        pair("orange", "white") to ColorMixResult(
            Color(0xFFFFCBA4), "Màu đào", "Peach",
            "Cam thêm trắng nhẹ nhàng thành màu quả đào!",
            "Orange and white make soft peach!"
        ),
        pair("green", "white") to ColorMixResult(
            Color(0xFF8BE2B0), "Xanh bạc hà", "Mint",
            "Xanh lá thêm trắng mát như kem bạc hà!",
            "Green and white make cool mint!"
        ),
        pair("red", "dark") to ColorMixResult(
            Color(0xFF912B3B), "Đỏ đậm", "Maroon",
            "Đỏ pha tối tạo thành màu đỏ mận chín!",
            "Red and dark make deep maroon!"
        ),
        pair("blue", "dark") to ColorMixResult(
            Color(0xFF223C73), "Xanh đêm", "Navy",
            "Xanh dương pha tối như bầu trời ban đêm!",
            "Blue and dark make night navy!"
        ),
        pair("yellow", "dark") to ColorMixResult(
            Color(0xFF8F8433), "Xanh rêu", "Olive",
            "Vàng pha tối tạo thành màu xanh rêu!",
            "Yellow and dark make moss olive!"
        ),
        pair("orange", "blue") to ColorMixResult(
            Color(0xFF8A6A58), "Nâu socola", "Chocolate",
            "Cam pha xanh dương tạo màu nâu ấm!",
            "Orange and blue make cozy brown!"
        ),
        pair("orange", "green") to ColorMixResult(
            Color(0xFFC4A135), "Vàng đất", "Ochre",
            "Cam pha xanh lá tạo màu vàng đất!",
            "Orange and green make warm ochre!"
        ),
        pair("orange", "dark") to ColorMixResult(
            Color(0xFF7D4927), "Nâu gỗ", "Wood Brown",
            "Cam pha tối thành màu nâu gỗ cây!",
            "Orange and dark make wood brown!"
        ),
        pair("green", "dark") to ColorMixResult(
            Color(0xFF1F6342), "Xanh rừng", "Forest",
            "Xanh lá pha tối thành màu xanh rừng rậm!",
            "Green and dark make forest green!"
        )
    )

    private fun pair(a: String, b: String): Pair<String, String> =
        if (a <= b) a to b else b to a

    fun mix(first: ColorItem, second: ColorItem): ColorMixResult {
        if (first.id == second.id) {
            return ColorMixResult(
                color = first.color,
                nameVi = first.nameVi,
                nameEn = first.nameEn,
                hintVi = "Hai giọt giống nhau vẫn là ${first.nameVi.lowercase()}!",
                hintEn = "Two same drops stay ${first.nameEn.lowercase()}!"
            )
        }
        val key = pair(first.id, second.id)
        exactMixes[key]?.let { return it }

        val blended = lerp(first.color, second.color, 0.5f)
        return ColorMixResult(
            color = blended,
            nameVi = "${first.nameVi}–${second.nameVi}",
            nameEn = "${first.nameEn}-${second.nameEn}",
            hintVi = "Màu pha mới cực kỳ sáng tạo của bé!",
            hintEn = "A brand-new creative color mix!"
        )
    }
}
