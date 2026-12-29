package com.physicaltracker.core.backup

import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.health.ExternalHealthRecord
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.ImportedWorkoutSession
import com.physicaltracker.core.steps.HourlySlot
import com.physicaltracker.core.steps.StepAdjustment
import com.physicaltracker.core.steps.StepDay
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

object JsonBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun isValidIsoDate(s: String): Boolean =
        Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s) && runCatching { LocalDate.parse(s) }.isSuccess

    fun encode(snapshot: BackupSnapshot): String = json.encodeToString(snapshot)

    fun decodeAndSanitize(rawJson: String): DecodeResult {
        val parsed = json.decodeFromString<BackupSnapshot>(rawJson)
        if (parsed.format != BackupSnapshot.FORMAT_ID || parsed.version > BackupSnapshot.FORMAT_VERSION) {
            throw IllegalArgumentException("Unsupported backup format or version: ${parsed.format} v${parsed.version}")
        }

        var dropped = 0

        val validWorkouts = mutableListOf<Workout>()
        for (w in parsed.gym.workouts) {
            if (w.id.isBlank() || !isValidIsoDate(w.date)) {
                dropped++
                continue
            }
            validWorkouts.add(w)
        }

        val validBodyweight = mutableListOf<BodyweightEntry>()
        for (b in parsed.gym.bodyweight) {
            if (!isValidIsoDate(b.date) || !b.weight.isFinite() || b.weight <= 0.0) {
                dropped++
                continue
            }
            validBodyweight.add(b)
        }

        val validSteps = mutableListOf<StepDay>()
        for (d in parsed.steps.days) {
            if (!isValidIsoDate(d.date) || d.steps < 0) {
                dropped++
                continue
            }
            validSteps.add(d)
        }

        val validSlots = mutableListOf<HourlySlot>()
        for (s in parsed.steps.slots) {
            if (!isValidIsoDate(s.date) || s.slot !in 0..23 || s.steps < 0) {
                dropped++
                continue
            }
            validSlots.add(s)
        }

        val validAdjust = mutableListOf<StepAdjustment>()
        for (a in parsed.steps.adjustments) {
            if (!isValidIsoDate(a.date) || a.minuteOfDay !in 0..1440) {
                dropped++
                continue
            }
            validAdjust.add(a)
        }

        val cleanHc = parsed.healthConnect?.let { hc ->
            val validRecs = mutableListOf<ExternalHealthRecord>()
            for (r in hc.records) {
                if (r.externalId.isBlank() || !isValidIsoDate(r.localDate)) {
                    dropped++
                } else {
                    validRecs.add(r)
                }
            }
            val validHcWorkouts = mutableListOf<ImportedWorkoutSession>()
            for (w in hc.workouts) {
                if (w.externalId.isBlank() || !isValidIsoDate(w.localDate)) {
                    dropped++
                } else {
                    validHcWorkouts.add(w)
                }
            }
            val validHcSteps = mutableListOf<ExternalStepDaySummary>()
            for (d in hc.stepDays) {
                if (!isValidIsoDate(d.date) || d.steps < 0) {
                    dropped++
                } else {
                    validHcSteps.add(d)
                }
            }
            HealthConnectBackupPayload(validRecs, validHcWorkouts, validHcSteps)
        }

        val clean = parsed.copy(
            gym = parsed.gym.copy(workouts = validWorkouts, bodyweight = validBodyweight),
            steps = parsed.steps.copy(days = validSteps, slots = validSlots, adjustments = validAdjust),
            healthConnect = cleanHc
        )
        return DecodeResult(clean, dropped)
    }
}
