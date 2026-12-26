package com.arballcompass.gl

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView

/**
 * Transparent OpenGL ES 3.0 GLSurfaceView configured to overlay directly on top of CameraX.
 */
class SphereCompassGLView(
    context: Context,
    val sphereRenderer: SphereCompassRenderer
) : GLSurfaceView(context) {

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderMediaOverlay(true)
        setRenderer(sphereRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
