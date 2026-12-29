package vn.tomau.kids.data

import java.time.LocalDate

data class UnlockRule(
    val requiredCategoryCount: Int = 0,
    val isSpecialPuzzle: Boolean = false
)

sealed class UnlockStatus {
    data object Unlocked : UnlockStatus()

    data class NeedCategoryCompletions(
        val requiredCount: Int,
        val currentCount: Int,
        val category: PageCategory
    ) : UnlockStatus()

    data class SpecialPuzzle(
        val piecesRequired: Int,
        val piecesCollected: Int,
        val category: PageCategory,
        val readyToAssemble: Boolean
    ) : UnlockStatus()

    data class SeasonalEventClosed(
        val window: TetEventWindow
    ) : UnlockStatus()

    data class TetQuestLocked(
        val window: TetEventWindow,
        val requirements: List<TetQuestRequirement>
    ) : UnlockStatus()
}

/**
 * Pure Kotlin progression, theme-puzzle, and creative reward unlock manager across all 50 coloring pages,
 * plus unlock rules for magic brushes, premium stickers, theme palettes, and decorative frames.
 */
object PageUnlockManager {

    private val step1Ids = setOf(
        // Animals (3)
        "lion", "turtle", "bunny",
        // Vietnam (3)
        "one_pillar", "vn_trong_dong", "vn_to_quoc_viet_nam",
        // Zodiac (4)
        "zodiac_ty_ran", "zodiac_ngo", "zodiac_mui", "zodiac_than",
        // Vehicles (2)
        "airplane", "train",
        // Nature (3)
        "icecream", "cactus", "snowman",
        // Letters & Numbers (4)
        "letter_c", "letter_d", "numbers_456", "count_fruits"
    )

    private val step2Ids = setOf(
        // Animals (4)
        "dinosaur", "panda", "penguin", "whale",
        // Vietnam (3)
        "cyclo", "tet_peach", "vn_thanh_giong",
        // Zodiac (3)
        "zodiac_dau", "zodiac_tuat", "zodiac_hoi",
        // Vehicles (1)
        "sailboat",
        // Nature (2)
        "mushroom_house", "hot_air_balloon",
        // Letters & Numbers (3)
        "letter_e", "letter_f", "numbers_789"
    )

    val specialPageIds: Set<String> = setOf(
        "unicorn",     // Animals Special
        "lion_dance",  // Vietnam Special
        "zodiac_thin", // 12 Con Giáp Special (Rồng Vàng)
        "submarine",   // Vehicles Special
        "castle",      // Nature Special
        "number_ten"   // Letters & Numbers Special
    )

    fun ruleFor(pageId: String): UnlockRule = when (pageId) {
        in specialPageIds -> UnlockRule(requiredCategoryCount = 3, isSpecialPuzzle = true)
        in step2Ids -> UnlockRule(requiredCategoryCount = 2, isSpecialPuzzle = false)
        in step1Ids -> UnlockRule(requiredCategoryCount = 1, isSpecialPuzzle = false)
        else -> UnlockRule(requiredCategoryCount = 0, isSpecialPuzzle = false)
    }

    fun isSpecialPage(pageId: String): Boolean = pageId in specialPageIds

    fun isMilestonePage(pageId: String): Boolean = pageId in step1Ids || pageId in step2Ids

    fun milestonePages(): List<ColoringPage> =
        ColoringPagesRepository.pages.filter { isMilestonePage(it.id) }

    fun rewardPages(): List<ColoringPage> =
        ColoringPagesRepository.pages.filter { isSpecialPage(it.id) || isMilestonePage(it.id) }

    fun unlockedRewardCount(settings: AppSettings): Int =
        rewardPages().count { isUnlocked(it, settings) }

    fun totalRewardCount(): Int =
        rewardPages().size

    val themeCategories: List<PageCategory> = listOf(
        PageCategory.ANIMALS,
        PageCategory.VIETNAM,
        PageCategory.ZODIAC,
        PageCategory.VEHICLES,
        PageCategory.NATURE,
        PageCategory.LETTERS_NUMBERS
    )

    fun completedPagesInCategory(category: PageCategory, settings: AppSettings): List<ColoringPage> =
        ColoringPagesRepository.pages.filter { page ->
            page.category == category && settings.completedPageIds.contains(page.id)
        }

    fun totalPiecesInCategory(category: PageCategory, settings: AppSettings): Int {
        val completed = completedPagesInCategory(category, settings).size
        val bonus = settings.bonusPuzzlePieces[category.name] ?: 0
        return completed + bonus
    }

    fun unlockStatus(
        page: ColoringPage,
        settings: AppSettings,
        today: LocalDate = LocalDate.now()
    ): UnlockStatus {
        if (page.isFreeDraw) return UnlockStatus.Unlocked

        if (TetEventManager.isTetEventPage(page.id) || page.category == PageCategory.TET_DONG_HO) {
            val window = TetEventManager.eventWindow(today, settings.previewTetEvent)
            if (!window.isOpen) {
                return UnlockStatus.SeasonalEventClosed(window)
            }
            if (settings.unlockAllPages) {
                return UnlockStatus.Unlocked
            }
            val reqs = TetEventManager.requirementsFor(page.id, settings)
            return if (reqs.all { it.isDone }) {
                UnlockStatus.Unlocked
            } else {
                UnlockStatus.TetQuestLocked(window, reqs)
            }
        }

        if (settings.unlockAllPages) return UnlockStatus.Unlocked
        val rule = ruleFor(page.id)
        if (rule.requiredCategoryCount <= 0) return UnlockStatus.Unlocked

        return if (rule.isSpecialPuzzle) {
            if (settings.unlockedSpecialPageIds.contains(page.id)) {
                UnlockStatus.Unlocked
            } else {
                val pieces = totalPiecesInCategory(page.category, settings)
                UnlockStatus.SpecialPuzzle(
                    piecesRequired = rule.requiredCategoryCount,
                    piecesCollected = pieces.coerceAtMost(rule.requiredCategoryCount),
                    category = page.category,
                    readyToAssemble = pieces >= rule.requiredCategoryCount
                )
            }
        } else {
            if (settings.forceUnlockedPageIds.contains(page.id)) {
                return UnlockStatus.Unlocked
            }
            val have = completedPagesInCategory(page.category, settings).size
            if (have >= rule.requiredCategoryCount) {
                UnlockStatus.Unlocked
            } else {
                UnlockStatus.NeedCategoryCompletions(
                    requiredCount = rule.requiredCategoryCount,
                    currentCount = have,
                    category = page.category
                )
            }
        }
    }

    fun isUnlocked(
        page: ColoringPage,
        settings: AppSettings,
        today: LocalDate = LocalDate.now()
    ): Boolean = unlockStatus(page, settings, today) == UnlockStatus.Unlocked

    fun specialPages(): List<ColoringPage> =
        ColoringPagesRepository.pages.filter { isSpecialPage(it.id) }

    fun suggestedPageToUnlock(
        category: PageCategory,
        settings: AppSettings,
        today: LocalDate = LocalDate.now()
    ): ColoringPage? {
        val pool = if (category == PageCategory.TET_DONG_HO) {
            ColoringPagesRepository.pages.filter {
                (it.category == PageCategory.TET_DONG_HO || it.category == PageCategory.VIETNAM) &&
                    isUnlocked(it, settings, today)
            }.ifEmpty {
                ColoringPagesRepository.pages.filter { isUnlocked(it, settings, today) }
            }
        } else {
            ColoringPagesRepository.pages.filter {
                it.category == category && isUnlocked(it, settings, today)
            }
        }
        return pool.firstOrNull { !settings.completedPageIds.contains(it.id) } ?: pool.firstOrNull()
    }

    fun totalUnlockedCount(settings: AppSettings, today: LocalDate = LocalDate.now()): Int =
        ColoringPagesRepository.pages.count { isUnlocked(it, settings, today) }

    fun newlyUnlockedSpecialReadyPages(before: AppSettings, after: AppSettings): List<ColoringPage> {
        return specialPages().filter { sp ->
            val prevStatus = unlockStatus(sp, before)
            val nextStatus = unlockStatus(sp, after)
            prevStatus is UnlockStatus.SpecialPuzzle &&
                !prevStatus.readyToAssemble &&
                nextStatus is UnlockStatus.SpecialPuzzle &&
                nextStatus.readyToAssemble
        }
    }

    fun newlyUnlockedStandardPages(before: AppSettings, after: AppSettings): List<ColoringPage> {
        return ColoringPagesRepository.pages.filter { page ->
            !isSpecialPage(page.id) && !isUnlocked(page, before) && isUnlocked(page, after)
        }
    }

    // ---- Magic Brushes, Stickers, Color Themes, and Frames Unlocks ----

    fun isBrushUnlocked(brush: BrushType, settings: AppSettings): Boolean {
        if (settings.unlockAllPages) return true
        return when (brush) {
            BrushType.RAINBOW -> settings.completedPageIds.size >= 3
            BrushType.GLITTER -> settings.unlockedSpecialPageIds.isNotEmpty()
            else -> true
        }
    }

    fun brushUnlockHint(brush: BrushType, language: AppLanguage): String = when (brush) {
        BrushType.RAINBOW -> language.pick(
            "Tô xong 3 tranh bất kỳ để mở Bút Cầu Vồng!",
            "Finish 3 pages to unlock Rainbow Brush!"
        )
        BrushType.GLITTER -> language.pick(
            "Ghép mở 1 Tranh Đặc Biệt để nhận Bút Kim Tuyến!",
            "Unlock 1 Special Page for Glitter Brush!"
        )
        else -> ""
    }

    fun isStickerUnlocked(sticker: StickerType, settings: AppSettings): Boolean {
        if (settings.unlockAllPages) return true
        return when (sticker) {
            StickerType.CROWN, StickerType.RAINBOW_ICON, StickerType.PAW ->
                settings.unlockedSpecialPageIds.isNotEmpty()
            else -> true
        }
    }

    fun isColorThemeUnlocked(pack: ColorThemePack, settings: AppSettings): Boolean {
        if (settings.unlockAllPages) return true
        return when (pack) {
            ColorThemePack.CLASSIC -> true
            ColorThemePack.CANDY_PASTEL -> settings.completedPageIds.size >= 2
            ColorThemePack.GALAXY_NEON -> settings.unlockedSpecialPageIds.isNotEmpty()
        }
    }

    fun colorThemeUnlockHint(pack: ColorThemePack, language: AppLanguage): String = when (pack) {
        ColorThemePack.CANDY_PASTEL -> language.pick(
            "Tô xong 2 tranh để mở bảng màu Kẹo Ngọt!",
            "Finish 2 pages to unlock Candy Pastel!"
        )
        ColorThemePack.GALAXY_NEON -> language.pick(
            "Ghép mở 1 Tranh Đặc Biệt để mở bảng Vũ Trụ Neon!",
            "Unlock 1 Special Page for Galaxy Neon!"
        )
        ColorThemePack.CLASSIC -> ""
    }

    fun isFrameUnlocked(frame: ArtworkFrame, settings: AppSettings): Boolean {
        if (settings.unlockAllPages) return true
        return when (frame) {
            ArtworkFrame.NONE -> true
            ArtworkFrame.WOOD -> settings.completedPageIds.size >= 2
            ArtworkFrame.GOLDEN_STARS -> settings.unlockedSpecialPageIds.isNotEmpty()
            ArtworkFrame.FAIRYTALE -> settings.unlockedSpecialPageIds.size >= 3
        }
    }

    fun frameUnlockHint(frame: ArtworkFrame, language: AppLanguage): String = when (frame) {
        ArtworkFrame.WOOD -> language.pick("Tô 2 tranh để mở Khung Gỗ Ấm!", "Finish 2 pages for Wood Frame!")
        ArtworkFrame.GOLDEN_STARS -> language.pick("Mở 1 Tranh Đặc Biệt để nhận Khung Sao Vàng!", "Unlock 1 Special Page for Gold Stars Frame!")
        ArtworkFrame.FAIRYTALE -> language.pick("Mở 3 Tranh Đặc Biệt để nhận Khung Cổ Tích!", "Unlock 3 Special Pages for Fairytale Frame!")
        ArtworkFrame.NONE -> ""
    }
}
