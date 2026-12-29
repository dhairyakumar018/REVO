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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoEmptyStateCard
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoScreenHeader
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.components.RevoSectionTitle
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.WarmUpCalculator
import com.physicaltracker.core.gym.Workout
import java.text.NumberFormat

/**
 * REVO Human central training hub: Start empty, resume draft, launch routines,
 * browse exercise catalogue, check recent PRs, and access offline Tools.
 */
@Composable
fun TrainScreen(
    state: TrackerUiState,
    onStartFreestyle: () -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onResumeDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onRepeatWorkout: (Workout) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenInsightsTraining: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    val unit = state.settings.weightUnit.label
    val recentWorkouts = remember(state.workouts) { state.workouts.take(4) }
    val prEvents = remember(state.workouts, state.settings.oneRmFormula) {
        PersonalRecords.computeBrokenPrEvents(state.workouts, state.settings.oneRmFormula).take(4)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
    ) {
        item {
            RevoScreenHeader(
                title = "Train",
                subtitle = "Focus Mode logging & training library",
                trailing = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(RevoRadius.md))
                            .background(c.surface)
                            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.md))
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.label, modifier = Modifier.size(19.dp))
                    }
                }
            )
        }

        // Unfinished session recovery
        state.savedDraft?.let { draft ->
            item {
                val doneSets = draft.entries.sumOf { e -> e.sets.count { it.done } }
                val totalSets = draft.entries.sumOf { it.sets.size }
                CardShell(raised = true, padding = RevoSpacing.lg) {
                    Text("Unfinished session", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Text("${draft.name} · $doneSets/$totalSets sets completed", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RevoPrimaryButton("Resume", onClick = onResumeDraft, icon = Icons.Rounded.PlayArrow)
                        TextButton(onClick = onDiscardDraft) {
                            Text("Discard", color = c.labelMuted)
                        }
                    }
                }
            }
        }

        // Immediate workout actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(RevoSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                RevoPrimaryButton(
                    text = "Start workout",
                    onClick = onStartFreestyle,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
                RevoSecondaryButton(
                    text = "Tools",
                    onClick = onOpenTools,
                    icon = Icons.Rounded.Calculate,
                    modifier = Modifier.weight(0.65f)
                )
            }
        }

        // Exercise catalogue quick entry
        item {
            CardShell(padding = 14.dp, onClick = onOpenExercises) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(RevoRadius.md))
                            .background(c.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.accentText, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Exercise catalogue", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Text(
                            "${state.exercises.size} exercises · aliases, filters & anatomy guides",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.labelMuted)
                }
            }
        }

        // Saved routines
        item {
            RevoSectionTitle("Saved routines")
        }
        if (state.routines.isEmpty()) {
            item {
                RevoEmptyStateCard(
                    title = "No saved routines yet",
                    body = "Create routines in Plan or tap Start workout above to log freely."
                )
            }
        } else {
            items(state.routines, key = { it.id }) { routine ->
                val estMin = remember(routine) { WarmUpCalculator.estimateDurationMinutes(routine) }
                CardShell(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(RevoRadius.sm + 2.dp))
                                .background(c.surfaceRaised),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = c.accentText, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text(
                                "${routine.slots.size} exercises · ~$estMin min est.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelSecondary
                            )
                        }
                        RevoPrimaryButton(text = "Start", onClick = { onStartRoutine(routine) })
                    }
                }
            }
        }

        // Personal Records snapshot
        if (prEvents.isNotEmpty()) {
            item {
                RevoSectionTitle("Recent personal records", actionLabel = "All", onAction = onOpenInsightsTraining)
            }
            item {
                CardShell(padding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prEvents.forEach { pr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.warning, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(pr.exerciseName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.label)
                                        Text("${pr.kind.label} · ${pr.date}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                                    }
                                }
                                Text(
                                    "${"%.1f".format(pr.value)} $unit",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = c.accentText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent workouts
        item {
            RevoSectionTitle("Recent workouts", actionLabel = "History", onAction = onOpenInsightsTraining)
        }
        if (recentWorkouts.isEmpty()) {
            item {
                RevoEmptyStateCard(
                    title = "No workouts logged yet",
                    body = "Your completed sessions and personal records will appear here."
                )
            }
        } else {
            items(recentWorkouts, key = { it.id }) { w ->
                val durMin = if (w.endMs > w.startMs && w.startMs > 0L) ((w.endMs - w.startMs) / 60_000L).coerceAtLeast(1L) else 0L
                val vol = w.completedVolume().toInt()
                CardShell(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text(
                                buildList {
                                    add(w.date)
                                    if (durMin > 0) add("${durMin}m")
                                    add("${w.entries.sumOf { e -> e.sets.count { it.done } }} sets")
                                    if (vol > 0) add("${numFmt.format(vol)} $unit")
                                }.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.labelSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(RevoRadius.sm))
                                .background(c.surfaceRaised)
                                .clickable(role = Role.Button) { onRepeatWorkout(w) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = c.accentText, modifier = Modifier.size(15.dp))
                                Text("Repeat", style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                }
            }
        }
    }
}
