package com.arballcompass.geo

import com.arballcompass.model.AppLanguage
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.RouteStop
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Pure-Kotlin navigation engines for v1.5.0:
 * - #4 Speedometer & Live ETA
 * - #5 Multi-Stop Route Progress & Auto-Advance
 * - #7 Web Mercator / OpenStreetMap Slippy Tile Math for Interactive Map Picker
 * - #9 Sonar Bearing Tempo & Bilingual Voice Guidance Utterance Builder
 */
object NavigationExtrasMath {

    data class RouteProgress(
        val activeStop: RouteStop,
        val activeIndex: Int,
        val totalStops: Int,
        val legDistanceKm: Double,
        val legBearingDeg: Float,
        val totalRemainingKm: Double,
        val arrivedAtCurrentStop: Boolean,
        val hasNextStop: Boolean
    )

    // --- #4 Speedometer & Live ETA ---

    fun formatSpeed(speedMps: Float, distanceUnit: DistanceUnit): String {
        val safe = speedMps.coerceAtLeast(0f)
        return when (distanceUnit) {
            DistanceUnit.KILOMETERS -> String.format(Locale.US, "%.1f km/h", safe * 3.6f)
            DistanceUnit.MILES -> String.format(Locale.US, "%.1f mph", safe * 2.23694f)
            DistanceUnit.NAUTICAL_MILES -> String.format(Locale.US, "%.1f kn", safe * 1.94384f)
        }
    }

    /**
     * Computes estimated time of arrival in minutes, or null when stationary (< 0.4 m/s).
     */
    fun computeEtaMinutes(distanceKm: Double, speedMps: Float): Double? {
        if (speedMps < 0.4f || distanceKm <= 0.0) return null
        val distanceMeters = distanceKm * 1000.0
        val seconds = distanceMeters / speedMps.toDouble()
        return seconds / 60.0
    }

    fun formatEta(etaMinutes: Double?): String {
        if (etaMinutes == null || !etaMinutes.isFinite()) return "--"
        val totalMin = etaMinutes.roundToInt().coerceAtLeast(1)
        if (totalMin < 60) return "${totalMin}m"
        val hours = totalMin / 60
        val mins = totalMin % 60
        return if (hours >= 48) {
            val days = hours / 24
            "${days}d ${hours % 24}h"
        } else if (mins == 0) {
            "${hours}h"
        } else {
            "${hours}h ${mins}m"
        }
    }

    // --- #5 Multi-Stop Route Sequence ---

    fun evaluateRouteProgress(
        userLat: Double,
        userLon: Double,
        stops: List<RouteStop>,
        activeIndex: Int,
        arrivalRadiusMeters: Int = 35
    ): RouteProgress? {
        if (stops.isEmpty()) return null
        val clampedIdx = activeIndex.coerceIn(0, stops.lastIndex)
        val current = stops[clampedIdx]
        val legDistKm = GeoMath.distanceKm(userLat, userLon, current.latitude, current.longitude)
        val legBearing = GeoMath.initialBearingDeg(userLat, userLon, current.latitude, current.longitude)

        var totalRem = legDistKm
        for (i in clampedIdx until stops.lastIndex) {
            val a = stops[i]
            val b = stops[i + 1]
            totalRem += GeoMath.distanceKm(a.latitude, a.longitude, b.latitude, b.longitude)
        }

        val arrived = (legDistKm * 1000.0) <= arrivalRadiusMeters.coerceAtLeast(10)
        return RouteProgress(
            activeStop = current,
            activeIndex = clampedIdx,
            totalStops = stops.size,
            legDistanceKm = legDistKm,
            legBearingDeg = legBearing,
            totalRemainingKm = totalRem,
            arrivedAtCurrentStop = arrived,
            hasNextStop = clampedIdx < stops.lastIndex
        )
    }

    // --- #7 OpenStreetMap Slippy Tile Math (Web Mercator EPSG:3857) ---

    fun latLonToTileXY(latDeg: Double, lonDeg: Double, zoom: Int): Pair<Double, Double> {
        val clampedLat = latDeg.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(zoom.coerceIn(2, 18))
        val x = (lonDeg + 180.0) / 360.0 * n
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
        return x to y
    }

    fun tileXYToLatLon(tileX: Double, tileY: Double, zoom: Int): Pair<Double, Double> {
        val n = 2.0.pow(zoom.coerceIn(2, 18))
        val lon = ((tileX / n * 360.0 - 180.0) + 540.0) % 360.0 - 180.0
        val latRad = atan(sinh(PI * (1.0 - 2.0 * tileY / n)))
        val lat = Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
        return lat to lon
    }

    // --- #9 Audio / Sonar Bearing Guidance ---

    /**
     * Computes the sonar beep interval in milliseconds based on absolute angular offset to target:
     * - Locked (`<= 3°`): fast crisp 220ms
     * - Close (`3°..15°`): 320ms..550ms
     * - Moderate (`15°..45°`): 550ms..1100ms
     * - Far (`> 45°`): 1400ms (or null when > 90° so it doesn't spam when facing away)
     */
    fun computeSonarIntervalMs(absAngleErrorDeg: Float): Long? {
        val err = abs(absAngleErrorDeg)
        return when {
            err <= 3f -> 240L
            err <= 15f -> (280L + ((err - 3f) / 12f * 320f).toLong())
            err <= 45f -> (600L + ((err - 15f) / 30f * 600f).toLong())
            err <= 90f -> 1450L
            else -> null
        }
    }

    fun buildVoiceGuidanceUtterance(
        headingDeg: Float,
        cardinal: String,
        targetName: String?,
        signedTargetDeltaDeg: Float?,
        targetDistanceKm: Double?,
        distanceUnit: DistanceUnit,
        appLang: AppLanguage
    ): String {
        val hInt = headingDeg.roundToInt() % 360
        if (targetName == null || signedTargetDeltaDeg == null) {
            return if (appLang == AppLanguage.ARABIC) {
                "الاتجاه $hInt درجة."
            } else {
                "Heading $hInt degrees $cardinal."
            }
        }
        val distStr = targetDistanceKm?.let { GeoMath.formatDistance(it, distanceUnit) }.orEmpty()
        val absDelta = abs(signedTargetDeltaDeg).roundToInt()
        return if (appLang == AppLanguage.ARABIC) {
            val steer = when {
                absDelta <= 4 -> "أمامك مباشرة"
                signedTargetDeltaDeg > 0f -> "$absDelta درجة يميناً"
                else -> "$absDelta درجة يساراً"
            }
            "الاتجاه $hInt درجة. $targetName، المسافة $distStr، $steer."
        } else {
            val steer = when {
                absDelta <= 4 -> "dead ahead"
                signedTargetDeltaDeg > 0f -> "$absDelta degrees right"
                else -> "$absDelta degrees left"
            }
            "Heading $hInt degrees. $targetName, $distStr, $steer."
        }
    }
}
