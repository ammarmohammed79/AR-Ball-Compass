package com.arballcompass.geo

import com.arballcompass.model.CustomWaypoint
import java.net.URLDecoder
import java.util.UUID

/**
 * Parses shared location payloads from Google Maps, WhatsApp, Apple Maps,
 * standard Android `geo:` URIs, and plain coordinate text (`lat, lon`).
 */
object GeoShareParser {

    private val geoUriRegex = Regex(
        """geo:\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)(?:\?.*)?""",
        RegexOption.IGNORE_CASE
    )
    private val atCoordsRegex = Regex("""@(-?\d+\.\d+)\s*,\s*(-?\d+\.\d+)""")
    private val queryCoordsRegex = Regex("""[?&](?:q|ll|query|center|daddr)=(-?\d+\.\d+)(?:,|%2C)\s*(-?\d+\.\d+)""", RegexOption.IGNORE_CASE)
    private val bangCoordsRegex = Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)""")
    private val plainCoordsRegex = Regex("""(-?\d{1,2}\.\d{3,})\s*[,\s]\s*(-?\d{1,3}\.\d{3,})""")
    private val labelInParensRegex = Regex("""\(([^()]{1,40})\)""")
    private val queryParamQRegex = Regex("""[?&]q=([^&]+)""", RegexOption.IGNORE_CASE)

    fun parseSharedLocation(rawInput: String?): CustomWaypoint? {
        if (rawInput.isNullOrBlank()) return null
        val text = rawInput.trim()

        var lat: Double? = null
        var lon: Double? = null

        // 1. Android geo: URI
        geoUriRegex.find(text)?.let { m ->
            val la = m.groupValues[1].toDoubleOrNull()
            val lo = m.groupValues[2].toDoubleOrNull()
            if (isValidLatLon(la, lo) && !(la == 0.0 && lo == 0.0)) {
                lat = la
                lon = lo
            }
        }

        // 2. Google Maps !3dLAT!4dLON (most exact pin coordinate in Maps URLs)
        if (lat == null) {
            bangCoordsRegex.find(text)?.let { m ->
                val la = m.groupValues[1].toDoubleOrNull()
                val lo = m.groupValues[2].toDoubleOrNull()
                if (isValidLatLon(la, lo)) {
                    lat = la
                    lon = lo
                }
            }
        }

        // 3. Query param q=lat,lon / ll=lat,lon
        if (lat == null) {
            queryCoordsRegex.find(text)?.let { m ->
                val la = m.groupValues[1].toDoubleOrNull()
                val lo = m.groupValues[2].toDoubleOrNull()
                if (isValidLatLon(la, lo)) {
                    lat = la
                    lon = lo
                }
            }
        }

        // 4. Google Maps @lat,lon viewport center
        if (lat == null) {
            atCoordsRegex.find(text)?.let { m ->
                val la = m.groupValues[1].toDoubleOrNull()
                val lo = m.groupValues[2].toDoubleOrNull()
                if (isValidLatLon(la, lo)) {
                    lat = la
                    lon = lo
                }
            }
        }

        // 5. Raw decimal coordinate pair (e.g. copied from WhatsApp / SMS)
        if (lat == null) {
            plainCoordsRegex.find(text)?.let { m ->
                val la = m.groupValues[1].toDoubleOrNull()
                val lo = m.groupValues[2].toDoubleOrNull()
                if (isValidLatLon(la, lo)) {
                    lat = la
                    lon = lo
                }
            }
        }

        val finalLat = lat ?: return null
        val finalLon = lon ?: return null
        val label = extractLabel(text) ?: "Shared Pin"

        return CustomWaypoint(
            id = UUID.randomUUID().toString(),
            name = label,
            latitude = finalLat,
            longitude = finalLon
        )
    }

    private fun extractLabel(text: String): String? {
        val decoded = runCatching { URLDecoder.decode(text, "UTF-8") }.getOrDefault(text)
        labelInParensRegex.find(decoded)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let {
            return it.take(28)
        }
        queryParamQRegex.find(decoded)?.groupValues?.getOrNull(1)?.trim()?.let { q ->
            // Ignore if q is just coordinates
            if (!q.matches(Regex("""^-?\d+\.\d+\s*,\s*-?\d+\.\d+$"""))) {
                val cleaned = q.replace('+', ' ').trim()
                if (cleaned.isNotEmpty()) return cleaned.take(28)
            }
        }
        return null
    }

    private fun isValidLatLon(lat: Double?, lon: Double?): Boolean {
        return lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0
    }
}
