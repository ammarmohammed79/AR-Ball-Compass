package com.arballcompass.gl

import com.arballcompass.sensor.OrientationMath
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates 3D line geometry for the interior of the AR Compass Sphere
 * in ENU coordinates (East = +X, North = +Y, Up = +Z) with camera at the origin (0, 0, 0).
 */
object SphereGeometryBuilder {

    const val SPHERE_RADIUS = 10.0f

    data class GeometryBuffers(
        val horizonBuffer: FloatBuffer,
        val horizonVertexCount: Int,
        val horizonTicksBuffer: FloatBuffer,
        val horizonTicksVertexCount: Int,
        val northMeridianBuffer: FloatBuffer,
        val northMeridianVertexCount: Int,
        val cardinalMeridiansBuffer: FloatBuffer,
        val cardinalMeridiansVertexCount: Int,
        val minorMeridiansBuffer: FloatBuffer,
        val minorMeridiansVertexCount: Int,
        val elevationRingsBuffer: FloatBuffer,
        val elevationRingsVertexCount: Int,
        val polarCapsBuffer: FloatBuffer,
        val polarCapsVertexCount: Int,
        val secondaryNorthMarkerBuffer: FloatBuffer,
        val secondaryNorthMarkerVertexCount: Int
    )

    fun build(radius: Float = SPHERE_RADIUS): GeometryBuffers {
        val horizon = mutableListOf<Float>()
        val ticks = mutableListOf<Float>()
        val northMeridian = mutableListOf<Float>()
        val cardinalMeridians = mutableListOf<Float>()
        val minorMeridians = mutableListOf<Float>()
        val elevationRings = mutableListOf<Float>()
        val polarCaps = mutableListOf<Float>()
        val secondaryMarker = mutableListOf<Float>()

        // 1. Equator / Horizon Ring (0° elevation) - crisp 144 segments
        addLatitudeCircle(horizon, elevationDeg = 0f, radius = radius, segments = 144)

        // 2. Horizon Azimuth Tick Marks every 5° (minor), 15° (medium), 30° (major)
        for (az in 0 until 360 step 5) {
            val halfSpanDeg = when {
                az % 30 == 0 -> 2.4f
                az % 15 == 0 -> 1.5f
                else -> 0.8f
            }
            addSegment(
                ticks,
                OrientationMath.sphericalEnuToCartesian(az.toFloat(), -halfSpanDeg, radius),
                OrientationMath.sphericalEnuToCartesian(az.toFloat(), halfSpanDeg, radius)
            )
        }

        // 3. North 0° Meridian Arc + bold North horizon chevron indicator
        addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 3f)
        // North upward-pointing chevron above horizon (from +3° to +7°)
        addSegment(
            northMeridian,
            OrientationMath.sphericalEnuToCartesian(-2.2f, 2.8f, radius),
            OrientationMath.sphericalEnuToCartesian(0f, 6.2f, radius)
        )
        addSegment(
            northMeridian,
            OrientationMath.sphericalEnuToCartesian(2.2f, 2.8f, radius),
            OrientationMath.sphericalEnuToCartesian(0f, 6.2f, radius)
        )
        addSegment(
            northMeridian,
            OrientationMath.sphericalEnuToCartesian(-2.2f, 2.8f, radius),
            OrientationMath.sphericalEnuToCartesian(2.2f, 2.8f, radius)
        )

        // 4. Other Cardinal Meridians (90° E, 180° S, 270° W)
        for (az in listOf(90f, 180f, 270f)) {
            addMeridianArc(cardinalMeridians, azimuthDeg = az, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 4f)
        }

        // 5. Minor Meridians every 30° (excluding cardinals)
        for (az in 0 until 360 step 30) {
            if (az % 90 == 0) continue
            addMeridianArc(minorMeridians, azimuthDeg = az.toFloat(), radius = radius, elMin = -84f, elMax = 84f, stepDeg = 5f)
        }

        // 6. Elevation Parallels (Latitude Rings) at ±15°, ±30°, ±45°, ±60°, ±75°
        for (el in listOf(-75f, -60f, -45f, -30f, -15f, 15f, 30f, 45f, 60f, 75f)) {
            addLatitudeCircle(elevationRings, elevationDeg = el, radius = radius, segments = 96)
        }

        // 7. Polar Caps (Zenith +86° ring & crosshair, Nadir -86° ring & crosshair)
        addLatitudeCircle(polarCaps, elevationDeg = 86f, radius = radius, segments = 48)
        addLatitudeCircle(polarCaps, elevationDeg = -86f, radius = radius, segments = 48)
        // Crosshair at Zenith (+90°)
        addSegment(
            polarCaps,
            OrientationMath.sphericalEnuToCartesian(0f, 86f, radius),
            OrientationMath.sphericalEnuToCartesian(180f, 86f, radius)
        )
        addSegment(
            polarCaps,
            OrientationMath.sphericalEnuToCartesian(90f, 86f, radius),
            OrientationMath.sphericalEnuToCartesian(270f, 86f, radius)
        )
        // Crosshair at Nadir (-90°)
        addSegment(
            polarCaps,
            OrientationMath.sphericalEnuToCartesian(0f, -86f, radius),
            OrientationMath.sphericalEnuToCartesian(180f, -86f, radius)
        )
        addSegment(
            polarCaps,
            OrientationMath.sphericalEnuToCartesian(90f, -86f, radius),
            OrientationMath.sphericalEnuToCartesian(270f, -86f, radius)
        )

        // 8. Secondary North Marker (diamond + short vertical pole centered at azimuth 0°,
        // rotated dynamically by +/- declination in the renderer)
        val top = OrientationMath.sphericalEnuToCartesian(0f, 11.5f, radius * 0.99f)
        val right = OrientationMath.sphericalEnuToCartesian(2.0f, 9.0f, radius * 0.99f)
        val bottom = OrientationMath.sphericalEnuToCartesian(0f, 6.5f, radius * 0.99f)
        val left = OrientationMath.sphericalEnuToCartesian(-2.0f, 9.0f, radius * 0.99f)
        val horizonBase = OrientationMath.sphericalEnuToCartesian(0f, 0f, radius * 0.99f)
        addSegment(secondaryMarker, top, right)
        addSegment(secondaryMarker, right, bottom)
        addSegment(secondaryMarker, bottom, left)
        addSegment(secondaryMarker, left, top)
        addSegment(secondaryMarker, bottom, horizonBase)

        return GeometryBuffers(
            horizonBuffer = toFloatBuffer(horizon),
            horizonVertexCount = horizon.size / 3,
            horizonTicksBuffer = toFloatBuffer(ticks),
            horizonTicksVertexCount = ticks.size / 3,
            northMeridianBuffer = toFloatBuffer(northMeridian),
            northMeridianVertexCount = northMeridian.size / 3,
            cardinalMeridiansBuffer = toFloatBuffer(cardinalMeridians),
            cardinalMeridiansVertexCount = cardinalMeridians.size / 3,
            minorMeridiansBuffer = toFloatBuffer(minorMeridians),
            minorMeridiansVertexCount = minorMeridians.size / 3,
            elevationRingsBuffer = toFloatBuffer(elevationRings),
            elevationRingsVertexCount = elevationRings.size / 3,
            polarCapsBuffer = toFloatBuffer(polarCaps),
            polarCapsVertexCount = polarCaps.size / 3,
            secondaryNorthMarkerBuffer = toFloatBuffer(secondaryMarker),
            secondaryNorthMarkerVertexCount = secondaryMarker.size / 3
        )
    }

    /**
     * Builds a textured quad on the interior surface of the sphere facing the viewer at origin.
     * Returns 6 vertices (2 triangles), each vertex = [x, y, z, u, v] (5 floats).
     */
    fun buildInteriorQuad(
        azimuthDeg: Float,
        elevationDeg: Float,
        radius: Float,
        halfWidthWorld: Float,
        halfHeightWorld: Float,
        u0: Float,
        v0: Float,
        u1: Float,
        v1: Float
    ): FloatArray {
        val center = OrientationMath.sphericalEnuToCartesian(azimuthDeg, elevationDeg, radius)

        val right: FloatArray
        val up: FloatArray
        when {
            elevationDeg >= 89.5f -> {
                // Zenith pole: right = East (+X), up = South (-Y) when facing North and tilting up
                right = floatArrayOf(1f, 0f, 0f)
                up = floatArrayOf(0f, -1f, 0f)
            }
            elevationDeg <= -89.5f -> {
                // Nadir pole: right = East (+X), up = North (+Y) when facing North and tilting down
                right = floatArrayOf(1f, 0f, 0f)
                up = floatArrayOf(0f, 1f, 0f)
            }
            else -> {
                val azRad = Math.toRadians(azimuthDeg.toDouble())
                val elRad = Math.toRadians(elevationDeg.toDouble())
                // Tangent vector toward increasing azimuth (right side of viewer)
                right = floatArrayOf(
                    cos(azRad).toFloat(),
                    (-sin(azRad)).toFloat(),
                    0f
                )
                // Tangent vector toward increasing elevation (upward for viewer)
                up = floatArrayOf(
                    (-sin(elRad) * sin(azRad)).toFloat(),
                    (-sin(elRad) * cos(azRad)).toFloat(),
                    cos(elRad).toFloat()
                )
            }
        }

        fun vertex(sx: Float, sy: Float): FloatArray {
            return floatArrayOf(
                center[0] + right[0] * sx * halfWidthWorld + up[0] * sy * halfHeightWorld,
                center[1] + right[1] * sx * halfWidthWorld + up[1] * sy * halfHeightWorld,
                center[2] + right[2] * sx * halfWidthWorld + up[2] * sy * halfHeightWorld
            )
        }

        val tl = vertex(-1f, 1f)
        val bl = vertex(-1f, -1f)
        val br = vertex(1f, -1f)
        val tr = vertex(1f, 1f)

        return floatArrayOf(
            // Triangle 1: TL -> BL -> BR
            tl[0], tl[1], tl[2], u0, v0,
            bl[0], bl[1], bl[2], u0, v1,
            br[0], br[1], br[2], u1, v1,
            // Triangle 2: TL -> BR -> TR
            tl[0], tl[1], tl[2], u0, v0,
            br[0], br[1], br[2], u1, v1,
            tr[0], tr[1], tr[2], u1, v0
        )
    }

    private fun addLatitudeCircle(
        out: MutableList<Float>,
        elevationDeg: Float,
        radius: Float,
        segments: Int
    ) {
        val step = 360f / segments
        for (i in 0 until segments) {
            val az0 = i * step
            val az1 = (i + 1) * step
            addSegment(
                out,
                OrientationMath.sphericalEnuToCartesian(az0, elevationDeg, radius),
                OrientationMath.sphericalEnuToCartesian(az1, elevationDeg, radius)
            )
        }
    }

    private fun addMeridianArc(
        out: MutableList<Float>,
        azimuthDeg: Float,
        radius: Float,
        elMin: Float,
        elMax: Float,
        stepDeg: Float
    ) {
        var el = elMin
        while (el < elMax) {
            val nextEl = (el + stepDeg).coerceAtMost(elMax)
            addSegment(
                out,
                OrientationMath.sphericalEnuToCartesian(azimuthDeg, el, radius),
                OrientationMath.sphericalEnuToCartesian(azimuthDeg, nextEl, radius)
            )
            el = nextEl
        }
    }

    private fun addSegment(out: MutableList<Float>, a: FloatArray, b: FloatArray) {
        out.add(a[0]); out.add(a[1]); out.add(a[2])
        out.add(b[0]); out.add(b[1]); out.add(b[2])
    }

    fun toFloatBuffer(values: List<Float>): FloatBuffer {
        val arr = FloatArray(values.size)
        for (i in values.indices) arr[i] = values[i]
        return toFloatBuffer(arr)
    }

    fun toFloatBuffer(values: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(values)
                position(0)
            }
    }
}
