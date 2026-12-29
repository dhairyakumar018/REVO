package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class BodyweightAnalyticsTest {

    private fun noonMs(iso: String): Long =
        LocalDate.parse(iso).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun weeklyWeightsComputesMeanAndDelta() {
        val log = listOf(
            BodyweightEntry("2026-12-07", 80.0, noonMs("2026-12-07")),
            BodyweightEntry("2026-12-09", 81.0, noonMs("2026-12-09")),
            BodyweightEntry("2026-12-14", 79.5, noonMs("2026-12-14")),
            BodyweightEntry("2026-12-16", 79.5, noonMs("2026-12-16"))
        )
        val weeks = BodyweightAnalytics.weeklyWeights(log)
        assertEquals(2, weeks.size)
        // newest first
        assertEquals(79.5, weeks[0].average, 0.001)
        assertEquals(-1.0, weeks[0].deltaFromPrevious!!, 0.001)
        assertEquals(80.5, weeks[1].average, 0.001)
        assertNull(weeks[1].deltaFromPrevious)
    }

    @Test
    fun bodyweightAtInterpolatesLinearlyBetweenReadings() {
        val log = listOf(
            BodyweightEntry("2026-12-01", 80.0, noonMs("2026-12-01")),
            BodyweightEntry("2026-12-05", 78.0, noonMs("2026-12-05"))
        )
        val mid = BodyweightAnalytics.bodyweightAt(log, noonMs("2026-12-02"), maxGapDays = 30)!!
        assertEquals(79.5, mid, 0.01)
    }

    @Test
    fun weightRateRequiresMinimumCountAndSpan() {
        val tooFew = listOf(
            BodyweightEntry("2026-12-01", 80.0, noonMs("2026-12-01")),
            BodyweightEntry("2026-12-15", 79.0, noonMs("2026-12-15"))
        )
        assertFalse(BodyweightAnalytics.weightRate(tooFew, nowMs = noonMs("2026-12-15")).enough)

        val enough = listOf(
            BodyweightEntry("2026-12-01", 80.0, noonMs("2026-12-01")),
            BodyweightEntry("2026-12-03", 79.8, noonMs("2026-12-03")),
            BodyweightEntry("2026-12-06", 79.6, noonMs("2026-12-06")),
            BodyweightEntry("2026-12-08", 79.5, noonMs("2026-12-08")),
            BodyweightEntry("2026-12-11", 79.3, noonMs("2026-12-11")),
            BodyweightEntry("2026-12-15", 79.0, noonMs("2026-12-15"))
        )
        val rate = BodyweightAnalytics.weightRate(enough, nowMs = noonMs("2026-12-15"))
        assertTrue(rate.enough)
        assertEquals(-0.5, rate.perWeek!!, 0.06)
    }
}
