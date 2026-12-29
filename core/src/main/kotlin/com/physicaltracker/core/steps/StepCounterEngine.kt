package com.physicaltracker.core.steps

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class StepDeltaResult(
    val date: String,
    val delta: Int,
    val todaySteps: Int,
    val rolledOverFrom: String? = null,
    val rolledOverSteps: Int = 0
)

/**
 * Pure, testable core for cumulative hardware step-counter events (Sensor.TYPE_STEP_COUNTER).
 * Handles baseline init, device reboot counter resets, pause/resume gating, custom day-start
 * hour rollover, and 24-slot hourly breakdown.
 */
class StepCounterEngine(
    initialDate: String,
    initialSteps: Int = 0,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private var dayStartRule: DayStartRule = DayStartRule()
) {
    var currentDate: String = initialDate
        private set

    var todaySteps: Int = initialSteps.coerceAtLeast(0)
        private set

    private var lastRawCounter: Int = -1
    private var paused: Boolean = false
    private val slotsByDate = mutableMapOf<String, IntArray>()

    fun setPaused(paused: Boolean) {
        this.paused = paused
    }

    fun isPaused(): Boolean = paused

    fun updateDayStartRule(rule: DayStartRule) {
        this.dayStartRule = rule
    }

    fun seedSlots(date: String, slots: IntArray) {
        val copy = IntArray(SLOT_COUNT)
        val count = minOf(slots.size, SLOT_COUNT)
        for (i in 0 until count) copy[i] = slots[i].coerceAtLeast(0)
        slotsByDate[date] = copy
    }

    fun snapshotSlots(date: String): IntArray =
        (slotsByDate[date] ?: IntArray(SLOT_COUNT)).copyOf()

    fun applyManualSteps(newSteps: Int, eventTimestampMs: Long): Int {
        val clamped = newSteps.coerceAtLeast(0)
        val diff = clamped - todaySteps
        todaySteps = clamped
        lastRawCounter = -1
        return diff
    }

    fun onSensorReading(rawCounter: Int, eventTimestampMs: Long): StepDeltaResult {
        val eventDate = logicalDateFor(eventTimestampMs, dayStartRule, zoneId)
        var rolledFrom: String? = null
        var rolledSteps = 0

        if (eventDate != currentDate) {
            rolledFrom = currentDate
            rolledSteps = todaySteps
            currentDate = eventDate
            todaySteps = 0
            // Keep lastRawCounter across logical day rollover so steps walked across the
            // boundary are credited to the new day; reboot resets are handled below.
        }

        if (paused) {
            lastRawCounter = rawCounter
            return StepDeltaResult(currentDate, 0, todaySteps, rolledFrom, rolledSteps)
        }

        val delta = if (lastRawCounter == -1 || rawCounter < lastRawCounter) {
            // First event after start or counter reset after device reboot.
            lastRawCounter = rawCounter
            0
        } else {
            val d = rawCounter - lastRawCounter
            lastRawCounter = rawCounter
            d
        }

        if (delta > 0) {
            todaySteps += delta
            val hourSlot = LocalDateTime.ofInstant(Instant.ofEpochMilli(eventTimestampMs), zoneId)
                .hour.coerceIn(0, SLOT_COUNT - 1)
            val slots = slotsByDate.getOrPut(currentDate) { IntArray(SLOT_COUNT) }
            slots[hourSlot] += delta
        }

        return StepDeltaResult(currentDate, delta, todaySteps, rolledFrom, rolledSteps)
    }

    companion object {
        const val SLOT_MINUTES = 60
        const val SLOT_COUNT = 24

        private fun shiftOf(hour: Int): Int = if (hour >= 12) hour - 24 else hour

        fun labelWith(hour: Int, epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
            val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId)
                .minusHours(shiftOf(hour).toLong())
            return "%04d-%02d-%02d".format(dt.year, dt.monthValue, dt.dayOfMonth)
        }

        fun logicalDateFor(
            epochMs: Long,
            rule: DayStartRule = DayStartRule(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String {
            val effectiveHour = if (epochMs >= rule.switchMs) rule.hour else rule.prevHour
            return labelWith(effectiveHour, epochMs, zoneId)
        }
    }
}
