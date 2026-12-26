package com.arballcompass

import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QuickTool
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V130FeaturesTest {

    @Test
    fun landmarksAndAirports_resolveWithCorrectKindsArabicNamesAndOfflineSearch() {
        val najafLat = 32.00161
        val najafLon = 44.34744

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = najafLat,
            userLon = najafLon,
            allCities = WorldCitiesDatabase.cities,
            trackedCities = emptyList(),
            showHorizonCities = true,
            horizonRangeKm = 600.0,
            showMountainPeaks = true,
            peaks = WorldCitiesDatabase.famousPeaks,
            showLandmarks = true,
            landmarks = WorldCitiesDatabase.famousLandmarks,
            showAirports = true,
            airports = WorldCitiesDatabase.majorAirports,
            distanceUnit = DistanceUnit.KILOMETERS,
            cityNameLanguage = CityNameLanguage.ARABIC
        )

        assertTrue(
            "Historical landmarks like Babylon Ruins or Ziggurat of Ur should resolve",
            markers.any { it.kind == MarkerKind.HORIZON_LANDMARK }
        )
        assertTrue(
            "Major airports like Najaf NJF or Baghdad BGW should resolve",
            markers.any { it.kind == MarkerKind.HORIZON_AIRPORT }
        )

        val babylon = WorldCitiesDatabase.searchOffline("بابل").firstOrNull()
        assertNotNull("Offline Arabic search should find Babylon Ruins", babylon)
        assertEquals("بابل الأثرية", babylon!!.displayName(CityNameLanguage.ARABIC))

        val bgw = WorldCitiesDatabase.searchOffline("BGW").firstOrNull()
        assertNotNull("Offline IATA code search should find Baghdad Intl (BGW)", bgw)
        assertEquals("مطار بغداد BGW", bgw!!.displayName(CityNameLanguage.ARABIC))
    }

    @Test
    fun tapHitTesting_projects3DMarkerAndDetectsNearestTap() {
        // Simple camera looking straight North (+Y in ENU maps to -Z in clip space):
        // Column-major matrix mapping ENU (x=East, y=North, z=Up) -> clip (x, z, -y*0.1, y)
        val mvp = floatArrayOf(
            1f, 0f, 0f, 0f,     // col 0 (East -> ndcX)
            0f, 0f, 0.1f, 1f,   // col 1 (North -> clipW, forward)
            0f, 1f, 0f, 0f,     // col 2 (Up -> ndcY)
            0f, 0f, 0f, 0f      // col 3
        )

        val babylon = WorldCitiesDatabase.famousLandmarks.first { it.name == "Babylon Ruins" }
        val markerNorth = ResolvedCityMarker(
            city = babylon,
            trueBearingDeg = 0f,
            distanceKm = 60.0,
            isTrackedTarget = false,
            kind = MarkerKind.HORIZON_LANDMARK,
            elevationDeg = 0f
        )

        val screenPt = GeoMath.projectSpherePointToScreen(
            azimuthDeg = 0f,
            elevationDeg = 0f,
            radius = 9.65f,
            columnMajorMvp = mvp,
            viewportWidth = 1080,
            viewportHeight = 2400
        )
        assertNotNull("Marker due North should project onto screen center", screenPt)
        assertEquals(540f, screenPt!!.first, 2f)
        assertEquals(1200f, screenPt.second, 2f)

        val hit = GeoMath.findNearestTappedMarker(
            tapX = 560f,
            tapY = 1210f,
            markers = listOf(markerNorth),
            labelRadius = 9.65f,
            columnMajorMvp = mvp,
            viewportWidth = 1080,
            viewportHeight = 2400
        )
        assertNotNull("Tap near projected pill center should select marker", hit)
        assertEquals("Babylon Ruins", hit!!.city.name)

        val miss = GeoMath.findNearestTappedMarker(
            tapX = 50f,
            tapY = 100f,
            markers = listOf(markerNorth),
            labelRadius = 9.65f,
            columnMajorMvp = mvp,
            viewportWidth = 1080,
            viewportHeight = 2400
        )
        assertNull("Tap far from marker should return null", miss)
    }

    @Test
    fun quickDockCustomizationAndManualOffsets_workCleanly() {
        val defaults = CompassSettings()
        assertEquals(QuickTool.entries.toSet(), defaults.enabledQuickTools)
        assertEquals(0f, defaults.manualHeadingOffsetDeg, 1e-4f)
        assertEquals(0f, defaults.manualPitchOffsetDeg, 1e-4f)

        val custom = defaults.copy(
            enabledQuickTools = setOf(QuickTool.QIBLA, QuickTool.AR_PHOTO),
            manualHeadingOffsetDeg = 4.5f,
            manualPitchOffsetDeg = -2.0f
        )
        assertEquals(2, custom.enabledQuickTools.size)
        assertEquals(4.5f, OrientationMath.normalizeDegrees(0f + custom.manualHeadingOffsetDeg), 1e-4f)
        assertEquals(357.5f, OrientationMath.normalizeDegrees(2f - 4.5f), 1e-4f)
    }
}
