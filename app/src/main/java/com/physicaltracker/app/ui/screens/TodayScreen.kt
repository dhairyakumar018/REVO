package com.physicaltracker.app.ui.screens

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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.ActivityHeartRings
import com.physicaltracker.app.ui.components.ActivityRingColors
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.CustomizeHomeSheet
import com.physicaltracker.app.ui.components.MiniBarChart
import com.physicaltracker.app.ui.components.SensorBanner
import com.physicaltracker.app.ui.components.StreakCalendarSheet
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Routine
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

@Composable
fun TodayScreen(
    state: TrackerUiState,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onSaveHomeLayout: (List<HomeCardConfig>) -> Unit,
    onRequestPermission: () -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onStartFreestyle: () -> Unit,
    onResumeDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onOpenStepsStats: () -> Unit,
    onOpenOverviewStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val today = remember(state.todayDate) {
        runCatching { LocalDate.parse(state.todayDate) }.getOrDefault(LocalDate.now())
    }
    var selectedDate by remember(today) { mutableStateOf(today) }
    var showCustomize by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }

    val homeLayout = remember(state.settings.homeLayoutJson) {
        HomeLayoutCodec.decode(state.settings.homeLayoutJson)
    }

    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    val dateHeader = remember(selectedDate, today) {
        when (selectedDate) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }
    val subDateLabel = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()))
    }

    // Only overlay today's step count if sensor is available, today > 0, or a real DB row already exists.
    // Never overwrite or fabricate previous days' recorded step counts.
    val effectiveStepDays = remember(state.stepDays, state.todayDate, state.todaySteps, state.sensorAvailability) {
        val hasTodayRow = state.stepDays.any { it.date == state.todayDate }
        if (hasTodayRow || state.todaySteps > 0 || state.sensorAvailability == SensorAvailability.AVAILABLE) {
            state.stepDays.filterNot { it.date == state.todayDate } + StepDay(state.todayDate, state.todaySteps)
        } else {
            state.stepDays
        }
    }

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
            distanceUnit = state.settings.distanceUnit
        )
    }

    val dow = today.dayOfWeek.value
    val plannedRoutine = state.schedule[dow]?.let { rid -> state.routines.firstOrNull { it.id == rid } }

    val daySeries = remember(effectiveStepDays) { DaySeries.fromDays(effectiveStepDays) }
    val stepStreak = remember(daySeries, today, state.settings.dailyStepGoal) {
        StepReports.currentStreak(daySeries, today, state.settings.dailyStepGoal)
    }
    val workoutStreak = remember(state.workouts, today, state.settings.freezeRule) {
        WorkoutStreak.compute(state.workouts, today, state.settings.freezeRule)
    }

    val ringDescription = buildString {
        append("${summary.steps} steps")
        if (summary.stepGoal > 0) append(" of ${summary.stepGoal}")
        append(", ${summary.loggedWorkoutMinutes} logged workout minutes")
        if (summary.activeMinutesGoal > 0) append(" of ${summary.activeMinutesGoal}")
        append(", estimated ${summary.estimatedActivityCalories} activity kilocalories")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal header with date selector, Trophy (Achievements), Customize, and Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(dateHeader, style = MaterialTheme.typography.headlineLarge, color = c.label)
                        if (selectedDate != today) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.surfaceRaised)
                                    .border(0.75.dp, c.hairline, CircleShape)
                                    .clickable(role = Role.Button) { selectedDate = today }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Today", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                    Text(subDateLabel, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenAchievements,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Achievements", tint = c.label, modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = { showCustomize = true },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Customize Home", tint = c.label, modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.label, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // Interactive 7-day week strip with previous/next week arrows
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = { selectedDate = selectedDate.minusDays(7) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week", tint = c.labelSecondary, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    WeekStripRow(
                        days = weekStrip,
                        selectedDate = selectedDate,
                        onSelect = { selectedDate = it }
                    )
                }
                IconButton(
                    onClick = {
                        val next = selectedDate.plusDays(7)
                        selectedDate = if (next.isAfter(today)) today else next
                    },
                    enabled = selectedDate.isBefore(today),
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next week",
                        tint = if (selectedDate.isBefore(today)) c.labelSecondary else c.labelMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Unfinished session recovery banner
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
                            Text(
                                "${draft.name} · $doneCount/$totalCount sets checked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onDiscardDraft) {
                                Text("Discard", style = MaterialTheme.typography.labelLarge, color = c.labelMuted)
                            }
                            Button(
                                onClick = onResumeDraft,
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Resume", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Sensor / Permission fallback banner (automatic capture only)
        item {
            SensorBanner(
                availability = state.sensorAvailability,
                onRequestPermission = onRequestPermission
            )
        }

        // User-customizable Home cards (Show / Collapsed / Hide + custom order)
        items(homeLayout.filter { it.mode != HomeCardMode.HIDE }, key = { it.id.name }) { cfg ->
            when (cfg.id) {
                HomeCardId.ACTIVITY_RINGS -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Daily activity",
                            summary = "${numberFmt.format(summary.steps)} steps · ${summary.loggedWorkoutMinutes}m gym · ${numberFmt.format(summary.estimatedActivityCalories)} kcal est.",
                            onClick = onOpenStepsStats
                        )
                    } else {
                        val cardShape = RoundedCornerShape(28.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(c.surface)
                                .border(0.75.dp, c.hairline, cardShape)
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Daily activity", style = MaterialTheme.typography.titleMedium, color = c.label)
                                TextButton(
                                    onClick = onOpenStepsStats,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Reports", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button, onClick = onOpenStepsStats)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ActivityHeartRings(
                                    stepsProgress = summary.stepsProgress,
                                    activeTimeProgress = summary.activeTimeProgress,
                                    caloriesProgress = summary.activityCaloriesProgress,
                                    size = 196.dp,
                                    description = ringDescription
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RingMetricColumn(
                                    modifier = Modifier.weight(1f),
                                    dotColor = ActivityRingColors.stepsFor(c.isLight),
                                    label = "Steps",
                                    value = numberFmt.format(summary.steps),
                                    goalText = if (summary.stepGoal > 0) "/ ${numberFmt.format(summary.stepGoal)}" else "No goal"
                                )
                                RingMetricColumn(
                                    modifier = Modifier.weight(1f),
                                    dotColor = ActivityRingColors.activeTimeFor(c.isLight),
                                    label = "Active time",
                                    value = if (summary.hasTimedWorkoutData) "${summary.loggedWorkoutMinutes} min" else "0 min",
                                    goalText = if (summary.activeMinutesGoal > 0) "/ ${summary.activeMinutesGoal}m · gym" else "gym"
                                )
                                RingMetricColumn(
                                    modifier = Modifier.weight(1f),
                                    dotColor = ActivityRingColors.caloriesFor(c.isLight),
                                    label = "Act. cal",
                                    value = "${numberFmt.format(summary.estimatedActivityCalories)} kcal",
                                    goalText = if (summary.activityCaloriesGoal > 0) "/ ${summary.activityCaloriesGoal} est." else "est."
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = c.hairline, thickness = 0.75.dp)
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                SecondaryMetric(
                                    label = "Distance (est.)",
                                    value = String.format(Locale.getDefault(), "%.2f %s", summary.estimatedDistance, state.settings.distanceUnit.label),
                                    note = "from stride",
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryMetric(
                                    label = "Total calories",
                                    value = "Unavailable",
                                    note = "no BMR / HR",
                                    muted = true,
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryMetric(
                                    label = "Workouts",
                                    value = "${summary.workoutCount} logged",
                                    note = if (summary.workoutCount > 0 && !summary.hasTimedWorkoutData) "untimed" else "on this day",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Active time reflects logged workout durations only; walking minutes, BMR & total calories are not measured. Calories & distance are step-based estimates.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = c.labelMuted
                            )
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
                        CollapsedCardRow(
                            title = "Weekly steps",
                            summary = "${numberFmt.format(weekTotal)} steps this week",
                            onClick = onOpenStepsStats
                        )
                    } else {
                        CardShell(padding = 16.dp, onClick = onOpenStepsStats) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weekly steps", style = MaterialTheme.typography.titleMedium, color = c.label)
                                Text(
                                    text = if (selectedBarPair != null) {
                                        val dLbl = selectedBarPair.first.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
                                        val valTxt = selectedBarPair.second?.let { numberFmt.format(it) } ?: "no record"
                                        "$dLbl · $valTxt"
                                    } else "Tap a bar",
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
                                description = "Weekly recorded steps bar chart; tap a bar to inspect that day"
                            )
                        }
                    }
                }

                HomeCardId.TODAYS_SESSION -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Today's session",
                            summary = plannedRoutine?.name ?: "Rest day · freestyle anytime",
                            onClick = { if (plannedRoutine != null) onStartRoutine(plannedRoutine) else onStartFreestyle() }
                        )
                    } else {
                        CardShell(padding = 18.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = c.accentText, modifier = Modifier.size(22.dp))
                                    }
                                    Column {
                                        Text(
                                            text = if (plannedRoutine != null) "Today's session" else "Rest day",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.labelSecondary
                                        )
                                        Text(
                                            text = plannedRoutine?.name ?: "Freestyle anytime",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.label
                                        )
                                        if (plannedRoutine != null) {
                                            Text(
                                                text = "${plannedRoutine.slots.size} exercises",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.labelMuted
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = { if (plannedRoutine != null) onStartRoutine(plannedRoutine) else onStartFreestyle() },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text("Start", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                HomeCardId.STREAKS -> {
                    if (cfg.mode == HomeCardMode.COLLAPSED) {
                        CollapsedCardRow(
                            title = "Streaks",
                            summary = "Gym ${workoutStreak.current} wks · Steps $stepStreak days",
                            onClick = { showStreakSheet = true }
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CardShell(modifier = Modifier.weight(1f), padding = 16.dp, onClick = { showStreakSheet = true }) {
                                Text("Gym streak", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${workoutStreak.current} wks",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"),
                                    color = c.label
                                )
                                Text(
                                    "Best ${workoutStreak.best} · ${workoutStreak.freezesBanked} freeze · tap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.labelMuted
                                )
                            }
                            CardShell(modifier = Modifier.weight(1f), padding = 16.dp, onClick = onOpenStepsStats) {
                                Text("Step streak", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "$stepStreak days",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"),
                                    color = ActivityRingColors.stepsFor(c.isLight)
                                )
                                Text(
                                    if (state.settings.dailyStepGoal > 0) "Goal ${numberFmt.format(state.settings.dailyStepGoal)}" else "Set a goal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.labelMuted
                                )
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
                text = "${syncLabel}Low-energy WorkManager sync (no ongoing notification). Local-only storage.",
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
}

@Composable
private fun CollapsedCardRow(
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    val c = TrackerTheme.colors
    CardShell(padding = 14.dp, onClick = onClick) {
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
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(0.75.dp, c.hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { day ->
            val selected = day.date == selectedDate
            val dayLetter = day.date.dayOfWeek.name.take(1)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) c.surfaceRaised else Color.Transparent)
                    .clickable(enabled = !day.isFuture, role = Role.Tab) { onSelect(day.date) }
                    .padding(vertical = 6.dp)
                    .semantics {
                        contentDescription = "${day.date.dayOfWeek.name.lowercase()} ${day.date.dayOfMonth}"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = dayLetter,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        selected -> c.label
                        day.isFuture -> c.labelMuted.copy(alpha = 0.45f)
                        else -> c.labelMuted
                    }
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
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
                        text = day.date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(6.dp)
                ) {
                    if (day.hasSteps) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (day.goalMet) ActivityRingColors.stepsFor(c.isLight)
                                    else ActivityRingColors.stepsFor(c.isLight).copy(alpha = 0.45f)
                                )
                        )
                    }
                    if (day.hasWorkout) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(ActivityRingColors.activeTimeFor(c.isLight))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RingMetricColumn(
    dotColor: Color,
    label: String,
    value: String,
    goalText: String,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.labelSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(goalText, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = c.labelMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SecondaryMetric(
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false
) {
    val c = TrackerTheme.colors
    Column(modifier = modifier.padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.labelMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = if (muted) c.labelSecondary else c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(note, style = MaterialTheme.typography.labelSmall, color = c.labelMuted, maxLines = 1, textAlign = TextAlign.Start)
    }
}
