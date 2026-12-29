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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.physicaltracker.app.ui.components.RevoFilterChip
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.ExperienceLevel
import com.physicaltracker.core.gym.MuscleRegion
import com.physicaltracker.core.gym.ProgPolicy
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.RoutineSlot
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SmartWorkoutBuilder
import com.physicaltracker.core.gym.SmartWorkoutProposal
import com.physicaltracker.core.gym.SmartWorkoutRequest
import com.physicaltracker.core.gym.WeightUnit
import java.time.LocalDate
import java.util.UUID

private val WEEKDAYS = listOf(
    1 to "Mo", 2 to "Tu", 3 to "We", 4 to "Th", 5 to "Fr", 6 to "Sa", 7 to "Su"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    state: TrackerUiState,
    onApplyStarter: (String) -> Unit,
    onAssignDay: (Int, String?) -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onSaveRoutine: (Routine) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val todayDow = LocalDate.now().dayOfWeek.value
    var editingDay by remember { mutableStateOf<Int?>(null) }
    var editingRoutine by remember { mutableStateOf<Routine?>(null) }
    var creatingRoutine by remember { mutableStateOf(false) }
    var showSmartBuilder by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 = Schedule, 1 = Routines

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Plan", style = MaterialTheme.typography.headlineLarge, color = c.label)
                    Text("Weekly split & custom routine builder", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable(role = Role.Button) { creatingRoutine = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create custom routine", tint = c.onAccent)
                }
            }
        }

        // Segmented pill toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(0.75.dp, c.hairline, CircleShape)
                    .padding(4.dp)
            ) {
                listOf("Schedule", "Routines").forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) c.surfaceRaised else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable(role = Role.Tab) { tab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) c.label else c.labelSecondary)
                    }
                }
            }
        }

        // Starter template switcher
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accentSoft)
                        .border(0.75.dp, c.accent.copy(alpha = 0.4f), CircleShape)
                        .clickable(role = Role.Button) { creatingRoutine = true }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("New routine", style = MaterialTheme.typography.bodyMedium, color = c.accentText)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(0.75.dp, c.hairline, CircleShape)
                        .clickable(role = Role.Button) { showSmartBuilder = true }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("Smart build", style = MaterialTheme.typography.bodyMedium, color = c.accentText)
                }
                listOf("ppl" to "Load PPL", "upper-lower" to "Upper/Lower").forEach { (id, label) ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                            .clickable(role = Role.Button) { onApplyStarter(id) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    }
                }
            }
        }

        if (tab == 0) {
            if (state.routines.isEmpty()) {
                item {
                    CardShell(padding = 18.dp) {
                        Text("No plan selected yet", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Start fresh: tap New routine to build your own, or optionally load PPL / Upper/Lower above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                }
            }
            items(WEEKDAYS) { (dow, shortName) ->
                val routine = state.schedule[dow]?.let { rid -> state.routines.firstOrNull { it.id == rid } }
                val isToday = dow == todayDow
                CardShell(
                    padding = 14.dp,
                    raised = isToday,
                    onClick = { editingDay = dow }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            shortName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isToday) c.accentText else c.labelSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (routine != null) c.accentSoft else c.surfaceRaised),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (routine != null) Icons.Rounded.FitnessCenter else Icons.Rounded.NightlightRound,
                                contentDescription = null,
                                tint = if (routine != null) c.accentText else c.labelMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(routine?.name ?: "Rest day", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text(
                                if (routine != null) "${routine.slots.size} exercises · tap to reassign"
                                else "Tap to assign a routine",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelMuted
                            )
                        }
                        if (routine != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.accent)
                                    .clickable(role = Role.Button) { onStartRoutine(routine) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Start ${routine.name}", tint = c.onAccent)
                            }
                        }
                    }
                }
            }
        } else {
            if (state.routines.isEmpty()) {
                item {
                    CardShell(padding = 18.dp) {
                        Text("No routines yet", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap New routine to build your own split or load a starter template above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                }
            }
            items(state.routines, key = { it.id }) { routine ->
                CardShell(padding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleLarge, color = c.label)
                            Text(
                                if (routine.slots.isEmpty()) "No exercises added yet"
                                else routine.slots.joinToString(" · ") { "${it.exerciseName} (${it.sets}×${if (it.mode == SetMode.TIME) "${it.seconds ?: 30}s" else it.reps})" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { editingRoutine = routine }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${routine.name}", tint = c.labelSecondary)
                            }
                            Button(
                                onClick = { onStartRoutine(routine) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Start")
                            }
                        }
                    }
                }
            }
        }
    }

    editingDay?.let { dow ->
        val dayName = WEEKDAYS.first { it.first == dow }.second
        AlertDialog(
            onDismissRequest = { editingDay = null },
            containerColor = c.surfaceRaised,
            title = { Text("Plan $dayName", color = c.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onAssignDay(dow, null)
                        editingDay = null
                    }) { Text("Rest day", color = c.labelSecondary) }
                    state.routines.forEach { routine ->
                        TextButton(onClick = {
                            onAssignDay(dow, routine.id)
                            editingDay = null
                        }) { Text(routine.name, color = c.accentText) }
                    }
                    TextButton(onClick = {
                        editingDay = null
                        creatingRoutine = true
                    }) { Text("+ New routine", color = c.accentText) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingDay = null }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }

    if (creatingRoutine || editingRoutine != null) {
        RoutineEditorDialog(
            initial = editingRoutine,
            allExercises = state.exercises,
            unit = state.settings.weightUnit,
            onSave = { routine ->
                onSaveRoutine(routine)
                creatingRoutine = false
                editingRoutine = null
            },
            onDelete = editingRoutine?.let { existing ->
                {
                    onDeleteRoutine(existing.id)
                    editingRoutine = null
                }
            },
            onDismiss = {
                creatingRoutine = false
                editingRoutine = null
            }
        )
    }

    if (showSmartBuilder) {
        var name by remember { mutableStateOf("Smart Session") }
        var targets by remember { mutableStateOf(setOf(MuscleRegion.CHEST, MuscleRegion.LATS, MuscleRegion.QUADS)) }
        var equip by remember { mutableStateOf(setOf("Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight")) }
        var exp by remember { mutableStateOf(ExperienceLevel.INTERMEDIATE) }
        var proposal by remember { mutableStateOf<SmartWorkoutProposal?>(null) }

        AlertDialog(
            onDismissRequest = { showSmartBuilder = false },
            containerColor = c.surfaceRaised,
            title = { Text("Smart Workout Builder", color = c.label) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Local rule-based generator using your catalogue. Review before saving.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine name") }, singleLine = true)
                    Text("Target muscles", style = MaterialTheme.typography.labelLarge, color = c.label)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            MuscleRegion.CHEST, MuscleRegion.LATS, MuscleRegion.UPPER_BACK,
                            MuscleRegion.FRONT_DELTS, MuscleRegion.QUADS, MuscleRegion.HAMSTRINGS,
                            MuscleRegion.GLUTES, MuscleRegion.BICEPS, MuscleRegion.TRICEPS, MuscleRegion.ABS
                        ).forEach { r ->
                            RevoFilterChip(r.label, r in targets, {
                                targets = if (r in targets && targets.size > 1) targets - r else targets + r
                            })
                        }
                    }
                    Text("Equipment", style = MaterialTheme.typography.labelLarge, color = c.label)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight").forEach { eq ->
                            RevoFilterChip(eq, eq in equip, {
                                equip = if (eq in equip && equip.size > 1) equip - eq else equip + eq
                            })
                        }
                    }
                    Text("Experience", style = MaterialTheme.typography.labelLarge, color = c.label)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExperienceLevel.entries.forEach { lvl ->
                            RevoFilterChip(lvl.label, exp == lvl, { exp = lvl })
                        }
                    }
                    proposal?.let { p ->
                        CardShell(padding = 12.dp) {
                            Text(p.rationale, style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            Spacer(Modifier.height(4.dp))
                            p.routine.slots.forEach { slot ->
                                Text("• ${slot.exerciseName} (${slot.sets}×${if (slot.mode == SetMode.TIME) "${slot.seconds}s" else slot.reps})", style = MaterialTheme.typography.bodyMedium, color = c.label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val p = proposal
                if (p == null) {
                    TextButton(onClick = {
                        proposal = SmartWorkoutBuilder.build(
                            SmartWorkoutRequest(
                                name = name,
                                targetRegions = targets,
                                availableEquipment = equip,
                                durationMinutes = 45,
                                experience = exp,
                                maxExercises = 5
                            ),
                            state.exercises
                        )
                    }) { Text("Generate", color = c.accentText) }
                } else {
                    TextButton(onClick = {
                        onSaveRoutine(p.routine)
                        showSmartBuilder = false
                    }) { Text("Save routine", color = c.accentText) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSmartBuilder = false }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun RoutineEditorDialog(
    initial: Routine?,
    allExercises: List<Exercise>,
    unit: WeightUnit,
    onSave: (Routine) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var slots by remember(initial) { mutableStateOf(initial?.slots ?: emptyList()) }
    var showExercisePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceRaised,
        title = { Text(if (initial == null) "New routine" else "Edit routine", color = c.label) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Exercises (${slots.size})", style = MaterialTheme.typography.labelLarge, color = c.labelSecondary)
                slots.forEachIndexed { idx, slot ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(slot.exerciseName, style = MaterialTheme.typography.titleMedium, color = c.label, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { slots = slots.filterIndexed { i, _ -> i != idx } },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove exercise", tint = c.labelMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniStepper("${slot.sets} sets", onMinus = {
                                slots = slots.toMutableList().also { it[idx] = slot.copy(sets = (slot.sets - 1).coerceAtLeast(1)) }
                            }, onPlus = {
                                slots = slots.toMutableList().also { it[idx] = slot.copy(sets = (slot.sets + 1).coerceAtMost(12)) }
                            })
                            if (slot.mode == SetMode.TIME) {
                                MiniStepper("${slot.seconds ?: 30}s", onMinus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(seconds = ((slot.seconds ?: 30) - 5).coerceAtLeast(5)) }
                                }, onPlus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(seconds = ((slot.seconds ?: 30) + 5).coerceAtMost(600)) }
                                })
                            } else {
                                MiniStepper("${slot.reps} reps", onMinus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(reps = (slot.reps - 1).coerceAtLeast(1)) }
                                }, onPlus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(reps = (slot.reps + 1).coerceAtMost(50)) }
                                })
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (slot.mode != SetMode.TIME) {
                                val step = if (unit == WeightUnit.LB) 5.0 else 2.5
                                val wTxt = if (slot.weight % 1.0 == 0.0) slot.weight.toInt().toString() else slot.weight.toString()
                                MiniStepper("$wTxt ${unit.label}", onMinus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(weight = (slot.weight - step).coerceAtLeast(0.0)) }
                                }, onPlus = {
                                    slots = slots.toMutableList().also { it[idx] = slot.copy(weight = slot.weight + step) }
                                })
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.surfaceRaised)
                                    .clickable {
                                        val policies = ProgPolicy.entries
                                        val nextPolicy = policies[(policies.indexOf(slot.policy) + 1) % policies.size]
                                        slots = slots.toMutableList().also { it[idx] = slot.copy(policy = nextPolicy) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(slot.policy.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                }

                TextButton(onClick = { showExercisePicker = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accentText, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Add exercise", color = c.accentText)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            Routine(
                                id = initial?.id ?: "rt-${UUID.randomUUID().toString().take(8)}",
                                name = trimmed,
                                slots = slots,
                                defaultRestSec = initial?.defaultRestSec ?: 90
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                shape = CircleShape
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = c.danger) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel", color = c.labelSecondary) }
            }
        }
    )

    if (showExercisePicker) {
        AlertDialog(
            onDismissRequest = { showExercisePicker = false },
            containerColor = c.surfaceRaised,
            title = { Text("Pick exercise", color = c.label) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allExercises, key = { it.id }) { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surface)
                                .clickable {
                                    slots = slots + RoutineSlot(
                                        exerciseId = ex.id,
                                        exerciseName = ex.name,
                                        sets = 3,
                                        reps = if (ex.mode == SetMode.REPS) 8 else 1,
                                        seconds = if (ex.mode == SetMode.TIME) 45 else null,
                                        weight = if (ex.mode == SetMode.REPS) 20.0 else 0.0,
                                        mode = ex.mode,
                                        policy = if (ex.mode == SetMode.TIME) ProgPolicy.TIME else ProgPolicy.LINEAR,
                                        assisted = ex.assisted
                                    )
                                    showExercisePicker = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.name, style = MaterialTheme.typography.bodyLarge, color = c.label)
                                Text("${ex.bodyPart} · ${ex.equipment}", style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
                            }
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accentText)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExercisePicker = false }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun MiniStepper(label: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.surfaceRaised)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMinus, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = c.labelSecondary, modifier = Modifier.size(14.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = c.label)
        IconButton(onClick = onPlus, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = c.labelSecondary, modifier = Modifier.size(14.dp))
        }
    }
}
