package com.arballcompass.sensor

import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.NorthMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure mathematical utilities for 3D spherical AR compass orientation,
 * quaternion SLERP smoothing, True/Magnetic North conversion, and GPS formatting.
 */
object OrientationMath {

    data class Quaternion(
        val w: Float,
        val x: Float,
        val y: Float,
        val z: Float
    ) {
        fun normalized(): Quaternion {
            val mag = sqrt(w * w + x * x + y * y + z * z)
            if (mag < 1e-6f) return IDENTITY
            val inv = 1f / mag
            return Quaternion(w * inv, x * inv, y * inv, z * inv)
        }

        companion object {
            val IDENTITY = Quaternion(1f, 0f, 0f, 0f)
        }
    }

    data class AttitudeAngles(
        val magneticAzimuthDeg: Float,
        val pitchDeg: Float,
        val rollDeg: Float
    )

    private val CARDINAL_16 = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW"
    )

    /**
     * Converts Android's TYPE_ROTATION_VECTOR values ([x, y, z] or [x, y, z, w, ...])
     * into a normalized unit quaternion.
     */
    fun quaternionFromRotationVector(rv: FloatArray): Quaternion {
        if (rv.size < 3) return Quaternion.IDENTITY
        val x = rv[0]
        val y = rv[1]
        val z = rv[2]
        val w = if (rv.size >= 4) {
            rv[3]
        } else {
            val sq = 1f - (x * x + y * y + z * z)
            if (sq > 0f) sqrt(sq) else 0f
        }
        return Quaternion(w, x, y, z).normalized()
    }

    /**
     * Converts a 3x3 (length 9) or 4x4 (length 16) row-major rotation matrix into a unit quaternion.
     * Used as fallback when devices only provide accelerometer + magnetometer.
     */
    fun quaternionFromRowMajorMatrix(m: FloatArray): Quaternion {
        val stride = if (m.size >= 16) 4 else 3
        val m00 = m[0]
        val m01 = m[1]
        val m02 = m[2]
        val m10 = m[stride]
        val m11 = m[stride + 1]
        val m12 = m[stride + 2]
        val m20 = m[2 * stride]
        val m21 = m[2 * stride + 1]
        val m22 = m[2 * stride + 2]

        val trace = m00 + m11 + m22
        val q = when {
            trace > 0f -> {
                val s = sqrt(trace + 1f) * 2f
                Quaternion(
                    w = 0.25f * s,
                    x = (m21 - m12) / s,
                    y = (m02 - m20) / s,
                    z = (m10 - m01) / s
                )
            }
            m00 > m11 && m00 > m22 -> {
                val s = sqrt(1f + m00 - m11 - m22) * 2f
                Quaternion(
                    w = (m21 - m12) / s,
                    x = 0.25f * s,
                    y = (m01 + m10) / s,
                    z = (m02 + m20) / s
                )
            }
            m11 > m22 -> {
                val s = sqrt(1f + m11 - m00 - m22) * 2f
                Quaternion(
                    w = (m02 - m20) / s,
                    x = (m01 + m10) / s,
                    y = 0.25f * s,
                    z = (m12 + m21) / s
                )
            }
            else -> {
                val s = sqrt(1f + m22 - m00 - m11) * 2f
                Quaternion(
                    w = (m10 - m01) / s,
                    x = (m02 + m20) / s,
                    y = (m12 + m21) / s,
                    z = 0.25f * s
                )
            }
        }
        return q.normalized()
    }

    /**
     * Spherical Linear Interpolation (SLERP) between two unit quaternions.
     * Eliminates gimbal lock and 359->0 degree wrap jumps while smoothing AR camera motion.
     */
    fun slerp(from: Quaternion, to: Quaternion, alpha: Float): Quaternion {
        val t = alpha.coerceIn(0f, 1f)
        var dot = from.w * to.w + from.x * to.x + from.y * to.y + from.z * to.z

        var target = to
        if (dot < 0f) {
            dot = -dot
            target = Quaternion(-to.w, -to.x, -to.y, -to.z)
        }

        if (dot > 0.9995f) {
            return Quaternion(
                w = from.w + t * (target.w - from.w),
                x = from.x + t * (target.x - from.x),
                y = from.y + t * (target.y - from.y),
                z = from.z + t * (target.z - from.z)
            ).normalized()
        }

        val clampedDot = dot.coerceIn(-1f, 1f)
        val theta0 = acos(clampedDot)
        val theta = theta0 * t
        val sinTheta = sin(theta)
        val sinTheta0 = sin(theta0)

        val s0 = kotlin.math.cos(theta) - clampedDot * sinTheta / sinTheta0
        val s1 = sinTheta / sinTheta0

        return Quaternion(
            w = s0 * from.w + s1 * target.w,
            x = s0 * from.x + s1 * target.x,
            y = s0 * from.y + s1 * target.y,
            z = s0 * from.z + s1 * target.z
        ).normalized()
    }

    /**
     * Converts a unit quaternion representing device-to-world ENU rotation
     * (East = +X, Magnetic North = +Y, Up = +Z) into a 4x4 row-major matrix.
     *
     * Note: Because OpenGL ES interprets float[16] matrices as column-major,
     * passing this row-major matrix R directly to OpenGL produces R^T, which is
     * the exact View matrix mapping world ENU coordinates into OpenGL camera space
     * (where rear camera looks along -Z, top of phone is +Y, right is +X).
     */
    fun toRowMajorMatrix4x4(q: Quaternion, out: FloatArray = FloatArray(16)): FloatArray {
        val n = q.normalized()
        val w = n.w
        val x = n.x
        val y = n.y
        val z = n.z

        val xx = x * x
        val yy = y * y
        val zz = z * z
        val xy = x * y
        val xz = x * z
        val yz = y * z
        val wx = w * x
        val wy = w * y
        val wz = w * z

        out[0] = 1f - 2f * (yy + zz)
        out[1] = 2f * (xy - wz)
        out[2] = 2f * (xz + wy)
        out[3] = 0f

        out[4] = 2f * (xy + wz)
        out[5] = 1f - 2f * (xx + zz)
        out[6] = 2f * (yz - wx)
        out[7] = 0f

        out[8] = 2f * (xz - wy)
        out[9] = 2f * (yz + wx)
        out[10] = 1f - 2f * (xx + yy)
        out[11] = 0f

        out[12] = 0f
        out[13] = 0f
        out[14] = 0f
        out[15] = 1f
        return out
    }

    /**
     * Extracts camera-line-of-sight Magnetic Azimuth (0..360 deg, clockwise from Magnetic North),
     * Pitch (-90 Nadir to +90 Zenith), and Roll (-180..+180 deg) from a row-major 4x4
     * device-to-world ENU rotation matrix.
     */
    fun extractAttitudeAngles(rowMajorR: FloatArray): AttitudeAngles {
        // Rear camera looks along device -Z -> world look vector = R * (0, 0, -1)^T
        val lookX = -rowMajorR[2]  // East component
        val lookY = -rowMajorR[6]  // North component
        val lookZ = -rowMajorR[10] // Up component

        val pitchRad = asin(lookZ.coerceIn(-1f, 1f))
        val pitchDeg = Math.toDegrees(pitchRad.toDouble()).toFloat()

        // Device top (+Y) in world ENU -> R * (0, 1, 0)^T
        val upX = rowMajorR[1]
        val upY = rowMajorR[5]
        val upZ = rowMajorR[9]

        // Device right (+X) in world ENU -> R * (1, 0, 0)^T
        val rightZ = rowMajorR[8]

        // Near zenith or nadir, blend smoothly to device +Y/-Y horizontal direction
        // so the heading readout stays stable even when holding phone flat or pointing straight up.
        val horizLookMag = hypot(lookX.toDouble(), lookY.toDouble())
        val azimuthRad = if (horizLookMag > 0.12) {
            atan2(lookX.toDouble(), lookY.toDouble())
        } else if (lookZ < 0f) {
            // Pointing straight down (flat on table): top of phone (+Y) defines heading
            atan2(upX.toDouble(), upY.toDouble())
        } else {
            // Pointing straight up (sky): bottom of phone (-Y) defines heading
            atan2((-upX).toDouble(), (-upY).toDouble())
        }

        val magneticAzimuthDeg = normalizeDegrees(Math.toDegrees(azimuthRad).toFloat())

        // Roll: 0 when upright, positive when tilting right edge downward
        val rollRad = atan2((-rightZ).toDouble(), upZ.toDouble())
        val rollDeg = Math.toDegrees(rollRad).toFloat()

        return AttitudeAngles(
            magneticAzimuthDeg = magneticAzimuthDeg,
            pitchDeg = pitchDeg,
            rollDeg = rollDeg
        )
    }

    /**
     * Converts magnetic azimuth to display azimuth according to selected NorthMode.
     * Magnetic declination is positive when Magnetic North is East of True North.
     */
    fun applyNorthMode(
        magneticAzimuthDeg: Float,
        declinationDeg: Float,
        northMode: NorthMode,
        hasLocationFix: Boolean
    ): Float {
        return when {
            northMode == NorthMode.TRUE_NORTH && hasLocationFix ->
                normalizeDegrees(magneticAzimuthDeg + declinationDeg)
            else ->
                normalizeDegrees(magneticAzimuthDeg)
        }
    }

    /**
     * Computes the Z-axis rotation angle (in degrees, right-handed around world +Z Up)
     * to apply to the 3D Compass Sphere model matrix in Magnetic-ENU world space.
     *
     * When declination D > 0 (Magnetic North is East of True North), True North sits D degrees
     * West (counter-clockwise around +Z) of Magnetic North, so rotating the sphere by +D
     * aligns the sphere's "N" meridian with True North.
     */
    fun sphereModelZRotationDeg(
        declinationDeg: Float,
        northMode: NorthMode,
        hasLocationFix: Boolean
    ): Float {
        return if (northMode == NorthMode.TRUE_NORTH && hasLocationFix) {
            declinationDeg
        } else {
            0f
        }
    }

    fun normalizeDegrees(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return if (d >= 360f) 0f else d
    }

    fun azimuthToCardinal(azimuthDeg: Float): String {
        val normalized = normalizeDegrees(azimuthDeg)
        val index = (((normalized + 11.25f) % 360f) / 22.5f).toInt().coerceIn(0, 15)
        return CARDINAL_16[index]
    }

    fun formatCoordinate(
        value: Double,
        isLatitude: Boolean,
        format: CoordinateFormat
    ): String {
        val hemisphere = when {
            isLatitude && value >= 0.0 -> "N"
            isLatitude -> "S"
            value >= 0.0 -> "E"
            else -> "W"
        }
        val absVal = abs(value)
        return when (format) {
            CoordinateFormat.DMS -> {
                val deg = absVal.toInt()
                val minFull = (absVal - deg) * 60.0
                val min = minFull.toInt()
                val sec = (minFull - min) * 60.0
                String.format(Locale.US, "%d°%02d'%04.1f\"%s", deg, min, sec, hemisphere)
            }
            CoordinateFormat.DECIMAL,
            CoordinateFormat.UTM,
            CoordinateFormat.MGRS,
            CoordinateFormat.PLUS_CODE -> {
                String.format(Locale.US, "%.5f° %s", absVal, hemisphere)
            }
        }
    }

    fun formatDeclination(declinationDeg: Float): String {
        val dir = if (declinationDeg >= 0f) "E" else "W"
        return String.format(Locale.US, "%+.1f° (%s)", declinationDeg, dir)
    }

    fun formatAltitude(altitudeMeters: Double, unit: AltitudeUnit): String {
        return when (unit) {
            AltitudeUnit.METERS -> String.format(Locale.US, "%.0f m", altitudeMeters)
            AltitudeUnit.FEET -> String.format(Locale.US, "%.0f ft", altitudeMeters * 3.28084)
        }
    }

    /**
     * Multiplies a 4x4 column-major matrix by a 4D vector (for unit testing projection/view math).
     */
    fun multiplyColumnMajorMat4Vec4(m: FloatArray, v: FloatArray): FloatArray {
        return floatArrayOf(
            m[0] * v[0] + m[4] * v[1] + m[8] * v[2] + m[12] * v[3],
            m[1] * v[0] + m[5] * v[1] + m[9] * v[2] + m[13] * v[3],
            m[2] * v[0] + m[6] * v[1] + m[10] * v[2] + m[14] * v[3],
            m[3] * v[0] + m[7] * v[1] + m[11] * v[2] + m[15] * v[3]
        )
    }

    /**
     * Converts azimuth (deg clockwise from North +Y) and elevation (deg from horizon)
     * to a 3D point on a sphere of given radius in ENU coordinates (East=+X, North=+Y, Up=+Z).
     */
    fun sphericalEnuToCartesian(
        azimuthDeg: Float,
        elevationDeg: Float,
        radius: Float
    ): FloatArray {
        val azRad = Math.toRadians(azimuthDeg.toDouble())
        val elRad = Math.toRadians(elevationDeg.toDouble())
        val cosEl = kotlin.math.cos(elRad)
        val x = (radius * cosEl * sin(azRad)).toFloat() // East
        val y = (radius * cosEl * kotlin.math.cos(azRad)).toFloat() // North
        val z = (radius * sin(elRad)).toFloat() // Up
        return floatArrayOf(x, y, z)
    }

    /**
     * Computes vertical FOV in degrees from camera focal length and sensor height (in mm).
     */
    fun computeVerticalFovDeg(focalLengthMm: Float, sensorHeightMm: Float): Float {
        if (focalLengthMm <= 0f || sensorHeightMm <= 0f) return 62f
        val fovRad = 2.0 * kotlin.math.atan((sensorHeightMm / (2.0 * focalLengthMm)))
        return max(35f, Math.toDegrees(fovRad).toFloat().coerceAtMost(90f))
    }
}
