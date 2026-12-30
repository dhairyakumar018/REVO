package com.physicaltracker.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.physicaltracker.app.MainActivity
import com.physicaltracker.app.R
import com.physicaltracker.app.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.NumberFormat

import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.ui.dailyValues
import com.physicaltracker.core.health.ExternalStepDaySummary
import com.physicaltracker.core.health.StepReconciliationEngine
import com.physicaltracker.core.steps.ActivityValues
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.util.Locale

class CompactStepWidgetProvider : RevoWidgetProvider()
class RingStepWidgetProvider : RevoWidgetProvider()
class ActivityWidgetProvider : RevoWidgetProvider()

abstract class RevoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

object WidgetUpdater {
    private val lock = Mutex()

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        try {
            lock.withLock { render(context.applicationContext) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // A removed widget or unavailable launcher must not fail a sensor or health sync.
            android.util.Log.w("RevoWidgets", "Widget refresh unavailable")
        }
    }

    private suspend fun render(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        fun ids(type: Class<*>) = manager.getAppWidgetIds(ComponentName(context, type))
        val compact = ids(CompactStepWidgetProvider::class.java)
        val ring = ids(RingStepWidgetProvider::class.java)
        val activity = ids(ActivityWidgetProvider::class.java)
        if (compact.isEmpty() && ring.isEmpty() && activity.isEmpty()) return

        val settings = PreferencesRepository(context).settingsFlow.first()
        val today = LocalDate.now().toString()
        val db = AppDatabase.getInstance(context)
        val local = db.stepDao().getDay(today)?.steps
            ?: settings.todayStepsCache.takeIf { settings.currentDate == today && it > 0 }
        val imported = db.healthDao().stepsOn(today)?.let {
            ExternalStepDaySummary(today, it.steps, hasConfirmedRecord = it.hasConfirmedRecord)
        }
        val steps = StepReconciliationEngine.reconcileDay(today, local, imported).finalSteps
        val goal = settings.dailyStepGoal
        if (compact.isNotEmpty()) updateCompact(context, manager, compact, steps, goal)
        if (ring.isNotEmpty()) updateRing(context, manager, ring, steps, goal)
        if (activity.isEmpty()) return

        val date = LocalDate.parse(today)
        val zone = java.time.ZoneId.systemDefault()
        val since = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val until = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val timeline = com.physicaltracker.app.motion.motionDays(db.motionDao().range(since, until),
            db.gymDao().timedWorkouts(since, until).map { w -> with(com.physicaltracker.app.data.DomainMappers) { w.toDomain() } })
        val values = com.physicaltracker.app.motion.combineValues(dailyValues(db.healthDao().widgetMetrics(today)),
            timeline, settings.userWeightKg)
        val metrics = (values[today] ?: ActivityValues()).display(steps, settings.stepLengthCm,
            settings.userWeightKg, settings.distanceUnit, settings.runningCm)
        fun prefix(source: String) = if (source == "Estimated") "Est. " else ""
        val distance = metrics.distance?.let {
            prefix(metrics.distanceSource) + String.format(Locale.getDefault(), "%.2f %s", it, settings.distanceUnit.label)
        } ?: "— ${settings.distanceUnit.label}"
        val energy = metrics.kcal?.let { prefix(metrics.energySource) + "$it active kcal" } ?: "— active kcal"
        val pending = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val views = RemoteViews(context.packageName, R.layout.widget_activity).apply {
            setTextViewText(R.id.widget_steps, (steps?.let { NumberFormat.getIntegerInstance().format(it) } ?: "—") + " steps")
            setTextViewText(R.id.widget_details, "$distance   ·   $energy")
            setProgressBar(R.id.widget_ring_progress, goal.coerceAtLeast(1), if (goal > 0) steps ?: 0 else 0, false)
            setOnClickPendingIntent(R.id.widget_root, pending)
        }
        manager.updateAppWidget(activity, views)
    }

    internal fun updateCompact(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        steps: Int?,
        goal: Int
    ) {
        val formatted = steps?.let { NumberFormat.getIntegerInstance().format(it) } ?: "—"
        val pct = if (goal > 0 && steps != null) ((steps.toFloat() / goal) * 100f).toInt().coerceAtLeast(0) else 0
        val pending = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact).apply {
                setTextViewText(R.id.widget_steps, formatted)
                setTextViewText(R.id.widget_goal, if (steps == null) "Steps unavailable" else if (goal > 0) "steps · $pct% goal" else "steps today")
                setOnClickPendingIntent(R.id.widget_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }

    internal fun updateRing(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        steps: Int?,
        goal: Int
    ) {
        val formatted = steps?.let { NumberFormat.getIntegerInstance().format(it) } ?: "—"
        val pct = if (goal > 0 && steps != null) ((steps.toFloat() / goal) * 100f).toInt().coerceIn(0, 100) else 0
        val pending = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_ring).apply {
                setTextViewText(R.id.widget_ring_steps, formatted)
                setProgressBar(R.id.widget_ring_progress, 100, pct, false)
                setTextViewText(R.id.widget_ring_pct, if (steps == null) "Steps unavailable" else if (goal > 0) "$pct% of goal" else "no goal set")
                setOnClickPendingIntent(R.id.widget_ring_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
