package com.physicaltracker.core.gym

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

data class PlatePair(val weight: Double, val pairs: Int)

data class PlateResult(
    val platesPerSide: List<Double>,
    val missingPerSide: Double
)

object PlateCalculator {
    private const val Q = 4
    private fun toQuarter(w: Double): Int = (w * Q).roundToInt()

    val STANDARD_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    val STANDARD_LB = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)

    fun defaultInventory(unit: WeightUnit, pairsPerSize: Int = 6): List<PlatePair> =
        (if (unit == WeightUnit.LB) STANDARD_LB else STANDARD_KG).map { PlatePair(it, pairsPerSize) }

    fun forTotalWeight(
        totalWeight: Double,
        barWeight: Double,
        inventory: List<PlatePair>
    ): PlateResult {
        val perSide = max(0.0, (totalWeight - barWeight) / 2.0)
        return plateStack(perSide, inventory)
    }

    fun plateStack(targetPerSide: Double, inventory: List<PlatePair>): PlateResult {
        val requested = max(0.0, targetPerSide)
        val targetQ = floor(requested * Q + 1e-9).toInt()
        if (targetQ == 0) return PlateResult(emptyList(), requested)

        val items = inventory.filter { it.weight > 0.0 && it.pairs > 0 }.sortedByDescending { it.weight }
        if (items.isEmpty()) return PlateResult(emptyList(), requested)

        // 1. Greedy heaviest-first
        val greedy = mutableListOf<Double>()
        var left = targetQ
        for (item in items) {
            val unitQ = toQuarter(item.weight)
            if (unitQ <= 0) continue
            var take = minOf(item.pairs, left / unitQ)
            while (take-- > 0) {
                greedy.add(item.weight)
                left -= unitQ
            }
        }
        val maxAvailable = items.sumOf { toQuarter(it.weight) * it.pairs }
        if (left == 0 || targetQ >= maxAvailable) {
            return PlateResult(greedy, requested - (targetQ - left).toDouble() / Q)
        }

        // 2. DP exact fit minimizing total plate count, biased toward heavier plates
        val n = items.size
        val inf = 1_000_000_000
        val dp = Array(n + 1) { IntArray(targetQ + 1) { inf } }
        val choice = Array(n) { IntArray(targetQ + 1) }
        dp[n][0] = 0

        for (i in n - 1 downTo 0) {
            val unitQ = toQuarter(items[i].weight)
            val maxK = items[i].pairs
            for (s in 0..targetQ) {
                var bestCount = dp[i + 1][s]
                var bestK = 0
                for (k in 1..maxK) {
                    val prevS = s - k * unitQ
                    if (prevS < 0) break
                    val cand = dp[i + 1][prevS] + k
                    if (cand <= bestCount) { // <= prefers heavier plates at lower indices
                        bestCount = cand
                        bestK = k
                    }
                }
                dp[i][s] = bestCount
                choice[i][s] = bestK
            }
        }

        if (dp[0][targetQ] >= inf) {
            return PlateResult(greedy, requested - (targetQ - left).toDouble() / Q)
        }

        val plates = mutableListOf<Double>()
        var rem = targetQ
        for (i in 0 until n) {
            val k = choice[i][rem]
            repeat(k) { plates.add(items[i].weight) }
            rem -= k * toQuarter(items[i].weight)
        }
        return PlateResult(plates, 0.0)
    }
}
