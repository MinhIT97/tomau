package vn.tomau.kids.data

import java.time.LocalDate
import kotlin.math.abs

/**
 * Pure Kotlin offline Daily Creative Quest engine.
 * Generates 3 calm, kid-friendly tasks per calendar day without timers, ads, or network calls.
 * Completing all 3 awards a Star Key usable to open locked pages or boost Special Puzzles.
 */
object DailyQuestManager {

    private val primaryTasks = listOf(
        DailyTask(
            id = "daily_color_1",
            kind = DailyTaskKind.COLOR_PAGES,
            titleVi = "Tô hoàn thành 1 bức tranh bất kỳ (3★)",
            titleEn = "Finish any 1 coloring page (3★)",
            targetCount = 1
        ),
        DailyTask(
            id = "daily_color_2",
            kind = DailyTaskKind.COLOR_PAGES,
            titleVi = "Tô hoàn thành 2 bức tranh bất kỳ",
            titleEn = "Finish 2 coloring pages today",
            targetCount = 2
        )
    )

    private val interactiveTasks = listOf(
        DailyTask(
            id = "daily_quest_1",
            kind = DailyTaskKind.WIN_QUEST,
            titleVi = "Chơi thắng 1 lượt Tìm & Tô",
            titleEn = "Complete 1 Find & Color quest",
            targetCount = 1
        ),
        DailyTask(
            id = "daily_num_1",
            kind = DailyTaskKind.WIN_NUMBERS,
            titleVi = "Hoàn thành 1 tranh Tô theo số 1·2·3",
            titleEn = "Finish 1 Color-by-Number puzzle",
            targetCount = 1
        )
    )

    private val creativeTasks = listOf(
        DailyTask(
            id = "daily_mix_1",
            kind = DailyTaskKind.MIX_COLORS,
            titleVi = "Tự pha 1 sắc màu mới của riêng bé",
            titleEn = "Mix 1 custom paint shade",
            targetCount = 1
        ),
        DailyTask(
            id = "daily_sticker_3",
            kind = DailyTaskKind.USE_STICKERS,
            titleVi = "Trang trí tranh bằng 3 Sticker vui nhộn",
            titleEn = "Stamp 3 cute stickers on art",
            targetCount = 3
        )
    )

    fun currentDateIso(): String = LocalDate.now().toString()

    fun tasksForDate(dateIso: String): List<DailyTask> {
        val seed = abs(dateIso.hashCode())
        val t1 = primaryTasks[seed % primaryTasks.size]
        val t2 = interactiveTasks[(seed / 3) % interactiveTasks.size]
        val t3 = creativeTasks[(seed / 7) % creativeTasks.size]
        return listOf(t1, t2, t3)
    }

    fun progressForTask(task: DailyTask, settings: AppSettings, todayIso: String): Int {
        if (settings.dailyQuestDate != todayIso) return 0
        val delta = when (task.kind) {
            DailyTaskKind.COLOR_PAGES -> (settings.completedPageIds.size - settings.dailyStartCompletedCount).coerceAtLeast(0)
            DailyTaskKind.WIN_QUEST -> (settings.questWinsCount - settings.dailyStartQuestWins).coerceAtLeast(0)
            DailyTaskKind.WIN_NUMBERS -> (settings.colorByNumberWinsCount - settings.dailyStartNumberWins).coerceAtLeast(0)
            DailyTaskKind.MIX_COLORS -> (settings.mixedColorsCount - settings.dailyStartMixedCount).coerceAtLeast(0)
            DailyTaskKind.USE_STICKERS -> (settings.stickerUsedCount - settings.dailyStartStickerCount).coerceAtLeast(0)
        }
        return delta.coerceAtMost(task.targetCount)
    }

    fun completedTaskCount(settings: AppSettings, todayIso: String): Int =
        tasksForDate(todayIso).count { task ->
            progressForTask(task, settings, todayIso) >= task.targetCount
        }

    fun isRewardReady(settings: AppSettings, todayIso: String): Boolean =
        settings.dailyRewardClaimedDate != todayIso &&
            completedTaskCount(settings, todayIso) >= tasksForDate(todayIso).size

    fun isRewardClaimedToday(settings: AppSettings, todayIso: String): Boolean =
        settings.dailyRewardClaimedDate == todayIso
}
