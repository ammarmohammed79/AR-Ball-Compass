package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.GpxKmlSerializer
import com.arballcompass.geo.V180ProMath
import com.arballcompass.geo.V200ProMath
import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.FieldLogEntry
import com.arballcompass.model.HorizonLabelScale
import com.arballcompass.model.QuickTool
import com.arballcompass.model.RouteStop
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.UiVisualMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class V200FeaturesTest {

    @Test
    fun forwardGeodesicProjectionMatchesInverseGeoMath() {
        // Project 111.195 km due North from Baghdad (33.3152, 44.3661) -> ~ +1.0° latitude
        val pNorth = V200ProMath.projectDestination(33.3152, 44.3661, 0.0, 111_195.0)
        assertEquals(34.3152, pNorth.latitude, 0.01)
        assertEquals(44.3661, pNorth.longitude, 0.01)

        // General oblique projection: 25 km at 135° SE
        val pSe = V200ProMath.projectDestination(33.3152, 44.3661, 135.0, 25_000.0)
        val distBackKm = GeoMath.distanceKm(33.3152, 44.3661, pSe.latitude, pSe.longitude)
        val bearingBack = GeoMath.initialBearingDeg(33.3152, 44.3661, pSe.latitude, pSe.longitude)
        assertEquals(25.0, distBackKm, 0.05)
        assertEquals(135.0, bearingBack.toDouble(), 0.2)
    }

    @Test
    fun fieldLogCsvExportEscapesCommasAndQuotes() {
        val entries = listOf(
            FieldLogEntry(
                id = "e1",
                timestampMs = 1_767_225_600_000L,
                title = "Ridge, North \"A\"",
                note = "Clear sky, wind NE",
                latitude = 36.1911,
                longitude = 44.0092,
                altitudeMeters = 420.5,
                headingDeg = 88.4f,
                pitchDeg = 3.2f,
                rollDeg = -0.5f,
                pressureHpa = 1011.25f
            )
        )
        val csv = V200ProMath.exportFieldLogCsv(entries)
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("timestamp_utc,title,latitude,longitude"))
        assertTrue(lines[1].contains("\"Ridge, North \"\"A\"\"\""))
        assertTrue(lines[1].contains("1011.25"))
        assertTrue(lines[1].contains("\"Clear sky, wind NE\""))
    }

    @Test
    fun kmlExportAndRoundTripImportWithDeduplication() {
        val wp = CustomWaypoint("w1", "Camp Alpha", 36.50, 44.20, 1250.0)
        val city = CityLocation("Erbil", "Iraq", 36.1911, 44.0092, 412)
        val stops = listOf(
            RouteStop("r1", "Start", 36.19, 44.01),
            RouteStop("r2", "Summit", 36.68, 44.98)
        )
        val trail = listOf(
            BacktrackPoint(36.19, 44.01, 410.0, 1000L),
            BacktrackPoint(36.20, 44.02, 430.0, 2000L)
        )

        val kml = GpxKmlSerializer.exportKml(listOf(wp), listOf(city), stops, trail)
        assertTrue(kml.contains("<kml xmlns=\"http://www.opengis.net/kml/2.2\">"))
        assertTrue(kml.contains("<Placemark>"))
        assertTrue(kml.contains("<LineString>"))
        assertTrue(kml.contains("44.200000,36.500000,1250.0"))

        val imported = GpxKmlSerializer.importWaypoints(kml)
        // Only point Placemarks imported (Camp Alpha + Erbil), not LineStrings
        assertEquals(2, imported.size)
        assertTrue(imported.any { it.name == "Camp Alpha" })

        val merged = GpxKmlSerializer.deduplicateWaypoints(listOf(wp), imported)
        // Camp Alpha deduplicated -> total = 2 (Camp Alpha + Erbil)
        assertEquals(2, merged.size)

        val gpx = GpxKmlSerializer.exportGpx(listOf(wp), trail, listOf(city), stops)
        assertTrue(gpx.contains("<rte>"))
        assertTrue(gpx.contains("Tracked Target"))
    }

    @Test
    fun customSmartProfilesCaptureApplyAndClearSafely() {
        val base = CompassSettings(
            uiVisualMode = UiVisualMode.NIGHT_VISION_RED,
            sphereLayout = SphereLayout.HEX_HONEYCOMB,
            horizonLabelScale = HorizonLabelScale.SMALL,
            showCelestialEquator = true,
            customWaypoints = listOf(CustomWaypoint("wp1", "Base", 33.3, 44.3))
        )
        val captured = V200ProMath.captureCustomProfile("Night Recon", base, id = "cp1")
        assertEquals("Night Recon", captured.name)
        assertEquals(SphereLayout.HEX_HONEYCOMB, captured.sphereLayout)
        assertEquals(HorizonLabelScale.SMALL, captured.horizonLabelScale)
        assertTrue(captured.showCelestialEquator)

        val fresh = CompassSettings(customWaypoints = base.customWaypoints)
        val applied = V200ProMath.applyCustomProfile(fresh, captured)
        assertNull(applied.activeProfile)
        assertEquals("cp1", applied.activeCustomProfileId)
        assertEquals(SphereLayout.HEX_HONEYCOMB, applied.sphereLayout)
        assertEquals(1, applied.customWaypoints.size)

        val cleared = V180ProMath.clearProfile(applied)
        assertNull(cleared.activeProfile)
        assertNull(cleared.activeCustomProfileId)
        assertEquals(HorizonLabelScale.MEDIUM, cleared.horizonLabelScale)
        assertFalse(cleared.showCelestialEquator)
        assertEquals(1, cleared.customWaypoints.size)
    }

    @Test
    fun reorderPinnedQuickToolsAndProximityAlerts() {
        val initial = linkedSetOf(QuickTool.BALL_STYLE, QuickTool.PROFILES, QuickTool.RADAR_SCOPE)
        val movedUp = V200ProMath.movePinnedTool(initial, QuickTool.RADAR_SCOPE, -1).toList()
        assertEquals(listOf(QuickTool.BALL_STYLE, QuickTool.RADAR_SCOPE, QuickTool.PROFILES), movedUp)

        val movedTop = V200ProMath.movePinnedTool(movedUp.toCollection(LinkedHashSet()), QuickTool.RADAR_SCOPE, -1).toList()
        assertEquals(listOf(QuickTool.RADAR_SCOPE, QuickTool.BALL_STYLE, QuickTool.PROFILES), movedTop)

        val targets = listOf(
            V200ProMath.ProximityTarget("near", "Car", 33.3155, 44.3661),
            V200ProMath.ProximityTarget("far", "Erbil", 36.1911, 44.0092)
        )
        val hits1 = V200ProMath.evaluateProximityAlerts(33.3152, 44.3661, targets, 250, emptySet())
        assertEquals(1, hits1.size)
        assertEquals("near", hits1.first().target.id)
        assertTrue(hits1.first().distanceMeters < 100.0)

        // Already alerted target is not re-triggered
        val hits2 = V200ProMath.evaluateProximityAlerts(33.3152, 44.3661, targets, 250, setOf("near"))
        assertTrue(hits2.isEmpty())
    }

    @Test
    fun horizonDistanceCelestialEquatorAndBackupRoundTrip() {
        val hm = V200ProMath.computeHorizonMetrics(100.0)
        assertEquals(35.7, hm.geometricDistanceKm, 0.2)
        assertEquals(38.4, hm.opticalDistanceKm, 0.2)
        assertTrue(hm.dipAngleDeg > 0.25)

        val eq = V200ProMath.computeCelestialEquatorArc(33.0, steps = 144)
        assertEquals(145, eq.size)
        // Meridian transit altitude at lat=33°N should be 90° - 33° = 57° due South (180°)
        val peak = eq.maxBy { it.altitudeDeg }
        assertEquals(57.0f, peak.altitudeDeg, 0.6f)
        assertTrue(abs(peak.azimuthDeg - 180f) < 3f)

        // Full v2.0 JSON backup round-trip
        val cp = V200ProMath.captureCustomProfile("My Preset", CompassSettings(sphereLayout = SphereLayout.GYRO_GIMBAL), id = "p99")
        val log = FieldLogEntry("l1", 1_767_225_600_000L, "Site 1", "Note", 33.3, 44.3, 40.0, 120f, 2f, 0f, 1012.5f)
        val settings = CompassSettings(
            activeCustomProfileId = "p99",
            customProfiles = listOf(cp),
            fieldLogEntries = listOf(log),
            proximityAlertEnabled = true,
            proximityAlertRadiusMeters = 500,
            showAimLoupe = true,
            horizonLabelScale = HorizonLabelScale.LARGE,
            showCelestialEquator = true,
            showHorizonDistance = false
        )
        val json = CompassBackupSerializer.exportToJson(settings, "2.0.0")
        val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
        assertEquals("p99", restored.activeCustomProfileId)
        assertEquals(1, restored.customProfiles.size)
        assertEquals("My Preset", restored.customProfiles.first().name)
        assertEquals(1, restored.fieldLogEntries.size)
        assertEquals("Site 1", restored.fieldLogEntries.first().title)
        assertTrue(restored.proximityAlertEnabled)
        assertEquals(500, restored.proximityAlertRadiusMeters)
        assertTrue(restored.showAimLoupe)
        assertEquals(HorizonLabelScale.LARGE, restored.horizonLabelScale)
        assertTrue(restored.showCelestialEquator)
        assertFalse(restored.showHorizonDistance)
    }
}
