package com.physicaltracker.core.gym

import java.util.UUID

enum class ExperienceLevel(val label: String, val setsPerExercise: Int, val defaultRestSec: Int) {
    BEGINNER("Beginner", setsPerExercise = 3, defaultRestSec = 90),
    INTERMEDIATE("Intermediate", setsPerExercise = 3, defaultRestSec = 90),
    EXPERIENCED("Experienced", setsPerExercise = 4, defaultRestSec = 120)
}

data class SmartWorkoutRequest(
    val name: String,
    val targetRegions: Set<MuscleRegion>,
    val availableEquipment: Set<String>,
    val durationMinutes: Int = 45,
    val experience: ExperienceLevel = ExperienceLevel.INTERMEDIATE,
    val maxExercises: Int = 5
)

data class SmartWorkoutProposal(
    val routine: Routine,
    val estimatedMinutes: Int,
    val rationale: String,
    val missingTargets: List<MuscleRegion>
)

/**
 * Local, deterministic rule-based workout builder using the user's real exercise catalogue.
 * Requires zero network or external AI APIs; output is always reviewed before saving.
 */
object SmartWorkoutBuilder {

    fun build(
        request: SmartWorkoutRequest,
        catalogue: List<Exercise>
    ): SmartWorkoutProposal {
        val equipmentFiltered = if (request.availableEquipment.isEmpty()) catalogue
        else catalogue.filter { it.equipment in request.availableEquipment }

        val targets = request.targetRegions.ifEmpty {
            setOf(MuscleRegion.CHEST, MuscleRegion.LATS, MuscleRegion.QUADS, MuscleRegion.ABS)
        }
        val limit = request.maxExercises.coerceIn(1, 10)
        val setsTarget = when {
            request.durationMinutes <= 25 -> 2
            request.durationMinutes >= 65 -> (request.experience.setsPerExercise + 1).coerceAtMost(5)
            else -> request.experience.setsPerExercise
        }

        val scored = equipmentFiltered.map { ex ->
            val primary = MuscleRegion.fromMuscleName(ex.primaryMuscle).ifEmpty {
                MuscleRegion.fromMuscleName(ex.bodyPart)
            }
            val secondary = ex.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }
            val primaryHits = primary.count { it in targets }
            val secondaryHits = secondary.count { it in targets }
            val score = primaryHits * 3 + secondaryHits
            ex to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }

        val chosen = mutableListOf<Exercise>()
        val covered = mutableSetOf<MuscleRegion>()

        // First pass: pick one best primary exercise per requested target region
        for (region in targets) {
            if (chosen.size >= limit) break
            val candidate = scored.firstOrNull { (ex, _) ->
                ex !in chosen && region in MuscleRegion.fromMuscleName(ex.primaryMuscle)
            }?.first
            if (candidate != null) {
                chosen.add(candidate)
                covered.addAll(MuscleRegion.fromMuscleName(candidate.primaryMuscle))
                covered.addAll(candidate.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) })
            }
        }

        // Second pass: fill remaining slots with highest-scoring exercises matching target regions
        for ((ex, _) in scored) {
            if (chosen.size >= limit) break
            if (ex !in chosen) {
                chosen.add(ex)
                covered.addAll(MuscleRegion.fromMuscleName(ex.primaryMuscle))
            }
        }

        val slots = chosen.map { ex ->
            val isCompound = ex.secondaryMuscles.size >= 2
            val reps = when {
                ex.mode == SetMode.TIME -> 45
                isCompound && request.experience == ExperienceLevel.EXPERIENCED -> 8
                isCompound -> 10
                else -> 12
            }
            RoutineSlot(
                exerciseId = ex.id,
                exerciseName = ex.name,
                sets = setsTarget,
                reps = if (ex.mode == SetMode.TIME) 0 else reps,
                seconds = if (ex.mode == SetMode.TIME) reps else null,
                weight = 0.0,
                increment = if (ex.equipment == "Dumbbell") 2.0 else 2.5,
                restSec = if (isCompound) request.experience.defaultRestSec else (request.experience.defaultRestSec - 15).coerceAtLeast(45),
                mode = ex.mode,
                policy = if (ex.mode == SetMode.TIME) ProgPolicy.TIME else ProgPolicy.DOUBLE,
                assisted = ex.assisted
            )
        }

        val routine = Routine(
            id = "smart-${UUID.randomUUID().toString().take(8)}",
            name = request.name.ifBlank { "Custom Session" },
            accentTag = "smart",
            slots = slots,
            defaultRestSec = request.experience.defaultRestSec,
            note = "Built locally from your selected targets and equipment."
        )

        val estMin = WarmUpCalculator.estimateDurationMinutes(routine)
        val missing = targets.filterNot { it in covered }
        val rationale = buildString {
            append("Selected ${slots.size} exercise${if (slots.size == 1) "" else "s"} ")
            append("($setsTarget sets each, ~$estMin min est.) matching your equipment.")
            if (missing.isNotEmpty()) {
                append(" No matching equipment found for: ${missing.joinToString { it.label }}.")
            }
        }
        return SmartWorkoutProposal(routine, estMin, rationale, missing)
    }
}
