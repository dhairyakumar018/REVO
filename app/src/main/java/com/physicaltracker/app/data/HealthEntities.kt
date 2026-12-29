package com.physicaltracker.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// === HEALTH CONNECT IMPORTED TABLES (strictly segregated from native gym_* & local step_* tables) ===

@Entity(
    tableName = "hc_records",
    indices = [
        Index(value = ["category", "localDate"]),
        Index(value = ["recordType", "localDate"]),
        Index(value = ["dataOrigin"])
    ]
)
data class ExternalHealthRecordEntity(
    @PrimaryKey val externalId: String,
    val category: String,
    val recordType: String,
    val dataOrigin: String,
    val startMs: Long,
    val endMs: Long,
    val zoneOffsetSec: Int?,
    val localDate: String,
    val valueDouble: Double?,
    val unit: String,
    val title: String,
    val metadataJson: String,
    val lastModifiedMs: Long,
    val importedMs: Long
)

@Entity(
    tableName = "hc_workouts",
    indices = [
        Index(value = ["localDate"]),
        Index(value = ["dataOrigin"])
    ]
)
data class ImportedWorkoutEntity(
    @PrimaryKey val externalId: String,
    val dataOrigin: String,
    val exerciseType: Int,
    val exerciseTypeLabel: String,
    val title: String,
    val notes: String,
    val startMs: Long,
    val endMs: Long,
    val localDate: String,
    val durationMinutes: Int,
    val distanceMeters: Double?,
    val activeCalories: Double?,
    val totalCalories: Double?,
    val segmentsCount: Int,
    val lapsCount: Int,
    val repsTotal: Int?,
    val avgHeartRateBpm: Double?,
    val lastModifiedMs: Long,
    val importedMs: Long
)

@Entity(tableName = "hc_step_days")
data class HcStepDailyEntity(
    @PrimaryKey val date: String,
    val steps: Int,
    val dataOriginsJson: String,
    val hasConfirmedRecord: Boolean,
    val lastSyncedMs: Long
)

@Entity(
    tableName = "hc_step_intervals",
    indices = [
        Index(value = ["localDate"]),
        Index(value = ["dataOrigin"])
    ]
)
data class HcStepIntervalEntity(
    @PrimaryKey val externalId: String,
    val dataOrigin: String,
    val startMs: Long,
    val endMs: Long,
    val localDate: String,
    val steps: Int,
    val lastModifiedMs: Long
)

@Entity(tableName = "hc_sync_checkpoints")
data class HcSyncCheckpointEntity(
    @PrimaryKey val recordType: String,
    val changeToken: String?,
    val lastSyncedMs: Long,
    val earliestImportedDate: String?,
    val latestImportedDate: String?,
    val lastStatus: String,
    val lastError: String?
)
