package com.arballcompass.model

enum class SensorAccuracy(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
    UNRELIABLE("Calibrate")
}

enum class EmfStatus(val label: String) {
    NORMAL("Normal"),
    WEAK("Low EMF"),
    INTERFERENCE("Interference")
}

data class LocationInfo(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitudeMeters: Double = 0.0,
    val horizontalAccuracyMeters: Float = 0f,
    val declinationDegrees: Float = 0f,
    val speedMps: Float = 0f,
    val hasFix: Boolean = false,
    val provider: String = ""
)

data class OrientationSnapshot(
    val magneticAzimuthDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val magneticFieldMicroTesla: Float = 0f,
    val pressureHpa: Float? = null,
    val hasBarometer: Boolean = false,
    val ambientLux: Float? = null,
    val hasLightSensor: Boolean = false,
    val accuracy: SensorAccuracy = SensorAccuracy.MEDIUM,
    val rotationMatrixRowMajor: FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OrientationSnapshot) return false
        return magneticAzimuthDeg == other.magneticAzimuthDeg &&
            pitchDeg == other.pitchDeg &&
            rollDeg == other.rollDeg &&
            magneticFieldMicroTesla == other.magneticFieldMicroTesla &&
            pressureHpa == other.pressureHpa &&
            hasBarometer == other.hasBarometer &&
            ambientLux == other.ambientLux &&
            hasLightSensor == other.hasLightSensor &&
            accuracy == other.accuracy &&
            rotationMatrixRowMajor.contentEquals(other.rotationMatrixRowMajor)
    }

    override fun hashCode(): Int {
        var result = magneticAzimuthDeg.hashCode()
        result = 31 * result + pitchDeg.hashCode()
        result = 31 * result + rollDeg.hashCode()
        result = 31 * result + magneticFieldMicroTesla.hashCode()
        result = 31 * result + (pressureHpa?.hashCode() ?: 0)
        result = 31 * result + hasBarometer.hashCode()
        result = 31 * result + (ambientLux?.hashCode() ?: 0)
        result = 31 * result + hasLightSensor.hashCode()
        result = 31 * result + accuracy.hashCode()
        result = 31 * result + rotationMatrixRowMajor.contentHashCode()
        return result
    }
}

data class LockedTargetInfo(
    val label: String,
    val kind: MarkerKind
)

data class CompassUiState(
    val displayAzimuthDeg: Float = 0f,
    val trueAzimuthDeg: Float = 0f,
    val magneticAzimuthDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val magneticFieldMicroTesla: Float = 0f,
    val emfStatus: EmfStatus = EmfStatus.NORMAL,
    val pressureHpa: Float? = null,
    val hasBarometer: Boolean = false,
    val ambientLux: Float? = null,
    val hasLightSensor: Boolean = false,
    val cardinalDirection: String = "N",
    val accuracy: SensorAccuracy = SensorAccuracy.MEDIUM,
    val location: LocationInfo = LocationInfo(),
    val effectiveNorthMode: NorthMode = NorthMode.MAGNETIC_NORTH,
    val waitingForGpsForTrueNorth: Boolean = false,
    val hasSensorSupport: Boolean = true,
    val detectedCameraFovDeg: Float? = null,
    val lockedTarget: LockedTargetInfo? = null
)
