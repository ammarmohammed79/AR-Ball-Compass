package com.arballcompass.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import com.arballcompass.geo.StarCatalog
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.sqrt

/**
 * OpenGL ES 3.0 Night-Sky & Polaris Layer rendering:
 * - Polaris (North Star) highlighted badge + reticle for visual True North verification
 * - Brightest navigational stars scaled by apparent magnitude
 * - Subtle constellation lines (Big Dipper, Cassiopeia, Orion)
 */
class StarOverlayGlLayer {

    private val lock = Any()
    private var pendingSky: StarCatalog.StarSkySnapshot? = null
    private var pendingLang: CityNameLanguage = CityNameLanguage.ENGLISH
    private var pendingZoom: Float = 1f
    private var isDirty = false

    private var textureId = 0
    private var constellationLinesBuffer: FloatBuffer? = null
    private var constellationLinesCount = 0
    private var starDotsBuffer: FloatBuffer? = null
    private var starDotsCount = 0
    private var polarisRingBuffer: FloatBuffer? = null
    private var polarisRingCount = 0
    private var starLabelsBuffer: FloatBuffer? = null
    private var starLabelsCount = 0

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
            if (pendingSky != null) isDirty = true
        }
    }

    fun updateStars(
        sky: StarCatalog.StarSkySnapshot?,
        language: CityNameLanguage,
        zoomRatio: Float = 1f
    ) {
        val clampedZoom = zoomRatio.coerceIn(1f, 4f)
        synchronized(lock) {
            if (pendingSky == sky &&
                pendingLang == language &&
                kotlin.math.abs(pendingZoom - clampedZoom) < 0.05f
            ) return
            pendingSky = sky
            pendingLang = language
            pendingZoom = clampedZoom
            isDirty = true
        }
    }

    fun syncIfNeeded() {
        val sky: StarCatalog.StarSkySnapshot?
        val lang: CityNameLanguage
        val zoom: Float
        synchronized(lock) {
            if (!isDirty) return
            sky = pendingSky
            lang = pendingLang
            zoom = pendingZoom
            isDirty = false
        }

        if (sky == null || sky.visibleStars.isEmpty() || textureId == 0) {
            constellationLinesCount = 0
            starDotsCount = 0
            polarisRingCount = 0
            starLabelsCount = 0
            return
        }

        val r = SphereGeometryBuilder.SPHERE_RADIUS * 0.975f
        val zoomScale = (1f / zoom).coerceIn(0.35f, 1f)

        val lines = mutableListOf<Float>()
        for ((a, b) in sky.constellationSegments) {
            val pA = OrientationMath.sphericalEnuToCartesian(a.azimuthDeg, a.altitudeDeg, r)
            val pB = OrientationMath.sphericalEnuToCartesian(b.azimuthDeg, b.altitudeDeg, r)
            lines.add(pA[0]); lines.add(pA[1]); lines.add(pA[2])
            lines.add(pB[0]); lines.add(pB[1]); lines.add(pB[2])
        }

        val dots = mutableListOf<Float>()
        val polarisRing = mutableListOf<Float>()
        // Pick Polaris + top 15 brightest visible stars for text labels so sky stays crisp
        val labeledStars = sky.visibleStars
            .sortedWith(compareByDescending<StarCatalog.ResolvedStar> { it.star.isPolaris }.thenBy { it.star.magnitude })
            .take(MAX_LABELED_STARS)

        for (rs in sky.visibleStars) {
            val halfSize = when {
                rs.star.isPolaris -> 0.14f * zoomScale
                rs.star.magnitude < 0.2f -> 0.11f * zoomScale
                rs.star.magnitude < 1.2f -> 0.085f * zoomScale
                else -> 0.062f * zoomScale
            }
            addStarDiamond(dots, rs.azimuthDeg, rs.altitudeDeg, r, halfSize)
            if (rs.star.isPolaris) {
                addStarDiamond(polarisRing, rs.azimuthDeg, rs.altitudeDeg, r * 0.996f, 0.26f * zoomScale)
            }
        }

        // Render compact star labels into 512x1024 atlas (16 rows of 64px)
        val bitmap = Bitmap.createBitmap(512, 1024, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 24f
        }

        val quads = mutableListOf<Float>()
        labeledStars.forEachIndexed { idx, rs ->
            val top = idx * 64f
            val label = if (rs.star.isPolaris) {
                "★ ${rs.star.displayName(lang)}"
            } else {
                rs.star.displayName(lang)
            }

            if (rs.star.isPolaris) {
                bgPaint.color = Color.parseColor("#E6FEF9C3")
                borderPaint.color = Color.parseColor("#EAB308")
                textPaint.color = Color.parseColor("#713F12")
            } else {
                bgPaint.color = Color.parseColor("#990F172A")
                borderPaint.color = Color.parseColor("#AA93C5FD")
                textPaint.color = Color.parseColor("#F8FAFC")
            }

            val textW = textPaint.measureText(label)
            val pillW = (textW + 34f).coerceIn(100f, 492f)
            val left = (512f - pillW) * 0.5f
            val rect = RectF(left, top + 10f, left + pillW, top + 54f)
            canvas.drawRoundRect(rect, 22f, 22f, bgPaint)
            canvas.drawRoundRect(rect, 22f, 22f, borderPaint)

            val fm = textPaint.fontMetrics
            canvas.drawText(label, left + (pillW - textW) * 0.5f, top + 32f - (fm.ascent + fm.descent) * 0.5f, textPaint)

            val u0 = (left - 2f).coerceAtLeast(0f) / 512f
            val u1 = (left + pillW + 2f).coerceAtMost(512f) / 512f
            val v0 = (top + 6f) / 1024f
            val v1 = (top + 58f) / 1024f

            val halfH = (if (rs.star.isPolaris) 0.21f else 0.16f) * zoomScale
            val halfW = halfH * ((pillW + 4f) / 52f)
            val elevOffset = (if (rs.star.isPolaris) 2.2f else 1.7f) * zoomScale
            quads.addAll(
                SphereGeometryBuilder.buildInteriorQuad(
                    azimuthDeg = rs.azimuthDeg,
                    elevationDeg = (rs.altitudeDeg + elevOffset).coerceAtMost(89f),
                    radius = r * 0.992f,
                    halfWidthWorld = halfW,
                    halfHeightWorld = halfH,
                    u0 = u0, v0 = v0, u1 = u1, v1 = v1
                ).toList()
            )
        }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        constellationLinesBuffer = if (lines.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(lines) else null
        constellationLinesCount = lines.size / 3
        starDotsBuffer = if (dots.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(dots) else null
        starDotsCount = dots.size / 3
        polarisRingBuffer = if (polarisRing.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(polarisRing) else null
        polarisRingCount = polarisRing.size / 3
        starLabelsBuffer = if (quads.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(quads) else null
        starLabelsCount = quads.size / 5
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
        if (starDotsCount == 0 && starLabelsCount == 0) return

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, trueNorthMvpMatrix, 0)

        constellationLinesBuffer?.let { buf ->
            if (constellationLinesCount > 0) {
                GLES30.glLineWidth(1.6f)
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.85f, 0.16f, 0.16f, (0.48f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.65f, 0.82f, 1.0f, (0.44f * opacity).coerceIn(0f, 1f))
                }
                buf.position(0)
                GLES30.glEnableVertexAttribArray(0)
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
                GLES30.glDrawArrays(GLES30.GL_LINES, 0, constellationLinesCount)
                GLES30.glDisableVertexAttribArray(0)
            }
        }

        polarisRingBuffer?.let { buf ->
            if (polarisRingCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.25f, 0.20f, (0.55f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.84f, 0.15f, (0.65f * opacity).coerceIn(0f, 1f))
                }
                drawTris(buf, polarisRingCount)
            }
        }

        starDotsBuffer?.let { buf ->
            if (starDotsCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.36f, 0.36f, (0.95f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.96f, 0.98f, 1.0f, (0.95f * opacity).coerceIn(0f, 1f))
                }
                drawTris(buf, starDotsCount)
            }
        }

        val lBuf = starLabelsBuffer ?: return
        if (starLabelsCount == 0 || textureId == 0) return

        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, trueNorthMvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(labelTextureHandle, 0)
        GLES30.glUniform1f(labelAlphaHandle, (opacity * 0.92f).coerceIn(0.6f, 1.0f))

        val stride = 5 * 4
        GLES30.glEnableVertexAttribArray(0)
        lBuf.position(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, lBuf)
        GLES30.glEnableVertexAttribArray(1)
        lBuf.position(3)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, lBuf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, starLabelsCount)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun drawTris(buf: FloatBuffer, count: Int) {
        buf.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, count)
        GLES30.glDisableVertexAttribArray(0)
    }

    private fun addStarDiamond(
        out: MutableList<Float>,
        azDeg: Float,
        altDeg: Float,
        radius: Float,
        halfSize: Float
    ) {
        val c = OrientationMath.sphericalEnuToCartesian(azDeg, altDeg, radius)
        val nLen = sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2]).coerceAtLeast(1e-4f)
        val nx = c[0] / nLen; val ny = c[1] / nLen; val nz = c[2] / nLen
        var rx = -ny; var ry = nx; var rz = 0f
        val rLen = sqrt(rx * rx + ry * ry)
        if (rLen < 1e-3f) { rx = 1f; ry = 0f } else { rx /= rLen; ry /= rLen }
        val ux = ny * rz - nz * ry
        val uy = nz * rx - nx * rz
        val uz = nx * ry - ny * rx

        val top = floatArrayOf(c[0] + ux * halfSize, c[1] + uy * halfSize, c[2] + uz * halfSize)
        val bot = floatArrayOf(c[0] - ux * halfSize, c[1] - uy * halfSize, c[2] - uz * halfSize)
        val left = floatArrayOf(c[0] - rx * halfSize, c[1] - ry * halfSize, c[2] - rz * halfSize)
        val right = floatArrayOf(c[0] + rx * halfSize, c[1] + ry * halfSize, c[2] + rz * halfSize)

        out.add(top[0]); out.add(top[1]); out.add(top[2])
        out.add(left[0]); out.add(left[1]); out.add(left[2])
        out.add(right[0]); out.add(right[1]); out.add(right[2])

        out.add(bot[0]); out.add(bot[1]); out.add(bot[2])
        out.add(right[0]); out.add(right[1]); out.add(right[2])
        out.add(left[0]); out.add(left[1]); out.add(left[2])
    }

    private companion object {
        const val MAX_LABELED_STARS = 16
    }
}
