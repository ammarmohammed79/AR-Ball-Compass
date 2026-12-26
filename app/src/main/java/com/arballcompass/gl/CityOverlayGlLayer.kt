package com.arballcompass.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import com.arballcompass.geo.GeoMath
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.sin
import kotlin.math.cos

/**
 * Dynamic OpenGL ES 3.0 layer rendering:
 * 1. Horizon Cities within the user's configured range (vertical horizon stem + frosted white label pill with name & distance)
 * 2. Tracked Target Cities (a straight 3D sight-line extending directly from the user out to the city on the horizon,
 *    plus a horizon target beacon and highlighted label pill with name & distance)
 */
class CityOverlayGlLayer {

    private val lock = Any()
    private var pendingMarkers: List<ResolvedCityMarker> = emptyList()
    private var pendingDistanceUnit: DistanceUnit = DistanceUnit.KILOMETERS
    private var isDirty: Boolean = false

    private var textureId: Int = 0
    private var horizonStemsBuffer: FloatBuffer? = null
    private var horizonStemsVertexCount: Int = 0

    private var targetRaysBuffer: FloatBuffer? = null
    private var targetRaysVertexCount: Int = 0

    private var targetBeaconsBuffer: FloatBuffer? = null
    private var targetBeaconsVertexCount: Int = 0

    private var labelsBuffer: FloatBuffer? = null
    private var labelsVertexCount: Int = 0

    fun initGl() {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        synchronized(lock) {
            if (pendingMarkers.isNotEmpty()) isDirty = true
        }
    }

    fun updateMarkers(markers: List<ResolvedCityMarker>, distanceUnit: DistanceUnit) {
        synchronized(lock) {
            if (pendingMarkers == markers && pendingDistanceUnit == distanceUnit) return
            pendingMarkers = markers.take(MAX_SLOTS)
            pendingDistanceUnit = distanceUnit
            isDirty = true
        }
    }

    fun syncIfNeeded() {
        val markers: List<ResolvedCityMarker>
        val unit: DistanceUnit
        synchronized(lock) {
            if (!isDirty) return
            markers = pendingMarkers
            unit = pendingDistanceUnit
            isDirty = false
        }

        if (markers.isEmpty()) {
            horizonStemsVertexCount = 0
            targetRaysVertexCount = 0
            targetBeaconsVertexCount = 0
            labelsVertexCount = 0
            return
        }

        val sphereR = SphereGeometryBuilder.SPHERE_RADIUS
        val labelR = sphereR * 0.965f

        val stems = mutableListOf<Float>()
        val targetRays = mutableListOf<Float>()
        val targetBeacons = mutableListOf<Float>()
        val quads = mutableListOf<Float>()

        val bitmap = Bitmap.createBitmap(ATLAS_W, ATLAS_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 31f
        }
        val distPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 27f
        }

        markers.forEachIndexed { index, marker ->
            val az = marker.trueBearingDeg
            val el = marker.elevationDeg
            val distText = GeoMath.formatDistance(marker.distanceKm, unit)

            // Draw label cell into dynamic texture atlas
            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val left = col * CELL_W.toFloat()
            val top = row * CELL_H.toFloat()
            val rect = RectF(left + 10f, top + 10f, left + CELL_W - 10f, top + CELL_H - 10f)
            val cornerR = (CELL_H - 20f) * 0.48f

            if (marker.isTrackedTarget) {
                // Tracked target city: vibrant coral-red accent on crisp white pill
                bgPaint.color = Color.parseColor("#F5FFFFFF")
                borderPaint.color = Color.parseColor("#E11D48")
                dotPaint.color = Color.parseColor("#E11D48")
                namePaint.color = Color.parseColor("#0F172A")
                distPaint.color = Color.parseColor("#BE123C")
            } else {
                // Horizon range city: crisp sky-blue accent on frosted white pill
                bgPaint.color = Color.parseColor("#EBFFFFFF")
                borderPaint.color = Color.parseColor("#0284C7")
                dotPaint.color = Color.parseColor("#0284C7")
                namePaint.color = Color.parseColor("#0F172A")
                distPaint.color = Color.parseColor("#0369A1")
            }

            canvas.drawRoundRect(rect, cornerR, cornerR, bgPaint)
            canvas.drawRoundRect(rect, cornerR, cornerR, borderPaint)

            // Draw city pin dot + city name + distance centered cleanly inside the pill
            val labelName = if (marker.city.name.length > 15) {
                marker.city.name.take(14) + "…"
            } else {
                marker.city.name
            }
            val dotRadius = if (marker.isTrackedTarget) 9f else 7f
            val gapAfterDot = 14f
            val gapBetween = 16f
            val nameW = namePaint.measureText(labelName)
            val distW = distPaint.measureText(distText)
            val totalW = dotRadius * 2f + gapAfterDot + nameW + gapBetween + distW
            val startX = left + (CELL_W - totalW) * 0.5f
            val centerY = top + CELL_H * 0.5f

            canvas.drawCircle(startX + dotRadius, centerY, dotRadius, dotPaint)

            val fmName = namePaint.fontMetrics
            val textBaselineName = centerY - (fmName.ascent + fmName.descent) * 0.5f
            canvas.drawText(labelName, startX + dotRadius * 2f + gapAfterDot, textBaselineName, namePaint)

            val fmDist = distPaint.fontMetrics
            val textBaselineDist = centerY - (fmDist.ascent + fmDist.descent) * 0.5f
            canvas.drawText(
                distText,
                startX + dotRadius * 2f + gapAfterDot + nameW + gapBetween,
                textBaselineDist,
                distPaint
            )

            // Build 3D quad geometry on interior sphere surface
            val padU = 2f / ATLAS_W
            val padV = 2f / ATLAS_H
            val u0 = col.toFloat() / GRID_COLS + padU
            val v0 = row.toFloat() / GRID_ROWS + padV
            val u1 = (col + 1).toFloat() / GRID_COLS - padU
            val v1 = (row + 1).toFloat() / GRID_ROWS - padV

            val halfW = if (marker.isTrackedTarget) 1.72f else 1.52f
            val halfH = if (marker.isTrackedTarget) 0.34f else 0.30f
            val quad = SphereGeometryBuilder.buildInteriorQuad(
                azimuthDeg = az,
                elevationDeg = el,
                radius = labelR,
                halfWidthWorld = halfW,
                halfHeightWorld = halfH,
                u0 = u0,
                v0 = v0,
                u1 = u1,
                v1 = v1
            )
            for (v in quad) quads.add(v)

            if (marker.isTrackedTarget) {
                // STRAIGHT 3D SIGHT-LINE extending directly from the user (beneath camera origin at
                // z = -1.6m so perspective clearly shows the straight beam shooting outward from you)
                // straight to the city's exact True North bearing on the horizon!
                val azRad = Math.toRadians(az.toDouble())
                val dirX = sin(azRad).toFloat()
                val dirY = cos(azRad).toFloat()

                val originNearUser = floatArrayOf(dirX * 0.35f, dirY * 0.35f, -1.65f)
                val horizonPoint = floatArrayOf(dirX * sphereR, dirY * sphereR, 0f)
                addSegment(targetRays, originNearUser, horizonPoint)

                // Secondary subtle parallel rail slightly lower for unmistakable laser-line depth
                val originLower = floatArrayOf(dirX * 0.35f, dirY * 0.35f, -1.72f)
                addSegment(targetRays, originLower, horizonPoint)

                // Vertical beacon stem from horizon (0°) up to label pill + horizon target diamond
                val stemTop = OrientationMath.sphericalEnuToCartesian(az, (el - 1.9f).coerceAtLeast(1.0f), labelR)
                val horizonOnLabelR = OrientationMath.sphericalEnuToCartesian(az, 0f, labelR)
                addSegment(targetBeacons, horizonOnLabelR, stemTop)

                val dTop = OrientationMath.sphericalEnuToCartesian(az, 1.3f, labelR)
                val dRight = OrientationMath.sphericalEnuToCartesian(az + 1.2f, 0f, labelR)
                val dBottom = OrientationMath.sphericalEnuToCartesian(az, -1.3f, labelR)
                val dLeft = OrientationMath.sphericalEnuToCartesian(az - 1.2f, 0f, labelR)
                addSegment(targetBeacons, dTop, dRight)
                addSegment(targetBeacons, dRight, dBottom)
                addSegment(targetBeacons, dBottom, dLeft)
                addSegment(targetBeacons, dLeft, dTop)
            } else {
                // Horizon city vertical anchor stem down to exact horizon point (0°)
                val base = OrientationMath.sphericalEnuToCartesian(az, 0f, labelR)
                val topPt = OrientationMath.sphericalEnuToCartesian(az, (el - 1.6f).coerceAtLeast(0.8f), labelR)
                addSegment(stems, base, topPt)

                // Small horizon pin cross-tick
                val tickL = OrientationMath.sphericalEnuToCartesian(az - 0.6f, 0f, labelR)
                val tickR = OrientationMath.sphericalEnuToCartesian(az + 0.6f, 0f, labelR)
                addSegment(stems, tickL, tickR)
            }
        }

        // Upload updated dynamic city texture atlas
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        horizonStemsBuffer = if (stems.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(stems) else null
        horizonStemsVertexCount = stems.size / 3

        targetRaysBuffer = if (targetRays.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(targetRays) else null
        targetRaysVertexCount = targetRays.size / 3

        targetBeaconsBuffer = if (targetBeacons.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(targetBeacons) else null
        targetBeaconsVertexCount = targetBeacons.size / 3

        labelsBuffer = if (quads.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(quads) else null
        labelsVertexCount = quads.size / 5
    }

    fun drawLines(
        lineProgram: Int,
        mvpHandle: Int,
        colorHandle: Int,
        trueNorthMvpMatrix: FloatArray,
        opacity: Float,
        isLiveCamera: Boolean
    ) {
        if (horizonStemsVertexCount == 0 && targetRaysVertexCount == 0 && targetBeaconsVertexCount == 0) return

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, trueNorthMvpMatrix, 0)

        // 1. Horizon range city anchor stems
        horizonStemsBuffer?.let { buf ->
            if (horizonStemsVertexCount > 0) {
                GLES30.glLineWidth(2.2f)
                if (isLiveCamera) {
                    GLES30.glUniform4f(colorHandle, 0.72f, 0.92f, 1.0f, (0.85f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(colorHandle, 0.01f, 0.52f, 0.78f, (0.85f * opacity).coerceIn(0f, 1f))
                }
                drawVertexLines(buf, horizonStemsVertexCount)
            }
        }

        // 2. Straight 3D sight-lines extending from user to each Tracked Target City
        targetRaysBuffer?.let { buf ->
            if (targetRaysVertexCount > 0) {
                // Soft outer glow pass
                GLES30.glLineWidth(7.5f)
                GLES30.glUniform4f(colorHandle, 0.95f, 0.16f, 0.36f, (0.42f * opacity).coerceIn(0f, 1f))
                drawVertexLines(buf, targetRaysVertexCount)

                // Crisp core straight sight-line pass
                GLES30.glLineWidth(3.6f)
                GLES30.glUniform4f(colorHandle, 1.0f, 0.24f, 0.42f, (0.98f * opacity).coerceIn(0f, 1f))
                drawVertexLines(buf, targetRaysVertexCount)
            }
        }

        // 3. Target city horizon diamond + vertical beacon
        targetBeaconsBuffer?.let { buf ->
            if (targetBeaconsVertexCount > 0) {
                GLES30.glLineWidth(3.4f)
                GLES30.glUniform4f(colorHandle, 0.98f, 0.18f, 0.36f, (0.96f * opacity).coerceIn(0f, 1f))
                drawVertexLines(buf, targetBeaconsVertexCount)
            }
        }
    }

    fun drawLabels(
        labelProgram: Int,
        mvpHandle: Int,
        textureHandle: Int,
        alphaHandle: Int,
        trueNorthMvpMatrix: FloatArray,
        opacity: Float
    ) {
        val buf = labelsBuffer ?: return
        if (labelsVertexCount == 0 || textureId == 0) return

        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, trueNorthMvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(textureHandle, 0)
        GLES30.glUniform1f(alphaHandle, opacity.coerceIn(0.75f, 1.0f))

        val stride = 5 * 4
        GLES30.glEnableVertexAttribArray(0)
        buf.position(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, buf)

        GLES30.glEnableVertexAttribArray(1)
        buf.position(3)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, buf)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, labelsVertexCount)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun drawVertexLines(buf: FloatBuffer, count: Int) {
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

    private companion object {
        const val ATLAS_W = 1024
        const val ATLAS_H = 2048
        const val GRID_COLS = 2
        const val GRID_ROWS = 24
        const val MAX_SLOTS = GRID_COLS * GRID_ROWS // 48 concurrent cities
        const val CELL_W = ATLAS_W / GRID_COLS      // 512 px
        const val CELL_H = ATLAS_H / GRID_ROWS      // 85 px
    }
}
