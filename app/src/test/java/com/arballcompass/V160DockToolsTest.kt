package com.arballcompass

import com.arballcompass.geo.DockToolsMath
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.LocationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V160DockToolsTest {

    @Test
    fun triangulation_intersectsTwoRaysAccurately() {
        val lat0 = 33.3152
        val lon0 = 44.3661
        val cosLat = kotlin.math.cos(Math.toRadians(lat0))
        val dLon100m = Math.toDegrees(100.0 / (6_371_008.8 * cosLat))
        val dLat100m = Math.toDegrees(100.0 / 6_371_008.8)

        val s1 = DockToolsMath.TriangulationStation(lat0, lon0, 34.0, 3f, trueBearingDeg = 0.0)
        val s2 = DockToolsMath.TriangulationStation(lat0, lon0 + dLon100m, 34.0, 3f, trueBearingDeg = 315.0)
        val outcome = DockToolsMath.computeTriangulation(s1, s2)
        assertTrue(outcome is DockToolsMath.TriangulationOutcome.Success)
        val res = outcome as DockToolsMath.TriangulationOutcome.Success
        assertEquals(100.0, res.distanceFromStation1M, 0.5)
        assertEquals(141.42, res.distanceFromStation2M, 0.8)
        assertEquals(45.0, res.intersectionAngleDeg, 0.1)
        assertTrue(res.isOptimalGeometry)
        assertEquals(lat0 + dLat100m, res.targetLatitude, 1e-5)
        assertEquals(lon0, res.targetLongitude, 1e-5)
    }

    @Test
    fun triangulation_rejectsInvalidGeometry() {
        val lat0 = 33.3152
        val lon0 = 44.3661
        val dLon100m = Math.toDegrees(100.0 / (6_371_008.8 * kotlin.math.cos(Math.toRadians(lat0))))
        val parallel = DockToolsMath.computeTriangulation(
            DockToolsMath.TriangulationStation(lat0, lon0, 34.0, 3f, 20.0),
            DockToolsMath.TriangulationStation(lat0, lon0 + dLon100m, 34.0, 3f, 20.0)
        )
        assertTrue(parallel is DockToolsMath.TriangulationOutcome.Error)

        val diverging = DockToolsMath.computeTriangulation(
            DockToolsMath.TriangulationStation(lat0, lon0, 34.0, 3f, 315.0),
            DockToolsMath.TriangulationStation(lat0, lon0 + dLon100m, 34.0, 3f, 45.0)
        )
        assertTrue(diverging is DockToolsMath.TriangulationOutcome.Error)
    }

    @Test
    fun angularSpan_computesDeltaAnglesAndLinearWidth() {
        val span = DockToolsMath.computeAngularSpan(
            azADeg = 350.0,
            pitchADeg = 0.0,
            azBDeg = 10.0,
            pitchBDeg = 0.0,
            referenceDistanceMeters = 100.0
        )
        assertEquals(20.0, span.deltaAzimuthDeg, 1e-3)
        assertEquals(0.0, span.deltaElevationDeg, 1e-3)
        assertEquals(20.0, span.total3DAngleDeg, 1e-2)
        assertNotNull(span.estimatedWidthMeters)
        // 2 * 100 * tan(10°) ≈ 35.265 m
        assertEquals(35.265, span.estimatedWidthMeters!!, 0.1)
    }

    @Test
    fun tripStats_accumulatesMovementAndFiltersJitter() {
        var stats = DockToolsMath.TripStatsState(startTimeMs = 1000L)
        val p1 = LocationInfo(latitude = 33.3152, longitude = 44.3661, altitudeMeters = 34.0, horizontalAccuracyMeters = 5f, speedMps = 2.0f, hasFix = true)
        val pJitter = p1.copy(latitude = 33.315205) // ~0.55m jitter -> ignored
        val dLat50m = Math.toDegrees(50.0 / 6_371_008.8)
        val p2 = p1.copy(latitude = 33.3152 + dLat50m, altitudeMeters = 42.0, speedMps = 4.5f)

        stats = DockToolsMath.updateTripStats(stats, p1)
        stats = DockToolsMath.updateTripStats(stats, pJitter)
        assertEquals(0.0, stats.totalDistanceMeters, 1e-3)

        stats = DockToolsMath.updateTripStats(stats, p2)
        assertEquals(50.0, stats.totalDistanceMeters, 0.5)
        assertEquals(34.0, stats.minAltitudeMeters!!, 1e-3)
        assertEquals(42.0, stats.maxAltitudeMeters!!, 1e-3)
        assertEquals(4.5f, stats.maxSpeedMps, 1e-3f)
    }

    @Test
    fun copyGpsWalkingEtaAndSosPattern_areWellFormed() {
        val ui = CompassUiState(
            displayAzimuthDeg = 45f,
            cardinalDirection = "NE",
            location = LocationInfo(latitude = 33.3152, longitude = 44.3661, altitudeMeters = 34.0, hasFix = true)
        )
        val clip = DockToolsMath.formatClipboardGpsText(ui, CompassSettings())
        assertTrue(clip.contains("33.315200, 44.366100"))
        assertTrue(clip.contains("https://maps.google.com/?q=33.315200,44.366100"))

        assertEquals("< 1 min walk", DockToolsMath.formatWalkingEta(10.0))
        assertTrue(DockToolsMath.formatWalkingEta(500.0).contains("min walk"))
        assertEquals(18, DockToolsMath.sosMorseSteps.size)
    }
}
