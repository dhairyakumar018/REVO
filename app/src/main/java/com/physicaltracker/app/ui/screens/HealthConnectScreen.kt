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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.health.HealthConnectManager
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.health.HealthConnectConnectionState
import com.physicaltracker.core.health.HealthDataCategory
import com.physicaltracker.core.health.HealthSyncStatus
import com.physicaltracker.core.health.HistoricalImportRange
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HealthConnectScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onConnect: (Set<String>) -> Unit,
    onInstallOrUpdateProvider: () -> Unit,
    onOpenManagePermissions: () -> Unit,
    onToggleCategory: (HealthDataCategory) -> Unit,
    onSelectImportRange: (HistoricalImportRange) -> Unit,
    onStartHistoricalImport: (HistoricalImportRange) -> Unit,
    onCancelImport: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: (deleteImportedData: Boolean) -> Unit
) {
    val c = TrackerTheme.colors
    val s = state.settings
    val connState = state.hcConnectionState
    val prog = state.hcImportProgress
    val selectedRange = HistoricalImportRange.fromKey(s.hcImportRange)
    val enabledCats = s.hcEnabledCategories
        .mapNotNull { runCatching { HealthDataCategory.valueOf(it) }.getOrNull() }
        .toSet()

    var showDisconnectDialog by remember { mutableStateOf(false) }

    val lastSyncLabel = remember(s.hcLastSyncMs) {
        if (s.hcLastSyncMs <= 0L) "Never"
        else Instant.ofEpochMilli(s.hcLastSyncMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm"))
    }

    val statusText = when (connState) {
        HealthConnectConnectionState.CONNECTED -> "Connected"
        HealthConnectConnectionState.DISCONNECTED -> "Not connected"
        HealthConnectConnectionState.PROVIDER_MISSING -> "Provider not installed"
        HealthConnectConnectionState.UPDATE_REQUIRED -> "Update required"
        HealthConnectConnectionState.UNSUPPORTED -> "Unsupported Android version"
    }
    val statusColor = when (connState) {
        HealthConnectConnectionState.CONNECTED -> c.success
        HealthConnectConnectionState.UPDATE_REQUIRED,
        HealthConnectConnectionState.PROVIDER_MISSING -> c.warning
        HealthConnectConnectionState.UNSUPPORTED -> c.danger
        HealthConnectConnectionState.DISCONNECTED -> c.labelMuted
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
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.surface)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.label)
            }
            Spacer(Modifier.size(12.dp))
            Text("Health Connect", style = MaterialTheme.typography.titleLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity & Connection Status Card
            item {
                CardShell(padding = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = c.accentText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Android Health Connect", style = MaterialTheme.typography.titleMedium, color = c.label)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(statusText, style = MaterialTheme.typography.bodyMedium, color = statusColor)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = when (connState) {
                            HealthConnectConnectionState.UNSUPPORTED ->
                                "Health Connect requires Android 9 (API 28) or newer. REVO continues to work locally with your device step sensor and workout logger."
                            HealthConnectConnectionState.PROVIDER_MISSING ->
                                "Install Health Connect from Google Play to import your existing steps, workouts, sleep, and body history from apps like Samsung Health."
                            HealthConnectConnectionState.UPDATE_REQUIRED ->
                                "An updated version of Health Connect is required before REVO can read your records."
                            else ->
                                "Connect Health Connect to bring your existing fitness and health history into REVO. Your imported data is stored locally on your device."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )

                    Spacer(Modifier.height(14.dp))
                    when (connState) {
                        HealthConnectConnectionState.UNSUPPORTED -> Unit
                        HealthConnectConnectionState.PROVIDER_MISSING -> {
                            Button(
                                onClick = onInstallOrUpdateProvider,
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Install Health Connect") }
                        }
                        HealthConnectConnectionState.UPDATE_REQUIRED -> {
                            Button(
                                onClick = onInstallOrUpdateProvider,
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Update Health Connect") }
                        }
                        HealthConnectConnectionState.DISCONNECTED -> {
                            Button(
                                onClick = {
                                    val perms = HealthConnectManager.requestedPermissionsFor(
                                        categories = enabledCats.ifEmpty { setOf(HealthDataCategory.ACTIVITY) },
                                        includeHistoryPermission = state.hcHistoryFeatureAvailable
                                    )
                                    onConnect(perms)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Connect Health Connect") }
                        }
                        HealthConnectConnectionState.CONNECTED -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !prog.active,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Sync now")
                                }
                                Button(
                                    onClick = onOpenManagePermissions,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.surfaceRaised, contentColor = c.label),
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Permissions") }
                            }
                        }
                    }
                }
            }

            // Live Import / Sync Progress Card
            if (prog.active || prog.status == HealthSyncStatus.PARTIAL || prog.status == HealthSyncStatus.ERROR || prog.completedAtMs > 0L) {
                item {
                    CardShell(raised = true, padding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = when (prog.status) {
                                        HealthSyncStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                        HealthSyncStatus.ERROR, HealthSyncStatus.PARTIAL -> Icons.Rounded.WarningAmber
                                        else -> Icons.Rounded.Sync
                                    },
                                    contentDescription = null,
                                    tint = when (prog.status) {
                                        HealthSyncStatus.COMPLETED -> c.success
                                        HealthSyncStatus.ERROR -> c.danger
                                        HealthSyncStatus.PARTIAL -> c.warning
                                        else -> c.accentText
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(prog.stage.ifBlank { prog.status.name }, style = MaterialTheme.typography.titleMedium, color = c.label)
                            }
                            if (prog.active) {
                                IconButton(onClick = onCancelImport, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel import", tint = c.labelSecondary)
                                }
                            }
                        }

                        if (prog.active) {
                            Spacer(Modifier.height(8.dp))
                            if (prog.totalChunks > 0) {
                                LinearProgressIndicator(
                                    progress = { (prog.chunksCompleted.toFloat() / prog.totalChunks.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (c.isLight) c.accentText else c.accent,
                                    trackColor = c.surface
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (c.isLight) c.accentText else c.accent,
                                    trackColor = c.surface
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            val meta = buildList {
                                prog.currentCategory?.let { add(it.title) }
                                if (prog.currentDateRangeLabel.isNotBlank()) add(prog.currentDateRangeLabel)
                                add("${prog.importedCount} records")
                            }.joinToString(" · ")
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = c.labelSecondary)
                        } else {
                            if (prog.importedCount > 0 || prog.deletedCount > 0) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Imported ${prog.importedCount} records" + (if (prog.deletedCount > 0) " · removed ${prog.deletedCount}" else ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.labelSecondary
                                )
                            }
                            prog.warningMessage?.let { w ->
                                Spacer(Modifier.height(6.dp))
                                Text(w, style = MaterialTheme.typography.labelSmall, color = c.warning)
                            }
                            prog.errorMessage?.let { e ->
                                Spacer(Modifier.height(6.dp))
                                Text(e, style = MaterialTheme.typography.labelSmall, color = c.danger)
                            }
                        }
                    }
                }
            }

            // Connected Status Summary
            if (connState == HealthConnectConnectionState.CONNECTED) {
                item {
                    CardShell(padding = 16.dp) {
                        Text("Sync summary", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(8.dp))
                        SummaryRow("Last successful sync", lastSyncLabel)
                        SummaryRow("Sync status", s.hcLastSyncStatus.lowercase().replaceFirstChar { it.uppercase() })
                        SummaryRow(
                            "Imported range",
                            if (s.hcEarliestDate.isNotBlank() && s.hcLatestDate.isNotBlank()) "${s.hcEarliestDate} – ${s.hcLatestDate}"
                            else "No records imported yet"
                        )
                        SummaryRow("Imported workouts", "${state.importedWorkouts.size}")
                        SummaryRow("Imported health records", "${state.healthRecords.size}")
                        SummaryRow(
                            "Extended history",
                            when {
                                !state.hcHistoryFeatureAvailable -> "Not supported by provider"
                                state.hcGrantedPermissions.contains(HealthConnectManager.historyPermission()) -> "Authorized"
                                else -> "Restricted (30-day window)"
                            }
                        )
                        if (state.hcDataOrigins.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Discovered sources: ${state.hcDataOrigins.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.labelMuted
                            )
                        }
                        if (s.hcHistoryRestricted) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = c.warning, modifier = Modifier.size(16.dp))
                                Text(
                                    "Only the last 30 days were accessible. Grant extended history access in Health Connect to import older data.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.warning
                                )
                            }
                        }
                    }
                }

                // Historical Import Selector
                item {
                    CardShell(padding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = c.accentText, modifier = Modifier.size(20.dp))
                            Text("Historical import", style = MaterialTheme.typography.titleMedium, color = c.label)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Imports run in 30-day paginated batches so large histories never slow down or fill memory.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HistoricalImportRange.entries.chunked(2).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { range ->
                                        val isSelected = selectedRange == range
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) c.accentSoft else c.surfaceRaised)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) c.accent else c.hairline,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable(role = Role.RadioButton) { onSelectImportRange(range) }
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                range.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                                color = if (isSelected) c.accentText else c.label
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onStartHistoricalImport(selectedRange) },
                            enabled = !prog.active,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Run historical import") }
                    }
                }
            }

            // Data Category Opt-In Controls
            item {
                Text(
                    "DATA CATEGORIES (EXPLICIT OPT-IN)",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                    color = c.labelMuted,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            items(HealthDataCategory.entries, key = { it.name }) { cat ->
                val enabled = enabledCats.contains(cat)
                val requiredPerms = HealthConnectManager.permissionsForCategory(cat)
                val grantedCount = requiredPerms.count { state.hcGrantedPermissions.contains(it) }
                CardShell(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(cat.title, style = MaterialTheme.typography.titleMedium, color = c.label)
                                if (cat.isSensitive) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c.warning.copy(alpha = 0.16f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text("Sensitive", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = c.warning)
                                    }
                                }
                            }
                            Text(cat.description, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                            if (connState == HealthConnectConnectionState.CONNECTED) {
                                Text(
                                    "$grantedCount/${requiredPerms.size} permissions granted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (grantedCount == requiredPerms.size) c.success else c.labelMuted
                                )
                            }
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleCategory(cat) }
                        )
                    }
                }
            }

            if (connState == HealthConnectConnectionState.CONNECTED) {
                item {
                    TextButton(
                        onClick = {
                            val updatedPerms = HealthConnectManager.requestedPermissionsFor(
                                categories = enabledCats,
                                includeHistoryPermission = state.hcHistoryFeatureAvailable
                            )
                            onConnect(updatedPerms)
                        }
                    ) {
                        Text("Request permissions for enabled categories", color = c.accentText)
                    }
                }
                item {
                    CardShell(padding = 14.dp, onClick = { showDisconnectDialog = true }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = c.danger)
                            Column {
                                Text("Disconnect Health Connect", style = MaterialTheme.typography.titleMedium, color = c.danger)
                                Text("Choose whether to keep or delete imported records inside REVO.", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                            }
                        }
                    }
                }
            }

            // Privacy & Reconciliation Explanation
            item {
                CardShell(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.labelMuted, modifier = Modifier.size(16.dp))
                        Text("Privacy & step reconciliation", style = MaterialTheme.typography.titleMedium, color = c.label)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• All imported data stays in REVO's private local database — zero cloud uploads or analytics.\n" +
                            "• Auto-sync runs only when you open or return to REVO (15-min freshness threshold, no continuous polling or persistent notifications).\n" +
                            "• REVO never blindly adds local and Health Connect steps together: overlapping intervals use Health Connect's deduplicated totals, while non-overlapping local steps are preserved. When only daily totals exist, REVO falls back conservatively to the higher daily count.\n" +
                            "• Health measurements are informational only and never medical diagnoses.",
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                        color = c.labelMuted
                    )
                }
            }
        }
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            containerColor = c.surfaceRaised,
            title = { Text("Disconnect Health Connect?", color = c.label) },
            text = {
                Text(
                    "REVO will never delete original records from Health Connect or other apps. Choose what to do with data already imported into REVO:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            showDisconnectDialog = false
                            onDisconnect(false)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Disconnect & keep imported data") }
                    Button(
                        onClick = {
                            showDisconnectDialog = false
                            onDisconnect(true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Disconnect & delete imported data") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) { Text("Cancel", color = c.labelSecondary) }
            }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = c.label)
    }
}
