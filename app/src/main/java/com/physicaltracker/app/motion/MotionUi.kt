package com.physicaltracker.app.motion

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.physicaltracker.app.data.*
import com.physicaltracker.app.service.StepSyncManager
import com.physicaltracker.app.ui.TrackerUiState
import com.physicaltracker.app.ui.components.CardShell
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.app.widget.WidgetUpdater
import com.physicaltracker.core.motion.*
import com.physicaltracker.core.steps.SensorAvailability
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun clock(t: Long) = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
private fun duration(ms: Long) = "%d:%02d:%02d".format(Locale.ROOT, ms/3600000, ms/60000%60, ms/1000%60)
private fun num(d: Double) = "%.2f".format(Locale.getDefault(), d)
private fun stride(mode: Mode, s: AppSettings) = when(mode) {
    Mode.WALK -> s.stepLengthCm
    Mode.RUN -> s.runningCm.takeIf { it > 0 } ?: s.stepLengthCm
    else -> 0f
}

@Composable
private fun Panel(title: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = TrackerTheme.colors.surfaceRaised, contentColor = TrackerTheme.colors.label) {
            Column(Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                content()
                TextButton(onClick = close) { Text("Close") }
            }
        }
    }
}

@Composable
fun MotionCard(state: TrackerUiState, date: LocalDate, today: LocalDate) {
    val context = LocalContext.current
    val rows by Recorder.current.collectAsState()
    val running by Recorder.running.collectAsState()
    val message by Recorder.message.collectAsState()
    var open by remember { mutableStateOf(false) }
    var timeline by remember(date) { mutableStateOf(false) }
    var mode by remember { mutableStateOf(Mode.WALK) }
    var gps by remember(state.settings.useGps) { mutableStateOf(state.settings.useGps) }
    var cancel by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (Recorder.gpsReady(context)) Recorder.start(rows.firstOrNull()?.mode ?: mode, true)
        else Recorder.message.value = "Precise location or GPS unavailable. You can start without GPS."
    }
    fun start() {
        val selected = rows.firstOrNull()?.mode ?: mode
        val route = rows.firstOrNull()?.let { it.meters != null } ?: (gps && selected in listOf(Mode.WALK,Mode.RUN,Mode.CYCLE))
        if (route && !Recorder.gpsReady(context)) {
            request.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        } else Recorder.start(selected,route)
    }
    CardShell(padding = 12.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (date == today) TextButton(onClick = { open = true }) {
                Text(when { running -> "Recording · ${duration(rows.sumOf { it.end-it.start })}"
                    rows.isNotEmpty() -> "Resume activity"; else -> "Record activity" })
            }
            TextButton(onClick = { timeline = true }) { Text("Timeline") }
        }
    }
    if (open) Panel("REVO Motion", { open = false }) {
        if (rows.isEmpty()) {
            Mode.entries.filterNot { it == Mode.GYM }.forEach { m ->
                FilterChip(selected = m == mode, onClick = { mode = m }, label = { Text(m.label) })
            }
            if (mode in listOf(Mode.WALK,Mode.RUN,Mode.CYCLE)) {
                Row { Checkbox(gps, { gps = it }); Text("GPS route · saved on this phone") }
            }
            Text("Recording uses a visible notification where available. Pause before breaks.")
            Button(onClick = { start() }) { Text("Start") }
        } else {
            Text(rows.first().mode.label + if (running) " · Recording" else " · Paused")
            SessionStats(rows, state)
            Row {
                Button(onClick = { if (running) Recorder.pause() else start() }) {
                    Text(if (running) "Pause" else "Resume")
                }
                TextButton(onClick = { Recorder.finish(false); open = false }) { Text("Finish") }
            }
            TextButton(onClick = { if (cancel) { Recorder.finish(true); cancel = false; open = false } else cancel = true }) {
                Text(if (cancel) "Confirm discard" else "Cancel activity")
            }
        }
        if (message.isNotBlank()) Text(message)
    }
    if (timeline) Panel("Timeline · $date", { timeline = false }) {
        val daily = state.motionDays[date.toString()].orEmpty()
        val sessions = state.motionHistory.filter { Instant.ofEpochMilli(it.start).atZone(ZoneId.systemDefault()).toLocalDate() == date }
        Text("Recorded active time · ${state.activeTimeDaysByDate[date.toString()]?.minutes?.let { "$it min" } ?: "Unavailable"}")
        Text("Times can overlap. Daily totals count overlapping minutes once.")
        if (daily.isEmpty() && sessions.isEmpty()) Text("No local activity intervals recorded.")
        sessions.groupBy { it.session }.values.forEach { group ->
            Text(group.first().mode.label + " · " + clock(group.minOf { it.start }), style = MaterialTheme.typography.titleMedium)
            SessionStats(group,state)
        }
        daily.filterNot { it.source == "GPS" }.sortedBy { it.start }.forEach { s ->
            HorizontalDivider()
            Text("${clock(s.start)} – ${clock(s.end)}  ·  ${s.mode.label}")
            Text(buildString {
                append("${s.source} · ${duration(s.duration)}")
                s.steps?.let { count ->
                    append(" · $count steps")
                    stride(s.mode,state.settings).takeIf { it > 0 }?.let { append(" · ~${num(count*it/100.0)} m") }
                }
                Motion.calories(s.mode,s.duration,state.settings.userWeightKg)?.let { append(" · ~${num(it)} kcal") }
            },style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SessionStats(rows: List<MotionRow>, state: TrackerUiState) {
    val settings = state.settings
    val mode = rows.first().mode
    val elapsed = rows.sumOf { it.end-it.start }
    val steps = rows.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.sum()
    val route = rows.first().meters != null
    val distance = if (route) rows.sumOf { it.meters ?: 0.0 }
        else stride(mode, settings).takeIf { it > 0 }?.let { length -> steps?.let { it * length / 100.0 } }
    val moving = if (route) rows.flatMap { it.movement() }.sumOf { it.duration }
        else if (mode == Mode.WALK || mode == Mode.RUN) {
            val detected = state.motionDays.values.asSequence().flatten().filter { it.source == "REVO Motion" }
            detected.sumOf { bout -> rows.sumOf { row ->
                (minOf(row.end,bout.end) - maxOf(row.start,bout.start)).coerceAtLeast(0L)
            } }.takeIf { it > 0 }
        } else null
    val seconds = (moving ?: elapsed)/1000.0
    Text("Elapsed ${duration(elapsed)} · Moving ${moving?.let { duration(it) } ?: "—"}")
    Text("Steps ${steps ?: "—"} · ${if (route) "GPS" else "Estimated"} ${distance?.let { num(it/1000) + " km" } ?: "—"}")
    if (seconds > 0 && distance != null && distance > 0) {
        Text("${num(distance*3.6/seconds)} km/h · ${duration((seconds*1000000/distance).toLong()).removePrefix("0:")} /km")
    }
    Text("Estimated active energy · " + (Motion.calories(mode,if (route) moving ?: 0L else elapsed,settings.userWeightKg,if (route) distance else null)
        ?.let { num(it) + " kcal" } ?: "Unavailable"))
}

@Composable
fun MotionHistory(state: TrackerUiState, start: LocalDate, end: LocalDate) {
    val groups = state.motionHistory.groupBy { it.session }.values.filter {
        Instant.ofEpochMilli(it.minOf { row -> row.start }).atZone(ZoneId.systemDefault()).toLocalDate() in start..end
    }
    if (groups.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("Activity history · ${groups.size} sessions") }
    if (open) Panel("Activity history", { open = false }) {
        groups.forEach { rows ->
            val first = rows.minOf { it.start }
            Text("${rows.first().mode.label} · ${Instant.ofEpochMilli(first).atZone(ZoneId.systemDefault()).toLocalDate()} ${clock(first)}")
            SessionStats(rows,state)
            HorizontalDivider()
        }
    }
}

@Composable
fun MotionSettings(state: TrackerUiState, health: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = state.settings
    val live by Recorder.live.collectAsState()
    val running by Recorder.running.collectAsState()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) StepSyncManager.startForegroundObservation(context)
    }
    CardShell(padding = 16.dp, onClick = { open = true }) {
        Text("Activity Tracking", color = TrackerTheme.colors.label, style = MaterialTheme.typography.titleMedium)
        Text("REVO Motion · ${state.sensorAvailability.name.lowercase().replace('_',' ')}",color=TrackerTheme.colors.labelSecondary)
    }
    if (open) Panel("Activity Tracking", { open = false }) {
        val sm = context.getSystemService(SensorManager::class.java)
        fun sensor(type: Int) = sm?.getDefaultSensor(type)?.name ?: "Unavailable"
        Text("REVO Motion · on device")
        Text("Counter · ${sensor(Sensor.TYPE_STEP_COUNTER)}\nDetector · ${sensor(Sensor.TYPE_STEP_DETECTOR)}\nAccelerometer · ${sensor(Sensor.TYPE_ACCELEROMETER)}")
        val allowed = Build.VERSION.SDK_INT < 29 || context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        Text("Activity recognition · " + if (allowed) "Allowed" else "Permission needed")
        if (!allowed) Button(onClick = { permission.launch(Manifest.permission.ACTIVITY_RECOGNITION) }) { Text("Allow steps") }
        Text("Live tracking keeps sensors active with a notification. Deferred reads can miss steps and cannot recover moving minutes.")
        if (!running) OutlinedButton(enabled = live || StepSyncManager.checkAvailability(context) == SensorAvailability.AVAILABLE, onClick = {
            if (live) context.stopService(Intent(context, MotionService::class.java))
            else Recorder.launchService(context,false)
        }) { Text(if (live) "Stop live tracking" else "Start live tracking") }
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
            TextButton(onClick = { notifications.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow tracking notifications") }
        }
        var kg by remember { mutableStateOf(s.userWeightKg.takeIf { it>0 }?.toString().orEmpty()) }
        var height by remember { mutableStateOf(s.heightCm.takeIf { it>0 }?.toString().orEmpty()) }
        var walk by remember { mutableStateOf(s.stepLengthCm.takeIf { it>0 && it != s.heightCm*0.415f }?.toString().orEmpty()) }
        var run by remember { mutableStateOf(s.runningCm.takeIf { it>0 }?.toString().orEmpty()) }
        var steps by remember { mutableStateOf(s.dailyStepGoal.toString()) }
        var minutes by remember { mutableStateOf(s.dailyActiveMinutesGoal.toString()) }
        var kcal by remember { mutableStateOf(s.dailyActivityCaloriesGoal.toString()) }
        var gps by remember { mutableStateOf(s.useGps) }
        var background by remember { mutableStateOf(s.backgroundSteps) }
        var error by remember { mutableStateOf(false) }
        Row { Checkbox(background,{background=it}); Text("Deferred counter reads") }
        Row { Checkbox(gps,{gps=it}); Text("Suggest GPS for outdoor workouts") }
        Text("Optional profile · leave blank to clear. For calibration divide measured centimetres by counted steps.")
        OutlinedTextField(kg,{kg=it},label={Text("Weight · kg (25–300)")},singleLine=true)
        OutlinedTextField(height,{height=it},label={Text("Height · cm (120–230)")},singleLine=true)
        OutlinedTextField(walk,{walk=it},label={Text("Walking cm/step (20–200)")},singleLine=true)
        OutlinedTextField(run,{run=it},label={Text("Running cm/step (30–300)")},singleLine=true)
        OutlinedTextField(steps,{steps=it},label={Text("Steps goal")},singleLine=true)
        OutlinedTextField(minutes,{minutes=it},label={Text("Active minutes goal")},singleLine=true)
        OutlinedTextField(kcal,{kcal=it},label={Text("Active kcal goal")},singleLine=true)
        if (error) Text("Check profile ranges and use whole, nonnegative daily goals.")
        Button(onClick = {
            fun valid(value:String,range:ClosedFloatingPointRange<Float>) = value.isBlank() || value.toFloatOrNull()?.let { it in range } == true
            error = !valid(kg,25f..300f) || !valid(walk,20f..200f) || !valid(run,30f..300f) ||
                (height.isNotBlank() && (height.toIntOrNull() ?: 0) !in 120..230) ||
                (steps.toIntOrNull() ?: -1) !in 0..100000 || (minutes.toIntOrNull() ?: -1) !in 0..1440 ||
                (kcal.toIntOrNull() ?: -1) !in 0..50000
            if (!error) scope.launch {
                val repo = PreferencesRepository(context.applicationContext)
                repo.motionProfile(height.toIntOrNull() ?: 0, kg.toFloatOrNull() ?: 0f,
                    walk.toFloatOrNull() ?: 0f, run.toFloatOrNull() ?: 0f,gps,background)
                repo.setDailyStepGoal(steps.toInt())
                repo.setDailyActiveMinutesGoal(minutes.toInt())
                repo.setDailyActivityCaloriesGoal(kcal.toInt())
                WidgetUpdater.refresh(context)
                open = false
            }
        }) { Text("Save settings") }
        if (s.hcConnected) {
            Text("Preferred Health Connect source", style = MaterialTheme.typography.titleMedium)
            Text("Use one app’s daily steps, distance and active calories when available. Other days use Health Connect totals. Exercise and intensity intervals remain separate.")
            val choices = (state.hcDataOrigins + state.reconciledDaysByDate.values.flatMap { it.dataOrigins } +
                s.preferredActivityOrigin).flatMap { it.split(",") }.map { it.trim() }
                .filter { it.contains('.') && !it.contains(' ') }.distinct().sorted()
            var syncing by remember { mutableStateOf(false) }
            (listOf("") + choices).forEach { origin ->
                FilterChip(selected = origin == s.preferredActivityOrigin, enabled = !syncing, onClick = {
                    scope.launch {
                        syncing = true
                        try {
                            PreferencesRepository(context.applicationContext).selectActivityOrigin(origin)
                            com.physicaltracker.app.health.HealthSyncCoordinator.syncIncremental(context.applicationContext)
                        } finally { syncing = false }
                    }
                }, label = { Text(when (origin) {
                    "" -> "Health Connect priority"
                    "com.sec.android.app.shealth" -> "Samsung Health"
                    else -> origin
                }) })
            }
            if (syncing) Text("Refreshing authorized days…")
        }
        ExportWorkouts()
        TextButton(onClick = { open=false; health() }) { Text("Optional Health Connect") }
    }
}

@Composable
fun CustomDates(start: LocalDate, end: LocalDate, today: LocalDate, apply: (LocalDate,LocalDate) -> Unit) {
    val context = LocalContext.current
    fun pick(day: LocalDate, min: LocalDate?, done: (LocalDate)->Unit) {
        val zone = ZoneId.systemDefault()
        android.app.DatePickerDialog(context,{ _,y,m,d -> done(LocalDate.of(y,m+1,d)) },
            day.year,day.monthValue-1,day.dayOfMonth).apply {
            datePicker.maxDate = today.atStartOfDay(zone).toInstant().toEpochMilli()
            if (min != null) datePicker.minDate = min.atStartOfDay(zone).toInstant().toEpochMilli()
            setTitle(if (min == null) "Start date" else "End date")
        }.show()
    }
    TextButton(onClick = {
        pick(minOf(start,today), null) { first ->
            pick(maxOf(first,minOf(end,today)),first) { last -> if (last >= first) apply(first,last) }
        }
    }) { Text("Custom dates") }
}
