package com.arballcompass.ui.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arballcompass.model.CompassSettings

/**
 * Pure-Kotlin 8-Point Grid & Concentric Corner calculations for Material 3 Expressive.
 * Independently unit-tested in V210DesignSystemTest.
 */
object M3ExpressiveMath {
    const val GRID_UNIT_DP = 8

    /**
     * #8 Concentric Corners rule:
     * When enabled, inner corner radius = max(minInnerDp, outerRadiusDp - paddingDp).
     * When disabled, falls back to standard uniform 12dp radius.
     */
    fun computeConcentricRadiusDp(
        outerRadiusDp: Float,
        paddingDp: Float,
        concentricEnabled: Boolean,
        minInnerDp: Float = 8f,
        fallbackDp: Float = 12f
    ): Float {
        if (!concentricEnabled) return fallbackDp
        return (outerRadiusDp - paddingDp).coerceAtLeast(minInnerDp)
    }

    /**
     * Snaps a raw spacing value to the nearest 8-point grid multiple (minimum 4dp for fine gaps).
     */
    fun snapTo8ptGrid(rawDp: Int): Int {
        if (rawDp <= 4) return 4
        return ((rawDp + 4) / GRID_UNIT_DP) * GRID_UNIT_DP
    }
}

/**
 * Strict 8-Point Grid spatial scale (#2) & Component Consistency constants (#6).
 */
object M3Grid {
    val Space4: Dp = 4.dp
    val Space8: Dp = 8.dp
    val Space12: Dp = 12.dp
    val Space16: Dp = 16.dp
    val Space24: Dp = 24.dp
    val Space32: Dp = 32.dp

    val TouchTarget48: Dp = 48.dp
    val PrimaryAction52: Dp = 52.dp
    val FabHeight56: Dp = 56.dp
    val IconGlyph20: Dp = 20.dp
    val IconGlyph24: Dp = 24.dp

    val SheetCorner28: Dp = 28.dp
    val CardCorner24: Dp = 24.dp
    val SquircleCorner16: Dp = 16.dp
    val InnerGroupCorner6: Dp = 6.dp
    val PillCorner: Dp = 28.dp
}

/**
 * Runtime configuration for Optional Principles #8–#14, provided via [LocalM3ExpressiveConfig].
 */
@Immutable
data class M3ExpressiveConfig(
    val concentricCorners: Boolean = true,      // #8
    val springMotion: Boolean = true,           // #9
    val tabularNumbers: Boolean = true,         // #10
    val adaptiveEdgeScrim: Boolean = true,      // #11
    val progressiveDisclosure: Boolean = false, // #12
    val edgeToEdgeThumbZone: Boolean = true,    // #13
    val microHaptics: Boolean = true            // #14
) {
    val numericFeatureSettings: String?
        get() = if (tabularNumbers) "tnum" else null

    fun innerRadius(outer: Dp, padding: Dp, minInner: Dp = 8.dp): Dp {
        val v = M3ExpressiveMath.computeConcentricRadiusDp(
            outerRadiusDp = outer.value,
            paddingDp = padding.value,
            concentricEnabled = concentricCorners,
            minInnerDp = minInner.value
        )
        return v.dp
    }

    fun groupedCardShape(isFirst: Boolean, isLast: Boolean): RoundedCornerShape {
        val outer = if (concentricCorners) M3Grid.CardCorner24 else 16.dp
        val inner = if (concentricCorners) M3Grid.InnerGroupCorner6 else 8.dp
        return RoundedCornerShape(
            topStart = if (isFirst) outer else inner,
            topEnd = if (isFirst) outer else inner,
            bottomStart = if (isLast) outer else inner,
            bottomEnd = if (isLast) outer else inner
        )
    }

    fun performTapHaptic(view: View, strong: Boolean = false) {
        if (!microHaptics) return
        val constant = if (strong) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    companion object {
        fun fromSettings(s: CompassSettings): M3ExpressiveConfig = M3ExpressiveConfig(
            concentricCorners = s.concentricCornersEnabled,
            springMotion = s.expressiveSpringMotion,
            tabularNumbers = s.tabularNumbersEnabled,
            adaptiveEdgeScrim = s.adaptiveEdgeScrim,
            progressiveDisclosure = s.progressiveDisclosureMode,
            edgeToEdgeThumbZone = s.edgeToEdgeThumbZone,
            microHaptics = s.microHapticsEnabled
        )
    }
}

val LocalM3ExpressiveConfig = compositionLocalOf { M3ExpressiveConfig() }

@Composable
fun ProvideM3ExpressiveConfig(
    config: M3ExpressiveConfig,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalM3ExpressiveConfig provides config, content = content)
}

/**
 * #7 & #9 Material 3 Expressive Shape-Morphing corner radius:
 * Morphs from Pill (inactiveDp = 24.dp) to Expressive Squircle (activeDp = 14.dp or 16.dp)
 * with spring physics when #9 is enabled, or instant snap when disabled.
 */
@Composable
fun rememberExpressiveMorphRadius(
    active: Boolean,
    inactiveDp: Dp = 24.dp,
    activeDp: Dp = 14.dp
): Dp {
    val cfg = LocalM3ExpressiveConfig.current
    val target = if (active) activeDp else inactiveDp
    if (!cfg.springMotion) return target
    val animated by animateDpAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "m3_expressive_morph"
    )
    return animated
}
