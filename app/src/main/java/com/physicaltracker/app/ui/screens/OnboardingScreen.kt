package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.RevoFilterChip
import com.physicaltracker.app.ui.components.RevoPrimaryButton
import com.physicaltracker.app.ui.components.RevoSecondaryButton
import com.physicaltracker.app.ui.components.RevoWordmark
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.steps.DistanceUnit

/**
 * Optional, short offline onboarding for new users.
 * Zero registration, zero email, zero cloud account, and Health Connect stays optional in Settings.
 */
@Composable
fun OnboardingScreen(
    initialWeightUnit: WeightUnit,
    initialDistanceUnit: DistanceUnit,
    initialStepGoal: Int,
    onWeightUnit: (WeightUnit) -> Unit,
    onDistanceUnit: (DistanceUnit) -> Unit,
    onDailyGoal: (Int) -> Unit,
    onRequestActivityPermission: () -> Unit,
    onFinish: () -> Unit
) {
    val c = TrackerTheme.colors
    var step by remember { mutableStateOf(0) }
    var selectedWeight by remember { mutableStateOf(initialWeightUnit) }
    var selectedDistance by remember { mutableStateOf(initialDistanceUnit) }
    var selectedGoal by remember { mutableStateOf(initialStepGoal) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(RevoSpacing.xl),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RevoWordmark(fontSize = 26.sp)
            TextButton(onClick = onFinish) {
                Text("Skip", color = c.labelSecondary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(RevoSpacing.lg)) {
            // Subtle step progress bars
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                (0..3).forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(RevoRadius.sm))
                            .background(if (idx <= step) c.accent else c.inactiveViz)
                    )
                }
            }

            when (step) {
                0 -> {
                    Text(
                        "Understand your body.\nBuild your potential.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = c.label
                    )
                    Text(
                        "REVO Human combines low-energy step tracking, focused workout logging, and an interactive muscle atlas — completely offline with no account.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.labelSecondary
                    )
                    CardShell(padding = RevoSpacing.lg) {
                        Text("Your data stays yours", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "• Stored privately in REVO's local database.\n" +
                                "• Health Connect is optional in Settings.\n" +
                                "• No fake activity, no persistent notification, no ads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                }
                1 -> {
                    Text("Preferred units", style = MaterialTheme.typography.headlineLarge, color = c.label)
                    Text("Choose how loads and distances display. Change anytime in Settings.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    CardShell(padding = RevoSpacing.lg) {
                        Text("Training load", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeightUnit.entries.forEach { u ->
                                RevoFilterChip(u.label.uppercase(), selectedWeight == u, {
                                    selectedWeight = u
                                    onWeightUnit(u)
                                })
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Distance", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DistanceUnit.entries.forEach { d ->
                                RevoFilterChip(d.label.uppercase(), selectedDistance == d, {
                                    selectedDistance = d
                                    onDistanceUnit(d)
                                })
                            }
                        }
                    }
                }
                2 -> {
                    Text("Daily step goal", style = MaterialTheme.typography.headlineLarge, color = c.label)
                    Text("Optional daily movement target using your phone's hardware step counter.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                    CardShell(padding = RevoSpacing.lg) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(5_000, 8_000, 10_000, 12_000).forEach { goal ->
                                RevoFilterChip(
                                    label = "${goal / 1000}k",
                                    selected = selectedGoal == goal,
                                    onClick = {
                                        selectedGoal = goal
                                        onDailyGoal(goal)
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        RevoFilterChip("Turn off goal", selectedGoal == 0, {
                            selectedGoal = 0
                            onDailyGoal(0)
                        })
                    }
                }
                else -> {
                    Text("Automatic step counting", style = MaterialTheme.typography.headlineLarge, color = c.label)
                    Text(
                        "REVO uses your device's low-energy hardware step counter with no persistent notification. Grant physical activity permission to start capturing steps automatically.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.labelSecondary
                    )
                    RevoSecondaryButton(
                        text = "Allow physical activity",
                        onClick = onRequestActivityPermission,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Health Connect history import can be connected optionally anytime under Settings → Health Connect.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.labelMuted
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RevoSpacing.sm)
        ) {
            if (step > 0) {
                RevoSecondaryButton(
                    text = "Back",
                    onClick = { step-- },
                    modifier = Modifier.weight(1f)
                )
            }
            RevoPrimaryButton(
                text = if (step < 3) "Continue" else "Start using REVO",
                onClick = {
                    if (step < 3) step++ else onFinish()
                },
                modifier = Modifier.weight(2f)
            )
        }
    }
}
