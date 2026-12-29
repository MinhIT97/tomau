package vn.tomau.kids.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

enum class TetQuestAction {
    COLOR_PAGE,
    MIX_COLOR,
    PLAY_STUDIO_QUEST,
    PLAY_COLOR_BY_NUMBER,
    USE_STICKERS,
    OPEN_DAILY_QUEST
}

data class TetQuestRequirement(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val currentCount: Int,
    val targetCount: Int,
    val action: TetQuestAction
) {
    val isDone: Boolean get() = currentCount >= targetCount
}

data class TetEventWindow(
    val lunarYear: Int,
    val tetDate: LocalDate,
    val openStartDate: LocalDate,
    val openEndInclusive: LocalDate,
    val closeDate: LocalDate,
    val isCalendarOpen: Boolean,
    val isOpen: Boolean,
    val isPreviewMode: Boolean,
    val dayIndex: Int,
    val daysRemainingOpen: Int,
    val daysUntilOpen: Long,
    val justClosedDaysAgo: Long?
)

/**
 * Pure Kotlin offline Vietnamese Lunar New Year (Tết Nguyên Đán, UTC+7) event & quest engine.
 *
 * Rule:
 * - Event opens 10 days before Mùng 1 Tết Âm lịch (`tetDate.minusDays(10)`).
 * - Stays open for exactly 20 days (`openStartDate .. openStartDate.plusDays(19)`), then closes.
 * - Inside the 20-day window, each Tết & Đông Hồ page still requires completing its creative quest.
 */
object TetEventManager {

    const val DAYS_BEFORE_TET = 10L
    const val OPEN_DURATION_DAYS = 20L

    val tetPageIds: Set<String> = setOf(
        "tet_mam_ngu_qua",
        "tet_ong_do",
        "tet_cho_hoa_xuan",
        "dongho_lon_am_duong",
        "dongho_ga_dai_cat",
        "dongho_dam_cuoi_chuot"
    )

    fun isTetEventPage(pageId: String): Boolean = pageId in tetPageIds

    fun eventWindow(
        today: LocalDate = LocalDate.now(),
        previewOverride: Boolean = false
    ): TetEventWindow {
        val candidateYears = listOf(today.year - 1, today.year, today.year + 1, today.year + 2)
        val windows = candidateYears.map { yr ->
            val tet = tetDateForLunarYear(yr)
            val start = tet.minusDays(DAYS_BEFORE_TET)
            val close = start.plusDays(OPEN_DURATION_DAYS)
            val endInc = close.minusDays(1)
            WindowBounds(yr, tet, start, endInc, close)
        }

        // 1. Check if today falls inside any 20-day Tet event window
        val active = windows.firstOrNull { !today.isBefore(it.start) && today.isBefore(it.close) }
        if (active != null) {
            val dayIdx = ChronoUnit.DAYS.between(active.start, today).toInt() + 1
            val remaining = (OPEN_DURATION_DAYS.toInt() - dayIdx + 1).coerceAtLeast(1)
            return TetEventWindow(
                lunarYear = active.year,
                tetDate = active.tet,
                openStartDate = active.start,
                openEndInclusive = active.endInc,
                closeDate = active.close,
                isCalendarOpen = true,
                isOpen = true,
                isPreviewMode = false,
                dayIndex = dayIdx,
                daysRemainingOpen = remaining,
                daysUntilOpen = 0L,
                justClosedDaysAgo = null
            )
        }

        // 2. Outside the 20-day window: pick upcoming Tet (or recently closed if within 14 days)
        val upcoming = windows.first { today.isBefore(it.start) }
        val recentlyClosed = windows.lastOrNull { !today.isBefore(it.close) }
        val daysSinceClosed = recentlyClosed?.let { ChronoUnit.DAYS.between(it.close, today) + 1 }
        val justClosed = if (daysSinceClosed != null && daysSinceClosed in 1L..14L) daysSinceClosed else null
        val daysUntil = ChronoUnit.DAYS.between(today, upcoming.start).coerceAtLeast(1L)

        // When parent preview toggle is active outside the window, preview the upcoming Tet cycle
        val previewTarget = upcoming
        return TetEventWindow(
            lunarYear = previewTarget.year,
            tetDate = previewTarget.tet,
            openStartDate = previewTarget.start,
            openEndInclusive = previewTarget.endInc,
            closeDate = previewTarget.close,
            isCalendarOpen = false,
            isOpen = previewOverride,
            isPreviewMode = previewOverride,
            dayIndex = if (previewOverride) 1 else 0,
            daysRemainingOpen = if (previewOverride) OPEN_DURATION_DAYS.toInt() else 0,
            daysUntilOpen = daysUntil,
            justClosedDaysAgo = justClosed
        )
    }

    fun completedVietnamOrTetCount(settings: AppSettings): Int =
        ColoringPagesRepository.pages.count {
            (it.category == PageCategory.VIETNAM || it.category == PageCategory.TET_DONG_HO) &&
                settings.completedPageIds.contains(it.id)
        }

    fun completedTetPagesCount(settings: AppSettings): Int =
        settings.completedPageIds.count { it in tetPageIds }

    fun requirementsFor(pageId: String, settings: AppSettings): List<TetQuestRequirement> {
        val totalCompleted = settings.completedPageIds.size
        val vietOrTet = completedVietnamOrTetCount(settings)
        val tetDone = completedTetPagesCount(settings)
        val hasDailyQuestDone = if (
            settings.dailyRewardClaimedDate.isNotBlank() || settings.starKeys > 0
        ) 1 else 0

        return when (pageId) {
            "tet_mam_ngu_qua" -> listOf(
                TetQuestRequirement(
                    id = "req_1_page",
                    titleVi = "Hoàn thành 1 bức tranh bất kỳ (3★ / 85%)",
                    titleEn = "Finish any 1 coloring page (3★)",
                    currentCount = totalCompleted.coerceAtMost(1),
                    targetCount = 1,
                    action = TetQuestAction.COLOR_PAGE
                )
            )

            "tet_ong_do" -> listOf(
                TetQuestRequirement(
                    id = "req_mix_1",
                    titleVi = "Pha 1 màu sắc mới trong Phòng Pha Màu",
                    titleEn = "Mix 1 custom color in Color Lab",
                    currentCount = settings.mixedColorsCount.coerceAtMost(1),
                    targetCount = 1,
                    action = TetQuestAction.MIX_COLOR
                ),
                TetQuestRequirement(
                    id = "req_2_pages",
                    titleVi = "Hoàn thành 2 bức tranh bất kỳ",
                    titleEn = "Finish 2 coloring pages",
                    currentCount = totalCompleted.coerceAtMost(2),
                    targetCount = 2,
                    action = TetQuestAction.COLOR_PAGE
                )
            )

            "tet_cho_hoa_xuan" -> listOf(
                TetQuestRequirement(
                    id = "req_studio_win",
                    titleVi = "Thắng 1 lượt Tìm & Tô hoặc Tô theo số",
                    titleEn = "Win 1 Find & Color or By-Number round",
                    currentCount = (settings.questWinsCount + settings.colorByNumberWinsCount).coerceAtMost(1),
                    targetCount = 1,
                    action = TetQuestAction.PLAY_STUDIO_QUEST
                ),
                TetQuestRequirement(
                    id = "req_vn_tet_1",
                    titleVi = "Hoàn thành 1 tranh Tết hoặc Việt Nam",
                    titleEn = "Finish 1 Tet or Vietnam page",
                    currentCount = vietOrTet.coerceAtMost(1),
                    targetCount = 1,
                    action = TetQuestAction.COLOR_PAGE
                )
            )

            "dongho_lon_am_duong" -> listOf(
                TetQuestRequirement(
                    id = "req_sticker_3",
                    titleVi = "Trang trí tranh bằng Sticker 3 lần",
                    titleEn = "Stamp 3 cute stickers on art",
                    currentCount = settings.stickerUsedCount.coerceAtMost(3),
                    targetCount = 3,
                    action = TetQuestAction.USE_STICKERS
                ),
                TetQuestRequirement(
                    id = "req_2_pages_dh",
                    titleVi = "Hoàn thành 2 bức tranh bất kỳ",
                    titleEn = "Finish 2 coloring pages",
                    currentCount = totalCompleted.coerceAtMost(2),
                    targetCount = 2,
                    action = TetQuestAction.COLOR_PAGE
                )
            )

            "dongho_ga_dai_cat" -> listOf(
                TetQuestRequirement(
                    id = "req_num_1",
                    titleVi = "Hoàn thành 1 lượt Tô theo số 1·2·3",
                    titleEn = "Complete 1 Color-by-Number puzzle",
                    currentCount = settings.colorByNumberWinsCount.coerceAtMost(1),
                    targetCount = 1,
                    action = TetQuestAction.PLAY_COLOR_BY_NUMBER
                ),
                TetQuestRequirement(
                    id = "req_vn_tet_2",
                    titleVi = "Hoàn thành 2 tranh Tết hoặc Việt Nam",
                    titleEn = "Finish 2 Tet or Vietnam pages",
                    currentCount = vietOrTet.coerceAtMost(2),
                    targetCount = 2,
                    action = TetQuestAction.COLOR_PAGE
                )
            )

            "dongho_dam_cuoi_chuot" -> listOf(
                TetQuestRequirement(
                    id = "req_tet_3",
                    titleVi = "Hoàn thành 3 bức chủ đề Tết & Đông Hồ",
                    titleEn = "Finish 3 Tet & Dong Ho pages",
                    currentCount = tetDone.coerceAtMost(3),
                    targetCount = 3,
                    action = TetQuestAction.COLOR_PAGE
                ),
                TetQuestRequirement(
                    id = "req_daily_1",
                    titleVi = "Hoàn thành & nhận thưởng 1 bộ Thử Thách Hôm Nay",
                    titleEn = "Claim 1 Daily Quest Star Key",
                    currentCount = hasDailyQuestDone,
                    targetCount = 1,
                    action = TetQuestAction.OPEN_DAILY_QUEST
                )
            )

            else -> emptyList()
        }
    }

    fun areQuestsCompleted(pageId: String, settings: AppSettings): Boolean =
        requirementsFor(pageId, settings).all { it.isDone }

    // ---- Vietnamese Lunar New Year (Ho Ngoc Duc astronomical algorithm, UTC+7) ----

    private data class WindowBounds(
        val year: Int,
        val tet: LocalDate,
        val start: LocalDate,
        val endInc: LocalDate,
        val close: LocalDate
    )

    fun tetDateForLunarYear(year: Int): LocalDate {
        val a11 = getLunarMonth11(year - 1)
        val b11 = getLunarMonth11(year)
        val k = floor(0.5 + (a11 - 2415021.076998695) / 29.530588853).toInt()
        var off = 2
        if (b11 - a11 > 365) {
            val leapOff = getLeapMonthOffset(a11)
            if (leapOff <= 2) {
                off = 3
            }
        }
        return jdToLocalDate(newMoon(k + off))
    }

    private fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        return dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    private fun jdToLocalDate(jd: Int): LocalDate {
        val a = jd + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (b * 146097) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + (m / 10)
        return LocalDate.of(year, month, day)
    }

    private fun newMoon(k: Int): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * m * dr)
        c1 -= 0.4068 * sin(mpr * dr) + 0.0161 * sin(2 * mpr * dr)
        c1 -= 0.0004 * sin(3 * mpr * dr)
        c1 += 0.0104 * sin(2 * f * dr) - 0.0051 * sin((m + mpr) * dr)
        c1 -= 0.0074 * sin((m - mpr) * dr) + 0.0004 * sin((2 * f + m) * dr)
        c1 -= 0.0004 * sin((2 * f - m) * dr) - 0.0006 * sin((2 * f + mpr) * dr)
        c1 += 0.0010 * sin((2 * f - mpr) * dr) + 0.0005 * sin((2 * mpr + m) * dr)
        val deltaT = if (t < -11.0) -0.000278 else 0.000325 * t * t
        val jdNew = jd1 + c1 - deltaT
        return floor(jdNew + 0.5 + 7.0 / 24.0).toInt()
    }

    private fun sunLongitude(jdn: Int): Int {
        val t = (jdn - 2451545.5 - 7.0 / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= 2 * PI * floor(l / (2 * PI))
        return floor(l / PI * 6.0).toInt()
    }

    private fun getLunarMonth11(yy: Int): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = newMoon(k)
        if (sunLongitude(nm) >= 9) {
            nm = newMoon(k - 1)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last = 0
        var i = 1
        var arc = sunLongitude(newMoon(k + i))
        do {
            last = arc
            i++
            arc = sunLongitude(newMoon(k + i))
        } while (arc != last && i < 14)
        return i - 1
    }
}
