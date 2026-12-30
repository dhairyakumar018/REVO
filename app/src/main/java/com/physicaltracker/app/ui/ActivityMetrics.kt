package com.physicaltracker.app.ui

import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.core.steps.ActivityValues
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal fun dailyValues(records: List<ExternalHealthRecordEntity>): Map<String, ActivityValues> {
    val zone = ZoneId.systemDefault()
    return records.filter { it.recordType in activityTypes && it.valueDouble?.let { v -> v.isFinite() && v >= 0 } == true }
        .groupBy { it.localDate }.mapValues { (date, rows) ->
            val day = LocalDate.parse(date)
            val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            fun total(type: String): Double? {
                rows.firstOrNull { it.recordType == "DAY_$type" }?.let { return it.valueDouble }
                // Legacy cache or provider without grouped totals. Never invent a partial interval.
                val raw = rows.filter { it.recordType == type && it.endMs > it.startMs &&
                    it.startMs >= start && it.endMs <= end }.distinctBy { it.externalId }
                    .sortedWith(compareBy<ExternalHealthRecordEntity> { it.startMs }.thenByDescending { it.endMs }
                        .thenByDescending { it.lastModifiedMs }.thenBy { it.externalId })
                if (raw.isEmpty()) return null
                var cursor = start
                var sum = 0.0
                for (row in raw) {
                    if (row.startMs < cursor) continue
                    sum += requireNotNull(row.valueDouble)
                    cursor = row.endMs
                }
                return sum
            }
            ActivityValues(total("DISTANCE"), total("ACTIVE_CALORIES"))
        }
}

private val activityTypes = setOf("DAY_DISTANCE", "DAY_ACTIVE_CALORIES", "DISTANCE", "ACTIVE_CALORIES")

internal fun TrackerUiState.activityReport(first: LocalDate, last: LocalDate, steps: Map<String, Int>): String {
    val dates = generateSequence(first) { it.plusDays(1) }.takeWhile { it <= last }.map { it.toString() }.toList()
    val days = dates.map { (activityValues[it] ?: ActivityValues()).display(
        steps[it], settings.stepLengthCm, settings.userWeightKg, settings.distanceUnit, settings.runningCm) }
    val minutes = dates.mapNotNull { activeTimeDaysByDate[it]?.minutes }
    fun line(label: String, values: List<Double>, sources: List<String>, format: String): String {
        if (values.isEmpty()) return "$label · Unavailable"
        val source = sources.filterNot { it == "Unavailable" }.distinct().joinToString(" + ")
        return "$label ${String.format(Locale.getDefault(), format, values.sum())} · $source"
    }
    return listOf(
        "Recorded active time " + if (minutes.isEmpty()) "· Unavailable" else "${minutes.sum()} min",
        line("Distance", days.mapNotNull { it.distance }, days.map { it.distanceSource }, "%.2f ${settings.distanceUnit.label}"),
        line("Active calories", days.mapNotNull { it.kcal?.toDouble() }, days.map { it.energySource }, "%.0f kcal")
    ).joinToString("\n")
}
