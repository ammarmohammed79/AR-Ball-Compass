package com.arballcompass.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import com.arballcompass.geo.GeoMath
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic OpenGL ES 3.0 layer rendering all geographic markers locked to True North:
 * - Horizon Cities (sky-blue pill + horizon stem)
 * - Mountain Peaks (teal/slate triangle pill + elevation + distance)
 * - Tracked Target Cities (coral-red straight 3D sight-line from viewer to horizon + beacon)
 * - Qibla AR Mode (emerald-gold straight 3D sight-line to the Kaaba + beacon)
 * - Custom Waypoints (indigo straight 3D sight-line to saved Car/Camp/Location + beacon)
 */
class CityOverlayGlLayer {

    private val lock = Any()
    private var pendingMarkers: List<ResolvedCityMarker> = emptyList()
    private var pendingDistanceUnit: DistanceUnit = DistanceUnit.KILOMETERS
    private var isDirty: Boolean = false

    private var textureId: Int = 0
    private var horizonStemsBuffer: FloatBuffer? = null
    private var horizonStemsVertexCount: Int = 0

    private var trackedCityRaysBuffer: FloatBuffer? = null
    private var trackedCityRaysVertexCount: Int = 0

    private var qiblaRaysBuffer: FloatBuffer? = null
    private var qiblaRaysVertexCount: Int = 0

    private var waypointRaysBuffer: FloatBuffer? = null
    private var waypointRaysVertexCount: Int = 0

    private var targetBeaconsBuffer: FloatBuffer? = null
    private var targetBeaconsVertexCount: Int = 0

    private var labelsBuffer: FloatBuffer? = null
    private var labelsVertexCount: Int = 0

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

        if (markers.isEmpty() || textureId == 0) {
            horizonStemsVertexCount = 0
            trackedCityRaysVertexCount = 0
            qiblaRaysVertexCount = 0
            waypointRaysVertexCount = 0
            targetBeaconsVertexCount = 0
            labelsVertexCount = 0
            return
        }

        val sphereR = SphereGeometryBuilder.SPHERE_RADIUS
        val labelR = sphereR * 0.965f

        val stems = mutableListOf<Float>()
        val trackedRays = mutableListOf<Float>()
        val qiblaRays = mutableListOf<Float>()
        val waypointRays = mutableListOf<Float>()
        val targetBeacons = mutableListOf<Float>()
        val quads = mutableListOf<Float>()

        val bitmap = Bitmap.createBitmap(ATLAS_W, ATLAS_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 26f
        }
        val distPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 23f
        }

        markers.forEachIndexed { index, marker ->
            val az = marker.trueBearingDeg
            val el = marker.elevationDeg
            val distText = GeoMath.formatDistance(marker.distanceKm, unit)

            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val left = col * CELL_W.toFloat()
            val top = row * CELL_H.toFloat()
            val rect = RectF(left + 8f, top + 6f, left + CELL_W - 8f, top + CELL_H - 6f)
            val cornerR = (CELL_H - 12f) * 0.48f

            when (marker.kind) {
                MarkerKind.QIBLA -> {
                    bgPaint.color = Color.parseColor("#F5ECFDF5")
                    borderPaint.color = Color.parseColor("#059669")
                    iconPaint.color = Color.parseColor("#059669")
                    namePaint.color = Color.parseColor("#064E3B")
                    distPaint.color = Color.parseColor("#047857")
                }
                MarkerKind.CUSTOM_WAYPOINT -> {
                    bgPaint.color = Color.parseColor("#F5EEF2FF")
                    borderPaint.color = Color.parseColor("#4F46E5")
                    iconPaint.color = Color.parseColor("#4F46E5")
                    namePaint.color = Color.parseColor("#1E1B4B")
                    distPaint.color = Color.parseColor("#4338CA")
                }
                MarkerKind.TRACKED_CITY -> {
                    bgPaint.color = Color.parseColor("#F5FFFFFF")
                    borderPaint.color = Color.parseColor("#E11D48")
                    iconPaint.color = Color.parseColor("#E11D48")
                    namePaint.color = Color.parseColor("#0F172A")
                    distPaint.color = Color.parseColor("#BE123C")
                }
                MarkerKind.HORIZON_PEAK -> {
                    bgPaint.color = Color.parseColor("#EBFFFFFF")
                    borderPaint.color = Color.parseColor("#0D9488")
                    iconPaint.color = Color.parseColor("#0D9488")
                    namePaint.color = Color.parseColor("#134E4A")
                    distPaint.color = Color.parseColor("#0F766E")
                }
                MarkerKind.HORIZON_CITY -> {
                    bgPaint.color = Color.parseColor("#EBFFFFFF")
                    borderPaint.color = Color.parseColor("#0284C7")
                    iconPaint.color = Color.parseColor("#0284C7")
                    namePaint.color = Color.parseColor("#0F172A")
                    distPaint.color = Color.parseColor("#0369A1")
                }
            }

            canvas.drawRoundRect(rect, cornerR, cornerR, bgPaint)
            canvas.drawRoundRect(rect, cornerR, cornerR, borderPaint)

            val rawName = if (marker.kind == MarkerKind.QIBLA) "QIBLA" else marker.city.name
            val labelName = if (rawName.length > 14) rawName.take(13) + "…" else rawName
            val suffixText = if (marker.kind == MarkerKind.HORIZON_PEAK && marker.city.elevationMeters != null) {
                "$distText • ${marker.city.elevationMeters}m"
            } else {
                distText
            }

            val iconSize = if (marker.isTrackedTarget) 16f else 13f
            val gapAfterIcon = 12f
            val gapBetween = 14f
            val nameW = namePaint.measureText(labelName)
            val distW = distPaint.measureText(suffixText)
            val totalW = iconSize + gapAfterIcon + nameW + gapBetween + distW
            val startX = left + (CELL_W - totalW) * 0.5f
            val centerY = top + CELL_H * 0.5f

            if (marker.kind == MarkerKind.HORIZON_PEAK) {
                // Crisp mountain triangle glyph
                val path = Path().apply {
                    moveTo(startX + iconSize * 0.5f, centerY - iconSize * 0.45f)
                    lineTo(startX + iconSize, centerY + iconSize * 0.45f)
                    lineTo(startX, centerY + iconSize * 0.45f)
                    close()
                }
                canvas.drawPath(path, iconPaint)
            } else if (marker.kind == MarkerKind.QIBLA) {
                // Crisp diamond Kaaba glyph
                val path = Path().apply {
                    moveTo(startX + iconSize * 0.5f, centerY - iconSize * 0.5f)
                    lineTo(startX + iconSize, centerY)
                    lineTo(startX + iconSize * 0.5f, centerY + iconSize * 0.5f)
                    lineTo(startX, centerY)
                    close()
                }
                canvas.drawPath(path, iconPaint)
            } else {
                canvas.drawCircle(startX + iconSize * 0.5f, centerY, iconSize * 0.45f, iconPaint)
            }

            val fmName = namePaint.fontMetrics
            canvas.drawText(
                labelName,
                startX + iconSize + gapAfterIcon,
                centerY - (fmName.ascent + fmName.descent) * 0.5f,
                namePaint
            )

            val fmDist = distPaint.fontMetrics
            canvas.drawText(
                suffixText,
                startX + iconSize + gapAfterIcon + nameW + gapBetween,
                centerY - (fmDist.ascent + fmDist.descent) * 0.5f,
                distPaint
            )

            val padU = 2f / ATLAS_W
            val padV = 2f / ATLAS_H
            val u0 = col.toFloat() / GRID_COLS + padU
            val v0 = row.toFloat() / GRID_ROWS + padV
            val u1 = (col + 1).toFloat() / GRID_COLS - padU
            val v1 = (row + 1).toFloat() / GRID_ROWS - padV

            val halfW = if (marker.isTrackedTarget) 1.72f else 1.56f
            val halfH = if (marker.isTrackedTarget) 0.33f else 0.29f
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
                val azRad = Math.toRadians(az.toDouble())
                val dirX = sin(azRad).toFloat()
                val dirY = cos(azRad).toFloat()

                val originNearUser = floatArrayOf(dirX * 0.35f, dirY * 0.35f, -1.65f)
                val originLower = floatArrayOf(dirX * 0.35f, dirY * 0.35f, -1.72f)
                val horizonPoint = floatArrayOf(dirX * sphereR, dirY * sphereR, 0f)

                val rayList = when (marker.kind) {
                    MarkerKind.QIBLA -> qiblaRays
                    MarkerKind.CUSTOM_WAYPOINT -> waypointRays
                    else -> trackedRays
                }
                addSegment(rayList, originNearUser, horizonPoint)
                addSegment(rayList, originLower, horizonPoint)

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
                val base = OrientationMath.sphericalEnuToCartesian(az, 0f, labelR)
                val topPt = OrientationMath.sphericalEnuToCartesian(az, (el - 1.5f).coerceAtLeast(0.8f), labelR)
                addSegment(stems, base, topPt)

                val tickL = OrientationMath.sphericalEnuToCartesian(az - 0.6f, 0f, labelR)
                val tickR = OrientationMath.sphericalEnuToCartesian(az + 0.6f, 0f, labelR)
                addSegment(stems, tickL, tickR)
            }
        }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        horizonStemsBuffer = if (stems.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(stems) else null
        horizonStemsVertexCount = stems.size / 3

        trackedCityRaysBuffer = if (trackedRays.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(trackedRays) else null
        trackedCityRaysVertexCount = trackedRays.size / 3

        qiblaRaysBuffer = if (qiblaRays.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(qiblaRays) else null
        qiblaRaysVertexCount = qiblaRays.size / 3

        waypointRaysBuffer = if (waypointRays.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(waypointRays) else null
        waypointRaysVertexCount = waypointRays.size / 3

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
        isLiveCamera: Boolean,
        nightVisionRed: Boolean
    ) {
        if (horizonStemsVertexCount == 0 &&
            trackedCityRaysVertexCount == 0 &&
            qiblaRaysVertexCount == 0 &&
            waypointRaysVertexCount == 0 &&
            targetBeaconsVertexCount == 0
        ) return

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, trueNorthMvpMatrix, 0)

        horizonStemsBuffer?.let { buf ->
            if (horizonStemsVertexCount > 0) {
                GLES30.glLineWidth(2.2f)
                when {
                    nightVisionRed -> GLES30.glUniform4f(colorHandle, 0.85f, 0.14f, 0.14f, (0.80f * opacity).coerceIn(0f, 1f))
                    isLiveCamera -> GLES30.glUniform4f(colorHandle, 0.72f, 0.92f, 1.0f, (0.85f * opacity).coerceIn(0f, 1f))
                    else -> GLES30.glUniform4f(colorHandle, 0.01f, 0.52f, 0.78f, (0.85f * opacity).coerceIn(0f, 1f))
                }
                drawVertexLines(buf, horizonStemsVertexCount)
            }
        }

        // Straight 3D sight-line: Tracked Target Cities (Coral Red)
        trackedCityRaysBuffer?.let { buf ->
            if (trackedCityRaysVertexCount > 0) {
                drawGlowRay(buf, trackedCityRaysVertexCount, colorHandle, 0.96f, 0.18f, 0.36f, opacity)
            }
        }

        // Straight 3D sight-line: Qibla AR Mode (Emerald Green)
        qiblaRaysBuffer?.let { buf ->
            if (qiblaRaysVertexCount > 0) {
                if (nightVisionRed) {
                    drawGlowRay(buf, qiblaRaysVertexCount, colorHandle, 0.98f, 0.25f, 0.20f, opacity)
                } else {
                    drawGlowRay(buf, qiblaRaysVertexCount, colorHandle, 0.08f, 0.82f, 0.52f, opacity)
                }
            }
        }

        // Straight 3D sight-line: Custom Saved Waypoints (Indigo Violet)
        waypointRaysBuffer?.let { buf ->
            if (waypointRaysVertexCount > 0) {
                if (nightVisionRed) {
                    drawGlowRay(buf, waypointRaysVertexCount, colorHandle, 0.95f, 0.20f, 0.20f, opacity)
                } else {
                    drawGlowRay(buf, waypointRaysVertexCount, colorHandle, 0.42f, 0.38f, 0.98f, opacity)
                }
            }
        }

        targetBeaconsBuffer?.let { buf ->
            if (targetBeaconsVertexCount > 0) {
                GLES30.glLineWidth(3.4f)
                GLES30.glUniform4f(colorHandle, 0.98f, 0.22f, 0.36f, (0.94f * opacity).coerceIn(0f, 1f))
                drawVertexLines(buf, targetBeaconsVertexCount)
            }
        }
    }

    private fun drawGlowRay(
        buf: FloatBuffer,
        count: Int,
        colorHandle: Int,
        r: Float,
        g: Float,
        b: Float,
        opacity: Float
    ) {
        GLES30.glLineWidth(7.5f)
        GLES30.glUniform4f(colorHandle, r, g, b, (0.40f * opacity).coerceIn(0f, 1f))
        drawVertexLines(buf, count)

        GLES30.glLineWidth(3.8f)
        GLES30.glUniform4f(colorHandle, r, g, b, (0.98f * opacity).coerceIn(0f, 1f))
        drawVertexLines(buf, count)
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
        const val GRID_ROWS = 32
        const val MAX_SLOTS = GRID_COLS * GRID_ROWS // 64 concurrent markers
        const val CELL_W = ATLAS_W / GRID_COLS      // 512 px
        const val CELL_H = ATLAS_H / GRID_ROWS      // 64 px
    }
}
