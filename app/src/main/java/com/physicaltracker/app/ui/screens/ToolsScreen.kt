package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.components.RevoSegmentedControl
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.PlateCalculator
import com.physicaltracker.core.gym.WarmUpCalculator
import com.physicaltracker.core.gym.WeightUnit
import kotlinx.coroutines.delay

/**
 * Offline Fitness Tools suite:
 * - Plate calculator (target load & bar weight)
 * - Warm-up set suggestions
 * - %1RM training load table
 * - Timestamp-based stopwatch & interval timer
 */
@Composable
fun ToolsScreen(
    unit: WeightUnit,
    onBack: () -> Unit
) {
    val c = TrackerTheme.colors
    var toolTab by remember { mutableStateOf(0) } // 0=Plates, 1=Warm-up/%1RM, 2=Timers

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
            Text("Tools", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            item {
                RevoSegmentedControl(
                    options = listOf("Plates", "Warm-up & %", "Timers"),
                    selectedIndex = toolTab,
                    onSelect = { toolTab = it }
                )
            }

            when (toolTab) {
                0 -> item { PlateCalcCard(unit) }
                1 -> item { WarmUpAndPercentCard(unit) }
                else -> {
                    item { StopwatchCard() }
                    item { IntervalTimerCard() }
                }
            }
        }
    }
}

@Composable
private fun PlateCalcCard(unit: WeightUnit) {
    val c = TrackerTheme.colors
    var targetStr by remember { mutableStateOf(if (unit == WeightUnit.LB) "135" else "100") }
    var barStr by remember { mutableStateOf(if (unit == WeightUnit.LB) "45" else "20") }
    val target = targetStr.toDoubleOrNull() ?: 0.0
    val bar = barStr.toDoubleOrNull() ?: 0.0
    val inv = remember(unit) { PlateCalculator.defaultInventory(unit) }
    val res = remember(target, bar, inv) { PlateCalculator.forTotalWeight(target, bar, inv) }

    CardShell(padding = RevoSpacing.lg) {
        Text("Barbell plate calculator", style = MaterialTheme.typography.titleMedium, color = c.label)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = targetStr,
                onValueChange = { targetStr = it },
                label = { Text("Target (${unit.label})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = barStr,
                onValueChange = { barStr = it },
                label = { Text("Bar (${unit.label})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        val perSide = ((target - bar) / 2.0).coerceAtLeast(0.0)
        Text(
            "Per side: ${"%.2f".format(perSide)} ${unit.label}",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = c.accentText
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (res.platesPerSide.isEmpty()) "Bar only"
            else res.platesPerSide.joinToString(" + ") { "${if (it % 1.0 == 0.0) it.toInt() else it}" } + " ${unit.label}",
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            color = c.label
        )
        if (res.missingPerSide > 0.01) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Short by ${"%.2f".format(res.missingPerSide)} ${unit.label} per side with standard plate set.",
                style = MaterialTheme.typography.labelSmall,
                color = c.warning
            )
        }
    }
}

@Composable
private fun WarmUpAndPercentCard(unit: WeightUnit) {
    val c = TrackerTheme.colors
    var loadStr by remember { mutableStateOf(if (unit == WeightUnit.LB) "185" else "100") }
    val load = loadStr.toDoubleOrNull() ?: 0.0
    val bar = if (unit == WeightUnit.LB) 45.0 else 20.0
    val warmUps = remember(load, bar, unit) { WarmUpCalculator.generate(load, bar, unit) }
    val pctRows = remember(load, unit) { WarmUpCalculator.percentageTable(load, unit) }

    Column(verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)) {
        CardShell(padding = RevoSpacing.lg) {
            Text("Warm-up set suggestions", style = MaterialTheme.typography.titleMedium, color = c.label)
            Text("Editable preparation estimate based on your working weight.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = loadStr,
                onValueChange = { loadStr = it },
                label = { Text("Working weight or 1RM (${unit.label})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            warmUps.forEach { s ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.label, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text(
                        "${s.weight} ${unit.label} × ${s.reps}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                        color = c.label
                    )
                }
            }
        }

        CardShell(padding = RevoSpacing.lg) {
            Text("Training percentage table", style = MaterialTheme.typography.titleMedium, color = c.label)
            Spacer(Modifier.height(8.dp))
            pctRows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${row.percent}%", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = c.accentText)
                    Text("${row.weight} ${unit.label}", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold), color = c.label)
                    Text("${row.typicalReps} reps", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
                if (idx < pctRows.lastIndex) HorizontalDivider(color = c.hairline.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun StopwatchCard() {
    val c = TrackerTheme.colors
    var running by remember { mutableStateOf(false) }
    var startMs by remember { mutableLongStateOf(0L) }
    var elapsedBaseMs by remember { mutableLongStateOf(0L) }
    var displayMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(running, startMs) {
        while (running) {
            displayMs = elapsedBaseMs + (System.currentTimeMillis() - startMs)
            delay(100L)
        }
    }

    val secs = displayMs / 1000
    val tenths = (displayMs % 1000) / 100
    val formatted = String.format("%02d:%02d.%d", secs / 60, secs % 60, tenths)

    CardShell(padding = RevoSpacing.lg) {
        Text("Stopwatch", style = MaterialTheme.typography.titleMedium, color = c.label)
        Text("For planks, dead hangs, and timed holds.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        Spacer(Modifier.height(10.dp))
        Text(
            formatted,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp, fontFeatureSettings = "tnum"),
            color = c.label
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RevoPrimaryButton(
                text = if (running) "Pause" else "Start",
                onClick = {
                    if (running) {
                        elapsedBaseMs += System.currentTimeMillis() - startMs
                        running = false
                    } else {
                        startMs = System.currentTimeMillis()
                        running = true
                    }
                },
                modifier = Modifier.weight(1f)
            )
            RevoSecondaryButton(
                text = "Reset",
                onClick = {
                    running = false
                    elapsedBaseMs = 0L
                    displayMs = 0L
                },
                modifier = Modifier.weight(0.7f)
            )
        }
    }
}

@Composable
private fun IntervalTimerCard() {
    val c = TrackerTheme.colors
    var workSecStr by remember { mutableStateOf("40") }
    var restSecStr by remember { mutableStateOf("20") }
    var running by remember { mutableStateOf(false) }
    var isWorkPhase by remember { mutableStateOf(true) }
    var endMs by remember { mutableLongStateOf(0L) }
    var remainingSec by remember { mutableStateOf(40) }

    LaunchedEffect(running, endMs, isWorkPhase) {
        while (running) {
            val left = ((endMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            remainingSec = left
            if (left == 0) {
                isWorkPhase = !isWorkPhase
                val nextDur = if (isWorkPhase) (workSecStr.toIntOrNull() ?: 40) else (restSecStr.toIntOrNull() ?: 20)
                endMs = System.currentTimeMillis() + nextDur.coerceAtLeast(5) * 1000L
            }
            delay(250L)
        }
    }

    CardShell(padding = RevoSpacing.lg) {
        Text("Interval timer", style = MaterialTheme.typography.titleMedium, color = c.label)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = workSecStr,
                onValueChange = { workSecStr = it },
                label = { Text("Work (s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = restSecStr,
                onValueChange = { restSecStr = it },
                label = { Text("Rest (s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "${if (isWorkPhase) "WORK" else "REST"} · ${remainingSec}s",
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = if (isWorkPhase) c.accentText else c.recovery
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RevoPrimaryButton(
                text = if (running) "Stop" else "Start",
                onClick = {
                    if (running) {
                        running = false
                    } else {
                        isWorkPhase = true
                        val dur = (workSecStr.toIntOrNull() ?: 40).coerceAtLeast(5)
                        endMs = System.currentTimeMillis() + dur * 1000L
                        remainingSec = dur
                        running = true
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
