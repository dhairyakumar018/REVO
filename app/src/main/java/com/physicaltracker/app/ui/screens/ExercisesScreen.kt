package com.physicaltracker.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import com.physicaltracker.app.ui.components.RevoFilterChip
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.ExerciseSearch
import com.physicaltracker.core.gym.SetMode

@Composable
fun ExercisesScreen(
    state: TrackerUiState,
    onCreateCustom: (String, String, String, SetMode, Boolean) -> Unit,
    onQuickAddToWorkout: (Exercise) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onAttachMedia: (String, Uri?) -> Unit,
    onOpenDetail: (Exercise) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    var query by remember { mutableStateOf("") }
    var selectedPart by remember { mutableStateOf("All") }
    var selectedEquipment by remember { mutableStateOf("All") }
    var favouritesOnly by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }

    val favIds = state.settings.favouriteExerciseIds
    val bodyParts = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.bodyPart }.distinct().sorted()
    }
    val equipmentTypes = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.equipment }.distinct().sorted()
    }
    val filtered = remember(state.exercises, query, selectedPart, selectedEquipment, favouritesOnly, favIds) {
        ExerciseSearch.filter(
            exercises = state.exercises,
            query = query,
            bodyPart = selectedPart,
            equipment = selectedEquipment,
            favouritesOnly = favouritesOnly,
            favouriteIds = favIds
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
                        }
                    }
                    Column {
                        Text("Exercises", style = MaterialTheme.typography.headlineLarge, color = c.label)
                        Text("${filtered.size} exercises · supports RDL, OHP, etc.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(RevoRadius.md))
                        .background(c.accent)
                        .clickable(role = Role.Button) { showCreate = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create custom exercise", tint = c.onAccent)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, muscle, RDL, OHP…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(RevoRadius.md),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    RevoFilterChip(
                        label = if (favIds.isEmpty()) "Saved" else "Saved (${favIds.size})",
                        selected = favouritesOnly,
                        onClick = { favouritesOnly = !favouritesOnly }
                    )
                }
                items(bodyParts) { part ->
                    RevoFilterChip(part, selectedPart == part, { selectedPart = part })
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(equipmentTypes) { equip ->
                    RevoFilterChip(equip, selectedEquipment == equip, { selectedEquipment = equip })
                }
            }
        }

        items(filtered, key = { it.id }) { ex ->
            val isFav = favIds.contains(ex.id)
            CardShell(padding = 14.dp, onClick = { onOpenDetail(ex) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium, color = c.label)
                        val tags = buildList {
                            add(ex.primaryMuscle)
                            add(ex.equipment)
                            if (ex.mode == SetMode.TIME) add("Timed")
                            if (ex.assisted) add("Assisted")
                            if (ex.isCustom) add("Custom")
                            if (state.exerciseMediaUris.containsKey(ex.id)) add("Media")
                        }
                        Text(tags.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
                    }
                    IconButton(onClick = { onToggleFavourite(ex.id) }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFav) "Remove ${ex.name} from saved" else "Save ${ex.name}",
                            tint = if (isFav) c.warning else c.labelMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(RevoRadius.sm))
                            .background(c.surfaceRaised)
                            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.sm))
                            .clickable(role = Role.Button) { onQuickAddToWorkout(ex) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add ${ex.name} to workout", tint = c.accentText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var bodyPart by remember { mutableStateOf("Chest") }
        var equipment by remember { mutableStateOf("Dumbbell") }
        var assisted by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = c.surfaceRaised,
            title = { Text("Create exercise", color = c.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = bodyPart, onValueChange = { bodyPart = it }, label = { Text("Body part") }, singleLine = true)
                    OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = assisted, onCheckedChange = { assisted = it })
                        Text("Assisted lift (lower weight = harder)", style = MaterialTheme.typography.bodyMedium, color = c.label)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreateCustom(name, bodyPart, equipment, SetMode.REPS, assisted)
                        showCreate = false
                    }
                }) { Text("Save", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}
