package com.physicaltracker.app.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.feature.ExperimentalFeatureAvailabilityApi
import androidx.health.connect.client.permission.HealthPermission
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
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import com.physicaltracker.core.health.HealthConnectConnectionState
import com.physicaltracker.core.health.HealthDataCategory

object HealthConnectManager {
    private const val HC_PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

    fun sdkStatus(context: Context): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return HealthConnectClient.SDK_UNAVAILABLE
        }
        return HealthConnectClient.getSdkStatus(context, HC_PROVIDER_PACKAGE)
    }

    fun connectionState(context: Context, isConnectedFlag: Boolean): HealthConnectConnectionState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return HealthConnectConnectionState.UNSUPPORTED
        }
        return when (sdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE ->
                if (isConnectedFlag) HealthConnectConnectionState.CONNECTED else HealthConnectConnectionState.DISCONNECTED
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectConnectionState.UPDATE_REQUIRED
            else -> HealthConnectConnectionState.PROVIDER_MISSING
        }
    }

    fun getClientOrNull(context: Context): HealthConnectClient? {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    }

    @OptIn(ExperimentalFeatureAvailabilityApi::class)
    fun isHistoryFeatureAvailable(client: HealthConnectClient): Boolean = runCatching {
        client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
    }.getOrDefault(false)

    fun permissionsForCategory(category: HealthDataCategory): Set<String> = when (category) {
        HealthDataCategory.ACTIVITY -> setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(FloorsClimbedRecord::class),
            HealthPermission.getReadPermission(ElevationGainedRecord::class),
            HealthPermission.getReadPermission(SpeedRecord::class),
            HealthPermission.getReadPermission(WheelchairPushesRecord::class)
        ) + if (IntensityReader.available()) setOf(IntensityReader.PERMISSION) else emptySet()
        HealthDataCategory.WORKOUTS -> setOf(
            HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        )
        HealthDataCategory.HEART_RECOVERY -> setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(RespiratoryRateRecord::class),
            HealthPermission.getReadPermission(OxygenSaturationRecord::class),
            HealthPermission.getReadPermission(Vo2MaxRecord::class)
        )
        HealthDataCategory.SLEEP -> setOf(
            HealthPermission.getReadPermission(SleepSessionRecord::class)
        )
        HealthDataCategory.BODY -> setOf(
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getReadPermission(HeightRecord::class),
            HealthPermission.getReadPermission(BodyFatRecord::class),
            HealthPermission.getReadPermission(LeanBodyMassRecord::class),
            HealthPermission.getReadPermission(BoneMassRecord::class),
            HealthPermission.getReadPermission(BodyWaterMassRecord::class),
            HealthPermission.getReadPermission(BasalMetabolicRateRecord::class)
        )
        HealthDataCategory.NUTRITION_HYDRATION -> setOf(
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class)
        )
        HealthDataCategory.OTHER_VITALS -> setOf(
            HealthPermission.getReadPermission(BodyTemperatureRecord::class),
            HealthPermission.getReadPermission(BloodPressureRecord::class),
            HealthPermission.getReadPermission(BloodGlucoseRecord::class)
        )
    }

    fun historyPermission(): String = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY

    fun requestedPermissionsFor(
        categories: Set<HealthDataCategory>,
        includeHistoryPermission: Boolean
    ): Set<String> = buildSet {
        categories.forEach { addAll(permissionsForCategory(it)) }
        if (includeHistoryPermission) add(historyPermission())
    }

    suspend fun grantedPermissions(context: Context): Set<String> {
        val client = getClientOrNull(context) ?: return emptySet()
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet()) - "android.permission.health.WRITE_EXERCISE"
        // Older AndroidX clients may only enumerate permissions for types they know.
        return if (IntensityReader.available() && context.checkSelfPermission(IntensityReader.PERMISSION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) granted + IntensityReader.PERMISSION else granted
    }

    suspend fun hasHistoryPermission(context: Context): Boolean {
        val client = getClientOrNull(context) ?: return false
        if (!isHistoryFeatureAvailable(client)) return false
        return grantedPermissions(context).contains(historyPermission())
    }

    fun buildOpenHealthConnectIntent(context: Context): Intent {
        val manageIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        if (manageIntent.resolveActivity(context.packageManager) != null) {
            return manageIntent
        }
        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("market://details?id=$HC_PROVIDER_PACKAGE")
            setPackage("com.android.vending")
        }
    }

    fun buildInstallOrUpdateIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("market://details?id=$HC_PROVIDER_PACKAGE")
        setPackage("com.android.vending")
    }
}
