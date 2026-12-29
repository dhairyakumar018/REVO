package com.physicaltracker.core.gym

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class BestSet(
    val estimated1Rm: Double,
    val weight: Double,
    val reps: Int
)

object OneRmCalculator {
    const val REP_CAP = 12
    const val WEIGHTED_REP_CAP = 15

    // RTS %1RM map indexed by effective reps - 1 (1..15)
    private val RIR_PCT = doubleArrayOf(
        100.0, 95.5, 92.2, 89.2, 86.3, 83.7, 81.1, 78.6, 76.2, 73.9,
        71.7, 69.5, 67.5, 65.5, 63.6
    )

    private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0

    private fun formulaValue(formula: OneRmFormula, w: Double, r: Double): Double = when (formula) {
        OneRmFormula.EPLEY -> w * (1.0 + r / 30.0)
        OneRmFormula.BRZYCKI -> w * 36.0 / (37.0 - r)
        OneRmFormula.LOMBARDI -> w * r.pow(0.1)
        OneRmFormula.OCONNER -> w * (1.0 + r / 40.0)
        OneRmFormula.MAYHEW -> (w * 100.0) / (52.2 + 41.9 * exp(-0.055 * r))
        OneRmFormula.WATHAN -> (w * 100.0) / (48.8 + 53.8 * exp(-0.075 * r))
        OneRmFormula.LANDER -> (w * 100.0) / (101.3 - 2.67123 * r)
        OneRmFormula.WEIGHTED -> weightedEstimate(w, r)
    }

    private fun rirEstimate(w: Double, effectiveReps: Double): Double {
        val idx = (effectiveReps.roundToInt() - 1).coerceIn(0, RIR_PCT.lastIndex)
        return (w * 100.0) / RIR_PCT[idx]
    }

    fun weightedEstimate(w: Double, effectiveReps: Double): Double {
        val entries = listOf(
            formulaValue(OneRmFormula.EPLEY, w, effectiveReps) to (0.95 * if (effectiveReps <= 6) 1.0 else max(0.4, 1.0 - (effectiveReps - 6) * 0.12)),
            formulaValue(OneRmFormula.BRZYCKI, w, effectiveReps) to (1.10 * if (effectiveReps <= 8) 1.0 else max(0.3, 1.0 - (effectiveReps - 8) * 0.18)),
            formulaValue(OneRmFormula.LOMBARDI, w, effectiveReps) to (0.85 * if (effectiveReps <= 5) 1.0 else max(0.4, 1.0 - (effectiveReps - 5) * 0.10)),
            formulaValue(OneRmFormula.OCONNER, w, effectiveReps) to (0.90 * if (effectiveReps <= 6) 1.0 else max(0.4, 1.0 - (effectiveReps - 6) * 0.12)),
            formulaValue(OneRmFormula.MAYHEW, w, effectiveReps) to (0.95 * if (effectiveReps <= 8) 1.0 else max(0.5, 1.0 - (effectiveReps - 8) * 0.10)),
            formulaValue(OneRmFormula.WATHAN, w, effectiveReps) to (0.90 * if (effectiveReps <= 7) 1.0 else max(0.4, 1.0 - (effectiveReps - 7) * 0.12)),
            formulaValue(OneRmFormula.LANDER, w, effectiveReps) to (0.85 * if (effectiveReps <= 7) 1.0 else max(0.35, 1.0 - (effectiveReps - 7) * 0.15)),
            rirEstimate(w, effectiveReps) to (1.00 * if (effectiveReps <= 10) 1.0 else max(0.4, 1.0 - (effectiveReps - 10) * 0.15))
        )
        val total = entries.sumOf { (v, wt) -> v * wt }
        val wSum = entries.sumOf { it.second }
        return total / wSum
    }

    fun estimate1RM(
        weight: Double,
        reps: Double,
        formula: OneRmFormula = OneRmFormula.EPLEY,
        rir: Double? = null
    ): Double? {
        if (!weight.isFinite() || !reps.isFinite()) return null
        if (weight <= 0.0 || reps < 1.0) return null

        val validRir = rir != null && rir.isFinite() && rir >= 0.0
        if (reps == 1.0 && (!validRir || rir == 0.0)) {
            return round1(weight)
        }

        if (formula == OneRmFormula.WEIGHTED) {
            val effectiveReps = if (validRir) reps + rir!! else reps
            if (effectiveReps > WEIGHTED_REP_CAP) return null
            val est = weightedEstimate(weight, effectiveReps)
            return if (est.isFinite() && est > 0.0) round1(est) else null
        }

        if (reps > REP_CAP) return null
        val roundedReps = reps.roundToInt().toDouble()
        val est = if (roundedReps <= 1.0) weight else formulaValue(formula, weight, roundedReps)
        return if (est.isFinite() && est > 0.0) round1(est) else null
    }

    fun bestSetOf(entry: WorkoutEntry, formula: OneRmFormula = OneRmFormula.EPLEY): BestSet? {
        if (entry.assisted || entry.mode != SetMode.REPS) return null
        var best: BestSet? = null
        for (set in entry.sets) {
            if (!set.done || set.phase != SetPhase.WORK) continue
            val w = set.weight ?: continue
            val r = set.reps ?: continue
            val est = estimate1RM(w, r.toDouble(), formula, set.rir) ?: continue
            if (best == null || est > best.estimated1Rm) {
                best = BestSet(est, w, r)
            }
        }
        return best
    }

    fun e1rmSeries(
        workouts: List<Workout>,
        exerciseId: String,
        formula: OneRmFormula = OneRmFormula.EPLEY
    ): List<Pair<String, Double>> {
        return workouts
            .sortedBy { it.date }
            .mapNotNull { w ->
                val best = w.entries
                    .filter { it.exerciseId == exerciseId }
                    .mapNotNull { bestSetOf(it, formula) }
                    .maxByOrNull { it.estimated1Rm }
                best?.let { w.date to it.estimated1Rm }
            }
    }
}
