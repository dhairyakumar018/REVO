package com.physicaltracker.core.gym

/**
 * Conservative, editable progressive overload suggestions calculated strictly from
 * previous logged working sets. Never automatically modifies logged weights.
 */
data class OverloadSuggestion(
    val message: String,
    val basis: String
)

object ProgressiveOverload {
    fun suggest(
        exercise: Exercise,
        workouts: List<Workout>,
        unit: WeightUnit
    ): OverloadSuggestion? {
        if (exercise.mode != SetMode.REPS) return null
        val prev = PersonalRecords.previousPerformanceFor(exercise.id, workouts) ?: return null
        val doneWork = prev.sets.filter { it.done && it.phase == SetPhase.WORK && (it.reps ?: 0) > 0 }
        if (doneWork.isEmpty()) return null

        val avgWeight = doneWork.mapNotNull { it.weight }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
        val minReps = doneWork.minOf { it.reps ?: 0 }
        val maxReps = doneWork.maxOf { it.reps ?: 0 }
        val inc = if (unit == WeightUnit.LB) 5.0 else 2.5

        return if (avgWeight <= 0.0) {
            OverloadSuggestion(
                message = "Suggestion: try ${maxReps + 1} reps on your first set (or keep $maxReps with cleaner form).",
                basis = "Based on ${doneWork.size} completed set${if (doneWork.size == 1) "" else "s"} last session"
            )
        } else if (minReps == maxReps && maxReps >= 10 && !exercise.assisted) {
            val nextLoad = WarmUpCalculator.roundToIncrement(avgWeight + inc, unit)
            OverloadSuggestion(
                message = "Suggestion: consider $nextLoad ${unit.label} × ${maxReps - 2}–$maxReps reps, or repeat $avgWeight ${unit.label}.",
                basis = "All ${doneWork.size} sets hit $maxReps reps at ~${"%.1f".format(avgWeight)} ${unit.label}"
            )
        } else {
            OverloadSuggestion(
                message = "Suggestion: repeat ${"%.1f".format(avgWeight)} ${unit.label} and aim for +1 rep where form stays solid.",
                basis = "Last session range: $minReps–$maxReps reps"
            )
        }
    }
}
