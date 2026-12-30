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
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.sensor.OrientationMath
import java.nio.FloatBuffer
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * High-visibility OpenGL ES 3.0 Celestial Layer:
 * - Bold 3D triangle-strip glowing ribbons for BOTH the 24h Sun diurnal arc (vivid golden amber)
 *   AND the 24h Moon diurnal arc (luminous silver-indigo) — never thinned out by GPU glLineWidth clamps.
 * - Hourly glowing tick diamonds along the daytime Sun path.
 * - Vertical azimuth drop-lines from Sun & Moon to the horizon.
 * - Crisp high-contrast badges for SUN, MOON, SUNRISE, and SUNSET on the horizon!
 */
class CelestialGlLayer {

    private val lock = Any()
    private var pendingSnapshot: CelestialMath.CelestialSnapshot? = null
    private var pendingLanguage: CityNameLanguage = CityNameLanguage.ENGLISH
    private var pendingZoomRatio: Float = 1f
    private var pendingThicknessScale: Float = 1f
    private var isDirty = false

    private var textureId = 0

    // Sun glowing outer + crisp inner ribbons (GL_TRIANGLES)
    private var sunDayGlowBuffer: FloatBuffer? = null
    private var sunDayGlowCount = 0
    private var sunDayCoreBuffer: FloatBuffer? = null
    private var sunDayCoreCount = 0
    private var sunNightBuffer: FloatBuffer? = null
    private var sunNightCount = 0

    // Hourly marker diamonds along the Sun daytime path
    private var hourMarkersBuffer: FloatBuffer? = null
    private var hourMarkersCount = 0

    // Moon glowing outer + crisp inner ribbons (GL_TRIANGLES)
    private var moonDayGlowBuffer: FloatBuffer? = null
    private var moonDayGlowCount = 0
    private var moonDayCoreBuffer: FloatBuffer? = null
    private var moonDayCoreCount = 0
    private var moonNightBuffer: FloatBuffer? = null
    private var moonNightCount = 0

    // Drop lines from Sun/Moon to horizon
    private var dropLinesBuffer: FloatBuffer? = null
    private var dropLinesCount = 0

    // Badges (Sun, Moon, Sunrise, Sunset)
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

    fun updateCelestial(
        snapshot: CelestialMath.CelestialSnapshot?,
        language: CityNameLanguage = CityNameLanguage.ENGLISH,
        zoomRatio: Float = 1f,
        thicknessScale: Float = 1f
    ) {
        val clampedZoom = zoomRatio.coerceIn(1f, 4f)
        val clampedThickness = thicknessScale.coerceIn(0.4f, 2.5f)
        synchronized(lock) {
            if (pendingSnapshot == snapshot &&
                pendingLanguage == language &&
                kotlin.math.abs(pendingZoomRatio - clampedZoom) < 0.05f &&
                kotlin.math.abs(pendingThicknessScale - clampedThickness) < 0.02f
            ) return
            pendingSnapshot = snapshot
            pendingLanguage = language
            pendingZoomRatio = clampedZoom
            pendingThicknessScale = clampedThickness
            isDirty = true
        }
    }

    fun syncIfNeeded() {
        val snapshot: CelestialMath.CelestialSnapshot?
        val lang: CityNameLanguage
        val zoom: Float
        val thick: Float
        synchronized(lock) {
            if (!isDirty) return
            snapshot = pendingSnapshot
            lang = pendingLanguage
            zoom = pendingZoomRatio
            thick = pendingThicknessScale
            isDirty = false
        }

        if (snapshot == null || textureId == 0) {
            sunDayGlowCount = 0
            sunDayCoreCount = 0
            sunNightCount = 0
            hourMarkersCount = 0
            moonDayGlowCount = 0
            moonDayCoreCount = 0
            moonNightCount = 0
            dropLinesCount = 0
            badgesVertexCount = 0
            return
        }

        val radius = SphereGeometryBuilder.SPHERE_RADIUS * 0.945f
        val zoomScale = (1f / zoom).coerceIn(0.35f, 1f)
        val wScale = zoomScale * thick

        val sunGlow = mutableListOf<Float>()
        val sunCore = mutableListOf<Float>()
        val sunNight = mutableListOf<Float>()
        val hourDots = mutableListOf<Float>()

        val sunPts = snapshot.sunPathPoints
        for (i in 0 until sunPts.size - 1) {
            val a = sunPts[i]
            val b = sunPts[i + 1]
            val pA = OrientationMath.sphericalEnuToCartesian(a.azimuthDeg, a.altitudeDeg, radius)
            val pB = OrientationMath.sphericalEnuToCartesian(b.azimuthDeg, b.altitudeDeg, radius)
            if (a.altitudeDeg >= -1.5f || b.altitudeDeg >= -1.5f) {
                addSphereRibbonSegment(sunGlow, pA, pB, halfWidth = 0.155f * wScale)
                addSphereRibbonSegment(sunCore, pA, pB, halfWidth = 0.068f * wScale)
                // Add crisp hourly marker diamond every 4 samples (4 * 15min = 1 hour)
                if (i % 4 == 0 && a.altitudeDeg > 1.5f) {
                    addSphereDiamond(hourDots, a.azimuthDeg, a.altitudeDeg, radius * 0.996f, (0.135f * zoomScale * thick.coerceIn(0.75f, 1.5f)))
                }
            } else {
                addSphereRibbonSegment(sunNight, pA, pB, halfWidth = 0.042f * wScale)
            }
        }

        val moonGlow = mutableListOf<Float>()
        val moonCore = mutableListOf<Float>()
        val moonNight = mutableListOf<Float>()
        val moonPts = snapshot.moonPathPoints
        for (i in 0 until moonPts.size - 1) {
            val a = moonPts[i]
            val b = moonPts[i + 1]
            val pA = OrientationMath.sphericalEnuToCartesian(a.azimuthDeg, a.altitudeDeg, radius * 0.992f)
            val pB = OrientationMath.sphericalEnuToCartesian(b.azimuthDeg, b.altitudeDeg, radius * 0.992f)
            if (a.altitudeDeg >= -1.5f || b.altitudeDeg >= -1.5f) {
                addSphereRibbonSegment(moonGlow, pA, pB, halfWidth = 0.135f * wScale)
                addSphereRibbonSegment(moonCore, pA, pB, halfWidth = 0.058f * wScale)
            } else {
                addSphereRibbonSegment(moonNight, pA, pB, halfWidth = 0.036f * wScale)
            }
        }

        // Azimuth drop lines from Sun & Moon down to horizon (helps locate Sun/Moon azimuth immediately)
        val drops = mutableListOf<Float>()
        val sunPos = snapshot.sun
        val sunP = OrientationMath.sphericalEnuToCartesian(sunPos.azimuthDeg, sunPos.altitudeDeg, radius)
        val sunHor = OrientationMath.sphericalEnuToCartesian(sunPos.azimuthDeg, 0f, radius)
        addLineSeg(drops, sunP, sunHor)

        val moonPos = snapshot.moon.position
        val moonP = OrientationMath.sphericalEnuToCartesian(moonPos.azimuthDeg, moonPos.altitudeDeg, radius)
        val moonHor = OrientationMath.sphericalEnuToCartesian(moonPos.azimuthDeg, 0f, radius)
        addLineSeg(drops, moonP, moonHor)

        // 4-row 512x512 atlas: row 0 = SUN, row 1 = MOON, row 2 = SUNRISE, row 3 = SUNSET
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        drawSunCell(canvas, snapshot.sun, lang)
        drawMoonCell(canvas, snapshot.moon, lang)
        snapshot.sunrise?.let { drawHorizonSunCell(canvas, rowIndex = 2, isSunrise = true, timeStr = it.formattedLocalTime, lang = lang) }
        snapshot.sunset?.let { drawHorizonSunCell(canvas, rowIndex = 3, isSunrise = false, timeStr = it.formattedLocalTime, lang = lang) }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()

        val quads = mutableListOf<Float>()
        val badgeW = 1.48f * zoomScale
        val badgeH = 0.37f * zoomScale

        // Sun badge
        quads.addAll(
            SphereGeometryBuilder.buildInteriorQuad(
                azimuthDeg = snapshot.sun.azimuthDeg,
                elevationDeg = snapshot.sun.altitudeDeg,
                radius = radius * 0.99f,
                halfWidthWorld = badgeW,
                halfHeightWorld = badgeH,
                u0 = 0.01f, v0 = 0.01f, u1 = 0.99f, v1 = 0.24f
            ).toList()
        )

        // Moon badge
        quads.addAll(
            SphereGeometryBuilder.buildInteriorQuad(
                azimuthDeg = snapshot.moon.position.azimuthDeg,
                elevationDeg = snapshot.moon.position.altitudeDeg,
                radius = radius * 0.99f,
                halfWidthWorld = badgeW,
                halfHeightWorld = badgeH,
                u0 = 0.01f, v0 = 0.26f, u1 = 0.99f, v1 = 0.49f
            ).toList()
        )

        // Sunrise horizon badge (placed slightly below horizon at -4.2° so it never clashes with city pills above horizon!)
        snapshot.sunrise?.let { rise ->
            quads.addAll(
                SphereGeometryBuilder.buildInteriorQuad(
                    azimuthDeg = rise.azimuthDeg,
                    elevationDeg = -4.2f,
                    radius = radius * 0.99f,
                    halfWidthWorld = 1.32f * zoomScale,
                    halfHeightWorld = 0.30f * zoomScale,
                    u0 = 0.01f, v0 = 0.51f, u1 = 0.99f, v1 = 0.74f
                ).toList()
            )
        }

        // Sunset horizon badge (placed cleanly below horizon at -4.2°)
        snapshot.sunset?.let { set ->
            quads.addAll(
                SphereGeometryBuilder.buildInteriorQuad(
                    azimuthDeg = set.azimuthDeg,
                    elevationDeg = -4.2f,
                    radius = radius * 0.99f,
                    halfWidthWorld = 1.32f * zoomScale,
                    halfHeightWorld = 0.30f * zoomScale,
                    u0 = 0.01f, v0 = 0.76f, u1 = 0.99f, v1 = 0.99f
                ).toList()
            )
        }

        sunDayGlowBuffer = if (sunGlow.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(sunGlow) else null
        sunDayGlowCount = sunGlow.size / 3
        sunDayCoreBuffer = if (sunCore.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(sunCore) else null
        sunDayCoreCount = sunCore.size / 3
        sunNightBuffer = if (sunNight.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(sunNight) else null
        sunNightCount = sunNight.size / 3
        hourMarkersBuffer = if (hourDots.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(hourDots) else null
        hourMarkersCount = hourDots.size / 3

        moonDayGlowBuffer = if (moonGlow.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(moonGlow) else null
        moonDayGlowCount = moonGlow.size / 3
        moonDayCoreBuffer = if (moonCore.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(moonCore) else null
        moonDayCoreCount = moonCore.size / 3
        moonNightBuffer = if (moonNight.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(moonNight) else null
        moonNightCount = moonNight.size / 3

        dropLinesBuffer = if (drops.isNotEmpty()) SphereGeometryBuilder.toFloatBuffer(drops) else null
        dropLinesCount = drops.size / 3

        badgesBuffer = SphereGeometryBuilder.toFloatBuffer(quads)
        badgesVertexCount = quads.size / 5
    }

    private fun drawSunCell(canvas: Canvas, sun: CelestialMath.CelestialPosition, lang: CityNameLanguage) {
        val rect = RectF(16f, 14f, 496f, 114f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAFFFBEB")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val sunOrb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.FILL
        }
        val sunGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66F59E0B")
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#78350F")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawRoundRect(rect, 48f, 48f, bg)
        canvas.drawRoundRect(rect, 48f, 48f, border)

        val cy = 64f
        canvas.drawCircle(76f, cy, 29f, sunGlow)
        canvas.drawCircle(76f, cy, 18f, sunOrb)

        val altInt = sun.altitudeDeg.roundToInt()
        val title = com.arballcompass.geo.PlaceLocalization.localizeSpecialLabel("SUN", lang)
        val label = "$title  ${if (altInt >= 0) "+" else ""}$altInt°"
        val fm = text.fontMetrics
        canvas.drawText(label, 122f, cy - (fm.ascent + fm.descent) * 0.5f, text)
    }

    private fun drawMoonCell(canvas: Canvas, moon: CelestialMath.MoonInfo, lang: CityNameLanguage) {
        val rect = RectF(16f, 142f, 496f, 242f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF1F5F9")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F46E5")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val moonOrb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F46E5")
            style = Paint.Style.FILL
        }
        val moonCut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF1F5F9")
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawRoundRect(rect, 48f, 48f, bg)
        canvas.drawRoundRect(rect, 48f, 48f, border)

        val cy = 192f
        canvas.drawCircle(76f, cy, 20f, moonOrb)
        canvas.drawCircle(85f, cy - 4f, 15f, moonCut)

        val pct = (moon.illuminationFraction * 100f).roundToInt()
        val title = com.arballcompass.geo.PlaceLocalization.localizeSpecialLabel("MOON", lang)
        val label = "$title  $pct%"
        val fm = text.fontMetrics
        canvas.drawText(label, 122f, cy - (fm.ascent + fm.descent) * 0.5f, text)
    }

    private fun drawHorizonSunCell(
        canvas: Canvas,
        rowIndex: Int,
        isSunrise: Boolean,
        timeStr: String,
        lang: CityNameLanguage
    ) {
        val top = rowIndex * 128f + 16f
        val rect = RectF(24f, top, 488f, top + 96f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSunrise) Color.parseColor("#F5FFF7ED") else Color.parseColor("#F5FEF2F2")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSunrise) Color.parseColor("#EA580C") else Color.parseColor("#DC2626")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSunrise) Color.parseColor("#F97316") else Color.parseColor("#EF4444")
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSunrise) Color.parseColor("#9A3412") else Color.parseColor("#991B1B")
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawRoundRect(rect, 44f, 44f, bg)
        canvas.drawRoundRect(rect, 44f, 44f, border)

        val cy = top + 48f
        canvas.drawCircle(78f, cy, 15f, orb)
        val key = if (isSunrise) "Sunrise" else "Sunset"
        val title = com.arballcompass.geo.PlaceLocalization.localizeSpecialLabel(key, lang)
            .let { if (lang == CityNameLanguage.ENGLISH) it.uppercase(java.util.Locale.US) else it }
        val fm = text.fontMetrics
        canvas.drawText("$title  $timeStr", 112f, cy - (fm.ascent + fm.descent) * 0.5f, text)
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
        if (sunDayCoreCount == 0 && moonDayCoreCount == 0 && badgesVertexCount == 0) return

        GLES30.glUseProgram(lineProgram)
        GLES30.glUniformMatrix4fv(lineMvpHandle, 1, false, trueNorthMvpMatrix, 0)

        // 1. Vivid 24h SUN Path (Glowing amber outer ribbon + bright golden-yellow core)
        sunDayGlowBuffer?.let { buf ->
            if (sunDayGlowCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.92f, 0.16f, 0.10f, (0.36f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.68f, 0.05f, (0.42f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, sunDayGlowCount)
            }
        }
        sunDayCoreBuffer?.let { buf ->
            if (sunDayCoreCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.28f, 0.22f, (0.96f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.88f, 0.22f, (0.98f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, sunDayCoreCount)
            }
        }
        hourMarkersBuffer?.let { buf ->
            if (hourMarkersCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.40f, 0.32f, (0.95f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.98f, 0.80f, (0.95f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, hourMarkersCount)
            }
        }
        sunNightBuffer?.let { buf ->
            if (sunNightCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.65f, 0.10f, 0.10f, (0.38f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.95f, 0.52f, 0.16f, (0.38f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, sunNightCount)
            }
        }

        // 2. Vivid 24h MOON Path (Luminous indigo-silver outer halo + bright white-blue core)
        moonDayGlowBuffer?.let { buf ->
            if (moonDayGlowCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.80f, 0.14f, 0.18f, (0.34f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.48f, 0.56f, 1.0f, (0.40f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, moonDayGlowCount)
            }
        }
        moonDayCoreBuffer?.let { buf ->
            if (moonDayCoreCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.98f, 0.30f, 0.30f, (0.92f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.86f, 0.92f, 1.0f, (0.96f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, moonDayCoreCount)
            }
        }
        moonNightBuffer?.let { buf ->
            if (moonNightCount > 0) {
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.50f, 0.10f, 0.12f, (0.30f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 0.50f, 0.58f, 0.88f, (0.32f * opacity).coerceIn(0f, 1f))
                }
                drawTriangles(buf, moonNightCount)
            }
        }

        // 3. Azimuth Drop-Lines from Sun & Moon to Horizon
        dropLinesBuffer?.let { buf ->
            if (dropLinesCount > 0) {
                GLES30.glLineWidth(2.2f)
                if (nightVisionRed) {
                    GLES30.glUniform4f(lineColorHandle, 0.92f, 0.22f, 0.22f, (0.65f * opacity).coerceIn(0f, 1f))
                } else {
                    GLES30.glUniform4f(lineColorHandle, 1.0f, 0.86f, 0.38f, (0.68f * opacity).coerceIn(0f, 1f))
                }
                buf.position(0)
                GLES30.glEnableVertexAttribArray(0)
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
                GLES30.glDrawArrays(GLES30.GL_LINES, 0, dropLinesCount)
                GLES30.glDisableVertexAttribArray(0)
            }
        }

        // 4. Sun, Moon, Sunrise & Sunset Badges
        val bBuf = badgesBuffer ?: return
        if (badgesVertexCount == 0 || textureId == 0) return

        GLES30.glUseProgram(labelProgram)
        GLES30.glUniformMatrix4fv(labelMvpHandle, 1, false, trueNorthMvpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(labelTextureHandle, 0)
        GLES30.glUniform1f(labelAlphaHandle, opacity.coerceIn(0.85f, 1.0f))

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

    private fun drawTriangles(buf: FloatBuffer, count: Int) {
        buf.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 3 * 4, buf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, count)
        GLES30.glDisableVertexAttribArray(0)
    }

    /**
     * Builds a ribbon quad tangent to the interior sphere surface (facing the origin viewer),
     * ensuring rich, thick Sun & Moon arcs regardless of GPU glLineWidth limits.
     */
    private fun addSphereRibbonSegment(
        out: MutableList<Float>,
        a: FloatArray,
        b: FloatArray,
        halfWidth: Float
    ) {
        val tx = b[0] - a[0]
        val ty = b[1] - a[1]
        val tz = b[2] - a[2]
        // Radial outward normal at midpoint
        val nx = (a[0] + b[0]) * 0.5f
        val ny = (a[1] + b[1]) * 0.5f
        val nz = (a[2] + b[2]) * 0.5f
        // Binormal = tangent x radial (lies tangent to sphere and perpendicular to arc!)
        var bx = ty * nz - tz * ny
        var by = tz * nx - tx * nz
        var bz = tx * ny - ty * nx
        val len = sqrt(bx * bx + by * by + bz * bz)
        if (len < 1e-4f) return
        val s = halfWidth / len
        bx *= s; by *= s; bz *= s

        val aL = floatArrayOf(a[0] - bx, a[1] - by, a[2] - bz)
        val aR = floatArrayOf(a[0] + bx, a[1] + by, a[2] + bz)
        val bL = floatArrayOf(b[0] - bx, b[1] - by, b[2] - bz)
        val bR = floatArrayOf(b[0] + bx, b[1] + by, b[2] + bz)

        addTri(out, aL, bL, bR)
        addTri(out, aL, bR, aR)
    }

    private fun addSphereDiamond(
        out: MutableList<Float>,
        azDeg: Float,
        altDeg: Float,
        radius: Float,
        halfSize: Float
    ) {
        val c = OrientationMath.sphericalEnuToCartesian(azDeg, altDeg, radius)
        val nLen = sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2]).coerceAtLeast(1e-4f)
        val nx = c[0] / nLen; val ny = c[1] / nLen; val nz = c[2] / nLen
        // Tangent right = up(0,0,1) x normal
        var rx = -ny
        var ry = nx
        var rz = 0f
        val rLen = sqrt(rx * rx + ry * ry)
        if (rLen < 1e-3f) {
            rx = 1f; ry = 0f; rz = 0f
        } else {
            rx /= rLen; ry /= rLen
        }
        // Tangent up = normal x right
        val ux = ny * rz - nz * ry
        val uy = nz * rx - nx * rz
        val uz = nx * ry - ny * rx

        val top = floatArrayOf(c[0] + ux * halfSize, c[1] + uy * halfSize, c[2] + uz * halfSize)
        val bot = floatArrayOf(c[0] - ux * halfSize, c[1] - uy * halfSize, c[2] - uz * halfSize)
        val left = floatArrayOf(c[0] - rx * halfSize, c[1] - ry * halfSize, c[2] - rz * halfSize)
        val right = floatArrayOf(c[0] + rx * halfSize, c[1] + ry * halfSize, c[2] + rz * halfSize)

        addTri(out, top, left, right)
        addTri(out, bot, right, left)
    }

    private fun addTri(out: MutableList<Float>, p1: FloatArray, p2: FloatArray, p3: FloatArray) {
        out.add(p1[0]); out.add(p1[1]); out.add(p1[2])
        out.add(p2[0]); out.add(p2[1]); out.add(p2[2])
        out.add(p3[0]); out.add(p3[1]); out.add(p3[2])
    }

    private fun addLineSeg(out: MutableList<Float>, a: FloatArray, b: FloatArray) {
        out.add(a[0]); out.add(a[1]); out.add(a[2])
        out.add(b[0]); out.add(b[1]); out.add(b[2])
    }
}
