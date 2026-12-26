package com.arballcompass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.arballcompass.model.SphereTheme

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

@Composable
fun ArBallCompassTheme(
    sphereTheme: SphereTheme = SphereTheme.CYBER_CYAN,
    content: @Composable () -> Unit
) {
    val accent = when (sphereTheme) {
        SphereTheme.CYBER_CYAN -> Color(0xFF0284C7)
        SphereTheme.AVIATION_AMBER -> Color(0xFFD97706)
        SphereTheme.TACTICAL_EMERALD -> Color(0xFF059669)
    }

    val scheme = lightColorScheme(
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

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
