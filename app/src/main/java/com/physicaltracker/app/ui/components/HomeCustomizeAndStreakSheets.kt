package com.physicaltracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.FreezeRule
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutStreakInfo
import com.physicaltracker.core.ui.HomeCardConfig
import com.physicaltracker.core.ui.HomeCardMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeHomeSheet(
    layout: List<HomeCardConfig>,
    onChangeLayout: (List<HomeCardConfig>) -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text("Customize · Home", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp), color = c.label)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Show what you use, collapse what you rarely open, and hide the rest. Use arrows to reorder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            }

            layout.forEachIndexed { idx, item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surfaceRaised)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.id.title, style = MaterialTheme.typography.titleMedium, color = c.label)
                        Row {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val m = layout.toMutableList()
                                        val tmp = m[idx - 1]
                                        m[idx - 1] = m[idx]
                                        m[idx] = tmp
                                        onChangeLayout(m)
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) c.labelSecondary else c.labelMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < layout.lastIndex) {
                                        val m = layout.toMutableList()
                                        val tmp = m[idx + 1]
                                        m[idx + 1] = m[idx]
                                        m[idx] = tmp
                                        onChangeLayout(m)
                                    }
                                },
                                enabled = idx < layout.lastIndex,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < layout.lastIndex) c.labelSecondary else c.labelMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HomeCardMode.entries.forEach { mode ->
                            val selected = item.mode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) c.surfacePressed else Color.Transparent)
                                    .clickable(role = Role.RadioButton) {
                                        val updated = layout.toMutableList()
                                        updated[idx] = item.copy(mode = mode)
                                        onChangeLayout(updated)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (selected) c.label else c.labelMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakCalendarSheet(
    streak: WorkoutStreakInfo,
    freezeRule: FreezeRule,
    workouts: List<Workout>,
    unitLabel: String,
    today: LocalDate,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val workoutDates = remember(workouts) {
        workouts.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
    }
    val monthWorkouts = remember(workouts, month) {
        workouts.filter {
            val d = runCatching { LocalDate.parse(it.date) }.getOrNull()
            d != null && YearMonth.from(d) == month
        }
    }
    val monthMin = remember(monthWorkouts) {
        monthWorkouts.sumOf { PersonalRecords.workoutDurationMinutes(it) ?: 0 }
    }
    val monthVol = remember(monthWorkouts) {
        monthWorkouts.sumOf { it.completedVolume() }
    }
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    val canGoNext = month.isBefore(YearMonth.from(today))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0x33F59E0B)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(28.dp))
                }
                Column {
                    Text("${streak.current} week streak", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp), color = c.label)
                    Text("Weeks in a row with at least one workout.", style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
                }
            }

            if (freezeRule.maxFreezes > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(freezeRule.maxFreezes) { i ->
                            val banked = i < streak.freezesBanked
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (banked) Color(0x3338BDF8) else c.surfaceRaised),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = if (banked) Color(0xFF38BDF8) else c.labelMuted, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Text(
                        text = when {
                            streak.freezesBanked >= freezeRule.maxFreezes -> "Freezes full. A missed week uses one, no harm done."
                            streak.freezesBanked > 0 -> "${streak.freezesBanked}/${freezeRule.maxFreezes} freeze banked. Earn 1 every 4 trained weeks."
                            else -> "Train 4 weeks to bank your first streak freeze."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary
                    )
                }
            }

            // Month switcher & summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { month = month.minusMonths(1) },
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(c.surfaceRaised)
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = c.label)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.label
                    )
                    val durLabel = if (monthMin > 0) " · ${monthMin / 60}h ${monthMin % 60}m" else ""
                    Text(
                        "${monthWorkouts.size} workouts$durLabel · ${numFmt.format(monthVol.toInt())} $unitLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = c.labelSecondary
                    )
                }
                IconButton(
                    onClick = { if (canGoNext) month = month.plusMonths(1) },
                    enabled = canGoNext,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(c.surfaceRaised)
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = if (canGoNext) c.label else c.labelMuted.copy(alpha = 0.4f))
                }
            }

            // Calendar header (Mon..Sun + flame column)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { d ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(d, style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    }
                }
                Spacer(modifier = Modifier.size(26.dp))
            }

            val firstOfMonth = month.atDay(1)
            val leading = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
            val daysInMonth = month.lengthOfMonth()
            val totalCells = ((leading + daysInMonth + 6) / 7) * 7

            for (wStart in 0 until totalCells step 7) {
                var weekHasWorkout = false
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0..6) {
                        val dayNum = wStart + col - leading + 1
                        if (dayNum !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val d = month.atDay(dayNum)
                            val trained = workoutDates.contains(d)
                            if (trained) weekHasWorkout = true
                            val isToday = d == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (trained) c.accentSoft else c.surfaceRaised.copy(alpha = 0.55f))
                                    .border(
                                        width = if (isToday) 1.5.dp else 0.dp,
                                        color = if (isToday) c.accent else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum", fontWeight = if (trained || isToday) FontWeight.Bold else FontWeight.Normal),
                                        color = if (trained) c.accentText else c.label
                                    )
                                    if (trained) {
                                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(c.accentText))
                                    }
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        if (weekHasWorkout) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Active week", tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
