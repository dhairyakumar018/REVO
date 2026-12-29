package com.physicaltracker.core.backup

import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.SetRow
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import com.physicaltracker.core.steps.HourlySlot
import com.physicaltracker.core.steps.StepAdjustment
import com.physicaltracker.core.steps.StepDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun csvRoundTripsQuotedCommasAndNeutralizesFormulas() {
        val workouts = listOf(
            Workout(
                id = "w1",
                date = "2026-12-30",
                name = "=SUM(A1:A2)",
                entries = listOf(
                    WorkoutEntry(
                        exerciseId = "bench-close",
                        exerciseName = "Bench Press, Close Grip",
                        sets = listOf(SetRow(weight = 62.5, reps = 8, done = true))
                    )
                )
            )
        )
        val csv = CsvCodec.exportWorkouts(workouts, WeightUnit.KG)
        assertTrue("Expected UTF-8 BOM", csv.startsWith("\uFEFF"))
        val rows = CsvCodec.parseCsv(csv)
        assertEquals(2, rows.size)
        val data = rows[1]
        assertEquals("'=SUM(A1:A2)", data[3])
        assertEquals("Bench Press, Close Grip", data[5])
        assertEquals("62.5", data[12])
        assertEquals("8", data[14])
    }

    @Test
    fun stepsCsvExportsAndImportsCleanly() {
        val days = listOf(StepDay("2026-12-28", 7200), StepDay("2026-12-29", 10450))
        val csv = CsvCodec.exportSteps(days)
        val parsed = CsvCodec.importStepsCsv(csv)
        assertEquals(days, parsed.days)
        assertEquals(0, parsed.failedRows)
    }

    @Test
    fun bodyweightCsvExportsSeparateFile() {
        val csv = CsvCodec.exportBodyweight(
            listOf(BodyweightEntry("2026-12-29", 74.2, 1000L)),
            WeightUnit.KG
        )
        val rows = CsvCodec.parseCsv(csv)
        assertEquals(listOf("date", "weight_kg"), rows[0])
        assertEquals(listOf("2026-12-29", "74.2"), rows[1])
    }

    @Test
    fun jsonBackupEncodesDistinctSectionsAndDropsCorruptedRows() {
        val dirtyJson = """
        {
          "format": "physical-tracker-backup",
          "version": 1,
          "gym": {
            "workouts": [
              {"id":"w1","date":"2026-12-30","name":"Push","entries":[{"exerciseId":"bench","sets":[{"weight":80.0,"reps":8,"done":true}]}]},
              {"id":"","date":"bad","name":"Broken","entries":[]}
            ],
            "bodyweight": [
              {"date":"2026-12-30","weight":75.0,"timestampMs":1000},
              {"date":"bad-date","weight":-10.0,"timestampMs":1000}
            ]
          },
          "steps": {
            "days": [
              {"date":"2026-12-30","steps":8400},
              {"date":"2026-12-29","steps":-50}
            ],
            "slots": [],
            "adjustments": []
          }
        }
        """.trimIndent()

        val result = JsonBackupCodec.decodeAndSanitize(dirtyJson)
        assertEquals(1, result.snapshot.gym.workouts.size)
        assertEquals(1, result.snapshot.gym.bodyweight.size)
        assertEquals(1, result.snapshot.steps.days.size)
        assertEquals(3, result.droppedRows)
    }

    @Test
    fun jsonBackupPreservesHourlySlotsAndAdjustmentsRoundTrip() {
        val original = BackupSnapshot(
            createdIso = "2026-12-30T10:00:00Z",
            steps = StepsBackupPayload(
                days = listOf(StepDay("2026-12-30", 1200)),
                slots = listOf(HourlySlot("2026-12-30", 9, 700), HourlySlot("2026-12-30", 10, 500)),
                adjustments = listOf(StepAdjustment("2026-12-30", 605, 50))
            )
        )
        val encoded = JsonBackupCodec.encode(original)
        val decoded = JsonBackupCodec.decodeAndSanitize(encoded)
        assertEquals(0, decoded.droppedRows)
        assertEquals(original.steps.slots, decoded.snapshot.steps.slots)
        assertEquals(original.steps.adjustments, decoded.snapshot.steps.adjustments)
    }
}
