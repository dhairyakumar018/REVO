package com.physicaltracker.core.health

import com.physicaltracker.core.steps.StepDay
import kotlin.math.max

/**
 * Centralized hybrid step reconciliation engine combining REVO's local hardware step counter
 * with Health Connect step records WITHOUT double-counting overlapping activity.
 *
 * Rules (documented & deterministic):
 * 1. If timestamped intervals exist for BOTH local and external sources on a given day:
 *    - Health Connect intervals are treated as the authoritative source for overlapping time
 *      windows (leveraging HC's cross-app deduplication across watches, phones, Samsung Health, etc.).
 *    - Non-overlapping local intervals (`no intersection with any external interval`) are preserved
 *      and added to the external total.
 * 2. If only daily totals exist (or interval timestamps are missing on one or both sides):
 *    - Never blindly sum `local + external` (e.g., 5,200 + 5,400 must NOT become 10,600).
 *    - Use the conservative daily maximum `max(local, external)` marked `RECONCILED` with
 *      `usedConservativeFallback = true`.
 * 3. Distinguish confirmed zero (`0` with an explicit record) from missing/unavailable (`null`).
 */
object StepReconciliationEngine {

    fun intervalsOverlap(aStart: Long, aEnd: Long, bStart: Long, bEnd: Long): Boolean {
        if (aEnd <= aStart || bEnd <= bStart) return false
        return aStart < bEnd && bStart < aEnd
    }

    /**
     * Reconciles a single day from optional interval observations and daily totals.
     */
    fun reconcileDay(
        date: String,
        localDailyTotal: Int?,
        externalSummary: ExternalStepDaySummary?,
        localIntervals: List<StepIntervalObservation> = emptyList(),
        externalIntervals: List<StepIntervalObservation> = emptyList()
    ): ReconciledDayResult {
        val validLocal = localDailyTotal?.coerceAtLeast(0)
        val validExt = externalSummary?.takeIf { it.hasConfirmedRecord }?.steps?.coerceAtLeast(0)
        val extOrigins = externalSummary?.dataOrigins.orEmpty()

        // Case 1: Neither source has any record -> UNAVAILABLE (distinct from confirmed zero)
        if (validLocal == null && validExt == null && localIntervals.isEmpty() && externalIntervals.isEmpty()) {
            return ReconciledDayResult(
                date = date,
                finalSteps = null,
                localSteps = null,
                externalSteps = null,
                provenance = HealthRecordProvenance.UNAVAILABLE,
                usedConservativeFallback = false,
                hasConfirmedZero = false,
                dataOrigins = emptySet()
            )
        }

        // Case 2: Interval-level reconciliation when both sides have valid timestamps
        val usableLocalIntervals = localIntervals.filter { it.endMs > it.startMs && it.steps >= 0 }
        val usableExtIntervals = externalIntervals.filter { it.endMs > it.startMs && it.steps >= 0 }

        if (usableLocalIntervals.isNotEmpty() && usableExtIntervals.isNotEmpty()) {
            val extTotal = validExt ?: usableExtIntervals.sumOf { it.steps }
            val nonOverlappingLocal = usableLocalIntervals
                .filter { loc -> usableExtIntervals.none { ext -> intervalsOverlap(loc.startMs, loc.endMs, ext.startMs, ext.endMs) } }
                .sumOf { it.steps }
            val finalTotal = extTotal + nonOverlappingLocal
            val origins = buildSet {
                addAll(extOrigins.ifEmpty { usableExtIntervals.map { it.origin } })
                if (nonOverlappingLocal > 0) add("REVO")
            }
            val provenance = if (nonOverlappingLocal > 0) HealthRecordProvenance.RECONCILED else HealthRecordProvenance.HEALTH_CONNECT
            return ReconciledDayResult(
                date = date,
                finalSteps = finalTotal,
                localSteps = validLocal ?: usableLocalIntervals.sumOf { it.steps },
                externalSteps = extTotal,
                provenance = provenance,
                usedConservativeFallback = false,
                hasConfirmedZero = finalTotal == 0,
                dataOrigins = origins
            )
        }

        // Case 3: Local only
        if (validExt == null) {
            val total = validLocal ?: usableLocalIntervals.sumOf { it.steps }
            return ReconciledDayResult(
                date = date,
                finalSteps = total,
                localSteps = total,
                externalSteps = null,
                provenance = HealthRecordProvenance.LOCAL_REVO,
                usedConservativeFallback = false,
                hasConfirmedZero = total == 0,
                dataOrigins = setOf("REVO")
            )
        }

        // Case 4: External Health Connect only
        if (validLocal == null) {
            return ReconciledDayResult(
                date = date,
                finalSteps = validExt,
                localSteps = null,
                externalSteps = validExt,
                provenance = HealthRecordProvenance.HEALTH_CONNECT,
                usedConservativeFallback = false,
                hasConfirmedZero = validExt == 0,
                dataOrigins = extOrigins.ifEmpty { setOf("Health Connect") }
            )
        }

        // Case 5: Both daily totals exist without complete overlapping interval data -> conservative max fallback
        val fallbackTotal = max(validLocal, validExt)
        val origins = buildSet {
            add("REVO")
            addAll(extOrigins.ifEmpty { setOf("Health Connect") })
        }
        return ReconciledDayResult(
            date = date,
            finalSteps = fallbackTotal,
            localSteps = validLocal,
            externalSteps = validExt,
            provenance = HealthRecordProvenance.RECONCILED,
            usedConservativeFallback = true,
            hasConfirmedZero = fallbackTotal == 0,
            dataOrigins = origins
        )
    }

    /**
     * Reconciles all known local and external step days into a sorted list suitable for
     * charts, streaks, achievements, and weekly activity reports.
     */
    fun reconcileAllDays(
        localDays: List<StepDay>,
        externalDays: List<ExternalStepDaySummary>,
        localIntervalsByDate: Map<String, List<StepIntervalObservation>> = emptyMap(),
        externalIntervalsByDate: Map<String, List<StepIntervalObservation>> = emptyMap()
    ): List<ReconciledDayResult> {
        val localByDate = localDays.associateBy { it.date }
        val extByDate = externalDays.associateBy { it.date }
        val allDates = (localByDate.keys + extByDate.keys + localIntervalsByDate.keys + externalIntervalsByDate.keys)
            .toSortedSet()

        return allDates.map { date ->
            reconcileDay(
                date = date,
                localDailyTotal = localByDate[date]?.steps,
                externalSummary = extByDate[date],
                localIntervals = localIntervalsByDate[date].orEmpty(),
                externalIntervals = externalIntervalsByDate[date].orEmpty()
            )
        }
    }
}
