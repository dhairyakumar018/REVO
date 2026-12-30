package com.physicaltracker.app.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.data.PreferencesRepository
import com.physicaltracker.app.data.StepDailyEntity
import com.physicaltracker.app.data.StepHourlySlotEntity
import com.physicaltracker.app.widget.WidgetUpdater
import com.physicaltracker.core.steps.DayStartRule
import com.physicaltracker.core.steps.SensorAvailability
import com.physicaltracker.core.steps.StepBaseline
import com.physicaltracker.core.steps.StepBaselineReducer
import com.physicaltracker.core.steps.StepCounterEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.physicaltracker.core.motion.Cadence
import com.physicaltracker.app.data.MotionRow
import com.physicaltracker.app.motion.Recorder
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Low-energy, no-notification step capture built on Android's hardware TYPE_STEP_COUNTER.
 *
 * No always-running foreground service is used:
 *  - While the app is visible (ON_RESUME..ON_PAUSE), a lightweight sensor listener receives live updates.
 *  - While the app is closed, WorkManager runs a low-power periodic sync (15-min platform minimum)
 *    that reads the hardware cumulative counter, commits the delta to Room, updates widgets,
 *    and immediately unregisters the listener.
 */
object StepSyncManager {
    private const val PERIODIC_WORK_NAME = "pt_periodic_step_sync"
    private const val ONESHOT_WORK_NAME = "pt_oneshot_step_sync"
    private const val ONE_SHOT_TIMEOUT_MS = 4_000L

    private val syncMutex = Mutex()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var liveSensorManager: SensorManager? = null
    private var liveListener: SensorEventListener? = null

    fun checkAvailability(context: Context): SensorAvailability {
        val hasFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER)
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val hasSensor = (hasFeature && sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null) ||
            sm?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
        if (!hasSensor) return SensorAvailability.SENSOR_MISSING
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return SensorAvailability.PERMISSION_DENIED
        }
        return SensorAvailability.AVAILABLE
    }

    fun schedulePeriodicSync(context: Context) {
        val req = PeriodicWorkRequestBuilder<StepSyncWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun enqueueImmediateSync(context: Context) {
        val req = OneTimeWorkRequestBuilder<StepSyncWorker>().build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(ONESHOT_WORK_NAME, ExistingWorkPolicy.REPLACE, req)
    }

    suspend fun recordRawCounterReading(
        context: Context,
        rawCounter: Int,
        detector: Boolean = false,
        elapsedMs: Long = SystemClock.elapsedRealtime(),
        nowMs: Long = System.currentTimeMillis()
    ) = syncMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val db = AppDatabase.getInstance(appCtx)
        val settings = prefs.settingsFlow.first()

        val rule = DayStartRule(hour = settings.dayStartHour, prevHour = settings.dayStartHour)
        val today = StepCounterEngine.logicalDateFor(nowMs, rule)
        val existing = db.stepDao().getDay(today)?.steps ?: 0

        val baseline = StepBaseline(
            lastDate = settings.currentDate,
            lastRawCounter = settings.lastRawStepCounter,
            lastBootElapsedMs = settings.lastBootElapsedMs
        )
        val res = if (detector) {
            com.physicaltracker.core.steps.StepBaselineResult(1, existing + 1, StepBaseline(today, -1, elapsedMs), true, false)
        } else StepBaselineReducer.apply(
            baseline = baseline,
            newRawCounter = rawCounter,
            newElapsedMs = elapsedMs,
            currentDate = today,
            existingTodaySteps = existing
        )

        if (!res.baselineChanged && res.delta == 0) return@withLock

        if (res.delta > 0 || db.stepDao().getDay(today) == null) {
            db.stepDao().upsertDay(StepDailyEntity(today, res.todaySteps))
        }
        if (res.delta > 0) {
            // Note: credited to sync hour since hardware TYPE_STEP_COUNTER carries no per-step timestamps.
            val hour = java.time.Instant.ofEpochMilli(nowMs).atZone(java.time.ZoneId.systemDefault()).hour
            val prevSlot = db.stepDao().getSlotsForDate(today).firstOrNull { it.slot == hour }?.steps ?: 0
            db.stepDao().upsertSlots(listOf(StepHourlySlotEntity(today, hour, prevSlot + res.delta)))
        }
        prefs.saveStepBaseline(
            date = res.newBaseline.lastDate,
            steps = res.todaySteps,
            rawCounter = res.newBaseline.lastRawCounter,
            bootElapsedMs = res.newBaseline.lastBootElapsedMs,
            syncMs = nowMs
        )
        WidgetUpdater.refresh(appCtx)
    }

    suspend fun syncOnceFromSensor(context: Context): Boolean {
        if (checkAvailability(context) != SensorAvailability.AVAILABLE) return false
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return false

        if (liveListener != null) return true
        val reading = withContext(Dispatchers.Main.immediate) {
            withTimeoutOrNull(ONE_SHOT_TIMEOUT_MS) {
                suspendCancellableCoroutine<Int> { cont ->
                    val listener = object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent) {
                            val value = event.values.firstOrNull()?.toInt() ?: return
                            sm.unregisterListener(this)
                            if (cont.isActive) cont.resume(value)
                        }

                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                    }
                    sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, mainHandler)
                    cont.invokeOnCancellation { sm.unregisterListener(listener) }
                }
            }
        } ?: return false

        if (liveListener == null) recordRawCounterReading(context, reading)
        return true
    }

    private var visible = false
    private var service = false
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val consumer = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        for (task in queue) try { task() } catch (e: CancellationException) { throw e }
        catch (_: Exception) { android.util.Log.w("REVO", "Sensor update failed") }
    }

    fun startForegroundObservation(context: Context) {
        visible = true
        register(context.applicationContext)
    }

    fun serviceObservation(context: Context, enabled: Boolean) {
        service = enabled
        if (enabled) register(context.applicationContext) else unregisterIfIdle()
    }

    private fun register(context: Context) {
        if (liveListener != null || checkAvailability(context) != SensorAvailability.AVAILABLE) return
        val sm = context.getSystemService(SensorManager::class.java) ?: return
        val counter = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val detector = sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val cadence = Cadence()
        var previousTime = 0L
        var previous = -1
        var lastEvent = -1L
        var usingDetector = false
        var usingCounter = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val raw = event.values.firstOrNull()?.toInt() ?: return
                val isStep = event.sensor.type == Sensor.TYPE_STEP_DETECTOR
                val now = System.currentTimeMillis()
                val time = now - (SystemClock.elapsedRealtimeNanos() - event.timestamp) / 1000000
                if (isStep && (raw != 1 || event.timestamp <= lastEvent)) return
                if (isStep) lastEvent = event.timestamp
                val count = if (isStep) 1 else if (previous < 0) 0 else raw - previous
                val from = if (isStep) time else previousTime
                if (!isStep) {
                    if (time < previousTime) return
                    previous = raw
                    previousTime = time
                }
                val evidence = (isStep || !usingDetector) && count > 0 && time in (now - 15000)..now
                val span = if (evidence) cadence.sample(time, count, Recorder.inVehicle) else null
                if (evidence) Recorder.steps(count, from)
                queue.trySend {
                    if (!isStep || !usingCounter) recordRawCounterReading(context, raw,
                        detector = isStep, nowMs = if (isStep) time else now)
                    if (span != null) AppDatabase.getInstance(context).motionDao().put(
                        MotionRow(span.id, "", span.mode.name, span.start, span.end, span.steps, null, "done"))
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        try {
            if (counter != null) usingCounter = sm.registerListener(listener, counter, SensorManager.SENSOR_DELAY_NORMAL, mainHandler)
            if (detector != null) usingDetector = sm.registerListener(listener, detector, SensorManager.SENSOR_DELAY_NORMAL, 2000000, mainHandler)
        } catch (_: SecurityException) {
            sm.unregisterListener(listener)
            return
        }
        if (usingCounter || usingDetector) {
            liveSensorManager = sm
            liveListener = listener
        }
    }

    fun stopForegroundObservation() {
        visible = false
        unregisterIfIdle()
    }

    private fun unregisterIfIdle() {
        if (visible || service) return
        liveListener?.let { liveSensorManager?.unregisterListener(it) }
        liveListener = null
        liveSensorManager = null
    }
}

class StepSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // Always succeed so WorkManager respects low-energy 15-minute cadence instead of backoff-looping
        // on devices where a sensor event is not immediately emitted while stationary.
        runCatching {
            if (!PreferencesRepository(applicationContext).settingsFlow.first().backgroundSteps || !StepSyncManager.syncOnceFromSensor(applicationContext)) WidgetUpdater.refresh(applicationContext)
        }
        return Result.success()
    }
}
