package com.arballcompass.ui

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.arballcompass.data.SettingsRepository
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.gl.SphereCompassGLView
import com.arballcompass.gl.SphereCompassRenderer
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.NorthMode
import com.arballcompass.sensor.LocationDeclinationManager
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.sensor.OrientationSensorManager
import com.arballcompass.ui.theme.ArBallCompassTheme
import kotlin.math.roundToInt

/**
 * Root screen of AR Ball Compass combining:
 * 1. Live CameraX rear camera layer
 * 2. Transparent OpenGL ES 3.0 3D interior compass sphere (with Horizon Cities & Target Sight Lines)
 * 3. English AR HUD overlay, Settings bottom sheet, and Calibration guide
 */
@Composable
fun ArBallCompassScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    // Push sensor matrix directly into OpenGL renderer at full sensor rate
    DisposableEffect(sensorManager, sphereRenderer) {
        sensorManager.onMatrixUpdated = { rowMajorMatrix ->
            sphereRenderer.updateViewMatrix(rowMajorMatrix)
        }
        onDispose {
            sensorManager.onMatrixUpdated = null
        }
    }

    val isLiveCameraActive = settings.arCameraEnabled && hasCameraPermission

    // Quantize GPS position to ~100m buckets for city marker recalculation to avoid unnecessary texture uploads
    val latBucket = (locationInfo.latitude * 1000.0).roundToInt()
    val lonBucket = (locationInfo.longitude * 1000.0).roundToInt()

    val visibleCityMarkers = remember(
        locationInfo.hasFix,
        latBucket,
        lonBucket,
        settings.showHorizonCities,
        settings.horizonRangeKm,
        settings.trackedCities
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
                horizonRangeKm = settings.horizonRangeKm.toDouble()
            )
        }
    }

    val horizonCitiesInRangeCount = remember(visibleCityMarkers) {
        visibleCityMarkers.count { !it.isTrackedTarget }
    }

    // Sync settings, smoothing, FOV, declination, and 3D city markers to renderer & sensor manager
    LaunchedEffect(
        settings,
        isLiveCameraActive,
        locationInfo,
        detectedCameraFovDeg,
        visibleCityMarkers
    ) {
        sensorManager.smoothingFactor = settings.smoothingFactor
        sphereRenderer.updateSettings(settings, liveCameraActive = isLiveCameraActive)
        sphereRenderer.updateLocationDeclination(
            declination = locationInfo.declinationDegrees,
            hasFix = locationInfo.hasFix
        )
        sphereRenderer.updateDetectedCameraFov(detectedCameraFovDeg)
        sphereRenderer.updateCityMarkers(visibleCityMarkers, settings.distanceUnit)
    }

    // Lifecycle-aware sensor & location tracking
    DisposableEffect(lifecycleOwner, hasLocationPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    sensorManager.start()
                    if (hasLocationPermission) {
                        locationManager.start()
                    }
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
            if (hasLocationPermission) {
                locationManager.start()
            }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.stop()
            locationManager.stop()
        }
    }

    val glView = remember { SphereCompassGLView(context, sphereRenderer) }
    var glSurfaceGeneration by remember { mutableStateOf(sphereRenderer.currentSurfaceGeneration()) }

    // Notify Compose on the main thread whenever the EGL surface is created or recreated
    DisposableEffect(sphereRenderer, glView) {
        sphereRenderer.onGlSurfaceReady = { gen ->
            glView.post {
                glSurfaceGeneration = gen
            }
        }
        val current = sphereRenderer.currentSurfaceGeneration()
        if (current > glSurfaceGeneration) {
            glSurfaceGeneration = current
        }
        onDispose {
            sphereRenderer.onGlSurfaceReady = null
        }
    }

    // Manage GLSurfaceView pause/resume safely with Activity lifecycle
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

    // Bind live rear CameraX stream directly into OpenGL ES SurfaceTexture when active
    if (isLiveCameraActive) {
        CameraPreviewLayer(
            glView = glView,
            surfaceGeneration = glSurfaceGeneration,
            onVerticalFovDetected = { fov -> detectedCameraFovDeg = fov }
        )
    }

    // Compute live UI telemetry state
    val displayAzimuth = OrientationMath.applyNorthMode(
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        declinationDeg = locationInfo.declinationDegrees,
        northMode = settings.northMode,
        hasLocationFix = locationInfo.hasFix
    )
    val waitingForGps = settings.northMode == NorthMode.TRUE_NORTH && !locationInfo.hasFix
    val effectiveMode = if (waitingForGps) NorthMode.MAGNETIC_NORTH else settings.northMode

    val uiState = CompassUiState(
        displayAzimuthDeg = displayAzimuth,
        magneticAzimuthDeg = orientationSnapshot.magneticAzimuthDeg,
        pitchDeg = orientationSnapshot.pitchDeg,
        rollDeg = orientationSnapshot.rollDeg,
        cardinalDirection = OrientationMath.azimuthToCardinal(displayAzimuth),
        accuracy = orientationSnapshot.accuracy,
        location = locationInfo,
        effectiveNorthMode = effectiveMode,
        waitingForGpsForTrueNorth = waitingForGps,
        hasSensorSupport = sensorManager.hasSensorSupport,
        detectedCameraFovDeg = detectedCameraFovDeg
    )

    ArBallCompassTheme(sphereTheme = settings.sphereTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
        ) {
            // Single unified OpenGL ES 3.0 view rendering BOTH live CameraX feed & 3D Compass Sphere
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize()
            )

            // Layer 3: English AR Heads-Up Display
            CompassHudOverlay(
                uiState = uiState,
                settings = settings,
                hasCameraPermission = hasCameraPermission,
                hasLocationPermission = hasLocationPermission,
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
                onOpenSettings = { showSettingsSheet = true },
                onOpenCalibration = { showCalibrationDialog = true },
                onRequestPermissions = { requestAllPermissions() }
            )

            // Initial Permission Onboarding Overlay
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

            // Settings Bottom Sheet (True/Magnetic North, Horizon Cities, Target Sight Lines & 3D Sphere)
            if (showSettingsSheet) {
                SettingsSheet(
                    settings = settings,
                    location = locationInfo,
                    horizonCitiesInRangeCount = horizonCitiesInRangeCount,
                    detectedCameraFovDeg = detectedCameraFovDeg,
                    onSettingsChanged = { updateSettings(it) },
                    onDismiss = { showSettingsSheet = false }
                )
            }

            // Magnetometer Figure-8 Calibration Dialog
            if (showCalibrationDialog) {
                CalibrationDialog(
                    accuracy = uiState.accuracy,
                    onDismiss = { showCalibrationDialog = false }
                )
            }
        }
    }
}
