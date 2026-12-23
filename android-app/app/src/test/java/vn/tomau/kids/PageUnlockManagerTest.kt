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
    fun freshStartUnlocksExactly20StarterPagesAcross5Themes() {
        val fresh = AppSettings()
        assertEquals(20, PageUnlockManager.totalUnlockedCount(fresh))
        assertEquals(5, PageUnlockManager.specialPages().size)

        // All 5 themes have 4 unlocked starter pages each
        listOf(
            PageCategory.ANIMALS,
            PageCategory.VIETNAM,
            PageCategory.VEHICLES,
            PageCategory.NATURE,
            PageCategory.LETTERS_NUMBERS
        ).forEach { cat ->
            val unlocked = ColoringPagesRepository.pages.count {
                it.category == cat && PageUnlockManager.isUnlocked(it, fresh)
            }
            assertEquals(4, unlocked, "Category $cat should have 4 starter pages")
        }

        // Special masterpiece starts locked with 0/3 pieces
        val unicorn = ColoringPagesRepository.findById("unicorn")
        val status = PageUnlockManager.unlockStatus(unicorn, fresh)
        assertEquals(
            UnlockStatus.SpecialPuzzle(3, 0, PageCategory.ANIMALS, readyToAssemble = false),
            status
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
    fun parentUnlockAllBypassUnlocksAll50PagesImmediately() {
        val parentBypass = AppSettings(unlockAllPages = true)
        assertEquals(50, PageUnlockManager.totalUnlockedCount(parentBypass))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("castle"), parentBypass))
        assertTrue(PageUnlockManager.isUnlocked(ColoringPagesRepository.findById("number_ten"), parentBypass))
    }

    @Test
    fun milestoneAndRewardCountersMatchLibraryTotals() {
        assertEquals(25, PageUnlockManager.milestonePages().size)
        assertEquals(30, PageUnlockManager.totalRewardCount())
        assertEquals(0, PageUnlockManager.unlockedRewardCount(AppSettings()))

        assertTrue(PageUnlockManager.isMilestonePage("lion"))
        assertFalse(PageUnlockManager.isMilestonePage("fish"))
        assertFalse(PageUnlockManager.isMilestonePage("unicorn"))

        val afterUnlock = AppSettings(
            completedPageIds = setOf("fish"), // unlocks 3 step1 animals: lion, turtle, bunny
            unlockedSpecialPageIds = setOf("unicorn")
        )
        assertEquals(4, PageUnlockManager.unlockedRewardCount(afterUnlock))
    }
}
