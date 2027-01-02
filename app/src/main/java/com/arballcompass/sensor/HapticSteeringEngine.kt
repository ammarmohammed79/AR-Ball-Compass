package com.arballcompass.sensor

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.arballcompass.geo.V230ProMath

/**
 * #3 Eyes-Free Haptic Steering Engine.
 * Distinct tactile patterns let hikers & walkers stay on course without looking at the screen:
 * - TURN_LEFT: 1 crisp pulse
 * - TURN_RIGHT: 2 short pulses
 * - ON_COURSE: 1 soft low-amplitude confirmation tick
 */
class HapticSteeringEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastPulseMs: Long = 0L
    private var lastDirection: V230ProMath.SteeringDirection? = null

    fun reset() {
        lastPulseMs = 0L
        lastDirection = null
    }

    fun update(command: V230ProMath.SteeringCommand, nowMs: Long = System.currentTimeMillis()) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        val directionChanged = lastDirection != null && lastDirection != command.direction
        val due = (nowMs - lastPulseMs) >= command.cadenceMs
        val enteredOnCourse = directionChanged && command.direction == V230ProMath.SteeringDirection.ON_COURSE

        if (!due && !enteredOnCourse) return

        lastPulseMs = nowMs
        lastDirection = command.direction

        runCatching {
            val effect = when (command.direction) {
                V230ProMath.SteeringDirection.TURN_LEFT -> {
                    // Single crisp pulse -> steer LEFT
                    VibrationEffect.createOneShot(60L, 190)
                }
                V230ProMath.SteeringDirection.TURN_RIGHT -> {
                    // Double short pulse -> steer RIGHT
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 45L, 70L, 45L),
                        intArrayOf(0, 190, 0, 190),
                        -1
                    )
                }
                V230ProMath.SteeringDirection.ON_COURSE -> {
                    // Gentle confirmation tick -> straight on course
                    VibrationEffect.createOneShot(26L, 95)
                }
            }
            vib.vibrate(effect)
        }
    }
}
