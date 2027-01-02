package com.arballcompass.data

import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.AudioGuidanceMode
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassProfile
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.NorthMode
import com.arballcompass.model.PathThickness
import com.arballcompass.model.PlaceCategory
import com.arballcompass.model.QuickTool
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.RouteStop
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.model.WaypointCategory
import java.util.Locale

/**
 * Pure-Kotlin Full Backup & Restore serializer (#10).
 * Exports and restores ALL [CompassSettings] (settings, languages, coordinates, AR Ball layout/theme,
 * pinned Quick Dock tools, tracked cities, custom waypoints, multi-stop routes, parked car, QNH)
 * as a single portable JSON file without depending on Android stubbed org.json.
 */
object CompassBackupSerializer {

    const val FORMAT_ID = "ar_ball_compass_backup"
    const val SCHEMA_VERSION = 1

    data class RestoreSummary(
        val settings: CompassSettings,
        val waypointCount: Int,
        val trackedCityCount: Int,
        val routeStopCount: Int,
        val hasParkedCar: Boolean
    )

    fun exportToJson(settings: CompassSettings, appVersion: String = "1.8.0"): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        field(sb, "format", FORMAT_ID, true)
        fieldNum(sb, "schemaVersion", SCHEMA_VERSION, true)
        field(sb, "appVersion", appVersion, true)
        field(sb, "northMode", settings.northMode.name, true)
        field(sb, "uiVisualMode", settings.uiVisualMode.name, true)
        fieldBool(sb, "highContrastMode", settings.highContrastMode, true)
        fieldBool(sb, "showAviationTape", settings.showAviationTape, true)
        field(sb, "reticleStyle", settings.reticleStyle.name, true)
        fieldBool(sb, "proPhotoGeoStamp", settings.proPhotoGeoStamp, true)
        fieldBool(sb, "showSpeedAndEta", settings.showSpeedAndEta, true)
        fieldNum(sb, "routeArrivalRadiusMeters", settings.routeArrivalRadiusMeters, true)
        field(sb, "audioGuidanceMode", settings.audioGuidanceMode.name, true)
        fieldStringArray(sb, "hiddenWaypointCategories", settings.hiddenWaypointCategories.map { it.name }, true)
        fieldNum(sb, "activeRouteStopIndex", settings.activeRouteStopIndex, true)
        field(sb, "appLanguage", settings.appLanguage.name, true)
        field(sb, "cityNameLanguage", settings.cityNameLanguage.name, true)
        fieldBool(sb, "arCameraEnabled", settings.arCameraEnabled, true)
        fieldBool(sb, "ecoMode30Fps", settings.ecoMode30Fps, true)
        fieldBool(sb, "flatCompassAutoSwitch", settings.flatCompassAutoSwitch, true)
        fieldFloat(sb, "gridOpacity", settings.gridOpacity, true)
        field(sb, "pathThickness", settings.pathThickness.name, true)
        fieldBool(sb, "showElevationRings", settings.showElevationRings, true)
        fieldBool(sb, "showDegreeLabels", settings.showDegreeLabels, true)
        fieldBool(sb, "showSecondaryNorthMarker", settings.showSecondaryNorthMarker, true)
        fieldFloat(sb, "fovDegrees", settings.fovDegrees, true)
        fieldBool(sb, "autoMatchCameraFov", settings.autoMatchCameraFov, true)
        fieldFloat(sb, "smoothingFactor", settings.smoothingFactor, true)
        fieldFloat(sb, "manualHeadingOffsetDeg", settings.manualHeadingOffsetDeg, true)
        fieldFloat(sb, "manualPitchOffsetDeg", settings.manualPitchOffsetDeg, true)
        field(sb, "coordinateFormat", settings.coordinateFormat.name, true)
        field(sb, "altitudeUnit", settings.altitudeUnit.name, true)
        field(sb, "distanceUnit", settings.distanceUnit.name, true)
        field(sb, "angleUnit", settings.angleUnit.name, true)
        field(sb, "sphereTheme", settings.sphereTheme.name, true)
        field(sb, "sphereLayout", settings.sphereLayout.name, true)
        fieldBool(sb, "showHorizonCities", settings.showHorizonCities, true)
        fieldBool(sb, "showMountainPeaks", settings.showMountainPeaks, true)
        fieldBool(sb, "showLandmarks", settings.showLandmarks, true)
        fieldBool(sb, "showAirports", settings.showAirports, true)
        fieldBool(sb, "showRiversAndLakes", settings.showRiversAndLakes, true)
        fieldBool(sb, "showForestsAndNature", settings.showForestsAndNature, true)
        fieldBool(sb, "truePeakElevation", settings.truePeakElevation, true)
        fieldFloat(sb, "horizonRangeKm", settings.horizonRangeKm, true)
        fieldBool(sb, "qiblaModeEnabled", settings.qiblaModeEnabled, true)
        fieldBool(sb, "showSunMoonPath", settings.showSunMoonPath, true)
        fieldBool(sb, "showStarsOverlay", settings.showStarsOverlay, true)
        fieldBool(sb, "showMiniRadar", settings.showMiniRadar, true)
        fieldBool(sb, "showOffScreenArrows", settings.showOffScreenArrows, true)
        fieldBool(sb, "hapticLockEnabled", settings.hapticLockEnabled, true)
        fieldBool(sb, "autoCalibrationPrompt", settings.autoCalibrationPrompt, true)
        fieldBool(sb, "showClinometer", settings.showClinometer, true)
        fieldBool(sb, "compactDockWithMore", settings.compactDockWithMore, true)
        fieldFloat(sb, "baroSeaLevelQnhHpa", settings.baroSeaLevelQnhHpa, true)
        fieldBool(sb, "showBaroInTelemetry", settings.showBaroInTelemetry, true)
        field(sb, "activeProfile", settings.activeProfile?.name ?: "", true)
        field(sb, "activeCustomProfileId", settings.activeCustomProfileId ?: "", true)
        fieldBool(sb, "proximityAlertEnabled", settings.proximityAlertEnabled, true)
        fieldNum(sb, "proximityAlertRadiusMeters", settings.proximityAlertRadiusMeters, true)
        fieldBool(sb, "showAimLoupe", settings.showAimLoupe, true)
        field(sb, "horizonLabelScale", settings.horizonLabelScale.name, true)
        fieldBool(sb, "showCelestialEquator", settings.showCelestialEquator, true)
        fieldBool(sb, "showHorizonDistance", settings.showHorizonDistance, true)
        fieldBool(sb, "concentricCornersEnabled", settings.concentricCornersEnabled, true)
        fieldBool(sb, "expressiveSpringMotion", settings.expressiveSpringMotion, true)
        fieldBool(sb, "tabularNumbersEnabled", settings.tabularNumbersEnabled, true)
        fieldBool(sb, "adaptiveEdgeScrim", settings.adaptiveEdgeScrim, true)
        fieldBool(sb, "progressiveDisclosureMode", settings.progressiveDisclosureMode, true)
        fieldBool(sb, "edgeToEdgeThumbZone", settings.edgeToEdgeThumbZone, true)
        fieldBool(sb, "microHapticsEnabled", settings.microHapticsEnabled, true)
        field(sb, "dockStyle", settings.dockStyle.name, true)
        field(sb, "bottomBarStyle", settings.bottomBarStyle.name, true)
        fieldBool(sb, "hapticSteeringEnabled", settings.hapticSteeringEnabled, true)
        fieldBool(sb, "autoNightVisionLuxEnabled", settings.autoNightVisionLuxEnabled, true)
        fieldBool(sb, "showLuxBadge", settings.showLuxBadge, true)
        fieldFloat(sb, "luxNightThreshold", settings.luxNightThreshold, true)
        field(sb, "doodleToolbarStyle", settings.doodleToolbarStyle.name, true)
        field(sb, "doodleColorArgb", settings.doodleColorArgb.toString(), true)
        fieldFloat(sb, "doodleStrokeWidthDp", settings.doodleStrokeWidthDp, true)
        fieldBool(sb, "doodleWorldLocked", settings.doodleWorldLocked, true)
        fieldStringArray(sb, "enabledQuickTools", settings.enabledQuickTools.map { it.name }, true)
        fieldStringArray(sb, "pinnedQuickTools", settings.pinnedQuickTools.map { it.name }, true)

        // Parked Car
        sb.append("  \"parkedCarLocation\": ")
        val pc = settings.parkedCarLocation
        if (pc == null) {
            sb.append("null,\n")
        } else {
            appendCityObj(sb, pc)
            sb.append(",\n")
        }

        // Tracked Cities
        sb.append("  \"trackedCities\": [")
        settings.trackedCities.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(", ")
            appendCityObj(sb, c)
        }
        sb.append("],\n")

        // Route Stops
        sb.append("  \"routeStops\": [")
        settings.routeStops.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(", ")
            sb.append("{\"id\":${esc(s.id)},\"name\":${esc(s.name)},\"lat\":${fmtD(s.latitude)},\"lon\":${fmtD(s.longitude)},\"ar\":${esc(s.arabicName)}}")
        }
        sb.append("],\n")

        // Custom Smart Profiles (#5)
        sb.append("  \"customProfiles\": [")
        settings.customProfiles.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(", ")
            sb.append(
                "{\"id\":${esc(p.id)},\"name\":${esc(p.name)},\"ui\":${esc(p.uiVisualMode.name)}," +
                    "\"hc\":${p.highContrastMode},\"layout\":${esc(p.sphereLayout.name)},\"theme\":${esc(p.sphereTheme.name)}," +
                    "\"coord\":${esc(p.coordinateFormat.name)},\"cities\":${p.showHorizonCities},\"peaks\":${p.showMountainPeaks}," +
                    "\"lm\":${p.showLandmarks},\"air\":${p.showAirports},\"water\":${p.showRiversAndLakes},\"nat\":${p.showForestsAndNature}," +
                    "\"sun\":${p.showSunMoonPath},\"stars\":${p.showStarsOverlay},\"tape\":${p.showAviationTape}," +
                    "\"clino\":${p.showClinometer},\"radar\":${p.showMiniRadar},\"baro\":${p.showBaroInTelemetry}," +
                    "\"range\":${fmtF(p.horizonRangeKm)},\"lbl\":${esc(p.horizonLabelScale.name)},\"eq\":${p.showCelestialEquator}}"
            )
        }
        sb.append("],\n")

        // Field Log Entries (#3)
        sb.append("  \"fieldLogEntries\": [")
        settings.fieldLogEntries.forEachIndexed { idx, e ->
            if (idx > 0) sb.append(", ")
            val pressField = e.pressureHpa?.let { ",\"p\":${fmtF(it)}" } ?: ""
            sb.append(
                "{\"id\":${esc(e.id)},\"ts\":${e.timestampMs},\"title\":${esc(e.title)},\"note\":${esc(e.note)}," +
                    "\"lat\":${fmtD(e.latitude)},\"lon\":${fmtD(e.longitude)},\"alt\":${fmtD(e.altitudeMeters)}," +
                    "\"hdg\":${fmtF(e.headingDeg)},\"pitch\":${fmtF(e.pitchDeg)},\"roll\":${fmtF(e.rollDeg)}$pressField}"
            )
        }
        sb.append("],\n")

        // Custom Waypoints
        sb.append("  \"customWaypoints\": [")
        settings.customWaypoints.forEachIndexed { idx, wp ->
            if (idx > 0) sb.append(", ")
            sb.append("{\"id\":${esc(wp.id)},\"name\":${esc(wp.name)},\"lat\":${fmtD(wp.latitude)},\"lon\":${fmtD(wp.longitude)},\"alt\":${fmtD(wp.altitudeMeters)},\"cat\":${esc(wp.category.name)}}")
        }
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun importFromJson(json: String, fallback: CompassSettings = CompassSettings()): Result<RestoreSummary> = runCatching {
        val root = MiniJson(json).parse() as? Map<String, Any?>
            ?: throw IllegalArgumentException("Invalid JSON backup file")
        val fmt = root["format"] as? String
        if (fmt != FORMAT_ID) {
            throw IllegalArgumentException("Unrecognized backup file format")
        }

        fun str(key: String): String? = root[key] as? String
        fun bool(key: String, def: Boolean): Boolean = (root[key] as? Boolean) ?: def
        fun num(key: String, def: Double): Double = (root[key] as? String)?.toDoubleOrNull() ?: def
        fun <T : Enum<T>> enumVal(key: String, def: T, parser: (String) -> T): T {
            val raw = str(key)?.takeIf { it.isNotBlank() } ?: return def
            return runCatching { parser(raw) }.getOrDefault(def)
        }
        fun strList(key: String): List<String>? =
            (root[key] as? List<*>)?.mapNotNull { it as? String }

        val trackedCities = ((root["trackedCities"] as? List<*>) ?: emptyList<Any?>())
            .mapNotNull { parseCity(it as? Map<String, Any?>) }
        val parkedCar = parseCity(root["parkedCarLocation"] as? Map<String, Any?>)
        val routeStops = ((root["routeStops"] as? List<*>) ?: emptyList<Any?>())
            .mapNotNull { item ->
                val m = item as? Map<String, Any?> ?: return@mapNotNull null
                val id = m["id"] as? String ?: return@mapNotNull null
                val name = m["name"] as? String ?: return@mapNotNull null
                val lat = (m["lat"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                val lon = (m["lon"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                RouteStop(id = id, name = name, latitude = lat, longitude = lon, arabicName = (m["ar"] as? String).orEmpty())
            }
        val waypoints = ((root["customWaypoints"] as? List<*>) ?: emptyList<Any?>())
            .mapNotNull { item ->
                val m = item as? Map<String, Any?> ?: return@mapNotNull null
                val id = m["id"] as? String ?: return@mapNotNull null
                val name = m["name"] as? String ?: return@mapNotNull null
                val lat = (m["lat"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                val lon = (m["lon"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                val alt = (m["alt"] as? String)?.toDoubleOrNull() ?: 0.0
                val cat = (m["cat"] as? String)?.let { c -> runCatching { WaypointCategory.valueOf(c) }.getOrNull() }
                    ?: WaypointCategory.GENERAL
                CustomWaypoint(id = id, name = name, latitude = lat, longitude = lon, altitudeMeters = alt, category = cat)
            }
        val customProfiles = ((root["customProfiles"] as? List<*>) ?: emptyList<Any?>())
            .mapNotNull { item ->
                val m = item as? Map<String, Any?> ?: return@mapNotNull null
                val id = m["id"] as? String ?: return@mapNotNull null
                val name = m["name"] as? String ?: return@mapNotNull null
                com.arballcompass.model.CustomProfile(
                    id = id,
                    name = name,
                    uiVisualMode = (m["ui"] as? String)?.let { runCatching { UiVisualMode.valueOf(it) }.getOrNull() } ?: UiVisualMode.LIGHT_WHITE,
                    highContrastMode = (m["hc"] as? Boolean) ?: false,
                    sphereLayout = (m["layout"] as? String)?.let { runCatching { SphereLayout.valueOf(it) }.getOrNull() } ?: SphereLayout.CLASSIC_WIREFRAME,
                    sphereTheme = (m["theme"] as? String)?.let { runCatching { SphereTheme.valueOf(it) }.getOrNull() } ?: SphereTheme.CYBER_CYAN,
                    coordinateFormat = (m["coord"] as? String)?.let { runCatching { CoordinateFormat.valueOf(it) }.getOrNull() } ?: CoordinateFormat.DECIMAL,
                    showHorizonCities = (m["cities"] as? Boolean) ?: true,
                    showMountainPeaks = (m["peaks"] as? Boolean) ?: true,
                    showLandmarks = (m["lm"] as? Boolean) ?: true,
                    showAirports = (m["air"] as? Boolean) ?: true,
                    showRiversAndLakes = (m["water"] as? Boolean) ?: true,
                    showForestsAndNature = (m["nat"] as? Boolean) ?: true,
                    showSunMoonPath = (m["sun"] as? Boolean) ?: true,
                    showStarsOverlay = (m["stars"] as? Boolean) ?: true,
                    showAviationTape = (m["tape"] as? Boolean) ?: false,
                    showClinometer = (m["clino"] as? Boolean) ?: false,
                    showMiniRadar = (m["radar"] as? Boolean) ?: true,
                    showBaroInTelemetry = (m["baro"] as? Boolean) ?: true,
                    horizonRangeKm = (m["range"] as? String)?.toFloatOrNull()?.coerceIn(50f, 20000f) ?: 600f,
                    horizonLabelScale = (m["lbl"] as? String)?.let { runCatching { com.arballcompass.model.HorizonLabelScale.valueOf(it) }.getOrNull() }
                        ?: com.arballcompass.model.HorizonLabelScale.MEDIUM,
                    showCelestialEquator = (m["eq"] as? Boolean) ?: false
                )
            }
        val fieldLogs = ((root["fieldLogEntries"] as? List<*>) ?: emptyList<Any?>())
            .mapNotNull { item ->
                val m = item as? Map<String, Any?> ?: return@mapNotNull null
                val id = m["id"] as? String ?: return@mapNotNull null
                val title = m["title"] as? String ?: return@mapNotNull null
                val ts = (m["ts"] as? String)?.toLongOrNull() ?: return@mapNotNull null
                val lat = (m["lat"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                val lon = (m["lon"] as? String)?.toDoubleOrNull() ?: return@mapNotNull null
                com.arballcompass.model.FieldLogEntry(
                    id = id,
                    timestampMs = ts,
                    title = title,
                    note = (m["note"] as? String).orEmpty(),
                    latitude = lat,
                    longitude = lon,
                    altitudeMeters = (m["alt"] as? String)?.toDoubleOrNull() ?: 0.0,
                    headingDeg = (m["hdg"] as? String)?.toFloatOrNull() ?: 0f,
                    pitchDeg = (m["pitch"] as? String)?.toFloatOrNull() ?: 0f,
                    rollDeg = (m["roll"] as? String)?.toFloatOrNull() ?: 0f,
                    pressureHpa = (m["p"] as? String)?.toFloatOrNull()
                )
            }

        val enabledTools = strList("enabledQuickTools")
            ?.mapNotNull { runCatching { QuickTool.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: fallback.enabledQuickTools
        val pinnedTools = strList("pinnedQuickTools")
            ?.mapNotNull { runCatching { QuickTool.valueOf(it) }.getOrNull() }
            ?.toCollection(LinkedHashSet())
            ?.takeIf { it.isNotEmpty() }
            ?: fallback.pinnedQuickTools
        val hiddenCats = strList("hiddenWaypointCategories")
            ?.mapNotNull { runCatching { WaypointCategory.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: emptySet()

        val restoredProfile = str("activeProfile")?.takeIf { it.isNotBlank() }?.let { p ->
            runCatching { CompassProfile.valueOf(p) }.getOrNull()
        }
        val restoredCustomProfileId = str("activeCustomProfileId")?.takeIf { it.isNotBlank() }

        val restored = CompassSettings(
            northMode = enumVal("northMode", fallback.northMode, NorthMode::valueOf),
            uiVisualMode = enumVal("uiVisualMode", fallback.uiVisualMode, UiVisualMode::valueOf),
            highContrastMode = bool("highContrastMode", fallback.highContrastMode),
            showAviationTape = bool("showAviationTape", fallback.showAviationTape),
            reticleStyle = enumVal("reticleStyle", fallback.reticleStyle, ReticleStyle::valueOf),
            proPhotoGeoStamp = bool("proPhotoGeoStamp", fallback.proPhotoGeoStamp),
            showSpeedAndEta = bool("showSpeedAndEta", fallback.showSpeedAndEta),
            routeArrivalRadiusMeters = num("routeArrivalRadiusMeters", fallback.routeArrivalRadiusMeters.toDouble()).toInt().coerceIn(15, 500),
            audioGuidanceMode = enumVal("audioGuidanceMode", fallback.audioGuidanceMode, AudioGuidanceMode::valueOf),
            hiddenWaypointCategories = hiddenCats,
            routeStops = routeStops,
            activeRouteStopIndex = num("activeRouteStopIndex", 0.0).toInt().coerceIn(0, (routeStops.size - 1).coerceAtLeast(0)),
            appLanguage = enumVal("appLanguage", fallback.appLanguage, AppLanguage::valueOf),
            cityNameLanguage = enumVal("cityNameLanguage", fallback.cityNameLanguage, CityNameLanguage::valueOf),
            arCameraEnabled = bool("arCameraEnabled", fallback.arCameraEnabled),
            ecoMode30Fps = bool("ecoMode30Fps", fallback.ecoMode30Fps),
            flatCompassAutoSwitch = bool("flatCompassAutoSwitch", fallback.flatCompassAutoSwitch),
            gridOpacity = num("gridOpacity", fallback.gridOpacity.toDouble()).toFloat().coerceIn(0.25f, 1.0f),
            pathThickness = enumVal("pathThickness", fallback.pathThickness, PathThickness::valueOf),
            showElevationRings = bool("showElevationRings", fallback.showElevationRings),
            showDegreeLabels = bool("showDegreeLabels", fallback.showDegreeLabels),
            showSecondaryNorthMarker = bool("showSecondaryNorthMarker", fallback.showSecondaryNorthMarker),
            fovDegrees = num("fovDegrees", fallback.fovDegrees.toDouble()).toFloat().coerceIn(40f, 90f),
            autoMatchCameraFov = bool("autoMatchCameraFov", fallback.autoMatchCameraFov),
            smoothingFactor = num("smoothingFactor", fallback.smoothingFactor.toDouble()).toFloat().coerceIn(0.05f, 1.0f),
            manualHeadingOffsetDeg = num("manualHeadingOffsetDeg", fallback.manualHeadingOffsetDeg.toDouble()).toFloat().coerceIn(-60f, 60f),
            manualPitchOffsetDeg = num("manualPitchOffsetDeg", fallback.manualPitchOffsetDeg.toDouble()).toFloat().coerceIn(-25f, 25f),
            coordinateFormat = enumVal("coordinateFormat", fallback.coordinateFormat, CoordinateFormat::valueOf),
            altitudeUnit = enumVal("altitudeUnit", fallback.altitudeUnit, AltitudeUnit::valueOf),
            distanceUnit = enumVal("distanceUnit", fallback.distanceUnit, DistanceUnit::valueOf),
            angleUnit = enumVal("angleUnit", fallback.angleUnit, AngleUnit::valueOf),
            sphereTheme = enumVal("sphereTheme", fallback.sphereTheme, SphereTheme::valueOf),
            sphereLayout = enumVal("sphereLayout", fallback.sphereLayout, SphereLayout::valueOf),
            showHorizonCities = bool("showHorizonCities", fallback.showHorizonCities),
            showMountainPeaks = bool("showMountainPeaks", fallback.showMountainPeaks),
            showLandmarks = bool("showLandmarks", fallback.showLandmarks),
            showAirports = bool("showAirports", fallback.showAirports),
            showRiversAndLakes = bool("showRiversAndLakes", fallback.showRiversAndLakes),
            showForestsAndNature = bool("showForestsAndNature", fallback.showForestsAndNature),
            truePeakElevation = bool("truePeakElevation", fallback.truePeakElevation),
            horizonRangeKm = num("horizonRangeKm", fallback.horizonRangeKm.toDouble()).toFloat().coerceIn(50f, 20000f),
            trackedCities = trackedCities,
            qiblaModeEnabled = bool("qiblaModeEnabled", fallback.qiblaModeEnabled),
            showSunMoonPath = bool("showSunMoonPath", fallback.showSunMoonPath),
            showStarsOverlay = bool("showStarsOverlay", fallback.showStarsOverlay),
            showMiniRadar = bool("showMiniRadar", fallback.showMiniRadar),
            showOffScreenArrows = bool("showOffScreenArrows", fallback.showOffScreenArrows),
            hapticLockEnabled = bool("hapticLockEnabled", fallback.hapticLockEnabled),
            autoCalibrationPrompt = bool("autoCalibrationPrompt", fallback.autoCalibrationPrompt),
            showClinometer = bool("showClinometer", fallback.showClinometer),
            enabledQuickTools = enabledTools,
            pinnedQuickTools = pinnedTools,
            compactDockWithMore = bool("compactDockWithMore", fallback.compactDockWithMore),
            parkedCarLocation = parkedCar,
            customWaypoints = waypoints,
            baroSeaLevelQnhHpa = num("baroSeaLevelQnhHpa", fallback.baroSeaLevelQnhHpa.toDouble()).toFloat().coerceIn(870f, 1085f),
            showBaroInTelemetry = bool("showBaroInTelemetry", fallback.showBaroInTelemetry),
            activeProfile = restoredProfile,
            activeCustomProfileId = restoredCustomProfileId,
            customProfiles = customProfiles,
            fieldLogEntries = fieldLogs,
            proximityAlertEnabled = bool("proximityAlertEnabled", fallback.proximityAlertEnabled),
            proximityAlertRadiusMeters = num("proximityAlertRadiusMeters", fallback.proximityAlertRadiusMeters.toDouble()).toInt().coerceIn(25, 5000),
            showAimLoupe = bool("showAimLoupe", fallback.showAimLoupe),
            horizonLabelScale = enumVal("horizonLabelScale", fallback.horizonLabelScale, com.arballcompass.model.HorizonLabelScale::valueOf),
            showCelestialEquator = bool("showCelestialEquator", fallback.showCelestialEquator),
            showHorizonDistance = bool("showHorizonDistance", fallback.showHorizonDistance),
            concentricCornersEnabled = bool("concentricCornersEnabled", fallback.concentricCornersEnabled),
            expressiveSpringMotion = bool("expressiveSpringMotion", fallback.expressiveSpringMotion),
            tabularNumbersEnabled = bool("tabularNumbersEnabled", fallback.tabularNumbersEnabled),
            adaptiveEdgeScrim = bool("adaptiveEdgeScrim", fallback.adaptiveEdgeScrim),
            progressiveDisclosureMode = bool("progressiveDisclosureMode", fallback.progressiveDisclosureMode),
            edgeToEdgeThumbZone = bool("edgeToEdgeThumbZone", fallback.edgeToEdgeThumbZone),
            microHapticsEnabled = bool("microHapticsEnabled", fallback.microHapticsEnabled),
            dockStyle = enumVal("dockStyle", fallback.dockStyle, com.arballcompass.model.DockStyle::valueOf),
            bottomBarStyle = enumVal("bottomBarStyle", fallback.bottomBarStyle, com.arballcompass.model.BottomBarStyle::valueOf),
            hapticSteeringEnabled = bool("hapticSteeringEnabled", fallback.hapticSteeringEnabled),
            autoNightVisionLuxEnabled = bool("autoNightVisionLuxEnabled", fallback.autoNightVisionLuxEnabled),
            showLuxBadge = bool("showLuxBadge", fallback.showLuxBadge),
            luxNightThreshold = num("luxNightThreshold", fallback.luxNightThreshold.toDouble()).toFloat().coerceIn(1f, 50f),
            doodleToolbarStyle = enumVal("doodleToolbarStyle", fallback.doodleToolbarStyle, com.arballcompass.model.DoodleToolbarStyle::valueOf),
            doodleColorArgb = str("doodleColorArgb")?.toLongOrNull() ?: fallback.doodleColorArgb,
            doodleStrokeWidthDp = num("doodleStrokeWidthDp", fallback.doodleStrokeWidthDp.toDouble()).toFloat().coerceIn(2f, 22f),
            doodleWorldLocked = bool("doodleWorldLocked", fallback.doodleWorldLocked)
        )

        RestoreSummary(
            settings = restored,
            waypointCount = waypoints.size,
            trackedCityCount = trackedCities.size,
            routeStopCount = routeStops.size,
            hasParkedCar = parkedCar != null
        )
    }

    private fun parseCity(m: Map<String, Any?>?): CityLocation? {
        if (m == null) return null
        val name = m["name"] as? String ?: return null
        val lat = (m["lat"] as? String)?.toDoubleOrNull() ?: return null
        val lon = (m["lon"] as? String)?.toDoubleOrNull() ?: return null
        val isPeak = (m["peak"] as? Boolean) ?: false
        val cat = (m["cat"] as? String)?.let { runCatching { PlaceCategory.valueOf(it) }.getOrNull() }
            ?: if (isPeak) PlaceCategory.PEAK else PlaceCategory.CITY
        val elev = (m["elev"] as? String)?.toDoubleOrNull()?.toInt()
        val locNames = (m["loc"] as? Map<*, *>)
            ?.entries
            ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
            ?.toMap()
            ?: emptyMap()
        return CityLocation(
            name = name,
            country = (m["country"] as? String).orEmpty(),
            latitude = lat,
            longitude = lon,
            elevationMeters = elev,
            isPeak = isPeak,
            arabicName = (m["ar"] as? String).orEmpty(),
            category = cat,
            localizedNames = locNames
        )
    }

    private fun appendCityObj(sb: StringBuilder, c: CityLocation) {
        sb.append("{\"name\":${esc(c.name)},\"country\":${esc(c.country)},\"lat\":${fmtD(c.latitude)},\"lon\":${fmtD(c.longitude)}")
        c.elevationMeters?.let { sb.append(",\"elev\":$it") }
        sb.append(",\"peak\":${c.isPeak},\"ar\":${esc(c.arabicName)},\"cat\":${esc(c.category.name)}")
        if (c.localizedNames.isNotEmpty()) {
            sb.append(",\"loc\":{")
            c.localizedNames.entries.forEachIndexed { i, (k, v) ->
                if (i > 0) sb.append(",")
                sb.append("${esc(k)}:${esc(v)}")
            }
            sb.append("}")
        }
        sb.append("}")
    }

    private fun field(sb: StringBuilder, k: String, v: String, comma: Boolean) {
        sb.append("  ${esc(k)}: ${esc(v)}${if (comma) "," else ""}\n")
    }

    private fun fieldBool(sb: StringBuilder, k: String, v: Boolean, comma: Boolean) {
        sb.append("  ${esc(k)}: $v${if (comma) "," else ""}\n")
    }

    private fun fieldNum(sb: StringBuilder, k: String, v: Int, comma: Boolean) {
        sb.append("  ${esc(k)}: $v${if (comma) "," else ""}\n")
    }

    private fun fieldFloat(sb: StringBuilder, k: String, v: Float, comma: Boolean) {
        sb.append("  ${esc(k)}: ${String.format(Locale.US, "%.4f", v)}${if (comma) "," else ""}\n")
    }

    private fun fieldStringArray(sb: StringBuilder, k: String, values: List<String>, comma: Boolean) {
        sb.append("  ${esc(k)}: [${values.joinToString(",") { esc(it) }}]${if (comma) "," else ""}\n")
    }

    private fun fmtD(d: Double): String = String.format(Locale.US, "%.6f", d)
    private fun fmtF(f: Float): String = String.format(Locale.US, "%.4f", f)

    private fun esc(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class MiniJson(private val s: String) {
        private var pos = 0

        fun parse(): Any? {
            skipWs()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> parseObj()
                '[' -> parseArr()
                '"' -> parseStr()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNum()
            }
        }

        private fun parseObj(): Map<String, Any?> {
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') { pos++; return map }
            while (pos < s.length) {
                skipWs()
                if (pos >= s.length || s[pos] != '"') break
                val k = parseStr()
                skipWs()
                if (pos < s.length && s[pos] == ':') pos++
                map[k] = parse()
                skipWs()
                if (pos < s.length && s[pos] == ',') pos++
                else if (pos < s.length && s[pos] == '}') { pos++; break }
                else break
            }
            return map
        }

        private fun parseArr(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') { pos++; return list }
            while (pos < s.length) {
                list.add(parse())
                skipWs()
                if (pos < s.length && s[pos] == ',') pos++
                else if (pos < s.length && s[pos] == ']') { pos++; break }
                else break
            }
            return list
        }

        private fun parseStr(): String {
            pos++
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
                                sb.append(s.substring(pos, pos + 4).toInt(16).toChar())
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

        private fun parseNum(): String {
            val start = pos
            while (pos < s.length && s[pos] in "0123456789+-.eE") pos++
            return s.substring(start, pos)
        }

        private fun skipWs() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }
    }
}
