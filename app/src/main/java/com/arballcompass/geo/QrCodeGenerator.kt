package com.arballcompass.geo

import android.graphics.Bitmap
import android.graphics.Color
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Generator (Byte mode, ECC Level M, Versions 1..10)
 * plus location QR URI & formatted share card builders.
 * Zero external library dependencies and 100% deterministic & unit-testable.
 */
object QrCodeGenerator {

    data class QrMatrix(
        val size: Int,
        val modules: BooleanArray
    ) {
        fun get(x: Int, y: Int): Boolean = modules[y * size + x]
    }

    enum class QrLinkFormat(val displayName: String, val arabicName: String) {
        GEO_URI("AR Compass / Geo URI", "رابط البوصلة المباشر (geo:)"),
        GOOGLE_MAPS("Google Maps Link", "رابط خرائط Google")
    }

    fun buildLocationQrPayload(
        name: String,
        latitude: Double,
        longitude: Double,
        format: QrLinkFormat = QrLinkFormat.GEO_URI
    ): String {
        val cleanName = name.trim().take(28)
        val latStr = String.format(Locale.US, "%.5f", latitude)
        val lonStr = String.format(Locale.US, "%.5f", longitude)
        return when (format) {
            QrLinkFormat.GEO_URI -> {
                if (cleanName.isNotEmpty()) {
                    val encoded = URLEncoder.encode(cleanName, "UTF-8").replace("+", "%20")
                    "geo:$latStr,$lonStr?q=$latStr,$lonStr($encoded)"
                } else {
                    "geo:$latStr,$lonStr"
                }
            }
            QrLinkFormat.GOOGLE_MAPS -> {
                "https://maps.google.com/?q=$latStr,$lonStr"
            }
        }
    }

    fun buildShareTextCard(
        name: String,
        latitude: Double,
        longitude: Double,
        bearingText: String? = null,
        distanceText: String? = null,
        isArabic: Boolean = false
    ): String {
        val latStr = String.format(Locale.US, "%.5f", latitude)
        val lonStr = String.format(Locale.US, "%.5f", longitude)
        val mapsUrl = "https://maps.google.com/?q=$latStr,$lonStr"
        return buildString {
            append(if (isArabic) "📍 $name\n" else "📍 $name\n")
            append(if (isArabic) "الإحداثيات: $latStr, $lonStr\n" else "Coords: $latStr, $lonStr\n")
            if (!bearingText.isNullOrBlank() && !distanceText.isNullOrBlank()) {
                append(
                    if (isArabic) "الاتجاه: $bearingText • المسافة: $distanceText\n"
                    else "Bearing: $bearingText • Distance: $distanceText\n"
                )
            }
            append(mapsUrl)
            append("\n— AR Ball Compass")
        }
    }

    // Version 1..10 specs for ECC Level M:
    // (version, dataCodewords, ecCodewordsPerBlock, numBlocksGroup1, dataPerBlockG1, numBlocksGroup2, dataPerBlockG2)
    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int,
        val g2Data: Int,
        val alignCenters: IntArray
    )

    private val VERSION_SPECS_M = listOf(
        VersionSpec(1, 16, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50))
    )

    /**
     * Encodes [text] (UTF-8) into a standard ISO/IEC 18004 QR Code matrix (ECC Level M).
     */
    fun encode(text: String): QrMatrix {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        val payloadBytes = if (rawBytes.size > 210) rawBytes.copyOf(210) else rawBytes

        val spec = VERSION_SPECS_M.firstOrNull { spec ->
            val countBits = if (spec.version <= 9) 8 else 16
            val capacityBytes = (spec.totalDataCodewords * 8 - 4 - countBits) / 8
            payloadBytes.size <= capacityBytes
        } ?: VERSION_SPECS_M.last()

        val size = 17 + spec.version * 4
        val dataCodewords = buildDataCodewords(payloadBytes, spec)
        val allCodewords = interleaveWithEcc(dataCodewords, spec)

        // Build base template marking function modules
        val isFunction = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)
        drawFunctionPatterns(size, spec, baseModules, isFunction)

        // Place data bits in standard zig-zag order
        placeDataBits(size, allCodewords, baseModules, isFunction)

        // Choose optimal mask 0..7 using standard penalty scoring
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules

        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            applyMask(size, candidate, isFunction, mask)
            drawFormatBits(size, candidate, mask)
            if (spec.version >= 7) {
                drawVersionBits(size, candidate, spec.version)
            }
            val penalty = computePenalty(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        // Keep bestMask referenced cleanly
        if (bestMask < 0) bestModules = baseModules
        return QrMatrix(size = size, modules = bestModules)
    }

    /**
     * Renders a [QrMatrix] into a crisp high-contrast Android [Bitmap] with standard 4-module quiet zone.
     */
    fun renderToBitmap(
        matrix: QrMatrix,
        targetSizePx: Int = 512,
        darkColor: Int = Color.BLACK,
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val quiet = 4
        val totalModules = matrix.size + quiet * 2
        val scale = (targetSizePx / totalModules).coerceAtLeast(4)
        val bmpSize = totalModules * scale
        val pixels = IntArray(bmpSize * bmpSize) { lightColor }

        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                if (matrix.get(mx, my)) {
                    val startX = (mx + quiet) * scale
                    val startY = (my + quiet) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (startY + dy) * bmpSize + startX
                        for (dx in 0 until scale) {
                            pixels[rowOffset + dx] = darkColor
                        }
                    }
                }
            }
        }
        return Bitmap.createBitmap(pixels, bmpSize, bmpSize, Bitmap.Config.ARGB_8888)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode indicator: Byte mode = 0100
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(payload.size, countBits)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val maxBits = spec.totalDataCodewords * 8
        // Terminator (up to 4 zero bits)
        val termLen = (maxBits - bits.size).coerceAtMost(4)
        repeat(termLen) { bits.add(0) }
        // Pad to byte boundary
        while (bits.size % 8 != 0) bits.add(0)

        val out = IntArray(spec.totalDataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < out.size) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i + b]
            }
            out[byteIdx++] = v
            i += 8
        }

        // Pad codewords 0xEC, 0x11 alternating
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (byteIdx < out.size) {
            out[byteIdx++] = padBytes[padIdx and 1]
            padIdx++
        }
        return out
    }

    private fun interleaveWithEcc(data: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val ecBlocks = ArrayList<IntArray>(totalBlocks)
        val genPoly = reedSolomonGenerator(spec.ecPerBlock)

        var offset = 0
        repeat(spec.g1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g1Data)
            offset += spec.g1Data
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, genPoly))
        }
        repeat(spec.g2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g2Data)
            offset += spec.g2Data
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, genPoly))
        }

        val result = ArrayList<Int>(data.size + totalBlocks * spec.ecPerBlock)
        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) result.add(block[i])
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                result.add(ec[i])
            }
        }
        return result.toIntArray()
    }

    private fun gfMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        val coeffs = IntArray(degree)
        coeffs[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in 0 until degree) {
                coeffs[j] = gfMultiply(coeffs[j], root)
                if (j + 1 < degree) {
                    coeffs[j] = coeffs[j] xor coeffs[j + 1]
                }
            }
            root = gfMultiply(root, 0x02)
        }
        return coeffs
    }

    private fun reedSolomonRemainder(data: IntArray, generator: IntArray): IntArray {
        val result = IntArray(generator.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in generator.indices) {
                result[i] = result[i] xor gfMultiply(generator[i], factor)
            }
        }
        return result
    }

    private fun drawFunctionPatterns(
        size: Int,
        spec: VersionSpec,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                isFunction[y * size + x] = true
            }
        }

        // Timing patterns
        for (i in 0 until size) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // 3 Finder patterns + separators
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(abs(dx), abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunc(cx + dx, cy + dy, dark)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Alignment patterns
        val centers = spec.alignCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                val isCorner = (i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                if (isCorner) continue
                val cx = centers[i]
                val cy = centers[j]
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(abs(dx), abs(dy))
                        setFunc(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Reserve format info areas (filled after masking)
        for (i in 0..8) {
            if (i != 6) {
                setFunc(8, i, false)
                setFunc(i, 8, false)
            }
        }
        for (i in size - 8 until size) {
            setFunc(8, i, false)
            setFunc(i, 8, false)
        }
        // Dark module
        setFunc(8, size - 8, true)

        // Reserve version info areas for version >= 7
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    setFunc(size - 11 + j, i, false)
                    setFunc(i, size - 11 + j, false)
                }
            }
        }
    }

    private fun placeDataBits(
        size: Int,
        codewords: IntArray,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                val upward = ((right + 1) and 2) == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunction[y * size + x]) {
                        val dark = if (bitIndex < totalBits) {
                            val cw = codewords[bitIndex ushr 3]
                            ((cw ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[y * size + x] = dark
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(size: Int, modules: BooleanArray, isFunction: BooleanArray, mask: Int) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (isFunction[idx]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    else -> false
                }
                if (invert) modules[idx] = !modules[idx]
            }
        }
    }

    private fun drawFormatBits(size: Int, modules: BooleanArray, mask: Int) {
        // ECC Level M format indicator = 00
        val data = (0b00 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun bit(i: Int): Boolean = ((bits ushr i) and 1) != 0

        for (i in 0..5) modules[i * size + 8] = bit(i)
        modules[7 * size + 8] = bit(6)
        modules[8 * size + 8] = bit(7)
        modules[8 * size + 7] = bit(8)
        for (i in 9..14) modules[8 * size + (14 - i)] = bit(i)

        for (i in 0..7) modules[8 * size + (size - 1 - i)] = bit(i)
        for (i in 8..14) modules[(size - 15 + i) * size + 8] = bit(i)
        modules[(size - 8) * size + 8] = true
    }

    private fun drawVersionBits(size: Int, modules: BooleanArray, version: Int) {
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            modules[b * size + a] = dark
            modules[a * size + b] = dark
        }
    }

    private fun computePenalty(size: Int, modules: BooleanArray): Int {
        var penalty = 0
        // Rule 1: adjacent modules in row/col of same color
        for (y in 0 until size) {
            var runColor = modules[y * size]
            var runLen = 1
            for (x in 1 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runColor = modules[x]
            var runLen = 1
            for (y in 1 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Rule 2: 2x2 blocks of same color
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += 3
                }
            }
        }
        // Rule 4: dark/light balance
        var darkCount = 0
        for (m in modules) if (m) darkCount++
        val total = size * size
        val k = abs(darkCount * 20 - total * 10) / total
        penalty += k * 10
        return penalty
    }
}
