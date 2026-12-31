package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.PlaceLocalization
import com.arballcompass.geo.ProCoordinatesMath
import com.arballcompass.geo.V190ToolsMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.gl.SphereGeometryBuilder
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.SphereLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V190FeaturesTest {

    @Test
    fun nineSphereLayouts_includingGyroGimbalAndHexHoneycomb_buildValidGeometry() {
        assertEquals(9, SphereLayout.entries.size)

        val gyro = SphereGeometryBuilder.build(SphereLayout.GYRO_GIMBAL)
        assertTrue(gyro.horizonVertexCount > 0)
        assertTrue(gyro.northMeridianVertexCount > 0)
        assertTrue(gyro.cardinalMeridiansVertexCount > 0)
        assertTrue(gyro.accentRingsVertexCount > 0)

        val hex = SphereGeometryBuilder.build(SphereLayout.HEX_HONEYCOMB)
        assertTrue(hex.horizonVertexCount > 0)
        // Dual of 80-triangle frequency-2 icosphere has exactly 120 edges = 240 vertices
        assertEquals(240, hex.minorMeridiansVertexCount)
    }

    @Test
    fun riversLakesAndForestsNature_layersResolveAndLocalize() {
        assertTrue(WorldCitiesDatabase.majorRiversAndLakes.size >= 20)
        assertTrue(WorldCitiesDatabase.majorForestsAndNature.size >= 15)

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = 33.3152,
            userLon = 44.3661,
            allCities = WorldCitiesDatabase.cities,
            trackedCities = emptyList(),
            showHorizonCities = false,
            horizonRangeKm = 600.0,
            showRiversAndLakes = true,
            riversAndLakes = WorldCitiesDatabase.majorRiversAndLakes,
            showForestsAndNature = true,
            forestsAndNature = WorldCitiesDatabase.majorForestsAndNature
        )
        assertTrue(markers.any { it.kind == MarkerKind.HORIZON_WATER })
        assertTrue(markers.any { it.kind == MarkerKind.HORIZON_NATURE })

        // 30-language river / lake / forest smart localization
        val frRiver = PlaceLocalization.localizePlace("Tigris River", "نهر دجلة", CityNameLanguage.FRENCH)
        assertEquals("Fleuve Tigris", frRiver)
        val deLake = PlaceLocalization.localizePlace("Lake Dukan", "بحيرة دوكان", CityNameLanguage.GERMAN)
        assertEquals("See Dukan", deLake)
        val esForest = PlaceLocalization.localizePlace("Mosul Forest", "غابات الموصل", CityNameLanguage.SPANISH)
        assertEquals("Bosque Mosul", esForest)
        val arRiver = PlaceLocalization.localizePlace("Tigris River", "نهر دجلة", CityNameLanguage.ARABIC)
        assertEquals("نهر دجلة", arRiver)
    }

    @Test
    fun reverseCoordinateParsers_decodeDdUtmAndPlusCodeAccurately() {
        val lat = 33.3152
        val lon = 44.3661

        // Plus Code round-trip (within ~0.0002 deg cell tolerance)
        val plus = ProCoordinatesMath.latLonToPlusCode(lat, lon)
        val fromPlus = ProCoordinatesMath.parseAnyCoordinate(plus)
        assertNotNull(fromPlus)
        assertEquals(lat, fromPlus!!.first, 0.0005)
        assertEquals(lon, fromPlus.second, 0.0005)

        // UTM round-trip (within 0.0005 deg)
        val utmStr = ProCoordinatesMath.latLonToUtm(lat, lon).formatted()
        val fromUtm = ProCoordinatesMath.parseAnyCoordinate(utmStr)
        assertNotNull("Failed to parse UTM: $utmStr", fromUtm)
        assertEquals(lat, fromUtm!!.first, 0.0005)
        assertEquals(lon, fromUtm.second, 0.0005)

        // Decimal Degrees parsing
        val fromDd = ProCoordinatesMath.parseAnyCoordinate("33.3152, 44.3661")
        assertNotNull(fromDd)
        assertEquals(lat, fromDd!!.first, 1e-4)
        assertEquals(lon, fromDd.second, 1e-4)
    }

    @Test
    fun targetBoardTelemetryAndPeaksSkyline_computeCorrectResults() {
        val loc = LocationInfo(latitude = 33.3152, longitude = 44.3661, altitudeMeters = 35.0, hasFix = true)
        val settings = CompassSettings(
            trackedCities = listOf(CityLocation("Erbil", "Iraq", 36.1911, 44.0092, arabicName = "أربيل")),
            parkedCarLocation = CityLocation("Parked Car", "Parked", 33.3160, 44.3670)
        )
        val board = V190ToolsMath.buildTargetBoard(loc, cameraTrueAzimuthDeg = 0f, settings = settings)
        assertTrue(board.size >= 3)
        // Nearest-first ordering
        assertTrue(board.first().distanceKm <= board.last().distanceKm)

        val summary = V190ToolsMath.summarizeTelemetry(
            listOf(
                V190ToolsMath.TelemetryPoint(0L, 100.0, 2.0f),
                V190ToolsMath.TelemetryPoint(3000L, 112.0, 4.0f),
                V190ToolsMath.TelemetryPoint(6000L, 108.0, 3.0f)
            )
        )
        assertEquals(100.0, summary.minAltMeters, 0.1)
        assertEquals(112.0, summary.maxAltMeters, 0.1)
        assertEquals(12.0, summary.elevationGainMeters, 0.1)
        assertEquals(4.0, summary.elevationLossMeters, 0.1)
        assertEquals(4.0f, summary.maxSpeedMps, 0.01f)

        val peaks = V190ToolsMath.buildPeaksSkyline(33.3152, 44.3661, 35.0, WorldCitiesDatabase.famousPeaks, 2000.0, sortByElevationDesc = true)
        assertTrue(peaks.isNotEmpty())
        assertTrue(peaks.first().elevationMeters >= peaks.last().elevationMeters)
    }

    @Test
    fun backupSerializer_persistsRiversAndForestsToggles() {
        val original = CompassSettings(
            sphereLayout = SphereLayout.HEX_HONEYCOMB,
            showRiversAndLakes = false,
            showForestsAndNature = true
        )
        val json = CompassBackupSerializer.exportToJson(original, appVersion = "1.9.0")
        val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
        assertEquals(SphereLayout.HEX_HONEYCOMB, restored.sphereLayout)
        assertEquals(false, restored.showRiversAndLakes)
        assertEquals(true, restored.showForestsAndNature)
    }
}
