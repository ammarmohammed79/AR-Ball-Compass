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
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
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
import com.arballcompass.model.EmfStatus
import com.arballcompass.model.LockedTargetInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.NorthMode
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import java.util.Locale
import kotlin.math.roundToInt

private val TopHudUniformFontSize = 12.sp

/**
 * AR Heads-Up Display overlaid above the unified OpenGL ES 3.0 Camera + 3D Sphere surface.
 * Preserves backgroundless uniform 12.sp top-left & top-right telemetry (including Altitude & EMF µT),
 * while integrating Off-Screen Target Arrows, Mini 360° Polar Radar, Qibla quick toggle,
 * Save Waypoint pin, Clinometer, AR Photo Capture, and Haptic Lock-On feedback.
 */
@Composable
fun CompassHudOverlay(
    uiState: CompassUiState,
    settings: CompassSettings,
    visibleMarkers: List<ResolvedCityMarker>,
    hasCameraPermission: Boolean,
    hasLocationPermission: Boolean,
    statusMessage: String?,
    onToggleNorthMode: () -> Unit,
    onToggleArCamera: () -> Unit,
    onToggleQibla: () -> Unit,
    onToggleClinometer: () -> Unit,
    onOpenSaveWaypoint: () -> Unit,
    onCaptureArPhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiveCamera = settings.arCameraEnabled && hasCameraPermission
    val nightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED
    val accent = MaterialTheme.colorScheme.primary

    val primaryHudTextColor = when {
        nightRed -> NightRedInk
        isLiveCamera -> Color.White
        else -> InkPrimary
    }
    val secondaryHudTextColor = when {
        nightRed -> Color(0xFFE05252)
        isLiveCamera -> Color(0xFFF1F5F9)
        else -> Color(0xFF475569)
    }
    val hudTextShadow = if (isLiveCamera || nightRed) {
        Shadow(color = Color(0xB8000000), offset = Offset(0f, 1.5f), blurRadius = 6f)
    } else {
        Shadow(color = Color(0x33FFFFFF), offset = Offset(0f, 1f), blurRadius = 2f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Center AR Crosshair Reticle with Haptic Lock-On indicator
        CenterArReticle(
            azimuthDeg = uiState.displayAzimuthDeg,
            pitchDeg = uiState.pitchDeg,
            rollDeg = uiState.rollDeg,
            lockedTarget = uiState.lockedTarget,
            accentColor = when {
                nightRed -> NightRedInk
                isLiveCamera -> Color.White
                else -> accent
            },
            textColor = primaryHudTextColor,
            textShadow = hudTextShadow,
            modifier = Modifier.align(Alignment.Center)
        )

        // 2. Off-Screen Target Direction Arrows (Left / Right screen edges)
        if (settings.showOffScreenArrows && uiState.location.hasFix) {
            OffScreenTargetArrows(
                cameraTrueAzimuthDeg = uiState.trueAzimuthDeg,
                markers = visibleMarkers,
                distanceUnit = settings.distanceUnit,
                nightRed = nightRed,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 128.dp)
            )
        }

        // 3. Top-Left & Top-Right Backgroundless Uniform 12.sp Telemetry Layer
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
                TopLeftTelemetry(
                    uiState = uiState,
                    settings = settings,
                    isLiveCamera = isLiveCamera,
                    nightRed = nightRed,
                    primaryColor = primaryHudTextColor,
                    secondaryColor = secondaryHudTextColor,
                    accentColor = accent,
                    shadow = hudTextShadow,
                    onToggleNorthMode = onToggleNorthMode,
                    onOpenCalibration = onOpenCalibration,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(12.dp))

                TopRightTelemetry(
                    uiState = uiState,
                    settings = settings,
                    isLiveCamera = isLiveCamera,
                    nightRed = nightRed,
                    hasLocationPermission = hasLocationPermission,
                    primaryColor = primaryHudTextColor,
                    secondaryColor = secondaryHudTextColor,
                    shadow = hudTextShadow,
                    onRequestPermissions = onRequestPermissions,
                    modifier = Modifier.weight(1f)
                )
            }

            // Status / interference alerts
            if (!uiState.hasSensorSupport) {
                Spacer(modifier = Modifier.height(6.dp))
                HudInlineNotice(
                    text = "Orientation sensors not detected on this device.",
                    color = NorthRed,
                    shadow = hudTextShadow
                )
            } else if (uiState.emfStatus == EmfStatus.INTERFERENCE) {
                Spacer(modifier = Modifier.height(4.dp))
                HudInlineNotice(
                    text = "Magnetic interference detected (${uiState.magneticFieldMicroTesla.roundToInt()} µT) — move away from metal",
                    color = if (nightRed) NightRedInk else Color(0xFFFDE047),
                    shadow = hudTextShadow,
                    onClick = onOpenCalibration
                )
            } else if (uiState.waitingForGpsForTrueNorth) {
                Spacer(modifier = Modifier.height(4.dp))
                HudInlineNotice(
                    text = if (hasLocationPermission) {
                        "Acquiring GPS fix for True North (using Magnetic temporarily)"
                    } else {
                        "Tap to enable GPS for True North, Cities & Altitude"
                    },
                    color = if (nightRed) NightRedInk else if (isLiveCamera) Color(0xFFFDE047) else WarnAmber,
                    shadow = hudTextShadow,
                    onClick = if (!hasLocationPermission) onRequestPermissions else null
                )
            }
        }

        // 4. Bottom Interactive Dock: Clinometer + Radar + Quick Actions + Main Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Optional transient toast/confirmation pill (e.g. "AR Photo saved to Gallery")
            if (statusMessage != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .shadow(4.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(if (nightRed) NightRedPill else LightSurfacePill)
                        .border(1.dp, if (nightRed) NightRedBorder else accent, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = statusMessage,
                        color = if (nightRed) NightRedInk else InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Optional Clinometer & Height Estimator panel
            if (settings.showClinometer) {
                ClinometerPanel(
                    pitchDeg = uiState.pitchDeg,
                    rollDeg = uiState.rollDeg,
                    nightRed = nightRed,
                    onClose = onToggleClinometer
                )
            }

            // Middle dock row: Mini 360° Polar Radar (left) + Quick AR Tools (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (settings.showMiniRadar) {
                    MiniPolarRadar(
                        cameraTrueAzimuthDeg = uiState.trueAzimuthDeg,
                        markers = visibleMarkers,
                        horizonRangeKm = settings.horizonRangeKm,
                        nightRed = nightRed
                    )
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }

                // Compact horizontal quick tools row: Qibla, Pin Waypoint, Clinometer, AR Photo
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickRoundToolButton(
                        icon = Icons.Rounded.Explore,
                        contentDescription = "Qibla AR Mode",
                        label = "Qibla",
                        active = settings.qiblaModeEnabled,
                        activeColor = if (nightRed) NightRedInk else Color(0xFF059669),
                        nightRed = nightRed,
                        onClick = onToggleQibla
                    )
                    QuickRoundToolButton(
                        icon = Icons.Rounded.AddLocationAlt,
                        contentDescription = "Save Waypoint",
                        label = "Pin",
                        active = settings.customWaypoints.isNotEmpty(),
                        activeColor = if (nightRed) NightRedInk else Color(0xFF4F46E5),
                        nightRed = nightRed,
                        onClick = onOpenSaveWaypoint
                    )
                    QuickRoundToolButton(
                        icon = Icons.Rounded.Straighten,
                        contentDescription = "Clinometer",
                        label = "Slope",
                        active = settings.showClinometer,
                        activeColor = if (nightRed) NightRedInk else accent,
                        nightRed = nightRed,
                        onClick = onToggleClinometer
                    )
                    QuickRoundToolButton(
                        icon = Icons.Rounded.PhotoCamera,
                        contentDescription = "Capture AR Photo",
                        label = "Snap",
                        active = false,
                        activeColor = if (nightRed) NightRedInk else accent,
                        nightRed = nightRed,
                        onClick = onCaptureArPhoto
                    )
                }
            }

            // Primary Bottom Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LightHudControlButton(
                    icon = if (isLiveCamera) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    label = if (settings.arCameraEnabled) "AR Camera" else if (nightRed) "Night Sphere" else "Light Sphere",
                    highlighted = isLiveCamera,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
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
                    accentColor = if (nightRed) NightRedInk else WarnAmber,
                    nightRed = nightRed,
                    onClick = onOpenCalibration
                )

                LightHudControlButton(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    highlighted = false,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun TopLeftTelemetry(
    uiState: CompassUiState,
    settings: CompassSettings,
    isLiveCamera: Boolean,
    nightRed: Boolean,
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
        nightRed -> NightRedInk
        isTrue && isLiveCamera -> Color(0xFF4ADE80)
        isTrue -> Color(0xFF059669)
        isLiveCamera -> Color(0xFFFBBF24)
        else -> Color(0xFFD97706)
    }
    val accColor = when {
        nightRed -> NightRedInk
        uiState.accuracy == SensorAccuracy.HIGH -> if (isLiveCamera) Color(0xFF4ADE80) else GpsGreen
        uiState.accuracy == SensorAccuracy.MEDIUM -> if (isLiveCamera) Color(0xFF7DD3FC) else accentColor
        uiState.accuracy == SensorAccuracy.LOW -> if (isLiveCamera) Color(0xFFFBBF24) else WarnAmber
        else -> if (isLiveCamera) Color(0xFFF87171) else NorthRed
    }
    val emfColor = when {
        nightRed -> NightRedInk
        uiState.emfStatus == EmfStatus.INTERFERENCE -> if (isLiveCamera) Color(0xFFF87171) else NorthRed
        uiState.emfStatus == EmfStatus.WEAK -> if (isLiveCamera) Color(0xFFFBBF24) else WarnAmber
        else -> secondaryColor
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
                    color = when {
                        nightRed -> NightRedInk
                        uiState.cardinalDirection == "N" -> if (isLiveCamera) Color(0xFFFF5A65) else NorthRed
                        isLiveCamera -> Color(0xFF7DD3FC)
                        else -> accentColor
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = shadow
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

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
            val emfSuffix = if (uiState.magneticFieldMicroTesla > 0.5f) {
                " • ${uiState.magneticFieldMicroTesla.roundToInt()} µT"
            } else {
                ""
            }
            Text(
                text = "SENSOR: ${uiState.accuracy.label.uppercase(Locale.US)}$emfSuffix",
                style = TextStyle(
                    color = emfColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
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
    nightRed: Boolean,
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
        nightRed -> NightRedInk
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

        if (loc.hasFix) {
            Text(
                text = OrientationMath.formatCoordinate(loc.latitude, true, settings.coordinateFormat),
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
                text = OrientationMath.formatCoordinate(loc.longitude, false, settings.coordinateFormat),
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
                    color = when {
                        nightRed -> NightRedInk
                        isLiveCamera -> Color(0xFF7DD3FC)
                        else -> MaterialTheme.colorScheme.primary
                    },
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
    lockedTarget: LockedTargetInfo?,
    accentColor: Color,
    textColor: Color,
    textShadow: Shadow,
    modifier: Modifier = Modifier
) {
    val activeColor = when (lockedTarget?.kind) {
        MarkerKind.QIBLA -> Color(0xFF22C55E)
        MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF818CF8)
        MarkerKind.TRACKED_CITY -> Color(0xFFFB7185)
        else -> accentColor
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (lockedTarget != null) {
            Text(
                text = "LOCKED: ${lockedTarget.label.uppercase(Locale.US)}",
                style = TextStyle(
                    color = activeColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    shadow = textShadow
                ),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        Box(
            modifier = Modifier.size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerRadius = size.minDimension * 0.35f
                val innerGap = 8.dp.toPx()

                drawCircle(
                    color = Color(0x44000000),
                    radius = outerRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.2.dp.toPx())
                )
                drawCircle(
                    color = activeColor.copy(alpha = if (lockedTarget != null) 1f else 0.85f),
                    radius = outerRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (lockedTarget != null) 2.4.dp.toPx() else 1.5.dp.toPx())
                )

                drawCircle(
                    color = activeColor,
                    radius = if (lockedTarget != null) 3.4.dp.toPx() else 2.6.dp.toPx(),
                    center = Offset(cx, cy)
                )

                rotate(degrees = -rollDeg, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = activeColor,
                        start = Offset(cx - outerRadius - 12.dp.toPx(), cy),
                        end = Offset(cx - innerGap, cy),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = activeColor,
                        start = Offset(cx + innerGap, cy),
                        end = Offset(cx + outerRadius + 12.dp.toPx(), cy),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                drawLine(
                    color = activeColor.copy(alpha = 0.85f),
                    start = Offset(cx, cy - outerRadius - 7.dp.toPx()),
                    end = Offset(cx, cy - outerRadius + 4.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawLine(
                    color = activeColor.copy(alpha = 0.85f),
                    start = Offset(cx, cy + outerRadius - 4.dp.toPx()),
                    end = Offset(cx, cy + outerRadius + 7.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }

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
private fun QuickRoundToolButton(
    icon: ImageVector,
    contentDescription: String,
    label: String,
    active: Boolean,
    activeColor: Color,
    nightRed: Boolean,
    onClick: () -> Unit
) {
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val border = when {
        active -> activeColor
        nightRed -> NightRedBorder
        else -> LightBorderSubtle
    }
    val tint = when {
        active -> activeColor
        nightRed -> NightRedInk
        else -> InkPrimary
    }

    Column(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (active) 1.6.dp else 1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LightHudControlButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    accentColor: Color,
    nightRed: Boolean,
    onClick: () -> Unit
) {
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val borderColor = when {
        highlighted -> accentColor
        nightRed -> NightRedBorder
        else -> LightBorderSubtle
    }
    val contentColor = when {
        highlighted -> accentColor
        nightRed -> NightRedInk
        else -> InkPrimary
    }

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
