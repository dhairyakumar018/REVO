package com.physicaltracker.app.data

import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.RoutineSlot
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.StarterCatalogue
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object DomainMappers {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun Exercise.toEntity(localMediaUri: String? = null) = GymExerciseEntity(
        id = id,
        name = name,
        bodyPart = bodyPart,
        equipment = equipment,
        primaryMuscle = primaryMuscle,
        secondaryMusclesJson = json.encodeToString(secondaryMuscles),
        mode = mode.name,
        assisted = assisted,
        description = description,
        cuesJson = json.encodeToString(cues),
        isCustom = isCustom,
        localMediaUri = localMediaUri
    )

    fun GymExerciseEntity.toDomain() = Exercise(
        id = id,
        name = name,
        bodyPart = bodyPart,
        equipment = equipment,
        primaryMuscle = primaryMuscle,
        secondaryMuscles = runCatching { json.decodeFromString<List<String>>(secondaryMusclesJson) }.getOrDefault(emptyList()),
        mode = runCatching { SetMode.valueOf(mode) }.getOrDefault(SetMode.REPS),
        assisted = assisted,
        description = description,
        cues = runCatching { json.decodeFromString<List<String>>(cuesJson) }.getOrDefault(emptyList()),
        isCustom = isCustom
    )

    fun Routine.toEntity() = GymRoutineEntity(
        id = id,
        name = name,
        accentTag = accentTag,
        slotsJson = json.encodeToString(slots),
        defaultRestSec = defaultRestSec,
        note = note
    )

    fun GymRoutineEntity.toDomain() = Routine(
        id = id,
        name = name,
        accentTag = accentTag,
        slots = runCatching { json.decodeFromString<List<RoutineSlot>>(slotsJson) }.getOrDefault(emptyList()),
        defaultRestSec = defaultRestSec,
        note = note
    )

    fun Workout.toEntity() = GymWorkoutEntity(
        id = id,
        date = date,
        name = name,
        startMs = startMs,
        endMs = endMs,
        routineId = routineId,
        bodyweight = bodyweight,
        note = note,
        entriesJson = json.encodeToString(entries)
    )

    fun GymWorkoutEntity.toDomain() = Workout(
        id = id,
        date = date,
        name = name,
        startMs = startMs,
        endMs = endMs,
        routineId = routineId,
        bodyweight = bodyweight,
        note = note,
        entries = runCatching { json.decodeFromString<List<WorkoutEntry>>(entriesJson) }.getOrDefault(emptyList())
    )

    fun BodyweightEntry.toEntity() = GymBodyweightEntity(date, weight, timestampMs, note)
    fun GymBodyweightEntity.toDomain() = BodyweightEntry(date, weight, timestampMs, note)
}

/**
 * Seeds ONLY the clean original exercise catalogue so the user starts with a blank
 * workout history, blank step history, 0 streaks, and an empty Plan until they choose one.
 * Also safely purges unmistakably tagged legacy fake rows if upgrading from an earlier build.
 */
object SyntheticSeeder {
    suspend fun seedIfEmpty(db: AppDatabase, prefs: PreferencesRepository) {
        val gymDao = db.gymDao()

        if (gymDao.exerciseCount() == 0) {
            gymDao.upsertExercises(StarterCatalogue.exercises.map { with(DomainMappers) { it.toEntity() } })
        }

        val settings = prefs.settingsFlow.first()
        if (!settings.purgedLegacySampleData) {
            gymDao.deleteLegacySyntheticWorkouts()
            gymDao.deleteLegacySyntheticBodyweight()
            gymDao.clearLegacyDefaultSchedule()
            gymDao.deleteUnusedLegacyDefaultRoutines()
            prefs.markLegacySampleDataPurged()
        }
    }
}
