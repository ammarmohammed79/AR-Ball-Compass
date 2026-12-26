package com.arballcompass.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.arballcompass.geo.GeoMath
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.sensor.OrientationMath
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Stamps crisp AR Ball Compass telemetry onto a captured OpenGL AR framebuffer
 * (all stacked cleanly in the top-left corner matching the live HUD) and saves it
 * to the device's Pictures/AR Ball Compass gallery folder.
 */
object ArPhotoSaver {

    fun saveWithTelemetryWatermark(
        context: Context,
        rawGlBitmap: Bitmap,
        uiState: CompassUiState,
        settings: CompassSettings,
        activeTargetLabel: String? = null
    ): Result<String> = runCatching {
        val mutable = rawGlBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val w = mutable.width.toFloat()
        val h = mutable.height.toFloat()
        val scale = (w / 1080f).coerceIn(0.6f, 2.5f)
        val headingStr = GeoMath.formatHeading(uiState.displayAzimuthDeg, settings.angleUnit)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val loc = uiState.location
        val altStr = if (loc.hasFix) {
            OrientationMath.formatAltitude(loc.altitudeMeters, settings.altitudeUnit)
        } else {
            "--"
        }

        if (settings.proPhotoGeoStamp) {
            drawProGeoStampBanner(
                canvas = canvas,
                w = w,
                h = h,
                scale = scale,
                headingStr = headingStr,
                uiState = uiState,
                settings = settings,
                altStr = altStr,
                timestamp = stamp,
                activeTargetLabel = activeTargetLabel
            )
        } else {
            drawMinimalTopLeftWatermark(
                canvas = canvas,
                h = h,
                scale = scale,
                headingStr = headingStr,
                uiState = uiState,
                settings = settings,
                altStr = altStr,
                timestamp = stamp
            )
        }

        val fileName = "ARBallCompass_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        saveBitmapToGallery(context, mutable, fileName)
        mutable.recycle()
        fileName
    }

    private fun drawProGeoStampBanner(
        canvas: Canvas,
        w: Float,
        h: Float,
        scale: Float,
        headingStr: String,
        uiState: CompassUiState,
        settings: CompassSettings,
        altStr: String,
        timestamp: String,
        activeTargetLabel: String?
    ) {
        val loc = uiState.location
        val bannerH = (if (activeTargetLabel != null) 258f else 222f) * scale
        val bannerTop = h - bannerH
        val padX = 36f * scale

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(214, 12, 18, 30)
            style = Paint.Style.FILL
        }
        val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (settings.sphereTheme.accentHex.toInt() or (0xFF shl 24))
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, bannerTop, w, h, bgPaint)
        canvas.drawRect(0f, bannerTop, w, bannerTop + 5f * scale, accentLinePaint)

        // Miniature compass rose badge on bottom-left of banner
        val roseRadius = 56f * scale
        val roseCx = padX + roseRadius
        val roseCy = bannerTop + bannerH * 0.52f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f * scale
        }
        canvas.drawCircle(roseCx, roseCy, roseRadius, ringPaint)
        canvas.drawCircle(roseCx, roseCy, roseRadius * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        // North needle rotated by -displayAzimuthDeg
        val rad = Math.toRadians((-uiState.displayAzimuthDeg).toDouble())
        val nx = roseCx + (roseRadius * 0.78f * kotlin.math.sin(rad)).toFloat()
        val ny = roseCy - (roseRadius * 0.78f * kotlin.math.cos(rad)).toFloat()
        val sx = roseCx - (roseRadius * 0.55f * kotlin.math.sin(rad)).toFloat()
        val sy = roseCy + (roseRadius * 0.55f * kotlin.math.cos(rad)).toFloat()
        val northNeedle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF4D5A")
            strokeWidth = 6f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val southNeedle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 226, 232, 240)
            strokeWidth = 4.5f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(roseCx, roseCy, sx, sy, southNeedle)
        canvas.drawLine(roseCx, roseCy, nx, ny, northNeedle)

        val textStartX = roseCx + roseRadius + 28f * scale
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = 23f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val bigHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(240, 241, 245, 249)
            textSize = 25f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 203, 213, 225)
            textSize = 23f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE047")
            textSize = 24f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var y = bannerTop + 42f * scale
        canvas.drawText("AR BALL COMPASS • ${settings.northMode.shortLabel}", textStartX, y, brandPaint)

        y += 58f * scale
        canvas.drawText("$headingStr ${uiState.cardinalDirection}", textStartX, y, bigHeadingPaint)

        y += 38f * scale
        canvas.drawText(
            String.format(
                Locale.US,
                "ALT %s  •  EL %+d°  •  ROLL %+d°",
                altStr,
                uiState.pitchDeg.roundToInt(),
                uiState.rollDeg.roundToInt()
            ),
            textStartX,
            y,
            infoPaint
        )

        y += 34f * scale
        val coordsStr = if (loc.hasFix) {
            "${OrientationMath.formatCoordinate(loc.latitude, true, settings.coordinateFormat)}  ${OrientationMath.formatCoordinate(loc.longitude, false, settings.coordinateFormat)}"
        } else {
            "GPS: NO FIX"
        }
        canvas.drawText(coordsStr, textStartX, y, subPaint)

        y += 32f * scale
        val declStr = if (loc.hasFix) " • DECL ${OrientationMath.formatDeclination(loc.declinationDegrees)}" else ""
        canvas.drawText("$timestamp$declStr", textStartX, y, subPaint)

        if (!activeTargetLabel.isNullOrBlank()) {
            y += 34f * scale
            canvas.drawText(activeTargetLabel.take(46), textStartX, y, targetPaint)
        }
    }

    private fun drawMinimalTopLeftWatermark(
        canvas: Canvas,
        h: Float,
        scale: Float,
        headingStr: String,
        uiState: CompassUiState,
        settings: CompassSettings,
        altStr: String,
        timestamp: String
    ) {
        val shadowColor = Color.argb(190, 0, 0, 0)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(6f * scale, 0f, 2f * scale, shadowColor)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 92f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(8f * scale, 0f, 3f * scale, shadowColor)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(6f * scale, 0f, 2f * scale, shadowColor)
        }
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = 28f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            setShadowLayer(5f * scale, 0f, 2f * scale, shadowColor)
        }

        val padX = 44f * scale
        val topY = 92f * scale
        val lineGap = 40f * scale

        canvas.drawText("AR BALL COMPASS", padX, topY, titlePaint)
        canvas.drawText("$headingStr ${uiState.cardinalDirection}", padX, topY + 94f * scale, headingPaint)
        var y = topY + 140f * scale
        canvas.drawText(settings.northMode.shortLabel, padX, y, titlePaint)
        y += lineGap

        val loc = uiState.location
        canvas.drawText(
            String.format(Locale.US, "EL %+d° • ROLL %+d°", uiState.pitchDeg.roundToInt(), uiState.rollDeg.roundToInt()),
            padX,
            y,
            monoPaint
        )
        y += lineGap
        canvas.drawText("ALT $altStr", padX, y, monoPaint)
        if (loc.hasFix) {
            y += lineGap
            canvas.drawText(OrientationMath.formatCoordinate(loc.latitude, true, settings.coordinateFormat), padX, y, monoPaint)
            y += lineGap
            canvas.drawText(OrientationMath.formatCoordinate(loc.longitude, false, settings.coordinateFormat), padX, y, monoPaint)
            y += lineGap
            canvas.drawText("DECL ${OrientationMath.formatDeclination(loc.declinationDegrees)}", padX, y, monoPaint)
        }
        canvas.drawText(timestamp, padX, h - 48f * scale, footPaint)
    }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AR Ball Compass")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create gallery entry")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "AR Ball Compass"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        }
    }
}
