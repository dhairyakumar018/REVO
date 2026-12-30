package com.physicaltracker.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.physicaltracker.app.PhysicalTrackerApp
import com.physicaltracker.app.data.AppSettings
import com.physicaltracker.app.data.DomainMappers.toDomain
import com.physicaltracker.app.data.DomainMappers.toEntity
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.app.data.GymScheduleEntity
import com.physicaltracker.app.data.HcSyncCheckpointEntity
import com.physicaltracker.app.data.ImportedWorkoutEntity
import com.physicaltracker.app.data.StepAdjustmentEntity
import com.physicaltracker.app.data.StepDailyEntity
import com.physicaltracker.app.data.StepHourlySlotEntity
import com.physicaltracker.app.health.HealthConnectManager
import com.physicaltracker.app.health.HealthSyncCoordinator
import com.physicaltracker.app.service.AutoBackupFrequency
import com.physicaltracker.app.service.AutoBackupManager
import com.physicaltracker.app.service.StepSyncManager
import com.physicaltracker.core.health.ActiveTimeDayResult
import com.physicaltracker.core.health.ActiveTimeReconciler
import com.physicaltracker.core.health.ActivityInterval
import com.physicaltracker.core.health.ExternalHealthRecord
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.HealthConnectConnectionState
import com.physicaltracker.core.health.HealthDataCategory
import com.physicaltracker.core.health.HealthImportProgress
import com.physicaltracker.core.health.HistoricalImportRange
import com.physicaltracker.core.health.ImportedWorkoutSession
import com.physicaltracker.core.health.ReconciledDayResult
import com.physicaltracker.core.health.StepIntervalObservation
import com.physicaltracker.core.health.StepReconciliationEngine
import com.physicaltracker.core.ui.HomeCardConfig
import com.physicaltracker.core.ui.HomeLayoutCodec
import com.physicaltracker.app.widget.WidgetUpdater
import com.physicaltracker.app.data.MotionRow
import com.physicaltracker.app.motion.motionDays
import com.physicaltracker.app.motion.combineValues
import com.physicaltracker.core.backup.BackupPreview
import com.physicaltracker.core.backup.BackupSnapshot
import com.physicaltracker.core.backup.CsvCodec
import com.physicaltracker.core.backup.GymBackupPayload
import com.physicaltracker.core.backup.HealthConnectBackupPayload
import com.physicaltracker.core.backup.JsonBackupCodec
import com.physicaltracker.core.backup.RestorePreview
import com.physicaltracker.core.backup.StepsBackupPayload
import com.physicaltracker.core.gym.ActiveWorkoutDraft
import com.physicaltracker.core.gym.BodyweightEntry
import com.physicaltracker.core.gym.DraftCodec
import com.physicaltracker.core.gym.EffortScale
import com.physicaltracker.core.gym.Exercise
import com.physicaltracker.core.gym.FreezeRule
import com.physicaltracker.core.gym.OneRmFormula
import com.physicaltracker.core.gym.PersonalRecords
import com.physicaltracker.core.gym.ProgPolicy
import com.physicaltracker.core.gym.ProgressionEngine
import com.physicaltracker.core.gym.Routine
import com.physicaltracker.core.gym.RoutineSlot
import com.physicaltracker.core.gym.SetMode
import com.physicaltracker.core.gym.SetPhase
import com.physicaltracker.core.gym.SetRow
import com.physicaltracker.core.gym.StarterCatalogue
import com.physicaltracker.core.gym.WeightUnit
import com.physicaltracker.core.gym.Workout
import com.physicaltracker.core.gym.WorkoutEntry
import com.physicaltracker.app.ui.theme.ThemeMode
import com.physicaltracker.core.steps.DistanceUnit
import com.physicaltracker.core.steps.HourlySlot
import com.physicaltracker.core.steps.SensorAvailability
import com.physicaltracker.core.steps.StepAdjustment
import com.physicaltracker.core.steps.StepDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.UUID

data class ActiveWorkoutState(
    val name: String,
    val routineId: String?,
    val startMs: Long,
    val entries: List<WorkoutEntry>,
    val reasons: Map<String, String> = emptyMap(),
    val selectedExerciseIdx: Int = 0
)

data class TrackerUiState(
    val settings: AppSettings = AppSettings(),
    val exercises: List<Exercise> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val schedule: Map<Int, String> = emptyMap(),
    val workouts: List<Workout> = emptyList(),
    val bodyweight: List<BodyweightEntry> = emptyList(),
    val stepDays: List<StepDay> = emptyList(),
    val reconciledDaysByDate: Map<String, ReconciledDayResult> = emptyMap(),
    val motionDays: Map<String,List<com.physicaltracker.core.motion.Span>> = emptyMap(),
    val motionHistory: List<MotionRow> = emptyList(),
    val activityValues: Map<String, com.physicaltracker.core.steps.ActivityValues> = emptyMap(),
    val activeTimeDaysByDate: Map<String, ActiveTimeDayResult> = emptyMap(),
    val todaySlots: IntArray = IntArray(24),
    val allSlotsByDate: Map<String, IntArray> = emptyMap(),
    val exerciseMediaUris: Map<String, String> = emptyMap(),
    val todayDate: String = LocalDate.now().toString(),
    val todaySteps: Int = 0,
    val sensorAvailability: SensorAvailability = SensorAvailability.SENSOR_MISSING,
    val hcConnectionState: HealthConnectConnectionState = HealthConnectConnectionState.DISCONNECTED,
    val hcGrantedPermissions: Set<String> = emptySet(),
    val hcHistoryFeatureAvailable: Boolean = false,
    val hcDataOrigins: List<String> = emptyList(),
    val hcImportProgress: HealthImportProgress = HealthImportProgress(),
    val importedWorkouts: List<ImportedWorkoutEntity> = emptyList(),
    val healthRecords: List<ExternalHealthRecordEntity> = emptyList(),
    val hcCheckpoints: List<HcSyncCheckpointEntity> = emptyList(),
    val activeWorkout: ActiveWorkoutState? = null,
    val savedDraft: ActiveWorkoutDraft? = null,
    val restRemainingSec: Int = 0,
    val restTotalSec: Int = 90,
    val restPaused: Boolean = false,
    val pendingRestore: RestorePreview? = null,
    val statusBanner: String? = null
)

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PhysicalTrackerApp
    private val gymDao = app.database.gymDao()
    private val stepDao = app.database.stepDao()
    private val healthDao = app.database.healthDao()
    private val prefs = app.preferences

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    private val _restRemaining = MutableStateFlow(0)
    private val _restTotal = MutableStateFlow(90)
    private val _restPaused = MutableStateFlow(false)
    private val _sensorAvailability = MutableStateFlow(StepSyncManager.checkAvailability(app))
    private val _pendingRestore = MutableStateFlow<RestorePreview?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _todayIso = MutableStateFlow(LocalDate.now().toString())
    private val _hcGrantedPermissions = MutableStateFlow<Set<String>>(emptySet())
    private val _hcHistoryFeatureAvailable = MutableStateFlow(false)
    private var restJob: Job? = null
    private var hcImportJob: Job? = null

    private data class HealthSlice(
        val stepDays: List<ExternalStepDaySummary>,
        val stepIntervalsByDate: Map<String, List<StepIntervalObservation>>,
        val importedWorkouts: List<ImportedWorkoutEntity>,
        val activityValues: Map<String, com.physicaltracker.core.steps.ActivityValues>,
        val healthRecords: List<ExternalHealthRecordEntity>,
        val checkpoints: List<HcSyncCheckpointEntity>,
        val dataOrigins: List<String>,
        val progress: HealthImportProgress,
        val grantedPermissions: Set<String>,
        val historyAvailable: Boolean
    )

    private val healthSliceFlow = combine(
        combine(
            healthDao.observeStepDays(),
            healthDao.observeStepIntervals(),
            healthDao.observeImportedWorkouts(),
            healthDao.observeAllRecords()
        ) { sd, si, iw, rec -> Quad(sd, si, iw, rec) },
        combine(
            healthDao.observeCheckpoints(),
            healthDao.observeDataOrigins(),
            HealthSyncCoordinator.progress,
            combine(_hcGrantedPermissions, _hcHistoryFeatureAvailable) { gp, ha -> gp to ha }
        ) { cp, origins, prog, permPair -> Quad(cp, origins, prog, permPair) }
    ) { h1, h2 ->
        val extSummaries = h1.first.map {
            ExternalStepDaySummary(
                date = it.date,
                steps = it.steps,
                dataOrigins = it.dataOriginsJson.split(",").filter { s -> s.isNotBlank() }.toSet(),
                hasConfirmedRecord = it.hasConfirmedRecord
            )
        }
        val extIntervals = h1.second.map {
            StepIntervalObservation(
                sourceId = it.externalId,
                origin = it.dataOrigin,
                isLocal = false,
                startMs = it.startMs,
                endMs = it.endMs,
                localDate = it.localDate,
                steps = it.steps
            )
        }.groupBy { it.localDate }

        HealthSlice(
            stepDays = extSummaries,
            stepIntervalsByDate = extIntervals,
            importedWorkouts = h1.third,
            healthRecords = h1.fourth,
            activityValues = dailyValues(h1.fourth),
            checkpoints = h2.first,
            dataOrigins = h2.second.filter { it.isNotBlank() }.sorted(),
            progress = h2.third,
            grantedPermissions = h2.fourth.first,
            historyAvailable = h2.fourth.second
        )
    }

    val uiState: StateFlow<TrackerUiState> = combine(
        combine(
            prefs.settingsFlow,
            gymDao.observeExercises(),
            gymDao.observeRoutines().map { it.map { r -> r.toDomain() } },
            gymDao.observeSchedule().map { list -> list.associate { it.dayOfWeek to it.routineId } }
        ) { s, exEntities, rt, sch -> Quad(s, exEntities, rt, sch) },
        combine(
            gymDao.observeWorkouts().map { it.map { w -> w.toDomain() } },
            gymDao.observeBodyweight().map { it.map { b -> b.toDomain() } },
            stepDao.observeAllDays().map { it.map { d -> StepDay(d.date, d.steps) } },
            stepDao.observeAllSlots().map { list ->
                val map = mutableMapOf<String, IntArray>()
                list.forEach { slot ->
                    if (slot.slot in 0..23) {
                        map.getOrPut(slot.date) { IntArray(24) }[slot.slot] = slot.steps
                    }
                }
                map.toMap()
            }
        ) { w, bw, sd, sl -> Quad(w, bw, sd, sl) },
        combine(_activeWorkout, _restRemaining, _restTotal, _restPaused) { aw, rr, rt, rp -> Quad(aw, rr, rt, rp) },
        combine(_sensorAvailability, _statusBanner, _pendingRestore, _todayIso) { sa, sb, pr, td -> Quad(sa, sb, pr, td) },
        combine(healthSliceFlow, combine(
            app.database.motionDao().history().distinctUntilChanged(),
            gymDao.observeWorkouts().distinctUntilChanged(), _todayIso
        ) { history, gym, _ ->
            history to motionDays(history, gym.map { it.toDomain() })
        }.flowOn(Dispatchers.Default)) { hc, data -> Triple(hc, data.first, data.second) }
    ) { g1, g2, active, misc, motion ->
        val (hc, history, timeline) = motion
        val todayIso = misc.fourth
        val localDays = g2.third
        val reconciledList = StepReconciliationEngine.reconcileAllDays(
            localDays = localDays,
            externalDays = hc.stepDays,
            externalIntervalsByDate = hc.stepIntervalsByDate
        )
        val reconciledByDate = reconciledList.associateBy { it.date }
        val effectiveSteps = reconciledList.mapNotNull { r -> r.finalSteps?.let { StepDay(r.date, it) } }

        val importedActivityIntervals = hc.importedWorkouts.map { w ->
            ActivityInterval(
                sourceId = w.externalId,
                startMs = w.startMs,
                endMs = w.endMs,
                isLocal = false,
                origin = w.dataOrigin,
                label = w.exerciseTypeLabel
            )
        } + hc.healthRecords.filter { it.recordType == "INTENSITY" }.map {
                ActivityInterval(it.externalId, it.startMs, it.endMs, false, it.dataOrigin, intensity = true)
            }
        val aggActiveMinutesByDate = hc.healthRecords
            .filter { it.recordType == ActiveTimeReconciler.AGG_ACTIVE_TIME_RECORD_TYPE && it.valueDouble != null }
            .associate { it.localDate to (it.valueDouble?.toInt()?.coerceAtLeast(0) ?: 0) }
        val activeTimeByDate = ActiveTimeReconciler.reconcileAllDays(
            localWorkouts = g2.first + timeline.values.flatten().filter { it.mode != com.physicaltracker.core.motion.Mode.GYM }.map {
                com.physicaltracker.core.gym.Workout(id = it.id, date = "", name = it.mode.label, startMs = it.start, endMs = it.end)
            },
            importedSessions = importedActivityIntervals,
            aggregatedHcMinutesByDate = aggActiveMinutesByDate
        )

        val todaySteps = reconciledByDate[todayIso]?.finalSteps
            ?: g1.first.todayStepsCache.takeIf { g1.first.currentDate == todayIso }
            ?: 0
        val todaySlots = g2.fourth[todayIso] ?: IntArray(24)
        val mediaMap = g1.second.mapNotNull { e -> e.localMediaUri?.let { e.id to it } }.toMap()
        val savedDraft = if (active.first == null && g1.first.activeWorkoutDraftJson.isNotBlank()) {
            DraftCodec.decode(g1.first.activeWorkoutDraftJson)
        } else null
        val hcConnState = HealthConnectManager.connectionState(app, g1.first.hcConnected)

        TrackerUiState(
            settings = g1.first,
            exercises = g1.second.map { it.toDomain() },
            routines = g1.third,
            schedule = g1.fourth,
            workouts = g2.first,
            bodyweight = g2.second,
            stepDays = effectiveSteps,
            reconciledDaysByDate = reconciledByDate,
            activeTimeDaysByDate = activeTimeByDate,
            todaySlots = todaySlots,
            allSlotsByDate = g2.fourth,
            exerciseMediaUris = mediaMap,
            todayDate = todayIso,
            todaySteps = todaySteps,
            sensorAvailability = misc.first,
            hcConnectionState = hcConnState,
            hcGrantedPermissions = hc.grantedPermissions,
            hcHistoryFeatureAvailable = hc.historyAvailable,
            hcDataOrigins = hc.dataOrigins,
            hcImportProgress = hc.progress,
            importedWorkouts = hc.importedWorkouts,
            healthRecords = hc.healthRecords,
            motionDays = timeline,
            motionHistory = history.filter { it.session.isNotEmpty() },
            activityValues = combineValues(hc.activityValues, timeline, g1.first.userWeightKg),
            hcCheckpoints = hc.checkpoints,
            activeWorkout = active.first,
            savedDraft = savedDraft,
            restRemainingSec = active.second,
            restTotalSec = active.third,
            restPaused = active.fourth,
            pendingRestore = misc.third,
            statusBanner = misc.second
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackerUiState())

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun refreshSensorAvailability() {
        val currentIso = LocalDate.now().toString()
        if (_todayIso.value != currentIso) _todayIso.value = currentIso
        val status = StepSyncManager.checkAvailability(app)
        _sensorAvailability.value = status
        if (status == SensorAvailability.AVAILABLE) {
            StepSyncManager.schedulePeriodicSync(app)
            StepSyncManager.enqueueImmediateSync(app)
        }
        refreshHealthConnectStatus(autoSync = true)
    }

    // === HEALTH CONNECT ===

    fun refreshHealthConnectStatus(autoSync: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val client = HealthConnectManager.getClientOrNull(app)
            val granted = if (client != null) HealthConnectManager.grantedPermissions(app) else emptySet()
            val historyAvailable = if (client != null) HealthConnectManager.isHistoryFeatureAvailable(client) else false
            _hcGrantedPermissions.value = granted
            _hcHistoryFeatureAvailable.value = historyAvailable
            if (autoSync) {
                HealthSyncCoordinator.autoSyncIfNeeded(app)
            }
        }
    }

    fun onHealthConnectPermissionsResult(granted: Set<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            _hcGrantedPermissions.value = granted
            val client = HealthConnectManager.getClientOrNull(app)
            _hcHistoryFeatureAvailable.value = client != null && HealthConnectManager.isHistoryFeatureAvailable(client)
            if (granted.isNotEmpty()) {
                prefs.setHcConnected(true)
                val currentRange = HistoricalImportRange.fromKey(uiState.value.settings.hcImportRange)
                _statusBanner.value = "Health Connect connected"
                if (uiState.value.settings.hcLastSyncMs == 0L) {
                    startHistoricalImport(currentRange)
                } else {
                    HealthSyncCoordinator.syncIncremental(app)
                }
            } else {
                _statusBanner.value = "No Health Connect permissions were granted"
            }
        }
    }

    fun toggleHealthCategory(category: HealthDataCategory) = viewModelScope.launch {
        val cur = uiState.value.settings.hcEnabledCategories.toMutableSet()
        if (cur.contains(category.name)) cur.remove(category.name) else cur.add(category.name)
        prefs.setHcEnabledCategories(cur)
    }

    fun setHealthImportRange(range: HistoricalImportRange) = viewModelScope.launch {
        prefs.setHcImportRange(range.name)
    }

    fun startHistoricalImport(range: HistoricalImportRange) {
        if (hcImportJob?.isActive == true) return
        hcImportJob = viewModelScope.launch {
            HealthSyncCoordinator.runHistoricalImport(app, range)
        }
    }

    fun cancelHistoricalImport() {
        hcImportJob?.cancel()
        hcImportJob = null
    }

    fun syncHealthNow() {
        viewModelScope.launch {
            HealthSyncCoordinator.syncIncremental(app)
        }
    }

    fun disconnectHealthConnect(deleteImportedData: Boolean) {
        cancelHistoricalImport()
        viewModelScope.launch {
            HealthSyncCoordinator.disconnect(app, deleteImportedData)
            _statusBanner.value = if (deleteImportedData) {
                "Disconnected and deleted imported Health Connect data"
            } else {
                "Disconnected Health Connect (kept imported local data)"
            }
        }
    }

    fun onRawStepReading(rawCounter: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { StepSyncManager.recordRawCounterReading(app, rawCounter) }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun setActiveAndPersist(next: ActiveWorkoutState?) {
        _activeWorkout.value = next
        viewModelScope.launch(Dispatchers.IO) {
            if (next == null) {
                prefs.saveActiveWorkoutDraftJson("")
            } else {
                val draft = ActiveWorkoutDraft(
                    name = next.name,
                    routineId = next.routineId,
                    startMs = next.startMs,
                    entries = next.entries,
                    reasons = next.reasons,
                    selectedExerciseIdx = next.selectedExerciseIdx
                )
                prefs.saveActiveWorkoutDraftJson(DraftCodec.encode(draft))
            }
        }
    }

    fun resumeSavedDraft() {
        val draft = uiState.value.savedDraft ?: return
        _activeWorkout.value = ActiveWorkoutState(
            name = draft.name,
            routineId = draft.routineId,
            startMs = draft.startMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            entries = draft.entries,
            reasons = draft.reasons,
            selectedExerciseIdx = draft.selectedExerciseIdx.coerceIn(0, (draft.entries.size - 1).coerceAtLeast(0))
        )
    }

    fun discardSavedDraft() {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveActiveWorkoutDraftJson("")
        }
        _statusBanner.value = "Discarded unfinished workout"
    }

    fun repeatWorkout(workout: Workout) {
        val clonedEntries = workout.entries.map { entry ->
            entry.copy(
                sets = entry.sets.map { s -> s.copy(done = false) }
            )
        }
        val reasons = clonedEntries.associate { entry ->
            val prevCount = entry.sets.count { it.done }
            entry.exerciseId to "Repeated from ${workout.date}${if (prevCount > 0) " ($prevCount sets)" else ""}"
        }
        setActiveAndPersist(
            ActiveWorkoutState(
                name = workout.name,
                routineId = workout.routineId,
                startMs = System.currentTimeMillis(),
                entries = clonedEntries,
                reasons = reasons,
                selectedExerciseIdx = 0
            )
        )
    }

    // === WORKOUT FLOWS ===

    fun startRoutine(routine: Routine) {
        val state = uiState.value
        val reasons = mutableMapOf<String, String>()
        val entries = routine.slots.map { slot ->
            val p = ProgressionEngine.nextPrescription(slot, state.workouts, state.settings.weightUnit)
            reasons[slot.exerciseId] = p.reason
            val sets = List(p.sets.coerceAtLeast(1)) {
                SetRow(
                    weight = if (slot.mode == SetMode.REPS) p.weight else null,
                    reps = if (slot.mode == SetMode.REPS) p.reps else null,
                    seconds = if (slot.mode == SetMode.TIME) (p.seconds ?: 30) else null,
                    done = false,
                    phase = SetPhase.WORK
                )
            }
            WorkoutEntry(
                exerciseId = slot.exerciseId,
                exerciseName = slot.exerciseName,
                mode = slot.mode,
                assisted = slot.assisted,
                sets = sets
            )
        }
        setActiveAndPersist(
            ActiveWorkoutState(
                name = routine.name,
                routineId = routine.id,
                startMs = System.currentTimeMillis(),
                entries = entries,
                reasons = reasons,
                selectedExerciseIdx = 0
            )
        )
    }

    fun startFreestyleWorkout() {
        setActiveAndPersist(
            ActiveWorkoutState(
                name = "Freestyle Session",
                routineId = null,
                startMs = System.currentTimeMillis(),
                entries = emptyList(),
                selectedExerciseIdx = 0
            )
        )
    }

    fun selectActiveExercise(index: Int) {
        val next = _activeWorkout.value?.let {
            it.copy(selectedExerciseIdx = index.coerceIn(0, (it.entries.size - 1).coerceAtLeast(0)))
        }
        setActiveAndPersist(next)
    }

    fun addExerciseToActive(exercise: Exercise) {
        val current = _activeWorkout.value ?: run {
            startFreestyleWorkout()
            _activeWorkout.value!!
        }
        val prevEntry = PersonalRecords.previousPerformanceFor(exercise.id, uiState.value.workouts)
        val defaultSets = if (prevEntry != null && prevEntry.sets.any { it.done }) {
            prevEntry.sets.filter { it.done }.map { it.copy(done = false) }
        } else {
            List(3) {
                SetRow(
                    weight = if (exercise.mode == SetMode.REPS) 20.0 else null,
                    reps = if (exercise.mode == SetMode.REPS) 10 else null,
                    seconds = if (exercise.mode == SetMode.TIME) 45 else null
                )
            }
        }
        val newEntry = WorkoutEntry(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            mode = exercise.mode,
            assisted = exercise.assisted,
            sets = defaultSets
        )
        val updated = current.entries + newEntry
        setActiveAndPersist(current.copy(entries = updated, selectedExerciseIdx = updated.lastIndex))
    }

    fun updateSet(entryIdx: Int, setIdx: Int, transform: (SetRow) -> SetRow) {
        val cur = _activeWorkout.value ?: return
        val entries = cur.entries.toMutableList()
        if (entryIdx !in entries.indices) return
        val entry = entries[entryIdx]
        val sets = entry.sets.toMutableList()
        if (setIdx !in sets.indices) return
        val before = sets[setIdx]
        val after = transform(before)
        sets[setIdx] = after
        entries[entryIdx] = entry.copy(sets = sets)
        setActiveAndPersist(cur.copy(entries = entries))
        if (!before.done && after.done && uiState.value.settings.autoStartRestTimer) {
            startRestTimer(uiState.value.settings.defaultRestSec)
        }
    }

    fun removeExerciseFromActive(entryIdx: Int) {
        val cur = _activeWorkout.value ?: return
        if (entryIdx !in cur.entries.indices) return
        val updated = cur.entries.filterIndexed { i, _ -> i != entryIdx }
        val nextIdx = cur.selectedExerciseIdx.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
        setActiveAndPersist(cur.copy(entries = updated, selectedExerciseIdx = nextIdx))
    }

    fun addSetToEntry(entryIdx: Int) {
        val cur = _activeWorkout.value ?: return
        val entries = cur.entries.toMutableList()
        if (entryIdx !in entries.indices) return
        val entry = entries[entryIdx]
        val template = entry.sets.lastOrNull() ?: SetRow(weight = 20.0, reps = 10)
        entries[entryIdx] = entry.copy(sets = entry.sets + template.copy(done = false))
        setActiveAndPersist(cur.copy(entries = entries))
    }

    fun removeSetFromEntry(entryIdx: Int, setIdx: Int) {
        val cur = _activeWorkout.value ?: return
        val entries = cur.entries.toMutableList()
        if (entryIdx !in entries.indices) return
        val entry = entries[entryIdx]
        if (entry.sets.size <= 1) return
        entries[entryIdx] = entry.copy(sets = entry.sets.filterIndexed { i, _ -> i != setIdx })
        setActiveAndPersist(cur.copy(entries = entries))
    }

    fun startRestTimer(seconds: Int) {
        restJob?.cancel()
        _restTotal.value = seconds.coerceAtLeast(10)
        _restRemaining.value = seconds.coerceAtLeast(10)
        _restPaused.value = false
        restJob = viewModelScope.launch {
            while (_restRemaining.value > 0) {
                delay(1000L)
                if (!_restPaused.value) {
                    _restRemaining.value = (_restRemaining.value - 1).coerceAtLeast(0)
                }
            }
        }
    }

    fun adjustRestTimer(deltaSec: Int) {
        val next = (_restRemaining.value + deltaSec).coerceIn(0, 900)
        _restRemaining.value = next
        if (next > _restTotal.value) _restTotal.value = next
    }

    fun toggleRestPause() {
        _restPaused.value = !_restPaused.value
    }

    fun skipRestTimer() {
        restJob?.cancel()
        _restRemaining.value = 0
        _restPaused.value = false
    }

    fun finishActiveWorkout() {
        val cur = _activeWorkout.value ?: return
        val completedEntries = cur.entries.mapNotNull { entry ->
            val doneSets = entry.sets.filter { it.done }
            if (doneSets.isEmpty()) null else entry.copy(sets = doneSets)
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (completedEntries.isNotEmpty()) {
                val workout = Workout(
                    id = "w-${UUID.randomUUID().toString().take(8)}",
                    date = _todayIso.value,
                    name = cur.name,
                    startMs = cur.startMs,
                    endMs = System.currentTimeMillis(),
                    routineId = cur.routineId,
                    bodyweight = uiState.value.bodyweight.firstOrNull()?.weight,
                    entries = completedEntries
                )
                gymDao.upsertWorkout(workout.toEntity())
                _statusBanner.value = "Saved ${workout.name} (${completedEntries.sumOf { it.sets.size }} sets)"
            } else {
                _statusBanner.value = "Discarded empty workout"
            }
            skipRestTimer()
            setActiveAndPersist(null)
        }
    }

    fun discardActiveWorkout() {
        skipRestTimer()
        setActiveAndPersist(null)
    }

    /** Minimizes the active workout while preserving the local draft so the user can resume from Today. */
    fun suspendWorkoutToDraft() {
        skipRestTimer()
        _activeWorkout.value = null
        _statusBanner.value = "Workout saved as draft — resume anytime from Today"
    }

    fun deleteWorkout(id: String) = viewModelScope.launch(Dispatchers.IO) {
        gymDao.deleteWorkout(id)
    }

    // === EXERCISE, ROUTINE, SCHEDULE, BODYWEIGHT ===

    fun createCustomExercise(name: String, bodyPart: String, equipment: String, mode: SetMode, assisted: Boolean) {
        if (name.isBlank()) return
        val ex = Exercise(
            id = "custom-${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            bodyPart = bodyPart,
            equipment = equipment,
            primaryMuscle = bodyPart,
            mode = mode,
            assisted = assisted,
            isCustom = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            gymDao.upsertExercise(ex.toEntity())
            _statusBanner.value = "Added ${ex.name}"
        }
    }

    fun applyStarterPlan(planName: String) = viewModelScope.launch(Dispatchers.IO) {
        val (routines, schedule) = when (planName) {
            "upper-lower" -> StarterCatalogue.upperLowerPlan()
            else -> StarterCatalogue.pplPlan()
        }
        gymDao.upsertRoutines(routines.map { it.toEntity() })
        gymDao.clearAllSchedule()
        schedule.forEach { (dow, rid) -> gymDao.upsertSchedule(GymScheduleEntity(dow, rid)) }
        _statusBanner.value = "Loaded $planName starter plan"
    }

    fun assignScheduleDay(dayOfWeek: Int, routineId: String?) = viewModelScope.launch(Dispatchers.IO) {
        if (routineId == null) gymDao.clearScheduleDay(dayOfWeek)
        else gymDao.upsertSchedule(GymScheduleEntity(dayOfWeek, routineId))
    }

    fun saveRoutine(routine: Routine) = viewModelScope.launch(Dispatchers.IO) {
        gymDao.upsertRoutine(routine.toEntity())
        _statusBanner.value = "Saved routine ${routine.name}"
    }

    fun deleteRoutine(routineId: String) = viewModelScope.launch(Dispatchers.IO) {
        val sch = uiState.value.schedule
        sch.filter { it.value == routineId }.keys.forEach { dow ->
            gymDao.clearScheduleDay(dow)
        }
        gymDao.deleteRoutine(routineId)
        _statusBanner.value = "Deleted routine"
    }

    fun toggleFavouriteExercise(exerciseId: String) = viewModelScope.launch {
        prefs.toggleFavouriteExercise(exerciseId)
    }

    fun logBodyweight(weight: Double, date: String = _todayIso.value, note: String = "") {
        if (!weight.isFinite() || weight <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            gymDao.upsertBodyweight(BodyweightEntry(date, weight, System.currentTimeMillis(), note).toEntity())
            _statusBanner.value = "Logged weight $weight"
        }
    }

    fun attachExerciseMedia(exerciseId: String, uri: Uri?) = viewModelScope.launch(Dispatchers.IO) {
        if (uri != null) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        gymDao.updateExerciseMedia(exerciseId, uri?.toString())
        _statusBanner.value = if (uri != null) "Attached local exercise media" else "Removed local media"
    }

    // === STEPS (automatic hardware counter only — no manual edit) ===

    // === SETTINGS ===

    fun setWeightUnit(unit: WeightUnit) = viewModelScope.launch { prefs.setWeightUnit(unit) }
    fun setDistanceUnit(unit: DistanceUnit) = viewModelScope.launch { prefs.setDistanceUnit(unit); WidgetUpdater.refresh(app) }
    fun setDailyStepGoal(goal: Int) = viewModelScope.launch {
        prefs.setDailyStepGoal(goal)
        WidgetUpdater.refresh(app)
    }
    fun setDailyActiveMinutesGoal(goal: Int) = viewModelScope.launch { prefs.setDailyActiveMinutesGoal(goal) }
    fun setDailyActivityCaloriesGoal(goal: Int) = viewModelScope.launch { prefs.setDailyActivityCaloriesGoal(goal) }
    fun setHeightCm(cm: Int) = viewModelScope.launch { prefs.setHeightCm(cm) }
    fun setUserWeightKg(kg: Float) = viewModelScope.launch { prefs.setUserWeightKg(kg); WidgetUpdater.refresh(app) }
    fun setDayStartHour(hour: Int) = viewModelScope.launch { prefs.setDayStartHour(hour) }
    fun setDefaultRestSec(sec: Int) = viewModelScope.launch { prefs.setDefaultRestSec(sec) }
    fun setAutoStartRestTimer(enabled: Boolean) = viewModelScope.launch { prefs.setAutoStartRestTimer(enabled) }
    fun setEffortScale(scale: EffortScale) = viewModelScope.launch { prefs.setEffortScale(scale) }
    fun setOneRmFormula(f: OneRmFormula) = viewModelScope.launch { prefs.setOneRmFormula(f) }
    fun setFreezeRule(r: FreezeRule) = viewModelScope.launch { prefs.setFreezeRule(r) }
    fun setAccentKey(key: String) = viewModelScope.launch { prefs.setAccentKey(key) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode.key) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefs.setReducedMotion(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun completeOnboarding() = viewModelScope.launch { prefs.setOnboardingCompleted(true) }
    fun setEquipmentProfileId(id: String) = viewModelScope.launch { prefs.setEquipmentProfileId(id) }
    fun setShowHealthSnapshotOnHome(show: Boolean) = viewModelScope.launch { prefs.setShowHealthSnapshotOnHome(show) }
    fun setMediaQualityKey(key: String) = viewModelScope.launch { prefs.setMediaQualityKey(key) }
    fun recordRecentExercise(exerciseId: String) = viewModelScope.launch { prefs.recordRecentExercise(exerciseId) }

    fun saveExercisePersonalNote(exerciseId: String, note: String) = viewModelScope.launch(Dispatchers.IO) {
        gymDao.updateExercisePersonalNote(exerciseId, note.trim())
        _statusBanner.value = "Saved exercise note"
    }

    fun clearAllExerciseLocalMedia() = viewModelScope.launch(Dispatchers.IO) {
        gymDao.clearAllExerciseLocalMedia()
        _statusBanner.value = "Cleared local media attachments (metadata & history kept)"
    }

    fun saveHomeLayout(items: List<HomeCardConfig>) = viewModelScope.launch {
        prefs.setHomeLayoutJson(HomeLayoutCodec.encode(items))
    }

    fun setAutoBackupFrequency(freq: AutoBackupFrequency) = viewModelScope.launch {
        prefs.setAutoBackupFrequency(freq.key)
        AutoBackupManager.reschedule(app, freq)
    }

    fun setAutoBackupKeepCount(count: Int) = viewModelScope.launch {
        prefs.setAutoBackupKeepCount(count)
    }

    fun setAutoBackupFolder(uri: Uri) = viewModelScope.launch {
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        prefs.setAutoBackupFolderUri(uri.toString())
        _statusBanner.value = "Auto-backup folder saved"
    }

    fun runAutoBackupNow() = viewModelScope.launch(Dispatchers.IO) {
        val s = uiState.value.settings
        if (s.autoBackupFolderUri.isBlank()) {
            _statusBanner.value = "Choose an auto-backup folder first"
            return@launch
        }
        AutoBackupManager.runBackupToTree(app, s.autoBackupFolderUri, s.autoBackupKeepCount)
            .onSuccess { name -> _statusBanner.value = "Saved $name" }
            .onFailure { _statusBanner.value = "Auto-backup failed: ${it.message}" }
    }

    fun resetStepHistory() = viewModelScope.launch(Dispatchers.IO) {
        app.database.motionDao().clearDetected()
        stepDao.clearDays()
        stepDao.clearSlots()
        stepDao.clearAdjustments()
        prefs.resetStepBaselineOnBoot()
        prefs.saveStepBaseline(_todayIso.value, 0, -1, -1L, System.currentTimeMillis())
        WidgetUpdater.refresh(app)
        _statusBanner.value = "Cleared all local step history"
    }

    // === BACKUP / EXPORT / IMPORT (SAF local files, zero network) ===

    fun exportFullJson(uri: Uri, includeHealthConnect: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val hcPayload = if (includeHealthConnect) {
                HealthConnectBackupPayload(
                    records = healthDao.getAllRecords().map { e ->
                        ExternalHealthRecord(
                            externalId = e.externalId,
                            category = runCatching { HealthDataCategory.valueOf(e.category) }.getOrDefault(HealthDataCategory.ACTIVITY),
                            recordType = e.recordType,
                            dataOrigin = e.dataOrigin,
                            startMs = e.startMs,
                            endMs = e.endMs,
                            zoneOffsetSec = e.zoneOffsetSec,
                            localDate = e.localDate,
                            valueDouble = e.valueDouble,
                            unit = e.unit,
                            title = e.title,
                            metadataJson = e.metadataJson,
                            lastModifiedMs = e.lastModifiedMs,
                            importedMs = e.importedMs
                        )
                    },
                    workouts = healthDao.getAllImportedWorkouts().map { w ->
                        ImportedWorkoutSession(
                            externalId = w.externalId,
                            dataOrigin = w.dataOrigin,
                            exerciseType = w.exerciseType,
                            exerciseTypeLabel = w.exerciseTypeLabel,
                            title = w.title,
                            notes = w.notes,
                            startMs = w.startMs,
                            endMs = w.endMs,
                            localDate = w.localDate,
                            durationMinutes = w.durationMinutes,
                            distanceMeters = w.distanceMeters,
                            activeCalories = w.activeCalories,
                            totalCalories = w.totalCalories,
                            segmentsCount = w.segmentsCount,
                            lapsCount = w.lapsCount,
                            repsTotal = w.repsTotal,
                            avgHeartRateBpm = w.avgHeartRateBpm,
                            lastModifiedMs = w.lastModifiedMs,
                            importedMs = w.importedMs
                        )
                    },
                    stepDays = healthDao.getAllStepDays().map { d ->
                        ExternalStepDaySummary(
                            date = d.date,
                            steps = d.steps,
                            dataOrigins = d.dataOriginsJson.split(",").filter { s -> s.isNotBlank() }.toSet(),
                            hasConfirmedRecord = d.hasConfirmedRecord
                        )
                    }
                )
            } else null

            val snapshot = BackupSnapshot(
                createdIso = OffsetDateTime.now().toString(),
                gym = GymBackupPayload(
                    customExercises = uiState.value.exercises.filter { it.isCustom },
                    routines = uiState.value.routines,
                    workouts = gymDao.getAllWorkouts().map { it.toDomain() },
                    bodyweight = gymDao.getAllBodyweight().map { it.toDomain() }
                ),
                steps = StepsBackupPayload(
                    days = stepDao.getAllDays().map { StepDay(it.date, it.steps) },
                    slots = stepDao.getAllSlots().map { HourlySlot(it.date, it.slot, it.steps) },
                    adjustments = stepDao.getAllAdjustments().map { StepAdjustment(it.date, it.minuteOfDay, it.delta) }
                ),
                healthConnect = hcPayload
            )
            val content = JsonBackupCodec.encode(snapshot)
            app.contentResolver.openOutputStream(uri)?.use { out -> out.write(content.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
        }.onSuccess {
            _statusBanner.value = if (includeHealthConnect) "Exported JSON backup (including Health Connect data)" else "Exported full JSON backup"
        }.onFailure {
            _statusBanner.value = "Export failed: ${it.message}"
        }
    }

    fun exportWorkoutsCsv(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val csv = CsvCodec.exportWorkouts(gymDao.getAllWorkouts().map { it.toDomain() }, uiState.value.settings.weightUnit)
            app.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
        }.onSuccess {
            _statusBanner.value = "Exported workouts CSV"
        }.onFailure {
            _statusBanner.value = "CSV export failed: ${it.message}"
        }
    }

    fun exportBodyweightCsv(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val csv = CsvCodec.exportBodyweight(gymDao.getAllBodyweight().map { it.toDomain() }, uiState.value.settings.weightUnit)
            app.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
        }.onSuccess {
            _statusBanner.value = "Exported bodyweight CSV"
        }.onFailure {
            _statusBanner.value = "Bodyweight CSV export failed: ${it.message}"
        }
    }

    fun exportStepsCsv(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val csv = CsvCodec.exportSteps(stepDao.getAllDays().map { StepDay(it.date, it.steps) })
            app.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
        }.onSuccess {
            _statusBanner.value = "Exported steps CSV"
        }.onFailure {
            _statusBanner.value = "Steps CSV export failed: ${it.message}"
        }
    }

    /** Step 1 of safe restore: validate & preview without modifying any local data. */
    fun stageBackupRestore(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val text = app.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                ?: error("Cannot read file")
            BackupPreview.inspect(text)
        }.onSuccess { preview ->
            _pendingRestore.value = preview
        }.onFailure {
            _statusBanner.value = "Cannot read backup: ${it.message}"
        }
    }

    fun cancelPendingRestore() {
        _pendingRestore.value = null
    }

    /** Step 2 of safe restore: commit only after explicit user confirmation. */
    fun confirmPendingRestore() = viewModelScope.launch(Dispatchers.IO) {
        val pending = _pendingRestore.value ?: return@launch
        _pendingRestore.value = null
        runCatching {
            when (pending) {
                is RestorePreview.JsonBackup -> {
                    val res = pending.decoded
                    withContext(Dispatchers.IO) {
                        gymDao.clearWorkouts()
                        gymDao.clearBodyweight()
                        gymDao.upsertWorkouts(res.snapshot.gym.workouts.map { it.toEntity() })
                        gymDao.upsertBodyweights(res.snapshot.gym.bodyweight.map { it.toEntity() })
                        gymDao.upsertRoutines(res.snapshot.gym.routines.map { it.toEntity() })
                        gymDao.upsertExercises(res.snapshot.gym.customExercises.map { it.toEntity() })

                        stepDao.clearDays()
                        stepDao.clearSlots()
                        stepDao.clearAdjustments()
                        stepDao.upsertDays(res.snapshot.steps.days.map { StepDailyEntity(it.date, it.steps) })
                        stepDao.upsertSlots(res.snapshot.steps.slots.map { StepHourlySlotEntity(it.date, it.slot, it.steps) })
                        stepDao.insertAdjustments(res.snapshot.steps.adjustments.map {
                            StepAdjustmentEntity(date = it.date, minuteOfDay = it.minuteOfDay, delta = it.delta)
                        })

                        res.snapshot.healthConnect?.let { hc ->
                            healthDao.clearRecords()
                            healthDao.clearImportedWorkouts()
                            healthDao.clearStepDays()
                            healthDao.upsertRecords(hc.records.map { r ->
                                ExternalHealthRecordEntity(
                                    externalId = r.externalId,
                                    category = r.category.name,
                                    recordType = r.recordType,
                                    dataOrigin = r.dataOrigin,
                                    startMs = r.startMs,
                                    endMs = r.endMs,
                                    zoneOffsetSec = r.zoneOffsetSec,
                                    localDate = r.localDate,
                                    valueDouble = r.valueDouble,
                                    unit = r.unit,
                                    title = r.title,
                                    metadataJson = r.metadataJson,
                                    lastModifiedMs = r.lastModifiedMs,
                                    importedMs = r.importedMs
                                )
                            })
                            healthDao.upsertImportedWorkouts(hc.workouts.map { w ->
                                ImportedWorkoutEntity(
                                    externalId = w.externalId,
                                    dataOrigin = w.dataOrigin,
                                    exerciseType = w.exerciseType,
                                    exerciseTypeLabel = w.exerciseTypeLabel,
                                    title = w.title,
                                    notes = w.notes,
                                    startMs = w.startMs,
                                    endMs = w.endMs,
                                    localDate = w.localDate,
                                    durationMinutes = w.durationMinutes,
                                    distanceMeters = w.distanceMeters,
                                    activeCalories = w.activeCalories,
                                    totalCalories = w.totalCalories,
                                    segmentsCount = w.segmentsCount,
                                    lapsCount = w.lapsCount,
                                    repsTotal = w.repsTotal,
                                    avgHeartRateBpm = w.avgHeartRateBpm,
                                    lastModifiedMs = w.lastModifiedMs,
                                    importedMs = w.importedMs
                                )
                            })
                            healthDao.upsertStepDays(hc.stepDays.map { d ->
                                com.physicaltracker.app.data.HcStepDailyEntity(
                                    date = d.date,
                                    steps = d.steps,
                                    dataOriginsJson = d.dataOrigins.joinToString(","),
                                    hasConfirmedRecord = d.hasConfirmedRecord,
                                    lastSyncedMs = System.currentTimeMillis()
                                )
                            })
                        }
                        // Clear stale change tokens so Health Connect revalidates cleanly after restore
                        healthDao.clearCheckpoints()
                    }
                    refreshHealthConnectStatus(autoSync = false)
                    "Restored backup (dropped ${res.droppedRows} invalid rows)"
                }
                is RestorePreview.StepsCsv -> {
                    val res = pending.decoded
                    stepDao.upsertDays(res.days.map { StepDailyEntity(it.date, it.steps) })
                    "Merged ${res.days.size} step days (${res.failedRows} skipped)"
                }
            }
        }.onSuccess { msg ->
            _statusBanner.value = msg
        }.onFailure {
            _statusBanner.value = "Restore failed: ${it.message}"
        }
    }
}
