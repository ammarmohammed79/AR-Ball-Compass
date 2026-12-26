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
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CompassSettings {
        return CompassSettings(
            northMode = runCatching {
                NorthMode.valueOf(prefs.getString(KEY_NORTH_MODE, NorthMode.TRUE_NORTH.name)!!)
            }.getOrDefault(NorthMode.TRUE_NORTH),
            uiVisualMode = runCatching {
                UiVisualMode.valueOf(prefs.getString(KEY_VISUAL_MODE, UiVisualMode.LIGHT_WHITE.name)!!)
            }.getOrDefault(UiVisualMode.LIGHT_WHITE),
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
            showHorizonCities = prefs.getBoolean(KEY_SHOW_HORIZON_CITIES, true),
            showMountainPeaks = prefs.getBoolean(KEY_SHOW_PEAKS, true),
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
            customWaypoints = deserializeWaypoints(prefs.getString(KEY_CUSTOM_WAYPOINTS, "[]"))
        )
    }

    fun save(settings: CompassSettings) {
        prefs.edit()
            .putString(KEY_NORTH_MODE, settings.northMode.name)
            .putString(KEY_VISUAL_MODE, settings.uiVisualMode.name)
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
            .putString(KEY_COORD_FORMAT, settings.coordinateFormat.name)
            .putString(KEY_ALT_UNIT, settings.altitudeUnit.name)
            .putString(KEY_DIST_UNIT, settings.distanceUnit.name)
            .putString(KEY_ANGLE_UNIT, settings.angleUnit.name)
            .putString(KEY_THEME, settings.sphereTheme.name)
            .putBoolean(KEY_SHOW_HORIZON_CITIES, settings.showHorizonCities)
            .putBoolean(KEY_SHOW_PEAKS, settings.showMountainPeaks)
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
            .putString(KEY_CUSTOM_WAYPOINTS, serializeWaypoints(settings.customWaypoints))
            .apply()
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
                    add(
                        CityLocation(
                            name = obj.getString("name"),
                            country = obj.optString("country", ""),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            elevationMeters = if (obj.has("elev")) obj.getInt("elev") else null,
                            isPeak = obj.optBoolean("peak", false),
                            arabicName = obj.optString("ar", "")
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
                    add(
                        CustomWaypoint(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            altitudeMeters = obj.optDouble("alt", 0.0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val PREFS_NAME = "ar_ball_compass_settings"
        const val KEY_NORTH_MODE = "north_mode"
        const val KEY_VISUAL_MODE = "ui_visual_mode"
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
        const val KEY_COORD_FORMAT = "coordinate_format"
        const val KEY_ALT_UNIT = "altitude_unit"
        const val KEY_DIST_UNIT = "distance_unit"
        const val KEY_ANGLE_UNIT = "angle_unit"
        const val KEY_THEME = "sphere_theme"
        const val KEY_SHOW_HORIZON_CITIES = "show_horizon_cities"
        const val KEY_SHOW_PEAKS = "show_mountain_peaks"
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
        const val KEY_CUSTOM_WAYPOINTS = "custom_waypoints"
    }
}
