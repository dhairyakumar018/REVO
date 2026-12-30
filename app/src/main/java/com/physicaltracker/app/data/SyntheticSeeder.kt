package com.physicaltracker.app.data

import android.content.Context
import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.RoutineSlot
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.StarterCatalogue
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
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
        localMediaUri = localMediaUri,
        category = category,
        upstreamId = upstreamId,
        sourceLicense = sourceLicense,
        textSource = textSource,
        trackType = trackType,
        personalNote = personalNote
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
        isCustom = isCustom,
        category = category,
        upstreamId = upstreamId,
        sourceLicense = sourceLicense,
        textSource = textSource,
        trackType = trackType,
        personalNote = personalNote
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

@Serializable
private data class CompactCatalogueRow(
    val id: String,
    val u: String,
    val n: String,
    val bp: String,
    val eq: String,
    val pm: String,
    val sm: List<String> = emptyList(),
    val cat: String = "strength",
    val m: String = "REPS",
    val tr: String = "REPS",
    val a: Boolean = false,
    val d: String = "",
    val c: List<String> = emptyList(),
    val ts: String = "opengym",
    val lic: String = "AGPL-3.0-or-later"
)

@Serializable
private data class CatalogueManifestAsset(
    val catalogueVersion: String,
    val importedCanonicalExercises: Int = 0
)

/**
 * Seeds REVO's 24 original starter exercises AND lazily imports all 5,632 canonical openGym
 * text exercises from `assets/catalogue/revo_exercises.json` using `OnConflictStrategy.IGNORE`
 * so existing user exercises, media URIs, personal notes, routines, and workouts are NEVER overwritten.
 */
object SyntheticSeeder {
    private val json = DomainMappers.json

    suspend fun seedIfEmpty(db: AppDatabase, prefs: PreferencesRepository) {
        val gymDao = db.gymDao()
        gymDao.insertExercisesIgnore(StarterCatalogue.exercises.map { with(DomainMappers) { it.toEntity() } })

        val settings = prefs.settingsFlow.first()
        if (!settings.purgedLegacySampleData) {
            gymDao.deleteLegacySyntheticWorkouts()
            gymDao.deleteLegacySyntheticBodyweight()
            gymDao.clearLegacyDefaultSchedule()
            gymDao.deleteUnusedLegacyDefaultRoutines()
            prefs.markLegacySampleDataPurged()
        }
    }

    suspend fun seedFullCatalogueIfNeeded(
        context: Context,
        db: AppDatabase,
        prefs: PreferencesRepository
    ) = withContext(Dispatchers.IO) {
        seedIfEmpty(db, prefs)

        val manifestText = runCatching {
            context.assets.open("catalogue/catalogue_manifest.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext
        val manifest = runCatching { json.decodeFromString<CatalogueManifestAsset>(manifestText) }.getOrNull()
            ?: return@withContext

        val currentVersion = prefs.settingsFlow.first().catalogueVersion
        val existingCount = db.gymDao().importedExerciseCount()
        if (currentVersion == manifest.catalogueVersion && existingCount >= manifest.importedCanonicalExercises) {
            return@withContext
        }

        val payload = runCatching {
            context.assets.open("catalogue/revo_exercises.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext
        val rows = runCatching { json.decodeFromString<List<CompactCatalogueRow>>(payload) }.getOrNull()
            ?: return@withContext

        val gymDao = db.gymDao()
        rows.chunked(500).forEach { chunk ->
            val entities = chunk.map { r ->
                GymExerciseEntity(
                    id = r.id,
                    name = r.n,
                    bodyPart = r.bp,
                    equipment = r.eq,
                    primaryMuscle = r.pm,
                    secondaryMusclesJson = json.encodeToString(r.sm),
                    mode = r.m,
                    assisted = r.a,
                    description = r.d,
                    cuesJson = json.encodeToString(r.c),
                    isCustom = false,
                    localMediaUri = null,
                    category = r.cat,
                    upstreamId = r.u,
                    sourceLicense = r.lic,
                    textSource = r.ts,
                    trackType = r.tr,
                    personalNote = ""
                )
            }
            gymDao.insertExercisesIgnore(entities)
        }
        prefs.setCatalogueVersion(manifest.catalogueVersion)
    }
}
