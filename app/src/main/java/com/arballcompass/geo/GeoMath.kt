package com.arballcompass.geo

import com.arballcompass.model.CityLocation
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QiblaReference
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Spherical geodesy & field-measurement utilities:
 * - Haversine great-circle distance & True North initial bearing
 * - Signed azimuth delta for off-screen target arrows & haptic lock-on
 * - Unified visible markers resolver (Qibla, Custom Waypoints, Tracked Cities, Horizon Cities & Peaks)
 * - Clinometer slope grade (%) and object height estimation
 */
object GeoMath {

    private const val EARTH_RADIUS_KM = 6371.0088

    fun distanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dPhi = Math.toRadians(lat2 - lat1)
        val dLambda = Math.toRadians(lon2 - lon1)

        val sinHalfLat = sin(dPhi / 2.0)
        val sinHalfLon = sin(dLambda / 2.0)
        val a = sinHalfLat * sinHalfLat +
            cos(phi1) * cos(phi2) * sinHalfLon * sinHalfLon
        val c = 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    fun initialBearingDeg(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)

        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val bearing = Math.toDegrees(atan2(y, x)).toFloat()
        return OrientationMath.normalizeDegrees(bearing)
    }

    /**
     * Shortest angular separation between two azimuths in degrees (0..180).
     */
    fun angularDiffDeg(a: Float, b: Float): Float {
        return abs(signedAzimuthDiffDeg(a, b))
    }

    /**
     * Signed shortest rotation in degrees (-180..+180) from [fromAzDeg] to [toAzDeg].
     * Positive = turn RIGHT (clockwise); Negative = turn LEFT (counter-clockwise).
     */
    fun signedAzimuthDiffDeg(fromAzDeg: Float, toAzDeg: Float): Float {
        var diff = OrientationMath.normalizeDegrees(toAzDeg) - OrientationMath.normalizeDegrees(fromAzDeg)
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    /**
     * Computes all visible 3D horizon markers with automatic anti-overlap elevation tiering:
     * 1. Qibla (when enabled) — emerald-gold straight sight-line
     * 2. Custom Waypoints (always visible regardless of range) — indigo straight sight-line
     * 3. Tracked Target Cities (always visible regardless of range) — coral straight sight-line
     * 4. Horizon Cities & Mountain Peaks within [horizonRangeKm]
     */
    fun computeVisibleCityMarkers(
        userLat: Double,
        userLon: Double,
        allCities: List<CityLocation>,
        trackedCities: List<CityLocation>,
        showHorizonCities: Boolean,
        horizonRangeKm: Double,
        maxHorizonCities: Int = 56,
        qiblaModeEnabled: Boolean = false,
        customWaypoints: List<CustomWaypoint> = emptyList(),
        showMountainPeaks: Boolean = false,
        peaks: List<CityLocation> = emptyList()
    ): List<ResolvedCityMarker> {
        val trackedKeys = trackedCities.map { it.name.lowercase(Locale.US) }.toSet()

        val priorityTargets = mutableListOf<ResolvedCityMarker>()

        if (qiblaModeEnabled) {
            priorityTargets.add(
                ResolvedCityMarker(
                    city = QiblaReference.kaabaLocation,
                    trueBearingDeg = initialBearingDeg(
                        userLat,
                        userLon,
                        QiblaReference.KAABA_LATITUDE,
                        QiblaReference.KAABA_LONGITUDE
                    ),
                    distanceKm = distanceKm(
                        userLat,
                        userLon,
                        QiblaReference.KAABA_LATITUDE,
                        QiblaReference.KAABA_LONGITUDE
                    ),
                    isTrackedTarget = true,
                    kind = MarkerKind.QIBLA
                )
            )
        }

        for (wp in customWaypoints) {
            priorityTargets.add(
                ResolvedCityMarker(
                    city = CityLocation(
                        name = wp.name,
                        country = "Waypoint",
                        latitude = wp.latitude,
                        longitude = wp.longitude
                    ),
                    trueBearingDeg = initialBearingDeg(userLat, userLon, wp.latitude, wp.longitude),
                    distanceKm = distanceKm(userLat, userLon, wp.latitude, wp.longitude),
                    isTrackedTarget = true,
                    kind = MarkerKind.CUSTOM_WAYPOINT
                )
            )
        }

        val trackedResolved = trackedCities.map { city ->
            ResolvedCityMarker(
                city = city,
                trueBearingDeg = initialBearingDeg(userLat, userLon, city.latitude, city.longitude),
                distanceKm = distanceKm(userLat, userLon, city.latitude, city.longitude),
                isTrackedTarget = true,
                kind = MarkerKind.TRACKED_CITY
            )
        }.sortedBy { it.distanceKm }
        priorityTargets.addAll(trackedResolved)

        val horizonCandidates = mutableListOf<ResolvedCityMarker>()

        if (showHorizonCities) {
            allCities.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { city ->
                    ResolvedCityMarker(
                        city = city,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, city.latitude, city.longitude),
                        distanceKm = distanceKm(userLat, userLon, city.latitude, city.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_CITY
                    )
                }
                .filter { it.distanceKm in 2.0..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        if (showMountainPeaks && peaks.isNotEmpty()) {
            peaks.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { peak ->
                    ResolvedCityMarker(
                        city = peak,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, peak.latitude, peak.longitude),
                        distanceKm = distanceKm(userLat, userLon, peak.latitude, peak.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_PEAK
                    )
                }
                .filter { it.distanceKm in 1.0..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        val horizonResolved = horizonCandidates
            .sortedBy { it.distanceKm }
            .take(maxHorizonCities)

        val result = mutableListOf<ResolvedCityMarker>()
        val placedTiers = mutableListOf<Pair<Float, Int>>()
        val targetElevationTiers = floatArrayOf(7.2f, 12.2f, 17.2f, 22.2f, 27.0f)
        val horizonElevationTiers = floatArrayOf(4.6f, 9.4f, 14.2f, 19.0f, 23.8f)

        for (marker in priorityTargets) {
            val tier = pickAvailableTier(marker.trueBearingDeg, placedTiers, minSeparationDeg = 11f, maxTiers = targetElevationTiers.size)
            placedTiers.add(marker.trueBearingDeg to tier)
            result.add(marker.copy(elevationDeg = targetElevationTiers[tier]))
        }

        for (marker in horizonResolved) {
            val tier = pickAvailableTier(marker.trueBearingDeg, placedTiers, minSeparationDeg = 9.5f, maxTiers = horizonElevationTiers.size)
            placedTiers.add(marker.trueBearingDeg to tier)
            result.add(marker.copy(elevationDeg = horizonElevationTiers[tier]))
        }

        return result
    }

    private fun pickAvailableTier(
        azimuthDeg: Float,
        placed: List<Pair<Float, Int>>,
        minSeparationDeg: Float,
        maxTiers: Int
    ): Int {
        for (tier in 0 until maxTiers) {
            val conflict = placed.any { (otherAz, otherTier) ->
                otherTier == tier && angularDiffDeg(azimuthDeg, otherAz) < minSeparationDeg
            }
            if (!conflict) return tier
        }
        return maxTiers - 1
    }

    fun formatDistance(distanceKm: Double, unit: DistanceUnit): String {
        return when (unit) {
            DistanceUnit.KILOMETERS -> {
                when {
                    distanceKm < 1.0 -> String.format(Locale.US, "%d m", (distanceKm * 1000.0).roundToInt())
                    distanceKm < 10.0 -> String.format(Locale.US, "%.1f km", distanceKm)
                    distanceKm < 1000.0 -> String.format(Locale.US, "%.0f km", distanceKm)
                    else -> String.format(Locale.US, "%,.0f km", distanceKm)
                }
            }
            DistanceUnit.MILES -> {
                val miles = distanceKm * 0.621371
                when {
                    miles < 0.2 -> String.format(Locale.US, "%d ft", (distanceKm * 3280.84).roundToInt())
                    miles < 10.0 -> String.format(Locale.US, "%.1f mi", miles)
                    miles < 1000.0 -> String.format(Locale.US, "%.0f mi", miles)
                    else -> String.format(Locale.US, "%,.0f mi", miles)
                }
            }
        }
    }

    /**
     * Road/terrain slope grade percentage from pitch angle (clamped at ±85° to avoid infinity).
     */
    fun slopeGradePercent(pitchDeg: Float): Float {
        val clamped = pitchDeg.coerceIn(-85f, 85f)
        return (tan(Math.toRadians(clamped.toDouble())) * 100.0).toFloat()
    }

    /**
     * Estimates height delta (meters) of an object at horizontal [distanceMeters] given camera pitch angle.
     */
    fun estimateObjectHeightMeters(distanceMeters: Double, pitchDeg: Float): Double {
        val clamped = pitchDeg.coerceIn(-85f, 85f)
        return distanceMeters * tan(Math.toRadians(clamped.toDouble()))
    }
}
