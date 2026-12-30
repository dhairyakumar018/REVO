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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.BuildConfig
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.theme.AccentPreset
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.ThemeMode
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.EffortScale
import com.physicaltracker.core.gym.EquipmentProfile
import com.physicaltracker.core.gym.FreezeRule
import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.health.HealthConnectConnectionState
import com.physicaltracker.core.steps.DistanceUnit
import com.physicaltracker.core.steps.StepMetrics
import java.text.NumberFormat

/**
 * REVO Human Settings organized into clear sections:
 * Appearance · Activity · Training · Health Connect · Exercise media · Data & privacy · About REVO.
 */
@Composable
fun SettingsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenMediaPacks: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onReducedMotion: (Boolean) -> Unit,
    onHapticsEnabled: (Boolean) -> Unit,
    onEquipmentProfile: (String) -> Unit,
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
    onImportFile: () -> Unit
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
            }
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            // Appearance
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow("Theme", ThemeMode.entries.map { it to it.label }, ThemeMode.fromKey(s.themeMode), onThemeMode)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Reduced motion", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("Skip splash reveal and decorative animations", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        Switch(checked = s.reducedMotion, onCheckedChange = onReducedMotion)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Accent", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = preset.key.equals(s.accentKey, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (c.isLight) preset.lightColor else preset.color)
                                    .border(if (selected) 2.5.dp else 0.dp, c.label, CircleShape)
                                    .clickable(role = Role.RadioButton) { onAccentKey(preset.key) }
                            )
                        }
                    }
                }
            }

            item { com.physicaltracker.app.motion.MotionSettings(state, onOpenHealthConnect) }
            // Activity
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Activity", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow("Distance", DistanceUnit.entries.map { it to it.label.uppercase() }, s.distanceUnit, onDistanceUnit)
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        "Step goal",
                        StepMetrics.GOAL_PRESETS.map { it to if (it == 0) "Off" else "${it / 1000}k" },
                        s.dailyStepGoal,
                        onDailyGoal
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (s.dailyStepGoal > 0) "Current: ${NumberFormat.getIntegerInstance().format(s.dailyStepGoal)} steps" else "Goal disabled",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.labelMuted
                        )
                        TextButton(onClick = { showCustomStepGoal = true }) {
                            Text("Custom goal", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                        }
                    }
                    ChipRow("Day start", listOf(0, 2, 3, 4).map { it to String.format("%02d:00", it) }, s.dayStartHour, onDayStartHour)
                    Spacer(Modifier.height(8.dp))
                    SettingsLinkRow("Tracking status", "Sensor, permissions & background sync", onOpenDiagnostics)
                }
            }

            // Training
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Training", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    ChipRow("Load unit", WeightUnit.entries.map { it to it.label.uppercase() }, s.weightUnit, onWeightUnit)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Auto-start rest timer", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("Start countdown when completing a set", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        Switch(checked = s.autoStartRestTimer, onCheckedChange = onAutoStartRest)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Haptic feedback", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            Text("Subtle pulse on set completion & timers", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        Switch(checked = s.hapticsEnabled, onCheckedChange = onHapticsEnabled)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Default rest", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { onRestSec((s.defaultRestSec - 15).coerceAtLeast(15)) },
                                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(RevoRadius.sm)).background(c.surfaceRaised)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease rest", tint = c.label, modifier = Modifier.size(16.dp))
                            }
                            Text("${s.defaultRestSec}s", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = c.accentText)
                            IconButton(
                                onClick = { onRestSec((s.defaultRestSec + 15).coerceAtMost(600)) },
                                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(RevoRadius.sm)).background(c.surfaceRaised)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase rest", tint = c.label, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Equipment profile", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EquipmentProfile.PRESETS.take(3).forEach { profile ->
                            val selected = s.equipmentProfileId == profile.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(RevoRadius.sm))
                                    .background(if (selected) c.accentSoft else c.surfaceRaised)
                                    .border(0.75.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(RevoRadius.sm))
                                    .clickable(role = Role.RadioButton) { onEquipmentProfile(profile.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(profile.name, style = MaterialTheme.typography.labelSmall, color = if (selected) c.accentText else c.labelSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipRow("Effort", EffortScale.entries.map { it to it.name }, s.effortScale, onEffortScale)
                    Spacer(Modifier.height(8.dp))
                    ChipRow("1RM", listOf(OneRmFormula.EPLEY to "Epley", OneRmFormula.BRZYCKI to "Brzycki", OneRmFormula.WEIGHTED to "Blend"), s.oneRmFormula, onOneRmFormula)
                    Spacer(Modifier.height(8.dp))
                    ChipRow("Freezes", FreezeRule.entries.map { it to it.name.lowercase().replaceFirstChar { ch -> ch.uppercase() } }, s.freezeRule, onFreezeRule)
                }
            }

            // Health Connect
            item {
                val (hcLabel, hcColor) = when (state.hcConnectionState) {
                    HealthConnectConnectionState.CONNECTED -> "Connected" to c.success
                    HealthConnectConnectionState.DISCONNECTED -> "Not connected" to c.labelMuted
                    HealthConnectConnectionState.PROVIDER_MISSING -> "Not installed" to c.warning
                    HealthConnectConnectionState.UPDATE_REQUIRED -> "Update needed" to c.warning
                    HealthConnectConnectionState.UNSUPPORTED -> "Android 9+" to c.labelMuted
                }
                CardShell(padding = RevoSpacing.lg, onClick = onOpenHealthConnect) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Health Connect", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text("Optional historical sync & step reconciliation.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        }
                        RevoProvenanceTag(hcLabel, hcColor)
                    }
                }
            }

            // Exercise media
            item {
                CardShell(padding = RevoSpacing.lg, onClick = onOpenMediaPacks) {
                    SettingsLinkRow("Exercise media & credits", "${state.exerciseMediaUris.size} user-attached · MIT anatomy", onOpenMediaPacks)
                }
            }

            // Data & privacy
            item {
                CardShell(padding = RevoSpacing.lg, onClick = onOpenBackup) {
                    SettingsLinkRow("Data & privacy", "Local backup, restore, CSV export & step reset", onOpenBackup)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RevoPrimaryButton(text = "Export JSON", onClick = onExportJson, modifier = Modifier.weight(1f))
                        RevoSecondaryButton(text = "Import", onClick = onImportFile, modifier = Modifier.weight(1f))
                    }
                }
            }

            // About REVO
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("About REVO", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR_LABEL})", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("Repository: https://github.com/dhairyakumar018/REVO", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("License: AGPL-3.0-or-later", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Anatomy vector geometry derived from MuscleMap by Melih Colpan (MIT). Inspired by openGym (Duarte Santos, AGPL-3.0) and Stepsy (nvllz, GPL-3.0). No Gym visual media or cloud services bundled.",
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
                    goalInput.toIntOrNull()?.coerceIn(0, 100_000)?.let(onDailyGoal)
                    showCustomStepGoal = false
                }) { Text("Save", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomStepGoal = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun SettingsLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RevoRadius.sm))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.label)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.labelMuted)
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
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(RevoRadius.sm))
                        .background(if (isSelected) c.accent else c.surfaceRaised)
                        .clickable(role = Role.RadioButton) { onSelect(value) }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(text, style = MaterialTheme.typography.labelSmall, color = if (isSelected) c.onAccent else c.label)
                }
            }
        }
    }
}
