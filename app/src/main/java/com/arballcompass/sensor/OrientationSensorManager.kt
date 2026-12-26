package com.arballcompass.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.arballcompass.model.OrientationSnapshot
import com.arballcompass.model.SensorAccuracy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Android orientation sensors with quaternion SLERP smoothing.
 * Uses TYPE_ROTATION_VECTOR when available (fused gyroscope + accelerometer + magnetometer),
 * with an automatic fallback to TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD.
 */
class OrientationSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val useRotationVector: Boolean = rotationVectorSensor != null
    val hasSensorSupport: Boolean =
        useRotationVector || (accelerometerSensor != null && magnetometerSensor != null)

    @Volatile
    var smoothingFactor: Float = 0.22f

    private var smoothedQuaternion: OrientationMath.Quaternion? = null
    private var currentAccuracy: SensorAccuracy = SensorAccuracy.MEDIUM
    private var smoothedMagneticFieldUt: Float = 0f

    // Fallback buffers for accelerometer + magnetometer devices
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private val fallbackMatrix = FloatArray(9)

    private val _orientation = MutableStateFlow(OrientationSnapshot())
    val orientation: StateFlow<OrientationSnapshot> = _orientation.asStateFlow()

    // Lock-free callback for 60fps OpenGL renderer updates without GC pressure
    @Volatile
    var onMatrixUpdated: ((FloatArray) -> Unit)? = null

    fun start() {
        if (!hasSensorSupport) return
        smoothedQuaternion = null
        if (useRotationVector) {
            sensorManager.registerListener(
                this,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
            // Monitor magnetometer directly for both accuracy status & live EMF (µT) interference alert
            magnetometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            accelerometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            magnetometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            val mx = event.values[0]
            val my = event.values[1]
            val mz = event.values[2]
            val rawUt = kotlin.math.sqrt(mx * mx + my * my + mz * mz)
            smoothedMagneticFieldUt = if (smoothedMagneticFieldUt == 0f) {
                rawUt
            } else {
                smoothedMagneticFieldUt + (rawUt - smoothedMagneticFieldUt) * 0.2f
            }
            if (useRotationVector) {
                _orientation.value = _orientation.value.copy(
                    magneticFieldMicroTesla = smoothedMagneticFieldUt
                )
                return
            }
        }

        val rawQuat: OrientationMath.Quaternion = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                OrientationMath.quaternionFromRotationVector(event.values)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (useRotationVector) return
                System.arraycopy(event.values, 0, accelValues, 0, 3)
                hasAccel = true
                if (!hasMag) return
                if (!SensorManager.getRotationMatrix(fallbackMatrix, null, accelValues, magValues)) {
                    return
                }
                OrientationMath.quaternionFromRowMajorMatrix(fallbackMatrix)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magValues, 0, 3)
                hasMag = true
                if (!hasAccel) return
                if (!SensorManager.getRotationMatrix(fallbackMatrix, null, accelValues, magValues)) {
                    return
                }
                OrientationMath.quaternionFromRowMajorMatrix(fallbackMatrix)
            }
            else -> return
        }

        val alpha = smoothingFactor.coerceIn(0.05f, 1.0f)
        val prev = smoothedQuaternion
        val current = if (prev == null) rawQuat else OrientationMath.slerp(prev, rawQuat, alpha)
        smoothedQuaternion = current

        val rowMajorMatrix = OrientationMath.toRowMajorMatrix4x4(current)
        onMatrixUpdated?.invoke(rowMajorMatrix)

        val angles = OrientationMath.extractAttitudeAngles(rowMajorMatrix)
        _orientation.value = OrientationSnapshot(
            magneticAzimuthDeg = angles.magneticAzimuthDeg,
            pitchDeg = angles.pitchDeg,
            rollDeg = angles.rollDeg,
            magneticFieldMicroTesla = smoothedMagneticFieldUt,
            accuracy = currentAccuracy,
            rotationMatrixRowMajor = rowMajorMatrix
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor == null) return
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            currentAccuracy = when (accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracy.HIGH
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracy.MEDIUM
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracy.LOW
                else -> SensorAccuracy.UNRELIABLE
            }
            _orientation.value = _orientation.value.copy(accuracy = currentAccuracy)
        }
    }
}
