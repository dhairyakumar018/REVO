package com.physicaltracker.core.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepBaselineReducerTest {

    @Test
    fun firstEverReadingEstablishesBaselineWithZeroDelta() {
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline(lastDate = "", lastRawCounter = -1, lastBootElapsedMs = -1L),
            newRawCounter = 4_200,
            newElapsedMs = 3_600_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 0
        )
        assertEquals(0, res.delta)
        assertEquals(0, res.todaySteps)
        assertEquals(4_200, res.newBaseline.lastRawCounter)
        assertEquals(3_600_000L, res.newBaseline.lastBootElapsedMs)
        assertTrue(res.baselineChanged)
        assertFalse(res.rebootDetected)
    }

    @Test
    fun backgroundDeltaAccumulatesCorrectlyOnSameDay() {
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline("2026-12-30", lastRawCounter = 4_200, lastBootElapsedMs = 3_600_000L),
            newRawCounter = 4_850,
            newElapsedMs = 4_500_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 1_200
        )
        assertEquals(650, res.delta)
        assertEquals(1_850, res.todaySteps)
        assertEquals(4_850, res.newBaseline.lastRawCounter)
        assertFalse(res.rebootDetected)
    }

    @Test
    fun detectsRebootWhenElapsedRealtimeDropsEvenIfCounterIsHigher() {
        // Before reboot: counter 500, uptime 10h. After reboot: user walked 800, uptime 1h.
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline("2026-12-30", lastRawCounter = 500, lastBootElapsedMs = 36_000_000L),
            newRawCounter = 800,
            newElapsedMs = 3_600_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 500
        )
        assertTrue(res.rebootDetected)
        assertEquals(0, res.delta)
        assertEquals(500, res.todaySteps)
        assertEquals(800, res.newBaseline.lastRawCounter)
        assertEquals(3_600_000L, res.newBaseline.lastBootElapsedMs)
    }

    @Test
    fun detectsRebootWhenRawCounterDecreases() {
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline("2026-12-30", lastRawCounter = 9_000, lastBootElapsedMs = 10_000L),
            newRawCounter = 150,
            newElapsedMs = 20_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 3_000
        )
        assertTrue(res.rebootDetected)
        assertEquals(0, res.delta)
        assertEquals(3_000, res.todaySteps)
        assertEquals(150, res.newBaseline.lastRawCounter)
    }

    @Test
    fun dayRolloverDoesNotCreditUnobservedPriorSteps() {
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline("2026-12-29", lastRawCounter = 5_000, lastBootElapsedMs = 100_000L),
            newRawCounter = 5_320,
            newElapsedMs = 200_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 0
        )
        assertEquals(0, res.delta)
        assertEquals(0, res.todaySteps)
        val next = StepBaselineReducer.apply(res.newBaseline, 5350, 240000, "2026-12-30", 0)
        assertEquals(30, next.todaySteps)
        assertEquals("2026-12-30", res.newBaseline.lastDate)
        assertFalse(res.rebootDetected)
    }

    @Test
    fun identicalReadingSignalsNoOp() {
        val res = StepBaselineReducer.apply(
            baseline = StepBaseline("2026-12-30", lastRawCounter = 5_000, lastBootElapsedMs = 100_000L),
            newRawCounter = 5_000,
            newElapsedMs = 150_000L,
            currentDate = "2026-12-30",
            existingTodaySteps = 2_000
        )
        assertEquals(0, res.delta)
        assertEquals(2_000, res.todaySteps)
        assertFalse(res.baselineChanged)
    }
}
