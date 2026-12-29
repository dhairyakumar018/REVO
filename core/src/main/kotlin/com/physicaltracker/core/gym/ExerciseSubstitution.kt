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
            EquipmentProfile("full-gym", "Full Gym", setOf("Barbell", "Dumbbell", "Cable", "Machine", "Smith Machine", "Bodyweight", "Kettlebell", "Resistance Band", "Plate", "Suspension", "Weighted", "Stability Ball", "Medicine Ball", "Ab Wheel", "Cardio Machine")),
            EquipmentProfile("home", "Home Gym", setOf("Dumbbell", "Bodyweight", "Resistance Band", "Kettlebell", "Ab Wheel", "Stability Ball")),
            EquipmentProfile("hotel", "Hotel Gym", setOf("Dumbbell", "Bodyweight", "Cable", "Cardio Machine")),
            EquipmentProfile("dumbbells", "Dumbbells Only", setOf("Dumbbell")),
            EquipmentProfile("bodyweight", "Bodyweight", setOf("Bodyweight"))
        )

        fun byId(id: String): EquipmentProfile =
            PRESETS.firstOrNull { it.id == id } ?: PRESETS.first()
    }
}

enum class ExerciseSort(val label: String) {
    RELEVANCE("Relevance"),
    ALPHABETICAL("A–Z"),
    RECENT("Recent"),
    FREQUENT("Most used")
}

object ExerciseSearch {
    private val aliases: Map<String, List<String>> = mapOf(
        "rdl" to listOf("romanian deadlift", "pt-rdl-bar"),
        "ohp" to listOf("overhead press", "pt-ohp-bar"),
        "bp" to listOf("bench press", "pt-bench-bar"),
        "db" to listOf("dumbbell"),
        "bb" to listOf("barbell"),
        "kb" to listOf("kettlebell"),
        "pulldown" to listOf("lat pulldown"),
        "pushdown" to listOf("triceps pushdown"),
        "curl" to listOf("curl"),
        "squat" to listOf("squat"),
        "row" to listOf("row"),
        "bss" to listOf("bulgarian split squat")
    )

    fun filter(
        exercises: List<Exercise>,
        query: String,
        bodyPart: String = "All",
        equipment: String = "All",
        category: String = "All",
        favouritesOnly: Boolean = false,
        customOnly: Boolean = false,
        downloadedOnly: Boolean = false,
        favouriteIds: Set<String> = emptySet(),
        mediaIds: Set<String> = emptySet(),
        allowedEquipment: Set<String> = emptySet(),
        sort: ExerciseSort = ExerciseSort.ALPHABETICAL,
        recentIds: List<String> = emptyList(),
        usageCounts: Map<String, Int> = emptyMap()
    ): List<Exercise> {
        val q = query.trim().lowercase()
        val aliasTerms = if (q.isNotEmpty()) aliases[q].orEmpty() else emptyList()

        val matches = exercises.filter { ex ->
            (!favouritesOnly || ex.id in favouriteIds) &&
                (!customOnly || ex.isCustom) &&
                (!downloadedOnly || ex.id in mediaIds) &&
                (bodyPart == "All" || ex.bodyPart.equals(bodyPart, ignoreCase = true)) &&
                (equipment == "All" || ex.equipment.equals(equipment, ignoreCase = true)) &&
                (category == "All" || ex.category.equals(category, ignoreCase = true)) &&
                (allowedEquipment.isEmpty() || ex.equipment in allowedEquipment) &&
                (q.isEmpty() || matchesQuery(ex, q) || aliasTerms.any { matchesQuery(ex, it) })
        }

        val recentRank = recentIds.withIndex().associate { (i, id) -> id to i }
        return when (sort) {
            ExerciseSort.ALPHABETICAL -> matches.sortedBy { it.name.lowercase() }
            ExerciseSort.RECENT -> matches.sortedWith(
                compareBy<Exercise> { recentRank[it.id] ?: Int.MAX_VALUE }.thenBy { it.name.lowercase() }
            )
            ExerciseSort.FREQUENT -> matches.sortedWith(
                compareByDescending<Exercise> { usageCounts[it.id] ?: 0 }.thenBy { it.name.lowercase() }
            )
            ExerciseSort.RELEVANCE -> if (q.isEmpty()) matches.sortedBy { it.name.lowercase() } else {
                matches.sortedWith(
                    compareByDescending<Exercise> { score(it, q, aliasTerms) }.thenBy { it.name.lowercase() }
                )
            }
        }
    }

    private fun score(ex: Exercise, q: String, aliases: List<String>): Int = when {
        ex.name.lowercase() == q -> 100
        ex.name.lowercase().startsWith(q) -> 80
        aliases.any { ex.id.contains(it, ignoreCase = true) || ex.name.contains(it, ignoreCase = true) } -> 75
        ex.name.lowercase().contains(q) -> 60
        ex.primaryMuscle.lowercase().contains(q) -> 40
        else -> 20
    }

    private fun matchesQuery(ex: Exercise, term: String): Boolean =
        ex.id.contains(term, ignoreCase = true) ||
            ex.name.contains(term, ignoreCase = true) ||
            ex.primaryMuscle.contains(term, ignoreCase = true) ||
            ex.bodyPart.contains(term, ignoreCase = true) ||
            ex.equipment.contains(term, ignoreCase = true) ||
            ex.category.contains(term, ignoreCase = true) ||
            ex.secondaryMuscles.any { it.contains(term, ignoreCase = true) }
}

data class SubstitutionSuggestion(
    val exercise: Exercise,
    val score: Int,
    val reason: String
)

object ExerciseSubstitution {
    fun suggestRanked(
        target: Exercise,
        catalogue: List<Exercise>,
        allowedEquipment: Set<String> = emptySet(),
        limit: Int = 6
    ): List<SubstitutionSuggestion> {
        val targetPrimary = MuscleRegion.fromMuscleName(target.primaryMuscle).toSet()
        val targetSecondary = target.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }.toSet()

        return catalogue
            .asSequence()
            .filter { it.id != target.id }
            .filter { allowedEquipment.isEmpty() || it.equipment in allowedEquipment }
            .mapNotNull { cand ->
                val p = MuscleRegion.fromMuscleName(cand.primaryMuscle).toSet()
                val s = cand.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }.toSet()
                val primaryHits = p.intersect(targetPrimary).size
                val secondaryHits = s.intersect(targetSecondary).size
                var score = 0
                if (cand.bodyPart.equals(target.bodyPart, ignoreCase = true)) score += 3
                score += primaryHits * 5
                score += secondaryHits * 2
                if (cand.mode == target.mode) score += 2
                if (cand.category.equals(target.category, ignoreCase = true)) score += 1
                if (score < 5) return@mapNotNull null

                val reason = buildString {
                    if (primaryHits > 0) append("Same primary (${cand.primaryMuscle})")
                    else append("Same area (${cand.bodyPart})")
                    if (cand.equipment != target.equipment) append(" · uses ${cand.equipment}")
                    else append(" · same equipment")
                }
                SubstitutionSuggestion(cand, score, reason)
            }
            .sortedByDescending { it.score }
            .take(limit)
            .toList()
    }

    fun suggest(
        target: Exercise,
        catalogue: List<Exercise>,
        allowedEquipment: Set<String> = emptySet(),
        limit: Int = 5
    ): List<Exercise> = suggestRanked(target, catalogue, allowedEquipment, limit).map { it.exercise }
}

data class ExerciseComparisonRow(
    val label: String,
    val values: List<String>
)

object ExerciseComparison {
    fun buildRows(exercises: List<Exercise>): List<ExerciseComparisonRow> {
        if (exercises.isEmpty()) return emptyList()
        return listOf(
            ExerciseComparisonRow("Primary muscle", exercises.map { it.primaryMuscle }),
            ExerciseComparisonRow("Secondary", exercises.map { it.secondaryMuscles.ifEmpty { listOf("None") }.joinToString(", ") }),
            ExerciseComparisonRow("Equipment", exercises.map { it.equipment }),
            ExerciseComparisonRow("Category", exercises.map { it.category.replaceFirstChar { c -> c.uppercase() } }),
            ExerciseComparisonRow("Tracking", exercises.map { if (it.assisted) "Assisted reps" else it.mode.name.lowercase().replaceFirstChar { c -> c.uppercase() } }),
            ExerciseComparisonRow("Steps", exercises.map { if (it.cues.isEmpty()) "No cues" else "${it.cues.size} cues" })
        )
    }
}
