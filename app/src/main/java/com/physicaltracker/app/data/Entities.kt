package com.physicaltracker.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// === GYM DOMAIN TABLES (strictly segregated from step_* tables) ===

@Entity(
    tableName = "gym_exercises",
    indices = [
        Index(value = ["bodyPart"]),
        Index(value = ["equipment"]),
        Index(value = ["category"]),
        Index(value = ["name"])
    ]
)
data class GymExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bodyPart: String,
    val equipment: String,
    val primaryMuscle: String,
    val secondaryMusclesJson: String,
    val mode: String,
    val assisted: Boolean,
    val description: String,
    val cuesJson: String,
    val isCustom: Boolean,
    val localMediaUri: String? = null,
    val category: String = "strength",
    val upstreamId: String? = null,
    val sourceLicense: String = "AGPL-3.0-or-later",
    val textSource: String = "revo",
    val trackType: String = "REPS",
    val personalNote: String = ""
)

@Entity(tableName = "exercise_collections")
data class ExerciseCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val exerciseIdsJson: String,
    val createdMs: Long
)

@Entity(tableName = "gym_routines")
data class GymRoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accentTag: String,
    val slotsJson: String,
    val defaultRestSec: Int,
    val note: String
)

@Entity(tableName = "gym_schedule")
data class GymScheduleEntity(
    @PrimaryKey val dayOfWeek: Int, // 1=Mon..7=Sun
    val routineId: String
)

@Entity(
    tableName = "gym_workouts",
    indices = [Index(value = ["date"])]
)
data class GymWorkoutEntity(
    @PrimaryKey val id: String,
    val date: String,
    val name: String,
    val startMs: Long,
    val endMs: Long,
    val routineId: String?,
    val bodyweight: Double?,
    val note: String,
    val entriesJson: String
)

@Entity(tableName = "gym_bodyweight")
data class GymBodyweightEntity(
    @PrimaryKey val date: String,
    val weight: Double,
    val timestampMs: Long,
    val note: String
)

// === STEP DOMAIN TABLES (strictly segregated from gym_* tables) ===

@Entity(tableName = "step_daily")
data class StepDailyEntity(
    @PrimaryKey val date: String,
    val steps: Int
)

@Entity(
    tableName = "step_hourly_slots",
    primaryKeys = ["date", "slot"]
)
data class StepHourlySlotEntity(
    val date: String,
    val slot: Int,
    val steps: Int
)

@Entity(
    tableName = "step_adjustments",
    indices = [Index(value = ["date"])]
)
data class StepAdjustmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val minuteOfDay: Int,
    val delta: Int
)
