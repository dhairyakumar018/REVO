package com.physicaltracker.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.physicaltracker.app.data.PreferencesRepository
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pending = goAsync()
            Thread {
                try {
                    runBlocking { PreferencesRepository(context).resetStepBaselineOnBoot() }
                    StepSyncManager.schedulePeriodicSync(context)
                    StepSyncManager.enqueueImmediateSync(context)
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }
}

class MidnightRolloverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        StepSyncManager.enqueueImmediateSync(context)
    }
}
