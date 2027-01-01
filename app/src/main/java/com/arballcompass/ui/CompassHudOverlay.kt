package com.arballcompass.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.PanoramaHorizontal
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.geo.OpticalAlignmentMath
import com.arballcompass.model.AudioGuidanceMode
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.EmfStatus
import com.arballcompass.model.LockedTargetInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.NorthMode
import com.arballcompass.model.QuickTool
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfaceContainer
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LocalM3ExpressiveConfig
import com.arballcompass.ui.theme.M3Grid
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedContainer
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import com.arballcompass.ui.theme.rememberExpressiveMorphRadius
import java.util.Locale
import kotlin.math.roundToInt

private val TopHudUniformFontSize = 12.sp

/**
 * AR Heads-Up Display overlaid above the unified OpenGL ES 3.0 Camera + 3D Sphere surface.
 * All primary telemetry (Compass Heading, North Mode, EMF/Sensor, Elevation/Roll, Altitude,
 * GPS Coordinates, and Magnetic Declination) is cleanly stacked in the top-left corner
 * with zero background and uniform 12.sp sizing (except the large compass degrees).
 */
@Composable
fun CompassHudOverlay(
    uiState: CompassUiState,
    settings: CompassSettings,
    visibleMarkers: List<ResolvedCityMarker>,
    celestialSnapshot: CelestialMath.CelestialSnapshot?,
    hasCameraPermission: Boolean,
    hasLocationPermission: Boolean,
    cameraCapabilities: CameraCapabilities,
    zoomRatio: Float,
    torchEnabled: Boolean,
    showExposureBar: Boolean,
    exposureIndex: Int,
    lockedBearingA: Float?,
    lockedBearingB: Float?,
    courseLockDisplayAzimuthDeg: Float?,
    courseLockTrueAzimuthDeg: Float?,
    courseDriftState: OpticalAlignmentMath.CourseDriftState?,
    opticalAlignTarget: OpticalAlignmentMath.CelestialTarget?,
    rawTrueAzimuthDeg: Float,
    rawPitchDeg: Float,
    isFrozen: Boolean,
    routeProgress: NavigationExtrasMath.RouteProgress?,
    activeEtaText: String?,
    isBacktrackRecording: Boolean,
    backtrackDistanceKm: Double,
    cleanHudMode: Boolean,
    tappedMarker: ResolvedCityMarker?,
    statusMessage: String?,
    onToggleNorthMode: () -> Unit,
    onToggleHighContrast: () -> Unit,
    onToggleFreeze: () -> Unit,
    onOpenQuickSearch: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenRoutePlanner: () -> Unit,
    onPrevRouteStop: () -> Unit,
    onNextRouteStop: () -> Unit,
    onCycleAudioGuidance: () -> Unit,
    onAddMarkerToRoute: (ResolvedCityMarker) -> Unit,
    onToggleCourseLock: () -> Unit,
    onClearCourseLock: () -> Unit,
    onOpenQrShareCurrent: () -> Unit,
    onShareMarkerQr: (ResolvedCityMarker) -> Unit,
    onSelectOpticalAlignTarget: (OpticalAlignmentMath.CelestialTarget) -> Unit,
    onApplyOpticalAlignment: (headingOffsetDeg: Float, pitchOffsetDeg: Float) -> Unit,
    onResetManualOffsets: () -> Unit,
    onCloseOpticalAlignment: () -> Unit,
    onToggleArCamera: () -> Unit,
    onCycleZoom: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleExposureBar: () -> Unit,
    onExposureChanged: (Int) -> Unit,
    onToggleBearingLock: () -> Unit,
    onCaptureBearingB: () -> Unit,
    onClearBearingLock: () -> Unit,
    onToggleBacktrack: () -> Unit,
    onToggleQibla: () -> Unit,
    onCyclePathThickness: () -> Unit,
    onToggleClinometer: () -> Unit,
    onOpenSaveWaypoint: () -> Unit,
    onCaptureArPhoto: () -> Unit,
    onToggleTrackMarker: (ResolvedCityMarker) -> Unit,
    onOpenMarkerInMaps: (ResolvedCityMarker) -> Unit,
    onDismissTappedMarker: () -> Unit,
    onExitCleanHud: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRequestPermissions: () -> Unit,
    dockV160: QuickDockV160Controller = QuickDockV160Controller(),
    modifier: Modifier = Modifier
) {
    val isLiveCamera = settings.arCameraEnabled && hasCameraPermission
    val nightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED
    val highContrast = settings.highContrastMode
    val appLang = settings.appLanguage
    val accent = MaterialTheme.colorScheme.primary

    val primaryHudTextColor = when {
        nightRed -> NightRedInk
        isLiveCamera -> Color.White
        highContrast -> Color.Black
        else -> InkPrimary
    }
    val secondaryHudTextColor = when {
        nightRed -> Color(0xFFFF6B6B)
        isLiveCamera && highContrast -> Color.White
        isLiveCamera -> Color(0xFFF1F5F9)
        highContrast -> Color(0xFF0F172A)
        else -> Color(0xFF475569)
    }
    val hudTextShadow = when {
        highContrast && (isLiveCamera || nightRed) ->
            Shadow(color = Color.Black, offset = Offset(0f, 1.5f), blurRadius = 9f)
        highContrast ->
            Shadow(color = Color.White, offset = Offset(0f, 1f), blurRadius = 4f)
        isLiveCamera || nightRed ->
            Shadow(color = Color(0xB8000000), offset = Offset(0f, 1.5f), blurRadius = 6f)
        else ->
            Shadow(color = Color(0x33FFFFFF), offset = Offset(0f, 1f), blurRadius = 2f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (cleanHudMode) {
            // Clean HUD Cinema Mode: hide all buttons & telemetry for an unobstructed AR view
            if (tappedMarker != null) {
                val isTracked = settings.trackedCities.any {
                    it.name.equals(tappedMarker.city.name, ignoreCase = true)
                }
                TappedMarkerInfoCard(
                    marker = tappedMarker,
                    distanceUnit = settings.distanceUnit,
                    angleUnit = settings.angleUnit,
                    cityNameLanguage = settings.cityNameLanguage,
                    appLang = appLang,
                    isCurrentlyTracked = isTracked,
                    nightRed = nightRed,
                    onToggleTrackRedLine = { onToggleTrackMarker(tappedMarker) },
                    onOpenInMaps = { onOpenMarkerInMaps(tappedMarker) },
                    onShareQr = { onShareMarkerQr(tappedMarker) },
                    onDismiss = onDismissTappedMarker,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 56.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (nightRed) NightRedPill.copy(alpha = 0.72f) else LightSurfacePill.copy(alpha = 0.72f))
                    .border(1.dp, if (nightRed) NightRedBorder else LightBorderSubtle, RoundedCornerShape(50))
                    .clickable(onClick = onExitCleanHud)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = AppStrings.pick(appLang, "Double-tap or tap here to restore HUD", "انقر مرتين أو اضغط هنا لإظهار الأزرار"),
                    color = if (nightRed) NightRedInk else InkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            return@Box
        }

        // 1. Center AR Reticle (supports 4 customizable styles + High Contrast backing + Haptic Lock-On)
        CenterArReticle(
            azimuthDeg = uiState.displayAzimuthDeg,
            pitchDeg = uiState.pitchDeg,
            rollDeg = uiState.rollDeg,
            angleUnit = settings.angleUnit,
            reticleStyle = settings.reticleStyle,
            highContrast = highContrast,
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

        // #7 Visual AR Stadia Rangefinder Bracket Overlay (No GPS needed)
        if (dockV160.showStadiaPanel) {
            StadiaRangefinderOverlay(
                spanFraction = dockV160.stadiaSpanFraction,
                nightRed = nightRed
            )
        }

        // 2. Off-Screen Target Direction Arrows (Left / Right screen edges)
        if (settings.showOffScreenArrows && uiState.location.hasFix) {
            OffScreenTargetArrows(
                cameraTrueAzimuthDeg = uiState.trueAzimuthDeg,
                markers = visibleMarkers,
                distanceUnit = settings.distanceUnit,
                cityNameLanguage = settings.cityNameLanguage,
                nightRed = nightRed,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 128.dp)
            )
        }

        val m3 = LocalM3ExpressiveConfig.current

        // #11 Optional Subtle Outdoor Edge Scrim (keeps backgroundless top telemetry legible against bright sky)
        if (m3.adaptiveEdgeScrim && isLiveCamera && !nightRed) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = if (highContrast) 0.42f else 0.28f),
                                Color.Black.copy(alpha = if (highContrast) 0.16f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // 3. Top Header: Optional Aviation HUD Tape + Top-Left Unified Telemetry + Top-Right Badges
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = M3Grid.Space16, vertical = M3Grid.Space8),
            verticalArrangement = Arrangement.spacedBy(M3Grid.Space8)
        ) {
            if (settings.showAviationTape) {
                AviationHeadingTape(
                    displayAzimuthDeg = uiState.displayAzimuthDeg,
                    trueAzimuthDeg = uiState.trueAzimuthDeg,
                    angleUnit = settings.angleUnit,
                    markers = visibleMarkers,
                    courseLockDisplayAzimuthDeg = courseLockDisplayAzimuthDeg,
                    isLiveCamera = isLiveCamera,
                    nightRed = nightRed,
                    highContrast = highContrast
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                TopLeftUnifiedTelemetry(
                    uiState = uiState,
                    settings = settings,
                    isLiveCamera = isLiveCamera,
                    nightRed = nightRed,
                    highContrast = highContrast,
                    hasLocationPermission = hasLocationPermission,
                    primaryColor = primaryHudTextColor,
                    secondaryColor = secondaryHudTextColor,
                    accentColor = accent,
                    shadow = hudTextShadow,
                    onToggleNorthMode = onToggleNorthMode,
                    onOpenCalibration = onOpenCalibration,
                    onRequestPermissions = onRequestPermissions,
                    modifier = Modifier.weight(1f)
                )

                // Clean top-right corner: M3 Expressive solid tonal contextual pills
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(M3Grid.Space8)
                ) {
                    if (isFrozen) {
                        CompactTopBadge(
                            icon = Icons.Rounded.PauseCircle,
                            text = AppStrings.pick(appLang, "FROZEN • Tap", "مجمّد • استئناف"),
                            tint = accent,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = onToggleFreeze
                        )
                    }

                    if (isLiveCamera && (!m3.progressiveDisclosure || zoomRatio > 1.05f)) {
                        CompactTopBadge(
                            icon = Icons.Rounded.ZoomIn,
                            text = String.format(Locale.US, "%.1fx", zoomRatio),
                            tint = when {
                                zoomRatio > 1.05f -> accent
                                nightRed -> NightRedInk
                                else -> InkPrimary
                            },
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = onCycleZoom
                        )
                    }

                    val hasMovingSpeedOrEta = uiState.location.speedMps > 0.5f || (!activeEtaText.isNullOrBlank() && activeEtaText != "--")
                    if (settings.showSpeedAndEta && uiState.location.hasFix && (!m3.progressiveDisclosure || hasMovingSpeedOrEta)) {
                        val spdStr = NavigationExtrasMath.formatSpeed(uiState.location.speedMps, settings.distanceUnit)
                        val etaSuffix = if (!activeEtaText.isNullOrBlank() && activeEtaText != "--") " • $activeEtaText" else ""
                        CompactTopBadge(
                            icon = Icons.Rounded.Speed,
                            text = "$spdStr$etaSuffix",
                            tint = if (uiState.location.speedMps > 0.5f) GpsGreen else accent,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = null
                        )
                    }

                    if (settings.showSunMoonPath && celestialSnapshot != null && celestialSnapshot.goldenHourSummary.isNotBlank() &&
                        (!m3.progressiveDisclosure || celestialSnapshot.isGoldenHour)
                    ) {
                        CompactTopBadge(
                            icon = Icons.Rounded.WbTwilight,
                            text = celestialSnapshot.goldenHourSummary,
                            tint = if (celestialSnapshot.isGoldenHour) Color(0xFFF59E0B) else accent,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = null
                        )
                    }

                    if (courseDriftState != null) {
                        CourseLockBanner(
                            driftState = courseDriftState,
                            angleUnit = settings.angleUnit,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            appLang = appLang,
                            onClear = onClearCourseLock
                        )
                    }

                    if (isBacktrackRecording) {
                        CompactTopBadge(
                            icon = Icons.Rounded.Route,
                            text = "REC ${GeoMath.formatDistance(backtrackDistanceKm, settings.distanceUnit)}",
                            tint = Color(0xFFD97706),
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = onToggleBacktrack
                        )
                    }

                    if (lockedBearingA != null) {
                        BearingLockCard(
                            currentAzimuthDeg = uiState.displayAzimuthDeg,
                            lockedBearingA = lockedBearingA,
                            lockedBearingB = lockedBearingB,
                            angleUnit = settings.angleUnit,
                            nightRed = nightRed,
                            appLang = appLang,
                            onCaptureB = onCaptureBearingB,
                            onClear = onClearBearingLock
                        )
                    }

                    if (settings.showAimLoupe) {
                        ArAimLoupeOverlay(
                            uiState = uiState,
                            settings = settings,
                            visibleMarkers = visibleMarkers,
                            appLang = appLang,
                            nightRed = nightRed,
                            onClose = dockV160.onToggleAimLoupe
                        )
                    }
                }
            }

            // #8 Proximity Geofence Alert Banner
            dockV160.activeProximityHit?.let { hit ->
                ProximityAlertBanner(
                    hit = hit,
                    appLang = appLang,
                    nightRed = nightRed,
                    onDismiss = dockV160.onDismissProximityHit,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Status / interference alerts
            if (!uiState.hasSensorSupport) {
                HudInlineNotice(
                    text = AppStrings.pick(appLang, "Orientation sensors not detected on this device.", "لم يتم العثور على حساسات الاتجاه."),
                    color = NorthRed,
                    shadow = hudTextShadow
                )
            } else if (uiState.emfStatus == EmfStatus.INTERFERENCE) {
                HudInlineNotice(
                    text = AppStrings.pick(
                        appLang,
                        "Magnetic interference (${uiState.magneticFieldMicroTesla.roundToInt()} µT) — tap to calibrate",
                        "تشويش مغناطيسي (${uiState.magneticFieldMicroTesla.roundToInt()} µT) — اضغط للمعايرة"
                    ),
                    color = if (nightRed) NightRedInk else Color(0xFFFDE047),
                    shadow = hudTextShadow,
                    onClick = onOpenCalibration
                )
            } else if (uiState.waitingForGpsForTrueNorth) {
                HudInlineNotice(
                    text = if (hasLocationPermission) {
                        AppStrings.pick(appLang, "Acquiring GPS fix for True North...", "جارٍ تحديد موقع GPS للشمال الحقيقي...")
                    } else {
                        AppStrings.pick(appLang, "Tap to enable GPS for True North & Cities", "اضغط لتفعيل GPS للشمال الحقيقي والمدن")
                    },
                    color = if (nightRed) NightRedInk else if (isLiveCamera) Color(0xFFFDE047) else WarnAmber,
                    shadow = hudTextShadow,
                    onClick = if (!hasLocationPermission) onRequestPermissions else null
                )
            }
        }

        // 4. Bottom Interactive Dock: Toast + Route Progress + Optical Alignment + Tapped Card + EV + Clinometer + Radar & Tools + Main Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (statusMessage != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .shadow(4.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(if (nightRed) NightRedPill else LightSurfacePill)
                        .border(1.2.dp, if (nightRed) NightRedBorder else accent, RoundedCornerShape(50))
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

            if (routeProgress != null) {
                RouteProgressHudCard(
                    progress = routeProgress,
                    cityLang = settings.cityNameLanguage,
                    distanceUnit = settings.distanceUnit,
                    angleUnit = settings.angleUnit,
                    etaText = activeEtaText,
                    nightRed = nightRed,
                    highContrast = highContrast,
                    appLang = appLang,
                    onPrevStop = onPrevRouteStop,
                    onNextStop = onNextRouteStop,
                    onOpenPlanner = onOpenRoutePlanner
                )
            }

            if (opticalAlignTarget != null) {
                OpticalAlignmentOverlay(
                    selectedTarget = opticalAlignTarget,
                    celestialSnapshot = celestialSnapshot,
                    rawTrueAzimuthDeg = rawTrueAzimuthDeg,
                    rawPitchDeg = rawPitchDeg,
                    currentHeadingOffsetDeg = settings.manualHeadingOffsetDeg,
                    currentPitchOffsetDeg = settings.manualPitchOffsetDeg,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSelectTarget = onSelectOpticalAlignTarget,
                    onApplyAlignment = onApplyOpticalAlignment,
                    onResetOffset = onResetManualOffsets,
                    onClose = onCloseOpticalAlignment
                )
            }

            if (tappedMarker != null) {
                val isTracked = settings.trackedCities.any {
                    it.name.equals(tappedMarker.city.name, ignoreCase = true)
                }
                TappedMarkerInfoCard(
                    marker = tappedMarker,
                    distanceUnit = settings.distanceUnit,
                    angleUnit = settings.angleUnit,
                    cityNameLanguage = settings.cityNameLanguage,
                    appLang = appLang,
                    isCurrentlyTracked = isTracked,
                    nightRed = nightRed,
                    onToggleTrackRedLine = { onToggleTrackMarker(tappedMarker) },
                    onOpenInMaps = { onOpenMarkerInMaps(tappedMarker) },
                    onShareQr = { onShareMarkerQr(tappedMarker) },
                    onAddToRoute = { onAddMarkerToRoute(tappedMarker) },
                    onDismiss = onDismissTappedMarker
                )
            }

            if (showExposureBar && isLiveCamera && cameraCapabilities.maxExposureIndex > cameraCapabilities.minExposureIndex) {
                ExposureSliderBar(
                    exposureIndex = exposureIndex,
                    minIndex = cameraCapabilities.minExposureIndex,
                    maxIndex = cameraCapabilities.maxExposureIndex,
                    stepEv = cameraCapabilities.exposureStepEv,
                    nightRed = nightRed,
                    appLang = appLang,
                    onExposureChanged = onExposureChanged,
                    onClose = onToggleExposureBar
                )
            }

            if (settings.showClinometer) {
                ClinometerPanel(
                    pitchDeg = uiState.pitchDeg,
                    rollDeg = uiState.rollDeg,
                    nightRed = nightRed,
                    appLang = appLang,
                    onClose = onToggleClinometer
                )
            }

            // v1.6.0 Quick Dock Floating Tool Panels (#1, #6, #12, #14, #16)
            if (dockV160.showLayersPanel) {
                QuickLayersPanel(
                    settings = settings,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSettingsChanged = dockV160.onSettingsChanged,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showTriangulatePanel) {
                TriangulationPanel(
                    uiState = uiState,
                    settings = settings,
                    station1 = dockV160.triStation1,
                    outcome = dockV160.triOutcome,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSightPos1 = dockV160.onSightTriPos1,
                    onSightPos2 = dockV160.onSightTriPos2,
                    onTrackAndSave = dockV160.onTrackAndSaveTri,
                    onReset = dockV160.onResetTri,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showAnglePanel) {
                AngleMeasurePanel(
                    currentAzimuthDeg = uiState.trueAzimuthDeg.toDouble(),
                    currentPitchDeg = uiState.pitchDeg.toDouble(),
                    pointA = dockV160.anglePointA,
                    referenceDistMeters = dockV160.angleRefDistMeters,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSetPointA = dockV160.onSetAngleA,
                    onClearPointA = dockV160.onClearAngleA,
                    onSelectRefDist = dockV160.onSelectAngleRefDist,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showParkedCarPanel && settings.parkedCarLocation != null) {
                ParkedCarPanel(
                    parkedCar = settings.parkedCarLocation,
                    uiState = uiState,
                    settings = settings,
                    nightRed = nightRed,
                    appLang = appLang,
                    onTrackRedLine = dockV160.onTrackParkedCar,
                    onUpdateHere = dockV160.onUpdateParkedCar,
                    onClearSpot = dockV160.onClearParkedCar,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showTripStatsPanel) {
                TripStatsPanel(
                    tripStats = dockV160.tripStats,
                    currentSpeedMps = uiState.location.speedMps,
                    settings = settings,
                    nowMs = dockV160.tripNowMs,
                    nightRed = nightRed,
                    appLang = appLang,
                    onResetTrip = dockV160.onResetTripStats,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showBallStylePanel) {
                BallStyleQuickPanel(
                    settings = settings,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSettingsChanged = dockV160.onSettingsChanged,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showProfilesPanel) {
                SmartProfilesPanel(
                    activeProfile = settings.activeProfile,
                    activeCustomProfileId = settings.activeCustomProfileId,
                    customProfiles = settings.customProfiles,
                    appLang = appLang,
                    nightRed = nightRed,
                    onSelectProfile = dockV160.onSelectProfile,
                    onSelectCustomProfile = dockV160.onSelectCustomProfile,
                    onSaveCustomProfile = dockV160.onSaveCustomProfile,
                    onDeleteCustomProfile = dockV160.onDeleteCustomProfile,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showBarometerPanel) {
                BarometerPanel(
                    uiState = uiState,
                    settings = settings,
                    pressureHistory = dockV160.pressureHistory,
                    appLang = appLang,
                    nightRed = nightRed,
                    onUpdateQnh = dockV160.onUpdateBaroQnh,
                    onSyncQnhToGps = dockV160.onSyncBaroQnhToGps,
                    onClose = dockV160.onCloseActivePanel
                )
            }
            if (dockV160.showStadiaPanel) {
                StadiaRangefinderPanel(
                    verticalFovDeg = uiState.detectedCameraFovDeg ?: settings.fovDegrees,
                    zoomRatio = zoomRatio,
                    spanFraction = dockV160.stadiaSpanFraction,
                    onSpanFractionChanged = dockV160.onStadiaSpanChanged,
                    appLang = appLang,
                    nightRed = nightRed,
                    onClose = dockV160.onCloseActivePanel
                )
            }

            // Middle dock row: Mini 360° Polar Radar (left) + Smart Customizable Quick AR Tools (right)
            val enabledTools = settings.enabledQuickTools
            val audioOn = settings.audioGuidanceMode != AudioGuidanceMode.OFF
            val emfUt = uiState.magneticFieldMicroTesla.roundToInt()
            val emfWarn = uiState.emfStatus != EmfStatus.NORMAL || uiState.accuracy == SensorAccuracy.LOW || uiState.accuracy == SensorAccuracy.UNRELIABLE

            val allDockSpecs = listOf(
                QuickDockItemSpec(
                    tool = QuickTool.BALL_STYLE,
                    icon = Icons.Rounded.Palette,
                    label = AppStrings.pick(appLang, settings.sphereLayout.shortLabel, settings.sphereLayout.arabicName.take(8)),
                    active = dockV160.showBallStylePanel,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onToggleBallStylePanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PROFILES,
                    icon = Icons.Rounded.AutoAwesome,
                    label = AppStrings.pick(appLang, "Profiles", "الأوضاع"),
                    active = dockV160.showProfilesPanel || settings.activeProfile != null || settings.activeCustomProfileId != null,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF7C3AED),
                    onClick = dockV160.onToggleProfilesPanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PANORAMA_360,
                    icon = Icons.Rounded.PanoramaHorizontal,
                    label = AppStrings.pick(appLang, "360° Strip", "شريط 360°"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = dockV160.onOpenPanorama360
                ),
                QuickDockItemSpec(
                    tool = QuickTool.RADAR_SCOPE,
                    icon = Icons.Rounded.Radar,
                    label = AppStrings.pick(appLang, "Radar", "رادار"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0EA5E9),
                    onClick = dockV160.onOpenRadarScope
                ),
                QuickDockItemSpec(
                    tool = QuickTool.COORDS_HUB,
                    icon = Icons.Rounded.Tag,
                    label = AppStrings.pick(appLang, "Coords", "إحداثيات"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF4F46E5),
                    onClick = dockV160.onOpenCoordsHub
                ),
                QuickDockItemSpec(
                    tool = QuickTool.TARGETS_BOARD,
                    icon = Icons.Rounded.TrackChanges,
                    label = AppStrings.pick(appLang, "Targets", "الأهداف"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else NorthRed,
                    onClick = dockV160.onOpenTargetsBoard
                ),
                QuickDockItemSpec(
                    tool = QuickTool.BEZEL_COMPASS,
                    icon = Icons.Rounded.Explore,
                    label = AppStrings.pick(appLang, "Bezel", "ملاحية"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFD97706),
                    onClick = dockV160.onOpenBezelCompass
                ),
                QuickDockItemSpec(
                    tool = QuickTool.ELEV_SPEED_GRAPH,
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    label = AppStrings.pick(appLang, "Graph", "مخطط"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else GpsGreen,
                    onClick = dockV160.onOpenElevSpeedGraph
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PEAKS_SKYLINE,
                    icon = Icons.Rounded.Landscape,
                    label = AppStrings.pick(appLang, "Peaks", "القمم"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0D9488),
                    onClick = dockV160.onOpenPeaksSkyline
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PROJECTION,
                    icon = Icons.Rounded.MyLocation,
                    label = AppStrings.pick(appLang, "Project", "إسقاط"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFE11D48),
                    onClick = dockV160.onOpenProjection
                ),
                QuickDockItemSpec(
                    tool = QuickTool.FIELD_LOG,
                    icon = Icons.Rounded.EditNote,
                    label = AppStrings.pick(appLang, "Log (${settings.fieldLogEntries.size})", "سجل (${settings.fieldLogEntries.size})"),
                    active = settings.fieldLogEntries.isNotEmpty(),
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = dockV160.onOpenFieldLog
                ),
                QuickDockItemSpec(
                    tool = QuickTool.AR_LOUPE,
                    icon = Icons.Rounded.CenterFocusStrong,
                    label = AppStrings.pick(appLang, "Loupe", "عدسة"),
                    active = settings.showAimLoupe,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0EA5E9),
                    onClick = dockV160.onToggleAimLoupe
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PROXIMITY_ALERT,
                    icon = Icons.Rounded.NotificationsActive,
                    label = AppStrings.pick(appLang, "Alert", "تنبيه"),
                    active = settings.proximityAlertEnabled,
                    activeColor = if (nightRed) NightRedInk else GpsGreen,
                    onClick = dockV160.onToggleProximityAlert
                ),
                QuickDockItemSpec(
                    tool = QuickTool.CLEAN_HUD,
                    icon = Icons.Rounded.VisibilityOff,
                    label = AppStrings.pick(appLang, "Clean", "صافي"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onEnterCleanHud
                ),
                QuickDockItemSpec(
                    tool = QuickTool.BAROMETER,
                    icon = Icons.Rounded.Speed,
                    label = uiState.pressureHpa?.let { "${it.roundToInt()}hPa" } ?: AppStrings.pick(appLang, "Barometer", "الضغط"),
                    active = dockV160.showBarometerPanel,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0EA5E9),
                    onClick = dockV160.onToggleBarometerPanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.STADIA_RANGE,
                    icon = Icons.Rounded.Height,
                    label = AppStrings.pick(appLang, "Rangefinder", "مسافة"),
                    active = dockV160.showStadiaPanel,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFF59E0B),
                    onClick = dockV160.onToggleStadiaPanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.HIGH_CONTRAST,
                    icon = Icons.Rounded.Contrast,
                    label = AppStrings.pick(appLang, "Contrast", "تباين"),
                    active = settings.highContrastMode,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0F172A),
                    onClick = onToggleHighContrast
                ),
                QuickDockItemSpec(
                    tool = QuickTool.QUICK_SEARCH,
                    icon = Icons.Rounded.Search,
                    label = AppStrings.pick(appLang, "Search", "بحث"),
                    active = settings.hiddenWaypointCategories.isNotEmpty(),
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onOpenQuickSearch
                ),
                QuickDockItemSpec(
                    tool = QuickTool.MAP_PICKER,
                    icon = Icons.Rounded.Map,
                    label = AppStrings.pick(appLang, "Map", "خريطة"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF059669),
                    onClick = onOpenMapPicker
                ),
                QuickDockItemSpec(
                    tool = QuickTool.HORIZON_LAYERS,
                    icon = Icons.Rounded.Layers,
                    label = AppStrings.pick(appLang, "Layers", "طبقات"),
                    active = dockV160.showLayersPanel,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onToggleLayersPanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PARK_HOME,
                    icon = Icons.Rounded.DirectionsCar,
                    label = AppStrings.pick(appLang, if (settings.parkedCarLocation != null) "Car" else "Park", "السيارة"),
                    active = settings.parkedCarLocation != null || dockV160.showParkedCarPanel,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF059669),
                    onClick = dockV160.onTapParkHome
                ),
                QuickDockItemSpec(
                    tool = QuickTool.TRIANGULATE,
                    icon = Icons.Rounded.GpsFixed,
                    label = AppStrings.pick(appLang, "Triang.", "تثليث"),
                    active = dockV160.showTriangulatePanel || dockV160.triStation1 != null,
                    activeColor = if (nightRed) NightRedInk else NorthRed,
                    onClick = dockV160.onToggleTriangulate
                ),
                QuickDockItemSpec(
                    tool = QuickTool.FREEZE_FRAME,
                    icon = if (isFrozen) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                    label = if (isFrozen) AppStrings.pick(appLang, "Resume", "استئناف") else AppStrings.pick(appLang, "Freeze", "تجميد"),
                    active = isFrozen,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = onToggleFreeze
                ),
                QuickDockItemSpec(
                    tool = QuickTool.COPY_GPS,
                    icon = Icons.Rounded.ContentCopy,
                    label = AppStrings.pick(appLang, "Copy", "نسخ"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onCopyGps
                ),
                QuickDockItemSpec(
                    tool = QuickTool.NORTH_TOGGLE,
                    icon = Icons.Rounded.Public,
                    label = if (settings.northMode == NorthMode.TRUE_NORTH) "True N" else "Mag N",
                    active = settings.northMode == NorthMode.TRUE_NORTH,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onToggleNorthMode
                ),
                QuickDockItemSpec(
                    tool = QuickTool.TARGET_CYCLE,
                    icon = Icons.Rounded.SkipNext,
                    label = AppStrings.pick(appLang, if (settings.trackedCities.size > 1) "Next" else "Clear", "الهدف"),
                    active = settings.trackedCities.isNotEmpty(),
                    activeColor = if (nightRed) NightRedInk else NorthRed,
                    onClick = dockV160.onCycleOrClearTarget
                ),
                QuickDockItemSpec(
                    tool = QuickTool.NIGHT_VISION,
                    icon = Icons.Rounded.DarkMode,
                    label = AppStrings.pick(appLang, "Night", "ليلي"),
                    active = nightRed,
                    activeColor = NightRedInk,
                    onClick = dockV160.onToggleNightVision
                ),
                QuickDockItemSpec(
                    tool = QuickTool.CITY_LANG,
                    icon = Icons.Rounded.Translate,
                    label = settings.cityNameLanguage.isoCode.uppercase(Locale.US).take(5),
                    active = settings.cityNameLanguage != CityNameLanguage.ENGLISH,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onToggleCityLang
                ),
                QuickDockItemSpec(
                    tool = QuickTool.HUD_RETICLE,
                    icon = Icons.Rounded.CenterFocusStrong,
                    label = AppStrings.pick(appLang, "HUD", "شريط"),
                    active = settings.showAviationTape || settings.reticleStyle != ReticleStyle.STANDARD,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onCycleHudReticle
                ),
                QuickDockItemSpec(
                    tool = QuickTool.CAM_ECO,
                    icon = Icons.Rounded.BatterySaver,
                    label = when {
                        !settings.arCameraEnabled -> AppStrings.pick(appLang, "NoCam", "بلا كاميرا")
                        settings.ecoMode30Fps -> "Eco30"
                        else -> "60fps"
                    },
                    active = !settings.arCameraEnabled || settings.ecoMode30Fps,
                    activeColor = if (nightRed) NightRedInk else GpsGreen,
                    onClick = dockV160.onCycleCamEco
                ),
                QuickDockItemSpec(
                    tool = QuickTool.ANGLE_MEASURE,
                    icon = Icons.Rounded.Straighten,
                    label = AppStrings.pick(appLang, "Angle", "زاوية"),
                    active = dockV160.showAnglePanel || dockV160.anglePointA != null,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = dockV160.onToggleAnglePanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.CALIBRATE_SENSOR,
                    icon = Icons.Rounded.Sensors,
                    label = if (emfUt > 0) "${emfUt}µT" else AppStrings.pick(appLang, "Calib", "معايرة"),
                    active = emfWarn,
                    activeColor = if (nightRed) NightRedInk else WarnAmber,
                    onClick = onOpenCalibration
                ),
                QuickDockItemSpec(
                    tool = QuickTool.FLAT_2D,
                    icon = Icons.Rounded.Explore,
                    label = AppStrings.pick(appLang, "Flat 2D", "مسطّحة"),
                    active = dockV160.manualFlat2DEnabled,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = dockV160.onToggleFlat2D
                ),
                QuickDockItemSpec(
                    tool = QuickTool.TRIP_STATS,
                    icon = Icons.Rounded.Timeline,
                    label = AppStrings.pick(appLang, "Trip", "الرحلة"),
                    active = dockV160.showTripStatsPanel,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = dockV160.onToggleTripStatsPanel
                ),
                QuickDockItemSpec(
                    tool = QuickTool.SOS_FLASH,
                    icon = Icons.Rounded.Sos,
                    label = "SOS",
                    active = dockV160.sosFlashEnabled,
                    activeColor = NorthRed,
                    visible = isLiveCamera && cameraCapabilities.hasFlashUnit,
                    onClick = dockV160.onToggleSosFlash
                ),
                QuickDockItemSpec(
                    tool = QuickTool.QR_SCANNER,
                    icon = Icons.Rounded.QrCodeScanner,
                    label = AppStrings.pick(appLang, "Scan", "مسح QR"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF7C3AED),
                    onClick = onOpenQrScanner
                ),
                QuickDockItemSpec(
                    tool = QuickTool.ROUTE_PLANNER,
                    icon = Icons.Rounded.Route,
                    label = AppStrings.pick(appLang, "Route", "مسار"),
                    active = settings.routeStops.isNotEmpty(),
                    activeColor = if (nightRed) NightRedInk else Color(0xFF0284C7),
                    onClick = onOpenRoutePlanner
                ),
                QuickDockItemSpec(
                    tool = QuickTool.AUDIO_GUIDANCE,
                    icon = if (audioOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    label = AppStrings.pick(
                        appLang,
                        if (audioOn) settings.audioGuidanceMode.shortLabel else "Audio",
                        if (audioOn) settings.audioGuidanceMode.arabicName.take(6) else "صوت"
                    ),
                    active = audioOn,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFD97706),
                    onClick = onCycleAudioGuidance
                ),
                QuickDockItemSpec(
                    tool = QuickTool.COURSE_LOCK,
                    icon = Icons.Rounded.Navigation,
                    label = AppStrings.pick(appLang, "Course", "مسار ثابت"),
                    active = courseLockDisplayAzimuthDeg != null,
                    activeColor = if (nightRed) NightRedInk else if (courseDriftState?.isOffCourse == true) NorthRed else GpsGreen,
                    onClick = onToggleCourseLock
                ),
                QuickDockItemSpec(
                    tool = QuickTool.QR_SHARE,
                    icon = Icons.Rounded.QrCode2,
                    label = "QR",
                    active = false,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onOpenQrShareCurrent
                ),
                QuickDockItemSpec(
                    tool = QuickTool.QIBLA,
                    icon = Icons.Rounded.Explore,
                    label = AppStrings.pick(appLang, "Qibla", "قبلة"),
                    active = settings.qiblaModeEnabled,
                    activeColor = if (nightRed) NightRedInk else Color(0xFF059669),
                    onClick = onToggleQibla
                ),
                // Sun/Moon path thickness button: NEVER turns orange when tapped (user preference)
                QuickDockItemSpec(
                    tool = QuickTool.SUN_MOON_WIDTH,
                    icon = Icons.Rounded.LineWeight,
                    label = AppStrings.pick(
                        appLang,
                        settings.pathThickness.shortLabel,
                        settings.pathThickness.arabicName
                    ),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onCyclePathThickness
                ),
                QuickDockItemSpec(
                    tool = QuickTool.PIN_WAYPOINT,
                    icon = Icons.Rounded.AddLocationAlt,
                    label = AppStrings.pick(appLang, "Pin", "موقع"),
                    active = settings.customWaypoints.isNotEmpty(),
                    activeColor = if (nightRed) NightRedInk else Color(0xFF4F46E5),
                    onClick = onOpenSaveWaypoint
                ),
                QuickDockItemSpec(
                    tool = QuickTool.BACKTRACK_TRAIL,
                    icon = Icons.Rounded.Route,
                    label = AppStrings.pick(appLang, "Trail", "مسار"),
                    active = isBacktrackRecording,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFD97706),
                    onClick = onToggleBacktrack
                ),
                QuickDockItemSpec(
                    tool = QuickTool.BEARING_LOCK,
                    icon = if (lockedBearingA != null) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    label = AppStrings.pick(appLang, "Hold", "قفل"),
                    active = lockedBearingA != null,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onToggleBearingLock
                ),
                QuickDockItemSpec(
                    tool = QuickTool.TORCH,
                    icon = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    label = AppStrings.pick(appLang, "Torch", "فلاش"),
                    active = torchEnabled,
                    activeColor = if (nightRed) NightRedInk else Color(0xFFF59E0B),
                    visible = isLiveCamera && cameraCapabilities.hasFlashUnit,
                    onClick = onToggleTorch
                ),
                QuickDockItemSpec(
                    tool = QuickTool.EXPOSURE,
                    icon = Icons.Rounded.Brightness6,
                    label = "EV",
                    active = showExposureBar || exposureIndex != 0,
                    activeColor = if (nightRed) NightRedInk else accent,
                    visible = isLiveCamera && cameraCapabilities.maxExposureIndex > cameraCapabilities.minExposureIndex,
                    onClick = onToggleExposureBar
                ),
                QuickDockItemSpec(
                    tool = QuickTool.CLINOMETER,
                    icon = Icons.Rounded.Straighten,
                    label = AppStrings.pick(appLang, "Slope", "ميل"),
                    active = settings.showClinometer,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onToggleClinometer
                ),
                QuickDockItemSpec(
                    tool = QuickTool.AR_PHOTO,
                    icon = Icons.Rounded.PhotoCamera,
                    label = AppStrings.pick(appLang, "Snap", "صورة"),
                    active = false,
                    activeColor = if (nightRed) NightRedInk else accent,
                    onClick = onCaptureArPhoto
                )
            ).filter { it.tool in enabledTools && it.visible }

            val barSpecs = if (settings.compactDockWithMore) {
                val byTool = allDockSpecs.associateBy { it.tool }
                settings.pinnedQuickTools.mapNotNull { byTool[it] }.ifEmpty { allDockSpecs.take(6) }
            } else {
                allDockSpecs
            }
            val anyHiddenToolActive = settings.compactDockWithMore &&
                allDockSpecs.any { it.tool !in settings.pinnedQuickTools && it.active }

            // #1–#7 Material 3 Expressive Floating Toolbar Dock (Solid Surface Hierarchy + 8pt Grid + Concentric Corners)
            val dockOuterRadius = if (m3.concentricCorners) M3Grid.SheetCorner28 else 20.dp
            val dockBg = when {
                nightRed -> NightRedPill
                highContrast -> Color.White
                else -> LightSurfacePill
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(dockOuterRadius))
                    .clip(RoundedCornerShape(dockOuterRadius))
                    .background(dockBg)
                    .let {
                        if (highContrast || nightRed) {
                            it.border(
                                width = if (highContrast) 1.5.dp else 1.dp,
                                color = if (nightRed) NightRedBorder else InkPrimary,
                                shape = RoundedCornerShape(dockOuterRadius)
                            )
                        } else it
                    }
                    .padding(M3Grid.Space8),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showMiniRadar) {
                    MiniPolarRadar(
                        cameraTrueAzimuthDeg = uiState.trueAzimuthDeg,
                        markers = visibleMarkers,
                        horizonRangeKm = settings.horizonRangeKm,
                        zoomRatio = zoomRatio,
                        courseLockTrueAzimuthDeg = courseLockTrueAzimuthDeg,
                        nightRed = nightRed
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    barSpecs.forEach { spec ->
                        QuickRoundToolButton(
                            icon = spec.icon,
                            contentDescription = spec.label,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }

                    // Smart "More" Drawer Button
                    QuickRoundToolButton(
                        icon = Icons.Rounded.GridView,
                        contentDescription = "More Tools",
                        label = AppStrings.pick(appLang, "More", "المزيد"),
                        active = dockV160.showMoreSheet || anyHiddenToolActive,
                        activeColor = if (nightRed) NightRedInk else accent,
                        nightRed = nightRed,
                        highContrast = highContrast,
                        onClick = { dockV160.onToggleMoreSheet(true) }
                    )
                }
            }

            if (dockV160.showMoreSheet) {
                QuickDockMoreSheet(
                    items = allDockSpecs,
                    pinnedTools = settings.pinnedQuickTools,
                    compactDockWithMore = settings.compactDockWithMore,
                    nightRed = nightRed,
                    appLang = appLang,
                    onTogglePin = dockV160.onTogglePinTool,
                    onToggleCompactMode = dockV160.onToggleCompactDock,
                    onDismiss = { dockV160.onToggleMoreSheet(false) }
                )
            }

            // Primary Bottom Action Row (#7 M3 Expressive Solid Roles + #13 Thumb-Zone Ergonomics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (m3.edgeToEdgeThumbZone) M3Grid.Space4 else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LightHudControlButton(
                    icon = if (isLiveCamera) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    label = if (settings.arCameraEnabled) {
                        AppStrings.pick(appLang, "AR Camera", "كاميرا AR")
                    } else if (nightRed) {
                        AppStrings.pick(appLang, "Night Sky", "سماء ليلية")
                    } else {
                        AppStrings.pick(appLang, "Digital Sky", "سماء رقمية")
                    },
                    highlighted = isLiveCamera,
                    isPrimarySolid = false,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
                    onClick = {
                        if (!hasCameraPermission && !settings.arCameraEnabled) {
                            onRequestPermissions()
                        } else {
                            onToggleArCamera()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                val needsCalib = uiState.accuracy == SensorAccuracy.LOW ||
                    uiState.accuracy == SensorAccuracy.UNRELIABLE
                if (!m3.progressiveDisclosure || needsCalib) {
                    LightHudControlButton(
                        icon = Icons.Rounded.Tune,
                        label = AppStrings.pick(appLang, "Calibrate", "معايرة"),
                        highlighted = needsCalib,
                        isPrimarySolid = false,
                        accentColor = if (nightRed) NightRedInk else WarnAmber,
                        nightRed = nightRed,
                        onClick = onOpenCalibration
                    )
                }

                LightHudControlButton(
                    icon = Icons.Rounded.Settings,
                    label = AppStrings.pick(appLang, "Settings", "الإعدادات"),
                    highlighted = true,
                    isPrimarySolid = true,
                    accentColor = if (nightRed) NightRedInk else accent,
                    nightRed = nightRed,
                    onClick = onOpenSettings
                )
            }
        }
    }
}

/**
 * Unified Top-Left Telemetry Stack:
 * Displays App Title, Large Compass Heading, North Mode, Sensor/EMF,
 * followed directly below by Elevation/Roll, Altitude, GPS Latitude/Longitude, and Declination —
 * all backgroundless and using uniform 12.sp text size (except the large compass degrees).
 */
@Composable
private fun TopLeftUnifiedTelemetry(
    uiState: CompassUiState,
    settings: CompassSettings,
    isLiveCamera: Boolean,
    nightRed: Boolean,
    highContrast: Boolean,
    hasLocationPermission: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    shadow: Shadow,
    onToggleNorthMode: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val tnum = m3.numericFeatureSettings
    val loc = uiState.location
    val pitchInt = uiState.pitchDeg.roundToInt()
    val rollInt = uiState.rollDeg.roundToInt()
    val isTrue = settings.northMode == NorthMode.TRUE_NORTH
    val telemetryWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.SemiBold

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
    val gpsColor = when {
        nightRed -> NightRedInk
        loc.hasFix && isLiveCamera -> Color(0xFF4ADE80)
        loc.hasFix -> GpsGreen
        isLiveCamera -> Color(0xFFFBBF24)
        else -> WarnAmber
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
                fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
                letterSpacing = 0.9.sp,
                shadow = shadow
            )
        )

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = GeoMath.formatHeading(uiState.displayAzimuthDeg, settings.angleUnit),
                style = TextStyle(
                    color = primaryColor,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.0).sp,
                    fontFeatureSettings = tnum,
                    lineHeight = 44.sp,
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
                    fontWeight = FontWeight.Black,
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
                modifier = Modifier.size(13.dp)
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
                    fontWeight = telemetryWeight,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = tnum,
                    shadow = shadow
                )
            )
        }

        // Former Top-Right Telemetry — stacked neatly directly BELOW Top-Left telemetry
        Column(
            modifier = Modifier
                .padding(top = 3.dp)
                .clickable(enabled = !hasLocationPermission, onClick = onRequestPermissions),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = String.format(Locale.US, "EL %+d°  •  ROLL %+d°", pitchInt, rollInt),
                style = TextStyle(
                    color = primaryColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = telemetryWeight,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = tnum,
                    shadow = shadow
                )
            )

            val altBase = if (loc.hasFix) {
                "ALT ${OrientationMath.formatAltitude(loc.altitudeMeters, settings.altitudeUnit)}"
            } else if (uiState.pressureHpa != null) {
                val baroAlt = com.arballcompass.geo.V180ProMath.pressureToAltitudeMeters(
                    uiState.pressureHpa.toDouble(),
                    settings.baroSeaLevelQnhHpa.toDouble()
                )
                "BARO ${OrientationMath.formatAltitude(baroAlt, settings.altitudeUnit)}"
            } else {
                "ALT --"
            }
            val baroSuffix = if (settings.showBaroInTelemetry && uiState.pressureHpa != null) {
                String.format(Locale.US, "  •  %.1f hPa", uiState.pressureHpa)
            } else {
                ""
            }
            val horSuffix = if (settings.showHorizonDistance && loc.hasFix) {
                val hMetrics = com.arballcompass.geo.V200ProMath.computeHorizonMetrics(loc.altitudeMeters)
                "  •  HOR ${GeoMath.formatDistance(hMetrics.opticalDistanceKm, settings.distanceUnit)}"
            } else {
                ""
            }
            Text(
                text = "$altBase$baroSuffix$horSuffix",
                style = TextStyle(
                    color = primaryColor,
                    fontSize = TopHudUniformFontSize,
                    fontWeight = telemetryWeight,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = tnum,
                    shadow = shadow
                )
            )

            if (loc.hasFix) {
                val coordLines = com.arballcompass.geo.ProCoordinatesMath.formatForHud(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    format = settings.coordinateFormat
                )
                coordLines.forEach { coordLine ->
                    Text(
                        text = coordLine,
                        style = TextStyle(
                            color = secondaryColor,
                            fontSize = TopHudUniformFontSize,
                            fontWeight = telemetryWeight,
                            fontFamily = FontFamily.Monospace,
                            shadow = shadow
                        )
                    )
                }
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
                        fontWeight = telemetryWeight,
                        fontFamily = FontFamily.Monospace,
                        shadow = shadow
                    )
                )
            }
        }
    }
}

@Composable
private fun CompactTopBadge(
    icon: ImageVector,
    text: String,
    tint: Color,
    nightRed: Boolean,
    highContrast: Boolean = false,
    onClick: (() -> Unit)?
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val bg = when {
        nightRed -> NightRedPill
        highContrast -> Color.White
        else -> LightSurfacePill
    }
    val ink = if (nightRed) NightRedInk else if (highContrast) Color.Black else InkPrimary

    Row(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(bg)
            .let {
                if (highContrast || nightRed) {
                    it.border(
                        if (highContrast) 1.6.dp else 1.dp,
                        if (nightRed) NightRedBorder else InkPrimary,
                        RoundedCornerShape(50)
                    )
                } else it
            }
            .let {
                if (onClick != null) {
                    it.clickable {
                        m3.performTapHaptic(view)
                        onClick()
                    }
                } else it
            }
            .padding(horizontal = M3Grid.Space12, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(M3Grid.Space4))
        Text(
            text = text,
            style = TextStyle(
                color = ink,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = m3.numericFeatureSettings,
                fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CenterArReticle(
    azimuthDeg: Float,
    pitchDeg: Float,
    rollDeg: Float,
    angleUnit: com.arballcompass.model.AngleUnit,
    reticleStyle: ReticleStyle,
    highContrast: Boolean,
    lockedTarget: LockedTargetInfo?,
    accentColor: Color,
    textColor: Color,
    textShadow: Shadow,
    modifier: Modifier = Modifier
) {
    val activeColor = when (lockedTarget?.kind) {
        MarkerKind.QIBLA -> Color(0xFF22C55E)
        MarkerKind.BACKTRACK_START -> Color(0xFFF59E0B)
        MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF818CF8)
        MarkerKind.TRACKED_CITY -> Color(0xFFFB7185)
        else -> accentColor
    }
    val strokeBoost = if (highContrast) 1.55f else 1.0f
    val haloAlpha = if (highContrast) 0.78f else 0.30f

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
            modifier = Modifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerRadius = size.minDimension * 0.35f
                val innerGap = 8.dp.toPx()
                val haloColor = Color.Black.copy(alpha = haloAlpha)
                val mainStroke = (if (lockedTarget != null) 2.4f else 1.6f) * strokeBoost

                when (reticleStyle) {
                    ReticleStyle.MINIMAL_DOT -> {
                        drawCircle(color = haloColor, radius = 6.dp.toPx() * strokeBoost, center = Offset(cx, cy))
                        drawCircle(color = activeColor, radius = 3.8.dp.toPx() * strokeBoost, center = Offset(cx, cy))
                    }
                    ReticleStyle.CROSSHAIR -> {
                        val arm = outerRadius + 10.dp.toPx()
                        val gap = 7.dp.toPx()
                        // Dark contrast halo lines
                        drawLine(haloColor, Offset(cx - arm, cy), Offset(cx - gap, cy), (mainStroke + 2.2f).dp.toPx())
                        drawLine(haloColor, Offset(cx + gap, cy), Offset(cx + arm, cy), (mainStroke + 2.2f).dp.toPx())
                        drawLine(haloColor, Offset(cx, cy - arm), Offset(cx, cy - gap), (mainStroke + 2.2f).dp.toPx())
                        drawLine(haloColor, Offset(cx, cy + gap), Offset(cx, cy + arm), (mainStroke + 2.2f).dp.toPx())
                        // Crisp foreground crosshair
                        drawLine(activeColor, Offset(cx - arm, cy), Offset(cx - gap, cy), mainStroke.dp.toPx())
                        drawLine(activeColor, Offset(cx + gap, cy), Offset(cx + arm, cy), mainStroke.dp.toPx())
                        drawLine(activeColor, Offset(cx, cy - arm), Offset(cx, cy - gap), mainStroke.dp.toPx())
                        drawLine(activeColor, Offset(cx, cy + gap), Offset(cx, cy + arm), mainStroke.dp.toPx())
                        drawCircle(color = activeColor, radius = 2.4.dp.toPx() * strokeBoost, center = Offset(cx, cy))
                    }
                    ReticleStyle.TARGET_RING -> {
                        val rInner = outerRadius * 0.48f
                        drawCircle(haloColor, outerRadius, Offset(cx, cy), style = Stroke((mainStroke + 2.4f).dp.toPx()))
                        drawCircle(activeColor, outerRadius, Offset(cx, cy), style = Stroke(mainStroke.dp.toPx()))
                        drawCircle(haloColor, rInner, Offset(cx, cy), style = Stroke((mainStroke + 1.8f).dp.toPx()))
                        drawCircle(activeColor.copy(alpha = 0.9f), rInner, Offset(cx, cy), style = Stroke((mainStroke * 0.85f).dp.toPx()))
                        drawCircle(activeColor, 2.8.dp.toPx() * strokeBoost, Offset(cx, cy))
                        for (angle in listOf(0f, 90f, 180f, 270f)) {
                            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                                drawLine(haloColor, Offset(cx, cy - outerRadius - 6.dp.toPx()), Offset(cx, cy - rInner - 2.dp.toPx()), (mainStroke + 2f).dp.toPx())
                                drawLine(activeColor, Offset(cx, cy - outerRadius - 6.dp.toPx()), Offset(cx, cy - rInner - 2.dp.toPx()), mainStroke.dp.toPx())
                            }
                        }
                    }
                    ReticleStyle.STANDARD -> {
                        drawCircle(
                            color = haloColor,
                            radius = outerRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = (3.2f * strokeBoost).dp.toPx())
                        )
                        drawCircle(
                            color = activeColor.copy(alpha = if (lockedTarget != null || highContrast) 1f else 0.85f),
                            radius = outerRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = mainStroke.dp.toPx())
                        )

                        drawCircle(
                            color = activeColor,
                            radius = (if (lockedTarget != null) 3.4f else 2.6f) * strokeBoost.dp.toPx(),
                            center = Offset(cx, cy)
                        )

                        rotate(degrees = -rollDeg, pivot = Offset(cx, cy)) {
                            if (highContrast) {
                                drawLine(haloColor, Offset(cx - outerRadius - 12.dp.toPx(), cy), Offset(cx - innerGap, cy), (mainStroke + 2.4f).dp.toPx())
                                drawLine(haloColor, Offset(cx + innerGap, cy), Offset(cx + outerRadius + 12.dp.toPx(), cy), (mainStroke + 2.4f).dp.toPx())
                            }
                            drawLine(
                                color = activeColor,
                                start = Offset(cx - outerRadius - 12.dp.toPx(), cy),
                                end = Offset(cx - innerGap, cy),
                                strokeWidth = (2f * strokeBoost).dp.toPx()
                            )
                            drawLine(
                                color = activeColor,
                                start = Offset(cx + innerGap, cy),
                                end = Offset(cx + outerRadius + 12.dp.toPx(), cy),
                                strokeWidth = (2f * strokeBoost).dp.toPx()
                            )
                        }

                        drawLine(
                            color = activeColor.copy(alpha = if (highContrast) 1f else 0.85f),
                            start = Offset(cx, cy - outerRadius - 7.dp.toPx()),
                            end = Offset(cx, cy - outerRadius + 4.dp.toPx()),
                            strokeWidth = (1.8f * strokeBoost).dp.toPx()
                        )
                        drawLine(
                            color = activeColor.copy(alpha = if (highContrast) 1f else 0.85f),
                            start = Offset(cx, cy + outerRadius - 4.dp.toPx()),
                            end = Offset(cx, cy + outerRadius + 7.dp.toPx()),
                            strokeWidth = (1.8f * strokeBoost).dp.toPx()
                        )
                    }
                }
            }
        }

        Text(
            text = "${GeoMath.formatHeading(azimuthDeg, angleUnit)}  •  EL ${String.format(Locale.US, "%+d°", pitchDeg.roundToInt())}",
            style = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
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
    highContrast: Boolean = false,
    onClick: () -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current

    // #7 Material 3 Expressive Shape Morphing + #8 Concentric Corners + #9 Spring Motion:
    // Inactive = full pill (24.dp), Active = expressive squircle (concentric 14.dp)
    val activeRadius = m3.innerRadius(outer = M3Grid.SheetCorner28, padding = 14.dp, minInner = 14.dp)
    val cornerRadius = rememberExpressiveMorphRadius(
        active = active,
        inactiveDp = 24.dp,
        activeDp = activeRadius
    )
    val shape = RoundedCornerShape(cornerRadius)

    // #1 Solid Colour System & #4 Surface Hierarchy (Solid fill when active, calm tonal container when inactive)
    val bg = when {
        nightRed && active -> MaterialTheme.colorScheme.primary
        nightRed -> NightRedContainer
        highContrast && active -> Color(0xFF0F172A)
        highContrast -> Color.White
        active -> activeColor
        else -> LightSurfaceSoft
    }
    val tint = when {
        nightRed && active -> MaterialTheme.colorScheme.onPrimary
        nightRed -> NightRedInk
        active -> Color.White
        highContrast -> Color.Black
        else -> InkPrimary
    }

    Column(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .let {
                if (highContrast) {
                    it.border(1.6.dp, if (active) Color.White else InkPrimary, shape)
                } else it
            }
            .clickable {
                m3.performTapHaptic(view)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(M3Grid.IconGlyph20)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 9.5.sp,
            fontWeight = if (active || highContrast) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1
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
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = TextStyle(
                color = color,
                fontSize = TopHudUniformFontSize,
                fontWeight = FontWeight.SemiBold,
                shadow = shadow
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
    nightRed: Boolean,
    isPrimarySolid: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current

    // #13 Thumb-Zone Ergonomics: 52dp generous height when ON, 44dp compact when OFF
    val btnHeight = if (m3.edgeToEdgeThumbZone) M3Grid.PrimaryAction52 else 44.dp
    // #7 Material 3 Expressive: Settings is a prominent Solid Primary Squircle FAB (18dp); secondary controls are Tonal Pills
    val shape = if (isPrimarySolid) {
        RoundedCornerShape(if (m3.concentricCorners) 18.dp else 14.dp)
    } else {
        RoundedCornerShape(50)
    }

    val bgColor = when {
        isPrimarySolid -> MaterialTheme.colorScheme.primary
        highlighted && !nightRed -> MaterialTheme.colorScheme.primaryContainer
        highlighted && nightRed -> MaterialTheme.colorScheme.primaryContainer
        nightRed -> NightRedPill
        else -> LightSurfacePill
    }
    val contentTint = when {
        isPrimarySolid -> MaterialTheme.colorScheme.onPrimary
        highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        nightRed -> NightRedInk
        else -> InkPrimary
    }

    Row(
        modifier = modifier
            .height(btnHeight)
            .shadow(elevation = if (isPrimarySolid) 6.dp else 4.dp, shape = shape)
            .clip(shape)
            .background(bgColor)
            .let {
                if (nightRed && !isPrimarySolid) it.border(1.dp, NightRedBorder, shape) else it
            }
            .clickable {
                m3.performTapHaptic(view, strong = isPrimarySolid)
                onClick()
            }
            .padding(horizontal = M3Grid.Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(M3Grid.IconGlyph20)
        )
        Spacer(modifier = Modifier.width(M3Grid.Space8))
        Text(
            text = label,
            color = contentTint,
            fontSize = 13.sp,
            fontWeight = if (isPrimarySolid || highlighted) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1
        )
    }
}
