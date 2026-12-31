package com.arballcompass.geo

import com.arballcompass.model.CoordinateFormat
import com.arballcompass.sensor.OrientationMath
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin WGS84 Pro Geodetic Coordinate Converter (#4):
 * - UTM (Universal Transverse Mercator, including Norway/Svalbard special zones)
 * - MGRS (Military Grid Reference System, 100km grid square + 1m/10m precision)
 * - Google Plus Codes (Open Location Code, standard 10-character full code)
 */
object ProCoordinatesMath {

    private const val WGS84_A = 6378137.0
    private const val WGS84_F = 1.0 / 298.257223563
    private const val WGS84_E2 = WGS84_F * (2.0 - WGS84_F)
    private const val WGS84_EP2 = WGS84_E2 / (1.0 - WGS84_E2)
    private const val UTM_K0 = 0.9996

    private const val UTM_BANDS = "CDEFGHJKLMNPQRSTUVWX"
    private const val MGRS_COL_SETS = "ABCDEFGHJKLMNPQRSTUVWXYZ" // 24 letters (no I, O)
    private const val MGRS_ROW_LETTERS = "ABCDEFGHJKLMNPQRSTUV"   // 20 letters (no I, O)
    private const val PLUS_CODE_ALPHABET = "23456789CFGHJMPQRVWX"

    data class UtmCoordinate(
        val zone: Int,
        val band: Char,
        val eastingMeters: Double,
        val northingMeters: Double
    ) {
        fun formatted(): String = String.format(
            Locale.US,
            "%d%c %06dE %07dN",
            zone,
            band,
            eastingMeters.roundToLong(),
            northingMeters.roundToLong()
        )
    }

    /**
     * Converts WGS84 (latitude, longitude) in degrees to UTM coordinates.
     * Supports latitudes from -80° to +84° (clamps outside polar UPS zones).
     */
    fun latLonToUtm(latitude: Double, longitude: Double): UtmCoordinate {
        val lat = latitude.coerceIn(-80.0, 84.0)
        val lon = normalizeLongitude(longitude)

        var zone = floor((lon + 180.0) / 6.0).toInt() + 1
        // Special zones for Norway & Svalbard
        if (lat in 56.0..<64.0 && lon in 3.0..<12.0) {
            zone = 32
        } else if (lat in 72.0..<84.0) {
            zone = when {
                lon in 0.0..<9.0 -> 31
                lon in 9.0..<21.0 -> 33
                lon in 21.0..<33.0 -> 35
                lon in 33.0..<42.0 -> 37
                else -> zone
            }
        }
        zone = zone.coerceIn(1, 60)

        val bandIdx = floor((lat + 80.0) / 8.0).toInt().coerceIn(0, UTM_BANDS.lastIndex)
        val band = UTM_BANDS[bandIdx]

        val latRad = Math.toRadians(lat)
        val lonRad = Math.toRadians(lon)
        val lonOriginDeg = (zone - 1) * 6.0 - 180.0 + 3.0
        val lonOriginRad = Math.toRadians(lonOriginDeg)

        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        val tanLat = tan(latRad)

        val n = WGS84_A / sqrt(1.0 - WGS84_E2 * sinLat * sinLat)
        val t = tanLat * tanLat
        val c = WGS84_EP2 * cosLat * cosLat
        val a = cosLat * (lonRad - lonOriginRad)

        val e4 = WGS84_E2 * WGS84_E2
        val e6 = e4 * WGS84_E2
        val m = WGS84_A * (
            (1.0 - WGS84_E2 / 4.0 - 3.0 * e4 / 64.0 - 5.0 * e6 / 256.0) * latRad -
                (3.0 * WGS84_E2 / 8.0 + 3.0 * e4 / 32.0 + 45.0 * e6 / 1024.0) * sin(2.0 * latRad) +
                (15.0 * e4 / 256.0 + 45.0 * e6 / 1024.0) * sin(4.0 * latRad) -
                (35.0 * e6 / 3072.0) * sin(6.0 * latRad)
            )

        val easting = UTM_K0 * n * (
            a + (1.0 - t + c) * a.pow(3) / 6.0 +
                (5.0 - 18.0 * t + t * t + 72.0 * c - 58.0 * WGS84_EP2) * a.pow(5) / 120.0
            ) + 500000.0

        var northing = UTM_K0 * (
            m + n * tanLat * (
                a * a / 2.0 +
                    (5.0 - t + 9.0 * c + 4.0 * c * c) * a.pow(4) / 24.0 +
                    (61.0 - 58.0 * t + t * t + 600.0 * c - 330.0 * WGS84_EP2) * a.pow(6) / 720.0
                )
            )
        if (lat < 0.0) {
            northing += 10000000.0
        }

        return UtmCoordinate(
            zone = zone,
            band = band,
            eastingMeters = easting,
            northingMeters = northing
        )
    }

    /**
     * Converts WGS84 (latitude, longitude) to MGRS (Military Grid Reference System).
     * Default [precisionDigits] = 5 gives 1-meter precision (e.g. "38S MB 41016 86464").
     */
    fun latLonToMgrs(latitude: Double, longitude: Double, precisionDigits: Int = 5): String {
        val utm = latLonToUtm(latitude, longitude)
        val setNumber = ((utm.zone - 1) % 6) + 1

        // 100km column letter (8 columns per zone set, repeating every 3 zones)
        val colOriginOffset = ((setNumber - 1) % 3) * 8
        val easting100k = floor(utm.eastingMeters / 100000.0).toInt().coerceIn(1, 8)
        val colLetter = MGRS_COL_SETS[(colOriginOffset + (easting100k - 1)) % MGRS_COL_SETS.length]

        // 100km row letter (alternates origin A / F on odd / even zone sets)
        val rowOriginOffset = if (setNumber % 2 == 0) 5 else 0
        val northing100k = floor(utm.northingMeters / 100000.0).toInt()
        val rowLetter = MGRS_ROW_LETTERS[((northing100k + rowOriginOffset) % 20 + 20) % 20]

        val digits = precisionDigits.coerceIn(1, 5)
        val divisor = 10.0.pow(5 - digits)
        val eRem = floor((utm.eastingMeters % 100000.0) / divisor).toInt()
            .coerceIn(0, (10.0.pow(digits).toInt() - 1))
        val nRem = floor((utm.northingMeters % 100000.0) / divisor).toInt()
            .coerceIn(0, (10.0.pow(digits).toInt() - 1))

        val fmt = "%0${digits}d"
        return "${utm.zone}${utm.band} $colLetter$rowLetter ${String.format(Locale.US, fmt, eRem)} ${String.format(Locale.US, fmt, nRem)}"
    }

    /**
     * Encodes WGS84 (latitude, longitude) to a standard 10-character Google Plus Code
     * (Open Location Code, ~13.9m x 13.9m precision), e.g., "8H568988+3C".
     */
    fun latLonToPlusCode(latitude: Double, longitude: Double): String {
        val clampedLat = latitude.coerceIn(-90.0, 90.0)
        val adjustedLat = if (clampedLat >= 90.0) 89.999999 else clampedLat
        val adjustedLon = normalizeLongitude(longitude)

        // Work in integer units of 1/8000 degree (exact for 5 pairs of base-20 digits)
        var latVal = floor((adjustedLat + 90.0) * 8000.0).toLong().coerceIn(0L, 180L * 8000L - 1L)
        var lonVal = floor((adjustedLon + 180.0) * 8000.0).toLong().coerceIn(0L, 360L * 8000L - 1L)

        val chars = CharArray(11)
        chars[8] = '+'

        // 5 pairs of base-20 digits (least significant first)
        val indices = intArrayOf(9, 6, 4, 2, 0)
        for (pairPos in indices) {
            val latDigit = (latVal % 20L).toInt()
            val lonDigit = (lonVal % 20L).toInt()
            latVal /= 20L
            lonVal /= 20L
            chars[pairPos] = PLUS_CODE_ALPHABET[latDigit]
            chars[pairPos + 1] = PLUS_CODE_ALPHABET[lonDigit]
        }
        return String(chars)
    }

    /**
     * Formats a (latitude, longitude) pair according to the active [CoordinateFormat].
     * Returns 1 or 2 compact lines suitable for the backgroundless top-left HUD stack.
     */
    fun formatForHud(latitude: Double, longitude: Double, format: CoordinateFormat): List<String> {
        return when (format) {
            CoordinateFormat.DECIMAL, CoordinateFormat.DMS -> listOf(
                OrientationMath.formatCoordinate(latitude, isLatitude = true, format = format),
                OrientationMath.formatCoordinate(longitude, isLatitude = false, format = format)
            )
            CoordinateFormat.UTM -> listOf("UTM ${latLonToUtm(latitude, longitude).formatted()}")
            CoordinateFormat.MGRS -> listOf("MGRS ${latLonToMgrs(latitude, longitude)}")
            CoordinateFormat.PLUS_CODE -> listOf("PLUS ${latLonToPlusCode(latitude, longitude)}")
        }
    }

    fun formatSingleLine(latitude: Double, longitude: Double, format: CoordinateFormat): String {
        return formatForHud(latitude, longitude, format).joinToString("  ")
    }

    /**
     * Decodes a standard 8-to-11 character Google Plus Code (Open Location Code) back to
     * cell-center WGS84 (latitude, longitude).
     */
    fun plusCodeToLatLon(rawCode: String): Pair<Double, Double>? {
        val cleaned = rawCode.trim().uppercase(Locale.US)
        val plusIdx = cleaned.indexOf('+')
        if (plusIdx != 8 || cleaned.length < 10) return null
        val digits = cleaned.replace("+", "")
        if (digits.length < 10) return null

        val pairResolutions = doubleArrayOf(20.0, 1.0, 0.05, 0.0025, 0.000125)
        var lat = -90.0
        var lon = -180.0
        for (pair in 0 until 5) {
            val latIdx = PLUS_CODE_ALPHABET.indexOf(digits[pair * 2])
            val lonIdx = PLUS_CODE_ALPHABET.indexOf(digits[pair * 2 + 1])
            if (latIdx < 0 || lonIdx < 0) return null
            lat += latIdx * pairResolutions[pair]
            lon += lonIdx * pairResolutions[pair]
        }
        // Return center of the 10-character cell
        val halfStep = pairResolutions[4] * 0.5
        val finalLat = (lat + halfStep).coerceIn(-90.0, 90.0)
        val finalLon = normalizeLongitude(lon + halfStep)
        return finalLat to finalLon
    }

    /**
     * Inverse WGS84 Transverse Mercator: converts UTM (zone, latitude band or N/S, easting, northing)
     * back to WGS84 (latitude, longitude) in degrees.
     */
    fun utmToLatLon(
        zone: Int,
        bandOrHemisphere: Char,
        eastingMeters: Double,
        northingMeters: Double
    ): Pair<Double, Double>? {
        if (zone !in 1..60 || eastingMeters !in 100000.0..900000.0 || northingMeters !in 0.0..10000000.0) {
            return null
        }
        val b = bandOrHemisphere.uppercaseChar()
        val isSouthern = b == 'S' && northingMeters > 5000000.0 && b !in 'N'..'X'
        val southernHemisphere = when {
            b in 'C'..'M' -> true
            b in 'N'..'X' -> false
            else -> isSouthern
        }

        val x = eastingMeters - 500000.0
        val y = if (southernHemisphere) northingMeters - 10000000.0 else northingMeters

        val e1 = (1.0 - sqrt(1.0 - WGS84_E2)) / (1.0 + sqrt(1.0 - WGS84_E2))
        val m = y / UTM_K0
        val e4 = WGS84_E2 * WGS84_E2
        val e6 = e4 * WGS84_E2
        val mu = m / (WGS84_A * (1.0 - WGS84_E2 / 4.0 - 3.0 * e4 / 64.0 - 5.0 * e6 / 256.0))

        val phi1Rad = mu +
            (3.0 * e1 / 2.0 - 27.0 * e1.pow(3) / 32.0) * sin(2.0 * mu) +
            (21.0 * e1 * e1 / 16.0 - 55.0 * e1.pow(4) / 32.0) * sin(4.0 * mu) +
            (151.0 * e1.pow(3) / 96.0) * sin(6.0 * mu) +
            (1097.0 * e1.pow(4) / 512.0) * sin(8.0 * mu)

        val sinP = sin(phi1Rad)
        val cosP = cos(phi1Rad)
        val tanP = tan(phi1Rad)
        val n1 = WGS84_A / sqrt(1.0 - WGS84_E2 * sinP * sinP)
        val t1 = tanP * tanP
        val c1 = WGS84_EP2 * cosP * cosP
        val r1 = WGS84_A * (1.0 - WGS84_E2) / (1.0 - WGS84_E2 * sinP * sinP).pow(1.5)
        val d = x / (n1 * UTM_K0)

        val latRad = phi1Rad - (n1 * tanP / r1) * (
            d * d / 2.0 -
                (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1 * c1 - 9.0 * WGS84_EP2) * d.pow(4) / 24.0 +
                (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1 * t1 - 252.0 * WGS84_EP2 - 3.0 * c1 * c1) * d.pow(6) / 720.0
            )
        val lonOriginDeg = (zone - 1) * 6.0 - 180.0 + 3.0
        val lonRad = (
            d - (1.0 + 2.0 * t1 + c1) * d.pow(3) / 6.0 +
                (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1 * c1 + 8.0 * WGS84_EP2 + 24.0 * t1 * t1) * d.pow(5) / 120.0
            ) / cosP

        val latDeg = Math.toDegrees(latRad)
        val lonDeg = normalizeLongitude(lonOriginDeg + Math.toDegrees(lonRad))
        if (latDeg !in -85.0..85.0) return null
        return latDeg to lonDeg
    }

    /**
     * Parses user-pasted coordinates in Decimal Degrees, UTM, or Google Plus Code format.
     */
    fun parseAnyCoordinate(rawInput: String): Pair<Double, Double>? {
        val text = rawInput.trim()
        if (text.isBlank()) return null

        // 1. Google Plus Code (e.g. "8H568988+3C")
        val plusMatch = Regex("[23456789CFGHJMPQRVWX]{8}\\+[23456789CFGHJMPQRVWX]{2,3}", RegexOption.IGNORE_CASE).find(text)
        if (plusMatch != null) {
            plusCodeToLatLon(plusMatch.value)?.let { return it }
        }

        // 2. UTM (e.g. "38S 441016E 3686464N" or "38S 441016 3686464")
        val utmMatch = Regex("""(\d{1,2})\s*([C-Xc-x])\s+(\d{5,7}(?:\.\d+)?)\s*[Ee]?\s+(\d{5,8}(?:\.\d+)?)\s*[Nn]?""").find(text)
        if (utmMatch != null) {
            val z = utmMatch.groupValues[1].toIntOrNull()
            val band = utmMatch.groupValues[2].firstOrNull()
            val e = utmMatch.groupValues[3].toDoubleOrNull()
            val n = utmMatch.groupValues[4].toDoubleOrNull()
            if (z != null && band != null && e != null && n != null) {
                utmToLatLon(z, band, e, n)?.let { return it }
            }
        }

        // 3. Decimal Degrees with optional N/S/E/W (e.g. "33.3152, 44.3661" or "33.3152° N, 44.3661° E")
        val ddMatch = Regex("""(-?\d{1,2}(?:\.\d+)?)\s*°?\s*([NSns])?\s*[,;\s]+\s*(-?\d{1,3}(?:\.\d+)?)\s*°?\s*([EWew])?""").find(text)
        if (ddMatch != null) {
            var lat = ddMatch.groupValues[1].toDoubleOrNull() ?: return null
            val latHem = ddMatch.groupValues[2].uppercase(Locale.US)
            var lon = ddMatch.groupValues[3].toDoubleOrNull() ?: return null
            val lonHem = ddMatch.groupValues[4].uppercase(Locale.US)
            if (latHem == "S" && lat > 0) lat = -lat
            if (lonHem == "W" && lon > 0) lon = -lon
            if (lat in -90.0..90.0 && lon in -180.0..180.0) {
                return lat to lon
            }
        }
        return null
    }

    private fun normalizeLongitude(lon: Double): Double {
        var x = lon
        while (x < -180.0) x += 360.0
        while (x >= 180.0) x -= 360.0
        return if (abs(x) < 1e-12) 0.0 else x
    }
}
