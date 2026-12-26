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
 * (live rear camera + 3D compass sphere + cities + sight-lines) and saves it
 * to the device's Pictures/AR Ball Compass gallery folder.
 */
object ArPhotoSaver {

    fun saveWithTelemetryWatermark(
        context: Context,
        rawGlBitmap: Bitmap,
        uiState: CompassUiState,
        settings: CompassSettings
    ): Result<String> = runCatching {
        val mutable = rawGlBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val w = mutable.width.toFloat()
        val h = mutable.height.toFloat()
        val scale = (w / 1080f).coerceIn(0.6f, 2.5f)

        val shadowColor = Color.argb(190, 0, 0, 0)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(6f * scale, 0f, 2f * scale, shadowColor)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 96f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(8f * scale, 0f, 3f * scale, shadowColor)
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f * scale
            textAlign = Paint.Align.RIGHT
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
        val headingInt = uiState.displayAzimuthDeg.roundToInt() % 360

        // Top-Left telemetry stamp
        canvas.drawText("AR BALL COMPASS", padX, topY, titlePaint)
        canvas.drawText(
            String.format(Locale.US, "%03d° %s", headingInt, uiState.cardinalDirection),
            padX,
            topY + 96f * scale,
            headingPaint
        )
        canvas.drawText(settings.northMode.shortLabel, padX, topY + 144f * scale, titlePaint)

        // Top-Right telemetry stamp (Elevation, Altitude, GPS, Declination)
        val loc = uiState.location
        val lineGap = 42f * scale
        var ry = topY
        canvas.drawText(
            String.format(Locale.US, "EL %+d° • ROLL %+d°", uiState.pitchDeg.roundToInt(), uiState.rollDeg.roundToInt()),
            w - padX,
            ry,
            rightPaint
        )
        ry += lineGap
        val altStr = if (loc.hasFix) {
            "ALT ${OrientationMath.formatAltitude(loc.altitudeMeters, settings.altitudeUnit)}"
        } else {
            "ALT --"
        }
        canvas.drawText(altStr, w - padX, ry, rightPaint)
        if (loc.hasFix) {
            ry += lineGap
            canvas.drawText(
                OrientationMath.formatCoordinate(loc.latitude, true, settings.coordinateFormat),
                w - padX,
                ry,
                rightPaint
            )
            ry += lineGap
            canvas.drawText(
                OrientationMath.formatCoordinate(loc.longitude, false, settings.coordinateFormat),
                w - padX,
                ry,
                rightPaint
            )
            ry += lineGap
            canvas.drawText(
                "DECL ${OrientationMath.formatDeclination(loc.declinationDegrees)}",
                w - padX,
                ry,
                rightPaint
            )
        }

        // Bottom timestamp stamp
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        canvas.drawText(stamp, padX, h - 48f * scale, footPaint)

        val fileName = "ARBallCompass_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        saveBitmapToGallery(context, mutable, fileName)
        mutable.recycle()
        fileName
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
