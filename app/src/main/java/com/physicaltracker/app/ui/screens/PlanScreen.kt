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
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Routine
import java.time.LocalDate

private val WEEKDAYS = listOf(
    1 to "Mo", 2 to "Tu", 3 to "We", 4 to "Th", 5 to "Fr", 6 to "Sa", 7 to "Su"
)

@Composable
fun PlanScreen(
    state: TrackerUiState,
    onApplyStarter: (String) -> Unit,
    onAssignDay: (Int, String?) -> Unit,
    onStartRoutine: (Routine) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val todayDow = LocalDate.now().dayOfWeek.value
    var editingDay by remember { mutableStateOf<Int?>(null) }
    var tab by remember { mutableStateOf(0) } // 0 = Schedule, 1 = Routines

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Plan", style = MaterialTheme.typography.headlineLarge, color = c.label)
            Text("Your weekly split & starter routines", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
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
                listOf("ppl" to "Load PPL", "upper-lower" to "Load Upper/Lower").forEach { (id, label) ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                            .clickable(role = Role.Button) { onApplyStarter(id) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.accentText)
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
                            "Start fresh: tap Load PPL or Load Upper/Lower above to add starter routines, or tap a day once you have routines.",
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
                            "Choose a starter split above (PPL or Upper/Lower) when you want routines added.",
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
                                routine.slots.joinToString(" · ") { it.exerciseName },
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.size(10.dp))
                        Button(
                            onClick = { onStartRoutine(routine) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = CircleShape
                        ) {
                            Text("Start")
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
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingDay = null }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }
}
