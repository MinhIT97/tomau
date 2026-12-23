package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ArtworkFrame
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColorThemePack
import vn.tomau.kids.data.DailyQuestManager
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.StickerType
import vn.tomau.kids.data.UnlockStatus

class DailyQuestManagerTest {

    @Test
    fun tasksForDateReturnsThreeDeterministicTasks() {
        val today = DailyQuestManager.currentDateIso()
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(today))

        val dayA1 = DailyQuestManager.tasksForDate("2026-12-23")
        val dayA2 = DailyQuestManager.tasksForDate("2026-12-23")
        assertEquals(3, dayA1.size)
        assertEquals(dayA1, dayA2)
        assertEquals(3, dayA1.map { it.id }.toSet().size)
    }

    @Test
    fun dailyQuestCompletionAndRewardClaimLifecycle() {
        val date = "2026-12-23"
        val tasks = DailyQuestManager.tasksForDate(date)
        val initial = AppSettings(dailyQuestDate = date)
        assertEquals(0, DailyQuestManager.completedTaskCount(initial, date))
        assertFalse(DailyQuestManager.isRewardReady(initial, date))
        assertFalse(DailyQuestManager.isRewardClaimedToday(initial, date))

        val completedAll = initial.copy(
            completedPageIds = setOf("fish", "cat", "lion", "apple"),
            questWinsCount = 3,
            colorByNumberWinsCount = 3,
            mixedColorsCount = 3,
            stickerUsedCount = 5
        )
        assertEquals(3, DailyQuestManager.completedTaskCount(completedAll, date))
        tasks.forEach { task ->
            val cur = DailyQuestManager.progressForTask(task, completedAll, date)
            assertTrue(cur >= task.targetCount)
            assertEquals(0, DailyQuestManager.progressForTask(task, completedAll, "2026-12-24"))
        }
        assertTrue(DailyQuestManager.isRewardReady(completedAll, date))

        val claimed = completedAll.copy(dailyRewardClaimedDate = date, starKeys = 1)
        assertTrue(DailyQuestManager.isRewardClaimedToday(claimed, date))
        assertFalse(DailyQuestManager.isRewardReady(claimed, date))
    }

    @Test
    fun starKeysAndMagicUnlocksWorkAccurately() {
        val base = AppSettings()
        assertFalse(PageUnlockManager.isBrushUnlocked(BrushType.RAINBOW, base))
        assertFalse(PageUnlockManager.isBrushUnlocked(BrushType.GLITTER, base))
        assertFalse(PageUnlockManager.isColorThemeUnlocked(ColorThemePack.CANDY_PASTEL, base))
        assertFalse(PageUnlockManager.isFrameUnlocked(ArtworkFrame.WOOD, base))
        assertFalse(PageUnlockManager.isStickerUnlocked(StickerType.CROWN, base))

        // Bonus Star Key puzzle pieces combine cleanly with completed category pages
        val withPiece = base.copy(
            completedPageIds = setOf("fish", "cat"),
            bonusPuzzlePieces = mapOf(PageCategory.ANIMALS.name to 1)
        )
        assertEquals(3, PageUnlockManager.totalPiecesInCategory(PageCategory.ANIMALS, withPiece))

        // Force-unlocked milestone page opens immediately
        val forced = base.copy(forceUnlockedPageIds = setOf("whale"))
        val whalePage = vn.tomau.kids.data.ColoringPagesRepository.pages.first { it.id == "whale" }
        assertEquals(UnlockStatus.Unlocked, PageUnlockManager.unlockStatus(whalePage, forced))

        // Earned achievements unlock Rainbow brush, Wood frame, Crown sticker & Candy theme
        val progressed = base.copy(
            completedPageIds = setOf("fish", "cat", "lion"),
            unlockedSpecialPageIds = setOf("special_phoenix")
        )
        assertTrue(PageUnlockManager.isColorThemeUnlocked(ColorThemePack.CANDY_PASTEL, progressed))
        assertTrue(PageUnlockManager.isColorThemeUnlocked(ColorThemePack.GALAXY_NEON, progressed))
        assertTrue(PageUnlockManager.isFrameUnlocked(ArtworkFrame.WOOD, progressed))
        assertTrue(PageUnlockManager.isStickerUnlocked(StickerType.CROWN, progressed))
    }
}
