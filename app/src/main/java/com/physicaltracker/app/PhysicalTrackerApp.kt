package com.physicaltracker.app

import android.app.Application
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.data.PreferencesRepository
import com.physicaltracker.app.data.SyntheticSeeder
import com.physicaltracker.app.service.StepSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PhysicalTrackerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        com.physicaltracker.app.motion.Recorder.init(this)
        StepSyncManager.schedulePeriodicSync(this)
        appScope.launch {
            SyntheticSeeder.seedFullCatalogueIfNeeded(this@PhysicalTrackerApp, database, preferences)
        }
    }
}
