package com.arballcompass.geo

import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QiblaReference
import kotlin.math.abs

/**
 * Pure-Kotlin mathematical engines for AR Ball Compass v1.9.0 Visual Quick Dock Tools:
 * - #3 Live Multi-Target Dashboard (sorted by distance with live relative bearing arrows)
 * - #6 Live Elevation & Speed Telemetry History Analyzer
 * - #7 Peaks Skyline Elevation & Distance Profile Builder
 */
object V190ToolsMath {

    // -------------------------------------------------------------------------
    // #3 Live Multi-Target Dashboard
    // -------------------------------------------------------------------------

    data class TargetBoardItem(
        val id: String,
        val city: CityLocation,
        val kind: MarkerKind,
        val trueBearingDeg: Float,
        val relativeTurnDeg: Float,
        val distanceKm: Double,
        val isPrimaryTracked: Boolean
    )

    fun buildTargetBoard(
        location: LocationInfo,
        cameraTrueAzimuthDeg: Float,
        settings: CompassSettings
    ): List<TargetBoardItem> {
        if (!location.hasFix) return emptyList()
        val items = mutableListOf<TargetBoardItem>()
        val seenKeys = HashSet<String>()

        fun addItem(id: String, city: CityLocation, kind: MarkerKind, isPrimary: Boolean) {
            val key = "${kind.name}:${city.name.lowercase()}"
            if (!seenKeys.add(key)) return
            val brg = GeoMath.initialBearingDeg(location.latitude, location.longitude, city.latitude, city.longitude)
            val dist = GeoMath.distanceKm(location.latitude, location.longitude, city.latitude, city.longitude)
            val rel = GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, brg)
            items.add(
                TargetBoardItem(
                    id = id,
                    city = city,
                    kind = kind,
                    trueBearingDeg = brg,
                    relativeTurnDeg = rel,
                    distanceKm = dist,
                    isPrimaryTracked = isPrimary
                )
            )
        }

        settings.trackedCities.forEachIndexed { idx, city ->
            addItem("tracked_$idx", city, MarkerKind.TRACKED_CITY, isPrimary = idx == 0)
        }
        settings.parkedCarLocation?.let { car ->
            addItem("parked_car", car, MarkerKind.CUSTOM_WAYPOINT, isPrimary = false)
        }
        settings.routeStops.getOrNull(settings.activeRouteStopIndex)?.let { stop ->
            addItem(
                "route_${stop.id}",
                CityLocation(stop.name, "Route", stop.latitude, stop.longitude, arabicName = stop.arabicName),
                MarkerKind.ACTIVE_ROUTE_STOP,
                isPrimary = false
            )
        }
        settings.customWaypoints.forEach { wp ->
            addItem(
                "wp_${wp.id}",
                CityLocation(wp.name, wp.category.displayName, wp.latitude, wp.longitude),
                MarkerKind.CUSTOM_WAYPOINT,
                isPrimary = false
            )
        }
        addItem("qibla", QiblaReference.kaabaLocation, MarkerKind.QIBLA, isPrimary = false)

        return items.sortedBy { it.distanceKm }
    }

    // -------------------------------------------------------------------------
    // #6 Live Elevation & Speed Telemetry History
    // -------------------------------------------------------------------------

    data class TelemetryPoint(
        val timestampMs: Long,
        val altitudeMeters: Double,
        val speedMps: Float,
        val baroAltitudeMeters: Double? = null
    )

    data class TelemetrySummary(
        val minAltMeters: Double,
        val maxAltMeters: Double,
        val elevationGainMeters: Double,
        val elevationLossMeters: Double,
        val maxSpeedMps: Float,
        val avgSpeedMps: Float
    )

    fun summarizeTelemetry(points: List<TelemetryPoint>): TelemetrySummary {
        if (points.isEmpty()) {
            return TelemetrySummary(0.0, 0.0, 0.0, 0.0, 0f, 0f)
        }
        var minAlt = points.first().altitudeMeters
        var maxAlt = minAlt
        var gain = 0.0
        var loss = 0.0
        var maxSpd = 0f
        var sumSpd = 0.0

        for (i in points.indices) {
            val p = points[i]
            if (p.altitudeMeters < minAlt) minAlt = p.altitudeMeters
            if (p.altitudeMeters > maxAlt) maxAlt = p.altitudeMeters
            if (p.speedMps > maxSpd) maxSpd = p.speedMps
            sumSpd += p.speedMps
            if (i > 0) {
                val delta = p.altitudeMeters - points[i - 1].altitudeMeters
                // Filter GPS vertical noise (< 1.5m jitter)
                if (delta >= 1.5) gain += delta
                else if (delta <= -1.5) loss += abs(delta)
            }
        }
        return TelemetrySummary(
            minAltMeters = minAlt,
            maxAltMeters = maxAlt,
            elevationGainMeters = gain,
            elevationLossMeters = loss,
            maxSpeedMps = maxSpd,
            avgSpeedMps = (sumSpd / points.size).toFloat()
        )
    }

    // -------------------------------------------------------------------------
    // #7 Peaks Skyline & Relief Profile
    // -------------------------------------------------------------------------

    data class PeakSkylineEntry(
        val peak: CityLocation,
        val elevationMeters: Int,
        val distanceKm: Double,
        val trueBearingDeg: Float,
        val elevationAngleDeg: Float
    )

    fun buildPeaksSkyline(
        userLat: Double,
        userLon: Double,
        observerAltitudeMeters: Double,
        peaks: List<CityLocation>,
        maxRangeKm: Double,
        sortByElevationDesc: Boolean = true
    ): List<PeakSkylineEntry> {
        val list = peaks.mapNotNull { peak ->
            val elev = peak.elevationMeters ?: return@mapNotNull null
            val dist = GeoMath.distanceKm(userLat, userLon, peak.latitude, peak.longitude)
            if (dist > maxRangeKm) return@mapNotNull null
            val brg = GeoMath.initialBearingDeg(userLat, userLon, peak.latitude, peak.longitude)
            val elevAngle = GeoMath.computeTrueElevationAngleDeg(observerAltitudeMeters, elev.toDouble(), dist)
            PeakSkylineEntry(
                peak = peak,
                elevationMeters = elev,
                distanceKm = dist,
                trueBearingDeg = brg,
                elevationAngleDeg = elevAngle
            )
        }
        return if (sortByElevationDesc) {
            list.sortedByDescending { it.elevationMeters }
        } else {
            list.sortedBy { it.distanceKm }
        }
    }
}
