package com.physicaltracker.core.steps

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

object StepReports {

    fun bucketFor(period: ReportPeriod): ReportBucket = when (period.kind) {
        ReportKind.WEEK -> ReportBucket.DAY
        ReportKind.MONTH -> ReportBucket.WEEK
        ReportKind.YEAR -> ReportBucket.MONTH
        ReportKind.CUSTOM -> when {
            period.days <= 14 -> ReportBucket.DAY
            period.days <= 120 -> ReportBucket.WEEK
            else -> ReportBucket.MONTH
        }
    }

    fun build(
        series: DaySeries,
        period: ReportPeriod,
        today: LocalDate,
        goal: Int,
        firstDow: DayOfWeek = DayOfWeek.MONDAY
    ): PeriodReport {
        val inProgress = !period.start.isAfter(today) && !period.end.isBefore(today)
        val total = series.total(period.start, period.end)
        val logged = series.logged(period.start, period.end)
        val bucket = bucketFor(period)
        val spanEnd = if (period.end.isAfter(today)) today else period.end
        val firstDay = if (series.isEmpty) period.start else maxOf(period.start, series.firstDay)
        val expected = if (spanEnd.isBefore(firstDay)) 0 else (ChronoUnit.DAYS.between(firstDay, spanEnd) + 1).toInt()

        var best: Pair<LocalDate, Int>? = null
        var goalDays = 0
        var run = 0
        var longestRun = 0
        var d = period.start
        while (!d.isAfter(spanEnd)) {
            val v = series.stepsOn(d)
            if (v >= 0) {
                if (best == null || v > best.second) best = d to v
                if (goal > 0 && v >= goal) {
                    goalDays++
                    run++
                    if (run > longestRun) longestRun = run
                } else {
                    run = 0
                }
            } else {
                run = 0
            }
            d = d.plusDays(1)
        }

        return PeriodReport(
            period = period,
            bucket = bucket,
            inProgress = inProgress,
            totalSteps = total,
            loggedDays = logged,
            expectedDays = expected,
            avgPerDay = if (logged > 0) (total / logged).toInt() else 0,
            goal = goal,
            goalDays = goalDays,
            bestDay = best,
            longestGoalRun = longestRun,
            bars = bars(series, period, bucket, today, firstDow),
            delta = delta(series, period, today)
        )
    }

    private fun bars(
        series: DaySeries,
        period: ReportPeriod,
        bucket: ReportBucket,
        today: LocalDate,
        firstDow: DayOfWeek
    ): List<ReportBar> {
        val out = mutableListOf<ReportBar>()
        val weekEndDow = firstDow.minus(1)
        var a = period.start
        while (!a.isAfter(period.end)) {
            val b = when (bucket) {
                ReportBucket.DAY -> a
                ReportBucket.WEEK -> minOf(period.end, a.with(TemporalAdjusters.nextOrSame(weekEndDow)))
                ReportBucket.MONTH -> minOf(period.end, YearMonth.from(a).atEndOfMonth())
            }
            val t = series.total(a, b)
            val l = series.logged(a, b)
            out.add(
                ReportBar(
                    start = a,
                    end = b,
                    steps = t,
                    loggedDays = l,
                    avgPerDay = if (l > 0) (t / l).toInt() else 0,
                    inProgress = !a.isAfter(today) && !b.isBefore(today)
                )
            )
            a = b.plusDays(1)
        }
        return out
    }

    fun delta(series: DaySeries, period: ReportPeriod, today: LocalDate): PeriodDelta? {
        val prev = period.previous()
        val inProgress = !period.start.isAfter(today) && !period.end.isBefore(today)
        val curEnd: LocalDate
        val prevEnd: LocalDate
        if (inProgress) {
            val n = ChronoUnit.DAYS.between(period.start, today).toInt()
            if (n < 2) return null
            curEnd = period.start.plusDays(n - 1L)
            prevEnd = minOf(prev.end, prev.start.plusDays(n - 1L))
        } else {
            curEnd = period.end
            prevEnd = prev.end
        }
        val curLogged = series.logged(period.start, curEnd)
        val prevLogged = series.logged(prev.start, prevEnd)
        val prevSpan = (ChronoUnit.DAYS.between(prev.start, prevEnd) + 1).toInt()
        if (curLogged == 0 || prevLogged < ceil(prevSpan * 0.5).toInt().coerceAtLeast(1)) return null
        val cur = series.total(period.start, curEnd).toDouble() / curLogged
        val old = series.total(prev.start, prevEnd).toDouble() / prevLogged
        if (old <= 0.0) return null
        val pct = ((cur - old) / old * 100.0).roundToInt()
        if (abs(pct) >= 1000) return null
        return PeriodDelta(pct, prev, inProgress)
    }

    fun currentStreak(series: DaySeries, today: LocalDate, goal: Int): Int {
        if (goal <= 0 || series.isEmpty) return 0
        var streak = 0
        if (series.stepsOn(today) >= goal) streak++
        var d = today.minusDays(1)
        while (!d.isBefore(series.firstDay) && streak < 10_000) {
            if (series.stepsOn(d) >= goal) {
                streak++
                d = d.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    fun dayParts(
        period: ReportPeriod,
        today: LocalDate,
        rowOf: (LocalDate) -> IntArray?,
        totalOf: (LocalDate) -> Int
    ): DayPartStats {
        val sums = LongArray(4)
        var included = 0
        var rows = 0
        var d = period.start
        val end = if (period.end.isAfter(today)) today else period.end
        while (!d.isAfter(end)) {
            val total = totalOf(d)
            if (total >= 0) {
                rows++
                val r = rowOf(d)
                if (r != null && r.size >= 5 && r[4] > 0 && r[4].toLong() * 100L >= total.toLong() * 80L) {
                    included++
                    for (i in 0..3) sums[i] += r[i].toLong()
                }
            }
            d = d.plusDays(1)
        }
        return DayPartStats(sums, included, rows)
    }
}
