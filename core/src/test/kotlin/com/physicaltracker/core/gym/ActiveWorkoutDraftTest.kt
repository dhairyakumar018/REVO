package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActiveWorkoutDraftTest {

    @Test
    fun draftRoundTripsAndHandlesCorruptJsonSafely() {
        val draft = ActiveWorkoutDraft(
            name = "Push Day",
            routineId = "r1",
            startMs = 1_700_000_000_000L,
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(
                        SetRow(weight = 60.0, reps = 8, done = true),
                        SetRow(weight = 60.0, reps = 8, done = false)
                    )
                )
            ),
            reasons = mapOf("bench" to "Hit 8 last session"),
            selectedExerciseIdx = 0
        )
        val encoded = DraftCodec.encode(draft)
        assertEquals(draft, DraftCodec.decode(encoded))
        assertNull(DraftCodec.decode("{corrupt json"))
        assertNull(DraftCodec.decode(""))
    }
}
