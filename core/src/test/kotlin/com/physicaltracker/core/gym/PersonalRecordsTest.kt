package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PersonalRecordsTest {

    private fun workout(
        id: String,
        date: String,
        startMs: Long = 1000L,
        endMs: Long = 3_601_000L,
        entries: List<WorkoutEntry>
    ) = Workout(id = id, date = date, name = "Session $id", startMs = startMs, endMs = endMs, entries = entries)

    @Test
    fun firstLoggedWorkoutSetsBaselineWithoutFalsePrEvents() {
        val w1 = workout(
            id = "w1",
            date = "2026-12-21",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(SetRow(weight = 60.0, reps = 8, done = true))
                )
            )
        )
        val prs = PersonalRecords.brokenPrsInRange(
            workouts = listOf(w1),
            startDate = LocalDate.parse("2026-12-21"),
            endDate = LocalDate.parse("2026-12-27")
        )
        assertTrue(prs.isEmpty())

        val summary = PersonalRecords.allTimeBestFor("bench", listOf(w1))
        assertEquals(60.0, summary?.maxWeight ?: 0.0, 0.01)
        assertEquals(76.0, summary?.bestE1rm ?: 0.0, 0.01)
    }

    @Test
    fun subsequentImprovementDetectsTruePrsAndSkipsAssistedAndWarmups() {
        val w1 = workout(
            id = "w1",
            date = "2026-12-21",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(
                        SetRow(weight = 80.0, reps = 5, done = true, phase = SetPhase.WARMUP),
                        SetRow(weight = 60.0, reps = 8, done = true, phase = SetPhase.WORK)
                    )
                ),
                WorkoutEntry(
                    exerciseId = "assisted-pullup",
                    exerciseName = "Assisted Pull-up",
                    assisted = true,
                    sets = listOf(SetRow(weight = 30.0, reps = 8, done = true))
                )
            )
        )
        val w2 = workout(
            id = "w2",
            date = "2026-12-28",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(
                        SetRow(weight = 65.0, reps = 8, done = true, phase = SetPhase.WORK)
                    )
                ),
                WorkoutEntry(
                    exerciseId = "assisted-pullup",
                    exerciseName = "Assisted Pull-up",
                    assisted = true,
                    sets = listOf(SetRow(weight = 40.0, reps = 10, done = true))
                )
            )
        )
        val prs = PersonalRecords.brokenPrsInRange(
            workouts = listOf(w2, w1), // intentionally unsorted
            startDate = LocalDate.parse("2026-12-28"),
            endDate = LocalDate.parse("2027-01-03")
        )
        assertTrue(prs.any { it.exerciseId == "bench" && it.kind == PrKind.MAX_WEIGHT && it.value == 65.0 && it.previousValue == 60.0 })
        assertTrue(prs.any { it.exerciseId == "bench" && it.kind == PrKind.EST_1RM })
        assertTrue(prs.none { it.exerciseId == "assisted-pullup" })
    }

    @Test
    fun timedExerciseDetectsDurationPr() {
        val w1 = workout(
            id = "w1",
            date = "2026-12-21",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "plank",
                    exerciseName = "Plank",
                    mode = SetMode.TIME,
                    sets = listOf(SetRow(seconds = 45, done = true))
                )
            )
        )
        val w2 = workout(
            id = "w2",
            date = "2026-12-29",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "plank",
                    exerciseName = "Plank",
                    mode = SetMode.TIME,
                    sets = listOf(SetRow(seconds = 60, done = true))
                )
            )
        )
        val prs = PersonalRecords.brokenPrsInRange(
            listOf(w1, w2),
            LocalDate.parse("2026-12-28"),
            LocalDate.parse("2027-01-03")
        )
        assertEquals(1, prs.size)
        assertEquals(PrKind.MAX_DURATION_SEC, prs.first().kind)
        assertEquals(60.0, prs.first().value, 0.01)
        assertEquals(45.0, prs.first().previousValue ?: 0.0, 0.01)
    }

    @Test
    fun previousPerformanceAndDurationHandleMissingAndUntimedSessions() {
        val untimed = workout("u1", "2026-12-20", startMs = 0L, endMs = 0L, entries = listOf(
            WorkoutEntry("squat", "Squat", sets = listOf(SetRow(weight = 100.0, reps = 5, done = true)))
        ))
        val timed = workout("t1", "2026-12-27", startMs = 1_000L, endMs = 2_701_000L, entries = listOf(
            WorkoutEntry("squat", "Squat", sets = listOf(SetRow(weight = 105.0, reps = 5, done = true)))
        ))
        assertNull(PersonalRecords.workoutDurationMinutes(untimed))
        assertEquals(45, PersonalRecords.workoutDurationMinutes(timed))

        val prev = PersonalRecords.previousPerformanceFor("squat", listOf(untimed, timed))
        assertEquals(105.0, prev?.sets?.first()?.weight ?: 0.0, 0.01)

        val prevExcl = PersonalRecords.previousPerformanceFor("squat", listOf(untimed, timed), excludeWorkoutId = "t1")
        assertEquals(100.0, prevExcl?.sets?.first()?.weight ?: 0.0, 0.01)
    }
}
