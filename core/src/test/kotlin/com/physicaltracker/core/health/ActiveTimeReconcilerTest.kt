package com.physicaltracker.core.health

import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.steps.DailyActivityCalculator
import com.physicaltracker.core.steps.DistanceUnit
import com.physicaltracker.core.report.WeeklyActivityReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ActiveTimeReconcilerTest {

    private val zone = ZoneId.of("UTC")

    private fun ms(date: String, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(LocalDate.parse(date), java.time.LocalTime.of(hour, minute))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun importedWalkingOnly_reportsExternalActiveTime() {
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = emptyList(),
            importedSessions = listOf(
                ActivityInterval("hc-walk-1", ms(d, 8, 0), ms(d, 8, 30), false, "com.sec.android.app.shealth", "Walking")
            ),
            aggregatedHcMinutes = 30,
            zoneId = zone
        )
        assertEquals(30, res.minutes)
        assertEquals(0, res.localMinutes)
        assertEquals(30, res.importedMinutes)
        assertEquals(HealthRecordProvenance.EXTERNAL_APP, res.provenance)
    }

    @Test
    fun importedRunningOnly_reportsExternalActiveTime() {
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = emptyList(),
            importedSessions = listOf(
                ActivityInterval("hc-run-1", ms(d, 7, 0), ms(d, 7, 42), false, "com.google.android.apps.fitness", "Running")
            ),
            aggregatedHcMinutes = 42,
            zoneId = zone
        )
        assertEquals(42, res.minutes)
        assertEquals(HealthRecordProvenance.EXTERNAL_APP, res.provenance)
    }

    @Test
    fun localGymOnly_reportsLocalRevoActiveTime() {
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = listOf(Workout("w1", d, "Push", startMs = ms(d, 18, 0), endMs = ms(d, 18, 45))),
            importedSessions = emptyList(),
            aggregatedHcMinutes = null,
            zoneId = zone
        )
        assertEquals(45, res.minutes)
        assertEquals(45, res.localMinutes)
        assertEquals(0, res.importedMinutes)
        assertEquals(HealthRecordProvenance.LOCAL_REVO, res.provenance)
    }

    @Test
    fun duplicateLocalAndImportedGymPlusWalk_equals75Not120() {
        // Prompt example: Samsung Health walk 30m + REVO gym 45m + imported copy of gym 45m = 75m (NOT 120m)
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = listOf(Workout("w1", d, "Gym", startMs = ms(d, 18, 0), endMs = ms(d, 18, 45))),
            importedSessions = listOf(
                ActivityInterval("sh-walk", ms(d, 8, 0), ms(d, 8, 30), false, "com.sec.android.app.shealth", "Walking"),
                ActivityInterval("sh-gym-dup", ms(d, 18, 0), ms(d, 18, 45), false, "com.sec.android.app.shealth", "Strength Training")
            ),
            aggregatedHcMinutes = 75,
            zoneId = zone
        )
        assertEquals(75, res.minutes)
        assertEquals(45, res.overlapDeduplicatedMinutes)
        assertEquals(HealthRecordProvenance.RECONCILED, res.provenance)
    }

    @Test
    fun overlappingActivitiesFromMultipleSources_deduplicatedViaIntervalUnion() {
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = emptyList(),
            importedSessions = listOf(
                ActivityInterval("a1", ms(d, 9, 0), ms(d, 9, 40), false, "app.one", "Running"),
                ActivityInterval("a2", ms(d, 9, 10), ms(d, 9, 50), false, "app.two", "Running")
            ),
            aggregatedHcMinutes = null,
            zoneId = zone
        )
        assertEquals(50, res.minutes)
        assertEquals(30, res.overlapDeduplicatedMinutes)
    }

    @Test
    fun pauseAwareAggregatedHcDuration_preferredWhenImportedHasPauses() {
        val d = "2026-12-28"
        // Wall-clock span is 60 min (10:00-11:00) but HC EXERCISE_DURATION_TOTAL reports 48 min (12 min paused)
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = emptyList(),
            importedSessions = listOf(
                ActivityInterval("hc-paused", ms(d, 10, 0), ms(d, 11, 0), false, "com.sec.android.app.shealth", "Cycling")
            ),
            aggregatedHcMinutes = 48,
            zoneId = zone
        )
        assertEquals(48, res.minutes)
    }

    @Test
    fun sessionCrossingMidnight_splitsAcrossBothDays() {
        val d1 = "2026-12-27"
        val d2 = "2026-12-28"
        val cross = ActivityInterval("hc-mid", ms(d1, 23, 30), ms(d2, 0, 20), false, "com.sec.android.app.shealth", "Running")

        val r1 = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d1), emptyList(), listOf(cross), null, zone)
        val r2 = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d2), emptyList(), listOf(cross), null, zone)

        assertEquals(30, r1.minutes)
        assertEquals(20, r2.minutes)
    }

    @Test
    fun missingRecords_returnsNullUnavailableNotZero() {
        val d = "2026-12-28"
        val res = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d), emptyList(), emptyList(), null, zone)
        assertNull(res.minutes)
        assertEquals(HealthRecordProvenance.UNAVAILABLE, res.provenance)
    }

    @Test
    fun repeatedSyncWithSameExternalId_doesNotInflateTotal() {
        val d = "2026-12-28"
        val s = ActivityInterval("same-id", ms(d, 8, 0), ms(d, 8, 25), false, "com.sec.android.app.shealth", "Walking")
        val res = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d), emptyList(), listOf(s, s, s), 25, zone)
        assertEquals(25, res.minutes)
    }

    @Test
    fun deletedSourceRecord_reducesTotalImmediately() {
        val d = "2026-12-28"
        val s1 = ActivityInterval("s1", ms(d, 8, 0), ms(d, 8, 30), false, "app.a", "Walking")
        val s2 = ActivityInterval("s2", ms(d, 17, 0), ms(d, 17, 45), false, "app.a", "Running")
        val before = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d), emptyList(), listOf(s1, s2), null, zone)
        val after = ActiveTimeReconciler.reconcileDate(LocalDate.parse(d), emptyList(), listOf(s1), null, zone)
        assertEquals(75, before.minutes)
        assertEquals(30, after.minutes)
    }

    @Test
    fun dailyCalculatorAndWeeklyReport_shareReconciledActiveTime() {
        val d = LocalDate.of(2026, 12, 28)
        val activeMap = ActiveTimeReconciler.reconcileAllDays(
            localWorkouts = listOf(Workout("w1", d.toString(), "Gym", startMs = ms(d.toString(), 18, 0), endMs = ms(d.toString(), 18, 45))),
            importedSessions = listOf(
                ActivityInterval("walk", ms(d.toString(), 8, 0), ms(d.toString(), 8, 30), false, "com.sec.android.app.shealth", "Walking"),
                ActivityInterval("dup", ms(d.toString(), 18, 0), ms(d.toString(), 18, 45), false, "com.sec.android.app.shealth", "Strength")
            ),
            aggregatedHcMinutesByDate = mapOf(d.toString() to 75),
            zoneId = zone
        )
        val daySummary = DailyActivityCalculator.forDate(
            date = d,
            stepDays = emptyList(),
            workouts = listOf(Workout("w1", d.toString(), "Gym", startMs = ms(d.toString(), 18, 0), endMs = ms(d.toString(), 18, 45))),
            stepGoal = 8000,
            activeMinutesGoal = 60,
            activityCaloriesGoal = 350,
            stepLengthCm = 72f,
            weightKg = 72f,
            distanceUnit = DistanceUnit.KM,
            reconciledActiveTime = activeMap[d.toString()]
        )
        val weekly = WeeklyActivityReport.build(
            weekContaining = d,
            today = d,
            stepDays = emptyList(),
            workouts = listOf(Workout("w1", d.toString(), "Gym", startMs = ms(d.toString(), 18, 0), endMs = ms(d.toString(), 18, 45))),
            stepGoal = 8000,
            activeTimeByDate = activeMap
        )
        assertNotNull(daySummary.activeTimeMinutes)
        assertEquals(75, daySummary.activeTimeMinutes)
        assertEquals(75, daySummary.loggedWorkoutMinutes)
        assertEquals(1f, daySummary.activeTimeProgress, 0.001f)
        assertEquals(75, weekly.activeTimeMinutes)
        assertEquals(75, weekly.loggedWorkoutMinutes)
        assertTrue(daySummary.activeTimeProvenance == HealthRecordProvenance.RECONCILED)
    }

    @Test
    fun aggregatedHcOnlyWithoutIndividualSessions_usesConservativeFallback() {
        val d = "2026-12-26"
        val res = ActiveTimeReconciler.reconcileDate(
            date = LocalDate.parse(d),
            localWorkouts = emptyList(),
            importedSessions = emptyList(),
            aggregatedHcMinutes = 35,
            zoneId = zone
        )
        assertEquals(35, res.minutes)
        assertTrue(res.usedConservativeFallback)
        assertEquals(HealthRecordProvenance.HEALTH_CONNECT, res.provenance)
    }
}
