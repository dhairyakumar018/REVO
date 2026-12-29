package com.physicaltracker.core.backup

import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.health.ExternalHealthRecord
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.ImportedWorkoutSession
import com.physicaltracker.core.steps.HourlySlot
import com.physicaltracker.core.steps.StepAdjustment
import com.physicaltracker.core.steps.StepDay
import kotlinx.serialization.Serializable

@Serializable
data class HealthConnectBackupPayload(
    val records: List<ExternalHealthRecord> = emptyList(),
    val workouts: List<ImportedWorkoutSession> = emptyList(),
    val stepDays: List<ExternalStepDaySummary> = emptyList()
)

@Serializable
data class GymBackupPayload(
    val customExercises: List<Exercise> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val bodyweight: List<BodyweightEntry> = emptyList()
)

@Serializable
data class StepsBackupPayload(
    val days: List<StepDay> = emptyList(),
    val slots: List<HourlySlot> = emptyList(),
    val adjustments: List<StepAdjustment> = emptyList()
)

@Serializable
data class BackupSnapshot(
    val format: String = FORMAT_ID,
    val version: Int = FORMAT_VERSION,
    val createdIso: String = "",
    val gym: GymBackupPayload = GymBackupPayload(),
    val steps: StepsBackupPayload = StepsBackupPayload(),
    val healthConnect: HealthConnectBackupPayload? = null
) {
    companion object {
        const val FORMAT_ID = "physical-tracker-backup"
        const val FORMAT_VERSION = 2
    }
}

data class DecodeResult(
    val snapshot: BackupSnapshot,
    val droppedRows: Int
)

data class StepCsvImportResult(
    val days: List<StepDay>,
    val failedRows: Int
)
