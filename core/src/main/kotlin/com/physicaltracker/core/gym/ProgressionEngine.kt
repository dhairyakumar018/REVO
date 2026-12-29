package com.physicaltracker.core.gym

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

data class Prescription(
    val weight: Double,
    val reps: Int,
    val sets: Int,
    val seconds: Int? = null,
    val reason: String,
    val isDeload: Boolean = false
)

object ProgressionEngine {
    const val DEFAULT_DELOAD_FACTOR = 0.9
    private const val LINEAR_DELOAD_AFTER = 3

    fun snapWeight(value: Double, step: Double): Double {
        if (step <= 0.0) return (value * 10.0).roundToLong() / 10.0
        val places = stepPlaces(step)
        val scale = 10.0.pow(places)
        return (Math.round(value / step) * step * scale).roundToLong() / scale
    }

    private fun stepPlaces(step: Double): Int {
        val text = step.toString()
        val dot = text.indexOf('.')
        return if (dot < 0 || text.contains('E', ignoreCase = true)) 1
        else (text.length - dot - 1).coerceIn(1, 3)
    }

    fun deloadTo(current: Double, step: Double, factor: Double = DEFAULT_DELOAD_FACTOR): Double {
        var next = snapWeight(current * factor, step)
        if (next >= current) next = snapWeight(current - step, step)
        return max(step, next)
    }

    private fun formatNum(v: Double): String =
        if (abs(v - v.roundToLong()) < 1e-6) v.roundToLong().toString() else v.toString()

    fun nextPrescription(
        slot: RoutineSlot,
        history: List<Workout>,
        unit: WeightUnit
    ): Prescription {
        val step = if (slot.increment > 0.0) slot.increment else if (unit == WeightUnit.LB) 5.0 else 2.5
        if (slot.policy == ProgPolicy.OFF || slot.assisted) {
            return Prescription(
                weight = slot.weight,
                reps = slot.reps,
                sets = slot.sets,
                seconds = slot.seconds,
                reason = if (slot.assisted) "Assisted lift — lower assistance manually as you progress."
                else "Manual target."
            )
        }

        val relevant = history
            .sortedBy { it.date }
            .mapNotNull { w ->
                val entry = w.entries.firstOrNull { it.exerciseId == slot.exerciseId }
                entry?.let { w.date to it }
            }

        if (relevant.isEmpty()) {
            return Prescription(
                weight = slot.weight,
                reps = slot.reps,
                sets = slot.sets,
                seconds = slot.seconds,
                reason = "Starting target from your plan."
            )
        }

        val (_, lastEntry) = relevant.last()
        val workSets = lastEntry.sets.filter { it.phase == SetPhase.WORK }
        val performed = workSets.filter { it.done }

        if (slot.mode == SetMode.TIME || slot.policy == ProgPolicy.TIME) {
            val targetSec = slot.seconds ?: 30
            val hitAll = performed.size >= slot.sets && performed.all { (it.seconds ?: 0) >= targetSec }
            val nextSec = if (hitAll) targetSec + 5 else targetSec
            return Prescription(
                weight = slot.weight,
                reps = 0,
                sets = slot.sets,
                seconds = nextSec,
                reason = if (hitAll) "Held all sets for ${targetSec}s. Adding 5s." else "Hold ${targetSec}s across ${slot.sets} sets."
            )
        }

        val lastWeight = performed.maxOfOrNull { it.weight ?: slot.weight } ?: slot.weight
        val unitLabel = unit.label

        return when (slot.policy) {
            ProgPolicy.LINEAR -> {
                val hitAll = performed.size >= slot.sets && performed.all { (it.reps ?: 0) >= slot.reps }
                if (hitAll) {
                    val nextW = snapWeight(lastWeight + step, step)
                    Prescription(nextW, slot.reps, slot.sets, reason = "Every rep last time. Next: ${formatNum(nextW)} $unitLabel.")
                } else {
                    val tailMisses = relevant.takeLast(LINEAR_DELOAD_AFTER).count { (_, e) ->
                        val ws = e.sets.filter { it.phase == SetPhase.WORK && it.done }
                        ws.size < slot.sets || ws.any { (it.reps ?: 0) < slot.reps }
                    }
                    if (relevant.size >= LINEAR_DELOAD_AFTER && tailMisses >= LINEAR_DELOAD_AFTER) {
                        val deloadW = deloadTo(lastWeight, step)
                        Prescription(
                            weight = deloadW,
                            reps = slot.reps,
                            sets = slot.sets,
                            reason = "Missed target $LINEAR_DELOAD_AFTER× in a row. Deload to ${formatNum(deloadW)} $unitLabel.",
                            isDeload = true
                        )
                    } else {
                        Prescription(
                            weight = lastWeight,
                            reps = slot.reps,
                            sets = slot.sets,
                            reason = "Missed reps last time. Stay at ${formatNum(lastWeight)} $unitLabel."
                        )
                    }
                }
            }

            ProgPolicy.GREYSKULL -> {
                val amrapReps = performed.lastOrNull()?.reps ?: 0
                val straightHit = performed.size >= slot.sets && performed.dropLast(1).all { (it.reps ?: 0) >= slot.reps }
                if (straightHit && amrapReps >= slot.reps) {
                    val doubled = amrapReps >= slot.reps * 2
                    val bump = if (doubled) step * 2 else step
                    val nextW = snapWeight(lastWeight + bump, step)
                    Prescription(
                        weight = nextW,
                        reps = slot.reps,
                        sets = slot.sets,
                        reason = if (doubled) "Doubled final set reps. Jumping +${formatNum(bump)} $unitLabel to ${formatNum(nextW)} $unitLabel."
                        else "Beat final set target. Adding +${formatNum(bump)} $unitLabel to ${formatNum(nextW)} $unitLabel."
                    )
                } else {
                    val resetW = deloadTo(lastWeight, step)
                    Prescription(
                        weight = resetW,
                        reps = slot.reps,
                        sets = slot.sets,
                        reason = "Final set below target. Reset 10% to ${formatNum(resetW)} $unitLabel.",
                        isDeload = true
                    )
                }
            }

            ProgPolicy.DOUBLE, ProgPolicy.STEADY -> {
                val top = slot.reps
                val bottom = (slot.repsMin ?: (top - 4)).coerceIn(1, top)
                val minDoneReps = performed.minOfOrNull { it.reps ?: 0 } ?: 0
                val hitTopAll = performed.size >= slot.sets && performed.all { (it.reps ?: 0) >= top }
                when {
                    hitTopAll -> {
                        val nextW = snapWeight(lastWeight + step, step)
                        Prescription(
                            weight = nextW,
                            reps = bottom,
                            sets = slot.sets,
                            reason = "Hit $top reps across all sets. Add load to ${formatNum(nextW)} $unitLabel × $bottom."
                        )
                    }
                    performed.size >= slot.sets && minDoneReps >= bottom -> {
                        val nextReps = (minDoneReps + 1).coerceAtMost(top)
                        Prescription(
                            weight = lastWeight,
                            reps = nextReps,
                            sets = slot.sets,
                            reason = "Climb reps at ${formatNum(lastWeight)} $unitLabel: aim for $nextReps."
                        )
                    }
                    else -> Prescription(
                        weight = lastWeight,
                        reps = bottom,
                        sets = slot.sets,
                        reason = "Build back up to $bottom reps at ${formatNum(lastWeight)} $unitLabel."
                    )
                }
            }

            ProgPolicy.OFF, ProgPolicy.TIME -> Prescription(slot.weight, slot.reps, slot.sets, slot.seconds, "Manual target.")
        }
    }
}
