package com.physicaltracker.core.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RevoHumanCoreTest {

    private val catalogue = StarterCatalogue.byId
    private val today = LocalDate.of(2026, 12, 30)

    @Test
    fun trainingDistribution_emptyWorkouts_returnsZeroSetsAndNeutralRegions() {
        val dist = TrainingDistribution.compute(emptyList(), catalogue, today, rangeDays = 7)
        assertEquals(0, dist.totalWorkingSets)
        assertTrue(dist.byRegion.values.all { it.directSets == 0 && it.secondarySets == 0 && it.intensity == 0f })
    }

    @Test
    fun trainingDistribution_countsPrimaryAndSecondarySetsWithinWindow() {
        val recent = Workout(
            id = "w1",
            date = today.minusDays(2).toString(),
            name = "Push",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "pt-bench-bar",
                    exerciseName = "Barbell Flat Bench Press",
                    sets = listOf(
                        SetRow(weight = 60.0, reps = 8, done = true, phase = SetPhase.WORK),
                        SetRow(weight = 60.0, reps = 8, done = true, phase = SetPhase.WORK),
                        SetRow(weight = 40.0, reps = 8, done = true, phase = SetPhase.WARMUP)
                    )
                )
            )
        )
        val old = Workout(
            id = "w0",
            date = today.minusDays(20).toString(),
            name = "Old Legs",
            entries = listOf(
                WorkoutEntry(
                    exerciseId = "pt-squat-bar",
                    exerciseName = "Barbell Back Squat",
                    sets = listOf(SetRow(weight = 80.0, reps = 5, done = true, phase = SetPhase.WORK))
                )
            )
        )
        val dist = TrainingDistribution.compute(listOf(recent, old), catalogue, today, rangeDays = 7)
        assertEquals(2, dist.totalWorkingSets)
        assertEquals(2, dist.byRegion[MuscleRegion.CHEST]?.directSets)
        assertEquals(2, dist.byRegion[MuscleRegion.TRICEPS]?.secondarySets)
        assertEquals(2, dist.byRegion[MuscleRegion.FRONT_DELTS]?.secondarySets)
        assertEquals(0, dist.byRegion[MuscleRegion.QUADS]?.directSets)
        assertEquals(1f, dist.byRegion[MuscleRegion.CHEST]?.intensity ?: 0f, 0.001f)
    }

    @Test
    fun smartWorkoutBuilder_respectsEquipmentAndExerciseCount() {
        val proposal = SmartWorkoutBuilder.build(
            request = SmartWorkoutRequest(
                name = "Home Push",
                targetRegions = setOf(MuscleRegion.CHEST, MuscleRegion.TRICEPS, MuscleRegion.FRONT_DELTS),
                availableEquipment = setOf("Bodyweight", "Dumbbell"),
                durationMinutes = 30,
                experience = ExperienceLevel.BEGINNER,
                maxExercises = 3
            ),
            catalogue = StarterCatalogue.exercises
        )
        assertTrue(proposal.routine.slots.isNotEmpty())
        assertTrue(proposal.routine.slots.size <= 3)
        proposal.routine.slots.forEach { slot ->
            val ex = catalogue.getValue(slot.exerciseId)
            assertTrue("Unexpected equipment ${ex.equipment}", ex.equipment in setOf("Bodyweight", "Dumbbell"))
        }
    }

    @Test
    fun exerciseAliases_resolveRdlAndOhp() {
        val rdl = ExerciseSearch.filter(StarterCatalogue.exercises, "RDL")
        assertTrue(rdl.any { it.id == "pt-rdl-bar" })
        val ohp = ExerciseSearch.filter(StarterCatalogue.exercises, "OHP")
        assertTrue(ohp.any { it.id == "pt-ohp-bar" })
    }

    @Test
    fun exerciseSubstitution_suggestsMatchingMuscleWithoutSelf() {
        val bench = catalogue.getValue("pt-bench-bar")
        val subs = ExerciseSubstitution.suggest(bench, StarterCatalogue.exercises, allowedEquipment = setOf("Dumbbell", "Bodyweight", "Cable"))
        assertTrue(subs.isNotEmpty())
        assertTrue(subs.none { it.id == bench.id })
        assertTrue(subs.first().bodyPart == "Chest")
    }

    @Test
    fun warmUpCalculator_returnsAscendingPreparationSets() {
        val sets = WarmUpCalculator.generate(workingWeight = 100.0, barWeight = 20.0, unit = WeightUnit.KG)
        assertTrue(sets.isNotEmpty())
        assertEquals(20.0, sets.first().weight, 0.01)
        assertTrue(sets.zipWithNext().all { (a, b) -> a.weight <= b.weight })
        assertTrue(sets.last().weight < 100.0)
    }

    @Test
    fun trainingPercentages_computesCommonLoadSteps() {
        val rows = WarmUpCalculator.percentageTable(oneRm = 100.0, unit = WeightUnit.KG)
        assertEquals(80.0, rows.first { it.percent == 80 }.weight, 0.01)
        assertEquals(100.0, rows.first { it.percent == 100 }.weight, 0.01)
    }

    @Test
    fun workoutDurationEstimator_sumsSetAndRestTime() {
        val routine = Routine(
            id = "r1",
            name = "Test",
            slots = listOf(
                RoutineSlot("pt-bench-bar", "Bench", sets = 4, reps = 8, restSec = 90),
                RoutineSlot("pt-pushup", "Push-Up", sets = 3, reps = 12, restSec = 60)
            )
        )
        val mins = WarmUpCalculator.estimateDurationMinutes(routine)
        assertTrue("Expected positive estimate, got $mins", mins in 10..30)
    }
}
