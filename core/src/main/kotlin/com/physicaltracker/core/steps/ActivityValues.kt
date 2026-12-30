package com.physicaltracker.core.steps

import kotlin.math.roundToInt

data class ActivityValues(val meters: Double? = null, val kcal: Double? = null,
    val gpsMeters: Double? = null, val movementKcal: Double? = null, val runningSteps: Int = 0) {
    fun display(steps: Int?, lengthCm: Float, weightKg: Float, unit: DistanceUnit, runningCm: Float = 0f): ActivityDisplay {
        val measuredDistance = meters?.takeIf { it.isFinite() && it >= 0 }
        val measuredEnergy = kcal?.takeIf { it.isFinite() && it >= 0 }
        val count = steps?.takeIf { it >= 0 }
        val gps = gpsMeters?.takeIf { it.isFinite() && it > 0 }
        val distance = (measuredDistance ?: gps)?.let { it / 1000 * if (unit == DistanceUnit.MI) StepMetrics.MILES_PER_KM else 1f }
            ?: count?.let {
                val run = runningSteps.coerceIn(0, it)
                val stride = runningCm.takeIf { cm -> cm > 0 } ?: lengthCm
                if ((it > run && lengthCm <= 0) || (run > 0 && stride <= 0)) null
                else (StepMetrics.distance(it-run, lengthCm, unit) + StepMetrics.distance(run,stride,unit)).toDouble()
            }
        val energy = measuredEnergy?.roundToInt() ?: movementKcal?.roundToInt()
            ?: count?.takeIf { weightKg.isFinite() && weightKg > 0 }?.let { StepMetrics.calories(it, weightKg) }
        return ActivityDisplay(distance, energy, if (gps != null && measuredDistance == null) "GPS" else source(measuredDistance, distance), source(measuredEnergy, energy))
    }

    private fun source(measured: Double?, displayed: Number?) = when {
        measured != null -> "Health Connect"
        displayed != null -> "Estimated"
        else -> "Unavailable"
    }
}

data class ActivityDisplay(val distance: Double?, val kcal: Int?, val distanceSource: String, val energySource: String)
