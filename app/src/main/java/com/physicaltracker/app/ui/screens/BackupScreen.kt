package com.physicaltracker.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.service.AutoBackupFrequency
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackupScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onImportFile: () -> Unit,
    onExportJson: () -> Unit,
    onExportWorkoutsCsv: () -> Unit,
    onExportBodyweightCsv: () -> Unit,
    onExportStepsCsv: () -> Unit,
    onPickAutoBackupFolder: () -> Unit,
    onAutoBackupFrequency: (AutoBackupFrequency) -> Unit,
    onAutoBackupKeepCount: (Int) -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onResetStepHistory: () -> Unit
) {
    val c = TrackerTheme.colors
    val s = state.settings
    val freq = AutoBackupFrequency.fromKey(s.autoBackupFrequency)
    var showFreqDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val lastBackupText = remember(s.lastAutoBackupMs) {
        if (s.lastAutoBackupMs <= 0L) "Never"
        else Instant.ofEpochMilli(s.lastAutoBackupMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a"))
    }
    val folderLabel = remember(s.autoBackupFolderUri) {
        if (s.autoBackupFolderUri.isBlank()) "Tap to choose local folder"
        else Uri.parse(s.autoBackupFolderUri).lastPathSegment?.substringAfterLast(':') ?: "Selected local folder"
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(c.surface)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
            }
            Spacer(Modifier.size(12.dp))
            Text("Backup", style = MaterialTheme.typography.titleLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCaption("IMPORT")
            }
            item {
                CardShell(padding = 6.dp) {
                    BackupActionRow(
                        icon = Icons.Rounded.History,
                        title = "Import",
                        subtitle = "Restore from a Kintempo backup .json or step .csv file (safe preview before replacing).",
                        onClick = onImportFile
                    )
                }
            }

            item {
                SectionCaption("EXPORT & LOCAL AUTO BACKUP")
            }
            item {
                CardShell(padding = 14.dp) {
                    BackupActionRow(
                        icon = Icons.Rounded.Schedule,
                        title = "Auto backup frequency",
                        subtitle = "${freq.label} · last: $lastBackupText",
                        onClick = { showFreqDialog = true }
                    )
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    Text("Number of backups to keep", style = MaterialTheme.typography.bodyLarge, color = c.label)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(c.surfaceRaised)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(0 to "All", 1 to "1", 2 to "2", 3 to "3", 4 to "4", 5 to "5").forEach { (count, lbl) ->
                            val selected = s.autoBackupKeepCount == count
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) c.label else Color.Transparent)
                                    .clickable(role = Role.RadioButton) { onAutoBackupKeepCount(count) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) c.bg else c.labelSecondary
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 10.dp))
                    BackupActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Auto backup location",
                        subtitle = folderLabel,
                        onClick = onPickAutoBackupFolder
                    )
                    if (s.autoBackupFolderUri.isNotBlank()) {
                        TextButton(onClick = onRunAutoBackupNow) {
                            Text("Run auto backup to folder now", color = c.accentText)
                        }
                    }
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    BackupActionRow(
                        icon = Icons.Rounded.SaveAlt,
                        title = "Backup all data now",
                        subtitle = "Save workouts, routines, bodyweight, step history, and hourly slots to a .json file.",
                        onClick = onExportJson
                    )
                }
            }

            item {
                SectionCaption("LEGACY CSV")
            }
            item {
                CardShell(padding = 6.dp) {
                    BackupActionRow(Icons.Rounded.Description, "Export steps CSV", "Date and step count only (no hourly slots).", onExportStepsCsv)
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(horizontal = 12.dp))
                    BackupActionRow(Icons.Rounded.Description, "Export workouts CSV", "One row per completed set for spreadsheets.", onExportWorkoutsCsv)
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(horizontal = 12.dp))
                    BackupActionRow(Icons.Rounded.Description, "Export bodyweight CSV", "Logged weigh-ins in your selected unit.", onExportBodyweightCsv)
                }
            }

            item {
                SectionCaption("DATA CLEANUP")
            }
            item {
                CardShell(padding = 6.dp) {
                    BackupActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = "Reset step history",
                        subtitle = "Clears saved daily steps & hourly slots (useful if upgrading from an early sample build). Workouts stay untouched.",
                        tint = c.danger,
                        onClick = { showResetConfirm = true }
                    )
                }
            }

            item {
                Text(
                    "All backups stay on your device or chosen folder. Kintempo never uploads data to any cloud server.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.labelMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showFreqDialog) {
        AlertDialog(
            onDismissRequest = { showFreqDialog = false },
            containerColor = c.surfaceRaised,
            title = { Text("Auto backup frequency", color = c.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AutoBackupFrequency.entries.forEach { option ->
                        TextButton(onClick = {
                            onAutoBackupFrequency(option)
                            showFreqDialog = false
                        }) {
                            Text(
                                option.label,
                                color = if (option == freq) c.accentText else c.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFreqDialog = false }) { Text("Close", color = c.labelSecondary) }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = c.surfaceRaised,
            title = { Text("Reset step history?", color = c.label) },
            text = {
                Text(
                    "This deletes all recorded daily steps and hourly slots on this device and resets the sensor baseline. Your workouts, routines, and bodyweight stay intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetStepHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    shape = CircleShape
                ) { Text("Reset steps") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
        color = TrackerTheme.colors.labelMuted,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun BackupActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = TrackerTheme.colors.label
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.labelMuted, modifier = Modifier.size(20.dp))
    }
}
