package com.physicaltracker.app.health

import android.content.Context
import android.os.Build
import android.os.OutcomeReceiver
import android.os.ext.SdkExtensions
import android.health.connect.HealthConnectException
import android.health.connect.ReadRecordsRequestUsingFilters
import android.health.connect.ReadRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.IntervalRecord
import androidx.annotation.RequiresApi
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object IntensityReader {
    const val PERMISSION = "android.permission.health.READ_ACTIVITY_INTENSITY"
    // Public Android 36 / U extension 16 record. Resolve its class at runtime on compileSdk 35.
    private const val TYPE = "android.health.connect.datatypes.ActivityIntensityRecord"
    fun available() = Build.VERSION.SDK_INT >= 34 &&
        (Build.VERSION.SDK_INT >= 36 || SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 16) &&
        runCatching { Class.forName(TYPE) }.isSuccess

    @RequiresApi(34)
    suspend fun read(context: Context, start: Instant, end: Instant, now: Long): List<ExternalHealthRecordEntity> {
        val manager = requireNotNull(context.getSystemService(android.health.connect.HealthConnectManager::class.java))
        @Suppress("UNCHECKED_CAST")
        val type = Class.forName(TYPE).asSubclass(IntervalRecord::class.java) as Class<IntervalRecord>
        val zone = ZoneId.systemDefault()
        val rows = mutableListOf<ExternalHealthRecordEntity>()
        var token = -1L
        do {
            val builder = ReadRecordsRequestUsingFilters.Builder(type)
                .setTimeRangeFilter(TimeInstantRangeFilter.Builder().setStartTime(start).setEndTime(end).build())
            if (token != -1L) builder.setPageToken(token)
            val page = suspendCancellableCoroutine<ReadRecordsResponse<IntervalRecord>> { continuation ->
                manager.readRecords(builder.build(), context.mainExecutor,
                    object : OutcomeReceiver<ReadRecordsResponse<IntervalRecord>, HealthConnectException> {
                        override fun onResult(result: ReadRecordsResponse<IntervalRecord>) = continuation.resume(result)
                        override fun onError(error: HealthConnectException) = continuation.resumeWithException(error)
                    })
            }
            for (r in page.records) {
                // Split at local midnight so refreshing one day never removes the adjacent part.
                var cursor = maxOf(start, r.startTime)
                val limit = minOf(end, r.endTime)
                while (cursor < limit) {
                    val date = cursor.atZone(zone).toLocalDate()
                    val stop = minOf(limit, date.plusDays(1).atStartOfDay(zone).toInstant())
                    rows += ExternalHealthRecordEntity("intensity-${r.metadata.id}-$date", "ACTIVITY",
                        "INTENSITY", r.metadata.dataOrigin.packageName, cursor.toEpochMilli(), stop.toEpochMilli(),
                        cursor.atZone(zone).offset.totalSeconds, date.toString(), null, "", "Activity intensity",
                        "{}", r.metadata.lastModifiedTime.toEpochMilli(), now)
                    cursor = stop
                }
            }
            token = page.nextPageToken
        } while (token != -1L)
        return rows
    }
}
