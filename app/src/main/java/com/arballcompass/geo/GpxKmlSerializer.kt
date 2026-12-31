package com.arballcompass.geo

import com.arballcompass.model.BacktrackPoint
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.RouteStop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Pure Kotlin GPX 1.1 & KML 2.2 exporter and GPX / KML waypoint importer
 * for Google Earth, OsmAnd, Garmin, and field navigation exchange.
 */
object GpxKmlSerializer {

    fun exportGpx(
        waypoints: List<CustomWaypoint>,
        backtrackTrail: List<BacktrackPoint> = emptyList(),
        trackedCities: List<CityLocation> = emptyList(),
        routeStops: List<RouteStop> = emptyList()
    ): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="AR Ball Compass" xmlns="http://www.topografix.com/GPX/1/1">""")
        sb.appendLine("  <metadata>")
        sb.appendLine("    <name>AR Ball Compass Waypoints &amp; Routes</name>")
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
            sb.appendLine("    <type>${escapeXml(wp.category.displayName)}</type>")
            sb.appendLine("  </wpt>")
        }

        for (city in trackedCities) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    """  <wpt lat="%.6f" lon="%.6f">""",
                    city.latitude,
                    city.longitude
                )
            )
            city.elevationMeters?.let { sb.appendLine("    <ele>$it.0</ele>") }
            sb.appendLine("    <name>${escapeXml(city.name)}</name>")
            sb.appendLine("    <type>Tracked Target</type>")
            sb.appendLine("  </wpt>")
        }

        if (routeStops.isNotEmpty()) {
            sb.appendLine("  <rte>")
            sb.appendLine("    <name>AR Ball Compass Route</name>")
            for (stop in routeStops) {
                sb.appendLine(
                    String.format(
                        Locale.US,
                        """    <rtept lat="%.6f" lon="%.6f"><name>%s</name></rtept>""",
                        stop.latitude,
                        stop.longitude,
                        escapeXml(stop.name)
                    )
                )
            }
            sb.appendLine("  </rte>")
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
     * #4 Full KML 2.2 exporter compatible with Google Earth, OsmAnd, and GIS tools.
     */
    fun exportKml(
        waypoints: List<CustomWaypoint>,
        trackedCities: List<CityLocation> = emptyList(),
        routeStops: List<RouteStop> = emptyList(),
        backtrackTrail: List<BacktrackPoint> = emptyList()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<kml xmlns="http://www.opengis.net/kml/2.2">""")
        sb.appendLine("  <Document>")
        sb.appendLine("    <name>AR Ball Compass Export</name>")
        sb.appendLine("    <Style id=\"routeLine\"><LineStyle><color>ffeb6325</color><width>3</width></LineStyle></Style>")
        sb.appendLine("    <Style id=\"trailLine\"><LineStyle><color>ff0677d9</color><width>3</width></LineStyle></Style>")

        for (wp in waypoints) {
            sb.appendLine("    <Placemark>")
            sb.appendLine("      <name>${escapeXml(wp.name)}</name>")
            sb.appendLine("      <description>${escapeXml(wp.category.displayName)}</description>")
            sb.appendLine(
                String.format(
                    Locale.US,
                    "      <Point><coordinates>%.6f,%.6f,%.1f</coordinates></Point>",
                    wp.longitude,
                    wp.latitude,
                    wp.altitudeMeters
                )
            )
            sb.appendLine("    </Placemark>")
        }

        for (city in trackedCities) {
            sb.appendLine("    <Placemark>")
            sb.appendLine("      <name>${escapeXml(city.name)}</name>")
            sb.appendLine("      <description>Tracked Target</description>")
            sb.appendLine(
                String.format(
                    Locale.US,
                    "      <Point><coordinates>%.6f,%.6f,%.1f</coordinates></Point>",
                    city.longitude,
                    city.latitude,
                    (city.elevationMeters ?: 0).toDouble()
                )
            )
            sb.appendLine("    </Placemark>")
        }

        if (routeStops.size >= 2) {
            sb.appendLine("    <Placemark>")
            sb.appendLine("      <name>AR Ball Compass Route</name>")
            sb.appendLine("      <styleUrl>#routeLine</styleUrl>")
            sb.appendLine("      <LineString><tessellate>1</tessellate><coordinates>")
            val coords = routeStops.joinToString(" ") {
                String.format(Locale.US, "%.6f,%.6f,0", it.longitude, it.latitude)
            }
            sb.appendLine("        $coords")
            sb.appendLine("      </coordinates></LineString>")
            sb.appendLine("    </Placemark>")
        }

        if (backtrackTrail.size >= 2) {
            sb.appendLine("    <Placemark>")
            sb.appendLine("      <name>Backtrack Trail</name>")
            sb.appendLine("      <styleUrl>#trailLine</styleUrl>")
            sb.appendLine("      <LineString><tessellate>1</tessellate><coordinates>")
            val coords = backtrackTrail.joinToString(" ") {
                String.format(Locale.US, "%.6f,%.6f,%.1f", it.longitude, it.latitude, it.altitudeMeters)
            }
            sb.appendLine("        $coords")
            sb.appendLine("      </coordinates></LineString>")
            sb.appendLine("    </Placemark>")
        }

        sb.appendLine("  </Document>")
        sb.appendLine("</kml>")
        return sb.toString()
    }

    /**
     * Merges newly imported waypoints while skipping near-identical duplicates (< 10 m with same name).
     */
    fun deduplicateWaypoints(
        existing: List<CustomWaypoint>,
        imported: List<CustomWaypoint>
    ): List<CustomWaypoint> {
        val out = existing.toMutableList()
        for (cand in imported) {
            val isDup = out.any { cur ->
                cur.name.equals(cand.name, ignoreCase = true) &&
                    GeoMath.distanceKm(cur.latitude, cur.longitude, cand.latitude, cand.longitude) < 0.01
            }
            if (!isDup) out.add(cand)
        }
        return out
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
            // Skip LineString placemarks when extracting point pins
            if (body.contains("<LineString", ignoreCase = true) && !body.contains("<Point", ignoreCase = true)) continue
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
