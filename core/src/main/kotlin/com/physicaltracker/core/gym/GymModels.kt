package com.physicaltracker.core.gym

import kotlinx.serialization.Serializable

@Serializable
enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb")
}

@Serializable
enum class SetPhase {
    WORK,
    WARMUP
}

@Serializable
enum class SetMode {
    REPS,
    TIME,
    CARDIO
}

@Serializable
enum class EffortScale {
    NONE,
    RIR,
    RPE
}

@Serializable
enum class ProgPolicy(val displayName: String) {
    OFF("No auto progression"),
    LINEAR("Linear progression"),
    GREYSKULL("Greyskull LP"),
    DOUBLE("Double progression"),
    STEADY("Steady double"),
    TIME("Add time")
}

@Serializable
enum class FreezeRule(val maxFreezes: Int) {
    OFF(0),
    GENTLE(1),
    GENEROUS(2)
}

@Serializable
enum class OneRmFormula(val displayName: String) {
    EPLEY("Epley"),
    BRZYCKI("Brzycki"),
    LOMBARDI("Lombardi"),
    OCONNER("O'Conner"),
    MAYHEW("Mayhew"),
    WATHAN("Wathan"),
    LANDER("Lander"),
    WEIGHTED("Weighted ensemble")
}

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val bodyPart: String,
    val equipment: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String> = emptyList(),
    val mode: SetMode = SetMode.REPS,
    val assisted: Boolean = false,
    val description: String = "",
    val cues: List<String> = emptyList(),
    val isCustom: Boolean = false,
    val category: String = "strength",
    val upstreamId: String? = null,
    val sourceLicense: String = "AGPL-3.0-or-later",
    val textSource: String = "revo",
    val trackType: String = "REPS",
    val personalNote: String = ""
)

@Serializable
data class RoutineSlot(
    val exerciseId: String,
    val exerciseName: String = exerciseId,
    val sets: Int = 3,
    val reps: Int = 8,
    val repsMin: Int? = null,
    val seconds: Int? = null,
    val weight: Double = 0.0,
    val increment: Double = 2.5,
    val restSec: Int = 90,
    val mode: SetMode = SetMode.REPS,
    val policy: ProgPolicy = ProgPolicy.LINEAR,
    val assisted: Boolean = false,
    val note: String = ""
)

@Serializable
data class Routine(
    val id: String,
    val name: String,
    val accentTag: String = "strength",
    val slots: List<RoutineSlot> = emptyList(),
    val defaultRestSec: Int = 90,
    val note: String = ""
)

@Serializable
data class SetRow(
    val weight: Double? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val done: Boolean = false,
    val phase: SetPhase = SetPhase.WORK,
    val failure: Boolean = false,
    val rir: Double? = null,
    val rpe: Double? = null,
    val note: String = ""
)

@Serializable
data class WorkoutEntry(
    val exerciseId: String,
    val exerciseName: String = exerciseId,
    val mode: SetMode = SetMode.REPS,
    val assisted: Boolean = false,
    val sets: List<SetRow> = emptyList(),
    val note: String = ""
)

@Serializable
data class Workout(
    val id: String,
    val date: String,
    val name: String,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val routineId: String? = null,
    val bodyweight: Double? = null,
    val note: String = "",
    val entries: List<WorkoutEntry> = emptyList()
) {
    fun completedVolume(): Double =
        entries.sumOf { entry ->
            if (entry.assisted || entry.mode != SetMode.REPS) 0.0
            else entry.sets
                .filter { it.done && it.phase == SetPhase.WORK }
                .sumOf { (it.weight ?: 0.0).coerceAtLeast(0.0) * (it.reps ?: 0).coerceAtLeast(0) }
        }
}

@Serializable
data class BodyweightEntry(
    val date: String,
    val weight: Double,
    val timestampMs: Long = 0L,
    val note: String = ""
)
