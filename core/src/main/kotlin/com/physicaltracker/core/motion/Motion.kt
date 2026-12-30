package com.physicaltracker.core.motion

import java.time.Instant
import java.time.ZoneId
import kotlin.math.*

enum class Mode(val label: String, val met: Double) {
    WALK("Walk", 3.5), RUN("Run", 8.0), CYCLE("Cycle", 4.0),
    CARDIO("Indoor cardio", 5.0), OTHER("Other", 0.0), GYM("Strength", 3.5)
}

data class Span(val id: String, val start: Long, val end: Long, val mode: Mode,
    val steps: Int? = null, val meters: Double? = null, val source: String = "REVO Motion") {
    val duration get() = end - start
    fun split(zone: ZoneId): List<Pair<String, Span>> {
        if (end <= start || start <= 0 || duration > 14L * 86400000) return emptyList()
        return buildList {
            var cursor = start
            while (cursor < end) {
                val day = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
                val stop = min(end, day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                // A boundary-spanning aggregate has no per-step distribution.
                val whole = start == cursor && stop == end
                add(day.toString() to copy(start = cursor, end = stop,
                    steps = steps.takeIf { whole }, meters = meters.takeIf { whole }))
                cursor = stop
            }
        }
    }
}

interface MotionProvider {
    fun sample(time: Long, count: Int, inVehicle: Boolean = false): Span?
}

/** Only short, contiguous, physically plausible batches can establish locomotion. */
class Cadence : MotionProvider {
    private var start = 0L
    private var last = 0L
    private var steps = 0
    private var mode: Mode? = null
    override fun sample(time: Long, count: Int, inVehicle: Boolean): Span? {
        if (time <= last) return null
        val gap = time - last
        if (inVehicle || count <= 0 || gap > 4000 || gap < 200 || count * 1000L > gap * 4 ||
            time - start > 60000) {
            start = if (!inVehicle && count > 0 && gap in 200..4000 && count*1000L <= gap*4 && mode != null) last else time
            steps = if (start < time) count else 0
            mode = null
            last = if (inVehicle || count <= 0) 0 else time
            return null
        }
        if (last == 0L) { start = time; last = time; return null }
        last = time
        steps += count
        val elapsed = time - start
        if (elapsed < 3000 || steps < 4 || steps * 1000L < elapsed) return null
        val next = if (steps * 60000L >= elapsed * 150) Mode.RUN else Mode.WALK
        mode = next
        return Span("auto-$start", start, time, next, steps)
    }
}

data class Fix(val time: Long, val lat: Double, val lon: Double, val accuracy: Float)

object Motion {
    fun segment(a: Fix, b: Fix, mode: Mode): Double? {
        val dt = (b.time - a.time) / 1000.0
        if (dt !in 1.0..30.0 || listOf(a,b).any {
            it.accuracy !in 0.1f..25f || it.lat !in -90.0..90.0 || it.lon !in -180.0..180.0
        }) return null
        val rad = PI / 180
        val h = sin((a.lat-b.lat)*rad/2).pow(2) +
            cos(a.lat*rad)*cos(b.lat*rad)*sin((a.lon-b.lon)*rad/2).pow(2)
        val distance = 12742000 * asin(sqrt(h.coerceIn(0.0,1.0)))
        val limit = when(mode) { Mode.WALK -> 3.3; Mode.RUN -> 10.0; Mode.CYCLE -> 22.0; else -> return null }
        return distance.takeIf { it >= max(3.0, max(a.accuracy,b.accuracy).toDouble()) && it/dt in 0.5..limit }
    }

    fun calories(mode: Mode, ms: Long, kg: Float, meters: Double? = null): Double? {
        if (kg !in 25f..300f || ms <= 0 || mode.met <= 0) return null
        val speed = (meters ?: 0.0) * 3600 / ms
        val met = when {
            mode == Mode.WALK && speed >= 5.6 -> 4.8
            mode == Mode.RUN && speed >= 9.6 -> 9.8
            mode == Mode.CYCLE && speed >= 16 -> 6.8
            else -> mode.met
        }
        return (met - 1) * 3.5 * kg / 200 * ms / 60000
    }

    // Sweep interval endpoints. Recorded sessions supersede gym and automatic samples.
    fun energy(spans: List<Span>, kg: Float): Double? {
        if (kg !in 25f..300f) return null
        val events = sortedMapOf<Long, MutableList<Pair<Span,Boolean>>>()
        for (s in spans.distinctBy { it.id }) {
            if (s.duration <= 0 || s.mode == Mode.OTHER) continue
            events.getOrPut(s.start) { mutableListOf() }.add(s to true)
            events.getOrPut(s.end) { mutableListOf() }.add(s to false)
        }
        if (events.isEmpty()) return null
        val active = mutableSetOf<Span>()
        var kcal = 0.0
        var previous = events.firstKey()
        for ((time, changes) in events) {
            active.maxByOrNull { when (it.source) {
                "GPS" -> 4; "Timed" -> 3; "Local workout" -> 2; else -> 1
            }}?.let { s ->
                kcal += (calories(s.mode, s.duration, kg, s.meters) ?: 0.0) * (time-previous) / s.duration
            }
            for ((s, add) in changes) if (add) active.add(s) else active.remove(s)
            previous = time
        }
        return kcal
    }
}
