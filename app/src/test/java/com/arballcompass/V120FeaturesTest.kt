package com.arballcompass

import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.GeoShareParser
import com.arballcompass.geo.GpxKmlSerializer
import com.arballcompass.geo.StarCatalog
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class V120FeaturesTest {

    @Test
    fun antiOverlapDecluttering_guaranteesZeroOverlappingHorizonPillsInDenseNajafNorthCone() {
        // Real coordinates from user screenshot: Najaf looking North across dense Iraqi cities & peaks
        val najafLat = 32.00161
        val najafLon = 44.34744
        val baghdad = WorldCitiesDatabase.cities.first { it.name == "Baghdad" }

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = najafLat,
            userLon = najafLon,
            allCities = WorldCitiesDatabase.cities,
            trackedCities = listOf(baghdad),
            showHorizonCities = true,
            horizonRangeKm = 600.0,
            showMountainPeaks = true,
            peaks = WorldCitiesDatabase.famousPeaks,
            observerAltitudeMeters = 64.0,
            truePeakElevation = true,
            distanceUnit = DistanceUnit.KILOMETERS,
            cityNameLanguage = CityNameLanguage.ENGLISH,
            zoomRatio = 1f
        )

        assertTrue("Baghdad tracked target must always be present", markers.any { it.city.name == "Baghdad" && it.isTrackedTarget })
        assertTrue("Multiple decluttered horizon cities should be present", markers.size >= 8)

        // Verify ZERO 2D angular rectangle overlaps between any pair of placed horizon markers!
        for (i in markers.indices) {
            for (j in i + 1 until markers.size) {
                val a = markers[i]
                val b = markers[j]
                val halfA = GeoMath.estimatePillHalfWidthDeg(a, DistanceUnit.KILOMETERS, CityNameLanguage.ENGLISH, 1f)
                val halfB = GeoMath.estimatePillHalfWidthDeg(b, DistanceUnit.KILOMETERS, CityNameLanguage.ENGLISH, 1f)
                val vertClose = abs(a.elevationDeg - b.elevationDeg) < 3.6f
                val horizOverlap = GeoMath.angularDiffDeg(a.trueBearingDeg, b.trueBearingDeg) < (halfA + halfB + 1.4f)
                assertTrue(
                    "Overlap detected between ${a.city.name} (az=${a.trueBearingDeg}, el=${a.elevationDeg}) and ${b.city.name} (az=${b.trueBearingDeg}, el=${b.elevationDeg})",
                    !(vertClose && horizOverlap)
                )
            }
        }
    }

    @Test
    fun true3dPeakElevationAngle_accountsForHeightAndEarthCurvature() {
        // Viewing 3611m peak from 600m altitude at 20 km distance -> ~8.5° above horizon
        val closeElev = GeoMath.computeTrueElevationAngleDeg(
            observerAltMeters = 600.0,
            targetAltMeters = 3611.0,
            distanceKm = 20.0
        )
        assertTrue("Expected ~8.5° elevation at 20 km, got $closeElev", closeElev in 7.5f..9.5f)

        // Viewing same peak from 500 km away -> Earth curvature pushes it below horizon (< 0°)
        val farElev = GeoMath.computeTrueElevationAngleDeg(
            observerAltMeters = 64.0,
            targetAltMeters = 3611.0,
            distanceKm = 500.0
        )
        assertTrue("Expected negative elevation at 500 km due to Earth curvature, got $farElev", farElev < 0f)
    }

    @Test
    fun celestialSnapshot_computesMoonPathSunriseSunsetAndGoldenHour() {
        val tz = TimeZone.getTimeZone("Asia/Baghdad")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val snap = CelestialMath.computeSnapshot(33.3152, 44.3661, cal.timeInMillis, tz)

        assertEquals(97, snap.sunPathPoints.size)
        assertEquals(49, snap.moonPathPoints.size)
        assertNotNull("Sunrise should be detected for Baghdad summer solstice", snap.sunrise)
        assertNotNull("Sunset should be detected for Baghdad summer solstice", snap.sunset)
        assertTrue("Sunrise azimuth should be ENE (~60°..70°)", snap.sunrise!!.azimuthDeg in 55f..75f)
        assertTrue("Sunset azimuth should be WNW (~290°..305°)", snap.sunset!!.azimuthDeg in 285f..305f)
    }

    @Test
    fun starCatalog_polarisNearTrueNorthAtObserverLatitude() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 26, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sky = StarCatalog.computeVisibleSky(33.3152, 44.3661, cal.timeInMillis)
        val polaris = sky.visibleStars.firstOrNull { it.star.isPolaris }
        assertNotNull("Polaris must be visible in Iraq night sky", polaris)
        // Polaris altitude equals observer latitude (~33.3° ± 1.5°), azimuth within ~2° of True North
        assertEquals(33.3f, polaris!!.altitudeDeg, 2.0f)
        assertTrue(
            "Polaris azimuth should be near 0°/360°, got ${polaris.azimuthDeg}",
            polaris.azimuthDeg < 3f || polaris.azimuthDeg > 357f
        )
        assertTrue("Constellation lines should be populated", sky.constellationSegments.isNotEmpty())
    }

    @Test
    fun arabicCityNamesAndSearch_workOffline() {
        val baghdad = WorldCitiesDatabase.cities.first { it.name == "Baghdad" }
        assertEquals("بغداد", baghdad.displayName(CityNameLanguage.ARABIC))
        assertEquals("Baghdad", baghdad.displayName(CityNameLanguage.ENGLISH))

        val arabicSearch = WorldCitiesDatabase.searchOffline("النجف")
        assertTrue("Arabic search for النجف should match Najaf", arabicSearch.any { it.name == "Najaf" })

        val peak = WorldCitiesDatabase.famousPeaks.first { it.name == "Mt. Halgurd" }
        assertEquals("جبل هلكورد", peak.displayName(CityNameLanguage.ARABIC))
    }

    @Test
    fun nauticalMilesAndNatoMils_formatAccurately() {
        assertEquals("100 NM", GeoMath.formatDistance(185.2, DistanceUnit.NAUTICAL_MILES))
        assertEquals(1600, GeoMath.degreesToNatoMils(90f))
        assertEquals(3200, GeoMath.degreesToNatoMils(180f))
        assertEquals("1600 mil", GeoMath.formatHeading(90f, AngleUnit.MILS_6400))
    }

    @Test
    fun geoShareParser_parsesGoogleMapsWhatsAppAndGeoUris() {
        val geo = GeoShareParser.parseSharedLocation("geo:32.00161,44.34744?q=32.00161,44.34744(Najaf+Camp)")
        assertNotNull(geo)
        assertEquals(32.00161, geo!!.latitude, 1e-4)
        assertEquals(44.34744, geo.longitude, 1e-4)
        assertEquals("Najaf Camp", geo.name)

        val gmaps = GeoShareParser.parseSharedLocation("https://www.google.com/maps/place/Baghdad/@33.3152,44.3661,12z")
        assertNotNull(gmaps)
        assertEquals(33.3152, gmaps!!.latitude, 1e-4)
        assertEquals(44.3661, gmaps.longitude, 1e-4)

        val plain = GeoShareParser.parseSharedLocation("Meet me here: 36.1911, 44.0092")
        assertNotNull(plain)
        assertEquals(36.1911, plain!!.latitude, 1e-4)
        assertEquals(44.0092, plain.longitude, 1e-4)
    }

    @Test
    fun gpxAndKmlSerializer_roundTripsWaypointsCleanly() {
        val original = listOf(
            CustomWaypoint("1", "Camp Alpha", 36.7317, 44.8639, 1850.0),
            CustomWaypoint("2", "Parked Car", 32.0016, 44.3474, 64.0)
        )
        val trail = listOf(
            BacktrackPoint(32.0016, 44.3474, 64.0, 1_700_000_000_000L),
            BacktrackPoint(32.0026, 44.3484, 65.0, 1_700_000_060_000L)
        )
        val gpx = GpxKmlSerializer.exportGpx(original, trail)
        assertTrue(gpx.contains("<trkpt"))

        val importedGpx = GpxKmlSerializer.importWaypoints(gpx)
        assertEquals(2, importedGpx.size)
        assertEquals("Camp Alpha", importedGpx[0].name)
        assertEquals(36.7317, importedGpx[0].latitude, 1e-4)

        val kmlSample = """
            <kml><Document>
              <Placemark><name>Halgurd Base</name><Point><coordinates>44.8639,36.7317,2200</coordinates></Point></Placemark>
            </Document></kml>
        """.trimIndent()
        val importedKml = GpxKmlSerializer.importWaypoints(kmlSample)
        assertEquals(1, importedKml.size)
        assertEquals("Halgurd Base", importedKml[0].name)
        assertEquals(36.7317, importedKml[0].latitude, 1e-4)
        assertEquals(44.8639, importedKml[0].longitude, 1e-4)
    }
}
