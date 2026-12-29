package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionEngineTest {

    private fun workoutOn(day: String, exId: String, sets: List<SetRow>, assisted: Boolean = false): Workout =
        Workout(
            id = "w-$day",
            date = day,
            name = "Test",
            entries = listOf(WorkoutEntry(exerciseId = exId, assisted = assisted, sets = sets))
        )

    @Test
    fun linearAddsIncrementWhenAllSetsHitTarget() {
        val slot = RoutineSlot(exerciseId = "bench", sets = 3, reps = 8, weight = 80.0, increment = 2.5, policy = ProgPolicy.LINEAR)
        val history = listOf(
            workoutOn("2026-12-01", "bench", List(3) { SetRow(weight = 80.0, reps = 8, done = true) })
        )
        val p = ProgressionEngine.nextPrescription(slot, history, WeightUnit.KG)
        assertEquals(82.5, p.weight, 0.01)
        assertEquals(8, p.reps)
        assertTrue(p.reason.contains("82.5"))
    }

    @Test
    fun linearHoldsOnMissedRep() {
        val slot = RoutineSlot(exerciseId = "bench", sets = 3, reps = 8, weight = 80.0, increment = 2.5, policy = ProgPolicy.LINEAR)
        val history = listOf(
            workoutOn(
                "2026-12-01", "bench", listOf(
                    SetRow(weight = 80.0, reps = 8, done = true),
                    SetRow(weight = 80.0, reps = 7, done = true),
                    SetRow(weight = 80.0, reps = 6, done = true)
                )
            )
        )
        val p = ProgressionEngine.nextPrescription(slot, history, WeightUnit.KG)
        assertEquals(80.0, p.weight, 0.01)
        assertEquals(8, p.reps)
    }

    @Test
    fun linearDeloadsAfterThreeConsecutiveMisses() {
        val slot = RoutineSlot(exerciseId = "squat", sets = 3, reps = 5, weight = 100.0, increment = 2.5, policy = ProgPolicy.LINEAR)
        val history = listOf("2026-12-01", "2026-12-04", "2026-12-07").map { d ->
            workoutOn(d, "squat", listOf(SetRow(100.0, 4, done = true), SetRow(100.0, 4, done = true), SetRow(100.0, 3, done = true)))
        }
        val p = ProgressionEngine.nextPrescription(slot, history, WeightUnit.KG)
        assertTrue("Expected deload below 100.0, got ${p.weight}", p.weight < 100.0)
        assertEquals(90.0, p.weight, 2.5)
        assertTrue(p.isDeload)
    }

    @Test
    fun doubleProgressionClimbsRepsThenAddsLoad() {
        val slot = RoutineSlot(
            exerciseId = "curl", sets = 3, repsMin = 8, reps = 12,
            weight = 15.0, increment = 2.5, policy = ProgPolicy.DOUBLE
        )
        val h1 = listOf(workoutOn("2026-12-01", "curl", List(3) { SetRow(15.0, 10, done = true) }))
        val p1 = ProgressionEngine.nextPrescription(slot, h1, WeightUnit.KG)
        assertEquals(15.0, p1.weight, 0.01)
        assertEquals(11, p1.reps)

        val h2 = h1 + workoutOn("2026-12-04", "curl", List(3) { SetRow(15.0, 12, done = true) })
        val p2 = ProgressionEngine.nextPrescription(slot, h2, WeightUnit.KG)
        assertEquals(17.5, p2.weight, 0.01)
        assertEquals(8, p2.reps)
    }

    @Test
    fun greyskullResetsTenPercentOnSingleFailure() {
        val slot = RoutineSlot(exerciseId = "ohp", sets = 3, reps = 5, weight = 60.0, increment = 2.5, policy = ProgPolicy.GREYSKULL)
        val history = listOf(
            workoutOn("2026-12-01", "ohp", listOf(SetRow(60.0, 5, done = true), SetRow(60.0, 5, done = true), SetRow(60.0, 3, done = true)))
        )
        val p = ProgressionEngine.nextPrescription(slot, history, WeightUnit.KG)
        assertEquals(55.0, p.weight, 2.5)
        assertTrue(p.isDeload)
    }

    @Test
    fun assistedAndOffPolicyNeverAddLoad() {
        val offSlot = RoutineSlot(exerciseId = "bench", sets = 3, reps = 8, weight = 80.0, increment = 2.5, policy = ProgPolicy.OFF)
        val h = listOf(workoutOn("2026-12-01", "bench", List(3) { SetRow(80.0, 10, done = true) }))
        assertEquals(80.0, ProgressionEngine.nextPrescription(offSlot, h, WeightUnit.KG).weight, 0.01)

        val assistedSlot = RoutineSlot(exerciseId = "assisted-dip", sets = 3, reps = 8, weight = 20.0, increment = 2.5, policy = ProgPolicy.LINEAR, assisted = true)
        val hAssisted = listOf(workoutOn("2026-12-01", "assisted-dip", List(3) { SetRow(20.0, 8, done = true) }, assisted = true))
        val pAssisted = ProgressionEngine.nextPrescription(assistedSlot, hAssisted, WeightUnit.KG)
        assertTrue("Assisted lift must not increase assistance weight (got ${pAssisted.weight})", pAssisted.weight <= 20.0)
    }
}
