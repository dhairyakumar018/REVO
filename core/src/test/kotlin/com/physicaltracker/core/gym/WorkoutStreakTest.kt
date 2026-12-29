package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkoutStreakTest {

    private fun w(iso: String) = Workout(id = iso, date = iso, name = "Session", entries = emptyList())

    @Test
    fun fourTrainedWeeksEarnFreezeThatCoversOneMissedWeek() {
        val workouts = listOf(
            w("2026-11-02"), // wk 1
            w("2026-11-09"), // wk 2
            w("2026-11-16"), // wk 3
            w("2026-11-23"), // wk 4 -> earns 1 freeze
            // wk 5 (2026-11-30) missed -> freeze consumed
            w("2026-12-07")  // wk 6
        )
        val info = WorkoutStreak.compute(workouts, today = LocalDate.parse("2026-12-09"), rule = FreezeRule.GENTLE)
        assertEquals(5, info.current)
        assertEquals(5, info.best)
        assertEquals(0, info.freezesBanked)
        assertTrue(info.thisWeekDone)
        assertEquals(listOf(4), info.badges)
    }

    @Test
    fun offRuleResetsImmediatelyOnMissedWeek() {
        val workouts = listOf(
            w("2026-11-02"),
            w("2026-11-09"),
            w("2026-11-16"),
            w("2026-11-23"),
            w("2026-12-07")
        )
        val info = WorkoutStreak.compute(workouts, today = LocalDate.parse("2026-12-09"), rule = FreezeRule.OFF)
        assertEquals(1, info.current)
        assertEquals(4, info.best)
    }
}
