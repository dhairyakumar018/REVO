package com.physicaltracker.app

import android.Manifest
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.physicaltracker.app.health.HealthConnectManager
import com.physicaltracker.app.service.StepSyncManager
import com.physicaltracker.app.ui.TrackerViewModel
import com.physicaltracker.app.ui.components.AppLaunchSplash
import com.physicaltracker.app.ui.screens.AchievementsScreen
import com.physicaltracker.app.ui.screens.ActiveWorkoutScreen
import com.physicaltracker.app.ui.screens.BackupScreen
import com.physicaltracker.app.ui.screens.BodyScreen
import com.physicaltracker.app.ui.screens.ExerciseDetailScreen
import com.physicaltracker.app.ui.screens.ExercisesScreen
import com.physicaltracker.app.ui.screens.HealthConnectScreen
import com.physicaltracker.app.ui.screens.MediaPacksScreen
import com.physicaltracker.app.ui.screens.OnboardingScreen
import com.physicaltracker.app.ui.screens.PlanScreen
import com.physicaltracker.app.ui.screens.SettingsScreen
import com.physicaltracker.app.ui.screens.StatsScreen
import com.physicaltracker.app.ui.screens.TodayScreen
import com.physicaltracker.app.ui.screens.ToolsScreen
import com.physicaltracker.app.ui.screens.TrackingDiagnosticsScreen
import com.physicaltracker.app.ui.screens.TrainScreen
import com.physicaltracker.app.ui.theme.PhysicalTrackerTheme
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.ThemeMode
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.backup.RestorePreview
import com.physicaltracker.core.gym.Exercise
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val showRationale = intent?.action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            intent?.action == Intent.ACTION_VIEW_PERMISSION_USAGE
        setContent {
            PhysicalTrackerRoot(initialShowHcRationale = showRationale)
        }
    }
}

private enum class RootTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Home),
    PLAN("Plan", Icons.Rounded.CalendarMonth),
    TRAIN("Train", Icons.Rounded.FitnessCenter),
    BODY("Body", Icons.Rounded.AccessibilityNew),
    INSIGHTS("Insights", Icons.Rounded.BarChart)
}

@Composable
private fun PhysicalTrackerRoot(
    initialShowHcRationale: Boolean = false,
    vm: TrackerViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(RootTab.TODAY) }
    var statsInitialTab by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showHealthConnect by remember { mutableStateOf(false) }
    var showHcRationale by remember { mutableStateOf(initialShowHcRationale) }
    var showAchievements by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showExercises by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showMediaPacks by remember { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    var showLaunchSplash by remember { mutableStateOf(!initialShowHcRationale) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Existing users with workouts or step history skip onboarding automatically.
    val shouldShowOnboarding = !state.settings.onboardingCompleted &&
        state.workouts.isEmpty() &&
        state.stepDays.isEmpty() &&
        state.todaySteps == 0 &&
        !initialShowHcRationale

    BackHandler(enabled = detailExercise != null && state.activeWorkout == null) {
        detailExercise = null
    }
    BackHandler(enabled = showMediaPacks && state.activeWorkout == null) {
        showMediaPacks = false
    }
    BackHandler(enabled = showDiagnostics && state.activeWorkout == null) {
        showDiagnostics = false
    }
    BackHandler(enabled = showTools && state.activeWorkout == null) {
        showTools = false
    }
    BackHandler(enabled = showExercises && detailExercise == null && state.activeWorkout == null) {
        showExercises = false
    }
    BackHandler(enabled = showHealthConnect && state.activeWorkout == null) {
        showHealthConnect = false
    }
    BackHandler(enabled = showBackup && state.activeWorkout == null) {
        showBackup = false
    }
    BackHandler(enabled = showAchievements && state.activeWorkout == null) {
        showAchievements = false
    }
    BackHandler(
        enabled = showSettings && !showBackup && !showHealthConnect && !showDiagnostics && !showMediaPacks && state.activeWorkout == null
    ) {
        showSettings = false
    }
    BackHandler(
        enabled = !showSettings && !showHealthConnect && !showAchievements && !showBackup &&
            !showExercises && !showTools && !showDiagnostics && !showMediaPacks &&
            detailExercise == null && state.activeWorkout == null && currentTab != RootTab.TODAY
    ) {
        currentTab = RootTab.TODAY
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshSensorAvailability()
        StepSyncManager.startForegroundObservation(vm.getApplication())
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

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted -> vm.onHealthConnectPermissionsResult(granted) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    vm.refreshSensorAvailability()
                    StepSyncManager.startForegroundObservation(context)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    com.physicaltracker.app.motion.Recorder.backgrounded()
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
        themeMode = ThemeMode.fromKey(state.settings.themeMode),
        reducedMotion = state.settings.reducedMotion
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

                detailExercise != null -> {
                    val ex = detailExercise!!
                    ExerciseDetailScreen(
                        exercise = ex,
                        allExercises = state.exercises,
                        workouts = state.workouts,
                        localMediaUri = state.exerciseMediaUris[ex.id],
                        isFavourite = state.settings.favouriteExerciseIds.contains(ex.id),
                        unit = state.settings.weightUnit,
                        oneRmFormula = state.settings.oneRmFormula,
                        onBack = { detailExercise = null },
                        onToggleFavourite = { vm.toggleFavouriteExercise(ex.id) },
                        onAttachMedia = { uri -> vm.attachExerciseMedia(ex.id, uri) },
                        onSavePersonalNote = { note -> vm.saveExercisePersonalNote(ex.id, note) },
                        onAddToWorkout = {
                            vm.addExerciseToActive(ex)
                            detailExercise = null
                        },
                        onOpenAlternative = { alt -> detailExercise = alt }
                    )
                }

                showTools -> {
                    ToolsScreen(
                        unit = state.settings.weightUnit,
                        onBack = { showTools = false }
                    )
                }

                showExercises -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.bg)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        ExercisesScreen(
                            state = state,
                            onCreateCustom = vm::createCustomExercise,
                            onQuickAddToWorkout = vm::addExerciseToActive,
                            onToggleFavourite = vm::toggleFavouriteExercise,
                            onAttachMedia = vm::attachExerciseMedia,
                            onOpenDetail = { ex ->
                                vm.recordRecentExercise(ex.id)
                                detailExercise = ex
                            },
                            onBack = { showExercises = false }
                        )
                    }
                }

                showMediaPacks -> {
                    MediaPacksScreen(
                        state = state,
                        onSelectQuality = vm::setMediaQualityKey,
                        onClearLocalMedia = vm::clearAllExerciseLocalMedia,
                        onBack = { showMediaPacks = false }
                    )
                }

                showDiagnostics -> {
                    TrackingDiagnosticsScreen(state = state, onBack = { showDiagnostics = false })
                }

                showAchievements -> {
                    AchievementsScreen(state = state, onBack = { showAchievements = false })
                }

                showBackup -> {
                    BackupScreen(
                        state = state,
                        onBack = { showBackup = false },
                        onImportFile = { importLauncher.launch(arrayOf("application/json", "text/csv", "*/*")) },
                        onExportJson = { exportJsonLauncher.launch("revo-${LocalDate.now()}.json") },
                        onExportWorkoutsCsv = { exportWorkoutsCsvLauncher.launch("revo-workouts-${LocalDate.now()}.csv") },
                        onExportBodyweightCsv = { exportBodyweightCsvLauncher.launch("revo-bodyweight-${LocalDate.now()}.csv") },
                        onExportStepsCsv = { exportStepsCsvLauncher.launch("revo-steps-${LocalDate.now()}.csv") },
                        onPickAutoBackupFolder = { autoBackupFolderLauncher.launch(null) },
                        onAutoBackupFrequency = vm::setAutoBackupFrequency,
                        onAutoBackupKeepCount = vm::setAutoBackupKeepCount,
                        onRunAutoBackupNow = vm::runAutoBackupNow,
                        onResetStepHistory = vm::resetStepHistory
                    )
                }

                showHealthConnect -> {
                    HealthConnectScreen(
                        state = state,
                        onBack = { showHealthConnect = false },
                        onConnect = { perms -> hcPermissionLauncher.launch(perms) },
                        onInstallOrUpdateProvider = {
                            runCatching { context.startActivity(HealthConnectManager.buildInstallOrUpdateIntent()) }
                        },
                        onOpenManagePermissions = {
                            runCatching { context.startActivity(HealthConnectManager.buildOpenHealthConnectIntent(context)) }
                        },
                        onToggleCategory = vm::toggleHealthCategory,
                        onSelectImportRange = vm::setHealthImportRange,
                        onStartHistoricalImport = vm::startHistoricalImport,
                        onCancelImport = vm::cancelHistoricalImport,
                        onSyncNow = vm::syncHealthNow,
                        onDisconnect = vm::disconnectHealthConnect
                    )
                }

                showSettings -> {
                    SettingsScreen(
                        state = state,
                        onBack = { showSettings = false },
                        onOpenHealthConnect = { showHealthConnect = true },
                        onOpenBackup = { showBackup = true },
                        onOpenDiagnostics = { showDiagnostics = true },
                        onOpenMediaPacks = { showMediaPacks = true },
                        onThemeMode = vm::setThemeMode,
                        onReducedMotion = vm::setReducedMotion,
                        onHapticsEnabled = vm::setHapticsEnabled,
                        onEquipmentProfile = vm::setEquipmentProfileId,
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
                        onExportJson = { exportJsonLauncher.launch("revo-${LocalDate.now()}.json") },
                        onExportWorkoutsCsv = { exportWorkoutsCsvLauncher.launch("revo-workouts-${LocalDate.now()}.csv") },
                        onExportBodyweightCsv = { exportBodyweightCsvLauncher.launch("revo-bodyweight-${LocalDate.now()}.csv") },
                        onExportStepsCsv = { exportStepsCsvLauncher.launch("revo-steps-${LocalDate.now()}.csv") },
                        onImportFile = { importLauncher.launch(arrayOf("application/json", "text/csv", "*/*")) }
                    )
                }

                shouldShowOnboarding && !showLaunchSplash -> {
                    OnboardingScreen(
                        initialWeightUnit = state.settings.weightUnit,
                        initialDistanceUnit = state.settings.distanceUnit,
                        initialStepGoal = state.settings.dailyStepGoal,
                        onWeightUnit = vm::setWeightUnit,
                        onDistanceUnit = vm::setDistanceUnit,
                        onDailyGoal = vm::setDailyStepGoal,
                        onRequestActivityPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
                            }
                        },
                        onFinish = vm::completeOnboarding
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
                                onOpenBody = { currentTab = RootTab.BODY },
                                onOpenPlan = { currentTab = RootTab.PLAN },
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
                                    currentTab = RootTab.INSIGHTS
                                },
                                onOpenHealthStats = {
                                    statsInitialTab = 2
                                    currentTab = RootTab.INSIGHTS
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

                            RootTab.TRAIN -> TrainScreen(
                                state = state,
                                onStartFreestyle = vm::startFreestyleWorkout,
                                onStartRoutine = vm::startRoutine,
                                onResumeDraft = vm::resumeSavedDraft,
                                onDiscardDraft = vm::discardSavedDraft,
                                onRepeatWorkout = vm::repeatWorkout,
                                onOpenExercises = { showExercises = true },
                                onOpenTools = { showTools = true },
                                onOpenInsightsTraining = {
                                    statsInitialTab = 3
                                    currentTab = RootTab.INSIGHTS
                                },
                                onOpenSettings = { showSettings = true }
                            )

                            RootTab.BODY -> BodyScreen(
                                state = state,
                                onAddExerciseToWorkout = vm::addExerciseToActive,
                                onOpenExerciseDetail = { ex ->
                                    vm.recordRecentExercise(ex.id)
                                    detailExercise = ex
                                },
                                onOpenSettings = { showSettings = true }
                            )

                            RootTab.INSIGHTS -> StatsScreen(
                                state = state,
                                initialTab = statsInitialTab,
                                onLogBodyweight = vm::logBodyweight,
                                onDeleteWorkout = vm::deleteWorkout,
                                onRepeatWorkout = vm::repeatWorkout
                            )
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 82.dp, start = 16.dp, end = 16.dp)
                        )

                        // REVO Human 5-destination navigation bar (no oversized floating FAB)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(c.surface)
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(color = c.hairline, thickness = 0.75.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                RootTab.entries.forEach { tab ->
                                    BottomTabItem(
                                        tab = tab,
                                        selected = currentTab == tab,
                                        onClick = {
                                            if (tab == RootTab.INSIGHTS) statsInitialTab = 0
                                            currentTab = tab
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AppLaunchSplash(
                visible = showLaunchSplash,
                onFinished = { showLaunchSplash = false }
            )

            if (showHcRationale) {
                AlertDialog(
                    onDismissRequest = { showHcRationale = false },
                    containerColor = c.surfaceRaised,
                    title = { Text("REVO & Health Connect privacy", color = c.label) },
                    text = {
                        Text(
                            "REVO uses Health Connect strictly on your device to read fitness and health categories you explicitly opt into — such as steps, workouts, sleep, heart recovery, and body measurements.\n\n" +
                                "• All imported data is stored locally in REVO's private database.\n" +
                                "• Zero cloud uploads, zero accounts, zero analytics, and zero ads.\n" +
                                "• You can revoke permissions or disconnect and delete imported data anytime in Settings → Health Connect.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { showHcRationale = false },
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = RoundedCornerShape(RevoRadius.md)
                        ) { Text("Got it") }
                    }
                )
            }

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
                            colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                            shape = RoundedCornerShape(RevoRadius.md)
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
    val tint = if (selected) c.accentText else c.labelMuted
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(RevoRadius.md))
            .background(if (selected && tab == RootTab.TRAIN) c.accentSoft else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint
        )
    }
}
