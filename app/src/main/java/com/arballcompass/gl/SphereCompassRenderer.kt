package com.arballcompass.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.NorthMode
import com.arballcompass.model.SphereTheme
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs

/**
 * OpenGL ES 3.0 Renderer that places the viewer at the center (0, 0, 0) inside a
 * 3D Spherical AR Compass driven strictly by real device orientation sensors.
 *
 * When live CameraX is active, the GL surface clears to 100% transparent so the real
 * horizon from the rear camera is seen directly inside the 3D sphere. When camera is off,
 * it renders a crisp Light / White backdrop.
 */
class SphereCompassRenderer : GLSurfaceView.Renderer {

    private var lineProgram = 0
    private var lineMvpHandle = 0
    private var lineColorHandle = 0

    private var labelProgram = 0
    private var labelMvpHandle = 0
    private var labelTextureHandle = 0
    private var labelAlphaHandle = 0

    private lateinit var geometry: SphereGeometryBuilder.GeometryBuffers
    private lateinit var labels: LabelAtlasGenerator.LabelMeshes
    private val cameraBackground = CameraBackgroundGlLayer()
    private val cityLayer = CityOverlayGlLayer()

    private val surfaceGenerationCounter = java.util.concurrent.atomic.AtomicInteger(0)

    @Volatile
    var onGlSurfaceReady: ((Int) -> Unit)? = null

    fun currentSurfaceGeneration(): Int = surfaceGenerationCounter.get()

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val modelMatrix = FloatArray(16)
    private val trueNorthModelMatrix = FloatArray(16)
    private val trueNorthMvpMatrix = FloatArray(16)
    private val secondaryModelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val matrixLock = Any()
    private val latestViewMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    @Volatile
    private var settings: CompassSettings = CompassSettings()

    @Volatile
    private var isLiveCameraActive: Boolean = true

    @Volatile
    private var declinationDeg: Float = 0f

    @Volatile
    private var hasLocationFix: Boolean = false

    @Volatile
    private var detectedCameraFovDeg: Float? = null

    private var currentSphereZRotDeg: Float = 0f

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var activeFovDeg = 62f

    fun updateViewMatrix(rowMajorRotationMatrix: FloatArray) {
        synchronized(matrixLock) {
            System.arraycopy(rowMajorRotationMatrix, 0, latestViewMatrix, 0, 16)
        }
    }

    fun updateSettings(newSettings: CompassSettings, liveCameraActive: Boolean) {
        settings = newSettings
        isLiveCameraActive = liveCameraActive
    }

    fun updateLocationDeclination(declination: Float, hasFix: Boolean) {
        declinationDeg = declination
        hasLocationFix = hasFix
    }

    fun updateDetectedCameraFov(fovDeg: Float?) {
        detectedCameraFovDeg = fovDeg
    }

    fun updateCityMarkers(
        markers: List<com.arballcompass.model.ResolvedCityMarker>,
        distanceUnit: com.arballcompass.model.DistanceUnit
    ) {
        cityLayer.updateMarkers(markers, distanceUnit)
    }

    fun attachCameraSurfaceRequest(
        request: androidx.camera.core.SurfaceRequest,
        callbackExecutor: java.util.concurrent.Executor
    ) {
        cameraBackground.attachSurfaceRequest(request, callbackExecutor)
    }

    fun releaseCameraSurface() {
        cameraBackground.releaseSurfaceTexture()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        lineProgram = ShaderProgram.buildProgram(
            ShaderProgram.LINE_VERTEX_SHADER,
            ShaderProgram.LINE_FRAGMENT_SHADER
        )
        lineMvpHandle = GLES30.glGetUniformLocation(lineProgram, "uMvpMatrix")
        lineColorHandle = GLES30.glGetUniformLocation(lineProgram, "uColor")

        labelProgram = ShaderProgram.buildProgram(
            ShaderProgram.LABEL_VERTEX_SHADER,
            ShaderProgram.LABEL_FRAGMENT_SHADER
        )
        labelMvpHandle = GLES30.glGetUniformLocation(labelProgram, "uMvpMatrix")
        labelTextureHandle = GLES30.glGetUniformLocation(labelProgram, "uTexture")
        labelAlphaHandle = GLES30.glGetUniformLocation(labelProgram, "uAlpha")

        cameraBackground.initGl()
        geometry = SphereGeometryBuilder.build()
        labels = LabelAtlasGenerator.createLabelMeshes()
        cityLayer.initGl()
        val gen = surfaceGenerationCounter.incrementAndGet()
        onGlSurfaceReady?.invoke(gen)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
        updateProjectionMatrix(resolveEffectiveFov())
    }

    private fun resolveEffectiveFov(): Float {
        val currentSettings = settings
        val target = if (currentSettings.autoMatchCameraFov && detectedCameraFovDeg != null) {
            detectedCameraFovDeg!!
        } else {
            currentSettings.fovDegrees
        }
        return target.coerceIn(38f, 92f)
    }

    private fun updateProjectionMatrix(fovDeg: Float) {
        activeFovDeg = fovDeg
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, fovDeg, aspect, 0.1f, 50.0f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val currentSettings = settings
        val liveCamera = isLiveCameraActive
        val targetFov = resolveEffectiveFov()
        if (abs(targetFov - activeFovDeg) > 0.1f) {
            updateProjectionMatrix(targetFov)
        }

        if (liveCamera) {
            GLES30.glClearColor(0.04f, 0.06f, 0.10f, 1.0f)
        } else {
            GLES30.glClearColor(0.965f, 0.976f, 0.992f, 1.0f)
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        // --- PASS 0: Live Rear Camera Feed inside OpenGL ES 3.0 ---
        if (liveCamera) {
            cameraBackground.draw(viewportWidth, viewportHeight)
        }

        synchronized(matrixLock) {
            System.arraycopy(latestViewMatrix, 0, viewMatrix, 0, 16)
        }

        val targetZRot = OrientationMath.sphereModelZRotationDeg(
            declinationDeg = declinationDeg,
            northMode = currentSettings.northMode,
            hasLocationFix = hasLocationFix
        )
        currentSphereZRotDeg += (targetZRot - currentSphereZRotDeg) * 0.14f
        if (abs(targetZRot - currentSphereZRotDeg) < 0.02f) {
            currentSphereZRotDeg = targetZRot
        }

        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, currentSphereZRotDeg, 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        val opacity = currentSettings.gridOpacity.coerceIn(0.2f, 1.0f)
        val primaryColor = resolvePrimaryLineColor(currentSettings.sphereTheme, liveCamera)
        val horizonColor = resolveHorizonLineColor(currentSettings.sphereTheme, liveCamera)
        val northColor = floatArrayOf(0.92f, 0.18f, 0.22f, 0.98f)

        // --- PASS 1: 3D Spherical Wireframe Grid ---
        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, mvpMatrix, 0)

        drawLines(
            buffer = geometry.minorMeridiansBuffer,
            vertexCount = geometry.minorMeridiansVertexCount,
            lineWidth = 1.8f,
            rgba = primaryColor,
            alphaScale = opacity * 0.65f
        )

        if (currentSettings.showElevationRings) {
            drawLines(
                buffer = geometry.elevationRingsBuffer,
                vertexCount = geometry.elevationRingsVertexCount,
                lineWidth = 1.6f,
                rgba = primaryColor,
                alphaScale = opacity * 0.58f
            )
            drawLines(
                buffer = geometry.polarCapsBuffer,
                vertexCount = geometry.polarCapsVertexCount,
                lineWidth = 2.4f,
                rgba = horizonColor,
                alphaScale = opacity * 0.80f
            )
        }

        drawLines(
            buffer = geometry.cardinalMeridiansBuffer,
            vertexCount = geometry.cardinalMeridiansVertexCount,
            lineWidth = 2.8f,
            rgba = horizonColor,
            alphaScale = opacity * 0.82f
        )

        drawLines(
            buffer = geometry.horizonBuffer,
            vertexCount = geometry.horizonVertexCount,
            lineWidth = 4.2f,
            rgba = horizonColor,
            alphaScale = opacity
        )
        drawLines(
            buffer = geometry.horizonTicksBuffer,
            vertexCount = geometry.horizonTicksVertexCount,
            lineWidth = 2.6f,
            rgba = horizonColor,
            alphaScale = opacity * 0.90f
        )

        drawLines(
            buffer = geometry.northMeridianBuffer,
            vertexCount = geometry.northMeridianVertexCount,
            lineWidth = 4.6f,
            rgba = northColor,
            alphaScale = opacity
        )

        val showSecondary = currentSettings.showSecondaryNorthMarker &&
            hasLocationFix &&
            abs(declinationDeg) >= 0.3f

        if (showSecondary) {
            val secondaryZRot = if (currentSettings.northMode == NorthMode.TRUE_NORTH) {
                0f
            } else {
                declinationDeg
            }
            Matrix.setIdentityM(secondaryModelMatrix, 0)
            Matrix.rotateM(secondaryModelMatrix, 0, secondaryZRot, 0f, 0f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, secondaryModelMatrix, 0)
            GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, mvpMatrix, 0)

            val secondaryColor = if (currentSettings.northMode == NorthMode.TRUE_NORTH) {
                floatArrayOf(0.85f, 0.47f, 0.02f, 0.96f) // Amber for MN
            } else {
                floatArrayOf(0.02f, 0.59f, 0.41f, 0.96f) // Emerald for TN
            }
            drawLines(
                buffer = geometry.secondaryNorthMarkerBuffer,
                vertexCount = geometry.secondaryNorthMarkerVertexCount,
                lineWidth = 3.2f,
                rgba = secondaryColor,
                alphaScale = opacity
            )
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        }

        // --- PASS 2: 3D Interior Textured Labels ---
        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, mvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, labels.textureId)
        GLES30.glUniform1i(labelTextureHandle, 0)

        drawLabels(labels.cardinalBuffer, labels.cardinalVertexCount, opacity.coerceAtLeast(0.70f))

        if (currentSettings.showDegreeLabels) {
            drawLabels(labels.degreeBuffer, labels.degreeVertexCount, opacity * 0.92f)
        }

        if (currentSettings.showElevationRings) {
            drawLabels(labels.elevationBuffer, labels.elevationVertexCount, opacity * 0.88f)
        }

        if (showSecondary) {
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, secondaryModelMatrix, 0)
            GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, mvpMatrix, 0)
            val secondaryBuf = if (currentSettings.northMode == NorthMode.TRUE_NORTH) {
                labels.secondaryMnBuffer
            } else {
                labels.secondaryTnBuffer
            }
            drawLabels(secondaryBuf, 6, opacity)
        }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        // --- PASS 3: Geographic Cities (Horizon Range Cities & Straight Target Sight-Lines) ---
        // Always anchored to geographic True North (+declinationDeg) so physical cities
        // stay locked onto the real horizon regardless of True vs Magnetic compass dial mode.
        cityLayer.syncIfNeeded()
        val geoZRot = if (hasLocationFix) declinationDeg else 0f
        Matrix.setIdentityM(trueNorthModelMatrix, 0)
        Matrix.rotateM(trueNorthModelMatrix, 0, geoZRot, 0f, 0f, 1f)
        Matrix.multiplyMM(trueNorthMvpMatrix, 0, vpMatrix, 0, trueNorthModelMatrix, 0)

        cityLayer.drawLines(
            lineProgram = lineProgram,
            mvpHandle = lineMvpHandle,
            colorHandle = lineColorHandle,
            trueNorthMvpMatrix = trueNorthMvpMatrix,
            opacity = opacity,
            isLiveCamera = liveCamera
        )
        cityLayer.drawLabels(
            labelProgram = labelProgram,
            mvpHandle = labelMvpHandle,
            textureHandle = labelTextureHandle,
            alphaHandle = labelAlphaHandle,
            trueNorthMvpMatrix = trueNorthMvpMatrix,
            opacity = opacity
        )
    }

    private fun resolvePrimaryLineColor(theme: SphereTheme, liveCamera: Boolean): FloatArray {
        return if (liveCamera) {
            theme.primaryRgba
        } else {
            when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.01f, 0.52f, 0.78f, 0.52f)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(0.82f, 0.45f, 0.02f, 0.52f)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.02f, 0.58f, 0.40f, 0.52f)
            }
        }
    }

    private fun resolveHorizonLineColor(theme: SphereTheme, liveCamera: Boolean): FloatArray {
        return if (liveCamera) {
            theme.horizonRgba
        } else {
            when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.01f, 0.48f, 0.76f, 0.92f)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(0.80f, 0.42f, 0.02f, 0.92f)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.02f, 0.55f, 0.38f, 0.92f)
            }
        }
    }

    private fun drawLines(
        buffer: FloatBuffer,
        vertexCount: Int,
        lineWidth: Float,
        rgba: FloatArray,
        alphaScale: Float
    ) {
        GLES30.glLineWidth(lineWidth)
        GLES30.glUniform4f(
            lineColorHandle,
            rgba[0],
            rgba[1],
            rgba[2],
            (rgba[3] * alphaScale).coerceIn(0f, 1f)
        )
        buffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buffer)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, vertexCount)
        GLES30.glDisableVertexAttribArray(0)
    }

    private fun drawLabels(buffer: FloatBuffer, vertexCount: Int, alpha: Float) {
        val stride = 5 * 4
        GLES30.glUniform1f(labelAlphaHandle, alpha.coerceIn(0f, 1f))

        GLES30.glEnableVertexAttribArray(0)
        buffer.position(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, buffer)

        GLES30.glEnableVertexAttribArray(1)
        buffer.position(3)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, buffer)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
    }
}
