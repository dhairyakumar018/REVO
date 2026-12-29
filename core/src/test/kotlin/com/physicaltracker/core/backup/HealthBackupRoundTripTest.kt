package com.physicaltracker.core.backup

import com.physicaltracker.core.health.ExternalHealthRecord
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.HealthDataCategory
import com.physicaltracker.core.health.ImportedWorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthBackupRoundTripTest {

    @Test
    fun v1BackupWithoutHealthConnectStillDecodesCleanly() {
        val v1Json = """{"format":"physical-tracker-backup","version":1,"createdIso":"2026-12-01T00:00:00Z","gym":{},"steps":{}}"""
        val res = JsonBackupCodec.decodeAndSanitize(v1Json)
        assertNull(res.snapshot.healthConnect)
        assertEquals(0, res.droppedRows)
    }

    @Test
    fun v2BackupRoundTripsHealthConnectPayloadAndDropsInvalidRows() {
        val snap = BackupSnapshot(
            createdIso = "2026-12-30T10:00:00Z",
            healthConnect = HealthConnectBackupPayload(
                records = listOf(
                    ExternalHealthRecord("r1", HealthDataCategory.BODY, "WEIGHT", "com.sec.android.app.shealth", 100L, 100L, 0, "2026-12-30", 72.5, "kg"),
                    ExternalHealthRecord("", HealthDataCategory.BODY, "WEIGHT", "bad", 100L, 100L, 0, "bad-date", 70.0, "kg")
                ),
                workouts = listOf(
                    ImportedWorkoutSession("w1", "com.sec.android.app.shealth", 56, "Running", "Morning Run", "", 100L, 1800_100L, "2026-12-30", 30)
                ),
                stepDays = listOf(
                    ExternalStepDaySummary("2026-12-30", 7_500, setOf("com.sec.android.app.shealth")),
                    ExternalStepDaySummary("2026-12-29", -10, emptySet())
                )
            )
        )
        val encoded = JsonBackupCodec.encode(snap)
        val decoded = JsonBackupCodec.decodeAndSanitize(encoded)
        assertEquals(2, decoded.droppedRows)
        assertEquals(1, decoded.snapshot.healthConnect?.records?.size)
        assertEquals(1, decoded.snapshot.healthConnect?.workouts?.size)
        assertEquals(1, decoded.snapshot.healthConnect?.stepDays?.size)
    }
}
