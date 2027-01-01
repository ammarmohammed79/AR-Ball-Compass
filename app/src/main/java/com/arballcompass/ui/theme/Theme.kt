package com.arballcompass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode

// -------------------------------------------------------------------------
// #1 Solid Colour System & #4 Surface Hierarchy (Light / White Expressive)
// -------------------------------------------------------------------------
val LightSurfaceWhite = Color(0xFFFFFFFF)         // Level 0: Sheet & Canvas Surface
val LightSurfaceSoft = Color(0xFFF5F8FC)          // Level 1: SurfaceContainerLow (Grouped Cards)
val LightSurfaceContainer = Color(0xFFEAEFF7)     // Level 2: SurfaceContainer (Search Pill / Unselected Controls)
val LightSurfaceContainerHigh = Color(0xFFDDE6F2) // Level 3: SurfaceContainerHigh (Floating Dock / Elevated Pills)
val LightSurfacePill = Color(0xF7FFFFFF)          // Floating Expressive Toolbar on Camera
val LightBorderSubtle = Color(0x140F172A)         // Ultra-subtle hairline only where contrast requires it

val M3PrimaryBlue = Color(0xFF0B57D0)
val M3PrimaryContainer = Color(0xFFD3E3FD)
val M3OnPrimaryContainer = Color(0xFF041E49)
val M3SecondaryContainer = Color(0xFFC2E7FF)
val M3OnSecondaryContainer = Color(0xFF001D35)
val M3GpsContainer = Color(0xFFC4EED0)
val M3OnGpsContainer = Color(0xFF072711)
val M3TargetContainer = Color(0xFFFFDAD6)
val M3OnTargetContainer = Color(0xFF410002)

val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF475569)
val InkMuted = Color(0xFF64748B)
val NorthRed = Color(0xFFBA1A1A)
val GpsGreen = Color(0xFF146C2E)
val WarnAmber = Color(0xFFB45309)

// -------------------------------------------------------------------------
// Night-Vision Red Expressive Solid Tonal Hierarchy (preserves scotopic vision)
// -------------------------------------------------------------------------
val NightRedSurface = Color(0xFF110202)           // Level 0
val NightRedSurfaceSoft = Color(0xFF1C0505)       // Level 1
val NightRedContainer = Color(0xFF2A0808)         // Level 2
val NightRedContainerHigh = Color(0xFF3B0C0C)     // Level 3
val NightRedPill = Color(0xF01C0505)
val NightRedBorder = Color(0x55FF453A)
val NightRedInk = Color(0xFFFF6961)
val NightRedInkMuted = Color(0xFFC94A4A)
val NightRedPrimaryContainer = Color(0xFF5C1111)
val NightRedOnPrimaryContainer = Color(0xFFFFDAD6)

// -------------------------------------------------------------------------
// #3 Material 3 Expressive Typographic Hierarchy
// -------------------------------------------------------------------------
val ArBallExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 44.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-1.0).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun ArBallCompassTheme(
    sphereTheme: SphereTheme = SphereTheme.CYBER_CYAN,
    visualMode: UiVisualMode = UiVisualMode.LIGHT_WHITE,
    expressiveConfig: M3ExpressiveConfig = M3ExpressiveConfig(),
    content: @Composable () -> Unit
) {
    val scheme = if (visualMode == UiVisualMode.NIGHT_VISION_RED) {
        darkColorScheme(
            primary = Color(0xFFFF453A),
            onPrimary = Color(0xFF1A0202),
            primaryContainer = NightRedPrimaryContainer,
            onPrimaryContainer = NightRedOnPrimaryContainer,
            secondary = Color(0xFFFF6961),
            onSecondary = Color(0xFF1A0202),
            secondaryContainer = NightRedContainerHigh,
            onSecondaryContainer = NightRedOnPrimaryContainer,
            tertiary = Color(0xFFFF3B30),
            onTertiary = Color.White,
            background = NightRedSurface,
            onBackground = NightRedInk,
            surface = NightRedSurface,
            onSurface = NightRedInk,
            surfaceVariant = NightRedSurfaceSoft,
            onSurfaceVariant = NightRedInkMuted,
            surfaceContainerLow = NightRedSurfaceSoft,
            surfaceContainer = NightRedContainer,
            surfaceContainerHigh = NightRedContainerHigh,
            outline = Color(0xFF7F1D1D),
            outlineVariant = Color(0xFF4A0E0E),
            error = Color(0xFFFF6961),
            onError = Color(0xFF1C0404)
        )
    } else {
        // Solid tonal M3 Expressive Light/White scheme anchored on M3 Primary Blue (or selected sphere accent)
        val primaryRole = if (sphereTheme == SphereTheme.CYBER_CYAN || sphereTheme == SphereTheme.ARCTIC_M15_SKY || sphereTheme == SphereTheme.PURE_WHITE_GLASS) {
            M3PrimaryBlue
        } else {
            Color(sphereTheme.accentHex)
        }
        lightColorScheme(
            primary = primaryRole,
            onPrimary = Color.White,
            primaryContainer = M3PrimaryContainer,
            onPrimaryContainer = M3OnPrimaryContainer,
            secondary = Color(0xFF00639B),
            onSecondary = Color.White,
            secondaryContainer = M3SecondaryContainer,
            onSecondaryContainer = M3OnSecondaryContainer,
            tertiary = NorthRed,
            onTertiary = Color.White,
            tertiaryContainer = M3TargetContainer,
            onTertiaryContainer = M3OnTargetContainer,
            background = LightSurfaceWhite,
            onBackground = InkPrimary,
            surface = LightSurfaceWhite,
            onSurface = InkPrimary,
            surfaceVariant = LightSurfaceSoft,
            onSurfaceVariant = InkSecondary,
            surfaceContainerLow = LightSurfaceSoft,
            surfaceContainer = LightSurfaceContainer,
            surfaceContainerHigh = LightSurfaceContainerHigh,
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = NorthRed,
            onError = Color.White
        )
    }

    ProvideM3ExpressiveConfig(config = expressiveConfig) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ArBallExpressiveTypography,
            content = content
        )
    }
}
