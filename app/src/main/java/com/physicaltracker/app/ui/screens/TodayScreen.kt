package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.CustomizeHomeSheet
import com.physicaltracker.app.ui.components.HumanAnatomyView
import com.physicaltracker.app.ui.components.MiniBarChart
import com.physicaltracker.app.ui.components.RevoMetricBlock
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.components.RevoWordmark
import com.physicaltracker.app.ui.components.SensorBanner
import com.physicaltracker.app.ui.components.StreakCalendarSheet
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.TrainingDistribution
import com.physicaltracker.core.gym.WarmUpCalculator
import com.physicaltracker.core.gym.WorkoutStreak
import com.physicaltracker.core.steps.DailyActivityCalculator
import com.physicaltracker.core.steps.DaySeries
import com.physicaltracker.core.steps.SensorAvailability
import com.physicaltracker.core.steps.StepDay
import com.physicaltracker.core.steps.StepReports
import com.physicaltracker.core.steps.WeekStripDay
import com.physicaltracker.core.ui.HomeCardConfig
import com.physicaltracker.core.ui.HomeCardId
import com.physicaltracker.core.ui.HomeCardMode
import com.physicaltracker.core.ui.HomeLayoutCodec
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * REVO Human Today dashboard.
 * - Compact `revo.` header with Settings, Customize, and Achievements.
 * - Interactive 7-day date strip with real indicators only.
 * - Compact Front & Back Human Overview (tappable → Body, neutral when no workout history).
 * - Performance-oriented Daily Movement card (steps hero anchor + segmented progress track).
 * - Today's Training card, optional Health Connect snapshot, tappable weekly chart, and streaks.
 */
@Composable
fun TodayScreen(
    state: TrackerUiState,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenBody: () -> Unit,
    onOpenPlan: () -> Unit,
    onSaveHomeLayout: (List<HomeCardConfig>) -> Unit,
    onRequestPermission: () -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onStartFreestyle: () -> Unit,
    onResumeDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onOpenStepsStats: () -> Unit,
    onOpenHealthStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val today = remember(state.todayDate) {
        runCatching { LocalDate.parse(state.todayDate) }.getOrDefault(LocalDate.now())
    }
    var selectedDate by remember(today) { mutableStateOf(today) }
    var showCustomize by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    var showActiveTimeInfo by remember { mutableStateOf(false) }

    val homeLayout = remember(state.settings.homeLayoutJson) {
        HomeLayoutCodec.decode(state.settings.homeLayoutJson)
    }

    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    val subDateLabel = remember(selectedDate, today) {
        val base = selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
        if (selectedDate == today) "Today · $base" else base
    }

    val effectiveStepDays = remember(state.stepDays, state.todayDate, state.todaySteps, state.sensorAvailability) {
        val hasTodayRow = state.stepDays.any { it.date == state.todayDate }
        if (hasTodayRow || state.todaySteps > 0 || state.sensorAvailability == SensorAvailability.AVAILABLE) {
            state.stepDays.filterNot { it.date == state.todayDate } + StepDay(state.todayDate, state.todaySteps)
        } else {
            state.stepDays
        }
    }

    val values = state.activityValues[selectedDate.toString()] ?: com.physicaltracker.core.steps.ActivityValues()
    val metrics = values.display(effectiveStepDays.firstOrNull { it.date == selectedDate.toString() }?.steps,
        state.settings.stepLengthCm, state.settings.userWeightKg, state.settings.distanceUnit, state.settings.runningCm)
    val weekStrip = remember(selectedDate, today, effectiveStepDays, state.workouts, state.settings.dailyStepGoal) {
        DailyActivityCalculator.weekDays(
            weekContaining = selectedDate,
            today = today,
            stepDays = effectiveStepDays,
            workouts = state.workouts,
            stepGoal = state.settings.dailyStepGoal,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
    }

    val summary = remember(
        selectedDate,
        effectiveStepDays,
        state.workouts,
        state.activeTimeDaysByDate,
        state.settings.dailyStepGoal,
        state.settings.dailyActiveMinutesGoal,
        state.settings.dailyActivityCaloriesGoal,
        state.settings.stepLengthCm,
        state.settings.userWeightKg,
        state.settings.distanceUnit
    ) {
        DailyActivityCalculator.forDate(
            date = selectedDate,
            stepDays = effectiveStepDays,
            workouts = state.workouts,
            stepGoal = state.settings.dailyStepGoal,
            activeMinutesGoal = state.settings.dailyActiveMinutesGoal,
            activityCaloriesGoal = state.settings.dailyActivityCaloriesGoal,
            stepLengthCm = state.settings.stepLengthCm,
            weightKg = state.settings.userWeightKg,
            distanceUnit = state.settings.distanceUnit,
            reconciledActiveTime = state.activeTimeDaysByDate[selectedDate.toString()]
        )
    }

    val exById = remember(state.exercises) { state.exercises.associateBy { it.id } }
    val distribution7d = remember(state.workouts, exById, today) {
        TrainingDistribution.compute(state.workouts, exById, today, rangeDays = 7)
    }
    val frontIntensity = remember(distribution7d) { distribution7d.intensityByAtlasKey(true) }
    val backIntensity = remember(distribution7d) { distribution7d.intensityByAtlasKey(false) }

    val dow = today.dayOfWeek.value
    val plannedRoutine = state.schedule[dow]?.let { rid -> state.routines.firstOrNull { it.id == rid } }

    val daySeries = remember(effectiveStepDays) { DaySeries.fromDays(effectiveStepDays) }
    val stepStreak = remember(daySeries, today, state.settings.dailyStepGoal) {
        StepReports.currentStreak(daySeries, today, state.settings.dailyStepGoal)
    }
    val workoutStreak = remember(state.workouts, today, state.settings.freezeRule) {
        WorkoutStreak.compute(state.workouts, today, state.settings.freezeRule)
    }

    // Real Health Connect metrics only
    val latestSleep = state.healthRecords.firstOrNull { it.recordType == "SleepSessionRecord" }?.valueDouble
    val latestRhr = state.healthRecords.firstOrNull { it.recordType == "RestingHeartRateRecord" }?.valueDouble
    val latestHrv = state.healthRecords.firstOrNull { it.recordType == "HeartRateVariabilityRmssdRecord" }?.valueDouble
    val latestHcWeight = state.healthRecords.firstOrNull { it.recordType == "WeightRecord" }?.valueDouble
    val hasHealthSnapshotData = state.settings.showHealthSnapshotOnHome &&
        (latestSleep != null || latestRhr != null || latestHrv != null || latestHcWeight != null)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
    ) {
        // Compact REVO Human header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RevoWordmark(fontSize = 26.sp)
                        if (selectedDate != today) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(RevoRadius.sm))
                                    .background(c.surfaceRaised)
                                    .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.sm))
                                    .clickable(role = Role.Button) { selectedDate = today }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("Today", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                    Text(subDateLabel, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderIconButton(Icons.Rounded.EmojiEvents, "Achievements", onOpenAchievements)
                    HeaderIconButton(Icons.Rounded.Tune, "Customize dashboard") { showCustomize = true }
                    HeaderIconButton(Icons.Rounded.Settings, "Settings", onOpenSettings)
                }
            }
        }

        // Interactive 7-day date strip
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = { selectedDate = selectedDate.minusDays(7) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week", tint = c.labelSecondary, modifier = Modifier.size(18.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    WeekStripRow(days = weekStrip, selectedDate = selectedDate, onSelect = { selectedDate = it })
                }
                IconButton(
                    onClick = {
                        val next = selectedDate.plusDays(7)
                        selectedDate = if (next.isAfter(today)) today else next
                    },
                    enabled = selectedDate.isBefore(today),
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next week",
                        tint = if (selectedDate.isBefore(today)) c.labelSecondary else c.labelMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Unfinished session recovery
        state.savedDraft?.let { draft ->
            item {
                val doneCount = draft.entries.sumOf { e -> e.sets.count { it.done } }
                val totalCount = draft.entries.sumOf { it.sets.size }
                CardShell(raised = true, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unfinished workout", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text("${draft.name} · $doneCount/$totalCount sets checked", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onDiscardDraft) {
                                Text("Discard", style = MaterialTheme.typography.labelLarge, color = c.labelMuted)
                            }
                            RevoPrimaryButton(text = "Resume", onClick = onResumeDraft)
                        }
                    }
                }
            }
        }

        // Sensor / Permission fallback banner
        item {
            SensorBanner(availability = state.sensorAvailability, onRequestPermission = onRequestPermission)
        }

        item { com.physicaltracker.app.motion.MotionCard(state, selectedDate, today) }
        // User-customizable dashboard sections
        items(homeLayout.filter { it.mode != HomeCardMode.HIDE }, key = { it.id.name }) { cfg ->
            when (cfg.id) {
                HomeCardId.HUMAN_OVERVIEW -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Human overview",
                            summary = if (distribution7d.totalWorkingSets == 0) "Neutral · tap to explore Body"
                            else "${distribution7d.totalWorkingSets} sets · last 7 days",
                            onClick = onOpenBody
                        )
                    } else {
                        CardShell(padding = 14.dp, onClick = onOpenBody) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.height(104.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HumanAnatomyView(
                                        isFront = true,
                                        intensityByKey = frontIntensity,
                                        modifier = Modifier.height(104.dp),
                                        contentDescriptionText = "Front 7-day training distribution"
                                    )
                                    HumanAnatomyView(
                                        isFront = false,
                                        intensityByKey = backIntensity,
                                        modifier = Modifier.height(104.dp),
                                        contentDescriptionText = "Back 7-day training distribution"
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("7-day muscle focus", style = MaterialTheme.typography.titleMedium, color = c.label)
                                    Text(
                                        if (distribution7d.totalWorkingSets == 0) "Neutral model — log a workout to highlight trained muscle groups."
                                        else "${distribution7d.totalWorkingSets} working sets across ${distribution7d.workoutCount} session${if (distribution7d.workoutCount == 1) "" else "s"}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.labelSecondary
                                    )
                                    Text(
                                        "Open Human Atlas →",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = c.accentText
                                    )
                                }
                            }
                        }
                    }
                }

                HomeCardId.ACTIVITY_RINGS -> {
                    val goalPct = if (summary.stepGoal > 0) ((summary.steps.toFloat() / summary.stepGoal) * 100f).toInt().coerceAtMost(999) else 0
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Daily movement",
                            summary = "${numberFmt.format(summary.steps)} steps · ${summary.activeTimeMinutes?.let { "${it}m active" } ?: "— active"}",
                            onClick = onOpenStepsStats
                        )
                    } else {
                        CardShell(padding = RevoSpacing.lg, onClick = onOpenStepsStats) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Daily movement", style = MaterialTheme.typography.titleMedium, color = c.label)
                                if (summary.stepGoal > 0) {
                                    RevoProvenanceTag("$goalPct% of ${numberFmt.format(summary.stepGoal)}", c.accentText)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = numberFmt.format(summary.steps),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = c.label
                                )
                                Text(
                                    text = "steps",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.labelSecondary,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            // Segmented performance progress track (replaces oversized heart rings)
                            SegmentedGoalTrack(
                                progress = if (summary.stepGoal > 0) (summary.steps.toFloat() / summary.stepGoal).coerceIn(0f, 1f) else 0f
                            )
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = c.hairline, thickness = 0.75.dp)
                            Spacer(Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RevoMetricBlock(
                                    label = "Distance",
                                    value = metrics.distance?.let { String.format(Locale.getDefault(), "%.2f %s", it, state.settings.distanceUnit.label) } ?: "—",
                                    detail = metrics.distanceSource,
                                    modifier = Modifier.weight(1f)
                                )
                                val activeValue = summary.activeTimeMinutes?.let { "$it min" } ?: "—"
                                val activeDetail = when (summary.activeTimeProvenance) {
                                    com.physicaltracker.core.health.HealthRecordProvenance.RECONCILED -> "REVO + HC"
                                    com.physicaltracker.core.health.HealthRecordProvenance.EXTERNAL_APP,
                                    com.physicaltracker.core.health.HealthRecordProvenance.HEALTH_CONNECT -> "Health Connect"
                                    com.physicaltracker.core.health.HealthRecordProvenance.LOCAL_REVO -> if (state.motionDays[selectedDate.toString()].orEmpty().any { it.source != "Local workout" }) "REVO Motion" else "Local workout"
                                    com.physicaltracker.core.health.HealthRecordProvenance.UNAVAILABLE -> "Unavailable"
                                }
                                RevoMetricBlock(
                                    label = "Recorded active time",
                                    value = activeValue,
                                    detail = activeDetail,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(role = Role.Button) { showActiveTimeInfo = true }
                                )
                                RevoMetricBlock(
                                    label = "Active calories",
                                    value = metrics.kcal?.let { "${numberFmt.format(it)} kcal" } ?: "—",
                                    detail = metrics.energySource,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            val dayProv = state.reconciledDaysByDate[selectedDate.toString()]
                            if (dayProv != null && dayProv.finalSteps != null) {
                                Spacer(Modifier.height(10.dp))
                                val source = when (dayProv.provenance) {
                                    com.physicaltracker.core.health.HealthRecordProvenance.LOCAL_REVO -> "Device sensor"
                                    com.physicaltracker.core.health.HealthRecordProvenance.RECONCILED -> "Device sensor + Health Connect"
                                    com.physicaltracker.core.health.HealthRecordProvenance.UNAVAILABLE -> "Unavailable"
                                    else -> "Health Connect"
                                }
                                Text(
                                    text = "Steps · $source",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.labelMuted
                                )
                            }
                        }
                    }
                }

                HomeCardId.TODAYS_SESSION -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Today's training",
                            summary = plannedRoutine?.name ?: "No workout planned",
                            onClick = { if (plannedRoutine != null) onStartRoutine(plannedRoutine) else onStartFreestyle() }
                        )
                    } else {
                        CardShell(padding = RevoSpacing.lg) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(RevoRadius.md))
                                            .background(c.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = c.accentText, modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text(
                                            if (plannedRoutine != null) "Planned workout" else "No workout planned",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.labelSecondary
                                        )
                                        Text(
                                            plannedRoutine?.name ?: "Train freely or build a routine",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.label
                                        )
                                        if (plannedRoutine != null) {
                                            val estMin = remember(plannedRoutine) { WarmUpCalculator.estimateDurationMinutes(plannedRoutine) }
                                            Text("${plannedRoutine.slots.size} exercises · ~$estMin min est.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                RevoPrimaryButton(
                                    text = if (plannedRoutine != null) "Start workout" else "Start unplanned",
                                    onClick = { if (plannedRoutine != null) onStartRoutine(plannedRoutine) else onStartFreestyle() },
                                    modifier = Modifier.weight(1f)
                                )
                                if (plannedRoutine == null) {
                                    RevoSecondaryButton(text = "Create routine", onClick = onOpenPlan)
                                }
                            }
                        }
                    }
                }

                HomeCardId.HEALTH_SNAPSHOT -> {
                    if (hasHealthSnapshotData) {
                        if (cfg.mode == HomeCardMode.COLLAPSED) {
                            CollapsedCardRow("Health snapshot", "Health Connect metrics · tap to view", onOpenHealthStats)
                        } else {
                            CardShell(padding = RevoSpacing.lg, onClick = onOpenHealthStats) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Health snapshot", style = MaterialTheme.typography.titleMedium, color = c.label)
                                    RevoProvenanceTag("Health Connect", c.recovery)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    latestSleep?.let {
                                        RevoMetricBlock("Sleep", "${"%.1f".format(it)} h", accent = c.sleep, modifier = Modifier.weight(1f))
                                    }
                                    latestRhr?.let {
                                        RevoMetricBlock("Resting HR", "${it.toInt()} bpm", accent = c.heart, modifier = Modifier.weight(1f))
                                    }
                                    latestHrv?.let {
                                        RevoMetricBlock("HRV", "${it.toInt()} ms", accent = c.recovery, modifier = Modifier.weight(1f))
                                    }
                                    latestHcWeight?.let {
                                        RevoMetricBlock("Weight", "${"%.1f".format(it)} kg", modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                HomeCardId.WEEKLY_STEPS -> {
                    val stepsByDate = remember(effectiveStepDays) { effectiveStepDays.associate { it.date to it.steps } }
                    val weekBars = remember(weekStrip, stepsByDate) {
                        weekStrip.map { d -> d.date to stepsByDate[d.date.toString()] }
                    }
                    val selectedBarIdx = weekStrip.indexOfFirst { it.date == selectedDate }
                    val selectedBarPair = weekBars.getOrNull(selectedBarIdx)
                    val weekTotal = weekBars.sumOf { (it.second ?: 0).toLong() }

                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow("Weekly movement", "${numberFmt.format(weekTotal)} steps this week", onOpenStepsStats)
                    } else {
                        CardShell(padding = RevoSpacing.lg, onClick = onOpenStepsStats) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weekly movement", style = MaterialTheme.typography.titleMedium, color = c.label)
                                Text(
                                    text = if (selectedBarPair != null) {
                                        val dLbl = selectedBarPair.first.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault()))
                                        val valTxt = selectedBarPair.second?.let { numberFmt.format(it) } ?: "No data"
                                        "$dLbl · $valTxt"
                                    } else "Tap a day",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.accentText
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            MiniBarChart(
                                values = weekBars.map { (it.second ?: 0).toFloat() },
                                labels = weekBars.map { it.first.dayOfWeek.name.take(1) },
                                highlightIndex = selectedBarIdx,
                                goalLine = state.settings.dailyStepGoal.takeIf { it > 0 }?.toFloat(),
                                onBarClick = { idx ->
                                    val picked = weekStrip.getOrNull(idx)
                                    if (picked != null && !picked.isFuture) selectedDate = picked.date
                                },
                                description = "Weekly recorded steps chart; tap a day to inspect"
                            )
                        }
                    }
                }

                HomeCardId.STREAKS -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow("Streaks", "Gym ${workoutStreak.current} wks · Steps $stepStreak days") { showStreakSheet = true }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CardShell(modifier = Modifier.weight(1f), padding = 14.dp, onClick = { showStreakSheet = true }) {
                                Text("Training streak", style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text("${workoutStreak.current} wks", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = c.label)
                                Text("Best ${workoutStreak.best} · ${workoutStreak.freezesBanked} freeze", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                            CardShell(modifier = Modifier.weight(1f), padding = 14.dp, onClick = onOpenStepsStats) {
                                Text("Step streak", style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text("$stepStreak days", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = c.accentText)
                                Text(if (state.settings.dailyStepGoal > 0) "Goal ${numberFmt.format(state.settings.dailyStepGoal)}" else "No goal", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                        }
                    }
                }
            }
        }

        item {
            val syncLabel = if (state.settings.lastStepSyncMs > 0L) {
                val t = java.time.Instant.ofEpochMilli(state.settings.lastStepSyncMs)
                    .atZone(java.time.ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
                "Last hardware sync $t · "
            } else ""
            Text(
                text = "${syncLabel}Offline-first · low-energy sync · no ongoing notification.",
                style = MaterialTheme.typography.labelSmall,
                color = c.labelMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showCustomize) {
        CustomizeHomeSheet(
            layout = homeLayout,
            onChangeLayout = onSaveHomeLayout,
            onDismiss = { showCustomize = false }
        )
    }

    if (showStreakSheet) {
        StreakCalendarSheet(
            streak = workoutStreak,
            freezeRule = state.settings.freezeRule,
            workouts = state.workouts,
            unitLabel = state.settings.weightUnit.label,
            today = today,
            onDismiss = { showStreakSheet = false }
        )
    }

    if (showActiveTimeInfo) {
        val activeRec = state.activeTimeDaysByDate[selectedDate.toString()]
        AlertDialog(
            onDismissRequest = { showActiveTimeInfo = false },
            containerColor = c.surfaceRaised,
            title = { Text("Recorded active time", color = c.label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Includes sustained phone step cadence, timed workouts and GPS movement. Optional imports can add exercise and intensity intervals. Gaps without sensor evidence are excluded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                    Text(
                        "Overlaps count once. GPS distance covers recorded routes. Active calories exclude resting energy. Add weight and step length in Activity Tracking for estimates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                    state.reconciledDaysByDate[selectedDate.toString()]?.let { day ->
                        Text("Phone sensor   ${day.localSteps ?: "—"} steps\nHealth Connect   ${day.externalSteps ?: "—"} steps",
                            color = c.label, style = MaterialTheme.typography.bodyMedium)
                        if (day.externalSteps != null && day.localSteps != null && day.externalSteps != day.localSteps) {
                            Text("Using the imported daily total. The phone count is kept separately. Choose a preferred source in Activity Tracking.",
                                color = c.labelSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (com.physicaltracker.app.BuildConfig.DEBUG) {
                        Text(com.physicaltracker.app.ui.activityDiagnostics(state, selectedDate, summary, metrics),
                            style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                    }
                    if (activeRec != null) {
                        Text(
                            "This day: local ${activeRec.localMinutes}m · Health Connect ${activeRec.importedMinutes}m · deduplicated ${activeRec.overlapDeduplicatedMinutes}m overlap.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.accentText
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActiveTimeInfo = false }) {
                    Text("Got it", color = c.accentText)
                }
            }
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val c = TrackerTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(RevoRadius.md))
            .background(c.surface)
            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.md))
    ) {
        Icon(icon, contentDescription = description, tint = c.label, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SegmentedGoalTrack(
    progress: Float,
    segments: Int = 20,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val filled = (progress.coerceIn(0f, 1f) * segments).toInt()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        repeat(segments) { idx ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (idx < filled) c.accent else c.inactiveViz)
            )
        }
    }
}

@Composable
private fun CollapsedCardRow(title: String, summary: String, onClick: () -> Unit) {
    val c = TrackerTheme.colors
    CardShell(padding = 12.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.label)
            Text(summary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = c.labelSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WeekStripRow(
    days: List<WeekStripDay>,
    selectedDate: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RevoRadius.md))
            .background(c.surface)
            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.md))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { day ->
            val selected = day.date == selectedDate
            val dayLetter = day.date.dayOfWeek.name.take(1)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(RevoRadius.sm))
                    .background(if (selected) c.surfaceRaised else Color.Transparent)
                    .clickable(enabled = !day.isFuture, role = Role.Tab) { onSelect(day.date) }
                    .padding(vertical = 5.dp)
                    .semantics { contentDescription = "${day.date.dayOfWeek.name.lowercase()} ${day.date.dayOfMonth}" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    dayLetter,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        selected -> c.label
                        day.isFuture -> c.labelMuted.copy(alpha = 0.45f)
                        else -> c.labelMuted
                    }
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                selected -> c.accent
                                day.isToday -> c.accentSoft
                                else -> Color.Transparent
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        day.date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                            fontWeight = if (selected || day.isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = when {
                            selected -> c.onAccent
                            day.isFuture -> c.labelMuted.copy(alpha = 0.45f)
                            else -> c.label
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(5.dp)) {
                    if (day.hasSteps) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (day.goalMet) c.accent else c.accent.copy(alpha = 0.45f))
                        )
                    }
                    if (day.hasWorkout) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(c.recovery)
                        )
                    }
                }
            }
        }
    }
}
