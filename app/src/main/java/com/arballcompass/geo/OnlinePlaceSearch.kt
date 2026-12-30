package com.arballcompass.geo

import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.PlaceCategory
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Global Online Place Search powered by OpenStreetMap Nominatim.
 * Finds any village, district, street, landmark, or address worldwide and returns
 * structured [OnlinePlaceResult] items ready to track with a red AR line or save offline.
 */
object OnlinePlaceSearch {

    data class OnlinePlaceResult(
        val name: String,
        val subtitle: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
        val arabicName: String = "",
        val localizedNames: Map<String, String> = emptyMap()
    ) {
        fun toCityLocation(): CityLocation = CityLocation(
            name = name,
            country = country.ifBlank { subtitle.take(28) },
            latitude = latitude,
            longitude = longitude,
            arabicName = arabicName,
            category = PlaceCategory.CITY,
            localizedNames = localizedNames
        )
    }

    private const val NOMINATIM_ENDPOINT = "https://nominatim.openstreetmap.org/search"
    private const val USER_AGENT = "ARBallCompass/1.8.0 (https://github.com/ammarmohammed79/AR-Ball-Compass)"

    /**
     * Performs a live OpenStreetMap Nominatim search in any of the 30 supported languages.
     * Must be called from Dispatchers.IO.
     */
    fun searchOnline(
        query: String,
        preferredLanguage: CityNameLanguage = CityNameLanguage.ENGLISH,
        limit: Int = 6
    ): Result<List<OnlinePlaceResult>> = runCatching {
        val cleaned = query.trim()
        if (cleaned.length < 2) return@runCatching emptyList()

        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val langHeader = if (preferredLanguage == CityNameLanguage.ENGLISH) {
            "en"
        } else {
            "${preferredLanguage.isoCode},en"
        }
        val urlStr = "$NOMINATIM_ENDPOINT?format=jsonv2&addressdetails=1&limit=${limit.coerceIn(1, 10)}&q=$encoded"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 8000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", langHeader)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Search service returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseNominatimJson(
                json = body,
                queryHasArabic = cleaned.any { it in '\u0600'..'\u06FF' },
                preferredLanguage = preferredLanguage
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Pure-Kotlin parser for Nominatim JSONv2 search responses (works identically on Android & JVM tests).
     */
    @Suppress("UNCHECKED_CAST")
    fun parseNominatimJson(
        json: String,
        queryHasArabic: Boolean = false,
        preferredLanguage: CityNameLanguage = CityNameLanguage.ENGLISH
    ): List<OnlinePlaceResult> {
        if (json.isBlank()) return emptyList()
        val parsed = MiniJsonParser(json).parseValue() as? List<*> ?: return emptyList()
        val results = mutableListOf<OnlinePlaceResult>()
        val seenKeys = mutableSetOf<String>()

        for (item in parsed) {
            val obj = item as? Map<String, Any?> ?: continue
            val lat = obj["lat"]?.toString()?.toDoubleOrNull() ?: continue
            val lon = obj["lon"]?.toString()?.toDoubleOrNull() ?: continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue

            val rawName = (obj["name"] as? String)?.trim().orEmpty()
            val displayName = (obj["display_name"] as? String)?.trim().orEmpty()
            val addr = obj["address"] as? Map<String, Any?>

            val primaryName = rawName.ifBlank {
                displayName.substringBefore(",").trim()
            }
            if (primaryName.isBlank()) continue

            val country = (addr?.get("country") as? String)?.trim().orEmpty()
            val state = (addr?.get("state") as? String)?.trim()
                ?.ifBlank { (addr["county"] as? String)?.trim().orEmpty() }
                .orEmpty()

            val subtitle = when {
                state.isNotBlank() && country.isNotBlank() && !state.equals(primaryName, ignoreCase = true) ->
                    "$state, $country"
                country.isNotBlank() -> country
                displayName.contains(",") -> displayName.substringAfter(",").trim().take(54)
                else -> String.format(Locale.US, "%.4f°, %.4f°", lat, lon)
            }

            val dedupeKey = "${primaryName.lowercase(Locale.US)}_${(lat * 100).toInt()}_${(lon * 100).toInt()}"
            if (!seenKeys.add(dedupeKey)) continue

            val isArabicName = primaryName.any { it in '\u0600'..'\u06FF' }
            val locMap = if (preferredLanguage != CityNameLanguage.ENGLISH) {
                mapOf(preferredLanguage.isoCode to primaryName)
            } else {
                emptyMap()
            }
            results.add(
                OnlinePlaceResult(
                    name = primaryName,
                    subtitle = subtitle,
                    country = country,
                    latitude = lat,
                    longitude = lon,
                    arabicName = if (isArabicName || queryHasArabic) primaryName else "",
                    localizedNames = locMap
                )
            )
        }
        return results
    }

    /**
     * Minimal RFC-8259 JSON parser supporting objects, arrays, strings (including \uXXXX escapes),
     * numbers, booleans, and null — avoids Android stubbed org.json in pure JVM unit tests.
     */
    private class MiniJsonParser(private val s: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return map
            }
            while (pos < s.length) {
                skipWs()
                if (pos >= s.length || s[pos] != '"') break
                val key = parseString()
                skipWs()
                if (pos < s.length && s[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else if (pos < s.length && s[pos] == '}') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return list
            }
            while (pos < s.length) {
                list.add(parseValue())
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else if (pos < s.length && s[pos] == ']') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> if (pos < s.length) {
                        when (val esc = s[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> if (pos + 4 <= s.length) {
                                val hex = s.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): String {
            val start = pos
            while (pos < s.length && s[pos] in "0123456789+-.eE") pos++
            return s.substring(start, pos)
        }

        private fun skipWs() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }
    }
}
