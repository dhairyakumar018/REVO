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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.media.ExerciseMediaManifest

@Composable
fun MediaPacksScreen(
    state: TrackerUiState,
    onBack: () -> Unit
) {
    val c = TrackerTheme.colors
    val packs = remember { ExerciseMediaManifest.availablePacks() }
    val userAttachedCount = state.exerciseMediaUris.size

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
            Text("Exercise media", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Local media summary", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${state.exercises.size} exercises in catalogue · $userAttachedCount with user-attached local media",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                    Text(
                        "Text guides and MuscleMap anatomy highlights work 100% offline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                }
            }

            items(packs, key = { it.id }) { pack ->
                CardShell(padding = RevoSpacing.lg) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                        "• MuscleMap anatomy vector paths — Copyright (c) 2026 Melih Colpan, MIT License.\n" +
                            "• Exercise catalogue text & cues — original synthetic content authored for REVO (AGPL-3.0-or-later).\n" +
                            "• Gym visual illustrations/animations from openGym are strictly excluded because their license prohibits third-party redistribution.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                }
            }
        }
    }
}
