package com.arballcompass.geo

import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CustomProfile
import com.arballcompass.model.FieldLogEntry
import com.arballcompass.model.QuickTool
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin v2.0.0 mathematical & utility engine:
 * - #2 Bearing + Distance Forward Geodesic Projection
 * - #3 Field Measurement Log CSV Exporter (RFC-4180)
 * - #5 Custom Smart Profiles capture & apply
 * - #7 Pinned Quick Dock priority reordering
 * - #8 Proximity Geofence alert evaluator
 * - #10 Geometric & Optical Horizon Distance + Dip of Horizon + Celestial Equator 3D great circle
 */
object V200ProMath {

    private const val EARTH_RADIUS_M = 6_371_008.8

    data class ProjectedPoint(
        val latitude: Double,
        val longitude: Double,
        val initialBearingDeg: Double,
        val distanceMeters: Double
    )

    data class HorizonMetrics(
        val altitudeMeters: Double,
        val geometricDistanceKm: Double,
        val opticalDistanceKm: Double,
        val dipAngleDeg: Double
    )

    data class SkyArcPoint(
        val azimuthDeg: Float,
        val altitudeDeg: Float
    )

    data class ProximityTarget(
        val id: String,
        val name: String,
        val latitude: Double,
        val longitude: Double
    )

    data class ProximityHit(
        val target: ProximityTarget,
        val distanceMeters: Double
    )

    /**
     * #2 Forward geodesic projection on a mean WGS84 sphere:
     * Given origin (latDeg, lonDeg), true bearing [0..360°], and distance in meters,
     * returns the exact destination latitude and longitude.
     */
    fun projectDestination(
        originLatDeg: Double,
        originLonDeg: Double,
        bearingDeg: Double,
        distanceMeters: Double
    ): ProjectedPoint {
        val safeDist = distanceMeters.coerceAtLeast(0.0)
        val normBearing = ((bearingDeg % 360.0) + 360.0) % 360.0
        if (safeDist == 0.0) {
            return ProjectedPoint(originLatDeg, originLonDeg, normBearing, 0.0)
        }
        val phi1 = Math.toRadians(originLatDeg.coerceIn(-90.0, 90.0))
        val lambda1 = Math.toRadians(originLonDeg)
        val theta = Math.toRadians(normBearing)
        val delta = safeDist / EARTH_RADIUS_M

        val sinPhi1 = sin(phi1)
        val cosPhi1 = cos(phi1)
        val sinDelta = sin(delta)
        val cosDelta = cos(delta)

        val sinPhi2 = (sinPhi1 * cosDelta + cosPhi1 * sinDelta * cos(theta)).coerceIn(-1.0, 1.0)
        val phi2 = asin(sinPhi2)
        val y = sin(theta) * sinDelta * cosPhi1
        val x = cosDelta - sinPhi1 * sinPhi2
        val lambda2 = lambda1 + atan2(y, x)

        var lonDeg = Math.toDegrees(lambda2)
        // Normalize longitude to [-180, 180]
        lonDeg = ((lonDeg + 540.0) % 360.0) - 180.0
        return ProjectedPoint(
            latitude = Math.toDegrees(phi2).coerceIn(-90.0, 90.0),
            longitude = lonDeg,
            initialBearingDeg = normBearing,
            distanceMeters = safeDist
        )
    }

    /**
     * #3 RFC-4180 CSV exporter for Field Measurement Log entries.
     */
    fun exportFieldLogCsv(entries: List<FieldLogEntry>): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder(entries.size * 120 + 128)
        sb.appendLine("timestamp_utc,title,latitude,longitude,altitude_m,heading_deg,pitch_deg,roll_deg,pressure_hpa,note")
        for (e in entries) {
            val ts = iso.format(Date(e.timestampMs))
            val lat = String.format(Locale.US, "%.6f", e.latitude)
            val lon = String.format(Locale.US, "%.6f", e.longitude)
            val alt = String.format(Locale.US, "%.1f", e.altitudeMeters)
            val hdg = String.format(Locale.US, "%.1f", e.headingDeg)
            val pitch = String.format(Locale.US, "%.1f", e.pitchDeg)
            val roll = String.format(Locale.US, "%.1f", e.rollDeg)
            val press = e.pressureHpa?.let { String.format(Locale.US, "%.2f", it) } ?: ""
            sb.appendLine(
                "$ts,${csvEscape(e.title)},$lat,$lon,$alt,$hdg,$pitch,$roll,$press,${csvEscape(e.note)}"
            )
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    /**
     * #5 Capture current visual & horizon preferences into a named Custom Smart Profile.
     */
    fun captureCustomProfile(
        name: String,
        settings: CompassSettings,
        id: String = UUID.randomUUID().toString()
    ): CustomProfile = CustomProfile(
        id = id,
        name = name.trim().take(28).ifBlank { "Custom Profile" },
        uiVisualMode = settings.uiVisualMode,
        highContrastMode = settings.highContrastMode,
        sphereLayout = settings.sphereLayout,
        sphereTheme = settings.sphereTheme,
        coordinateFormat = settings.coordinateFormat,
        showHorizonCities = settings.showHorizonCities,
        showMountainPeaks = settings.showMountainPeaks,
        showLandmarks = settings.showLandmarks,
        showAirports = settings.showAirports,
        showRiversAndLakes = settings.showRiversAndLakes,
        showForestsAndNature = settings.showForestsAndNature,
        showSunMoonPath = settings.showSunMoonPath,
        showStarsOverlay = settings.showStarsOverlay,
        showAviationTape = settings.showAviationTape,
        showClinometer = settings.showClinometer,
        showMiniRadar = settings.showMiniRadar,
        showBaroInTelemetry = settings.showBaroInTelemetry,
        horizonRangeKm = settings.horizonRangeKm,
        horizonLabelScale = settings.horizonLabelScale,
        showCelestialEquator = settings.showCelestialEquator
    )

    /**
     * #5 Apply a saved Custom Smart Profile while preserving all user data (waypoints, cities, logs, languages, dock).
     */
    fun applyCustomProfile(current: CompassSettings, profile: CustomProfile): CompassSettings = current.copy(
        activeProfile = null,
        activeCustomProfileId = profile.id,
        uiVisualMode = profile.uiVisualMode,
        highContrastMode = profile.highContrastMode,
        sphereLayout = profile.sphereLayout,
        sphereTheme = profile.sphereTheme,
        coordinateFormat = profile.coordinateFormat,
        showHorizonCities = profile.showHorizonCities,
        showMountainPeaks = profile.showMountainPeaks,
        showLandmarks = profile.showLandmarks,
        showAirports = profile.showAirports,
        showRiversAndLakes = profile.showRiversAndLakes,
        showForestsAndNature = profile.showForestsAndNature,
        showSunMoonPath = profile.showSunMoonPath,
        showStarsOverlay = profile.showStarsOverlay,
        showAviationTape = profile.showAviationTape,
        showClinometer = profile.showClinometer,
        showMiniRadar = profile.showMiniRadar,
        showBaroInTelemetry = profile.showBaroInTelemetry,
        horizonRangeKm = profile.horizonRangeKm,
        horizonLabelScale = profile.horizonLabelScale,
        showCelestialEquator = profile.showCelestialEquator
    )

    /**
     * #7 Move a pinned Quick Dock tool earlier (-1) or later (+1) in display order.
     */
    fun movePinnedTool(
        pinned: Set<QuickTool>,
        tool: QuickTool,
        delta: Int
    ): LinkedHashSet<QuickTool> {
        val list = pinned.toMutableList()
        val idx = list.indexOf(tool)
        if (idx < 0) return LinkedHashSet(list)
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return LinkedHashSet(list)
        list.removeAt(idx)
        list.add(target, tool)
        return LinkedHashSet(list)
    }

    /**
     * #8 Evaluate which targets are currently inside [radiusMeters] and have not yet been alerted.
     */
    fun evaluateProximityAlerts(
        userLat: Double,
        userLon: Double,
        targets: List<ProximityTarget>,
        radiusMeters: Int,
        alreadyAlertedIds: Set<String>
    ): List<ProximityHit> {
        val thresholdM = radiusMeters.coerceAtLeast(10).toDouble()
        val hits = mutableListOf<ProximityHit>()
        for (t in targets) {
            if (t.id in alreadyAlertedIds) continue
            val distMeters = GeoMath.distanceKm(userLat, userLon, t.latitude, t.longitude) * 1000.0
            if (distMeters <= thresholdM) {
                hits.add(ProximityHit(t, distMeters))
            }
        }
        return hits.sortedBy { it.distanceMeters }
    }

    /**
     * #10 Compute true geometric horizon distance, standard atmospheric-refraction optical horizon distance,
     * and dip of the horizon angle from observer altitude in meters (clamped >= 1.7m eye height).
     */
    fun computeHorizonMetrics(altitudeMeters: Double): HorizonMetrics {
        val h = altitudeMeters.coerceAtLeast(1.7)
        val geomKm = 3.5698 * sqrt(h)
        val opticalKm = 3.838 * sqrt(h) // standard k = 0.13 terrestrial refraction
        val dipDeg = 0.0293 * sqrt(h)
        return HorizonMetrics(
            altitudeMeters = h,
            geometricDistanceKm = geomKm,
            opticalDistanceKm = opticalKm,
            dipAngleDeg = dipDeg
        )
    }

    /**
     * #10 Compute 3D horizontal-coordinate points (True Azimuth, Altitude) along the Celestial Equator (dec = 0°)
     * for an observer at [latitudeDeg].
     * Always intersects the horizon at due East (90°) and due West (270°), peaking at altitude (90° - |lat|) due S/N.
     */
    fun computeCelestialEquatorArc(latitudeDeg: Double, steps: Int = 144): List<SkyArcPoint> {
        val phi = Math.toRadians(latitudeDeg.coerceIn(-89.9, 89.9))
        val sinPhi = sin(phi)
        val cosPhi = cos(phi)
        val n = steps.coerceAtLeast(24)
        val out = ArrayList<SkyArcPoint>(n + 1)
        for (i in 0..n) {
            val ha = (i.toDouble() / n.toDouble()) * 2.0 * PI
            val cosH = cos(ha)
            val sinH = sin(ha)
            val sinAlt = (cosPhi * cosH).coerceIn(-1.0, 1.0)
            val altDeg = Math.toDegrees(asin(sinAlt)).toFloat()
            val northComp = -sinPhi * cosH
            val eastComp = -sinH
            var azDeg = Math.toDegrees(atan2(eastComp, northComp)).toFloat()
            if (azDeg < 0f) azDeg += 360f
            out.add(SkyArcPoint(azimuthDeg = azDeg, altitudeDeg = altDeg))
        }
        return out
    }
}
