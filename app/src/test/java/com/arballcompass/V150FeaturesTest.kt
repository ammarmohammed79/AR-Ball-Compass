package com.arballcompass

import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.GeoShareParser
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.geo.QrCodeGenerator
import com.arballcompass.geo.QrImageDecoder
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QuickTool
import com.arballcompass.model.RouteStop
import com.arballcompass.model.WaypointCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V150FeaturesTest {

    @Test
    fun speedometerAndEta_formatCorrectlyAcrossUnits() {
        assertEquals("36.0 km/h", NavigationExtrasMath.formatSpeed(10f, DistanceUnit.KILOMETERS))
        assertEquals("22.4 mph", NavigationExtrasMath.formatSpeed(10f, DistanceUnit.MILES))
        assertEquals("19.4 kn", NavigationExtrasMath.formatSpeed(10f, DistanceUnit.NAUTICAL_MILES))

        // Stationary returns null / "--"
        assertNull(NavigationExtrasMath.computeEtaMinutes(5.0, 0.1f))
        assertEquals("--", NavigationExtrasMath.formatEta(null))

        // 6 km at 10 m/s (36 km/h) = 10 minutes
        val etaMin = NavigationExtrasMath.computeEtaMinutes(6.0, 10f)
        assertNotNull(etaMin)
        assertEquals(10.0, etaMin!!, 0.1)
        assertEquals("10m", NavigationExtrasMath.formatEta(etaMin))
        assertEquals("1h 30m", NavigationExtrasMath.formatEta(90.0))
    }

    @Test
    fun multiStopRoute_evaluatesLegTotalAndAutoAdvance() {
        val stops = listOf(
            RouteStop("s1", "Stop 1", 33.3152, 44.3661),
            RouteStop("s2", "Stop 2", 33.3252, 44.3661),
            RouteStop("s3", "Stop 3", 33.3352, 44.3661)
        )

        // User is right at Stop 1 (within 35m arrival radius)
        val arrived = NavigationExtrasMath.evaluateRouteProgress(
            userLat = 33.31525,
            userLon = 44.3661,
            stops = stops,
            activeIndex = 0,
            arrivalRadiusMeters = 35
        )
        assertNotNull(arrived)
        assertTrue(arrived!!.arrivedAtCurrentStop)
        assertTrue(arrived.hasNextStop)
        assertTrue("Total remaining distance should include subsequent legs (~2.2 km)", arrived.totalRemainingKm > 2.0)

        // Advance to Stop 2
        val leg2 = NavigationExtrasMath.evaluateRouteProgress(
            userLat = 33.31525,
            userLon = 44.3661,
            stops = stops,
            activeIndex = 1,
            arrivalRadiusMeters = 35
        )
        assertNotNull(leg2)
        assertFalse(leg2!!.arrivedAtCurrentStop)
        assertEquals("Stop 2", leg2.activeStop.name)
    }

    @Test
    fun mapTileMath_roundTripsWebMercatorCoordinatesAccurately() {
        val baghdadLat = 33.3152
        val baghdadLon = 44.3661
        val zoom = 14
        val (tx, ty) = NavigationExtrasMath.latLonToTileXY(baghdadLat, baghdadLon, zoom)
        val (latBack, lonBack) = NavigationExtrasMath.tileXYToLatLon(tx, ty, zoom)
        assertEquals(baghdadLat, latBack, 1e-4)
        assertEquals(baghdadLon, lonBack, 1e-4)
    }

    @Test
    fun qrCodeEndToEnd_generatedMatrixDecodesBackViaZxingScanner() {
        val payload = QrCodeGenerator.buildLocationQrPayload(
            name = "Erbil",
            latitude = 36.1911,
            longitude = 44.0092,
            format = QrCodeGenerator.QrLinkFormat.GEO_URI
        )
        val matrix = QrCodeGenerator.encode(payload)

        // Render QR matrix to a simulated CameraX Y-plane greyscale luminance image (with quiet zone)
        val quiet = 6
        val scale = 4
        val w = (matrix.size + quiet * 2) * scale
        val h = w
        val yBytes = ByteArray(w * h) { 0xF0.toByte() } // bright white background
        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                if (matrix.get(mx, my)) {
                    for (dy in 0 until scale) {
                        val row = ((my + quiet) * scale + dy) * w + (mx + quiet) * scale
                        for (dx in 0 until scale) {
                            yBytes[row + dx] = 0x10.toByte() // dark module
                        }
                    }
                }
            }
        }

        val decodedText = QrImageDecoder.decodeFromLuminance(yBytes, w, h)
        assertEquals("ZXing scanner must decode our pure-Kotlin QR code cleanly", payload, decodedText)

        val parsed = GeoShareParser.parseSharedLocation(decodedText)
        assertNotNull(parsed)
        assertEquals("Erbil", parsed!!.name)
        assertEquals(36.1911, parsed.latitude, 1e-4)
    }

    @Test
    fun waypointCategoryFiltering_andActiveRouteStopMarkerWork() {
        val wps = listOf(
            CustomWaypoint("1", "Office", 33.32, 44.37, category = WaypointCategory.WORK),
            CustomWaypoint("2", "Camp", 33.34, 44.39, category = WaypointCategory.TRAVEL)
        )
        val stop = RouteStop("r1", "Checkpoint A", 33.35, 44.40)

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = 33.3152,
            userLon = 44.3661,
            allCities = emptyList(),
            trackedCities = emptyList(),
            showHorizonCities = false,
            horizonRangeKm = 500.0,
            customWaypoints = wps,
            hiddenWaypointCategories = setOf(WaypointCategory.WORK),
            activeRouteStop = stop
        )

        assertTrue(markers.any { it.kind == MarkerKind.ACTIVE_ROUTE_STOP && it.city.name == "Checkpoint A" })
        assertTrue(markers.any { it.kind == MarkerKind.CUSTOM_WAYPOINT && it.city.name == "Camp" && it.waypointCategory == WaypointCategory.TRAVEL })
        assertFalse("Hidden WORK category waypoint must be filtered out", markers.any { it.city.name == "Office" })
    }

    @Test
    fun audioSonarGuidance_scalesTempoAndBuildsBilingualUtterance() {
        val lockedMs = NavigationExtrasMath.computeSonarIntervalMs(1.5f)
        val closeMs = NavigationExtrasMath.computeSonarIntervalMs(10f)
        val farMs = NavigationExtrasMath.computeSonarIntervalMs(40f)
        val behindMs = NavigationExtrasMath.computeSonarIntervalMs(120f)

        assertNotNull(lockedMs)
        assertNotNull(closeMs)
        assertNotNull(farMs)
        assertTrue(lockedMs!! < closeMs!!)
        assertTrue(closeMs < farMs!!)
        assertNull(behindMs)

        val arText = NavigationExtrasMath.buildVoiceGuidanceUtterance(
            headingDeg = 245f,
            cardinal = "SW",
            targetName = "بغداد",
            signedTargetDeltaDeg = -12f,
            targetDistanceKm = 15.0,
            distanceUnit = DistanceUnit.KILOMETERS,
            appLang = AppLanguage.ARABIC
        )
        assertTrue(arText.contains("بغداد"))
        assertTrue(arText.contains("يسار"))

        assertTrue(QuickTool.FREEZE_FRAME in QuickTool.entries)
        assertTrue(QuickTool.QR_SCANNER in QuickTool.entries)
        assertTrue(QuickTool.MAP_PICKER in QuickTool.entries)
        assertTrue(QuickTool.QUICK_SEARCH in QuickTool.entries)
        assertTrue(QuickTool.ROUTE_PLANNER in QuickTool.entries)
        assertTrue(QuickTool.AUDIO_GUIDANCE in QuickTool.entries)
    }
}
