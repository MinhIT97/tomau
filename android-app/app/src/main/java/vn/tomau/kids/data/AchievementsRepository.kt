package vn.tomau.kids.data

object AchievementsRepository {

    val badges: List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "first_art",
            emoji = "🎨",
            titleVi = "Họa Sĩ Nhí",
            titleEn = "First Masterpiece",
            descVi = "Hoàn thành bức tranh đầu tiên",
            descEn = "Complete your 1st coloring page",
            accentHex = 0xFFFF5A5FL,
            bgHex = 0xFFFFE9EC,
            targetCount = 1
        ),
        AchievementBadge(
            id = "page_5",
            emoji = "🌈",
            titleVi = "Nhà Sáng Tạo",
            titleEn = "Color Creator",
            descVi = "Hoàn thành 5 bức tranh khác nhau",
            descEn = "Complete 5 different pages",
            accentHex = 0xFFFFB703L,
            bgHex = 0xFFFFF4D1,
            targetCount = 5
        ),
        AchievementBadge(
            id = "page_12",
            emoji = "👑",
            titleVi = "Ngôi Sao Tô Màu",
            titleEn = "Coloring Superstar",
            descVi = "Hoàn thành 12 bức tranh khác nhau",
            descEn = "Complete 12 different pages",
            accentHex = 0xFF8E5FF5L,
            bgHex = 0xFFEDE6FF,
            targetCount = 12
        ),
        AchievementBadge(
            id = "vietnam_lover",
            emoji = "🏮",
            titleVi = "Em Yêu Việt Nam",
            titleEn = "Vietnam Explorer",
            descVi = "Hoàn thành 2 tranh văn hóa Việt Nam",
            descEn = "Complete 2 Vietnam cultural pages",
            accentHex = 0xFFE63946L,
            bgHex = 0xFFFFECE8,
            targetCount = 2
        ),
        AchievementBadge(
            id = "animal_friend",
            emoji = "🦕",
            titleVi = "Bạn Của Muông Thú",
            titleEn = "Animal Friend",
            descVi = "Hoàn thành 3 tranh chủ đề Động vật",
            descEn = "Complete 3 animal coloring pages",
            accentHex = 0xFF28B463L,
            bgHex = 0xFFE3F9EC,
            targetCount = 3
        ),
        AchievementBadge(
            id = "space_driver",
            emoji = "🚀",
            titleVi = "Phi Hành Gia Nhí",
            titleEn = "Space & Wheels",
            descVi = "Hoàn thành 2 tranh Xe & Vũ trụ",
            descEn = "Complete 2 vehicle or space pages",
            accentHex = 0xFF3F8CFFL,
            bgHex = 0xFFE5F2FF,
            targetCount = 2
        ),
        AchievementBadge(
            id = "nature_explorer",
            emoji = "🌿",
            titleVi = "Yêu Thiên Nhiên",
            titleEn = "Nature Explorer",
            descVi = "Hoàn thành 3 tranh chủ đề Thiên nhiên",
            descEn = "Complete 3 nature & fantasy pages",
            accentHex = 0xFF28B463L,
            bgHex = 0xFFE3F9EC,
            targetCount = 3
        ),
        AchievementBadge(
            id = "abc_scholar",
            emoji = "🔤",
            titleVi = "Bé Giỏi Chữ & Số",
            titleEn = "ABC & 123 Star",
            descVi = "Hoàn thành 3 tranh Chữ cái & Số đếm",
            descEn = "Complete 3 Alphabet or Number pages",
            accentHex = 0xFF14B8C4L,
            bgHex = 0xFFE0F7FA,
            targetCount = 3
        ),
        AchievementBadge(
            id = "color_mixer",
            emoji = "🧪",
            titleVi = "Phù Thủy Pha Màu",
            titleEn = "Color Wizard",
            descVi = "Tự pha 1 sắc màu mới của riêng bé",
            descEn = "Mix your own custom color",
            accentHex = 0xFFE68A00L,
            bgHex = 0xFFFFF2CC,
            targetCount = 1
        ),
        AchievementBadge(
            id = "quest_star",
            emoji = "🔍",
            titleVi = "Thám Tử Sắc Màu",
            titleEn = "Color Detective",
            descVi = "Thắng 1 lượt chơi Tìm & Tô màu",
            descEn = "Finish 1 Find & Color challenge",
            accentHex = 0xFF1CC5B7L,
            bgHex = 0xFFDDF7F3,
            targetCount = 1
        ),
        AchievementBadge(
            id = "number_pro",
            emoji = "🔢",
            titleVi = "Siêu Nhí Số Học",
            titleEn = "Number Artist",
            descVi = "Hoàn thành 1 tranh Tô theo số 1·2·3",
            descEn = "Finish 1 Color-by-Number page",
            accentHex = 0xFF5148C8L,
            bgHex = 0xFFECEBFF,
            targetCount = 1
        ),
        AchievementBadge(
            id = "sticker_fan",
            emoji = "⭐",
            titleVi = "Trang Trí Lung Linh",
            titleEn = "Sticker Star",
            descVi = "Dán 5 nhãn dán Sticker lên tranh",
            descEn = "Stamp 5 stickers onto your art",
            accentHex = 0xFFE048B8L,
            bgHex = 0xFFFFEBF6,
            targetCount = 5
        )
    )

    fun progressForBadge(badge: AchievementBadge, settings: AppSettings): Int {
        val completedPages = settings.completedPageIds.mapNotNull { id ->
            ColoringPagesRepository.pages.find { it.id == id }
        }
        return when (badge.id) {
            "first_art", "page_5", "page_12" -> settings.completedPageIds.size
            "vietnam_lover" -> completedPages.count {
                it.category == PageCategory.VIETNAM ||
                    it.category == PageCategory.TET_DONG_HO ||
                    it.category == PageCategory.ZODIAC
            }
            "animal_friend" -> completedPages.count { it.category == PageCategory.ANIMALS }
            "space_driver" -> completedPages.count { it.category == PageCategory.VEHICLES }
            "nature_explorer" -> completedPages.count { it.category == PageCategory.NATURE }
            "abc_scholar" -> completedPages.count { it.category == PageCategory.LETTERS_NUMBERS }
            "color_mixer" -> maxOf(settings.mixedColorsCount, settings.customMixedColors.size)
            "quest_star" -> settings.questWinsCount
            "number_pro" -> settings.colorByNumberWinsCount
            "sticker_fan" -> settings.stickerUsedCount
            else -> 0
        }.coerceAtMost(badge.targetCount)
    }

    fun newlyUnlockedBadges(settings: AppSettings): List<AchievementBadge> =
        badges.filter { badge ->
            !settings.unlockedBadgeIds.contains(badge.id) &&
                progressForBadge(badge, settings) >= badge.targetCount
        }

    fun totalStars(settings: AppSettings): Int =
        settings.completedPageIds.size * 3 +
            settings.questWinsCount * 2 +
            settings.colorByNumberWinsCount * 2 +
            settings.unlockedBadgeIds.size +
            settings.unlockedSpecialPageIds.size * 3
}
