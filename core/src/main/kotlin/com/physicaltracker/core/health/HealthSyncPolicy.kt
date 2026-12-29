package com.physicaltracker.core.health

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ResolvedDateRange(
    val startMs: Long,
    val endMs: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val restrictedByHistoryPermission: Boolean
)

data class DateChunk(
    val startMs: Long,
    val endMs: Long,
    val label: String
)

object HealthSyncPolicy {
    const val DEFAULT_FRESHNESS_MINUTES = 15
    const val DEFAULT_DEBOUNCE_MS = 30_000L
    const val DEFAULT_RESTRICTED_HISTORY_DAYS = 30L
    const val MAX_ALL_HISTORY_YEARS = 10L

    fun shouldAutoSync(
        connected: Boolean,
        lastSuccessMs: Long,
        lastAttemptMs: Long,
        nowMs: Long,
        freshnessMinutes: Int = DEFAULT_FRESHNESS_MINUTES,
        debounceMs: Long = DEFAULT_DEBOUNCE_MS
    ): Boolean {
        if (!connected) return false
        if (lastAttemptMs > 0L && (nowMs - lastAttemptMs) < debounceMs) return false
        if (lastSuccessMs <= 0L) return true
        val thresholdMs = freshnessMinutes.coerceAtLeast(1) * 60_000L
        return (nowMs - lastSuccessMs) >= thresholdMs
    }

    /**
     * Resolves the effective import date range respecting Health Connect's 30-day default window
     * when `READ_HEALTH_DATA_HISTORY` is unavailable or denied.
     */
    fun computeImportDateRange(
        range: HistoricalImportRange,
        nowMs: Long,
        historyPermissionGranted: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ResolvedDateRange {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val requestedDays = range.days?.toLong()
        val restricted = !historyPermissionGranted && (requestedDays == null || requestedDays > DEFAULT_RESTRICTED_HISTORY_DAYS)

        val effectiveStartDate = when {
            restricted -> today.minusDays(DEFAULT_RESTRICTED_HISTORY_DAYS - 1L)
            requestedDays != null -> today.minusDays((requestedDays - 1L).coerceAtLeast(0L))
            else -> today.minusYears(MAX_ALL_HISTORY_YEARS)
        }

        val startMs = effectiveStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return ResolvedDateRange(
            startMs = startMs,
            endMs = nowMs,
            startDate = effectiveStartDate,
            endDate = today,
            restrictedByHistoryPermission = restricted
        )
    }

    /**
     * Splits a date range into bounded chunks (newest first so recent days appear immediately).
     */
    fun chunkDateRange(
        startMs: Long,
        endMs: Long,
        chunkDays: Int = 30,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DateChunk> {
        if (endMs <= startMs) return emptyList()
        val safeChunkMs = chunkDays.coerceAtLeast(1) * 86_400_000L
        val chunks = mutableListOf<DateChunk>()
        var curEnd = endMs
        while (curEnd > startMs) {
            val curStart = maxOf(startMs, curEnd - safeChunkMs)
            val sDate = Instant.ofEpochMilli(curStart).atZone(zoneId).toLocalDate()
            val eDate = Instant.ofEpochMilli(curEnd).atZone(zoneId).toLocalDate()
            chunks.add(DateChunk(curStart, curEnd, "$sDate – $eDate"))
            curEnd = curStart
        }
        return chunks
    }
}
