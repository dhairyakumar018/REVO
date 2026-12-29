package com.physicaltracker.core.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StepMetricsAndReportsTest {

    @Test
    fun heuristicDistanceAndCaloriesMatchReferenceFormulas() {
        // height 180 -> stepLength = 74.7 cm; 10,000 steps = 7.47 km
        val stepLen = StepMetrics.estimatedStepLengthCm(180)
        assertEquals(74.7f, stepLen, 0.01f)
        assertEquals(7.47f, StepMetrics.distance(10_000, stepLen, DistanceUnit.KM), 0.01f)
        assertEquals(4.64f, StepMetrics.distance(10_000, stepLen, DistanceUnit.MI), 0.02f)
        // calories: (10000 * 70 * 0.0005).toInt() = 350 kcal
        assertEquals(350, StepMetrics.calories(10_000, 70f))
    }

    @Test
    fun weekReportComputesTotalsAverageGoalDaysAndStreak() {
        val start = LocalDate.parse("2026-12-21") // Monday
        val steps = intArrayOf(8000, 10_000, 12_000, 5000, 10_500, 11_000, 9000)
        val series = DaySeries(start, steps)
        val period = ReportPeriod.week(start)
        val report = StepReports.build(series, period, today = LocalDate.parse("2026-12-27"), goal = 10_000, firstDow = DayOfWeek.MONDAY)

        assertEquals(65_500L, report.totalSteps)
        assertEquals(7, report.loggedDays)
        assertEquals(9357, report.avgPerDay)
        assertEquals(4, report.goalDays)
        assertEquals(LocalDate.parse("2026-12-23") to 12_000, report.bestDay)
        assertEquals(2, report.longestGoalRun)
        assertEquals(7, report.bars.size)
    }

    @Test
    fun currentStreakCountsConsecutiveDaysMeetingGoal() {
        val start = LocalDate.parse("2026-12-25")
        val series = DaySeries(start, intArrayOf(6000, 8500, 9000, 10_200))
        assertEquals(3, StepReports.currentStreak(series, today = LocalDate.parse("2026-12-28"), goal = 8000))
        assertEquals(0, StepReports.currentStreak(series, today = LocalDate.parse("2026-12-28"), goal = 0))
    }

    @Test
    fun dayPartsIncludeOnlyDaysWithEightyPercentHourlyCoverage() {
        val period = ReportPeriod.week(LocalDate.parse("2026-12-21"))
        val rows = mapOf(
            LocalDate.parse("2026-12-21") to intArrayOf(1000, 2000, 3000, 2000, 8000), // 80% of 10000 -> included
            LocalDate.parse("2026-12-22") to intArrayOf(500, 500, 0, 0, 1000)         // 10% of 10000 -> excluded
        )
        val stats = StepReports.dayParts(
            period = period,
            today = LocalDate.parse("2026-12-27"),
            rowOf = { rows[it] },
            totalOf = { if (rows.containsKey(it)) 10_000 else -1 }
        )
        assertEquals(1, stats.included)
        assertEquals(2, stats.rowsInRange)
        assertEquals(8000L, stats.total)
        assertEquals(2, stats.leader) // evening
        assertTrue(stats.share(2) > 0.37f)
    }
}
