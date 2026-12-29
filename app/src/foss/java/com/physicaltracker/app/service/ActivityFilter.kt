package com.physicaltracker.app.service

import android.content.Context

/**
 * FOSS build: zero Google Play Services dependencies.
 * Vehicle/cycling filtering is unavailable without proprietary Play Services.
 */
class ActivityFilter(@Suppress("UNUSED_PARAMETER") private val context: Context) {
    val isInVehicle: Boolean = false
    val isSupported: Boolean = false
    fun start() {}
    fun stop() {}
}
