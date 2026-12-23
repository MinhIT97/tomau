package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.AchievementsRepository
import vn.tomau.kids.data.AppSettings

class AchievementsRepositoryTest {

    @Test
    fun badgesListHasTwelveUniqueNonBlankBadges() {
        val badges = AchievementsRepository.badges
        assertEquals(12, badges.size)
        assertEquals(12, badges.map { it.id }.toSet().size)
        assertTrue(badges.all {
            it.titleVi.isNotBlank() && it.titleEn.isNotBlank() &&
                it.descVi.isNotBlank() && it.descEn.isNotBlank() && it.targetCount > 0
        })
    }

    @Test
    fun progressAndNewlyUnlockedWorkForCompletedPagesAndActivities() {
        val settings = AppSettings(
            completedPageIds = setOf(
                "nonla", "lantern", "fish", "cat", "dinosaur",
                "house", "rainbow", "cactus", "letter_a", "letter_c", "numbers_456"
            ),
            unlockedBadgeIds = setOf("first_art"),
            questWinsCount = 1,
            colorByNumberWinsCount = 1,
            mixedColorsCount = 1,
            stickerUsedCount = 5
        )
        val newlyUnlocked = AchievementsRepository.newlyUnlockedBadges(settings).map { it.id }.toSet()

        assertTrue(newlyUnlocked.contains("page_5"))
        assertTrue(newlyUnlocked.contains("vietnam_lover"))
        assertTrue(newlyUnlocked.contains("animal_friend"))
        assertTrue(newlyUnlocked.contains("nature_explorer"))
        assertTrue(newlyUnlocked.contains("abc_scholar"))
        assertTrue(newlyUnlocked.contains("color_mixer"))
        assertTrue(newlyUnlocked.contains("quest_star"))
        assertTrue(newlyUnlocked.contains("number_pro"))
        assertTrue(newlyUnlocked.contains("sticker_fan"))
        assertTrue(!newlyUnlocked.contains("first_art"))
        assertTrue(!newlyUnlocked.contains("page_12"))
        assertTrue(!newlyUnlocked.contains("space_driver"))
    }

    @Test
    fun totalStarsAggregatesPagesQuestsNumbersAndBadges() {
        val settings = AppSettings(
            completedPageIds = setOf("fish", "cat"),
            questWinsCount = 2,
            colorByNumberWinsCount = 1,
            unlockedBadgeIds = setOf("first_art", "quest_star")
        )
        // 2*3 + 2*2 + 1*2 + 2 = 14
        assertEquals(14, AchievementsRepository.totalStars(settings))
    }
}
