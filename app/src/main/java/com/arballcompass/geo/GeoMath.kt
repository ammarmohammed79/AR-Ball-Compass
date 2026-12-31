package com.arballcompass.geo

import com.arballcompass.model.AngleUnit
import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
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
 * Spherical geodesy, smart anti-overlap label decluttering, true 3D peak elevation,
 * angle/distance unit formatting, and field-measurement utilities.
 */
object GeoMath {

    private const val EARTH_RADIUS_KM = 6371.0088
    private const val EARTH_RADIUS_M = 6_371_008.8
    // Effective Earth radius with standard atmospheric refraction coefficient k = 0.13
    private const val EFFECTIVE_EARTH_RADIUS_M = EARTH_RADIUS_M / (1.0 - 0.13)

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
     * Computes the true vertical elevation angle (degrees above/below astronomical horizon)
     * of a target at [targetAltMeters] seen from [observerAltMeters] at [distanceKm] away,
     * accounting for Earth curvature and standard atmospheric refraction.
     */
    fun computeTrueElevationAngleDeg(
        observerAltMeters: Double,
        targetAltMeters: Double,
        distanceKm: Double
    ): Float {
        val distMeters = (distanceKm * 1000.0).coerceAtLeast(10.0)
        val deltaH = targetAltMeters - observerAltMeters
        val curvatureDrop = (distMeters * distMeters) / (2.0 * EFFECTIVE_EARTH_RADIUS_M)
        val apparentDeltaH = deltaH - curvatureDrop
        return Math.toDegrees(atan2(apparentDeltaH, distMeters)).toFloat().coerceIn(-12f, 65f)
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
     * Converts degrees (0..360) to NATO Mils (0..6400).
     */
    fun degreesToNatoMils(deg: Float): Int {
        val norm = OrientationMath.normalizeDegrees(deg)
        return ((norm * 6400.0 / 360.0).roundToInt()) % 6400
    }

    fun formatHeading(deg: Float, unit: AngleUnit): String {
        return when (unit) {
            AngleUnit.DEGREES_360 -> String.format(Locale.US, "%03d°", deg.roundToInt() % 360)
            AngleUnit.MILS_6400 -> String.format(Locale.US, "%04d mil", degreesToNatoMils(deg))
        }
    }

    fun formatAngleDelta(deltaDeg: Float, unit: AngleUnit): String {
        return when (unit) {
            AngleUnit.DEGREES_360 -> String.format(Locale.US, "%.1f°", abs(deltaDeg))
            AngleUnit.MILS_6400 -> String.format(Locale.US, "%d mil", (abs(deltaDeg) * 6400.0 / 360.0).roundToInt())
        }
    }

    /**
     * Estimates the conservative horizontal angular half-width (degrees) of a content-fitted
     * 3D pill on the interior compass sphere, dynamically scaled by camera [zoomRatio].
     */
    fun estimatePillHalfWidthDeg(
        marker: ResolvedCityMarker,
        distanceUnit: DistanceUnit,
        cityNameLanguage: CityNameLanguage,
        zoomRatio: Float = 1f
    ): Float {
        val label = when (marker.kind) {
            MarkerKind.QIBLA -> QiblaReference.shortLabel(cityNameLanguage)
            MarkerKind.BACKTRACK_START -> PlaceLocalization.localizeSpecialLabel("START", cityNameLanguage)
            else -> marker.city.displayName(cityNameLanguage)
        }.take(14)
        val distStr = formatDistance(marker.distanceKm, distanceUnit)
        val peakExtra = if (marker.kind == MarkerKind.HORIZON_PEAK && marker.city.elevationMeters != null) 7 else 0
        val totalChars = label.length + distStr.length + peakExtra + 3
        // Tightly matches CityOverlayGlLayer's content-fitted quad width
        val baseHalfDeg = (3.4f + totalChars * 0.34f).coerceIn(5.2f, 11.4f)
        val zoomScale = (1f / zoomRatio.coerceIn(1f, 4f)).coerceIn(0.32f, 1f)
        return baseHalfDeg * zoomScale
    }

    private data class PlacedPillBox(
        val azimuthDeg: Float,
        val halfWidthDeg: Float,
        val elevationDeg: Float
    )

    /**
     * Computes all visible 3D horizon markers with TRUE 2D angular anti-overlap decluttering:
     * 1. Priority pinned targets (Qibla, Backtrack Start, Custom Waypoints, Tracked Cities) are always placed.
     * 2. Horizon Cities & Mountain Peaks are packed across clean elevation tiers using exact pill angular widths;
     *    if a dense azimuth sector has no collision-free slot, lower-priority horizon labels are cleanly
     *    suppressed so pills NEVER overlap on screen.
     * 3. Mountain peaks optionally use their true 3D physical elevation angle above the horizon.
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
        peaks: List<CityLocation> = emptyList(),
        showLandmarks: Boolean = false,
        landmarks: List<CityLocation> = emptyList(),
        showAirports: Boolean = false,
        airports: List<CityLocation> = emptyList(),
        showRiversAndLakes: Boolean = false,
        riversAndLakes: List<CityLocation> = emptyList(),
        showForestsAndNature: Boolean = false,
        forestsAndNature: List<CityLocation> = emptyList(),
        observerAltitudeMeters: Double = 0.0,
        truePeakElevation: Boolean = true,
        backtrackStart: BacktrackPoint? = null,
        hiddenWaypointCategories: Set<com.arballcompass.model.WaypointCategory> = emptySet(),
        activeRouteStop: com.arballcompass.model.RouteStop? = null,
        distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
        cityNameLanguage: CityNameLanguage = CityNameLanguage.ENGLISH,
        zoomRatio: Float = 1f
    ): List<ResolvedCityMarker> {
        val trackedKeys = trackedCities.map { it.name.lowercase(Locale.US) }.toSet()
        val priorityTargets = mutableListOf<ResolvedCityMarker>()

        if (activeRouteStop != null) {
            priorityTargets.add(
                ResolvedCityMarker(
                    city = CityLocation(
                        name = activeRouteStop.name,
                        country = "Route Stop",
                        latitude = activeRouteStop.latitude,
                        longitude = activeRouteStop.longitude,
                        arabicName = activeRouteStop.arabicName
                    ),
                    trueBearingDeg = initialBearingDeg(userLat, userLon, activeRouteStop.latitude, activeRouteStop.longitude),
                    distanceKm = distanceKm(userLat, userLon, activeRouteStop.latitude, activeRouteStop.longitude),
                    isTrackedTarget = true,
                    kind = MarkerKind.ACTIVE_ROUTE_STOP
                )
            )
        }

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

        if (backtrackStart != null) {
            val dKm = distanceKm(userLat, userLon, backtrackStart.latitude, backtrackStart.longitude)
            priorityTargets.add(
                ResolvedCityMarker(
                    city = CityLocation(
                        name = "Start Point",
                        country = "Backtrack",
                        latitude = backtrackStart.latitude,
                        longitude = backtrackStart.longitude,
                        arabicName = "نقطة البداية"
                    ),
                    trueBearingDeg = initialBearingDeg(userLat, userLon, backtrackStart.latitude, backtrackStart.longitude),
                    distanceKm = dKm,
                    isTrackedTarget = true,
                    kind = MarkerKind.BACKTRACK_START
                )
            )
        }

        for (wp in customWaypoints) {
            if (wp.category in hiddenWaypointCategories) continue
            priorityTargets.add(
                ResolvedCityMarker(
                    city = CityLocation(
                        name = wp.name,
                        country = wp.category.displayName,
                        latitude = wp.latitude,
                        longitude = wp.longitude
                    ),
                    trueBearingDeg = initialBearingDeg(userLat, userLon, wp.latitude, wp.longitude),
                    distanceKm = distanceKm(userLat, userLon, wp.latitude, wp.longitude),
                    isTrackedTarget = true,
                    kind = MarkerKind.CUSTOM_WAYPOINT,
                    waypointCategory = wp.category
                )
            )
        }

        val trackedResolved = trackedCities.map { city ->
            val dKm = distanceKm(userLat, userLon, city.latitude, city.longitude)
            val trueElev = if (city.elevationMeters != null) {
                computeTrueElevationAngleDeg(observerAltitudeMeters, city.elevationMeters.toDouble(), dKm)
            } else {
                0f
            }
            ResolvedCityMarker(
                city = city,
                trueBearingDeg = initialBearingDeg(userLat, userLon, city.latitude, city.longitude),
                distanceKm = dKm,
                isTrackedTarget = true,
                kind = MarkerKind.TRACKED_CITY,
                trueElevationDeg = trueElev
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
                    val dKm = distanceKm(userLat, userLon, peak.latitude, peak.longitude)
                    val trueElev = if (peak.elevationMeters != null) {
                        computeTrueElevationAngleDeg(observerAltitudeMeters, peak.elevationMeters.toDouble(), dKm)
                    } else {
                        0f
                    }
                    ResolvedCityMarker(
                        city = peak,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, peak.latitude, peak.longitude),
                        distanceKm = dKm,
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_PEAK,
                        trueElevationDeg = trueElev
                    )
                }
                .filter { it.distanceKm in 1.0..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        if (showLandmarks && landmarks.isNotEmpty()) {
            landmarks.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { lm ->
                    ResolvedCityMarker(
                        city = lm,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, lm.latitude, lm.longitude),
                        distanceKm = distanceKm(userLat, userLon, lm.latitude, lm.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_LANDMARK
                    )
                }
                .filter { it.distanceKm in 0.5..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        if (showAirports && airports.isNotEmpty()) {
            airports.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { ap ->
                    ResolvedCityMarker(
                        city = ap,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, ap.latitude, ap.longitude),
                        distanceKm = distanceKm(userLat, userLon, ap.latitude, ap.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_AIRPORT
                    )
                }
                .filter { it.distanceKm in 0.5..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        if (showRiversAndLakes && riversAndLakes.isNotEmpty()) {
            riversAndLakes.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { water ->
                    ResolvedCityMarker(
                        city = water,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, water.latitude, water.longitude),
                        distanceKm = distanceKm(userLat, userLon, water.latitude, water.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_WATER
                    )
                }
                .filter { it.distanceKm in 0.5..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        if (showForestsAndNature && forestsAndNature.isNotEmpty()) {
            forestsAndNature.asSequence()
                .filter { it.name.lowercase(Locale.US) !in trackedKeys }
                .map { nat ->
                    ResolvedCityMarker(
                        city = nat,
                        trueBearingDeg = initialBearingDeg(userLat, userLon, nat.latitude, nat.longitude),
                        distanceKm = distanceKm(userLat, userLon, nat.latitude, nat.longitude),
                        isTrackedTarget = false,
                        kind = MarkerKind.HORIZON_NATURE
                    )
                }
                .filter { it.distanceKm in 0.5..horizonRangeKm }
                .forEach { horizonCandidates.add(it) }
        }

        val topPeaks = horizonCandidates
            .filter { it.kind == MarkerKind.HORIZON_PEAK }
            .sortedBy { it.distanceKm }
            .take(5)
        val topLandmarks = horizonCandidates
            .filter { it.kind == MarkerKind.HORIZON_LANDMARK }
            .sortedBy { it.distanceKm }
            .take(4)
        val topAirports = horizonCandidates
            .filter { it.kind == MarkerKind.HORIZON_AIRPORT }
            .sortedBy { it.distanceKm }
            .take(3)
        val topWater = horizonCandidates
            .filter { it.kind == MarkerKind.HORIZON_WATER }
            .sortedBy { it.distanceKm }
            .take(4)
        val topNature = horizonCandidates
            .filter { it.kind == MarkerKind.HORIZON_NATURE }
            .sortedBy { it.distanceKm }
            .take(4)
        val featuredKeys = (topPeaks + topLandmarks + topAirports + topWater + topNature).map { it.city.name }.toSet()
        val remainingHorizon = horizonCandidates
            .filterNot { it.city.name in featuredKeys }
            .sortedBy { it.distanceKm }
        val horizonSorted = (topPeaks + topLandmarks + topAirports + topWater + topNature + remainingHorizon).take(maxHorizonCities)

        val result = mutableListOf<ResolvedCityMarker>()
        val placed = mutableListOf<PlacedPillBox>()

        // Generous vertical separation (4.6° per row vs ~2.8° pill height) guarantees zero vertical overlap
        val verticalClearanceDeg = (3.8f / zoomRatio.coerceIn(1f, 3f)).coerceIn(1.9f, 3.8f)
        val horizontalMarginDeg = (1.6f / zoomRatio.coerceIn(1f, 3f)).coerceIn(0.7f, 1.6f)
        val targetRows = floatArrayOf(5.8f, 10.6f, 15.4f, 20.2f, 25.0f, 29.8f, 34.6f)
        val horizonRows = floatArrayOf(4.2f, 8.6f, 13.0f, 17.4f, 21.8f, 26.2f, 30.6f)

        fun hasCollision(az: Float, halfW: Float, elev: Float): Boolean {
            return placed.any { other ->
                abs(elev - other.elevationDeg) < verticalClearanceDeg &&
                    angularDiffDeg(az, other.azimuthDeg) < (halfW + other.halfWidthDeg + horizontalMarginDeg)
            }
        }

        // 1. Place all priority targets (always kept, never culled)
        for (marker in priorityTargets) {
            val halfW = estimatePillHalfWidthDeg(marker, distanceUnit, cityNameLanguage, zoomRatio)
            var chosenElev = targetRows.last()
            for (rowElev in targetRows) {
                if (!hasCollision(marker.trueBearingDeg, halfW, rowElev)) {
                    chosenElev = rowElev
                    break
                }
            }
            placed.add(PlacedPillBox(marker.trueBearingDeg, halfW, chosenElev))
            result.add(marker.copy(elevationDeg = chosenElev))
        }

        // 2. Place horizon cities & mountain peaks strictly without overlap
        for (marker in horizonSorted) {
            val halfW = estimatePillHalfWidthDeg(marker, distanceUnit, cityNameLanguage, zoomRatio)
            val candidateRows: FloatArray = if (
                marker.kind == MarkerKind.HORIZON_PEAK &&
                truePeakElevation &&
                marker.trueElevationDeg > 0.8f
            ) {
                // Start at true physical peak elevation (+2.5° above summit), then step upward if colliding
                val basePeakElev = (marker.trueElevationDeg + 2.8f).coerceIn(4.6f, 32f)
                floatArrayOf(
                    basePeakElev,
                    basePeakElev + 4.6f,
                    basePeakElev + 9.2f,
                    basePeakElev + 13.8f
                )
            } else {
                horizonRows
            }

            var chosenElev: Float? = null
            for (rowElev in candidateRows) {
                if (rowElev <= 36f && !hasCollision(marker.trueBearingDeg, halfW, rowElev)) {
                    chosenElev = rowElev
                    break
                }
            }
            // Strictly declutter: skip horizon city if every tier in that azimuth cone is full
            if (chosenElev != null) {
                placed.add(PlacedPillBox(marker.trueBearingDeg, halfW, chosenElev))
                result.add(marker.copy(elevationDeg = chosenElev))
            }
        }

        return result
    }

    fun computeTrailDistanceKm(points: List<BacktrackPoint>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in 1 until points.size) {
            total += distanceKm(
                points[i - 1].latitude,
                points[i - 1].longitude,
                points[i].latitude,
                points[i].longitude
            )
        }
        return total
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
            DistanceUnit.NAUTICAL_MILES -> {
                val nm = distanceKm / 1.852
                when {
                    nm < 0.2 -> String.format(Locale.US, "%d m", (distanceKm * 1000.0).roundToInt())
                    nm < 10.0 -> String.format(Locale.US, "%.1f NM", nm)
                    nm < 1000.0 -> String.format(Locale.US, "%.0f NM", nm)
                    else -> String.format(Locale.US, "%,.0f NM", nm)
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

    /**
     * Projects a 3D spherical ENU point (azimuth, elevation, radius) through a column-major
     * 4x4 OpenGL MVP matrix into 2D screen pixel coordinates (top-left origin).
     * Returns null if the point lies behind the camera or outside clip bounds.
     */
    fun projectSpherePointToScreen(
        azimuthDeg: Float,
        elevationDeg: Float,
        radius: Float,
        columnMajorMvp: FloatArray,
        viewportWidth: Int,
        viewportHeight: Int
    ): Pair<Float, Float>? {
        if (columnMajorMvp.size < 16 || viewportWidth <= 0 || viewportHeight <= 0) return null
        val p = OrientationMath.sphericalEnuToCartesian(azimuthDeg, elevationDeg, radius)
        val x = p[0]
        val y = p[1]
        val z = p[2]

        // Column-major matrix * vec4(x, y, z, 1)
        val clipX = columnMajorMvp[0] * x + columnMajorMvp[4] * y + columnMajorMvp[8] * z + columnMajorMvp[12]
        val clipY = columnMajorMvp[1] * x + columnMajorMvp[5] * y + columnMajorMvp[9] * z + columnMajorMvp[13]
        val clipZ = columnMajorMvp[2] * x + columnMajorMvp[6] * y + columnMajorMvp[10] * z + columnMajorMvp[14]
        val clipW = columnMajorMvp[3] * x + columnMajorMvp[7] * y + columnMajorMvp[11] * z + columnMajorMvp[15]

        if (clipW <= 0.05f) return null
        val ndcX = clipX / clipW
        val ndcY = clipY / clipW
        val ndcZ = clipZ / clipW
        if (ndcZ < -1f || ndcZ > 1f || ndcX < -1.15f || ndcX > 1.15f || ndcY < -1.15f || ndcY > 1.15f) {
            return null
        }

        val screenX = (ndcX * 0.5f + 0.5f) * viewportWidth
        val screenY = (1f - (ndcY * 0.5f + 0.5f)) * viewportHeight
        return screenX to screenY
    }

    /**
     * Finds the closest visible 3D marker pill to a user screen tap within [maxHitRadiusPx].
     */
    fun findNearestTappedMarker(
        tapX: Float,
        tapY: Float,
        markers: List<ResolvedCityMarker>,
        labelRadius: Float,
        columnMajorMvp: FloatArray,
        viewportWidth: Int,
        viewportHeight: Int,
        maxHitRadiusPx: Float = 96f
    ): ResolvedCityMarker? {
        var best: ResolvedCityMarker? = null
        var bestDistSq = maxHitRadiusPx * maxHitRadiusPx

        for (marker in markers) {
            val pt = projectSpherePointToScreen(
                azimuthDeg = marker.trueBearingDeg,
                elevationDeg = marker.elevationDeg,
                radius = labelRadius,
                columnMajorMvp = columnMajorMvp,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight
            ) ?: continue
            // Elliptical hit area matching horizontal pill shape (wider horizontally than vertically)
            val dx = (tapX - pt.first) * 0.65f
            val dy = (tapY - pt.second) * 1.15f
            val dSq = dx * dx + dy * dy
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                best = marker
            }
        }
        return best
    }
}
