package com.physicaltracker.core.backup

import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.SetPhase
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.steps.StepDay
import java.time.LocalDate
import kotlin.math.roundToLong

object CsvCodec {
    private const val UTF8_BOM = "\uFEFF"

    val WORKOUT_COLUMNS = listOf(
        "date", "start_time", "end_time", "workout", "workout_note",
        "exercise", "exercise_id", "body_part", "superset_id", "set",
        "set_type", "side", "weight", "unit", "reps", "rpe", "rir", "seconds", "set_note"
    )

    private val FORMULA_PREFIX = charArrayOf('=', '+', '-', '@', '\t', '\r')
    private val NUMERIC_RE = Regex("^-?\\d.*")

    fun csvField(value: String?): String {
        if (value == null) return ""
        var s = value
        if (s.isNotEmpty() && s[0] in FORMULA_PREFIX && !NUMERIC_RE.matches(s)) {
            s = "'$s"
        }
        return if (s.any { it == ',' || it == '"' || it == '\r' || it == '\n' } || s.startsWith(' ') || s.endsWith(' ')) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else {
            s
        }
    }

    private fun line(cells: List<String>): String = cells.joinToString(",") { csvField(it) }

    private fun num(v: Double?): String {
        if (v == null || !v.isFinite()) return ""
        val rounded = (v * 1_000_000.0).roundToLong() / 1_000_000.0
        return if (rounded == rounded.roundToLong().toDouble()) rounded.roundToLong().toString()
        else rounded.toString()
    }

    fun exportWorkouts(workouts: List<Workout>, unit: WeightUnit): String {
        val sb = StringBuilder(UTF8_BOM)
        sb.append(line(WORKOUT_COLUMNS)).append("\r\n")
        for (w in workouts.sortedBy { it.date }) {
            for (e in w.entries) {
                var setNum = 0
                for (s in e.sets) {
                    if (!s.done) continue
                    setNum++
                    val setType = when {
                        s.phase == SetPhase.WARMUP -> "warmup"
                        s.failure -> "failure"
                        else -> "normal"
                    }
                    val cells = listOf(
                        w.date,
                        if (w.startMs > 0) w.startMs.toString() else "",
                        if (w.endMs > 0) w.endMs.toString() else "",
                        w.name,
                        w.note,
                        e.exerciseName,
                        e.exerciseId,
                        "", // body_part
                        "", // superset_id
                        setNum.toString(),
                        setType,
                        "", // side
                        num(s.weight),
                        unit.label,
                        s.reps?.toString() ?: "",
                        num(s.rpe),
                        num(s.rir),
                        s.seconds?.toString() ?: "",
                        s.note
                    )
                    sb.append(line(cells)).append("\r\n")
                }
            }
        }
        return sb.toString()
    }

    fun exportBodyweight(entries: List<BodyweightEntry>, unit: WeightUnit): String {
        val header = listOf("date", "weight_${unit.label}")
        val sb = StringBuilder(UTF8_BOM)
        sb.append(line(header)).append("\r\n")
        for (e in entries.sortedBy { it.date }) {
            if (!e.weight.isFinite() || e.weight <= 0.0) continue
            sb.append(line(listOf(e.date, num(e.weight)))).append("\r\n")
        }
        return sb.toString()
    }

    fun exportSteps(days: List<StepDay>): String {
        val sb = StringBuilder()
        for (d in days.sortedBy { it.date }) {
            sb.append(d.date).append(',').append(d.steps).append("\r\n")
        }
        return sb.toString()
    }

    fun importStepsCsv(text: String): StepCsvImportResult {
        val parsed = linkedMapOf<String, Int>()
        var failed = 0
        for (row in parseCsv(text)) {
            if (row.size < 2) { failed++; continue }
            val dateStr = row[0].trim()
            val steps = row[1].trim().toIntOrNull()
            if (dateStr.equals("date", ignoreCase = true)) continue
            if (steps == null || steps < 0 || runCatching { LocalDate.parse(dateStr) }.isFailure) {
                failed++
                continue
            }
            parsed[dateStr] = steps
        }
        return StepCsvImportResult(parsed.map { StepDay(it.key, it.value) }, failed)
    }

    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        val s = text.removePrefix(UTF8_BOM)
        val sep = detectDelimiter(s)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                quoted -> {
                    if (c == '"') {
                        if (i + 1 < s.length && s[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            quoted = false
                        }
                    } else {
                        field.append(c)
                    }
                }
                c == '"' && field.isEmpty() -> quoted = true
                c == sep -> {
                    row.add(field.toString())
                    field.setLength(0)
                }
                c == '\n' || c == '\r' -> {
                    if (c == '\r' && i + 1 < s.length && s[i + 1] == '\n') i++
                    row.add(field.toString())
                    field.setLength(0)
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        row.add(field.toString())
        if (row.any { it.isNotEmpty() }) rows.add(row)
        return rows
    }

    private fun detectDelimiter(s: String): Char {
        val end = s.indexOfFirst { it == '\r' || it == '\n' }.let { if (it < 0) s.length else it }
        val head = s.substring(0, end).replace(Regex("\"[^\"]*\""), "")
        return if (head.count { it == ';' } > head.count { it == ',' }) ';' else ','
    }
}
