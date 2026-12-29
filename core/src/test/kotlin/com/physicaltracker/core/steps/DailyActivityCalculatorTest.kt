package com.physicaltracker.core.steps

import com.physicaltracker.core.gym.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DailyActivityCalculatorTest {

    @Test
    fun buildsSummaryWithRealStepsWorkoutDurationAndEstimatedMetrics() {
        val date = LocalDate.parse("2026-12-29")
        val workouts = listOf(
            Workout(
                id = "w1",
                date = "2026-12-29",
                name = "Push Day",
                startMs = 1_000_000L,
                endMs = 1_000_000L + 45 * 60_000L
            ),
            Workout(
                id = "w2",
                date = "2026-12-29",
                name = "Core",
                startMs = 5_000_000L,
                endMs = 5_000_000L + 15 * 60_000L
            ),
            // Different day -> must not count
            Workout(
                id = "w3",
                date = "2026-12-28",
                name = "Legs",
                startMs = 1_000_000L,
                endMs = 1_000_000L + 60 * 60_000L
            )
        )
        val steps = listOf(StepDay("2026-12-29", 6_000), StepDay("2026-12-28", 10_000))

        val summary = DailyActivityCalculator.forDate(
            date = date,
            stepDays = steps,
            workouts = workouts,
            stepGoal = 8_000,
            activeMinutesGoal = 60,
            activityCaloriesGoal = 300,
            stepLengthCm = 75f,
            weightKg = 70f,
            distanceUnit = DistanceUnit.KM
        )

        assertEquals("2026-12-29", summary.dateIso)
        assertEquals(6_000, summary.steps)
        assertEquals(0.75f, summary.stepsProgress, 0.001f)
        assertEquals(60, summary.loggedWorkoutMinutes)
        assertEquals(1.0f, summary.activeTimeProgress, 0.001f)
        assertEquals(2, summary.workoutCount)
        assertTrue(summary.hasTimedWorkoutData)
        // Heuristic: 6000 * 70 * 0.0005 = 210 kcal est.
        assertEquals(210, summary.estimatedActivityCalories)
        assertEquals(0.7f, summary.activityCaloriesProgress, 0.001f)
        // Heuristic: 6000 * 75 / 100000 = 4.5 km est.
        assertEquals(4.5f, summary.estimatedDistance, 0.01f)
        // Total calories intentionally unavailable (no BMR / resting HR tracking)
        assertNull(summary.totalCalories)
    }

    @Test
    fun zeroStepsAndUntimedWorkoutsReportTruthfulUnavailableState() {
        val date = LocalDate.parse("2026-12-30")
        val workouts = listOf(Workout(id = "untimed", date = "2026-12-30", name = "Manual", startMs = 0L, endMs = 0L))
        val summary = DailyActivityCalculator.forDate(
            date = date,
            stepDays = emptyList(),
            workouts = workouts,
            stepGoal = 0,
            activeMinutesGoal = 0,
            activityCaloriesGoal = 0,
            stepLengthCm = 75f,
            weightKg = 70f,
            distanceUnit = DistanceUnit.MI
        )

        assertEquals(0, summary.steps)
        assertEquals(0f, summary.stepsProgress, 0.001f)
        assertEquals(0, summary.loggedWorkoutMinutes)
        assertEquals(1, summary.workoutCount)
        assertFalse(summary.hasTimedWorkoutData)
        assertEquals(0f, summary.activeTimeProgress, 0.001f)
        assertEquals(0f, summary.activityCaloriesProgress, 0.001f)
        assertNull(summary.totalCalories)
    }

    @Test
    fun weekStripBuildsSevenDaysWithIndicators() {
        val anchor = LocalDate.parse("2026-12-30") // Wednesday
        val today = LocalDate.parse("2026-12-30")
        val strip = DailyActivityCalculator.weekDays(
            weekContaining = anchor,
            today = today,
            stepDays = listOf(StepDay("2026-12-28", 9_000), StepDay("2026-12-29", 3_000)),
            workouts = listOf(Workout(id = "w", date = "2026-12-29", name = "Pull")),
            stepGoal = 8_000,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(7, strip.size)
        assertEquals(LocalDate.parse("2026-12-28"), strip.first().date)
        assertTrue(strip[0].goalMet)
        assertTrue(strip[0].hasSteps)
        assertFalse(strip[0].hasWorkout)

        assertFalse(strip[1].goalMet)
        assertTrue(strip[1].hasSteps)
        assertTrue(strip[1].hasWorkout)

        assertTrue(strip[2].isToday)
        assertFalse(strip[2].isFuture)
        assertTrue(strip[3].isFuture)
    }
}
