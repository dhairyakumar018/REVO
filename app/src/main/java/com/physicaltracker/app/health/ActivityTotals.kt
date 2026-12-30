package com.physicaltracker.app.health

import android.content.Context
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.app.data.HealthDao
import java.time.Instant
import java.time.Period
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

internal suspend fun refreshActivity(
    context: Context, client: HealthConnectClient, dao: HealthDao, grants: Set<String>,
    from: Long, until: Long, now: Long
): Boolean {
    val zone = ZoneId.systemDefault()
    val first = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
    val last = Instant.ofEpochMilli(until - 1).atZone(zone).toLocalDate()
    val start = first.atStartOfDay(zone).toInstant()
    val end = minOf(last.plusDays(1).atStartOfDay(zone).toInstant(), Instant.ofEpochMilli(now))
    var success = true
    suspend fun replace(key: String, read: suspend () -> List<ExternalHealthRecordEntity>) {
        try {
            dao.replaceDays(key, first.toString(), last.toString(), read())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            success = false
        }
    }
    if (Build.VERSION.SDK_INT >= 34 && IntensityReader.available() && IntensityReader.PERMISSION in grants) {
        replace("INTENSITY") { IntensityReader.read(context, start, end, now) }
    }
    // Query independently so a missing permission or unsupported aggregation affects only one metric.
    for (distance in listOf(true, false)) {
        val permission = if (distance) HealthPermission.getReadPermission(DistanceRecord::class)
            else HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        if (permission !in grants) continue
        val key = if (distance) "DAY_DISTANCE" else "DAY_ACTIVE_CALORIES"
        replace(key) {
            val request = AggregateGroupByPeriodRequest(
                metrics = if (distance) setOf(DistanceRecord.DISTANCE_TOTAL)
                    else setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(first.atStartOfDay(), end.atZone(zone).toLocalDateTime()),
                timeRangeSlicer = Period.ofDays(1)
            )
            client.aggregateGroupByPeriod(request).mapNotNull { bucket ->
                val day = bucket.startTime.toLocalDate()
                val value = if (distance) bucket.result[DistanceRecord.DISTANCE_TOTAL]?.inMeters
                    else bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
                if (value == null || !value.isFinite() || value < 0 || day !in first..last) return@mapNotNull null
                ExternalHealthRecordEntity("$key-$day", "ACTIVITY", key,
                    bucket.result.dataOrigins.joinToString { it.packageName }.ifBlank { "Health Connect" },
                    day.atStartOfDay(zone).toInstant().toEpochMilli(),
                    day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
                    null, day.toString(), value, if (distance) "m" else "kcal", key, "{}", now, now)
            }
        }
    }
    return success
}
