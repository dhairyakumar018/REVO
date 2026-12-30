package com.physicaltracker.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.physicaltracker.core.gym.EffortScale
import com.physicaltracker.core.gym.FreezeRule
import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.steps.DistanceUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "physical_tracker_prefs")

data class AppSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val dailyStepGoal: Int = 8_000,
    val dailyActiveMinutesGoal: Int = 60,
    val dailyActivityCaloriesGoal: Int = 350,
    val heightCm: Int = 0,
    val userWeightKg: Float = 0f,
    val stepLengthCm: Float = 0f,
    val runningCm: Float = 0f,
    val useGps: Boolean = false,
    val backgroundSteps: Boolean = true,
    val preferredActivityOrigin: String = "",
    val dayStartHour: Int = 0,
    val defaultRestSec: Int = 90,
    val autoStartRestTimer: Boolean = true,
    val effortScale: EffortScale = EffortScale.RIR,
    val oneRmFormula: OneRmFormula = OneRmFormula.EPLEY,
    val freezeRule: FreezeRule = FreezeRule.GENTLE,
    val accentKey: String = "ember",
    val themeMode: String = "dark",
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val equipmentProfileId: String = "full-gym",
    val recentExerciseIds: Set<String> = emptySet(),
    val showHealthSnapshotOnHome: Boolean = true,
    val catalogueVersion: String = "",
    val mediaQualityKey: String = "plus_240",
    val activeWorkoutDraftJson: String = "",
    val favouriteExerciseIds: Set<String> = emptySet(),
    val homeLayoutJson: String = "",
    val autoBackupFrequency: String = "off",
    val autoBackupKeepCount: Int = 3,
    val autoBackupFolderUri: String = "",
    val lastAutoBackupMs: Long = 0L,
    val hcConnected: Boolean = false,
    val hcEnabledCategories: Set<String> = setOf("ACTIVITY", "WORKOUTS", "BODY"),
    val hcImportRange: String = "ALL_HISTORY",
    val hcFreshnessMinutes: Int = 15,
    val hcLastSyncMs: Long = 0L,
    val hcLastSyncStatus: String = "IDLE",
    val hcLastSyncError: String = "",
    val hcEarliestDate: String = "",
    val hcLatestDate: String = "",
    val hcHistoryRestricted: Boolean = false,
    val seededSyntheticData: Boolean = false,
    val purgedLegacySampleData: Boolean = false,
    val currentDate: String = "",
    val todayStepsCache: Int = 0,
    val lastRawStepCounter: Int = -1,
    val lastBootElapsedMs: Long = -1L,
    val lastStepSyncMs: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val DAILY_STEP_GOAL = intPreferencesKey("daily_step_goal")
        val DAILY_ACTIVE_MINUTES_GOAL = intPreferencesKey("daily_active_minutes_goal")
        val DAILY_ACTIVITY_CALORIES_GOAL = intPreferencesKey("daily_activity_calories_goal")
        val RUNNING = floatPreferencesKey("running_cm")
        val GPS = booleanPreferencesKey("gps_opt_in")
        val ACTIVITY_ORIGIN = stringPreferencesKey("activity_origin")
        val BACKGROUND = booleanPreferencesKey("background_steps")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val USER_WEIGHT_KG = floatPreferencesKey("user_weight_kg")
        val STEP_LENGTH_CM = floatPreferencesKey("step_length_cm")
        val DAY_START_HOUR = intPreferencesKey("day_start_hour")
        val DEFAULT_REST_SEC = intPreferencesKey("default_rest_sec")
        val AUTO_START_REST_TIMER = booleanPreferencesKey("auto_start_rest_timer")
        val EFFORT_SCALE = stringPreferencesKey("effort_scale")
        val ONE_RM_FORMULA = stringPreferencesKey("one_rm_formula")
        val FREEZE_RULE = stringPreferencesKey("freeze_rule")
        val ACCENT_KEY = stringPreferencesKey("accent_key")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val EQUIPMENT_PROFILE_ID = stringPreferencesKey("equipment_profile_id")
        val RECENT_EXERCISES = stringSetPreferencesKey("recent_exercises")
        val SHOW_HEALTH_SNAPSHOT = booleanPreferencesKey("show_health_snapshot")
        val CATALOGUE_VERSION = stringPreferencesKey("catalogue_version")
        val MEDIA_QUALITY_KEY = stringPreferencesKey("media_quality_key")
        val ACTIVE_WORKOUT_DRAFT_JSON = stringPreferencesKey("active_workout_draft_json")
        val FAVOURITE_EXERCISES = stringSetPreferencesKey("favourite_exercises")
        val HOME_LAYOUT_JSON = stringPreferencesKey("home_layout_json")
        val AUTO_BACKUP_FREQ = stringPreferencesKey("auto_backup_freq")
        val AUTO_BACKUP_KEEP = intPreferencesKey("auto_backup_keep")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val LAST_AUTO_BACKUP_MS = longPreferencesKey("last_auto_backup_ms")
        val HC_CONNECTED = booleanPreferencesKey("hc_connected")
        val HC_ENABLED_CATEGORIES = stringSetPreferencesKey("hc_enabled_categories")
        val HC_IMPORT_RANGE = stringPreferencesKey("hc_import_range")
        val HC_FRESHNESS_MIN = intPreferencesKey("hc_freshness_minutes")
        val HC_LAST_SYNC_MS = longPreferencesKey("hc_last_sync_ms")
        val HC_LAST_SYNC_STATUS = stringPreferencesKey("hc_last_sync_status")
        val HC_LAST_SYNC_ERROR = stringPreferencesKey("hc_last_sync_error")
        val HC_EARLIEST_DATE = stringPreferencesKey("hc_earliest_date")
        val HC_LATEST_DATE = stringPreferencesKey("hc_latest_date")
        val HC_HISTORY_RESTRICTED = booleanPreferencesKey("hc_history_restricted")
        val SEEDED_SYNTHETIC = booleanPreferencesKey("seeded_synthetic")
        val PURGED_LEGACY_SAMPLE = booleanPreferencesKey("purged_legacy_sample_v2")
        val CURRENT_DATE = stringPreferencesKey("current_date")
        val TODAY_STEPS_CACHE = intPreferencesKey("today_steps_cache")
        val LAST_RAW_STEP_COUNTER = intPreferencesKey("last_raw_step_counter")
        val LAST_BOOT_ELAPSED_MS = longPreferencesKey("last_boot_elapsed_ms")
        val LAST_STEP_SYNC_MS = longPreferencesKey("last_step_sync_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsStore.data.map { p ->
        val height = p[Keys.HEIGHT_CM] ?: 0
        AppSettings(
            weightUnit = runCatching { WeightUnit.valueOf(p[Keys.WEIGHT_UNIT] ?: "KG") }.getOrDefault(WeightUnit.KG),
            distanceUnit = runCatching { DistanceUnit.valueOf(p[Keys.DISTANCE_UNIT] ?: "KM") }.getOrDefault(DistanceUnit.KM),
            dailyStepGoal = (p[Keys.DAILY_STEP_GOAL] ?: 8_000).coerceAtLeast(0),
            dailyActiveMinutesGoal = (p[Keys.DAILY_ACTIVE_MINUTES_GOAL] ?: 60).coerceAtLeast(0),
            dailyActivityCaloriesGoal = (p[Keys.DAILY_ACTIVITY_CALORIES_GOAL] ?: 350).coerceAtLeast(0),
            heightCm = height,
            userWeightKg = p[Keys.USER_WEIGHT_KG] ?: 0f,
            runningCm = p[Keys.RUNNING] ?: 0f,
            useGps = p[Keys.GPS] ?: false,
            backgroundSteps = p[Keys.BACKGROUND] ?: true,
            preferredActivityOrigin = p[Keys.ACTIVITY_ORIGIN].orEmpty(),
            stepLengthCm = p[Keys.STEP_LENGTH_CM] ?: (height * 0.415f),
            dayStartHour = p[Keys.DAY_START_HOUR] ?: 0,
            defaultRestSec = (p[Keys.DEFAULT_REST_SEC] ?: 90).coerceIn(15, 600),
            autoStartRestTimer = p[Keys.AUTO_START_REST_TIMER] ?: true,
            effortScale = runCatching { EffortScale.valueOf(p[Keys.EFFORT_SCALE] ?: "RIR") }.getOrDefault(EffortScale.RIR),
            oneRmFormula = runCatching { OneRmFormula.valueOf(p[Keys.ONE_RM_FORMULA] ?: "EPLEY") }.getOrDefault(OneRmFormula.EPLEY),
            freezeRule = runCatching { FreezeRule.valueOf(p[Keys.FREEZE_RULE] ?: "GENTLE") }.getOrDefault(FreezeRule.GENTLE),
            accentKey = p[Keys.ACCENT_KEY] ?: "ember",
            themeMode = p[Keys.THEME_MODE] ?: "dark",
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            equipmentProfileId = p[Keys.EQUIPMENT_PROFILE_ID] ?: "full-gym",
            recentExerciseIds = p[Keys.RECENT_EXERCISES] ?: emptySet(),
            showHealthSnapshotOnHome = p[Keys.SHOW_HEALTH_SNAPSHOT] ?: true,
            catalogueVersion = p[Keys.CATALOGUE_VERSION] ?: "",
            mediaQualityKey = p[Keys.MEDIA_QUALITY_KEY] ?: "plus_240",
            activeWorkoutDraftJson = p[Keys.ACTIVE_WORKOUT_DRAFT_JSON] ?: "",
            favouriteExerciseIds = p[Keys.FAVOURITE_EXERCISES] ?: emptySet(),
            homeLayoutJson = p[Keys.HOME_LAYOUT_JSON] ?: "",
            autoBackupFrequency = p[Keys.AUTO_BACKUP_FREQ] ?: "off",
            autoBackupKeepCount = (p[Keys.AUTO_BACKUP_KEEP] ?: 3).coerceIn(0, 5),
            autoBackupFolderUri = p[Keys.AUTO_BACKUP_FOLDER_URI] ?: "",
            lastAutoBackupMs = p[Keys.LAST_AUTO_BACKUP_MS] ?: 0L,
            hcConnected = p[Keys.HC_CONNECTED] ?: false,
            hcEnabledCategories = p[Keys.HC_ENABLED_CATEGORIES] ?: setOf("ACTIVITY", "WORKOUTS", "BODY"),
            hcImportRange = p[Keys.HC_IMPORT_RANGE] ?: "ALL_HISTORY",
            hcFreshnessMinutes = (p[Keys.HC_FRESHNESS_MIN] ?: 15).coerceIn(5, 1440),
            hcLastSyncMs = p[Keys.HC_LAST_SYNC_MS] ?: 0L,
            hcLastSyncStatus = p[Keys.HC_LAST_SYNC_STATUS] ?: "IDLE",
            hcLastSyncError = p[Keys.HC_LAST_SYNC_ERROR] ?: "",
            hcEarliestDate = p[Keys.HC_EARLIEST_DATE] ?: "",
            hcLatestDate = p[Keys.HC_LATEST_DATE] ?: "",
            hcHistoryRestricted = p[Keys.HC_HISTORY_RESTRICTED] ?: false,
            seededSyntheticData = p[Keys.SEEDED_SYNTHETIC] ?: false,
            purgedLegacySampleData = p[Keys.PURGED_LEGACY_SAMPLE] ?: false,
            currentDate = p[Keys.CURRENT_DATE] ?: "",
            todayStepsCache = p[Keys.TODAY_STEPS_CACHE] ?: 0,
            lastRawStepCounter = p[Keys.LAST_RAW_STEP_COUNTER] ?: -1,
            lastBootElapsedMs = p[Keys.LAST_BOOT_ELAPSED_MS] ?: -1L,
            lastStepSyncMs = p[Keys.LAST_STEP_SYNC_MS] ?: 0L
        )
    }

    suspend fun setWeightUnit(unit: WeightUnit) = context.settingsStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    suspend fun setDistanceUnit(unit: DistanceUnit) = context.settingsStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    suspend fun setDailyStepGoal(goal: Int) = context.settingsStore.edit { it[Keys.DAILY_STEP_GOAL] = goal.coerceAtLeast(0) }
    suspend fun setDailyActiveMinutesGoal(goal: Int) = context.settingsStore.edit { it[Keys.DAILY_ACTIVE_MINUTES_GOAL] = goal.coerceAtLeast(0) }
    suspend fun setDailyActivityCaloriesGoal(goal: Int) = context.settingsStore.edit { it[Keys.DAILY_ACTIVITY_CALORIES_GOAL] = goal.coerceAtLeast(0) }
    suspend fun selectActivityOrigin(origin: String) = context.settingsStore.edit { it[Keys.ACTIVITY_ORIGIN] = origin }

    suspend fun motionProfile(height: Int, kg: Float, walk: Float, run: Float, gps: Boolean, background: Boolean) {
        context.settingsStore.edit {
            if (height in 120..230) it[Keys.HEIGHT_CM] = height else it.remove(Keys.HEIGHT_CM)
            if (kg in 25f..300f) it[Keys.USER_WEIGHT_KG] = kg else it.remove(Keys.USER_WEIGHT_KG)
            if (walk in 20f..200f) it[Keys.STEP_LENGTH_CM] = walk else it.remove(Keys.STEP_LENGTH_CM)
            if (run in 30f..300f) it[Keys.RUNNING] = run else it.remove(Keys.RUNNING)
            it[Keys.GPS] = gps
            it[Keys.BACKGROUND] = background
        }
    }

    suspend fun setHeightCm(heightCm: Int) = context.settingsStore.edit {
        val h = heightCm.coerceIn(120, 230)
        it[Keys.HEIGHT_CM] = h
        it[Keys.STEP_LENGTH_CM] = h * 0.415f
    }
    suspend fun setUserWeightKg(weightKg: Float) = context.settingsStore.edit { it[Keys.USER_WEIGHT_KG] = weightKg.coerceIn(25f, 300f) }
    suspend fun setStepLengthCm(cm: Float) = context.settingsStore.edit { it[Keys.STEP_LENGTH_CM] = cm.coerceIn(30f, 130f) }
    suspend fun setDayStartHour(hour: Int) = context.settingsStore.edit { it[Keys.DAY_START_HOUR] = hour }
    suspend fun setDefaultRestSec(sec: Int) = context.settingsStore.edit { it[Keys.DEFAULT_REST_SEC] = sec.coerceIn(15, 600) }
    suspend fun setAutoStartRestTimer(enabled: Boolean) = context.settingsStore.edit { it[Keys.AUTO_START_REST_TIMER] = enabled }
    suspend fun setEffortScale(scale: EffortScale) = context.settingsStore.edit { it[Keys.EFFORT_SCALE] = scale.name }
    suspend fun setOneRmFormula(formula: OneRmFormula) = context.settingsStore.edit { it[Keys.ONE_RM_FORMULA] = formula.name }
    suspend fun setFreezeRule(rule: FreezeRule) = context.settingsStore.edit { it[Keys.FREEZE_RULE] = rule.name }
    suspend fun setAccentKey(key: String) = context.settingsStore.edit { it[Keys.ACCENT_KEY] = key }
    suspend fun setThemeMode(mode: String) = context.settingsStore.edit { it[Keys.THEME_MODE] = mode }
    suspend fun setReducedMotion(enabled: Boolean) = context.settingsStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    suspend fun setHapticsEnabled(enabled: Boolean) = context.settingsStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    suspend fun setOnboardingCompleted(done: Boolean) = context.settingsStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    suspend fun setEquipmentProfileId(id: String) = context.settingsStore.edit { it[Keys.EQUIPMENT_PROFILE_ID] = id }
    suspend fun setShowHealthSnapshotOnHome(show: Boolean) = context.settingsStore.edit { it[Keys.SHOW_HEALTH_SNAPSHOT] = show }
    suspend fun setCatalogueVersion(version: String) = context.settingsStore.edit { it[Keys.CATALOGUE_VERSION] = version }
    suspend fun setMediaQualityKey(key: String) = context.settingsStore.edit { it[Keys.MEDIA_QUALITY_KEY] = key }
    suspend fun recordRecentExercise(exerciseId: String) = context.settingsStore.edit { prefs ->
        val updated = (listOf(exerciseId) + (prefs[Keys.RECENT_EXERCISES] ?: emptySet()).filterNot { it == exerciseId }).take(12).toSet()
        prefs[Keys.RECENT_EXERCISES] = updated
    }
    suspend fun saveActiveWorkoutDraftJson(json: String) = context.settingsStore.edit {
        if (json.isBlank()) it.remove(Keys.ACTIVE_WORKOUT_DRAFT_JSON)
        else it[Keys.ACTIVE_WORKOUT_DRAFT_JSON] = json
    }
    suspend fun toggleFavouriteExercise(exerciseId: String) = context.settingsStore.edit { prefs ->
        val cur = prefs[Keys.FAVOURITE_EXERCISES] ?: emptySet()
        prefs[Keys.FAVOURITE_EXERCISES] = if (cur.contains(exerciseId)) cur - exerciseId else cur + exerciseId
    }
    suspend fun setHomeLayoutJson(json: String) = context.settingsStore.edit { it[Keys.HOME_LAYOUT_JSON] = json }
    suspend fun setAutoBackupFrequency(freq: String) = context.settingsStore.edit { it[Keys.AUTO_BACKUP_FREQ] = freq }
    suspend fun setAutoBackupKeepCount(count: Int) = context.settingsStore.edit { it[Keys.AUTO_BACKUP_KEEP] = count.coerceIn(0, 5) }
    suspend fun setAutoBackupFolderUri(uri: String) = context.settingsStore.edit { it[Keys.AUTO_BACKUP_FOLDER_URI] = uri }
    suspend fun setLastAutoBackupMs(ms: Long) = context.settingsStore.edit { it[Keys.LAST_AUTO_BACKUP_MS] = ms }
    suspend fun setHcConnected(connected: Boolean) = context.settingsStore.edit { it[Keys.HC_CONNECTED] = connected }
    suspend fun setHcEnabledCategories(cats: Set<String>) = context.settingsStore.edit { it[Keys.HC_ENABLED_CATEGORIES] = cats }
    suspend fun setHcImportRange(range: String) = context.settingsStore.edit { it[Keys.HC_IMPORT_RANGE] = range }
    suspend fun setHcSyncMetadata(
        lastSyncMs: Long,
        status: String,
        error: String,
        earliestDate: String? = null,
        latestDate: String? = null,
        historyRestricted: Boolean? = null
    ) = context.settingsStore.edit {
        it[Keys.HC_LAST_SYNC_MS] = lastSyncMs
        it[Keys.HC_LAST_SYNC_STATUS] = status
        it[Keys.HC_LAST_SYNC_ERROR] = error
        if (earliestDate != null) it[Keys.HC_EARLIEST_DATE] = earliestDate
        if (latestDate != null) it[Keys.HC_LATEST_DATE] = latestDate
        if (historyRestricted != null) it[Keys.HC_HISTORY_RESTRICTED] = historyRestricted
    }
    suspend fun clearHcMetadataOnDelete() = context.settingsStore.edit {
        it[Keys.HC_LAST_SYNC_MS] = 0L
        it[Keys.HC_LAST_SYNC_STATUS] = "IDLE"
        it[Keys.HC_LAST_SYNC_ERROR] = ""
        it[Keys.HC_EARLIEST_DATE] = ""
        it[Keys.HC_LATEST_DATE] = ""
        it[Keys.HC_HISTORY_RESTRICTED] = false
    }
    suspend fun markSeeded() = context.settingsStore.edit { it[Keys.SEEDED_SYNTHETIC] = true }
    suspend fun markLegacySampleDataPurged() = context.settingsStore.edit { it[Keys.PURGED_LEGACY_SAMPLE] = true }

    suspend fun saveStepBaseline(
        date: String,
        steps: Int,
        rawCounter: Int,
        bootElapsedMs: Long,
        syncMs: Long
    ) = context.settingsStore.edit {
        it[Keys.CURRENT_DATE] = date
        it[Keys.TODAY_STEPS_CACHE] = steps.coerceAtLeast(0)
        it[Keys.LAST_RAW_STEP_COUNTER] = rawCounter
        it[Keys.LAST_BOOT_ELAPSED_MS] = bootElapsedMs
        it[Keys.LAST_STEP_SYNC_MS] = syncMs
    }

    suspend fun updateManualSteps(date: String, steps: Int, syncMs: Long) = context.settingsStore.edit {
        it[Keys.CURRENT_DATE] = date
        it[Keys.TODAY_STEPS_CACHE] = steps.coerceAtLeast(0)
        it[Keys.LAST_STEP_SYNC_MS] = syncMs
    }

    suspend fun resetStepBaselineOnBoot() = context.settingsStore.edit {
        it[Keys.LAST_RAW_STEP_COUNTER] = -1
        it[Keys.LAST_BOOT_ELAPSED_MS] = -1L
    }
}
