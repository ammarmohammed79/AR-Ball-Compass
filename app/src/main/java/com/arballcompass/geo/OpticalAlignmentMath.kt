package com.arballcompass.geo

import kotlin.math.abs

/**
 * Pure-Kotlin navigation helpers for:
 * - Feature #1: Sun / Moon Optical True-North Alignment (computes heading & pitch calibration offsets
 *   from the astronomical Sun or Moon position vs. raw phone orientation).
 * - Feature #8: Course Lock & Drift Alert (computes signed deviation from locked course and drift state).
 */
object OpticalAlignmentMath {

    enum class CelestialTarget {
        SUN,
        MOON
    }

    data class AlignmentResult(
        val headingOffsetDeg: Float,
        val pitchOffsetDeg: Float
    )

    data class CourseDriftState(
        val lockedCourseDeg: Float,
        val signedDriftDeg: Float,
        val isOffCourse: Boolean,
        val steerDirection: SteerDirection
    )

    enum class SteerDirection {
        ON_COURSE,
        TURN_LEFT,
        TURN_RIGHT
    }

    const val COURSE_DRIFT_THRESHOLD_DEG = 10f
    const val MAX_HEADING_OFFSET_DEG = 60f
    const val MAX_PITCH_OFFSET_DEG = 25f

    /**
     * Given the raw unadjusted True North sensor heading & pitch while the user aims the center reticle
     * directly at the real Sun or Moon, computes the exact heading & pitch calibration offsets needed
     * so the compass aligns with astronomical True North.
     */
    fun computeOpticalAlignmentOffset(
        rawTrueAzimuthDeg: Float,
        rawPitchDeg: Float,
        celestialAzimuthDeg: Float,
        celestialAltitudeDeg: Float
    ): AlignmentResult {
        val headingDelta = GeoMath.signedAzimuthDiffDeg(rawTrueAzimuthDeg, celestialAzimuthDeg)
            .coerceIn(-MAX_HEADING_OFFSET_DEG, MAX_HEADING_OFFSET_DEG)
        val pitchDelta = (celestialAltitudeDeg - rawPitchDeg)
            .coerceIn(-MAX_PITCH_OFFSET_DEG, MAX_PITCH_OFFSET_DEG)
        // Snap cleanly to 0.5° increments
        val snappedHeading = (Math.round(headingDelta * 2f) / 2f).coerceIn(-MAX_HEADING_OFFSET_DEG, MAX_HEADING_OFFSET_DEG)
        val snappedPitch = (Math.round(pitchDelta * 2f) / 2f).coerceIn(-MAX_PITCH_OFFSET_DEG, MAX_PITCH_OFFSET_DEG)
        return AlignmentResult(
            headingOffsetDeg = snappedHeading,
            pitchOffsetDeg = snappedPitch
        )
    }

    /**
     * Evaluates how far the user's current heading has drifted from their locked course.
     * Positive [signedDriftDeg] means user drifted RIGHT (clockwise) of course -> must turn LEFT.
     * Negative [signedDriftDeg] means user drifted LEFT (counter-clockwise) of course -> must turn RIGHT.
     */
    fun evaluateCourseDrift(
        lockedCourseDeg: Float,
        currentAzimuthDeg: Float,
        thresholdDeg: Float = COURSE_DRIFT_THRESHOLD_DEG
    ): CourseDriftState {
        val drift = GeoMath.signedAzimuthDiffDeg(lockedCourseDeg, currentAzimuthDeg)
        val offCourse = abs(drift) > thresholdDeg
        val steer = when {
            !offCourse -> SteerDirection.ON_COURSE
            drift > 0f -> SteerDirection.TURN_LEFT
            else -> SteerDirection.TURN_RIGHT
        }
        return CourseDriftState(
            lockedCourseDeg = lockedCourseDeg,
            signedDriftDeg = drift,
            isOffCourse = offCourse,
            steerDirection = steer
        )
    }
}
