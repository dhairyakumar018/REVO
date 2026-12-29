package com.physicaltracker.core.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepAchievementsTest {

    @Test
    fun emptyHistoryReturnsHonestEmptyRecordsAndZeroMilestones() {
        val result = StepAchievements.compute(emptyList(), goal = 7_000)
        assertEquals(0L, result.totalSteps)
        assertNull(result.bestWeek)
        assertNull(result.mostActiveMonth)
        assertNull(result.longestGoalStreak)
        assertEquals(0, result.goalDays)
        assertEquals(0, result.recordedDays)
        assertEquals(0, result.goalPercent)
        assertEquals(0, result.unlockedMilestones.size)
        assertEquals(20, result.totalMilestones)
        assertEquals(10_000L, result.nextMilestone)
        assertEquals(10_000L, result.stepsToNext)
    }

    @Test
    fun computesBestWeekMostActiveMonthLongestStreakAndMilestones() {
        val days = listOf(
            // Week 1 (2026-03-23 Mon .. 2026-03-29 Sun) = 21,000
            StepDay("2026-03-23", 8_000),
            StepDay("2026-03-24", 7_500),
            StepDay("2026-03-25", 5_500),
            // Week 2 (2026-05-11 Mon .. 2026-05-17 Sun) = 16,000
            StepDay("2026-05-17", 9_000),
            // Week 3 (2026-05-18 Mon .. 2026-05-24 Sun) = 25,000
            StepDay("2026-05-18", 8_000),
            StepDay("2026-05-19", 9_000),
            StepDay("2026-05-20", 8_000)
        )
        // Total = 21,000 + 9,000 + 25,000 = 55,000 -> unlocks 10k and 50k (2/20); next = 100k (45,000 to go)
        val result = StepAchievements.compute(days, goal = 7_000)
        assertEquals(55_000L, result.totalSteps)
        assertEquals(2, result.unlockedMilestones.size)
        assertEquals(100_000L, result.nextMilestone)
        assertEquals(45_000L, result.stepsToNext)
        assertEquals(25_000L, result.bestWeek?.steps)
        assertEquals("2026-05-18", result.bestWeek?.startDate)
        assertEquals(34_000L, result.mostActiveMonth?.steps)
        assertEquals(4, result.longestGoalStreak?.days) // May 17..20
        assertEquals("2026-05-17", result.longestGoalStreak?.startDate)
        assertEquals("2026-05-20", result.longestGoalStreak?.endDate)
        assertEquals(6, result.goalDays)
        assertEquals(7, result.recordedDays)
        assertTrue(result.goalPercent in 85..86)
    }
}
