package com.arballcompass.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure, unit-testable v2.3.0 navigation, sensor, alignment, and geodesic math helpers:
 * - #3 Eyes-Free Haptic Steering (Left / Right / On-Course deadband & adaptive cadence)
 * - #6 AR Ghost Photo Alignment (Azimuth / Pitch / Zoom delta & lock check)
 * - #8 Ambient Light Lux Meter & Hysteresis Auto Night-Vision Red
 * - #10 Point-to-Point Geodesic Distance, Forward/Back Bearing, and Spherical Midpoint
 */
object V230ProMath {

    private const val EARTH_RADIUS_KM = 6371.0088

    // -------------------------------------------------------------------------
    // #3 Eyes-Free Haptic Steering
    // -------------------------------------------------------------------------

    enum class SteeringDirection {
        ON_COURSE,
        TURN_LEFT,
        TURN_RIGHT
    }

    data class SteeringCommand(
        val direction: SteeringDirection,
        val signedDeltaDeg: Float,
        val absDeltaDeg: Float,
        val cadenceMs: Long
    )

    /**
     * Shortest signed angular delta from [currentAzimuthDeg] to [targetAzimuthDeg] in (-180, +180].
     * Positive => target is to the RIGHT (turn clockwise).
     * Negative => target is to the LEFT (turn counter-clockwise).
     */
    fun signedHeadingDeltaDeg(currentAzimuthDeg: Float, targetAzimuthDeg: Float): Float {
        var diff = (targetAzimuthDeg - currentAzimuthDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff <= -180f) diff += 360f
        return diff
    }

    fun computeSteeringCommand(
        currentAzimuthDeg: Float,
        targetAzimuthDeg: Float,
        deadbandDeg: Float = 7f
    ): SteeringCommand {
        val delta = signedHeadingDeltaDeg(currentAzimuthDeg, targetAzimuthDeg)
        val absDelta = abs(delta)
        val db = deadbandDeg.coerceIn(2f, 25f)
        val dir = when {
            absDelta <= db -> SteeringDirection.ON_COURSE
            delta < 0f -> SteeringDirection.TURN_LEFT
            else -> SteeringDirection.TURN_RIGHT
        }
        val cadence = when {
            dir == SteeringDirection.ON_COURSE -> 4500L
            absDelta >= 45f -> 900L
            absDelta >= 20f -> 1350L
            else -> 1900L
        }
        return SteeringCommand(
            direction = dir,
            signedDeltaDeg = delta,
            absDeltaDeg = absDelta,
            cadenceMs = cadence
        )
    }

    // -------------------------------------------------------------------------
    // #6 AR Ghost Photo Alignment
    // -------------------------------------------------------------------------

    data class GhostAlignmentDelta(
        val deltaAzimuthDeg: Float,
        val deltaPitchDeg: Float,
        val deltaZoom: Float,
        val isAzimuthAligned: Boolean,
        val isPitchAligned: Boolean,
        val isFullyAligned: Boolean
    )

    fun computeGhostAlignment(
        currentAzimuthDeg: Float,
        currentPitchDeg: Float,
        currentZoom: Float,
        refAzimuthDeg: Float,
        refPitchDeg: Float,
        refZoom: Float,
        toleranceDeg: Float = 2.5f
    ): GhostAlignmentDelta {
        val dAz = signedHeadingDeltaDeg(currentAzimuthDeg, refAzimuthDeg)
        val dPitch = refPitchDeg - currentPitchDeg
        val dZoom = refZoom - currentZoom
        val azOk = abs(dAz) <= toleranceDeg
        val pitchOk = abs(dPitch) <= toleranceDeg
        return GhostAlignmentDelta(
            deltaAzimuthDeg = dAz,
            deltaPitchDeg = dPitch,
            deltaZoom = dZoom,
            isAzimuthAligned = azOk,
            isPitchAligned = pitchOk,
            isFullyAligned = azOk && pitchOk
        )
    }

    // -------------------------------------------------------------------------
    // #8 Ambient Light Lux Meter & Auto Night-Vision Red Hysteresis
    // -------------------------------------------------------------------------

    enum class LuxNightAction {
        KEEP_CURRENT,
        SWITCH_TO_NIGHT_RED,
        SWITCH_TO_LIGHT_WHITE
    }

    enum class AmbientLightLevel(val displayName: String, val arabicName: String) {
        PITCH_DARK("Dark", "مظلم"),
        DIM_TWILIGHT("Dim", "خافت"),
        INDOOR("Indoor", "داخلي"),
        OUTDOOR_SHADE("Shade", "ظل خارجي"),
        BRIGHT_SUN("Bright Sun", "شمس ساطعة")
    }

    fun classifyAmbientLight(lux: Float): AmbientLightLevel = when {
        lux < 5f -> AmbientLightLevel.PITCH_DARK
        lux < 35f -> AmbientLightLevel.DIM_TWILIGHT
        lux < 400f -> AmbientLightLevel.INDOOR
        lux < 5000f -> AmbientLightLevel.OUTDOOR_SHADE
        else -> AmbientLightLevel.BRIGHT_SUN
    }

    /**
     * Hysteresis evaluator so twilight fluctuations never flicker between themes.
     * Switches to Night Red when lux <= darkThresholdLux, and back to Light when lux >= brightThresholdLux.
     */
    fun evaluateAutoNightMode(
        ambientLux: Float,
        currentlyNightRed: Boolean,
        darkThresholdLux: Float = 8f,
        brightThresholdLux: Float = 30f
    ): LuxNightAction {
        val low = darkThresholdLux.coerceAtLeast(0.5f)
        val high = brightThresholdLux.coerceAtLeast(low + 5f)
        return when {
            !currentlyNightRed && ambientLux <= low -> LuxNightAction.SWITCH_TO_NIGHT_RED
            currentlyNightRed && ambientLux >= high -> LuxNightAction.SWITCH_TO_LIGHT_WHITE
            else -> LuxNightAction.KEEP_CURRENT
        }
    }

    // -------------------------------------------------------------------------
    // #10 Point-to-Point Geodesic Calculator & Geographic Midpoint
    // -------------------------------------------------------------------------

    data class PointToPointResult(
        val distanceKm: Double,
        val distanceMeters: Double,
        val forwardBearingDeg: Double,
        val backBearingDeg: Double,
        val midpointLat: Double,
        val midpointLon: Double
    )

    fun computePointToPoint(
        lat1Deg: Double,
        lon1Deg: Double,
        lat2Deg: Double,
        lon2Deg: Double
    ): PointToPointResult {
        val phi1 = Math.toRadians(lat1Deg)
        val phi2 = Math.toRadians(lat2Deg)
        val lam1 = Math.toRadians(lon1Deg)
        val lam2 = Math.toRadians(lon2Deg)
        val dPhi = phi2 - phi1
        val dLam = lam2 - lam1

        // Haversine great-circle distance
        val sinHalfDPhi = sin(dPhi * 0.5)
        val sinHalfDLam = sin(dLam * 0.5)
        val a = sinHalfDPhi * sinHalfDPhi + cos(phi1) * cos(phi2) * sinHalfDLam * sinHalfDLam
        val c = 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
        val distKm = EARTH_RADIUS_KM * c

        // Forward initial bearing A -> B
        val yFwd = sin(dLam) * cos(phi2)
        val xFwd = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLam)
        val fwd = ((Math.toDegrees(atan2(yFwd, xFwd)) + 360.0) % 360.0)

        // Back bearing B -> A (initial bearing from B back to A)
        val yBack = sin(-dLam) * cos(phi1)
        val xBack = cos(phi2) * sin(phi1) - sin(phi2) * cos(phi1) * cos(-dLam)
        val back = ((Math.toDegrees(atan2(yBack, xBack)) + 360.0) % 360.0)

        // Spherical geographic midpoint along the great circle
        val bx = cos(phi2) * cos(dLam)
        val by = cos(phi2) * sin(dLam)
        val cosPhi1PlusBx = cos(phi1) + bx
        val midPhi = atan2(
            sin(phi1) + sin(phi2),
            sqrt(cosPhi1PlusBx * cosPhi1PlusBx + by * by)
        )
        var midLam = lam1 + atan2(by, cosPhi1PlusBx)
        // Normalize longitude to [-180, +180]
        midLam = ((midLam + 3.0 * PI) % (2.0 * PI)) - PI

        return PointToPointResult(
            distanceKm = distKm,
            distanceMeters = distKm * 1000.0,
            forwardBearingDeg = fwd,
            backBearingDeg = back,
            midpointLat = Math.toDegrees(midPhi).coerceIn(-90.0, 90.0),
            midpointLon = Math.toDegrees(midLam).coerceIn(-180.0, 180.0)
        )
    }
}
