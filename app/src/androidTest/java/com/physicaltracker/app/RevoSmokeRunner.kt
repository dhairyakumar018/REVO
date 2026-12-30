package com.physicaltracker.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import androidx.room.Room
import com.physicaltracker.app.data.AppDatabase
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import kotlinx.coroutines.runBlocking

/** Device-only smoke checks using the Android framework. No health permissions or real records. */
class RevoSmokeRunner : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
            val db = Room.inMemoryDatabaseBuilder(targetContext, AppDatabase::class.java).build()
            try {
                runBlocking {
                    val motion = db.motionDao()
                    val draft = com.physicaltracker.app.data.MotionRow("leg","session","WALK",1,2000,2,null,"draft")
                    repeat(2) { motion.put(draft) }
                    check(motion.draft().single() == draft)
                    motion.finish("session")
                    check(motion.range(0,3000).single() == draft.copy(state="done"))
                    check(motion.draft().isEmpty())
                    val dao = db.healthDao()
                    val date = "2026-01-01"
                    val steps = com.physicaltracker.app.data.HcStepDailyEntity(date, 900, "fixture", true, 1)
                    val prior = steps.copy(date = "2025-12-31")
                    dao.upsertStepDays(listOf(steps,prior))
                    repeat(2) { dao.replaceStepDays(date, date, listOf(steps.copy(steps = 550))) }
                    check(dao.stepsOn(date)?.steps == 550)
                    dao.replaceStepDays(date, date, emptyList())
                    check(dao.stepsOn(date) == null && dao.stepsOn(prior.date) == prior)
                    val row = ExternalHealthRecordEntity("test", "ACTIVITY", "DAY_DISTANCE", "fixture",
                        0, 1, 0, date, 250.0, "m", "", "{}", 1, 1)
                    repeat(2) { dao.replaceDays(row.recordType, date, date, listOf(row)) }
                    check(dao.getAllRecords().single() == row)
                    dao.replaceDays(row.recordType, date, date, emptyList())
                    check(dao.getAllRecords().isEmpty())
                }
            } finally {
                db.close()
            }
            val activity = startActivitySync(Intent(targetContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitForIdleSync()
            runOnMainSync {
                check(!activity.isFinishing && activity.window.decorView.isShown)
                activity.finish()
            }
            result.putString("stream", "REVO smoke passed")
            finish(Activity.RESULT_OK, result)
        } catch (failure: Throwable) {
            result.putString("stream", "REVO smoke failed: ${failure.javaClass.simpleName}")
            finish(Activity.RESULT_CANCELED, result)
        }
    }
}
