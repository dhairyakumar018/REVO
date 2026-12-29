package com.physicaltracker.core.health

import kotlinx.serialization.Serializable

@Serializable
enum class HealthDataCategory(
    val title: String,
    val description: String,
    val isSensitive: Boolean,
    val defaultEnabled: Boolean
) {
    ACTIVITY(
        title = "Activity & Steps",
        description = "Steps, distance, active/total calories, floors, elevation, speed, wheelchair pushes.",
        isSensitive = false,
        defaultEnabled = true
    ),
    WORKOUTS(
        title = "Workouts",
        description = "Imported exercise sessions, durations, segments, laps, reps, and session metrics.",
        isSensitive = false,
        defaultEnabled = true
    ),
    HEART_RECOVERY(
        title = "Heart & Recovery",
        description = "Heart rate, resting HR, HRV, respiratory rate, blood oxygen (SpO2), VO2 max.",
        isSensitive = true,
        defaultEnabled = false
    ),
    SLEEP(
        title = "Sleep",
        description = "Sleep sessions, total duration, and stage breakdown where provided.",
        isSensitive = true,
        defaultEnabled = false
    ),
    BODY(
        title = "Body Measurements",
        description = "Weight, height, body fat, lean mass, bone mass, body water, BMR.",
        isSensitive = false,
        defaultEnabled = true
    ),
    NUTRITION_HYDRATION(
        title = "Nutrition & Hydration",
        description = "Water intake and logged nutrition totals from compatible apps.",
        isSensitive = true,
        defaultEnabled = false
    ),
    OTHER_VITALS(
        title = "Other Vitals",
        description = "Body temperature, blood pressure, and blood glucose (not medical diagnoses).",
        isSensitive = true,
        defaultEnabled = false
    )
}

@Serializable
enum class HistoricalImportRange(val label: String, val days: Int?) {
    LAST_7_DAYS("Last 7 days", 7),
    LAST_30_DAYS("Last 30 days", 30),
    LAST_90_DAYS("Last 90 days", 90),
    ALL_HISTORY("All available history", null);

    companion object {
        fun fromKey(key: String?): HistoricalImportRange =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: ALL_HISTORY
    }
}

enum class HealthConnectConnectionState {
    UNSUPPORTED,
    PROVIDER_MISSING,
    UPDATE_REQUIRED,
    DISCONNECTED,
    CONNECTED
}

enum class HealthSyncStatus {
    IDLE,
    SYNCING,
    COMPLETED,
    PARTIAL,
    ERROR
}

enum class HealthRecordProvenance(val label: String) {
    LOCAL_REVO("Recorded by REVO"),
    HEALTH_CONNECT("Imported from Health Connect"),
    EXTERNAL_APP("External fitness app"),
    RECONCILED("Reconciled from multiple sources"),
    UNAVAILABLE("Data unavailable")
}

@Serializable
data class ExternalHealthRecord(
    val externalId: String,
    val category: HealthDataCategory,
    val recordType: String,
    val dataOrigin: String,
    val startMs: Long,
    val endMs: Long,
    val zoneOffsetSec: Int? = null,
    val localDate: String,
    val valueDouble: Double? = null,
    val unit: String = "",
    val title: String = "",
    val metadataJson: String = "{}",
    val lastModifiedMs: Long = 0L,
    val importedMs: Long = 0L
)

@Serializable
data class ImportedWorkoutSession(
    val externalId: String,
    val dataOrigin: String,
    val exerciseType: Int,
    val exerciseTypeLabel: String,
    val title: String = "",
    val notes: String = "",
    val startMs: Long,
    val endMs: Long,
    val localDate: String,
    val durationMinutes: Int,
    val distanceMeters: Double? = null,
    val activeCalories: Double? = null,
    val totalCalories: Double? = null,
    val segmentsCount: Int = 0,
    val lapsCount: Int = 0,
    val repsTotal: Int? = null,
    val avgHeartRateBpm: Double? = null,
    val lastModifiedMs: Long = 0L,
    val importedMs: Long = 0L
)

@Serializable
data class StepIntervalObservation(
    val sourceId: String,
    val origin: String,
    val isLocal: Boolean,
    val startMs: Long,
    val endMs: Long,
    val localDate: String,
    val steps: Int
)

@Serializable
data class ExternalStepDaySummary(
    val date: String,
    val steps: Int,
    val dataOrigins: Set<String> = emptySet(),
    val hasConfirmedRecord: Boolean = true
)

data class ReconciledDayResult(
    val date: String,
    val finalSteps: Int?,
    val localSteps: Int?,
    val externalSteps: Int?,
    val provenance: HealthRecordProvenance,
    val usedConservativeFallback: Boolean,
    val hasConfirmedZero: Boolean,
    val dataOrigins: Set<String>
)

data class HealthImportProgress(
    val active: Boolean = false,
    val status: HealthSyncStatus = HealthSyncStatus.IDLE,
    val stage: String = "",
    val currentCategory: HealthDataCategory? = null,
    val importedCount: Int = 0,
    val deletedCount: Int = 0,
    val chunksCompleted: Int = 0,
    val totalChunks: Int = 0,
    val currentDateRangeLabel: String = "",
    val warningMessage: String? = null,
    val errorMessage: String? = null,
    val restrictedHistory: Boolean = false,
    val completedAtMs: Long = 0L
)
