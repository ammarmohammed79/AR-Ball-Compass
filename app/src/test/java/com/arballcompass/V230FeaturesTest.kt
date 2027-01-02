package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.geo.V230ProMath
import com.arballcompass.model.BottomBarStyle
import com.arballcompass.model.CompassSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V230FeaturesTest {

    @Test
    fun bottomBarStylesHaveFourUniqueVariants() {
        val entries = BottomBarStyle.entries
        assertEquals(4, entries.size)
        assertEquals(listOf("B1", "B2", "B3", "B4"), entries.map { it.code })
        assertEquals(BottomBarStyle.CLASSIC_FULL, CompassSettings().bottomBarStyle)
    }

    @Test
    fun hapticSteeringComputesLeftRightOnCourseAndWraparound() {
        // Wraparound across North: current 355°, target 15° -> +20° RIGHT
        val right = V230ProMath.computeSteeringCommand(currentAzimuthDeg = 355f, targetAzimuthDeg = 15f)
        assertEquals(V230ProMath.SteeringDirection.TURN_RIGHT, right.direction)
        assertEquals(20f, right.signedDeltaDeg, 0.01f)

        // Wraparound counter-clockwise: current 10°, target 345° -> -25° LEFT
        val left = V230ProMath.computeSteeringCommand(currentAzimuthDeg = 10f, targetAzimuthDeg = 345f)
        assertEquals(V230ProMath.SteeringDirection.TURN_LEFT, left.direction)
        assertEquals(-25f, left.signedDeltaDeg, 0.01f)

        // Inside deadband -> ON_COURSE
        val onCourse = V230ProMath.computeSteeringCommand(currentAzimuthDeg = 120f, targetAzimuthDeg = 124f, deadbandDeg = 7f)
        assertEquals(V230ProMath.SteeringDirection.ON_COURSE, onCourse.direction)
    }

    @Test
    fun ghostPhotoAlignmentDetectsExactLockAndDeltas() {
        val aligned = V230ProMath.computeGhostAlignment(
            currentAzimuthDeg = 91f,
            currentPitchDeg = 11f,
            currentZoom = 1.5f,
            refAzimuthDeg = 90f,
            refPitchDeg = 10f,
            refZoom = 1.5f
        )
        assertTrue(aligned.isFullyAligned)

        val off = V230ProMath.computeGhostAlignment(
            currentAzimuthDeg = 100f,
            currentPitchDeg = 0f,
            currentZoom = 1.0f,
            refAzimuthDeg = 90f,
            refPitchDeg = 12f,
            refZoom = 2.0f
        )
        assertFalse(off.isFullyAligned)
        assertEquals(-10f, off.deltaAzimuthDeg, 0.01f)
        assertEquals(12f, off.deltaPitchDeg, 0.01f)
        assertEquals(1.0f, off.deltaZoom, 0.01f)
    }

    @Test
    fun ambientLightLuxHysteresisPreventsFlicker() {
        // Dark switches Light -> Night Red
        assertEquals(
            V230ProMath.LuxNightAction.SWITCH_TO_NIGHT_RED,
            V230ProMath.evaluateAutoNightMode(ambientLux = 4f, currentlyNightRed = false, darkThresholdLux = 8f, brightThresholdLux = 30f)
        )
        // Inside hysteresis band (15 lx) keeps current state in BOTH directions
        assertEquals(
            V230ProMath.LuxNightAction.KEEP_CURRENT,
            V230ProMath.evaluateAutoNightMode(ambientLux = 15f, currentlyNightRed = true, darkThresholdLux = 8f, brightThresholdLux = 30f)
        )
        assertEquals(
            V230ProMath.LuxNightAction.KEEP_CURRENT,
            V230ProMath.evaluateAutoNightMode(ambientLux = 15f, currentlyNightRed = false, darkThresholdLux = 8f, brightThresholdLux = 30f)
        )
        // Bright switches Night Red -> Light
        assertEquals(
            V230ProMath.LuxNightAction.SWITCH_TO_LIGHT_WHITE,
            V230ProMath.evaluateAutoNightMode(ambientLux = 55f, currentlyNightRed = true, darkThresholdLux = 8f, brightThresholdLux = 30f)
        )
    }

    @Test
    fun pointToPointGeodesicDistanceBearingAndMidpoint() {
        // Equator test: (0, 0) to (0, 10) -> ~1111.95 km, Fwd 90°, Back 270°, Midpoint (0, 5)
        val eq = V230ProMath.computePointToPoint(0.0, 0.0, 0.0, 10.0)
        assertEquals(1111.95, eq.distanceKm, 1.0)
        assertEquals(90.0, eq.forwardBearingDeg, 0.1)
        assertEquals(270.0, eq.backBearingDeg, 0.1)
        assertEquals(0.0, eq.midpointLat, 0.01)
        assertEquals(5.0, eq.midpointLon, 0.01)
    }

    @Test
    fun backupSerializerPreservesV230Settings() {
        val original = CompassSettings(
            bottomBarStyle = BottomBarStyle.UNIFIED_PILL,
            hapticSteeringEnabled = true,
            autoNightVisionLuxEnabled = true,
            showLuxBadge = true,
            luxNightThreshold = 14f
        )
        val json = CompassBackupSerializer.exportToJson(original, "2.3.0")
        val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
        assertEquals(BottomBarStyle.UNIFIED_PILL, restored.bottomBarStyle)
        assertTrue(restored.hapticSteeringEnabled)
        assertTrue(restored.autoNightVisionLuxEnabled)
        assertTrue(restored.showLuxBadge)
        assertEquals(14f, restored.luxNightThreshold, 0.01f)
    }
}
