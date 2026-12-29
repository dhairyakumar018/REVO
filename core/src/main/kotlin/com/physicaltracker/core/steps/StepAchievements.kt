package com.physicaltracker.core.steps

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class StepSpanRecord(
    val startDate: String,
    val endDate: String,
    val steps: Long
)

data class StepMonthRecord(
    val yearMonth: YearMonth,
    val steps: Long
)

data class StepStreakRecord(
    val startDate: String,
    val endDate: String,
    val days: Int
)

data class StepAchievementsSummary(
    val totalSteps: Long,
    val recordedDays: Int,
    val goalDays: Int,
    val goalPercent: Int,
    val bestWeek: StepSpanRecord?,
    val mostActiveMonth: StepMonthRecord?,
    val longestGoalStreak: StepStreakRecord?,
    val unlockedMilestones: List<Long>,
    val totalMilestones: Int,
    val nextMilestone: Long?,
    val prevMilestone: Long,
    val stepsToNext: Long,
    val nextProgress: Float
)

object StepAchievements {

    fun formatCompact(value: Long): String = when {
        value >= 1_000_000L -> {
            val m = value / 1_000_000.0
            if (m % 1.0 == 0.0) "${m.toInt()}M" else String.format("%.1fM", m)
        }
        value >= 1_000L -> "${value / 1_000L}k"
        else -> value.toString()
    }

    fun compute(
        stepDays: List<StepDay>,
        goal: Int,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
    ): StepAchievementsSummary {
        val parsed = stepDays.mapNotNull { day ->
            val d = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
            d to day.steps.coerceAtLeast(0).toLong()
        }.sortedBy { it.first }

        val total = parsed.sumOf { it.second }
        val recordedDays = parsed.size
        val goalDays = if (goal > 0) parsed.count { it.second >= goal } else 0
        val goalPct = if (recordedDays > 0 && goal > 0) ((goalDays.toDouble() / recordedDays) * 100.0).roundToInt() else 0

        val bestWeek = parsed
            .groupBy { it.first.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
            .map { (start, entries) ->
                StepSpanRecord(
                    startDate = start.toString(),
                    endDate = start.plusDays(6).toString(),
                    steps = entries.sumOf { it.second }
                )
            }
            .filter { it.steps > 0L }
            .maxByOrNull { it.steps }

        val mostActiveMonth = parsed
            .groupBy { YearMonth.from(it.first) }
            .map { (ym, entries) -> StepMonthRecord(ym, entries.sumOf { it.second }) }
            .filter { it.steps > 0L }
            .maxByOrNull { it.steps }

        var longestStreak: StepStreakRecord? = null
        if (goal > 0) {
            var runStart: LocalDate? = null
            var prevDate: LocalDate? = null
            var runLen = 0
            for ((date, steps) in parsed) {
                if (steps >= goal) {
                    if (prevDate != null && date == prevDate.plusDays(1)) {
                        runLen++
                    } else {
                        runStart = date
                        runLen = 1
                    }
                    prevDate = date
                    if (longestStreak == null || runLen > longestStreak.days) {
                        longestStreak = StepStreakRecord(runStart.toString(), date.toString(), runLen)
                    }
                } else {
                    runStart = null
                    prevDate = null
                    runLen = 0
                }
            }
        }

        val unlocked = StepMetrics.MILESTONES.filter { total >= it }
        val next = StepMetrics.MILESTONES.firstOrNull { total < it }
        val prev = unlocked.lastOrNull() ?: 0L
        val toNext = if (next != null) (next - total).coerceAtLeast(0L) else 0L
        val progress = if (next != null && next > prev) {
            ((total - prev).toFloat() / (next - prev).toFloat()).coerceIn(0f, 1f)
        } else 1f

        return StepAchievementsSummary(
            totalSteps = total,
            recordedDays = recordedDays,
            goalDays = goalDays,
            goalPercent = goalPct,
            bestWeek = bestWeek,
            mostActiveMonth = mostActiveMonth,
            longestGoalStreak = longestStreak,
            unlockedMilestones = unlocked,
            totalMilestones = StepMetrics.MILESTONES.size,
            nextMilestone = next,
            prevMilestone = prev,
            stepsToNext = toNext,
            nextProgress = progress
        )
    }
}
