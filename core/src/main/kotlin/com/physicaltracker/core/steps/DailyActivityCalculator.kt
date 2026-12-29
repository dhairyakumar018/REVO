package com.physicaltracker.core.steps

import com.physicaltracker.core.gym.Workout
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DailyActivitySummary(
    val dateIso: String,
    val steps: Int,
    val stepGoal: Int,
    val stepsProgress: Float,
    val loggedWorkoutMinutes: Int,
    val activeMinutesGoal: Int,
    val activeTimeProgress: Float,
    val hasTimedWorkoutData: Boolean,
    val workoutCount: Int,
    val estimatedActivityCalories: Int,
    val activityCaloriesGoal: Int,
    val activityCaloriesProgress: Float,
    val estimatedDistance: Float,
    /**
     * Intentionally null because resting energy / BMR / heart-rate sensors are not tracked
     * in this app; displaying a fabricated total would misrepresent measured data.
     */
    val totalCalories: Int? = null
)

data class WeekStripDay(
    val date: LocalDate,
    val hasSteps: Boolean,
    val goalMet: Boolean,
    val hasWorkout: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

object DailyActivityCalculator {

    fun forDate(
        date: LocalDate,
        stepDays: List<StepDay>,
        workouts: List<Workout>,
        stepGoal: Int,
        activeMinutesGoal: Int,
        activityCaloriesGoal: Int,
        stepLengthCm: Float,
        weightKg: Float,
        distanceUnit: DistanceUnit
    ): DailyActivitySummary {
        val dateIso = date.toString()
        val steps = stepDays.firstOrNull { it.date == dateIso }?.steps?.coerceAtLeast(0) ?: 0
        val dayWorkouts = workouts.filter { it.date == dateIso }

        val timedMinutes = dayWorkouts.sumOf { w ->
            if (w.startMs > 0L && w.endMs > w.startMs) {
                ((w.endMs - w.startMs) / 60_000L).toInt().coerceAtLeast(0)
            } else {
                0
            }
        }
        val hasTimed = dayWorkouts.any { it.startMs > 0L && it.endMs > it.startMs }
        val estCalories = StepMetrics.calories(steps, weightKg)
        val estDistance = StepMetrics.distance(steps, stepLengthCm, distanceUnit)

        return DailyActivitySummary(
            dateIso = dateIso,
            steps = steps,
            stepGoal = stepGoal.coerceAtLeast(0),
            stepsProgress = ratio(steps, stepGoal),
            loggedWorkoutMinutes = timedMinutes,
            activeMinutesGoal = activeMinutesGoal.coerceAtLeast(0),
            activeTimeProgress = ratio(timedMinutes, activeMinutesGoal),
            hasTimedWorkoutData = hasTimed,
            workoutCount = dayWorkouts.size,
            estimatedActivityCalories = estCalories,
            activityCaloriesGoal = activityCaloriesGoal.coerceAtLeast(0),
            activityCaloriesProgress = ratio(estCalories, activityCaloriesGoal),
            estimatedDistance = estDistance,
            totalCalories = null
        )
    }

    fun weekDays(
        weekContaining: LocalDate,
        today: LocalDate,
        stepDays: List<StepDay>,
        workouts: List<Workout>,
        stepGoal: Int,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
    ): List<WeekStripDay> {
        val weekStart = weekContaining.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val stepsByDate = stepDays.associate { it.date to it.steps }
        val workoutDates = workouts.map { it.date }.toSet()

        return (0..6).map { offset ->
            val d = weekStart.plusDays(offset.toLong())
            val s = stepsByDate[d.toString()] ?: 0
            WeekStripDay(
                date = d,
                hasSteps = s > 0,
                goalMet = stepGoal > 0 && s >= stepGoal,
                hasWorkout = d.toString() in workoutDates,
                isToday = d == today,
                isFuture = d.isAfter(today)
            )
        }
    }

    private fun ratio(value: Int, goal: Int): Float =
        if (goal <= 0) 0f else (value.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
}
