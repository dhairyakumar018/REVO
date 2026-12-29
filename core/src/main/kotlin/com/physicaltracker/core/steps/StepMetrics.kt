package com.physicaltracker.core.steps

/**
 * Heuristic step metrics matching the Stepsy reference formulas.
 * Note: stride length, distance, and calorie estimates are approximate heuristics —
 * they are NOT medically validated or sensor-calibrated measurements.
 */
object StepMetrics {
    const val MILES_PER_KM = 0.621371f

    val GOAL_PRESETS = listOf(0, 5_000, 7_000, 10_000)

    val MILESTONES = listOf(
        10_000L, 50_000L, 100_000L, 500_000L, 750_000L,
        1_000_000L, 1_500_000L, 2_000_000L, 3_000_000L,
        4_000_000L, 5_000_000L, 6_000_000L, 7_000_000L,
        8_000_000L, 9_000_000L, 10_000_000L, 12_500_000L,
        15_000_000L, 17_500_000L, 20_000_000L
    )

    fun estimatedStepLengthCm(heightCm: Int): Float = heightCm.coerceIn(100, 250) * 0.415f

    fun distance(steps: Int, stepLengthCm: Float, unit: DistanceUnit): Float {
        val km = (steps.coerceAtLeast(0) * stepLengthCm.coerceAtLeast(0f)) / 100_000f
        return when (unit) {
            DistanceUnit.KM -> km
            DistanceUnit.MI -> km * MILES_PER_KM
        }
    }

    fun calories(steps: Int, weightKg: Float): Int =
        (steps.coerceAtLeast(0) * weightKg.coerceAtLeast(0f) * 0.0005f).toInt()
}
