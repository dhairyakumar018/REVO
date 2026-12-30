package com.physicaltracker.app.data

import androidx.room.*
import com.physicaltracker.core.motion.Mode
import com.physicaltracker.core.motion.Span
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "motion")
data class MotionRow(
    @PrimaryKey val id: String,
    val session: String,
    val kind: String,
    val start: Long,
    val end: Long,
    val steps: Int?,
    val meters: Double?,
    val state: String,
    val route: String = ""
) {
    val mode get() = Mode.valueOf(kind)
    fun span() = Span(id,start,end,mode,steps,meters,when {
        session.isEmpty() -> "REVO Motion"
        meters != null -> "GPS"
        else -> "Timed"
    })
}

@Dao
interface MotionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(row: MotionRow)

    @Query("SELECT * FROM motion WHERE state = 'done' ORDER BY start DESC")
    fun history(): Flow<List<MotionRow>>

    @Query("SELECT * FROM motion WHERE state != 'done' ORDER BY start")
    suspend fun draft(): List<MotionRow>

    @Query("SELECT * FROM motion WHERE state = 'done' AND start < :until AND end > :since")
    suspend fun range(since: Long, until: Long): List<MotionRow>

    @Query("UPDATE motion SET state = 'done' WHERE session = :key AND session != ''")
    suspend fun finish(key: String)

    @Query("DELETE FROM motion WHERE session = :key AND session != ''")
    suspend fun cancel(key: String)

    @Query("DELETE FROM motion WHERE session = ''")
    suspend fun clearDetected()
}
