package com.arballcompass.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.arballcompass.geo.V180ProMath
import com.arballcompass.model.OrientationSnapshot
import com.arballcompass.model.SensorAccuracy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Android orientation sensors with quaternion SLERP smoothing, plus optional
 * hardware Barometer (TYPE_PRESSURE) for barometric altimeter & weather trend analysis.
 */
class OrientationSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val pressureSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val useRotationVector: Boolean = rotationVectorSensor != null
    val hasSensorSupport: Boolean =
        useRotationVector || (accelerometerSensor != null && magnetometerSensor != null)
    val hasBarometer: Boolean = pressureSensor != null
    val hasLightSensor: Boolean = lightSensor != null

    @Volatile
    var smoothingFactor: Float = 0.22f

    private var smoothedQuaternion: OrientationMath.Quaternion? = null
    private var currentAccuracy: SensorAccuracy = SensorAccuracy.MEDIUM
    private var smoothedMagneticFieldUt: Float = 0f
    private var smoothedPressureHpa: Float? = null
    private var smoothedAmbientLux: Float? = null
    private var lastPressureRecordMs: Long = 0L

    // Fallback buffers for accelerometer + magnetometer devices
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private val fallbackMatrix = FloatArray(9)

    private val _orientation = MutableStateFlow(
        OrientationSnapshot(hasBarometer = hasBarometer, hasLightSensor = hasLightSensor)
    )
    val orientation: StateFlow<OrientationSnapshot> = _orientation.asStateFlow()

    private val _pressureHistory = MutableStateFlow<List<V180ProMath.PressureSample>>(emptyList())
    val pressureHistory: StateFlow<List<V180ProMath.PressureSample>> = _pressureHistory.asStateFlow()

    // Lock-free callback for 60fps OpenGL renderer updates without GC pressure
    @Volatile
    var onMatrixUpdated: ((FloatArray) -> Unit)? = null

    fun start() {
        pressureSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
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
        if (event.sensor.type == Sensor.TYPE_LIGHT) {
            val rawLux = event.values.firstOrNull() ?: return
            if (rawLux >= 0f && !rawLux.isNaN() && !rawLux.isInfinite()) {
                val prevLux = smoothedAmbientLux
                val nextLux = if (prevLux == null) rawLux else prevLux + (rawLux - prevLux) * 0.25f
                smoothedAmbientLux = nextLux
                _orientation.value = _orientation.value.copy(
                    ambientLux = nextLux,
                    hasLightSensor = true
                )
            }
            return
        }

        if (event.sensor.type == Sensor.TYPE_PRESSURE) {
            val rawHpa = event.values.firstOrNull() ?: return
            if (rawHpa in 300f..1150f) {
                val prevP = smoothedPressureHpa
                val nextP = if (prevP == null) rawHpa else prevP + (rawHpa - prevP) * 0.15f
                smoothedPressureHpa = nextP
                _orientation.value = _orientation.value.copy(
                    pressureHpa = nextP,
                    hasBarometer = true
                )
                val now = System.currentTimeMillis()
                if (lastPressureRecordMs == 0L || now - lastPressureRecordMs >= 15_000L) {
                    lastPressureRecordMs = now
                    val updated = (_pressureHistory.value + V180ProMath.PressureSample(now, nextP))
                        .takeLast(120)
                    _pressureHistory.value = updated
                }
            }
            return
        }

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
            pressureHpa = smoothedPressureHpa,
            hasBarometer = hasBarometer,
            ambientLux = smoothedAmbientLux,
            hasLightSensor = hasLightSensor,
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
