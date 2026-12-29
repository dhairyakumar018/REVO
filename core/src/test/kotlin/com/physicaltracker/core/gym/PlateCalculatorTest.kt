package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun standardKgGreedyLoadPerSide() {
        val inv = PlateCalculator.defaultInventory(WeightUnit.KG)
        // 100 kg on 20 kg bar = 40 kg per side = 25 + 15
        val res = PlateCalculator.forTotalWeight(100.0, barWeight = 20.0, inventory = inv)
        assertEquals(listOf(25.0, 15.0), res.platesPerSide)
        assertEquals(0.0, res.missingPerSide, 0.001)
    }

    @Test
    fun fractionalQuarterPlatesStayExact() {
        val inv = PlateCalculator.defaultInventory(WeightUnit.KG)
        // 62.5 kg on 20 kg bar = 21.25 kg per side = 20 + 1.25
        val res = PlateCalculator.forTotalWeight(62.5, barWeight = 20.0, inventory = inv)
        assertEquals(listOf(20.0, 1.25), res.platesPerSide)
        assertEquals(0.0, res.missingPerSide, 0.001)
    }

    @Test
    fun dpFallbackBeatsGreedyForOddInventory() {
        // Need 30 kg per side with 1x20, 2x15, 0x10 -> greedy takes 20 and misses 10; DP takes 15+15
        val oddInv = listOf(PlatePair(20.0, 1), PlatePair(15.0, 2))
        val res = PlateCalculator.plateStack(30.0, oddInv)
        assertEquals(listOf(15.0, 15.0), res.platesPerSide)
        assertEquals(0.0, res.missingPerSide, 0.001)
    }

    @Test
    fun weightAtOrBelowBarNeedsNoPlates() {
        val inv = PlateCalculator.defaultInventory(WeightUnit.LB)
        val res = PlateCalculator.forTotalWeight(45.0, barWeight = 45.0, inventory = inv)
        assertEquals(emptyList<Double>(), res.platesPerSide)
        assertEquals(0.0, res.missingPerSide, 0.001)
    }
}
