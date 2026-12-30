package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.activityReport
import com.physicaltracker.app.ui.components.ActivityRingColors
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.LineTrendChart
import com.physicaltracker.app.ui.components.MiniBarChart
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.BodyweightAnalytics
import com.physicaltracker.core.gym.MuscleRecovery
import com.physicaltracker.core.gym.MuscleRecoveryState
import com.physicaltracker.core.gym.OneRmCalculator
import com.physicaltracker.core.gym.PersonalRecordEvent
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.PrKind
import com.physicaltracker.core.gym.RecoveryStatus
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SetPhase
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutStreak
import com.physicaltracker.core.report.WeeklyActivityReport
import com.physicaltracker.core.report.WeeklyStepBar
import com.physicaltracker.core.steps.DaySeries
import com.physicaltracker.core.steps.ReportKind
import com.physicaltracker.core.steps.ReportPeriod
import com.physicaltracker.core.steps.SensorAvailability
import com.physicaltracker.core.steps.StepDay
import com.physicaltracker.core.steps.StepReports
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsScreen(
    state: TrackerUiState,
    initialTab: Int = 0,
    onLogBodyweight: (Double) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    onRepeatWorkout: (Workout) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var periodKind by remember { mutableStateOf(ReportKind.WEEK) }
    var periodAnchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedReportBarIdx by remember(periodKind, periodAnchor) { mutableStateOf(-1) }
    var breakdownMode by remember { mutableStateOf(0) } // 0 = Hourly, 1 = Daily
    var selectedHourIdx by remember { mutableStateOf(-1) }
    var inspectedStepDate by remember { mutableStateOf(LocalDate.now()) }
    var weightInput by remember { mutableStateOf("") }

    val today = remember { LocalDate.now() }
    var reportWeekAnchor by remember { mutableStateOf(today) }
    var selectedWeekBarIdx by remember(reportWeekAnchor) { mutableStateOf(-1) }
    var calendarMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedCalendarDate by remember { mutableStateOf<LocalDate?>(null) }
    var detailWorkout by remember { mutableStateOf<Workout?>(null) }

    val tabs = listOf("Overview", "Steps", "Body", "Lifts")
    val unitLabel = state.settings.weightUnit.label
    val numFmt = remember { NumberFormat.getIntegerInstance() }

    val effectiveStepDays = remember(state.stepDays, state.todayDate, state.todaySteps, state.sensorAvailability) {
        val hasTodayRow = state.stepDays.any { it.date == state.todayDate }
        if (hasTodayRow || state.todaySteps > 0 || state.sensorAvailability == SensorAvailability.AVAILABLE) {
            state.stepDays.filterNot { it.date == state.todayDate } + StepDay(state.todayDate, state.todaySteps)
        } else {
            state.stepDays
        }
    }

    val weeklyReport = remember(
        reportWeekAnchor,
        today,
        effectiveStepDays,
        state.workouts,
        state.activeTimeDaysByDate,
        state.settings.dailyStepGoal,
        state.sensorAvailability,
        state.settings.oneRmFormula
    ) {
        WeeklyActivityReport.build(
            weekContaining = reportWeekAnchor,
            today = today,
            stepDays = effectiveStepDays,
            workouts = state.workouts,
            stepGoal = state.settings.dailyStepGoal,
            sensorAvailable = state.sensorAvailability == SensorAvailability.AVAILABLE,
            firstDayOfWeek = DayOfWeek.MONDAY,
            oneRmFormula = state.settings.oneRmFormula,
            activeTimeByDate = state.activeTimeDaysByDate
        )
    }

    val allPrEvents = remember(state.workouts, state.settings.oneRmFormula) {
        PersonalRecords.computeBrokenPrEvents(state.workouts, state.settings.oneRmFormula)
    }
    val prsByWorkoutId = remember(allPrEvents) {
        allPrEvents.groupBy { it.workoutId }
    }

    val stepSeries = remember(effectiveStepDays) { DaySeries.fromDays(effectiveStepDays) }
    var customDays by remember { mutableStateOf(7L) }
    val period = remember(periodKind, periodAnchor, customDays) {
        if (periodKind == ReportKind.CUSTOM) ReportPeriod(periodKind, periodAnchor, periodAnchor.plusDays(customDays-1))
        else ReportPeriod.containing(periodKind, periodAnchor, DayOfWeek.MONDAY)
    }
    val report = remember(stepSeries, period, today, state.settings.dailyStepGoal) {
        StepReports.build(stepSeries, period, today, state.settings.dailyStepGoal, DayOfWeek.MONDAY)
    }
    val dayParts = remember(period, today, state.allSlotsByDate, stepSeries) {
        StepReports.dayParts(
            period = period,
            today = today,
            rowOf = { d ->
                val slots = state.allSlotsByDate[d.toString()] ?: return@dayParts null
                val morning = (5..11).sumOf { slots[it] }
                val afternoon = (12..16).sumOf { slots[it] }
                val evening = (17..20).sumOf { slots[it] }
                val night = ((21..23) + (0..4)).sumOf { slots[it] }
                intArrayOf(morning, afternoon, evening, night, morning + afternoon + evening + night)
            },
            totalOf = { d -> stepSeries.stepsOn(d) }
        )
    }
    val sortedBw = remember(state.bodyweight) { state.bodyweight.sortedBy { it.date } }
    val rate = remember(sortedBw) { BodyweightAnalytics.weightRate(sortedBw, System.currentTimeMillis()) }
    val trackedExIds = remember(state.workouts) {
        state.workouts.flatMap { w -> w.entries.map { it.exerciseId to it.exerciseName } }
            .distinctBy { it.first }
    }
    val workoutDates = remember(state.workouts) {
        state.workouts.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
    }
    val stepsByDate = remember(effectiveStepDays) {
        effectiveStepDays.associate { it.date to it.steps }
    }
    val exerciseMap = remember(state.exercises) { state.exercises.associateBy { it.id } }
    val recoveryStates = remember(state.workouts, exerciseMap) {
        MuscleRecovery.compute(state.workouts, exerciseMap)
    }
    val workoutsCountByDate = remember(state.workouts) {
        state.workouts.groupingBy { it.date }.eachCount()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Stats", style = MaterialTheme.typography.headlineLarge, color = c.label)
            Text("Weekly report, history & trends (separate gym & step records)", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(0.75.dp, c.hairline, CircleShape)
                    .padding(4.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) c.surfaceRaised else Color.Transparent)
                            .clickable(role = Role.Tab) { tab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = if (selected) c.label else c.labelSecondary
                        )
                    }
                }
            }
        }

        when (tab) {
            0 -> {
                // === 1. WEEKLY ACTIVITY REPORT CARD ===
                item {
                    val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
                    val weekRangeLabel = "${weeklyReport.weekStart.format(dateFmt)} – ${weeklyReport.weekEnd.format(dateFmt)}"
                    val canGoNext = weeklyReport.weekEnd.isBefore(today)
                    val activeBarIdx = when {
                        selectedWeekBarIdx in weeklyReport.stepBars.indices -> selectedWeekBarIdx
                        else -> weeklyReport.stepBars.indexOfFirst { it.isToday }
                            .takeIf { it >= 0 }
                            ?: weeklyReport.stepBars.indexOfLast { !it.isFuture && it.steps != null }
                    }
                    val activeBar = weeklyReport.stepBars.getOrNull(activeBarIdx)

                    CardShell(padding = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Weekly report", style = MaterialTheme.typography.titleMedium, color = c.label)
                                Text(weekRangeLabel, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { reportWeekAnchor = reportWeekAnchor.minusDays(7) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week", tint = c.labelSecondary)
                                }
                                IconButton(
                                    onClick = {
                                        val next = reportWeekAnchor.plusDays(7)
                                        reportWeekAnchor = if (next.isAfter(today)) today else next
                                    },
                                    enabled = canGoNext,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Next week",
                                        tint = if (canGoNext) c.labelSecondary else c.labelMuted.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }

                        // Status chips (honest partial / missing data labeling)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (weeklyReport.isPartialWeek) {
                                ReportBadge(text = "Partial week", color = c.warning)
                            }
                            if (state.sensorAvailability != SensorAvailability.AVAILABLE) {
                                ReportBadge(text = "Sensor unavailable", color = c.labelMuted)
                            } else if (weeklyReport.recordedStepDays < weeklyReport.expectedStepDays) {
                                ReportBadge(
                                    text = "${weeklyReport.recordedStepDays}/${weeklyReport.expectedStepDays} step days",
                                    color = c.labelMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Active selected bar readout
                        val barReadout = when {
                            activeBar == null -> "Tap a bar to inspect daily steps"
                            activeBar.isFuture -> "${activeBar.date.format(DateTimeFormatter.ofPattern("EEE d MMM"))} · upcoming"
                            activeBar.steps == null -> "${activeBar.date.format(DateTimeFormatter.ofPattern("EEE d MMM"))} · no record"
                            else -> "${activeBar.date.format(DateTimeFormatter.ofPattern("EEE d MMM"))} · ${numFmt.format(activeBar.steps)} steps"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (weeklyReport.hasAnyStepData) numFmt.format(weeklyReport.totalSteps) + " steps" else "No step data",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontFeatureSettings = "tnum"),
                                color = if (weeklyReport.hasAnyStepData) c.label else c.labelSecondary
                            )
                            Text(
                                text = barReadout,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = c.accentText
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        WeeklyReportStepChart(
                            bars = weeklyReport.stepBars,
                            goal = state.settings.dailyStepGoal,
                            highlightIndex = activeBarIdx,
                            onBarClick = { idx -> selectedWeekBarIdx = idx }
                        )

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = c.hairline, thickness = 0.75.dp)
                        Spacer(Modifier.height(12.dp))

                        // Workout count, volume, duration & PRs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactStatCell(
                                label = "Workouts",
                                value = "${weeklyReport.workoutCount}",
                                note = if (weeklyReport.activeTimeMinutes != null) "${weeklyReport.activeTimeMinutes}m recorded"
                                else if (weeklyReport.untimedWorkoutCount > 0) "${weeklyReport.untimedWorkoutCount} untimed"
                                else "no timed data",
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatCell(
                                label = "Volume",
                                value = if (weeklyReport.totalVolume > 0.0) {
                                    String.format(Locale.getDefault(), "%.1f t", weeklyReport.totalVolume / 1000.0)
                                } else "0 $unitLabel",
                                note = unitLabel,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatCell(
                                label = "PRs hit",
                                value = "${weeklyReport.personalRecords.size}",
                                note = if (weeklyReport.personalRecords.isEmpty()) "vs prior best" else "new bests",
                                valueColor = if (weeklyReport.personalRecords.isNotEmpty()) c.accentText else c.label,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (weeklyReport.personalRecords.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                weeklyReport.personalRecords.take(3).forEach { pr ->
                                    Text(
                                        text = "★ ${formatPrEvent(pr, unitLabel)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = c.accentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceRaised)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = weeklyReport.insight + "\n" + state.activityReport(weeklyReport.weekStart, weeklyReport.weekEnd, stepsByDate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                        }
                    }
                }

                // === 2. ALL-TIME SUMMARY DUO ===
                item {
                    val wkStreak = WorkoutStreak.compute(state.workouts, today, state.settings.freezeRule)
                    val totalSets = state.workouts.sumOf { w -> w.entries.sumOf { e -> e.sets.count { it.done } } }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardShell(modifier = Modifier.weight(1f), padding = 14.dp) {
                            Text("All-time workouts", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            Text("${state.workouts.size}", style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"), color = c.label)
                            Text("$totalSets sets · ${wkStreak.current} wk streak", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        CardShell(modifier = Modifier.weight(1f), padding = 14.dp) {
                            Text("Step streak", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            Text(
                                "${StepReports.currentStreak(stepSeries, today, state.settings.dailyStepGoal)} days",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"),
                                color = ActivityRingColors.stepsFor(c.isLight)
                            )
                            Text("${state.stepDays.size} days recorded", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                    }
                }

                // === 3. WORKOUT CALENDAR ===
                item {
                    WorkoutCalendarCard(
                        month = calendarMonth,
                        today = today,
                        workoutDates = workoutDates,
                        stepsByDate = stepsByDate,
                        selectedDate = selectedCalendarDate,
                        onPrevMonth = { calendarMonth = calendarMonth.minusMonths(1) },
                        onNextMonth = {
                            val next = calendarMonth.plusMonths(1)
                            if (!next.isAfter(YearMonth.from(today))) calendarMonth = next
                        },
                        onSelectDate = { d ->
                            selectedCalendarDate = if (selectedCalendarDate == d) null else d
                        },
                        workoutsForSelectedDate = selectedCalendarDate?.let { d ->
                            state.workouts.filter { it.date == d.toString() }
                        }.orEmpty(),
                        onOpenWorkout = { detailWorkout = it }
                    )
                }

                // === 3b. MUSCLE RECOVERY (EST.) ===
                item {
                    MuscleRecoveryCard(states = recoveryStates)
                }

                // === 3c. 16-WEEK TRAINING HEATMAP ===
                item {
                    TrainingHeatmapCard(today = today, workoutsCountByDate = workoutsCountByDate)
                }

                // === 4. FULL BROWSABLE WORKOUT HISTORY ===
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workout history", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Text("${state.workouts.size} logged", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    }
                }

                if (state.workouts.isEmpty()) {
                    item {
                        CardShell(padding = 18.dp) {
                            Text("No workouts logged yet", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Start a workout from Today or Plan to build your history, PRs, and weekly volume.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                        }
                    }
                } else {
                    items(state.workouts, key = { it.id }) { workout ->
                        val durationMin = PersonalRecords.workoutDurationMinutes(workout)
                        val setsCount = workout.entries.sumOf { e -> e.sets.count { it.done } }
                        val prCount = prsByWorkoutId[workout.id]?.size ?: 0
                        CardShell(
                            padding = 14.dp,
                            onClick = { detailWorkout = workout }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(workout.name, style = MaterialTheme.typography.titleMedium, color = c.label)
                                        if (prCount > 0) {
                                            ReportBadge(text = if (prCount == 1) "1 PR" else "$prCount PRs", color = c.accentText)
                                        }
                                    }
                                    val durText = durationMin?.let { "${it}m" } ?: "untimed"
                                    Text(
                                        "${workout.date} · $durText · ${workout.entries.size} ex · $setsCount sets · ${workout.completedVolume().toInt()} $unitLabel",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = c.labelSecondary
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onRepeatWorkout(workout) }) {
                                        Icon(Icons.Rounded.Replay, contentDescription = "Repeat ${workout.name}", tint = c.accentText)
                                    }
                                    IconButton(onClick = { onDeleteWorkout(workout.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${workout.name}", tint = c.labelMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                // === 5. IMPORTED HEALTH CONNECT WORKOUTS (kept strictly separate from native workouts) ===
                if (state.importedWorkouts.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Imported workouts", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text("${state.importedWorkouts.size} from Health Connect", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                    }
                    items(state.importedWorkouts.take(25), key = { "hc-w-${it.externalId}" }) { iw ->
                        CardShell(padding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            iw.title.ifBlank { iw.exerciseTypeLabel },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.label
                                        )
                                        ReportBadge(text = "Health Connect", color = ActivityRingColors.activeTimeFor(c.isLight))
                                    }
                                    val details = buildList {
                                        add(iw.localDate)
                                        add("${iw.durationMinutes}m")
                                        iw.repsTotal?.let { add("$it reps") }
                                        if (iw.lapsCount > 0) add("${iw.lapsCount} laps")
                                        if (iw.segmentsCount > 0) add("${iw.segmentsCount} segments")
                                    }.joinToString(" · ")
                                    Text(
                                        details,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = c.labelSecondary
                                    )
                                    Text(
                                        "Health Connect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.labelMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // === 6. IMPORTED HEALTH METRICS SUMMARY (only shown when real records exist) ===
                if (state.healthRecords.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        val latestByType = state.healthRecords
                            .filterNot { it.recordType in setOf("DISTANCE", "ACTIVE_CALORIES", "INTENSITY",
                                "DAY_DISTANCE", "DAY_ACTIVE_CALORIES", "AGG_EXERCISE_DURATION_TOTAL") }
                            .groupBy { it.recordType }
                            .mapValues { (_, list) -> list.maxByOrNull { it.startMs }!! }
                        CardShell(padding = 16.dp) {
                            Text("Health Connect metrics", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Latest imported readings from authorized categories. Informational only — not medical diagnoses.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.labelMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            latestByType.values.sortedBy { it.recordType }.take(12).forEach { rec ->
                                val label = rec.recordType.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                val valText = rec.valueDouble?.let {
                                    String.format(Locale.getDefault(), "%.1f %s", it, rec.unit)
                                } ?: "Recorded"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.label)
                                        Text("${rec.localDate} · ${rec.dataOrigin}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                                    }
                                    Text(
                                        valText,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                        color = c.accentText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Clean pill switcher: Week / Month / Year + period arrows
                item {
                    val canGoNext = period.end.isBefore(today)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(c.surface)
                                .border(0.75.dp, c.hairline, CircleShape)
                                .padding(4.dp)
                        ) {
                            listOf(ReportKind.WEEK to "Week", ReportKind.MONTH to "Month", ReportKind.YEAR to "Year").forEach { (kind, lbl) ->
                                val selected = periodKind == kind
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (selected) c.label else Color.Transparent)
                                        .clickable(role = Role.Tab) { periodKind = kind }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = if (selected) c.bg else c.labelSecondary)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(c.surface)
                                .border(0.75.dp, c.hairline, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { periodAnchor = period.previous().start },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous period", tint = c.label)
                            }
                            Text(
                                text = when (periodKind) {
                                    ReportKind.WEEK -> "${period.start.format(DateTimeFormatter.ofPattern("d MMM"))} – ${period.end.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}"
                                    ReportKind.MONTH -> period.start.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())).uppercase()
                                    ReportKind.YEAR -> period.start.year.toString()
                                    ReportKind.CUSTOM -> "${period.start} – ${period.end}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                                color = c.label
                            )
                            IconButton(
                                onClick = {
                                    val next = period.end.plusDays(1)
                                    periodAnchor = if (next.isAfter(today)) today else next
                                },
                                enabled = canGoNext,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next period", tint = if (canGoNext) c.label else c.labelMuted.copy(alpha = 0.4f))
                            }
                        }
                    }
                }

                // Best day / Goal reached / Longest goal run clean summary card
                item {
                    CardShell(padding = 16.dp) {
                        val bestDay = report.bestDay
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Best day", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            Text(
                                if (bestDay != null) "${bestDay.first} · ${numFmt.format(bestDay.second)}" else "—",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                color = c.label
                            )
                        }
                        HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Goal reached", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            Text(
                                "${report.goalDays} of ${report.expectedDays}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                color = c.label
                            )
                        }
                        HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Longest goal run", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            Text(
                                "${report.longestGoalRun} days",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                color = c.label
                            )
                        }
                    }
                }

                // Period bars card
                item {
                    CardShell(padding = 18.dp) {
                        Text(
                            if (periodKind == ReportKind.MONTH) "AVERAGE BY WEEK" else "${periodKind.name} TOTAL",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = c.labelMuted
                        )
                        Text(
                            numFmt.format(report.totalSteps),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                            color = c.label
                        )
                        com.physicaltracker.app.motion.CustomDates(period.start, period.end, today) { first, last ->
                            customDays = java.time.temporal.ChronoUnit.DAYS.between(first,last) + 1
                            periodAnchor = first
                            periodKind = ReportKind.CUSTOM
                            selectedReportBarIdx = -1
                        }
                        com.physicaltracker.app.motion.MotionHistory(state,period.start,period.end)
                        Text(state.activityReport(period.start, period.end, stepsByDate),
                            style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        Text(
                            "Avg ${numFmt.format(report.avgPerDay)}/day · ${report.loggedDays} logged days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelMuted
                        )
                        Spacer(Modifier.height(14.dp))
                        val barValues = report.bars.map { it.steps.toFloat() }
                        val barLabels = report.bars.map { b ->
                            when (periodKind) {
                                ReportKind.MONTH -> "${b.start.dayOfMonth}–${b.end.dayOfMonth}"
                                ReportKind.YEAR -> b.start.month.name.take(1)
                                else -> b.start.dayOfWeek.name.take(1)
                            }
                        }
                        val activeIdx = if (selectedReportBarIdx in report.bars.indices) selectedReportBarIdx
                        else report.bars.indexOfFirst { it.inProgress }
                        val activeBar = report.bars.getOrNull(activeIdx)
                        if (activeBar != null) {
                            val lbl = if (activeBar.start == activeBar.end) activeBar.start.toString()
                            else "${activeBar.start.toString().substring(5)}..${activeBar.end.toString().substring(5)}"
                            Text(
                                "$lbl · ${numFmt.format(activeBar.steps)} steps",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = c.accentText
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        MiniBarChart(
                            values = barValues,
                            labels = barLabels,
                            highlightIndex = activeIdx,
                            goalLine = if (periodKind == ReportKind.WEEK) state.settings.dailyStepGoal.takeIf { it > 0 }?.toFloat() else null,
                            onBarClick = { idx ->
                                selectedReportBarIdx = idx
                                report.bars.getOrNull(idx)?.let { bar ->
                                    if (bar.start == bar.end && !bar.start.isAfter(today)) {
                                        inspectedStepDate = bar.start
                                    }
                                }
                            },
                            description = "Step report bars; tap a bar to view its step count"
                        )
                    }
                }

                // Hourly / Daily toggle with floating tooltip pill reading REAL slots for inspectedStepDate
                item {
                    val slotsForDay = state.allSlotsByDate[inspectedStepDate.toString()] ?: IntArray(24)
                    val activeHour = if (selectedHourIdx in 0..23) selectedHourIdx else slotsForDay.indices.maxByOrNull { slotsForDay[it] } ?: 12
                    CardShell(padding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.surfaceRaised)
                                    .padding(3.dp)
                            ) {
                                listOf("Hourly", "Daily").forEachIndexed { idx, lbl ->
                                    val selected = breakdownMode == idx
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (selected) c.label else Color.Transparent)
                                            .clickable(role = Role.Tab) { breakdownMode = idx }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (selected) c.bg else c.labelSecondary)
                                    }
                                }
                            }
                            Text(
                                inspectedStepDate.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = c.labelMuted
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        if (breakdownMode == 0) {
                            val hStart = LocalDate.now().atTime(activeHour, 0).format(DateTimeFormatter.ofPattern("h:00 a"))
                            val hEnd = LocalDate.now().atTime((activeHour + 1) % 24, 0).format(DateTimeFormatter.ofPattern("h:00 a"))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.surfaceRaised)
                                    .border(0.75.dp, c.hairline, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    "$hStart–$hEnd · ${numFmt.format(slotsForDay[activeHour])} steps",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.label
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            MiniBarChart(
                                values = slotsForDay.map { it.toFloat() },
                                labels = listOf("12 AM", "12 PM", "12 AM"),
                                highlightIndex = activeHour,
                                onBarClick = { selectedHourIdx = it },
                                description = "Hourly step breakdown for $inspectedStepDate"
                            )
                            if (slotsForDay.sum() == 0) {
                                Spacer(Modifier.height(6.dp))
                                Text("No hourly step slots recorded for $inspectedStepDate.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                        } else {
                            val recent7 = (6L downTo 0L).map { offset ->
                                val d = inspectedStepDate.minusDays(offset)
                                d to (stepsByDate[d.toString()] ?: 0)
                            }
                            MiniBarChart(
                                values = recent7.map { it.second.toFloat() },
                                labels = recent7.map { it.first.dayOfWeek.name.take(1) },
                                highlightIndex = 6,
                                goalLine = state.settings.dailyStepGoal.takeIf { it > 0 }?.toFloat(),
                                onBarClick = { idx ->
                                    recent7.getOrNull(idx)?.first?.let { d ->
                                        if (!d.isAfter(today)) inspectedStepDate = d
                                    }
                                },
                                description = "Daily step bars ending on $inspectedStepDate"
                            )
                        }
                    }
                }

                // Time of day donut chart (Morning / Afternoon / Evening / Night)
                item {
                    TimeOfDayDonutCard(sums = dayParts.steps, includedDays = dayParts.included)
                }
            }

            2 -> {
                item {
                    CardShell(padding = 16.dp) {
                        Text("Log body weight ($unitLabel)", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = weightInput,
                                onValueChange = { weightInput = it },
                                label = { Text("Weight ($unitLabel)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val w = weightInput.toDoubleOrNull()
                                    if (w != null && w > 0.0) {
                                        onLogBodyweight(w)
                                        weightInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape
                            ) { Text("Log") }
                        }
                    }
                }

                item {
                    CardShell(padding = 16.dp) {
                        val latest = sortedBw.lastOrNull()?.weight
                        Text("Weight trend", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        Text(
                            if (latest != null) String.format(Locale.getDefault(), "%.1f %s", latest, unitLabel) else "—",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                            color = c.label
                        )
                        Text(
                            if (rate.enough && rate.perWeek != null)
                                String.format(Locale.getDefault(), "21d trend: %+.2f %s/week (%d weigh-ins)", rate.perWeek, unitLabel, rate.count)
                            else "Need at least 6 weigh-ins across 10 days for weekly rate.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        LineTrendChart(points = sortedBw.map { it.weight.toFloat() }, description = "Body weight trend")
                    }
                }

                items(sortedBw.reversed().take(12), key = { it.date }) { entry ->
                    CardShell(padding = 12.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.date, style = MaterialTheme.typography.bodyLarge, color = c.labelSecondary)
                            Text(
                                String.format(Locale.getDefault(), "%.1f %s", entry.weight, unitLabel),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.label
                            )
                        }
                    }
                }
            }

            3 -> {
                if (trackedExIds.isEmpty()) {
                    item {
                        CardShell(padding = 20.dp) {
                            Text("No lift records yet", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text("Complete a workout to see personal records and estimated 1RM curves.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        }
                    }
                } else {
                    items(trackedExIds, key = { it.first }) { (exId, exName) ->
                        val summary = PersonalRecords.allTimeBestFor(exId, state.workouts, state.settings.oneRmFormula)
                        val pts = OneRmCalculator.e1rmSeries(state.workouts, exId, state.settings.oneRmFormula)
                        CardShell(padding = 16.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(exName, style = MaterialTheme.typography.titleMedium, color = c.label, modifier = Modifier.weight(1f))
                                val badgeText = when {
                                    summary?.bestE1rm != null -> String.format(Locale.getDefault(), "e1RM %.1f %s", summary.bestE1rm, unitLabel)
                                    summary?.bestDurationSec != null -> "Best ${summary.bestDurationSec}s"
                                    else -> "—"
                                }
                                Text(
                                    badgeText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                    color = c.accentText
                                )
                            }
                            if (summary != null) {
                                val meta = buildList {
                                    summary.maxWeight?.let { add("Max ${if (it % 1.0 == 0.0) it.toInt() else it} $unitLabel") }
                                    add("Last ${summary.lastWorkoutDate}")
                                }.joinToString(" · ")
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                            if (pts.size >= 2) {
                                Spacer(Modifier.height(10.dp))
                                LineTrendChart(points = pts.map { it.second.toFloat() }, description = "$exName estimated 1RM trend")
                            }
                        }
                    }
                }
            }
        }
    }

    detailWorkout?.let { w ->
        WorkoutDetailDialog(
            workout = w,
            unitLabel = unitLabel,
            prs = prsByWorkoutId[w.id].orEmpty(),
            onRepeat = {
                detailWorkout = null
                onRepeatWorkout(w)
            },
            onDelete = {
                detailWorkout = null
                onDeleteWorkout(w.id)
            },
            onDismiss = { detailWorkout = null }
        )
    }
}

@Composable
private fun ReportBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = color)
    }
}

@Composable
private fun CompactStatCell(
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TrackerTheme.colors.label
) {
    val c = TrackerTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(note, style = MaterialTheme.typography.labelSmall, color = c.labelMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WeeklyReportStepChart(
    bars: List<WeeklyStepBar>,
    goal: Int,
    highlightIndex: Int,
    onBarClick: (Int) -> Unit
) {
    val c = TrackerTheme.colors
    val maxVal = maxOf(bars.mapNotNull { it.steps }.maxOrNull()?.toFloat() ?: 1f, goal.toFloat(), 1f)

    Column(modifier = Modifier.semantics { contentDescription = "Weekly activity step bars; tap a day to inspect recorded or missing status" }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .pointerInput(bars.size) {
                    detectTapGestures { offset ->
                        if (bars.isNotEmpty()) {
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * bars.size).toInt().coerceIn(0, bars.lastIndex)
                            onBarClick(idx)
                        }
                    }
                }
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 8.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6.dp.toPx())

            if (goal > 0) {
                val y = size.height * (1f - (goal / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = c.labelMuted.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            bars.forEachIndexed { idx, bar ->
                val x = idx * (barWidth + gap)
                val highlightColor = if (c.isLight) c.accentText else c.accent
                val steps = bar.steps
                when {
                    steps == null -> {
                        // Missing / unrecorded or future day: outline placeholder at base (distinct from recorded 0)
                        val h = 10.dp.toPx()
                        drawRoundRect(
                            color = if (idx == highlightIndex) highlightColor else c.labelMuted.copy(alpha = if (bar.isFuture) 0.25f else 0.5f),
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 1.25.dp.toPx())
                        )
                    }
                    steps == 0 -> {
                        // Recorded zero: thin solid baseline bar
                        val h = 4.dp.toPx()
                        drawRoundRect(
                            color = if (idx == highlightIndex) highlightColor else c.labelSecondary.copy(alpha = 0.4f),
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                    else -> {
                        val ratio = (steps / maxVal).coerceIn(0f, 1f)
                        val h = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                        val color = when {
                            idx == highlightIndex -> highlightColor
                            bar.goalMet -> ActivityRingColors.stepsFor(c.isLight).copy(alpha = 0.85f)
                            else -> c.labelSecondary.copy(alpha = 0.45f)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            bars.forEachIndexed { idx, bar ->
                val lbl = bar.date.dayOfWeek.name.take(1)
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (idx == highlightIndex) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        idx == highlightIndex -> c.accentText
                        bar.isFuture -> c.labelMuted.copy(alpha = 0.45f)
                        else -> c.labelMuted
                    }
                )
            }
        }
    }
}

@Composable
private fun WorkoutCalendarCard(
    month: YearMonth,
    today: LocalDate,
    workoutDates: Set<LocalDate>,
    stepsByDate: Map<String, Int>,
    selectedDate: LocalDate?,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    workoutsForSelectedDate: List<Workout>,
    onOpenWorkout: (Workout) -> Unit
) {
    val c = TrackerTheme.colors
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
    val daysInMonth = month.lengthOfMonth()
    val canGoNext = month.isBefore(YearMonth.from(today))

    CardShell(padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                color = c.label
            )
            Row {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = c.labelSecondary)
                }
                IconButton(onClick = onNextMonth, enabled = canGoNext, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        tint = if (canGoNext) c.labelSecondary else c.labelMuted.copy(alpha = 0.4f)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(d, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
        for (weekStartIdx in 0 until totalCells step 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val cellIdx = weekStartIdx + col
                    val dayNum = cellIdx - leadingBlanks + 1
                    if (dayNum !in 1..daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date = month.atDay(dayNum)
                        val isFuture = date.isAfter(today)
                        val isSelected = date == selectedDate
                        val hasWorkout = workoutDates.contains(date)
                        val hasSteps = (stepsByDate[date.toString()] ?: 0) > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> c.accent
                                        date == today -> c.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = !isFuture) { onSelectDate(date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (isSelected || date == today) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    isSelected -> c.onAccent
                                    isFuture -> c.labelMuted.copy(alpha = 0.4f)
                                    else -> c.label
                                }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(5.dp)) {
                                if (hasWorkout) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) c.onAccent else ActivityRingColors.activeTimeFor(c.isLight))
                                    )
                                }
                                if (hasSteps) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) c.onAccent.copy(alpha = 0.7f) else ActivityRingColors.stepsFor(c.isLight))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedDate?.let { d ->
            val recordedSteps = stepsByDate[d.toString()]
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.hairline, thickness = 0.75.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                "$d · " + (if (recordedSteps != null) "${NumberFormat.getIntegerInstance().format(recordedSteps)} steps" else "no step record"),
                style = MaterialTheme.typography.labelSmall,
                color = c.labelSecondary
            )
            if (workoutsForSelectedDate.isEmpty()) {
                Text("No workouts logged on this date.", style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
            } else {
                workoutsForSelectedDate.forEach { w ->
                    TextButton(
                        onClick = { onOpenWorkout(w) },
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        Text("${w.name} (${w.entries.sumOf { e -> e.sets.count { it.done } }} sets)", color = c.accentText)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutDetailDialog(
    workout: Workout,
    unitLabel: String,
    prs: List<PersonalRecordEvent>,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val durationMin = PersonalRecords.workoutDurationMinutes(workout)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceRaised,
        title = {
            Column {
                Text(workout.name, style = MaterialTheme.typography.titleLarge, color = c.label)
                Text(
                    "${workout.date} · ${durationMin?.let { "${it} min" } ?: "untimed"} · ${workout.completedVolume().toInt()} $unitLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (prs.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.accentSoft)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Personal records", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c.accentText)
                        prs.forEach { pr ->
                            Text("★ ${formatPrEvent(pr, unitLabel)}", style = MaterialTheme.typography.bodyMedium, color = c.label)
                        }
                    }
                }
                workout.entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(entry.exerciseName, style = MaterialTheme.typography.titleMedium, color = c.label)
                        entry.sets.filter { it.done }.forEachIndexed { idx, s ->
                            val phaseTag = if (s.phase == SetPhase.WARMUP) "W" else "${idx + 1}"
                            val detail = if (entry.mode == SetMode.TIME) {
                                "${s.seconds ?: 0}s"
                            } else {
                                val w = s.weight ?: 0.0
                                val wTxt = if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
                                "$wTxt $unitLabel × ${s.reps ?: 0}"
                            }
                            val effort = buildList {
                                s.rir?.let { add("RIR $it") }
                                s.rpe?.let { add("RPE $it") }
                            }.joinToString(" ")
                            Text(
                                "  $phaseTag. $detail" + if (effort.isNotBlank()) " · $effort" else "",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.labelSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRepeat,
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                shape = CircleShape
            ) { Text("Repeat workout") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = c.danger) }
                TextButton(onClick = onDismiss) { Text("Close", color = c.labelSecondary) }
            }
        }
    )
}

private fun formatPrEvent(pr: PersonalRecordEvent, unitLabel: String): String {
    val valTxt = when (pr.kind) {
        PrKind.MAX_DURATION_SEC -> "${pr.value.toInt()}s"
        PrKind.MAX_WEIGHT -> "${if (pr.value % 1.0 == 0.0) pr.value.toInt() else pr.value} $unitLabel"
        PrKind.EST_1RM -> String.format(Locale.getDefault(), "%.1f %s e1RM", pr.value, unitLabel)
    }
    return "${pr.exerciseName}: ${pr.kind.label} $valTxt"
}

@Composable
private fun MuscleRecoveryCard(states: List<MuscleRecoveryState>) {
    val c = TrackerTheme.colors
    CardShell(padding = 16.dp) {
        Text("Muscle recovery (est.)", style = MaterialTheme.typography.titleMedium, color = c.label)
        Spacer(Modifier.height(4.dp))
        if (states.isEmpty()) {
            Text(
                "No recent workout sets logged. Recovery estimates appear automatically after training.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.labelSecondary
            )
        } else {
            Text(
                "Estimated from completed working sets using half-life decay (24h core/small, 30h upper, 48h lower).",
                style = MaterialTheme.typography.labelSmall,
                color = c.labelMuted
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                states.take(8).forEach { st ->
                    val color = when (st.status) {
                        RecoveryStatus.FATIGUED -> c.danger
                        RecoveryStatus.RECOVERING -> c.warning
                        RecoveryStatus.READY -> c.success
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(st.muscle, style = MaterialTheme.typography.bodyMedium, color = c.label, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(c.surfaceRaised)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(st.fatigue.toFloat().coerceIn(0.06f, 1f))
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                        Text(st.status.label, style = MaterialTheme.typography.labelSmall, color = color)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingHeatmapCard(
    today: LocalDate,
    workoutsCountByDate: Map<String, Int>
) {
    val c = TrackerTheme.colors
    val weeks = 16
    val startMonday = remember(today) {
        val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        thisMonday.minusWeeks((weeks - 1).toLong())
    }
    val totalInSpan = remember(startMonday, today, workoutsCountByDate) {
        workoutsCountByDate.entries.sumOf { (dStr, cnt) ->
            val d = runCatching { LocalDate.parse(dStr) }.getOrNull()
            if (d != null && !d.isBefore(startMonday) && !d.isAfter(today)) cnt else 0
        }
    }
    CardShell(padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Consistency heatmap", style = MaterialTheme.typography.titleMedium, color = c.label)
            Text(
                "$totalInSpan sessions · 16 wks",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = c.labelMuted
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (w in 0 until weeks) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (dow in 0..6) {
                        val d = startMonday.plusWeeks(w.toLong()).plusDays(dow.toLong())
                        val cnt = if (d.isAfter(today)) -1 else (workoutsCountByDate[d.toString()] ?: 0)
                        val fill = when {
                            cnt < 0 -> Color.Transparent
                            cnt == 0 -> c.surfaceRaised
                            cnt == 1 -> (if (c.isLight) c.accentText else c.accent).copy(alpha = 0.55f)
                            else -> if (c.isLight) c.accentText else c.accent
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(fill)
                        )
                    }
                }
            }
        }
        if (totalInSpan == 0) {
            Spacer(Modifier.height(8.dp))
            Text("Log workouts to light up your consistency grid.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        }
    }
}

@Composable
private fun TimeOfDayDonutCard(
    sums: LongArray,
    includedDays: Int
) {
    val c = TrackerTheme.colors
    val total = sums.sum().toFloat()
    val colors = listOf(Color(0xFFDB2777), Color(0xFFEA580C), Color(0xFF3B82F6), Color(0xFF64748B))
    val names = listOf("Morning", "Afternoon", "Evening", "Night")

    CardShell(padding = 18.dp) {
        Text(
            "TIME OF DAY",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = c.labelMuted
        )
        Spacer(Modifier.height(6.dp))
        if (total <= 0f || includedDays == 0) {
            Text(
                "Not enough hourly step data yet (requires days with ≥80% hourly slot coverage).",
                style = MaterialTheme.typography.bodyMedium,
                color = c.labelSecondary
            )
            return@CardShell
        }

        val topIdx = sums.indices.maxByOrNull { sums[it] } ?: 0
        Text(
            "You mostly walk in the ${names[topIdx].lowercase()}",
            style = MaterialTheme.typography.titleMedium,
            color = c.label
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Canvas(modifier = Modifier.size(110.dp)) {
                var startAngle = -90f
                val stroke = 16.dp.toPx()
                sums.forEachIndexed { idx, v ->
                    val sweep = (v / total) * 360f
                    if (sweep > 0.5f) {
                        drawArc(
                            color = colors[idx],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = stroke)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEachIndexed { idx, name ->
                    val pct = ((sums[idx] / total) * 100f).toInt()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors[idx]))
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = colors[idx])
                        }
                        Text("$pct%", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = colors[idx])
                    }
                }
            }
        }
    }
}
