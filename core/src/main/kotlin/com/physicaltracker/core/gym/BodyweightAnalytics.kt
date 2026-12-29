package com.physicaltracker.core.gym

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

data class WeeklyWeightBucket(
    val weekStartIso: String,
    val average: Double,
    val count: Int,
    val deltaFromPrevious: Double?,
    val entries: List<BodyweightEntry>
)

data class RateResult(
    val enough: Boolean,
    val count: Int,
    val perWeek: Double? = null,
    val percentPerWeek: Double? = null,
    val mean: Double? = null
)

object BodyweightAnalytics {
    const val RATE_WINDOW_DAYS = 21
    const val RATE_MIN_WEIGHINS = 6
    const val RATE_MIN_SPAN_DAYS = 10
    private const val DAY_MS = 86_400_000L

    fun weeklyWeights(
        entries: List<BodyweightEntry>,
        weekStart: DayOfWeek = DayOfWeek.MONDAY
    ): List<WeeklyWeightBucket> {
        val grouped = entries
            .filter { it.weight > 0.0 && runCatching { LocalDate.parse(it.date) }.isSuccess }
            .groupBy { entry ->
                LocalDate.parse(entry.date).with(TemporalAdjusters.previousOrSame(weekStart)).toString()
            }
            .toSortedMap()

        val result = mutableListOf<WeeklyWeightBucket>()
        var prevAvg: Double? = null
        for ((wk, list) in grouped) {
            val avg = list.sumOf { it.weight } / list.size
            val sortedEntries = list.sortedByDescending { it.date }
            result.add(
                WeeklyWeightBucket(
                    weekStartIso = wk,
                    average = avg,
                    count = list.size,
                    deltaFromPrevious = prevAvg?.let { avg - it },
                    entries = sortedEntries
                )
            )
            prevAvg = avg
        }
        return result.reversed()
    }

    private fun entryTimeMs(entry: BodyweightEntry): Long {
        if (entry.timestampMs > 0L) return entry.timestampMs
        return runCatching {
            LocalDate.parse(entry.date).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        }.getOrDefault(0L)
    }

    fun bodyweightAt(
        entries: List<BodyweightEntry>,
        targetMs: Long,
        maxGapDays: Int = 30
    ): Double? {
        val pts = entries
            .filter { it.weight > 0.0 }
            .map { entryTimeMs(it) to it.weight }
            .sortedBy { it.first }
        if (pts.isEmpty()) return null

        val limitMs = maxGapDays.toLong() * DAY_MS
        val before = pts.lastOrNull { it.first <= targetMs }
        val after = pts.firstOrNull { it.first > targetMs }
        val nearB = before?.takeIf { targetMs - it.first <= limitMs }
        val nearA = after?.takeIf { it.first - targetMs <= limitMs }

        return when {
            nearB != null && nearB.first == targetMs -> nearB.second
            nearB != null && nearA != null -> {
                val ratio = (targetMs - nearB.first).toDouble() / (nearA.first - nearB.first).toDouble()
                nearB.second + (nearA.second - nearB.second) * ratio
            }
            nearB != null -> nearB.second
            nearA != null -> nearA.second
            else -> null
        }
    }

    fun weightRate(
        entries: List<BodyweightEntry>,
        nowMs: Long,
        days: Int = RATE_WINDOW_DAYS
    ): RateResult {
        val today = Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).toLocalDate()
        val from = today.minusDays((days - 1).toLong())
        val pts = entries
            .mapNotNull { e ->
                val d = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return@mapNotNull null
                if (d.isBefore(from) || d.isAfter(today) || e.weight <= 0.0) return@mapNotNull null
                d.toEpochDay().toDouble() to e.weight
            }
        val n = pts.size
        if (n < RATE_MIN_WEIGHINS) return RateResult(enough = false, count = n)
        val span = pts.maxOf { it.first } - pts.minOf { it.first }
        if (span < RATE_MIN_SPAN_DAYS - 0.5) return RateResult(enough = false, count = n)

        val mx = pts.sumOf { it.first } / n
        val my = pts.sumOf { it.second } / n
        val denom = pts.sumOf { (it.first - mx) * (it.first - mx) }
        if (abs(denom) < 1e-9) return RateResult(enough = false, count = n)
        val slope = pts.sumOf { (it.first - mx) * (it.second - my) } / denom
        val perWeek = slope * 7.0
        return RateResult(
            enough = true,
            count = n,
            perWeek = perWeek,
            percentPerWeek = if (my > 0.0) perWeek / my * 100.0 else null,
            mean = my
        )
    }
}
