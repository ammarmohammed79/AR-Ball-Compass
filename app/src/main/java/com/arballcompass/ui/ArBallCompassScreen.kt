package com.arballcompass.ui

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.gl.SphereCompassGLView
import com.arballcompass.gl.SphereCompassRenderer
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.EmfStatus
import com.arballcompass.model.LockedTargetInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.NorthMode
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.LocationDeclinationManager
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.sensor.OrientationSensorManager
import com.arballcompass.ui.theme.ArBallCompassTheme
import com.arballcompass.ui.theme.NightRedSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Root screen of AR Ball Compass v1.1.0 uniting:
 * 1. Unified OpenGL ES 3.0 live CameraX OES feed + 3D Spherical Compass + Sun/Moon Path + Cities/Peaks/Qibla/Waypoints
 * 2. Backgroundless uniform 12.sp AR HUD with EMF µT meter, Off-Screen Arrows, Mini 360° Radar, Clinometer & AR Photo Capture
 * 3. Haptic Lock-On feedback, Settings Sheet (Light / Night-Vision Red), Save Waypoint Dialog & Calibration Guide
 */
@Composable
fun ArBallCompassScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()

    val settingsRepository = remember { SettingsRepository(context) }
    var settings by remember { mutableStateOf(settingsRepository.load()) }

    val sensorManager = remember { OrientationSensorManager(context) }
    val locationManager = remember { LocationDeclinationManager(context) }
    val sphereRenderer = remember { SphereCompassRenderer() }

    val orientationSnapshot by sensorManager.orientation.collectAsState()
    val locationInfo by locationManager.locationInfo.collectAsState()

    var detectedCameraFovDeg by remember { mutableStateOf<Float?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var showSaveWaypointDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Minute ticker for live Sun & Moon position updates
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

    fun updateSettings(updated: CompassSettings) {
        settings = updated
        settingsRepository.save(updated)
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

    // Quantize GPS to ~100m buckets for smooth city & celestial updates without texture thrashing
    val latBucket = (locationInfo.latitude * 1000.0).roundToInt()
    val lonBucket = (locationInfo.longitude * 1000.0).roundToInt()

    val visibleCityMarkers = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        settings.showHorizonCities,
        settings.showMountainPeaks,
        settings.horizonRangeKm,
        settings.trackedCities,
        settings.qiblaModeEnabled,
        settings.customWaypoints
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
                peaks = WorldCitiesDatabase.famousPeaks
            )
        }
    }

    val celestialSnapshot = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        settings.showSunMoonPath,
        celestialClockMinute
    ) {
        if (!locationInfo.hasFix || !settings.showSunMoonPath) {
            null
        } else {
            CelestialMath.computeSnapshot(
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
        locationInfo,
        detectedCameraFovDeg,
        visibleCityMarkers,
        celestialSnapshot
    ) {
        sensorManager.smoothingFactor = settings.smoothingFactor
        sphereRenderer.updateSettings(settings, liveCameraActive = isLiveCameraActive)
        sphereRenderer.updateLocationDeclination(
            declination = locationInfo.declinationDegrees,
            hasFix = locationInfo.hasFix
        )
        sphereRenderer.updateDetectedCameraFov(detectedCameraFovDeg)
        sphereRenderer.updateCityMarkers(visibleCityMarkers, settings.distanceUnit)
        sphereRenderer.updateCelestial(celestialSnapshot)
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

    if (isLiveCameraActive) {
        CameraPreviewLayer(
            glView = glView,
            surfaceGeneration = glSurfaceGeneration,
            onVerticalFovDetected = { fov -> detectedCameraFovDeg = fov }
        )
    }

    // Compute azimuths, EMF interference status, and target lock-on
    val trueAzimuth = OrientationMath.applyNorthMode(
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        declinationDeg = locationInfo.declinationDegrees,
        northMode = NorthMode.TRUE_NORTH,
        hasLocationFix = locationInfo.hasFix
    )
    val displayAzimuth = OrientationMath.applyNorthMode(
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        declinationDeg = locationInfo.declinationDegrees,
        northMode = settings.northMode,
        hasLocationFix = locationInfo.hasFix
    )
    val waitingForGps = settings.northMode == NorthMode.TRUE_NORTH && !locationInfo.hasFix
    val effectiveMode = if (waitingForGps) NorthMode.MAGNETIC_NORTH else settings.northMode

    val emfUt = orientationSnapshot.magneticFieldMicroTesla
    val emfStatus = when {
        emfUt <= 0.5f -> EmfStatus.NORMAL
        emfUt > 75f -> EmfStatus.INTERFERENCE
        emfUt < 20f -> EmfStatus.WEAK
        else -> EmfStatus.NORMAL
    }

    // Detect reticle alignment (±2.5° azimuth & within ±15° of horizon) with priority targets
    val lockedTarget: LockedTargetInfo? = remember(
        trueAzimuth,
        orientationSnapshot.pitchDeg,
        visibleCityMarkers
    ) {
        if (kotlin.math.abs(orientationSnapshot.pitchDeg) > 18f) {
            null
        } else {
            val priorityMatch = visibleCityMarkers
                .filter { it.isTrackedTarget }
                .minByOrNull { GeoMath.angularDiffDeg(trueAzimuth, it.trueBearingDeg) }
                ?.takeIf { GeoMath.angularDiffDeg(trueAzimuth, it.trueBearingDeg) <= 2.5f }

            if (priorityMatch != null) {
                LockedTargetInfo(
                    label = if (priorityMatch.kind == MarkerKind.QIBLA) "Qibla" else priorityMatch.city.name,
                    kind = priorityMatch.kind
                )
            } else {
                null
            }
        }
    }

    // Trigger crisp haptic click once upon entering target lock
    var lastLockedLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lockedTarget?.label, settings.hapticLockEnabled) {
        val currentLabel = lockedTarget?.label
        if (settings.hapticLockEnabled && currentLabel != null && currentLabel != lastLockedLabel) {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        lastLockedLabel = currentLabel
    }

    val uiState = CompassUiState(
        displayAzimuthDeg = displayAzimuth,
        trueAzimuthDeg = trueAzimuth,
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        pitchDeg = orientationSnapshot.pitchDeg,
        rollDeg = orientationSnapshot.rollDeg,
        magneticFieldMicroTesla = emfUt,
        emfStatus = emfStatus,
        cardinalDirection = OrientationMath.azimuthToCardinal(displayAzimuth),
        accuracy = orientationSnapshot.accuracy,
        location = locationInfo,
        effectiveNorthMode = effectiveMode,
        waitingForGpsForTrueNorth = waitingForGps,
        hasSensorSupport = sensorManager.hasSensorSupport,
        detectedCameraFovDeg = detectedCameraFovDeg,
        lockedTarget = lockedTarget
    )

    fun captureArPhoto() {
        statusMessage = "Capturing AR Snapshot..."
        val snapshotState = uiState
        val snapshotSettings = settings
        sphereRenderer.requestFrameCapture { rawBitmap ->
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val saved = ArPhotoSaver.saveWithTelemetryWatermark(
                        context = context,
                        rawGlBitmap = rawBitmap,
                        uiState = snapshotState,
                        settings = snapshotSettings
                    )
                    rawBitmap.recycle()
                    saved
                }
                statusMessage = if (result.isSuccess) {
                    "AR Photo saved to Gallery"
                } else {
                    "Snapshot failed — please try again"
                }
            }
        }
    }

    ArBallCompassTheme(
        sphereTheme = settings.sphereTheme,
        visualMode = settings.uiVisualMode
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (nightRed) NightRedSurface else Color(0xFFF8FAFC))
        ) {
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize()
            )

            CompassHudOverlay(
                uiState = uiState,
                settings = settings,
                visibleMarkers = visibleCityMarkers,
                hasCameraPermission = hasCameraPermission,
                hasLocationPermission = hasLocationPermission,
                statusMessage = statusMessage,
                onToggleNorthMode = {
                    val nextMode = if (settings.northMode == NorthMode.TRUE_NORTH) {
                        NorthMode.MAGNETIC_NORTH
                    } else {
                        NorthMode.TRUE_NORTH
                    }
                    updateSettings(settings.copy(northMode = nextMode))
                },
                onToggleArCamera = {
                    updateSettings(settings.copy(arCameraEnabled = !settings.arCameraEnabled))
                },
                onToggleQibla = {
                    val enabled = !settings.qiblaModeEnabled
                    updateSettings(settings.copy(qiblaModeEnabled = enabled))
                    statusMessage = if (enabled) "Qibla AR Mode enabled" else "Qibla AR Mode off"
                },
                onToggleClinometer = {
                    updateSettings(settings.copy(showClinometer = !settings.showClinometer))
                },
                onOpenSaveWaypoint = { showSaveWaypointDialog = true },
                onCaptureArPhoto = { captureArPhoto() },
                onOpenSettings = { showSettingsSheet = true },
                onOpenCalibration = { showCalibrationDialog = true },
                onRequestPermissions = { requestAllPermissions() }
            )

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
                    onDismiss = { showSettingsSheet = false }
                )
            }

            if (showSaveWaypointDialog) {
                SaveWaypointDialog(
                    location = locationInfo,
                    nightRed = nightRed,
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
                    onDismiss = { showCalibrationDialog = false }
                )
            }
        }
    }
}
