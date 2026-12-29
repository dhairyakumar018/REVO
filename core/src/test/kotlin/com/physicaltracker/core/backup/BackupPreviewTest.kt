package com.physicaltracker.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPreviewTest {

    @Test
    fun summarizesJsonBackupCountsAndDroppedRows() {
        val raw = """
        {
          "format": "physical-tracker-backup",
          "version": 1,
          "gym": {
            "workouts": [
              {"id":"w1","date":"2026-12-30","name":"Push","entries":[]},
              {"id":"","date":"bad","name":"Broken","entries":[]}
            ],
            "bodyweight": [
              {"date":"2026-12-30","weight":72.5,"timestampMs":1000}
            ],
            "routines": [
              {"id":"r1","name":"Custom","slots":[]}
            ],
            "customExercises": []
          },
          "steps": {
            "days": [
              {"date":"2026-12-29","steps":6000},
              {"date":"2026-12-30","steps":-10}
            ],
            "slots": [
              {"date":"2026-12-29","slot":9,"steps":1000}
            ],
            "adjustments": []
          }
        }
        """.trimIndent()

        val preview = BackupPreview.inspect(raw)
        assertTrue(preview is RestorePreview.JsonBackup)
        val json = preview as RestorePreview.JsonBackup
        assertEquals(1, json.workouts)
        assertEquals(1, json.bodyweight)
        assertEquals(1, json.routines)
        assertEquals(0, json.customExercises)
        assertEquals(1, json.stepDays)
        assertEquals(1, json.hourlySlots)
        assertEquals(2, json.droppedRows)
    }

    @Test
    fun summarizesStepsCsvCountsAndSkippedRows() {
        val csv = "2026-12-28,4200\r\n2026-12-29,bad\r\n2026-12-30,7100\r\n"
        val preview = BackupPreview.inspect(csv)
        assertTrue(preview is RestorePreview.StepsCsv)
        val s = preview as RestorePreview.StepsCsv
        assertEquals(2, s.stepDays)
        assertEquals(1, s.failedRows)
    }
}
