package com.physicaltracker.app.ui

import com.physicaltracker.app.BuildConfig
import com.physicaltracker.app.health.IntensityReader
import com.physicaltracker.core.steps.ActivityDisplay
import com.physicaltracker.core.steps.DailyActivitySummary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Render on demand only. No Logcat, export, analytics or database writes.
internal fun activityDiagnostics(state: TrackerUiState, date: LocalDate, summary: DailyActivitySummary,
                                display: ActivityDisplay): String {
    if (!BuildConfig.DEBUG) return ""
    val zone = ZoneId.systemDefault()
    val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val records = state.healthRecords.filter { it.startMs < end && it.endMs > start &&
        it.recordType in setOf("INTENSITY", "ACTIVE_CALORIES", "DISTANCE", "DAY_ACTIVE_CALORIES",
            "DAY_DISTANCE", "AGG_EXERCISE_DURATION_TOTAL") }
    val sessions = state.importedWorkouts.filter { it.startMs < end && it.endMs > start }
    val local = state.workouts.filter { it.startMs < end && it.endMs > start && it.startMs > 0 }
    return buildString {
        appendLine("Debug · $date · $zone")
        appendLine("Intensity supported ${IntensityReader.available()}")
        appendLine("Granted ${state.hcGrantedPermissions.map { it.substringAfterLast('.') }}")
        appendLine("Records ${records.groupingBy { it.recordType }.eachCount()} · exercise ${sessions.size} · local ${local.size}")
        appendLine("Steps ${state.reconciledDaysByDate[date.toString()]}")
        appendLine("Time ${state.activeTimeDaysByDate[date.toString()]}")
        appendLine("Imported ${state.activityValues[date.toString()]}")
        appendLine("Step estimates ${summary.estimatedDistance} ${state.settings.distanceUnit.label}, ${summary.estimatedActivityCalories} kcal")
        appendLine("Displayed ${summary.steps} steps, ${summary.activeTimeMinutes} min, $display")
        if (display.distanceSource != "Health Connect") appendLine("No usable imported distance or local distance measurement.")
        if (display.energySource != "Health Connect") appendLine("No usable imported active energy or local energy measurement.")
        if (summary.activeTimeMinutes == null) appendLine("No timed records.")
        fun interval(name: String, from: Long, to: Long) {
            appendLine("$name ${Instant.ofEpochMilli(from)} – ${Instant.ofEpochMilli(to)} (${(to-from)/1000}s)")
        }
        local.forEach { interval("Local", it.startMs, it.endMs) }
        sessions.forEach { interval(it.dataOrigin, it.startMs, it.endMs) }
        records.forEach { interval("${it.recordType} ${it.dataOrigin} ${it.valueDouble ?: ""}${it.unit}", it.startMs, it.endMs) }
    }
}
