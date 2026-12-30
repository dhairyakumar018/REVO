package com.physicaltracker.core.health

import com.physicaltracker.core.gym.Workout
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

data class ActivityInterval(
    val sourceId: String,
    val startMs: Long,
    val endMs: Long,
    val isLocal: Boolean,
    val origin: String,
    val label: String = "Activity",
    val intensity: Boolean = false
)

data class ActiveTimeDayResult(
    val date: String,
    /** Null means no timed activity records or aggregated HC duration exist for this day. */
    val minutes: Int?,
    val localMinutes: Int,
    val importedMinutes: Int,
    val aggregatedHcMinutes: Int?,
    val overlapDeduplicatedMinutes: Int,
    val provenance: HealthRecordProvenance,
    val usedConservativeFallback: Boolean,
    val dataOrigins: Set<String>
)

/**
 * Centralized Active Time reconciliation engine combining:
 * 1. Local REVO timed workouts (`gym_workouts`).
 * 2. Imported Health Connect `ExerciseSessionRecord` intervals (`hc_workouts`).
 * 3. Optional authoritative Health Connect `ExerciseSessionRecord.EXERCISE_DURATION_TOTAL`
 *    aggregates (which exclude recorded pauses inside a session).
 *
 * Rules:
 * - Intervals are clipped to each local calendar day `[dayStartMs, dayEndMs)` in [zoneId],
 *   so midnight-crossing sessions and timezone shifts split accurately across dates.
 * - Overlapping intervals across local and/or external sources are merged via interval union
 *   so duplicate workouts (e.g. a 45m REVO gym session mirrored by Health Connect) are counted once.
 * - When only Health Connect sessions exist and HC reports a smaller pause-adjusted
 *   `EXERCISE_DURATION_TOTAL`, that pause-adjusted total is preferred.
 * - When NO timed intervals and NO HC aggregate exist, [ActiveTimeDayResult.minutes] is `null`
 *   (`UNAVAILABLE`) — never fabricated from step counts.
 */
object ActiveTimeReconciler {
    const val AGG_ACTIVE_TIME_RECORD_TYPE = "AGG_EXERCISE_DURATION_TOTAL"
    const val AGG_ACTIVE_TIME_ID_PREFIX = "hc-agg-active-time-"

    fun reconcileAllDays(
        localWorkouts: List<Workout>,
        importedSessions: List<ActivityInterval>,
        aggregatedHcMinutesByDate: Map<String, Int>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<String, ActiveTimeDayResult> {
        val dates = mutableSetOf<LocalDate>()
        aggregatedHcMinutesByDate.keys.forEach { k ->
            runCatching { LocalDate.parse(k) }.getOrNull()?.let(dates::add)
        }
        val localByDay = mutableMapOf<LocalDate, MutableList<Workout>>()
        val importedByDay = mutableMapOf<LocalDate, MutableList<ActivityInterval>>()
        fun index(start: Long, end: Long, add: (LocalDate) -> Unit) {
            if (start <= 0 || end <= start) return
            val days = mutableSetOf<LocalDate>()
            addSpannedDates(start, end, zoneId, days)
            dates.addAll(days)
            days.forEach(add)
        }
        localWorkouts.forEach { w ->
            index(w.startMs, w.endMs) { localByDay.getOrPut(it) { mutableListOf() }.add(w) }
        }
        importedSessions.distinctBy { it.sourceId }.forEach { interval ->
            index(interval.startMs, interval.endMs) { importedByDay.getOrPut(it) { mutableListOf() }.add(interval) }
        }

        return dates.associate { d ->
            val key = d.toString()
            key to reconcileDate(
                date = d,
                localWorkouts = localByDay[d].orEmpty(),
                importedSessions = importedByDay[d].orEmpty(),
                aggregatedHcMinutes = aggregatedHcMinutesByDate[key],
                zoneId = zoneId
            )
        }
    }

    fun reconcileDate(
        date: LocalDate,
        localWorkouts: List<Workout>,
        importedSessions: List<ActivityInterval>,
        aggregatedHcMinutes: Int?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ActiveTimeDayResult {
        val dayStartMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEndMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val localClipped = localWorkouts.mapNotNull { w ->
            clip(w.startMs, w.endMs, dayStartMs, dayEndMs)
        }
        val dedupedImported = importedSessions.distinctBy { it.sourceId }
        val importedPairs = dedupedImported.mapNotNull { s ->
            clip(s.startMs, s.endMs, dayStartMs, dayEndMs)?.let { s to it }
        }
        val importedClipped = importedPairs.map { it.second }

        // The exercise aggregate excludes pauses but covers neither intensity nor local intervals.
        val sessions = importedPairs.filterNot { it.first.intensity }.map { it.second }
        val movement = importedPairs.filter { it.first.intensity }.map { it.second }
        val sessionMinutes = (unionDurationMs(sessions) / 60_000L).toInt()
        val independentMinutes = (unionDurationMs(localClipped + movement) / 60_000L).toInt()
        val localUnionMs = unionDurationMs(localClipped)
        val importedUnionMs = unionDurationMs(importedClipped)
        val rawSumMs = localClipped.sumOf { it.second - it.first } + importedClipped.sumOf { it.second - it.first }
        val combinedUnionMs = unionDurationMs(localClipped + importedClipped)

        val localMin = (localUnionMs / 60_000L).toInt().coerceAtLeast(0)
        val importedMin = (importedUnionMs / 60_000L).toInt().coerceAtLeast(0)
        val unionMin = (combinedUnionMs / 60_000L).toInt().coerceAtLeast(0)
        val rawSumMin = (rawSumMs / 60_000L).toInt().coerceAtLeast(0)
        val overlapDedupMin = (rawSumMin - unionMin).coerceAtLeast(0)

        val origins = buildSet {
            if (localClipped.isNotEmpty()) add("REVO")
            importedPairs.forEach { (session, _) ->
                if (session.origin.isNotBlank()) add(session.origin)
            }
        }

        val validAgg = aggregatedHcMinutes?.takeIf { it in 0..((dayEndMs - dayStartMs) / 60_000L).toInt() }
        val pauseGap = (sessionMinutes - (validAgg ?: sessionMinutes)).coerceAtLeast(0)
        // No timestamps for an aggregate-only session. Use the larger lower bound.
        val recorded = max(independentMinutes, unionMin - pauseGap)
            .coerceAtLeast(if (sessions.isEmpty()) validAgg ?: 0 else 0)

        return when {
            localClipped.isEmpty() && importedClipped.isEmpty() && validAgg == null -> ActiveTimeDayResult(
                date = date.toString(),
                minutes = null,
                localMinutes = 0,
                importedMinutes = 0,
                aggregatedHcMinutes = null,
                overlapDeduplicatedMinutes = 0,
                provenance = HealthRecordProvenance.UNAVAILABLE,
                usedConservativeFallback = false,
                dataOrigins = emptySet()
            )

            localClipped.isEmpty() && importedClipped.isEmpty() && validAgg != null -> ActiveTimeDayResult(
                date = date.toString(),
                minutes = validAgg,
                localMinutes = 0,
                importedMinutes = validAgg,
                aggregatedHcMinutes = validAgg,
                overlapDeduplicatedMinutes = 0,
                provenance = HealthRecordProvenance.HEALTH_CONNECT,
                usedConservativeFallback = true,
                dataOrigins = setOf("Health Connect")
            )

            localClipped.isEmpty() && importedClipped.isNotEmpty() -> {
                // Prefer Health Connect pause-adjusted EXERCISE_DURATION_TOTAL when it is smaller than wall-clock span
                val finalMin = recorded
                val hasDistinctExternal = importedPairs.any { it.first.origin != "Health Connect" }
                ActiveTimeDayResult(
                    date = date.toString(),
                    minutes = finalMin,
                    localMinutes = 0,
                    importedMinutes = importedMin,
                    aggregatedHcMinutes = validAgg,
                    overlapDeduplicatedMinutes = overlapDedupMin,
                    provenance = if (hasDistinctExternal) HealthRecordProvenance.EXTERNAL_APP else HealthRecordProvenance.HEALTH_CONNECT,
                    usedConservativeFallback = false,
                    dataOrigins = origins
                )
            }

            localClipped.isNotEmpty() && importedClipped.isEmpty() -> ActiveTimeDayResult(
                date = date.toString(),
                minutes = recorded,
                localMinutes = localMin,
                importedMinutes = validAgg ?: 0,
                aggregatedHcMinutes = validAgg,
                overlapDeduplicatedMinutes = overlapDedupMin,
                provenance = if (validAgg == null) HealthRecordProvenance.LOCAL_REVO else HealthRecordProvenance.RECONCILED,
                usedConservativeFallback = validAgg != null,
                dataOrigins = origins
            )

            else -> {
                // Both local & imported timed intervals exist: union prevents double-counting duplicates/overlaps.
                val finalMin = recorded
                ActiveTimeDayResult(
                    date = date.toString(),
                    minutes = finalMin,
                    localMinutes = localMin,
                    importedMinutes = importedMin,
                    aggregatedHcMinutes = validAgg,
                    overlapDeduplicatedMinutes = overlapDedupMin,
                    provenance = HealthRecordProvenance.RECONCILED,
                    usedConservativeFallback = false,
                    dataOrigins = origins
                )
            }
        }
    }

    private fun clip(startMs: Long, endMs: Long, dayStartMs: Long, dayEndMs: Long): Pair<Long, Long>? {
        if (startMs <= 0L || endMs <= startMs) return null
        val s = max(startMs, dayStartMs)
        val e = min(endMs, dayEndMs)
        return if (e > s) s to e else null
    }

    private fun unionDurationMs(intervals: List<Pair<Long, Long>>): Long {
        if (intervals.isEmpty()) return 0L
        val sorted = intervals.sortedBy { it.first }
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        var total = 0L
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (s <= curEnd) {
                curEnd = max(curEnd, e)
            } else {
                total += curEnd - curStart
                curStart = s
                curEnd = e
            }
        }
        total += curEnd - curStart
        return total
    }

    private fun addSpannedDates(startMs: Long, endMs: Long, zoneId: ZoneId, out: MutableSet<LocalDate>) {
        var d = Instant.ofEpochMilli(startMs).atZone(zoneId).toLocalDate()
        val endInclusive = Instant.ofEpochMilli((endMs - 1L).coerceAtLeast(startMs)).atZone(zoneId).toLocalDate()
        var guard = 0
        while (!d.isAfter(endInclusive) && guard < 14) {
            out.add(d)
            d = d.plusDays(1)
            guard++
        }
    }
}
