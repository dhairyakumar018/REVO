package com.physicaltracker.app.motion

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord as Session
import androidx.health.connect.client.records.metadata.Metadata
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.core.motion.*
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.*

@Composable
fun ExportWorkouts() {
    val context = LocalContext.current
    if (com.physicaltracker.app.health.HealthConnectManager.sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    val permission = HealthPermission.getWritePermission(Session::class)
    val request = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (permission !in granted) status = "Exercise export permission denied"
        else scope.launch {
            status = "Exporting…"
            try {
                val count = withContext(Dispatchers.IO) {
                    val db = AppDatabase.getInstance(context)
                    val now = System.currentTimeMillis()
                    val gym = db.gymDao().timedWorkouts(0, now).map {
                        Span("gym-${it.id}", it.startMs, it.endMs, Mode.GYM)
                    }
                    val activities = db.motionDao().range(0, now).filter { it.session.isNotEmpty() }
                        .map { it.span() }
                    val client = HealthConnectClient.getOrCreate(context)
                    val records = (gym + activities).filter { it.start > 0 && it.end <= now && it.duration > 0 }
                        .sortedBy { it.start }.map { s ->
                            val start = Instant.ofEpochMilli(s.start)
                            val end = Instant.ofEpochMilli(s.end)
                            val zone = ZoneId.systemDefault().rules
                            Session(start, zone.getOffset(start), end, zone.getOffset(end),
                                when (s.mode) {
                                    Mode.WALK -> Session.EXERCISE_TYPE_WALKING
                                    Mode.RUN -> Session.EXERCISE_TYPE_RUNNING
                                    Mode.CYCLE -> Session.EXERCISE_TYPE_BIKING
                                    Mode.GYM -> Session.EXERCISE_TYPE_STRENGTH_TRAINING
                                    else -> Session.EXERCISE_TYPE_OTHER_WORKOUT
                                }, title = s.mode.label, metadata = Metadata(clientRecordId = "revo-${s.id}", clientRecordVersion = 1))
                        }
                    records.chunked(100).forEach { client.insertRecords(it) }
                    records.size
                }
                status = "Processed $count exercise intervals"
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "Export incomplete. Check Health Connect and retry." }
        }
    }
    Text("Share all completed workout times and types with Health Connect. Routes stay private.")
    TextButton(enabled = status != "Exporting…", onClick = { request.launch(setOf(permission)) }) {
        Text("Export workouts")
    }
    Text(status)
}
