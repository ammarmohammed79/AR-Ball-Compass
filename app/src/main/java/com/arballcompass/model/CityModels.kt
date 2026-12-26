package com.arballcompass.model

enum class MarkerKind {
    HORIZON_CITY,
    HORIZON_PEAK,
    HORIZON_LANDMARK,
    HORIZON_AIRPORT,
    TRACKED_CITY,
    QIBLA,
    CUSTOM_WAYPOINT,
    BACKTRACK_START,
    ACTIVE_ROUTE_STOP
}

enum class PlaceCategory {
    CITY,
    PEAK,
    LANDMARK,
    AIRPORT
}

enum class WaypointCategory(
    val displayName: String,
    val arabicName: String,
    val colorHex: Long,
    val bgHex: Long,
    val darkTextHex: Long
) {
    GENERAL("General", "عام", 0xFF4F46E5, 0xF5EEF2FF, 0xFF1E1B4B),
    WORK("Work", "عمل", 0xFF0284C7, 0xF5F0F9FF, 0xFF0C4A6E),
    TRAVEL("Travel", "رحلات", 0xFF059669, 0xF5ECFDF5, 0xFF064E3B),
    FAMILY("Family", "عائلة", 0xFFD97706, 0xF5FFFBEB, 0xFF78350F),
    EMERGENCY("Emergency", "طوارئ", 0xFFE11D48, 0xF5FFF1F2, 0xFF881337),
    FAVORITE("Favorite", "مفضلة", 0xFF7C3AED, 0xF5F5F3FF, 0xFF3B0764)
}

enum class CityNameLanguage(val displayName: String, val nativeLabel: String) {
    ENGLISH("English", "English"),
    ARABIC("Arabic", "العربية")
}

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int? = null,
    val isPeak: Boolean = false,
    val arabicName: String = "",
    val category: PlaceCategory = if (isPeak) PlaceCategory.PEAK else PlaceCategory.CITY
) {
    fun displayName(language: CityNameLanguage): String {
        return if (language == CityNameLanguage.ARABIC && arabicName.isNotBlank()) {
            arabicName
        } else {
            name
        }
    }
}

data class CustomWaypoint(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val category: WaypointCategory = WaypointCategory.GENERAL
)

data class RouteStop(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val arabicName: String = ""
) {
    fun displayName(language: CityNameLanguage): String {
        return if (language == CityNameLanguage.ARABIC && arabicName.isNotBlank()) arabicName else name
    }
}

data class BacktrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ResolvedCityMarker(
    val city: CityLocation,
    val trueBearingDeg: Float,
    val distanceKm: Double,
    val isTrackedTarget: Boolean,
    val kind: MarkerKind = if (isTrackedTarget) MarkerKind.TRACKED_CITY else MarkerKind.HORIZON_CITY,
    val elevationDeg: Float = 4.5f,
    val trueElevationDeg: Float = 0f,
    val waypointCategory: WaypointCategory? = null
)

enum class DistanceUnit(val displayName: String, val symbol: String) {
    KILOMETERS("Kilometers", "km"),
    MILES("Miles", "mi"),
    NAUTICAL_MILES("Nautical Miles", "NM")
}

enum class AngleUnit(val displayName: String, val shortLabel: String) {
    DEGREES_360("Degrees (360°)", "DEG"),
    MILS_6400("NATO Mils (6400)", "MIL")
}

object QiblaReference {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206

    val kaabaLocation = CityLocation(
        name = "Qibla (Kaaba)",
        country = "Makkah",
        latitude = KAABA_LATITUDE,
        longitude = KAABA_LONGITUDE,
        arabicName = "القبلة (الكعبة)",
        category = PlaceCategory.LANDMARK
    )

    fun shortLabel(language: CityNameLanguage): String =
        if (language == CityNameLanguage.ARABIC) "القبلة" else "Qibla"
}
