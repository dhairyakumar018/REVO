package com.physicaltracker.core.steps

import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.health.ActiveTimeDayResult
import com.physicaltracker.core.health.HealthRecordProvenance
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DailyActivitySummary(
    val dateIso: String,
    val steps: Int,
    val stepGoal: Int,
    val stepsProgress: Float,
    /** Reconciled active minutes (local workouts + Health Connect sessions, deduplicated); matches [activeTimeMinutes] ?: 0. */
    val loggedWorkoutMinutes: Int,
    /** Null when no timed local workouts or Health Connect exercise records exist for this date. */
    val activeTimeMinutes: Int? = null,
    val activeTimeProvenance: HealthRecordProvenance = HealthRecordProvenance.UNAVAILABLE,
    val activeTimeOrigins: Set<String> = emptySet(),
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
        distanceUnit: DistanceUnit,
        reconciledActiveTime: ActiveTimeDayResult? = null
    ): DailyActivitySummary {
        val dateIso = date.toString()
        val steps = stepDays.firstOrNull { it.date == dateIso }?.steps?.coerceAtLeast(0) ?: 0
        val dayWorkouts = workouts.filter { it.date == dateIso }

        val localTimedMinutes = dayWorkouts.sumOf { w ->
            if (w.startMs > 0L && w.endMs > w.startMs) {
                ((w.endMs - w.startMs) / 60_000L).toInt().coerceAtLeast(0)
            } else {
                0
            }
        }
        val localHasTimed = dayWorkouts.any { it.startMs > 0L && it.endMs > it.startMs }
        val effectiveActiveNullable: Int? = reconciledActiveTime?.minutes
            ?: if (localHasTimed) localTimedMinutes else null
        val effectiveActive = effectiveActiveNullable ?: 0
        val hasTimed = effectiveActiveNullable != null
        val provenance = reconciledActiveTime?.provenance
            ?: if (localHasTimed) HealthRecordProvenance.LOCAL_REVO else HealthRecordProvenance.UNAVAILABLE
        val origins = reconciledActiveTime?.dataOrigins
            ?: if (localHasTimed) setOf("REVO") else emptySet()

        val estCalories = StepMetrics.calories(steps, weightKg)
        val estDistance = StepMetrics.distance(steps, stepLengthCm, distanceUnit)

        return DailyActivitySummary(
            dateIso = dateIso,
            steps = steps,
            stepGoal = stepGoal.coerceAtLeast(0),
            stepsProgress = ratio(steps, stepGoal),
            loggedWorkoutMinutes = effectiveActive,
            activeTimeMinutes = effectiveActiveNullable,
            activeTimeProvenance = provenance,
            activeTimeOrigins = origins,
            activeMinutesGoal = activeMinutesGoal.coerceAtLeast(0),
            activeTimeProgress = ratio(effectiveActive, activeMinutesGoal),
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
