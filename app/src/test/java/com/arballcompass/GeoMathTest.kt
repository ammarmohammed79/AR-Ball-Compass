package com.arballcompass

import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.CityLocation
import com.arballcompass.model.DistanceUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {

    // Reference coordinates: Baghdad
    private val baghdadLat = 33.3152
    private val baghdadLon = 44.3661

    @Test
    fun distanceAndBearing_baghdadToErbilBasraMakkah() {
        val erbil = WorldCitiesDatabase.cities.first { it.name == "Erbil" }
        val erbilDist = GeoMath.distanceKm(baghdadLat, baghdadLon, erbil.latitude, erbil.longitude)
        val erbilBearing = GeoMath.initialBearingDeg(baghdadLat, baghdadLon, erbil.latitude, erbil.longitude)
        assertEquals(321.0, erbilDist, 10.0)
        assertTrue("Expected Erbil nearly due North (~354°), got $erbilBearing", erbilBearing > 348f || erbilBearing < 5f)

        val basra = WorldCitiesDatabase.cities.first { it.name == "Basra" }
        val basraDist = GeoMath.distanceKm(baghdadLat, baghdadLon, basra.latitude, basra.longitude)
        val basraBearing = GeoMath.initialBearingDeg(baghdadLat, baghdadLon, basra.latitude, basra.longitude)
        assertEquals(449.0, basraDist, 12.0)
        assertEquals(133f, basraBearing, 5f)

        val makkah = WorldCitiesDatabase.cities.first { it.name == "Makkah" }
        val makkahDist = GeoMath.distanceKm(baghdadLat, baghdadLon, makkah.latitude, makkah.longitude)
        val makkahBearing = GeoMath.initialBearingDeg(baghdadLat, baghdadLon, makkah.latitude, makkah.longitude)
        assertEquals(1395.0, makkahDist, 20.0)
        assertEquals(200f, makkahBearing, 4f)
    }

    @Test
    fun horizonRangeFiltering_respects600KmAndAlwaysIncludesTrackedTargets() {
        val makkah = WorldCitiesDatabase.cities.first { it.name == "Makkah" }
        val london = WorldCitiesDatabase.cities.first { it.name == "London" }

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = baghdadLat,
            userLon = baghdadLon,
            allCities = WorldCitiesDatabase.cities,
            trackedCities = listOf(makkah, london),
            showHorizonCities = true,
            horizonRangeKm = 600.0
        )

        val names = markers.map { it.city.name }.toSet()
        // Within 600 km of Baghdad
        assertTrue("Erbil should appear within 600 km", "Erbil" in names)
        assertTrue("Basra should appear within 600 km", "Basra" in names)
        // Beyond 600 km and not tracked -> excluded
        assertFalse("Cairo should be outside 600 km range", "Cairo" in names)
        assertFalse("Tehran (~695 km) should be outside 600 km range", "Tehran" in names)
        // Tracked targets beyond 600 km -> MUST appear with isTrackedTarget = true
        assertTrue(markers.any { it.city.name == "Makkah" && it.isTrackedTarget })
        assertTrue(markers.any { it.city.name == "London" && it.isTrackedTarget })
    }

    @Test
    fun overlappingAzimuthCities_receiveDistinctElevationTiers() {
        // Two cities directly north at nearly identical azimuth
        val c1 = CityLocation("NearNorth", "Test", 34.3152, 44.3661)
        val c2 = CityLocation("FarNorth", "Test", 35.3152, 44.3661)

        val markers = GeoMath.computeVisibleCityMarkers(
            userLat = baghdadLat,
            userLon = baghdadLon,
            allCities = listOf(c1, c2),
            trackedCities = emptyList(),
            showHorizonCities = true,
            horizonRangeKm = 600.0
        )

        assertEquals(2, markers.size)
        assertNotEquals(markers[0].elevationDeg, markers[1].elevationDeg)
    }

    @Test
    fun offlineSearchAndDistanceFormatters_workAsExpected() {
        val meccaMatch = WorldCitiesDatabase.searchOffline("mecca")
        assertTrue(meccaMatch.any { it.name == "Makkah" })

        val arbilMatch = WorldCitiesDatabase.searchOffline("arbil")
        assertTrue(arbilMatch.any { it.name == "Erbil" })

        assertEquals("600 km", GeoMath.formatDistance(600.0, DistanceUnit.KILOMETERS))
        assertEquals("1,395 km", GeoMath.formatDistance(1395.0, DistanceUnit.KILOMETERS))
        assertEquals("373 mi", GeoMath.formatDistance(600.0, DistanceUnit.MILES))
    }
}
