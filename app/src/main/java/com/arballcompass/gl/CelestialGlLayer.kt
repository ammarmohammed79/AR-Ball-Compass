package com.arballcompass.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import com.arballcompass.geo.CelestialMath
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.roundToInt

/**
 * OpenGL ES 3.0 layer rendering the live 3D diurnal Sun Path arc (sunrise -> solar noon -> sunset),
 * plus glowing Sun and Moon badges inside the AR Compass Sphere.
 */
class CelestialGlLayer {

    private val lock = Any()
    private var pendingSnapshot: CelestialMath.CelestialSnapshot? = null
    private var isDirty = false

    private var textureId = 0
    private var dayArcBuffer: FloatBuffer? = null
    private var dayArcVertexCount = 0
    private var nightArcBuffer: FloatBuffer? = null
    private var nightArcVertexCount = 0
    private var badgesBuffer: FloatBuffer? = null
    private var badgesVertexCount = 0

    fun initGl() {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        synchronized(lock) {
            if (pendingSnapshot != null) isDirty = true
        }
    }

    fun updateCelestial(snapshot: CelestialMath.CelestialSnapshot?) {
        synchronized(lock) {
            if (pendingSnapshot == snapshot) return
            pendingSnapshot = snapshot
            isDirty = true
        }
    }

    fun syncIfNeeded() {
        val snapshot: CelestialMath.CelestialSnapshot?
        synchronized(lock) {
            if (!isDirty) return
            snapshot = pendingSnapshot
            isDirty = false
        }

        if (snapshot == null || textureId == 0) {
            dayArcVertexCount = 0
            nightArcVertexCount = 0
            badgesVertexCount = 0
            return
        }

        val radius = SphereGeometryBuilder.SPHERE_RADIUS * 0.955f
        val dayArc = mutableListOf<Float>()
        val nightArc = mutableListOf<Float>()

        val pts = snapshot.sunPathPoints
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            val pA = OrientationMath.sphericalEnuToCartesian(a.azimuthDeg, a.altitudeDeg, radius)
            val pB = OrientationMath.sphericalEnuToCartesian(b.azimuthDeg, b.altitudeDeg, radius)
            if (a.altitudeDeg >= -1f || b.altitudeDeg >= -1f) {
                addSegment(dayArc, pA, pB)
            } else {
                addSegment(nightArc, pA, pB)
            }
        }

        // Render 2-row 512x256 texture atlas: row 0 = Sun badge, row 1 = Moon badge with illumination %
        val bitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        drawSunCell(canvas, snapshot.sun)
        drawMoonCell(canvas, snapshot.moon)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        val quads = mutableListOf<Float>()
        val sunQuad = SphereGeometryBuilder.buildInteriorQuad(
            azimuthDeg = snapshot.sun.azimuthDeg,
            elevationDeg = snapshot.sun.altitudeDeg,
            radius = radius,
            halfWidthWorld = 1.45f,
            halfHeightWorld = 0.36f,
            u0 = 0.01f,
            v0 = 0.02f,
            u1 = 0.99f,
            v1 = 0.48f
        )
        for (v in sunQuad) quads.add(v)

        val moonQuad = SphereGeometryBuilder.buildInteriorQuad(
            azimuthDeg = snapshot.moon.position.azimuthDeg,
            elevationDeg = snapshot.moon.position.altitudeDeg,
            radius = radius,
            halfWidthWorld = 1.45f,
            halfHeightWorld = 0.36f,
            u0 = 0.01f,
            v0 = 0.52f,
            u1 = 0.99f,
            v1 = 0.98f
        )
        for (v in moonQuad) quads.add(v)

        dayArcBuffer = if (dayArc.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(dayArc) else null
        dayArcVertexCount = dayArc.size / 3
        nightArcBuffer = if (nightArc.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(nightArc) else null
        nightArcVertexCount = nightArc.size / 3
        badgesBuffer = SphereGeometryBuilder.toFloatBuffer(quads)
        badgesVertexCount = quads.size / 5
    }

    private fun drawSunCell(canvas: Canvas, sun: CelestialMath.CelestialPosition) {
        val rect = RectF(16f, 14f, 496f, 114f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2FFFBEB")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val sunOrb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.FILL
        }
        val sunGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55F59E0B")
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawRoundRect(rect, 48f, 48f, bg)
        canvas.drawRoundRect(rect, 48f, 48f, border)

        val cy = 64f
        canvas.drawCircle(76f, cy, 26f, sunGlow)
        canvas.drawCircle(76f, cy, 17f, sunOrb)

        val altInt = sun.altitudeDeg.roundToInt()
        val label = "SUN  ${if (altInt >= 0) "+" else ""}$altInt°"
        val fm = text.fontMetrics
        canvas.drawText(label, 120f, cy - (fm.ascent + fm.descent) * 0.5f, text)
    }

    private fun drawMoonCell(canvas: Canvas, moon: CelestialMath.MoonInfo) {
        val rect = RectF(16f, 142f, 496f, 242f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F1F5F9")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6366F1")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val moonOrb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6366F1")
            style = Paint.Style.FILL
        }
        val moonCut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F1F5F9")
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#312E81")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawRoundRect(rect, 48f, 48f, bg)
        canvas.drawRoundRect(rect, 48f, 48f, border)

        val cy = 192f
        canvas.drawCircle(76f, cy, 18f, moonOrb)
        canvas.drawCircle(84f, cy - 4f, 14f, moonCut)

        val pct = (moon.illuminationFraction * 100f).roundToInt()
        val label = "MOON  $pct%"
        val fm = text.fontMetrics
        canvas.drawText(label, 120f, cy - (fm.ascent + fm.descent) * 0.5f, text)
    }

    fun draw(
        lineProgram: Int,
        lineMvpHandle: Int,
        lineColorHandle: Int,
        labelProgram: Int,
        labelMvpHandle: Int,
        labelTextureHandle: Int,
        labelAlphaHandle: Int,
        trueNorthMvpMatrix: FloatArray,
        opacity: Float,
        nightVisionRed: Boolean
    ) {
        if (dayArcVertexCount == 0 && nightArcVertexCount == 0 && badgesVertexCount == 0) return

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, trueNorthMvpMatrix, 0)

        dayArcBuffer?.let { buf ->
            if (dayArcVertexCount > 0) {
                GLES30.glLineWidth(3.4f)
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.90f, 0.14f, 0.14f, (0.78f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.98f, 0.72f, 0.14f, (0.88f * opacity).coerceIn(0f, 1f))
                }
                drawLines(buf, dayArcVertexCount)
            }
        }

        nightArcBuffer?.let { buf ->
            if (nightArcVertexCount > 0) {
                GLES30.glLineWidth(1.6f)
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.55f, 0.08f, 0.08f, (0.35f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.55f, 0.65f, 0.85f, (0.35f * opacity).coerceIn(0f, 1f))
                }
                drawLines(buf, nightArcVertexCount)
            }
        }

        val bBuf = badgesBuffer ?: return
        if (badgesVertexCount == 0 || textureId == 0) return

        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, trueNorthMvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(labelTextureHandle, 0)
        GLES30.glUniform1f(labelAlphaHandle, opacity.coerceIn(0.75f, 1.0f))

        val stride = 5 * 4
        GLES30.glEnableVertexAttribArray(0)
        bBuf.position(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, bBuf)

        GLES30.glEnableVertexAttribArray(1)
        bBuf.position(3)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, bBuf)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, badgesVertexCount)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun drawLines(buf: FloatBuffer, count: Int) {
        buf.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, count)
        GLES30.glDisableVertexAttribArray(0)
    }

    private fun addSegment(out: MutableList<Float>, a: FloatArray, b: FloatArray) {
        out.add(a[0]); out.add(a[1]); out.add(a[2])
        out.add(b[0]); out.add(b[1]); out.add(b[2])
    }
}
