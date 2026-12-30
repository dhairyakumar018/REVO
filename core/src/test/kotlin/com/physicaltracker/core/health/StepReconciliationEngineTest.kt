package com.physicaltracker.core.health

import com.physicaltracker.core.steps.StepDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepReconciliationEngineTest {

    @Test
    fun missingBothSourcesReturnsUnavailableNotZero() {
        val r = StepReconciliationEngine.reconcileDay(
            date = "2026-12-30",
            localDailyTotal = null,
            externalSummary = null
        )
        assertNull(r.finalSteps)
        assertEquals(HealthRecordProvenance.UNAVAILABLE, r.provenance)
        assertFalse(r.hasConfirmedZero)
    }

    @Test
    fun largerPhoneCounterDoesNotOverrideConfirmedImport() {
        val day = "2026-10-01"
        val imported = ExternalStepDaySummary(day, 7234)
        repeat(3) {
            val r = StepReconciliationEngine.reconcileDay(day, 11200, imported)
            assertEquals(7234, r.finalSteps)
            assertEquals(11200, r.localSteps)
            assertEquals(HealthRecordProvenance.HEALTH_CONNECT, r.provenance)
        }
        assertEquals(11200, StepReconciliationEngine.reconcileDay(day,11200,imported.copy(hasConfirmedRecord=false)).finalSteps)
        assertEquals(0, StepReconciliationEngine.reconcileDay(day,11200,imported.copy(steps=0)).finalSteps)
    }

    @Test
    fun missingAggregateAndStaleRawIntervalsDoNotInventZero() {
        val day = "2026-10-02"
        val raw = StepIntervalObservation("raw","source",false,100,200,day,20)
        assertNull(StepReconciliationEngine.reconcileDay(day,null,null,externalIntervals=listOf(raw)).finalSteps)
    }

    @Test
    fun confirmedZeroIsDistinctFromUnavailable() {
        val r = StepReconciliationEngine.reconcileDay(
            date = "2026-12-30",
            localDailyTotal = null,
            externalSummary = ExternalStepDaySummary("2026-12-30", 0, setOf("com.sec.android.app.shealth"), true)
        )
        assertEquals(0, r.finalSteps)
        assertTrue(r.hasConfirmedZero)
        assertEquals(HealthRecordProvenance.HEALTH_CONNECT, r.provenance)
    }

    @Test
    fun confirmedAggregateWinsWithoutSummingDailyCounters() {
        // 5,200 local + 5,400 Health Connect MUST NOT produce 10,600
        val r = StepReconciliationEngine.reconcileDay(
            date = "2026-12-30",
            localDailyTotal = 5_200,
            externalSummary = ExternalStepDaySummary("2026-12-30", 5_400, setOf("com.sec.android.app.shealth"))
        )
        assertEquals(5_400, r.finalSteps)
        assertEquals(HealthRecordProvenance.HEALTH_CONNECT, r.provenance)
        assertFalse(r.usedConservativeFallback)
        assertFalse(r.dataOrigins.contains("REVO"))
        assertTrue(r.dataOrigins.contains("com.sec.android.app.shealth"))
    }

    @Test
    fun intervalReconciliationPreservesNonOverlappingLocalAndDeduplicatesOverlap() {
        val local = listOf(
            // Overlaps external morning walk -> deduplicated (external preferred)
            StepIntervalObservation("l1", "REVO", true, 1_000L, 5_000L, "2026-12-30", 1_200),
            // Non-overlapping evening walk -> preserved!
            StepIntervalObservation("l2", "REVO", true, 10_000L, 14_000L, "2026-12-30", 800)
        )
        val ext = listOf(
            StepIntervalObservation("e1", "com.sec.android.app.shealth", false, 2_000L, 6_000L, "2026-12-30", 1_500)
        )
        val r = StepReconciliationEngine.reconcileDay(
            date = "2026-12-30",
            localDailyTotal = 2_000,
            externalSummary = ExternalStepDaySummary("2026-12-30", 1_500, setOf("com.sec.android.app.shealth")),
            localIntervals = local,
            externalIntervals = ext
        )
        assertEquals(2_300, r.finalSteps) // 1,500 (HC) + 800 (non-overlapping local)
        assertFalse(r.usedConservativeFallback)
        assertEquals(HealthRecordProvenance.RECONCILED, r.provenance)
    }

    @Test
    fun localOnlyAndExternalOnlyAreSortedAcrossFullHistory() {
        val all = StepReconciliationEngine.reconcileAllDays(
            localDays = listOf(StepDay("2026-12-30", 3_100)),
            externalDays = listOf(
                ExternalStepDaySummary("2026-12-01", 8_200, setOf("com.sec.android.app.shealth")),
                ExternalStepDaySummary("2026-12-30", 3_400, setOf("com.sec.android.app.shealth"))
            )
        )
        assertEquals(2, all.size)
        assertEquals("2026-12-01", all[0].date)
        assertEquals(8_200, all[0].finalSteps)
        assertEquals(HealthRecordProvenance.HEALTH_CONNECT, all[0].provenance)
        assertEquals("2026-12-30", all[1].date)
        assertEquals(3_400, all[1].finalSteps)
        assertEquals(HealthRecordProvenance.HEALTH_CONNECT, all[1].provenance)
    }
}
