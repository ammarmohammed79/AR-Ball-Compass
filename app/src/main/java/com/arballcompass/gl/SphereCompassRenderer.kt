package com.arballcompass.gl

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import androidx.camera.core.SurfaceRequest
import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.StarCatalog
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.NorthMode
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.OrientationMath
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.EnumMap
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.tan

/**
 * Unified OpenGL ES 3.0 Renderer combining:
 * - Pass 0: Live rear CameraX stream via GL_TEXTURE_EXTERNAL_OES (or crisp Digital Sky Mode when Camera Off)
 * - Pass 1: 3D Interior Compass Sphere wireframe (7 3D Layouts x 9 Color Themes, Light/White & Night-Vision Red)
 * - Pass 2: 3D Interior Cardinals, Degrees, Elevation & Polar labels
 * - Pass 3: Polaris, Bright Navigational Stars & Constellations (True North aligned)
 * - Pass 4: Vivid 3D Ribbon Sun & Moon 24h Diurnal Paths + Sunrise/Sunset Horizon Markers
 * - Pass 5: Content-fitted Anti-Overlap Cities, True-Elevation Peaks, Qibla, Waypoints & Backtrack Trail
 * - Dynamic optical FOV sync with CameraX pinch-to-zoom + 30 FPS Battery Saver Eco Mode + AR Frame Capture
 */
class SphereCompassRenderer : GLSurfaceView.Renderer {

    private var lineProgram = 0
    private var lineMvpHandle = 0
    private var lineColorHandle = 0

    private var labelProgram = 0
    private var labelMvpHandle = 0
    private var labelTextureHandle = 0
    private var labelAlphaHandle = 0

    private val geometryCache = EnumMap<SphereLayout, SphereGeometryBuilder.GeometryBuffers>(SphereLayout::class.java)
    private lateinit var labels: LabelAtlasGenerator.LabelMeshes
    private val cameraBackground = CameraBackgroundGlLayer()
    private val starLayer = StarOverlayGlLayer()
    private val celestialLayer = CelestialGlLayer()
    private val cityLayer = CityOverlayGlLayer()

    private val surfaceGenerationCounter = AtomicInteger(0)
    private val pendingCaptureCallback = AtomicReference<((Bitmap) -> Unit)?>(null)

    @Volatile
    var onGlSurfaceReady: ((Int) -> Unit)? = null

    fun currentSurfaceGeneration(): Int = surfaceGenerationCounter.get()

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val pitchOffsetMatrix = FloatArray(16)
    private val adjustedViewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val trueNorthModelMatrix = FloatArray(16)
    private val trueNorthMvpMatrix = FloatArray(16)
    private val secondaryModelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val matrixLock = Any()
    private val latestViewMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    private val hitTestLock = Any()
    private val latestTrueNorthMvp = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private var latestViewportW = 1
    private var latestViewportH = 1

    @Volatile
    private var settings: CompassSettings = CompassSettings()

    @Volatile
    private var isLiveCameraActive: Boolean = true

    @Volatile
    private var declinationDeg: Float = 0f

    @Volatile
    private var hasLocationFix: Boolean = false

    @Volatile
    private var observerLatitudeDeg: Double = 33.3152

    private var cachedEquatorLatDeg: Double = Double.NaN
    private var celestialEquatorAboveBuf: FloatBuffer? = null
    private var celestialEquatorAboveCount: Int = 0
    private var celestialEquatorBelowBuf: FloatBuffer? = null
    private var celestialEquatorBelowCount: Int = 0

    @Volatile
    private var detectedCameraFovDeg: Float? = null

    @Volatile
    private var cameraZoomRatio: Float = 1f

    @Volatile
    private var courseLockTrueAzimuthDeg: Float? = null

    @Volatile
    private var courseLockOffCourse: Boolean = false

    @Volatile
    private var isFrozen: Boolean = false

    private var cachedCourseAzimuthDeg: Float = Float.NaN
    private var courseCorridorBuffer: FloatBuffer? = null
    private var courseCorridorVertexCount: Int = 0
    private var courseCenterLineBuffer: FloatBuffer? = null
    private var courseCenterLineVertexCount: Int = 0

    private var currentSphereZRotDeg: Float = 0f
    private var viewportWidth = 1
    private var viewportHeight = 1
    private var activeFovDeg = 62f
    private var lastFrameStartMs = 0L

    fun setFrozen(frozen: Boolean) {
        isFrozen = frozen
    }

    fun findTappedMarker(
        tapX: Float,
        tapY: Float,
        markers: List<ResolvedCityMarker>,
        maxHitRadiusPx: Float = 104f
    ): ResolvedCityMarker? {
        if (markers.isEmpty()) return null
        val mvpCopy = FloatArray(16)
        val w: Int
        val h: Int
        synchronized(hitTestLock) {
            System.arraycopy(latestTrueNorthMvp, 0, mvpCopy, 0, 16)
            w = latestViewportW
            h = latestViewportH
        }
        return com.arballcompass.geo.GeoMath.findNearestTappedMarker(
            tapX = tapX,
            tapY = tapY,
            markers = markers,
            labelRadius = SphereGeometryBuilder.SPHERE_RADIUS * 0.965f,
            columnMajorMvp = mvpCopy,
            viewportWidth = w,
            viewportHeight = h,
            maxHitRadiusPx = maxHitRadiusPx
        )
    }

    fun updateViewMatrix(rowMajorRotationMatrix: FloatArray) {
        synchronized(matrixLock) {
            System.arraycopy(rowMajorRotationMatrix, 0, latestViewMatrix, 0, 16)
        }
    }

    fun updateSettings(newSettings: CompassSettings, liveCameraActive: Boolean) {
        settings = newSettings
        isLiveCameraActive = liveCameraActive
    }

    fun updateLocationDeclination(declination: Float, hasFix: Boolean, latitudeDeg: Double = observerLatitudeDeg) {
        declinationDeg = declination
        hasLocationFix = hasFix
        if (hasFix) {
            observerLatitudeDeg = latitudeDeg
        }
    }

    fun updateDetectedCameraFov(fovDeg: Float?) {
        detectedCameraFovDeg = fovDeg
    }

    fun updateCameraZoom(zoomRatio: Float) {
        cameraZoomRatio = zoomRatio.coerceIn(1f, 4f)
    }

    fun updateCourseLock(trueAzimuthDeg: Float?, isOffCourse: Boolean) {
        courseLockTrueAzimuthDeg = trueAzimuthDeg
        courseLockOffCourse = isOffCourse
    }

    fun updateCityMarkers(
        markers: List<ResolvedCityMarker>,
        distanceUnit: DistanceUnit,
        cityLanguage: CityNameLanguage,
        zoomRatio: Float,
        trailPoints: List<CityOverlayGlLayer.TrailBearingPoint> = emptyList(),
        highContrast: Boolean = false,
        labelScaleFactor: Float = 1f
    ) {
        cityLayer.updateMarkers(markers, distanceUnit, cityLanguage, zoomRatio, trailPoints, highContrast, labelScaleFactor)
    }

    fun updateCelestial(
        snapshot: CelestialMath.CelestialSnapshot?,
        cityLanguage: CityNameLanguage,
        zoomRatio: Float,
        thicknessScale: Float = 1f
    ) {
        celestialLayer.updateCelestial(snapshot, cityLanguage, zoomRatio, thicknessScale)
    }

    fun updateStars(
        sky: StarCatalog.StarSkySnapshot?,
        cityLanguage: CityNameLanguage,
        zoomRatio: Float
    ) {
        starLayer.updateStars(sky, cityLanguage, zoomRatio)
    }

    fun requestFrameCapture(onCaptured: (Bitmap) -> Unit) {
        pendingCaptureCallback.set(onCaptured)
    }

    fun attachCameraSurfaceRequest(request: SurfaceRequest, callbackExecutor: Executor) {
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
        geometryCache.clear()
        geometryCache[SphereLayout.CLASSIC_WIREFRAME] = SphereGeometryBuilder.build(SphereLayout.CLASSIC_WIREFRAME)
        labels = LabelAtlasGenerator.createLabelMeshes()
        starLayer.initGl()
        celestialLayer.initGl()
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
        val baseFov = if (currentSettings.autoMatchCameraFov && detectedCameraFovDeg != null) {
            detectedCameraFovDeg!!
        } else {
            currentSettings.fovDegrees
        }.coerceIn(38f, 92f)

        val zoom = cameraZoomRatio.coerceIn(1f, 4f)
        if (zoom <= 1.01f) return baseFov

        // Exact optical pinhole zoom formula: fov_zoomed = 2 * atan(tan(fov/2) / zoom)
        val halfRad = Math.toRadians((baseFov * 0.5f).toDouble())
        val zoomedDeg = Math.toDegrees(2.0 * atan(tan(halfRad) / zoom.toDouble())).toFloat()
        return zoomedDeg.coerceIn(12f, 92f)
    }

    private fun updateProjectionMatrix(fovDeg: Float) {
        activeFovDeg = fovDeg
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, fovDeg, aspect, 0.1f, 50.0f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val currentSettings = settings

        // Optional 30 FPS Battery Saver Eco Mode frame pacing
        if (currentSettings.ecoMode30Fps) {
            val now = SystemClock.elapsedRealtime()
            val elapsed = now - lastFrameStartMs
            val targetMs = 33L
            if (elapsed in 0 until targetMs) {
                runCatching { Thread.sleep(targetMs - elapsed) }
            }
            lastFrameStartMs = SystemClock.elapsedRealtime()
        }

        val liveCamera = isLiveCameraActive
        val nightRed = currentSettings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED
        val highContrast = currentSettings.highContrastMode
        val targetFov = resolveEffectiveFov()
        if (abs(targetFov - activeFovDeg) > 0.08f) {
            updateProjectionMatrix(targetFov)
        }

        when {
            nightRed -> GLES30.glClearColor(0.05f, 0.008f, 0.008f, 1.0f)
            liveCamera -> GLES30.glClearColor(0.04f, 0.06f, 0.10f, 1.0f)
            // Digital Sky Mode (Camera Off): crisp airy daylight sky tone
            else -> GLES30.glClearColor(0.925f, 0.960f, 0.995f, 1.0f)
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        val frozen = isFrozen

        // --- PASS 0: Live Rear Camera Feed inside OpenGL ES 3.0 ---
        if (liveCamera) {
            cameraBackground.draw(viewportWidth, viewportHeight, frozen = frozen)
        }

        if (!frozen) {
            synchronized(matrixLock) {
                System.arraycopy(latestViewMatrix, 0, viewMatrix, 0, 16)
            }
        }

        val manualPitch = currentSettings.manualPitchOffsetDeg.coerceIn(-25f, 25f)
        val effectiveView = if (abs(manualPitch) > 0.05f) {
            Matrix.setIdentityM(pitchOffsetMatrix, 0)
            Matrix.rotateM(pitchOffsetMatrix, 0, -manualPitch, 1f, 0f, 0f)
            Matrix.multiplyMM(adjustedViewMatrix, 0, pitchOffsetMatrix, 0, viewMatrix, 0)
            adjustedViewMatrix
        } else {
            viewMatrix
        }

        val manualHeading = currentSettings.manualHeadingOffsetDeg.coerceIn(-60f, 60f)
        if (!frozen) {
            val targetZRot = OrientationMath.sphereModelZRotationDeg(
                declinationDeg = declinationDeg,
                northMode = currentSettings.northMode,
                hasLocationFix = hasLocationFix
            ) + manualHeading
            currentSphereZRotDeg += (targetZRot - currentSphereZRotDeg) * 0.14f
            if (abs(targetZRot - currentSphereZRotDeg) < 0.02f) {
                currentSphereZRotDeg = targetZRot
            }
        }

        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, effectiveView, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, currentSphereZRotDeg, 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        val geometry = geometryCache.getOrPut(currentSettings.sphereLayout) {
            SphereGeometryBuilder.build(currentSettings.sphereLayout)
        }
        val opacity = if (highContrast) 1.0f else currentSettings.gridOpacity.coerceIn(0.2f, 1.0f)
        val primaryColor = resolvePrimaryLineColor(currentSettings.sphereTheme, liveCamera, nightRed, highContrast)
        val horizonColor = resolveHorizonLineColor(currentSettings.sphereTheme, liveCamera, nightRed, highContrast)
        val northColor = if (nightRed) {
            floatArrayOf(1.0f, 0.20f, 0.20f, 1.0f)
        } else {
            currentSettings.sphereTheme.northRgba
        }
        val haloColor = floatArrayOf(0f, 0f, 0f, 0.68f)

        // --- PASS 1: 3D Spherical Wireframe Grid ---
        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, mvpMatrix, 0)

        if (highContrast && !nightRed) {
            drawLines(geometry.minorMeridiansBuffer, geometry.minorMeridiansVertexCount, 4.2f, haloColor, 0.55f)
        }
        drawLines(
            buffer = geometry.minorMeridiansBuffer,
            vertexCount = geometry.minorMeridiansVertexCount,
            lineWidth = if (highContrast) 3.0f else 1.8f,
            rgba = primaryColor,
            alphaScale = if (highContrast) 0.96f else opacity * 0.68f
        )

        if (currentSettings.showElevationRings || currentSettings.sphereLayout == SphereLayout.AVIATION_LADDER || currentSettings.sphereLayout == SphereLayout.TACTICAL_RADAR) {
            if (highContrast && !nightRed) {
                drawLines(geometry.elevationRingsBuffer, geometry.elevationRingsVertexCount, 4.0f, haloColor, 0.52f)
            }
            drawLines(
                buffer = geometry.elevationRingsBuffer,
                vertexCount = geometry.elevationRingsVertexCount,
                lineWidth = if (highContrast) 3.0f else 1.8f,
                rgba = primaryColor,
                alphaScale = if (highContrast) 0.94f else opacity * 0.64f
            )
            drawLines(
                buffer = geometry.polarCapsBuffer,
                vertexCount = geometry.polarCapsVertexCount,
                lineWidth = if (highContrast) 3.6f else 2.4f,
                rgba = horizonColor,
                alphaScale = if (highContrast) 1.0f else opacity * 0.80f
            )
        }

        // Accent rings (e.g., Golden 23.5° Tilted Ecliptic ring in Celestial Astrolabe layout)
        if (geometry.accentRingsVertexCount > 0) {
            val eclipticColor = if (nightRed) floatArrayOf(1.0f, 0.35f, 0.25f, 0.95f) else floatArrayOf(0.98f, 0.75f, 0.14f, 0.95f)
            if (highContrast && !nightRed) {
                drawLines(geometry.accentRingsBuffer, geometry.accentRingsVertexCount, 6.2f, haloColor, 0.75f)
            }
            drawLines(
                buffer = geometry.accentRingsBuffer,
                vertexCount = geometry.accentRingsVertexCount,
                lineWidth = if (highContrast) 4.4f else 3.2f,
                rgba = eclipticColor,
                alphaScale = opacity
            )
        }

        if (highContrast && !nightRed) {
            drawLines(geometry.cardinalMeridiansBuffer, geometry.cardinalMeridiansVertexCount, 5.6f, haloColor, 0.72f)
        }
        drawLines(
            buffer = geometry.cardinalMeridiansBuffer,
            vertexCount = geometry.cardinalMeridiansVertexCount,
            lineWidth = if (highContrast) 4.2f else 2.8f,
            rgba = horizonColor,
            alphaScale = if (highContrast) 1.0f else opacity * 0.82f
        )

        if (highContrast && !nightRed) {
            drawLines(geometry.horizonBuffer, geometry.horizonVertexCount, 7.6f, haloColor, 0.78f)
            drawLines(geometry.horizonTicksBuffer, geometry.horizonTicksVertexCount, 5.2f, haloColor, 0.72f)
        }
        drawLines(
            buffer = geometry.horizonBuffer,
            vertexCount = geometry.horizonVertexCount,
            lineWidth = if (highContrast) 5.8f else 4.2f,
            rgba = horizonColor,
            alphaScale = opacity
        )
        drawLines(
            buffer = geometry.horizonTicksBuffer,
            vertexCount = geometry.horizonTicksVertexCount,
            lineWidth = if (highContrast) 3.8f else 2.6f,
            rgba = horizonColor,
            alphaScale = if (highContrast) 1.0f else opacity * 0.90f
        )

        if (highContrast && !nightRed) {
            drawLines(geometry.northMeridianBuffer, geometry.northMeridianVertexCount, 8.0f, haloColor, 0.80f)
        }
        drawLines(
            buffer = geometry.northMeridianBuffer,
            vertexCount = geometry.northMeridianVertexCount,
            lineWidth = if (highContrast) 6.2f else 4.6f,
            rgba = northColor,
            alphaScale = opacity
        )

        val showSecondary = currentSettings.showSecondaryNorthMarker &&
            hasLocationFix &&
            abs(declinationDeg) >= 0.3f

        if (showSecondary) {
            val secondaryZRot = (if (currentSettings.northMode == NorthMode.TRUE_NORTH) 0f else declinationDeg) + manualHeading
            Matrix.setIdentityM(secondaryModelMatrix, 0)
            Matrix.rotateM(secondaryModelMatrix, 0, secondaryZRot, 0f, 0f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, secondaryModelMatrix, 0)
            GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, mvpMatrix, 0)

            val secondaryColor = when {
                nightRed -> floatArrayOf(0.95f, 0.25f, 0.20f, 0.98f)
                currentSettings.northMode == NorthMode.TRUE_NORTH -> floatArrayOf(0.95f, 0.56f, 0.04f, 0.98f)
                else -> floatArrayOf(0.04f, 0.74f, 0.52f, 0.98f)
            }
            drawLines(
                buffer = geometry.secondaryNorthMarkerBuffer,
                vertexCount = geometry.secondaryNorthMarkerVertexCount,
                lineWidth = if (highContrast) 4.4f else 3.2f,
                rgba = secondaryColor,
                alphaScale = opacity
            )
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        }

        // --- PASS 2: 3D Interior Compass Labels ---
        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, mvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, labels.textureId)
        GLES30.glUniform1i(labelTextureHandle, 0)

        drawLabels(labels.cardinalBuffer, labels.cardinalVertexCount, if (highContrast) 1.0f else opacity.coerceAtLeast(0.70f))

        if (currentSettings.showDegreeLabels) {
            drawLabels(labels.degreeBuffer, labels.degreeVertexCount, if (highContrast) 1.0f else opacity * 0.92f)
        }

        if (currentSettings.showElevationRings) {
            drawLabels(labels.elevationBuffer, labels.elevationVertexCount, if (highContrast) 1.0f else opacity * 0.88f)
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

        // Compute True North MVP for real-world celestial, star, course & geographic layers
        val geoZRot = (if (hasLocationFix) declinationDeg else 0f) + manualHeading
        Matrix.setIdentityM(trueNorthModelMatrix, 0)
        Matrix.rotateM(trueNorthModelMatrix, 0, geoZRot, 0f, 0f, 1f)
        Matrix.multiplyMM(trueNorthMvpMatrix, 0, vpMatrix, 0, trueNorthModelMatrix, 0)

        synchronized(hitTestLock) {
            System.arraycopy(trueNorthMvpMatrix, 0, latestTrueNorthMvp, 0, 16)
            latestViewportW = viewportWidth
            latestViewportH = viewportHeight
        }

        // --- PASS 2B: 3D Course Lock Corridor (±10° guide rails & center course gate) ---
        drawCourseLockCorridor(
            trueNorthMvp = trueNorthMvpMatrix,
            opacity = opacity,
            nightRed = nightRed,
            highContrast = highContrast
        )

        // --- PASS 3: Polaris & Bright Stars Overlay ---
        if (currentSettings.showStarsOverlay && hasLocationFix) {
            starLayer.syncIfNeeded()
            starLayer.draw(
                lineProgram = lineProgram,
                lineMvpHandle = lineMvpHandle,
                lineColorHandle = lineColorHandle,
                labelProgram = labelProgram,
                labelMvpHandle = labelMvpHandle,
                labelTextureHandle = labelTextureHandle,
                labelAlphaHandle = labelAlphaHandle,
                trueNorthMvpMatrix = trueNorthMvpMatrix,
                opacity = opacity,
                nightVisionRed = nightRed
            )
        }

        // --- PASS 3.5: Celestial Equator 3D Dashed Great Circle (#10) ---
        if (currentSettings.showCelestialEquator) {
            drawCelestialEquator(
                trueNorthMvp = trueNorthMvpMatrix,
                opacity = opacity,
                nightRed = nightRed,
                highContrast = highContrast
            )
        }

        // --- PASS 4: Vivid Sun & Moon Diurnal Ribbons + Sunrise/Sunset Horizon Markers ---
        if (currentSettings.showSunMoonPath && hasLocationFix) {
            celestialLayer.syncIfNeeded()
            celestialLayer.draw(
                lineProgram = lineProgram,
                lineMvpHandle = lineMvpHandle,
                lineColorHandle = lineColorHandle,
                labelProgram = labelProgram,
                labelMvpHandle = labelMvpHandle,
                labelTextureHandle = labelTextureHandle,
                labelAlphaHandle = labelAlphaHandle,
                trueNorthMvpMatrix = trueNorthMvpMatrix,
                opacity = opacity,
                nightVisionRed = nightRed
            )
        }

        // --- PASS 5: Anti-Overlap Cities, Peaks, Landmarks, Airports, Qibla, Waypoints & Backtrack Trail ---
        cityLayer.syncIfNeeded()
        cityLayer.drawLines(
            lineProgram = lineProgram,
            mvpHandle = lineMvpHandle,
            colorHandle = lineColorHandle,
            trueNorthMvpMatrix = trueNorthMvpMatrix,
            opacity = opacity,
            isLiveCamera = liveCamera,
            nightVisionRed = nightRed,
            highContrast = highContrast
        )
        cityLayer.drawLabels(
            labelProgram = labelProgram,
            mvpHandle = labelMvpHandle,
            textureHandle = labelTextureHandle,
            alphaHandle = labelAlphaHandle,
            trueNorthMvpMatrix = trueNorthMvpMatrix,
            opacity = opacity,
            highContrast = highContrast
        )

        // --- Optional AR Frame Capture for Gallery Snapshot ---
        val captureCb = pendingCaptureCallback.getAndSet(null)
        if (captureCb != null && viewportWidth > 0 && viewportHeight > 0) {
            runCatching { readFramebufferBitmap(viewportWidth, viewportHeight) }
                .onSuccess { bmp -> captureCb(bmp) }
        }
    }

    private fun drawCelestialEquator(
        trueNorthMvp: FloatArray,
        opacity: Float,
        nightRed: Boolean,
        highContrast: Boolean
    ) {
        val lat = observerLatitudeDeg
        if (cachedEquatorLatDeg.isNaN() || abs(cachedEquatorLatDeg - lat) > 0.25) {
            cachedEquatorLatDeg = lat
            val pts = com.arballcompass.geo.V200ProMath.computeCelestialEquatorArc(lat, steps = 144)
            val r = SphereGeometryBuilder.SPHERE_RADIUS * 0.955f
            val aboveVerts = mutableListOf<Float>()
            val belowVerts = mutableListOf<Float>()
            for (i in 0 until pts.size - 1) {
                // Crisp dashed pattern (draw every even segment)
                if (i % 2 != 0) continue
                val a = pts[i]
                val b = pts[i + 1]
                val pA = OrientationMath.sphericalEnuToCartesian(a.azimuthDeg, a.altitudeDeg, r)
                val pB = OrientationMath.sphericalEnuToCartesian(b.azimuthDeg, b.altitudeDeg, r)
                if (a.altitudeDeg >= -1f || b.altitudeDeg >= -1f) {
                    aboveVerts.addAll(pA.toList()); aboveVerts.addAll(pB.toList())
                } else {
                    belowVerts.addAll(pA.toList()); belowVerts.addAll(pB.toList())
                }
            }
            celestialEquatorAboveBuf = if (aboveVerts.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(aboveVerts) else null
            celestialEquatorAboveCount = aboveVerts.size / 3
            celestialEquatorBelowBuf = if (belowVerts.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(belowVerts) else null
            celestialEquatorBelowCount = belowVerts.size / 3
        }

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, trueNorthMvp, 0)
        val aboveColor = if (nightRed) floatArrayOf(1.0f, 0.32f, 0.28f, 0.85f) else floatArrayOf(0.56f, 0.72f, 1.0f, 0.90f)
        val belowColor = if (nightRed) floatArrayOf(0.75f, 0.16f, 0.14f, 0.32f) else floatArrayOf(0.56f, 0.72f, 1.0f, 0.28f)

        celestialEquatorAboveBuf?.let { buf ->
            if (highContrast && !nightRed) {
                drawLines(buf, celestialEquatorAboveCount, 5.2f, floatArrayOf(0f, 0f, 0f, 0.65f), 1f)
            }
            drawLines(buf, celestialEquatorAboveCount, if (highContrast) 3.4f else 2.4f, aboveColor, opacity)
        }
        celestialEquatorBelowBuf?.let { buf ->
            drawLines(buf, celestialEquatorBelowCount, 1.5f, belowColor, opacity)
        }
    }

    private fun drawCourseLockCorridor(
        trueNorthMvp: FloatArray,
        opacity: Float,
        nightRed: Boolean,
        highContrast: Boolean
    ) {
        val courseAz = courseLockTrueAzimuthDeg ?: return
        if (cachedCourseAzimuthDeg.isNaN() || abs(cachedCourseAzimuthDeg - courseAz) > 0.05f) {
            cachedCourseAzimuthDeg = courseAz
            val r = SphereGeometryBuilder.SPHERE_RADIUS * 0.975f
            val leftAz = OrientationMath.normalizeDegrees(courseAz - 10f)
            val rightAz = OrientationMath.normalizeDegrees(courseAz + 10f)

            val railVerts = mutableListOf<Float>()
            // Left and right ±10° vertical corridor gate posts (-14° to +14° elevation)
            for (az in listOf(leftAz, rightAz)) {
                val pBot = OrientationMath.sphericalEnuToCartesian(az, -14f, r)
                val pTop = OrientationMath.sphericalEnuToCartesian(az, 14f, r)
                railVerts.addAll(pBot.toList()); railVerts.addAll(pTop.toList())
            }
            // Top & bottom gate crossbar segments
            for (el in listOf(-14f, 14f)) {
                val pL = OrientationMath.sphericalEnuToCartesian(leftAz, el, r)
                val pR = OrientationMath.sphericalEnuToCartesian(rightAz, el, r)
                railVerts.addAll(pL.toList()); railVerts.addAll(pR.toList())
            }
            // Ground perspective rails leading from viewer feet toward ±10° corridor posts
            val pLeftFoot = OrientationMath.sphericalEnuToCartesian(leftAz, -42f, 2.2f)
            val pLeftHor = OrientationMath.sphericalEnuToCartesian(leftAz, 0f, r)
            val pRightFoot = OrientationMath.sphericalEnuToCartesian(rightAz, -42f, 2.2f)
            val pRightHor = OrientationMath.sphericalEnuToCartesian(rightAz, 0f, r)
            railVerts.addAll(pLeftFoot.toList()); railVerts.addAll(pLeftHor.toList())
            railVerts.addAll(pRightFoot.toList()); railVerts.addAll(pRightHor.toList())

            val centerVerts = mutableListOf<Float>()
            val cBot = OrientationMath.sphericalEnuToCartesian(courseAz, -18f, r)
            val cTop = OrientationMath.sphericalEnuToCartesian(courseAz, 18f, r)
            centerVerts.addAll(cBot.toList()); centerVerts.addAll(cTop.toList())
            val cFoot = OrientationMath.sphericalEnuToCartesian(courseAz, -45f, 2.0f)
            val cHor = OrientationMath.sphericalEnuToCartesian(courseAz, 0f, r)
            centerVerts.addAll(cFoot.toList()); centerVerts.addAll(cHor.toList())

            courseCorridorBuffer = SphereGeometryBuilder.toFloatBuffer(railVerts)
            courseCorridorVertexCount = railVerts.size / 3
            courseCenterLineBuffer = SphereGeometryBuilder.toFloatBuffer(centerVerts)
            courseCenterLineVertexCount = centerVerts.size / 3
        }

        val railBuf = courseCorridorBuffer ?: return
        val centerBuf = courseCenterLineBuffer ?: return
        val offCourse = courseLockOffCourse

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, trueNorthMvp, 0)

        val corridorColor = when {
            nightRed -> floatArrayOf(1.0f, 0.25f, 0.22f, 0.96f)
            offCourse -> floatArrayOf(1.0f, 0.45f, 0.12f, 0.96f)
            else -> floatArrayOf(0.10f, 0.92f, 0.56f, 0.96f)
        }
        if (highContrast && !nightRed) {
            drawLines(railBuf, courseCorridorVertexCount, 6.2f, floatArrayOf(0f, 0f, 0f, 0.72f), 1.0f)
            drawLines(centerBuf, courseCenterLineVertexCount, 7.0f, floatArrayOf(0f, 0f, 0f, 0.75f), 1.0f)
        }
        drawLines(railBuf, courseCorridorVertexCount, if (highContrast) 4.4f else 3.2f, corridorColor, opacity)
        drawLines(centerBuf, courseCenterLineVertexCount, if (highContrast) 5.2f else 3.8f, corridorColor, opacity)
    }

    private fun readFramebufferBitmap(width: Int, height: Int): Bitmap {
        val buf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES30.glFinish()
        GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        buf.rewind()

        val rawPixels = IntArray(width * height)
        buf.asIntBuffer().get(rawPixels)

        val flipped = IntArray(width * height)
        for (y in 0 until height) {
            val srcRow = y * width
            val dstRow = (height - 1 - y) * width
            for (x in 0 until width) {
                val p = rawPixels[srcRow + x]
                val r = p and 0xFF
                val g = (p shr 8) and 0xFF
                val b = (p shr 16) and 0xFF
                flipped[dstRow + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(flipped, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun resolvePrimaryLineColor(
        theme: SphereTheme,
        liveCamera: Boolean,
        nightRed: Boolean,
        highContrast: Boolean
    ): FloatArray {
        if (nightRed) return floatArrayOf(0.95f, 0.14f, 0.14f, if (highContrast) 0.96f else 0.56f)
        if (highContrast && liveCamera) {
            return when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.58f, 0.94f, 1.0f, 0.96f)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(1.0f, 0.88f, 0.35f, 0.96f)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.45f, 1.0f, 0.72f, 0.96f)
                SphereTheme.PURE_WHITE_GLASS -> floatArrayOf(1.0f, 1.0f, 1.0f, 0.98f)
                SphereTheme.ASTROLABE_GOLD -> floatArrayOf(1.0f, 0.88f, 0.42f, 0.98f)
                SphereTheme.ARCTIC_M15_SKY -> floatArrayOf(0.65f, 0.88f, 1.0f, 0.98f)
                SphereTheme.HIGH_SUN_MONO -> floatArrayOf(1.0f, 1.0f, 1.0f, 1.0f)
                SphereTheme.SUNSET_CORAL -> floatArrayOf(1.0f, 0.64f, 0.70f, 0.98f)
                SphereTheme.DEEP_SPACE_VIOLET -> floatArrayOf(0.80f, 0.72f, 1.0f, 0.98f)
            }
        }
        return if (liveCamera) {
            theme.primaryRgba
        } else {
            val a = if (highContrast) 0.92f else 0.56f
            when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.01f, 0.44f, 0.72f, a)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(0.76f, 0.38f, 0.01f, a)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.01f, 0.52f, 0.34f, a)
                SphereTheme.PURE_WHITE_GLASS -> floatArrayOf(0.20f, 0.25f, 0.33f, a)
                SphereTheme.ASTROLABE_GOLD -> floatArrayOf(0.68f, 0.42f, 0.02f, a)
                SphereTheme.ARCTIC_M15_SKY -> floatArrayOf(0.15f, 0.49f, 0.82f, a)
                SphereTheme.HIGH_SUN_MONO -> floatArrayOf(0.08f, 0.10f, 0.14f, 0.85f)
                SphereTheme.SUNSET_CORAL -> floatArrayOf(0.82f, 0.22f, 0.34f, a)
                SphereTheme.DEEP_SPACE_VIOLET -> floatArrayOf(0.42f, 0.20f, 0.82f, a)
            }
        }
    }

    private fun resolveHorizonLineColor(
        theme: SphereTheme,
        liveCamera: Boolean,
        nightRed: Boolean,
        highContrast: Boolean
    ): FloatArray {
        if (nightRed) return floatArrayOf(1.0f, 0.22f, 0.22f, if (highContrast) 1.0f else 0.92f)
        if (highContrast && liveCamera) {
            return when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.78f, 0.97f, 1.0f, 1.0f)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(1.0f, 0.93f, 0.52f, 1.0f)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.58f, 1.0f, 0.82f, 1.0f)
                SphereTheme.PURE_WHITE_GLASS -> floatArrayOf(1.0f, 1.0f, 1.0f, 1.0f)
                SphereTheme.ASTROLABE_GOLD -> floatArrayOf(1.0f, 0.94f, 0.62f, 1.0f)
                SphereTheme.ARCTIC_M15_SKY -> floatArrayOf(0.88f, 0.96f, 1.0f, 1.0f)
                SphereTheme.HIGH_SUN_MONO -> floatArrayOf(1.0f, 0.94f, 0.0f, 1.0f)
                SphereTheme.SUNSET_CORAL -> floatArrayOf(1.0f, 0.82f, 0.85f, 1.0f)
                SphereTheme.DEEP_SPACE_VIOLET -> floatArrayOf(0.86f, 0.80f, 1.0f, 1.0f)
            }
        }
        return if (liveCamera) {
            theme.horizonRgba
        } else {
            val a = if (highContrast) 1.0f else 0.92f
            when (theme) {
                SphereTheme.CYBER_CYAN -> floatArrayOf(0.01f, 0.42f, 0.72f, a)
                SphereTheme.AVIATION_AMBER -> floatArrayOf(0.74f, 0.36f, 0.01f, a)
                SphereTheme.TACTICAL_EMERALD -> floatArrayOf(0.01f, 0.48f, 0.32f, a)
                SphereTheme.PURE_WHITE_GLASS -> floatArrayOf(0.09f, 0.14f, 0.22f, a)
                SphereTheme.ASTROLABE_GOLD -> floatArrayOf(0.66f, 0.38f, 0.02f, a)
                SphereTheme.ARCTIC_M15_SKY -> floatArrayOf(0.11f, 0.45f, 0.78f, a)
                SphereTheme.HIGH_SUN_MONO -> floatArrayOf(0.06f, 0.08f, 0.12f, 1.0f)
                SphereTheme.SUNSET_CORAL -> floatArrayOf(0.78f, 0.18f, 0.30f, a)
                SphereTheme.DEEP_SPACE_VIOLET -> floatArrayOf(0.38f, 0.16f, 0.78f, a)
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
        if (vertexCount <= 0) return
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
