package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.geo.V240ArDoodleMath
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.DoodleToolbarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V240ArDoodleTest {

    @Test
    fun world3dUnprojectAndReprojectRoundTripMatchesScreenCoordinates() {
        val params = V240ArDoodleMath.CameraViewParams(
            trueAzimuthDeg = 45f,
            pitchDeg = 10f,
            rollDeg = 15f,
            verticalFovDeg = 60f,
            zoomRatio = 1.5f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 1920f
        )
        val sx = 720f
        val sy = 640f
        val pt = V240ArDoodleMath.screenToDoodlePoint(sx, sy, params, V240ArDoodleMath.AnchorMode.WORLD_3D)
        val projected = V240ArDoodleMath.doodlePointToScreen(pt, params, V240ArDoodleMath.AnchorMode.WORLD_3D)
        assertTrue(projected.isInFront)
        assertEquals(sx, projected.x, 1.0f)
        assertEquals(sy, projected.y, 1.0f)
    }

    @Test
    fun world3dStrokesStayPinnedWhenPanningAcrossNorth() {
        val initial = V240ArDoodleMath.CameraViewParams(
            trueAzimuthDeg = 355f,
            pitchDeg = 0f,
            rollDeg = 0f,
            verticalFovDeg = 60f,
            zoomRatio = 1f,
            viewportWidthPx = 1000f,
            viewportHeightPx = 1000f
        )
        // Draw at center of screen (true azimuth = 355°)
        val centerPt = V240ArDoodleMath.screenToDoodlePoint(500f, 500f, initial, V240ArDoodleMath.AnchorMode.WORLD_3D)
        assertEquals(355f, centerPt.azimuthDeg, 0.2f)

        // Pan camera clockwise by +10° across 0° North to 5° -> world object at 355° shifts LEFT on screen (< 500f)
        val panned = initial.copy(trueAzimuthDeg = 5f)
        val proj = V240ArDoodleMath.doodlePointToScreen(centerPt, panned, V240ArDoodleMath.AnchorMode.WORLD_3D)
        assertTrue(proj.isInFront)
        assertTrue("Expected object at 355° to shift left when camera pans to 5°, got x=${proj.x}", proj.x < 400f)
    }

    @Test
    fun screen2dModeStaysFixedDuringCameraRotation() {
        val initial = V240ArDoodleMath.CameraViewParams(
            trueAzimuthDeg = 30f,
            pitchDeg = 5f,
            rollDeg = 0f,
            verticalFovDeg = 60f,
            zoomRatio = 1f,
            viewportWidthPx = 1000f,
            viewportHeightPx = 2000f
        )
        val pt = V240ArDoodleMath.screenToDoodlePoint(250f, 1000f, initial, V240ArDoodleMath.AnchorMode.SCREEN_2D)
        val rotated = initial.copy(trueAzimuthDeg = 210f, pitchDeg = -20f)
        val proj = V240ArDoodleMath.doodlePointToScreen(pt, rotated, V240ArDoodleMath.AnchorMode.SCREEN_2D)
        assertTrue(proj.isInFront)
        assertEquals(250f, proj.x, 0.01f)
        assertEquals(1000f, proj.y, 0.01f)
    }

    @Test
    fun allFourDoodleToolbarStylesEightColorsFiveBrushesAndBackupRoundTrip() {
        assertEquals(4, DoodleToolbarStyle.entries.size)
        assertEquals(listOf("AD1", "AD2", "AD3", "AD4"), DoodleToolbarStyle.entries.map { it.code })
        assertEquals(8, V240ArDoodleMath.paletteHexColors.size)
        assertEquals(5, V240ArDoodleMath.BrushStyle.entries.size)

        val custom = CompassSettings(
            doodleToolbarStyle = DoodleToolbarStyle.SURVEYOR_SUITE,
            doodleColorArgb = 0xFFFF2E54L,
            doodleStrokeWidthDp = 12f,
            doodleWorldLocked = false
        )
        val json = CompassBackupSerializer.exportToJson(custom, "2.4.0")
        val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
        assertEquals(DoodleToolbarStyle.SURVEYOR_SUITE, restored.doodleToolbarStyle)
        assertEquals(0xFFFF2E54L, restored.doodleColorArgb)
        assertEquals(12f, restored.doodleStrokeWidthDp, 0.01f)
        assertFalse(restored.doodleWorldLocked)
    }
}
