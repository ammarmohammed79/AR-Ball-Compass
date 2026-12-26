package com.arballcompass.model

enum class MarkerKind {
    HORIZON_CITY,
    HORIZON_PEAK,
    TRACKED_CITY,
    QIBLA,
    CUSTOM_WAYPOINT
}

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int? = null,
    val isPeak: Boolean = false
)

data class CustomWaypoint(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0
)

data class ResolvedCityMarker(
    val city: CityLocation,
    val trueBearingDeg: Float,
    val distanceKm: Double,
    val isTrackedTarget: Boolean,
    val kind: MarkerKind = if (isTrackedTarget) MarkerKind.TRACKED_CITY else MarkerKind.HORIZON_CITY,
    val elevationDeg: Float = 4.5f
)

enum class DistanceUnit(val displayName: String, val symbol: String) {
    KILOMETERS("Kilometers", "km"),
    MILES("Miles", "mi")
}

object QiblaReference {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206

    val kaabaLocation = CityLocation(
        name = "Qibla (Kaaba)",
        country = "Makkah",
        latitude = KAABA_LATITUDE,
        longitude = KAABA_LONGITUDE
    )
}
