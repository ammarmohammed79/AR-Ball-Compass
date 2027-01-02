package com.arballcompass.model

enum class MarkerKind {
    HORIZON_CITY,
    HORIZON_PEAK,
    HORIZON_LANDMARK,
    HORIZON_AIRPORT,
    HORIZON_WATER,
    HORIZON_NATURE,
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
    AIRPORT,
    WATER,
    NATURE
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

enum class CityNameLanguage(
    val isoCode: String,
    val displayName: String,
    val nativeLabel: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    ARABIC("ar", "Arabic", "العربية", isRtl = true),
    KURDISH("ckb", "Kurdish (Sorani)", "کوردی", isRtl = true),
    TURKISH("tr", "Turkish", "Türkçe"),
    PERSIAN("fa", "Persian", "فارسی", isRtl = true),
    FRENCH("fr", "French", "Français"),
    SPANISH("es", "Spanish", "Español"),
    GERMAN("de", "German", "Deutsch"),
    ITALIAN("it", "Italian", "Italiano"),
    PORTUGUESE("pt", "Portuguese", "Português"),
    RUSSIAN("ru", "Russian", "Русский"),
    CHINESE_SIMPLIFIED("zh", "Chinese (Simplified)", "简体中文"),
    CHINESE_TRADITIONAL("zh-TW", "Chinese (Traditional)", "繁體中文"),
    JAPANESE("ja", "Japanese", "日本語"),
    KOREAN("ko", "Korean", "한국어"),
    HINDI("hi", "Hindi", "हिन्दी"),
    URDU("ur", "Urdu", "اردو", isRtl = true),
    BENGALI("bn", "Bengali", "বাংলা"),
    INDONESIAN("id", "Indonesian", "Bahasa Indonesia"),
    MALAY("ms", "Malay", "Bahasa Melayu"),
    VIETNAMESE("vi", "Vietnamese", "Tiếng Việt"),
    THAI("th", "Thai", "ไทย"),
    DUTCH("nl", "Dutch", "Nederlands"),
    POLISH("pl", "Polish", "Polski"),
    UKRAINIAN("uk", "Ukrainian", "Українська"),
    GREEK("el", "Greek", "Ελληνικά"),
    SWEDISH("sv", "Swedish", "Svenska"),
    ROMANIAN("ro", "Romanian", "Română"),
    CZECH("cs", "Czech", "Čeština"),
    SWAHILI("sw", "Swahili", "Kiswahili")
}

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int? = null,
    val isPeak: Boolean = false,
    val arabicName: String = "",
    val category: PlaceCategory = if (isPeak) PlaceCategory.PEAK else PlaceCategory.CITY,
    val localizedNames: Map<String, String> = emptyMap()
) {
    fun displayName(language: CityNameLanguage): String {
        localizedNames[language.isoCode]?.takeIf { it.isNotBlank() }?.let { return it }
        return com.arballcompass.geo.PlaceLocalization.localizePlace(
            englishName = name,
            arabicName = arabicName,
            language = language
        )
    }
}

data class CustomWaypoint(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val category: WaypointCategory = WaypointCategory.GENERAL,
    val photoPath: String? = null,
    val audioPath: String? = null
)

data class RouteStop(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val arabicName: String = ""
) {
    fun displayName(language: CityNameLanguage): String {
        return com.arballcompass.geo.PlaceLocalization.localizePlace(
            englishName = name,
            arabicName = arabicName,
            language = language
        )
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
        com.arballcompass.geo.PlaceLocalization.localizeSpecialLabel("Qibla", language)
}
