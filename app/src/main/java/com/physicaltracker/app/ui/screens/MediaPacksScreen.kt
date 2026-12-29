package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoFilterChip
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.media.ExerciseMediaManifest
import com.physicaltracker.core.media.MediaQuality
import java.text.NumberFormat

@Composable
fun MediaPacksScreen(
    state: TrackerUiState,
    onSelectQuality: (String) -> Unit = {},
    onClearLocalMedia: () -> Unit = {},
    onBack: () -> Unit
) {
    val c = TrackerTheme.colors
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    val packs = remember { ExerciseMediaManifest.availablePacks() }
    val userAttachedCount = state.exerciseMediaUris.size
    val selectedQuality = MediaQuality.fromKey(state.settings.mediaQualityKey)
    val mitCount = remember(state.exercises) { state.exercises.count { it.textSource == "exercisedb" } }
    val ogCount = remember(state.exercises) { state.exercises.count { it.textSource == "opengym" } }
    val revoCount = remember(state.exercises) { state.exercises.count { it.textSource == "revo" || it.isCustom } }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
            }
            Text("Exercise library", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Catalogue status", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${numFmt.format(state.exercises.size)} total exercises available offline",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        color = c.accentText
                    )
                    Text("Version: ${state.settings.catalogueVersion.ifBlank { "Loading…" }}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    Text(
                        "MIT ExerciseDB text: ${numFmt.format(mitCount)} · AGPL-3.0 openGym text: ${numFmt.format(ogCount)} · REVO/Custom: ${numFmt.format(revoCount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = c.labelSecondary
                    )
                    Text("User-attached local media: $userAttachedCount", style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                    if (userAttachedCount > 0) {
                        Spacer(Modifier.height(8.dp))
                        RevoSecondaryButton("Clear attached media", onClick = { showClearConfirm = true })
                    }
                }
            }

            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Preferred media quality", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Text("Applies to future verified media packs. REVO never upscales low-res assets to HD.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MediaQuality.entries.forEach { q ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { onSelectQuality(q.key) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RevoFilterChip(q.label, selectedQuality == q, { onSelectQuality(q.key) })
                            }
                            Text(q.note, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                    }
                }
            }

            items(packs, key = { it.id }) { pack ->
                CardShell(padding = RevoSpacing.lg) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pack.title, style = MaterialTheme.typography.titleMedium, color = c.label)
                            Text(pack.category, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                        }
                        RevoProvenanceTag(pack.statusLabel, c.recovery)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(pack.licenseNote, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }
            }

            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Asset attribution & licenses", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• MuscleMap anatomy vectors — Copyright (c) 2026 Melih Colpan, MIT License.\n" +
                            "• ExerciseDB v1 text (1,322 entries) — Copyright (c) 2026 Hasan Emir Yıldırım, MIT License.\n" +
                            "• openGym catalogue text (4,310 entries) — Duarte Santos & openGym contributors, AGPL-3.0-or-later.\n" +
                            "• Gym visual illustrations/animations (13,108 files) are strictly EXCLUDED due to proprietary copyright.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = c.surfaceRaised,
            title = { Text("Clear local media links?", color = c.label) },
            text = {
                Text(
                    "Removes REVO's links to attached photos/videos. Exercise metadata, workout history, notes, and original files on your phone stay untouched.",
                    color = c.labelSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { onClearLocalMedia(); showClearConfirm = false }) { Text("Clear", color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}
