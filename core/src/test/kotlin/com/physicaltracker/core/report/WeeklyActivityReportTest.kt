package com.physicaltracker.core.report

import com.physicaltracker.core.gym.SetRow
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import com.physicaltracker.core.steps.StepDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyActivityReportTest {

    @Test
    fun emptyWeekReportsHonestZeroesMissingDaysAndNoFakeComparison() {
        val today = LocalDate.parse("2026-12-30") // Wednesday
        val report = WeeklyActivityReport.build(
            weekContaining = today,
            today = today,
            stepDays = emptyList(),
            workouts = emptyList(),
            stepGoal = 8_000,
            sensorAvailable = false
        )
        assertEquals(LocalDate.parse("2026-12-28"), report.weekStart)
        assertEquals(LocalDate.parse("2027-01-03"), report.weekEnd)
        assertTrue(report.isPartialWeek)
        assertFalse(report.hasAnyStepData)
        assertEquals(0, report.recordedStepDays)
        assertEquals(0, report.workoutCount)
        assertEquals(0.0, report.totalVolume, 0.01)
        assertTrue(report.personalRecords.isEmpty())
        assertNull(report.stepDeltaPct)
        assertTrue(report.stepBars.all { it.steps == null })
        assertTrue(report.insight.isNotBlank())
    }

    @Test
    fun partialWeekDistinguishesMissingZeroAndRecordedDays() {
        val today = LocalDate.parse("2026-12-30") // Wed
        val steps = listOf(
            StepDay("2026-12-28", 6_000), // Mon recorded
            StepDay("2026-12-29", 0),     // Tue recorded as 0
            // Wed missing (no row)
            // Prev week Mon-Sun recorded so comparison is valid
            StepDay("2026-12-21", 4_000),
            StepDay("2026-12-22", 4_000),
            StepDay("2026-12-23", 4_000),
            StepDay("2026-12-24", 4_000),
            StepDay("2026-12-25", 4_000),
            StepDay("2026-12-26", 4_000),
            StepDay("2026-12-27", 4_000)
        )
        val report = WeeklyActivityReport.build(
            weekContaining = today,
            today = today,
            stepDays = steps,
            workouts = emptyList(),
            stepGoal = 5_000,
            sensorAvailable = true
        )
        assertEquals(6_000, report.stepBars[0].steps)
        assertTrue(report.stepBars[0].goalMet)
        assertEquals(0, report.stepBars[1].steps)
        assertNull(report.stepBars[2].steps) // missing
        assertTrue(report.stepBars[3].isFuture)
        assertEquals(2, report.recordedStepDays)
        assertEquals(3, report.expectedStepDays)
        assertEquals(6_000L, report.totalSteps)
        assertEquals(3_000, report.avgStepsPerRecordedDay)
        assertEquals(LocalDate.parse("2026-12-28"), report.mostActiveStepDay?.first)
        assertEquals(6_000, report.mostActiveStepDay?.second)
        assertTrue(report.insight.contains("Mon") || report.insight.contains("2026-12-28") || report.insight.contains("most active", ignoreCase = true))
    }

    @Test
    fun completedWeekAggregatesWorkoutsVolumeDurationAndPrs() {
        val prevMon = LocalDate.parse("2026-12-21")
        val targetWed = LocalDate.parse("2026-12-30")
        val today = LocalDate.parse("2027-01-05") // past week completed
        val wPrev = Workout(
            id = "w1",
            date = "2026-12-22",
            name = "Push",
            startMs = 1_000L,
            endMs = 1_801_000L, // 30m
            entries = listOf(
                WorkoutEntry("bench", "Bench Press", sets = listOf(SetRow(weight = 60.0, reps = 8, done = true)))
            )
        )
        val wCur1 = Workout(
            id = "w2",
            date = "2026-12-29",
            name = "Push",
            startMs = 1_000L,
            endMs = 2_701_000L, // 45m
            entries = listOf(
                WorkoutEntry("bench", "Bench Press", sets = listOf(SetRow(weight = 65.0, reps = 8, done = true)))
            )
        )
        val wCur2 = Workout(
            id = "w3",
            date = "2026-12-31",
            name = "Quick Core",
            startMs = 0L,
            endMs = 0L, // untimed
            entries = listOf(
                WorkoutEntry("bench", "Bench Press", sets = listOf(SetRow(weight = 60.0, reps = 5, done = true)))
            )
        )
        val steps = (0..6).map { StepDay(prevMon.plusDays(it.toLong()).toString(), 5_000) } +
            (0..6).map { StepDay(LocalDate.parse("2026-12-28").plusDays(it.toLong()).toString(), 7_500) }

        val report = WeeklyActivityReport.build(
            weekContaining = targetWed,
            today = today,
            stepDays = steps,
            workouts = listOf(wPrev, wCur1, wCur2),
            stepGoal = 7_000,
            sensorAvailable = true
        )
        assertFalse(report.isPartialWeek)
        assertEquals(2, report.workoutCount)
        assertEquals(1, report.prevWeekWorkoutCount)
        assertEquals(820.0, report.totalVolume, 0.01) // 65*8 + 60*5 = 520 + 300
        assertEquals(480.0, report.prevWeekVolume, 0.01)
        assertEquals(45, report.loggedWorkoutMinutes)
        assertEquals(1, report.untimedWorkoutCount)
        assertEquals(50, report.stepDeltaPct) // 7500 vs 5000 = +50%
        assertTrue(report.personalRecords.isNotEmpty())
        assertTrue(report.insight.contains("50%"))
    }
}
