package com.arballcompass.gl

import android.content.Context
import android.opengl.GLSurfaceView

/**
 * Standard opaque OpenGL ES 3.0 GLSurfaceView that renders both the live rear CameraX
 * stream (via GL_TEXTURE_EXTERNAL_OES) and the 3D AR Compass Sphere in a single surface,
 * sitting cleanly behind Jetpack Compose HUD controls without SurfaceView Z-order issues.
 */
class SphereCompassGLView(
    context: Context,
    val sphereRenderer: SphereCompassRenderer
) : GLSurfaceView(context) {

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(sphereRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
