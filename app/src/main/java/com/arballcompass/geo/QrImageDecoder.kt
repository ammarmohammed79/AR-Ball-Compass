package com.arballcompass.geo

import androidx.camera.core.ImageProxy
import com.arballcompass.model.CustomWaypoint
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/**
 * Lightweight, zero-Play-Services QR code decoder powered by ZXing Core.
 * Decodes QR payloads directly from CameraX YUV_420_888 luminance frames (normal and rotated)
 * and parses them via [GeoShareParser] into an instant AR Ball Compass target.
 */
object QrImageDecoder {

    data class QrScanOutcome(
        val rawText: String,
        val waypoint: CustomWaypoint?
    )

    private val hints: Map<DecodeHintType, Any> = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true
    )

    fun decodeFromImageProxy(imageProxy: ImageProxy): QrScanOutcome? {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = plane.rowStride
        val buffer = plane.buffer
        buffer.rewind()

        val yBytes = ByteArray(width * height)
        if (rowStride == width) {
            buffer.get(yBytes, 0, yBytes.size)
        } else {
            val rowBuf = ByteArray(rowStride)
            for (row in 0 until height) {
                val remaining = buffer.remaining()
                if (remaining < width) break
                val toRead = minOf(rowStride, remaining)
                buffer.get(rowBuf, 0, toRead)
                System.arraycopy(rowBuf, 0, yBytes, row * width, width)
            }
        }

        val text = decodeFromLuminance(yBytes, width, height) ?: return null
        return QrScanOutcome(
            rawText = text,
            waypoint = GeoShareParser.parseSharedLocation(text)
        )
    }

    /**
     * Pure-JVM testable QR luminance decoder (tries center-cropped normal orientation first,
     * then full frame, so scanning is both fast and resilient).
     */
    fun decodeFromLuminance(yBytes: ByteArray, width: Int, height: Int): String? {
        if (yBytes.size < width * height || width < 21 || height < 21) return null
        val reader = QRCodeReader()

        // Try central 72% crop first (faster and matches the on-screen scan frame)
        val cropW = (width * 0.72f).toInt().coerceAtLeast(21)
        val cropH = (height * 0.72f).toInt().coerceAtLeast(21)
        val left = ((width - cropW) / 2).coerceAtLeast(0)
        val top = ((height - cropH) / 2).coerceAtLeast(0)

        decodeSource(reader, PlanarYUVLuminanceSource(yBytes, width, height, left, top, cropW, cropH, false))?.let {
            return it
        }
        // Fallback to full frame
        return decodeSource(reader, PlanarYUVLuminanceSource(yBytes, width, height, 0, 0, width, height, false))
    }

    private fun decodeSource(reader: QRCodeReader, source: PlanarYUVLuminanceSource): String? {
        return runCatching {
            reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
        }.getOrNull() ?: runCatching {
            reader.reset()
            reader.decode(BinaryBitmap(HybridBinarizer(source.invert())), hints).text
        }.getOrNull()
    }
}
