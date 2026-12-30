package com.physicaltracker.app.motion

import com.physicaltracker.app.data.MotionRow
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.motion.*
import com.physicaltracker.core.steps.ActivityValues
import java.time.ZoneId

fun MotionRow.movement(): List<Span> {
    if (meters == null) return listOf(span()).filter { it.duration > 0 }
    return route.splitToSequence(';').mapIndexedNotNull { i, line ->
        val values = line.split(',')
        if (values.size != 7) return@mapIndexedNotNull null
        val a = values[0].toLongOrNull() ?: return@mapIndexedNotNull null
        val b = values[3].toLongOrNull() ?: return@mapIndexedNotNull null
        if (a < start || b <= a || b > end) return@mapIndexedNotNull null
        Span("$id-$i", a, b, mode, meters = values[6].toDoubleOrNull(), source = "GPS")
    }.toList()
}

fun motionDays(rows: List<MotionRow>, gym: List<Workout>, zone: ZoneId = ZoneId.systemDefault()): Map<String,List<Span>> {
    val spans = rows.flatMap { it.movement() } + gym.filter { it.startMs > 0 && it.endMs > it.startMs }.map {
        Span("gym-${it.id}",it.startMs,it.endMs,Mode.GYM,source="Local workout")
    }
    return spans.flatMap { it.split(zone) }.groupBy({it.first},{it.second})
}

fun combineValues(imported: Map<String,ActivityValues>, days: Map<String,List<Span>>, kg: Float): Map<String,ActivityValues> =
    imported.toMutableMap().apply {
        days.forEach { (date, spans) ->
            val gps = spans.filter { it.source == "GPS" }.distinctBy { it.id }.mapNotNull { it.meters }
            val autoRuns = spans.filter { it.source == "REVO Motion" && it.mode == Mode.RUN }
            val timedRuns = spans.filter { it.source == "Timed" && it.mode == Mode.RUN }
            val running = timedRuns.sumOf { it.steps ?: 0 } + autoRuns.filter { auto ->
                timedRuns.none { it.start < auto.end && it.end > auto.start }
            }.sumOf { it.steps ?: 0 }
            put(date, (get(date) ?: ActivityValues()).copy(
                gpsMeters = gps.takeIf { it.isNotEmpty() }?.sum(),
                movementKcal = Motion.energy(spans, kg), runningSteps = running))
        }
    }
