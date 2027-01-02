package com.arballcompass.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.arballcompass.data.ArPhotoSaver
import com.arballcompass.data.SettingsRepository
import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.DockToolsMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.GpxKmlSerializer
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.geo.OpticalAlignmentMath
import com.arballcompass.geo.StarCatalog
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.gl.CityOverlayGlLayer
import com.arballcompass.gl.SphereCompassGLView
import com.arballcompass.gl.SphereCompassRenderer
import com.arballcompass.model.AudioGuidanceMode
import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.EmfStatus
import com.arballcompass.model.LockedTargetInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.NorthMode
import com.arballcompass.model.OrientationSnapshot
import com.arballcompass.model.QiblaReference
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.RouteStop
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.model.UiVisualMode
import com.arballcompass.model.WaypointCategory
import com.arballcompass.sensor.AudioGuidanceEngine
import com.arballcompass.sensor.LocationDeclinationManager
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.sensor.OrientationSensorManager
import com.arballcompass.ui.theme.ArBallCompassTheme
import com.arballcompass.ui.theme.NightRedSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Launch command forwarded from MainActivity (App Shortcuts or Share-to-Compass Intent).
 */
sealed interface ExternalLaunchCommand {
    data object EnableQibla : ExternalLaunchCommand
    data object OpenSaveWaypoint : ExternalLaunchCommand
    data object ToggleNightVision : ExternalLaunchCommand
    data class ImportSharedWaypoint(val waypoint: CustomWaypoint) : ExternalLaunchCommand
}

/**
 * Root screen of AR Ball Compass v1.5.0 uniting 3D AR sphere, Freeze-Frame, Built-in QR Scanner,
 * Speedometer & Live ETA, Multi-Stop Route Auto-Advance, Interactive Map Picker, Quick Search &
 * Colored Waypoint Categories, Audio/Sonar Bearing Guidance, High Contrast mode, and all tools.
 */
@Composable
fun ArBallCompassScreen(
    externalCommand: ExternalLaunchCommand? = null,
    onExternalCommandConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()

    val settingsRepository = remember { SettingsRepository(context) }
    var settings by remember { mutableStateOf(settingsRepository.load()) }

    val sensorManager = remember { OrientationSensorManager(context) }
    val locationManager = remember { LocationDeclinationManager(context) }
    val sphereRenderer = remember { SphereCompassRenderer() }
    val audioGuidance = remember { AudioGuidanceEngine(context) }

    DisposableEffect(audioGuidance) {
        onDispose { audioGuidance.release() }
    }

    val liveOrientationSnapshot by sensorManager.orientation.collectAsState()
    val pressureHistory by sensorManager.pressureHistory.collectAsState()
    val locationInfo by locationManager.locationInfo.collectAsState()

    // #3 AR Freeze-Frame state (holds both live camera texture, 3D sphere & HUD telemetry)
    var isFrozen by remember { mutableStateOf(false) }
    var frozenOrientation by remember { mutableStateOf<OrientationSnapshot?>(null) }
    val orientationSnapshot = if (isFrozen && frozenOrientation != null) frozenOrientation!! else liveOrientationSnapshot

    var detectedCameraFovDeg by remember { mutableStateOf<Float?>(null) }
    var cameraCapabilities by remember { mutableStateOf(CameraCapabilities()) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var torchEnabled by remember { mutableStateOf(false) }
    var showExposureBar by remember { mutableStateOf(false) }
    var exposureIndex by remember { mutableIntStateOf(0) }

    // Bearing Lock / Freeze & A-B Horizontal Angle Measurement
    var lockedBearingA by remember { mutableStateOf<Float?>(null) }
    var lockedBearingB by remember { mutableStateOf<Float?>(null) }

    // Course Lock & ±10° Drift Corridor
    var courseLockDisplayAzimuthDeg by remember { mutableStateOf<Float?>(null) }
    var courseLockTrueAzimuthDeg by remember { mutableStateOf<Float?>(null) }
    var lastCourseDriftHapticMs by remember { mutableLongStateOf(0L) }

    // Sun / Moon Optical True-North Alignment overlay
    var opticalAlignTarget by remember { mutableStateOf<OpticalAlignmentMath.CelestialTarget?>(null) }

    // Instant QR Location Share dialog target
    var qrShareTarget by remember { mutableStateOf<ShareableLocationTarget?>(null) }

    // v1.5.0 modals & QR scanner overlay
    var qrScanningActive by remember { mutableStateOf(false) }
    var showQuickSearchDialog by remember { mutableStateOf(false) }
    var showMapPickerDialog by remember { mutableStateOf(false) }
    var showRoutePlannerDialog by remember { mutableStateOf(false) }

    // v1.6.0–v1.8.0 Quick Dock expansion states
    var sosFlashEnabled by remember { mutableStateOf(false) }
    var sosPulseOn by remember { mutableStateOf(false) }
    var manualFlat2DEnabled by remember { mutableStateOf(false) }
    var showLayersPanel by remember { mutableStateOf(false) }
    var showTriangulatePanel by remember { mutableStateOf(false) }
    var showAnglePanel by remember { mutableStateOf(false) }
    var showParkedCarPanel by remember { mutableStateOf(false) }
    var showTripStatsPanel by remember { mutableStateOf(false) }
    var showBallStylePanel by remember { mutableStateOf(false) }
    var showBarometerPanel by remember { mutableStateOf(false) }
    var showStadiaPanel by remember { mutableStateOf(false) }
    var showProfilesPanel by remember { mutableStateOf(false) }
    var showPanorama360Dialog by remember { mutableStateOf(false) }
    var showRadarScopeDialog by remember { mutableStateOf(false) }
    var showCoordsHubDialog by remember { mutableStateOf(false) }
    var showTargetsBoardDialog by remember { mutableStateOf(false) }
    var showBezelCompassDialog by remember { mutableStateOf(false) }
    var showElevSpeedGraphDialog by remember { mutableStateOf(false) }
    var showPeaksSkylineDialog by remember { mutableStateOf(false) }
    var showProjectionDialog by remember { mutableStateOf(false) }
    var showFieldLogDialog by remember { mutableStateOf(false) }
    // v2.3.0 State (#3 Haptic Steering, #6 Ghost Photo, #9 Media Attachments, #10 P2P Calc)
    var showGhostPanel by remember { mutableStateOf(false) }
    var activeGhostRef by remember { mutableStateOf<com.arballcompass.model.GhostReference?>(null) }
    var ghostOpacity by remember { mutableFloatStateOf(0.42f) }
    var showP2pCalcDialog by remember { mutableStateOf(false) }
    var hapticSteeringSummary by remember { mutableStateOf<String?>(null) }
    val hapticSteeringEngine = remember { com.arballcompass.sensor.HapticSteeringEngine(context) }
    val voiceRecorder = remember { com.arballcompass.data.VoiceNoteRecorder(context) }
    val voicePlayer = remember { com.arballcompass.data.VoiceNotePlayer() }
    var recordingTargetId by remember { mutableStateOf<String?>(null) }
    var playingAudioPath by remember { mutableStateOf<String?>(null) }
    var pendingAudioTargetId by remember { mutableStateOf<String?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    // v2.4.0 AR Doodle State (3D World-Locked & Screen-Locked Drawings)
    var doodleModeActive by remember { mutableStateOf(false) }
    var doodleStrokes by remember { mutableStateOf<List<com.arballcompass.geo.V240ArDoodleMath.DoodleStroke>>(emptyList()) }
    var activeDoodleBrush by remember { mutableStateOf(com.arballcompass.geo.V240ArDoodleMath.BrushStyle.NEON) }
    var activeProximityHit by remember { mutableStateOf<com.arballcompass.geo.V200ProMath.ProximityHit?>(null) }
    var alertedProximityIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var telemetryHistory by remember { mutableStateOf<List<com.arballcompass.geo.V190ToolsMath.TelemetryPoint>>(emptyList()) }
    var showDockCityLangPicker by remember { mutableStateOf(false) }
    var stadiaSpanFraction by remember { mutableFloatStateOf(0.28f) }
    var showMoreDockSheet by remember { mutableStateOf(false) }
    var triStation1 by remember { mutableStateOf<DockToolsMath.TriangulationStation?>(null) }
    var triOutcome by remember { mutableStateOf<DockToolsMath.TriangulationOutcome?>(null) }
    var anglePointA by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var angleRefDistMeters by remember { mutableStateOf<Double?>(null) }
    var tripStats by remember { mutableStateOf(DockToolsMath.TripStatsState()) }
    var tripClockNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun closeAllDockPanels() {
        showLayersPanel = false
        showTriangulatePanel = false
        showAnglePanel = false
        showParkedCarPanel = false
        showTripStatsPanel = false
        showBallStylePanel = false
        showBarometerPanel = false
        showStadiaPanel = false
        showProfilesPanel = false
        showGhostPanel = false
    }

    // Offline Backtrack / Breadcrumb Trail
    var isBacktrackRecording by remember { mutableStateOf(false) }
    var backtrackPoints by remember { mutableStateOf<List<BacktrackPoint>>(emptyList()) }

    // Flat-Table Compass suppression when user manually taps "Return to 3D AR Sphere"
    var flatCompassDismissedUntilTiltedUp by remember { mutableStateOf(false) }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var calibrationOpenedAutomatically by remember { mutableStateOf(false) }
    var hasAutoPromptedCalibration by remember { mutableStateOf(false) }
    var showSaveWaypointDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun updateSettings(updated: CompassSettings) {
        settings = updated
        settingsRepository.save(updated)
    }

    // Handle external commands (App Shortcuts & Share-to-Compass Google Maps/WhatsApp intents)
    LaunchedEffect(externalCommand) {
        when (val cmd = externalCommand) {
            ExternalLaunchCommand.EnableQibla -> {
                updateSettings(settings.copy(qiblaModeEnabled = true))
                statusMessage = "Qibla AR Mode enabled"
                onExternalCommandConsumed()
            }
            ExternalLaunchCommand.OpenSaveWaypoint -> {
                showSaveWaypointDialog = true
                onExternalCommandConsumed()
            }
            ExternalLaunchCommand.ToggleNightVision -> {
                val nextMode = if (settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED) {
                    UiVisualMode.LIGHT_WHITE
                } else {
                    UiVisualMode.NIGHT_VISION_RED
                }
                updateSettings(settings.copy(uiVisualMode = nextMode))
                statusMessage = if (nextMode == UiVisualMode.NIGHT_VISION_RED) "Night-Vision Red active" else "Light / White mode"
                onExternalCommandConsumed()
            }
            is ExternalLaunchCommand.ImportSharedWaypoint -> {
                val wp = cmd.waypoint
                val deduped = settings.customWaypoints.filterNot {
                    abs(it.latitude - wp.latitude) < 1e-5 && abs(it.longitude - wp.longitude) < 1e-5
                }
                updateSettings(settings.copy(customWaypoints = deduped + wp))
                statusMessage = "Pinned shared location: ${wp.name}"
                onExternalCommandConsumed()
            }
            null -> Unit
        }
    }

    // GPX/KML Export & Import + Field Log CSV Export via Storage Access Framework
    val exportGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val gpxContent = GpxKmlSerializer.exportGpx(
                    waypoints = settings.customWaypoints,
                    backtrackTrail = backtrackPoints,
                    trackedCities = settings.trackedCities,
                    routeStops = settings.routeStops
                )
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(gpxContent.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                statusMessage = if (ok) {
                    AppStrings.pick(settings.appLanguage, "Exported GPX file!", "تم تصدير ملف GPX بنجاح!")
                } else {
                    AppStrings.pick(settings.appLanguage, "GPX export failed", "فشل تصدير GPX")
                }
            }
        }
    }

    val exportKmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.google-earth.kml+xml")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val kmlContent = GpxKmlSerializer.exportKml(
                    waypoints = settings.customWaypoints,
                    trackedCities = settings.trackedCities,
                    routeStops = settings.routeStops,
                    backtrackTrail = backtrackPoints
                )
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(kmlContent.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                statusMessage = if (ok) {
                    AppStrings.pick(settings.appLanguage, "Exported KML file for Google Earth!", "تم تصدير ملف KML بنجاح!")
                } else {
                    AppStrings.pick(settings.appLanguage, "KML export failed", "فشل تصدير KML")
                }
            }
        }
    }

    val exportFieldLogCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val csv = com.arballcompass.geo.V200ProMath.exportFieldLogCsv(settings.fieldLogEntries)
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                statusMessage = if (ok) {
                    AppStrings.pick(settings.appLanguage, "Exported Field Log CSV (${settings.fieldLogEntries.size} rows)", "تم تصدير سجل القياسات CSV (${settings.fieldLogEntries.size} قراءة)")
                } else {
                    AppStrings.pick(settings.appLanguage, "CSV export failed", "فشل تصدير CSV")
                }
            }
        }
    }

    val importGpxKmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        GpxKmlSerializer.importWaypoints(text)
                    }.getOrDefault(emptyList())
                }
                if (imported.isNotEmpty()) {
                    val merged = GpxKmlSerializer.deduplicateWaypoints(settings.customWaypoints, imported)
                    val added = (merged.size - settings.customWaypoints.size).coerceAtLeast(0)
                    updateSettings(settings.copy(customWaypoints = merged))
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "Imported $added new waypoint(s)",
                        "تم استيراد $added نقطة جديدة"
                    )
                } else {
                    statusMessage = AppStrings.pick(settings.appLanguage, "No GPX/KML waypoints found in file", "لم يتم العثور على نقاط في ملف GPX/KML")
                }
            }
        }
    }

    // #10 Full Backup & Restore (JSON via Storage Access Framework)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = com.arballcompass.data.CompassBackupSerializer.exportToJson(
                    settings = settings,
                    appVersion = com.arballcompass.BuildConfig.VERSION_NAME
                )
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                statusMessage = if (ok) {
                    AppStrings.pick(settings.appLanguage, "Full backup saved!", "تم حفظ النسخة الاحتياطية الكاملة!")
                } else {
                    AppStrings.pick(settings.appLanguage, "Backup export failed", "فشل حفظ النسخة الاحتياطية")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        com.arballcompass.data.CompassBackupSerializer.importFromJson(text, settings).getOrThrow()
                    }
                }
                res.onSuccess { summary ->
                    updateSettings(summary.settings)
                    statusMessage = AppStrings.pick(
                        summary.settings.appLanguage,
                        "Restored backup (${summary.waypointCount} pins, ${summary.trackedCityCount} cities)",
                        "تمت الاستعادة (${summary.waypointCount} موقع، ${summary.trackedCityCount} مدينة)"
                    )
                }.onFailure {
                    statusMessage = AppStrings.pick(settings.appLanguage, "Invalid backup file", "ملف النسخة الاحتياطية غير صالح")
                }
            }
        }
    }

    // Minute ticker for live Sun, Moon & Star sky updates
    var celestialClockMinute by remember { mutableLongStateOf(System.currentTimeMillis() / 60000L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            celestialClockMinute = System.currentTimeMillis() / 60000L
        }
    }

    // Auto-dismiss transient toast banner
    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2800L)
            statusMessage = null
        }
    }

    // Record Offline Backtrack breadcrumbs whenever user moves >= 15 meters
    LaunchedEffect(isBacktrackRecording, locationInfo.hasFix, locationInfo.latitude, locationInfo.longitude) {
        if (isBacktrackRecording && locationInfo.hasFix) {
            val last = backtrackPoints.lastOrNull()
            val movedMeters = if (last == null) {
                Double.MAX_VALUE
            } else {
                GeoMath.distanceKm(last.latitude, last.longitude, locationInfo.latitude, locationInfo.longitude) * 1000.0
            }
            if (movedMeters >= 15.0) {
                backtrackPoints = backtrackPoints + BacktrackPoint(
                    latitude = locationInfo.latitude,
                    longitude = locationInfo.longitude,
                    altitudeMeters = locationInfo.altitudeMeters
                )
            }
        }
    }

    fun checkPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var hasCameraPermission by remember { mutableStateOf(checkPermission(Manifest.permission.CAMERA)) }
    var hasLocationPermission by remember {
        mutableStateOf(
            checkPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                checkPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    var dismissedPermissionIntro by remember {
        mutableStateOf(hasCameraPermission && hasLocationPermission)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            checkPermission(Manifest.permission.CAMERA)
        hasLocationPermission =
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            checkPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
            checkPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        dismissedPermissionIntro = true
    }

    fun requestAllPermissions() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    DisposableEffect(sensorManager, sphereRenderer) {
        sensorManager.onMatrixUpdated = { rowMajorMatrix ->
            sphereRenderer.updateViewMatrix(rowMajorMatrix)
        }
        onDispose {
            sensorManager.onMatrixUpdated = null
        }
    }

    val isLiveCameraActive = settings.arCameraEnabled && hasCameraPermission
    val nightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED

    // Quantize GPS & zoom buckets for smooth updates without texture thrashing
    val latBucket = (locationInfo.latitude * 1000.0).roundToInt()
    val lonBucket = (locationInfo.longitude * 1000.0).roundToInt()
    val zoomBucket = (zoomRatio * 4f).roundToInt()
    val backtrackStart = backtrackPoints.firstOrNull()

    val routeProgress = remember(
        locationInfo.hasFix,
        locationInfo.latitude,
        locationInfo.longitude,
        settings.routeStops,
        settings.activeRouteStopIndex,
        settings.routeArrivalRadiusMeters
    ) {
        if (!locationInfo.hasFix || settings.routeStops.isEmpty()) {
            null
        } else {
            NavigationExtrasMath.evaluateRouteProgress(
                userLat = locationInfo.latitude,
                userLon = locationInfo.longitude,
                stops = settings.routeStops,
                activeIndex = settings.activeRouteStopIndex,
                arrivalRadiusMeters = settings.routeArrivalRadiusMeters
            )
        }
    }

    // #5 Auto-advance to the next Multi-Stop Route waypoint upon entering arrival radius
    LaunchedEffect(routeProgress?.arrivedAtCurrentStop, routeProgress?.activeIndex, routeProgress?.hasNextStop) {
        val rp = routeProgress ?: return@LaunchedEffect
        if (rp.arrivedAtCurrentStop && rp.hasNextStop) {
            val nextIdx = rp.activeIndex + 1
            val nextName = settings.routeStops[nextIdx].displayName(settings.cityNameLanguage)
            updateSettings(settings.copy(activeRouteStopIndex = nextIdx))
            audioGuidance.playArrivalChime()
            if (settings.hapticLockEnabled) {
                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            statusMessage = AppStrings.pick(
                settings.appLanguage,
                "Arrived! Next stop: $nextName",
                "وصلت! المحطة التالية: $nextName"
            )
        }
    }

    val activeRouteStop = routeProgress?.activeStop

    val visibleCityMarkers = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        locationInfo.altitudeMeters.roundToInt() / 20,
        settings.showHorizonCities,
        settings.showMountainPeaks,
        settings.showLandmarks,
        settings.showAirports,
        settings.showRiversAndLakes,
        settings.showForestsAndNature,
        settings.truePeakElevation,
        settings.horizonRangeKm,
        settings.trackedCities,
        settings.qiblaModeEnabled,
        settings.customWaypoints,
        settings.hiddenWaypointCategories,
        activeRouteStop,
        settings.distanceUnit,
        settings.cityNameLanguage,
        backtrackStart,
        zoomBucket
    ) {
        if (!locationInfo.hasFix) {
            emptyList()
        } else {
            GeoMath.computeVisibleCityMarkers(
                userLat = locationInfo.latitude,
                userLon = locationInfo.longitude,
                allCities = WorldCitiesDatabase.cities,
                trackedCities = settings.trackedCities,
                showHorizonCities = settings.showHorizonCities,
                horizonRangeKm = settings.horizonRangeKm.toDouble(),
                qiblaModeEnabled = settings.qiblaModeEnabled,
                customWaypoints = settings.customWaypoints,
                showMountainPeaks = settings.showMountainPeaks,
                peaks = WorldCitiesDatabase.famousPeaks,
                showLandmarks = settings.showLandmarks,
                landmarks = WorldCitiesDatabase.famousLandmarks,
                showAirports = settings.showAirports,
                airports = WorldCitiesDatabase.majorAirports,
                showRiversAndLakes = settings.showRiversAndLakes,
                riversAndLakes = WorldCitiesDatabase.majorRiversAndLakes,
                showForestsAndNature = settings.showForestsAndNature,
                forestsAndNature = WorldCitiesDatabase.majorForestsAndNature,
                observerAltitudeMeters = locationInfo.altitudeMeters,
                truePeakElevation = settings.truePeakElevation,
                backtrackStart = backtrackStart,
                hiddenWaypointCategories = settings.hiddenWaypointCategories,
                activeRouteStop = activeRouteStop,
                distanceUnit = settings.distanceUnit,
                cityNameLanguage = settings.cityNameLanguage,
                zoomRatio = zoomRatio
            )
        }
    }

    // #6 Live Elevation & Speed Telemetry Recorder (records every ~3s when GPS or barometer is active)
    LaunchedEffect(locationInfo.latitude, locationInfo.longitude, locationInfo.altitudeMeters, locationInfo.speedMps, liveOrientationSnapshot.pressureHpa) {
        val now = System.currentTimeMillis()
        val lastTs = telemetryHistory.lastOrNull()?.timestampMs ?: 0L
        if (now - lastTs >= 3000L) {
            val baroAlt = liveOrientationSnapshot.pressureHpa?.let { p ->
                com.arballcompass.geo.V180ProMath.pressureToAltitudeMeters(
                    p.toDouble(),
                    settings.baroSeaLevelQnhHpa.toDouble()
                )
            }
            val altM = if (locationInfo.hasFix) locationInfo.altitudeMeters else baroAlt
            if (altM != null) {
                telemetryHistory = (telemetryHistory + com.arballcompass.geo.V190ToolsMath.TelemetryPoint(
                    timestampMs = now,
                    altitudeMeters = altM,
                    speedMps = if (locationInfo.hasFix) locationInfo.speedMps else 0f,
                    baroAltitudeMeters = baroAlt
                )).takeLast(120)
            }
        }
    }

    val trailBearingPoints = remember(locationInfo.hasFix, latBucket, lonBucket, backtrackPoints) {
        if (!locationInfo.hasFix || backtrackPoints.size < 2) {
            emptyList()
        } else {
            backtrackPoints.map { pt ->
                CityOverlayGlLayer.TrailBearingPoint(
                    trueBearingDeg = GeoMath.initialBearingDeg(locationInfo.latitude, locationInfo.longitude, pt.latitude, pt.longitude),
                    distanceKm = GeoMath.distanceKm(locationInfo.latitude, locationInfo.longitude, pt.latitude, pt.longitude)
                )
            }
        }
    }

    val backtrackDistanceKm = remember(backtrackPoints) {
        GeoMath.computeTrailDistanceKm(backtrackPoints)
    }

    val celestialSnapshot = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        settings.showSunMoonPath,
        opticalAlignTarget,
        celestialClockMinute
    ) {
        if (!locationInfo.hasFix || (!settings.showSunMoonPath && opticalAlignTarget == null)) {
            null
        } else {
            CelestialMath.computeSnapshot(
                latDeg = locationInfo.latitude,
                lonDeg = locationInfo.longitude,
                timeMillis = System.currentTimeMillis()
            )
        }
    }

    val starSkySnapshot = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        settings.showStarsOverlay,
        celestialClockMinute
    ) {
        if (!locationInfo.hasFix || !settings.showStarsOverlay) {
            null
        } else {
            StarCatalog.computeVisibleSky(
                latDeg = locationInfo.latitude,
                lonDeg = locationInfo.longitude,
                timeMillis = System.currentTimeMillis()
            )
        }
    }

    val horizonCitiesInRangeCount = remember(visibleCityMarkers) {
        visibleCityMarkers.count { !it.isTrackedTarget }
    }

    LaunchedEffect(
        settings,
        isLiveCameraActive,
        isFrozen,
        locationInfo,
        detectedCameraFovDeg,
        zoomRatio,
        visibleCityMarkers,
        trailBearingPoints,
        celestialSnapshot,
        starSkySnapshot
    ) {
        sensorManager.smoothingFactor = settings.smoothingFactor
        sphereRenderer.setFrozen(isFrozen)
        sphereRenderer.updateSettings(settings, liveCameraActive = isLiveCameraActive)
        sphereRenderer.updateLocationDeclination(
            declination = locationInfo.declinationDegrees,
            hasFix = locationInfo.hasFix,
            latitudeDeg = locationInfo.latitude
        )
        sphereRenderer.updateDetectedCameraFov(detectedCameraFovDeg)
        sphereRenderer.updateCameraZoom(zoomRatio)
        sphereRenderer.updateCityMarkers(
            markers = visibleCityMarkers,
            distanceUnit = settings.distanceUnit,
            cityLanguage = settings.cityNameLanguage,
            zoomRatio = zoomRatio,
            trailPoints = trailBearingPoints,
            highContrast = settings.highContrastMode,
            labelScaleFactor = settings.horizonLabelScale.scaleFactor
        )
        sphereRenderer.updateCelestial(
            snapshot = celestialSnapshot,
            cityLanguage = settings.cityNameLanguage,
            zoomRatio = zoomRatio,
            thicknessScale = settings.pathThickness.widthScale
        )
        sphereRenderer.updateStars(starSkySnapshot, settings.cityNameLanguage, zoomRatio)
    }

    // #8 Live Proximity Geofence Alert Monitor (waypoints, tracked cities, parked car)
    LaunchedEffect(
        settings.proximityAlertEnabled,
        settings.proximityAlertRadiusMeters,
        locationInfo.hasFix,
        locationInfo.latitude,
        locationInfo.longitude,
        settings.customWaypoints,
        settings.trackedCities,
        settings.parkedCarLocation
    ) {
        if (!settings.proximityAlertEnabled || !locationInfo.hasFix) {
            if (!settings.proximityAlertEnabled) {
                activeProximityHit = null
                alertedProximityIds = emptySet()
            }
            return@LaunchedEffect
        }
        val targets = buildList {
            settings.parkedCarLocation?.let {
                add(
                    com.arballcompass.geo.V200ProMath.ProximityTarget(
                        id = "parked_car",
                        name = AppStrings.pick(settings.appLanguage, "Parked Car", "موقع السيارة"),
                        latitude = it.latitude,
                        longitude = it.longitude
                    )
                )
            }
            settings.customWaypoints.forEach { wp ->
                add(
                    com.arballcompass.geo.V200ProMath.ProximityTarget(
                        id = "wp_${wp.id}",
                        name = wp.name,
                        latitude = wp.latitude,
                        longitude = wp.longitude
                    )
                )
            }
            settings.trackedCities.forEach { c ->
                add(
                    com.arballcompass.geo.V200ProMath.ProximityTarget(
                        id = "city_${c.name}",
                        name = c.displayName(settings.cityNameLanguage),
                        latitude = c.latitude,
                        longitude = c.longitude
                    )
                )
            }
        }
        val hits = com.arballcompass.geo.V200ProMath.evaluateProximityAlerts(
            userLat = locationInfo.latitude,
            userLon = locationInfo.longitude,
            targets = targets,
            radiusMeters = settings.proximityAlertRadiusMeters,
            alreadyAlertedIds = alertedProximityIds
        )
        val firstHit = hits.firstOrNull()
        if (firstHit != null) {
            activeProximityHit = firstHit
            alertedProximityIds = alertedProximityIds + firstHit.target.id
            if (settings.hapticLockEnabled) {
                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    DisposableEffect(lifecycleOwner, hasLocationPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    sensorManager.start()
                    if (hasLocationPermission) locationManager.start()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    sensorManager.stop()
                    locationManager.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            sensorManager.start()
            if (hasLocationPermission) locationManager.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.stop()
            locationManager.stop()
        }
    }

    val glView = remember { SphereCompassGLView(context, sphereRenderer) }
    var glSurfaceGeneration by remember { mutableIntStateOf(sphereRenderer.currentSurfaceGeneration()) }

    DisposableEffect(sphereRenderer, glView) {
        sphereRenderer.onGlSurfaceReady = { gen ->
            glView.post { glSurfaceGeneration = gen }
        }
        val current = sphereRenderer.currentSurfaceGeneration()
        if (current > glSurfaceGeneration) glSurfaceGeneration = current
        onDispose {
            sphereRenderer.onGlSurfaceReady = null
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    // #3 International Morse SOS Strobe Pulse
    LaunchedEffect(sosFlashEnabled, isLiveCameraActive) {
        if (!sosFlashEnabled || !isLiveCameraActive) {
            sosPulseOn = false
            return@LaunchedEffect
        }
        while (sosFlashEnabled && isLiveCameraActive) {
            for ((on, ms) in DockToolsMath.sosMorseSteps) {
                if (!sosFlashEnabled) break
                sosPulseOn = on
                delay(ms)
            }
        }
        sosPulseOn = false
    }

    // #16 Live Trip Computer GPS Accumulator & Timer
    LaunchedEffect(locationInfo) {
        if (locationInfo.hasFix) {
            tripStats = DockToolsMath.updateTripStats(tripStats, locationInfo)
        }
    }
    LaunchedEffect(showTripStatsPanel) {
        while (showTripStatsPanel) {
            tripClockNowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val effectiveTorchEnabled = if (sosFlashEnabled) sosPulseOn else torchEnabled

    if (isLiveCameraActive) {
        CameraPreviewLayer(
            glView = glView,
            surfaceGeneration = glSurfaceGeneration,
            zoomRatio = zoomRatio,
            torchEnabled = effectiveTorchEnabled,
            exposureIndex = exposureIndex,
            qrScanningEnabled = qrScanningActive,
            onQrScanned = { outcome ->
                qrScanningActive = false
                val wp = outcome.waypoint
                if (wp != null) {
                    val scannedCity = CityLocation(
                        name = wp.name,
                        country = "QR Target",
                        latitude = wp.latitude,
                        longitude = wp.longitude
                    )
                    val deduped = settings.trackedCities.filterNot {
                        abs(it.latitude - scannedCity.latitude) < 1e-5 && abs(it.longitude - scannedCity.longitude) < 1e-5
                    }
                    updateSettings(settings.copy(trackedCities = deduped + scannedCity))
                    audioGuidance.playArrivalChime()
                    if (settings.hapticLockEnabled) {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "QR target added: ${wp.name}",
                        "تمت إضافة هدف QR: ${wp.name}"
                    )
                } else {
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "QR code did not contain location coordinates",
                        "رمز QR لا يحتوي على إحداثيات موقع"
                    )
                }
            },
            onVerticalFovDetected = { fov -> detectedCameraFovDeg = fov },
            onCapabilitiesDetected = { caps -> cameraCapabilities = caps }
        )
    }

    val rawTrueAzimuth = OrientationMath.applyNorthMode(
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        declinationDeg = locationInfo.declinationDegrees,
        northMode = NorthMode.TRUE_NORTH,
        hasLocationFix = locationInfo.hasFix
    )
    val rawDisplayAzimuth = OrientationMath.applyNorthMode(
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        declinationDeg = locationInfo.declinationDegrees,
        northMode = settings.northMode,
        hasLocationFix = locationInfo.hasFix
    )
    val trueAzimuth = OrientationMath.normalizeDegrees(rawTrueAzimuth + settings.manualHeadingOffsetDeg)
    val displayAzimuth = OrientationMath.normalizeDegrees(rawDisplayAzimuth + settings.manualHeadingOffsetDeg)
    val adjustedPitchDeg = (orientationSnapshot.pitchDeg + settings.manualPitchOffsetDeg).coerceIn(-90f, 90f)
    val waitingForGps = settings.northMode == NorthMode.TRUE_NORTH && !locationInfo.hasFix
    val effectiveMode = if (waitingForGps) NorthMode.MAGNETIC_NORTH else settings.northMode

    var cleanHudMode by remember { mutableStateOf(false) }
    var tappedMarker by remember { mutableStateOf<com.arballcompass.model.ResolvedCityMarker?>(null) }

    val emfUt = orientationSnapshot.magneticFieldMicroTesla
    val emfStatus = when {
        emfUt <= 0.5f -> EmfStatus.NORMAL
        emfUt > 75f -> EmfStatus.INTERFERENCE
        emfUt < 20f -> EmfStatus.WEAK
        else -> EmfStatus.NORMAL
    }

    // Auto-prompt Interactive 3D Figure-8 Calibration Assistant once when accuracy is UNRELIABLE
    LaunchedEffect(
        orientationSnapshot.accuracy,
        settings.autoCalibrationPrompt,
        dismissedPermissionIntro
    ) {
        if (settings.autoCalibrationPrompt &&
            dismissedPermissionIntro &&
            !hasAutoPromptedCalibration &&
            orientationSnapshot.accuracy == SensorAccuracy.UNRELIABLE
        ) {
            delay(1500L)
            if (orientationSnapshot.accuracy == SensorAccuracy.UNRELIABLE) {
                hasAutoPromptedCalibration = true
                calibrationOpenedAutomatically = true
                showCalibrationDialog = true
            }
        }
    }

    // Reset flat-compass manual dismissal once phone is lifted upright again
    LaunchedEffect(adjustedPitchDeg) {
        if (adjustedPitchDeg > -50f && flatCompassDismissedUntilTiltedUp) {
            flatCompassDismissedUntilTiltedUp = false
        }
    }
    val showFlatCompass = (
        manualFlat2DEnabled ||
            (settings.flatCompassAutoSwitch &&
                adjustedPitchDeg < -68f &&
                !flatCompassDismissedUntilTiltedUp)
        ) && !showSettingsSheet

    // Target Lock-On detection (±2.5° azimuth)
    val lockedTarget: LockedTargetInfo? = remember(
        trueAzimuth,
        adjustedPitchDeg,
        visibleCityMarkers,
        settings.cityNameLanguage
    ) {
        if (abs(adjustedPitchDeg) > 18f) {
            null
        } else {
            val priorityMatch = visibleCityMarkers
                .filter { it.isTrackedTarget }
                .minByOrNull { GeoMath.angularDiffDeg(trueAzimuth, it.trueBearingDeg) }
                ?.takeIf { GeoMath.angularDiffDeg(trueAzimuth, it.trueBearingDeg) <= 2.5f }

            if (priorityMatch != null) {
                val lbl = when (priorityMatch.kind) {
                    MarkerKind.QIBLA -> QiblaReference.shortLabel(settings.cityNameLanguage)
                    else -> priorityMatch.city.displayName(settings.cityNameLanguage)
                }
                LockedTargetInfo(label = lbl, kind = priorityMatch.kind)
            } else {
                null
            }
        }
    }

    var lastLockedLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lockedTarget?.label, settings.hapticLockEnabled) {
        val currentLabel = lockedTarget?.label
        if (settings.hapticLockEnabled && currentLabel != null && currentLabel != lastLockedLabel) {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        lastLockedLabel = currentLabel
    }

    // Course Lock drift evaluation + 3D corridor sync + throttled haptic drift alert
    val courseDriftState = remember(courseLockDisplayAzimuthDeg, displayAzimuth) {
        courseLockDisplayAzimuthDeg?.let { locked ->
            OpticalAlignmentMath.evaluateCourseDrift(lockedCourseDeg = locked, currentAzimuthDeg = displayAzimuth)
        }
    }
    LaunchedEffect(courseLockTrueAzimuthDeg, courseDriftState?.isOffCourse) {
        sphereRenderer.updateCourseLock(
            trueAzimuthDeg = courseLockTrueAzimuthDeg,
            isOffCourse = courseDriftState?.isOffCourse == true
        )
        if (settings.hapticLockEnabled && courseDriftState?.isOffCourse == true) {
            val now = System.currentTimeMillis()
            if (now - lastCourseDriftHapticMs > 2800L) {
                lastCourseDriftHapticMs = now
                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    // #4 Compute live ETA for active route stop or primary tracked target
    val primaryTargetForEta = remember(routeProgress, visibleCityMarkers) {
        if (routeProgress != null) {
            routeProgress.legDistanceKm
        } else {
            visibleCityMarkers.firstOrNull { it.kind == MarkerKind.TRACKED_CITY }?.distanceKm
                ?: visibleCityMarkers.firstOrNull { it.isTrackedTarget }?.distanceKm
        }
    }
    val activeEtaText = remember(primaryTargetForEta, locationInfo.speedMps) {
        primaryTargetForEta?.let { distKm ->
            NavigationExtrasMath.formatEta(
                NavigationExtrasMath.computeEtaMinutes(distKm, locationInfo.speedMps)
            )
        }
    }

    // #9 Audio / Sonar Bearing Guidance & Voice Readout loops
    val latestDisplayAzimuth = androidx.compose.runtime.rememberUpdatedState(displayAzimuth)
    val latestTrueAzimuth = androidx.compose.runtime.rememberUpdatedState(trueAzimuth)
    val latestCardinal = androidx.compose.runtime.rememberUpdatedState(OrientationMath.azimuthToCardinal(displayAzimuth))
    val latestRouteProgress = androidx.compose.runtime.rememberUpdatedState(routeProgress)
    val latestMarkers = androidx.compose.runtime.rememberUpdatedState(visibleCityMarkers)
    val latestCourseLock = androidx.compose.runtime.rememberUpdatedState(courseLockTrueAzimuthDeg)
    val latestSettings = androidx.compose.runtime.rememberUpdatedState(settings)

    // Sonar proximity beep loop
    LaunchedEffect(settings.audioGuidanceMode, isFrozen) {
        val mode = settings.audioGuidanceMode
        if (isFrozen || (mode != AudioGuidanceMode.SONAR && mode != AudioGuidanceMode.SONAR_AND_VOICE)) return@LaunchedEffect
        while (true) {
            val targetAz: Float? = latestCourseLock.value
                ?: latestRouteProgress.value?.legBearingDeg
                ?: latestMarkers.value.firstOrNull { it.isTrackedTarget }?.trueBearingDeg
            if (targetAz != null) {
                val err = GeoMath.angularDiffDeg(latestTrueAzimuth.value, targetAz)
                val interval = NavigationExtrasMath.computeSonarIntervalMs(err)
                if (interval != null) {
                    audioGuidance.playSonarPip(isAligned = err <= 3f)
                    delay(interval)
                } else {
                    delay(600L)
                }
            } else {
                delay(800L)
            }
        }
    }

    // Periodic bilingual Voice Readout loop
    LaunchedEffect(settings.audioGuidanceMode, isFrozen) {
        val mode = settings.audioGuidanceMode
        if (isFrozen || (mode != AudioGuidanceMode.VOICE && mode != AudioGuidanceMode.SONAR_AND_VOICE)) {
            audioGuidance.stopSpeaking()
            return@LaunchedEffect
        }
        while (true) {
            val s = latestSettings.value
            val rp = latestRouteProgress.value
            val primaryMarker = latestMarkers.value.firstOrNull { it.isTrackedTarget }
            val targetName: String?
            val targetBearing: Float?
            val targetDistKm: Double?
            when {
                rp != null -> {
                    targetName = rp.activeStop.displayName(s.cityNameLanguage)
                    targetBearing = rp.legBearingDeg
                    targetDistKm = rp.legDistanceKm
                }
                primaryMarker != null -> {
                    targetName = if (primaryMarker.kind == MarkerKind.QIBLA) {
                        QiblaReference.shortLabel(s.cityNameLanguage)
                    } else {
                        primaryMarker.city.displayName(s.cityNameLanguage)
                    }
                    targetBearing = primaryMarker.trueBearingDeg
                    targetDistKm = primaryMarker.distanceKm
                }
                else -> {
                    targetName = null
                    targetBearing = null
                    targetDistKm = null
                }
            }
            val signedDelta = targetBearing?.let { GeoMath.signedAzimuthDiffDeg(latestTrueAzimuth.value, it) }
            val utterance = NavigationExtrasMath.buildVoiceGuidanceUtterance(
                headingDeg = latestDisplayAzimuth.value,
                cardinal = latestCardinal.value,
                targetName = targetName,
                signedTargetDeltaDeg = signedDelta,
                targetDistanceKm = targetDistKm,
                distanceUnit = s.distanceUnit,
                appLang = s.appLanguage
            )
            audioGuidance.speak(utterance, s.appLanguage)
            delay(13_000L)
        }
    }

    val uiState = CompassUiState(
        displayAzimuthDeg = displayAzimuth,
        trueAzimuthDeg = trueAzimuth,
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        pitchDeg = adjustedPitchDeg,
        rollDeg = orientationSnapshot.rollDeg,
        magneticFieldMicroTesla = emfUt,
        emfStatus = emfStatus,
        pressureHpa = orientationSnapshot.pressureHpa,
        hasBarometer = orientationSnapshot.hasBarometer || sensorManager.hasBarometer,
        ambientLux = orientationSnapshot.ambientLux,
        hasLightSensor = orientationSnapshot.hasLightSensor || sensorManager.hasLightSensor,
        cardinalDirection = OrientationMath.azimuthToCardinal(displayAzimuth),
        accuracy = orientationSnapshot.accuracy,
        location = locationInfo,
        effectiveNorthMode = effectiveMode,
        waitingForGpsForTrueNorth = waitingForGps,
        hasSensorSupport = sensorManager.hasSensorSupport,
        detectedCameraFovDeg = detectedCameraFovDeg,
        lockedTarget = lockedTarget
    )

    // #8 Auto Night-Vision Red via Ambient Light Lux Sensor (with hysteresis + 2.2s stability debounce)
    LaunchedEffect(
        settings.autoNightVisionLuxEnabled,
        settings.luxNightThreshold,
        settings.uiVisualMode,
        orientationSnapshot.ambientLux
    ) {
        if (!settings.autoNightVisionLuxEnabled) return@LaunchedEffect
        val lux = orientationSnapshot.ambientLux ?: return@LaunchedEffect
        val currentlyNight = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED
        val action = com.arballcompass.geo.V230ProMath.evaluateAutoNightMode(
            ambientLux = lux,
            currentlyNightRed = currentlyNight,
            darkThresholdLux = settings.luxNightThreshold,
            brightThresholdLux = settings.luxNightThreshold + 22f
        )
        if (action == com.arballcompass.geo.V230ProMath.LuxNightAction.KEEP_CURRENT) return@LaunchedEffect
        delay(2200L)
        val latestLux = orientationSnapshot.ambientLux ?: return@LaunchedEffect
        val confirmed = com.arballcompass.geo.V230ProMath.evaluateAutoNightMode(
            ambientLux = latestLux,
            currentlyNightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED,
            darkThresholdLux = settings.luxNightThreshold,
            brightThresholdLux = settings.luxNightThreshold + 22f
        )
        when (confirmed) {
            com.arballcompass.geo.V230ProMath.LuxNightAction.SWITCH_TO_NIGHT_RED -> {
                updateSettings(settings.copy(uiVisualMode = UiVisualMode.NIGHT_VISION_RED))
                statusMessage = AppStrings.pick(settings.appLanguage, "Auto Night-Vision Red (${latestLux.roundToInt()} lx)", "وضع ليلي تلقائي (${latestLux.roundToInt()} lx)")
            }
            com.arballcompass.geo.V230ProMath.LuxNightAction.SWITCH_TO_LIGHT_WHITE -> {
                updateSettings(settings.copy(uiVisualMode = UiVisualMode.LIGHT_WHITE))
                statusMessage = AppStrings.pick(settings.appLanguage, "Auto Daylight Light Mode (${latestLux.roundToInt()} lx)", "وضع نهاري تلقائي (${latestLux.roundToInt()} lx)")
            }
            com.arballcompass.geo.V230ProMath.LuxNightAction.KEEP_CURRENT -> Unit
        }
    }

    // #3 Eyes-Free Haptic Steering toward highest-priority active navigation target
    val hapticSteerTargetBearing: Pair<String, Float>? = remember(
        settings.hapticSteeringEnabled,
        courseLockTrueAzimuthDeg,
        visibleCityMarkers
    ) {
        if (!settings.hapticSteeringEnabled) return@remember null
        courseLockTrueAzimuthDeg?.let {
            return@remember AppStrings.pick(settings.appLanguage, "Course", "المسار") to it
        }
        val priority = visibleCityMarkers.firstOrNull { it.kind == MarkerKind.ACTIVE_ROUTE_STOP }
            ?: visibleCityMarkers.firstOrNull { it.kind == MarkerKind.TRACKED_CITY }
            ?: visibleCityMarkers.firstOrNull { it.kind == MarkerKind.CUSTOM_WAYPOINT }
            ?: visibleCityMarkers.firstOrNull { it.kind == MarkerKind.QIBLA }
        priority?.let { it.city.displayName(settings.cityNameLanguage) to it.trueBearingDeg }
    }

    LaunchedEffect(settings.hapticSteeringEnabled, hapticSteerTargetBearing, trueAzimuth) {
        if (!settings.hapticSteeringEnabled || hapticSteerTargetBearing == null) {
            hapticSteeringEngine.reset()
            hapticSteeringSummary = if (settings.hapticSteeringEnabled) {
                AppStrings.pick(settings.appLanguage, "Steer: pick a target", "اختر هدفاً للتوجيه")
            } else null
            return@LaunchedEffect
        }
        val (targetName, targetAz) = hapticSteerTargetBearing
        val cmd = com.arballcompass.geo.V230ProMath.computeSteeringCommand(
            currentAzimuthDeg = trueAzimuth,
            targetAzimuthDeg = targetAz
        )
        val arrow = when (cmd.direction) {
            com.arballcompass.geo.V230ProMath.SteeringDirection.ON_COURSE -> "✓"
            com.arballcompass.geo.V230ProMath.SteeringDirection.TURN_LEFT -> "← ${cmd.absDeltaDeg.roundToInt()}°"
            com.arballcompass.geo.V230ProMath.SteeringDirection.TURN_RIGHT -> "→ ${cmd.absDeltaDeg.roundToInt()}°"
        }
        hapticSteeringSummary = "$targetName $arrow"
        hapticSteeringEngine.update(cmd)
    }

    // Cleanup VoiceNoteRecorder & VoiceNotePlayer on dispose (#9)
    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            voicePlayer.stop()
        }
    }

    fun applyMediaPathToTarget(targetKey: String, photoPath: String? = null, audioPath: String? = null) {
        if (targetKey.startsWith("log:")) {
            val id = targetKey.removePrefix("log:")
            val updated = settings.fieldLogEntries.map { e ->
                if (e.id == id) {
                    if (photoPath != null && e.photoPath != photoPath) com.arballcompass.data.MediaAttachmentManager.deleteFileSafe(e.photoPath)
                    if (audioPath != null && e.audioPath != audioPath) com.arballcompass.data.MediaAttachmentManager.deleteFileSafe(e.audioPath)
                    e.copy(
                        photoPath = photoPath ?: e.photoPath,
                        audioPath = audioPath ?: e.audioPath
                    )
                } else e
            }
            updateSettings(settings.copy(fieldLogEntries = updated))
        } else if (targetKey.startsWith("wp:")) {
            val id = targetKey.removePrefix("wp:")
            val updated = settings.customWaypoints.map { w ->
                if (w.id == id) {
                    if (photoPath != null && w.photoPath != photoPath) com.arballcompass.data.MediaAttachmentManager.deleteFileSafe(w.photoPath)
                    if (audioPath != null && w.audioPath != audioPath) com.arballcompass.data.MediaAttachmentManager.deleteFileSafe(w.audioPath)
                    w.copy(
                        photoPath = photoPath ?: w.photoPath,
                        audioPath = audioPath ?: w.audioPath
                    )
                } else w
            }
            updateSettings(settings.copy(customWaypoints = updated))
        }
    }

    fun startVoiceNoteFor(targetKey: String) {
        voicePlayer.stop { playingAudioPath = null }
        val res = voiceRecorder.start(prefix = targetKey.replace(":", "_"))
        if (res.isSuccess) {
            recordingTargetId = targetKey
            statusMessage = AppStrings.pick(settings.appLanguage, "Recording voice note...", "جارٍ تسجيل ملاحظة صوتية...")
        } else {
            recordingTargetId = null
            statusMessage = AppStrings.pick(settings.appLanguage, "Could not start audio recorder", "تعذّر بدء تسجيل الصوت")
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingAudioTargetId
        pendingAudioTargetId = null
        if (granted && pending != null) {
            startVoiceNoteFor(pending)
        } else if (!granted) {
            statusMessage = AppStrings.pick(settings.appLanguage, "Microphone permission required for voice notes", "يلزم إذن الميكروفون لتسجيل الملاحظات الصوتية")
        }
    }

    fun toggleVoiceRecordingFor(targetKey: String) {
        if (recordingTargetId == targetKey) {
            val savedPath = voiceRecorder.stopAndSave()
            recordingTargetId = null
            if (savedPath != null) {
                applyMediaPathToTarget(targetKey, audioPath = savedPath)
                statusMessage = AppStrings.pick(settings.appLanguage, "Voice note saved", "تم حفظ الملاحظة الصوتية")
            }
            return
        }
        if (recordingTargetId != null) {
            voiceRecorder.stopAndDiscard()
            recordingTargetId = null
        }
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            startVoiceNoteFor(targetKey)
        } else {
            pendingAudioTargetId = targetKey
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun attachSnapshotToTarget(targetKey: String) {
        statusMessage = AppStrings.pick(settings.appLanguage, "Capturing snapshot attachment...", "جارٍ التقاط صورة مرفقة...")
        sphereRenderer.requestFrameCapture { rawBitmap ->
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    val p = com.arballcompass.data.MediaAttachmentManager.saveAttachmentBitmap(context, rawBitmap, targetKey.replace(":", "_"))
                    rawBitmap.recycle()
                    p
                }
                if (savedPath != null) {
                    applyMediaPathToTarget(targetKey, photoPath = savedPath)
                    statusMessage = AppStrings.pick(settings.appLanguage, "Snapshot attached", "تم إرفاق الصورة بنجاح")
                }
            }
        }
    }

    fun captureGhostReference() {
        val snapAz = trueAzimuth
        val snapPitch = adjustedPitchDeg
        val snapZoom = zoomRatio
        val snapLat = locationInfo.latitude
        val snapLon = locationInfo.longitude
        val refId = UUID.randomUUID().toString()
        val refName = "Ghost #${settings.ghostReferences.size + 1}"
        statusMessage = AppStrings.pick(settings.appLanguage, "Saving Ghost Reference...", "جارٍ حفظ مرجع الشبح...")
        sphereRenderer.requestFrameCapture { rawBitmap ->
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    val p = com.arballcompass.data.MediaAttachmentManager.saveGhostBitmap(context, rawBitmap, refId)
                    rawBitmap.recycle()
                    p
                }
                if (savedPath != null) {
                    val ref = com.arballcompass.model.GhostReference(
                        id = refId,
                        name = refName,
                        filePath = savedPath,
                        azimuthDeg = snapAz,
                        pitchDeg = snapPitch,
                        zoomRatio = snapZoom,
                        latitude = snapLat,
                        longitude = snapLon
                    )
                    updateSettings(settings.copy(ghostReferences = settings.ghostReferences + ref))
                    activeGhostRef = ref
                    statusMessage = AppStrings.pick(settings.appLanguage, "Ghost Ref saved (${snapAz.roundToInt()}°)", "تم حفظ المرجع (${snapAz.roundToInt()}°)")
                }
            }
        }
    }

    fun buildActivePhotoTargetLabel(): String? {
        val priority = visibleCityMarkers.firstOrNull { it.kind == MarkerKind.ACTIVE_ROUTE_STOP }
            ?: visibleCityMarkers.firstOrNull { it.kind == MarkerKind.TRACKED_CITY }
            ?: visibleCityMarkers.firstOrNull { it.isTrackedTarget }
            ?: visibleCityMarkers.minByOrNull { it.distanceKm }
            ?: return null
        val name = if (priority.kind == MarkerKind.QIBLA) "Qibla (Makkah)" else priority.city.name
        val dist = GeoMath.formatDistance(priority.distanceKm, settings.distanceUnit)
        val brg = GeoMath.formatHeading(priority.trueBearingDeg, settings.angleUnit)
        val prefix = if (priority.isTrackedTarget) "TARGET" else "NEAR"
        return "$prefix: $name • $dist ($brg)"
    }

    fun captureArPhoto() {
        statusMessage = AppStrings.pick(settings.appLanguage, "Capturing AR Snapshot...", "جارٍ التقاط صورة AR...")
        val snapshotState = uiState
        val snapshotSettings = settings
        val snapshotStrokes = doodleStrokes
        val snapshotZoom = zoomRatio
        val targetSummary = buildActivePhotoTargetLabel()
        sphereRenderer.requestFrameCapture { rawBitmap ->
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val saved = ArPhotoSaver.saveWithTelemetryWatermark(
                        context = context,
                        rawGlBitmap = rawBitmap,
                        uiState = snapshotState,
                        settings = snapshotSettings,
                        activeTargetLabel = targetSummary,
                        doodleStrokes = snapshotStrokes,
                        zoomRatio = snapshotZoom
                    )
                    rawBitmap.recycle()
                    saved
                }
                statusMessage = if (result.isSuccess) {
                    AppStrings.pick(snapshotSettings.appLanguage, "AR Photo saved to Gallery", "تم حفظ صورة AR في المعرض")
                } else {
                    AppStrings.pick(snapshotSettings.appLanguage, "Snapshot failed — please try again", "تعذّر حفظ الصورة — حاول مجدداً")
                }
            }
        }
    }

    fun buildAlternateQrTargets(): List<ShareableLocationTarget> {
        val list = mutableListOf<ShareableLocationTarget>()
        if (locationInfo.hasFix) {
            list.add(
                ShareableLocationTarget(
                    title = AppStrings.pick(settings.appLanguage, "My Current Location", "موقعي الحالي"),
                    latitude = locationInfo.latitude,
                    longitude = locationInfo.longitude
                )
            )
        }
        settings.trackedCities.forEach { c ->
            list.add(
                ShareableLocationTarget(
                    title = c.displayName(settings.cityNameLanguage),
                    latitude = c.latitude,
                    longitude = c.longitude
                )
            )
        }
        settings.customWaypoints.forEach { wp ->
            list.add(
                ShareableLocationTarget(
                    title = wp.name,
                    latitude = wp.latitude,
                    longitude = wp.longitude
                )
            )
        }
        return list
    }

    fun addStopToRoute(stop: RouteStop) {
        val updated = settings.routeStops + stop
        updateSettings(settings.copy(routeStops = updated))
        statusMessage = AppStrings.pick(
            settings.appLanguage,
            "Added to route (${updated.size} stops): ${stop.displayName(settings.cityNameLanguage)}",
            "تمت الإضافة للمسار (${updated.size} محطات): ${stop.displayName(settings.cityNameLanguage)}"
        )
    }

    fun buildQuickDockV160(): QuickDockV160Controller = QuickDockV160Controller(
        sosFlashEnabled = sosFlashEnabled,
        manualFlat2DEnabled = manualFlat2DEnabled,
        showLayersPanel = showLayersPanel,
        showTriangulatePanel = showTriangulatePanel,
        showAnglePanel = showAnglePanel,
        showParkedCarPanel = showParkedCarPanel,
        showTripStatsPanel = showTripStatsPanel,
        showBallStylePanel = showBallStylePanel,
        showBarometerPanel = showBarometerPanel,
        showStadiaPanel = showStadiaPanel,
        showProfilesPanel = showProfilesPanel,
        showMoreSheet = showMoreDockSheet,
        pressureHistory = pressureHistory,
        stadiaSpanFraction = stadiaSpanFraction,
        triStation1 = triStation1,
        triOutcome = triOutcome,
        anglePointA = anglePointA,
        angleRefDistMeters = angleRefDistMeters,
        tripStats = tripStats,
        tripNowMs = tripClockNowMs,
        onToggleTriangulate = {
            val next = !showTriangulatePanel
            closeAllDockPanels()
            showTriangulatePanel = next
        },
        onCopyGps = {
            val text = DockToolsMath.formatClipboardGpsText(uiState, settings)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("AR Ball Compass Location", text))
            statusMessage = AppStrings.pick(
                settings.appLanguage,
                "Coordinates & Maps link copied",
                "تم نسخ الإحداثيات ورابط الخريطة"
            )
        },
        onToggleSosFlash = {
            sosFlashEnabled = !sosFlashEnabled
            if (sosFlashEnabled) torchEnabled = false
            statusMessage = if (sosFlashEnabled) {
                AppStrings.pick(settings.appLanguage, "SOS Morse strobe ON", "وميض الطوارئ SOS يعمل")
            } else {
                AppStrings.pick(settings.appLanguage, "SOS strobe OFF", "تم إيقاف SOS")
            }
        },
        onCycleOrClearTarget = {
            val list = settings.trackedCities
            when {
                list.isEmpty() -> {
                    statusMessage = AppStrings.pick(settings.appLanguage, "No active red-line target", "لا يوجد هدف محدد حالياً")
                }
                list.size == 1 -> {
                    updateSettings(settings.copy(trackedCities = emptyList()))
                    statusMessage = AppStrings.pick(settings.appLanguage, "Red line target cleared", "تم مسح الهدف والخط الأحمر")
                }
                else -> {
                    val rotated = list.drop(1) + list.first()
                    updateSettings(settings.copy(trackedCities = rotated))
                    val activeName = rotated.first().displayName(settings.cityNameLanguage)
                    statusMessage = AppStrings.pick(settings.appLanguage, "Active target: $activeName", "الهدف النشط: $activeName")
                }
            }
        },
        onToggleLayersPanel = {
            val next = !showLayersPanel
            closeAllDockPanels()
            showLayersPanel = next
        },
        onToggleNightVision = {
            val nextMode = if (settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED) {
                UiVisualMode.LIGHT_WHITE
            } else {
                UiVisualMode.NIGHT_VISION_RED
            }
            updateSettings(settings.copy(uiVisualMode = nextMode))
            statusMessage = if (nextMode == UiVisualMode.NIGHT_VISION_RED) {
                AppStrings.pick(settings.appLanguage, "Night-Vision Red ON", "وضع الرؤية الليلية مفعل")
            } else {
                AppStrings.pick(settings.appLanguage, "Light / White mode", "الوضع الفاتح مفعل")
            }
        },
        onToggleCityLang = {
            showDockCityLangPicker = true
        },
        onCycleHudReticle = {
            val styles = ReticleStyle.entries
            if (!settings.showAviationTape) {
                updateSettings(settings.copy(showAviationTape = true))
                statusMessage = AppStrings.pick(settings.appLanguage, "Aviation HUD Tape ON", "شريط الطيران مفعل")
            } else {
                val nextIdx = styles.indexOf(settings.reticleStyle) + 1
                if (nextIdx < styles.size) {
                    val nextStyle = styles[nextIdx]
                    updateSettings(settings.copy(reticleStyle = nextStyle))
                    statusMessage = "Reticle: ${nextStyle.displayName}"
                } else {
                    updateSettings(settings.copy(showAviationTape = false, reticleStyle = ReticleStyle.STANDARD))
                    statusMessage = AppStrings.pick(settings.appLanguage, "Aviation HUD Tape OFF", "تم إخفاء شريط الطيران")
                }
            }
        },
        onCycleCamEco = {
            when {
                settings.arCameraEnabled && !settings.ecoMode30Fps -> {
                    updateSettings(settings.copy(ecoMode30Fps = true))
                    statusMessage = AppStrings.pick(settings.appLanguage, "Eco Mode 30fps ON", "وضع توفير البطارية 30fps")
                }
                settings.arCameraEnabled && settings.ecoMode30Fps -> {
                    torchEnabled = false
                    sosFlashEnabled = false
                    updateSettings(settings.copy(arCameraEnabled = false, ecoMode30Fps = true))
                    statusMessage = AppStrings.pick(settings.appLanguage, "Camera OFF (Sphere Only)", "إيقاف الكاميرا (كرة البوصلة فقط)")
                }
                else -> {
                    updateSettings(settings.copy(arCameraEnabled = true, ecoMode30Fps = false))
                    statusMessage = AppStrings.pick(settings.appLanguage, "AR Camera 60fps ON", "كاميرا AR 60fps")
                }
            }
        },
        onToggleAnglePanel = {
            val next = !showAnglePanel
            closeAllDockPanels()
            showAnglePanel = next
        },
        onTapParkHome = {
            val existing = settings.parkedCarLocation
            if (existing == null) {
                if (locationInfo.hasFix) {
                    val spot = CityLocation(
                        name = "Parked Car",
                        country = "Parked",
                        latitude = locationInfo.latitude,
                        longitude = locationInfo.longitude,
                        arabicName = "موقع السيارة"
                    )
                    updateSettings(settings.copy(parkedCarLocation = spot))
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "Parked Car spot saved! Tap again to navigate back",
                        "تم حفظ موقع السيارة! اضغط مجدداً للعودة بالخط الأحمر"
                    )
                } else {
                    statusMessage = AppStrings.pick(settings.appLanguage, "Waiting for GPS fix to save spot", "بانتظار إشارة GPS لحفظ الموقع")
                }
            } else {
                val next = !showParkedCarPanel
                closeAllDockPanels()
                showParkedCarPanel = next
            }
        },
        onToggleFlat2D = {
            manualFlat2DEnabled = !manualFlat2DEnabled
            flatCompassDismissedUntilTiltedUp = false
        },
        onToggleTripStatsPanel = {
            val next = !showTripStatsPanel
            closeAllDockPanels()
            showTripStatsPanel = next
            if (next) tripClockNowMs = System.currentTimeMillis()
        },
        onToggleBallStylePanel = {
            val next = !showBallStylePanel
            closeAllDockPanels()
            showBallStylePanel = next
        },
        onToggleBarometerPanel = {
            val next = !showBarometerPanel
            closeAllDockPanels()
            showBarometerPanel = next
        },
        onToggleStadiaPanel = {
            val next = !showStadiaPanel
            closeAllDockPanels()
            showStadiaPanel = next
        },
        onToggleProfilesPanel = {
            val next = !showProfilesPanel
            closeAllDockPanels()
            showProfilesPanel = next
        },
        onOpenPanorama360 = {
            closeAllDockPanels()
            showPanorama360Dialog = true
        },
        onOpenRadarScope = {
            closeAllDockPanels()
            showRadarScopeDialog = true
        },
        onOpenCoordsHub = {
            closeAllDockPanels()
            showCoordsHubDialog = true
        },
        onOpenTargetsBoard = {
            closeAllDockPanels()
            showTargetsBoardDialog = true
        },
        onOpenBezelCompass = {
            closeAllDockPanels()
            showBezelCompassDialog = true
        },
        onOpenElevSpeedGraph = {
            closeAllDockPanels()
            showElevSpeedGraphDialog = true
        },
        onOpenPeaksSkyline = {
            closeAllDockPanels()
            showPeaksSkylineDialog = true
        },
        activeProximityHit = activeProximityHit,
        onDismissProximityHit = { activeProximityHit = null },
        onOpenProjection = {
            closeAllDockPanels()
            showProjectionDialog = true
        },
        onOpenFieldLog = {
            closeAllDockPanels()
            showFieldLogDialog = true
        },
        onToggleAimLoupe = {
            updateSettings(settings.copy(showAimLoupe = !settings.showAimLoupe))
        },
        onToggleProximityAlert = {
            val next = !settings.proximityAlertEnabled
            updateSettings(settings.copy(proximityAlertEnabled = next))
            if (!next) {
                activeProximityHit = null
                alertedProximityIds = emptySet()
            }
            statusMessage = if (next) {
                AppStrings.pick(settings.appLanguage, "Proximity Alert ON (${settings.proximityAlertRadiusMeters}m)", "تنبيه الاقتراب مفعّل (${settings.proximityAlertRadiusMeters}م)")
            } else {
                AppStrings.pick(settings.appLanguage, "Proximity Alert OFF", "تم إيقاف تنبيه الاقتراب")
            }
        },
        onEnterCleanHud = {
            closeAllDockPanels()
            cleanHudMode = true
        },
        showGhostPanel = showGhostPanel,
        activeGhost = activeGhostRef,
        ghostOpacity = ghostOpacity,
        hapticSteeringSummary = hapticSteeringSummary,
        onToggleHapticSteering = {
            val next = !settings.hapticSteeringEnabled
            updateSettings(settings.copy(hapticSteeringEnabled = next))
            statusMessage = if (next) {
                AppStrings.pick(settings.appLanguage, "Eyes-Free Haptic Steering ON (1=Left, 2=Right)", "التوجيه بالاهتزاز مفعّل (1=يسار، 2=يمين)")
            } else {
                AppStrings.pick(settings.appLanguage, "Eyes-Free Haptic Steering OFF", "تم إيقاف التوجيه بالاهتزاز")
            }
        },
        onToggleGhostPanel = {
            val next = !showGhostPanel
            closeAllDockPanels()
            showGhostPanel = next
            if (!next) activeGhostRef = null
        },
        onGhostOpacityChanged = { ghostOpacity = it },
        onCaptureGhostReference = { captureGhostReference() },
        onSelectGhostReference = { activeGhostRef = it },
        onDeleteGhostReference = { delId ->
            val removed = settings.ghostReferences.firstOrNull { it.id == delId }
            com.arballcompass.data.MediaAttachmentManager.deleteFileSafe(removed?.filePath)
            if (activeGhostRef?.id == delId) activeGhostRef = null
            updateSettings(settings.copy(ghostReferences = settings.ghostReferences.filterNot { it.id == delId }))
        },
        onToggleLuxAutoNight = {
            val next = !settings.autoNightVisionLuxEnabled
            updateSettings(settings.copy(autoNightVisionLuxEnabled = next))
            statusMessage = if (next) {
                AppStrings.pick(settings.appLanguage, "Auto Night-Vision Red (Lux) ON", "التبديل الليلي التلقائي عبر حساس الضوء مفعّل")
            } else {
                AppStrings.pick(settings.appLanguage, "Auto Night-Vision Red OFF", "تم إيقاف التبديل الليلي التلقائي")
            }
        },
        onOpenP2pCalc = {
            closeAllDockPanels()
            showP2pCalcDialog = true
        },
        doodleModeActive = doodleModeActive,
        doodleStrokeCount = doodleStrokes.size,
        onToggleDoodleMode = {
            closeAllDockPanels()
            doodleModeActive = !doodleModeActive
            if (doodleModeActive) {
                statusMessage = AppStrings.pick(
                    settings.appLanguage,
                    "AR Doodle ON — draw directly on camera objects!",
                    "رسم AR مفعّل — ارسم مباشرة على الأجسام في الكاميرا!"
                )
            }
        },
        onSelectCustomProfile = { cp ->
            updateSettings(com.arballcompass.geo.V200ProMath.applyCustomProfile(settings, cp))
            statusMessage = cp.name
            showProfilesPanel = false
        },
        onSaveCustomProfile = { name ->
            val cp = com.arballcompass.geo.V200ProMath.captureCustomProfile(name, settings)
            updateSettings(
                settings.copy(
                    activeProfile = null,
                    activeCustomProfileId = cp.id,
                    customProfiles = settings.customProfiles + cp
                )
            )
            statusMessage = AppStrings.pick(settings.appLanguage, "Saved profile: ${cp.name}", "تم حفظ البروفيل: ${cp.name}")
        },
        onDeleteCustomProfile = { id ->
            updateSettings(
                settings.copy(
                    activeCustomProfileId = if (settings.activeCustomProfileId == id) null else settings.activeCustomProfileId,
                    customProfiles = settings.customProfiles.filterNot { it.id == id }
                )
            )
        },
        onStadiaSpanChanged = { frac -> stadiaSpanFraction = frac },
        onSelectProfile = { profile ->
            if (profile == null) {
                updateSettings(com.arballcompass.geo.V180ProMath.clearProfile(settings))
                statusMessage = AppStrings.pick(settings.appLanguage, "Smart Profiles: Off", "الأوضاع الذكية: إيقاف")
            } else {
                updateSettings(com.arballcompass.geo.V180ProMath.applyProfile(settings, profile))
                statusMessage = AppStrings.pick(settings.appLanguage, profile.displayName, profile.arabicName)
            }
            showProfilesPanel = false
        },
        onUpdateBaroQnh = { qnh ->
            updateSettings(settings.copy(baroSeaLevelQnhHpa = qnh))
        },
        onSyncBaroQnhToGps = {
            val p = uiState.pressureHpa
            if (p != null && locationInfo.hasFix) {
                val newQnh = com.arballcompass.geo.V180ProMath.calibrateSeaLevelQnh(
                    measuredPressureHpa = p.toDouble(),
                    knownAltitudeMeters = locationInfo.altitudeMeters
                ).toFloat()
                updateSettings(settings.copy(baroSeaLevelQnhHpa = newQnh))
                statusMessage = String.format(Locale.US, "QNH synced: %.1f hPa", newQnh)
            }
        },
        onToggleMoreSheet = { open -> showMoreDockSheet = open },
        onTogglePinTool = { tool ->
            val cur = settings.pinnedQuickTools.toMutableSet()
            if (tool in cur) {
                if (cur.size > 1) cur.remove(tool)
            } else {
                cur.add(tool)
            }
            updateSettings(settings.copy(pinnedQuickTools = cur))
        },
        onToggleCompactDock = {
            updateSettings(settings.copy(compactDockWithMore = !settings.compactDockWithMore))
        },
        onSettingsChanged = { updateSettings(it) },
        onSightTriPos1 = {
            if (locationInfo.hasFix) {
                triStation1 = DockToolsMath.TriangulationStation(
                    latitude = locationInfo.latitude,
                    longitude = locationInfo.longitude,
                    altitudeMeters = locationInfo.altitudeMeters,
                    accuracyMeters = locationInfo.horizontalAccuracyMeters,
                    trueBearingDeg = uiState.trueAzimuthDeg.toDouble(),
                    pitchDeg = uiState.pitchDeg.toDouble()
                )
                triOutcome = null
                statusMessage = AppStrings.pick(settings.appLanguage, "Pos 1 locked — move sideways & sight Pos 2", "تم حفظ الموقع 1 — تحرك جانبياً وارصد الموقع 2")
            }
        },
        onSightTriPos2 = {
            val s1 = triStation1 ?: return@QuickDockV160Controller
            if (locationInfo.hasFix) {
                val s2 = DockToolsMath.TriangulationStation(
                    latitude = locationInfo.latitude,
                    longitude = locationInfo.longitude,
                    altitudeMeters = locationInfo.altitudeMeters,
                    accuracyMeters = locationInfo.horizontalAccuracyMeters,
                    trueBearingDeg = uiState.trueAzimuthDeg.toDouble(),
                    pitchDeg = uiState.pitchDeg.toDouble()
                )
                triOutcome = DockToolsMath.computeTriangulation(s1, s2)
            }
        },
        onTrackAndSaveTri = { res ->
            val targetName = "Triangulated Target"
            val targetCity = CityLocation(
                name = targetName,
                country = "Triangulated",
                latitude = res.targetLatitude,
                longitude = res.targetLongitude,
                arabicName = "هدف مثبّت بالتثليث"
            )
            val wp = CustomWaypoint(
                id = UUID.randomUUID().toString(),
                name = targetName,
                latitude = res.targetLatitude,
                longitude = res.targetLongitude,
                altitudeMeters = res.estimatedAltitudeMeters,
                category = WaypointCategory.TRAVEL
            )
            val dedupedTracked = settings.trackedCities.filterNot { it.name == targetName }
            updateSettings(
                settings.copy(
                    trackedCities = listOf(targetCity) + dedupedTracked,
                    customWaypoints = settings.customWaypoints + wp
                )
            )
            showTriangulatePanel = false
            statusMessage = AppStrings.pick(settings.appLanguage, "Target saved & red line active!", "تم حفظ الهدف وتفعيل الخط الأحمر!")
        },
        onResetTri = {
            triStation1 = null
            triOutcome = null
        },
        onSetAngleA = {
            anglePointA = uiState.trueAzimuthDeg.toDouble() to uiState.pitchDeg.toDouble()
        },
        onClearAngleA = {
            anglePointA = null
        },
        onSelectAngleRefDist = { d -> angleRefDistMeters = d },
        onTrackParkedCar = {
            val car = settings.parkedCarLocation ?: return@QuickDockV160Controller
            val deduped = settings.trackedCities.filterNot { it.name == car.name }
            updateSettings(settings.copy(trackedCities = listOf(car) + deduped))
            showParkedCarPanel = false
            statusMessage = AppStrings.pick(settings.appLanguage, "Red line guiding back to Parked Car", "الخط الأحمر يوجّهك لموقع السيارة")
        },
        onUpdateParkedCar = {
            if (locationInfo.hasFix) {
                val updatedSpot = CityLocation(
                    name = "Parked Car",
                    country = "Parked",
                    latitude = locationInfo.latitude,
                    longitude = locationInfo.longitude,
                    arabicName = "موقع السيارة"
                )
                updateSettings(settings.copy(parkedCarLocation = updatedSpot))
                statusMessage = AppStrings.pick(settings.appLanguage, "Parked Car spot updated", "تم تحديث موقع السيارة")
            }
        },
        onClearParkedCar = {
            val filtered = settings.trackedCities.filterNot { it.name == "Parked Car" }
            updateSettings(settings.copy(parkedCarLocation = null, trackedCities = filtered))
            showParkedCarPanel = false
            statusMessage = AppStrings.pick(settings.appLanguage, "Parked Car spot cleared", "تم حذف موقع السيارة")
        },
        onResetTripStats = {
            tripStats = DockToolsMath.TripStatsState(startTimeMs = System.currentTimeMillis())
            tripClockNowMs = System.currentTimeMillis()
            statusMessage = AppStrings.pick(settings.appLanguage, "Trip stats reset", "تم تصفير إحصائيات الرحلة")
        },
        onCloseActivePanel = { closeAllDockPanels() }
    )

    ArBallCompassTheme(
        sphereTheme = settings.sphereTheme,
        visualMode = settings.uiVisualMode,
        expressiveConfig = com.arballcompass.ui.theme.M3ExpressiveConfig.fromSettings(settings)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (nightRed) NightRedSurface else Color(0xFFF8FAFC))
                // Pinch-to-Zoom ONLY (no drag/pan of the 3D sphere!)
                .pointerInput(isLiveCameraActive, cameraCapabilities.maxZoomRatio) {
                    detectTransformGestures { _, _, zoomChange, _ ->
                        if (isLiveCameraActive && abs(zoomChange - 1f) > 0.005f) {
                            val maxZ = cameraCapabilities.maxZoomRatio.coerceIn(1f, 4f)
                            zoomRatio = (zoomRatio * zoomChange).coerceIn(1f, maxZ)
                        }
                    }
                }
                // Single-tap 3D Marker Info Card + Double-tap Clean HUD Cinema Mode
                .pointerInput(visibleCityMarkers) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val hit = sphereRenderer.findTappedMarker(
                                tapX = tapOffset.x,
                                tapY = tapOffset.y,
                                markers = visibleCityMarkers
                            )
                            tappedMarker = hit
                            if (hit != null && settings.hapticLockEnabled) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        },
                        onDoubleTap = {
                            cleanHudMode = !cleanHudMode
                            if (settings.hapticLockEnabled) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    )
                }
        ) {
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize()
            )

            // #6 AR Ghost Photo Alignment Semi-Transparent Overlay
            activeGhostRef?.let { ghost ->
                GhostPhotoViewportOverlay(
                    activeGhost = ghost,
                    opacity = ghostOpacity,
                    currentAzimuthDeg = trueAzimuth,
                    currentPitchDeg = adjustedPitchDeg,
                    currentZoom = zoomRatio,
                    nightRed = nightRed,
                    appLang = settings.appLanguage
                )
            }

            CompassHudOverlay(
                uiState = uiState,
                settings = settings,
                visibleMarkers = visibleCityMarkers,
                celestialSnapshot = celestialSnapshot,
                hasCameraPermission = hasCameraPermission,
                hasLocationPermission = hasLocationPermission,
                cameraCapabilities = cameraCapabilities,
                zoomRatio = zoomRatio,
                torchEnabled = torchEnabled,
                showExposureBar = showExposureBar,
                exposureIndex = exposureIndex,
                lockedBearingA = lockedBearingA,
                lockedBearingB = lockedBearingB,
                courseLockDisplayAzimuthDeg = courseLockDisplayAzimuthDeg,
                courseLockTrueAzimuthDeg = courseLockTrueAzimuthDeg,
                courseDriftState = courseDriftState,
                opticalAlignTarget = opticalAlignTarget,
                rawTrueAzimuthDeg = rawTrueAzimuth,
                rawPitchDeg = orientationSnapshot.pitchDeg,
                isFrozen = isFrozen,
                routeProgress = routeProgress,
                activeEtaText = activeEtaText,
                isBacktrackRecording = isBacktrackRecording,
                backtrackDistanceKm = backtrackDistanceKm,
                cleanHudMode = cleanHudMode,
                tappedMarker = tappedMarker,
                statusMessage = statusMessage,
                onToggleNorthMode = {
                    val nextMode = if (settings.northMode == NorthMode.TRUE_NORTH) {
                        NorthMode.MAGNETIC_NORTH
                    } else {
                        NorthMode.TRUE_NORTH
                    }
                    updateSettings(settings.copy(northMode = nextMode))
                },
                onToggleHighContrast = {
                    val next = !settings.highContrastMode
                    updateSettings(settings.copy(highContrastMode = next))
                    statusMessage = if (next) {
                        AppStrings.pick(settings.appLanguage, "High Contrast ON (Bold Lines & Fonts)", "تم تفعيل التباين العالي (خطوط ونصوص أوضح)")
                    } else {
                        AppStrings.pick(settings.appLanguage, "High Contrast OFF", "تم إيقاف التباين العالي")
                    }
                },
                onToggleFreeze = {
                    val nextFrozen = !isFrozen
                    if (nextFrozen) {
                        frozenOrientation = liveOrientationSnapshot
                        isFrozen = true
                        statusMessage = AppStrings.pick(settings.appLanguage, "AR View Frozen — tap pills to inspect", "تم تجميد الشاشة — يمكنك النقر على المدن للمعاينة")
                    } else {
                        isFrozen = false
                        frozenOrientation = null
                        statusMessage = AppStrings.pick(settings.appLanguage, "Live AR resumed", "تم استئناف البث المباشر")
                    }
                },
                onOpenQuickSearch = { showQuickSearchDialog = true },
                onOpenMapPicker = { showMapPickerDialog = true },
                onOpenQrScanner = {
                    if (!hasCameraPermission) {
                        requestAllPermissions()
                    } else {
                        if (!settings.arCameraEnabled) {
                            updateSettings(settings.copy(arCameraEnabled = true))
                        }
                        if (isFrozen) {
                            isFrozen = false
                            frozenOrientation = null
                        }
                        qrScanningActive = true
                    }
                },
                onOpenRoutePlanner = { showRoutePlannerDialog = true },
                onPrevRouteStop = {
                    if (settings.activeRouteStopIndex > 0) {
                        updateSettings(settings.copy(activeRouteStopIndex = settings.activeRouteStopIndex - 1))
                    }
                },
                onNextRouteStop = {
                    if (settings.activeRouteStopIndex < settings.routeStops.lastIndex) {
                        updateSettings(settings.copy(activeRouteStopIndex = settings.activeRouteStopIndex + 1))
                    }
                },
                onCycleAudioGuidance = {
                    val nextMode = settings.audioGuidanceMode.next()
                    updateSettings(settings.copy(audioGuidanceMode = nextMode))
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "Audio Guidance: ${nextMode.displayName}",
                        "التوجيه الصوتي: ${nextMode.arabicName}"
                    )
                },
                onAddMarkerToRoute = { marker ->
                    addStopToRoute(
                        RouteStop(
                            id = UUID.randomUUID().toString(),
                            name = marker.city.name,
                            latitude = marker.city.latitude,
                            longitude = marker.city.longitude,
                            arabicName = marker.city.arabicName
                        )
                    )
                    tappedMarker = null
                },
                onToggleCourseLock = {
                    if (courseLockDisplayAzimuthDeg == null) {
                        courseLockDisplayAzimuthDeg = displayAzimuth
                        courseLockTrueAzimuthDeg = trueAzimuth
                        val hStr = GeoMath.formatHeading(displayAzimuth, settings.angleUnit)
                        statusMessage = AppStrings.pick(
                            settings.appLanguage,
                            "Course locked at $hStr (±10° corridor)",
                            "تم قفل المسار على $hStr (ممر ±10°)"
                        )
                    } else {
                        courseLockDisplayAzimuthDeg = null
                        courseLockTrueAzimuthDeg = null
                        statusMessage = AppStrings.pick(settings.appLanguage, "Course Lock cleared", "تم إلغاء قفل المسار")
                    }
                },
                onClearCourseLock = {
                    courseLockDisplayAzimuthDeg = null
                    courseLockTrueAzimuthDeg = null
                },
                onOpenQrShareCurrent = {
                    if (locationInfo.hasFix) {
                        qrShareTarget = ShareableLocationTarget(
                            title = AppStrings.pick(settings.appLanguage, "My Current Location", "موقعي الحالي"),
                            latitude = locationInfo.latitude,
                            longitude = locationInfo.longitude
                        )
                    } else {
                        val fallback = settings.trackedCities.firstOrNull()?.let {
                            ShareableLocationTarget(it.displayName(settings.cityNameLanguage), it.latitude, it.longitude)
                        } ?: settings.customWaypoints.firstOrNull()?.let {
                            ShareableLocationTarget(it.name, it.latitude, it.longitude)
                        }
                        if (fallback != null) {
                            qrShareTarget = fallback
                        } else {
                            statusMessage = AppStrings.pick(settings.appLanguage, "Waiting for GPS to share QR location", "بانتظار GPS لمشاركة موقعك عبر QR")
                        }
                    }
                },
                onShareMarkerQr = { marker ->
                    val c = marker.city
                    val title = if (marker.kind == MarkerKind.QIBLA) QiblaReference.shortLabel(settings.cityNameLanguage) else c.displayName(settings.cityNameLanguage)
                    qrShareTarget = ShareableLocationTarget(
                        title = title,
                        latitude = c.latitude,
                        longitude = c.longitude,
                        bearingText = "${GeoMath.formatHeading(marker.trueBearingDeg, settings.angleUnit)} ${OrientationMath.azimuthToCardinal(marker.trueBearingDeg)}",
                        distanceText = GeoMath.formatDistance(marker.distanceKm, settings.distanceUnit)
                    )
                },
                onSelectOpticalAlignTarget = { target ->
                    opticalAlignTarget = target
                },
                onApplyOpticalAlignment = { headingOffset, pitchOffset ->
                    updateSettings(
                        settings.copy(
                            manualHeadingOffsetDeg = headingOffset,
                            manualPitchOffsetDeg = pitchOffset
                        )
                    )
                    if (settings.hapticLockEnabled) {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        String.format(Locale.US, "Aligned! Heading %+.1f°, Pitch %+.1f°", headingOffset, pitchOffset),
                        String.format(Locale.US, "تمت المعايرة! الشمال %+.1f°، الأفق %+.1f°", headingOffset, pitchOffset)
                    )
                    opticalAlignTarget = null
                },
                onResetManualOffsets = {
                    updateSettings(settings.copy(manualHeadingOffsetDeg = 0f, manualPitchOffsetDeg = 0f))
                    statusMessage = AppStrings.pick(settings.appLanguage, "Calibration offsets reset", "تم تصفير إزاحة المعايرة")
                },
                onCloseOpticalAlignment = {
                    opticalAlignTarget = null
                },
                onToggleArCamera = {
                    if (settings.arCameraEnabled) {
                        torchEnabled = false
                        showExposureBar = false
                        qrScanningActive = false
                        zoomRatio = 1f
                    }
                    updateSettings(settings.copy(arCameraEnabled = !settings.arCameraEnabled))
                },
                onCycleZoom = {
                    val maxZ = cameraCapabilities.maxZoomRatio.coerceIn(1f, 4f)
                    zoomRatio = when {
                        zoomRatio < 1.5f -> 2f.coerceAtMost(maxZ)
                        zoomRatio < 2.5f && maxZ >= 2.8f -> 3f.coerceAtMost(maxZ)
                        else -> 1f
                    }
                },
                onToggleTorch = {
                    torchEnabled = !torchEnabled
                },
                onToggleExposureBar = {
                    showExposureBar = !showExposureBar
                },
                onExposureChanged = { exposureIndex = it },
                onToggleBearingLock = {
                    if (lockedBearingA == null) {
                        lockedBearingA = uiState.displayAzimuthDeg
                        lockedBearingB = null
                        statusMessage = "Bearing A locked: ${GeoMath.formatHeading(uiState.displayAzimuthDeg, settings.angleUnit)}"
                    } else {
                        lockedBearingA = null
                        lockedBearingB = null
                    }
                },
                onCaptureBearingB = {
                    lockedBearingB = uiState.displayAzimuthDeg
                },
                onClearBearingLock = {
                    lockedBearingA = null
                    lockedBearingB = null
                },
                onToggleBacktrack = {
                    if (!isBacktrackRecording) {
                        if (!locationInfo.hasFix) {
                            statusMessage = "Waiting for GPS to start Backtrack"
                        } else {
                            backtrackPoints = listOf(
                                BacktrackPoint(
                                    latitude = locationInfo.latitude,
                                    longitude = locationInfo.longitude,
                                    altitudeMeters = locationInfo.altitudeMeters
                                )
                            )
                            isBacktrackRecording = true
                            statusMessage = "Backtrack trail started"
                        }
                    } else {
                        isBacktrackRecording = false
                        statusMessage = "Backtrack stopped (${backtrackPoints.size} pts)"
                    }
                },
                onToggleQibla = {
                    val enabled = !settings.qiblaModeEnabled
                    updateSettings(settings.copy(qiblaModeEnabled = enabled))
                    statusMessage = if (enabled) "Qibla AR Mode enabled" else "Qibla AR Mode off"
                },
                onCyclePathThickness = {
                    val next = settings.pathThickness.next()
                    updateSettings(settings.copy(pathThickness = next))
                    statusMessage = AppStrings.pick(
                        settings.appLanguage,
                        "Sun & Moon path: ${next.displayName}",
                        "سُمك مسار الشمس والقمر: ${next.arabicName}"
                    )
                },
                onToggleClinometer = {
                    updateSettings(settings.copy(showClinometer = !settings.showClinometer))
                },
                onOpenSaveWaypoint = { showSaveWaypointDialog = true },
                onCaptureArPhoto = { captureArPhoto() },
                onToggleTrackMarker = { marker ->
                    val target = marker.city
                    val alreadyTracked = settings.trackedCities.any { it.name.equals(target.name, ignoreCase = true) }
                    val updated = if (alreadyTracked) {
                        settings.trackedCities.filterNot { it.name.equals(target.name, ignoreCase = true) }
                    } else {
                        settings.trackedCities + target
                    }
                    updateSettings(settings.copy(trackedCities = updated))
                    val lbl = target.displayName(settings.cityNameLanguage)
                    statusMessage = if (alreadyTracked) {
                        AppStrings.pick(settings.appLanguage, "Removed track: $lbl", "تمت إزالة تتبع: $lbl")
                    } else {
                        AppStrings.pick(settings.appLanguage, "Tracking $lbl with red line", "تم تتبع $lbl بالخط الأحمر")
                    }
                    tappedMarker = null
                },
                onOpenMarkerInMaps = { marker ->
                    val c = marker.city
                    val encoded = Uri.encode(c.displayName(settings.cityNameLanguage))
                    val geoUri = Uri.parse("geo:${c.latitude},${c.longitude}?q=${c.latitude},${c.longitude}($encoded)")
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                    }.onFailure {
                        statusMessage = "No maps app installed"
                    }
                },
                onDismissTappedMarker = { tappedMarker = null },
                onExitCleanHud = { cleanHudMode = false },
                onOpenSettings = { showSettingsSheet = true },
                onOpenCalibration = {
                    calibrationOpenedAutomatically = false
                    showCalibrationDialog = true
                },
                onRequestPermissions = { requestAllPermissions() },
                dockV160 = buildQuickDockV160()
            )

            // v2.4.0 AR Doodle 3D World-Locked & Screen-Locked Canvas Overlay
            ArDoodleCanvasLayer(
                uiState = uiState,
                settings = settings,
                zoomRatio = zoomRatio,
                strokes = doodleStrokes,
                drawModeActive = doodleModeActive,
                activeBrush = activeDoodleBrush,
                onStrokeCompleted = { finished ->
                    doodleStrokes = (doodleStrokes + finished).takeLast(120)
                }
            )

            if (doodleModeActive) {
                ArDoodleToolbarOverlay(
                    settings = settings,
                    activeBrush = activeDoodleBrush,
                    strokeCount = doodleStrokes.size,
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onSelectBrush = { activeDoodleBrush = it },
                    onSelectColor = { hex -> updateSettings(settings.copy(doodleColorArgb = hex)) },
                    onStrokeWidthChange = { dp -> updateSettings(settings.copy(doodleStrokeWidthDp = dp)) },
                    onToggleWorldLock = {
                        val next = !settings.doodleWorldLocked
                        updateSettings(settings.copy(doodleWorldLocked = next))
                        statusMessage = if (next) {
                            AppStrings.pick(settings.appLanguage, "3D World Lock ON — drawings stay on objects", "تثبيت 3D بالعالم — الرسوم تبقى فوق الأجسام")
                        } else {
                            AppStrings.pick(settings.appLanguage, "2D Screen Lock ON — fixed photo markup", "تثبيت على الشاشة — للتأشير والتقاط صورة")
                        }
                    },
                    onSelectToolbarStyle = { style ->
                        updateSettings(settings.copy(doodleToolbarStyle = style))
                        statusMessage = "${style.code} • ${if (settings.appLanguage == com.arballcompass.model.AppLanguage.ARABIC) style.arabicName else style.displayName}"
                    },
                    onUndo = {
                        if (doodleStrokes.isNotEmpty()) doodleStrokes = doodleStrokes.dropLast(1)
                    },
                    onClearAll = {
                        doodleStrokes = emptyList()
                        statusMessage = AppStrings.pick(settings.appLanguage, "AR Doodle cleared", "تم مسح جميع رسومات AR")
                    },
                    onSnapPhoto = { captureArPhoto() },
                    onExitDrawMode = { doodleModeActive = false }
                )
            }

            // #2 Live Built-In QR Scanner Viewfinder Overlay
            if (qrScanningActive) {
                QrScannerOverlay(
                    torchEnabled = torchEnabled,
                    hasFlashUnit = cameraCapabilities.hasFlashUnit,
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onToggleTorch = { torchEnabled = !torchEnabled },
                    onClose = { qrScanningActive = false }
                )
            }

            if (showFlatCompass && !qrScanningActive && !isFrozen) {
                FlatCompassOverlay(
                    azimuthDeg = uiState.displayAzimuthDeg,
                    trueAzimuthDeg = uiState.trueAzimuthDeg,
                    pitchDeg = uiState.pitchDeg,
                    rollDeg = uiState.rollDeg,
                    cardinal = uiState.cardinalDirection,
                    angleUnit = settings.angleUnit,
                    markers = visibleCityMarkers,
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onDismissFlatMode = {
                        manualFlat2DEnabled = false
                        flatCompassDismissedUntilTiltedUp = true
                    }
                )
            }

            if (!dismissedPermissionIntro && (!hasCameraPermission || !hasLocationPermission)) {
                PermissionOverlay(
                    onGrantPermissions = { requestAllPermissions() },
                    onContinueWithoutPermissions = {
                        dismissedPermissionIntro = true
                        if (!hasCameraPermission) {
                            updateSettings(settings.copy(arCameraEnabled = false))
                        }
                    }
                )
            }

            if (showSettingsSheet) {
                SettingsSheet(
                    settings = settings,
                    location = locationInfo,
                    horizonCitiesInRangeCount = horizonCitiesInRangeCount,
                    detectedCameraFovDeg = detectedCameraFovDeg,
                    onSettingsChanged = { updateSettings(it) },
                    onOpenSaveWaypoint = { showSaveWaypointDialog = true },
                    onOpenSunMoonAlignment = {
                        opticalAlignTarget = OpticalAlignmentMath.CelestialTarget.SUN
                    },
                    onOpenRoutePlanner = { showRoutePlannerDialog = true },
                    onOpenMapPicker = { showMapPickerDialog = true },
                    onExportGpx = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportGpxLauncher.launch("ARBallCompass_$stamp.gpx")
                    },
                    onExportKml = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportKmlLauncher.launch("ARBallCompass_$stamp.kml")
                    },
                    onImportGpxKml = {
                        importGpxKmlLauncher.launch(arrayOf("*/*"))
                    },
                    onExportBackup = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportBackupLauncher.launch("ARBallCompass_Backup_$stamp.json")
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    recordingTargetId = recordingTargetId,
                    playingAudioPath = playingAudioPath,
                    onAttachPhotoToWaypoint = { wpId -> attachSnapshotToTarget("wp:$wpId") },
                    onViewPhoto = { path -> previewPhotoPath = path },
                    onToggleRecordAudioForWaypoint = { wpId -> toggleVoiceRecordingFor("wp:$wpId") },
                    onTogglePlayAudio = { path -> voicePlayer.togglePlay(path) { playingAudioPath = it } },
                    onDismiss = { showSettingsSheet = false }
                )
            }

            ArProDialogsHost(
                uiState = uiState,
                settings = settings,
                trueAzimuth = trueAzimuth,
                detectedCameraFovDeg = detectedCameraFovDeg,
                visibleCityMarkers = visibleCityMarkers,
                celestialSnapshot = celestialSnapshot,
                telemetryHistory = telemetryHistory,
                nightRed = nightRed,
                showPanorama360Dialog = showPanorama360Dialog,
                showRadarScopeDialog = showRadarScopeDialog,
                showCoordsHubDialog = showCoordsHubDialog,
                showTargetsBoardDialog = showTargetsBoardDialog,
                showBezelCompassDialog = showBezelCompassDialog,
                showElevSpeedGraphDialog = showElevSpeedGraphDialog,
                showPeaksSkylineDialog = showPeaksSkylineDialog,
                showProjectionDialog = showProjectionDialog,
                showFieldLogDialog = showFieldLogDialog,
                showP2pCalcDialog = showP2pCalcDialog,
                showDockCityLangPicker = showDockCityLangPicker,
                previewPhotoPath = previewPhotoPath,
                recordingTargetId = recordingTargetId,
                playingAudioPath = playingAudioPath,
                onUpdateSettings = { updateSettings(it) },
                onStatusMessage = { statusMessage = it },
                onResetTelemetryHistory = { telemetryHistory = emptyList() },
                onExportFieldLogCsv = {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    exportFieldLogCsvLauncher.launch("ARBallCompass_FieldLog_$stamp.csv")
                },
                onAttachPhotoToEntry = { entryId -> attachSnapshotToTarget("log:$entryId") },
                onViewPhoto = { path -> previewPhotoPath = path },
                onDismissPhotoPreview = { previewPhotoPath = null },
                onToggleRecordAudioForEntry = { entryId -> toggleVoiceRecordingFor("log:$entryId") },
                onTogglePlayAudio = { path -> voicePlayer.togglePlay(path) { playingAudioPath = it } },
                onDismissPanorama360 = { showPanorama360Dialog = false },
                onDismissRadarScope = { showRadarScopeDialog = false },
                onDismissCoordsHub = { showCoordsHubDialog = false },
                onDismissTargetsBoard = { showTargetsBoardDialog = false },
                onDismissBezelCompass = { showBezelCompassDialog = false },
                onDismissElevSpeedGraph = { showElevSpeedGraphDialog = false },
                onDismissPeaksSkyline = { showPeaksSkylineDialog = false },
                onDismissProjection = { showProjectionDialog = false },
                onDismissFieldLog = { showFieldLogDialog = false },
                onDismissP2pCalc = { showP2pCalcDialog = false },
                onDismissDockCityLangPicker = { showDockCityLangPicker = false }
            )

            if (showQuickSearchDialog) {
                QuickSearchDialog(
                    settings = settings,
                    location = locationInfo,
                    nightRed = nightRed,
                    onToggleCategoryVisibility = { cat ->
                        val nextHidden = if (cat in settings.hiddenWaypointCategories) {
                            settings.hiddenWaypointCategories - cat
                        } else {
                            settings.hiddenWaypointCategories + cat
                        }
                        updateSettings(settings.copy(hiddenWaypointCategories = nextHidden))
                    },
                    onTrackCity = { city ->
                        val exists = settings.trackedCities.any { it.name.equals(city.name, ignoreCase = true) }
                        if (!exists) {
                            updateSettings(settings.copy(trackedCities = settings.trackedCities + city))
                        }
                        statusMessage = AppStrings.pick(
                            settings.appLanguage,
                            "Tracking ${city.displayName(settings.cityNameLanguage)} with red line",
                            "تم تتبع ${city.displayName(settings.cityNameLanguage)} بالخط الأحمر"
                        )
                    },
                    onAddRouteStop = { stop -> addStopToRoute(stop) },
                    onDismiss = { showQuickSearchDialog = false }
                )
            }

            if (showMapPickerDialog) {
                InteractiveMapPickerDialog(
                    location = locationInfo,
                    cameraTrueAzimuthDeg = trueAzimuth,
                    settings = settings,
                    nightRed = nightRed,
                    onTrackPoint = { city ->
                        updateSettings(settings.copy(trackedCities = settings.trackedCities + city))
                        statusMessage = AppStrings.pick(
                            settings.appLanguage,
                            "Tracking map pin: ${city.name}",
                            "تم تتبع نقطة الخريطة: ${city.name}"
                        )
                    },
                    onSaveWaypoint = { wp ->
                        updateSettings(settings.copy(customWaypoints = settings.customWaypoints + wp))
                        statusMessage = AppStrings.pick(
                            settings.appLanguage,
                            "Saved pin: ${wp.name}",
                            "تم حفظ النقطة: ${wp.name}"
                        )
                    },
                    onAddRouteStop = { stop -> addStopToRoute(stop) },
                    onDismiss = { showMapPickerDialog = false }
                )
            }

            if (showRoutePlannerDialog) {
                RoutePlannerDialog(
                    settings = settings,
                    location = locationInfo,
                    nightRed = nightRed,
                    onUpdateRoute = { stops, idx, radius ->
                        updateSettings(
                            settings.copy(
                                routeStops = stops,
                                activeRouteStopIndex = idx,
                                routeArrivalRadiusMeters = radius
                            )
                        )
                    },
                    onOpenMapPicker = { showMapPickerDialog = true },
                    onDismiss = { showRoutePlannerDialog = false }
                )
            }

            if (showSaveWaypointDialog) {
                SaveWaypointDialog(
                    location = locationInfo,
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onSaveWaypoint = { wp ->
                        updateSettings(settings.copy(customWaypoints = settings.customWaypoints + wp))
                        showSaveWaypointDialog = false
                        statusMessage = "Waypoint \"${wp.name}\" pinned"
                    },
                    onDismiss = { showSaveWaypointDialog = false }
                )
            }

            if (showCalibrationDialog) {
                CalibrationDialog(
                    accuracy = uiState.accuracy,
                    magneticFieldMicroTesla = uiState.magneticFieldMicroTesla,
                    emfStatus = uiState.emfStatus,
                    autoCloseOnHigh = calibrationOpenedAutomatically,
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onOpenSunMoonAlignment = {
                        opticalAlignTarget = OpticalAlignmentMath.CelestialTarget.SUN
                    },
                    onDismiss = { showCalibrationDialog = false }
                )
            }

            qrShareTarget?.let { target ->
                QrShareDialog(
                    initialTarget = target,
                    alternateTargets = buildAlternateQrTargets(),
                    nightRed = nightRed,
                    appLang = settings.appLanguage,
                    onCopiedToast = { msg -> statusMessage = msg },
                    onDismiss = { qrShareTarget = null }
                )
            }
        }
    }
}

@Composable
private fun ArProDialogsHost(
    uiState: CompassUiState,
    settings: CompassSettings,
    trueAzimuth: Float,
    detectedCameraFovDeg: Float?,
    visibleCityMarkers: List<com.arballcompass.model.ResolvedCityMarker>,
    celestialSnapshot: CelestialMath.CelestialSnapshot?,
    telemetryHistory: List<com.arballcompass.geo.V190ToolsMath.TelemetryPoint>,
    nightRed: Boolean,
    showPanorama360Dialog: Boolean,
    showRadarScopeDialog: Boolean,
    showCoordsHubDialog: Boolean,
    showTargetsBoardDialog: Boolean,
    showBezelCompassDialog: Boolean,
    showElevSpeedGraphDialog: Boolean,
    showPeaksSkylineDialog: Boolean,
    showProjectionDialog: Boolean,
    showFieldLogDialog: Boolean,
    showP2pCalcDialog: Boolean,
    showDockCityLangPicker: Boolean,
    previewPhotoPath: String?,
    recordingTargetId: String?,
    playingAudioPath: String?,
    onUpdateSettings: (CompassSettings) -> Unit,
    onStatusMessage: (String) -> Unit,
    onResetTelemetryHistory: () -> Unit,
    onExportFieldLogCsv: () -> Unit,
    onAttachPhotoToEntry: (String) -> Unit,
    onViewPhoto: (String) -> Unit,
    onDismissPhotoPreview: () -> Unit,
    onToggleRecordAudioForEntry: (String) -> Unit,
    onTogglePlayAudio: (String) -> Unit,
    onDismissPanorama360: () -> Unit,
    onDismissRadarScope: () -> Unit,
    onDismissCoordsHub: () -> Unit,
    onDismissTargetsBoard: () -> Unit,
    onDismissBezelCompass: () -> Unit,
    onDismissElevSpeedGraph: () -> Unit,
    onDismissPeaksSkyline: () -> Unit,
    onDismissProjection: () -> Unit,
    onDismissFieldLog: () -> Unit,
    onDismissP2pCalc: () -> Unit,
    onDismissDockCityLangPicker: () -> Unit
) {
    val context = LocalContext.current

    if (showPanorama360Dialog) {
        HorizonPanoramaDialog(
            cameraTrueAzimuthDeg = trueAzimuth,
            cameraFovDeg = detectedCameraFovDeg ?: settings.fovDegrees,
            markers = visibleCityMarkers,
            celestialSnapshot = celestialSnapshot,
            settings = settings,
            nightRed = nightRed,
            onTrackMarker = { marker ->
                val exists = settings.trackedCities.any { it.name.equals(marker.city.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + marker.city))
                }
                onStatusMessage(
                    AppStrings.pick(
                        settings.appLanguage,
                        "Tracking ${marker.city.displayName(settings.cityNameLanguage)} with red line",
                        "تم تتبع ${marker.city.displayName(settings.cityNameLanguage)} بالخط الأحمر"
                    )
                )
            },
            onOpenInMaps = { marker ->
                val uri = Uri.parse(
                    "geo:${marker.city.latitude},${marker.city.longitude}?q=${marker.city.latitude},${marker.city.longitude}(${Uri.encode(marker.city.displayName(settings.cityNameLanguage))})"
                )
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            },
            onDismiss = onDismissPanorama360
        )
    }

    if (showRadarScopeDialog) {
        RadarScopeDialog(
            uiState = uiState,
            markers = visibleCityMarkers,
            settings = settings,
            nightRed = nightRed,
            onTrackMarker = { marker ->
                val exists = settings.trackedCities.any { it.name.equals(marker.city.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + marker.city))
                }
                onStatusMessage(
                    AppStrings.pick(
                        settings.appLanguage,
                        "Tracking ${marker.city.displayName(settings.cityNameLanguage)} with red line",
                        "تم تتبع ${marker.city.displayName(settings.cityNameLanguage)} بالخط الأحمر"
                    )
                )
            },
            onOpenInMaps = { marker ->
                val uri = Uri.parse(
                    "geo:${marker.city.latitude},${marker.city.longitude}?q=${marker.city.latitude},${marker.city.longitude}(${Uri.encode(marker.city.displayName(settings.cityNameLanguage))})"
                )
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            },
            onDismiss = onDismissRadarScope
        )
    }

    if (showCoordsHubDialog) {
        CoordsHubDialog(
            uiState = uiState,
            settings = settings,
            nightRed = nightRed,
            onCopyText = { value ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("AR Ball Compass Coordinates", value))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Copied: $value", "تم النسخ: $value"))
            },
            onTrackParsedPoint = { city ->
                onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + city))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Tracking ${city.name} with red line", "تم تتبع ${city.name} بالخط الأحمر"))
            },
            onSaveParsedWaypoint = { wp ->
                onUpdateSettings(settings.copy(customWaypoints = settings.customWaypoints + wp))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Saved pin: ${wp.name}", "تم حفظ النقطة: ${wp.name}"))
            },
            onDismiss = onDismissCoordsHub
        )
    }

    if (showTargetsBoardDialog) {
        TargetsBoardDialog(
            uiState = uiState,
            settings = settings,
            nightRed = nightRed,
            onTrackCity = { city ->
                val deduped = settings.trackedCities.filterNot { it.name.equals(city.name, ignoreCase = true) }
                onUpdateSettings(settings.copy(trackedCities = listOf(city) + deduped))
                onStatusMessage(
                    AppStrings.pick(
                        settings.appLanguage,
                        "Active target: ${city.displayName(settings.cityNameLanguage)}",
                        "الهدف النشط: ${city.displayName(settings.cityNameLanguage)}"
                    )
                )
            },
            onDismiss = onDismissTargetsBoard
        )
    }

    if (showBezelCompassDialog) {
        BezelCompassDialog(
            uiState = uiState,
            settings = settings,
            nightRed = nightRed,
            onDismiss = onDismissBezelCompass
        )
    }

    if (showElevSpeedGraphDialog) {
        ElevSpeedGraphDialog(
            history = telemetryHistory,
            settings = settings,
            nightRed = nightRed,
            onResetHistory = onResetTelemetryHistory,
            onDismiss = onDismissElevSpeedGraph
        )
    }

    if (showPeaksSkylineDialog) {
        PeaksSkylineDialog(
            uiState = uiState,
            settings = settings,
            nightRed = nightRed,
            onTrackPeak = { peak ->
                val exists = settings.trackedCities.any { it.name.equals(peak.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + peak))
                }
                onStatusMessage(
                    AppStrings.pick(
                        settings.appLanguage,
                        "Tracking ${peak.displayName(settings.cityNameLanguage)} with red line",
                        "تم تتبع ${peak.displayName(settings.cityNameLanguage)} بالخط الأحمر"
                    )
                )
            },
            onDismiss = onDismissPeaksSkyline
        )
    }

    if (showProjectionDialog) {
        ProjectionDialog(
            uiState = uiState,
            settings = settings,
            appLang = settings.appLanguage,
            nightRed = nightRed,
            onSaveWaypoint = { wp ->
                onUpdateSettings(settings.copy(customWaypoints = settings.customWaypoints + wp))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Saved pin: ${wp.name}", "تم حفظ النقطة: ${wp.name}"))
            },
            onTrackCity = { city ->
                val exists = settings.trackedCities.any { it.name.equals(city.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + city))
                }
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Tracking ${city.name} on AR", "تم تتبع ${city.name} على الأفق"))
            },
            onDismiss = onDismissProjection
        )
    }

    if (showFieldLogDialog) {
        FieldLogDialog(
            uiState = uiState,
            settings = settings,
            appLang = settings.appLanguage,
            nightRed = nightRed,
            onAddEntry = { entry ->
                onUpdateSettings(settings.copy(fieldLogEntries = settings.fieldLogEntries + entry))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Logged: ${entry.title}", "تم تسجيل: ${entry.title}"))
            },
            onDeleteEntry = { id ->
                onUpdateSettings(settings.copy(fieldLogEntries = settings.fieldLogEntries.filterNot { it.id == id }))
            },
            onTrackEntry = { entry ->
                val target = CityLocation(
                    name = entry.title,
                    country = "Field Log",
                    latitude = entry.latitude,
                    longitude = entry.longitude,
                    elevationMeters = entry.altitudeMeters.roundToInt()
                )
                val exists = settings.trackedCities.any { it.name.equals(target.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + target))
                }
                onDismissFieldLog()
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Tracking ${entry.title} on AR", "تم تتبع ${entry.title} على الأفق"))
            },
            onExportCsv = onExportFieldLogCsv,
            recordingTargetId = recordingTargetId,
            playingAudioPath = playingAudioPath,
            onAttachPhotoToEntry = onAttachPhotoToEntry,
            onViewPhoto = onViewPhoto,
            onToggleRecordAudioForEntry = onToggleRecordAudioForEntry,
            onTogglePlayAudio = onTogglePlayAudio,
            onDismiss = onDismissFieldLog
        )
    }

    if (showP2pCalcDialog) {
        PointToPointCalcDialog(
            uiState = uiState,
            settings = settings,
            nightRed = nightRed,
            appLang = settings.appLanguage,
            onSaveMidpointWaypoint = { wp ->
                onUpdateSettings(settings.copy(customWaypoints = settings.customWaypoints + wp))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Saved midpoint: ${wp.name}", "تم حفظ نقطة المنتصف: ${wp.name}"))
            },
            onTrackMidpoint = { city ->
                val exists = settings.trackedCities.any { it.name.equals(city.name, ignoreCase = true) }
                if (!exists) {
                    onUpdateSettings(settings.copy(trackedCities = settings.trackedCities + city))
                }
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Tracking ${city.name} on AR", "تم تتبع ${city.name} على الأفق"))
            },
            onCopySummary = { text ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Point-to-Point", text))
                onStatusMessage(AppStrings.pick(settings.appLanguage, "Copied distance & midpoint", "تم نسخ المسافة والاتجاه ونقطة المنتصف"))
            },
            onDismiss = onDismissP2pCalc
        )
    }

    previewPhotoPath?.let { path ->
        FullScreenPhotoPreviewDialog(
            photoPath = path,
            onDismiss = onDismissPhotoPreview
        )
    }

    if (showDockCityLangPicker) {
        LanguagePickerDialog(
            title = AppStrings.pick(settings.appLanguage, "City & Place Names Language (30)", "لغة أسماء المدن والمناطق (30 لغة)"),
            items = CityNameLanguage.entries.map { Triple(it.isoCode, it.nativeLabel, it.displayName) },
            selectedIsoCode = settings.cityNameLanguage.isoCode,
            appLang = settings.appLanguage,
            nightRed = nightRed,
            onSelectIso = { iso ->
                CityNameLanguage.entries.firstOrNull { it.isoCode == iso }?.let { chosen ->
                    onUpdateSettings(settings.copy(cityNameLanguage = chosen))
                    onStatusMessage("${chosen.nativeLabel} (${chosen.displayName})")
                }
            },
            onDismiss = onDismissDockCityLangPicker
        )
    }
}
