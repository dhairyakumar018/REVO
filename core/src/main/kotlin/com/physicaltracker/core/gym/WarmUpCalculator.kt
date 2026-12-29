package com.physicaltracker.core.gym

import kotlin.math.roundToInt

data class WarmUpSet(
    val label: String,
    val weight: Double,
    val reps: Int,
    val percentOfWorking: Int
)

data class PercentageLoadRow(
    val percent: Int,
    val weight: Double,
    val typicalReps: String
)

/**
 * Offline strength utility calculators (warm-up suggestions, %1RM load table, routine duration estimate).
 * All results are practical estimates / suggestions only.
 */
object WarmUpCalculator {

    fun roundToIncrement(weight: Double, unit: WeightUnit): Double {
        val inc = if (unit == WeightUnit.LB) 5.0 else 2.5
        return ((weight / inc).roundToInt() * inc).coerceAtLeast(0.0)
    }

    fun generate(
        workingWeight: Double,
        barWeight: Double = 20.0,
        unit: WeightUnit = WeightUnit.KG
    ): List<WarmUpSet> {
        if (!workingWeight.isFinite() || workingWeight <= 0.0) return emptyList()
        val bar = barWeight.coerceAtLeast(0.0)
        if (workingWeight <= bar) {
            return listOf(WarmUpSet("Prep", workingWeight, 8, 100))
        }
        val candidates = listOf(
            Triple("Bar", bar, 10),
            Triple("50%", roundToIncrement(workingWeight * 0.50, unit).coerceAtLeast(bar), 6),
            Triple("70%", roundToIncrement(workingWeight * 0.70, unit).coerceAtLeast(bar), 4),
            Triple("85%", roundToIncrement(workingWeight * 0.85, unit).coerceAtLeast(bar), 2)
        )
        return candidates
            .filter { it.second < workingWeight }
            .distinctBy { it.second }
            .map { (label, w, reps) ->
                WarmUpSet(
                    label = label,
                    weight = w,
                    reps = reps,
                    percentOfWorking = ((w / workingWeight) * 100.0).roundToInt()
                )
            }
    }

    fun percentageTable(oneRm: Double, unit: WeightUnit = WeightUnit.KG): List<PercentageLoadRow> {
        if (!oneRm.isFinite() || oneRm <= 0.0) return emptyList()
        val rows = listOf(
            100 to "1",
            95 to "2",
            90 to "3–4",
            85 to "5–6",
            80 to "6–8",
            75 to "8–10",
            70 to "10–12",
            65 to "12–15",
            60 to "15+"
        )
        return rows.map { (pct, reps) ->
            PercentageLoadRow(
                percent = pct,
                weight = roundToIncrement(oneRm * (pct / 100.0), unit),
                typicalReps = reps
            )
        }
    }

    fun estimateDurationMinutes(routine: Routine, avgSetSeconds: Int = 40): Int {
        if (routine.slots.isEmpty()) return 0
        val totalSeconds = routine.slots.sumOf { slot ->
            val sets = slot.sets.coerceAtLeast(1)
            val workSec = if (slot.mode == SetMode.TIME) (slot.seconds ?: 45) else avgSetSeconds
            sets * workSec + (sets - 1).coerceAtLeast(0) * slot.restSec.coerceAtLeast(15) + 60
        }
        return ((totalSeconds + 59) / 60).coerceAtLeast(1)
    }
}
