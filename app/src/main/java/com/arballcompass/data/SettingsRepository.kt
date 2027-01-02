package com.arballcompass.data

import android.content.Context
import android.content.SharedPreferences
import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.NorthMode
import com.arballcompass.model.PathThickness
import com.arballcompass.model.PlaceCategory
import com.arballcompass.model.AudioGuidanceMode
import com.arballcompass.model.QuickTool
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.RouteStop
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.model.WaypointCategory
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CompassSettings {
        val quickToolsVersion = prefs.getInt(KEY_QUICK_TOOLS_VERSION, 0)
        val loadedStops = deserializeRouteStops(prefs.getString(KEY_ROUTE_STOPS, "[]"))
        val loadedStopIdx = prefs.getInt(KEY_ROUTE_STOP_INDEX, 0)
            .coerceIn(0, (loadedStops.size - 1).coerceAtLeast(0))

        return CompassSettings(
            northMode = runCatching {
                NorthMode.valueOf(prefs.getString(KEY_NORTH_MODE, NorthMode.TRUE_NORTH.name)!!)
            }.getOrDefault(NorthMode.TRUE_NORTH),
            uiVisualMode = runCatching {
                UiVisualMode.valueOf(prefs.getString(KEY_VISUAL_MODE, UiVisualMode.LIGHT_WHITE.name)!!)
            }.getOrDefault(UiVisualMode.LIGHT_WHITE),
            highContrastMode = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
            showAviationTape = prefs.getBoolean(KEY_AVIATION_TAPE, false),
            reticleStyle = runCatching {
                ReticleStyle.valueOf(prefs.getString(KEY_RETICLE_STYLE, ReticleStyle.STANDARD.name)!!)
            }.getOrDefault(ReticleStyle.STANDARD),
            proPhotoGeoStamp = prefs.getBoolean(KEY_PRO_PHOTO_STAMP, true),
            showSpeedAndEta = prefs.getBoolean(KEY_SPEED_ETA, true),
            routeArrivalRadiusMeters = prefs.getInt(KEY_ROUTE_ARRIVAL_RADIUS, 35).coerceIn(15, 500),
            audioGuidanceMode = runCatching {
                AudioGuidanceMode.valueOf(prefs.getString(KEY_AUDIO_GUIDANCE, AudioGuidanceMode.OFF.name)!!)
            }.getOrDefault(AudioGuidanceMode.OFF),
            hiddenWaypointCategories = deserializeHiddenCategories(prefs.getString(KEY_HIDDEN_WP_CATS, "")),
            routeStops = loadedStops,
            activeRouteStopIndex = loadedStopIdx,
            appLanguage = runCatching {
                AppLanguage.valueOf(prefs.getString(KEY_APP_LANG, AppLanguage.ENGLISH.name)!!)
            }.getOrDefault(AppLanguage.ENGLISH),
            cityNameLanguage = runCatching {
                CityNameLanguage.valueOf(prefs.getString(KEY_CITY_LANG, CityNameLanguage.ENGLISH.name)!!)
            }.getOrDefault(CityNameLanguage.ENGLISH),
            arCameraEnabled = prefs.getBoolean(KEY_AR_CAMERA, true),
            ecoMode30Fps = prefs.getBoolean(KEY_ECO_30FPS, false),
            flatCompassAutoSwitch = prefs.getBoolean(KEY_FLAT_COMPASS_AUTO, true),
            gridOpacity = prefs.getFloat(KEY_GRID_OPACITY, 0.88f).coerceIn(0.25f, 1.0f),
            pathThickness = runCatching {
                PathThickness.valueOf(prefs.getString(KEY_PATH_THICKNESS, PathThickness.MEDIUM.name)!!)
            }.getOrDefault(PathThickness.MEDIUM),
            showElevationRings = prefs.getBoolean(KEY_ELEVATION_RINGS, true),
            showDegreeLabels = prefs.getBoolean(KEY_DEGREE_LABELS, true),
            showSecondaryNorthMarker = prefs.getBoolean(KEY_SECONDARY_NORTH, true),
            fovDegrees = prefs.getFloat(KEY_FOV_DEGREES, 62f).coerceIn(40f, 90f),
            autoMatchCameraFov = prefs.getBoolean(KEY_AUTO_FOV, true),
            smoothingFactor = prefs.getFloat(KEY_SMOOTHING, 0.22f).coerceIn(0.05f, 1.0f),
            manualHeadingOffsetDeg = prefs.getFloat(KEY_MANUAL_HEADING_OFFSET, 0f).coerceIn(-60f, 60f),
            manualPitchOffsetDeg = prefs.getFloat(KEY_MANUAL_PITCH_OFFSET, 0f).coerceIn(-25f, 25f),
            coordinateFormat = runCatching {
                CoordinateFormat.valueOf(
                    prefs.getString(KEY_COORD_FORMAT, CoordinateFormat.DECIMAL.name)!!
                )
            }.getOrDefault(CoordinateFormat.DECIMAL),
            altitudeUnit = runCatching {
                AltitudeUnit.valueOf(
                    prefs.getString(KEY_ALT_UNIT, AltitudeUnit.METERS.name)!!
                )
            }.getOrDefault(AltitudeUnit.METERS),
            distanceUnit = runCatching {
                DistanceUnit.valueOf(
                    prefs.getString(KEY_DIST_UNIT, DistanceUnit.KILOMETERS.name)!!
                )
            }.getOrDefault(DistanceUnit.KILOMETERS),
            angleUnit = runCatching {
                AngleUnit.valueOf(
                    prefs.getString(KEY_ANGLE_UNIT, AngleUnit.DEGREES_360.name)!!
                )
            }.getOrDefault(AngleUnit.DEGREES_360),
            sphereTheme = runCatching {
                SphereTheme.valueOf(
                    prefs.getString(KEY_THEME, SphereTheme.CYBER_CYAN.name)!!
                )
            }.getOrDefault(SphereTheme.CYBER_CYAN),
            sphereLayout = runCatching {
                SphereLayout.valueOf(
                    prefs.getString(KEY_SPHERE_LAYOUT, SphereLayout.CLASSIC_WIREFRAME.name)!!
                )
            }.getOrDefault(SphereLayout.CLASSIC_WIREFRAME),
            showHorizonCities = prefs.getBoolean(KEY_SHOW_HORIZON_CITIES, true),
            showMountainPeaks = prefs.getBoolean(KEY_SHOW_PEAKS, true),
            showLandmarks = prefs.getBoolean(KEY_SHOW_LANDMARKS, true),
            showAirports = prefs.getBoolean(KEY_SHOW_AIRPORTS, true),
            showRiversAndLakes = prefs.getBoolean(KEY_SHOW_RIVERS_LAKES, true),
            showForestsAndNature = prefs.getBoolean(KEY_SHOW_FORESTS_NATURE, true),
            truePeakElevation = prefs.getBoolean(KEY_TRUE_PEAK_ELEV, true),
            horizonRangeKm = prefs.getFloat(KEY_HORIZON_RANGE_KM, 600f).coerceIn(50f, 20000f),
            trackedCities = deserializeCities(prefs.getString(KEY_TRACKED_CITIES, "[]")),
            qiblaModeEnabled = prefs.getBoolean(KEY_QIBLA_MODE, false),
            showSunMoonPath = prefs.getBoolean(KEY_SUN_MOON_PATH, true),
            showStarsOverlay = prefs.getBoolean(KEY_STARS_OVERLAY, true),
            showMiniRadar = prefs.getBoolean(KEY_MINI_RADAR, true),
            showOffScreenArrows = prefs.getBoolean(KEY_OFF_SCREEN_ARROWS, true),
            hapticLockEnabled = prefs.getBoolean(KEY_HAPTIC_LOCK, true),
            autoCalibrationPrompt = prefs.getBoolean(KEY_AUTO_CALIB_PROMPT, true),
            showClinometer = prefs.getBoolean(KEY_CLINOMETER, false),
            enabledQuickTools = deserializeQuickTools(prefs.getString(KEY_QUICK_TOOLS, null), quickToolsVersion),
            pinnedQuickTools = deserializePinnedQuickTools(prefs.getString(KEY_PINNED_QUICK_TOOLS, null), quickToolsVersion),
            compactDockWithMore = prefs.getBoolean(KEY_COMPACT_DOCK, true),
            parkedCarLocation = deserializeParkedCar(prefs.getString(KEY_PARKED_CAR, null)),
            customWaypoints = deserializeWaypoints(prefs.getString(KEY_CUSTOM_WAYPOINTS, "[]")),
            baroSeaLevelQnhHpa = prefs.getFloat(KEY_BARO_QNH, 1013.25f).coerceIn(870f, 1085f),
            showBaroInTelemetry = prefs.getBoolean(KEY_SHOW_BARO_TELEMETRY, true),
            activeProfile = prefs.getString(KEY_ACTIVE_PROFILE, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { com.arballcompass.model.CompassProfile.valueOf(raw) }.getOrNull()
            },
            activeCustomProfileId = prefs.getString(KEY_ACTIVE_CUSTOM_PROFILE, null)?.takeIf { it.isNotBlank() },
            customProfiles = deserializeCustomProfiles(prefs.getString(KEY_CUSTOM_PROFILES, "[]")),
            fieldLogEntries = deserializeFieldLog(prefs.getString(KEY_FIELD_LOG, "[]")),
            proximityAlertEnabled = prefs.getBoolean(KEY_PROXIMITY_ALERT_ENABLED, false),
            proximityAlertRadiusMeters = prefs.getInt(KEY_PROXIMITY_ALERT_RADIUS, 250).coerceIn(25, 5000),
            showAimLoupe = prefs.getBoolean(KEY_SHOW_AIM_LOUPE, false),
            horizonLabelScale = runCatching {
                com.arballcompass.model.HorizonLabelScale.valueOf(
                    prefs.getString(KEY_HORIZON_LABEL_SCALE, com.arballcompass.model.HorizonLabelScale.MEDIUM.name)!!
                )
            }.getOrDefault(com.arballcompass.model.HorizonLabelScale.MEDIUM),
            showCelestialEquator = prefs.getBoolean(KEY_SHOW_CELESTIAL_EQUATOR, false),
            showHorizonDistance = prefs.getBoolean(KEY_SHOW_HORIZON_DISTANCE, true),
            concentricCornersEnabled = prefs.getBoolean(KEY_CONCENTRIC_CORNERS, true),
            expressiveSpringMotion = prefs.getBoolean(KEY_SPRING_MOTION, true),
            tabularNumbersEnabled = prefs.getBoolean(KEY_TABULAR_NUMBERS, true),
            adaptiveEdgeScrim = prefs.getBoolean(KEY_ADAPTIVE_EDGE_SCRIM, true),
            progressiveDisclosureMode = prefs.getBoolean(KEY_PROGRESSIVE_DISCLOSURE, false),
            edgeToEdgeThumbZone = prefs.getBoolean(KEY_EDGE_TO_EDGE_THUMB, true),
            microHapticsEnabled = prefs.getBoolean(KEY_MICRO_HAPTICS, true),
            dockStyle = runCatching {
                com.arballcompass.model.DockStyle.valueOf(
                    prefs.getString(KEY_DOCK_STYLE, com.arballcompass.model.DockStyle.SPLIT_ISLAND.name)!!
                )
            }.getOrDefault(com.arballcompass.model.DockStyle.SPLIT_ISLAND),
            bottomBarStyle = runCatching {
                com.arballcompass.model.BottomBarStyle.valueOf(
                    prefs.getString(KEY_BOTTOM_BAR_STYLE, com.arballcompass.model.BottomBarStyle.CLASSIC_FULL.name)!!
                )
            }.getOrDefault(com.arballcompass.model.BottomBarStyle.CLASSIC_FULL),
            hapticSteeringEnabled = prefs.getBoolean(KEY_HAPTIC_STEERING, false),
            autoNightVisionLuxEnabled = prefs.getBoolean(KEY_AUTO_NIGHT_LUX, false),
            showLuxBadge = prefs.getBoolean(KEY_SHOW_LUX_BADGE, false),
            luxNightThreshold = prefs.getFloat(KEY_LUX_NIGHT_THRESHOLD, 8f).coerceIn(1f, 50f),
            ghostReferences = deserializeGhostRefs(prefs.getString(KEY_GHOST_REFS, "[]")),
            doodleToolbarStyle = runCatching {
                com.arballcompass.model.DoodleToolbarStyle.valueOf(
                    prefs.getString(KEY_DOODLE_TOOLBAR_STYLE, com.arballcompass.model.DoodleToolbarStyle.SIDE_CAPSULE.name)!!
                )
            }.getOrDefault(com.arballcompass.model.DoodleToolbarStyle.SIDE_CAPSULE),
            doodleColorArgb = prefs.getLong(KEY_DOODLE_COLOR, 0xFF00E5FFL),
            doodleStrokeWidthDp = prefs.getFloat(KEY_DOODLE_STROKE_DP, 6f).coerceIn(2f, 22f),
            doodleWorldLocked = prefs.getBoolean(KEY_DOODLE_WORLD_LOCKED, true)
        )
    }

    fun save(settings: CompassSettings) {
        prefs.edit()
            .putString(KEY_NORTH_MODE, settings.northMode.name)
            .putString(KEY_VISUAL_MODE, settings.uiVisualMode.name)
            .putBoolean(KEY_HIGH_CONTRAST, settings.highContrastMode)
            .putBoolean(KEY_AVIATION_TAPE, settings.showAviationTape)
            .putString(KEY_RETICLE_STYLE, settings.reticleStyle.name)
            .putBoolean(KEY_PRO_PHOTO_STAMP, settings.proPhotoGeoStamp)
            .putBoolean(KEY_SPEED_ETA, settings.showSpeedAndEta)
            .putInt(KEY_ROUTE_ARRIVAL_RADIUS, settings.routeArrivalRadiusMeters)
            .putString(KEY_AUDIO_GUIDANCE, settings.audioGuidanceMode.name)
            .putString(KEY_HIDDEN_WP_CATS, settings.hiddenWaypointCategories.joinToString(",") { it.name })
            .putString(KEY_ROUTE_STOPS, serializeRouteStops(settings.routeStops))
            .putInt(KEY_ROUTE_STOP_INDEX, settings.activeRouteStopIndex)
            .putString(KEY_APP_LANG, settings.appLanguage.name)
            .putString(KEY_CITY_LANG, settings.cityNameLanguage.name)
            .putBoolean(KEY_AR_CAMERA, settings.arCameraEnabled)
            .putBoolean(KEY_ECO_30FPS, settings.ecoMode30Fps)
            .putBoolean(KEY_FLAT_COMPASS_AUTO, settings.flatCompassAutoSwitch)
            .putFloat(KEY_GRID_OPACITY, settings.gridOpacity)
            .putString(KEY_PATH_THICKNESS, settings.pathThickness.name)
            .putBoolean(KEY_ELEVATION_RINGS, settings.showElevationRings)
            .putBoolean(KEY_DEGREE_LABELS, settings.showDegreeLabels)
            .putBoolean(KEY_SECONDARY_NORTH, settings.showSecondaryNorthMarker)
            .putFloat(KEY_FOV_DEGREES, settings.fovDegrees)
            .putBoolean(KEY_AUTO_FOV, settings.autoMatchCameraFov)
            .putFloat(KEY_SMOOTHING, settings.smoothingFactor)
            .putFloat(KEY_MANUAL_HEADING_OFFSET, settings.manualHeadingOffsetDeg)
            .putFloat(KEY_MANUAL_PITCH_OFFSET, settings.manualPitchOffsetDeg)
            .putString(KEY_COORD_FORMAT, settings.coordinateFormat.name)
            .putString(KEY_ALT_UNIT, settings.altitudeUnit.name)
            .putString(KEY_DIST_UNIT, settings.distanceUnit.name)
            .putString(KEY_ANGLE_UNIT, settings.angleUnit.name)
            .putString(KEY_THEME, settings.sphereTheme.name)
            .putString(KEY_SPHERE_LAYOUT, settings.sphereLayout.name)
            .putBoolean(KEY_SHOW_HORIZON_CITIES, settings.showHorizonCities)
            .putBoolean(KEY_SHOW_PEAKS, settings.showMountainPeaks)
            .putBoolean(KEY_SHOW_LANDMARKS, settings.showLandmarks)
            .putBoolean(KEY_SHOW_AIRPORTS, settings.showAirports)
            .putBoolean(KEY_SHOW_RIVERS_LAKES, settings.showRiversAndLakes)
            .putBoolean(KEY_SHOW_FORESTS_NATURE, settings.showForestsAndNature)
            .putBoolean(KEY_TRUE_PEAK_ELEV, settings.truePeakElevation)
            .putFloat(KEY_HORIZON_RANGE_KM, settings.horizonRangeKm)
            .putString(KEY_TRACKED_CITIES, serializeCities(settings.trackedCities))
            .putBoolean(KEY_QIBLA_MODE, settings.qiblaModeEnabled)
            .putBoolean(KEY_SUN_MOON_PATH, settings.showSunMoonPath)
            .putBoolean(KEY_STARS_OVERLAY, settings.showStarsOverlay)
            .putBoolean(KEY_MINI_RADAR, settings.showMiniRadar)
            .putBoolean(KEY_OFF_SCREEN_ARROWS, settings.showOffScreenArrows)
            .putBoolean(KEY_HAPTIC_LOCK, settings.hapticLockEnabled)
            .putBoolean(KEY_AUTO_CALIB_PROMPT, settings.autoCalibrationPrompt)
            .putBoolean(KEY_CLINOMETER, settings.showClinometer)
            .putString(KEY_QUICK_TOOLS, settings.enabledQuickTools.joinToString(",") { it.name })
            .putString(KEY_PINNED_QUICK_TOOLS, settings.pinnedQuickTools.joinToString(",") { it.name })
            .putBoolean(KEY_COMPACT_DOCK, settings.compactDockWithMore)
            .putString(KEY_PARKED_CAR, serializeParkedCar(settings.parkedCarLocation))
            .putInt(KEY_QUICK_TOOLS_VERSION, CURRENT_QUICK_TOOLS_VERSION)
            .putString(KEY_CUSTOM_WAYPOINTS, serializeWaypoints(settings.customWaypoints))
            .putFloat(KEY_BARO_QNH, settings.baroSeaLevelQnhHpa)
            .putBoolean(KEY_SHOW_BARO_TELEMETRY, settings.showBaroInTelemetry)
            .putString(KEY_ACTIVE_PROFILE, settings.activeProfile?.name ?: "")
            .putString(KEY_ACTIVE_CUSTOM_PROFILE, settings.activeCustomProfileId ?: "")
            .putString(KEY_CUSTOM_PROFILES, serializeCustomProfiles(settings.customProfiles))
            .putString(KEY_FIELD_LOG, serializeFieldLog(settings.fieldLogEntries))
            .putBoolean(KEY_PROXIMITY_ALERT_ENABLED, settings.proximityAlertEnabled)
            .putInt(KEY_PROXIMITY_ALERT_RADIUS, settings.proximityAlertRadiusMeters)
            .putBoolean(KEY_SHOW_AIM_LOUPE, settings.showAimLoupe)
            .putString(KEY_HORIZON_LABEL_SCALE, settings.horizonLabelScale.name)
            .putBoolean(KEY_SHOW_CELESTIAL_EQUATOR, settings.showCelestialEquator)
            .putBoolean(KEY_SHOW_HORIZON_DISTANCE, settings.showHorizonDistance)
            .putBoolean(KEY_CONCENTRIC_CORNERS, settings.concentricCornersEnabled)
            .putBoolean(KEY_SPRING_MOTION, settings.expressiveSpringMotion)
            .putBoolean(KEY_TABULAR_NUMBERS, settings.tabularNumbersEnabled)
            .putBoolean(KEY_ADAPTIVE_EDGE_SCRIM, settings.adaptiveEdgeScrim)
            .putBoolean(KEY_PROGRESSIVE_DISCLOSURE, settings.progressiveDisclosureMode)
            .putBoolean(KEY_EDGE_TO_EDGE_THUMB, settings.edgeToEdgeThumbZone)
            .putBoolean(KEY_MICRO_HAPTICS, settings.microHapticsEnabled)
            .putString(KEY_DOCK_STYLE, settings.dockStyle.name)
            .putString(KEY_BOTTOM_BAR_STYLE, settings.bottomBarStyle.name)
            .putBoolean(KEY_HAPTIC_STEERING, settings.hapticSteeringEnabled)
            .putBoolean(KEY_AUTO_NIGHT_LUX, settings.autoNightVisionLuxEnabled)
            .putBoolean(KEY_SHOW_LUX_BADGE, settings.showLuxBadge)
            .putFloat(KEY_LUX_NIGHT_THRESHOLD, settings.luxNightThreshold)
            .putString(KEY_GHOST_REFS, serializeGhostRefs(settings.ghostReferences))
            .putString(KEY_DOODLE_TOOLBAR_STYLE, settings.doodleToolbarStyle.name)
            .putLong(KEY_DOODLE_COLOR, settings.doodleColorArgb)
            .putFloat(KEY_DOODLE_STROKE_DP, settings.doodleStrokeWidthDp)
            .putBoolean(KEY_DOODLE_WORLD_LOCKED, settings.doodleWorldLocked)
            .apply()
    }

    private fun deserializeQuickTools(raw: String?, storedVersion: Int): Set<QuickTool> {
        if (raw == null) return QuickTool.entries.toSet()
        val parsed = if (raw.isBlank()) {
            mutableSetOf()
        } else {
            raw.split(",")
                .mapNotNull { name -> runCatching { QuickTool.valueOf(name.trim()) }.getOrNull() }
                .toMutableSet()
        }
        if (storedVersion < 2) {
            parsed.add(QuickTool.HIGH_CONTRAST)
            parsed.add(QuickTool.COURSE_LOCK)
            parsed.add(QuickTool.QR_SHARE)
        }
        if (storedVersion < 3) {
            parsed.add(QuickTool.FREEZE_FRAME)
            parsed.add(QuickTool.QUICK_SEARCH)
            parsed.add(QuickTool.MAP_PICKER)
            parsed.add(QuickTool.QR_SCANNER)
            parsed.add(QuickTool.ROUTE_PLANNER)
            parsed.add(QuickTool.AUDIO_GUIDANCE)
        }
        if (storedVersion < 4) {
            listOf(
                QuickTool.TRIANGULATE,
                QuickTool.COPY_GPS,
                QuickTool.SOS_FLASH,
                QuickTool.TARGET_CYCLE,
                QuickTool.NORTH_TOGGLE,
                QuickTool.HORIZON_LAYERS,
                QuickTool.NIGHT_VISION,
                QuickTool.CITY_LANG,
                QuickTool.HUD_RETICLE,
                QuickTool.CAM_ECO,
                QuickTool.ANGLE_MEASURE,
                QuickTool.CALIBRATE_SENSOR,
                QuickTool.PARK_HOME,
                QuickTool.FLAT_2D,
                QuickTool.TRIP_STATS
            ).forEach { parsed.add(it) }
        }
        if (storedVersion < 5) {
            parsed.add(QuickTool.BALL_STYLE)
        }
        if (storedVersion < 6) {
            parsed.add(QuickTool.BAROMETER)
            parsed.add(QuickTool.PANORAMA_360)
            parsed.add(QuickTool.STADIA_RANGE)
            parsed.add(QuickTool.PROFILES)
        }
        if (storedVersion < 7) {
            parsed.add(QuickTool.RADAR_SCOPE)
            parsed.add(QuickTool.COORDS_HUB)
            parsed.add(QuickTool.TARGETS_BOARD)
            parsed.add(QuickTool.BEZEL_COMPASS)
            parsed.add(QuickTool.ELEV_SPEED_GRAPH)
            parsed.add(QuickTool.PEAKS_SKYLINE)
        }
        if (storedVersion < 8) {
            parsed.add(QuickTool.PROJECTION)
            parsed.add(QuickTool.FIELD_LOG)
            parsed.add(QuickTool.AR_LOUPE)
            parsed.add(QuickTool.PROXIMITY_ALERT)
            parsed.add(QuickTool.CLEAN_HUD)
        }
        if (storedVersion < 9) {
            parsed.add(QuickTool.HAPTIC_STEER)
            parsed.add(QuickTool.GHOST_PHOTO)
            parsed.add(QuickTool.LUX_AUTO_NIGHT)
            parsed.add(QuickTool.P2P_CALC)
        }
        if (storedVersion < CURRENT_QUICK_TOOLS_VERSION) {
            parsed.add(QuickTool.AR_DOODLE)
        }
        return parsed
    }

    private fun deserializePinnedQuickTools(raw: String?, storedVersion: Int): Set<QuickTool> {
        if (raw == null) return QuickTool.defaultPinned
        if (raw.isBlank()) return emptySet()
        val parsed = raw.split(",")
            .mapNotNull { name -> runCatching { QuickTool.valueOf(name.trim()) }.getOrNull() }
            .toCollection(LinkedHashSet())
        if (storedVersion < 5) {
            parsed.add(QuickTool.BALL_STYLE)
        }
        if (storedVersion < 6) {
            parsed.add(QuickTool.PROFILES)
            parsed.add(QuickTool.PANORAMA_360)
        }
        if (storedVersion < 7) {
            parsed.add(QuickTool.RADAR_SCOPE)
        }
        return if (parsed.isEmpty()) QuickTool.defaultPinned else parsed
    }

    private fun serializeParkedCar(city: CityLocation?): String {
        if (city == null) return ""
        return JSONObject().apply {
            put("name", city.name)
            put("lat", city.latitude)
            put("lon", city.longitude)
        }.toString()
    }

    private fun deserializeParkedCar(raw: String?): CityLocation? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            CityLocation(
                name = obj.optString("name", "Parked Car"),
                country = "Parked",
                latitude = obj.getDouble("lat"),
                longitude = obj.getDouble("lon"),
                arabicName = "موقع السيارة"
            )
        }.getOrNull()
    }

    private fun deserializeHiddenCategories(raw: String?): Set<WaypointCategory> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { name -> runCatching { WaypointCategory.valueOf(name.trim()) }.getOrNull() }
            .toSet()
    }

    private fun serializeRouteStops(stops: List<RouteStop>): String {
        val arr = JSONArray()
        for (s in stops) {
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("lat", s.latitude)
                    put("lon", s.longitude)
                    if (s.arabicName.isNotBlank()) put("ar", s.arabicName)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeRouteStops(raw: String?): List<RouteStop> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        RouteStop(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            arabicName = obj.optString("ar", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeCities(cities: List<CityLocation>): String {
        val arr = JSONArray()
        for (c in cities) {
            arr.put(
                JSONObject().apply {
                    put("name", c.name)
                    put("country", c.country)
                    put("lat", c.latitude)
                    put("lon", c.longitude)
                    c.elevationMeters?.let { put("elev", it) }
                    put("peak", c.isPeak)
                    if (c.arabicName.isNotBlank()) put("ar", c.arabicName)
                    put("cat", c.category.name)
                    if (c.localizedNames.isNotEmpty()) {
                        val locObj = JSONObject()
                        c.localizedNames.forEach { (k, v) -> locObj.put(k, v) }
                        put("loc", locObj)
                    }
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeCities(raw: String?): List<CityLocation> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val isPeak = obj.optBoolean("peak", false)
                    val cat = runCatching {
                        PlaceCategory.valueOf(obj.optString("cat", if (isPeak) PlaceCategory.PEAK.name else PlaceCategory.CITY.name))
                    }.getOrDefault(if (isPeak) PlaceCategory.PEAK else PlaceCategory.CITY)
                    val locMap = buildMap<String, String> {
                        val locObj = obj.optJSONObject("loc")
                        if (locObj != null) {
                            val keys = locObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = locObj.optString(k, "")
                                if (v.isNotBlank()) put(k, v)
                            }
                        }
                    }
                    add(
                        CityLocation(
                            name = obj.getString("name"),
                            country = obj.optString("country", ""),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            elevationMeters = if (obj.has("elev")) obj.getInt("elev") else null,
                            isPeak = isPeak,
                            arabicName = obj.optString("ar", ""),
                            category = cat,
                            localizedNames = locMap
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeWaypoints(waypoints: List<CustomWaypoint>): String {
        val arr = JSONArray()
        for (wp in waypoints) {
            arr.put(
                JSONObject().apply {
                    put("id", wp.id)
                    put("name", wp.name)
                    put("lat", wp.latitude)
                    put("lon", wp.longitude)
                    put("alt", wp.altitudeMeters)
                    put("cat", wp.category.name)
                    wp.photoPath?.takeIf { it.isNotBlank() }?.let { put("photo", it) }
                    wp.audioPath?.takeIf { it.isNotBlank() }?.let { put("audio", it) }
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeWaypoints(raw: String?): List<CustomWaypoint> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cat = runCatching {
                        WaypointCategory.valueOf(obj.optString("cat", WaypointCategory.GENERAL.name))
                    }.getOrDefault(WaypointCategory.GENERAL)
                    add(
                        CustomWaypoint(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            altitudeMeters = obj.optDouble("alt", 0.0),
                            category = cat,
                            photoPath = obj.optString("photo", "").takeIf { it.isNotBlank() },
                            audioPath = obj.optString("audio", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeCustomProfiles(profiles: List<com.arballcompass.model.CustomProfile>): String {
        val arr = JSONArray()
        for (p in profiles) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("ui", p.uiVisualMode.name)
                    put("hc", p.highContrastMode)
                    put("layout", p.sphereLayout.name)
                    put("theme", p.sphereTheme.name)
                    put("coord", p.coordinateFormat.name)
                    put("cities", p.showHorizonCities)
                    put("peaks", p.showMountainPeaks)
                    put("lm", p.showLandmarks)
                    put("air", p.showAirports)
                    put("water", p.showRiversAndLakes)
                    put("nat", p.showForestsAndNature)
                    put("sun", p.showSunMoonPath)
                    put("stars", p.showStarsOverlay)
                    put("tape", p.showAviationTape)
                    put("clino", p.showClinometer)
                    put("radar", p.showMiniRadar)
                    put("baro", p.showBaroInTelemetry)
                    put("range", p.horizonRangeKm.toDouble())
                    put("lbl", p.horizonLabelScale.name)
                    put("eq", p.showCelestialEquator)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeCustomProfiles(raw: String?): List<com.arballcompass.model.CustomProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        com.arballcompass.model.CustomProfile(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            uiVisualMode = runCatching { UiVisualMode.valueOf(o.optString("ui")) }.getOrDefault(UiVisualMode.LIGHT_WHITE),
                            highContrastMode = o.optBoolean("hc", false),
                            sphereLayout = runCatching { SphereLayout.valueOf(o.optString("layout")) }.getOrDefault(SphereLayout.CLASSIC_WIREFRAME),
                            sphereTheme = runCatching { SphereTheme.valueOf(o.optString("theme")) }.getOrDefault(SphereTheme.CYBER_CYAN),
                            coordinateFormat = runCatching { CoordinateFormat.valueOf(o.optString("coord")) }.getOrDefault(CoordinateFormat.DECIMAL),
                            showHorizonCities = o.optBoolean("cities", true),
                            showMountainPeaks = o.optBoolean("peaks", true),
                            showLandmarks = o.optBoolean("lm", true),
                            showAirports = o.optBoolean("air", true),
                            showRiversAndLakes = o.optBoolean("water", true),
                            showForestsAndNature = o.optBoolean("nat", true),
                            showSunMoonPath = o.optBoolean("sun", true),
                            showStarsOverlay = o.optBoolean("stars", true),
                            showAviationTape = o.optBoolean("tape", false),
                            showClinometer = o.optBoolean("clino", false),
                            showMiniRadar = o.optBoolean("radar", true),
                            showBaroInTelemetry = o.optBoolean("baro", true),
                            horizonRangeKm = o.optDouble("range", 600.0).toFloat().coerceIn(50f, 20000f),
                            horizonLabelScale = runCatching { com.arballcompass.model.HorizonLabelScale.valueOf(o.optString("lbl")) }
                                .getOrDefault(com.arballcompass.model.HorizonLabelScale.MEDIUM),
                            showCelestialEquator = o.optBoolean("eq", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeFieldLog(entries: List<com.arballcompass.model.FieldLogEntry>): String {
        val arr = JSONArray()
        for (e in entries.takeLast(500)) {
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("ts", e.timestampMs)
                    put("title", e.title)
                    put("note", e.note)
                    put("lat", e.latitude)
                    put("lon", e.longitude)
                    put("alt", e.altitudeMeters)
                    put("hdg", e.headingDeg.toDouble())
                    put("pitch", e.pitchDeg.toDouble())
                    put("roll", e.rollDeg.toDouble())
                    e.pressureHpa?.let { put("p", it.toDouble()) }
                    e.photoPath?.takeIf { it.isNotBlank() }?.let { put("photo", it) }
                    e.audioPath?.takeIf { it.isNotBlank() }?.let { put("audio", it) }
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeFieldLog(raw: String?): List<com.arballcompass.model.FieldLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        com.arballcompass.model.FieldLogEntry(
                            id = o.getString("id"),
                            timestampMs = o.getLong("ts"),
                            title = o.getString("title"),
                            note = o.optString("note", ""),
                            latitude = o.getDouble("lat"),
                            longitude = o.getDouble("lon"),
                            altitudeMeters = o.optDouble("alt", 0.0),
                            headingDeg = o.optDouble("hdg", 0.0).toFloat(),
                            pitchDeg = o.optDouble("pitch", 0.0).toFloat(),
                            rollDeg = o.optDouble("roll", 0.0).toFloat(),
                            pressureHpa = if (o.has("p")) o.optDouble("p").toFloat() else null,
                            photoPath = o.optString("photo", "").takeIf { it.isNotBlank() },
                            audioPath = o.optString("audio", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeGhostRefs(refs: List<com.arballcompass.model.GhostReference>): String {
        val arr = JSONArray()
        for (g in refs.takeLast(40)) {
            arr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("path", g.filePath)
                    put("az", g.azimuthDeg.toDouble())
                    put("pitch", g.pitchDeg.toDouble())
                    put("zoom", g.zoomRatio.toDouble())
                    put("lat", g.latitude)
                    put("lon", g.longitude)
                    put("ts", g.timestampMs)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeGhostRefs(raw: String?): List<com.arballcompass.model.GhostReference> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("path", "")
                    if (path.isNotBlank()) {
                        add(
                            com.arballcompass.model.GhostReference(
                                id = o.getString("id"),
                                name = o.optString("name", "Ghost"),
                                filePath = path,
                                azimuthDeg = o.optDouble("az", 0.0).toFloat(),
                                pitchDeg = o.optDouble("pitch", 0.0).toFloat(),
                                zoomRatio = o.optDouble("zoom", 1.0).toFloat().coerceIn(1f, 10f),
                                latitude = o.optDouble("lat", 0.0),
                                longitude = o.optDouble("lon", 0.0),
                                timestampMs = o.optLong("ts", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val PREFS_NAME = "ar_ball_compass_settings"
        const val CURRENT_QUICK_TOOLS_VERSION = 10
        const val KEY_NORTH_MODE = "north_mode"
        const val KEY_VISUAL_MODE = "ui_visual_mode"
        const val KEY_HIGH_CONTRAST = "high_contrast_mode"
        const val KEY_AVIATION_TAPE = "show_aviation_tape"
        const val KEY_RETICLE_STYLE = "reticle_style"
        const val KEY_PRO_PHOTO_STAMP = "pro_photo_geo_stamp"
        const val KEY_SPEED_ETA = "show_speed_eta"
        const val KEY_ROUTE_ARRIVAL_RADIUS = "route_arrival_radius_m"
        const val KEY_AUDIO_GUIDANCE = "audio_guidance_mode"
        const val KEY_HIDDEN_WP_CATS = "hidden_waypoint_categories"
        const val KEY_ROUTE_STOPS = "route_stops"
        const val KEY_ROUTE_STOP_INDEX = "active_route_stop_index"
        const val KEY_APP_LANG = "app_language"
        const val KEY_CITY_LANG = "city_name_language"
        const val KEY_AR_CAMERA = "ar_camera_enabled"
        const val KEY_ECO_30FPS = "eco_mode_30fps"
        const val KEY_FLAT_COMPASS_AUTO = "flat_compass_auto_switch"
        const val KEY_GRID_OPACITY = "grid_opacity"
        const val KEY_PATH_THICKNESS = "path_thickness"
        const val KEY_ELEVATION_RINGS = "show_elevation_rings"
        const val KEY_DEGREE_LABELS = "show_degree_labels"
        const val KEY_SECONDARY_NORTH = "show_secondary_north"
        const val KEY_FOV_DEGREES = "fov_degrees"
        const val KEY_AUTO_FOV = "auto_match_camera_fov"
        const val KEY_SMOOTHING = "smoothing_factor"
        const val KEY_MANUAL_HEADING_OFFSET = "manual_heading_offset"
        const val KEY_MANUAL_PITCH_OFFSET = "manual_pitch_offset"
        const val KEY_COORD_FORMAT = "coordinate_format"
        const val KEY_ALT_UNIT = "altitude_unit"
        const val KEY_DIST_UNIT = "distance_unit"
        const val KEY_ANGLE_UNIT = "angle_unit"
        const val KEY_THEME = "sphere_theme"
        const val KEY_SPHERE_LAYOUT = "sphere_layout"
        const val KEY_SHOW_HORIZON_CITIES = "show_horizon_cities"
        const val KEY_SHOW_PEAKS = "show_mountain_peaks"
        const val KEY_SHOW_LANDMARKS = "show_landmarks"
        const val KEY_SHOW_AIRPORTS = "show_airports"
        const val KEY_SHOW_RIVERS_LAKES = "show_rivers_and_lakes"
        const val KEY_SHOW_FORESTS_NATURE = "show_forests_and_nature"
        const val KEY_TRUE_PEAK_ELEV = "true_peak_elevation"
        const val KEY_HORIZON_RANGE_KM = "horizon_range_km"
        const val KEY_TRACKED_CITIES = "tracked_cities"
        const val KEY_QIBLA_MODE = "qibla_mode"
        const val KEY_SUN_MOON_PATH = "sun_moon_path"
        const val KEY_STARS_OVERLAY = "stars_overlay"
        const val KEY_MINI_RADAR = "mini_radar"
        const val KEY_OFF_SCREEN_ARROWS = "off_screen_arrows"
        const val KEY_HAPTIC_LOCK = "haptic_lock"
        const val KEY_AUTO_CALIB_PROMPT = "auto_calib_prompt"
        const val KEY_CLINOMETER = "clinometer"
        const val KEY_QUICK_TOOLS = "enabled_quick_tools"
        const val KEY_PINNED_QUICK_TOOLS = "pinned_quick_tools"
        const val KEY_COMPACT_DOCK = "compact_dock_with_more"
        const val KEY_PARKED_CAR = "parked_car_location"
        const val KEY_QUICK_TOOLS_VERSION = "enabled_quick_tools_version"
        const val KEY_CUSTOM_WAYPOINTS = "custom_waypoints"
        const val KEY_BARO_QNH = "baro_sea_level_qnh_hpa"
        const val KEY_SHOW_BARO_TELEMETRY = "show_baro_in_telemetry"
        const val KEY_ACTIVE_PROFILE = "active_compass_profile"
        const val KEY_ACTIVE_CUSTOM_PROFILE = "active_custom_profile_id"
        const val KEY_CUSTOM_PROFILES = "custom_smart_profiles"
        const val KEY_FIELD_LOG = "field_log_entries"
        const val KEY_PROXIMITY_ALERT_ENABLED = "proximity_alert_enabled"
        const val KEY_PROXIMITY_ALERT_RADIUS = "proximity_alert_radius_m"
        const val KEY_SHOW_AIM_LOUPE = "show_aim_loupe"
        const val KEY_HORIZON_LABEL_SCALE = "horizon_label_scale"
        const val KEY_SHOW_CELESTIAL_EQUATOR = "show_celestial_equator"
        const val KEY_SHOW_HORIZON_DISTANCE = "show_horizon_distance"
        const val KEY_CONCENTRIC_CORNERS = "m3_concentric_corners"
        const val KEY_SPRING_MOTION = "m3_spring_motion"
        const val KEY_TABULAR_NUMBERS = "m3_tabular_numbers"
        const val KEY_ADAPTIVE_EDGE_SCRIM = "m3_adaptive_edge_scrim"
        const val KEY_PROGRESSIVE_DISCLOSURE = "m3_progressive_disclosure"
        const val KEY_EDGE_TO_EDGE_THUMB = "m3_edge_to_edge_thumb"
        const val KEY_MICRO_HAPTICS = "m3_micro_haptics"
        const val KEY_DOCK_STYLE = "quick_dock_style"
        const val KEY_BOTTOM_BAR_STYLE = "bottom_bar_style"
        const val KEY_HAPTIC_STEERING = "haptic_steering_enabled"
        const val KEY_AUTO_NIGHT_LUX = "auto_night_vision_lux"
        const val KEY_SHOW_LUX_BADGE = "show_lux_badge"
        const val KEY_LUX_NIGHT_THRESHOLD = "lux_night_threshold"
        const val KEY_GHOST_REFS = "ghost_photo_references"
        const val KEY_DOODLE_TOOLBAR_STYLE = "ar_doodle_toolbar_style"
        const val KEY_DOODLE_COLOR = "ar_doodle_color_argb"
        const val KEY_DOODLE_STROKE_DP = "ar_doodle_stroke_dp"
        const val KEY_DOODLE_WORLD_LOCKED = "ar_doodle_world_locked"
    }
}
