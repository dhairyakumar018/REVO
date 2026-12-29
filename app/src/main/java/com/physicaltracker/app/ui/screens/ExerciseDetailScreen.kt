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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.HumanAnatomyView
import com.physicaltracker.app.ui.components.LineTrendChart
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.components.RevoSectionTitle
import com.physicaltracker.app.ui.components.RevoSegmentedControl
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.ExerciseSubstitution
import com.physicaltracker.core.gym.MuscleRegion
import com.physicaltracker.core.gym.OneRmCalculator
import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.ProgressiveOverload
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SetPhase
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.gym.Workout

/**
 * Full-screen REVO Human Exercise Detail view with tabbed progressive disclosure:
 * Overview · Technique · Muscles · Progress
 */
@Composable
fun ExerciseDetailScreen(
    exercise: Exercise,
    allExercises: List<Exercise>,
    workouts: List<Workout>,
    localMediaUri: String?,
    isFavourite: Boolean,
    unit: WeightUnit,
    oneRmFormula: OneRmFormula,
    onBack: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAttachMedia: (Uri?) -> Unit,
    onSavePersonalNote: (String) -> Unit = {},
    onAddToWorkout: () -> Unit,
    onOpenAlternative: (Exercise) -> Unit
) {
    val c = TrackerTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detailTab by remember { mutableStateOf(0) } // 0=Overview, 1=Technique, 2=Muscles, 3=Progress
    var showBackView by remember { mutableStateOf(false) }
    var videoPaused by remember { mutableStateOf(false) }
    var journalDraft by remember(exercise.id, exercise.personalNote) { mutableStateOf(exercise.personalNote) }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachMedia(uri) }

    val primaryRegions = remember(exercise) {
        MuscleRegion.fromMuscleName(exercise.primaryMuscle).ifEmpty {
            MuscleRegion.fromMuscleName(exercise.bodyPart)
        }
    }
    val secondaryRegions = remember(exercise) {
        exercise.secondaryMuscles.flatMap { MuscleRegion.fromMuscleName(it) }.distinct()
    }
    val highlightFront = remember(primaryRegions, secondaryRegions) {
        val m = mutableMapOf<String, Float>()
        secondaryRegions.filter { it.isFront }.forEach { r -> r.atlasKeys.forEach { m[it] = 0.4f } }
        primaryRegions.filter { it.isFront }.forEach { r -> r.atlasKeys.forEach { m[it] = 1f } }
        m.toMap()
    }
    val highlightBack = remember(primaryRegions, secondaryRegions) {
        val m = mutableMapOf<String, Float>()
        secondaryRegions.filter { it.isBack }.forEach { r -> r.atlasKeys.forEach { m[it] = 0.4f } }
        primaryRegions.filter { it.isBack }.forEach { r -> r.atlasKeys.forEach { m[it] = 1f } }
        m.toMap()
    }
    val defaultBack = remember(primaryRegions) {
        primaryRegions.isNotEmpty() && primaryRegions.all { !it.isFront && it.isBack }
    }
    DisposableEffect(exercise.id) {
        showBackView = defaultBack
        onDispose {}
    }

    val prevEntry = remember(exercise.id, workouts) { PersonalRecords.previousPerformanceFor(exercise.id, workouts) }
    val overload = remember(exercise, workouts, unit) { ProgressiveOverload.suggest(exercise, workouts, unit) }
    val progressionPoints = remember(exercise.id, workouts, oneRmFormula) {
        workouts.sortedBy { it.date }.mapNotNull { w ->
            val entry = w.entries.firstOrNull { it.exerciseId == exercise.id } ?: return@mapNotNull null
            if (entry.mode != SetMode.REPS || entry.assisted) return@mapNotNull null
            entry.sets
                .filter { it.done && it.phase == SetPhase.WORK }
                .maxOfOrNull { s ->
                    val wt = s.weight ?: 0.0
                    val reps = s.reps ?: 0
                    if (wt > 0.0 && reps > 0) OneRmCalculator.estimate1RM(wt, reps.toDouble(), oneRmFormula)?.toFloat() ?: 0f else 0f
                }
                ?.takeIf { it > 0f }
        }
    }
    val alternatives = remember(exercise, allExercises) {
        ExerciseSubstitution.suggestRanked(exercise, allExercises, limit = 6)
    }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
                }
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = c.label, maxLines = 1)
            }
            IconButton(onClick = onToggleFavourite) {
                Icon(
                    if (isFavourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isFavourite) "Remove from saved" else "Save exercise",
                    tint = if (isFavourite) c.warning else c.labelSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RevoProvenanceTag(exercise.primaryMuscle, c.accentText)
                    RevoProvenanceTag(exercise.equipment, c.labelSecondary)
                    RevoProvenanceTag(exercise.category.replaceFirstChar { it.uppercase() }, c.recovery)
                }
            }

            item {
                RevoSegmentedControl(
                    options = listOf("Overview", "Technique", "Muscles", "Progress"),
                    selectedIndex = detailTab,
                    onSelect = { detailTab = it }
                )
            }

            when (detailTab) {
                0 -> {
                    // Demonstration & media attachment card
                    item {
                        CardShell(padding = RevoSpacing.lg) {
                            if (localMediaUri != null) {
                                val uri = remember(localMediaUri) { Uri.parse(localMediaUri) }
                                val mime = remember(uri) { runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty() }
                                if (mime.startsWith("video/")) {
                                    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
                                    DisposableEffect(lifecycleOwner, videoViewRef) {
                                        val obs = LifecycleEventObserver { _, event ->
                                            if (event == Lifecycle.Event.ON_PAUSE) {
                                                videoViewRef?.pause()
                                                videoPaused = true
                                            }
                                        }
                                        lifecycleOwner.lifecycle.addObserver(obs)
                                        onDispose {
                                            lifecycleOwner.lifecycle.removeObserver(obs)
                                            videoViewRef?.stopPlayback()
                                        }
                                    }
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setVideoURI(uri)
                                                setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                                                setOnPreparedListener { mp -> mp.isLooping = true; start() }
                                                setOnClickListener {
                                                    if (isPlaying) { pause(); videoPaused = true } else { start(); videoPaused = false }
                                                }
                                                videoViewRef = this
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(RevoRadius.md))
                                    )
                                    Text(if (videoPaused) "Paused · tap to resume" else "Looping · tap to pause", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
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
                                            contentDescription = exercise.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(RevoRadius.md))
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                    HumanAnatomyView(
                                        isFront = !showBackView,
                                        intensityByKey = if (showBackView) highlightBack else highlightFront,
                                        modifier = Modifier.height(200.dp)
                                    )
                                }
                                Text(
                                    "Proprietary Gym visual animations are excluded. Attach your own licensed photo/video locally below.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.labelMuted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(RevoRadius.sm + 2.dp))
                                        .background(c.surfaceRaised)
                                        .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.sm + 2.dp))
                                        .clickable(role = Role.Button) { mediaPicker.launch(arrayOf("image/*", "video/*")) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.PermMedia, contentDescription = null, tint = c.accentText, modifier = Modifier.size(16.dp))
                                        Text(if (localMediaUri != null) "Replace media" else "Attach photo/video", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = c.label)
                                    }
                                }
                                if (localMediaUri != null) {
                                    TextButton(onClick = { onAttachMedia(null) }) { Text("Remove", color = c.danger) }
                                }
                            }
                        }
                    }
                    if (exercise.description.isNotBlank()) {
                        item {
                            CardShell(padding = RevoSpacing.lg) {
                                Text(exercise.description, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text("Source: ${exercise.textSource} · License: ${exercise.sourceLicense}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                        }
                    }
                    if (alternatives.isNotEmpty()) {
                        item { RevoSectionTitle("Ranked alternatives") }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                alternatives.forEach { alt ->
                                    CardShell(padding = 12.dp, onClick = { onOpenAlternative(alt.exercise) }) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(alt.exercise.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.label)
                                                Text(alt.reason, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                                            }
                                            Text("View →", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Technique cues + Personal Journal
                    item {
                        CardShell(padding = RevoSpacing.lg) {
                            Text("Execution steps", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Spacer(Modifier.height(6.dp))
                            if (exercise.cues.isEmpty()) {
                                Text("No verified step cues recorded for this exercise.", style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
                            } else {
                                exercise.cues.forEachIndexed { idx, cue ->
                                    Text("${idx + 1}. $cue", style = MaterialTheme.typography.bodyMedium, color = c.label)
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                    item {
                        CardShell(padding = RevoSpacing.lg) {
                            Text("Technique journal", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text("Seat height, grip width, bench angle, or personal cues — stored locally.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = journalDraft,
                                onValueChange = { journalDraft = it },
                                placeholder = { Text("e.g. Seat #4, grip thumb-width from knurling…") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            RevoPrimaryButton(
                                text = "Save note",
                                onClick = { onSavePersonalNote(journalDraft) }
                            )
                        }
                    }
                }

                2 -> {
                    // Muscles Front & Back Atlas view
                    item {
                        CardShell(padding = RevoSpacing.lg) {
                            RevoSegmentedControl(
                                options = listOf("Front muscles", "Back muscles"),
                                selectedIndex = if (showBackView) 1 else 0,
                                onSelect = { showBackView = it == 1 }
                            )
                            Spacer(Modifier.height(12.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(270.dp), contentAlignment = Alignment.Center) {
                                HumanAnatomyView(
                                    isFront = !showBackView,
                                    intensityByKey = if (showBackView) highlightBack else highlightFront,
                                    modifier = Modifier.height(270.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Primary: ${exercise.primaryMuscle}", style = MaterialTheme.typography.bodyMedium, color = c.accentText)
                            if (exercise.secondaryMuscles.isNotEmpty()) {
                                Text("Secondary: ${exercise.secondaryMuscles.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            }
                        }
                    }
                }

                else -> {
                    // Progress, overload suggestion & history
                    overload?.let { sug ->
                        item {
                            CardShell(raised = true, padding = RevoSpacing.lg) {
                                Text(sug.message, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = c.label)
                                Text("${sug.basis} · editable suggestion only", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                        }
                    }
                    item {
                        CardShell(padding = RevoSpacing.lg) {
                            Text("Previous performance", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Spacer(Modifier.height(6.dp))
                            val setsText = prevEntry?.sets?.filter { it.done }?.joinToString(" · ") { s ->
                                if (exercise.mode == SetMode.TIME) "${s.seconds ?: 0}s" else "${s.weight ?: 0.0}×${s.reps ?: 0}"
                            }
                            Text(
                                if (setsText.isNullOrBlank()) "Not logged yet — complete a set to track progression." else setsText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.labelSecondary
                            )
                            if (progressionPoints.size >= 2) {
                                Spacer(Modifier.height(10.dp))
                                Text("Est. 1RM (${oneRmFormula.displayName}, ${unit.label})", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                                LineTrendChart(points = progressionPoints, description = "Estimated 1RM trend")
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .border(0.75.dp, c.hairline, RoundedCornerShape(0.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            RevoPrimaryButton(
                text = "Add to active workout",
                icon = Icons.Rounded.Add,
                onClick = onAddToWorkout,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
