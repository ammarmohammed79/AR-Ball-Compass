package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.geo.PlaceLocalization
import com.arballcompass.geo.ProCoordinatesMath
import com.arballcompass.geo.V180ProMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassProfile
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.QuickTool
import com.arballcompass.model.RouteStop
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.model.WaypointCategory
import com.arballcompass.ui.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos

class V180FeaturesTest {

    @Test
    fun thirtyLanguages_appAndPlaces_areCompleteAndLocalized() {
        assertEquals(30, AppLanguage.entries.size)
        assertEquals(30, CityNameLanguage.entries.size)
        assertEquals(30, AppLanguage.entries.map { it.isoCode }.toSet().size)
        assertEquals(30, CityNameLanguage.entries.map { it.isoCode }.toSet().size)

        // Dynamic version header localization across multiple scripts
        val frHeader = AppStrings.pick(AppLanguage.FRENCH, "Compass Settings • v1.8.0", "إعدادات البوصلة • v1.8.0")
        assertEquals("Paramètres de la boussole • v1.8.0", frHeader)
        val jaHeader = AppStrings.pick(AppLanguage.JAPANESE, "Compass Settings • v1.8.0", "إعدادات البوصلة • v1.8.0")
        assertEquals("コンパス設定 • v1.8.0", jaHeader)
        val kuHeader = AppStrings.pick(AppLanguage.KURDISH, "Compass Settings • v1.8.0", "إعدادات البوصلة • v1.8.0")
        assertTrue(kuHeader.endsWith("v1.8.0"))

        // 30-language PlaceLocalization exonyms
        assertEquals("بغداد", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.ARABIC))
        assertEquals("بەغدا", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.KURDISH))
        assertEquals("Bağdat", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.TURKISH))
        assertEquals("Багдад", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.RUSSIAN))
        assertEquals("巴格达", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.CHINESE_SIMPLIFIED))
        assertEquals("バグダッド", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.JAPANESE))
        assertEquals("Βαγδάτη", PlaceLocalization.localizePlace("Baghdad", "بغداد", CityNameLanguage.GREEK))
        assertEquals("ھەولێر", PlaceLocalization.localizePlace("Erbil", "أربيل", CityNameLanguage.KURDISH))

        // Smart airport & peak localization
        val frAirport = PlaceLocalization.localizePlace("Baghdad Intl (BGW)", "", CityNameLanguage.FRENCH)
        assertTrue(frAirport.contains("Aéroport") && frAirport.contains("BGW"))

        // Multi-language offline search
        val kurdishSearch = WorldCitiesDatabase.searchOffline("ھەولێر")
        assertTrue(kurdishSearch.any { it.name == "Erbil" })
        val chineseSearch = WorldCitiesDatabase.searchOffline("巴格达")
        assertTrue(chineseSearch.any { it.name == "Baghdad" })
    }

    @Test
    fun mapAreaRuler_computesSquareMetersHectaresIraqiDonumAndAcres() {
        // Construct an exact ~100m x 100m square near Baghdad (area = 10,000 m² = 1 ha = 4 Iraqi Donum)
        val lat0 = 33.3152
        val lon0 = 44.3661
        val dLat = 100.0 / 110909.0
        val dLon = 100.0 / (111320.0 * cos(Math.toRadians(lat0)))
        val square = listOf(
            V180ProMath.LatLon(lat0, lon0),
            V180ProMath.LatLon(lat0, lon0 + dLon),
            V180ProMath.LatLon(lat0 + dLat, lon0 + dLon),
            V180ProMath.LatLon(lat0 + dLat, lon0)
        )

        val perimeter = V180ProMath.computePathDistanceMeters(square, closePolygon = true)
        assertEquals(400.0, perimeter, 4.0)

        val breakdown = V180ProMath.computeAreaBreakdown(square)
        assertEquals(10000.0, breakdown.squareMeters, 150.0)
        assertEquals(1.0, breakdown.hectares, 0.02)
        assertEquals(4.0, breakdown.iraqiDonums, 0.08)
        assertEquals(2.471, breakdown.acres, 0.05)
    }

    @Test
    fun proCoordinates_utmMgrsPlusCode_areAccurate() {
        // Baghdad (33.3152° N, 44.3661° E) -> UTM Zone 38S, Easting ~441016, Northing ~3686464
        val utm = ProCoordinatesMath.latLonToUtm(33.3152, 44.3661)
        assertEquals(38, utm.zone)
        assertEquals('S', utm.band)
        assertEquals(441016.0, utm.eastingMeters, 120.0)
        assertEquals(3686464.0, utm.northingMeters, 120.0)

        // Norway special zone 32V (Bergen: 60.39, 5.32)
        val norway = ProCoordinatesMath.latLonToUtm(60.39, 5.32)
        assertEquals(32, norway.zone)
        assertEquals('V', norway.band)

        // MGRS format check
        val mgrs = ProCoordinatesMath.latLonToMgrs(33.3152, 44.3661)
        assertTrue("Unexpected MGRS: $mgrs", mgrs.startsWith("38S "))
        assertEquals(4, mgrs.split(" ").size)

        // Google Plus Code format check (10 chars + '+' at index 8)
        val plus = ProCoordinatesMath.latLonToPlusCode(33.3152, 44.3661)
        assertEquals(11, plus.length)
        assertEquals('+', plus[8])
        assertTrue("Unexpected Plus Code: $plus", plus.startsWith("8H56"))

        // HUD formatting for all 5 CoordinateFormats
        CoordinateFormat.entries.forEach { fmt ->
            val lines = ProCoordinatesMath.formatForHud(33.3152, 44.3661, fmt)
            assertTrue(lines.isNotEmpty())
        }
    }

    @Test
    fun barometerAltimeterAndWeatherTrend_workAccurately() {
        assertEquals(0.0, V180ProMath.pressureToAltitudeMeters(1013.25, 1013.25), 0.1)
        val alt1000 = V180ProMath.pressureToAltitudeMeters(898.75, 1013.25)
        assertEquals(1000.0, alt1000, 8.0)

        // Round-trip QNH calibration
        val qnh = V180ProMath.calibrateSeaLevelQnh(measuredPressureHpa = 1005.0, knownAltitudeMeters = 120.0)
        val recalcAlt = V180ProMath.pressureToAltitudeMeters(1005.0, qnh)
        assertEquals(120.0, recalcAlt, 0.5)

        // Pressure trend classification
        val t0 = 1_000_000L
        val hour = 3_600_000L
        val storm = V180ProMath.analyzePressureTrend(
            listOf(V180ProMath.PressureSample(t0, 1012.0f), V180ProMath.PressureSample(t0 + hour, 1009.5f))
        )
        assertEquals(V180ProMath.PressureTrend.RAPID_DROP_STORM, storm.trend)

        val rising = V180ProMath.analyzePressureTrend(
            listOf(V180ProMath.PressureSample(t0, 1010.0f), V180ProMath.PressureSample(t0 + hour, 1011.2f))
        )
        assertEquals(V180ProMath.PressureTrend.RISING_FAIR, rising.trend)
    }

    @Test
    fun stadiaRangefinder_distanceAndHeightAreInverses() {
        val span1x = V180ProMath.fractionToAngularSpanDeg(0.20, verticalFovDeg = 60.0, zoomRatio = 1.0)
        val span2x = V180ProMath.fractionToAngularSpanDeg(0.20, verticalFovDeg = 60.0, zoomRatio = 2.0)
        assertEquals(12.0, span1x, 0.01)
        assertEquals(6.0, span2x, 0.01)

        val dist = V180ProMath.stadiaDistanceMeters(knownHeightMeters = 1.70, angularSpanDeg = span1x)
        val recoveredHeight = V180ProMath.stadiaHeightMeters(knownDistanceMeters = dist, angularSpanDeg = span1x)
        assertEquals(1.70, recoveredHeight, 0.001)
    }

    @Test
    fun smartProfiles_preserveUserDataAndApplyPresets() {
        val wp = CustomWaypoint("1", "Home", 33.3, 44.3, 35.0, WaypointCategory.FAMILY)
        val base = CompassSettings(
            appLanguage = AppLanguage.KURDISH,
            cityNameLanguage = CityNameLanguage.JAPANESE,
            customWaypoints = listOf(wp),
            baroSeaLevelQnhHpa = 1018.5f
        )

        val astro = V180ProMath.applyProfile(base, CompassProfile.ASTRONOMY)
        assertEquals(UiVisualMode.NIGHT_VISION_RED, astro.uiVisualMode)
        assertEquals(SphereLayout.CELESTIAL_ASTROLABE, astro.sphereLayout)
        assertTrue(astro.showStarsOverlay)
        assertEquals(listOf(wp), astro.customWaypoints)
        assertEquals(AppLanguage.KURDISH, astro.appLanguage)
        assertEquals(CityNameLanguage.JAPANESE, astro.cityNameLanguage)

        val surv = V180ProMath.applyProfile(base, CompassProfile.SURVEYOR)
        assertEquals(CoordinateFormat.UTM, surv.coordinateFormat)
        assertTrue(surv.showAviationTape)
        assertEquals(SphereLayout.TACTICAL_RADAR, surv.sphereLayout)
        assertEquals(1018.5f, surv.baroSeaLevelQnhHpa, 0.01f)

        val cleared = V180ProMath.clearProfile(astro)
        assertEquals(null, cleared.activeProfile)
        assertEquals(UiVisualMode.LIGHT_WHITE, cleared.uiVisualMode)
        assertEquals(SphereLayout.CLASSIC_WIREFRAME, cleared.sphereLayout)
        assertTrue(cleared.showHorizonCities)
        assertEquals(listOf(wp), cleared.customWaypoints)
        assertEquals(AppLanguage.KURDISH, cleared.appLanguage)
        assertEquals(CityNameLanguage.JAPANESE, cleared.cityNameLanguage)
        assertEquals(1018.5f, cleared.baroSeaLevelQnhHpa, 0.01f)
    }

    @Test
    fun fullBackupSerializer_roundTripsAllSettingsAndRejectsGarbage() {
        val original = CompassSettings(
            appLanguage = AppLanguage.TURKISH,
            cityNameLanguage = CityNameLanguage.KURDISH,
            coordinateFormat = CoordinateFormat.MGRS,
            sphereLayout = SphereLayout.GEODESIC_DOME,
            sphereTheme = SphereTheme.ASTROLABE_GOLD,
            baroSeaLevelQnhHpa = 1020.4f,
            activeProfile = CompassProfile.HIKING,
            pinnedQuickTools = linkedSetOf(QuickTool.BALL_STYLE, QuickTool.BAROMETER, QuickTool.PANORAMA_360),
            parkedCarLocation = CityLocation("Parked Car", "Parked", 33.31, 44.36, arabicName = "موقع السيارة"),
            trackedCities = listOf(
                CityLocation("Baghdad", "Iraq", 33.3152, 44.3661, arabicName = "بغداد", localizedNames = mapOf("ckb" to "بەغدا"))
            ),
            routeStops = listOf(RouteStop("r1", "Erbil", 36.1911, 44.0092, "أربيل")),
            customWaypoints = listOf(CustomWaypoint("w1", "Camp", 36.5, 44.5, 1200.0, WaypointCategory.TRAVEL))
        )

        val json = CompassBackupSerializer.exportToJson(original, appVersion = "1.8.0")
        val restoredRes = CompassBackupSerializer.importFromJson(json)
        assertTrue(restoredRes.isSuccess)
        val summary = restoredRes.getOrThrow()
        assertEquals(1, summary.waypointCount)
        assertEquals(1, summary.trackedCityCount)
        assertEquals(1, summary.routeStopCount)
        assertTrue(summary.hasParkedCar)

        val s = summary.settings
        assertEquals(AppLanguage.TURKISH, s.appLanguage)
        assertEquals(CityNameLanguage.KURDISH, s.cityNameLanguage)
        assertEquals(CoordinateFormat.MGRS, s.coordinateFormat)
        assertEquals(SphereLayout.GEODESIC_DOME, s.sphereLayout)
        assertEquals(SphereTheme.ASTROLABE_GOLD, s.sphereTheme)
        assertEquals(1020.4f, s.baroSeaLevelQnhHpa, 0.01f)
        assertEquals(CompassProfile.HIKING, s.activeProfile)
        assertEquals("بەغدا", s.trackedCities.first().localizedNames["ckb"])
        assertEquals(WaypointCategory.TRAVEL, s.customWaypoints.first().category)

        assertFalse(CompassBackupSerializer.importFromJson("{\"format\":\"other\"}").isSuccess)
    }
}
