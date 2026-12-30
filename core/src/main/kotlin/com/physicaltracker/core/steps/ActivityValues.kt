package com.physicaltracker.core.steps

import kotlin.math.roundToInt

data class ActivityValues(val meters: Double? = null, val kcal: Double? = null) {
    fun display(steps: Int?, lengthCm: Float, weightKg: Float, unit: DistanceUnit): ActivityDisplay {
        val measuredDistance = meters?.takeIf { it.isFinite() && it >= 0 }
        val measuredEnergy = kcal?.takeIf { it.isFinite() && it >= 0 }
        val count = steps?.takeIf { it >= 0 }
        val distance = measuredDistance?.let { it / 1000 * if (unit == DistanceUnit.MI) StepMetrics.MILES_PER_KM else 1f }
            ?: count?.takeIf { lengthCm.isFinite() && lengthCm > 0 }?.let { StepMetrics.distance(it, lengthCm, unit).toDouble() }
        val energy = measuredEnergy?.roundToInt()
            ?: count?.takeIf { weightKg.isFinite() && weightKg > 0 }?.let { StepMetrics.calories(it, weightKg) }
        return ActivityDisplay(distance, energy, source(measuredDistance, distance), source(measuredEnergy, energy))
    }

    private fun source(measured: Double?, displayed: Number?) = when {
        measured != null -> "Health Connect"
        displayed != null -> "Estimated"
        else -> "Unavailable"
    }
}

data class ActivityDisplay(val distance: Double?, val kcal: Int?, val distanceSource: String, val energySource: String)
