package com.arballcompass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.NorthMode
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Light / White theme AR Heads-Up Display overlaid above the live CameraX view
 * and 3D Spherical Compass.
 *
 * Top-left and top-right telemetry text float cleanly with NO background box over
 * the live camera feed, using crisp typography and adaptive contrast shadows.
 */
@Composable
fun CompassHudOverlay(
    uiState: CompassUiState,
    settings: CompassSettings,
    hasCameraPermission: Boolean,
    hasLocationPermission: Boolean,
    onToggleNorthMode: () -> Unit,
    onToggleArCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiveCamera = settings.arCameraEnabled && hasCameraPermission
    val accent = MaterialTheme.colorScheme.primary

    // Over live camera video: bright crisp white text with subtle shadow (no background box).
    // Over Light/White sphere backdrop (camera off): deep charcoal ink text (no background box).
    val primaryHudTextColor = if (isLiveCamera) Color.White else InkPrimary
    val secondaryHudTextColor = if (isLiveCamera) Color(0xFFF1F5F9) else InkSecondary
    val hudTextShadow = if (isLiveCamera) {
        Shadow(
            color = Color(0xB8000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    } else {
        Shadow(
            color = Color(0x33FFFFFF),
            offset = Offset(0f, 1f),
            blurRadius = 2f
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Center AR Crosshair Reticle with live sensor roll wings
        CenterArReticle(
            azimuthDeg = uiState.displayAzimuthDeg,
            pitchDeg = uiState.pitchDeg,
            rollDeg = uiState.rollDeg,
            accentColor = if (isLiveCamera) Color.White else accent,
            textColor = primaryHudTextColor,
            textShadow = hudTextShadow,
            modifier = Modifier.align(Alignment.Center)
        )

        // 2. Top-Left & Top-Right Backgroundless Telemetry Layer
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // TOP-LEFT (NO BACKGROUND): App Title, Heading, Cardinal, North Mode, Accuracy
                TopLeftTelemetry(
                    uiState = uiState,
                    settings = settings,
                    isLiveCamera = isLiveCamera,
                    primaryColor = primaryHudTextColor,
                    secondaryColor = secondaryHudTextColor,
                    accentColor = accent,
                    shadow = hudTextShadow,
                    onToggleNorthMode = onToggleNorthMode,
                    onOpenCalibration = onOpenCalibration,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // TOP-RIGHT (NO BACKGROUND): Elevation/Roll, Altitude, GPS Coordinates, Declination
                TopRightTelemetry(
                    uiState = uiState,
                    settings = settings,
                    isLiveCamera = isLiveCamera,
                    hasLocationPermission = hasLocationPermission,
                    primaryColor = primaryHudTextColor,
                    secondaryColor = secondaryHudTextColor,
                    shadow = hudTextShadow,
                    onRequestPermissions = onRequestPermissions,
                    modifier = Modifier.weight(1f)
                )
            }

            // Subtle status line if sensors missing or True North waiting for GPS
            if (!uiState.hasSensorSupport) {
                Spacer(modifier = Modifier.height(8.dp))
                HudInlineNotice(
                    text = "Orientation sensors not detected on this device.",
                    color = NorthRed,
                    shadow = hudTextShadow
                )
            } else if (uiState.waitingForGpsForTrueNorth) {
                Spacer(modifier = Modifier.height(6.dp))
                HudInlineNotice(
                    text = if (hasLocationPermission) {
                        "Acquiring GPS fix for True North (using Magnetic temporarily)"
                    } else {
                        "Tap to enable GPS for True North & Altitude"
                    },
                    color = if (isLiveCamera) Color(0xFFFDE047) else WarnAmber,
                    shadow = hudTextShadow,
                    onClick = if (!hasLocationPermission) onRequestPermissions else null
                )
            }
        }

        // 3. Bottom Floating Light/White Action Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LightHudControlButton(
                icon = if (isLiveCamera) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                label = if (settings.arCameraEnabled) "AR Camera" else "Light Sphere",
                highlighted = isLiveCamera,
                accentColor = accent,
                onClick = {
                    if (!hasCameraPermission && !settings.arCameraEnabled) {
                        onRequestPermissions()
                    } else {
                        onToggleArCamera()
                    }
                }
            )

            LightHudControlButton(
                icon = Icons.Rounded.Tune,
                label = "Calibrate",
                highlighted = uiState.accuracy == SensorAccuracy.LOW ||
                    uiState.accuracy == SensorAccuracy.UNRELIABLE,
                accentColor = WarnAmber,
                onClick = onOpenCalibration
            )

            LightHudControlButton(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                highlighted = false,
                accentColor = accent,
                onClick = onOpenSettings
            )
        }
    }
}

private val TopHudUniformFontSize = 12.sp

@Composable
private fun TopLeftTelemetry(
    uiState: CompassUiState,
    settings: CompassSettings,
    isLiveCamera: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    shadow: Shadow,
    onToggleNorthMode: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headingInt = uiState.displayAzimuthDeg.roundToInt() % 360
    val isTrue = settings.northMode == NorthMode.TRUE_NORTH
    val modeColor = when {
        isTrue && isLiveCamera -> Color(0xFF4ADE80)
        isTrue -> Color(0xFF059669)
        isLiveCamera -> Color(0xFFFBBF24)
        else -> Color(0xFFD97706)
    }
    val accColor = when (uiState.accuracy) {
        SensorAccuracy.HIGH -> if (isLiveCamera) Color(0xFF4ADE80) else GpsGreen
        SensorAccuracy.MEDIUM -> if (isLiveCamera) Color(0xFF7DD3FC) else accentColor
        SensorAccuracy.LOW -> if (isLiveCamera) Color(0xFFFBBF24) else WarnAmber
        SensorAccuracy.UNRELIABLE -> if (isLiveCamera) Color(0xFFF87171) else NorthRed
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "AR BALL COMPASS",
            style = TextStyle(
                color = secondaryColor,
                fontSize = TopHudUniformFontSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                shadow = shadow
            )
        )

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = String.format(Locale.US, "%03d°", headingInt),
                style = TextStyle(
                    color = primaryColor,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 40.sp,
                    shadow = shadow
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiState.cardinalDirection,
                style = TextStyle(
                    color = if (uiState.cardinalDirection == "N") {
                        if (isLiveCamera) Color(0xFFFF5A65) else NorthRed
                    } else if (isLiveCamera) {
                        Color(0xFF7DD3FC)
                    } else {
                        accentColor
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = shadow
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Backgroundless tappable North Mode text (uniform top HUD size)
        Row(
            modifier = Modifier.clickable(onClick = onToggleNorthMode),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = "Toggle North Mode",
                tint = modeColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = settings.northMode.shortLabel,
                style = TextStyle(
                    color = modeColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    shadow = shadow
                )
            )
        }

        // Backgroundless tappable Sensor Accuracy indicator (uniform top HUD size)
        Row(
            modifier = Modifier.clickable(onClick = onOpenCalibration),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "SENSOR: ${uiState.accuracy.label.uppercase(Locale.US)}",
                style = TextStyle(
                    color = secondaryColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    shadow = shadow
                )
            )
        }
    }
}

@Composable
private fun TopRightTelemetry(
    uiState: CompassUiState,
    settings: CompassSettings,
    isLiveCamera: Boolean,
    hasLocationPermission: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    shadow: Shadow,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loc = uiState.location
    val pitchInt = uiState.pitchDeg.roundToInt()
    val rollInt = uiState.rollDeg.roundToInt()
    val gpsColor = when {
        loc.hasFix && isLiveCamera -> Color(0xFF4ADE80)
        loc.hasFix -> GpsGreen
        isLiveCamera -> Color(0xFFFBBF24)
        else -> WarnAmber
    }

    Column(
        modifier = modifier.clickable(enabled = !hasLocationPermission, onClick = onRequestPermissions),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Elevation (Pitch) & Roll (uniform top HUD size)
        Text(
            text = String.format(Locale.US, "EL %+d°  •  ROLL %+d°", pitchInt, rollInt),
            style = TextStyle(
                color = primaryColor,
                fontSize = TopHudUniformFontSize,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                shadow = shadow
            )
        )

        // Altitude (uniform top HUD size, no background)
        Text(
            text = if (loc.hasFix) {
                "ALT ${OrientationMath.formatAltitude(loc.altitudeMeters, settings.altitudeUnit)}"
            } else {
                "ALT --"
            },
            style = TextStyle(
                color = primaryColor,
                fontSize = TopHudUniformFontSize,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                shadow = shadow
            )
        )

        // GPS Coordinates (uniform top HUD size)
        if (loc.hasFix) {
            Text(
                text = OrientationMath.formatCoordinate(
                    loc.latitude,
                    isLatitude = true,
                    format = settings.coordinateFormat
                ),
                style = TextStyle(
                    color = secondaryColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End,
                    shadow = shadow
                )
            )
            Text(
                text = OrientationMath.formatCoordinate(
                    loc.longitude,
                    isLatitude = false,
                    format = settings.coordinateFormat
                ),
                style = TextStyle(
                    color = secondaryColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End,
                    shadow = shadow
                )
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GpsNotFixed,
                    contentDescription = "GPS Searching",
                    tint = gpsColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (hasLocationPermission) "GPS SEARCHING..." else "ENABLE GPS",
                    style = TextStyle(
                        color = gpsColor,
                        fontSize = TopHudUniformFontSize,
                        fontWeight = FontWeight.Bold,
                        shadow = shadow
                    )
                )
            }
        }

        // Magnetic Declination + GPS Lock status (uniform top HUD size)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loc.hasFix) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = "GPS Locked",
                    tint = gpsColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = if (loc.hasFix) {
                    "DECL ${OrientationMath.formatDeclination(loc.declinationDegrees)}"
                } else {
                    "DECL --"
                },
                style = TextStyle(
                    color = if (isLiveCamera) Color(0xFF7DD3FC) else MaterialTheme.colorScheme.primary,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End,
                    shadow = shadow
                )
            )
        }
    }
}

@Composable
private fun CenterArReticle(
    azimuthDeg: Float,
    pitchDeg: Float,
    rollDeg: Float,
    accentColor: Color,
    textColor: Color,
    textShadow: Shadow,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerRadius = size.minDimension * 0.35f
                val innerGap = 8.dp.toPx()

                // Subtle contrast halo ring
                drawCircle(
                    color = Color(0x44000000),
                    radius = outerRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.85f),
                    radius = outerRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                drawCircle(
                    color = accentColor,
                    radius = 2.6.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Live sensor roll horizon wings
                rotate(degrees = -rollDeg, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = accentColor,
                        start = Offset(cx - outerRadius - 12.dp.toPx(), cy),
                        end = Offset(cx - innerGap, cy),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(cx + innerGap, cy),
                        end = Offset(cx + outerRadius + 12.dp.toPx(), cy),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Vertical top/bottom ticks
                drawLine(
                    color = accentColor.copy(alpha = 0.85f),
                    start = Offset(cx, cy - outerRadius - 7.dp.toPx()),
                    end = Offset(cx, cy - outerRadius + 4.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.85f),
                    start = Offset(cx, cy + outerRadius - 4.dp.toPx()),
                    end = Offset(cx, cy + outerRadius + 7.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }

        // Backgroundless target bearing readout beneath reticle
        Text(
            text = String.format(
                Locale.US,
                "%03d°  •  EL %+d°",
                azimuthDeg.roundToInt() % 360,
                pitchDeg.roundToInt()
            ),
            style = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun LightHudControlButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bg = LightSurfacePill
    val borderColor = if (highlighted) accentColor else LightBorderSubtle
    val contentColor = if (highlighted) accentColor else InkPrimary

    Row(
        modifier = Modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(if (highlighted) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HudInlineNotice(
    text: String,
    color: Color,
    shadow: Shadow,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = TextStyle(
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                shadow = shadow
            )
        )
    }
}
