package com.physicaltracker.core.health

import com.physicaltracker.core.steps.StepDay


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
 *    - Prefer a confirmed platform aggregate. Preserve the phone total for diagnostics.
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
        val validExt = externalSummary?.takeIf { it.date == date && it.hasConfirmedRecord && it.steps >= 0 }?.steps
        val extOrigins = externalSummary?.dataOrigins.orEmpty()

        // Case 1: Neither source has any record -> UNAVAILABLE (distinct from confirmed zero)
        if (validLocal == null && validExt == null && localIntervals.none { it.isLocal && it.localDate == date && it.endMs > it.startMs && it.steps >= 0 }) {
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
        val usableLocalIntervals = localIntervals.filter { it.isLocal && it.localDate == date && it.endMs > it.startMs && it.steps >= 0 }.distinctBy { it.sourceId }
        val usableExtIntervals = externalIntervals.filter { !it.isLocal && it.localDate == date && it.endMs > it.startMs && it.steps >= 0 }.distinctBy { it.origin to it.sourceId }

        if (validExt != null && usableLocalIntervals.isNotEmpty() && usableExtIntervals.isNotEmpty()) {
            val extTotal = validExt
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

        // Daily sensor deltas can span idle gaps and midnight. They cannot prove extra coverage.
        return ReconciledDayResult(
            date = date,
            finalSteps = validExt,
            localSteps = validLocal,
            externalSteps = validExt,
            provenance = HealthRecordProvenance.HEALTH_CONNECT,
            usedConservativeFallback = false,
            hasConfirmedZero = validExt == 0,
            dataOrigins = extOrigins.ifEmpty { setOf("Health Connect") }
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
