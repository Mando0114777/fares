package com.noor.islamic.prayer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CompassState(
    val azimuthDegrees: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val hasHardwareSensor: Boolean = true
)

/**
 * Hardware compass reader using TYPE_ROTATION_VECTOR with Accelerometer + Magnetometer fallback
 * and exponential low-pass smoothing for jitter-free Qibla needle rotation.
 */
class QiblaSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var hasGravity = false
    private var hasMag = false
    private var smoothedAzimuth = 0f
    private var lastEmitMillis = 0L
    private var lastEmittedAzimuth = -999f

    private val _state = MutableStateFlow(
        CompassState(hasHardwareSensor = rotationSensor != null || (accelSensor != null && magSensor != null))
    )
    val state: StateFlow<CompassState> = _state.asStateFlow()

    fun start() {
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else if (accelSensor != null && magSensor != null) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_NORMAL)
            sensorManager.registerListener(this, magSensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rawAzimuth: Float? = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                Math.toDegrees(orientation[0].toDouble()).toFloat()
            }

            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                computeFallbackAzimuth()
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasMag = true
                computeFallbackAzimuth()
            }

            else -> null
        }

        if (rawAzimuth != null) {
            val normalized = (rawAzimuth + 360f) % 360f
            smoothedAzimuth = smoothAngle(smoothedAzimuth, normalized, alpha = 0.18f)
            // تخفيف المعالج: لا تحديث واجهة إلا كل 100ms وعند تغير فعلي
            val now = android.os.SystemClock.elapsedRealtime()
            var delta = kotlin.math.abs(smoothedAzimuth - lastEmittedAzimuth) % 360f
            if (delta > 180f) delta = 360f - delta
            if (now - lastEmitMillis >= 100L && delta >= 0.3f) {
                lastEmitMillis = now
                lastEmittedAzimuth = smoothedAzimuth
                _state.value = _state.value.copy(azimuthDegrees = smoothedAzimuth)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        _state.value = _state.value.copy(accuracy = accuracy)
    }

    private fun computeFallbackAzimuth(): Float? {
        if (!hasGravity || !hasMag) return null
        val ok = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        if (!ok) return null
        SensorManager.getOrientation(rotationMatrix, orientation)
        return Math.toDegrees(orientation[0].toDouble()).toFloat()
    }

    private fun smoothAngle(current: Float, target: Float, alpha: Float): Float {
        var delta = ((target - current + 540f) % 360f) - 180f
        return (current + alpha * delta + 360f) % 360f
    }
}
