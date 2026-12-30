package com.physicaltracker.app

import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.app.ui.dailyValues
import com.physicaltracker.core.health.ActiveTimeReconciler
import com.physicaltracker.core.health.ActivityInterval
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.StepReconciliationEngine
import com.physicaltracker.core.steps.ActivityValues
import com.physicaltracker.core.steps.DistanceUnit
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ActivityMetricsTest {
    private val date = LocalDate.of(2026, 12, 29)
    private val zone = ZoneId.systemDefault()
    private val midnight = date.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun row(id: String, type: String, start: Int, end: Int, value: Double) =
        ExternalHealthRecordEntity(id, "ACTIVITY", type, "test", midnight + start * 60000L,
            midnight + end * 60000L, null, date.toString(), value, "", "", "{}", 0, 0)

    @Test fun matchingDeviceAndImportedStepsRemainUnchanged() {
        val key = date.toString()
        val result = StepReconciliationEngine.reconcileDay(key, 14_012, ExternalStepDaySummary(key, 14_012))
        assertEquals(14_012, result.finalSteps)
    }

    @Test fun aggregatesOverrideRawAndNeverAddStepsOrRestingEnergy() {
        val rows = listOf(row("a", "DISTANCE", 0, 10, 300.0), row("b", "DAY_DISTANCE", 0, 1440, 1250.0),
            row("c", "TOTAL_CALORIES", 0, 1440, 2200.0), row("d", "DAY_ACTIVE_CALORIES", 0, 1440, 0.0))
        val values = dailyValues(rows + rows).getValue(date.toString())
        val display = values.display(14012, 75f, 72f, DistanceUnit.KM)
        assertEquals(1.25, display.distance!!, 0.001)
        assertEquals(0, display.kcal)
        assertEquals("Health Connect", display.energySource)
        assertEquals(0.777, values.display(null, 0f, 0f, DistanceUnit.MI).distance!!, 0.001)
    }

    @Test fun rawCacheDeduplicatesAndFallsBackIndependently() {
        val rows = listOf(row("a","ACTIVE_CALORIES",0,10,10.0), row("b","ACTIVE_CALORIES",5,15,12.0),
            row("c","ACTIVE_CALORIES",15,20,3.0))
        val values = dailyValues(rows + rows).getValue(date.toString())
        assertEquals(13.0, values.kcal!!, 0.0)
        assertEquals("Estimated", values.display(100, 70f, 60f, DistanceUnit.KM).distanceSource)
        assertNull(ActivityValues().display(null,70f,60f,DistanceUnit.KM).kcal)
    }

    @Test fun intensityOutsideExerciseSurvivesPauseAdjustmentAndMidnight() {
        val session = ActivityInterval("s", midnight, midnight + 30*60000L, false, "test")
        val movement = session.copy(sourceId="m", startMs=midnight+20*60000L, endMs=midnight+45*60000L, intensity=true)
        val cross = movement.copy(sourceId="x", startMs=midnight-60000, endMs=midnight+60000)
        val days = ActiveTimeReconciler.reconcileAllDays(emptyList(), listOf(session,movement,cross,movement),
            mapOf(date.toString() to 22), zone)
        assertEquals(37, days[date.toString()]?.minutes)
        assertEquals(1, days[date.minusDays(1).toString()]?.minutes)
    }

    @Test fun missingCalibrationDoesNotInventDistanceOrEnergy() {
        val result = ActivityValues().display(1200,0f,0f,DistanceUnit.KM)
        assertNull(result.distance)
        assertNull(result.kcal)
    }
}
