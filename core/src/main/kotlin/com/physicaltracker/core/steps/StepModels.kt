package com.physicaltracker.core.steps

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

@Serializable
enum class DistanceUnit(val label: String) {
    KM("km"),
    MI("mi")
}

@Serializable
data class StepDay(
    val date: String,
    val steps: Int
)

@Serializable
data class HourlySlot(
    val date: String,
    val slot: Int,
    val steps: Int
)

@Serializable
data class StepAdjustment(
    val date: String,
    val minuteOfDay: Int,
    val delta: Int
)

@Serializable
data class DayStartRule(
    val hour: Int = 0,
    val prevHour: Int = 0,
    val switchMs: Long = 0L
) {
    companion object {
        val PRESETS = listOf(22, 23, 0, 1, 2, 3, 4)
    }
}

enum class ReportKind { WEEK, MONTH, YEAR, CUSTOM }
enum class ReportBucket { DAY, WEEK, MONTH }

data class ReportPeriod(
    val kind: ReportKind,
    val start: LocalDate,
    val end: LocalDate
) {
    val days: Int get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    fun previous(): ReportPeriod = when (kind) {
        ReportKind.WEEK -> week(start.minusDays(7))
        ReportKind.MONTH -> month(YearMonth.from(start).minusMonths(1))
        ReportKind.YEAR -> year(start.year - 1)
        ReportKind.CUSTOM -> ReportPeriod(kind, start.minusDays(days.toLong()), start.minusDays(1))
    }

    fun next(): ReportPeriod = when (kind) {
        ReportKind.WEEK -> week(start.plusDays(7))
        ReportKind.MONTH -> month(YearMonth.from(start).plusMonths(1))
        ReportKind.YEAR -> year(start.year + 1)
        ReportKind.CUSTOM -> ReportPeriod(kind, end.plusDays(1), end.plusDays(days.toLong()))
    }

    companion object {
        fun week(start: LocalDate) = ReportPeriod(ReportKind.WEEK, start, start.plusDays(6))
        fun month(ym: YearMonth) = ReportPeriod(ReportKind.MONTH, ym.atDay(1), ym.atEndOfMonth())
        fun year(year: Int) = ReportPeriod(ReportKind.YEAR, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
        fun containing(kind: ReportKind, date: LocalDate, firstDow: DayOfWeek): ReportPeriod = when (kind) {
            ReportKind.WEEK -> week(date.with(TemporalAdjusters.previousOrSame(firstDow)))
            ReportKind.MONTH -> month(YearMonth.from(date))
            ReportKind.YEAR -> year(date.year)
            ReportKind.CUSTOM -> ReportPeriod(kind, date.minusDays(6), date)
        }
    }
}

class DaySeries(val firstDay: LocalDate, val steps: IntArray) {
    val lastDay: LocalDate get() = firstDay.plusDays((steps.size - 1).toLong())
    private val prefixTotal = LongArray(steps.size + 1)
    private val prefixLogged = IntArray(steps.size + 1)

    init {
        for (i in steps.indices) {
            prefixTotal[i + 1] = prefixTotal[i] + steps[i].coerceAtLeast(0)
            prefixLogged[i + 1] = prefixLogged[i] + if (steps[i] >= 0) 1 else 0
        }
    }

    val isEmpty: Boolean get() = steps.isEmpty()
    private fun idx(d: LocalDate): Int = ChronoUnit.DAYS.between(firstDay, d).toInt()
    fun stepsOn(d: LocalDate): Int {
        val i = idx(d)
        return if (i in steps.indices) steps[i] else -1
    }

    private fun clamp(from: LocalDate, to: LocalDate): Pair<Int, Int>? {
        if (isEmpty) return null
        val a = idx(from).coerceAtLeast(0)
        val b = idx(to).coerceAtMost(steps.size - 1)
        return if (a > b) null else a to b
    }

    fun total(from: LocalDate, to: LocalDate): Long =
        clamp(from, to)?.let { (a, b) -> prefixTotal[b + 1] - prefixTotal[a] } ?: 0L

    fun logged(from: LocalDate, to: LocalDate): Int =
        clamp(from, to)?.let { (a, b) -> prefixLogged[b + 1] - prefixLogged[a] } ?: 0

    companion object {
        fun fromDays(days: List<StepDay>): DaySeries {
            val valid = days
                .mapNotNull { d -> runCatching { LocalDate.parse(d.date) to d.steps.coerceAtLeast(0) }.getOrNull() }
                .sortedBy { it.first }
            if (valid.isEmpty()) return DaySeries(LocalDate.now(), IntArray(0))
            val first = valid.first().first
            val last = valid.last().first
            val span = (ChronoUnit.DAYS.between(first, last) + 1).toInt()
            val arr = IntArray(span) { -1 }
            for ((d, s) in valid) {
                arr[ChronoUnit.DAYS.between(first, d).toInt()] = s
            }
            return DaySeries(first, arr)
        }
    }
}

data class ReportBar(
    val start: LocalDate,
    val end: LocalDate,
    val steps: Long,
    val loggedDays: Int,
    val avgPerDay: Int,
    val inProgress: Boolean
)

data class PeriodDelta(
    val percent: Int,
    val previous: ReportPeriod,
    val paceBased: Boolean
)

data class PeriodReport(
    val period: ReportPeriod,
    val bucket: ReportBucket,
    val inProgress: Boolean,
    val totalSteps: Long,
    val loggedDays: Int,
    val expectedDays: Int,
    val avgPerDay: Int,
    val goal: Int,
    val goalDays: Int,
    val bestDay: Pair<LocalDate, Int>?,
    val longestGoalRun: Int,
    val bars: List<ReportBar>,
    val delta: PeriodDelta?
) {
    val isEmpty: Boolean get() = loggedDays == 0 || totalSteps == 0L
}

class DayPartStats(
    val steps: LongArray,
    val included: Int,
    val rowsInRange: Int
) {
    val total: Long get() = steps.sum()
    fun share(part: Int): Float = if (total == 0L) 0f else steps[part].toFloat() / total
    val leader: Int? get() = if (total == 0L) null else steps.indices.maxByOrNull { steps[it] }
}
