package com.physicaltracker.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GymExerciseEntity::class,
        GymRoutineEntity::class,
        GymScheduleEntity::class,
        GymWorkoutEntity::class,
        GymBodyweightEntity::class,
        StepDailyEntity::class,
        StepHourlySlotEntity::class,
        StepAdjustmentEntity::class,
        ExternalHealthRecordEntity::class,
        ImportedWorkoutEntity::class,
        HcStepDailyEntity::class,
        HcStepIntervalEntity::class,
        HcSyncCheckpointEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao
    abstract fun stepDao(): StepDao
    abstract fun healthDao(): HealthDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE gym_exercises ADD COLUMN localMediaUri TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hc_records` (
                        `externalId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `recordType` TEXT NOT NULL,
                        `dataOrigin` TEXT NOT NULL,
                        `startMs` INTEGER NOT NULL,
                        `endMs` INTEGER NOT NULL,
                        `zoneOffsetSec` INTEGER,
                        `localDate` TEXT NOT NULL,
                        `valueDouble` REAL,
                        `unit` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `metadataJson` TEXT NOT NULL,
                        `lastModifiedMs` INTEGER NOT NULL,
                        `importedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`externalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_records_category_localDate` ON `hc_records` (`category`, `localDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_records_recordType_localDate` ON `hc_records` (`recordType`, `localDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_records_dataOrigin` ON `hc_records` (`dataOrigin`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hc_workouts` (
                        `externalId` TEXT NOT NULL,
                        `dataOrigin` TEXT NOT NULL,
                        `exerciseType` INTEGER NOT NULL,
                        `exerciseTypeLabel` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `startMs` INTEGER NOT NULL,
                        `endMs` INTEGER NOT NULL,
                        `localDate` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `distanceMeters` REAL,
                        `activeCalories` REAL,
                        `totalCalories` REAL,
                        `segmentsCount` INTEGER NOT NULL,
                        `lapsCount` INTEGER NOT NULL,
                        `repsTotal` INTEGER,
                        `avgHeartRateBpm` REAL,
                        `lastModifiedMs` INTEGER NOT NULL,
                        `importedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`externalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_workouts_localDate` ON `hc_workouts` (`localDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_workouts_dataOrigin` ON `hc_workouts` (`dataOrigin`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hc_step_days` (
                        `date` TEXT NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `dataOriginsJson` TEXT NOT NULL,
                        `hasConfirmedRecord` INTEGER NOT NULL,
                        `lastSyncedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hc_step_intervals` (
                        `externalId` TEXT NOT NULL,
                        `dataOrigin` TEXT NOT NULL,
                        `startMs` INTEGER NOT NULL,
                        `endMs` INTEGER NOT NULL,
                        `localDate` TEXT NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `lastModifiedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`externalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_step_intervals_localDate` ON `hc_step_intervals` (`localDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hc_step_intervals_dataOrigin` ON `hc_step_intervals` (`dataOrigin`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hc_sync_checkpoints` (
                        `recordType` TEXT NOT NULL,
                        `changeToken` TEXT,
                        `lastSyncedMs` INTEGER NOT NULL,
                        `earliestImportedDate` TEXT,
                        `latestImportedDate` TEXT,
                        `lastStatus` TEXT NOT NULL,
                        `lastError` TEXT,
                        PRIMARY KEY(`recordType`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "physical_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
