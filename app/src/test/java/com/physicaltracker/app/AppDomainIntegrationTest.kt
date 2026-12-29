package com.physicaltracker.app

import com.physicaltracker.app.data.DomainMappers.toDomain
import com.physicaltracker.app.data.DomainMappers.toEntity
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SetRow
import com.physicaltracker.core.gym.StarterCatalogue
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import com.physicaltracker.core.gym.WorkoutStreak
import com.physicaltracker.core.steps.DailyActivityCalculator
import com.physicaltracker.core.steps.DaySeries
import com.physicaltracker.core.steps.DistanceUnit
import com.physicaltracker.core.steps.FakeStepSensor
import com.physicaltracker.core.steps.StepCounterEngine
import com.physicaltracker.core.steps.StepReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AppDomainIntegrationTest {

    @Test
    fun workoutAndExerciseRoundTripThroughRoomMappers() {
        val ex = Exercise(
            id = "custom-1",
            name = "Tempo Squat",
            bodyPart = "Legs",
            equipment = "Barbell",
            primaryMuscle = "Quads",
            secondaryMuscles = listOf("Glutes"),
            mode = SetMode.REPS,
            cues = listOf("3s down"),
            isCustom = true
        )
        assertEquals(ex, ex.toEntity().toDomain())

        val w = Workout(
            id = "w-test",
            date = "2026-12-30",
            name = "Leg Day",
            startMs = 1000L,
            endMs = 2000L,
            entries = listOf(
                WorkoutEntry(
                    exerciseId = ex.id,
                    exerciseName = ex.name,
                    sets = listOf(SetRow(weight = 90.0, reps = 6, done = true, rir = 1.5))
                )
            )
        )
        assertEquals(w, w.toEntity().toDomain())
        assertEquals(540.0, w.completedVolume(), 0.01)
    }

    @Test
    fun fakeSensorReplayIntegratesWithStepEngine() {
        // Synthetic sensor replay ONLY — does not prove physical hardware accuracy.
        val sensor = FakeStepSensor()
        val engine = StepCounterEngine("2026-12-30", initialSteps = 0, zoneId = ZoneOffset.UTC)
        val t0 = ZonedDateTime.parse("2026-12-30T08:00:00Z").toInstant().toEpochMilli()

        sensor.start { raw, ts -> engine.onSensorReading(raw, ts) }
        assertTrue(sensor.isStarted)
        sensor.emit(2000, t0)
        sensor.emit(2450, t0 + 60_000)
        sensor.emit(3000, t0 + 120_000)
        sensor.stop()

        assertEquals(1000, engine.todaySteps)
        assertEquals(1000, engine.snapshotSlots("2026-12-30")[8])
    }

    @Test
    fun freshInstallProducesZeroStreaksAndZeroCountsWhileKeepingCatalogue() {
        val today = LocalDate.parse("2026-12-30")
        val gymStreak = WorkoutStreak.compute(emptyList(), today)
        assertEquals(0, gymStreak.current)
        assertEquals(0, gymStreak.best)

        val stepStreak = StepReports.currentStreak(DaySeries.fromDays(emptyList()), today, goal = 8_000)
        assertEquals(0, stepStreak)

        val summary = DailyActivityCalculator.forDate(
            date = today,
            stepDays = emptyList(),
            workouts = emptyList(),
            stepGoal = 8_000,
            activeMinutesGoal = 60,
            activityCaloriesGoal = 350,
            stepLengthCm = 72.6f,
            weightKg = 72f,
            distanceUnit = DistanceUnit.KM
        )
        assertEquals(0, summary.steps)
        assertEquals(0, summary.loggedWorkoutMinutes)
        assertEquals(0, summary.workoutCount)
        assertTrue(StarterCatalogue.exercises.isNotEmpty())
    }
}
