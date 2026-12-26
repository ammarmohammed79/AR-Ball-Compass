package com.arballcompass

import com.arballcompass.geo.GeoShareParser
import com.arballcompass.geo.OnlinePlaceSearch
import com.arballcompass.geo.OpticalAlignmentMath
import com.arballcompass.geo.QrCodeGenerator
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.QuickTool
import com.arballcompass.model.ReticleStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V140FeaturesTest {

    @Test
    fun opticalSunMoonAlignment_computesExactHeadingAndPitchOffsets() {
        // Real Sun is at True Azimuth 150°, Altitude +35°.
        // Disturbed sensor reports 138° and +33°.
        val res = OpticalAlignmentMath.computeOpticalAlignmentOffset(
            rawTrueAzimuthDeg = 138f,
            rawPitchDeg = 33f,
            celestialAzimuthDeg = 150f,
            celestialAltitudeDeg = 35f
        )
        assertEquals(12.0f, res.headingOffsetDeg, 0.01f)
        assertEquals(2.0f, res.pitchOffsetDeg, 0.01f)

        // Wrap-around across 360°/0° North
        val wrap = OpticalAlignmentMath.computeOpticalAlignmentOffset(
            rawTrueAzimuthDeg = 355f,
            rawPitchDeg = 10f,
            celestialAzimuthDeg = 5f,
            celestialAltitudeDeg = 12.5f
        )
        assertEquals(10.0f, wrap.headingOffsetDeg, 0.01f)
        assertEquals(2.5f, wrap.pitchOffsetDeg, 0.01f)
    }

    @Test
    fun courseLockDrift_detectsOnCourseAndLeftRightSteering() {
        val onCourse = OpticalAlignmentMath.evaluateCourseDrift(lockedCourseDeg = 245f, currentAzimuthDeg = 250f)
        assertFalse(onCourse.isOffCourse)
        assertEquals(OpticalAlignmentMath.SteerDirection.ON_COURSE, onCourse.steerDirection)

        val driftedRight = OpticalAlignmentMath.evaluateCourseDrift(lockedCourseDeg = 245f, currentAzimuthDeg = 262f)
        assertTrue(driftedRight.isOffCourse)
        assertEquals(17f, driftedRight.signedDriftDeg, 0.01f)
        assertEquals(OpticalAlignmentMath.SteerDirection.TURN_LEFT, driftedRight.steerDirection)

        val driftedLeftAcrossNorth = OpticalAlignmentMath.evaluateCourseDrift(lockedCourseDeg = 5f, currentAzimuthDeg = 348f)
        assertTrue(driftedLeftAcrossNorth.isOffCourse)
        assertEquals(-17f, driftedLeftAcrossNorth.signedDriftDeg, 0.01f)
        assertEquals(OpticalAlignmentMath.SteerDirection.TURN_RIGHT, driftedLeftAcrossNorth.steerDirection)
    }

    @Test
    fun onlinePlaceSearch_parsesNominatimJsonWithArabicAndEnglish() {
        val sampleJson = """
            [
              {
                "name": "الكوفة",
                "display_name": "الكوفة, محافظة النجف, العراق",
                "lat": "32.0297",
                "lon": "44.4006",
                "address": { "state": "محافظة النجف", "country": "العراق" }
              },
              {
                "name": "Chibayish",
                "display_name": "Chibayish, Dhi Qar, Iraq",
                "lat": "30.9586",
                "lon": "47.0114",
                "address": { "state": "Dhi Qar", "country": "Iraq" }
              }
            ]
        """.trimIndent()

        val parsed = OnlinePlaceSearch.parseNominatimJson(sampleJson, queryHasArabic = true)
        assertEquals(2, parsed.size)
        assertEquals("الكوفة", parsed[0].name)
        assertEquals("العراق", parsed[0].country)
        assertEquals(32.0297, parsed[0].latitude, 1e-4)
        assertEquals("Chibayish", parsed[1].name)
        assertEquals("Dhi Qar, Iraq", parsed[1].subtitle)
    }

    @Test
    fun qrCodeGenerator_producesValidMatrixAndRoundTripsThroughGeoShareParser() {
        val payload = QrCodeGenerator.buildLocationQrPayload(
            name = "Baghdad",
            latitude = 33.3152,
            longitude = 44.3661,
            format = QrCodeGenerator.QrLinkFormat.GEO_URI
        )
        assertTrue(payload.startsWith("geo:33.31520,44.36610"))

        val parsedBack = GeoShareParser.parseSharedLocation(payload)
        assertNotNull("Generated QR geo: payload must parse back in AR Ball Compass", parsedBack)
        assertEquals("Baghdad", parsedBack!!.name)
        assertEquals(33.3152, parsedBack.latitude, 1e-4)
        assertEquals(44.3661, parsedBack.longitude, 1e-4)

        val matrix = QrCodeGenerator.encode(payload)
        assertTrue("QR matrix size should be >= 21", matrix.size >= 21)
        assertEquals(matrix.size * matrix.size, matrix.modules.size)
        // Standard 7x7 top-left finder pattern center (3,3) is always dark
        assertTrue(matrix.get(3, 3))
        assertTrue(matrix.get(0, 0))
        // Separator around finder pattern at (7, 0) is always light
        assertFalse(matrix.get(7, 0))
    }

    @Test
    fun v140SettingsDefaults_includeContrastInQuickDockReticlesAndProPhotoStamp() {
        val defaults = CompassSettings()
        assertFalse(defaults.highContrastMode)
        assertFalse(defaults.showAviationTape)
        assertEquals(ReticleStyle.STANDARD, defaults.reticleStyle)
        assertTrue(defaults.proPhotoGeoStamp)
        assertTrue(QuickTool.HIGH_CONTRAST in defaults.enabledQuickTools)
        assertTrue(QuickTool.COURSE_LOCK in defaults.enabledQuickTools)
        assertTrue(QuickTool.QR_SHARE in defaults.enabledQuickTools)
        assertEquals(QuickTool.HIGH_CONTRAST, QuickTool.entries.first())
    }
}
