package com.arballcompass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode

val LightSurfaceWhite = Color(0xFFFFFFFF)
val LightSurfaceSoft = Color(0xFFF4F7FB)
val LightSurfacePill = Color(0xEBFFFFFF)
val LightBorderSubtle = Color(0x260F172A)
val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF475569)
val InkMuted = Color(0xFF64748B)
val NorthRed = Color(0xFFDC2626)
val GpsGreen = Color(0xFF16A34A)
val WarnAmber = Color(0xFFD97706)

// Night-Vision Red astronomy palette (preserves scotopic night vision)
val NightRedSurface = Color(0xFF140404)
val NightRedSurfaceSoft = Color(0xFF210707)
val NightRedPill = Color(0xE61A0505)
val NightRedBorder = Color(0x66EF4444)
val NightRedInk = Color(0xFFFF6B6B)
val NightRedInkMuted = Color(0xFFCC4444)

@Composable
fun ArBallCompassTheme(
    sphereTheme: SphereTheme = SphereTheme.CYBER_CYAN,
    visualMode: UiVisualMode = UiVisualMode.LIGHT_WHITE,
    content: @Composable () -> Unit
) {
    val scheme = if (visualMode == UiVisualMode.NIGHT_VISION_RED) {
        darkColorScheme(
            primary = Color(0xFFEF4444),
            onPrimary = Color(0xFF1C0404),
            secondary = Color(0xFFDC2626),
            onSecondary = Color.White,
            background = NightRedSurface,
            onBackground = NightRedInk,
            surface = NightRedSurface,
            onSurface = NightRedInk,
            surfaceVariant = NightRedSurfaceSoft,
            onSurfaceVariant = NightRedInkMuted,
            outline = Color(0xFF7F1D1D),
            error = Color(0xFFF87171),
            onError = Color(0xFF1C0404)
        )
    } else {
        val accent = when (sphereTheme) {
            SphereTheme.CYBER_CYAN -> Color(0xFF0284C7)
            SphereTheme.AVIATION_AMBER -> Color(0xFFD97706)
            SphereTheme.TACTICAL_EMERALD -> Color(0xFF059669)
        }
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = Color(0xFF334155),
            onSecondary = Color.White,
            background = LightSurfaceWhite,
            onBackground = InkPrimary,
            surface = LightSurfaceWhite,
            onSurface = InkPrimary,
            surfaceVariant = LightSurfaceSoft,
            onSurfaceVariant = InkSecondary,
            outline = Color(0xFFCBD5E1),
            error = NorthRed,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
