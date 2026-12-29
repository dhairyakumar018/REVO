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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.components.HumanAnatomyView
import com.physicaltracker.app.ui.components.RevoMetricBlock
import com.physicaltracker.app.ui.components.RevoProvenanceTag
import com.physicaltracker.app.ui.components.RevoScreenHeader
import com.physicaltracker.app.ui.components.RevoSectionTitle
import com.physicaltracker.app.ui.components.RevoSegmentedControl
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.MuscleRegion
import com.physicaltracker.core.gym.TrainingDistribution
import java.time.LocalDate

/**
 * REVO Human Body & Human Atlas screen.
 * Features interactive front/back MIT MuscleMap anatomy, real logged training distribution
 * (Today / 7d / 30d), an accessible list-based muscle selector, Muscle Detail sheet, and
 * real body measurements (Health Connect + user weigh-ins).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyScreen(
    state: TrackerUiState,
    onAddExerciseToWorkout: (Exercise) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    var rangeIdx by remember { mutableStateOf(1) } // 0=Today, 1=7d, 2=30d
    val rangeDays = when (rangeIdx) { 0 -> 1; 1 -> 7; else -> 30 }
    var viewIdx by remember { mutableStateOf(0) } // 0=Front, 1=Back
    var isFront = viewIdx == 0
    var selectedRegion by remember { mutableStateOf<MuscleRegion?>(null) }

    val today = remember(state.todayDate) {
        runCatching { LocalDate.parse(state.todayDate) }.getOrDefault(LocalDate.now())
    }
    val exById = remember(state.exercises) { state.exercises.associateBy { it.id } }
    val distribution = remember(state.workouts, exById, today, rangeDays) {
        TrainingDistribution.compute(state.workouts, exById, today, rangeDays)
    }
    val frontIntensity = remember(distribution) { distribution.intensityByAtlasKey(isFront = true) }
    val backIntensity = remember(distribution) { distribution.intensityByAtlasKey(isFront = false) }
    val unitLabel = state.settings.weightUnit.label

    // Real body measurements from Health Connect or native weigh-in logs
    val latestWeight = state.bodyweight.firstOrNull()?.weight
    val hcWeight = state.healthRecords.firstOrNull { it.recordType == "WeightRecord" }?.valueDouble
    val hcBodyFat = state.healthRecords.firstOrNull { it.recordType == "BodyFatRecord" }?.valueDouble
    val hcLeanMass = state.healthRecords.firstOrNull { it.recordType == "LeanBodyMassRecord" }?.valueDouble

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(RevoSpacing.md)
    ) {
        item {
            RevoScreenHeader(
                title = "Body",
                subtitle = "Human Atlas · logged training distribution",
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

        item {
            RevoSegmentedControl(
                options = listOf("Today", "7 days", "30 days"),
                selectedIndex = rangeIdx,
                onSelect = { rangeIdx = it }
            )
        }

        // Interactive Human Atlas Hero Card
        item {
            CardShell(padding = RevoSpacing.lg) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Muscle atlas", style = MaterialTheme.typography.titleMedium, color = c.label)
                        Text(
                            if (distribution.totalWorkingSets == 0) "Neutral — log workouts to highlight trained muscles"
                            else "${distribution.totalWorkingSets} working sets · ${distribution.workoutCount} session${if (distribution.workoutCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                RevoSegmentedControl(
                    options = listOf("Front", "Back"),
                    selectedIndex = viewIdx,
                    onSelect = { viewIdx = it }
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HumanAnatomyView(
                        isFront = isFront,
                        intensityByKey = if (isFront) frontIntensity else backIntensity,
                        selectedRegion = selectedRegion,
                        onSelectRegion = { selectedRegion = it },
                        modifier = Modifier.height(320.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                // Distribution legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendSwatch(c.anatomyMuscleBase, "Untrained")
                        LegendSwatch(c.accent.copy(alpha = 0.5f), "Light")
                        LegendSwatch(c.accent, "Peak focus")
                    }
                    Text("Tap a muscle", style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Shows logged set distribution (1.0 primary, 0.5 secondary) — not measured soreness, recovery, or injury risk. Geometry: MuscleMap (MIT).",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.labelMuted
                )
            }
        }

        // Balance insight (descriptive only)
        distribution.balanceInsight?.let { insight ->
            item {
                CardShell(raised = true, padding = 14.dp) {
                    Text(insight, style = MaterialTheme.typography.bodyMedium, color = c.label)
                }
            }
        }

        // Body Measurements (real recorded/imported data only)
        item {
            RevoSectionTitle("Body measurements")
        }
        item {
            if (latestWeight == null && hcWeight == null && hcBodyFat == null && hcLeanMass == null) {
                CardShell(padding = 14.dp) {
                    Text(
                        "No body measurements recorded yet. Log weigh-ins in Insights → Body or connect Health Connect in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                }
            } else {
                CardShell(padding = RevoSpacing.lg) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val shownWeight = latestWeight ?: hcWeight
                        if (shownWeight != null) {
                            RevoMetricBlock(
                                label = "Weight",
                                value = "${"%.1f".format(shownWeight)} $unitLabel",
                                detail = if (latestWeight != null) "Logged in REVO" else "Health Connect",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (hcBodyFat != null) {
                            RevoMetricBlock(
                                label = "Body fat",
                                value = "${"%.1f".format(hcBodyFat)}%",
                                detail = "Health Connect",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (hcLeanMass != null) {
                            RevoMetricBlock(
                                label = "Lean mass",
                                value = "${"%.1f".format(hcLeanMass)} kg",
                                detail = "Health Connect",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Accessible list-based muscle explorer (alternative to canvas hit-testing)
        item {
            RevoSectionTitle("All muscle groups (${MuscleRegion.entries.size})")
        }
        items(MuscleRegion.entries, key = { it.name }) { region ->
            val stat = distribution.byRegion[region]
            CardShell(padding = 12.dp, onClick = { selectedRegion = region }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(region.label, style = MaterialTheme.typography.titleMedium, color = c.label)
                        val direct = stat?.directSets ?: 0
                        val secondary = stat?.secondarySets ?: 0
                        Text(
                            if (direct == 0 && secondary == 0) "0 sets logged in window"
                            else "$direct direct · $secondary secondary sets",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (direct > 0) c.accentText else c.labelSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(c.inactiveViz)
                        ) {
                            val pct = (stat?.intensity ?: 0f).coerceIn(0f, 1f)
                            if (pct > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(c.accent)
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.labelMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    selectedRegion?.let { region ->
        val stat = distribution.byRegion[region]
        val primaryEx = remember(state.exercises, region) {
            state.exercises.filter { region in MuscleRegion.fromMuscleName(it.primaryMuscle) }
        }
        val secondaryEx = remember(state.exercises, region) {
            state.exercises.filter { ex ->
                ex !in primaryEx && ex.secondaryMuscles.any { region in MuscleRegion.fromMuscleName(it) }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { selectedRegion = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceRaised
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(region.label, style = MaterialTheme.typography.headlineLarge, color = c.label)
                    RevoProvenanceTag(if (region.isFront && region.isBack) "Front & Back" else if (region.isFront) "Front" else "Back", c.accentText)
                }
                Text(region.description, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RevoMetricBlock("Direct sets", "${stat?.directSets ?: 0}", accent = c.accentText)
                    RevoMetricBlock("Secondary", "${stat?.secondarySets ?: 0}")
                    RevoMetricBlock("Sessions", "${stat?.sessionCount ?: 0}")
                }
                HorizontalDivider(color = c.hairline)
                if (primaryEx.isNotEmpty()) {
                    Text("Primary targeting exercises", style = MaterialTheme.typography.titleMedium, color = c.label)
                    primaryEx.take(4).forEach { ex ->
                        MuscleExerciseRow(
                            ex = ex,
                            onOpen = {
                                selectedRegion = null
                                onOpenExerciseDetail(ex)
                            },
                            onAdd = {
                                onAddExerciseToWorkout(ex)
                                selectedRegion = null
                            }
                        )
                    }
                }
                if (secondaryEx.isNotEmpty()) {
                    Text("Secondary involvement", style = MaterialTheme.typography.titleMedium, color = c.labelSecondary)
                    secondaryEx.take(3).forEach { ex ->
                        MuscleExerciseRow(
                            ex = ex,
                            onOpen = {
                                selectedRegion = null
                                onOpenExerciseDetail(ex)
                            },
                            onAdd = {
                                onAddExerciseToWorkout(ex)
                                selectedRegion = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = TrackerTheme.colors.labelMuted)
    }
}

@Composable
private fun MuscleExerciseRow(
    ex: Exercise,
    onOpen: () -> Unit,
    onAdd: () -> Unit
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RevoRadius.sm + 2.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(ex.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.label)
            Text(ex.equipment, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
        }
        IconButton(onClick = onAdd, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = "Add ${ex.name}", tint = c.accentText, modifier = Modifier.size(18.dp))
        }
    }
}
