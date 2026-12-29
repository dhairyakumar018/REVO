package com.physicaltracker.core.gym

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ActiveWorkoutDraft(
    val name: String,
    val routineId: String? = null,
    val startMs: Long = 0L,
    val entries: List<WorkoutEntry> = emptyList(),
    val reasons: Map<String, String> = emptyMap(),
    val selectedExerciseIdx: Int = 0
)

object DraftCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(draft: ActiveWorkoutDraft): String = json.encodeToString(draft)

    fun decode(raw: String): ActiveWorkoutDraft? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<ActiveWorkoutDraft>(raw) }.getOrNull()
    }
}
