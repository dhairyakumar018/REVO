package com.physicaltracker.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.physicaltracker.core.backup.RestorePreview
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.physicaltracker.app.service.StepSyncManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.physicaltracker.app.ui.TrackerViewModel
import com.physicaltracker.app.ui.components.AppLaunchSplash
import com.physicaltracker.app.ui.screens.AchievementsScreen
import com.physicaltracker.app.ui.screens.ActiveWorkoutScreen
import com.physicaltracker.app.ui.screens.BackupScreen
import com.physicaltracker.app.ui.screens.ExercisesScreen
import com.physicaltracker.app.ui.screens.PlanScreen
import com.physicaltracker.app.ui.screens.SettingsScreen
import com.physicaltracker.app.ui.screens.StatsScreen
import com.physicaltracker.app.ui.screens.TodayScreen
import com.physicaltracker.app.ui.theme.PhysicalTrackerTheme
import com.physicaltracker.app.ui.theme.ThemeMode
import com.physicaltracker.app.ui.theme.TrackerTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhysicalTrackerRoot()
        }
    }
}

private enum class RootTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Home),
    PLAN("Plan", Icons.Rounded.CalendarMonth),
    STATS("Stats", Icons.Rounded.BarChart),
    EXERCISES("Exercises", Icons.Rounded.FitnessCenter)
}

@Composable
private fun PhysicalTrackerRoot(vm: TrackerViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(RootTab.TODAY) }
    var statsInitialTab by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = showBackup && state.activeWorkout == null) {
        showBackup = false
    }
    BackHandler(enabled = showAchievements && state.activeWorkout == null) {
        showAchievements = false
    }
    BackHandler(enabled = showSettings && !showBackup && state.activeWorkout == null) {
        showSettings = false
    }
    BackHandler(enabled = !showSettings && !showAchievements && !showBackup && state.activeWorkout == null && currentTab != RootTab.TODAY) {
        currentTab = RootTab.TODAY
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshSensorAvailability()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { vm.exportFullJson(it) } }

    val exportWorkoutsCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { vm.exportWorkoutsCsv(it) } }

    val exportBodyweightCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { vm.exportBodyweightCsv(it) } }

    val exportStepsCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { vm.exportStepsCsv(it) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { vm.stageBackupRestore(it) } }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> uri?.let { vm.setAutoBackupFolder(it) } }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live hardware step listener ONLY while app is visible (ON_RESUME..ON_PAUSE).
    // Background syncing runs via low-energy periodic WorkManager (15 min) with no notification.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    vm.refreshSensorAvailability()
                    StepSyncManager.startForegroundObservation(context) { raw ->
                        vm.onRawStepReading(raw)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    StepSyncManager.stopForegroundObservation()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            StepSyncManager.stopForegroundObservation()
        }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    PhysicalTrackerTheme(
        accentKey = state.settings.accentKey,
        themeMode = ThemeMode.fromKey(state.settings.themeMode)
    ) {
        val c = TrackerTheme.colors
        val activeWorkout = state.activeWorkout

        Box(modifier = Modifier.fillMaxSize()) {
        when {
            activeWorkout != null -> {
                ActiveWorkoutScreen(
                    active = activeWorkout,
                    allExercises = state.exercises,
                    allWorkouts = state.workouts,
                    unit = state.settings.weightUnit,
                    effortScale = state.settings.effortScale,
                    autoStartRest = state.settings.autoStartRestTimer,
                    restRemainingSec = state.restRemainingSec,
                    restPaused = state.restPaused,
                    onSelectExercise = vm::selectActiveExercise,
                    onUpdateSet = vm::updateSet,
                    onAddSet = vm::addSetToEntry,
                    onRemoveSet = vm::removeSetFromEntry,
                    onAddExercise = vm::addExerciseToActive,
                    onRemoveExercise = vm::removeExerciseFromActive,
                    onToggleAutoStartRest = vm::setAutoStartRestTimer,
                    onAdjustRest = vm::adjustRestTimer,
                    onToggleRestPause = vm::toggleRestPause,
                    onSkipRest = vm::skipRestTimer,
                    onFinish = vm::finishActiveWorkout,
                    onSuspendToDraft = vm::suspendWorkoutToDraft,
                    onDiscard = vm::discardActiveWorkout
                )
            }

            showAchievements -> {
                AchievementsScreen(
                    state = state,
                    onBack = { showAchievements = false }
                )
            }

            showBackup -> {
                BackupScreen(
                    state = state,
                    onBack = { showBackup = false },
                    onImportFile = { importLauncher.launch(arrayOf("application/json", "text/csv", "*/*")) },
                    onExportJson = { exportJsonLauncher.launch("kintempo-${LocalDate.now()}.json") },
                    onExportWorkoutsCsv = { exportWorkoutsCsvLauncher.launch("kintempo-workouts-${LocalDate.now()}.csv") },
                    onExportBodyweightCsv = { exportBodyweightCsvLauncher.launch("kintempo-bodyweight-${LocalDate.now()}.csv") },
                    onExportStepsCsv = { exportStepsCsvLauncher.launch("kintempo-steps-${LocalDate.now()}.csv") },
                    onPickAutoBackupFolder = { autoBackupFolderLauncher.launch(null) },
                    onAutoBackupFrequency = vm::setAutoBackupFrequency,
                    onAutoBackupKeepCount = vm::setAutoBackupKeepCount,
                    onRunAutoBackupNow = vm::runAutoBackupNow,
                    onResetStepHistory = vm::resetStepHistory
                )
            }

            showSettings -> {
                SettingsScreen(
                    state = state,
                    onBack = { showSettings = false },
                    onOpenBackup = { showBackup = true },
                    onThemeMode = vm::setThemeMode,
                    onWeightUnit = vm::setWeightUnit,
                    onDistanceUnit = vm::setDistanceUnit,
                    onDailyGoal = vm::setDailyStepGoal,
                    onDailyActiveMinutesGoal = vm::setDailyActiveMinutesGoal,
                    onDailyActivityCaloriesGoal = vm::setDailyActivityCaloriesGoal,
                    onRestSec = vm::setDefaultRestSec,
                    onAutoStartRest = vm::setAutoStartRestTimer,
                    onDayStartHour = vm::setDayStartHour,
                    onEffortScale = vm::setEffortScale,
                    onOneRmFormula = vm::setOneRmFormula,
                    onFreezeRule = vm::setFreezeRule,
                    onAccentKey = vm::setAccentKey,
                    onExportJson = { exportJsonLauncher.launch("kintempo-${LocalDate.now()}.json") },
                    onExportWorkoutsCsv = { exportWorkoutsCsvLauncher.launch("kintempo-workouts-${LocalDate.now()}.csv") },
                    onExportBodyweightCsv = { exportBodyweightCsvLauncher.launch("kintempo-bodyweight-${LocalDate.now()}.csv") },
                    onExportStepsCsv = { exportStepsCsvLauncher.launch("kintempo-steps-${LocalDate.now()}.csv") },
                    onImportFile = { importLauncher.launch(arrayOf("application/json", "text/csv", "*/*")) }
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.bg)
                        .statusBarsPadding()
                ) {
                    when (currentTab) {
                        RootTab.TODAY -> TodayScreen(
                            state = state,
                            onOpenSettings = { showSettings = true },
                            onOpenAchievements = { showAchievements = true },
                            onSaveHomeLayout = vm::saveHomeLayout,
                            onRequestPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
                                }
                            },
                            onStartRoutine = vm::startRoutine,
                            onStartFreestyle = vm::startFreestyleWorkout,
                            onResumeDraft = vm::resumeSavedDraft,
                            onDiscardDraft = vm::discardSavedDraft,
                            onOpenStepsStats = {
                                statsInitialTab = 1
                                currentTab = RootTab.STATS
                            },
                            onOpenOverviewStats = {
                                statsInitialTab = 0
                                currentTab = RootTab.STATS
                            }
                        )

                        RootTab.PLAN -> PlanScreen(
                            state = state,
                            onApplyStarter = vm::applyStarterPlan,
                            onAssignDay = vm::assignScheduleDay,
                            onStartRoutine = vm::startRoutine,
                            onSaveRoutine = vm::saveRoutine,
                            onDeleteRoutine = vm::deleteRoutine
                        )

                        RootTab.STATS -> StatsScreen(
                            state = state,
                            initialTab = statsInitialTab,
                            onLogBodyweight = vm::logBodyweight,
                            onDeleteWorkout = vm::deleteWorkout,
                            onRepeatWorkout = vm::repeatWorkout
                        )

                        RootTab.EXERCISES -> ExercisesScreen(
                            state = state,
                            onCreateCustom = vm::createCustomExercise,
                            onQuickAddToWorkout = vm::addExerciseToActive,
                            onToggleFavourite = vm::toggleFavouriteExercise,
                            onAttachMedia = vm::attachExerciseMedia
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 92.dp, start = 16.dp, end = 16.dp)
                    )

                    // 5-slot OLED Bottom Bar with raised center acid-lime Start FAB (openGym signature)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(c.bg.copy(alpha = 0.96f))
                            .navigationBarsPadding()
                            .height(74.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(0.5.dp, c.hairline, RoundedCornerShape(0.dp))
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            BottomTabItem(RootTab.TODAY, currentTab == RootTab.TODAY) { currentTab = RootTab.TODAY }
                            BottomTabItem(RootTab.PLAN, currentTab == RootTab.PLAN) { currentTab = RootTab.PLAN }
                            Box(modifier = Modifier.size(64.dp)) // spacer for center FAB
                            BottomTabItem(RootTab.STATS, currentTab == RootTab.STATS) {
                                statsInitialTab = 0
                                currentTab = RootTab.STATS
                            }
                            BottomTabItem(RootTab.EXERCISES, currentTab == RootTab.EXERCISES) { currentTab = RootTab.EXERCISES }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-14).dp)
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(c.accent)
                                .border(3.dp, c.bg, CircleShape)
                                .clickable(role = Role.Button) {
                                    val dow = LocalDate.now().dayOfWeek.value
                                    val planned = state.schedule[dow]?.let { rid ->
                                        state.routines.firstOrNull { it.id == rid }
                                    }
                                    if (planned != null) vm.startRoutine(planned) else vm.startFreestyleWorkout()
                                }
                                .semantics { contentDescription = "Start workout" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
        AppLaunchSplash(
            visible = showLaunchSplash,
            onFinished = { showLaunchSplash = false }
        )
        state.pendingRestore?.let { preview ->
            AlertDialog(
                onDismissRequest = vm::cancelPendingRestore,
                containerColor = c.surfaceRaised,
                title = { Text("Confirm local restore", color = c.label) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (preview) {
                            is RestorePreview.JsonBackup -> {
                                Text(
                                    "This will replace your current workouts, bodyweight logs, hourly step slots, and daily step history on this device with:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.labelSecondary
                                )
                                Text("• ${preview.workouts} workouts · ${preview.bodyweight} weigh-ins", style = MaterialTheme.typography.bodyMedium, color = c.label)
                                Text("• ${preview.routines} routines · ${preview.customExercises} custom exercises", style = MaterialTheme.typography.bodyMedium, color = c.label)
                                Text("• ${preview.stepDays} step days · ${preview.hourlySlots} hourly slots", style = MaterialTheme.typography.bodyMedium, color = c.label)
                                if (preview.droppedRows > 0) {
                                    Text("• ${preview.droppedRows} invalid rows will be skipped", style = MaterialTheme.typography.labelSmall, color = c.warning)
                                }
                            }
                            is RestorePreview.StepsCsv -> {
                                Text(
                                    "This will merge step counts from the selected CSV into your local step history (overwriting matching dates):",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.labelSecondary
                                )
                                Text("• ${preview.stepDays} valid step days", style = MaterialTheme.typography.bodyMedium, color = c.label)
                                if (preview.failedRows > 0) {
                                    Text("• ${preview.failedRows} invalid rows will be skipped", style = MaterialTheme.typography.labelSmall, color = c.warning)
                                }
                            }
                        }
                        Text(
                            "No data is uploaded to any cloud service. Export a backup first if you want to keep a copy.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.labelMuted
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = vm::confirmPendingRestore,
                        colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = androidx.compose.ui.graphics.Color.White),
                        shape = CircleShape
                    ) { Text("Restore & replace") }
                },
                dismissButton = {
                    TextButton(onClick = vm::cancelPendingRestore) { Text("Cancel", color = c.labelSecondary) }
                }
            )
        }
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: RootTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = TrackerTheme.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            tab.icon,
            contentDescription = tab.label,
            tint = if (selected) c.accentText else c.labelMuted,
            modifier = Modifier.size(22.dp)
        )
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.accentText else c.labelMuted
        )
    }
}
