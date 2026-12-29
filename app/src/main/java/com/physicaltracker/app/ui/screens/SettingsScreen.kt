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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.BuildConfig
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.AccentPreset
import com.physicaltracker.app.ui.theme.ThemeMode
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.backup.RestorePreview
import com.physicaltracker.core.gym.EffortScale
import com.physicaltracker.core.gym.FreezeRule
import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.steps.DayStartRule
import com.physicaltracker.core.steps.DistanceUnit
import com.physicaltracker.core.steps.StepMetrics

@Composable
fun SettingsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onWeightUnit: (WeightUnit) -> Unit,
    onDistanceUnit: (DistanceUnit) -> Unit,
    onDailyGoal: (Int) -> Unit,
    onDailyActiveMinutesGoal: (Int) -> Unit,
    onDailyActivityCaloriesGoal: (Int) -> Unit,
    onRestSec: (Int) -> Unit,
    onAutoStartRest: (Boolean) -> Unit,
    onDayStartHour: (Int) -> Unit,
    onEffortScale: (EffortScale) -> Unit,
    onOneRmFormula: (OneRmFormula) -> Unit,
    onFreezeRule: (FreezeRule) -> Unit,
    onAccentKey: (String) -> Unit,
    onExportJson: () -> Unit,
    onExportWorkoutsCsv: () -> Unit,
    onExportBodyweightCsv: () -> Unit,
    onExportStepsCsv: () -> Unit,
    onImportFile: () -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestore: () -> Unit
) {
    val c = TrackerTheme.colors
    val s = state.settings
    var showCustomStepGoal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
            }
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Appearance (Theme mode + accent picker)
            item {
                CardShell(padding = 16.dp) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow(
                        label = "Theme",
                        options = ThemeMode.entries.map { it to it.label },
                        selected = ThemeMode.fromKey(s.themeMode),
                        onSelect = onThemeMode
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Accent color", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = preset.key == s.accentKey
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .border(if (selected) 3.dp else 0.dp, c.label, CircleShape)
                                    .clickable(role = Role.RadioButton) { onAccentKey(preset.key) }
                            )
                        }
                    }
                }
            }

            // Units
            item {
                CardShell(padding = 16.dp) {
                    Text("Units", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow(
                        label = "Load",
                        options = WeightUnit.entries.map { it to it.label.uppercase() },
                        selected = s.weightUnit,
                        onSelect = onWeightUnit
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Distance",
                        options = DistanceUnit.entries.map { it to it.label.uppercase() },
                        selected = s.distanceUnit,
                        onSelect = onDistanceUnit
                    )
                }
            }

            // Steps settings
            item {
                CardShell(padding = 16.dp) {
                    Text("Step tracking", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow(
                        label = "Goal",
                        options = StepMetrics.GOAL_PRESETS.map { it to if (it == 0) "Off" else "${it / 1000}k" },
                        selected = s.dailyStepGoal,
                        onSelect = onDailyGoal
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (s.dailyStepGoal > 0) "Current: ${java.text.NumberFormat.getIntegerInstance().format(s.dailyStepGoal)} steps" else "Current: goal off",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.labelMuted
                        )
                        TextButton(
                            onClick = { showCustomStepGoal = true },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Custom goal", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Active min",
                        options = listOf(30, 45, 60, 90).map { it to "${it}m" },
                        selected = s.dailyActiveMinutesGoal,
                        onSelect = onDailyActiveMinutesGoal
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Cal goal*",
                        options = listOf(200, 350, 500, 700).map { it to "$it" },
                        selected = s.dailyActivityCaloriesGoal,
                        onSelect = onDailyActivityCaloriesGoal
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Day start",
                        options = listOf(0, 2, 3, 4).map { it to String.format("%02d:00", it) },
                        selected = s.dayStartHour,
                        onSelect = onDayStartHour
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "*Activity calories are heuristic estimates from steps & weight (${s.heightCm} cm · est. stride ${"%.1f".format(s.stepLengthCm)} cm).",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                }
            }

            // Training settings
            item {
                CardShell(padding = 16.dp) {
                    Text("Training", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-start rest timer", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("Start countdown after checking off a set", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        Switch(checked = s.autoStartRestTimer, onCheckedChange = onAutoStartRest)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rest duration", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { onRestSec((s.defaultRestSec - 15).coerceAtLeast(15)) },
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(c.surfaceRaised)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease rest timer", tint = c.label, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "${s.defaultRestSec}s",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = c.accentText
                            )
                            IconButton(
                                onClick = { onRestSec((s.defaultRestSec + 15).coerceAtMost(600)) },
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(c.surfaceRaised)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase rest timer", tint = c.label, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Effort",
                        options = EffortScale.entries.map { it to it.name },
                        selected = s.effortScale,
                        onSelect = onEffortScale
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "1RM",
                        options = listOf(OneRmFormula.EPLEY to "Epley", OneRmFormula.BRZYCKI to "Brzycki", OneRmFormula.WEIGHTED to "Blend"),
                        selected = s.oneRmFormula,
                        onSelect = onOneRmFormula
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        label = "Freezes",
                        options = FreezeRule.entries.map { it to it.name.lowercase().replaceFirstChar { ch -> ch.uppercase() } },
                        selected = s.freezeRule,
                        onSelect = onFreezeRule
                    )
                }
            }

            // Data backup & export
            item {
                CardShell(padding = 16.dp) {
                    Text("Local data & backups", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Text("Stored only on this device. No cloud, no accounts, no network permission in FOSS build.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onExportJson,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON") }
                        Button(
                            onClick = onImportFile,
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceRaised, contentColor = c.label),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Import") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onExportWorkoutsCsv,
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceRaised, contentColor = c.label),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Workouts CSV") }
                        Button(
                            onClick = onExportStepsCsv,
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceRaised, contentColor = c.label),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Steps CSV") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onExportBodyweightCsv,
                        colors = ButtonDefaults.buttonColors(containerColor = c.surfaceRaised, contentColor = c.label),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Bodyweight CSV") }
                }
            }

            // Diagnostics & licensing
            item {
                CardShell(padding = 16.dp) {
                    Text("Build & sensor status", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text("Flavor: ${BuildConfig.FLAVOR_LABEL}", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("Step sensor: ${state.sensorAvailability.name}", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("Capture mode: Hardware counter + WorkManager (15 min, no foreground service or notice)", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("License: AGPL-3.0-or-later (clean-room Kotlin/Compose)", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "References: openGym (Duarte Santos, AGPL-3.0) and Stepsy (nvllz, GPL-3.0). No Gym visual media or Google Play Services bundled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                }
            }
        }
    }

    if (showCustomStepGoal) {
        var goalInput by remember { mutableStateOf(s.dailyStepGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomStepGoal = false },
            containerColor = c.surfaceRaised,
            title = { Text("Custom daily step goal", color = c.label) },
            text = {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 6) goalInput = it },
                    label = { Text("Steps (0 to disable)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = goalInput.toIntOrNull()?.coerceIn(0, 100_000)
                    if (v != null) onDailyGoal(v)
                    showCustomStepGoal = false
                }) { Text("Save", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomStepGoal = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }

    state.pendingRestore?.let { preview ->
        AlertDialog(
            onDismissRequest = onCancelRestore,
            containerColor = c.surfaceRaised,
            title = { Text("Confirm local restore", color = c.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (preview) {
                        is RestorePreview.JsonBackup -> {
                            Text(
                                "This will replace your current workouts, bodyweight logs, hourly step slots, and daily step history on this device with:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                            Text("• ${preview.workouts} workouts · ${preview.bodyweight} weigh-ins", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("• ${preview.routines} routines · ${preview.customExercises} custom exercises", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("• ${preview.stepDays} step days · ${preview.hourlySlots} hourly slots", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            if (preview.droppedRows > 0) {
                                Text("• ${preview.droppedRows} invalid rows will be skipped", style = MaterialTheme.typography.labelSmall, color = c.warning)
                            }
                        }
                        is RestorePreview.StepsCsv -> {
                            Text(
                                "This will merge step counts from the selected CSV into your local step history (overwriting matching dates):",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                            Text("• ${preview.stepDays} valid step days", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            if (preview.failedRows > 0) {
                                Text("• ${preview.failedRows} invalid rows will be skipped", style = MaterialTheme.typography.labelSmall, color = c.warning)
                            }
                        }
                    }
                    Text(
                        "No data is uploaded to any cloud service. Export a backup first if you want to keep a copy.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmRestore,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    shape = CircleShape
                ) { Text("Restore & replace") }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun <T> ChipRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) c.accent else c.surfaceRaised)
                        .clickable(role = Role.RadioButton) { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text, style = MaterialTheme.typography.labelSmall, color = if (isSelected) c.onAccent else c.label)
                }
            }
        }
    }
}
