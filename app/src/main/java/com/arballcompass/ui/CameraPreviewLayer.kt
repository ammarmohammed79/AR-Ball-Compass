package com.arballcompass.ui

import android.hardware.camera2.CameraCharacteristics
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.arballcompass.sensor.OrientationMath

/**
 * Live rear CameraX feed rendered behind the transparent OpenGL ES 3D Compass Sphere.
 * Also reads physical camera optics to report vertical portrait FOV for accurate AR alignment.
 */
@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraPreviewLayer(
    onVerticalFovDetected: (Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            // COMPATIBLE uses TextureView so the translucent GLSurfaceView reliably composites above it
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null

        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                boundProvider = cameraProvider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )

                // Estimate portrait vertical FOV from rear camera lens focal length & sensor size
                val camera2Info = Camera2CameraInfo.from(camera.cameraInfo)
                val focalLengths = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
                )
                val sensorSize = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
                )
                if (focalLengths != null && focalLengths.isNotEmpty() && sensorSize != null) {
                    // Most rear mobile sensors are landscape-mounted (width > height), so portrait
                    // vertical FOV corresponds to the sensor's longer dimension.
                    val portraitVerticalSensorMm = maxOf(sensorSize.width, sensorSize.height)
                    val fov = OrientationMath.computeVerticalFovDeg(
                        focalLengthMm = focalLengths[0],
                        sensorHeightMm = portraitVerticalSensorMm
                    )
                    onVerticalFovDetected(fov)
                }
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { boundProvider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}
