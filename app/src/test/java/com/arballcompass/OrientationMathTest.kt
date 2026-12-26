package com.arballcompass

import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.NorthMode
import com.arballcompass.sensor.OrientationMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class OrientationMathTest {

    @Test
    fun uprightFacingNorth_projectsWorldPointsCorrectlyInOpenGLCameraSpace() {
        // Upright phone facing Magnetic North:
        // device +X -> East (1, 0, 0)
        // device +Y -> Up (0, 0, 1)
        // device +Z -> South (0, -1, 0)  [rear camera -Z points North (0, 1, 0)]
        // This is a +90° rotation of device frame around world +X axis.
        val halfAngle = Math.toRadians(45.0)
        val q = OrientationMath.Quaternion(
            w = cos(halfAngle).toFloat(),
            x = sin(halfAngle).toFloat(),
            y = 0f,
            z = 0f
        )
        val viewMatrixColMajor = OrientationMath.toRowMajorMatrix4x4(q)

        // North horizon (0, 10, 0) should project straight ahead at (0, 0, -10)
        val northCam = OrientationMath.multiplyColumnMajorMat4Vec4(
            viewMatrixColMajor,
            floatArrayOf(0f, 10f, 0f, 1f)
        )
        assertEquals(0f, northCam[0], 1e-4f)
        assertEquals(0f, northCam[1], 1e-4f)
        assertEquals(-10f, northCam[2], 1e-4f)

        // East horizon (10, 0, 0) should project to the right (+10, 0, 0)
        val eastCam = OrientationMath.multiplyColumnMajorMat4Vec4(
            viewMatrixColMajor,
            floatArrayOf(10f, 0f, 0f, 1f)
        )
        assertEquals(10f, eastCam[0], 1e-4f)
        assertEquals(0f, eastCam[1], 1e-4f)
        assertEquals(0f, eastCam[2], 1e-4f)

        // Zenith (0, 0, 10) should project straight up (0, +10, 0)
        val zenithCam = OrientationMath.multiplyColumnMajorMat4Vec4(
            viewMatrixColMajor,
            floatArrayOf(0f, 0f, 10f, 1f)
        )
        assertEquals(0f, zenithCam[0], 1e-4f)
        assertEquals(10f, zenithCam[1], 1e-4f)
        assertEquals(0f, zenithCam[2], 1e-4f)

        val angles = OrientationMath.extractAttitudeAngles(viewMatrixColMajor)
        assertEquals(0f, angles.magneticAzimuthDeg, 0.1f)
        assertEquals(0f, angles.pitchDeg, 0.1f)
        assertEquals(0f, angles.rollDeg, 0.1f)
    }

    @Test
    fun uprightFacingEast_extracts90DegreeAzimuth() {
        // Row-major R mapping device -> ENU when upright facing East:
        // +x_dev -> South (0, -1, 0)
        // +y_dev -> Up (0, 0, 1)
        // +z_dev -> West (-1, 0, 0) [rear camera -z points East (+1, 0, 0)]
        val r = floatArrayOf(
            0f, 0f, -1f, 0f,
            -1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f
        )
        val angles = OrientationMath.extractAttitudeAngles(r)
        assertEquals(90f, angles.magneticAzimuthDeg, 0.1f)
        assertEquals(0f, angles.pitchDeg, 0.1f)
        assertEquals(0f, angles.rollDeg, 0.1f)
    }

    @Test
    fun flatOnTableFacingNorth_extractsMinus90PitchAndStableNorthHeading() {
        // Identity matrix: +x=East, +y=North, +z=Up (rear camera -z points straight Down/Nadir)
        val r = OrientationMath.toRowMajorMatrix4x4(OrientationMath.Quaternion.IDENTITY)
        val angles = OrientationMath.extractAttitudeAngles(r)
        assertEquals(-90f, angles.pitchDeg, 0.1f)
        assertEquals(0f, angles.magneticAzimuthDeg, 0.1f)
    }

    @Test
    fun tiltedUp45DegreesFacingNorth_extractsPositive45Pitch() {
        val invSqrt2 = (1.0 / sqrt(2.0)).toFloat()
        // Rear camera -z points (0, cos45, sin45) => +z points (0, -cos45, -sin45)
        // +y points (0, -sin45, cos45), +x points (1, 0, 0)
        val r = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, -invSqrt2, -invSqrt2, 0f,
            0f, invSqrt2, -invSqrt2, 0f,
            0f, 0f, 0f, 1f
        )
        val angles = OrientationMath.extractAttitudeAngles(r)
        assertEquals(0f, angles.magneticAzimuthDeg, 0.1f)
        assertEquals(45f, angles.pitchDeg, 0.1f)
        assertEquals(0f, angles.rollDeg, 0.1f)
    }

    @Test
    fun trueNorthAndMagneticNorth_appliesDeclinationCorrectly() {
        // Positive East declination (+5.5 deg): Magnetic North is 5.5° East of True North
        assertEquals(
            5.5f,
            OrientationMath.applyNorthMode(0f, 5.5f, NorthMode.TRUE_NORTH, hasLocationFix = true),
            1e-4f
        )
        // Wrap-around across 360° -> 0°
        assertEquals(
            3.0f,
            OrientationMath.applyNorthMode(358f, 5.0f, NorthMode.TRUE_NORTH, hasLocationFix = true),
            1e-4f
        )
        // Negative West declination (-12 deg)
        assertEquals(
            350.0f,
            OrientationMath.applyNorthMode(2f, -12f, NorthMode.TRUE_NORTH, hasLocationFix = true),
            1e-4f
        )
        // Magnetic North mode ignores declination
        assertEquals(
            120f,
            OrientationMath.applyNorthMode(120f, 8.5f, NorthMode.MAGNETIC_NORTH, hasLocationFix = true),
            1e-4f
        )
        // True North without GPS fix falls back safely to magnetic heading
        assertEquals(
            120f,
            OrientationMath.applyNorthMode(120f, 8.5f, NorthMode.TRUE_NORTH, hasLocationFix = false),
            1e-4f
        )

        // Sphere Z-rotation equals +declination in True North mode with GPS fix, else 0
        assertEquals(4.8f, OrientationMath.sphereModelZRotationDeg(4.8f, NorthMode.TRUE_NORTH, true), 1e-4f)
        assertEquals(0f, OrientationMath.sphereModelZRotationDeg(4.8f, NorthMode.MAGNETIC_NORTH, true), 1e-4f)
        assertEquals(0f, OrientationMath.sphereModelZRotationDeg(4.8f, NorthMode.TRUE_NORTH, false), 1e-4f)
    }

    @Test
    fun slerp_handlesAntipodalQuaternionsViaShortestPath() {
        val q1 = OrientationMath.Quaternion(1f, 0f, 0f, 0f)
        val q2Neg = OrientationMath.Quaternion(-1f, 0f, 0f, 0f) // Same orientation
        val mid = OrientationMath.slerp(q1, q2Neg, 0.5f)
        assertTrue(kotlin.math.abs(mid.w) > 0.999f)
        assertEquals(0f, mid.x, 1e-4f)
        assertEquals(0f, mid.y, 1e-4f)
        assertEquals(0f, mid.z, 1e-4f)
    }

    @Test
    fun cardinalAndCoordinateFormatters_produceExpectedEnglishOutput() {
        assertEquals("N", OrientationMath.azimuthToCardinal(0f))
        assertEquals("N", OrientationMath.azimuthToCardinal(359f))
        assertEquals("NE", OrientationMath.azimuthToCardinal(45f))
        assertEquals("E", OrientationMath.azimuthToCardinal(90f))
        assertEquals("SW", OrientationMath.azimuthToCardinal(225f))
        assertEquals("NW", OrientationMath.azimuthToCardinal(315f))

        assertEquals("33.31520° N", OrientationMath.formatCoordinate(33.3152, true, CoordinateFormat.DECIMAL))
        assertEquals("44.36610° E", OrientationMath.formatCoordinate(44.3661, false, CoordinateFormat.DECIMAL))
        assertTrue(OrientationMath.formatCoordinate(33.3152, true, CoordinateFormat.DMS).startsWith("33°18'"))

        assertEquals("+4.8° (E)", OrientationMath.formatDeclination(4.8f))
        assertEquals("-6.2° (W)", OrientationMath.formatDeclination(-6.2f))
        assertEquals("100 m", OrientationMath.formatAltitude(100.0, AltitudeUnit.METERS))
        assertEquals("328 ft", OrientationMath.formatAltitude(100.0, AltitudeUnit.FEET))
    }
}
