package com.arballcompass.model

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

data class ResolvedCityMarker(
    val city: CityLocation,
    val trueBearingDeg: Float,
    val distanceKm: Double,
    val isTrackedTarget: Boolean,
    val elevationDeg: Float = 4.5f
)

enum class DistanceUnit(val displayName: String, val symbol: String) {
    KILOMETERS("Kilometers", "km"),
    MILES("Miles", "mi")
}
