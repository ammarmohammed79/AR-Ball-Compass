package com.arballcompass.gl

import com.arballcompass.model.SphereLayout
import com.arballcompass.sensor.OrientationMath
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates 3D line geometry for the interior of the AR Compass Sphere
 * in ENU coordinates (East = +X, North = +Y, Up = +Z) with camera at the origin (0, 0, 0).
 * Supports all 7 distinct 3D AR Ball Layouts (L1–L7).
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
        val accentRingsBuffer: FloatBuffer,
        val accentRingsVertexCount: Int,
        val secondaryNorthMarkerBuffer: FloatBuffer,
        val secondaryNorthMarkerVertexCount: Int
    )

    fun build(
        layout: SphereLayout = SphereLayout.CLASSIC_WIREFRAME,
        radius: Float = SPHERE_RADIUS
    ): GeometryBuffers {
        val horizon = mutableListOf<Float>()
        val ticks = mutableListOf<Float>()
        val northMeridian = mutableListOf<Float>()
        val cardinalMeridians = mutableListOf<Float>()
        val minorMeridians = mutableListOf<Float>()
        val elevationRings = mutableListOf<Float>()
        val polarCaps = mutableListOf<Float>()
        val accentRings = mutableListOf<Float>()
        val secondaryMarker = mutableListOf<Float>()

        // Shared Equator / Horizon Ring (0° elevation) - crisp 144 segments
        addLatitudeCircle(horizon, elevationDeg = 0f, radius = radius, segments = 144)

        // Shared Secondary North Marker (diamond + pole rotated by +/- declination in renderer)
        buildSecondaryNorthMarker(secondaryMarker, radius)

        when (layout) {
            SphereLayout.CLASSIC_WIREFRAME -> {
                addStandardHorizonTicks(ticks, radius)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 3f)
                addNorthChevron(northMeridian, radius)
                for (az in listOf(90f, 180f, 270f)) {
                    addMeridianArc(cardinalMeridians, azimuthDeg = az, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 4f)
                }
                for (az in 0 until 360 step 30) {
                    if (az % 90 == 0) continue
                    addMeridianArc(minorMeridians, azimuthDeg = az.toFloat(), radius = radius, elMin = -84f, elMax = 84f, stepDeg = 5f)
                }
                for (el in listOf(-75f, -60f, -45f, -30f, -15f, 15f, 30f, 45f, 60f, 75f)) {
                    addLatitudeCircle(elevationRings, elevationDeg = el, radius = radius, segments = 96)
                }
                addPolarCaps(polarCaps, radius)
            }

            SphereLayout.MINIMAL_HORIZON -> {
                // Clean double horizon band + crisp graduation ticks + North chevron only
                addLatitudeCircle(minorMeridians, elevationDeg = 3.2f, radius = radius, segments = 120)
                addLatitudeCircle(minorMeridians, elevationDeg = -3.2f, radius = radius, segments = 120)
                for (az in 0 until 360 step 5) {
                    val halfSpanDeg = when {
                        az % 30 == 0 -> 3.0f
                        az % 15 == 0 -> 1.8f
                        else -> 0.9f
                    }
                    addSegment(
                        ticks,
                        OrientationMath.sphericalEnuToCartesian(az.toFloat(), -halfSpanDeg, radius),
                        OrientationMath.sphericalEnuToCartesian(az.toFloat(), halfSpanDeg, radius)
                    )
                }
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -8f, elMax = 10f, stepDeg = 2f)
                addNorthChevron(northMeridian, radius)
            }

            SphereLayout.GEODESIC_DOME -> {
                // Frequency-2 subdivided icosphere geodesic dome + crisp horizon
                addGeodesicIcosphere(minorMeridians, radius)
                addStandardHorizonTicks(ticks, radius)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -22f, elMax = 22f, stepDeg = 3f)
                addNorthChevron(northMeridian, radius)
            }

            SphereLayout.AVIATION_LADDER -> {
                // Fighter-jet HUD pitch ladders every 45° with center gap + vertical winglets
                addStandardHorizonTicks(ticks, radius)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -12f, elMax = 14f, stepDeg = 2f)
                addNorthChevron(northMeridian, radius)
                for (az in 0 until 360 step 45) {
                    for (el in listOf(-45f, -30f, -15f, 15f, 30f, 45f)) {
                        val halfW = if (el.toInt() % 30 == 0) 7.5f else 4.8f
                        val gap = 1.6f
                        val wing = if (el > 0f) -1.5f else 1.5f
                        // Left wing + bar
                        addSegment(
                            elevationRings,
                            OrientationMath.sphericalEnuToCartesian(az - halfW, el, radius),
                            OrientationMath.sphericalEnuToCartesian(az - gap, el, radius)
                        )
                        addSegment(
                            elevationRings,
                            OrientationMath.sphericalEnuToCartesian(az - halfW, el, radius),
                            OrientationMath.sphericalEnuToCartesian(az - halfW, el + wing, radius)
                        )
                        // Right bar + wing
                        addSegment(
                            elevationRings,
                            OrientationMath.sphericalEnuToCartesian(az + gap, el, radius),
                            OrientationMath.sphericalEnuToCartesian(az + halfW, el, radius)
                        )
                        addSegment(
                            elevationRings,
                            OrientationMath.sphericalEnuToCartesian(az + halfW, el, radius),
                            OrientationMath.sphericalEnuToCartesian(az + halfW, el + wing, radius)
                        )
                    }
                }
            }

            SphereLayout.DOTTED_MATRIX -> {
                // Delicate 3D starlight '+' crosshairs every 15° azimuth x 15° elevation
                addStandardHorizonTicks(ticks, radius)
                addNorthChevron(northMeridian, radius)
                for (el in -60..60 step 15) {
                    val cosEl = cos(Math.toRadians(el.toDouble())).toFloat().coerceAtLeast(0.25f)
                    for (az in 0 until 360 step 15) {
                        val isCardinal = az % 90 == 0
                        val target = when {
                            az == 0 -> northMeridian
                            isCardinal -> cardinalMeridians
                            else -> minorMeridians
                        }
                        val armDeg = if (isCardinal) 1.5f else 1.0f
                        val azArm = armDeg / cosEl
                        addSegment(
                            target,
                            OrientationMath.sphericalEnuToCartesian(az - azArm, el.toFloat(), radius),
                            OrientationMath.sphericalEnuToCartesian(az + azArm, el.toFloat(), radius)
                        )
                        addSegment(
                            target,
                            OrientationMath.sphericalEnuToCartesian(az.toFloat(), el - armDeg, radius),
                            OrientationMath.sphericalEnuToCartesian(az.toFloat(), el + armDeg, radius)
                        )
                    }
                }
            }

            SphereLayout.CELESTIAL_ASTROLABE -> {
                // Classic astronomical great circles + ±23.5° tropics + golden tilted 23.5° ecliptic ring
                addStandardHorizonTicks(ticks, radius)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 3f)
                addNorthChevron(northMeridian, radius)
                for (az in listOf(90f, 180f, 270f)) {
                    addMeridianArc(cardinalMeridians, azimuthDeg = az, radius = radius, elMin = -86f, elMax = 86f, stepDeg = 3f)
                }
                addLatitudeCircle(elevationRings, elevationDeg = 23.5f, radius = radius, segments = 108)
                addLatitudeCircle(elevationRings, elevationDeg = -23.5f, radius = radius, segments = 108)
                addLatitudeCircle(elevationRings, elevationDeg = 66.5f, radius = radius, segments = 72)
                addLatitudeCircle(elevationRings, elevationDeg = -66.5f, radius = radius, segments = 72)
                addPolarCaps(polarCaps, radius)

                // Golden tilted 23.5° Ecliptic Great Circle in ENU
                val tiltRad = Math.toRadians(23.5)
                val cosTilt = cos(tiltRad).toFloat()
                val sinTilt = sin(tiltRad).toFloat()
                val segs = 120
                for (i in 0 until segs) {
                    val a0 = Math.toRadians((i * 360.0) / segs)
                    val a1 = Math.toRadians(((i + 1) * 360.0) / segs)
                    val p0 = floatArrayOf(
                        (cos(a0) * radius).toFloat(),
                        (sin(a0) * cosTilt * radius).toFloat(),
                        (sin(a0) * sinTilt * radius).toFloat()
                    )
                    val p1 = floatArrayOf(
                        (cos(a1) * radius).toFloat(),
                        (sin(a1) * cosTilt * radius).toFloat(),
                        (sin(a1) * sinTilt * radius).toFloat()
                    )
                    addSegment(accentRings, p0, p1)
                }
            }

            SphereLayout.TACTICAL_RADAR -> {
                // Bold 12-sector horizon cage (±12° rails + 30° dividers + N/E/S/W vertical pillars)
                addStandardHorizonTicks(ticks, radius)
                addLatitudeCircle(elevationRings, elevationDeg = 12f, radius = radius, segments = 120)
                addLatitudeCircle(elevationRings, elevationDeg = -12f, radius = radius, segments = 120)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -45f, elMax = 45f, stepDeg = 3f)
                addNorthChevron(northMeridian, radius)
                for (az in listOf(90f, 180f, 270f)) {
                    addMeridianArc(cardinalMeridians, azimuthDeg = az, radius = radius, elMin = -45f, elMax = 45f, stepDeg = 3f)
                }
                for (az in 0 until 360 step 30) {
                    if (az % 90 == 0) continue
                    addMeridianArc(minorMeridians, azimuthDeg = az.toFloat(), radius = radius, elMin = -12f, elMax = 12f, stepDeg = 3f)
                }
            }

            SphereLayout.GYRO_GIMBAL -> {
                // L8: Precision 3-Axis Gyroscope Gimbal Rings (Horizontal Azimuth + N-S Meridian + E-W Prime Vertical + Zenith/Nadir cross-arches)
                for (az in 0 until 360 step 5) {
                    val halfSpanDeg = when {
                        az % 30 == 0 -> 3.4f
                        az % 15 == 0 -> 2.1f
                        else -> 1.0f
                    }
                    addSegment(
                        ticks,
                        OrientationMath.sphericalEnuToCartesian(az.toFloat(), -halfSpanDeg, radius),
                        OrientationMath.sphericalEnuToCartesian(az.toFloat(), halfSpanDeg, radius)
                    )
                }
                // Subtle outer gimbal bezel rails ±2.2°
                addLatitudeCircle(minorMeridians, elevationDeg = 2.2f, radius = radius, segments = 120)
                addLatitudeCircle(minorMeridians, elevationDeg = -2.2f, radius = radius, segments = 120)
                // Full N-S Meridian gimbal ring (North highlighted, South cardinal)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -88f, elMax = 88f, stepDeg = 2.5f)
                addNorthChevron(northMeridian, radius)
                addMeridianArc(cardinalMeridians, azimuthDeg = 180f, radius = radius, elMin = -88f, elMax = 88f, stepDeg = 2.5f)
                // Full E-W Prime Vertical gimbal ring
                addMeridianArc(cardinalMeridians, azimuthDeg = 90f, radius = radius, elMin = -88f, elMax = 88f, stepDeg = 2.5f)
                addMeridianArc(cardinalMeridians, azimuthDeg = 270f, radius = radius, elMin = -88f, elMax = 88f, stepDeg = 2.5f)
                // Accent precision gimbal ticks along N-S and E-W rings every 15°
                for (az in listOf(0f, 90f, 180f, 270f)) {
                    for (el in listOf(-60f, -45f, -30f, -15f, 15f, 30f, 45f, 60f)) {
                        val cosEl = cos(Math.toRadians(el.toDouble())).toFloat().coerceAtLeast(0.25f)
                        val span = 2.0f / cosEl
                        addSegment(
                            accentRings,
                            OrientationMath.sphericalEnuToCartesian(az - span, el, radius),
                            OrientationMath.sphericalEnuToCartesian(az + span, el, radius)
                        )
                    }
                }
                addPolarCaps(polarCaps, radius)
            }

            SphereLayout.HEX_HONEYCOMB -> {
                // L9: Futuristic Hexagonal + Pentagonal Honeycomb Sphere (Goldberg dual of frequency-2 icosphere)
                addHexHoneycombDome(minorMeridians, radius)
                addStandardHorizonTicks(ticks, radius)
                addMeridianArc(northMeridian, azimuthDeg = 0f, radius = radius, elMin = -24f, elMax = 24f, stepDeg = 3f)
                addNorthChevron(northMeridian, radius)
                addPolarCaps(polarCaps, radius)
            }
        }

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
            accentRingsBuffer = toFloatBuffer(accentRings),
            accentRingsVertexCount = accentRings.size / 3,
            secondaryNorthMarkerBuffer = toFloatBuffer(secondaryMarker),
            secondaryNorthMarkerVertexCount = secondaryMarker.size / 3
        )
    }

    private fun addStandardHorizonTicks(ticks: MutableList<Float>, radius: Float) {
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
    }

    private fun addNorthChevron(northMeridian: MutableList<Float>, radius: Float) {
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
    }

    private fun addPolarCaps(polarCaps: MutableList<Float>, radius: Float) {
        addLatitudeCircle(polarCaps, elevationDeg = 86f, radius = radius, segments = 48)
        addLatitudeCircle(polarCaps, elevationDeg = -86f, radius = radius, segments = 48)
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
    }

    private fun buildSecondaryNorthMarker(secondaryMarker: MutableList<Float>, radius: Float) {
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
    }

    /**
     * Generates a frequency-2 subdivided geodesic icosphere (80 triangles / 120 unique edges).
     */
    private fun addGeodesicIcosphere(out: MutableList<Float>, radius: Float) {
        val phi = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
        fun norm(x: Float, y: Float, z: Float): FloatArray {
            val len = hypot(hypot(x.toDouble(), y.toDouble()), z.toDouble()).toFloat().coerceAtLeast(1e-6f)
            return floatArrayOf(x / len * radius, y / len * radius, z / len * radius)
        }

        val verts = mutableListOf(
            norm(-1f, phi, 0f), norm(1f, phi, 0f), norm(-1f, -phi, 0f), norm(1f, -phi, 0f),
            norm(0f, -1f, phi), norm(0f, 1f, phi), norm(0f, -1f, -phi), norm(0f, 1f, -phi),
            norm(phi, 0f, -1f), norm(phi, 0f, 1f), norm(-phi, 0f, -1f), norm(-phi, 0f, 1f)
        )
        val baseFaces = listOf(
            intArrayOf(0, 11, 5), intArrayOf(0, 5, 1), intArrayOf(0, 1, 7), intArrayOf(0, 7, 10), intArrayOf(0, 10, 11),
            intArrayOf(1, 5, 9), intArrayOf(5, 11, 4), intArrayOf(11, 10, 2), intArrayOf(10, 7, 6), intArrayOf(7, 1, 8),
            intArrayOf(3, 9, 4), intArrayOf(3, 4, 2), intArrayOf(3, 2, 6), intArrayOf(3, 6, 8), intArrayOf(3, 8, 9),
            intArrayOf(4, 9, 5), intArrayOf(2, 4, 11), intArrayOf(6, 2, 10), intArrayOf(8, 6, 7), intArrayOf(9, 8, 1)
        )

        val midCache = HashMap<Long, Int>()
        fun midpoint(i1: Int, i2: Int): Int {
            val lo = minOf(i1, i2).toLong()
            val hi = maxOf(i1, i2).toLong()
            val key = (lo shl 32) or hi
            midCache[key]?.let { return it }
            val a = verts[i1]
            val b = verts[i2]
            val idx = verts.size
            verts.add(norm((a[0] + b[0]) * 0.5f, (a[1] + b[1]) * 0.5f, (a[2] + b[2]) * 0.5f))
            midCache[key] = idx
            return idx
        }

        val subFaces = ArrayList<IntArray>(80)
        for (f in baseFaces) {
            val a = f[0]; val b = f[1]; val c = f[2]
            val ab = midpoint(a, b)
            val bc = midpoint(b, c)
            val ca = midpoint(c, a)
            subFaces.add(intArrayOf(a, ab, ca))
            subFaces.add(intArrayOf(b, bc, ab))
            subFaces.add(intArrayOf(c, ca, bc))
            subFaces.add(intArrayOf(ab, bc, ca))
        }

        val seenEdges = HashSet<Long>(160)
        for (f in subFaces) {
            val pairs = arrayOf(f[0] to f[1], f[1] to f[2], f[2] to f[0])
            for ((u, v) in pairs) {
                val lo = minOf(u, v).toLong()
                val hi = maxOf(u, v).toLong()
                val key = (lo shl 32) or hi
                if (seenEdges.add(key)) {
                    addSegment(out, verts[u], verts[v])
                }
            }
        }
    }

    /**
     * L9: Builds a Goldberg polyhedron Hexagonal + Pentagonal Honeycomb dome
     * by computing the dual graph of a frequency-2 subdivided icosphere
     * (80 face centroids projected onto the sphere, connected across every shared triangle edge = 120 hex/pent edges).
     */
    private fun addHexHoneycombDome(out: MutableList<Float>, radius: Float) {
        val t = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
        fun norm(x: Float, y: Float, z: Float): FloatArray {
            val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-6f)
            return floatArrayOf(x / len * radius, y / len * radius, z / len * radius)
        }

        val verts = mutableListOf(
            norm(-1f, t, 0f), norm(1f, t, 0f), norm(-1f, -t, 0f), norm(1f, -t, 0f),
            norm(0f, -1f, t), norm(0f, 1f, t), norm(0f, -1f, -t), norm(0f, 1f, -t),
            norm(t, 0f, -1f), norm(t, 0f, 1f), norm(-t, 0f, -1f), norm(-t, 0f, 1f)
        )
        val baseFaces = arrayOf(
            intArrayOf(0, 11, 5), intArrayOf(0, 5, 1), intArrayOf(0, 1, 7), intArrayOf(0, 7, 10), intArrayOf(0, 10, 11),
            intArrayOf(1, 5, 9), intArrayOf(5, 11, 4), intArrayOf(11, 10, 2), intArrayOf(10, 7, 6), intArrayOf(7, 1, 8),
            intArrayOf(3, 9, 4), intArrayOf(3, 4, 2), intArrayOf(3, 2, 6), intArrayOf(3, 6, 8), intArrayOf(3, 8, 9),
            intArrayOf(4, 9, 5), intArrayOf(2, 4, 11), intArrayOf(6, 2, 10), intArrayOf(8, 6, 7), intArrayOf(9, 8, 1)
        )

        val midCache = HashMap<Long, Int>()
        fun midpoint(i: Int, j: Int): Int {
            val lo = minOf(i, j).toLong()
            val hi = maxOf(i, j).toLong()
            val key = (lo shl 32) or hi
            midCache[key]?.let { return it }
            val a = verts[i]
            val b = verts[j]
            val idx = verts.size
            verts.add(norm((a[0] + b[0]) * 0.5f, (a[1] + b[1]) * 0.5f, (a[2] + b[2]) * 0.5f))
            midCache[key] = idx
            return idx
        }

        val subFaces = ArrayList<IntArray>(80)
        for (f in baseFaces) {
            val a = f[0]; val b = f[1]; val c = f[2]
            val ab = midpoint(a, b)
            val bc = midpoint(b, c)
            val ca = midpoint(c, a)
            subFaces.add(intArrayOf(a, ab, ca))
            subFaces.add(intArrayOf(b, bc, ab))
            subFaces.add(intArrayOf(c, ca, bc))
            subFaces.add(intArrayOf(ab, bc, ca))
        }

        // Compute normalized centroid for each of the 80 triangular faces
        val centroids = Array(subFaces.size) { idx ->
            val f = subFaces[idx]
            val v0 = verts[f[0]]; val v1 = verts[f[1]]; val v2 = verts[f[2]]
            norm(v0[0] + v1[0] + v2[0], v0[1] + v1[1] + v2[1], v0[2] + v1[2] + v2[2])
        }

        // Connect centroids of every pair of triangles sharing an edge -> pure Hexagons + 12 Pentagons
        val edgeToFace = HashMap<Long, Int>(160)
        for (faceIdx in subFaces.indices) {
            val f = subFaces[faceIdx]
            val pairs = arrayOf(f[0] to f[1], f[1] to f[2], f[2] to f[0])
            for ((u, v) in pairs) {
                val lo = minOf(u, v).toLong()
                val hi = maxOf(u, v).toLong()
                val key = (lo shl 32) or hi
                val otherFace = edgeToFace.putIfAbsent(key, faceIdx)
                if (otherFace != null) {
                    addSegment(out, centroids[otherFace], centroids[faceIdx])
                }
            }
        }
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
                right = floatArrayOf(1f, 0f, 0f)
                up = floatArrayOf(0f, -1f, 0f)
            }
            elevationDeg <= -89.5f -> {
                right = floatArrayOf(1f, 0f, 0f)
                up = floatArrayOf(0f, 1f, 0f)
            }
            else -> {
                val azRad = Math.toRadians(azimuthDeg.toDouble())
                val elRad = Math.toRadians(elevationDeg.toDouble())
                right = floatArrayOf(
                    cos(azRad).toFloat(),
                    (-sin(azRad)).toFloat(),
                    0f
                )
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
            tl[0], tl[1], tl[2], u0, v0,
            bl[0], bl[1], bl[2], u0, v1,
            br[0], br[1], br[2], u1, v1,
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
