package com.arballcompass.geo

import com.arballcompass.model.AngleUnit
import com.arballcompass.model.CompassProfile
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.PathThickness
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.tan

/**
 * Pure-Kotlin mathematical engines for AR Ball Compass v1.8.0 Pro Tools:
 * - #2 Map Distance & Polygon Area Ruler (m², km², Hectares, Iraqi Donum 2,500 m², Acres)
 * - #5 Barometric Altimeter & Atmospheric Pressure Weather Trend
 * - #7 Visual AR Stadia Rangefinder / Height Estimator (without GPS)
 * - #8 One-Tap Smart Profiles / Presets
 */
object V180ProMath {

    // -------------------------------------------------------------------------
    // #2 Map Distance & Area Ruler (with Iraqi Donum 2,500 m²)
    // -------------------------------------------------------------------------

    data class LatLon(val latitude: Double, val longitude: Double)

    data class AreaBreakdown(
        val squareMeters: Double,
        val squareKilometers: Double,
        val hectares: Double,
        val iraqiDonums: Double,
        val acres: Double
    )

    const val IRAQI_DONUM_SQ_METERS = 2500.0
    const val HECTARE_SQ_METERS = 10000.0
    const val ACRE_SQ_METERS = 4046.8564224

    fun computePathDistanceMeters(points: List<LatLon>, closePolygon: Boolean = false): Double {
        if (points.size < 2) return 0.0
        var totalKm = 0.0
        for (i in 1 until points.size) {
            totalKm += GeoMath.distanceKm(
                points[i - 1].latitude, points[i - 1].longitude,
                points[i].latitude, points[i].longitude
            )
        }
        if (closePolygon && points.size >= 3) {
            totalKm += GeoMath.distanceKm(
                points.last().latitude, points.last().longitude,
                points.first().latitude, points.first().longitude
            )
        }
        return totalKm * 1000.0
    }

    /**
     * Computes polygon area in square meters using local tangent-plane WGS84 equirectangular
     * shoelace projection centered on the polygon's centroid (high precision for land parcels
     * from 1 m² up to hundreds of km²).
     */
    fun computePolygonAreaSqMeters(points: List<LatLon>): Double {
        if (points.size < 3) return 0.0
        val meanLatDeg = points.map { it.latitude }.average()
        val meanLonDeg = points.map { it.longitude }.average()
        val meanLatRad = Math.toRadians(meanLatDeg)

        // Accurate WGS84 meters-per-degree at meanLat
        val metersPerDegLat = 111132.92 - 559.82 * cos(2.0 * meanLatRad) + 1.175 * cos(4.0 * meanLatRad)
        val metersPerDegLon = 111412.84 * cos(meanLatRad) - 93.5 * cos(3.0 * meanLatRad)

        val xs = DoubleArray(points.size) { i -> (points[i].longitude - meanLonDeg) * metersPerDegLon }
        val ys = DoubleArray(points.size) { i -> (points[i].latitude - meanLatDeg) * metersPerDegLat }

        var sum = 0.0
        for (i in points.indices) {
            val j = (i + 1) % points.size
            sum += xs[i] * ys[j] - xs[j] * ys[i]
        }
        return abs(sum) * 0.5
    }

    fun computeAreaBreakdown(points: List<LatLon>): AreaBreakdown {
        val sqm = computePolygonAreaSqMeters(points)
        return AreaBreakdown(
            squareMeters = sqm,
            squareKilometers = sqm / 1_000_000.0,
            hectares = sqm / HECTARE_SQ_METERS,
            iraqiDonums = sqm / IRAQI_DONUM_SQ_METERS,
            acres = sqm / ACRE_SQ_METERS
        )
    }

    fun formatMetricArea(sqMeters: Double): String {
        return when {
            sqMeters >= 1_000_000.0 -> String.format(Locale.US, "%.2f km²", sqMeters / 1_000_000.0)
            sqMeters >= 1000.0 -> String.format(Locale.US, "%,.0f m²", sqMeters)
            else -> String.format(Locale.US, "%.1f m²", sqMeters)
        }
    }

    fun formatDonum(donums: Double): String {
        return when {
            donums >= 100.0 -> String.format(Locale.US, "%,.1f", donums)
            donums >= 1.0 -> String.format(Locale.US, "%.2f", donums)
            else -> String.format(Locale.US, "%.3f", donums)
        }
    }

    // -------------------------------------------------------------------------
    // #5 Barometric Altimeter & Atmospheric Pressure Weather Trend
    // -------------------------------------------------------------------------

    data class PressureSample(
        val timestampMs: Long,
        val pressureHpa: Float
    )

    enum class PressureTrend(val labelEn: String, val labelAr: String) {
        RISING_FAIR("Rising • Fair / Clearing", "مرتفع • طقس مستقر وصافٍ"),
        STEADY("Steady • Stable Weather", "ثابت • طقس مستقر"),
        FALLING_CHANGE("Falling • Weather Change", "منخفض • تغيّر محتمل بالطقس"),
        RAPID_DROP_STORM("Rapid Drop • Storm Watch", "هبوط سريع • تنبيه رياح/عاصفة")
    }

    data class PressureTrendAnalysis(
        val trend: PressureTrend,
        val deltaHpaPerHour: Double,
        val sampleSpanMinutes: Double
    )

    /**
     * Standard International Standard Atmosphere (ISA) barometric altitude equation.
     */
    fun pressureToAltitudeMeters(
        pressureHpa: Double,
        seaLevelQnhHpa: Double = 1013.25
    ): Double {
        if (pressureHpa <= 100.0 || seaLevelQnhHpa <= 100.0) return 0.0
        return 44330.0 * (1.0 - (pressureHpa / seaLevelQnhHpa).pow(1.0 / 5.255))
    }

    /**
     * Back-calculates local sea-level pressure QNH (hPa) from a measured barometric pressure
     * and a known reference altitude (e.g. GPS altitude).
     */
    fun calibrateSeaLevelQnh(
        measuredPressureHpa: Double,
        knownAltitudeMeters: Double
    ): Double {
        if (measuredPressureHpa <= 100.0) return 1013.25
        val factor = (1.0 - knownAltitudeMeters / 44330.0).coerceIn(0.2, 1.5)
        return (measuredPressureHpa / factor.pow(5.255)).coerceIn(870.0, 1085.0)
    }

    fun analyzePressureTrend(samples: List<PressureSample>): PressureTrendAnalysis {
        if (samples.size < 2) {
            return PressureTrendAnalysis(PressureTrend.STEADY, 0.0, 0.0)
        }
        val first = samples.first()
        val last = samples.last()
        val dtMs = (last.timestampMs - first.timestampMs).coerceAtLeast(1L)
        val dtHours = dtMs / 3_600_000.0
        val dtMinutes = dtMs / 60_000.0
        val deltaHpa = (last.pressureHpa - first.pressureHpa).toDouble()
        // For very short spans (< 2 min), damp rate to avoid sensor noise false alarms
        val ratePerHour = if (dtMinutes < 2.0) {
            deltaHpa
        } else {
            deltaHpa / dtHours
        }

        val trend = when {
            ratePerHour <= -1.6 -> PressureTrend.RAPID_DROP_STORM
            ratePerHour <= -0.5 -> PressureTrend.FALLING_CHANGE
            ratePerHour >= 0.5 -> PressureTrend.RISING_FAIR
            else -> PressureTrend.STEADY
        }
        return PressureTrendAnalysis(trend, ratePerHour, dtMinutes)
    }

    // -------------------------------------------------------------------------
    // #7 Visual AR Stadia Rangefinder / Height Estimator (No GPS Needed)
    // -------------------------------------------------------------------------

    enum class StadiaPreset(val labelEn: String, val labelAr: String, val heightMeters: Double) {
        PERSON("Person (1.7m)", "شخص (1.7م)", 1.70),
        CAR("Car (1.5m)", "سيارة (1.5م)", 1.50),
        DOOR("Door (2.1m)", "باب (2.1م)", 2.10),
        FLOOR("1 Floor (3.2m)", "طابق (3.2م)", 3.20),
        POLE("Light Pole (8m)", "عمود إنارة (8م)", 8.00)
    }

    /**
     * Converts a normalized vertical screen span fraction (0.04..0.85) inside a camera viewport
     * with vertical field of view [verticalFovDeg] and optical/digital [zoomRatio] into the
     * subtended angular height in degrees.
     */
    fun fractionToAngularSpanDeg(
        screenHeightFraction: Double,
        verticalFovDeg: Double,
        zoomRatio: Double = 1.0
    ): Double {
        val clampedFrac = screenHeightFraction.coerceIn(0.02, 0.92)
        val effectiveFov = (verticalFovDeg / zoomRatio.coerceIn(1.0, 10.0)).coerceIn(5.0, 110.0)
        return clampedFrac * effectiveFov
    }

    /**
     * Estimates horizontal distance (meters) to an object of known height [knownHeightMeters]
     * subtending [angularSpanDeg] vertically in the camera view.
     */
    fun stadiaDistanceMeters(
        knownHeightMeters: Double,
        angularSpanDeg: Double
    ): Double {
        if (knownHeightMeters <= 0.0 || angularSpanDeg <= 0.05) return 0.0
        val halfRad = Math.toRadians(angularSpanDeg * 0.5)
        val denom = 2.0 * tan(halfRad)
        return if (denom > 1e-6) knownHeightMeters / denom else 0.0
    }

    /**
     * Estimates physical object height (meters) at a known distance [knownDistanceMeters]
     * subtending [angularSpanDeg] vertically in the camera view.
     */
    fun stadiaHeightMeters(
        knownDistanceMeters: Double,
        angularSpanDeg: Double
    ): Double {
        if (knownDistanceMeters <= 0.0 || angularSpanDeg <= 0.05) return 0.0
        val halfRad = Math.toRadians(angularSpanDeg * 0.5)
        return 2.0 * knownDistanceMeters * tan(halfRad)
    }

    // -------------------------------------------------------------------------
    // #8 One-Tap Smart Profiles / Presets
    // -------------------------------------------------------------------------

    /**
     * Applies a curated 1-tap [CompassProfile] preset while strictly preserving all user data
     * (custom waypoints, tracked cities, routes, parked car, language preferences, and QNH).
     */
    fun applyProfile(current: CompassSettings, profile: CompassProfile): CompassSettings {
        val base = current.copy(activeCustomProfileId = null)
        return when (profile) {
            CompassProfile.CITY_DRIVE -> base.copy(
                activeProfile = profile,
                uiVisualMode = UiVisualMode.LIGHT_WHITE,
                highContrastMode = true,
                sphereLayout = SphereLayout.MINIMAL_HORIZON,
                sphereTheme = SphereTheme.ARCTIC_M15_SKY,
                showHorizonCities = true,
                showMountainPeaks = false,
                showLandmarks = true,
                showAirports = true,
                horizonRangeKm = 300f,
                showSpeedAndEta = true,
                showAviationTape = false,
                showSunMoonPath = false,
                showStarsOverlay = false,
                showCelestialEquator = false,
                showClinometer = false,
                showMiniRadar = true,
                reticleStyle = ReticleStyle.STANDARD,
                coordinateFormat = CoordinateFormat.DECIMAL
            )
            CompassProfile.HIKING -> base.copy(
                activeProfile = profile,
                uiVisualMode = UiVisualMode.LIGHT_WHITE,
                highContrastMode = false,
                sphereLayout = SphereLayout.CLASSIC_WIREFRAME,
                sphereTheme = SphereTheme.TACTICAL_EMERALD,
                showHorizonCities = true,
                showMountainPeaks = true,
                truePeakElevation = true,
                showLandmarks = true,
                showAirports = false,
                horizonRangeKm = 600f,
                showSpeedAndEta = true,
                showAviationTape = false,
                showSunMoonPath = true,
                pathThickness = PathThickness.MEDIUM,
                showStarsOverlay = false,
                showCelestialEquator = false,
                showClinometer = true,
                showMiniRadar = true,
                showOffScreenArrows = true,
                showBaroInTelemetry = true,
                reticleStyle = ReticleStyle.TARGET_RING
            )
            CompassProfile.ASTRONOMY -> base.copy(
                activeProfile = profile,
                uiVisualMode = UiVisualMode.NIGHT_VISION_RED,
                highContrastMode = false,
                sphereLayout = SphereLayout.CELESTIAL_ASTROLABE,
                sphereTheme = SphereTheme.DEEP_SPACE_VIOLET,
                showHorizonCities = false,
                showMountainPeaks = true,
                showLandmarks = false,
                showAirports = false,
                showSunMoonPath = true,
                pathThickness = PathThickness.BOLD,
                showStarsOverlay = true,
                showCelestialEquator = true,
                showAviationTape = false,
                showClinometer = false,
                gridOpacity = 0.68f,
                reticleStyle = ReticleStyle.MINIMAL_DOT
            )
            CompassProfile.SURVEYOR -> base.copy(
                activeProfile = profile,
                uiVisualMode = UiVisualMode.LIGHT_WHITE,
                highContrastMode = true,
                sphereLayout = SphereLayout.TACTICAL_RADAR,
                sphereTheme = SphereTheme.AVIATION_AMBER,
                coordinateFormat = CoordinateFormat.UTM,
                angleUnit = AngleUnit.DEGREES_360,
                showAviationTape = true,
                reticleStyle = ReticleStyle.CROSSHAIR,
                showHorizonCities = true,
                showMountainPeaks = true,
                truePeakElevation = true,
                showLandmarks = true,
                showCelestialEquator = false,
                showClinometer = true,
                showBaroInTelemetry = true,
                showMiniRadar = true,
                horizonRangeKm = 600f
            )
        }
    }

    /**
     * Turns Smart Profiles OFF (`activeProfile = null`, `activeCustomProfileId = null`) and restores
     * clean standard defaults while preserving all user data (waypoints, tracked cities, routes,
     * parked car, field logs, custom profiles, languages, QNH, dock).
     */
    fun clearProfile(current: CompassSettings): CompassSettings {
        val defaults = CompassSettings()
        return current.copy(
            activeProfile = null,
            activeCustomProfileId = null,
            uiVisualMode = defaults.uiVisualMode,
            highContrastMode = defaults.highContrastMode,
            sphereLayout = defaults.sphereLayout,
            sphereTheme = defaults.sphereTheme,
            coordinateFormat = defaults.coordinateFormat,
            showAviationTape = defaults.showAviationTape,
            reticleStyle = defaults.reticleStyle,
            showHorizonCities = defaults.showHorizonCities,
            showMountainPeaks = defaults.showMountainPeaks,
            showLandmarks = defaults.showLandmarks,
            showAirports = defaults.showAirports,
            showRiversAndLakes = defaults.showRiversAndLakes,
            showForestsAndNature = defaults.showForestsAndNature,
            truePeakElevation = defaults.truePeakElevation,
            horizonRangeKm = defaults.horizonRangeKm,
            horizonLabelScale = defaults.horizonLabelScale,
            showSpeedAndEta = defaults.showSpeedAndEta,
            showSunMoonPath = defaults.showSunMoonPath,
            pathThickness = defaults.pathThickness,
            showStarsOverlay = defaults.showStarsOverlay,
            showCelestialEquator = defaults.showCelestialEquator,
            showClinometer = defaults.showClinometer,
            showMiniRadar = defaults.showMiniRadar,
            showOffScreenArrows = defaults.showOffScreenArrows,
            gridOpacity = defaults.gridOpacity
        )
    }
}
