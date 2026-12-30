package com.physicaltracker.app.motion

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.*
import android.os.*
import com.physicaltracker.app.MainActivity
import com.physicaltracker.app.data.*
import com.physicaltracker.app.service.StepSyncManager
import com.physicaltracker.app.widget.WidgetUpdater
import com.physicaltracker.core.motion.*
import com.physicaltracker.core.steps.SensorAvailability
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

/** One chronological writer for start, checkpoints, pauses and finalization. */
object Recorder {
    val current = MutableStateFlow<List<MotionRow>>(emptyList())
    val running = MutableStateFlow(false)
    val live = MutableStateFlow(false)
    val message = MutableStateFlow("")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var checkpoint: Job? = null
    private var last: Fix? = null
    private var ready = false
    private var startElapsed = 0L
    private var gps = false
    private lateinit var app: Context
    private val dao get() = AppDatabase.getInstance(app).motionDao()
    private val writes = kotlinx.coroutines.channels.Channel<suspend () -> Unit>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    var inVehicle = false
        private set

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        scope.launch {
            try {
                current.value = dao.draft()
                ready = true
                if (current.value.isNotEmpty()) message.value = "Recovered to the last checkpoint. Resume or finish."
                for (op in writes) {
                    try { op() } catch (_: Exception) { message.value = "Could not save activity. Check local storage." }
                }
            } catch (_: Exception) { message.value = "Activity storage unavailable" }
        }
    }

    fun start(mode: Mode, requestGps: Boolean) {
        if (!ready || running.value) return
        val previous = current.value
        val now = System.currentTimeMillis()
        val session = previous.firstOrNull()?.session ?: UUID.randomUUID().toString()
        gps = previous.firstOrNull()?.let { it.meters != null } ?: requestGps
        if (gps && !gpsReady(app)) {
            message.value = "Enable precise location and GPS to record a route."
            return
        }
        val canCount = StepSyncManager.checkAvailability(app) == SensorAvailability.AVAILABLE
        val row = MotionRow(UUID.randomUUID().toString(), session, mode.name, now, now,
            if (canCount) 0 else null, if (gps) 0.0 else null, "draft")
        last = null
        startElapsed = SystemClock.elapsedRealtime()
        running.value = true
        current.value = previous + row
        save(row)
        message.value = ""
        val healthAllowed = Build.VERSION.SDK_INT < 29 || app.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        if (gps || healthAllowed) {
            if (!launchService(app, gps)) {
                pause()
                message.value = "Android denied recording in the background. Resume while the app is visible."
                return
            }
        } else message.value = "Foreground timer only. Pauses when REVO leaves the screen."
        checkpoint = scope.launch {
            while (isActive) {
                delay(1000)
                val rowNow = tick()
                if ((rowNow.end - rowNow.start) / 1000 % 10 == 0L) save(rowNow)
            }
        }
    }

    fun gpsReady(context: Context) = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED && context.getSystemService(LocationManager::class.java)
        ?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true

    fun launchService(context: Context, withGps: Boolean): Boolean = try {
        context.startForegroundService(Intent(context, MotionService::class.java).putExtra("gps", withGps))
        true
    } catch (_: RuntimeException) { false }

    fun backgrounded() {
        if (running.value && !gps && Build.VERSION.SDK_INT >= 29 &&
            app.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) pause()
    }

    private fun save(row: MotionRow) { writes.trySend { dao.put(row) } }
    private fun update(row: MotionRow) { current.value = current.value.dropLast(1) + row }
    private fun tick(): MotionRow {
        val r = current.value.last()
        return r.copy(end = r.start + (SystemClock.elapsedRealtime() - startElapsed)).also(::update)
    }
    fun steps(count: Int, at: Long) {
        if (!running.value || inVehicle) return
        val r = current.value.last()
        if (at >= r.start && r.steps != null) update(r.copy(steps = r.steps + count))
    }
    fun location(loc: Location) {
        if (!gps || !running.value || !loc.hasAccuracy() || loc.accuracy !in 0.1f..25f ||
            loc.elapsedRealtimeNanos / 1000000 < startElapsed) return
        val r = tick()
        val fix = Fix(r.start + loc.elapsedRealtimeNanos / 1000000 - startElapsed, loc.latitude, loc.longitude, loc.accuracy)
        val a = last
        if (a != null && fix.time <= a.time) return
        inVehicle = loc.hasSpeed() && loc.speed > 22f
        val distance = a?.let { Motion.segment(it, fix, r.mode) }
        if (distance != null && !inVehicle) {
            val point = "${a.time},${a.lat},${a.lon},${fix.time},${fix.lat},${fix.lon},$distance;"
            update(r.copy(meters = (r.meters ?: 0.0) + distance, route = r.route + point))
        }
        if (a == null || distance != null || fix.time - a.time >= 30000 || inVehicle) last = fix
    }
    fun pause() {
        if (!running.value) return
        checkpoint?.cancel()
        save(tick())
        running.value = false
        last = null
        inVehicle = false
        app.stopService(Intent(app, MotionService::class.java))
    }
    fun finish(cancel: Boolean) {
        pause()
        val key = current.value.firstOrNull()?.session ?: return
        writes.trySend {
            if (cancel) dao.cancel(key) else dao.finish(key)
            WidgetUpdater.refresh(app)
        }
        current.value = emptyList()
        message.value = if (cancel) "Activity cancelled" else "Activity saved to history"
    }
}

class MotionService : Service(), LocationListener {
    private val location by lazy { getSystemService(LocationManager::class.java) }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val gps = intent?.getBooleanExtra("gps", false) == true
        try {
            val notifications = getSystemService(NotificationManager::class.java)!!
            notifications.createNotificationChannel(NotificationChannel("motion", "REVO Motion", NotificationManager.IMPORTANCE_LOW))
            val pending = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification = Notification.Builder(this, "motion").setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("REVO Motion").setContentText(if (gps) "Recording GPS activity" else "Tracking activity")
                .setContentIntent(pending).setOngoing(true).build()
            when {
                gps && Build.VERSION.SDK_INT >= 29 -> startForeground(72, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                Build.VERSION.SDK_INT >= 34 -> startForeground(72, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
                Build.VERSION.SDK_INT >= 29 -> startForeground(72, notification, 0)
                else -> startForeground(72, notification)
            }
            StepSyncManager.serviceObservation(this, true)
            if (gps) {
                check(Recorder.gpsReady(this))
                location!!.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 0f, this, Looper.getMainLooper())
            }
            Recorder.live.value = true
        } catch (_: RuntimeException) {
            Recorder.pause()
            Recorder.message.value = "Tracking unavailable. Check permissions and GPS."
            stopSelf()
        }
        return START_NOT_STICKY
    }
    override fun onLocationChanged(location: Location) = Recorder.location(location)
    override fun onProviderDisabled(provider: String) {
        Recorder.pause()
        Recorder.message.value = "GPS disabled. Recording paused."
    }
    override fun onProviderEnabled(provider: String) = Unit
    @Deprecated("Legacy location callback")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onDestroy() {
        location?.removeUpdates(this)
        StepSyncManager.serviceObservation(this, false)
        Recorder.live.value = false
        super.onDestroy()
    }
}
