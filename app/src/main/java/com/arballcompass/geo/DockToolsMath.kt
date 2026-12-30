package com.arballcompass.geo

import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.sensor.OrientationMath
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin mathematical engines for v1.6.0 Quick Dock field tools:
 * - #1 2-Point Bearing Triangulation (distant target intersection)
 * - #2 Clipboard GPS summary formatting
 * - #3 International ITU Morse SOS flash timing pattern
 * - #12 Angular Span A↔B (horizontal, vertical, 3D angle + real-world width/height estimate)
 * - #14 Parked Car / Home walking ETA formatting
 * - #16 Live Trip Computer statistics accumulator
 */
object DockToolsMath {

    private const val EARTH_RADIUS_M = 6_371_008.8

    data class TriangulationStation(
        val latitude: Double,
        val longitude: Double,
        val altitudeMeters: Double,
        val accuracyMeters: Float,
        val trueBearingDeg: Double,
        val pitchDeg: Double = 0.0
    )

    sealed class TriangulationOutcome {
        data class Success(
            val targetLatitude: Double,
            val targetLongitude: Double,
            val estimatedAltitudeMeters: Double,
            val distanceFromStation1M: Double,
            val distanceFromStation2M: Double,
            val baselineMeters: Double,
            val intersectionAngleDeg: Double,
            val isOptimalGeometry: Boolean
        ) : TriangulationOutcome()

        data class Error(val message: String) : TriangulationOutcome()
    }

    data class AngularSpanResult(
        val deltaAzimuthDeg: Double,
        val deltaElevationDeg: Double,
        val total3DAngleDeg: Double,
        val estimatedWidthMeters: Double?,
        val estimatedHeightMeters: Double?,
        val estimatedTotalSpanMeters: Double?
    )

    data class TripStatsState(
        val startTimeMs: Long = System.currentTimeMillis(),
        val totalDistanceMeters: Double = 0.0,
        val maxSpeedMps: Float = 0f,
        val minAltitudeMeters: Double? = null,
        val maxAltitudeMeters: Double? = null,
        val lastLatitude: Double? = null,
        val lastLongitude: Double? = null,
        val sampleCount: Int = 0
    ) {
        fun averageSpeedMps(nowMs: Long = System.currentTimeMillis()): Float {
            val elapsedSec = ((nowMs - startTimeMs) / 1000.0).coerceAtLeast(1.0)
            return if (totalDistanceMeters < 1.0) 0f else (totalDistanceMeters / elapsedSec).toFloat()
        }
    }

    /**
     * Standard ITU Morse SOS strobe pattern as pairs of (torchOn, durationMs):
     * S (• • •) — O (— — —) — S (• • •) — long pause.
     */
    val sosMorseSteps: List<Pair<Boolean, Long>> = listOf(
        // S: 3 short dots
        true to 180L, false to 180L,
        true to 180L, false to 180L,
        true to 180L, false to 420L,
        // O: 3 long dashes
        true to 520L, false to 180L,
        true to 520L, false to 180L,
        true to 520L, false to 420L,
        // S: 3 short dots
        true to 180L, false to 180L,
        true to 180L, false to 180L,
        true to 180L, false to 1200L
    )

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val dLat = rLat2 - rLat1
        val dLon = Math.toRadians(lon2 - lon1)
        val s1 = sin(dLat * 0.5)
        val s2 = sin(dLon * 0.5)
        val a = s1 * s1 + cos(rLat1) * cos(rLat2) * s2 * s2
        return 2.0 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    }

    fun shortestAngleDeltaDeg(fromDeg: Double, toDeg: Double): Double {
        var delta = (toDeg - fromDeg) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }

    /**
     * #1 2-Point Bearing Triangulation:
     * Intersects two True North bearing rays from two GPS positions in a local tangent plane.
     */
    fun computeTriangulation(
        station1: TriangulationStation,
        station2: TriangulationStation
    ): TriangulationOutcome {
        val meanLat = (station1.latitude + station2.latitude) * 0.5
        val meanLon = (station1.longitude + station2.longitude) * 0.5
        val cosLat = cos(Math.toRadians(meanLat)).coerceAtLeast(1e-4)

        val x1 = Math.toRadians(station1.longitude - meanLon) * cosLat * EARTH_RADIUS_M
        val y1 = Math.toRadians(station1.latitude - meanLat) * EARTH_RADIUS_M
        val x2 = Math.toRadians(station2.longitude - meanLon) * cosLat * EARTH_RADIUS_M
        val y2 = Math.toRadians(station2.latitude - meanLat) * EARTH_RADIUS_M

        val dx = x2 - x1
        val dy = y2 - y1
        val baseline = hypot(dx, dy)
        if (baseline < 2.0) {
            return TriangulationOutcome.Error("Move at least 5–20 m sideways before sighting Pos 2.")
        }

        val b1 = Math.toRadians(((station1.trueBearingDeg % 360.0) + 360.0) % 360.0)
        val b2 = Math.toRadians(((station2.trueBearingDeg % 360.0) + 360.0) % 360.0)
        val d1x = sin(b1)
        val d1y = cos(b1)
        val d2x = sin(b2)
        val d2y = cos(b2)

        val det = -d1x * d2y + d1y * d2x
        val convAngle = abs(shortestAngleDeltaDeg(station1.trueBearingDeg, station2.trueBearingDeg))
        if (abs(det) < 0.026 || convAngle < 1.5 || convAngle > 178.5) {
            return TriangulationOutcome.Error("Rays are nearly parallel (${String.format(Locale.US, "%.1f°", convAngle)}). Move sideways.")
        }

        val t1 = (-dx * d2y + dy * d2x) / det
        val t2 = (d1x * dy - d1y * dx) / det
        if (t1 <= 0.0 || t2 <= 0.0) {
            return TriangulationOutcome.Error("Rays diverge forward. Re-aim carefully at the same distant target.")
        }

        val tx = x1 + t1 * d1x
        val ty = y1 + t1 * d1y
        val targetLat = meanLat + Math.toDegrees(ty / EARTH_RADIUS_M)
        val targetLon = meanLon + Math.toDegrees(tx / (EARTH_RADIUS_M * cosLat))
        val estAlt = station2.altitudeMeters + t2 * tan(Math.toRadians(station2.pitchDeg.coerceIn(-70.0, 70.0)))

        return TriangulationOutcome.Success(
            targetLatitude = targetLat,
            targetLongitude = targetLon,
            estimatedAltitudeMeters = estAlt,
            distanceFromStation1M = t1,
            distanceFromStation2M = t2,
            baselineMeters = baseline,
            intersectionAngleDeg = convAngle,
            isOptimalGeometry = convAngle in 25.0..155.0
        )
    }

    /**
     * #12 Angular Span A↔B:
     * Computes exact horizontal ΔAz, vertical ΔElev, and 3D spherical angle between two aim directions,
     * plus optional real-world linear width/height/span when a target distance is supplied.
     */
    fun computeAngularSpan(
        azADeg: Double,
        pitchADeg: Double,
        azBDeg: Double,
        pitchBDeg: Double,
        referenceDistanceMeters: Double? = null
    ): AngularSpanResult {
        val dAz = abs(shortestAngleDeltaDeg(azADeg, azBDeg))
        val dEl = abs(pitchBDeg - pitchADeg)

        val aAz = Math.toRadians(azADeg)
        val aEl = Math.toRadians(pitchADeg)
        val bAz = Math.toRadians(azBDeg)
        val bEl = Math.toRadians(pitchBDeg)

        val ax = sin(aAz) * cos(aEl)
        val ay = sin(aEl)
        val az = cos(aAz) * cos(aEl)

        val bx = sin(bAz) * cos(bEl)
        val by = sin(bEl)
        val bz = cos(bAz) * cos(bEl)

        val dot = (ax * bx + ay * by + az * bz).coerceIn(-1.0, 1.0)
        val total3D = Math.toDegrees(acos(dot))

        val dist = referenceDistanceMeters?.takeIf { it > 0.1 }
        val width = dist?.let { 2.0 * it * tan(Math.toRadians(dAz.coerceAtMost(170.0) * 0.5)) }
        val height = dist?.let { 2.0 * it * tan(Math.toRadians(dEl.coerceAtMost(170.0) * 0.5)) }
        val span = dist?.let { 2.0 * it * tan(Math.toRadians(total3D.coerceAtMost(170.0) * 0.5)) }

        return AngularSpanResult(
            deltaAzimuthDeg = dAz,
            deltaElevationDeg = dEl,
            total3DAngleDeg = total3D,
            estimatedWidthMeters = width,
            estimatedHeightMeters = height,
            estimatedTotalSpanMeters = span
        )
    }

    /**
     * #16 Trip Computer accumulator with GPS jitter filtering.
     */
    fun updateTripStats(current: TripStatsState, loc: LocationInfo): TripStatsState {
        if (!loc.hasFix) return current
        val prevLat = current.lastLatitude
        val prevLon = current.lastLongitude

        var addedDist = 0.0
        var nextLat = prevLat
        var nextLon = prevLon

        if (prevLat == null || prevLon == null) {
            nextLat = loc.latitude
            nextLon = loc.longitude
        } else if (loc.horizontalAccuracyMeters <= 60f) {
            val step = haversineMeters(prevLat, prevLon, loc.latitude, loc.longitude)
            // Ignore stationary GPS jitter (< 2.0m) or implausible single-tick jumps (> 500m)
            if (step in 2.0..500.0) {
                addedDist = step
                nextLat = loc.latitude
                nextLon = loc.longitude
            }
        }

        val alt = loc.altitudeMeters
        val nextMinAlt = current.minAltitudeMeters?.let { minOf(it, alt) } ?: alt
        val nextMaxAlt = current.maxAltitudeMeters?.let { maxOf(it, alt) } ?: alt
        val nextMaxSpeed = maxOf(current.maxSpeedMps, loc.speedMps)

        return current.copy(
            totalDistanceMeters = current.totalDistanceMeters + addedDist,
            maxSpeedMps = nextMaxSpeed,
            minAltitudeMeters = nextMinAlt,
            maxAltitudeMeters = nextMaxAlt,
            lastLatitude = nextLat,
            lastLongitude = nextLon,
            sampleCount = current.sampleCount + 1
        )
    }

    /**
     * #14 Walking ETA estimator (~5 km/h = 1.39 m/s) for returning to Parked Car / Home.
     */
    fun formatWalkingEta(distanceMeters: Double): String {
        val walkSpeedMps = 1.39
        val minutes = ((distanceMeters / walkSpeedMps) / 60.0).toInt().coerceAtLeast(1)
        return when {
            distanceMeters < 20.0 -> "< 1 min walk"
            minutes < 60 -> "$minutes min walk"
            else -> "${minutes / 60}h ${minutes % 60}m walk"
        }
    }

    /**
     * #2 Instant Clipboard GPS summary text with Google Maps link.
     */
    fun formatClipboardGpsText(uiState: CompassUiState, settings: CompassSettings): String {
        val loc = uiState.location
        val headingStr = GeoMath.formatHeading(uiState.displayAzimuthDeg, settings.angleUnit)
        val altStr = OrientationMath.formatAltitude(loc.altitudeMeters, settings.altitudeUnit)
        if (!loc.hasFix) {
            return "AR Ball Compass\nHeading: $headingStr ${uiState.cardinalDirection} (${uiState.effectiveNorthMode.displayName})"
        }
        val coords = String.format(Locale.US, "%.6f, %.6f", loc.latitude, loc.longitude)
        val urlCoords = String.format(Locale.US, "%.6f,%.6f", loc.latitude, loc.longitude)
        return buildString {
            appendLine("AR Ball Compass Location")
            appendLine("Coordinates: $coords")
            if (settings.coordinateFormat == com.arballcompass.model.CoordinateFormat.UTM ||
                settings.coordinateFormat == com.arballcompass.model.CoordinateFormat.MGRS ||
                settings.coordinateFormat == com.arballcompass.model.CoordinateFormat.PLUS_CODE
            ) {
                appendLine(ProCoordinatesMath.formatSingleLine(loc.latitude, loc.longitude, settings.coordinateFormat))
            }
            appendLine("Altitude: $altStr | Heading: $headingStr ${uiState.cardinalDirection}")
            append("Map: https://maps.google.com/?q=$urlCoords")
        }
    }

    fun formatCompactDistance(meters: Double, unit: DistanceUnit): String {
        return GeoMath.formatDistance(meters / 1000.0, unit)
    }

    fun formatDuration(elapsedMs: Long): String {
        val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}
