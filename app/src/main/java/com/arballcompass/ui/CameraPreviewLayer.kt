package com.arballcompass.ui

import android.hardware.camera2.CameraCharacteristics
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.arballcompass.gl.SphereCompassGLView
import com.arballcompass.sensor.OrientationMath

/**
 * Headless CameraX binder that streams the live rear camera directly into
 * SphereCompassGLView's OpenGL ES 3.0 SurfaceTexture (GL_TEXTURE_EXTERNAL_OES),
 * guaranteeing zero black-screen Z-order issues across all Android devices.
 *
 * Also reads physical rear lens optics to report portrait vertical FOV for accurate AR alignment.
 */
@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraPreviewLayer(
    glView: SphereCompassGLView,
    surfaceGeneration: Int,
    onVerticalFovDetected: (Float?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, glView, surfaceGeneration) {
        if (surfaceGeneration <= 0) {
            return@DisposableEffect onDispose {}
        }

        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var disposed = false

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
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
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
            runCatching { boundProvider?.unbindAll() }
            glView.queueEvent {
                glView.sphereRenderer.releaseCameraSurface()
            }
        }
    }
}
