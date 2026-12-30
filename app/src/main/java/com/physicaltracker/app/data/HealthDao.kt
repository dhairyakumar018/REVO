package com.physicaltracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthDao {
    @Query("SELECT * FROM hc_step_days WHERE date = :date")
    suspend fun stepsOn(date: String): HcStepDailyEntity?

    @Query("SELECT * FROM hc_records WHERE localDate = :date AND recordType IN ('DISTANCE','ACTIVE_CALORIES','DAY_DISTANCE','DAY_ACTIVE_CALORIES')")
    suspend fun widgetMetrics(date: String): List<ExternalHealthRecordEntity>

    // --- Generic health records ---
    @Query("SELECT * FROM hc_records ORDER BY localDate DESC, startMs DESC")
    fun observeAllRecords(): Flow<List<ExternalHealthRecordEntity>>

    @Query("SELECT * FROM hc_records ORDER BY localDate ASC, startMs ASC")
    suspend fun getAllRecords(): List<ExternalHealthRecordEntity>

    @Query("SELECT * FROM hc_records WHERE category = :category ORDER BY localDate DESC, startMs DESC")
    fun observeRecordsByCategory(category: String): Flow<List<ExternalHealthRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(items: List<ExternalHealthRecordEntity>)

    @Query("DELETE FROM hc_records WHERE externalId = :externalId")
    suspend fun deleteRecordById(externalId: String)

    @Query("DELETE FROM hc_records WHERE recordType = :recordType AND localDate BETWEEN :startDate AND :endDate")
    suspend fun deleteRecordsByTypeInRange(recordType: String, startDate: String, endDate: String)

    @Transaction
    suspend fun replaceDays(type: String, first: String, last: String, rows: List<ExternalHealthRecordEntity>) {
        deleteRecordsByTypeInRange(type, first, last)
        if (rows.isNotEmpty()) upsertRecords(rows)
    }

    @Query("DELETE FROM hc_records WHERE recordType = :type AND startMs >= :start AND endMs <= :end AND importedMs < :sync")
    suspend fun pruneMeasurements(type: String, start: Long, end: Long, sync: Long)

    @Query("DELETE FROM hc_workouts WHERE startMs >= :start AND endMs <= :end AND importedMs < :sync")
    suspend fun pruneSessions(start: Long, end: Long, sync: Long)

    @Query("DELETE FROM hc_records")
    suspend fun clearRecords()

    // --- Imported workout sessions (distinct from native gym_workouts) ---
    @Query("SELECT * FROM hc_workouts ORDER BY localDate DESC, startMs DESC")
    fun observeImportedWorkouts(): Flow<List<ImportedWorkoutEntity>>

    @Query("SELECT * FROM hc_workouts ORDER BY localDate ASC, startMs ASC")
    suspend fun getAllImportedWorkouts(): List<ImportedWorkoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportedWorkouts(items: List<ImportedWorkoutEntity>)

    @Query("DELETE FROM hc_workouts WHERE externalId = :externalId")
    suspend fun deleteImportedWorkoutById(externalId: String)

    @Query("DELETE FROM hc_workouts")
    suspend fun clearImportedWorkouts()

    // --- Health Connect aggregated daily steps ---
    @Query("SELECT * FROM hc_step_days ORDER BY date ASC")
    fun observeStepDays(): Flow<List<HcStepDailyEntity>>

    @Query("SELECT * FROM hc_step_days ORDER BY date ASC")
    suspend fun getAllStepDays(): List<HcStepDailyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepDays(items: List<HcStepDailyEntity>)

    @Query("DELETE FROM hc_step_days WHERE date BETWEEN :first AND :last")
    suspend fun deleteStepRange(first: String, last: String)

    @Transaction
    suspend fun replaceStepDays(first: String, last: String, rows: List<HcStepDailyEntity>) {
        deleteStepRange(first, last)
        if (rows.isNotEmpty()) upsertStepDays(rows)
    }

    @Query("DELETE FROM hc_step_days")
    suspend fun clearStepDays()

    // --- Timestamped step intervals for overlap reconciliation ---
    @Query("SELECT * FROM hc_step_intervals ORDER BY localDate ASC, startMs ASC")
    fun observeStepIntervals(): Flow<List<HcStepIntervalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepIntervals(items: List<HcStepIntervalEntity>)

    @Query("DELETE FROM hc_step_intervals WHERE externalId = :externalId")
    suspend fun deleteStepIntervalById(externalId: String)

    @Query("DELETE FROM hc_step_intervals")
    suspend fun clearStepIntervals()

    // --- Sync checkpoints & change tokens ---
    @Query("SELECT * FROM hc_sync_checkpoints")
    fun observeCheckpoints(): Flow<List<HcSyncCheckpointEntity>>

    @Query("SELECT * FROM hc_sync_checkpoints WHERE recordType = :recordType LIMIT 1")
    suspend fun getCheckpoint(recordType: String): HcSyncCheckpointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckpoint(item: HcSyncCheckpointEntity)

    @Query("DELETE FROM hc_sync_checkpoints")
    suspend fun clearCheckpoints()

    // --- Discoverable data origins ---
    @Query(
        """
        SELECT DISTINCT dataOrigin FROM hc_records
        UNION
        SELECT DISTINCT dataOrigin FROM hc_workouts
        UNION
        SELECT DISTINCT dataOrigin FROM hc_step_intervals
        """
    )
    fun observeDataOrigins(): Flow<List<String>>

    // --- Safe delete of ALL imported Health Connect data (native gym_* & step_* untouched) ---
    @Transaction
    suspend fun deleteAllImportedData() {
        clearRecords()
        clearImportedWorkouts()
        clearStepDays()
        clearStepIntervals()
        clearCheckpoints()
    }
}
