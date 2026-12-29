package com.physicaltracker.core.gym

import java.time.LocalDate

enum class PrKind(val label: String) {
    MAX_WEIGHT("Heaviest weight"),
    EST_1RM("Best est. 1RM"),
    MAX_DURATION_SEC("Longest hold")
}

data class PersonalRecordEvent(
    val workoutId: String,
    val date: String,
    val exerciseId: String,
    val exerciseName: String,
    val kind: PrKind,
    val value: Double,
    val previousValue: Double?,
    val weight: Double? = null,
    val reps: Int? = null,
    val seconds: Int? = null
)

data class ExerciseBestSummary(
    val exerciseId: String,
    val exerciseName: String,
    val lastWorkoutDate: String,
    val lastSets: List<SetRow>,
    val bestE1rm: Double? = null,
    val maxWeight: Double? = null,
    val bestDurationSec: Int? = null
)

object PersonalRecords {

    private data class RunningBest(
        var maxWeight: Double? = null,
        var bestE1rm: Double? = null,
        var bestDurationSec: Int? = null
    )

    fun workoutDurationMinutes(workout: Workout): Int? {
        if (workout.startMs <= 0L || workout.endMs <= workout.startMs) return null
        return ((workout.endMs - workout.startMs) / 60_000L).toInt().coerceAtLeast(1)
    }

    /**
     * Computes true broken PR events (only strictly beating a prior logged workout baseline).
     * First ever session for an exercise sets the baseline and does NOT emit false PR events.
     * Warm-up sets and assisted lifts are excluded from load/1RM PRs.
     */
    fun computeBrokenPrEvents(
        workouts: List<Workout>,
        formula: OneRmFormula = OneRmFormula.EPLEY
    ): List<PersonalRecordEvent> {
        val sorted = workouts.sortedWith(compareBy<Workout>({ it.date }, { it.startMs }, { it.id }))
        val bests = mutableMapOf<String, RunningBest>()
        val events = mutableListOf<PersonalRecordEvent>()

        for (workout in sorted) {
            for (entry in workout.entries) {
                val doneWorkSets = entry.sets.filter { it.done && it.phase == SetPhase.WORK }
                if (doneWorkSets.isEmpty()) continue

                val prior = bests[entry.exerciseId]
                if (entry.mode == SetMode.TIME) {
                    val sessionMax = doneWorkSets.mapNotNull { it.seconds }.filter { it > 0 }.maxOrNull() ?: continue
                    if (prior == null || prior.bestDurationSec == null) {
                        bests.getOrPut(entry.exerciseId) { RunningBest() }.bestDurationSec = sessionMax
                    } else if (sessionMax > prior.bestDurationSec!!) {
                        val prevVal = prior.bestDurationSec!!.toDouble()
                        prior.bestDurationSec = sessionMax
                        events.add(
                            PersonalRecordEvent(
                                workoutId = workout.id,
                                date = workout.date,
                                exerciseId = entry.exerciseId,
                                exerciseName = entry.exerciseName,
                                kind = PrKind.MAX_DURATION_SEC,
                                value = sessionMax.toDouble(),
                                previousValue = prevVal,
                                seconds = sessionMax
                            )
                        )
                    }
                    continue
                }

                if (entry.assisted || entry.mode != SetMode.REPS) continue

                val sessionBestWeight = doneWorkSets.mapNotNull { s ->
                    val w = s.weight ?: return@mapNotNull null
                    val r = s.reps ?: return@mapNotNull null
                    if (w > 0.0 && r > 0) w to r else null
                }.maxByOrNull { it.first }

                val sessionBest1Rm = OneRmCalculator.bestSetOf(entry, formula)

                if (prior == null) {
                    bests[entry.exerciseId] = RunningBest(
                        maxWeight = sessionBestWeight?.first,
                        bestE1rm = sessionBest1Rm?.estimated1Rm
                    )
                    continue
                }

                if (sessionBestWeight != null) {
                    val prevW = prior.maxWeight
                    if (prevW == null) {
                        prior.maxWeight = sessionBestWeight.first
                    } else if (sessionBestWeight.first > prevW + 0.01) {
                        prior.maxWeight = sessionBestWeight.first
                        events.add(
                            PersonalRecordEvent(
                                workoutId = workout.id,
                                date = workout.date,
                                exerciseId = entry.exerciseId,
                                exerciseName = entry.exerciseName,
                                kind = PrKind.MAX_WEIGHT,
                                value = sessionBestWeight.first,
                                previousValue = prevW,
                                weight = sessionBestWeight.first,
                                reps = sessionBestWeight.second
                            )
                        )
                    }
                }

                if (sessionBest1Rm != null) {
                    val prev1Rm = prior.bestE1rm
                    if (prev1Rm == null) {
                        prior.bestE1rm = sessionBest1Rm.estimated1Rm
                    } else if (sessionBest1Rm.estimated1Rm > prev1Rm + 0.1) {
                        prior.bestE1rm = sessionBest1Rm.estimated1Rm
                        events.add(
                            PersonalRecordEvent(
                                workoutId = workout.id,
                                date = workout.date,
                                exerciseId = entry.exerciseId,
                                exerciseName = entry.exerciseName,
                                kind = PrKind.EST_1RM,
                                value = sessionBest1Rm.estimated1Rm,
                                previousValue = prev1Rm,
                                weight = sessionBest1Rm.weight,
                                reps = sessionBest1Rm.reps
                            )
                        )
                    }
                }
            }
        }
        return events
    }

    fun brokenPrsInRange(
        workouts: List<Workout>,
        startDate: LocalDate,
        endDate: LocalDate,
        formula: OneRmFormula = OneRmFormula.EPLEY
    ): List<PersonalRecordEvent> {
        return computeBrokenPrEvents(workouts, formula).filter { ev ->
            val d = runCatching { LocalDate.parse(ev.date) }.getOrNull() ?: return@filter false
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }
    }

    fun previousPerformanceFor(
        exerciseId: String,
        workouts: List<Workout>,
        excludeWorkoutId: String? = null
    ): WorkoutEntry? {
        return workouts
            .asSequence()
            .filter { it.id != excludeWorkoutId }
            .sortedWith(compareByDescending<Workout>({ it.date }).thenByDescending { it.startMs })
            .mapNotNull { w -> w.entries.firstOrNull { it.exerciseId == exerciseId && it.sets.any { s -> s.done } } }
            .firstOrNull()
    }

    fun allTimeBestFor(
        exerciseId: String,
        workouts: List<Workout>,
        formula: OneRmFormula = OneRmFormula.EPLEY
    ): ExerciseBestSummary? {
        val sorted = workouts.sortedWith(compareByDescending<Workout>({ it.date }).thenByDescending { it.startMs })
        var lastDate: String? = null
        var lastName = exerciseId
        var lastSets: List<SetRow> = emptyList()
        var bestWeight: Double? = null
        var best1Rm: Double? = null
        var bestDuration: Int? = null

        for (w in sorted) {
            for (e in w.entries) {
                if (e.exerciseId != exerciseId) continue
                val done = e.sets.filter { it.done && it.phase == SetPhase.WORK }
                if (done.isEmpty()) continue
                if (lastDate == null) {
                    lastDate = w.date
                    lastName = e.exerciseName
                    lastSets = done
                }
                if (e.mode == SetMode.TIME) {
                    val m = done.mapNotNull { it.seconds }.maxOrNull()
                    if (m != null && (bestDuration == null || m > bestDuration)) bestDuration = m
                } else if (!e.assisted && e.mode == SetMode.REPS) {
                    val mw = done.mapNotNull { s ->
                        val wt = s.weight ?: return@mapNotNull null
                        val r = s.reps ?: return@mapNotNull null
                        if (wt > 0.0 && r > 0) wt else null
                    }.maxOrNull()
                    if (mw != null && (bestWeight == null || mw > bestWeight)) bestWeight = mw
                    val e1 = OneRmCalculator.bestSetOf(e, formula)?.estimated1Rm
                    if (e1 != null && (best1Rm == null || e1 > best1Rm)) best1Rm = e1
                }
            }
        }
        val finalDate = lastDate ?: return null
        return ExerciseBestSummary(
            exerciseId = exerciseId,
            exerciseName = lastName,
            lastWorkoutDate = finalDate,
            lastSets = lastSets,
            bestE1rm = best1Rm,
            maxWeight = bestWeight,
            bestDurationSec = bestDuration
        )
    }
}
