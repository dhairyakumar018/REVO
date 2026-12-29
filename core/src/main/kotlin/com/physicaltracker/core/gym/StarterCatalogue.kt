package com.physicaltracker.core.gym

/**
 * Original synthetic exercise catalogue authored specifically for Physical Tracker.
 * Contains no ExerciseDB text and no Gym visual media.
 */
object StarterCatalogue {

    val exercises: List<Exercise> = listOf(
        // Chest
        Exercise("pt-bench-bar", "Barbell Flat Bench Press", "Chest", "Barbell", "Pectorals", listOf("Triceps", "Front Delts"),
            description = "Horizontal barbell press for upper-body pushing strength.",
            cues = listOf("Plant feet flat", "Keep shoulder blades tucked", "Lower to mid-chest and press smoothly")),
        Exercise("pt-incline-db", "Incline Dumbbell Press", "Chest", "Dumbbell", "Upper Chest", listOf("Front Delts", "Triceps"),
            description = "30-degree bench press emphasizing upper pectorals.",
            cues = listOf("Set bench to 30 degrees", "Control the descent", "Press without clanging dumbbells")),
        Exercise("pt-pushup", "Standard Push-Up", "Chest", "Bodyweight", "Pectorals", listOf("Triceps", "Core"),
            description = "Bodyweight horizontal press anywhere with zero kit.",
            cues = listOf("Keep body in a rigid line", "Lower chest close to floor", "Drive through full palms")),
        Exercise("pt-cable-fly", "Cable Chest Fly", "Chest", "Cable", "Pectorals", listOf("Front Delts"),
            description = "Constant-tension chest isolation through horizontal adduction."),

        // Back
        Exercise("pt-lat-pulldown", "Wide-Grip Lat Pulldown", "Back", "Cable", "Lats", listOf("Biceps", "Upper Back"),
            description = "Vertical pulling pattern building lat width and upper-back control.",
            cues = listOf("Pull elbows toward hips", "Keep chest lifted", "Control the bar back up")),
        Exercise("pt-row-bar", "Bent-Over Barbell Row", "Back", "Barbell", "Upper Back", listOf("Lats", "Biceps", "Lower Back"),
            description = "Hinge-based horizontal pull for back thickness and posture.",
            cues = listOf("Brace core", "Maintain flat neutral spine", "Row to lower ribs")),
        Exercise("pt-row-db", "One-Arm Dumbbell Row", "Back", "Dumbbell", "Lats", listOf("Upper Back", "Biceps"),
            description = "Unilateral row allowing full scapular reach and squeeze."),
        Exercise("pt-pullup-assist", "Assisted Pull-Up Machine", "Back", "Machine", "Lats", listOf("Biceps"),
            assisted = true,
            description = "Counterweight vertical pull. Lower assistance weight means stronger reps."),
        Exercise("pt-face-pull", "Rope Face Pull", "Back", "Cable", "Rear Delts", listOf("Upper Back"),
            description = "Shoulder-health pull targeting rear delts and external rotators."),

        // Shoulders
        Exercise("pt-ohp-bar", "Standing Overhead Press", "Shoulders", "Barbell", "Front Delts", listOf("Triceps", "Side Delts", "Core"),
            description = "Vertical barbell press building shoulder and overhead stability."),
        Exercise("pt-lat-raise", "Dumbbell Lateral Raise", "Shoulders", "Dumbbell", "Side Delts", listOf("Traps"),
            description = "Isolation raise for lateral shoulder width."),

        // Legs
        Exercise("pt-squat-bar", "Barbell Back Squat", "Legs", "Barbell", "Quads", listOf("Glutes", "Adductors", "Core"),
            description = "Foundational lower-body squat pattern for total leg strength."),
        Exercise("pt-rdl-bar", "Romanian Deadlift", "Legs", "Barbell", "Hamstrings", listOf("Glutes", "Lower Back"),
            description = "Controlled hip hinge targeting hamstrings and glutes."),
        Exercise("pt-leg-press", "45-Degree Leg Press", "Legs", "Machine", "Quads", listOf("Glutes"),
            description = "Supported lower-body press for focused quad volume."),
        Exercise("pt-leg-curl", "Seated Leg Curl", "Legs", "Machine", "Hamstrings",
            description = "Knee-flexion isolation emphasizing lengthened hamstrings."),
        Exercise("pt-lunge-db", "Walking Dumbbell Lunge", "Legs", "Dumbbell", "Quads", listOf("Glutes", "Hamstrings"),
            description = "Dynamic unilateral leg exercise challenging balance and hip strength."),
        Exercise("pt-calf-raise", "Standing Calf Raise", "Legs", "Machine", "Calves",
            description = "Full-stretch plantarflexion for calf development."),

        // Arms
        Exercise("pt-curl-db", "Alternating Dumbbell Curl", "Arms", "Dumbbell", "Biceps", listOf("Forearms"),
            description = "Classic elbow-flexion curl for biceps."),
        Exercise("pt-curl-cable", "Cable Hammer Curl", "Arms", "Cable", "Brachialis", listOf("Biceps", "Forearms"),
            description = "Neutral-grip cable curl with constant tension."),
        Exercise("pt-tri-pushdown", "Cable Triceps Pushdown", "Arms", "Cable", "Triceps",
            description = "Smooth rope or bar extension locking out at the bottom."),
        Exercise("pt-tri-overhead", "Overhead Rope Extension", "Arms", "Cable", "Triceps",
            description = "Long-head triceps extension from an overhead stretch."),

        // Core & Cardio
        Exercise("pt-plank", "Forearm Plank", "Core", "Bodyweight", "Abs", listOf("Obliques", "Lower Back"),
            mode = SetMode.TIME,
            description = "Isometric anterior-core brace timed in seconds."),
        Exercise("pt-dead-hang", "Dead Hang", "Core", "Bodyweight", "Forearms", listOf("Lats", "Shoulders"),
            mode = SetMode.TIME,
            description = "Passive bar hang for grip endurance and shoulder decompression."),
        Exercise("pt-incline-walk", "Incline Treadmill Walk", "Cardio", "Machine", "Cardio", listOf("Calves", "Glutes"),
            mode = SetMode.CARDIO,
            description = "Steady-state low-impact incline walk.")
    )

    val byId: Map<String, Exercise> = exercises.associateBy { it.id }

    fun bodyParts(): List<String> = exercises.map { it.bodyPart }.distinct().sorted()
    fun equipmentTypes(): List<String> = exercises.map { it.equipment }.distinct().sorted()

    private fun slot(id: String, sets: Int, reps: Int, weight: Double, inc: Double = 2.5, policy: ProgPolicy = ProgPolicy.LINEAR): RoutineSlot {
        val ex = byId.getValue(id)
        return RoutineSlot(
            exerciseId = id,
            exerciseName = ex.name,
            sets = sets,
            reps = if (ex.mode == SetMode.TIME) 0 else reps,
            repsMin = if (policy == ProgPolicy.DOUBLE) (reps - 4).coerceAtLeast(4) else null,
            seconds = if (ex.mode == SetMode.TIME) reps else null,
            weight = weight,
            increment = inc,
            mode = ex.mode,
            policy = if (ex.mode == SetMode.TIME) ProgPolicy.TIME else policy,
            assisted = ex.assisted
        )
    }

    fun pplPlan(): Pair<List<Routine>, Map<Int, String>> {
        val push = Routine(
            id = "tpl-push",
            name = "Push Day",
            accentTag = "chest",
            slots = listOf(
                slot("pt-bench-bar", 4, 8, 60.0),
                slot("pt-incline-db", 3, 10, 20.0, inc = 2.0, policy = ProgPolicy.DOUBLE),
                slot("pt-ohp-bar", 3, 8, 35.0),
                slot("pt-lat-raise", 3, 12, 8.0, inc = 1.0, policy = ProgPolicy.DOUBLE),
                slot("pt-tri-pushdown", 3, 12, 22.5, policy = ProgPolicy.DOUBLE)
            )
        )
        val pull = Routine(
            id = "tpl-pull",
            name = "Pull Day",
            accentTag = "back",
            slots = listOf(
                slot("pt-lat-pulldown", 4, 10, 50.0),
                slot("pt-row-bar", 4, 8, 55.0),
                slot("pt-face-pull", 3, 15, 15.0, inc = 2.5, policy = ProgPolicy.DOUBLE),
                slot("pt-curl-db", 3, 10, 12.0, inc = 1.0, policy = ProgPolicy.DOUBLE),
                slot("pt-dead-hang", 2, 45, 0.0)
            )
        )
        val legs = Routine(
            id = "tpl-legs",
            name = "Leg Day",
            accentTag = "legs",
            slots = listOf(
                slot("pt-squat-bar", 4, 8, 70.0),
                slot("pt-rdl-bar", 3, 10, 60.0),
                slot("pt-leg-press", 3, 12, 110.0, inc = 5.0),
                slot("pt-leg-curl", 3, 12, 40.0, policy = ProgPolicy.DOUBLE),
                slot("pt-calf-raise", 4, 15, 50.0, inc = 5.0)
            )
        )
        // Monday=1, Wednesday=3, Friday=5
        return listOf(push, pull, legs) to mapOf(1 to push.id, 3 to pull.id, 5 to legs.id)
    }

    fun upperLowerPlan(): Pair<List<Routine>, Map<Int, String>> {
        val upper = Routine(
            id = "tpl-upper",
            name = "Upper Body",
            accentTag = "chest",
            slots = listOf(
                slot("pt-bench-bar", 3, 8, 60.0),
                slot("pt-lat-pulldown", 3, 10, 50.0),
                slot("pt-ohp-bar", 3, 8, 35.0),
                slot("pt-row-db", 3, 10, 22.0, inc = 2.0),
                slot("pt-curl-db", 2, 12, 12.0, inc = 1.0, policy = ProgPolicy.DOUBLE),
                slot("pt-tri-overhead", 2, 12, 17.5, policy = ProgPolicy.DOUBLE)
            )
        )
        val lower = Routine(
            id = "tpl-lower",
            name = "Lower Body",
            accentTag = "legs",
            slots = listOf(
                slot("pt-squat-bar", 3, 8, 70.0),
                slot("pt-rdl-bar", 3, 10, 60.0),
                slot("pt-lunge-db", 3, 10, 14.0, inc = 2.0),
                slot("pt-leg-curl", 3, 12, 40.0),
                slot("pt-plank", 3, 45, 0.0)
            )
        )
        return listOf(upper, lower) to mapOf(1 to upper.id, 2 to lower.id, 4 to upper.id, 5 to lower.id)
    }
}
