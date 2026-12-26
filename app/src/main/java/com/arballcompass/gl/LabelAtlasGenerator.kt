package com.arballcompass.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import java.nio.FloatBuffer

/**
 * Dynamically renders a crisp, Light / White high-DPI texture atlas for all 3D interior
 * compass labels (N, E, S, W, NE..NW, 0°..330°, ±30°, ±60°, ZENITH, NADIR, MN, TN)
 * designed for high legibility both over live camera horizons and Light sphere backdrops.
 */
object LabelAtlasGenerator {

    private const val ATLAS_SIZE = 1024
    private const val GRID_COLS = 4
    private const val GRID_ROWS = 8
    private const val CELL_W = ATLAS_SIZE / GRID_COLS // 256 px
    private const val CELL_H = ATLAS_SIZE / GRID_ROWS // 128 px

    data class LabelStyle(
        val text: String,
        val textColor: Int,
        val borderColor: Int,
        val bgColor: Int,
        val textSizePx: Float,
        val bold: Boolean = true
    )

    data class LabelMeshes(
        val textureId: Int,
        val cardinalBuffer: FloatBuffer,
        val cardinalVertexCount: Int,
        val degreeBuffer: FloatBuffer,
        val degreeVertexCount: Int,
        val elevationBuffer: FloatBuffer,
        val elevationVertexCount: Int,
        val secondaryMnBuffer: FloatBuffer,
        val secondaryTnBuffer: FloatBuffer
    )

    fun createLabelMeshes(radius: Float = SphereGeometryBuilder.SPHERE_RADIUS * 0.985f): LabelMeshes {
        val inkDark = Color.parseColor("#0F172A")
        val inkMid = Color.parseColor("#1E293B")
        val inkSky = Color.parseColor("#0369A1")
        val whiteGlassStrong = Color.parseColor("#EBFFFFFF")
        val whiteGlassSoft = Color.parseColor("#D4FFFFFF")
        val borderSky = Color.parseColor("#0284C7")
        val borderSoft = Color.parseColor("#990284C7")

        val styles = listOf(
            // Row 0: Cardinals
            LabelStyle("N", Color.WHITE, Color.WHITE, Color.parseColor("#EBDC2626"), 68f),
            LabelStyle("E", inkDark, borderSky, whiteGlassStrong, 64f),
            LabelStyle("S", inkDark, borderSky, whiteGlassStrong, 64f),
            LabelStyle("W", inkDark, borderSky, whiteGlassStrong, 64f),
            // Row 1: Intercardinals
            LabelStyle("NE", inkMid, borderSoft, whiteGlassSoft, 46f),
            LabelStyle("SE", inkMid, borderSoft, whiteGlassSoft, 46f),
            LabelStyle("SW", inkMid, borderSoft, whiteGlassSoft, 46f),
            LabelStyle("NW", inkMid, borderSoft, whiteGlassSoft, 46f),
            // Row 2-4: Azimuth Degrees (0°..330°)
            LabelStyle("0°", Color.parseColor("#B91C1C"), Color.parseColor("#AAEF4444"), whiteGlassSoft, 42f),
            LabelStyle("30°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("60°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("90°", inkDark, borderSky, whiteGlassStrong, 40f),
            LabelStyle("120°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("150°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("180°", inkDark, borderSky, whiteGlassStrong, 40f),
            LabelStyle("210°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("240°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("270°", inkDark, borderSky, whiteGlassStrong, 40f),
            LabelStyle("300°", inkMid, borderSoft, whiteGlassSoft, 40f),
            LabelStyle("330°", inkMid, borderSoft, whiteGlassSoft, 40f),
            // Row 5: Elevation badges
            LabelStyle("+30°", inkSky, borderSoft, whiteGlassSoft, 38f, false),
            LabelStyle("+60°", inkSky, borderSoft, whiteGlassSoft, 38f, false),
            LabelStyle("-30°", Color.parseColor("#475569"), Color.parseColor("#8864748B"), whiteGlassSoft, 38f, false),
            LabelStyle("-60°", Color.parseColor("#475569"), Color.parseColor("#8864748B"), whiteGlassSoft, 38f, false),
            // Row 6: Polar caps & secondary north markers
            LabelStyle("ZENITH +90°", inkSky, borderSky, whiteGlassStrong, 34f),
            LabelStyle("NADIR -90°", inkMid, Color.parseColor("#AA64748B"), whiteGlassStrong, 34f),
            LabelStyle("MN", Color.parseColor("#92400E"), Color.parseColor("#D97706"), Color.parseColor("#F2FEF3C7"), 44f),
            LabelStyle("TN", Color.parseColor("#065F46"), Color.parseColor("#059669"), Color.parseColor("#F2D1FAE5"), 44f)
        )

        val bitmap = renderAtlasBitmap(styles)
        val textureId = uploadTexture(bitmap)
        bitmap.recycle()

        fun uvRect(index: Int): FloatArray {
            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val padU = 2f / ATLAS_SIZE
            val padV = 2f / ATLAS_SIZE
            val u0 = col.toFloat() / GRID_COLS + padU
            val v0 = row.toFloat() / GRID_ROWS + padV
            val u1 = (col + 1).toFloat() / GRID_COLS - padU
            val v1 = (row + 1).toFloat() / GRID_ROWS - padV
            return floatArrayOf(u0, v0, u1, v1)
        }

        fun appendQuad(
            target: MutableList<Float>,
            cellIndex: Int,
            azDeg: Float,
            elDeg: Float,
            halfW: Float,
            halfH: Float
        ) {
            val uv = uvRect(cellIndex)
            val quad = SphereGeometryBuilder.buildInteriorQuad(
                azimuthDeg = azDeg,
                elevationDeg = elDeg,
                radius = radius,
                halfWidthWorld = halfW,
                halfHeightWorld = halfH,
                u0 = uv[0],
                v0 = uv[1],
                u1 = uv[2],
                v1 = uv[3]
            )
            for (v in quad) target.add(v)
        }

        // 1. Cardinals (N, E, S, W) + Intercardinals (NE, SE, SW, NW) along equator
        val cardinals = mutableListOf<Float>()
        appendQuad(cardinals, 0, 0f, 0f, 1.05f, 0.56f)     // N
        appendQuad(cardinals, 1, 90f, 0f, 0.92f, 0.50f)    // E
        appendQuad(cardinals, 2, 180f, 0f, 0.92f, 0.50f)   // S
        appendQuad(cardinals, 3, 270f, 0f, 0.92f, 0.50f)   // W

        appendQuad(cardinals, 4, 45f, 0f, 0.74f, 0.40f)    // NE
        appendQuad(cardinals, 5, 135f, 0f, 0.74f, 0.40f)   // SE
        appendQuad(cardinals, 6, 225f, 0f, 0.74f, 0.40f)   // SW
        appendQuad(cardinals, 7, 315f, 0f, 0.74f, 0.40f)   // NW

        // 2. Degree labels around horizon (-5.8° elevation)
        val degrees = mutableListOf<Float>()
        for (i in 0 until 12) {
            val az = i * 30f
            appendQuad(degrees, 8 + i, az, -5.8f, 0.72f, 0.36f)
        }

        // 3. Elevation labels along N, E, S, W meridians + Zenith/Nadir polar badges
        val elevations = mutableListOf<Float>()
        for (az in listOf(0f, 90f, 180f, 270f)) {
            appendQuad(elevations, 20, az, 30f, 0.64f, 0.32f)
            appendQuad(elevations, 21, az, 60f, 0.64f, 0.32f)
            appendQuad(elevations, 22, az, -30f, 0.64f, 0.32f)
            appendQuad(elevations, 23, az, -60f, 0.64f, 0.32f)
        }
        appendQuad(elevations, 24, 0f, 90f, 1.35f, 0.62f)
        appendQuad(elevations, 25, 0f, -90f, 1.35f, 0.62f)

        // 4. Secondary North badges (MN / TN)
        val mnList = mutableListOf<Float>()
        appendQuad(mnList, 26, 0f, 14.5f, 0.62f, 0.34f)
        val tnList = mutableListOf<Float>()
        appendQuad(tnList, 27, 0f, 14.5f, 0.62f, 0.34f)

        return LabelMeshes(
            textureId = textureId,
            cardinalBuffer = SphereGeometryBuilder.toFloatBuffer(cardinals),
            cardinalVertexCount = cardinals.size / 5,
            degreeBuffer = SphereGeometryBuilder.toFloatBuffer(degrees),
            degreeVertexCount = degrees.size / 5,
            elevationBuffer = SphereGeometryBuilder.toFloatBuffer(elevations),
            elevationVertexCount = elevations.size / 5,
            secondaryMnBuffer = SphereGeometryBuilder.toFloatBuffer(mnList),
            secondaryTnBuffer = SphereGeometryBuilder.toFloatBuffer(tnList)
        )
    }

    private fun renderAtlasBitmap(styles: List<LabelStyle>): Bitmap {
        val bitmap = Bitmap.createBitmap(ATLAS_SIZE, ATLAS_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }

        styles.forEachIndexed { index, style ->
            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val left = col * CELL_W.toFloat()
            val top = row * CELL_H.toFloat()

            val insetX = 16f
            val insetY = 14f
            val rect = RectF(
                left + insetX,
                top + insetY,
                left + CELL_W - insetX,
                top + CELL_H - insetY
            )

            bgPaint.color = style.bgColor
            borderPaint.color = style.borderColor
            val cornerRadius = (CELL_H - 2 * insetY) * 0.45f
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

            textPaint.color = style.textColor
            textPaint.textSize = style.textSizePx
            textPaint.typeface = Typeface.create(
                Typeface.SANS_SERIF,
                if (style.bold) Typeface.BOLD else Typeface.NORMAL
            )
            val fm = textPaint.fontMetrics
            val cx = left + CELL_W * 0.5f
            val cy = top + CELL_H * 0.5f - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(style.text, cx, cy, textPaint)
        }

        return bitmap
    }

    private fun uploadTexture(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val texId = ids[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(
            GLES30.GL_TEXTURE_2D,
            GLES30.GL_TEXTURE_MIN_FILTER,
            GLES30.GL_LINEAR_MIPMAP_LINEAR
        )
        GLES30.glTexParameteri(
            GLES30.GL_TEXTURE_2D,
            GLES30.GL_TEXTURE_MAG_FILTER,
            GLES30.GL_LINEAR
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return texId
    }
}
