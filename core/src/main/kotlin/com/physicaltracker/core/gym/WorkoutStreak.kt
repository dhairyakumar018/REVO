package com.physicaltracker.core.gym

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WorkoutStreakInfo(
    val current: Int,
    val best: Int,
    val freezesBanked: Int,
    val thisWeekDone: Boolean,
    val badges: List<Int>,
    val nextBadge: Int?
)

object WorkoutStreak {
    const val FREEZE_EVERY = 4
    val BADGES = listOf(4, 12, 26, 52, 104)

    fun compute(
        workouts: List<Workout>,
        today: LocalDate,
        rule: FreezeRule = FreezeRule.GENTLE,
        weekStart: DayOfWeek = DayOfWeek.MONDAY
    ): WorkoutStreakInfo {
        val currentWeek = today.with(TemporalAdjusters.previousOrSame(weekStart))
        val trainedWeeks = workouts
            .mapNotNull { w -> runCatching { LocalDate.parse(w.date) }.getOrNull() }
            .map { it.with(TemporalAdjusters.previousOrSame(weekStart)) }
            .toSet()

        if (trainedWeeks.isEmpty()) {
            return WorkoutStreakInfo(0, 0, 0, false, emptyList(), BADGES.first())
        }

        val firstWeek = trainedWeeks.min()
        var wk = firstWeek
        var run = 0
        var best = 0
        var freezes = 0
        val maxFreezes = rule.maxFreezes

        while (!wk.isAfter(currentWeek)) {
            val trained = wk in trainedWeeks
            when {
                trained -> {
                    run++
                    if (run > best) best = run
                    if (maxFreezes > 0 && run % FREEZE_EVERY == 0 && freezes < maxFreezes) {
                        freezes++
                    }
                }
                wk == currentWeek -> {
                    // Current week still open: neither adds nor breaks streak.
                }
                freezes > 0 -> {
                    freezes--
                }
                else -> {
                    run = 0
                    freezes = 0
                }
            }
            wk = wk.plusWeeks(1)
        }

        val reached = BADGES.filter { best >= it }
        val next = BADGES.firstOrNull { best < it }
        return WorkoutStreakInfo(
            current = run,
            best = best,
            freezesBanked = freezes,
            thisWeekDone = currentWeek in trainedWeeks,
            badges = reached,
            nextBadge = next
        )
    }
}
