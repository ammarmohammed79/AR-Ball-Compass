package com.arballcompass.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure, unit-testable 3D spherical projection & stroke math for AR Doodle (v2.4.0).
 *
 * Converts touch coordinates on the live AR camera viewport into real-world spherical
 * (azimuth, elevation) angles — compensating for camera FOV, digital zoom, and device roll —
 * and projects stored 3D world strokes back onto the live screen as the user pans/tilts.
 */
object V240ArDoodleMath {

    enum class AnchorMode(val displayName: String, val arabicName: String) {
        WORLD_3D("3D World Lock", "تثبيت 3D بالعالم"),
        SCREEN_2D("Screen Lock", "تثبيت على الشاشة")
    }

    enum class BrushStyle(val displayName: String, val arabicName: String) {
        NEON("Neon AR", "نيون AR"),
        SOLID("Solid Ink", "حبر صلب"),
        DASHED("Survey Dash", "خط متقطّع"),
        ARROW("Arrow", "سهم توجيه"),
        CIRCLE("Circle", "دائرة تحديد")
    }

    data class DoodlePoint(
        /** True world azimuth in [0, 360) when WORLD_3D */
        val azimuthDeg: Float = 0f,
        /** True world elevation in [-90, +90] when WORLD_3D */
        val elevationDeg: Float = 0f,
        /** Normalized screen X in [0, 1] when SCREEN_2D */
        val normX: Float = 0.5f,
        /** Normalized screen Y in [0, 1] when SCREEN_2D */
        val normY: Float = 0.5f
    )

    data class DoodleStroke(
        val id: String,
        val colorArgb: Long,
        val strokeWidthDp: Float,
        val brush: BrushStyle,
        val anchor: AnchorMode,
        val points: List<DoodlePoint>
    )

    data class ProjectedPoint(
        val x: Float,
        val y: Float,
        val isInFront: Boolean
    )

    data class CameraViewParams(
        val trueAzimuthDeg: Float,
        val pitchDeg: Float,
        val rollDeg: Float,
        val verticalFovDeg: Float,
        val zoomRatio: Float,
        val viewportWidthPx: Float,
        val viewportHeightPx: Float
    )

    val paletteHexColors: List<Pair<Long, String>> = listOf(
        0xFF00E5FFL to "Neon Cyan",
        0xFFFACC15L to "Solar Gold",
        0xFFFF2E54L to "Signal Red",
        0xFF22C55EL to "Emerald",
        0xFFFFFFFFL to "Pure White",
        0xFFA855F7L to "Violet",
        0xFFFB923CL to "Orange",
        0xFF0F172AL to "Obsidian"
    )

    fun effectiveFovDeg(params: CameraViewParams): Pair<Float, Float> {
        val w = params.viewportWidthPx.coerceAtLeast(1f)
        val h = params.viewportHeightPx.coerceAtLeast(1f)
        val zoom = params.zoomRatio.coerceIn(1f, 8f)
        val baseV = params.verticalFovDeg.coerceIn(30f, 100f)
        val effV = (2.0 * Math.toDegrees(atan(tan(Math.toRadians(baseV * 0.5)) / zoom))).toFloat()
        val aspect = w / h
        val effH = (2.0 * Math.toDegrees(atan(tan(Math.toRadians(effV * 0.5)) * aspect))).toFloat()
        return effH to effV
    }

    /**
     * Converts a screen touch coordinate (screenX, screenY) into a [DoodlePoint].
     * For [AnchorMode.WORLD_3D], applies inverse device roll and zoom-adjusted tangent FOV
     * projection to anchor the point at its real-world azimuth & elevation.
     */
    fun screenToDoodlePoint(
        screenX: Float,
        screenY: Float,
        params: CameraViewParams,
        anchor: AnchorMode
    ): DoodlePoint {
        val w = params.viewportWidthPx.coerceAtLeast(1f)
        val h = params.viewportHeightPx.coerceAtLeast(1f)
        val nx = (screenX / w).coerceIn(0f, 1f)
        val ny = (screenY / h).coerceIn(0f, 1f)

        if (anchor == AnchorMode.SCREEN_2D) {
            return DoodlePoint(normX = nx, normY = ny)
        }

        val (fovH, fovV) = effectiveFovDeg(params)
        // Offset from center in pixels
        val dxPx = screenX - w * 0.5f
        val dyPx = h * 0.5f - screenY // +Y is UP

        // Undo device roll so drawing stays horizon-aligned even if phone is tilted
        val rollRad = Math.toRadians(params.rollDeg.toDouble())
        val cosR = cos(rollRad).toFloat()
        val sinR = sin(rollRad).toFloat()
        val unrolledX = dxPx * cosR - dyPx * sinR
        val unrolledY = dxPx * sinR + dyPx * cosR

        val dAz = (unrolledX / w) * fovH
        val dEl = (unrolledY / h) * fovV

        // Scale azimuth spread slightly by 1/cos(pitch) near horizon, clamped safely
        val cosPitch = cos(Math.toRadians(params.pitchDeg.coerceIn(-75f, 75f).toDouble())).toFloat().coerceAtLeast(0.26f)
        val worldAz = ((params.trueAzimuthDeg + dAz / cosPitch) % 360f + 360f) % 360f
        val worldEl = (params.pitchDeg + dEl).coerceIn(-89f, 89f)

        return DoodlePoint(
            azimuthDeg = worldAz,
            elevationDeg = worldEl,
            normX = nx,
            normY = ny
        )
    }

    /**
     * Projects a stored [DoodlePoint] back onto the current camera viewport pixels.
     */
    fun doodlePointToScreen(
        point: DoodlePoint,
        params: CameraViewParams,
        anchor: AnchorMode
    ): ProjectedPoint {
        val w = params.viewportWidthPx.coerceAtLeast(1f)
        val h = params.viewportHeightPx.coerceAtLeast(1f)

        if (anchor == AnchorMode.SCREEN_2D) {
            return ProjectedPoint(
                x = point.normX * w,
                y = point.normY * h,
                isInFront = true
            )
        }

        val (fovH, fovV) = effectiveFovDeg(params)
        var dAz = (point.azimuthDeg - params.trueAzimuthDeg) % 360f
        if (dAz > 180f) dAz -= 360f
        if (dAz <= -180f) dAz += 360f

        val cosPitch = cos(Math.toRadians(params.pitchDeg.coerceIn(-75f, 75f).toDouble())).toFloat().coerceAtLeast(0.26f)
        val projDAz = dAz * cosPitch
        val dEl = point.elevationDeg - params.pitchDeg

        val isFront = abs(dAz) < (fovH * 0.95f).coerceAtLeast(70f) && abs(dEl) < (fovV * 1.15f).coerceAtLeast(65f)

        val unrolledX = (projDAz / fovH) * w
        val unrolledY = (dEl / fovV) * h

        // Apply device roll forward (+roll rotates screen coordinates opposite to inverse)
        val rollRad = Math.toRadians(-params.rollDeg.toDouble())
        val cosR = cos(rollRad).toFloat()
        val sinR = sin(rollRad).toFloat()
        val dxPx = unrolledX * cosR - unrolledY * sinR
        val dyPx = unrolledX * sinR + unrolledY * cosR

        return ProjectedPoint(
            x = w * 0.5f + dxPx,
            y = h * 0.5f - dyPx,
            isInFront = isFront
        )
    }

    /**
     * Filters redundant micro-jitter touch points so strokes stay smooth and lightweight.
     */
    fun shouldAppendScreenSample(lastX: Float, lastY: Float, newX: Float, newY: Float, minStepPx: Float = 5f): Boolean {
        return hypot((newX - lastX).toDouble(), (newY - lastY).toDouble()) >= minStepPx.toDouble()
    }
}
