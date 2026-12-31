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
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QiblaReference
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dynamic OpenGL ES 3.0 layer rendering content-fitted, anti-overlap geographic markers
 * locked to True North (in English or Arabic), bold 3D ribbon sight-lines, and
 * the Offline Backtrack return trail.
 */
class CityOverlayGlLayer {

    data class TrailBearingPoint(
        val trueBearingDeg: Float,
        val distanceKm: Double
    )

    private val lock = Any()
    private var pendingMarkers: List<ResolvedCityMarker> = emptyList()
    private var pendingDistanceUnit: DistanceUnit = DistanceUnit.KILOMETERS
    private var pendingCityLanguage: CityNameLanguage = CityNameLanguage.ENGLISH
    private var pendingZoomRatio: Float = 1f
    private var pendingHighContrast: Boolean = false
    private var pendingLabelScale: Float = 1f
    private var pendingTrailPoints: List<TrailBearingPoint> = emptyList()
    private var isDirty: Boolean = false

    private var textureId: Int = 0
    private var horizonStemsBuffer: FloatBuffer? = null
    private var horizonStemsVertexCount: Int = 0

    // Plain crisp red sight-line for tracked cities (no custom thickness)
    private var trackedCityLinesBuffer: FloatBuffer? = null
    private var trackedCityLinesVertexCount: Int = 0

    private var qiblaRibbonBuffer: FloatBuffer? = null
    private var qiblaRibbonVertexCount: Int = 0

    private var waypointRibbonBuffer: FloatBuffer? = null
    private var waypointRibbonVertexCount: Int = 0

    private var backtrackRibbonBuffer: FloatBuffer? = null
    private var backtrackRibbonVertexCount: Int = 0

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
            if (pendingMarkers.isNotEmpty() || pendingTrailPoints.isNotEmpty()) isDirty = true
        }
    }

    fun updateMarkers(
        markers: List<ResolvedCityMarker>,
        distanceUnit: DistanceUnit,
        cityLanguage: CityNameLanguage,
        zoomRatio: Float = 1f,
        trailPoints: List<TrailBearingPoint> = emptyList(),
        highContrast: Boolean = false,
        labelScaleFactor: Float = 1f
    ) {
        val clampedZoom = zoomRatio.coerceIn(1f, 4f)
        val clampedScale = labelScaleFactor.coerceIn(0.65f, 1.45f)
        synchronized(lock) {
            if (pendingMarkers == markers &&
                pendingDistanceUnit == distanceUnit &&
                pendingCityLanguage == cityLanguage &&
                kotlin.math.abs(pendingZoomRatio - clampedZoom) < 0.05f &&
                pendingHighContrast == highContrast &&
                kotlin.math.abs(pendingLabelScale - clampedScale) < 0.02f &&
                pendingTrailPoints == trailPoints
            ) return
            pendingMarkers = markers.take(MAX_SLOTS)
            pendingDistanceUnit = distanceUnit
            pendingCityLanguage = cityLanguage
            pendingZoomRatio = clampedZoom
            pendingHighContrast = highContrast
            pendingLabelScale = clampedScale
            pendingTrailPoints = trailPoints
            isDirty = true
        }
    }

    fun syncIfNeeded() {
        val markers: List<ResolvedCityMarker>
        val unit: DistanceUnit
        val cityLang: CityNameLanguage
        val zoom: Float
        val highContrast: Boolean
        val labelScale: Float
        val trail: List<TrailBearingPoint>
        synchronized(lock) {
            if (!isDirty) return
            markers = pendingMarkers
            unit = pendingDistanceUnit
            cityLang = pendingCityLanguage
            zoom = pendingZoomRatio
            highContrast = pendingHighContrast
            labelScale = pendingLabelScale
            trail = pendingTrailPoints
            isDirty = false
        }

        if ((markers.isEmpty() && trail.isEmpty()) || textureId == 0) {
            horizonStemsVertexCount = 0
            trackedCityLinesVertexCount = 0
            qiblaRibbonVertexCount = 0
            waypointRibbonVertexCount = 0
            backtrackRibbonVertexCount = 0
            targetBeaconsVertexCount = 0
            labelsVertexCount = 0
            return
        }

        val sphereR = SphereGeometryBuilder.SPHERE_RADIUS
        val labelR = sphereR * 0.965f
        val zoomScale = (1f / zoom).coerceIn(0.32f, 1f)

        val stems = mutableListOf<Float>()
        val trackedLines = mutableListOf<Float>()
        val qiblaRibbons = mutableListOf<Float>()
        val waypointRibbons = mutableListOf<Float>()
        val backtrackRibbons = mutableListOf<Float>()
        val targetBeacons = mutableListOf<Float>()
        val quads = mutableListOf<Float>()

        val bitmap = Bitmap.createBitmap(ATLAS_W, ATLAS_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (highContrast) 4.8f else 3.2f
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (highContrast) 27f else 25f
            isFakeBoldText = highContrast
        }
        val distPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (highContrast) 23f else 21f
            isFakeBoldText = highContrast
        }

        markers.forEachIndexed { index, marker ->
            val az = marker.trueBearingDeg
            val el = marker.elevationDeg
            val distText = GeoMath.formatDistance(marker.distanceKm, unit)

            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val cellLeft = col * CELL_W.toFloat()
            val cellTop = row * CELL_H.toFloat()

            when (marker.kind) {
                MarkerKind.QIBLA -> {
                    bgPaint.color = Color.parseColor("#F5ECFDF5")
                    borderPaint.color = Color.parseColor("#059669")
                    iconPaint.color = Color.parseColor("#059669")
                    namePaint.color = Color.parseColor("#064E3B")
                    distPaint.color = Color.parseColor("#047857")
                }
                MarkerKind.BACKTRACK_START -> {
                    bgPaint.color = Color.parseColor("#F5FFFBEB")
                    borderPaint.color = Color.parseColor("#D97706")
                    iconPaint.color = Color.parseColor("#D97706")
                    namePaint.color = Color.parseColor("#78350F")
                    distPaint.color = Color.parseColor("#B45309")
                }
                MarkerKind.ACTIVE_ROUTE_STOP -> {
                    bgPaint.color = Color.parseColor("#F5E0F2FE")
                    borderPaint.color = Color.parseColor("#0284C7")
                    iconPaint.color = Color.parseColor("#0284C7")
                    namePaint.color = Color.parseColor("#0C4A6E")
                    distPaint.color = Color.parseColor("#0369A1")
                }
                MarkerKind.CUSTOM_WAYPOINT -> {
                    val cat = marker.waypointCategory ?: com.arballcompass.model.WaypointCategory.GENERAL
                    bgPaint.color = cat.bgHex.toInt()
                    borderPaint.color = cat.colorHex.toInt()
                    iconPaint.color = cat.colorHex.toInt()
                    namePaint.color = cat.darkTextHex.toInt()
                    distPaint.color = cat.colorHex.toInt()
                }
                MarkerKind.TRACKED_CITY -> {
                    bgPaint.color = Color.parseColor("#F5FFFFFF")
                    borderPaint.color = Color.parseColor("#E11D48")
                    iconPaint.color = Color.parseColor("#E11D48")
                    namePaint.color = Color.parseColor("#0F172A")
                    distPaint.color = Color.parseColor("#BE123C")
                }
                MarkerKind.HORIZON_PEAK -> {
                    bgPaint.color = Color.parseColor("#EDFFFFFF")
                    borderPaint.color = Color.parseColor("#0D9488")
                    iconPaint.color = Color.parseColor("#0D9488")
                    namePaint.color = Color.parseColor("#134E4A")
                    distPaint.color = Color.parseColor("#0F766E")
                }
                MarkerKind.HORIZON_LANDMARK -> {
                    bgPaint.color = Color.parseColor("#F5FFFBEB")
                    borderPaint.color = Color.parseColor("#D97706")
                    iconPaint.color = Color.parseColor("#D97706")
                    namePaint.color = Color.parseColor("#78350F")
                    distPaint.color = Color.parseColor("#B45309")
                }
                MarkerKind.HORIZON_AIRPORT -> {
                    bgPaint.color = Color.parseColor("#F5F5F3FF")
                    borderPaint.color = Color.parseColor("#7C3AED")
                    iconPaint.color = Color.parseColor("#7C3AED")
                    namePaint.color = Color.parseColor("#3B0764")
                    distPaint.color = Color.parseColor("#6D28D9")
                }
                MarkerKind.HORIZON_WATER -> {
                    bgPaint.color = Color.parseColor("#F5ECFEFF")
                    borderPaint.color = Color.parseColor("#0891B2")
                    iconPaint.color = Color.parseColor("#0891B2")
                    namePaint.color = Color.parseColor("#164E63")
                    distPaint.color = Color.parseColor("#0E7490")
                }
                MarkerKind.HORIZON_NATURE -> {
                    bgPaint.color = Color.parseColor("#F5F0FDF4")
                    borderPaint.color = Color.parseColor("#15803D")
                    iconPaint.color = Color.parseColor("#15803D")
                    namePaint.color = Color.parseColor("#14532D")
                    distPaint.color = Color.parseColor("#166534")
                }
                MarkerKind.HORIZON_CITY -> {
                    bgPaint.color = Color.parseColor("#EDFFFFFF")
                    borderPaint.color = Color.parseColor("#0284C7")
                    iconPaint.color = Color.parseColor("#0284C7")
                    namePaint.color = Color.parseColor("#0F172A")
                    distPaint.color = Color.parseColor("#0369A1")
                }
            }

            if (highContrast) {
                bgPaint.color = Color.WHITE
                namePaint.color = Color.BLACK
            }
            val rawName = when (marker.kind) {
                MarkerKind.QIBLA -> QiblaReference.shortLabel(cityLang)
                MarkerKind.BACKTRACK_START -> com.arballcompass.geo.PlaceLocalization.localizeSpecialLabel("START", cityLang)
                else -> marker.city.displayName(cityLang)
            }
            val labelName = if (rawName.length > 14) rawName.take(13) + "…" else rawName
            val suffixText = if (marker.kind == MarkerKind.HORIZON_PEAK && marker.city.elevationMeters != null) {
                "$distText • ${marker.city.elevationMeters}m"
            } else {
                distText
            }

            val iconSize = if (marker.isTrackedTarget) 15f else 12f
            val padHoriz = 20f
            val gapAfterIcon = 10f
            val gapBetween = 12f
            val nameW = namePaint.measureText(labelName)
            val distW = distPaint.measureText(suffixText)
            val contentW = iconSize + gapAfterIcon + nameW + gapBetween + distW
            // Content-fitted pill width (tightly hugs the label, never bloated!)
            val pillW = (contentW + padHoriz * 2f).coerceIn(138f, CELL_W - 12f)
            val pillLeft = cellLeft + (CELL_W - pillW) * 0.5f
            val pillRight = pillLeft + pillW
            val rect = RectF(pillLeft, cellTop + 7f, pillRight, cellTop + CELL_H - 7f)
            val cornerR = (CELL_H - 14f) * 0.48f

            canvas.drawRoundRect(rect, cornerR, cornerR, bgPaint)
            canvas.drawRoundRect(rect, cornerR, cornerR, borderPaint)

            val startX = pillLeft + (pillW - contentW) * 0.5f
            val centerY = cellTop + CELL_H * 0.5f

            when (marker.kind) {
                MarkerKind.HORIZON_PEAK -> {
                    val path = Path().apply {
                        moveTo(startX + iconSize * 0.5f, centerY - iconSize * 0.45f)
                        lineTo(startX + iconSize, centerY + iconSize * 0.45f)
                        lineTo(startX, centerY + iconSize * 0.45f)
                        close()
                    }
                    canvas.drawPath(path, iconPaint)
                }
                MarkerKind.HORIZON_AIRPORT -> {
                    // Sleek forward-pointing flight arrow glyph
                    val path = Path().apply {
                        moveTo(startX + iconSize, centerY)
                        lineTo(startX + iconSize * 0.15f, centerY - iconSize * 0.45f)
                        lineTo(startX + iconSize * 0.35f, centerY)
                        lineTo(startX + iconSize * 0.15f, centerY + iconSize * 0.45f)
                        close()
                    }
                    canvas.drawPath(path, iconPaint)
                }
                MarkerKind.HORIZON_LANDMARK -> {
                    // Crisp monument square/star glyph
                    val s = iconSize * 0.42f
                    canvas.drawRect(
                        startX + iconSize * 0.5f - s,
                        centerY - s,
                        startX + iconSize * 0.5f + s,
                        centerY + s,
                        iconPaint
                    )
                }
                MarkerKind.QIBLA, MarkerKind.BACKTRACK_START -> {
                    val path = Path().apply {
                        moveTo(startX + iconSize * 0.5f, centerY - iconSize * 0.5f)
                        lineTo(startX + iconSize, centerY)
                        lineTo(startX + iconSize * 0.5f, centerY + iconSize * 0.5f)
                        lineTo(startX, centerY)
                        close()
                    }
                    canvas.drawPath(path, iconPaint)
                }
                else -> {
                    canvas.drawCircle(startX + iconSize * 0.5f, centerY, iconSize * 0.44f, iconPaint)
                }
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

            // Tight UVs matching ONLY the content-fitted pill!
            val uvPadX = 3f
            val u0 = (pillLeft - uvPadX).coerceAtLeast(cellLeft) / ATLAS_W
            val u1 = (pillRight + uvPadX).coerceAtMost(cellLeft + CELL_W) / ATLAS_W
            val v0 = (cellTop + 2f) / ATLAS_H
            val v1 = (cellTop + CELL_H - 2f) / ATLAS_H

            // World-space quad dimensions strictly proportional to pill pixel aspect ratio, zoom & HorizonLabelScale!
            val halfH = (if (marker.isTrackedTarget) 0.25f else 0.21f) * zoomScale * labelScale
            val pillPixelW = (pillW + uvPadX * 2f)
            val pillPixelH = (CELL_H - 4f)
            val halfW = halfH * (pillPixelW / pillPixelH)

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

                val originNearUser = floatArrayOf(dirX * 0.40f, dirY * 0.40f, -1.65f)
                val horizonPoint = floatArrayOf(dirX * sphereR, dirY * sphereR, 0f)

                when (marker.kind) {
                    MarkerKind.QIBLA -> {
                        addWorldRibbonSegment(qiblaRibbons, originNearUser, horizonPoint, halfWidth = 0.048f * zoomScale)
                    }
                    MarkerKind.BACKTRACK_START -> {
                        addWorldRibbonSegment(backtrackRibbons, originNearUser, horizonPoint, halfWidth = 0.048f * zoomScale)
                    }
                    MarkerKind.CUSTOM_WAYPOINT -> {
                        addWorldRibbonSegment(waypointRibbons, originNearUser, horizonPoint, halfWidth = 0.048f * zoomScale)
                    }
                    else -> {
                        // Plain normal straight red line from viewer to tracked city (no custom thickness)
                        addSegment(trackedLines, originNearUser, horizonPoint)
                    }
                }

                val stemTop = OrientationMath.sphericalEnuToCartesian(az, (el - 1.5f).coerceAtLeast(0.8f), labelR)
                val horizonOnLabelR = OrientationMath.sphericalEnuToCartesian(az, 0f, labelR)
                addSegment(targetBeacons, horizonOnLabelR, stemTop)

                val dTop = OrientationMath.sphericalEnuToCartesian(az, 1.1f * zoomScale, labelR)
                val dRight = OrientationMath.sphericalEnuToCartesian(az + 1.0f * zoomScale, 0f, labelR)
                val dBottom = OrientationMath.sphericalEnuToCartesian(az, -1.1f * zoomScale, labelR)
                val dLeft = OrientationMath.sphericalEnuToCartesian(az - 1.0f * zoomScale, 0f, labelR)
                addSegment(targetBeacons, dTop, dRight)
                addSegment(targetBeacons, dRight, dBottom)
                addSegment(targetBeacons, dBottom, dLeft)
                addSegment(targetBeacons, dLeft, dTop)
            } else {
                val baseElev = if (marker.kind == MarkerKind.HORIZON_PEAK && marker.trueElevationDeg > 0.5f) {
                    marker.trueElevationDeg.coerceIn(0f, el - 1.2f)
                } else {
                    0f
                }
                val base = OrientationMath.sphericalEnuToCartesian(az, baseElev, labelR)
                val topPt = OrientationMath.sphericalEnuToCartesian(az, (el - 1.3f).coerceAtLeast(baseElev + 0.5f), labelR)
                addSegment(stems, base, topPt)

                val tickL = OrientationMath.sphericalEnuToCartesian(az - 0.45f * zoomScale, baseElev, labelR)
                val tickR = OrientationMath.sphericalEnuToCartesian(az + 0.45f * zoomScale, baseElev, labelR)
                addSegment(stems, tickL, tickR)
            }
        }

        // Offline Backtrack breadcrumb trail rendered as a glowing amber ground-projected ribbon
        if (trail.size >= 2) {
            for (i in 0 until trail.size - 1) {
                val a = trail[i]
                val b = trail[i + 1]
                val elevA = (-14f / (1f + (a.distanceKm.toFloat() * 12f))).coerceIn(-16f, -1.2f)
                val elevB = (-14f / (1f + (b.distanceKm.toFloat() * 12f))).coerceIn(-16f, -1.2f)
                val pA = OrientationMath.sphericalEnuToCartesian(a.trueBearingDeg, elevA, sphereR * 0.94f)
                val pB = OrientationMath.sphericalEnuToCartesian(b.trueBearingDeg, elevB, sphereR * 0.94f)
                addWorldRibbonSegment(backtrackRibbons, pA, pB, halfWidth = 0.042f * zoomScale)
            }
        }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        horizonStemsBuffer = if (stems.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(stems) else null
        horizonStemsVertexCount = stems.size / 3

        trackedCityLinesBuffer = if (trackedLines.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(trackedLines) else null
        trackedCityLinesVertexCount = trackedLines.size / 3

        qiblaRibbonBuffer = if (qiblaRibbons.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(qiblaRibbons) else null
        qiblaRibbonVertexCount = qiblaRibbons.size / 3

        waypointRibbonBuffer = if (waypointRibbons.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(waypointRibbons) else null
        waypointRibbonVertexCount = waypointRibbons.size / 3

        backtrackRibbonBuffer = if (backtrackRibbons.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(backtrackRibbons) else null
        backtrackRibbonVertexCount = backtrackRibbons.size / 3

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
        nightVisionRed: Boolean,
        highContrast: Boolean = false
    ) {
        if (horizonStemsVertexCount == 0 &&
            trackedCityLinesVertexCount == 0 &&
            qiblaRibbonVertexCount == 0 &&
            waypointRibbonVertexCount == 0 &&
            backtrackRibbonVertexCount == 0 &&
            targetBeaconsVertexCount == 0
        ) return

        val effOpacity = if (highContrast) 1.0f else opacity

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, trueNorthMvpMatrix, 0)

        horizonStemsBuffer?.let { buf ->
            if (horizonStemsVertexCount > 0) {
                if (highContrast && !nightVisionRed) {
                    GLES30.glLineWidth(4.4f)
                    GLES30.glUniform4f(colorHandle, 0.0f, 0.0f, 0.0f, 0.72f)
                    drawVertexLines(buf, horizonStemsVertexCount)
                }
                GLES30.glLineWidth(if (highContrast) 3.0f else 2.0f)
                when {
                    nightVisionRed -> GLES30.glUniform4f(colorHandle, 0.92f, 0.16f, 0.16f, (0.86f * effOpacity).coerceIn(0f, 1f))
                    highContrast && isLiveCamera -> GLES30.glUniform4f(colorHandle, 0.92f, 0.98f, 1.0f, 1.0f)
                    isLiveCamera -> GLES30.glUniform4f(colorHandle, 0.72f, 0.92f, 1.0f, (0.82f * effOpacity).coerceIn(0f, 1f))
                    else -> GLES30.glUniform4f(colorHandle, 0.01f, 0.45f, 0.74f, (0.90f * effOpacity).coerceIn(0f, 1f))
                }
                drawVertexLines(buf, horizonStemsVertexCount)
            }
        }

        // Plain normal straight red line for tracked cities (no custom thickness; crisp contrast boost when High Contrast is active)
        trackedCityLinesBuffer?.let { buf ->
            if (trackedCityLinesVertexCount > 0) {
                if (highContrast && !nightVisionRed) {
                    GLES30.glLineWidth(6.0f)
                    GLES30.glUniform4f(colorHandle, 0.0f, 0.0f, 0.0f, 0.75f)
                    drawVertexLines(buf, trackedCityLinesVertexCount)
                }
                GLES30.glLineWidth(if (highContrast) 4.4f else 3.2f)
                GLES30.glUniform4f(colorHandle, 0.99f, 0.14f, 0.30f, (if (highContrast) 1.0f else 0.96f * effOpacity).coerceIn(0f, 1f))
                drawVertexLines(buf, trackedCityLinesVertexCount)
            }
        }

        qiblaRibbonBuffer?.let { buf ->
            if (qiblaRibbonVertexCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(colorHandle, 0.98f, 0.25f, 0.20f, (0.98f * effOpacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(colorHandle, 0.04f, 0.92f, 0.58f, (if (highContrast) 1.0f else 0.96f * effOpacity).coerceIn(0f, 1f))
                }
                drawVertexTriangles(buf, qiblaRibbonVertexCount)
            }
        }

        waypointRibbonBuffer?.let { buf ->
            if (waypointRibbonVertexCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(colorHandle, 0.95f, 0.20f, 0.20f, (0.98f * effOpacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(colorHandle, 0.44f, 0.40f, 1.0f, (if (highContrast) 1.0f else 0.95f * effOpacity).coerceIn(0f, 1f))
                }
                drawVertexTriangles(buf, waypointRibbonVertexCount)
            }
        }

        backtrackRibbonBuffer?.let { buf ->
            if (backtrackRibbonVertexCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(colorHandle, 0.96f, 0.32f, 0.18f, (0.98f * effOpacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(colorHandle, 1.0f, 0.72f, 0.08f, (if (highContrast) 1.0f else 0.94f * effOpacity).coerceIn(0f, 1f))
                }
                drawVertexTriangles(buf, backtrackRibbonVertexCount)
            }
        }

        targetBeaconsBuffer?.let { buf ->
            if (targetBeaconsVertexCount > 0) {
                if (highContrast && !nightVisionRed) {
                    GLES30.glLineWidth(5.4f)
                    GLES30.glUniform4f(colorHandle, 0.0f, 0.0f, 0.0f, 0.72f)
                    drawVertexLines(buf, targetBeaconsVertexCount)
                }
                GLES30.glLineWidth(if (highContrast) 4.0f else 3.0f)
                GLES30.glUniform4f(colorHandle, 1.0f, 0.20f, 0.34f, (if (highContrast) 1.0f else 0.94f * effOpacity).coerceIn(0f, 1f))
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
        opacity: Float,
        highContrast: Boolean = false
    ) {
        val buf = labelsBuffer ?: return
        if (labelsVertexCount == 0 || textureId == 0) return

        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, trueNorthMvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(textureHandle, 0)
        GLES30.glUniform1f(alphaHandle, if (highContrast) 1.0f else opacity.coerceIn(0.80f, 1.0f))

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

    private fun drawVertexTriangles(buf: FloatBuffer, count: Int) {
        buf.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, count)
        GLES30.glDisableVertexAttribArray(0)
    }

    private fun addSegment(out: MutableList<Float>, a: FloatArray, b: FloatArray) {
        out.add(a[0]); out.add(a[1]); out.add(a[2])
        out.add(b[0]); out.add(b[1]); out.add(b[2])
    }

    /**
     * Emits a camera-facing 3D ribbon quad (2 triangles) between world points [a] and [b].
     */
    private fun addWorldRibbonSegment(
        out: MutableList<Float>,
        a: FloatArray,
        b: FloatArray,
        halfWidth: Float
    ) {
        val dx = b[0] - a[0]
        val dy = b[1] - a[1]
        val dz = b[2] - a[2]
        // Side vector perpendicular to segment and world-up (0,0,1)
        var sx = dy
        var sy = -dx
        var sz = 0f
        var len = sqrt(sx * sx + sy * sy)
        if (len < 1e-4f) {
            sx = 1f; sy = 0f; sz = 0f; len = 1f
        }
        val scale = halfWidth / len
        sx *= scale; sy *= scale; sz *= scale

        val aL = floatArrayOf(a[0] - sx, a[1] - sy, a[2] - sz)
        val aR = floatArrayOf(a[0] + sx, a[1] + sy, a[2] + sz)
        val bL = floatArrayOf(b[0] - sx, b[1] - sy, b[2] - sz)
        val bR = floatArrayOf(b[0] + sx, b[1] + sy, b[2] + sz)

        addTri(out, aL, bL, bR)
        addTri(out, aL, bR, aR)
    }

    private fun addTri(out: MutableList<Float>, p1: FloatArray, p2: FloatArray, p3: FloatArray) {
        out.add(p1[0]); out.add(p1[1]); out.add(p1[2])
        out.add(p2[0]); out.add(p2[1]); out.add(p2[2])
        out.add(p3[0]); out.add(p3[1]); out.add(p3[2])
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
