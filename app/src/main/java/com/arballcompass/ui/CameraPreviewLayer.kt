package com.arballcompass.ui

import android.hardware.camera2.CameraCharacteristics
import android.os.SystemClock
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.arballcompass.geo.QrImageDecoder
import com.arballcompass.gl.SphereCompassGLView
import com.arballcompass.sensor.OrientationMath
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class CameraCapabilities(
    val hasFlashUnit: Boolean = false,
    val maxZoomRatio: Float = 4f,
    val minExposureIndex: Int = 0,
    val maxExposureIndex: Int = 0,
    val exposureStepEv: Float = 0.5f
)

/**
 * Headless CameraX binder that streams the live rear camera directly into
 * SphereCompassGLView's OpenGL ES 3.0 SurfaceTexture (GL_TEXTURE_EXTERNAL_OES),
 * with real-time Zoom, Torch, Exposure (EV), and on-demand built-in QR Scanner analysis.
 */
@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraPreviewLayer(
    glView: SphereCompassGLView,
    surfaceGeneration: Int,
    zoomRatio: Float,
    torchEnabled: Boolean,
    exposureIndex: Int,
    qrScanningEnabled: Boolean = false,
    onQrScanned: (QrImageDecoder.QrScanOutcome) -> Unit = {},
    onVerticalFovDetected: (Float?) -> Unit,
    onCapabilitiesDetected: (CameraCapabilities) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val latestOnQrScanned by rememberUpdatedState(onQrScanned)

    DisposableEffect(lifecycleOwner, glView, surfaceGeneration, qrScanningEnabled) {
        if (surfaceGeneration <= 0) {
            return@DisposableEffect onDispose {}
        }

        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = if (qrScanningEnabled) Executors.newSingleThreadExecutor() else null
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var disposed = false
        val scanDelivered = AtomicBoolean(false)
        val lastAnalyzeMs = AtomicLong(0L)

        val listener = Runnable {
            if (disposed) return@Runnable
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                boundProvider = cameraProvider

                val preview = Preview.Builder()
                    .setTargetRotation(Surface.ROTATION_0)
                    .build()

                preview.setSurfaceProvider(mainExecutor) { surfaceRequest ->
                    if (disposed) {
                        surfaceRequest.willNotProvideSurface()
                        return@setSurfaceProvider
                    }
                    glView.queueEvent {
                        glView.sphereRenderer.attachCameraSurfaceRequest(surfaceRequest, mainExecutor)
                    }
                }

                cameraProvider.unbindAll()
                val camera = if (qrScanningEnabled && analysisExecutor != null) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            if (disposed || scanDelivered.get()) return@setAnalyzer
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastAnalyzeMs.get() < 160L) return@setAnalyzer
                            lastAnalyzeMs.set(now)

                            val decoded = QrImageDecoder.decodeFromImageProxy(imageProxy)
                            if (decoded != null && scanDelivered.compareAndSet(false, true)) {
                                mainExecutor.execute {
                                    if (!disposed) latestOnQrScanned(decoded)
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } else {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                }
                boundCamera = camera

                val zoomState = camera.cameraInfo.zoomState.value
                val expState = camera.cameraInfo.exposureState
                val expRange = expState.exposureCompensationRange
                onCapabilitiesDetected(
                    CameraCapabilities(
                        hasFlashUnit = camera.cameraInfo.hasFlashUnit(),
                        maxZoomRatio = (zoomState?.maxZoomRatio ?: 4f).coerceIn(1f, 6f),
                        minExposureIndex = if (expState.isExposureCompensationSupported) expRange.lower else 0,
                        maxExposureIndex = if (expState.isExposureCompensationSupported) expRange.upper else 0,
                        exposureStepEv = if (expState.isExposureCompensationSupported) {
                            expState.exposureCompensationStep.toFloat()
                        } else {
                            0.5f
                        }
                    )
                )

                val camera2Info = Camera2CameraInfo.from(camera.cameraInfo)
                val focalLengths = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
                )
                val sensorSize = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
                )
                if (focalLengths != null && focalLengths.isNotEmpty() && sensorSize != null) {
                    val portraitVerticalSensorMm = maxOf(sensorSize.width, sensorSize.height)
                    val fov = OrientationMath.computeVerticalFovDeg(
                        focalLengthMm = focalLengths[0],
                        sensorHeightMm = portraitVerticalSensorMm
                    )
                    onVerticalFovDetected(fov)
                }
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            disposed = true
            boundCamera = null
            runCatching { boundProvider?.unbindAll() }
            runCatching { analysisExecutor?.shutdownNow() }
            glView.queueEvent {
                glView.sphereRenderer.releaseCameraSurface()
            }
        }
    }

    // Apply live zoom ratio
    LaunchedEffect(boundCamera, zoomRatio) {
        val cam = boundCamera ?: return@LaunchedEffect
        val maxZ = (cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f).coerceAtLeast(1f)
        runCatching { cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(1f, maxZ)) }
    }

    // Apply live Torch (flashlight) state
    LaunchedEffect(boundCamera, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    // Apply live Exposure Compensation (EV) index
    LaunchedEffect(boundCamera, exposureIndex) {
        val cam = boundCamera ?: return@LaunchedEffect
        val expState = cam.cameraInfo.exposureState
        if (expState.isExposureCompensationSupported) {
            val clamped = exposureIndex.coerceIn(
                expState.exposureCompensationRange.lower,
                expState.exposureCompensationRange.upper
            )
            runCatching { cam.cameraControl.setExposureCompensationIndex(clamped) }
        }
    }
}
