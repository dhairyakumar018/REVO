package com.physicaltracker.app.service

import android.content.Context

/**
 * Full-flavor seam for optional Google Play Services Activity Recognition filtering.
 * Play Services libraries are NOT bundled yet — add only with explicit user approval.
 */
class ActivityFilter(@Suppress("UNUSED_PARAMETER") private val context: Context) {
    val isInVehicle: Boolean = false
    val isSupported: Boolean = false
    fun start() {}
    fun stop() {}
}
