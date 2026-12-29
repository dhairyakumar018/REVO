package com.physicaltracker.core.gym

import com.physicaltracker.core.media.MediaQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseEncyclopediaCoreTest {

    @Test
    fun muscleRegion_mapsAllOpenGymTargets() {
        val openGymTargets = listOf(
            "glutes", "abs", "quads", "pectorals", "front delts", "upper back", "biceps",
            "triceps", "lats", "obliques", "hamstrings", "calves", "rear delts", "spine",
            "forearms", "side delts", "abductors", "adductors", "levator scapulae", "traps",
            "shins", "hip flexors", "serratus anterior"
        )
        openGymTargets.forEach { target ->
            val mapped = MuscleRegion.fromMuscleName(target)
            assertTrue("Target '$target' failed to map to MuscleRegion", mapped.isNotEmpty())
        }
        assertEquals(listOf(MuscleRegion.HIP_ABDUCTORS), MuscleRegion.fromMuscleName("abductors"))
        assertEquals(listOf(MuscleRegion.HIP_ADDUCTORS), MuscleRegion.fromMuscleName("adductors"))
        assertEquals(listOf(MuscleRegion.LOWER_BACK), MuscleRegion.fromMuscleName("spine"))
        assertEquals(listOf(MuscleRegion.ABS), MuscleRegion.fromMuscleName("abs"))
    }

    @Test
    fun exerciseComparison_buildsStructuredRowsWithoutInventingMetrics() {
        val bench = StarterCatalogue.byId.getValue("pt-bench-bar")
        val pushup = StarterCatalogue.byId.getValue("pt-pushup")
        val rows = ExerciseComparison.buildRows(listOf(bench, pushup))
        assertTrue(rows.isNotEmpty())
        val equipRow = rows.first { it.label == "Equipment" }
        assertEquals(listOf("Barbell", "Bodyweight"), equipRow.values)
    }

    @Test
    fun progressiveOverload_suggestsIncrementOnlyAfterConsistentTopReps() {
        val bench = StarterCatalogue.byId.getValue("pt-bench-bar")
        val w = Workout(
            id = "w1",
            date = "2026-12-28",
            name = "Push",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = bench.id,
                    exerciseName = bench.name,
                    sets = listOf(
                        SetRow(weight = 60.0, reps = 10, done = true, phase = SetPhase.WORK),
                        SetRow(weight = 60.0, reps = 10, done = true, phase = SetPhase.WORK)
                    )
                )
            )
        )
        val sug = ProgressiveOverload.suggest(bench, listOf(w), WeightUnit.KG)
        assertNotNull(sug)
        assertTrue(sug!!.message.contains("62.5"))
    }

    @Test
    fun exerciseSearch_filtersByCategoryProfileAndSort() {
        val res = ExerciseSearch.filter(
            exercises = StarterCatalogue.exercises,
            query = "",
            allowedEquipment = EquipmentProfile.byId("bodyweight").equipment,
            sort = ExerciseSort.ALPHABETICAL
        )
        assertTrue(res.isNotEmpty())
        assertTrue(res.all { it.equipment == "Bodyweight" })
        assertTrue(res.zipWithNext().all { (a, b) -> a.name.lowercase() <= b.name.lowercase() })
    }

    @Test
    fun mediaQuality_defaultsToPlus240AndPreservesKeys() {
        assertEquals(MediaQuality.PLUS_240, MediaQuality.fromKey(null))
        assertEquals(MediaQuality.STANDARD_180, MediaQuality.fromKey("standard_180"))
        assertEquals(MediaQuality.HD_360, MediaQuality.fromKey("hd_360"))
    }
}
