package com.physicaltracker.core.steps

data class StepBaseline(
    val lastDate: String = "",
    val lastRawCounter: Int = -1,
    val lastBootElapsedMs: Long = -1L
)

data class StepBaselineResult(
    val delta: Int,
    val todaySteps: Int,
    val newBaseline: StepBaseline,
    val baselineChanged: Boolean,
    val rebootDetected: Boolean
)

/**
 * Pure stateless reducer for cumulative hardware TYPE_STEP_COUNTER readings captured
 * opportunistically (on app resume and via periodic WorkManager sync) with no always-on
 * foreground service. Detects reboots via both counter decrease AND elapsedRealtime drop.
 */
object StepBaselineReducer {

    fun apply(
        baseline: StepBaseline,
        newRawCounter: Int,
        newElapsedMs: Long,
        currentDate: String,
        existingTodaySteps: Int
    ): StepBaselineResult {
        val safeCounter = newRawCounter.coerceAtLeast(0)
        val safeExisting = existingTodaySteps.coerceAtLeast(0)

        // First sample after install, manual reset, or BOOT_COMPLETED clearing baseline.
        if (baseline.lastRawCounter < 0) {
            return StepBaselineResult(
                delta = 0,
                todaySteps = safeExisting,
                newBaseline = StepBaseline(currentDate, safeCounter, newElapsedMs),
                baselineChanged = true,
                rebootDetected = false
            )
        }

        // Reboot detection: hardware counter reset OR system uptime elapsedRealtime decreased.
        val uptimeDropped = baseline.lastBootElapsedMs >= 0L && newElapsedMs >= 0L && newElapsedMs < baseline.lastBootElapsedMs
        val counterDropped = safeCounter < baseline.lastRawCounter
        if (uptimeDropped || counterDropped) {
            return StepBaselineResult(
                delta = 0,
                todaySteps = safeExisting,
                newBaseline = StepBaseline(currentDate, safeCounter, newElapsedMs),
                baselineChanged = true,
                rebootDetected = true
            )
        }

        // No new steps since last sync (avoid redundant DB writes unless day changed).
        if (safeCounter == baseline.lastRawCounter) {
            return StepBaselineResult(
                delta = 0,
                todaySteps = safeExisting,
                newBaseline = StepBaseline(currentDate, safeCounter, newElapsedMs),
                baselineChanged = baseline.lastDate != currentDate,
                rebootDetected = false
            )
        }

        val delta = safeCounter - baseline.lastRawCounter
        return StepBaselineResult(
            delta = delta,
            todaySteps = safeExisting + delta,
            newBaseline = StepBaseline(currentDate, safeCounter, newElapsedMs),
            baselineChanged = true,
            rebootDetected = false
        )
    }
}
