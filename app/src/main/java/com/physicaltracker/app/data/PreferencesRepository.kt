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
    val heightCm: Int = 175,
    val userWeightKg: Float = 72f,
    val stepLengthCm: Float = 72.6f,
    val dayStartHour: Int = 0,
    val defaultRestSec: Int = 90,
    val autoStartRestTimer: Boolean = true,
    val effortScale: EffortScale = EffortScale.RIR,
    val oneRmFormula: OneRmFormula = OneRmFormula.EPLEY,
    val freezeRule: FreezeRule = FreezeRule.GENTLE,
    val accentKey: String = "lime",
    val themeMode: String = "dark",
    val activeWorkoutDraftJson: String = "",
    val favouriteExerciseIds: Set<String> = emptySet(),
    val homeLayoutJson: String = "",
    val autoBackupFrequency: String = "off",
    val autoBackupKeepCount: Int = 3,
    val autoBackupFolderUri: String = "",
    val lastAutoBackupMs: Long = 0L,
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
        val ACTIVE_WORKOUT_DRAFT_JSON = stringPreferencesKey("active_workout_draft_json")
        val FAVOURITE_EXERCISES = stringSetPreferencesKey("favourite_exercises")
        val HOME_LAYOUT_JSON = stringPreferencesKey("home_layout_json")
        val AUTO_BACKUP_FREQ = stringPreferencesKey("auto_backup_freq")
        val AUTO_BACKUP_KEEP = intPreferencesKey("auto_backup_keep")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val LAST_AUTO_BACKUP_MS = longPreferencesKey("last_auto_backup_ms")
        val SEEDED_SYNTHETIC = booleanPreferencesKey("seeded_synthetic")
        val PURGED_LEGACY_SAMPLE = booleanPreferencesKey("purged_legacy_sample_v2")
        val CURRENT_DATE = stringPreferencesKey("current_date")
        val TODAY_STEPS_CACHE = intPreferencesKey("today_steps_cache")
        val LAST_RAW_STEP_COUNTER = intPreferencesKey("last_raw_step_counter")
        val LAST_BOOT_ELAPSED_MS = longPreferencesKey("last_boot_elapsed_ms")
        val LAST_STEP_SYNC_MS = longPreferencesKey("last_step_sync_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsStore.data.map { p ->
        val height = p[Keys.HEIGHT_CM] ?: 175
        AppSettings(
            weightUnit = runCatching { WeightUnit.valueOf(p[Keys.WEIGHT_UNIT] ?: "KG") }.getOrDefault(WeightUnit.KG),
            distanceUnit = runCatching { DistanceUnit.valueOf(p[Keys.DISTANCE_UNIT] ?: "KM") }.getOrDefault(DistanceUnit.KM),
            dailyStepGoal = (p[Keys.DAILY_STEP_GOAL] ?: 8_000).coerceAtLeast(0),
            dailyActiveMinutesGoal = (p[Keys.DAILY_ACTIVE_MINUTES_GOAL] ?: 60).coerceAtLeast(0),
            dailyActivityCaloriesGoal = (p[Keys.DAILY_ACTIVITY_CALORIES_GOAL] ?: 350).coerceAtLeast(0),
            heightCm = height,
            userWeightKg = p[Keys.USER_WEIGHT_KG] ?: 72f,
            stepLengthCm = p[Keys.STEP_LENGTH_CM] ?: (height * 0.415f),
            dayStartHour = p[Keys.DAY_START_HOUR] ?: 0,
            defaultRestSec = (p[Keys.DEFAULT_REST_SEC] ?: 90).coerceIn(15, 600),
            autoStartRestTimer = p[Keys.AUTO_START_REST_TIMER] ?: true,
            effortScale = runCatching { EffortScale.valueOf(p[Keys.EFFORT_SCALE] ?: "RIR") }.getOrDefault(EffortScale.RIR),
            oneRmFormula = runCatching { OneRmFormula.valueOf(p[Keys.ONE_RM_FORMULA] ?: "EPLEY") }.getOrDefault(OneRmFormula.EPLEY),
            freezeRule = runCatching { FreezeRule.valueOf(p[Keys.FREEZE_RULE] ?: "GENTLE") }.getOrDefault(FreezeRule.GENTLE),
            accentKey = p[Keys.ACCENT_KEY] ?: "lime",
            themeMode = p[Keys.THEME_MODE] ?: "dark",
            activeWorkoutDraftJson = p[Keys.ACTIVE_WORKOUT_DRAFT_JSON] ?: "",
            favouriteExerciseIds = p[Keys.FAVOURITE_EXERCISES] ?: emptySet(),
            homeLayoutJson = p[Keys.HOME_LAYOUT_JSON] ?: "",
            autoBackupFrequency = p[Keys.AUTO_BACKUP_FREQ] ?: "off",
            autoBackupKeepCount = (p[Keys.AUTO_BACKUP_KEEP] ?: 3).coerceIn(0, 5),
            autoBackupFolderUri = p[Keys.AUTO_BACKUP_FOLDER_URI] ?: "",
            lastAutoBackupMs = p[Keys.LAST_AUTO_BACKUP_MS] ?: 0L,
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
