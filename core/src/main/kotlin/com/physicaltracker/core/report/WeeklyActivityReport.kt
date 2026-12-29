package com.physicaltracker.core.report

import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.PersonalRecordEvent
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.health.ActiveTimeDayResult
import com.physicaltracker.core.steps.StepDay
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class WeeklyStepBar(
    val date: LocalDate,
    /** Null means no step record exists for this date (distinct from recorded 0). */
    val steps: Int?,
    val isFuture: Boolean,
    val isToday: Boolean,
    val goalMet: Boolean
)

data class WeeklyActivityReportData(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val isPartialWeek: Boolean,
    val stepBars: List<WeeklyStepBar>,
    val recordedStepDays: Int,
    val expectedStepDays: Int,
    val hasAnyStepData: Boolean,
    val totalSteps: Long,
    val avgStepsPerRecordedDay: Int,
    val prevWeekTotalSteps: Long,
    val stepDeltaPct: Int?,
    val mostActiveStepDay: Pair<LocalDate, Int>?,
    val workoutCount: Int,
    val prevWeekWorkoutCount: Int,
    val totalVolume: Double,
    val prevWeekVolume: Double,
    val loggedWorkoutMinutes: Int,
    /** Reconciled active minutes across local workouts and Health Connect sessions; null if unavailable. */
    val activeTimeMinutes: Int? = null,
    val untimedWorkoutCount: Int,
    val personalRecords: List<PersonalRecordEvent>,
    val insight: String
)

object WeeklyActivityReport {

    fun build(
        weekContaining: LocalDate,
        today: LocalDate,
        stepDays: List<StepDay>,
        workouts: List<Workout>,
        stepGoal: Int,
        sensorAvailable: Boolean = true,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        oneRmFormula: OneRmFormula = OneRmFormula.EPLEY,
        activeTimeByDate: Map<String, ActiveTimeDayResult> = emptyMap()
    ): WeeklyActivityReportData {
        val weekStart = weekContaining.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val weekEnd = weekStart.plusDays(6)
        val prevStart = weekStart.minusDays(7)
        val prevEnd = weekEnd.minusDays(7)
        val isPartialWeek = !weekStart.isAfter(today) && !weekEnd.isBefore(today)

        val stepsByDate = stepDays.mapNotNull { day ->
            val d = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
            d to day.steps.coerceAtLeast(0)
        }.toMap()

        val bars = (0L..6L).map { offset ->
            val d = weekStart.plusDays(offset)
            val isFuture = d.isAfter(today)
            val recorded = if (isFuture) null else stepsByDate[d]
            WeeklyStepBar(
                date = d,
                steps = recorded,
                isFuture = isFuture,
                isToday = d == today,
                goalMet = recorded != null && stepGoal > 0 && recorded >= stepGoal
            )
        }

        val elapsedEnd = minOf(weekEnd, today)
        val expectedStepDays = if (elapsedEnd.isBefore(weekStart)) 0
        else (ChronoUnit.DAYS.between(weekStart, elapsedEnd) + 1).toInt()
        val recordedStepDays = bars.count { !it.isFuture && it.steps != null }
        val totalSteps = bars.sumOf { (it.steps ?: 0).toLong() }
        val avgSteps = if (recordedStepDays > 0) (totalSteps / recordedStepDays).toInt() else 0
        val mostActive = bars
            .filter { !it.isFuture && (it.steps ?: 0) > 0 }
            .maxByOrNull { it.steps ?: 0 }
            ?.let { it.date to it.steps!! }

        val prevAllRecorded = (0L..6L).mapNotNull { stepsByDate[prevStart.plusDays(it)] }
        val prevWeekTotalSteps = prevAllRecorded.sumOf { it.toLong() }

        val stepDeltaPct = computeStepDeltaPct(
            weekStart = weekStart,
            weekEnd = weekEnd,
            prevStart = prevStart,
            prevEnd = prevEnd,
            today = today,
            isPartialWeek = isPartialWeek,
            stepsByDate = stepsByDate
        )

        val weekWorkouts = workouts.filter { w ->
            val d = runCatching { LocalDate.parse(w.date) }.getOrNull() ?: return@filter false
            !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }
        val prevWorkouts = workouts.filter { w ->
            val d = runCatching { LocalDate.parse(w.date) }.getOrNull() ?: return@filter false
            !d.isBefore(prevStart) && !d.isAfter(prevEnd)
        }

        val totalVolume = weekWorkouts.sumOf { it.completedVolume() }
        val prevVolume = prevWorkouts.sumOf { it.completedVolume() }
        var localMinutes = 0
        var untimedCount = 0
        weekWorkouts.forEach { w ->
            val mins = PersonalRecords.workoutDurationMinutes(w)
            if (mins != null) localMinutes += mins else untimedCount++
        }
        val reconciledDayMinutes = (0L..6L).mapNotNull { offset ->
            activeTimeByDate[weekStart.plusDays(offset).toString()]?.minutes
        }
        val effectiveActiveNullable: Int? = when {
            reconciledDayMinutes.isNotEmpty() -> reconciledDayMinutes.sum()
            weekWorkouts.any { PersonalRecords.workoutDurationMinutes(it) != null } -> localMinutes
            else -> null
        }
        val loggedMinutes = effectiveActiveNullable ?: 0

        val prs = PersonalRecords.brokenPrsInRange(workouts, weekStart, weekEnd, oneRmFormula)
        val hasAnyStepData = recordedStepDays > 0

        val insight = buildInsight(
            isPartialWeek = isPartialWeek,
            sensorAvailable = sensorAvailable,
            hasAnyStepData = hasAnyStepData,
            recordedStepDays = recordedStepDays,
            expectedStepDays = expectedStepDays,
            stepDeltaPct = stepDeltaPct,
            mostActiveStepDay = mostActive,
            workoutCount = weekWorkouts.size,
            prCount = prs.size
        )

        return WeeklyActivityReportData(
            weekStart = weekStart,
            weekEnd = weekEnd,
            isPartialWeek = isPartialWeek,
            stepBars = bars,
            recordedStepDays = recordedStepDays,
            expectedStepDays = expectedStepDays,
            hasAnyStepData = hasAnyStepData,
            totalSteps = totalSteps,
            avgStepsPerRecordedDay = avgSteps,
            prevWeekTotalSteps = prevWeekTotalSteps,
            stepDeltaPct = stepDeltaPct,
            mostActiveStepDay = mostActive,
            workoutCount = weekWorkouts.size,
            prevWeekWorkoutCount = prevWorkouts.size,
            totalVolume = totalVolume,
            prevWeekVolume = prevVolume,
            loggedWorkoutMinutes = loggedMinutes,
            activeTimeMinutes = effectiveActiveNullable,
            untimedWorkoutCount = untimedCount,
            personalRecords = prs,
            insight = insight
        )
    }

    private fun computeStepDeltaPct(
        weekStart: LocalDate,
        weekEnd: LocalDate,
        prevStart: LocalDate,
        prevEnd: LocalDate,
        today: LocalDate,
        isPartialWeek: Boolean,
        stepsByDate: Map<LocalDate, Int>
    ): Int? {
        val curEnd: LocalDate
        val cmpPrevEnd: LocalDate
        if (isPartialWeek) {
            val n = ChronoUnit.DAYS.between(weekStart, today).toInt()
            if (n < 2) return null
            curEnd = weekStart.plusDays(n - 1L)
            cmpPrevEnd = minOf(prevEnd, prevStart.plusDays(n - 1L))
        } else {
            curEnd = weekEnd
            cmpPrevEnd = prevEnd
        }

        val curVals = datesBetween(weekStart, curEnd).mapNotNull { stepsByDate[it] }
        val prevSpan = datesBetween(prevStart, cmpPrevEnd)
        val prevVals = prevSpan.mapNotNull { stepsByDate[it] }

        if (curVals.isEmpty() || prevVals.size < ceil(prevSpan.size * 0.5).toInt().coerceAtLeast(1)) {
            return null
        }
        val curAvg = curVals.average()
        val prevAvg = prevVals.average()
        if (prevAvg <= 0.0) return null
        val pct = ((curAvg - prevAvg) / prevAvg * 100.0).roundToInt()
        return if (abs(pct) >= 1000) null else pct
    }

    private fun datesBetween(start: LocalDate, end: LocalDate): List<LocalDate> {
        if (end.isBefore(start)) return emptyList()
        val out = mutableListOf<LocalDate>()
        var d = start
        while (!d.isAfter(end)) {
            out.add(d)
            d = d.plusDays(1)
        }
        return out
    }

    private fun buildInsight(
        isPartialWeek: Boolean,
        sensorAvailable: Boolean,
        hasAnyStepData: Boolean,
        recordedStepDays: Int,
        expectedStepDays: Int,
        stepDeltaPct: Int?,
        mostActiveStepDay: Pair<LocalDate, Int>?,
        workoutCount: Int,
        prCount: Int
    ): String {
        if (!hasAnyStepData && workoutCount == 0) {
            return when {
                !sensorAvailable -> "Step sensor unavailable and no workouts logged this week."
                isPartialWeek -> "Nothing logged yet this week. Steps and workouts will populate automatically as you record them."
                else -> "No steps or workouts recorded for this week."
            }
        }

        val parts = mutableListOf<String>()
        val numFmt = NumberFormat.getIntegerInstance()

        when {
            !hasAnyStepData && !sensorAvailable -> parts.add("Step sensor unavailable on this device")
            !hasAnyStepData -> parts.add("No step records saved for this week yet")
            else -> {
                if (stepDeltaPct != null) {
                    val sign = if (stepDeltaPct > 0) "+" else ""
                    parts.add("Daily step avg is $sign$stepDeltaPct% vs last week")
                }
                if (mostActiveStepDay != null) {
                    val dayLabel = mostActiveStepDay.first.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    parts.add("Most active day: $dayLabel (${numFmt.format(mostActiveStepDay.second)} steps)")
                }
            }
        }

        if (prCount > 0) {
            parts.add(if (prCount == 1) "1 new PR" else "$prCount new PRs")
        } else if (workoutCount > 0) {
            parts.add(if (workoutCount == 1) "1 workout logged" else "$workoutCount workouts logged")
        }

        val tail = when {
            isPartialWeek && hasAnyStepData && recordedStepDays < expectedStepDays ->
                " (partial week · $recordedStepDays/$expectedStepDays step days recorded)"
            isPartialWeek -> " (week in progress)"
            hasAnyStepData && recordedStepDays < expectedStepDays ->
                " ($recordedStepDays/$expectedStepDays step days recorded)"
            else -> ""
        }

        return parts.joinToString(" · ") + tail + "."
    }
}
