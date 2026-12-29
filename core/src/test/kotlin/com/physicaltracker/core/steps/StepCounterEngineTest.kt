package com.physicaltracker.core.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class StepCounterEngineTest {

    private fun ms(isoDateTime: String): Long =
        ZonedDateTime.parse(isoDateTime).toInstant().toEpochMilli()

    @Test
    fun firstReadingSetsBaselineWithZeroDelta() {
        val engine = StepCounterEngine(initialDate = "2026-12-30", initialSteps = 100, zoneId = ZoneOffset.UTC)
        val res = engine.onSensorReading(rawCounter = 5000, eventTimestampMs = ms("2026-12-30T10:00:00Z"))
        assertEquals(0, res.delta)
        assertEquals(100, res.todaySteps)
    }

    @Test
    fun subsequentReadingsAccumulatePositiveDeltasAndHourlySlots() {
        val engine = StepCounterEngine(initialDate = "2026-12-30", initialSteps = 0, zoneId = ZoneOffset.UTC)
        engine.onSensorReading(1000, ms("2026-12-30T09:10:00Z"))
        val r2 = engine.onSensorReading(1250, ms("2026-12-30T09:20:00Z"))
        val r3 = engine.onSensorReading(1550, ms("2026-12-30T10:05:00Z"))

        assertEquals(250, r2.delta)
        assertEquals(300, r3.delta)
        assertEquals(550, r3.todaySteps)
        val slots = engine.snapshotSlots("2026-12-30")
        assertEquals(250, slots[9])
        assertEquals(300, slots[10])
    }

    @Test
    fun rebootResetProducesZeroDeltaAndNeverSubtracts() {
        val engine = StepCounterEngine(initialDate = "2026-12-30", initialSteps = 2000, zoneId = ZoneOffset.UTC)
        engine.onSensorReading(10_000, ms("2026-12-30T11:00:00Z"))
        // Device reboots: hardware counter resets to 120
        val afterReboot = engine.onSensorReading(120, ms("2026-12-30T11:05:00Z"))
        assertEquals(0, afterReboot.delta)
        assertEquals(2000, afterReboot.todaySteps)
        // Next sample adds normally from new baseline
        val resumed = engine.onSensorReading(195, ms("2026-12-30T11:10:00Z"))
        assertEquals(75, resumed.delta)
        assertEquals(2075, resumed.todaySteps)
    }

    @Test
    fun pausedEngineIgnoresDeltasButTracksBaseline() {
        val engine = StepCounterEngine(initialDate = "2026-12-30", initialSteps = 500, zoneId = ZoneOffset.UTC)
        engine.onSensorReading(1000, ms("2026-12-30T08:00:00Z"))
        engine.setPaused(true)
        val whilePaused = engine.onSensorReading(1400, ms("2026-12-30T08:30:00Z"))
        assertEquals(0, whilePaused.delta)
        assertEquals(500, whilePaused.todaySteps)
        engine.setPaused(false)
        val afterResume = engine.onSensorReading(1450, ms("2026-12-30T08:35:00Z"))
        assertEquals(50, afterResume.delta)
        assertEquals(550, afterResume.todaySteps)
    }

    @Test
    fun customDayStartHourShiftsLogicalDateWithoutDoubleCounting() {
        // Day starts at 03:00 -> 2026-12-30T02:15Z still belongs to 2026-12-29
        val rule = DayStartRule(hour = 3, prevHour = 3, switchMs = 0L)
        assertEquals("2026-12-29", StepCounterEngine.logicalDateFor(ms("2026-12-30T02:15:00Z"), rule, ZoneOffset.UTC))
        assertEquals("2026-12-30", StepCounterEngine.logicalDateFor(ms("2026-12-30T03:00:00Z"), rule, ZoneOffset.UTC))

        val engine = StepCounterEngine(initialDate = "2026-12-29", initialSteps = 400, zoneId = ZoneOffset.UTC, dayStartRule = rule)
        engine.onSensorReading(500, ms("2026-12-30T02:30:00Z"))
        val rolled = engine.onSensorReading(580, ms("2026-12-30T03:05:00Z"))
        assertTrue(rolled.rolledOverFrom == "2026-12-29")
        assertEquals("2026-12-30", rolled.date)
        assertEquals(80, rolled.todaySteps)
    }
}
