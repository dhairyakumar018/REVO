package com.physicaltracker.app.service

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.data.DomainMappers.toDomain
import com.physicaltracker.app.data.PreferencesRepository
import com.physicaltracker.core.backup.BackupSnapshot
import com.physicaltracker.core.backup.GymBackupPayload
import com.physicaltracker.core.backup.JsonBackupCodec
import com.physicaltracker.core.backup.StepsBackupPayload
import com.physicaltracker.core.steps.HourlySlot
import com.physicaltracker.core.steps.StepAdjustment
import com.physicaltracker.core.steps.StepDay
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

enum class AutoBackupFrequency(val key: String, val label: String, val intervalHours: Long) {
    OFF("off", "Off", 0L),
    DAILY("daily", "Daily", 24L),
    WEEKLY("weekly", "Weekly", 24L * 7L);

    companion object {
        fun fromKey(key: String?): AutoBackupFrequency =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFF
    }
}

object AutoBackupManager {
    private const val WORK_NAME = "kintempo_auto_backup"
    private const val FILE_PREFIX = "kintempo-auto-"

    fun reschedule(context: Context, frequency: AutoBackupFrequency) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (frequency == AutoBackupFrequency.OFF) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(frequency.intervalHours, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    suspend fun runBackupToTree(
        context: Context,
        treeUriString: String,
        keepCount: Int
    ): Result<String> = runCatching {
        val treeUri = Uri.parse(treeUriString)
        val resolver = context.contentResolver
        val db = AppDatabase.getInstance(context)
        val gymDao = db.gymDao()
        val stepDao = db.stepDao()

        val snapshot = BackupSnapshot(
            createdIso = OffsetDateTime.now().toString(),
            gym = GymBackupPayload(
                customExercises = gymDao.observeExercises().first().filter { it.isCustom }.map { with(com.physicaltracker.app.data.DomainMappers) { it.toDomain() } },
                routines = gymDao.observeRoutines().first().map { with(com.physicaltracker.app.data.DomainMappers) { it.toDomain() } },
                workouts = gymDao.getAllWorkouts().map { with(com.physicaltracker.app.data.DomainMappers) { it.toDomain() } },
                bodyweight = gymDao.getAllBodyweight().map { with(com.physicaltracker.app.data.DomainMappers) { it.toDomain() } }
            ),
            steps = StepsBackupPayload(
                days = stepDao.getAllDays().map { StepDay(it.date, it.steps) },
                slots = stepDao.getAllSlots().map { HourlySlot(it.date, it.slot, it.steps) },
                adjustments = stepDao.getAllAdjustments().map { StepAdjustment(it.date, it.minuteOfDay, it.delta) }
            )
        )
        val json = JsonBackupCodec.encode(snapshot)
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))
        val fileName = "$FILE_PREFIX$stamp.json"

        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
            ?: error("Could not create backup file in selected folder")

        resolver.openOutputStream(createdUri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Cannot write backup file")

        if (keepCount > 0) {
            pruneOldBackups(resolver, treeUri, parentDocId, keepCount)
        }
        PreferencesRepository(context).setLastAutoBackupMs(System.currentTimeMillis())
        fileName
    }

    private fun pruneOldBackups(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        keepCount: Int
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val matching = mutableListOf<Triple<String, String, Long>>()
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val modified = cursor.getLong(2)
                if (name.startsWith(FILE_PREFIX) && name.endsWith(".json")) {
                    matching.add(Triple(id, name, modified))
                }
            }
        }
        matching.sortedByDescending { it.second }.drop(keepCount).forEach { (docId, _, _) ->
            runCatching {
                DocumentsContract.deleteDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                )
            }
        }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val settings = prefs.settingsFlow.first()
        val freq = AutoBackupFrequency.fromKey(settings.autoBackupFrequency)
        val treeUri = settings.autoBackupFolderUri
        if (freq == AutoBackupFrequency.OFF || treeUri.isBlank()) return Result.success()
        AutoBackupManager.runBackupToTree(applicationContext, treeUri, settings.autoBackupKeepCount)
        return Result.success()
    }
}
