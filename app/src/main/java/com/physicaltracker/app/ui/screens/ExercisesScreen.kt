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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoFilterChip
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.EquipmentProfile
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.ExerciseComparison
import com.physicaltracker.core.gym.ExerciseSearch
import com.physicaltracker.core.gym.ExerciseSort
import com.physicaltracker.core.gym.SetMode
import java.text.NumberFormat

/**
 * REVO Human Offline Exercise Encyclopedia supporting 5,600+ exercises with indexed filtering,
 * search aliases, equipment profiles, sorting, saved/custom/media filters, and 2–3 exercise comparison.
 */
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
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    var query by remember { mutableStateOf("") }
    var selectedPart by remember { mutableStateOf("All") }
    var selectedEquipment by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf(ExerciseSort.RELEVANCE) }
    var favouritesOnly by remember { mutableStateOf(false) }
    var customOnly by remember { mutableStateOf(false) }
    var downloadedOnly by remember { mutableStateOf(false) }
    var matchEquipmentProfile by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var compareIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCompareDialog by remember { mutableStateOf(false) }

    val favIds = state.settings.favouriteExerciseIds
    val profile = remember(state.settings.equipmentProfileId) {
        EquipmentProfile.byId(state.settings.equipmentProfileId)
    }
    val usageCounts = remember(state.workouts) {
        state.workouts.flatMap { it.entries }.groupingBy { it.exerciseId }.eachCount()
    }
    val bodyParts = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.bodyPart }.distinct().sorted()
    }
    val equipmentTypes = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.equipment }.distinct().sorted()
    }
    val categories = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.category }.distinct().sorted()
    }
    val filtered = remember(
        state.exercises, query, selectedPart, selectedEquipment, selectedCategory,
        selectedSort, favouritesOnly, customOnly, downloadedOnly, matchEquipmentProfile,
        favIds, state.exerciseMediaUris, profile, usageCounts, state.settings.recentExerciseIds
    ) {
        ExerciseSearch.filter(
            exercises = state.exercises,
            query = query,
            bodyPart = selectedPart,
            equipment = selectedEquipment,
            category = selectedCategory,
            favouritesOnly = favouritesOnly,
            customOnly = customOnly,
            downloadedOnly = downloadedOnly,
            favouriteIds = favIds,
            mediaIds = state.exerciseMediaUris.keys,
            allowedEquipment = if (matchEquipmentProfile) profile.equipment else emptySet(),
            sort = selectedSort,
            recentIds = state.settings.recentExerciseIds.toList(),
            usageCounts = usageCounts
        )
    }
    val displayList = remember(filtered) { filtered.take(250) }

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
                        Text("Encyclopedia", style = MaterialTheme.typography.headlineLarge, color = c.label)
                        Text(
                            "${numFmt.format(filtered.size)} of ${numFmt.format(state.exercises.size)} exercises offline",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = c.labelSecondary
                        )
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
                placeholder = { Text("Search name, muscle, RDL, OHP, BSS…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(RevoRadius.md),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Compare bar when 1–3 selected
        if (compareIds.isNotEmpty()) {
            item {
                CardShell(raised = true, padding = 12.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${compareIds.size}/3 selected to compare", style = MaterialTheme.typography.bodyMedium, color = c.label)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { compareIds = emptyList() }) { Text("Clear", color = c.labelMuted) }
                            RevoPrimaryButton(
                                text = "Compare",
                                enabled = compareIds.size >= 2,
                                icon = Icons.AutoMirrored.Rounded.CompareArrows,
                                onClick = { showCompareDialog = true }
                            )
                        }
                    }
                }
            }
        }

        // Quick toggles + Sort row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { RevoFilterChip(if (favIds.isEmpty()) "Saved" else "Saved (${favIds.size})", favouritesOnly, { favouritesOnly = !favouritesOnly }) }
                item { RevoFilterChip("My kit (${profile.name})", matchEquipmentProfile, { matchEquipmentProfile = !matchEquipmentProfile }) }
                item { RevoFilterChip("Custom", customOnly, { customOnly = !customOnly }) }
                item { RevoFilterChip("Has media", downloadedOnly, { downloadedOnly = !downloadedOnly }) }
                items(ExerciseSort.entries) { s ->
                    RevoFilterChip("Sort: ${s.label}", selectedSort == s, { selectedSort = s })
                }
            }
        }

        // Body part chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(bodyParts) { part ->
                    RevoFilterChip(part, selectedPart == part, { selectedPart = part })
                }
            }
        }

        // Category + Equipment chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { cat ->
                    RevoFilterChip(cat.replaceFirstChar { it.uppercase() }, selectedCategory == cat, { selectedCategory = cat })
                }
                items(equipmentTypes) { eq ->
                    RevoFilterChip(eq, selectedEquipment == eq, { selectedEquipment = eq })
                }
            }
        }

        items(displayList, key = { it.id }) { ex ->
            val isFav = favIds.contains(ex.id)
            val isCompared = ex.id in compareIds
            CardShell(padding = 13.dp, onClick = { onOpenDetail(ex) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = c.label)
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            RevoProvenanceTag(ex.primaryMuscle, c.accentText)
                            RevoProvenanceTag(ex.equipment, c.labelSecondary)
                            if (ex.mode == SetMode.TIME) RevoProvenanceTag("Timed", c.recovery)
                            if (ex.isCustom) RevoProvenanceTag("Custom", c.warning)
                            if (state.exerciseMediaUris.containsKey(ex.id)) RevoProvenanceTag("Media", c.success)
                        }
                    }
                    IconButton(
                        onClick = {
                            compareIds = when {
                                isCompared -> compareIds - ex.id
                                compareIds.size < 3 -> compareIds + ex.id
                                else -> compareIds
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = "Compare ${ex.name}",
                            tint = if (isCompared) c.accentText else c.labelMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = { onToggleFavourite(ex.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFav) "Unsave ${ex.name}" else "Save ${ex.name}",
                            tint = if (isFav) c.warning else c.labelMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(RevoRadius.sm))
                            .background(c.surfaceRaised)
                            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.sm))
                            .clickable(role = Role.Button) { onQuickAddToWorkout(ex) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add ${ex.name}", tint = c.accentText, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        if (filtered.size > displayList.size) {
            item {
                Text(
                    "Showing top ${displayList.size} of ${numFmt.format(filtered.size)} matches. Refine search or filters to narrow results.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.labelMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showCompareDialog) {
        val chosen = compareIds.mapNotNull { id -> state.exercises.firstOrNull { it.id == id } }
        val rows = remember(chosen) { ExerciseComparison.buildRows(chosen) }
        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            containerColor = c.surfaceRaised,
            title = { Text("Compare exercises", color = c.label) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        chosen.forEach { ex ->
                            Text(
                                ex.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = c.accentText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = c.hairline)
                    rows.forEach { row ->
                        Text(row.label, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.values.forEach { v ->
                                Text(v, style = MaterialTheme.typography.bodyMedium, color = c.label, modifier = Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider(color = c.hairline.copy(alpha = 0.5f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCompareDialog = false }) { Text("Done", color = c.accentText) }
            }
        )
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
