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

class CompactStepWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        CoroutineScope(Dispatchers.IO).launch {
            val s = PreferencesRepository(context).settingsFlow.first()
            WidgetUpdater.updateCompact(context, manager, ids, s.todayStepsCache, s.dailyStepGoal)
        }
    }
}

class RingStepWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        CoroutineScope(Dispatchers.IO).launch {
            val s = PreferencesRepository(context).settingsFlow.first()
            WidgetUpdater.updateRing(context, manager, ids, s.todayStepsCache, s.dailyStepGoal)
        }
    }
}

object WidgetUpdater {
    fun updateAll(context: Context, steps: Int, goal: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, CompactStepWidgetProvider::class.java))
        if (compactIds.isNotEmpty()) updateCompact(context, manager, compactIds, steps, goal)
        val ringIds = manager.getAppWidgetIds(ComponentName(context, RingStepWidgetProvider::class.java))
        if (ringIds.isNotEmpty()) updateRing(context, manager, ringIds, steps, goal)
    }

    internal fun updateCompact(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        steps: Int,
        goal: Int
    ) {
        val formatted = NumberFormat.getIntegerInstance().format(steps)
        val pct = if (goal > 0) ((steps.toFloat() / goal) * 100f).toInt().coerceAtLeast(0) else 0
        val pending = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact).apply {
                setTextViewText(R.id.widget_steps, formatted)
                setTextViewText(R.id.widget_goal, if (goal > 0) "steps · $pct% goal" else "steps today")
                setOnClickPendingIntent(R.id.widget_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }

    internal fun updateRing(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        steps: Int,
        goal: Int
    ) {
        val formatted = NumberFormat.getIntegerInstance().format(steps)
        val pct = if (goal > 0) ((steps.toFloat() / goal) * 100f).toInt().coerceIn(0, 100) else 0
        val pending = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_ring).apply {
                setTextViewText(R.id.widget_ring_steps, formatted)
                setProgressBar(R.id.widget_ring_progress, 100, pct, false)
                setTextViewText(R.id.widget_ring_pct, if (goal > 0) "$pct% of goal" else "no goal set")
                setOnClickPendingIntent(R.id.widget_ring_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
