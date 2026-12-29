package com.physicaltracker.app.ui.screens

import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.ExerciseFormGuide
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.SetMode

@Composable
fun ExercisesScreen(
    state: TrackerUiState,
    onCreateCustom: (String, String, String, SetMode, Boolean) -> Unit,
    onQuickAddToWorkout: (Exercise) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onAttachMedia: (String, Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    var query by remember { mutableStateOf("") }
    var selectedPart by remember { mutableStateOf("All") }
    var selectedEquipment by remember { mutableStateOf("All") }
    var favouritesOnly by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }

    val favIds = state.settings.favouriteExerciseIds
    val bodyParts = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.bodyPart }.distinct().sorted()
    }
    val equipmentTypes = remember(state.exercises) {
        listOf("All") + state.exercises.map { it.equipment }.distinct().sorted()
    }
    val filtered = remember(state.exercises, query, selectedPart, selectedEquipment, favouritesOnly, favIds) {
        state.exercises.filter { ex ->
            (!favouritesOnly || favIds.contains(ex.id)) &&
                (selectedPart == "All" || ex.bodyPart == selectedPart) &&
                (selectedEquipment == "All" || ex.equipment == selectedEquipment) &&
                (query.isBlank() || ex.name.contains(query, ignoreCase = true) ||
                    ex.primaryMuscle.contains(query, ignoreCase = true) ||
                    ex.equipment.contains(query, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Exercises", style = MaterialTheme.typography.headlineLarge, color = c.label)
                    Text("${filtered.size} exercises · tap any for form guide", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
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
                placeholder = { Text("Search name, muscle, equipment") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (favouritesOnly) c.accent else c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                            .clickable(role = Role.Tab) { favouritesOnly = !favouritesOnly }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (favIds.isEmpty()) "★ Saved" else "★ Saved (${favIds.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (favouritesOnly) c.onAccent else c.labelSecondary
                        )
                    }
                }
                items(bodyParts) { part ->
                    val selected = selectedPart == part
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) c.accent else c.surface)
                            .border(0.75.dp, c.hairline, CircleShape)
                            .clickable(role = Role.Tab) { selectedPart = part }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(part, style = MaterialTheme.typography.labelLarge, color = if (selected) c.onAccent else c.labelSecondary)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(equipmentTypes) { equip ->
                    val selected = selectedEquipment == equip
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) c.accentSoft else c.surface)
                            .border(0.75.dp, if (selected) c.accent.copy(alpha = 0.45f) else c.hairline, CircleShape)
                            .clickable(role = Role.Tab) { selectedEquipment = equip }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(equip, style = MaterialTheme.typography.labelSmall, color = if (selected) c.accentText else c.labelMuted)
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { ex ->
            val isFav = favIds.contains(ex.id)
            CardShell(
                padding = 14.dp,
                onClick = { detailExercise = ex }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExerciseFormGuide(exercise = ex, compact = true)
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
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { onToggleFavourite(ex.id) },
                        contentAlignment = Alignment.Center
                    ) {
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
                            .clip(CircleShape)
                            .background(c.surfaceRaised)
                            .clickable(role = Role.Button) { onQuickAddToWorkout(ex) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add ${ex.name} to workout", tint = c.accentText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    detailExercise?.let { ex ->
        val attachedUri = state.exerciseMediaUris[ex.id]
        ExerciseDetailDialog(
            exercise = ex,
            localMediaUri = attachedUri,
            onAttachMedia = { uri -> onAttachMedia(ex.id, uri) },
            onAddToWorkout = {
                onQuickAddToWorkout(ex)
                detailExercise = null
            },
            onDismiss = { detailExercise = null }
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

@Composable
private fun ExerciseDetailDialog(
    exercise: Exercise,
    localMediaUri: String?,
    onAttachMedia: (Uri?) -> Unit,
    onAddToWorkout: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val context = LocalContext.current
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachMedia(uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceRaised,
        title = {
            Column {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = c.label)
                Text(
                    buildList {
                        add(exercise.primaryMuscle)
                        addAll(exercise.secondaryMuscles)
                        add(exercise.equipment)
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (localMediaUri != null) {
                    val uri = remember(localMediaUri) { Uri.parse(localMediaUri) }
                    val mime = remember(uri) { runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty() }
                    if (mime.startsWith("video/")) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(uri)
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.bg)
                        )
                    } else {
                        val bmp = remember(uri) {
                            runCatching {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                                } else {
                                    @Suppress("DEPRECATION")
                                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                                }
                            }.getOrNull()
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "User-attached media for ${exercise.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            ExerciseFormGuide(exercise = exercise)
                        }
                    }
                } else {
                    ExerciseFormGuide(exercise = exercise)
                }

                if (exercise.description.isNotBlank()) {
                    Text(exercise.description, style = MaterialTheme.typography.bodyLarge, color = c.label)
                }

                if (exercise.cues.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Form cues", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = c.accentText)
                        exercise.cues.forEachIndexed { idx, cue ->
                            Text("${idx + 1}. $cue", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { mediaPicker.launch(arrayOf("image/*", "video/*")) }) {
                        Icon(Icons.Rounded.PermMedia, contentDescription = null, tint = c.accentText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (localMediaUri == null) "Attach local photo/video" else "Replace media", color = c.accentText)
                    }
                    if (localMediaUri != null) {
                        TextButton(onClick = { onAttachMedia(null) }) {
                            Text("Remove", color = c.danger)
                        }
                    }
                }

                Text(
                    "Original offline vector form guide. Third-party exercise photo/video packs (such as Gym visual) are not bundled due to proprietary licensing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.labelMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAddToWorkout,
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                shape = CircleShape
            ) { Text("Add to workout") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = c.labelSecondary) }
        }
    )
}
