package com.physicaltracker.core.gym

import kotlinx.serialization.Serializable

@Serializable
data class EquipmentProfile(
    val id: String,
    val name: String,
    val equipment: Set<String>
) {
    companion object {
        val PRESETS: List<EquipmentProfile> = listOf(
            EquipmentProfile("full-gym", "Full Gym", setOf("Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight")),
            EquipmentProfile("home", "Home", setOf("Dumbbell", "Bodyweight")),
            EquipmentProfile("dumbbells", "Dumbbells Only", setOf("Dumbbell")),
            EquipmentProfile("bodyweight", "Bodyweight", setOf("Bodyweight"))
        )
    }
}

object ExerciseSearch {
    private val aliases: Map<String, List<String>> = mapOf(
        "rdl" to listOf("romanian deadlift", "pt-rdl-bar"),
        "ohp" to listOf("overhead press", "pt-ohp-bar"),
        "bp" to listOf("bench press", "pt-bench-bar"),
        "db" to listOf("dumbbell"),
        "bb" to listOf("barbell"),
        "pulldown" to listOf("lat pulldown"),
        "pushdown" to listOf("triceps pushdown"),
        "curl" to listOf("curl"),
        "squat" to listOf("squat"),
        "row" to listOf("row")
    )

    fun filter(
        exercises: List<Exercise>,
        query: String,
        bodyPart: String = "All",
        equipment: String = "All",
        favouritesOnly: Boolean = false,
        favouriteIds: Set<String> = emptySet(),
        allowedEquipment: Set<String> = emptySet()
    ): List<Exercise> {
        val q = query.trim().lowercase()
        val aliasTerms = if (q.isNotEmpty()) aliases[q].orEmpty() else emptyList()

        return exercises.filter { ex ->
            (!favouritesOnly || ex.id in favouriteIds) &&
                (bodyPart == "All" || ex.bodyPart.equals(bodyPart, ignoreCase = true)) &&
                (equipment == "All" || ex.equipment.equals(equipment, ignoreCase = true)) &&
                (allowedEquipment.isEmpty() || ex.equipment in allowedEquipment) &&
                (q.isEmpty() || matchesQuery(ex, q) || aliasTerms.any { matchesQuery(ex, it) })
        }
    }

    private fun matchesQuery(ex: Exercise, term: String): Boolean =
        ex.id.contains(term, ignoreCase = true) ||
            ex.name.contains(term, ignoreCase = true) ||
            ex.primaryMuscle.contains(term, ignoreCase = true) ||
            ex.bodyPart.contains(term, ignoreCase = true) ||
            ex.equipment.contains(term, ignoreCase = true) ||
            ex.secondaryMuscles.any { it.contains(term, ignoreCase = true) }
}

object ExerciseSubstitution {
    fun suggest(
        target: Exercise,
        catalogue: List<Exercise>,
        allowedEquipment: Set<String> = emptySet(),
        limit: Int = 5
    ): List<Exercise> {
        val targetPrimary = MuscleRegion.fromMuscleName(target.primaryMuscle).toSet()
        val targetSecondary = target.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }.toSet()

        return catalogue
            .filter { it.id != target.id }
            .filter { allowedEquipment.isEmpty() || it.equipment in allowedEquipment }
            .map { cand ->
                val p = MuscleRegion.fromMuscleName(cand.primaryMuscle).toSet()
                val s = cand.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }.toSet()
                var score = 0
                if (cand.bodyPart.equals(target.bodyPart, ignoreCase = true)) score += 3
                score += p.intersect(targetPrimary).size * 5
                score += s.intersect(targetSecondary).size * 2
                if (cand.mode == target.mode) score += 1
                cand to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
