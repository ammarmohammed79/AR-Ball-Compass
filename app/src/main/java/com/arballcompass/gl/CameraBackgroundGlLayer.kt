package com.arballcompass.gl

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.view.Surface
import androidx.camera.core.SurfaceRequest
import java.nio.FloatBuffer
import java.util.concurrent.Executor
import kotlin.math.abs

/**
 * Renders the live rear CameraX feed directly inside OpenGL ES 3.0 as a full-screen
 * background quad via GL_TEXTURE_EXTERNAL_OES (SurfaceTexture).
 *
 * Drawing the camera inside the same OpenGL surface as the 3D Compass Sphere completely
 * eliminates Android SurfaceView/TextureView Z-order punch-through black screens across
 * all OEM devices and guarantees zero-lag frame alignment between camera and AR overlay.
 */
class CameraBackgroundGlLayer {

    private var program = 0
    private var stMatrixHandle = 0
    private var uvScaleHandle = 0
    private var textureHandle = 0
    private var positionAttrib = 0
    private var texCoordAttrib = 1

    private var oesTextureId = 0
    private var surfaceTexture: SurfaceTexture? = null

    @Volatile
    private var frameAvailable = false

    @Volatile
    private var hasReceivedFirstFrame = false

    @Volatile
    private var bufferWidth = 1920

    @Volatile
    private var bufferHeight = 1080

    private val stMatrix = FloatArray(16).apply {
        android.opengl.Matrix.setIdentityM(this, 0)
    }

    // Full-screen NDC quad: [x, y, u, v]
    private val quadBuffer: FloatBuffer = SphereGeometryBuilder.toFloatBuffer(
        floatArrayOf(
            -1f,  1f, 0f, 1f,  // Top-Left
            -1f, -1f, 0f, 0f,  // Bottom-Left
             1f, -1f, 1f, 0f,  // Bottom-Right
            -1f,  1f, 0f, 1f,  // Top-Left
             1f, -1f, 1f, 0f,  // Bottom-Right
             1f,  1f, 1f, 1f   // Top-Right
        )
    )

    fun initGl() {
        releaseSurfaceTexture()

        // Try ESSL 3.00 external OES shader first; fall back to ESSL 1.00 on older GPUs
        program = runCatching {
            ShaderProgram.buildProgram(CAMERA_VERTEX_SHADER_300, CAMERA_FRAGMENT_SHADER_300)
        }.getOrElse {
            ShaderProgram.buildProgram(CAMERA_VERTEX_SHADER_100, CAMERA_FRAGMENT_SHADER_100)
        }

        positionAttrib = GLES30.glGetAttribLocation(program, "aPosition").coerceAtLeast(0)
        texCoordAttrib = GLES30.glGetAttribLocation(program, "aTexCoord").coerceAtLeast(0)
        stMatrixHandle = GLES30.glGetUniformLocation(program, "uStMatrix")
        uvScaleHandle = GLES30.glGetUniformLocation(program, "uUvScale")
        textureHandle = GLES30.glGetUniformLocation(program, "uCameraTexture")

        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        oesTextureId = ids[0]

        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_MIN_FILTER,
            GLES30.GL_LINEAR
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_MAG_FILTER,
            GLES30.GL_LINEAR
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_WRAP_S,
            GLES30.GL_CLAMP_TO_EDGE
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_WRAP_T,
            GLES30.GL_CLAMP_TO_EDGE
        )
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)
    }

    /**
     * Must be called on the OpenGL thread (via glView.queueEvent).
     * Creates a fresh SurfaceTexture bound to our OES texture and supplies it to CameraX.
     */
    fun attachSurfaceRequest(request: SurfaceRequest, callbackExecutor: Executor) {
        if (oesTextureId == 0) {
            request.willNotProvideSurface()
            return
        }

        releaseSurfaceTexture()

        val res = request.resolution
        bufferWidth = res.width.coerceAtLeast(1)
        bufferHeight = res.height.coerceAtLeast(1)

        val st = SurfaceTexture(oesTextureId).apply {
            setDefaultBufferSize(bufferWidth, bufferHeight)
            setOnFrameAvailableListener {
                frameAvailable = true
            }
        }
        surfaceTexture = st
        hasReceivedFirstFrame = false
        frameAvailable = false

        val surface = Surface(st)
        request.provideSurface(surface, callbackExecutor) {
            surface.release()
        }
    }

    fun releaseSurfaceTexture() {
        runCatching { surfaceTexture?.setOnFrameAvailableListener(null) }
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
        frameAvailable = false
        hasReceivedFirstFrame = false
    }

    /**
     * Updates the latest camera frame if available and draws it full-screen with center-crop
     * aspect preservation. Returns true if a live camera frame was rendered.
     */
    fun draw(viewportWidth: Int, viewportHeight: Int, frozen: Boolean = false): Boolean {
        val st = surfaceTexture ?: return false
        if (oesTextureId == 0 || program == 0) return false

        if (!frozen && frameAvailable) {
            frameAvailable = false
            runCatching {
                st.updateTexImage()
                st.getTransformMatrix(stMatrix)
                hasReceivedFirstFrame = true
            }
        }

        if (!hasReceivedFirstFrame) return false

        // Detect whether SurfaceTexture's transform swaps axes (90°/270° camera sensor rotation)
        val isRotated90 = abs(stMatrix[0]) < abs(stMatrix[1])
        val displayCamW = if (isRotated90) bufferHeight.toFloat() else bufferWidth.toFloat()
        val displayCamH = if (isRotated90) bufferWidth.toFloat() else bufferHeight.toFloat()
        val camAspect = displayCamW / displayCamH.coerceAtLeast(1f)
        val viewAspect = viewportWidth.toFloat() / viewportHeight.coerceAtLeast(1).toFloat()

        // Center-crop UV scale so the live horizon is never stretched
        val scaleU: Float
        val scaleV: Float
        if (camAspect > viewAspect) {
            scaleU = viewAspect / camAspect
            scaleV = 1f
        } else {
            scaleU = 1f
            scaleV = camAspect / viewAspect
        }

        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(stMatrixHandle, 1, false, stMatrix, 0)
        GLES30.glUniform2f(uvScaleHandle, scaleU, scaleV)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES30.glUniform1i(textureHandle, 0)

        val stride = 4 * 4
        GLES30.glEnableVertexAttribArray(positionAttrib)
        quadBuffer.position(0)
        GLES30.glVertexAttribPointer(positionAttrib, 2, GLES30.GL_FLOAT, false, stride, quadBuffer)

        GLES30.glEnableVertexAttribArray(texCoordAttrib)
        quadBuffer.position(2)
        GLES30.glVertexAttribPointer(texCoordAttrib, 2, GLES30.GL_FLOAT, false, stride, quadBuffer)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)

        GLES30.glDisableVertexAttribArray(positionAttrib)
        GLES30.glDisableVertexAttribArray(texCoordAttrib)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)
        GLES30.glEnable(GLES30.GL_BLEND)
        return true
    }

    private companion object {
        const val CAMERA_VERTEX_SHADER_300 = """#version 300 es
            uniform mat4 uStMatrix;
            uniform vec2 uUvScale;
            in vec2 aPosition;
            in vec2 aTexCoord;
            out vec2 vTexCoord;
            void main() {
                vec2 cropped = (aTexCoord - 0.5) * uUvScale + 0.5;
                vTexCoord = (uStMatrix * vec4(cropped, 0.0, 1.0)).xy;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        const val CAMERA_FRAGMENT_SHADER_300 = """#version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision mediump float;
            uniform samplerExternalOES uCameraTexture;
            in vec2 vTexCoord;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uCameraTexture, vTexCoord);
            }
        """

        const val CAMERA_VERTEX_SHADER_100 = """#version 100
            uniform mat4 uStMatrix;
            uniform vec2 uUvScale;
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                vec2 cropped = (aTexCoord - 0.5) * uUvScale + 0.5;
                vTexCoord = (uStMatrix * vec4(cropped, 0.0, 1.0)).xy;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        const val CAMERA_FRAGMENT_SHADER_100 = """#version 100
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES uCameraTexture;
            varying vec2 vTexCoord;
            void main() {
                gl_FragColor = texture2D(uCameraTexture, vTexCoord);
            }
        """
    }
}
