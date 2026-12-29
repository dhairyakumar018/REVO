package com.physicaltracker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.steps.StepAchievements
import com.physicaltracker.core.steps.StepMetrics
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MILESTONE_ICONS = listOf(
    "🎯", "💪", "🔥", "🌟", "🍀",
    "🗿", "🧭", "🏅", "⚡", "🚀",
    "🏔️", "🦅", "💎", "👑", "🌍",
    "☀️", "🏆", "⭐", "🌠", "🥇"
)

@Composable
fun AchievementsScreen(
    state: TrackerUiState,
    onBack: () -> Unit
) {
    val c = TrackerTheme.colors
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    val summary = remember(state.stepDays, state.settings.dailyStepGoal) {
        StepAchievements.compute(state.stepDays, state.settings.dailyStepGoal)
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
            Text("Achievements", style = MaterialTheme.typography.titleLarge, color = c.label)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "RECORDS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
                    color = c.labelMuted,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            item {
                CardShell(padding = 18.dp) {
                    RecordRow(
                        title = "Best week",
                        subtitle = summary.bestWeek?.let { "${it.startDate} – ${it.endDate}" } ?: "No step history yet",
                        value = summary.bestWeek?.let { numFmt.format(it.steps) } ?: "—",
                        unit = if (summary.bestWeek != null) "steps" else ""
                    )
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 12.dp))
                    RecordRow(
                        title = "Most active month",
                        subtitle = summary.mostActiveMonth?.yearMonth?.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())) ?: "No step history yet",
                        value = summary.mostActiveMonth?.let { numFmt.format(it.steps) } ?: "—",
                        unit = if (summary.mostActiveMonth != null) "steps" else ""
                    )
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 12.dp))
                    RecordRow(
                        title = if (state.settings.dailyStepGoal > 0) "Longest ${numFmt.format(state.settings.dailyStepGoal)}+ steps streak" else "Longest goal streak",
                        subtitle = summary.longestGoalStreak?.let { "${it.startDate} – ${it.endDate}" } ?: if (state.settings.dailyStepGoal > 0) "No goal days yet" else "Set a step goal in Settings",
                        value = summary.longestGoalStreak?.days?.toString() ?: "0",
                        unit = "days"
                    )
                    HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 12.dp))
                    RecordRow(
                        title = "Goal reached",
                        subtitle = if (summary.recordedDays > 0) "${summary.goalPercent}% of recorded days" else "0 recorded days",
                        value = "${summary.goalDays}",
                        unit = "days"
                    )
                }
            }

            item {
                Text(
                    "MILESTONES: ${summary.unlockedMilestones.size} / ${summary.totalMilestones}",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
                    color = c.labelMuted,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            item {
                CardShell(padding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "NEXT BADGE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = c.labelMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (summary.nextMilestone != null) "${numFmt.format(summary.stepsToNext)} steps to go" else "All milestones unlocked!",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.label
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceRaised)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(summary.nextProgress.coerceIn(0f, 1f))
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(if (c.isLight) c.accentText else c.accent)
                                )
                            }
                        }
                        Spacer(Modifier.size(16.dp))
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, c.labelMuted.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.labelMuted, modifier = Modifier.size(22.dp))
                                Text(
                                    summary.nextMilestone?.let { StepAchievements.formatCompact(it) } ?: "MAX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.labelMuted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    val unlockedSet = summary.unlockedMilestones.toSet()
                    val allChunks = StepMetrics.MILESTONES.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        allChunks.forEachIndexed { rowIdx, rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEachIndexed { colIdx, threshold ->
                                    val unlocked = unlockedSet.contains(threshold)
                                    val iconIdx = rowIdx * 4 + colIdx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (unlocked) c.surfaceRaised else c.bg.copy(alpha = 0.55f))
                                            .border(0.75.dp, if (unlocked) c.accent.copy(alpha = 0.4f) else c.hairline, RoundedCornerShape(16.dp))
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (unlocked) {
                                                Text(MILESTONE_ICONS.getOrElse(iconIdx) { "🏅" }, fontSize = 22.sp)
                                            } else {
                                                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = c.labelMuted.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                                            }
                                            Text(
                                                StepAchievements.formatCompact(threshold),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium),
                                                color = if (unlocked) c.label else c.labelMuted.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                                repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordRow(
    title: String,
    subtitle: String,
    value: String,
    unit: String
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.label)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                color = c.label
            )
            if (unit.isNotBlank()) {
                Text(unit, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
            }
        }
    }
}
