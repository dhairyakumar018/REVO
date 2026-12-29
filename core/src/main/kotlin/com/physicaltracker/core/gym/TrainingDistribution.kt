package com.physicaltracker.core.gym

import java.time.LocalDate

enum class MuscleRegion(
    val label: String,
    val isFront: Boolean,
    val isBack: Boolean,
    val description: String,
    val atlasKeys: List<String>
) {
    CHEST(
        label = "Chest",
        isFront = true,
        isBack = false,
        description = "Pectoralis major and minor; horizontal pressing and shoulder adduction.",
        atlasKeys = listOf("chest")
    ),
    FRONT_DELTS(
        label = "Front Delts",
        isFront = true,
        isBack = false,
        description = "Anterior deltoid fibers assisting overhead and horizontal pressing.",
        atlasKeys = listOf("deltoids")
    ),
    SIDE_DELTS(
        label = "Side Delts",
        isFront = true,
        isBack = true,
        description = "Lateral deltoid fibers driving shoulder abduction and width.",
        atlasKeys = listOf("deltoids")
    ),
    REAR_DELTS(
        label = "Rear Delts",
        isFront = false,
        isBack = true,
        description = "Posterior deltoid fibers involved in horizontal pulling and external rotation.",
        atlasKeys = listOf("deltoids")
    ),
    BICEPS(
        label = "Biceps",
        isFront = true,
        isBack = false,
        description = "Elbow flexors and forearm supinators engaged in curls and pulls.",
        atlasKeys = listOf("biceps")
    ),
    TRICEPS(
        label = "Triceps",
        isFront = true,
        isBack = true,
        description = "Primary elbow extensors active across pressing and extensions.",
        atlasKeys = listOf("triceps")
    ),
    FOREARMS(
        label = "Forearms",
        isFront = true,
        isBack = true,
        description = "Wrist flexors, extensors, and grip musculature.",
        atlasKeys = listOf("forearm")
    ),
    TRAPS(
        label = "Trapezius",
        isFront = true,
        isBack = true,
        description = "Upper, middle, and lower trapezius supporting scapular control.",
        atlasKeys = listOf("trapezius")
    ),
    LATS(
        label = "Lats",
        isFront = false,
        isBack = true,
        description = "Latissimus dorsi powering vertical and horizontal pulling.",
        atlasKeys = listOf("upper-back")
    ),
    UPPER_BACK(
        label = "Upper Back",
        isFront = false,
        isBack = true,
        description = "Rhomboids and mid-traps stabilizing the shoulder blades.",
        atlasKeys = listOf("upper-back")
    ),
    LOWER_BACK(
        label = "Lower Back",
        isFront = false,
        isBack = true,
        description = "Spinal erectors bracing the torso during hinges and squats.",
        atlasKeys = listOf("lower-back")
    ),
    ABS(
        label = "Abdominals",
        isFront = true,
        isBack = false,
        description = "Rectus abdominis resisting spinal extension and flexing the trunk.",
        atlasKeys = listOf("abs")
    ),
    OBLIQUES(
        label = "Obliques",
        isFront = true,
        isBack = false,
        description = "Lateral core muscles controlling rotation and anti-lateral flexion.",
        atlasKeys = listOf("obliques")
    ),
    GLUTES(
        label = "Glutes",
        isFront = false,
        isBack = true,
        description = "Gluteus maximus, medius, and minimus driving hip extension.",
        atlasKeys = listOf("gluteal")
    ),
    QUADS(
        label = "Quadriceps",
        isFront = true,
        isBack = false,
        description = "Anterior thigh group extending the knee in squats and presses.",
        atlasKeys = listOf("quadriceps")
    ),
    HAMSTRINGS(
        label = "Hamstrings",
        isFront = false,
        isBack = true,
        description = "Posterior thigh group extending the hip and flexing the knee.",
        atlasKeys = listOf("hamstring")
    ),
    CALVES(
        label = "Calves",
        isFront = true,
        isBack = true,
        description = "Gastrocnemius and soleus driving ankle plantarflexion.",
        atlasKeys = listOf("calves")
    ),
    HIP_ABDUCTORS(
        label = "Hip Abductors",
        isFront = false,
        isBack = true,
        description = "Outer hip musculature stabilizing the pelvis and abducting the thigh.",
        atlasKeys = listOf("gluteal")
    ),
    HIP_ADDUCTORS(
        label = "Hip Adductors",
        isFront = true,
        isBack = true,
        description = "Inner thigh musculature drawing the legs toward midline.",
        atlasKeys = listOf("adductors")
    );

    companion object {
        fun fromMuscleName(name: String): List<MuscleRegion> {
            val n = name.trim().lowercase()
            return when {
                n.contains("upper chest") || n.contains("pectoral") || n == "chest" -> listOf(CHEST)
                n.contains("front delt") || n.contains("anterior delt") -> listOf(FRONT_DELTS)
                n.contains("side delt") || n.contains("lateral delt") -> listOf(SIDE_DELTS)
                n.contains("rear delt") || n.contains("posterior delt") -> listOf(REAR_DELTS)
                n.contains("shoulder") -> listOf(FRONT_DELTS, SIDE_DELTS)
                n.contains("bicep") || n.contains("brachialis") -> listOf(BICEPS)
                n.contains("tricep") -> listOf(TRICEPS)
                n.contains("forearm") || n.contains("grip") -> listOf(FOREARMS)
                n.contains("trap") || n.contains("levator scapulae") -> listOf(TRAPS)
                n.contains("lat") -> listOf(LATS)
                n.contains("upper back") || n.contains("rhomboid") -> listOf(UPPER_BACK)
                n.contains("lower back") || n.contains("erector") || n == "spine" -> listOf(LOWER_BACK)
                n == "back" -> listOf(LATS, UPPER_BACK)
                n.contains("oblique") || n.contains("serratus") -> listOf(OBLIQUES)
                n.contains("ab") && !n.contains("abductor") -> listOf(ABS)
                n.contains("core") || n.contains("hip flexor") -> listOf(ABS)
                n.contains("abductor") -> listOf(HIP_ABDUCTORS)
                n.contains("adductor") -> listOf(HIP_ADDUCTORS)
                n.contains("glute") -> listOf(GLUTES)
                n.contains("quad") -> listOf(QUADS)
                n.contains("hamstring") -> listOf(HAMSTRINGS)
                n.contains("calv") || n.contains("calf") || n.contains("shin") || n.contains("tibialis") -> listOf(CALVES)
                n == "legs" -> listOf(QUADS, HAMSTRINGS, GLUTES)
                else -> emptyList()
            }
        }

        fun forAtlasKey(key: String, isFront: Boolean): MuscleRegion? = when (key) {
            "chest" -> CHEST
            "deltoids" -> if (isFront) FRONT_DELTS else REAR_DELTS
            "biceps" -> BICEPS
            "triceps" -> TRICEPS
            "forearm" -> FOREARMS
            "trapezius" -> TRAPS
            "upper-back" -> UPPER_BACK
            "lower-back" -> LOWER_BACK
            "abs" -> ABS
            "obliques", "serratus" -> OBLIQUES
            "gluteal" -> GLUTES
            "quadriceps", "hip-flexors", "adductors" -> if (isFront) QUADS else HAMSTRINGS
            "hamstring" -> HAMSTRINGS
            "calves", "tibialis" -> CALVES
            else -> null
        }
    }
}

data class MuscleRegionStat(
    val region: MuscleRegion,
    val directSets: Int,
    val secondarySets: Int,
    val volume: Double,
    val sessionCount: Int,
    val weightedScore: Double,
    val intensity: Float
)

data class TrainingDistributionResult(
    val rangeDays: Int,
    val workoutCount: Int,
    val totalWorkingSets: Int,
    val byRegion: Map<MuscleRegion, MuscleRegionStat>,
    val balanceInsight: String?
) {
    /** Aggregates region intensities onto MIT MuscleMap SVG key names for front or back canvas rendering. */
    fun intensityByAtlasKey(isFront: Boolean): Map<String, Float> {
        val out = mutableMapOf<String, Float>()
        byRegion.forEach { (region, stat) ->
            if ((isFront && region.isFront) || (!isFront && region.isBack)) {
                region.atlasKeys.forEach { key ->
                    val prev = out[key] ?: 0f
                    if (stat.intensity > prev) out[key] = stat.intensity
                }
            }
        }
        return out
    }
}

/**
 * Pure domain calculation of logged training distribution across 17 anatomical muscle regions.
 *
 * Methodology:
 * - Only completed working sets (`done == true && phase == SetPhase.WORK`) count.
 * - Primary muscle regions receive +1.0 weighted credit per working set (`directSets`).
 * - Secondary muscle regions receive +0.5 weighted credit per working set (`secondarySets`).
 * - Normalized `intensity` is each region's weighted score divided by the highest region score in the window.
 *
 * Disclaimer: represents logged training distribution only — not physiological activation, soreness, or recovery.
 */
object TrainingDistribution {

    fun compute(
        workouts: List<Workout>,
        exerciseCatalogue: Map<String, Exercise>,
        today: LocalDate = LocalDate.now(),
        rangeDays: Int = 7
    ): TrainingDistributionResult {
        val cutoff = if (rangeDays <= 1) today else today.minusDays((rangeDays - 1).toLong())
        val inWindow = workouts.filter { w ->
            val d = runCatching { LocalDate.parse(w.date) }.getOrNull() ?: return@filter false
            !d.isBefore(cutoff) && !d.isAfter(today)
        }

        val direct = mutableMapOf<MuscleRegion, Int>()
        val secondary = mutableMapOf<MuscleRegion, Int>()
        val volume = mutableMapOf<MuscleRegion, Double>()
        val sessions = mutableMapOf<MuscleRegion, MutableSet<String>>()
        val score = mutableMapOf<MuscleRegion, Double>()
        var totalWorkingSets = 0

        for (w in inWindow) {
            for (entry in w.entries) {
                val workSets = entry.sets.filter { it.done && it.phase == SetPhase.WORK }
                if (workSets.isEmpty()) continue
                val setCount = workSets.size
                totalWorkingSets += setCount
                val setVolume = if (entry.assisted || entry.mode != SetMode.REPS) 0.0
                else workSets.sumOf { (it.weight ?: 0.0).coerceAtLeast(0.0) * (it.reps ?: 0).coerceAtLeast(0) }

                val ex = exerciseCatalogue[entry.exerciseId] ?: continue
                val primaryRegions = MuscleRegion.fromMuscleName(ex.primaryMuscle).ifEmpty {
                    MuscleRegion.fromMuscleName(ex.bodyPart)
                }.distinct()
                val secondaryRegions = ex.secondaryMuscles
                    .flatMap { MuscleRegion.fromMuscleName(it) }
                    .distinct()
                    .filterNot { it in primaryRegions }

                primaryRegions.forEach { r ->
                    direct[r] = (direct[r] ?: 0) + setCount
                    volume[r] = (volume[r] ?: 0.0) + setVolume
                    score[r] = (score[r] ?: 0.0) + setCount
                    sessions.getOrPut(r) { mutableSetOf() }.add(w.id)
                }
                secondaryRegions.forEach { r ->
                    secondary[r] = (secondary[r] ?: 0) + setCount
                    score[r] = (score[r] ?: 0.0) + setCount * 0.5
                    sessions.getOrPut(r) { mutableSetOf() }.add(w.id)
                }
            }
        }

        val maxScore = score.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
        val byRegion = MuscleRegion.entries.associateWith { r ->
            val s = score[r] ?: 0.0
            MuscleRegionStat(
                region = r,
                directSets = direct[r] ?: 0,
                secondarySets = secondary[r] ?: 0,
                volume = volume[r] ?: 0.0,
                sessionCount = sessions[r]?.size ?: 0,
                weightedScore = s,
                intensity = if (s > 0.0) (s / maxScore).toFloat().coerceIn(0.18f, 1f) else 0f
            )
        }

        val windowLabel = when (rangeDays) {
            1 -> "today"
            7 -> "this week"
            else -> "in the last $rangeDays days"
        }
        val pushSets = (direct[MuscleRegion.CHEST] ?: 0) + (direct[MuscleRegion.FRONT_DELTS] ?: 0)
        val pullSets = (direct[MuscleRegion.LATS] ?: 0) + (direct[MuscleRegion.UPPER_BACK] ?: 0) + (direct[MuscleRegion.REAR_DELTS] ?: 0)
        val legSets = (direct[MuscleRegion.QUADS] ?: 0) + (direct[MuscleRegion.HAMSTRINGS] ?: 0) + (direct[MuscleRegion.GLUTES] ?: 0)
        val insight = when {
            totalWorkingSets == 0 -> null
            pushSets >= pullSets + 4 -> "You logged more chest & front-shoulder direct sets ($pushSets) than back-focused sets ($pullSets) $windowLabel."
            pullSets >= pushSets + 4 -> "You logged more back-focused direct sets ($pullSets) than chest & front-shoulder sets ($pushSets) $windowLabel."
            legSets == 0 && totalWorkingSets >= 6 -> "No direct lower-body sets logged $windowLabel."
            else -> {
                val top = byRegion.values.maxByOrNull { it.weightedScore }
                if (top != null && top.weightedScore > 0.0) {
                    "Highest logged focus $windowLabel: ${top.region.label} (${top.directSets} direct, ${top.secondarySets} secondary sets)."
                } else null
            }
        }

        return TrainingDistributionResult(
            rangeDays = rangeDays,
            workoutCount = inWindow.size,
            totalWorkingSets = totalWorkingSets,
            byRegion = byRegion,
            balanceInsight = insight
        )
    }
}
