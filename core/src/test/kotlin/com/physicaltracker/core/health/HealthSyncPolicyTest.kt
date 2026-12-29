package com.physicaltracker.core.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class HealthSyncPolicyTest {

    @Test
    fun autoSyncRespectsConnectionFreshnessAndDebounce() {
        val now = 1_000_000_000L
        assertFalse(HealthSyncPolicy.shouldAutoSync(false, 0L, 0L, now))
        assertTrue(HealthSyncPolicy.shouldAutoSync(true, 0L, 0L, now))
        // Debounced inside 30s
        assertFalse(HealthSyncPolicy.shouldAutoSync(true, 0L, now - 10_000L, now))
        // Fresh within 15 minutes
        assertFalse(HealthSyncPolicy.shouldAutoSync(true, now - 5 * 60_000L, now - 5 * 60_000L, now))
        // Stale after 15 minutes -> sync again
        assertTrue(HealthSyncPolicy.shouldAutoSync(true, now - 16 * 60_000L, now - 16 * 60_000L, now))
    }

    @Test
    fun restrictedHistoryClampsAllHistoryTo30DaysAndMarksRestricted() {
        val now = ZonedDateTime.of(2026, 12, 30, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val restricted = HealthSyncPolicy.computeImportDateRange(
            range = HistoricalImportRange.ALL_HISTORY,
            nowMs = now,
            historyPermissionGranted = false,
            zoneId = ZoneOffset.UTC
        )
        assertTrue(restricted.restrictedByHistoryPermission)
        assertEquals("2026-12-01", restricted.startDate.toString())

        val unrestricted = HealthSyncPolicy.computeImportDateRange(
            range = HistoricalImportRange.ALL_HISTORY,
            nowMs = now,
            historyPermissionGranted = true,
            zoneId = ZoneOffset.UTC
        )
        assertFalse(unrestricted.restrictedByHistoryPermission)
        assertEquals("2016-12-30", unrestricted.startDate.toString())
    }

    @Test
    fun chunksAreBoundedNewestFirstAndCoverFullRange() {
        val now = ZonedDateTime.of(2026, 12, 30, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val start = now - 75L * 86_400_000L
        val chunks = HealthSyncPolicy.chunkDateRange(start, now, chunkDays = 30, zoneId = ZoneOffset.UTC)
        assertEquals(3, chunks.size)
        assertEquals(now, chunks.first().endMs)
        assertEquals(start, chunks.last().startMs)
    }
}
