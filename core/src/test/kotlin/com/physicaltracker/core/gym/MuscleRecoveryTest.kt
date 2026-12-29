package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleRecoveryTest {

    private val exBench = Exercise("bench", "Bench Press", "Chest", "Barbell", "Chest", listOf("Triceps", "Shoulders"))
    private val exSquat = Exercise("squat", "Squat", "Legs", "Barbell", "Quads", listOf("Glutes"))
    private val exPlank = Exercise("plank", "Plank", "Core", "Bodyweight", "Core", mode = SetMode.TIME)
    private val catalogue = mapOf("bench" to exBench, "squat" to exSquat, "plank" to exPlank)

    @Test
    fun emptyHistoryProducesEmptyRecoveryList() {
        val out = MuscleRecovery.compute(emptyList(), catalogue, nowMs = 1_000_000_000L)
        assertTrue(out.isEmpty())
    }

    @Test
    fun freshHardSetsMarkPrimaryFatiguedAndSecondaryHalfCredit() {
        val now = 10_000_000_000L
        val w = Workout(
            id = "w1",
            date = "2026-12-30",
            name = "Push",
            startMs = now - 3_600_000L,
            endMs = now - 60_000L,
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = List(6) { SetRow(weight = 60.0, reps = 8, done = true, phase = SetPhase.WORK) } +
                        List(3) { SetRow(weight = 40.0, reps = 10, done = true, phase = SetPhase.WARMUP) }
                )
            )
        )
        val states = MuscleRecovery.compute(listOf(w), catalogue, nowMs = now).associateBy { it.muscle }
        assertEquals(RecoveryStatus.FATIGUED, states.getValue("Chest").status) // 6/8 = 0.75 > 0.5
        assertEquals(RecoveryStatus.RECOVERING, states.getValue("Triceps").status) // 3/8 = 0.375
    }

    @Test
    fun decayBringsMusclesBackToReadyUsingHalfLifeAndIgnoresUnknownTimestamp() {
        val hour = 3_600_000L
        val now = 200 * hour
        val wLower = Workout(
            id = "w1",
            date = "2026-12-28",
            name = "Legs",
            startMs = now - 50 * hour,
            endMs = now - 48 * hour, // 48h ago = 1 lower half-life -> 0.5x
            entries = listOf(
                WorkoutEntry("squat", "Squat", sets = List(8) { SetRow(weight = 100.0, reps = 5, done = true) })
            )
        )
        val wOld = Workout(
            id = "w2",
            date = "2026-12-20",
            name = "Old Core",
            startMs = now - 122 * hour,
            endMs = now - 120 * hour, // 5 days ago -> ready
            entries = listOf(
                WorkoutEntry("plank", "Plank", mode = SetMode.TIME, sets = List(4) { SetRow(seconds = 60, done = true) })
            )
        )
        val states = MuscleRecovery.compute(listOf(wLower, wOld), catalogue, nowMs = now).associateBy { it.muscle }
        assertTrue(states.getValue("Quads").fatigue in 0.45..0.55)
        assertEquals(RecoveryStatus.READY, states.getValue("Core").status)
    }
}
