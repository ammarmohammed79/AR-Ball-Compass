package com.arballcompass.geo

import com.arballcompass.model.CityLocation
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Spherical geodesy calculations for great-circle distance, True North initial bearing,
 * horizon city filtering, and elevation de-cluttering so labels never collide on the horizon.
 */
object GeoMath {

    private const val EARTH_RADIUS_KM = 6371.0088

    /**
     * Haversine great-circle distance between two WGS-84 coordinates in kilometers.
     */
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

    /**
     * Initial great-circle bearing (azimuth in degrees clockwise from True North, 0..360)
     * from (lat1, lon1) toward (lat2, lon2).
     */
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
        val diff = abs(OrientationMath.normalizeDegrees(a) - OrientationMath.normalizeDegrees(b))
        return if (diff > 180f) 360f - diff else diff
    }

    /**
     * Computes all visible city markers for the 3D horizon:
     * 1. Tracked target cities (always included regardless of horizon range, with straight sight-line)
     * 2. Horizon cities within [horizonRangeKm] (excluding cities closer than 2 km, i.e. current city)
     *
     * Applies smart elevation tier staggering when two cities sit close in bearing so
     * their labels stay crisp and legible without overlapping.
     */
    fun computeVisibleCityMarkers(
        userLat: Double,
        userLon: Double,
        allCities: List<CityLocation>,
        trackedCities: List<CityLocation>,
        showHorizonCities: Boolean,
        horizonRangeKm: Double,
        maxHorizonCities: Int = 36
    ): List<ResolvedCityMarker> {
        val trackedKeys = trackedCities.map { it.name.lowercase(Locale.US) }.toSet()

        val trackedResolved = trackedCities.map { city ->
            ResolvedCityMarker(
                city = city,
                trueBearingDeg = initialBearingDeg(userLat, userLon, city.latitude, city.longitude),
                distanceKm = distanceKm(userLat, userLon, city.latitude, city.longitude),
                isTrackedTarget = true
            )
        }.sortedBy { it.distanceKm }

        val horizonResolved = if (showHorizonCities) {
            allCities.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { city ->
                    val dist = distanceKm(userLat, userLon, city.latitude, city.longitude)
                    val bearing = initialBearingDeg(userLat, userLon, city.latitude, city.longitude)
                    ResolvedCityMarker(
                        city = city,
                        trueBearingDeg = bearing,
                        distanceKm = dist,
                        isTrackedTarget = false
                    )
                }
                .filter { it.distanceKm in 2.0..horizonRangeKm }
                .sortedBy { it.distanceKm }
                .take(maxHorizonCities)
                .toList()
        } else {
            emptyList()
        }

        // Assign non-overlapping elevation tiers (tracked cities get priority on crisp upper/mid tiers)
        val result = mutableListOf<ResolvedCityMarker>()
        val placedTiers = mutableListOf<Pair<Float, Int>>() // (azimuthDeg, tierIndex)
        val horizonElevationTiers = floatArrayOf(4.6f, 9.4f, 14.2f, 19.0f, 23.8f)
        val trackedElevationTiers = floatArrayOf(7.2f, 12.2f, 17.2f, 22.2f, 27.0f)

        for (marker in trackedResolved) {
            val tier = pickAvailableTier(marker.trueBearingDeg, placedTiers, minSeparationDeg = 11f, maxTiers = trackedElevationTiers.size)
            placedTiers.add(marker.trueBearingDeg to tier)
            result.add(marker.copy(elevationDeg = trackedElevationTiers[tier]))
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
        val value = when (unit) {
            DistanceUnit.KILOMETERS -> distanceKm
            DistanceUnit.MILES -> distanceKm * 0.621371
        }
        return when {
            value < 10.0 -> String.format(Locale.US, "%.1f %s", value, unit.symbol)
            value < 1000.0 -> String.format(Locale.US, "%.0f %s", value, unit.symbol)
            else -> String.format(Locale.US, "%,.0f %s", value, unit.symbol)
        }
    }
}
