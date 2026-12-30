package com.physicaltracker.app.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.app.data.HcStepDailyEntity
import com.physicaltracker.app.data.HcStepIntervalEntity
import com.physicaltracker.app.data.HcSyncCheckpointEntity
import com.physicaltracker.app.data.ImportedWorkoutEntity
import com.physicaltracker.app.data.PreferencesRepository
import com.physicaltracker.core.health.ActiveTimeReconciler
import com.physicaltracker.core.health.HealthDataCategory
import com.physicaltracker.core.health.HealthImportProgress
import com.physicaltracker.core.health.HealthSyncPolicy
import com.physicaltracker.core.health.HealthSyncStatus
import com.physicaltracker.core.health.HistoricalImportRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import kotlin.reflect.KClass

/**
 * Single-flight Health Connect synchronization coordinator.
 *
 * Guarantees:
 * - Zero concurrent duplicate syncs (`Mutex.tryLock()`).
 * - Non-blocking foreground auto-sync respecting freshness threshold & debounce.
 * - Paginated, chunked historical imports (30-day windows, pageSize=500) so years of data
 *   are never loaded into memory at once.
 * - Incremental change-token sync with automatic fallback recovery on expired tokens.
 * - Explicit distinction between full, partial, restricted-history, and failed syncs.
 */
object HealthSyncCoordinator {
    private const val PAGE_SIZE = 500
    private const val CHUNK_DAYS = 30
    private const val AGG_STEPS_KEY = "AGG_STEPS_DAILY"
    private const val AGG_ACTIVE_TIME_KEY = ActiveTimeReconciler.AGG_ACTIVE_TIME_RECORD_TYPE

    private val syncMutex = Mutex()
    private val _progress = MutableStateFlow(HealthImportProgress())
    val progress: StateFlow<HealthImportProgress> = _progress.asStateFlow()

    @Volatile
    private var lastAttemptMs: Long = 0L

    suspend fun autoSyncIfNeeded(context: Context) {
        val prefs = PreferencesRepository(context)
        val settings = prefs.settingsFlow.first()
        val now = System.currentTimeMillis()
        if (!HealthSyncPolicy.shouldAutoSync(
                connected = settings.hcConnected,
                lastSuccessMs = settings.hcLastSyncMs,
                lastAttemptMs = lastAttemptMs,
                nowMs = now,
                freshnessMinutes = settings.hcFreshnessMinutes
            )
        ) return
        lastAttemptMs = now
        syncIncremental(context)
    }

    suspend fun runHistoricalImport(
        context: Context,
        range: HistoricalImportRange
    ) = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) return@withContext
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val db = AppDatabase.getInstance(appCtx)
        val healthDao = db.healthDao()
        val now = System.currentTimeMillis()
        lastAttemptMs = now

        try {
            val client = HealthConnectManager.getClientOrNull(appCtx) ?: run {
                emitError(prefs, now, "Health Connect is unavailable on this device.")
                return@withContext
            }
            val granted = HealthConnectManager.grantedPermissions(appCtx)
            if (granted.isEmpty()) {
                emitError(prefs, now, "No Health Connect permissions are currently granted.")
                return@withContext
            }

            val settings = prefs.settingsFlow.first()
            val enabledCats = settings.hcEnabledCategories
                .mapNotNull { runCatching { HealthDataCategory.valueOf(it) }.getOrNull() }
                .toSet()

            val hasHistory = HealthConnectManager.isHistoryFeatureAvailable(client) &&
                granted.contains(HealthConnectManager.historyPermission())
            val resolved = HealthSyncPolicy.computeImportDateRange(range, now, hasHistory)
            val chunks = HealthSyncPolicy.chunkDateRange(resolved.startMs, resolved.endMs, CHUNK_DAYS)

            val activeTypes = enabledCats.flatMap { cat ->
                HealthRecordAdapters.supportedTypesByCategory[cat].orEmpty().filter { type ->
                    granted.contains(HealthPermission.getReadPermission(type))
                }.map { cat to it }
            }

            if (activeTypes.isEmpty() && !(HealthDataCategory.ACTIVITY in enabledCats && IntensityReader.PERMISSION in granted)) {
                emitError(prefs, now, "Enable at least one category with granted permissions.")
                return@withContext
            }

            var totalImported = 0
            var hadPartialFailure = false
            var earliestDate: LocalDate? = null
            var latestDate: LocalDate? = null

            chunks.forEachIndexed { chunkIdx, chunk ->
                val startInstant = Instant.ofEpochMilli(chunk.startMs)
                val endInstant = Instant.ofEpochMilli(chunk.endMs)

                for ((category, recordClass) in activeTypes) {
                    _progress.value = HealthImportProgress(
                        active = true,
                        status = HealthSyncStatus.SYNCING,
                        stage = "Importing historical data",
                        currentCategory = category,
                        importedCount = totalImported,
                        chunksCompleted = chunkIdx,
                        totalChunks = chunks.size,
                        currentDateRangeLabel = chunk.label,
                        restrictedHistory = resolved.restrictedByHistoryPermission
                    )
                    try {
                        val count = readAndStoreRange(
                            client = client,
                            healthDao = healthDao,
                            recordClass = recordClass,
                            start = startInstant,
                            end = endInstant,
                            importedMs = now,
                            onDateSeen = { d ->
                                if (earliestDate == null || d < earliestDate) earliestDate = d
                                if (latestDate == null || d > latestDate) latestDate = d
                            }
                        )
                        totalImported += count
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        hadPartialFailure = true
                    }
                }

                if (HealthDataCategory.ACTIVITY in enabledCats &&
                    !refreshActivity(appCtx, client, healthDao, granted, chunk.startMs, chunk.endMs, now, settings.preferredActivityOrigin)
                ) hadPartialFailure = true

                // Authoritative aggregated daily steps from Health Connect for this chunk
                if (HealthDataCategory.ACTIVITY in enabledCats && granted.contains(HealthPermission.getReadPermission(StepsRecord::class))) {
                    runCatching {
                        val aggCount = syncAggregatedStepsRange(client, healthDao, chunk.startMs, chunk.endMs, now, settings.preferredActivityOrigin) { d ->
                            if (earliestDate == null || d < earliestDate) earliestDate = d
                            if (latestDate == null || d > latestDate) latestDate = d
                        }
                        totalImported += aggCount
                    }.onFailure { hadPartialFailure = true }
                }

                // Authoritative pause-aware daily Active Time aggregate from ExerciseSessionRecord.EXERCISE_DURATION_TOTAL
                if (enabledCats.contains(HealthDataCategory.WORKOUTS) &&
                    granted.contains(HealthPermission.getReadPermission(ExerciseSessionRecord::class))
                ) {
                    runCatching {
                        val durCount = syncAggregatedActiveTimeRange(client, healthDao, chunk.startMs, chunk.endMs, now) { d ->
                            if (earliestDate == null || d < earliestDate) earliestDate = d
                            if (latestDate == null || d > latestDate) latestDate = d
                        }
                        totalImported += durCount
                    }.onFailure { hadPartialFailure = true }
                }
            }

            // Initialize change tokens for future fast incremental syncs
            for ((_, recordClass) in activeTypes) {
                runCatching {
                    val token = client.getChangesToken(ChangesTokenRequest(recordTypes = setOf(recordClass)))
                    healthDao.upsertCheckpoint(
                        HcSyncCheckpointEntity(
                            recordType = recordClass.simpleName.orEmpty(),
                            changeToken = token,
                            lastSyncedMs = now,
                            earliestImportedDate = earliestDate?.toString() ?: resolved.startDate.toString(),
                            latestImportedDate = latestDate?.toString() ?: resolved.endDate.toString(),
                            lastStatus = if (hadPartialFailure) HealthSyncStatus.PARTIAL.name else HealthSyncStatus.COMPLETED.name,
                            lastError = null
                        )
                    )
                }
            }

            val warning = buildList {
                if (resolved.restrictedByHistoryPermission) {
                    add("Historical access is restricted to the last 30 days because extended history permission is unavailable or denied.")
                }
                if (hadPartialFailure) {
                    add("Some records could not be read. Re-run Sync Now to retry.")
                }
            }.joinToString(" ").takeIf { it.isNotBlank() }

            val finalStatus = when {
                hadPartialFailure || resolved.restrictedByHistoryPermission -> HealthSyncStatus.PARTIAL
                else -> HealthSyncStatus.COMPLETED
            }
            val earliestStr = (earliestDate ?: resolved.startDate).toString()
            val latestStr = (latestDate ?: resolved.endDate).toString()

            prefs.setHcImportRange(range.name)
            prefs.setHcSyncMetadata(
                lastSyncMs = now,
                status = finalStatus.name,
                error = "",
                earliestDate = earliestStr,
                latestDate = latestStr,
                historyRestricted = resolved.restrictedByHistoryPermission
            )
            _progress.value = HealthImportProgress(
                active = false,
                status = finalStatus,
                stage = if (totalImported == 0) "No records found in authorized range" else "Import complete",
                importedCount = totalImported,
                chunksCompleted = chunks.size,
                totalChunks = chunks.size,
                currentDateRangeLabel = "$earliestStr – $latestStr",
                warningMessage = warning,
                restrictedHistory = resolved.restrictedByHistoryPermission,
                completedAtMs = now
            )
        } catch (ce: CancellationException) {
            _progress.value = _progress.value.copy(active = false, status = HealthSyncStatus.PARTIAL, stage = "Import cancelled")
            throw ce
        } catch (t: Throwable) {
            emitError(prefs, now, t.message ?: "Historical import failed.")
        } finally {
            syncMutex.unlock()
            com.physicaltracker.app.widget.WidgetUpdater.refresh(appCtx)
        }
    }

    suspend fun syncIncremental(context: Context) = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) return@withContext
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val db = AppDatabase.getInstance(appCtx)
        val healthDao = db.healthDao()
        val now = System.currentTimeMillis()
        lastAttemptMs = now

        try {
            val client = HealthConnectManager.getClientOrNull(appCtx) ?: run {
                emitError(prefs, now, "Health Connect is unavailable on this device.")
                return@withContext
            }
            val granted = HealthConnectManager.grantedPermissions(appCtx)
            if (granted.isEmpty()) {
                emitError(prefs, now, "Health Connect permissions were revoked or not granted.")
                return@withContext
            }

            val settings = prefs.settingsFlow.first()
            val enabledCats = settings.hcEnabledCategories
                .mapNotNull { runCatching { HealthDataCategory.valueOf(it) }.getOrNull() }
                .toSet()

            val activeTypes = enabledCats.flatMap { cat ->
                HealthRecordAdapters.supportedTypesByCategory[cat].orEmpty().filter { type ->
                    granted.contains(HealthPermission.getReadPermission(type))
                }.map { cat to it }
            }

            var imported = 0
            var deleted = 0
            var hadError = false
            var historicalChange = false
            var sessionChange = false

            _progress.value = HealthImportProgress(
                active = true,
                status = HealthSyncStatus.SYNCING,
                stage = "Syncing recent updates…"
            )

            for ((category, recordClass) in activeTypes) {
                val typeKey = recordClass.simpleName.orEmpty()
                val cp = healthDao.getCheckpoint(typeKey)
                val token = cp?.changeToken

                if (token.isNullOrBlank()) {
                    // Fallback to bounded 7-day read when no valid change token exists
                    val start = Instant.ofEpochMilli(now - 7L * 86_400_000L)
                    val end = Instant.ofEpochMilli(now)
                    runCatching {
                        imported += readAndStoreRange(client, healthDao, recordClass, start, end, now) {}
                        val newToken = client.getChangesToken(ChangesTokenRequest(recordTypes = setOf(recordClass)))
                        healthDao.upsertCheckpoint(
                            HcSyncCheckpointEntity(
                                recordType = typeKey,
                                changeToken = newToken,
                                lastSyncedMs = now,
                                earliestImportedDate = cp?.earliestImportedDate,
                                latestImportedDate = LocalDate.now().toString(),
                                lastStatus = HealthSyncStatus.COMPLETED.name,
                                lastError = null
                            )
                        )
                    }.onFailure { hadError = true }
                    continue
                }

                try {
                    var curToken: String = token!!
                    var expired = false
                    val generics = mutableListOf<ExternalHealthRecordEntity>()
                    val workouts = mutableListOf<ImportedWorkoutEntity>()
                    val intervals = mutableListOf<HcStepIntervalEntity>()
                    val deletes = mutableListOf<String>()

                    do {
                        val res = client.getChanges(curToken)
                        if (res.changesTokenExpired) {
                            expired = true
                            break
                        }
                        for (change in res.changes) {
                            when (change) {
                                is UpsertionChange -> {
                                    when (val mapped = HealthRecordAdapters.mapRecord(change.record, now)) {
                                        is MappedHealthItem.Generic -> generics.add(mapped.entity)
                                        is MappedHealthItem.Workout -> workouts.add(mapped.entity)
                                        is MappedHealthItem.StepInterval -> intervals.add(mapped.entity)
                                        null -> Unit
                                    }
                                }
                                is DeletionChange -> deletes.add(change.recordId)
                            }
                        }
                        curToken = res.nextChangesToken
                    } while (res.hasMore)

                    if (expired) {
                        if (category == HealthDataCategory.ACTIVITY) historicalChange = true
                        if (category == HealthDataCategory.WORKOUTS) sessionChange = true
                        // Recover from expired change token cleanly via 30-day catch-up window
                        val start = Instant.ofEpochMilli(now - 30L * 86_400_000L)
                        imported += readAndStoreRange(client, healthDao, recordClass, start, Instant.ofEpochMilli(now), now) {}
                        curToken = client.getChangesToken(ChangesTokenRequest(recordTypes = setOf(recordClass)))
                    } else {
                        if (category == HealthDataCategory.WORKOUTS &&
                            (workouts.isNotEmpty() || deletes.isNotEmpty())) sessionChange = true
                        if (category == HealthDataCategory.ACTIVITY &&
                            (generics.any { it.startMs < now - 7L * 86_400_000L } ||
                                intervals.any { it.startMs < now - 7L * 86_400_000L } || deletes.isNotEmpty())
                        ) historicalChange = true
                        if (generics.isNotEmpty()) healthDao.upsertRecords(generics)
                        if (workouts.isNotEmpty()) healthDao.upsertImportedWorkouts(workouts)
                        if (intervals.isNotEmpty()) healthDao.upsertStepIntervals(intervals)
                        deletes.forEach { delId ->
                            when (category) {
                                HealthDataCategory.WORKOUTS -> healthDao.deleteImportedWorkoutById(delId)
                                HealthDataCategory.ACTIVITY -> {
                                    healthDao.deleteStepIntervalById(delId)
                                    healthDao.deleteRecordById(delId)
                                }
                                else -> healthDao.deleteRecordById(delId)
                            }
                        }
                        imported += generics.size + workouts.size + intervals.size
                        deleted += deletes.size
                    }

                    healthDao.upsertCheckpoint(
                        HcSyncCheckpointEntity(
                            recordType = typeKey,
                            changeToken = curToken,
                            lastSyncedMs = now,
                            earliestImportedDate = cp.earliestImportedDate,
                            latestImportedDate = LocalDate.now().toString(),
                            lastStatus = HealthSyncStatus.COMPLETED.name,
                            lastError = null
                        )
                    )
                } catch (_: Throwable) {
                    hadError = true
                }
            }

            if (HealthDataCategory.ACTIVITY in enabledCats) {
                // Backfill once on upgrade or newly granted access. Resume normal foreground sync afterwards.
                val key = "activity-v3-" + settings.hcImportRange + "-" + granted.sorted().hashCode()
                val backfill = historicalChange || healthDao.getCheckpoint(key)?.changeToken != settings.preferredActivityOrigin
                val range = if (backfill) HistoricalImportRange.fromKey(settings.hcImportRange)
                    else HistoricalImportRange.LAST_7_DAYS
                val window = HealthSyncPolicy.computeImportDateRange(range, now,
                    HealthConnectManager.historyPermission() in granted)
                for (chunk in HealthSyncPolicy.chunkDateRange(window.startMs, now, 365)) {
                    if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                        try {
                            syncAggregatedStepsRange(client, healthDao, chunk.startMs, chunk.endMs, now, settings.preferredActivityOrigin) {}
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { hadError = true }
                    }
                    if (!refreshActivity(appCtx, client, healthDao, granted, chunk.startMs, chunk.endMs, now, settings.preferredActivityOrigin)) {
                        hadError = true
                    }
                }
                if (backfill && !hadError) healthDao.upsertCheckpoint(
                    HcSyncCheckpointEntity(key, settings.preferredActivityOrigin, now, window.startDate.toString(),
                        window.endDate.toString(), HealthSyncStatus.COMPLETED.name, null)
                )
            }

            // Refresh authoritative pause-aware Active Time (EXERCISE_DURATION_TOTAL).
            // Refresh the authorized history on upgrade or session changes.
            if (enabledCats.contains(HealthDataCategory.WORKOUTS) &&
                granted.contains(HealthPermission.getReadPermission(ExerciseSessionRecord::class))
            ) {
                val key = "exercise-v2-" + settings.hcImportRange + "-" + granted.sorted().hashCode()
                val backfill = healthDao.getCheckpoint(key) == null
                val range = if (backfill || sessionChange) HistoricalImportRange.fromKey(settings.hcImportRange)
                    else HistoricalImportRange.LAST_7_DAYS
                val window = HealthSyncPolicy.computeImportDateRange(range, now,
                    HealthConnectManager.historyPermission() in granted)
                for (chunk in HealthSyncPolicy.chunkDateRange(window.startMs, now, 365)) {
                    try {
                        if (backfill) readAndStoreRange(client, healthDao, ExerciseSessionRecord::class,
                            Instant.ofEpochMilli(chunk.startMs), Instant.ofEpochMilli(chunk.endMs), now) {}
                        syncAggregatedActiveTimeRange(client, healthDao, chunk.startMs, chunk.endMs, now) {}
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        hadError = true
                    }
                }
                if (backfill && !hadError) healthDao.upsertCheckpoint(
                    HcSyncCheckpointEntity(key, null, now, window.startDate.toString(),
                        window.endDate.toString(), HealthSyncStatus.COMPLETED.name, null)
                )
            }

            val finalStatus = if (hadError) HealthSyncStatus.PARTIAL else HealthSyncStatus.COMPLETED
            prefs.setHcSyncMetadata(
                lastSyncMs = now,
                status = finalStatus.name,
                error = ""
            )
            _progress.value = HealthImportProgress(
                active = false,
                status = finalStatus,
                stage = if (hadError) "Sync finished with partial errors" else "Up to date",
                importedCount = imported,
                deletedCount = deleted,
                completedAtMs = now
            )
        } catch (t: Throwable) {
            emitError(prefs, now, t.message ?: "Synchronization failed.")
        } finally {
            syncMutex.unlock()
            com.physicaltracker.app.widget.WidgetUpdater.refresh(appCtx)
        }
    }

    suspend fun disconnect(context: Context, deleteImportedData: Boolean) = withContext(Dispatchers.IO) {
        val prefs = PreferencesRepository(context)
        prefs.setHcConnected(false)
        if (deleteImportedData) {
            AppDatabase.getInstance(context).healthDao().deleteAllImportedData()
            prefs.clearHcMetadataOnDelete()
            com.physicaltracker.app.widget.WidgetUpdater.refresh(context)
        }
        _progress.value = HealthImportProgress(status = HealthSyncStatus.IDLE)
    }

    private suspend fun readAndStoreRange(
        client: HealthConnectClient,
        healthDao: com.physicaltracker.app.data.HealthDao,
        recordClass: KClass<out Record>,
        start: Instant,
        end: Instant,
        importedMs: Long,
        onDateSeen: (LocalDate) -> Unit
    ): Int {
        var pageToken: String? = null
        var count = 0
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = recordClass,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageSize = PAGE_SIZE,
                    pageToken = pageToken
                )
            )
            val generics = mutableListOf<ExternalHealthRecordEntity>()
            val workouts = mutableListOf<ImportedWorkoutEntity>()
            val intervals = mutableListOf<HcStepIntervalEntity>()

            for (record in response.records) {
                when (val mapped = HealthRecordAdapters.mapRecord(record, importedMs)) {
                    is MappedHealthItem.Generic -> {
                        generics.add(mapped.entity)
                        runCatching { LocalDate.parse(mapped.entity.localDate) }.getOrNull()?.let(onDateSeen)
                    }
                    is MappedHealthItem.Workout -> {
                        workouts.add(mapped.entity)
                        runCatching { LocalDate.parse(mapped.entity.localDate) }.getOrNull()?.let(onDateSeen)
                    }
                    is MappedHealthItem.StepInterval -> {
                        intervals.add(mapped.entity)
                        runCatching { LocalDate.parse(mapped.entity.localDate) }.getOrNull()?.let(onDateSeen)
                    }
                    null -> Unit
                }
            }
            if (generics.isNotEmpty()) healthDao.upsertRecords(generics)
            if (workouts.isNotEmpty()) healthDao.upsertImportedWorkouts(workouts)
            if (intervals.isNotEmpty()) healthDao.upsertStepIntervals(intervals)
            count += generics.size + workouts.size + intervals.size
            pageToken = response.pageToken
        } while (pageToken != null)
        // Only prune fully covered rows after every page was read successfully.
        when (recordClass) {
            ExerciseSessionRecord::class -> healthDao.pruneSessions(start.toEpochMilli(), end.toEpochMilli(), importedMs)
            androidx.health.connect.client.records.DistanceRecord::class ->
                healthDao.pruneMeasurements("DISTANCE", start.toEpochMilli(), end.toEpochMilli(), importedMs)
            androidx.health.connect.client.records.ActiveCaloriesBurnedRecord::class ->
                healthDao.pruneMeasurements("ACTIVE_CALORIES", start.toEpochMilli(), end.toEpochMilli(), importedMs)
        }
        return count
    }

    private suspend fun syncAggregatedStepsRange(
        client: HealthConnectClient,
        healthDao: com.physicaltracker.app.data.HealthDao,
        startMs: Long,
        endMs: Long,
        syncMs: Long,
        preferred: String,
        onDateSeen: (LocalDate) -> Unit
    ): Int {
        val zone = ZoneId.systemDefault()
        val startLdt = LocalDateTime.ofInstant(Instant.ofEpochMilli(startMs), zone).toLocalDate().atStartOfDay()
        val lastDay = Instant.ofEpochMilli(endMs - 1).atZone(zone).toLocalDate()
        val endLdt = minOf(lastDay.plusDays(1).atStartOfDay(), Instant.ofEpochMilli(syncMs).atZone(zone).toLocalDateTime())
        if (!endLdt.isAfter(startLdt)) return 0

        val results = client.activityBuckets(StepsRecord.COUNT_TOTAL, startLdt, endLdt, preferred)
        val entities = results.mapNotNull { bucket ->
            val date = bucket.startTime.toLocalDate()
            val total = bucket.result[StepsRecord.COUNT_TOTAL]?.toInt()?.coerceAtLeast(0) ?: return@mapNotNull null
            val origins = bucket.result.dataOrigins.joinToString(",") { it.packageName }
            onDateSeen(date)
            HcStepDailyEntity(
                date = date.toString(),
                steps = total,
                dataOriginsJson = origins,
                hasConfirmedRecord = true,
                lastSyncedMs = syncMs
            )
        }
        healthDao.replaceStepDays(startLdt.toLocalDate().toString(), lastDay.toString(), entities)
        if (entities.isNotEmpty()) {
            healthDao.upsertCheckpoint(
                HcSyncCheckpointEntity(
                    recordType = AGG_STEPS_KEY,
                    changeToken = null,
                    lastSyncedMs = syncMs,
                    earliestImportedDate = entities.minOf { it.date },
                    latestImportedDate = entities.maxOf { it.date },
                    lastStatus = HealthSyncStatus.COMPLETED.name,
                    lastError = null
                )
            )
        }
        return entities.size
    }

    private suspend fun syncAggregatedActiveTimeRange(
        client: HealthConnectClient,
        healthDao: com.physicaltracker.app.data.HealthDao,
        startMs: Long,
        endMs: Long,
        syncMs: Long,
        onDateSeen: (LocalDate) -> Unit
    ): Int {
        val zone = ZoneId.systemDefault()
        val startDate = LocalDateTime.ofInstant(Instant.ofEpochMilli(startMs), zone).toLocalDate()
        val startLdt = startDate.atStartOfDay()
        val endDate = Instant.ofEpochMilli(endMs - 1).atZone(zone).toLocalDate()
        val endLdt = minOf(endDate.plusDays(1).atStartOfDay(), Instant.ofEpochMilli(syncMs).atZone(zone).toLocalDateTime())
        if (!endLdt.isAfter(startLdt)) return 0

        val results = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startLdt, endLdt),
                timeRangeSlicer = Period.ofDays(1)
            )
        )

        val entities = results.mapNotNull { bucket ->
            val date = bucket.startTime.toLocalDate()
            if (bucket.result.dataOrigins.any { it.packageName == com.physicaltracker.app.BuildConfig.APPLICATION_ID }) return@mapNotNull null
            val duration = bucket.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL] ?: return@mapNotNull null
            val minutes = duration.toMinutes().coerceAtLeast(0L)
            val origins = bucket.result.dataOrigins.joinToString(",") { it.packageName }.ifBlank { "Health Connect" }
            val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            onDateSeen(date)
            ExternalHealthRecordEntity(
                externalId = "${ActiveTimeReconciler.AGG_ACTIVE_TIME_ID_PREFIX}$date",
                category = HealthDataCategory.WORKOUTS.name,
                recordType = AGG_ACTIVE_TIME_KEY,
                dataOrigin = origins,
                startMs = dayStart,
                endMs = dayEnd,
                zoneOffsetSec = zone.rules.getOffset(Instant.ofEpochMilli(dayStart)).totalSeconds,
                localDate = date.toString(),
                valueDouble = minutes.toDouble(),
                unit = "min",
                title = "Active Time (Health Connect)",
                metadataJson = "{\"metric\":\"EXERCISE_DURATION_TOTAL\"}",
                lastModifiedMs = syncMs,
                importedMs = syncMs
            )
        }

        // Clear stale daily aggregate rows in this range before inserting fresh results so deletions take effect immediately.
        healthDao.replaceDays(AGG_ACTIVE_TIME_KEY, startDate.toString(), endDate.toString(), entities)
        if (entities.isNotEmpty()) {
            healthDao.upsertCheckpoint(
                HcSyncCheckpointEntity(
                    recordType = AGG_ACTIVE_TIME_KEY,
                    changeToken = null,
                    lastSyncedMs = syncMs,
                    earliestImportedDate = entities.minOf { it.localDate },
                    latestImportedDate = entities.maxOf { it.localDate },
                    lastStatus = HealthSyncStatus.COMPLETED.name,
                    lastError = null
                )
            )
        }
        return entities.size
    }

    private suspend fun emitError(prefs: PreferencesRepository, now: Long, message: String) {
        prefs.setHcSyncMetadata(lastSyncMs = now, status = HealthSyncStatus.ERROR.name, error = message)
        _progress.value = HealthImportProgress(
            active = false,
            status = HealthSyncStatus.ERROR,
            stage = "Sync error",
            errorMessage = message,
            completedAtMs = now
        )
    }
}
