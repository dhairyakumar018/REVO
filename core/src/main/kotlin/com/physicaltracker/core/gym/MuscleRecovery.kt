package com.physicaltracker.core.gym

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.pow

enum class RecoveryStatus(val label: String) {
    READY("Ready"),
    RECOVERING("Recovering"),
    FATIGUED("Fatigued")
}

data class MuscleRecoveryState(
    val muscle: String,
    val fatigue: Double,
    val status: RecoveryStatus
)

/**
 * Estimates per-muscle recovery from completed working sets using exponential half-life decay.
 * Purely heuristic (not medical or physiological measurement).
 */
object MuscleRecovery {
    private const val SETS_PER_UNIT = 8.0
    private const val MAX_SETS_PER_SESSION = 12.0
    private const val MS_PER_HOUR = 3_600_000.0

    fun halfLifeHours(muscle: String): Double {
        val m = muscle.lowercase()
        return when {
            m.contains("quad") || m.contains("hamstring") || m.contains("glute") ||
                m.contains("calv") || m.contains("calf") || m.contains("lower back") ||
                m.contains("adductor") || m.contains("leg") -> 48.0
            m.contains("core") || m.contains("ab") || m.contains("oblique") ||
                m.contains("forearm") || m.contains("bicep") || m.contains("tricep") ||
                m.contains("brachialis") || m.contains("rear delt") || m.contains("side delt") -> 24.0
            else -> 30.0
        }
    }

    fun compute(
        workouts: List<Workout>,
        exerciseCatalogue: Map<String, Exercise>,
        nowMs: Long = System.currentTimeMillis()
    ): List<MuscleRecoveryState> {
        if (workouts.isEmpty()) return emptyList()
        val totals = mutableMapOf<String, Double>()

        for (w in workouts) {
            val wTimeMs = when {
                w.endMs > 0L -> w.endMs
                w.startMs > 0L -> w.startMs
                else -> runCatching {
                    LocalDate.parse(w.date).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }.getOrNull() ?: continue
            }
            val ageHours = ((nowMs - wTimeMs) / MS_PER_HOUR).coerceAtLeast(0.0)
            if (ageHours > 24.0 * 14.0) continue // negligible after 2 weeks

            val sessionSets = mutableMapOf<String, Double>()
            for (entry in w.entries) {
                val hardSets = entry.sets.count { it.done && it.phase == SetPhase.WORK }.toDouble()
                if (hardSets <= 0.0) continue
                val ex = exerciseCatalogue[entry.exerciseId] ?: continue
                sessionSets[ex.primaryMuscle] = (sessionSets[ex.primaryMuscle] ?: 0.0) + hardSets
                ex.secondaryMuscles.forEach { sec ->
                    sessionSets[sec] = (sessionSets[sec] ?: 0.0) + hardSets * 0.5
                }
            }

            sessionSets.forEach { (muscle, rawSets) ->
                val capped = rawSets.coerceAtMost(MAX_SETS_PER_SESSION)
                val hl = halfLifeHours(muscle)
                val decayed = (capped / SETS_PER_UNIT) * 0.5.pow(ageHours / hl)
                totals[muscle] = (totals[muscle] ?: 0.0) + decayed
            }
        }

        return totals.entries
            .map { (muscle, fatigue) ->
                val status = when {
                    fatigue > 0.5 -> RecoveryStatus.FATIGUED
                    fatigue >= 0.25 -> RecoveryStatus.RECOVERING
                    else -> RecoveryStatus.READY
                }
                MuscleRecoveryState(muscle, fatigue.coerceIn(0.0, 2.0), status)
            }
            .sortedByDescending { it.fatigue }
    }
}
