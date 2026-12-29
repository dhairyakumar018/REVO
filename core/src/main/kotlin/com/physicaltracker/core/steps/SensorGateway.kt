package com.physicaltracker.core.steps

enum class SensorAvailability {
    AVAILABLE,
    SENSOR_MISSING,
    PERMISSION_DENIED,
    PAUSED
}

/**
 * Abstraction over hardware step counting so tests and emulators can replay
 * deterministic synthetic readings without claiming physical sensor accuracy.
 */
interface StepSensorSource {
    val availability: SensorAvailability
    fun start(onReading: (rawCounter: Int, eventTimestampMs: Long) -> Unit)
    fun stop()
}

class FakeStepSensor(
    override var availability: SensorAvailability = SensorAvailability.AVAILABLE
) : StepSensorSource {
    private var callback: ((Int, Long) -> Unit)? = null
    var isStarted: Boolean = false
        private set

    override fun start(onReading: (rawCounter: Int, eventTimestampMs: Long) -> Unit) {
        callback = onReading
        isStarted = true
    }

    override fun stop() {
        callback = null
        isStarted = false
    }

    fun emit(rawCounter: Int, eventTimestampMs: Long) {
        callback?.invoke(rawCounter, eventTimestampMs)
    }
}
