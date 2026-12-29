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
import com.physicaltracker.core.health.HealthConnectConnectionState
import com.physicaltracker.core.steps.SensorAvailability
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrackingDiagnosticsScreen(
    state: TrackerUiState,
    onBack: () -> Unit
) {
    val c = TrackerTheme.colors
    val timeFmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }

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
            Text("Tracking status", style = MaterialTheme.typography.headlineLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
        ) {
            item {
                val (label, tint) = when (state.sensorAvailability) {
                    SensorAvailability.AVAILABLE -> "Available" to c.success
                    SensorAvailability.PERMISSION_DENIED -> "Permission denied" to c.warning
                    SensorAvailability.SENSOR_MISSING -> "Sensor unavailable" to c.danger
                    SensorAvailability.PAUSED -> "Paused" to c.labelMuted
                }
                CardShell(padding = RevoSpacing.lg) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hardware step counter", style = MaterialTheme.typography.titleMedium, color = c.label)
                        RevoProvenanceTag(label, tint)
                    }
                    Spacer(Modifier.height(6.dp))
                    val lastLocal = state.settings.lastStepSyncMs.takeIf { it > 0L }?.let { timeFmt.format(Date(it)) } ?: "Never"
                    Text("Last local update: $lastLocal", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("Cached raw counter: ${if (state.settings.lastRawStepCounter >= 0) state.settings.lastRawStepCounter else "None"}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
            }

            item {
                val (label, tint) = when (state.hcConnectionState) {
                    HealthConnectConnectionState.CONNECTED -> "Connected" to c.success
                    HealthConnectConnectionState.DISCONNECTED -> "Disconnected" to c.labelMuted
                    HealthConnectConnectionState.PROVIDER_MISSING -> "Not installed" to c.warning
                    HealthConnectConnectionState.UPDATE_REQUIRED -> "Update required" to c.warning
                    HealthConnectConnectionState.UNSUPPORTED -> "Unsupported OS" to c.danger
                }
                CardShell(padding = RevoSpacing.lg) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Health Connect", style = MaterialTheme.typography.titleMedium, color = c.label)
                        RevoProvenanceTag(label, tint)
                    }
                    Spacer(Modifier.height(6.dp))
                    val lastHc = state.settings.hcLastSyncMs.takeIf { it > 0L }?.let { timeFmt.format(Date(it)) } ?: "Never"
                    Text("Last sync: $lastHc · ${state.settings.hcLastSyncStatus}", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    Text("Granted permissions: ${state.hcGrantedPermissions.size}", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
            }

            item {
                CardShell(padding = RevoSpacing.lg) {
                    Text("Known platform limitations", style = MaterialTheme.typography.titleMedium, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• REVO uses Android's hardware step counter and low-energy WorkManager sync — zero persistent foreground notification.\n" +
                            "• Some OEM battery savers may delay periodic background updates until you open the app.\n" +
                            "• Devices without TYPE_STEP_COUNTER cannot record local steps automatically; Health Connect imports still work.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                }
            }
        }
    }
}
