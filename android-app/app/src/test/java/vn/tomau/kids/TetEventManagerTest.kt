package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageUnlockManager
import vn.tomau.kids.data.TetEventManager
import vn.tomau.kids.data.UnlockStatus
import java.time.LocalDate

class TetEventManagerTest {

    @Test
    fun vietnameseLunarNewYearDatesMatchCalendar() {
        assertEquals(LocalDate.of(2026, 2, 17), TetEventManager.tetDateForLunarYear(2026))
        assertEquals(LocalDate.of(2027, 2, 6), TetEventManager.tetDateForLunarYear(2027))
        assertEquals(LocalDate.of(2028, 1, 26), TetEventManager.tetDateForLunarYear(2028))
        assertEquals(LocalDate.of(2029, 2, 13), TetEventManager.tetDateForLunarYear(2029))
        assertEquals(LocalDate.of(2030, 2, 2), TetEventManager.tetDateForLunarYear(2030))
    }

    @Test
    fun tetEventOpens10DaysBeforeAndClosesAfter20Days() {
        // Tet 2027 is 2027-02-06 -> opens 2027-01-27 (day 1) through 2027-02-15 (day 20), closes 2027-02-16
        val dayBeforeOpen = TetEventManager.eventWindow(LocalDate.of(2027, 1, 26))
        assertFalse(dayBeforeOpen.isOpen)
        assertEquals(1L, dayBeforeOpen.daysUntilOpen)

        val openDay1 = TetEventManager.eventWindow(LocalDate.of(2027, 1, 27))
        assertTrue(openDay1.isOpen)
        assertTrue(openDay1.isCalendarOpen)
        assertEquals(1, openDay1.dayIndex)
        assertEquals(20, openDay1.daysRemainingOpen)
        assertNull(openDay1.justClosedDaysAgo)

        val mung1Tet = TetEventManager.eventWindow(LocalDate.of(2027, 2, 6))
        assertTrue(mung1Tet.isOpen)
        assertEquals(11, mung1Tet.dayIndex)
        assertEquals(10, mung1Tet.daysRemainingOpen)

        val openDay20 = TetEventManager.eventWindow(LocalDate.of(2027, 2, 15))
        assertTrue(openDay20.isOpen)
        assertEquals(20, openDay20.dayIndex)
        assertEquals(1, openDay20.daysRemainingOpen)

        val closedDay21 = TetEventManager.eventWindow(LocalDate.of(2027, 2, 16))
        assertFalse(closedDay21.isOpen)
        assertFalse(closedDay21.isCalendarOpen)
        assertNotNull(closedDay21.justClosedDaysAgo)
        assertEquals(1L, closedDay21.justClosedDaysAgo)
        assertEquals(2028, closedDay21.lunarYear)
    }

    @Test
    fun tetAndDongHoPagesRequireBothOpenWindowAndQuestCompletion() {
        val offSeason = LocalDate.of(2026, 12, 29)
        val inSeason = LocalDate.of(2027, 1, 30)
        val mamNguQua = ColoringPagesRepository.findById("tet_mam_ngu_qua")
        val ongDo = ColoringPagesRepository.findById("tet_ong_do")
        val damCuoiChuot = ColoringPagesRepository.findById("dongho_dam_cuoi_chuot")

        // Even with completed pages & unlockAllPages, off-season keeps seasonal pages closed
        val progressedOffSeason = AppSettings(
            completedPageIds = setOf("fish", "cat", "tet_mam_ngu_qua"),
            mixedColorsCount = 2,
            unlockAllPages = true
        )
        assertTrue(
            PageUnlockManager.unlockStatus(mamNguQua, progressedOffSeason, offSeason) is UnlockStatus.SeasonalEventClosed
        )

        // During the 20-day window, fresh user still sees TetQuestLocked
        val freshInSeason = AppSettings()
        assertTrue(
            PageUnlockManager.unlockStatus(mamNguQua, freshInSeason, inSeason) is UnlockStatus.TetQuestLocked
        )
        assertTrue(
            PageUnlockManager.unlockStatus(ongDo, freshInSeason, inSeason) is UnlockStatus.TetQuestLocked
        )

        // Completing 1 page unlocks Mâm Ngũ Quả, while Ông Đồ still waits for Color Lab mix + 2 pages
        val after1Page = AppSettings(completedPageIds = setOf("fish"))
        assertTrue(PageUnlockManager.isUnlocked(mamNguQua, after1Page, inSeason))
        assertTrue(
            PageUnlockManager.unlockStatus(ongDo, after1Page, inSeason) is UnlockStatus.TetQuestLocked
        )

        // Completing 2 pages + mixing 1 custom color unlocks Ông Đồ
        val afterMixAnd2 = after1Page.copy(
            completedPageIds = setOf("fish", "tet_mam_ngu_qua"),
            mixedColorsCount = 1
        )
        assertTrue(PageUnlockManager.isUnlocked(ongDo, afterMixAnd2, inSeason))

        // Đám Cưới Chuột unlocks after 3 Tet/DongHo pages + Daily Quest reward
        val afterTetMaster = afterMixAnd2.copy(
            completedPageIds = setOf("tet_mam_ngu_qua", "tet_ong_do", "tet_cho_hoa_xuan"),
            dailyRewardClaimedDate = "2027-01-30"
        )
        assertTrue(PageUnlockManager.isUnlocked(damCuoiChuot, afterTetMaster, inSeason))

        // Preview mode allows testing quests outside the calendar window
        val previewSettings = afterMixAnd2.copy(previewTetEvent = true)
        assertTrue(PageUnlockManager.isUnlocked(ongDo, previewSettings, offSeason))
    }
}
