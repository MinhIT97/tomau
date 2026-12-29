package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.UnlockStatus

class PageUnlockManagerTest {

    @Test
    fun freshStartUnlocksStarterPagesAcrossThemes() {
        val fresh = AppSettings()
        assertEquals(26, PageUnlockManager.totalUnlockedCount(fresh))
        assertEquals(6, PageUnlockManager.specialPages().size)

        // Core themes have 4 starter pages each; Vietnam has 6 (includes Bánh Chưng Bánh Giầy + Cờ Tổ Quốc)
        assertEquals(
            6,
            ColoringPagesRepository.pages.count {
                it.category == PageCategory.VIETNAM && PageUnlockManager.isUnlocked(it, fresh)
            }
        )
        listOf(
            PageCategory.ANIMALS,
            PageCategory.ZODIAC,
            PageCategory.VEHICLES,
            PageCategory.NATURE,
            PageCategory.LETTERS_NUMBERS
        ).forEach { cat ->
            val unlocked = ColoringPagesRepository.pages.count {
                it.category == cat && PageUnlockManager.isUnlocked(it, fresh)
            }
            assertEquals(4, unlocked, "Category $cat should have 4 starter pages")
        }

        // Special masterpieces start locked with 0/3 pieces
        val unicorn = ColoringPagesRepository.findById("unicorn")
        assertEquals(
            UnlockStatus.SpecialPuzzle(3, 0, PageCategory.ANIMALS, readyToAssemble = false),
            PageUnlockManager.unlockStatus(unicorn, fresh)
        )
        val thinDragon = ColoringPagesRepository.findById("zodiac_thin")
        assertEquals(
            UnlockStatus.SpecialPuzzle(3, 0, PageCategory.ZODIAC, readyToAssemble = false),
            PageUnlockManager.unlockStatus(thinDragon, fresh)
        )
    }

    @Test
    fun completingCategoryPagesGraduallyUnlocksStepsAndSpecialPuzzle() {
        // Complete 1 Animal page ("fish") -> unlocks Step 1 animals (lion, turtle, bunny), still locks Step 2 & Special
        val after1 = AppSettings(completedPageIds = setOf("fish"))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("lion"), after1))
        assertFalse(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("dinosaur"), after1))

        val unicornAfter1 = PageUnlockManager.unlockStatus(ColoringPagesRepository.findById("unicorn"), after1)
        assertEquals(
            UnlockStatus.SpecialPuzzle(3, 1, PageCategory.ANIMALS, readyToAssemble = false),
            unicornAfter1
        )

        // Complete 3 Animal pages -> unlocks Step 2 AND makes Special Puzzle ("unicorn") ready to assemble
        val after3 = AppSettings(completedPageIds = setOf("fish", "cat", "lion"))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("dinosaur"), after3))
        val unicornReady = PageUnlockManager.unlockStatus(ColoringPagesRepository.findById("unicorn"), after3)
        assertEquals(
            UnlockStatus.SpecialPuzzle(3, 3, PageCategory.ANIMALS, readyToAssemble = true),
            unicornReady
        )
        assertFalse(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("unicorn"), after3))

        // After assembling puzzle piece dialog -> permanently unlocked!
        val assembled = after3.copy(unlockedSpecialPageIds = setOf("unicorn"))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("unicorn"), assembled))
    }

    @Test
    fun parentUnlockAllBypassUnlocksPermanentPagesAndTetWhenOpen() {
        val offSeason = java.time.LocalDate.of(2026, 12, 29)
        val parentBypass = AppSettings(unlockAllPages = true)
        assertEquals(67, PageUnlockManager.totalUnlockedCount(parentBypass, offSeason))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("castle"), parentBypass, offSeason))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("zodiac_thin"), parentBypass, offSeason))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("banh_chung_giay"), parentBypass, offSeason))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("vn_thanh_giong"), parentBypass, offSeason))

        val inSeason = java.time.LocalDate.of(2027, 1, 30)
        assertEquals(73, PageUnlockManager.totalUnlockedCount(parentBypass, inSeason))
    }

    @Test
    fun milestoneAndRewardCountersMatchLibraryTotals() {
        assertEquals(35, PageUnlockManager.milestonePages().size)
        assertEquals(41, PageUnlockManager.totalRewardCount())
        assertEquals(0, PageUnlockManager.unlockedRewardCount(AppSettings()))

        assertTrue(PageUnlockManager.isMilestonePage("lion"))
        assertTrue(PageUnlockManager.isMilestonePage("zodiac_ngo"))
        assertFalse(PageUnlockManager.isMilestonePage("fish"))
        assertFalse(PageUnlockManager.isMilestonePage("unicorn"))
        assertFalse(PageUnlockManager.isMilestonePage("zodiac_thin"))

        val afterUnlock = AppSettings(
            completedPageIds = setOf("fish"), // unlocks 3 step1 animals: lion, turtle, bunny
            unlockedSpecialPageIds = setOf("unicorn")
        )
        assertEquals(4, PageUnlockManager.unlockedRewardCount(afterUnlock))
    }
}
