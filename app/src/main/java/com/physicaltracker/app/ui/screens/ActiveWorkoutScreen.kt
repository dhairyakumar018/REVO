package com.physicaltracker.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.ActiveWorkoutState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.EffortScale
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.PlateCalculator
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SetPhase
import com.physicaltracker.core.gym.SetRow
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.gym.Workout
import java.util.Locale

@Composable
fun ActiveWorkoutScreen(
    active: ActiveWorkoutState,
    allExercises: List<Exercise>,
    allWorkouts: List<Workout>,
    unit: WeightUnit,
    effortScale: EffortScale,
    autoStartRest: Boolean,
    restRemainingSec: Int,
    restPaused: Boolean,
    onSelectExercise: (Int) -> Unit,
    onUpdateSet: (Int, Int, (SetRow) -> SetRow) -> Unit,
    onAddSet: (Int) -> Unit,
    onRemoveSet: (Int, Int) -> Unit,
    onAddExercise: (Exercise) -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onToggleAutoStartRest: (Boolean) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onToggleRestPause: () -> Unit,
    onSkipRest: () -> Unit,
    onFinish: () -> Unit,
    onSuspendToDraft: () -> Unit,
    onDiscard: () -> Unit
) {
    val c = TrackerTheme.colors
    var showPicker by remember { mutableStateOf(false) }
    var showPlates by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = !showPicker && !showPlates && !showCloseConfirm) {
        showCloseConfirm = true
    }

    // Keep screen awake on the gym floor while an active workout is open
    val view = LocalView.current
    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    val totalSets = active.entries.sumOf { it.sets.size }
    val doneSets = active.entries.sumOf { e -> e.sets.count { it.done } }
    val liveVolume = active.entries.sumOf { e ->
        if (e.assisted || e.mode != SetMode.REPS) 0.0
        else e.sets.filter { it.done && it.phase == SetPhase.WORK }
            .sumOf { (it.weight ?: 0.0) * (it.reps ?: 0) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showCloseConfirm = true }, modifier = Modifier.size(40.dp).clip(CircleShape).background(c.surface)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close workout", tint = c.label)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(active.name, style = MaterialTheme.typography.titleMedium, color = c.label)
                Text(
                    "$doneSets/$totalSets sets · ${liveVolume.toInt()} ${unit.label}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = c.labelSecondary
                )
            }
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Finish", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(c.surfaceRaised)
        ) {
            val pct = if (totalSets > 0) doneSets.toFloat() / totalSets else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(c.accent)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Exercise selector pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(active.entries) { idx, entry ->
                val selected = idx == active.selectedExerciseIdx
                val complete = entry.sets.isNotEmpty() && entry.sets.all { it.done }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (complete) c.accentSoft else c.surface)
                        .border(1.5.dp, if (selected) c.accent else c.hairline, CircleShape)
                        .clickable(role = Role.Button) { onSelectExercise(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${idx + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected || complete) c.accentText else c.labelSecondary
                    )
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(0.75.dp, c.hairline, CircleShape)
                        .clickable(role = Role.Button) { showPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add exercise", tint = c.accent, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Active Exercise Card
        val entryIdx = active.selectedExerciseIdx.coerceIn(0, (active.entries.size - 1).coerceAtLeast(0))
        val entry = active.entries.getOrNull(entryIdx)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (entry == null) {
                item {
                    CardShell(padding = 24.dp) {
                        Text("No exercises yet", style = MaterialTheme.typography.titleLarge, color = c.label)
                        Spacer(Modifier.height(6.dp))
                        Text("Add an exercise from your library to start logging sets.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showPicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = CircleShape
                        ) { Text("Add exercise") }
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                entry.exerciseName,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 23.sp),
                                color = c.label,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (entry.mode == SetMode.REPS && !entry.assisted) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c.surface)
                                            .border(0.75.dp, c.hairline, CircleShape)
                                            .clickable(role = Role.Button) { showPlates = true }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Plates", style = MaterialTheme.typography.labelSmall, color = c.label)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (autoStartRest) c.accentSoft else c.surface)
                                        .border(0.75.dp, if (autoStartRest) c.accent.copy(alpha = 0.5f) else c.hairline, CircleShape)
                                    .clickable(role = Role.Switch) { onToggleAutoStartRest(!autoStartRest) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        if (autoStartRest) "Rest on" else "Rest off",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (autoStartRest) c.accentText else c.labelMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveExercise(entryIdx) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${entry.exerciseName}", tint = c.labelMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        val prevEntry = remember(entry.exerciseId, allWorkouts) {
                            PersonalRecords.previousPerformanceFor(entry.exerciseId, allWorkouts)
                        }
                        val priorBest = remember(entry.exerciseId, allWorkouts) {
                            PersonalRecords.allTimeBestFor(entry.exerciseId, allWorkouts)
                        }
                        val hitLivePr = remember(entry, priorBest) {
                            if (priorBest == null) false
                            else entry.sets.any { s ->
                                if (!s.done || s.phase != SetPhase.WORK) false
                                else if (entry.mode == SetMode.TIME) {
                                    val pb = priorBest.bestDurationSec
                                    pb != null && (s.seconds ?: 0) > pb
                                } else if (!entry.assisted && entry.mode == SetMode.REPS) {
                                    val mw = priorBest.maxWeight
                                    mw != null && (s.weight ?: 0.0) > mw + 0.01 && (s.reps ?: 0) > 0
                                } else false
                            }
                        }
                        if (hitLivePr) {
                            Text(
                                "★ New PR above your prior best!",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.accentText
                            )
                        }
                        if (prevEntry != null) {
                            val prevSummary = prevEntry.sets.filter { it.done }.take(4).joinToString(" · ") { s ->
                                if (entry.mode == SetMode.TIME) "${s.seconds ?: 0}s"
                                else {
                                    val w = s.weight ?: 0.0
                                    val wTxt = if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
                                    "${wTxt}${unit.label}×${s.reps ?: 0}"
                                }
                            }
                            if (prevSummary.isNotBlank()) {
                                Text("Previous: $prevSummary", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = c.labelSecondary)
                            }
                        }
                        active.reasons[entry.exerciseId]?.let { reason ->
                            Text("↑ $reason", style = MaterialTheme.typography.bodyMedium, color = c.accentText)
                        }
                    }
                }

                item {
                    CardShell(padding = 12.dp) {
                        entry.sets.forEachIndexed { setIdx, set ->
                            SetRowEditor(
                                index = setIdx,
                                set = set,
                                mode = entry.mode,
                                unit = unit,
                                effortScale = effortScale,
                                canDelete = entry.sets.size > 1,
                                onUpdate = { transform -> onUpdateSet(entryIdx, setIdx, transform) },
                                onDelete = { onRemoveSet(entryIdx, setIdx) }
                            )
                            if (setIdx != entry.sets.lastIndex) {
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { onAddSet(entryIdx) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accentText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Add set", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                        }
                    }
                }
            }
        }

        // Docked Rest Timer Bar (openGym style)
        if (restRemainingSec > 0) {
            val mins = restRemainingSec / 60
            val secs = restRemainingSec % 60
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceRaised)
                    .border(0.75.dp, c.hairline)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        String.format(Locale.getDefault(), "%d:%02d", mins, secs),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"),
                        color = c.label
                    )
                    Text(if (restPaused) "Paused" else "Rest", style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onAdjustRest(-15) }) { Text("-15s", color = c.label) }
                    TextButton(onClick = { onAdjustRest(15) }) { Text("+15s", color = c.label) }
                    IconButton(onClick = onToggleRestPause) {
                        Icon(
                            if (restPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (restPaused) "Resume rest" else "Pause rest",
                            tint = c.label
                        )
                    }
                    Button(
                        onClick = onSkipRest,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) { Text("Skip") }
                }
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = c.surfaceRaised,
            title = { Text("Add exercise", color = c.label) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allExercises, key = { it.id }) { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surface)
                                .clickable {
                                    onAddExercise(ex)
                                    showPicker = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(ex.name, style = MaterialTheme.typography.bodyLarge, color = c.label)
                                Text("${ex.primaryMuscle} · ${ex.equipment}", style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
                            }
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accent)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }

    if (showPlates) {
        val plateEntry = active.entries.getOrNull(active.selectedExerciseIdx.coerceIn(0, (active.entries.size - 1).coerceAtLeast(0)))
        if (plateEntry != null) {
        val defaultBar = if (unit == WeightUnit.LB) 45.0 else 20.0
        var barWeight by remember(unit) { mutableStateOf(defaultBar) }
        val targetWeight = plateEntry.sets.firstOrNull { !it.done }?.weight ?: plateEntry.sets.firstOrNull()?.weight ?: defaultBar
        val inv = remember(unit) { PlateCalculator.defaultInventory(unit) }
        val res = remember(targetWeight, barWeight, inv) {
            PlateCalculator.forTotalWeight(targetWeight, barWeight, inv)
        }

        AlertDialog(
            onDismissRequest = { showPlates = false },
            containerColor = c.surfaceRaised,
            title = { Text("Plate calculator", color = c.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Target: ${if (targetWeight % 1.0 == 0.0) targetWeight.toInt() else targetWeight} ${unit.label} · Bar: ${barWeight.toInt()} ${unit.label}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        color = c.label
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val barOptions = if (unit == WeightUnit.LB) listOf(35.0, 45.0) else listOf(15.0, 20.0)
                        barOptions.forEach { b ->
                            val selected = barWeight == b
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) c.accent else c.surface)
                                    .clickable { barWeight = b }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("${b.toInt()} ${unit.label} bar", style = MaterialTheme.typography.labelSmall, color = if (selected) c.onAccent else c.label)
                            }
                        }
                    }
                    Text(
                        if (res.platesPerSide.isEmpty()) "Empty bar (no plates needed)."
                        else "Each side: ${res.platesPerSide.joinToString(" + ") { p -> if (p % 1.0 == 0.0) p.toInt().toString() else p.toString() }} ${unit.label}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = c.accentText
                    )
                    if (res.missingPerSide > 0.01) {
                        Text(
                            String.format(Locale.getDefault(), "Unmatched remainder: %.2f %s per side", res.missingPerSide, unit.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.warning
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlates = false }) { Text("Done", color = c.accentText) }
            }
        )
        }
    }

    if (showCloseConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            containerColor = c.surfaceRaised,
            title = { Text("Leave workout?", color = c.label) },
            text = {
                Text(
                    "Save your progress as a local draft to resume later from Today, or discard this session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseConfirm = false
                        onSuspendToDraft()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                    shape = CircleShape
                ) { Text("Save draft") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showCloseConfirm = false
                        onDiscard()
                    }) { Text("Discard", color = c.danger) }
                    TextButton(onClick = { showCloseConfirm = false }) { Text("Keep going", color = c.labelSecondary) }
                }
            }
        )
    }
}

@Composable
private fun SetRowEditor(
    index: Int,
    set: SetRow,
    mode: SetMode,
    unit: WeightUnit,
    effortScale: EffortScale,
    canDelete: Boolean,
    onUpdate: ((SetRow) -> SetRow) -> Unit,
    onDelete: () -> Unit
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (set.done) c.accentSoft else c.surfaceRaised)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Set index badge (tap toggles warmup/work)
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (set.phase == SetPhase.WARMUP) c.warning.copy(alpha = 0.25f) else c.surface)
                .clickable(role = Role.Button) {
                    onUpdate {
                        it.copy(phase = if (it.phase == SetPhase.WORK) SetPhase.WARMUP else SetPhase.WORK)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (set.phase == SetPhase.WARMUP) "W" else "${index + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (set.phase == SetPhase.WARMUP) c.warning else c.label
            )
        }

        if (mode == SetMode.TIME) {
            val sec = set.seconds ?: 30
            StepperPill(
                label = "${sec}s",
                onMinus = { onUpdate { it.copy(seconds = ((it.seconds ?: 30) - 5).coerceAtLeast(5)) } },
                onPlus = { onUpdate { it.copy(seconds = ((it.seconds ?: 30) + 5).coerceAtMost(600)) } },
                modifier = Modifier.weight(1f)
            )
        } else {
            val w = set.weight ?: 0.0
            val wStep = if (unit == WeightUnit.LB) 5.0 else 2.5
            StepperPill(
                label = "${if (w % 1.0 == 0.0) w.toInt() else w} ${unit.label}",
                onMinus = { onUpdate { it.copy(weight = ((it.weight ?: 0.0) - wStep).coerceAtLeast(0.0)) } },
                onPlus = { onUpdate { it.copy(weight = (it.weight ?: 0.0) + wStep) } },
                modifier = Modifier.weight(1.1f)
            )
            val r = set.reps ?: 0
            StepperPill(
                label = "${r}r",
                onMinus = { onUpdate { it.copy(reps = ((it.reps ?: 0) - 1).coerceAtLeast(0)) } },
                onPlus = { onUpdate { it.copy(reps = (it.reps ?: 0) + 1) } },
                modifier = Modifier.weight(0.85f)
            )
        }

        if (effortScale != EffortScale.NONE && mode == SetMode.REPS) {
            val valText = when (effortScale) {
                EffortScale.RIR -> set.rir?.let { "R${it.toInt()}" } ?: "RIR"
                EffortScale.RPE -> set.rpe?.let { "@${it.toInt()}" } ?: "RPE"
                EffortScale.NONE -> ""
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button) {
                        onUpdate {
                            if (effortScale == EffortScale.RIR) {
                                val next = when (it.rir?.toInt()) {
                                    null -> 2.0; 2 -> 1.0; 1 -> 0.0; 0 -> 3.0; else -> null
                                }
                                it.copy(rir = next)
                            } else {
                                val next = when (it.rpe?.toInt()) {
                                    null -> 8.0; 8 -> 9.0; 9 -> 10.0; 10 -> 7.0; else -> null
                                }
                                it.copy(rpe = next)
                            }
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 7.dp)
            ) {
                Text(valText, style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
            }
        }

        if (canDelete && !set.done) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete set", tint = c.labelMuted, modifier = Modifier.size(16.dp))
            }
        }

        // Complete toggle
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (set.done) c.accent else c.surface)
                .border(1.dp, if (set.done) c.accent else c.labelMuted, CircleShape)
                .clickable(role = Role.Checkbox) { onUpdate { it.copy(done = !it.done) } }
                .semantics { contentDescription = if (set.done) "Mark set incomplete" else "Complete set" },
            contentAlignment = Alignment.Center
        ) {
            if (set.done) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StepperPill(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.surface)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onMinus, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = c.labelSecondary, modifier = Modifier.size(14.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
            color = c.label
        )
        IconButton(onClick = onPlus, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = c.labelSecondary, modifier = Modifier.size(14.dp))
        }
    }
}
