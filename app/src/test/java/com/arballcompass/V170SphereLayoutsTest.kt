package com.arballcompass

import com.arballcompass.gl.SphereGeometryBuilder
import com.arballcompass.model.QuickTool
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V170SphereLayoutsTest {

    @Test
    fun allSevenSphereLayouts_generateValidOpenGlBuffers() {
        assertTrue(SphereLayout.entries.size >= 9)

        for (layout in SphereLayout.entries) {
            val geom = SphereGeometryBuilder.build(layout)
            assertTrue("$layout horizon must be non-empty", geom.horizonVertexCount > 100)
            assertTrue("$layout horizon ticks must be non-empty", geom.horizonTicksVertexCount > 50)
            assertTrue("$layout north chevron must be non-empty", geom.northMeridianVertexCount > 0)
            assertTrue("$layout secondary north marker must be non-empty", geom.secondaryNorthMarkerVertexCount == 10)
        }

        // Minimal Horizon should keep elevation rings empty for zero sky clutter
        val minimal = SphereGeometryBuilder.build(SphereLayout.MINIMAL_HORIZON)
        assertEquals(0, minimal.elevationRingsVertexCount)
        assertEquals(0, minimal.polarCapsVertexCount)

        // Geodesic Dome frequency-2 icosphere has exactly 120 unique edges = 240 vertices
        val geodesic = SphereGeometryBuilder.build(SphereLayout.GEODESIC_DOME)
        assertEquals(240, geodesic.minorMeridiansVertexCount)

        // Celestial Astrolabe includes the tilted 23.5° golden ecliptic ring
        val astrolabe = SphereGeometryBuilder.build(SphereLayout.CELESTIAL_ASTROLABE)
        assertEquals(240, astrolabe.accentRingsVertexCount)

        // Aviation Ladder builds pitch bars in elevationRings
        val aviation = SphereGeometryBuilder.build(SphereLayout.AVIATION_LADDER)
        assertTrue(aviation.elevationRingsVertexCount > 300)
    }

    @Test
    fun allNineSphereThemesAndQuickToolBallStyle_areConfigured() {
        assertEquals(9, SphereTheme.entries.size)
        for (theme in SphereTheme.entries) {
            assertEquals(4, theme.primaryRgba.size)
            assertEquals(4, theme.horizonRgba.size)
            assertEquals(4, theme.northRgba.size)
        }
        assertTrue(QuickTool.BALL_STYLE in QuickTool.defaultPinned)
    }
}
