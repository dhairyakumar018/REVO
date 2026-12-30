package com.physicaltracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    @Query("SELECT * FROM gym_exercises ORDER BY name ASC")
    fun observeExercises(): Flow<List<GymExerciseEntity>>

    @Query("SELECT COUNT(*) FROM gym_exercises WHERE id GLOB 'og-*' AND isCustom = 0")
    suspend fun importedExerciseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(items: List<GymExerciseEntity>)

    /** Inserts catalogue rows without overwriting existing user media URIs, personal notes, or custom edits. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesIgnore(items: List<GymExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(item: GymExerciseEntity)

    @Query("UPDATE gym_exercises SET localMediaUri = :uri WHERE id = :id")
    suspend fun updateExerciseMedia(id: String, uri: String?)

    @Query("UPDATE gym_exercises SET personalNote = :note WHERE id = :id")
    suspend fun updateExercisePersonalNote(id: String, note: String)

    @Query("UPDATE gym_exercises SET localMediaUri = NULL")
    suspend fun clearAllExerciseLocalMedia()

    @Query("SELECT * FROM exercise_collections ORDER BY name ASC")
    fun observeCollections(): Flow<List<ExerciseCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(item: ExerciseCollectionEntity)

    @Query("DELETE FROM exercise_collections WHERE id = :id")
    suspend fun deleteCollection(id: String)

    @Query("DELETE FROM gym_workouts WHERE id IN ('syn-w1','syn-w2','syn-w3') OR note = 'Synthetic sample session'")
    suspend fun deleteLegacySyntheticWorkouts()

    @Query("DELETE FROM gym_bodyweight WHERE note = 'Synthetic'")
    suspend fun deleteLegacySyntheticBodyweight()

    @Query("DELETE FROM gym_schedule WHERE routineId IN ('tpl-push','tpl-pull','tpl-legs')")
    suspend fun clearLegacyDefaultSchedule()

    @Query("DELETE FROM gym_routines WHERE id IN ('tpl-push','tpl-pull','tpl-legs') AND id NOT IN (SELECT DISTINCT routineId FROM gym_workouts WHERE routineId IS NOT NULL)")
    suspend fun deleteUnusedLegacyDefaultRoutines()

    @Query("SELECT * FROM gym_routines ORDER BY name ASC")
    fun observeRoutines(): Flow<List<GymRoutineEntity>>

    @Query("SELECT COUNT(*) FROM gym_routines")
    suspend fun routineCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(item: GymRoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutines(items: List<GymRoutineEntity>)

    @Query("DELETE FROM gym_routines WHERE id = :id")
    suspend fun deleteRoutine(id: String)

    @Query("SELECT * FROM gym_schedule ORDER BY dayOfWeek ASC")
    fun observeSchedule(): Flow<List<GymScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(item: GymScheduleEntity)

    @Query("DELETE FROM gym_schedule WHERE dayOfWeek = :day")
    suspend fun clearScheduleDay(day: Int)

    @Query("DELETE FROM gym_schedule")
    suspend fun clearAllSchedule()

    @Query("SELECT * FROM gym_workouts ORDER BY date DESC, startMs DESC")
    fun observeWorkouts(): Flow<List<GymWorkoutEntity>>

    @Query("SELECT * FROM gym_workouts WHERE startMs < :until AND endMs > :since")
    suspend fun timedWorkouts(since: Long, until: Long): List<GymWorkoutEntity>

    @Query("SELECT * FROM gym_workouts ORDER BY date ASC, startMs ASC")
    suspend fun getAllWorkouts(): List<GymWorkoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkout(item: GymWorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(items: List<GymWorkoutEntity>)

    @Query("DELETE FROM gym_workouts WHERE id = :id")
    suspend fun deleteWorkout(id: String)

    @Query("SELECT * FROM gym_bodyweight ORDER BY date DESC")
    fun observeBodyweight(): Flow<List<GymBodyweightEntity>>

    @Query("SELECT * FROM gym_bodyweight ORDER BY date ASC")
    suspend fun getAllBodyweight(): List<GymBodyweightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBodyweight(item: GymBodyweightEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBodyweights(items: List<GymBodyweightEntity>)

    @Query("DELETE FROM gym_bodyweight WHERE date = :date")
    suspend fun deleteBodyweight(date: String)

    @Query("DELETE FROM gym_workouts")
    suspend fun clearWorkouts()

    @Query("DELETE FROM gym_bodyweight")
    suspend fun clearBodyweight()
}

@Dao
interface StepDao {
    @Query("SELECT * FROM step_daily ORDER BY date ASC")
    fun observeAllDays(): Flow<List<StepDailyEntity>>

    @Query("SELECT * FROM step_daily ORDER BY date ASC")
    suspend fun getAllDays(): List<StepDailyEntity>

    @Query("SELECT * FROM step_daily WHERE date = :date LIMIT 1")
    suspend fun getDay(date: String): StepDailyEntity?

    @Query("SELECT steps FROM step_daily WHERE date = :date LIMIT 1")
    fun observeStepsForDate(date: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(item: StepDailyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(items: List<StepDailyEntity>)

    @Query("DELETE FROM step_daily")
    suspend fun clearDays()

    @Query("SELECT * FROM step_hourly_slots WHERE date = :date ORDER BY slot ASC")
    fun observeSlotsForDate(date: String): Flow<List<StepHourlySlotEntity>>

    @Query("SELECT * FROM step_hourly_slots WHERE date = :date ORDER BY slot ASC")
    suspend fun getSlotsForDate(date: String): List<StepHourlySlotEntity>

    @Query("SELECT * FROM step_hourly_slots ORDER BY date ASC, slot ASC")
    fun observeAllSlots(): Flow<List<StepHourlySlotEntity>>

    @Query("SELECT * FROM step_hourly_slots ORDER BY date ASC, slot ASC")
    suspend fun getAllSlots(): List<StepHourlySlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(items: List<StepHourlySlotEntity>)

    @Query("DELETE FROM step_hourly_slots")
    suspend fun clearSlots()

    @Query("SELECT * FROM step_adjustments ORDER BY date ASC, id ASC")
    suspend fun getAllAdjustments(): List<StepAdjustmentEntity>

    @Insert
    suspend fun insertAdjustment(item: StepAdjustmentEntity)

    @Insert
    suspend fun insertAdjustments(items: List<StepAdjustmentEntity>)

    @Query("DELETE FROM step_adjustments")
    suspend fun clearAdjustments()
}
