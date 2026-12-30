package com.physicaltracker.app.health

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import com.physicaltracker.app.data.ExternalHealthRecordEntity
import com.physicaltracker.app.data.HcStepIntervalEntity
import com.physicaltracker.app.data.ImportedWorkoutEntity
import com.physicaltracker.core.health.HealthDataCategory
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.reflect.KClass

sealed interface MappedHealthItem {
    data class Generic(val entity: ExternalHealthRecordEntity) : MappedHealthItem
    data class Workout(val entity: ImportedWorkoutEntity) : MappedHealthItem
    data class StepInterval(val entity: HcStepIntervalEntity) : MappedHealthItem
}

/**
 * Modular adapter mapping supported Health Connect SDK records into local Room entities
 * while preserving original identifiers, provenance, timestamps, timezone offsets, and units.
 * Never fabricates missing sets, reps, weights, or medical interpretations.
 */
object HealthRecordAdapters {

    val supportedTypesByCategory: Map<HealthDataCategory, List<KClass<out Record>>> = mapOf(
        HealthDataCategory.ACTIVITY to listOf(
            StepsRecord::class,
            DistanceRecord::class,
            ActiveCaloriesBurnedRecord::class,
            TotalCaloriesBurnedRecord::class,
            FloorsClimbedRecord::class,
            ElevationGainedRecord::class,
            SpeedRecord::class,
            WheelchairPushesRecord::class
        ),
        HealthDataCategory.WORKOUTS to listOf(
            ExerciseSessionRecord::class
        ),
        HealthDataCategory.HEART_RECOVERY to listOf(
            HeartRateRecord::class,
            RestingHeartRateRecord::class,
            HeartRateVariabilityRmssdRecord::class,
            RespiratoryRateRecord::class,
            OxygenSaturationRecord::class,
            Vo2MaxRecord::class
        ),
        HealthDataCategory.SLEEP to listOf(
            SleepSessionRecord::class
        ),
        HealthDataCategory.BODY to listOf(
            WeightRecord::class,
            HeightRecord::class,
            BodyFatRecord::class,
            LeanBodyMassRecord::class,
            BoneMassRecord::class,
            BodyWaterMassRecord::class,
            BasalMetabolicRateRecord::class
        ),
        HealthDataCategory.NUTRITION_HYDRATION to listOf(
            HydrationRecord::class,
            NutritionRecord::class
        ),
        HealthDataCategory.OTHER_VITALS to listOf(
            BodyTemperatureRecord::class,
            BloodPressureRecord::class,
            BloodGlucoseRecord::class
        )
    )

    private fun localDateOf(instant: Instant, zoneOffset: ZoneOffset?): String {
        val zone = zoneOffset ?: ZoneId.systemDefault()
        return instant.atZone(zone).toLocalDate().toString()
    }

    fun mapRecord(record: Record, importedMs: Long): MappedHealthItem? {
        if (record.metadata.dataOrigin.packageName == com.physicaltracker.app.BuildConfig.APPLICATION_ID) return null
        val id = record.metadata.id.ifBlank { return null }
        val origin = record.metadata.dataOrigin.packageName.ifBlank { "Health Connect" }
        val modifiedMs = record.metadata.lastModifiedTime.toEpochMilli()

        return when (record) {
            is StepsRecord -> MappedHealthItem.StepInterval(
                HcStepIntervalEntity(
                    externalId = id,
                    dataOrigin = origin,
                    startMs = record.startTime.toEpochMilli(),
                    endMs = record.endTime.toEpochMilli(),
                    localDate = localDateOf(record.startTime, record.startZoneOffset),
                    steps = record.count.toInt().coerceAtLeast(0),
                    lastModifiedMs = modifiedMs
                )
            )

            is ExerciseSessionRecord -> {
                val durationMin = Duration.between(record.startTime, record.endTime).toMinutes().toInt().coerceAtLeast(0)
                MappedHealthItem.Workout(
                    ImportedWorkoutEntity(
                        externalId = id,
                        dataOrigin = origin,
                        exerciseType = record.exerciseType,
                        exerciseTypeLabel = exerciseTypeLabel(record.exerciseType),
                        title = record.title.orEmpty(),
                        notes = record.notes.orEmpty(),
                        startMs = record.startTime.toEpochMilli(),
                        endMs = record.endTime.toEpochMilli(),
                        localDate = localDateOf(record.startTime, record.startZoneOffset),
                        durationMinutes = durationMin,
                        distanceMeters = null,
                        activeCalories = null,
                        totalCalories = null,
                        segmentsCount = record.segments.size,
                        lapsCount = record.laps.size,
                        repsTotal = record.segments.sumOf { it.repetitions }.takeIf { it > 0 },
                        avgHeartRateBpm = null,
                        lastModifiedMs = modifiedMs,
                        importedMs = importedMs
                    )
                )
            }

            is DistanceRecord -> generic(id, HealthDataCategory.ACTIVITY, "DISTANCE", origin, record.startTime, record.endTime, record.startZoneOffset, record.distance.inMeters, "m", modifiedMs, importedMs)
            is ActiveCaloriesBurnedRecord -> generic(id, HealthDataCategory.ACTIVITY, "ACTIVE_CALORIES", origin, record.startTime, record.endTime, record.startZoneOffset, record.energy.inKilocalories, "kcal", modifiedMs, importedMs)
            is TotalCaloriesBurnedRecord -> generic(id, HealthDataCategory.ACTIVITY, "TOTAL_CALORIES", origin, record.startTime, record.endTime, record.startZoneOffset, record.energy.inKilocalories, "kcal", modifiedMs, importedMs)
            is FloorsClimbedRecord -> generic(id, HealthDataCategory.ACTIVITY, "FLOORS", origin, record.startTime, record.endTime, record.startZoneOffset, record.floors, "floors", modifiedMs, importedMs)
            is ElevationGainedRecord -> generic(id, HealthDataCategory.ACTIVITY, "ELEVATION", origin, record.startTime, record.endTime, record.startZoneOffset, record.elevation.inMeters, "m", modifiedMs, importedMs)
            is SpeedRecord -> {
                val avg = record.samples.map { it.speed.inMetersPerSecond }.takeIf { it.isNotEmpty() }?.average()
                generic(id, HealthDataCategory.ACTIVITY, "SPEED", origin, record.startTime, record.endTime, record.startZoneOffset, avg, "m/s", modifiedMs, importedMs)
            }
            is WheelchairPushesRecord -> generic(id, HealthDataCategory.ACTIVITY, "WHEELCHAIR_PUSHES", origin, record.startTime, record.endTime, record.startZoneOffset, record.count.toDouble(), "pushes", modifiedMs, importedMs)

            is HeartRateRecord -> {
                val avg = record.samples.map { it.beatsPerMinute.toDouble() }.takeIf { it.isNotEmpty() }?.average()
                generic(id, HealthDataCategory.HEART_RECOVERY, "HEART_RATE", origin, record.startTime, record.endTime, record.startZoneOffset, avg, "bpm", modifiedMs, importedMs)
            }
            is RestingHeartRateRecord -> generic(id, HealthDataCategory.HEART_RECOVERY, "RESTING_HEART_RATE", origin, record.time, record.time, record.zoneOffset, record.beatsPerMinute.toDouble(), "bpm", modifiedMs, importedMs)
            is HeartRateVariabilityRmssdRecord -> generic(id, HealthDataCategory.HEART_RECOVERY, "HRV_RMSSD", origin, record.time, record.time, record.zoneOffset, record.heartRateVariabilityMillis, "ms", modifiedMs, importedMs)
            is RespiratoryRateRecord -> generic(id, HealthDataCategory.HEART_RECOVERY, "RESPIRATORY_RATE", origin, record.time, record.time, record.zoneOffset, record.rate, "br/min", modifiedMs, importedMs)
            is OxygenSaturationRecord -> generic(id, HealthDataCategory.HEART_RECOVERY, "SPO2", origin, record.time, record.time, record.zoneOffset, record.percentage.value, "%", modifiedMs, importedMs)
            is Vo2MaxRecord -> generic(id, HealthDataCategory.HEART_RECOVERY, "VO2_MAX", origin, record.time, record.time, record.zoneOffset, record.vo2MillilitersPerMinuteKilogram, "mL/kg/min", modifiedMs, importedMs)

            is SleepSessionRecord -> {
                val durMin = Duration.between(record.startTime, record.endTime).toMinutes().toDouble().coerceAtLeast(0.0)
                val stagesJson = "{\"stageCount\":${record.stages.size}}"
                generic(id, HealthDataCategory.SLEEP, "SLEEP_SESSION", origin, record.startTime, record.endTime, record.startZoneOffset, durMin, "min", modifiedMs, importedMs, title = record.title.orEmpty(), metadataJson = stagesJson)
            }

            is WeightRecord -> generic(id, HealthDataCategory.BODY, "WEIGHT", origin, record.time, record.time, record.zoneOffset, record.weight.inKilograms, "kg", modifiedMs, importedMs)
            is HeightRecord -> generic(id, HealthDataCategory.BODY, "HEIGHT", origin, record.time, record.time, record.zoneOffset, record.height.inMeters * 100.0, "cm", modifiedMs, importedMs)
            is BodyFatRecord -> generic(id, HealthDataCategory.BODY, "BODY_FAT", origin, record.time, record.time, record.zoneOffset, record.percentage.value, "%", modifiedMs, importedMs)
            is LeanBodyMassRecord -> generic(id, HealthDataCategory.BODY, "LEAN_BODY_MASS", origin, record.time, record.time, record.zoneOffset, record.mass.inKilograms, "kg", modifiedMs, importedMs)
            is BoneMassRecord -> generic(id, HealthDataCategory.BODY, "BONE_MASS", origin, record.time, record.time, record.zoneOffset, record.mass.inKilograms, "kg", modifiedMs, importedMs)
            is BodyWaterMassRecord -> generic(id, HealthDataCategory.BODY, "BODY_WATER_MASS", origin, record.time, record.time, record.zoneOffset, record.mass.inKilograms, "kg", modifiedMs, importedMs)
            is BasalMetabolicRateRecord -> generic(id, HealthDataCategory.BODY, "BMR", origin, record.time, record.time, record.zoneOffset, record.basalMetabolicRate.inKilocaloriesPerDay, "kcal/day", modifiedMs, importedMs)

            is HydrationRecord -> generic(id, HealthDataCategory.NUTRITION_HYDRATION, "HYDRATION", origin, record.startTime, record.endTime, record.startZoneOffset, record.volume.inLiters, "L", modifiedMs, importedMs)
            is NutritionRecord -> generic(id, HealthDataCategory.NUTRITION_HYDRATION, "NUTRITION", origin, record.startTime, record.endTime, record.startZoneOffset, record.energy?.inKilocalories, "kcal", modifiedMs, importedMs, title = record.name.orEmpty())

            is BodyTemperatureRecord -> generic(id, HealthDataCategory.OTHER_VITALS, "BODY_TEMPERATURE", origin, record.time, record.time, record.zoneOffset, record.temperature.inCelsius, "°C", modifiedMs, importedMs)
            is BloodPressureRecord -> generic(id, HealthDataCategory.OTHER_VITALS, "BLOOD_PRESSURE", origin, record.time, record.time, record.zoneOffset, record.systolic.inMillimetersOfMercury, "mmHg", modifiedMs, importedMs, metadataJson = "{\"diastolic\":${record.diastolic.inMillimetersOfMercury}}")
            is BloodGlucoseRecord -> generic(id, HealthDataCategory.OTHER_VITALS, "BLOOD_GLUCOSE", origin, record.time, record.time, record.zoneOffset, record.level.inMillimolesPerLiter, "mmol/L", modifiedMs, importedMs)

            else -> null
        }
    }

    private fun generic(
        id: String,
        category: HealthDataCategory,
        recordType: String,
        origin: String,
        start: Instant,
        end: Instant,
        offset: ZoneOffset?,
        value: Double?,
        unit: String,
        modifiedMs: Long,
        importedMs: Long,
        title: String = "",
        metadataJson: String = "{}"
    ) = MappedHealthItem.Generic(
        ExternalHealthRecordEntity(
            externalId = id,
            category = category.name,
            recordType = recordType,
            dataOrigin = origin,
            startMs = start.toEpochMilli(),
            endMs = end.toEpochMilli(),
            zoneOffsetSec = offset?.totalSeconds,
            localDate = localDateOf(start, offset),
            valueDouble = value,
            unit = unit,
            title = title,
            metadataJson = metadataJson,
            lastModifiedMs = modifiedMs,
            importedMs = importedMs
        )
    )

    private fun exerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Treadmill Run"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Stationary Bike"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Weightlifting"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Pilates"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> "Rowing"
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "Elliptical"
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> "Calisthenics"
        ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON -> "Badminton"
        ExerciseSessionRecord.EXERCISE_TYPE_BASKETBALL -> "Basketball"
        ExerciseSessionRecord.EXERCISE_TYPE_BOXING -> "Boxing"
        ExerciseSessionRecord.EXERCISE_TYPE_CRICKET -> "Cricket"
        ExerciseSessionRecord.EXERCISE_TYPE_DANCING -> "Dancing"
        ExerciseSessionRecord.EXERCISE_TYPE_FOOTBALL_AMERICAN -> "American Football"
        ExerciseSessionRecord.EXERCISE_TYPE_GYMNASTICS -> "Gymnastics"
        ExerciseSessionRecord.EXERCISE_TYPE_HANDBALL -> "Handball"
        ExerciseSessionRecord.EXERCISE_TYPE_MARTIAL_ARTS -> "Martial Arts"
        ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING -> "Climbing"
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING -> "Rowing"
        ExerciseSessionRecord.EXERCISE_TYPE_RUGBY -> "Rugby"
        ExerciseSessionRecord.EXERCISE_TYPE_SKATING,
        ExerciseSessionRecord.EXERCISE_TYPE_ICE_SKATING -> "Skating"
        ExerciseSessionRecord.EXERCISE_TYPE_SKIING -> "Skiing"
        ExerciseSessionRecord.EXERCISE_TYPE_SNOWBOARDING -> "Snowboarding"
        ExerciseSessionRecord.EXERCISE_TYPE_SOCCER -> "Soccer"
        ExerciseSessionRecord.EXERCISE_TYPE_SQUASH -> "Squash"
        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING,
        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE -> "Stair Climbing"
        ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "Stretching"
        ExerciseSessionRecord.EXERCISE_TYPE_TABLE_TENNIS -> "Table Tennis"
        ExerciseSessionRecord.EXERCISE_TYPE_TENNIS -> "Tennis"
        ExerciseSessionRecord.EXERCISE_TYPE_VOLLEYBALL -> "Volleyball"
        ExerciseSessionRecord.EXERCISE_TYPE_WHEELCHAIR -> "Wheelchair"
        else -> "Workout"
    }
}
