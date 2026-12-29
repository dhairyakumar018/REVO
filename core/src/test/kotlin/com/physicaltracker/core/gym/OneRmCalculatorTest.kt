package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRmCalculatorTest {

    @Test
    fun singleRepToFailureReturnsWeightUnchanged() {
        assertEquals(140.0, OneRmCalculator.estimate1RM(140.0, 1.0, OneRmFormula.EPLEY, 0.0)!!, 0.01)
        assertEquals(140.0, OneRmCalculator.estimate1RM(140.0, 1.0, OneRmFormula.BRZYCKI)!!, 0.01)
    }

    @Test
    fun epleyAndBrzyckiMatchKnownFormulas() {
        // Epley: 100 * (1 + 5/30) = 116.7
        assertEquals(116.7, OneRmCalculator.estimate1RM(100.0, 5.0, OneRmFormula.EPLEY)!!, 0.1)
        // Brzycki: 100 * 36 / (37 - 5) = 112.5
        assertEquals(112.5, OneRmCalculator.estimate1RM(100.0, 5.0, OneRmFormula.BRZYCKI)!!, 0.1)
    }

    @Test
    fun repCapRejectsHighRepSets() {
        assertNull(OneRmCalculator.estimate1RM(100.0, 13.0, OneRmFormula.EPLEY))
        assertNotNull(OneRmCalculator.estimate1RM(100.0, 12.0, OneRmFormula.EPLEY))
        // Weighted ensemble cap is 15 effective reps (reps + rir)
        assertNotNull(OneRmCalculator.estimate1RM(100.0, 13.0, OneRmFormula.WEIGHTED, rir = 2.0))
        assertNull(OneRmCalculator.estimate1RM(100.0, 14.0, OneRmFormula.WEIGHTED, rir = 2.0))
    }

    @Test
    fun invalidInputsReturnNull() {
        assertNull(OneRmCalculator.estimate1RM(0.0, 5.0))
        assertNull(OneRmCalculator.estimate1RM(-50.0, 5.0))
        assertNull(OneRmCalculator.estimate1RM(100.0, 0.0))
        assertNull(OneRmCalculator.estimate1RM(Double.NaN, 5.0))
        assertNull(OneRmCalculator.estimate1RM(100.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun weightedEnsembleWithRirIncreasesEstimate() {
        val toFailure = OneRmCalculator.estimate1RM(100.0, 5.0, OneRmFormula.WEIGHTED, rir = 0.0)!!
        val withReserve = OneRmCalculator.estimate1RM(100.0, 5.0, OneRmFormula.WEIGHTED, rir = 2.0)!!
        assertTrue("Expected RIR 2 estimate ($withReserve) > RIR 0 ($toFailure)", withReserve > toFailure)
    }

    @Test
    fun assistedExercisesAreExcludedFromBestSet() {
        val assistedEntry = WorkoutEntry(
            exerciseId = "assisted-pullup",
            assisted = true,
            sets = listOf(SetRow(weight = 30.0, reps = 8, done = true))
        )
        assertNull(OneRmCalculator.bestSetOf(assistedEntry))
    }

    @Test
    fun warmupsAndIncompleteSetsAreIgnored() {
        val entry = WorkoutEntry(
            exerciseId = "bench",
            sets = listOf(
                SetRow(weight = 140.0, reps = 5, done = true, phase = SetPhase.WARMUP),
                SetRow(weight = 120.0, reps = 5, done = false, phase = SetPhase.WORK),
                SetRow(weight = 80.0, reps = 10, done = true, phase = SetPhase.WORK)
            )
        )
        val best = OneRmCalculator.bestSetOf(entry, OneRmFormula.EPLEY)!!
        assertEquals(80.0, best.weight, 0.01)
        assertEquals(10, best.reps)
        assertEquals(106.7, best.estimated1Rm, 0.1)
    }
}
