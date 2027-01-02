package com.arballcompass.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arballcompass.data.MediaAttachmentManager
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.ProCoordinatesMath
import com.arballcompass.geo.V230ProMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.BottomBarStyle
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.GhostReference
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceContainer
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.LocalM3ExpressiveConfig
import com.arballcompass.ui.theme.M3Grid
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedContainer
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

// =============================================================================
// #1 BOTTOM ACTION BAR STYLES (B1–B4)
// =============================================================================

@Composable
fun BottomActionStyledBar(
    uiState: CompassUiState,
    settings: CompassSettings,
    isLiveCamera: Boolean,
    hasCameraPermission: Boolean,
    nightRed: Boolean,
    appLang: AppLanguage,
    onRequestPermissions: () -> Unit,
    onToggleArCamera: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val hostView = LocalView.current
    val accent = MaterialTheme.colorScheme.primary
    val needsCalib = uiState.accuracy == SensorAccuracy.LOW ||
        uiState.accuracy == SensorAccuracy.UNRELIABLE
    val showCalib = !m3.progressiveDisclosure || needsCalib

    val camLabel = if (settings.arCameraEnabled) {
        AppStrings.pick(appLang, "AR Camera", "كاميرا AR")
    } else if (nightRed) {
        AppStrings.pick(appLang, "Night Sky", "سماء ليلية")
    } else {
        AppStrings.pick(appLang, "Digital Sky", "سماء رقمية")
    }
    val calibLabel = AppStrings.pick(appLang, "Calibrate", "معايرة")
    val settingsLabel = AppStrings.pick(appLang, "Settings", "الإعدادات")
    val camIcon = if (isLiveCamera) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff
    val onCamClick: () -> Unit = {
        m3.performTapHaptic(hostView)
        if (!hasCameraPermission && !settings.arCameraEnabled) onRequestPermissions() else onToggleArCamera()
    }

    val bottomPad = if (m3.edgeToEdgeThumbZone) M3Grid.Space4 else 0.dp
    val pillBg = if (nightRed) NightRedPill else LightSurfacePill
    val containerBg = if (nightRed) NightRedContainer else LightSurfaceContainer
    val ink = if (nightRed) NightRedInk else InkPrimary
    val onPrim = if (nightRed) MaterialTheme.colorScheme.onPrimary else Color.White

    when (settings.bottomBarStyle) {
        BottomBarStyle.CLASSIC_FULL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPad),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LightHudControlButton(
                    icon = camIcon,
                    label = camLabel,
                    highlighted = isLiveCamera,
                    isPrimarySolid = false,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
                    onClick = onCamClick,
                    modifier = Modifier.weight(1f)
                )
                if (showCalib) {
                    LightHudControlButton(
                        icon = Icons.Rounded.Tune,
                        label = calibLabel,
                        highlighted = needsCalib,
                        isPrimarySolid = false,
                        accentColor = if (nightRed) NightRedInk else WarnAmber,
                        nightRed = nightRed,
                        onClick = onOpenCalibration
                    )
                }
                LightHudControlButton(
                    icon = Icons.Rounded.Settings,
                    label = settingsLabel,
                    highlighted = true,
                    isPrimarySolid = true,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
                    onClick = onOpenSettings
                )
            }
        }

        BottomBarStyle.UNIFIED_PILL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPad)
                    .shadow(5.dp, RoundedCornerShape(M3Grid.PillCorner))
                    .clip(RoundedCornerShape(M3Grid.PillCorner))
                    .background(pillBg)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(M3Grid.PillCorner))
                        .background(if (isLiveCamera) accent.copy(alpha = 0.14f) else containerBg)
                        .clickable(onClick = onCamClick)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(camIcon, contentDescription = camLabel, tint = if (isLiveCamera) accent else ink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(camLabel, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                if (showCalib) {
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(M3Grid.PillCorner))
                            .background(if (needsCalib) WarnAmber.copy(alpha = 0.22f) else containerBg)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onOpenCalibration()
                            }
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = calibLabel, tint = if (needsCalib) WarnAmber else ink, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(calibLabel, color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(M3Grid.PillCorner))
                        .background(accent)
                        .clickable {
                            m3.performTapHaptic(hostView)
                            onOpenSettings()
                        }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = settingsLabel, tint = onPrim, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(settingsLabel, color = onPrim, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        BottomBarStyle.COMPACT_ICONS -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPad),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .shadow(4.dp, RoundedCornerShape(M3Grid.PillCorner))
                        .clip(RoundedCornerShape(M3Grid.PillCorner))
                        .background(pillBg)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isLiveCamera) accent.copy(alpha = 0.16f) else containerBg)
                            .clickable(onClick = onCamClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(camIcon, contentDescription = camLabel, tint = if (isLiveCamera) accent else ink, modifier = Modifier.size(19.dp))
                    }
                    if (showCalib) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (needsCalib) WarnAmber.copy(alpha = 0.24f) else containerBg)
                                .clickable {
                                    m3.performTapHaptic(hostView)
                                    onOpenCalibration()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = calibLabel, tint = if (needsCalib) WarnAmber else ink, modifier = Modifier.size(19.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(M3Grid.PillCorner))
                            .background(accent)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onOpenSettings()
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = settingsLabel, tint = onPrim, modifier = Modifier.size(17.dp))
                            Text(settingsLabel, color = onPrim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        BottomBarStyle.FLOATING_FABS -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .shadow(4.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .clickable(onClick = onCamClick)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(camIcon, contentDescription = camLabel, tint = if (isLiveCamera) accent else ink, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (settings.arCameraEnabled) "AR" else AppStrings.pick(appLang, "Sky", "سماء"),
                        color = ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (showCalib) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(4.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (needsCalib) WarnAmber else pillBg)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onOpenCalibration()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = calibLabel,
                            tint = if (needsCalib) Color.White else ink,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(5.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent)
                        .clickable {
                            m3.performTapHaptic(hostView)
                            onOpenSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = settingsLabel, tint = onPrim, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// =============================================================================
// #6 AR GHOST PHOTO ALIGNMENT OVERLAY & CONTROL BAR
// =============================================================================

@Composable
fun GhostPhotoViewportOverlay(
    activeGhost: GhostReference,
    opacity: Float,
    currentAzimuthDeg: Float,
    currentPitchDeg: Float,
    currentZoom: Float,
    nightRed: Boolean,
    appLang: AppLanguage,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(activeGhost.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(activeGhost.filePath) {
        bitmap = withContext(Dispatchers.IO) {
            MediaAttachmentManager.loadBitmap(activeGhost.filePath, maxDim = 1280)
        }
    }

    val align = V230ProMath.computeGhostAlignment(
        currentAzimuthDeg = currentAzimuthDeg,
        currentPitchDeg = currentPitchDeg,
        currentZoom = currentZoom,
        refAzimuthDeg = activeGhost.azimuthDeg,
        refPitchDeg = activeGhost.pitchDeg,
        refZoom = activeGhost.zoomRatio
    )

    Box(modifier = modifier.fillMaxSize()) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = activeGhost.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(opacity.coerceIn(0.10f, 0.80f))
            )
        }

        // Compact floating alignment telemetry badge at top-center
        val badgeBg = when {
            align.isFullyAligned -> if (nightRed) NightRedInk else GpsGreen
            nightRed -> NightRedPill
            else -> Color(0xE60F172A)
        }
        val azArrow = when {
            align.isAzimuthAligned -> "✓"
            align.deltaAzimuthDeg > 0f -> "→ ${String.format(Locale.US, "%.1f°", abs(align.deltaAzimuthDeg))}"
            else -> "← ${String.format(Locale.US, "%.1f°", abs(align.deltaAzimuthDeg))}"
        }
        val pitchArrow = when {
            align.isPitchAligned -> "✓"
            align.deltaPitchDeg > 0f -> "↑ ${String.format(Locale.US, "%.1f°", abs(align.deltaPitchDeg))}"
            else -> "↓ ${String.format(Locale.US, "%.1f°", abs(align.deltaPitchDeg))}"
        }
        val zoomHint = if (abs(align.deltaZoom) > 0.12f) {
            " • ${String.format(Locale.US, "%.1fx", activeGhost.zoomRatio)}"
        } else ""

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .shadow(4.dp, RoundedCornerShape(M3Grid.PillCorner))
                .clip(RoundedCornerShape(M3Grid.PillCorner))
                .background(badgeBg)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (align.isFullyAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Layers,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (align.isFullyAligned) {
                    AppStrings.pick(appLang, "GHOST ALIGNED • READY TO SNAP", "تطابق مثالي • جاهز للتصوير")
                } else {
                    "AZ $azArrow  •  EL $pitchArrow$zoomHint"
                },
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun GhostPhotoControlPanel(
    ghostReferences: List<GhostReference>,
    activeGhost: GhostReference?,
    opacity: Float,
    nightRed: Boolean,
    appLang: AppLanguage,
    onOpacityChange: (Float) -> Unit,
    onCaptureReference: () -> Unit,
    onSelectGhost: (GhostReference?) -> Unit,
    onDeleteGhost: (String) -> Unit,
    onCaptureAlignedAfter: () -> Unit,
    onClose: () -> Unit
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val soft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFE2E8F0)
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    AppStrings.pick(appLang, "AR Ghost Alignment", "تطابق الصور بالشبح الشفاف"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(17.dp))
            }
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCaptureReference,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    AppStrings.pick(appLang, "Save Ref", "حفظ مرجع"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            if (activeGhost != null) {
                OutlinedButton(
                    onClick = onCaptureAlignedAfter,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        AppStrings.pick(appLang, "Snap After", "تصوير بعد"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        if (activeGhost != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    AppStrings.pick(appLang, "Opacity ${(opacity * 100).roundToInt()}%", "الشفافية ${(opacity * 100).roundToInt()}%"),
                    color = muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(84.dp)
                )
                Slider(
                    value = opacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.15f..0.75f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (ghostReferences.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ghostReferences.asReversed().forEach { ref ->
                    val sel = activeGhost?.id == ref.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.16f) else soft)
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else border, RoundedCornerShape(10.dp))
                            .clickable { onSelectGhost(if (sel) null else ref) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${ref.name} (${ref.azimuthDeg.roundToInt()}°)",
                            color = if (sel) accent else ink,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Delete",
                            tint = muted,
                            modifier = Modifier
                                .size(13.dp)
                                .clickable { onDeleteGhost(ref.id) }
                        )
                    }
                }
            }
        } else {
            Text(
                AppStrings.pick(appLang, "Tap Save Ref to store current view + compass angle for future Before/After alignment.", "اضغط «حفظ مرجع» لالتقاط المشهد مع زاوية البوصلة والميل لمطابقتها لاحقاً."),
                color = muted,
                fontSize = 11.sp
            )
        }
    }
}

// =============================================================================
// #9 MEDIA ATTACHMENT STRIP & FULL-SCREEN PHOTO PREVIEW
// =============================================================================

@Composable
fun MediaAttachmentRow(
    photoPath: String?,
    audioPath: String?,
    isRecordingThis: Boolean,
    isPlayingThis: Boolean,
    nightRed: Boolean,
    appLang: AppLanguage,
    onAttachPhoto: () -> Unit,
    onViewPhoto: (String) -> Unit,
    onToggleRecordAudio: () -> Unit,
    onTogglePlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val soft = if (nightRed) NightRedSurfaceSoft else LightSurfaceContainer
    val ink = if (nightRed) NightRedInk else InkPrimary
    var thumb by remember(photoPath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photoPath) {
        thumb = withContext(Dispatchers.IO) {
            MediaAttachmentManager.loadBitmap(photoPath, maxDim = 220)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (thumb != null && photoPath != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = "Snapshot",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, accent, RoundedCornerShape(8.dp))
                    .clickable { onViewPhoto(photoPath) }
            )
        }

        // Attach / Retake AR Snapshot button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(soft)
                .clickable(onClick = onAttachPhoto)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = if (photoPath != null) {
                    AppStrings.pick(appLang, "Retake", "تحديث صورة")
                } else {
                    AppStrings.pick(appLang, "+ Photo", "+ صورة")
                },
                color = ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Record / Stop Voice Note button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (isRecordingThis) NorthRed else soft)
                .clickable(onClick = onToggleRecordAudio)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isRecordingThis) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = null,
                tint = if (isRecordingThis) Color.White else NorthRed,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isRecordingThis) {
                    AppStrings.pick(appLang, "Stop Rec", "إيقاف التسجيل")
                } else if (audioPath != null) {
                    AppStrings.pick(appLang, "Re-record", "إعادة تسجيل")
                } else {
                    AppStrings.pick(appLang, "+ Voice", "+ صوت")
                },
                color = if (isRecordingThis) Color.White else ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Play / Stop attached Voice Note
        if (audioPath != null && !isRecordingThis) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isPlayingThis) GpsGreen else accent.copy(alpha = 0.14f))
                    .clickable { onTogglePlayAudio(audioPath) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isPlayingThis) Color.White else accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isPlayingThis) {
                        AppStrings.pick(appLang, "Playing", "قيد التشغيل")
                    } else {
                        AppStrings.pick(appLang, "Play Note", "تشغيل الصوت")
                    },
                    color = if (isPlayingThis) Color.White else accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun FullScreenPhotoPreviewDialog(
    photoPath: String,
    onDismiss: () -> Unit
) {
    var bmp by remember(photoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photoPath) {
        bmp = withContext(Dispatchers.IO) {
            MediaAttachmentManager.loadBitmap(photoPath, maxDim = 1600)
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .padding(10.dp)
        ) {
            bmp?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Attached Photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

// =============================================================================
// #10 POINT-TO-POINT GEODESIC CALCULATOR & MIDPOINT DIALOG
// =============================================================================

private data class NamedCoordPoint(
    val label: String,
    val lat: Double,
    val lon: Double
)

@Composable
fun PointToPointCalcDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSaveMidpointWaypoint: (CustomWaypoint) -> Unit,
    onTrackMidpoint: (CityLocation) -> Unit,
    onCopySummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFE2E8F0)
    val accent = MaterialTheme.colorScheme.primary

    val presets = remember(uiState.location, settings.customWaypoints, settings.trackedCities, settings.parkedCarLocation, appLang) {
        buildList {
            if (uiState.location.hasFix) {
                add(NamedCoordPoint(AppStrings.pick(appLang, "My GPS", "موقعي"), uiState.location.latitude, uiState.location.longitude))
            }
            settings.parkedCarLocation?.let {
                add(NamedCoordPoint(AppStrings.pick(appLang, "Parked Car", "السيارة"), it.latitude, it.longitude))
            }
            settings.customWaypoints.forEach { wp ->
                add(NamedCoordPoint("★ ${wp.name}", wp.latitude, wp.longitude))
            }
            settings.trackedCities.forEach { c ->
                add(NamedCoordPoint(c.displayName(settings.cityNameLanguage), c.latitude, c.longitude))
            }
            WorldCitiesDatabase.cities.take(18).forEach { c ->
                val lbl = c.displayName(settings.cityNameLanguage)
                if (none { it.label == lbl }) {
                    add(NamedCoordPoint(lbl, c.latitude, c.longitude))
                }
            }
        }
    }

    val defaultA = presets.getOrNull(0) ?: NamedCoordPoint("Baghdad", 33.3152, 44.3661)
    val defaultB = presets.getOrNull(1) ?: NamedCoordPoint("Mecca", 21.4225, 39.8262)

    var nameA by remember { mutableStateOf(defaultA.label) }
    var latAStr by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultA.lat)) }
    var lonAStr by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultA.lon)) }

    var nameB by remember { mutableStateOf(defaultB.label) }
    var latBStr by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultB.lat)) }
    var lonBStr by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultB.lon)) }

    var editingSlot by remember { mutableIntStateOf(0) } // 0 = pick into A, 1 = pick into B
    var cityQuery by remember { mutableStateOf("") }

    val latA = latAStr.replace(",", ".").toDoubleOrNull()
    val lonA = lonAStr.replace(",", ".").toDoubleOrNull()
    val latB = latBStr.replace(",", ".").toDoubleOrNull()
    val lonB = lonBStr.replace(",", ".").toDoubleOrNull()

    val result = remember(latA, lonA, latB, lonB) {
        if (latA != null && lonA != null && latB != null && lonB != null) {
            V230ProMath.computePointToPoint(latA, lonA, latB, lonB)
        } else null
    }

    val cityMatches = remember(cityQuery) {
        val q = cityQuery.trim()
        if (q.length < 2) emptyList()
        else WorldCitiesDatabase.cities.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.arabicName.contains(q, ignoreCase = true) ||
                it.country.contains(q, ignoreCase = true)
        }.take(6)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(24.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        AppStrings.pick(appLang, "Point-to-Point Geodesic Calculator", "حاسبة المسافة والاتجاه بين نقطتين"),
                        color = ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        AppStrings.pick(appLang, "Distance, forward/back bearing & geographic midpoint", "المسافة الجيوديسية، الاتجاه الأمامي والخلفي، ونقطة المنتصف"),
                        color = muted,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            // Target Slot Switcher (Point A / Swap / Point B)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (editingSlot == 0) accent else softBg)
                        .clickable { editingSlot = 0 }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "A: $nameA",
                        color = if (editingSlot == 0) Color.White else ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        val tn = nameA; nameA = nameB; nameB = tn
                        val tla = latAStr; latAStr = latBStr; latBStr = tla
                        val tlo = lonAStr; lonAStr = lonBStr; lonBStr = tlo
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(softBg)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap", tint = accent, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (editingSlot == 1) accent else softBg)
                        .clickable { editingSlot = 1 }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "B: $nameB",
                        color = if (editingSlot == 1) Color.White else ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Preset Chips for active slot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.take(12).forEach { pt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(softBg)
                            .border(1.dp, border, RoundedCornerShape(50))
                            .clickable {
                                if (editingSlot == 0) {
                                    nameA = pt.label
                                    latAStr = String.format(Locale.US, "%.5f", pt.lat)
                                    lonAStr = String.format(Locale.US, "%.5f", pt.lon)
                                } else {
                                    nameB = pt.label
                                    latBStr = String.format(Locale.US, "%.5f", pt.lat)
                                    lonBStr = String.format(Locale.US, "%.5f", pt.lon)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(pt.label, color = ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }

            // Quick City Search for active slot
            OutlinedTextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                placeholder = {
                    Text(
                        AppStrings.pick(appLang, "Search any world city for Point ${if (editingSlot == 0) "A" else "B"}...", "ابحث عن أي مدينة للنقطة ${if (editingSlot == 0) "A" else "B"}..."),
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (cityMatches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cityMatches.forEach { c ->
                        val cLabel = c.displayName(settings.cityNameLanguage)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .clickable {
                                    if (editingSlot == 0) {
                                        nameA = cLabel
                                        latAStr = String.format(Locale.US, "%.5f", c.latitude)
                                        lonAStr = String.format(Locale.US, "%.5f", c.longitude)
                                    } else {
                                        nameB = cLabel
                                        latBStr = String.format(Locale.US, "%.5f", c.latitude)
                                        lonBStr = String.format(Locale.US, "%.5f", c.longitude)
                                    }
                                    cityQuery = ""
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("$cLabel (${c.country})", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Manual Lat / Lon inputs for currently selected slot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = if (editingSlot == 0) latAStr else latBStr,
                    onValueChange = { if (editingSlot == 0) latAStr = it else latBStr = it },
                    label = { Text("Lat ${if (editingSlot == 0) "A" else "B"}", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = if (editingSlot == 0) lonAStr else lonBStr,
                    onValueChange = { if (editingSlot == 0) lonAStr = it else lonBStr = it },
                    label = { Text("Lon ${if (editingSlot == 0) "A" else "B"}", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            if (result != null) {
                HorizontalDivider(color = border)
                val distStr = GeoMath.formatDistance(result.distanceKm, settings.distanceUnit)
                val fwdStr = GeoMath.formatHeading(result.forwardBearingDeg.toFloat(), settings.angleUnit)
                val backStr = GeoMath.formatHeading(result.backBearingDeg.toFloat(), settings.angleUnit)
                val midCoord = String.format(Locale.US, "%.5f, %.5f", result.midpointLat, result.midpointLon)
                val midPlus = ProCoordinatesMath.latLonToPlusCode(result.midpointLat, result.midpointLon)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(softBg)
                            .padding(10.dp)
                    ) {
                        Text(AppStrings.pick(appLang, "DISTANCE", "المسافة"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(distStr, color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(softBg)
                            .padding(10.dp)
                    ) {
                        Text(AppStrings.pick(appLang, "A → B / B → A", "الأمامي / الخلفي"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("$fwdStr / $backStr", color = ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.10f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        AppStrings.pick(appLang, "GEOGRAPHIC MIDPOINT", "نقطة المنتصف الجغرافية"),
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(midCoord, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("Plus Code: $midPlus", color = muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val wp = CustomWaypoint(
                                id = UUID.randomUUID().toString(),
                                name = "Mid: $nameA–$nameB",
                                latitude = result.midpointLat,
                                longitude = result.midpointLon
                            )
                            onSaveMidpointWaypoint(wp)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.pick(appLang, "Save Mid", "حفظ المنتصف"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onTrackMidpoint(
                                CityLocation(
                                    name = "Mid: $nameA–$nameB",
                                    country = "Midpoint",
                                    latitude = result.midpointLat,
                                    longitude = result.midpointLon
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.TrackChanges, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.pick(appLang, "Track", "تتبّع"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    IconButton(
                        onClick = {
                            onCopySummary("$nameA → $nameB: $distStr | Fwd $fwdStr | Back $backStr | Midpoint $midCoord ($midPlus)")
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(softBg)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
