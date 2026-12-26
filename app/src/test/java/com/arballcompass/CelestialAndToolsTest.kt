package com.arballcompass

import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CelestialAndToolsTest {

    @Test
    fun sunPosition_atEquinoxSolarNoonInBaghdad_isDueSouthAndHigh() {
        // March 21, 2026 09:08 UTC (~12:08 Baghdad local solar noon at 44.37° E)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.MARCH, 21, 9, 8, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sun = CelestialMath.computeSunPosition(33.3152, 44.3661, cal.timeInMillis)
        assertEquals("Sun should be near South (180°) at solar noon", 180f, sun.azimuthDeg, 8f)
        // Equinox noon altitude at lat 33.3° is ~90° - 33.3° = ~56.7°
        assertEquals("Equinox noon altitude should be ~57°", 56.7f, sun.altitudeDeg, 4f)

        val snap = CelestialMath.computeSnapshot(33.3152, 44.3661, cal.timeInMillis)
        assertEquals(97, snap.sunPathPoints.size)
        assertEquals(49, snap.moonPathPoints.size)
        assertTrue(snap.moon.illuminationFraction in 0f..1f)
        assertTrue(snap.moon.phaseName.isNotBlank())
    }

    @Test
    fun signedAzimuthDelta_handles360WraparoundCorrectly() {
        // From 350° to 10° -> turn RIGHT (+20°)
        assertEquals(20f, GeoMath.signedAzimuthDiffDeg(350f, 10f), 1e-4f)
        // From 10° to 350° -> turn LEFT (-20°)
        assertEquals(-20f, GeoMath.signedAzimuthDiffDeg(10f, 350f), 1e-4f)
        // From 90° to 270° -> 180°
        assertEquals(180f, kotlin.math.abs(GeoMath.signedAzimuthDiffDeg(90f, 270f)), 1e-4f)
    }

    @Test
    fun qiblaWaypointsAndMountainPeaks_resolveWithCorrectKindsAndShortDistance() {
        val wp = CustomWaypoint("wp1", "Parked Car", 33.3165, 44.3661) // ~145m North
        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = 33.3152,
            userLon = 44.3661,
            allCities = WorldCitiesDatabase.cities,
            trackedCities = emptyList(),
            showHorizonCities = true,
            horizonRangeKm = 600.0,
            qiblaModeEnabled = true,
            customWaypoints = listOf(wp),
            showMountainPeaks = true,
            peaks = WorldCitiesDatabase.famousPeaks
        )

        val qibla = markers.first { it.kind == MarkerKind.QIBLA }
        assertEquals(200f, qibla.trueBearingDeg, 4f)
        assertTrue(qibla.isTrackedTarget)

        val car = markers.first { it.kind == MarkerKind.CUSTOM_WAYPOINT }
        assertEquals("Parked Car", car.city.name)
        assertTrue("Short waypoint distance should format in meters", GeoMath.formatDistance(car.distanceKm, DistanceUnit.KILOMETERS).endsWith("m"))

        val peaks = markers.filter { it.kind == MarkerKind.HORIZON_PEAK }
        assertTrue("Iraqi mountains like Mt. Halgurd should appear within 600 km of Baghdad", peaks.any { it.city.name == "Mt. Halgurd" })
    }

    @Test
    fun clinometerSlopeGradeAndHeightEstimation_areAccurate() {
        assertEquals(100f, GeoMath.slopeGradePercent(45f), 0.2f)
        assertEquals(0f, GeoMath.slopeGradePercent(0f), 0.01f)
        assertEquals(50.0, GeoMath.estimateObjectHeightMeters(50.0, 45f), 0.1)
    }
}
