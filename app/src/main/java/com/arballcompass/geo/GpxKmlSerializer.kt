package com.arballcompass.geo

import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CustomWaypoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Pure Kotlin GPX 1.1 exporter and GPX / KML waypoint importer for backup and field navigation exchange.
 */
object GpxKmlSerializer {

    fun exportGpx(
        waypoints: List<CustomWaypoint>,
        backtrackTrail: List<BacktrackPoint> = emptyList()
    ): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="AR Ball Compass" xmlns="http://www.topografix.com/GPX/1/1">""")
        sb.appendLine("  <metadata>")
        sb.appendLine("    <name>AR Ball Compass Waypoints</name>")
        sb.appendLine("    <time>${isoFormat.format(Date())}</time>")
        sb.appendLine("  </metadata>")

        for (wp in waypoints) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    """  <wpt lat="%.6f" lon="%.6f">""",
                    wp.latitude,
                    wp.longitude
                )
            )
            sb.appendLine("    <ele>${String.format(Locale.US, "%.1f", wp.altitudeMeters)}</ele>")
            sb.appendLine("    <name>${escapeXml(wp.name)}</name>")
            sb.appendLine("  </wpt>")
        }

        if (backtrackTrail.isNotEmpty()) {
            sb.appendLine("  <trk>")
            sb.appendLine("    <name>Backtrack Trail</name>")
            sb.appendLine("    <trkseg>")
            for (pt in backtrackTrail) {
                sb.appendLine(
                    String.format(
                        Locale.US,
                        """      <trkpt lat="%.6f" lon="%.6f"><ele>%.1f</ele><time>%s</time></trkpt>""",
                        pt.latitude,
                        pt.longitude,
                        pt.altitudeMeters,
                        isoFormat.format(Date(pt.timestampMillis))
                    )
                )
            }
            sb.appendLine("    </trkseg>")
            sb.appendLine("  </trk>")
        }

        sb.appendLine("</gpx>")
        return sb.toString()
    }

    /**
     * Parses waypoints from either GPX (`<wpt>`) or KML (`<Placemark>`) text content.
     */
    fun importWaypoints(content: String): List<CustomWaypoint> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return emptyList()

        val gpxResults = parseGpxWaypoints(trimmed)
        if (gpxResults.isNotEmpty()) return gpxResults

        return parseKmlWaypoints(trimmed)
    }

    private fun parseGpxWaypoints(xml: String): List<CustomWaypoint> {
        val wptRegex = Regex(
            """<wpt\b([^>]*)>(.*?)</wpt>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val latAttr = Regex("""lat\s*=\s*"(-?\d+(?:\.\d+)?)"""", RegexOption.IGNORE_CASE)
        val lonAttr = Regex("""lon\s*=\s*"(-?\d+(?:\.\d+)?)"""", RegexOption.IGNORE_CASE)
        val nameTag = Regex("""<name>(.*?)</name>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val eleTag = Regex("""<ele>(-?\d+(?:\.\d+)?)</ele>""", RegexOption.IGNORE_CASE)

        val out = mutableListOf<CustomWaypoint>()
        for (match in wptRegex.findAll(xml)) {
            val attrs = match.groupValues[1]
            val body = match.groupValues[2]
            val lat = latAttr.find(attrs)?.groupValues?.get(1)?.toDoubleOrNull() ?: continue
            val lon = lonAttr.find(attrs)?.groupValues?.get(1)?.toDoubleOrNull() ?: continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            val name = unescapeXml(nameTag.find(body)?.groupValues?.get(1)?.trim().orEmpty())
                .ifEmpty { "GPX Pin ${out.size + 1}" }
            val ele = eleTag.find(body)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
            out.add(
                CustomWaypoint(
                    id = UUID.randomUUID().toString(),
                    name = name.take(32),
                    latitude = lat,
                    longitude = lon,
                    altitudeMeters = ele
                )
            )
        }
        return out
    }

    private fun parseKmlWaypoints(xml: String): List<CustomWaypoint> {
        val placemarkRegex = Regex(
            """<Placemark\b[^>]*>(.*?)</Placemark>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val nameTag = Regex("""<name>(.*?)</name>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val coordsTag = Regex("""<coordinates>(.*?)</coordinates>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        val out = mutableListOf<CustomWaypoint>()
        for (match in placemarkRegex.findAll(xml)) {
            val body = match.groupValues[1]
            val coordsRaw = coordsTag.find(body)?.groupValues?.get(1)?.trim() ?: continue
            val firstTuple = coordsRaw.split(Regex("""\s+""")).firstOrNull() ?: continue
            val parts = firstTuple.split(",")
            if (parts.size < 2) continue
            // KML coordinate order is lon,lat[,alt]
            val lon = parts[0].trim().toDoubleOrNull() ?: continue
            val lat = parts[1].trim().toDoubleOrNull() ?: continue
            val alt = parts.getOrNull(2)?.trim()?.toDoubleOrNull() ?: 0.0
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            val name = unescapeXml(nameTag.find(body)?.groupValues?.get(1)?.trim().orEmpty())
                .ifEmpty { "KML Pin ${out.size + 1}" }
            out.add(
                CustomWaypoint(
                    id = UUID.randomUUID().toString(),
                    name = name.take(32),
                    latitude = lat,
                    longitude = lon,
                    altitudeMeters = alt
                )
            )
        }
        return out
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
