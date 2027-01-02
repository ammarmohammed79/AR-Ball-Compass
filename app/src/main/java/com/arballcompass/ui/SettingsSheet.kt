package com.arballcompass.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.BuildConfig
import com.arballcompass.data.AppUpdateChecker
import com.arballcompass.data.UpdateCheckResult
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.OnlinePlaceSearch
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.NorthMode
import com.arballcompass.model.PathThickness
import com.arballcompass.model.ReticleStyle
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceContainer
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.LocalM3ExpressiveConfig
import com.arballcompass.ui.theme.M3Grid
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedContainer
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.rememberExpressiveMorphRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Full-featured Settings bottom sheet supporting Light/White, High Contrast & Night-Vision Red modes,
 * English & Arabic city names, online global place search (OpenStreetMap), Aviation HUD Tape & Reticles,
 * Sun/Moon Optical Calibration, Pro Photo Geo-Stamp, Quick Dock customization, and all AR Sphere parameters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: CompassSettings,
    location: LocationInfo,
    horizonCitiesInRangeCount: Int,
    detectedCameraFovDeg: Float?,
    onSettingsChanged: (CompassSettings) -> Unit,
    onOpenSaveWaypoint: () -> Unit,
    onOpenSunMoonAlignment: () -> Unit,
    onOpenRoutePlanner: () -> Unit = {},
    onOpenMapPicker: () -> Unit = {},
    onExportGpx: () -> Unit,
    onExportKml: () -> Unit = {},
    onImportGpxKml: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    recordingTargetId: String? = null,
    playingAudioPath: String? = null,
    onAttachPhotoToWaypoint: (String) -> Unit = {},
    onViewPhoto: (String) -> Unit = {},
    onToggleRecordAudioForWaypoint: (String) -> Unit = {},
    onTogglePlayAudio: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val nightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED
    val appLang = settings.appLanguage

    val sheetBg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val cardSoft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val dividerColor = if (nightRed) NightRedBorder else Color(0xFFE2E8F0)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary

    var settingsSearchQuery by remember { mutableStateOf("") }
    var activeSectionFilter by remember { mutableStateOf("all") }
    var showCreateCustomProfile by remember { mutableStateOf(false) }
    var newCustomProfileName by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
    var isResolvingCity by remember { mutableStateOf(false) }
    var cityError by remember { mutableStateOf<String?>(null) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineResults by remember { mutableStateOf<List<OnlinePlaceSearch.OnlinePlaceResult>>(emptyList()) }
    var onlineSearchError by remember { mutableStateOf<String?>(null) }
    var showAppLangPicker by remember { mutableStateOf(false) }
    var showCityLangPicker by remember { mutableStateOf(false) }

    fun matchesSection(id: String, keywords: String): Boolean {
        val q = settingsSearchQuery.trim().lowercase(Locale.ROOT)
        if (q.isNotEmpty()) {
            return keywords.contains(q)
        }
        return activeSectionFilter == "all" || activeSectionFilter == id
    }

    val offlineSuggestions = remember(cityQuery, settings.trackedCities) {
        val trackedNames = settings.trackedCities.map { it.name.lowercase(Locale.US) }.toSet()
        val lastToken = cityQuery.substringAfterLast(",").trim()
        WorldCitiesDatabase.searchOffline(lastToken, limit = 6)
            .filter { it.name.lowercase(Locale.US) !in trackedNames }
    }

    fun searchOnlinePlaces() {
        val q = cityQuery.trim()
        if (q.length < 2 || isSearchingOnline) return
        isSearchingOnline = true
        onlineSearchError = null
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                OnlinePlaceSearch.searchOnline(
                    query = q,
                    preferredLanguage = settings.cityNameLanguage,
                    limit = 6
                )
            }
            res.onSuccess { list ->
                onlineResults = list
                if (list.isEmpty()) {
                    onlineSearchError = AppStrings.pick(appLang, "No online results found for \"$q\"", "لم يتم العثور على نتائج أونلاين لـ \"$q\"")
                }
            }.onFailure {
                onlineResults = emptyList()
                onlineSearchError = AppStrings.pick(appLang, "Online search unavailable — check internet connection", "تعذّر البحث أونلاين — تحقق من الاتصال بالإنترنت")
            }
            isSearchingOnline = false
        }
    }

    fun addCitiesFromInput() {
        val raw = cityQuery.trim()
        if (raw.isEmpty() || isResolvingCity) return
        val tokens = raw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return

        isResolvingCity = true
        cityError = null
        scope.launch {
            val resolvedList = withContext(Dispatchers.IO) {
                tokens.map { token -> token to WorldCitiesDatabase.resolveCity(context, token) }
            }
            val found = resolvedList.mapNotNull { it.second }
            val notFound = resolvedList.filter { it.second == null }.map { it.first }

            if (found.isNotEmpty()) {
                val existingNames = settings.trackedCities.map { it.name.lowercase(Locale.US) }.toMutableSet()
                val merged = settings.trackedCities.toMutableList()
                for (city in found) {
                    if (existingNames.add(city.name.lowercase(Locale.US))) {
                        merged.add(city)
                    }
                }
                onSettingsChanged(settings.copy(trackedCities = merged))
                cityQuery = ""
                onlineResults = emptyList()
            }
            cityError = if (notFound.isNotEmpty()) "Could not find: ${notFound.joinToString(", ")}" else null
            isResolvingCity = false
        }
    }

    fun addCityDirect(city: CityLocation) {
        val exists = settings.trackedCities.any { it.name.equals(city.name, ignoreCase = true) }
        if (!exists) {
            onSettingsChanged(settings.copy(trackedCities = settings.trackedCities + city))
        }
        cityQuery = ""
        cityError = null
        onlineResults = emptyList()
    }

    fun saveOnlinePlaceAsWaypoint(place: OnlinePlaceSearch.OnlinePlaceResult) {
        val wp = CustomWaypoint(
            id = UUID.randomUUID().toString(),
            name = place.name,
            latitude = place.latitude,
            longitude = place.longitude
        )
        onSettingsChanged(settings.copy(customWaypoints = settings.customWaypoints + wp))
        onlineResults = emptyList()
        cityQuery = ""
    }

    val m3 = LocalM3ExpressiveConfig.current
    val hostView = LocalView.current
    val surfaceContainer = if (nightRed) NightRedContainer else LightSurfaceContainer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = M3Grid.SheetCorner28, topEnd = M3Grid.SheetCorner28),
        containerColor = sheetBg,
        contentColor = ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = M3Grid.Space16)
                .padding(bottom = M3Grid.Space32),
            verticalArrangement = Arrangement.spacedBy(M3Grid.Space16)
        ) {
            // Header (auto-synced with BuildConfig.VERSION_NAME on every release)
            val headerVer = BuildConfig.VERSION_NAME
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(
                            appLang,
                            "Compass Settings • v$headerVer",
                            "إعدادات البوصلة • v$headerVer"
                        ),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = ink
                    )
                    Text(
                        text = AppStrings.pick(
                            appLang,
                            "Material 3 Expressive • 30 languages • AR & Pro tools",
                            "Material 3 Expressive • 30 لغة • أدوات الواقع المعزز"
                        ),
                        fontSize = 12.sp,
                        color = inkSub
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(surfaceContainer)
                        .clickable {
                            m3.performTapHaptic(hostView)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Settings", tint = ink, modifier = Modifier.size(20.dp))
                }
            }

            // #6 Instant Settings Search & Quick-Jump Section Chips (M3 Expressive Pill Bar)
            OutlinedTextField(
                value = settingsSearchQuery,
                onValueChange = { settingsSearchQuery = it },
                placeholder = {
                    Text(
                        AppStrings.pick(appLang, "Search settings (e.g. Design, KML, Loupe, Dock)...", "ابحث في الإعدادات (مثل: تصميم، عدسة، شريط، KML)..."),
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = inkSub, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (settingsSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { settingsSearchQuery = "" }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = inkSub, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(M3Grid.PillCorner),
                modifier = Modifier.fillMaxWidth()
            )

            val quickJumpTabs = listOf(
                "all" to AppStrings.pick(appLang, "All", "الكل"),
                "design" to AppStrings.pick(appLang, "Design", "التصميم"),
                "horizon" to AppStrings.pick(appLang, "Horizon", "الأفق"),
                "waypoints" to AppStrings.pick(appLang, "Pins & GPX", "النقاط وGPX"),
                "layers" to AppStrings.pick(appLang, "AR & Alerts", "الطبقات والتنبيه"),
                "sphere" to AppStrings.pick(appLang, "Sphere & Cam", "الكرة والكاميرا"),
                "dock" to AppStrings.pick(appLang, "Quick Dock", "الشريط السريع"),
                "backup" to AppStrings.pick(appLang, "Units & Backup", "الوحدات والنسخ")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8)
            ) {
                quickJumpTabs.forEach { (tabId, tabLabel) ->
                    val sel = activeSectionFilter == tabId && settingsSearchQuery.isBlank()
                    val chipRadius = rememberExpressiveMorphRadius(
                        active = sel,
                        inactiveDp = 24.dp,
                        activeDp = if (m3.concentricCorners) 14.dp else 12.dp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(chipRadius))
                            .background(if (sel) accent else surfaceContainer)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                settingsSearchQuery = ""
                                activeSectionFilter = tabId
                            }
                            .padding(horizontal = 14.dp, vertical = M3Grid.Space8)
                    ) {
                        Text(
                            tabLabel,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else ink,
                            fontSize = 12.sp,
                            fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    }
                }
            }

            // #8 & #5 One-Tap Smart Profiles Strip (Off + 4 Built-in + Custom User Profiles)
            if (matchesSection("all", "smart profile preset off custom mode بروفيل اوضاع جاهزة مخصص")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader(AppStrings.pick(appLang, "SMART PROFILES", "الأوضاع الذكية الجاهزة"), accent)
                TextButton(onClick = { showCreateCustomProfile = !showCreateCustomProfile }) {
                    Text(
                        AppStrings.pick(appLang, "+ Save Current", "+ حفظ كـ بروفيل"),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showCreateCustomProfile) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCustomProfileName,
                        onValueChange = { newCustomProfileName = it },
                        placeholder = { Text(AppStrings.pick(appLang, "Custom profile name...", "اسم البروفيل المخصص..."), fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(M3Grid.SquircleCorner16),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newCustomProfileName.isNotBlank()) {
                                m3.performTapHaptic(hostView, strong = true)
                                val cp = com.arballcompass.geo.V200ProMath.captureCustomProfile(newCustomProfileName.trim(), settings)
                                onSettingsChanged(
                                    settings.copy(
                                        activeProfile = null,
                                        activeCustomProfileId = cp.id,
                                        customProfiles = settings.customProfiles + cp
                                    )
                                )
                                newCustomProfileName = ""
                                showCreateCustomProfile = false
                            }
                        },
                        enabled = newCustomProfileName.isNotBlank(),
                        shape = RoundedCornerShape(M3Grid.SquircleCorner16)
                    ) {
                        Text(AppStrings.pick(appLang, "Save", "حفظ"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val profileItems: List<com.arballcompass.model.CompassProfile?> =
                listOf(null) + com.arballcompass.model.CompassProfile.entries
            val stripOuter = if (m3.concentricCorners) 24.dp else 16.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(stripOuter))
                    .background(cardSoft)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                profileItems.forEach { profile ->
                    val sel = settings.activeProfile == profile && settings.activeCustomProfileId == null
                    val pillR = rememberExpressiveMorphRadius(
                        active = sel,
                        inactiveDp = 20.dp,
                        activeDp = m3.innerRadius(stripOuter, 6.dp, minInner = 12.dp)
                    )
                    val label = if (profile == null) {
                        AppStrings.pick(appLang, "Off", "إيقاف")
                    } else {
                        AppStrings.pick(appLang, profile.displayName.substringBefore(" /"), profile.arabicName.substringBefore(" "))
                    }
                    Box(
                        modifier = Modifier
                            .weight(if (profile == null) 0.78f else 1f)
                            .clip(RoundedCornerShape(pillR))
                            .background(if (sel) accent else Color.Transparent)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                val next = if (profile == null) {
                                    com.arballcompass.geo.V180ProMath.clearProfile(settings)
                                } else {
                                    com.arballcompass.geo.V180ProMath.applyProfile(settings, profile)
                                }
                                onSettingsChanged(next)
                            }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else inkSub,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (settings.customProfiles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    settings.customProfiles.forEach { cp ->
                        val sel = settings.activeCustomProfileId == cp.id
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent.copy(alpha = 0.16f) else cardSoft)
                                .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else dividerColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSettingsChanged(com.arballcompass.geo.V200ProMath.applyCustomProfile(settings, cp))
                                }
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(cp.name, color = if (sel) ink else inkSub, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold)
                            IconButton(
                                onClick = {
                                    onSettingsChanged(
                                        settings.copy(
                                            activeCustomProfileId = if (settings.activeCustomProfileId == cp.id) null else settings.activeCustomProfileId,
                                            customProfiles = settings.customProfiles.filterNot { it.id == cp.id }
                                        )
                                    )
                                },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete", tint = inkSub, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)
            }

            // Quick Dock Design Style Selector (10 Styles: D1–D10) — visible in All, Design, and Quick Dock tabs
            if (matchesSection("design", "quick dock style d1 d2 d3 d4 d5 d6 d7 d8 d9 d10 split island frosted glass bento dark tactical frameless elevated tray تصميم شريط ادوات") ||
                (settingsSearchQuery.isBlank() && activeSectionFilter == "dock")
            ) {
                QuickDockDesignStyleSection(
                    settings = settings,
                    appLang = appLang,
                    accent = accent,
                    ink = ink,
                    surfaceContainer = surfaceContainer,
                    dividerColor = dividerColor,
                    onSettingsChanged = onSettingsChanged
                )
            }

            // Optional Expressive Design Principles Section
            if (matchesSection("design", "design expressive material 3 concentric corners spring motion tabular numbers tnum scrim progressive disclosure calm edge thumb haptic تصميم زوايا حركة ارقام تباين سماء هادئة ابهام لمس اهتزاز")) {
                ExpressiveDesignOptionsSection(
                    settings = settings,
                    appLang = appLang,
                    accent = accent,
                    ink = ink,
                    inkSub = inkSub,
                    dividerColor = dividerColor,
                    onSettingsChanged = onSettingsChanged
                )
            }

            // SECTION 1: North Reference & SECTION 2: Horizon Cities & Peaks
            if (matchesSection("horizon", "north magnetic true declination horizon city peak landmark airport river lake forest nature range label size language شمال افق مدن قمم انهار بحيرات غابات حجم لغة")) {
            SettingsSectionHeader(AppStrings.pick(appLang, "NORTH REFERENCE", "مرجع الشمال"), inkSub)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NorthModeCard(
                    mode = NorthMode.TRUE_NORTH,
                    subtitle = AppStrings.pick(appLang, "Geographic pole via GPS", "الشمال الجغرافي عبر GPS"),
                    selected = settings.northMode == NorthMode.TRUE_NORTH,
                    accentColor = if (nightRed) NightRedInk else Color(0xFF059669),
                    cardSoft = cardSoft,
                    borderDefault = dividerColor,
                    ink = ink,
                    inkSub = inkSub,
                    onClick = { onSettingsChanged(settings.copy(northMode = NorthMode.TRUE_NORTH)) },
                    modifier = Modifier.weight(1f)
                )
                NorthModeCard(
                    mode = NorthMode.MAGNETIC_NORTH,
                    subtitle = AppStrings.pick(appLang, "Raw Earth magnetic field", "المجال المغناطيسي للأرض"),
                    selected = settings.northMode == NorthMode.MAGNETIC_NORTH,
                    accentColor = if (nightRed) NightRedInk else Color(0xFFD97706),
                    cardSoft = cardSoft,
                    borderDefault = dividerColor,
                    ink = ink,
                    inkSub = inkSub,
                    onClick = { onSettingsChanged(settings.copy(northMode = NorthMode.MAGNETIC_NORTH)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardSoft)
                    .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    AppStrings.pick(appLang, "Local Magnetic Declination", "الانحراف المغناطيسي المحلي"),
                    color = inkSub,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (location.hasFix) OrientationMath.formatDeclination(location.declinationDegrees) else "Waiting for GPS",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 2: Horizon Cities & Mountain Peaks + 30-Language Place Names Picker
            SettingsSectionHeader(AppStrings.pick(appLang, "HORIZON CITIES & PEAKS", "مدن الأفق والقمم الجبلية"), inkSub)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardSoft)
                    .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                    .clickable { showCityLangPicker = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(appLang, "City & Place Names Language (30)", "لغة أسماء المدن والمناطق (30 لغة)"),
                        color = ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${settings.cityNameLanguage.nativeLabel} • ${settings.cityNameLanguage.displayName}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = settings.cityNameLanguage.isoCode.uppercase(Locale.US),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Horizon Cities", "إظهار مدن الأفق"),
                subtitle = AppStrings.pick(appLang, "Smart anti-overlap labels with live distance", "عرض المدن القريبة بدون تداخل مع المسافة"),
                checked = settings.showHorizonCities,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showHorizonCities = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Mountain Peaks", "إظهار القمم الجبلية"),
                subtitle = AppStrings.pick(appLang, "Display regional & world summits with elevation", "عرض القمم الجبلية وارتفاعاتها على الأفق"),
                checked = settings.showMountainPeaks,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showMountainPeaks = it)) }
            )

            if (settings.showMountainPeaks) {
                SettingsToggleRow(
                    title = AppStrings.pick(appLang, "True 3D Peak Elevation Angle", "زاوية الارتفاع الحقيقية للقمم"),
                    subtitle = AppStrings.pick(appLang, "Place high peaks at their real vertical angle above horizon", "وضع القمم العالية بارتفاعها الفعلي فوق خط الأفق"),
                    checked = settings.truePeakElevation,
                    ink = ink,
                    inkSub = inkSub,
                    onCheckedChange = { onSettingsChanged(settings.copy(truePeakElevation = it)) }
                )
            }

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Historical Landmarks", "إظهار المعالم التاريخية"),
                subtitle = AppStrings.pick(appLang, "Babylon, Ur, Malwiya, Marshes, Petra, Pyramids & more", "بابل، زقورة أور، الملوية، الأهوار، البتراء، الأهرامات وغيرها"),
                checked = settings.showLandmarks,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showLandmarks = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Major Airports", "إظهار المطارات الدولية"),
                subtitle = AppStrings.pick(appLang, "Baghdad BGW, Najaf NJF, Erbil EBL, Basra BSR & hubs", "مطارات بغداد، النجف، أربيل، البصرة والمطارات الإقليمية"),
                checked = settings.showAirports,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showAirports = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Rivers & Lakes", "إظهار الأنهار والبحيرات"),
                subtitle = AppStrings.pick(appLang, "Tigris, Euphrates, Dukan, Tharthar, Marshes, Nile & world lakes", "دجلة والفرات، الثرثار، دوكان، الأهوار، النيل وبحيرات العالم"),
                checked = settings.showRiversAndLakes,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showRiversAndLakes = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Show Forests & Nature", "إظهار الغابات والطبيعة والشلالات"),
                subtitle = AppStrings.pick(appLang, "Forests, waterfalls, oases, nature reserves & national parks", "الغابات، الشلالات، الواحات، المحميات والمتنزهات الطبيعية"),
                checked = settings.showForestsAndNature,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showForestsAndNature = it)) }
            )

            if (settings.showHorizonCities || settings.showMountainPeaks || settings.showLandmarks || settings.showAirports || settings.showRiversAndLakes || settings.showForestsAndNature) {
                val rangeText = GeoMath.formatDistance(settings.horizonRangeKm.toDouble(), settings.distanceUnit)
                val countSuffix = if (location.hasFix) " • $horizonCitiesInRangeCount shown" else ""

                SettingsSliderRow(
                    title = AppStrings.pick(appLang, "Horizon Distance Range", "مدى مسافة الأفق"),
                    valueLabel = "$rangeText$countSuffix",
                    value = settings.horizonRangeKm.coerceIn(50f, 5000f),
                    valueRange = 50f..5000f,
                    ink = ink,
                    onValueChange = { rawKm ->
                        val snapped = ((rawKm / 50f).roundToInt() * 50f).coerceIn(50f, 5000f)
                        onSettingsChanged(settings.copy(horizonRangeKm = snapped))
                    }
                )

                val presetsKm = listOf(100f, 300f, 600f, 1500f, 3000f, 5000f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetsKm.forEach { preset ->
                        val isSelected = settings.horizonRangeKm.roundToInt() == preset.roundToInt()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) accent.copy(alpha = 0.14f) else cardSoft)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else dividerColor,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { onSettingsChanged(settings.copy(horizonRangeKm = preset)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = GeoMath.formatDistance(preset.toDouble(), settings.distanceUnit),
                                color = if (isSelected) accent else inkSub,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                SegmentedOptionRow(
                    label = AppStrings.pick(appLang, "Horizon Label Size", "حجم بطاقات الأفق"),
                    options = com.arballcompass.model.HorizonLabelScale.entries.map {
                        AppStrings.pick(appLang, it.displayName, it.arabicName)
                    },
                    selectedIndex = com.arballcompass.model.HorizonLabelScale.entries.indexOf(settings.horizonLabelScale),
                    cardSoft = cardSoft,
                    borderDefault = dividerColor,
                    ink = ink,
                    inkSub = inkSub,
                    onSelected = { idx ->
                        onSettingsChanged(
                            settings.copy(horizonLabelScale = com.arballcompass.model.HorizonLabelScale.entries[idx])
                        )
                    }
                )
            }

            HorizontalDivider(color = dividerColor)
            }

            // SECTION 3: Target City Sight Lines & SECTION 4: Saved Waypoints + GPX/KML
            if (matchesSection("waypoints", "target red line search online waypoint pin gpx kml route map export import هدف خط احمر نقاط استيراد تصدير خريطة")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader(AppStrings.pick(appLang, "TARGET CITY SIGHT LINES", "خطوط التوجيه نحو مدن محددة"), inkSub)
                if (settings.trackedCities.size >= 2) {
                    TextButton(onClick = { onSettingsChanged(settings.copy(trackedCities = emptyList())) }) {
                        Text(AppStrings.pick(appLang, "Clear All", "مسح الكل"), color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = AppStrings.pick(
                    appLang,
                    "Type English or Arabic city/peak names (comma-separated) to project straight 3D lines with distance.",
                    "اكتب اسم مدينة أو أكثر بالعربية أو الإنجليزية لرسم خط توجيه مستقيم نحوها مع المسافة."
                ),
                color = inkSub,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it; cityError = null },
                    placeholder = {
                        Text(
                            AppStrings.pick(appLang, "e.g. Baghdad, Makkah, بغداد", "مثال: بغداد، مكة، أربيل"),
                            fontSize = 13.sp,
                            color = InkMuted
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = inkSub, modifier = Modifier.size(18.dp))
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addCitiesFromInput() }),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = { addCitiesFromInput() },
                    enabled = cityQuery.isNotBlank() && !isResolvingCity,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                    modifier = Modifier.height(54.dp)
                ) {
                    if (isResolvingCity) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.Add, contentDescription = "Add City", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.pick(appLang, "Add", "إضافة"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedButton(
                onClick = { searchOnlinePlaces() },
                enabled = cityQuery.trim().length >= 2 && !isSearchingOnline,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSearchingOnline) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(AppStrings.pick(appLang, "Searching worldwide...", "جارٍ البحث عالمياً..."), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        AppStrings.pick(appLang, "Search Online (Any Village, Street or Place)", "بحث عالمي أونلاين (أي قرية أو شارع أو مكان)"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onlineSearchError != null) {
                Text(onlineSearchError!!, color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            if (onlineResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    onlineResults.forEach { result ->
                        val distLabel = if (location.hasFix) {
                            val d = GeoMath.distanceKm(location.latitude, location.longitude, result.latitude, result.longitude)
                            val b = GeoMath.initialBearingDeg(location.latitude, location.longitude, result.latitude, result.longitude)
                            "${GeoMath.formatHeading(b, settings.angleUnit)} • ${GeoMath.formatDistance(d, settings.distanceUnit)}"
                        } else {
                            String.format(Locale.US, "%.4f°, %.4f°", result.latitude, result.longitude)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(cardSoft)
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(result.name, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${result.subtitle}  •  $distLabel",
                                color = inkSub,
                                fontSize = 11.sp,
                                maxLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE11D48))
                                        .clickable { addCityDirect(result.toCityLocation()) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        AppStrings.pick(appLang, "Track Red Line", "تتبع بخط أحمر"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .border(1.dp, accent, RoundedCornerShape(8.dp))
                                        .clickable { saveOnlinePlaceAsWaypoint(result) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        AppStrings.pick(appLang, "Save Pin Offline", "حفظ كنقطة محلية"),
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (offlineSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    offlineSuggestions.forEach { suggestion ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (nightRed) cardSoft else Color(0xFFFFF1F2))
                                .border(1.dp, if (nightRed) NightRedBorder else Color(0xFFFDA4AF), RoundedCornerShape(50))
                                .clickable { addCityDirect(suggestion) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${suggestion.displayName(settings.cityNameLanguage)} (${suggestion.country})",
                                color = ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (cityError != null) {
                Text(cityError!!, color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            if (settings.trackedCities.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.trackedCities.forEach { city ->
                        val summary = if (location.hasFix) {
                            val dist = GeoMath.distanceKm(location.latitude, location.longitude, city.latitude, city.longitude)
                            val bearing = GeoMath.initialBearingDeg(location.latitude, location.longitude, city.latitude, city.longitude)
                            "${GeoMath.formatHeading(bearing, settings.angleUnit)} ${OrientationMath.azimuthToCardinal(bearing)}  •  ${GeoMath.formatDistance(dist, settings.distanceUnit)}"
                        } else {
                            "Waiting for GPS fix"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (nightRed) cardSoft else Color(0xFFFFF1F2))
                                .border(1.dp, if (nightRed) NightRedBorder else Color(0xFFFECDD3), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = city.displayName(settings.cityNameLanguage),
                                        color = ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(summary, color = Color(0xFFBE123C), fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            IconButton(
                                onClick = {
                                    onSettingsChanged(
                                        settings.copy(
                                            trackedCities = settings.trackedCities.filterNot { it.name.equals(city.name, ignoreCase = true) }
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove ${city.name}", tint = inkSub, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 4: Custom Saved Waypoints + GPX / KML Import & Export
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader(AppStrings.pick(appLang, "SAVED WAYPOINTS & GPX", "نقاط المسار وملفات GPX"), inkSub)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSaveWaypoint()
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(AppStrings.pick(appLang, "Pin Spot", "حفظ موقع"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            val canExportGeo = settings.customWaypoints.isNotEmpty() || settings.trackedCities.isNotEmpty() || settings.routeStops.isNotEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onImportGpxKml,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(AppStrings.pick(appLang, "Import", "استيراد"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportGpx,
                    enabled = canExportGeo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("GPX", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportKml,
                    enabled = canExportGeo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("KML", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            if (settings.customWaypoints.isEmpty()) {
                Text(
                    text = AppStrings.pick(
                        appLang,
                        "No waypoints saved yet. Pin a spot, import GPX/KML, or share a Google Maps link to AR Ball Compass.",
                        "لا توجد نقاط محفوظة. يمكنك حفظ موقعك أو استيراد GPX/KML أو مشاركة رابط من خرائط جوجل."
                    ),
                    color = inkSub,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.customWaypoints.forEach { wp ->
                        SavedWaypointMediaCard(
                            wp = wp,
                            settings = settings,
                            location = location,
                            nightRed = nightRed,
                            cardSoft = cardSoft,
                            ink = ink,
                            inkSub = inkSub,
                            appLang = appLang,
                            recordingTargetId = recordingTargetId,
                            playingAudioPath = playingAudioPath,
                            onAttachPhoto = { onAttachPhotoToWaypoint(wp.id) },
                            onViewPhoto = onViewPhoto,
                            onToggleRecordAudio = { onToggleRecordAudioForWaypoint(wp.id) },
                            onTogglePlayAudio = onTogglePlayAudio,
                            onRemove = {
                                onSettingsChanged(
                                    settings.copy(customWaypoints = settings.customWaypoints.filterNot { it.id == wp.id })
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = dividerColor)
            }

            // SECTION 5: AR Navigation, Astronomy & Outdoor Tools
            if (matchesSection("layers", "qibla sun moon stars celestial equator radar arrow flat haptic calib clinometer aviation reticle loupe proximity geofence alert speed audio route map قبلة شمس قمر نجوم استواء رادار عدسة تنبيه اقتراب")) {
            SettingsSectionHeader(AppStrings.pick(appLang, "AR LAYERS & ASTRONOMY", "طبقات الواقع المعزز والفلك"), inkSub)

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Qibla AR Sight-Line", "خط القبلة بالواقع المعزز"),
                subtitle = AppStrings.pick(appLang, "Project an emerald straight line toward the Kaaba", "رسم خط أخضر مباشر نحو الكعبة المشرفة"),
                checked = settings.qiblaModeEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(qiblaModeEnabled = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Vivid Sun & Moon AR Paths", "مسار الشمس والقمر والشروق والغروب"),
                subtitle = AppStrings.pick(appLang, "Glowing 24h Sun & Moon ribbons + Sunrise/Sunset horizon markers", "عرض مسار الشمس والقمر المضيء وعلامتي الشروق والغروب"),
                checked = settings.showSunMoonPath,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showSunMoonPath = it)) }
            )

            SegmentedOptionRow(
                label = AppStrings.pick(
                    appLang,
                    "Sun & Moon Path Width",
                    "سُمك مسار الشمس والقمر"
                ),
                options = PathThickness.entries.map {
                    if (appLang == AppLanguage.ARABIC) it.arabicName else it.displayName
                },
                selectedIndex = PathThickness.entries.indexOf(settings.pathThickness),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(pathThickness = PathThickness.entries[idx]))
                }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Polaris & Bright Stars Overlay", "نجم الشمال والنجوم الساطعة ليلاً"),
                subtitle = AppStrings.pick(appLang, "Show North Star (Polaris), bright stars & constellations", "عرض نجم الشمال وألمع النجوم والكوكبات"),
                checked = settings.showStarsOverlay,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showStarsOverlay = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Celestial Equator Arc", "خط الاستواء السماوي (3D)"),
                subtitle = AppStrings.pick(appLang, "Project dashed 3D celestial equator (0° declination) from due East to West", "عرض خط الاستواء السماوي المتقطع ثلاثي الأبعاد من الشرق للغرب"),
                checked = settings.showCelestialEquator,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showCelestialEquator = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Precision AR Aim Loupe", "عدسة التصويب المكبّرة (AR Aim Loupe)"),
                subtitle = AppStrings.pick(appLang, "Circular 2x/4x/6x vernier loupe with 0.5° ticks & target lock", "عدسة دائرية مكبّرة بدقة 0.5° وقراءة فورية للهدف المصوَّب عليه"),
                checked = settings.showAimLoupe,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showAimLoupe = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Proximity Geofence Alert", "تنبيه الاقتراب من الأهداف"),
                subtitle = AppStrings.pick(appLang, "Haptic & visual alert when entering radius of a pin, tracked city, or parked car", "تنبيه اهتزازي وبصري عند الاقتراب من أي نقطة محفوظة أو مدينة أو السيارة"),
                checked = settings.proximityAlertEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(proximityAlertEnabled = it)) }
            )

            if (settings.proximityAlertEnabled) {
                val radii = listOf(50, 100, 250, 500, 1000, 2000)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    radii.forEach { r ->
                        val sel = settings.proximityAlertRadiusMeters == r
                        val lbl = if (r >= 1000) "${r / 1000} km" else "${r} m"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) accent.copy(alpha = 0.16f) else cardSoft)
                                .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else dividerColor, RoundedCornerShape(50))
                                .clickable { onSettingsChanged(settings.copy(proximityAlertRadiusMeters = r)) }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, color = if (sel) accent else inkSub, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Off-Screen Target Arrows", "أسهم توجيه الأهداف خارج الشاشة"),
                subtitle = AppStrings.pick(appLang, "Show left/right edge arrows guiding to off-screen targets", "إظهار أسهم جانبية ترشدك نحو الأهداف المختارة"),
                checked = settings.showOffScreenArrows,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showOffScreenArrows = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Mini 360° Polar Radar", "الرادار القطبي المصغر 360°"),
                subtitle = AppStrings.pick(appLang, "Compact circular radar showing all horizon & target directions", "رادار دائري يوضح اتجاهات المدن والأهداف حولك"),
                checked = settings.showMiniRadar,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showMiniRadar = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Smart Flat-Table Compass", "البوصلة الأفقية التلقائية وميزان الفقاعة"),
                subtitle = AppStrings.pick(appLang, "Switch to flat circular dial & bubble level when phone lies flat", "التحول لبوصلة مسطحة مع ميزان فقاعة عند وضع الهاتف أفقياً"),
                checked = settings.flatCompassAutoSwitch,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(flatCompassAutoSwitch = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Haptic Target Lock-On", "اهتزاز قفل الهدف"),
                subtitle = AppStrings.pick(appLang, "Subtle vibration click when reticle aligns with a target", "اهتزاز لطيف عند محاذاة الهدف مع التقاطع المركزي"),
                checked = settings.hapticLockEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(hapticLockEnabled = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Auto Figure-8 Calibration Guide", "فتح دليل المعايرة تلقائياً عند التشويش"),
                subtitle = AppStrings.pick(appLang, "Prompt calibration guide when magnetic interference is high", "إظهار دليل حركة 8 تلقائياً عند انخفاض دقة الحساس"),
                checked = settings.autoCalibrationPrompt,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(autoCalibrationPrompt = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Clinometer & Height Estimator", "مقياس الميل وتقدير الارتفاع"),
                subtitle = AppStrings.pick(appLang, "Live slope angle, grade %, bubble level & height calculator", "عرض زاوية الميل ونسبة الانحدار وحاسبة ارتفاع الأجسام"),
                checked = settings.showClinometer,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showClinometer = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Aviation Top Compass Tape", "شريط البوصلة العلوي للطيران"),
                subtitle = AppStrings.pick(appLang, "Scrolling linear heading tape with target & course bugs", "شريط تدريج أفقي علوي مع مؤشرات الأهداف والمسار"),
                checked = settings.showAviationTape,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showAviationTape = it)) }
            )

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Center Aiming Reticle Style", "شكل نقطة التصويب المركزية"),
                options = ReticleStyle.entries.map {
                    if (appLang == AppLanguage.ARABIC) it.arabicName else it.displayName
                },
                selectedIndex = ReticleStyle.entries.indexOf(settings.reticleStyle),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(reticleStyle = ReticleStyle.entries[idx]))
                }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Speedometer & Live ETA", "عداد السرعة ووقت الوصول المتوقع"),
                subtitle = AppStrings.pick(appLang, "Show live GPS speed and estimated arrival time to active target", "عرض سرعتك الحالية والوقت المتوقع للوصول نحو الهدف"),
                checked = settings.showSpeedAndEta,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showSpeedAndEta = it)) }
            )

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Audio & Sonar Bearing Guidance", "التوجيه الصوتي ونبضات الرادار"),
                options = com.arballcompass.model.AudioGuidanceMode.entries.map {
                    if (appLang == AppLanguage.ARABIC) it.arabicName else it.shortLabel
                },
                selectedIndex = com.arballcompass.model.AudioGuidanceMode.entries.indexOf(settings.audioGuidanceMode),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(
                        settings.copy(audioGuidanceMode = com.arballcompass.model.AudioGuidanceMode.entries[idx])
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDismiss(); onOpenRoutePlanner() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(AppStrings.pick(appLang, "Multi-Stop Route", "مسار متعدد المحطات"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onDismiss(); onOpenMapPicker() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(AppStrings.pick(appLang, "Map Picker", "الخريطة التفاعلية"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Pro Geo-Stamp on AR Photos", "ختم جغرافي احترافي على الصور"),
                subtitle = AppStrings.pick(appLang, "Stamp compass rose, coords, altitude, date & target bar on photos", "إضافة شريط احترافي بالإحداثيات والاتجاه والارتفاع والهدف أسفل الصورة"),
                checked = settings.proPhotoGeoStamp,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(proPhotoGeoStamp = it)) }
            )

            HorizontalDivider(color = dividerColor)
            }

            // SECTION 6: Visual Mode, Language & Performance + SECTION 7: Camera FOV & Calibration
            if (matchesSection("sphere", "theme color visual mode light night contrast language sphere layout wireframe gyro hex opacity camera eco fov smoothing optical calibration لون لغة كرة كاميرا معايرة")) {
            SettingsSectionHeader(AppStrings.pick(appLang, "APPEARANCE, LANGUAGE & BATTERY", "المظهر واللغة وتوفير البطارية"), inkSub)

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Increase Contrast (Bold Lines & Text)", "زيادة التباين (وضوح الخطوط والنصوص)"),
                subtitle = AppStrings.pick(appLang, "Boosts visibility of all sphere lines, pills & HUD fonts in bright sun (also in Quick Dock)", "يجعل جميع الخطوط والنصوص أكثر وضوحاً تحت الشمس (متاح أيضاً في الشريط السفلي)"),
                checked = settings.highContrastMode,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(highContrastMode = it)) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardSoft)
                    .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                    .clickable { showAppLangPicker = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(appLang, "App Language (30 Languages)", "لغة واجهة البرنامج (30 لغة)"),
                        color = ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${settings.appLanguage.nativeLabel} • ${settings.appLanguage.displayName}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = settings.appLanguage.isoCode.uppercase(Locale.US),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Visual Theme Mode", "الوضع البصري"),
                options = UiVisualMode.entries.map { it.displayName },
                selectedIndex = UiVisualMode.entries.indexOf(settings.uiVisualMode),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(uiVisualMode = UiVisualMode.entries[idx]))
                }
            )

            // AR Ball 3D Layout Selector (7 Layouts: L1–L7)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppStrings.pick(appLang, "AR Ball 3D Layout", "الشكل الهندسي لكرة البوصلة 3D"),
                    color = ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                SphereLayout.entries.chunked(3).forEach { rowLayouts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowLayouts.forEach { layout ->
                            val selected = settings.sphereLayout == layout
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) accent.copy(alpha = 0.14f) else cardSoft)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else dividerColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSettingsChanged(settings.copy(sphereLayout = layout)) }
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (appLang == AppLanguage.ARABIC) layout.arabicName else layout.shortLabel,
                                    color = if (selected) ink else inkSub,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(3 - rowLayouts.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // AR Ball Color Style Selector (9 Themes: full-fill color tiles, white text except black on White)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppStrings.pick(appLang, "AR Ball Color Style", "لون كرة البوصلة"),
                    color = ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                SphereTheme.entries.chunked(3).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val selected = settings.sphereTheme == theme
                            val isWhite = theme == SphereTheme.PURE_WHITE_GLASS
                            val fillColor = if (isWhite) Color.White else Color(theme.accentHex)
                            val labelColor = if (isWhite) Color.Black else Color.White
                            val borderColor = when {
                                selected && nightRed -> NightRedInk
                                selected -> Color(0xFF0F172A)
                                isWhite -> dividerColor
                                else -> Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(fillColor)
                                    .border(
                                        width = if (selected) 2.4.dp else if (isWhite) 1.dp else 0.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        m3.performTapHaptic(hostView)
                                        onSettingsChanged(settings.copy(sphereTheme = theme))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = labelColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (appLang == AppLanguage.ARABIC) theme.arabicName else theme.displayName.substringAfter(" "),
                                    color = labelColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(3 - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            SettingsSliderRow(
                title = AppStrings.pick(appLang, "Sphere Grid Opacity", "شفافية شبكة البوصلة"),
                valueLabel = "${(settings.gridOpacity * 100).roundToInt()}%",
                value = settings.gridOpacity,
                valueRange = 0.25f..1.0f,
                ink = ink,
                onValueChange = { onSettingsChanged(settings.copy(gridOpacity = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Live AR Camera View", "تشغيل كاميرا الواقع المعزز"),
                subtitle = AppStrings.pick(appLang, "Turn off for low-battery Digital Sky 3D Sphere mode", "أطفئ الكاميرا لوضع السماء الرقمية وتوفير البطارية"),
                checked = settings.arCameraEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(arCameraEnabled = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "30 FPS Battery Saver (Eco Mode)", "وضع توفير البطارية (30 إطار/ثانية)"),
                subtitle = AppStrings.pick(appLang, "Limits GPU frame rate to 30 FPS for long hikes", "يقلل استهلاك البطارية والحرارة أثناء الرحلات الطويلة"),
                checked = settings.ecoMode30Fps,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(ecoMode30Fps = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Elevation Latitude Rings", "حلقات الارتفاع الرأسية"),
                subtitle = "±15° to ±75° rings and Zenith / Nadir caps",
                checked = settings.showElevationRings,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showElevationRings = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Horizon Degree Labels", "أرقام الدرجات على الأفق"),
                subtitle = "0° to 330° labels along the horizon",
                checked = settings.showDegreeLabels,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showDegreeLabels = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Secondary North Marker (MN / TN)", "علامة الشمال الثانوي"),
                subtitle = "Show offset diamond for alternate North pole",
                checked = settings.showSecondaryNorthMarker,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showSecondaryNorthMarker = it)) }
            )

            HorizontalDivider(color = dividerColor)

            // SECTION 7: Camera FOV & Smoothing
            SettingsSectionHeader(AppStrings.pick(appLang, "CAMERA FOV & SMOOTHING", "مجال رؤية الكاميرا والتنعيم"), inkSub)

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Auto-Match Camera FOV", "مطابقة مجال الرؤية تلقائياً"),
                subtitle = detectedCameraFovDeg?.let {
                    String.format(Locale.US, "Detected lens vertical FOV: %.0f°", it)
                } ?: "Aligns 3D sphere perspective with rear camera lens",
                checked = settings.autoMatchCameraFov,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(autoMatchCameraFov = it)) }
            )

            if (!settings.autoMatchCameraFov) {
                SettingsSliderRow(
                    title = "Manual Sphere FOV",
                    valueLabel = "${settings.fovDegrees.roundToInt()}°",
                    value = settings.fovDegrees,
                    valueRange = 40f..90f,
                    ink = ink,
                    onValueChange = { onSettingsChanged(settings.copy(fovDegrees = it)) }
                )
            }

            SettingsSliderRow(
                title = AppStrings.pick(appLang, "Sensor Responsiveness", "استجابة الحساسات"),
                valueLabel = when {
                    settings.smoothingFactor < 0.16f -> "Ultra Smooth"
                    settings.smoothingFactor < 0.35f -> "Balanced"
                    else -> "Instant"
                },
                value = settings.smoothingFactor,
                valueRange = 0.06f..0.75f,
                ink = ink,
                onValueChange = { onSettingsChanged(settings.copy(smoothingFactor = it)) }
            )

            HorizontalDivider(color = dividerColor)

            // SECTION 7B: Optical Sun/Moon Alignment & Manual Calibration Offset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader(
                    AppStrings.pick(appLang, "OPTICAL & MANUAL CALIBRATION", "المعايرة البصرية واليدوية"),
                    inkSub
                )
                if (settings.manualHeadingOffsetDeg != 0f || settings.manualPitchOffsetDeg != 0f) {
                    TextButton(
                        onClick = {
                            onSettingsChanged(
                                settings.copy(manualHeadingOffsetDeg = 0f, manualPitchOffsetDeg = 0f)
                            )
                        }
                    ) {
                        Text(
                            AppStrings.pick(appLang, "Reset", "تصفير"),
                            color = NorthRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenSunMoonAlignment()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = AppStrings.pick(appLang, "Align True North with Sun / Moon in Camera", "معايرة الشمال الحقيقي بالشمس أو القمر في الكاميرا"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            SettingsSliderRow(
                title = AppStrings.pick(appLang, "Heading Offset (North Trim)", "تصحيح زاوية الشمال"),
                valueLabel = String.format(Locale.US, "%+.1f°", settings.manualHeadingOffsetDeg),
                value = settings.manualHeadingOffsetDeg.coerceIn(-45f, 45f),
                valueRange = -45f..45f,
                ink = ink,
                onValueChange = { raw ->
                    val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(-60f, 60f)
                    onSettingsChanged(settings.copy(manualHeadingOffsetDeg = snapped))
                }
            )

            SettingsSliderRow(
                title = AppStrings.pick(appLang, "Horizon Pitch Offset", "تصحيح ميل الأفق"),
                valueLabel = String.format(Locale.US, "%+.1f°", settings.manualPitchOffsetDeg),
                value = settings.manualPitchOffsetDeg.coerceIn(-25f, 25f),
                valueRange = -25f..25f,
                ink = ink,
                onValueChange = { raw ->
                    val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(-25f, 25f)
                    onSettingsChanged(settings.copy(manualPitchOffsetDeg = snapped))
                }
            )

            HorizontalDivider(color = dividerColor)
            }

            // SECTION 7C: Customize & Reorder Quick Dock (#7)
            if (matchesSection("dock", "quick dock tools reorder pin clean hud more شريط ادوات ترتيب تخصيص")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader(
                    AppStrings.pick(appLang, "CUSTOMIZE QUICK DOCK", "تخصيص وترتيب شريط الأدوات"),
                    inkSub
                )
                TextButton(
                    onClick = {
                        onSettingsChanged(
                            settings.copy(enabledQuickTools = com.arballcompass.model.QuickTool.entries.toSet())
                        )
                    }
                ) {
                    Text(
                        AppStrings.pick(appLang, "Show All", "إظهار الكل"),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // #7 Reorder Pinned Quick Dock Order (Up / Down priority)
            if (settings.pinnedQuickTools.isNotEmpty()) {
                val pinnedOrdered = settings.pinnedQuickTools.toList()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardSoft)
                        .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = AppStrings.pick(appLang, "Pinned Dock Priority Order", "ترتيب أدوات الشريط المثبّتة"),
                        color = ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    pinnedOrdered.forEachIndexed { idx, tool ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${if (appLang == AppLanguage.ARABIC) tool.arabicName else tool.displayName}",
                                color = ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        onSettingsChanged(
                                            settings.copy(
                                                pinnedQuickTools = com.arballcompass.geo.V200ProMath.movePinnedTool(
                                                    settings.pinnedQuickTools,
                                                    tool,
                                                    -1
                                                )
                                            )
                                        )
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = if (idx > 0) accent else inkSub.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onSettingsChanged(
                                            settings.copy(
                                                pinnedQuickTools = com.arballcompass.geo.V200ProMath.movePinnedTool(
                                                    settings.pinnedQuickTools,
                                                    tool,
                                                    +1
                                                )
                                            )
                                        )
                                    },
                                    enabled = idx < pinnedOrdered.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = if (idx < pinnedOrdered.lastIndex) accent else inkSub.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = AppStrings.pick(
                    appLang,
                    "Tap any tool below to show or hide it from the bottom quick dock. Double-tap the AR screen anytime for Clean HUD mode.",
                    "اضغط على أي أداة لإظهارها أو إخفائها من الشريط السفلي. انقر مرتين على شاشة الكاميرا لإخفاء جميع الأزرار مؤقتاً."
                ),
                color = inkSub,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            val quickTools = com.arballcompass.model.QuickTool.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickTools.chunked(3).forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTools.forEach { tool ->
                            val enabled = tool in settings.enabledQuickTools
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (enabled) accent.copy(alpha = 0.14f) else cardSoft)
                                    .border(
                                        width = if (enabled) 1.5.dp else 1.dp,
                                        color = if (enabled) accent else dividerColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        val nextSet = if (enabled) {
                                            settings.enabledQuickTools - tool
                                        } else {
                                            settings.enabledQuickTools + tool
                                        }
                                        onSettingsChanged(settings.copy(enabledQuickTools = nextSet))
                                    }
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (appLang == AppLanguage.ARABIC) tool.arabicName else tool.displayName,
                                    color = if (enabled) ink else inkSub,
                                    fontSize = 11.sp,
                                    fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(3 - rowTools.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)
            }

            // SECTION 8: Units + Full Backup & Restore + SECTION 9: About
            if (matchesSection("backup", "units coordinates dd dms utm mgrs plus altitude barometer horizon distance backup restore json about update version source وحدات احداثيات ضغط نسخ احتياطي تحديث حول")) {
            SettingsSectionHeader(AppStrings.pick(appLang, "COORDINATES & UNITS", "الإحداثيات والوحدات"), inkSub)

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Angle Unit", "وحدة الزاوية"),
                options = AngleUnit.entries.map { it.displayName },
                selectedIndex = AngleUnit.entries.indexOf(settings.angleUnit),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(angleUnit = AngleUnit.entries[idx]))
                }
            )

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Distance Unit", "وحدة المسافة"),
                options = DistanceUnit.entries.map { it.symbol },
                selectedIndex = DistanceUnit.entries.indexOf(settings.distanceUnit),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(distanceUnit = DistanceUnit.entries[idx]))
                }
            )

            // #4 Pro Coordinate Systems (DD, DMS, UTM, MGRS, Plus Code)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppStrings.pick(appLang, "Coordinate Format", "صيغة الإحداثيات"),
                    color = ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoordinateFormat.entries.forEach { fmt ->
                        val isSel = settings.coordinateFormat == fmt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) accent.copy(alpha = 0.14f) else cardSoft)
                                .border(if (isSel) 1.5.dp else 1.dp, if (isSel) accent else dividerColor, RoundedCornerShape(10.dp))
                                .clickable { onSettingsChanged(settings.copy(coordinateFormat = fmt)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fmt.shortLabel,
                                color = if (isSel) ink else inkSub,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            SegmentedOptionRow(
                label = AppStrings.pick(appLang, "Altitude Unit", "وحدة الارتفاع"),
                options = AltitudeUnit.entries.map { "${it.displayName} (${it.symbol})" },
                selectedIndex = AltitudeUnit.entries.indexOf(settings.altitudeUnit),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(altitudeUnit = AltitudeUnit.entries[idx]))
                }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Barometric Pressure in HUD", "عرض الضغط الجوي في الشاشة"),
                subtitle = AppStrings.pick(appLang, "Shows live hPa alongside altitude when hardware barometer is present", "يعرض الضغط الجوي hPa بجانب الارتفاع عند توفر حساس بارومتر"),
                checked = settings.showBaroInTelemetry,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showBaroInTelemetry = it)) }
            )

            SettingsToggleRow(
                title = AppStrings.pick(appLang, "Horizon Distance in Telemetry", "عرض مسافة الأفق الحقيقية"),
                subtitle = if (location.hasFix) {
                    val hm = com.arballcompass.geo.V200ProMath.computeHorizonMetrics(location.altitudeMeters)
                    AppStrings.pick(
                        appLang,
                        "Optical horizon: ${GeoMath.formatDistance(hm.opticalDistanceKm, settings.distanceUnit)} • Dip ${String.format(Locale.US, "%.2f°", hm.dipAngleDeg)}",
                        "مسافة الأفق البصري: ${GeoMath.formatDistance(hm.opticalDistanceKm, settings.distanceUnit)} • زاوية الانحدار ${String.format(Locale.US, "%.2f°", hm.dipAngleDeg)}"
                    )
                } else {
                    AppStrings.pick(appLang, "Displays true optical distance to the horizon based on altitude", "يعرض المسافة الحقيقية لخط الأفق بناءً على ارتفاعك الحالي")
                },
                checked = settings.showHorizonDistance,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showHorizonDistance = it)) }
            )

            HorizontalDivider(color = dividerColor)

            // #10 Full Backup & Restore (All settings, pinned dock, waypoints, routes, parked car)
            SettingsSectionHeader(AppStrings.pick(appLang, "FULL BACKUP & RESTORE", "النسخ الاحتياطي والاستعادة الكاملة"), inkSub)
            Text(
                text = AppStrings.pick(
                    appLang,
                    "Save all settings, 30-language preferences, pinned Quick Dock, waypoints, tracked cities, routes, and parked car into one portable JSON file.",
                    "احفظ جميع الإعدادات، اللغة، الشريط السريع المثبت، المواقع المحفوظة، المدن المتتبَّعة، المسارات، وموقع السيارة في ملف واحد."
                ),
                color = inkSub,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportBackup,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        AppStrings.pick(appLang, "Export Full Backup", "تصدير نسخة كاملة"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        AppStrings.pick(appLang, "Restore Backup", "استعادة نسخة"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 9: About (App Name, Dynamic Version, Check for Updates, Source Code)
            SettingsSectionHeader(AppStrings.pick(appLang, "ABOUT", "حول التطبيق"), inkSub)

            var checkingUpdates by remember { mutableStateOf(false) }
            var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
            val currentVersionName = BuildConfig.VERSION_NAME

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardSoft)
                    .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AR Ball Compass",
                                color = ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppStrings.pick(
                                    appLang,
                                    "Version v$currentVersionName",
                                    "الإصدار v$currentVersionName"
                                ),
                                color = inkSub,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "v$currentVersionName",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                HorizontalDivider(color = dividerColor)

                // Check for Updates Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !checkingUpdates) {
                            checkingUpdates = true
                            updateResult = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    AppUpdateChecker.checkForUpdate(currentVersionName)
                                }
                                updateResult = res
                                checkingUpdates = false
                            }
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = AppStrings.pick(appLang, "Check for Updates", "التحقق من التحديثات"),
                                color = ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    checkingUpdates -> AppStrings.pick(appLang, "Checking GitHub Releases…", "جاري التحقق من التحديثات…")
                                    updateResult is UpdateCheckResult.UpToDate -> AppStrings.pick(
                                        appLang,
                                        "You are on the latest version (v$currentVersionName)",
                                        "تستخدم أحدث إصدار بالفعل (v$currentVersionName)"
                                    )
                                    updateResult is UpdateCheckResult.UpdateAvailable -> {
                                        val latest = (updateResult as UpdateCheckResult.UpdateAvailable).latestVersion
                                        AppStrings.pick(
                                            appLang,
                                            "New update available: $latest",
                                            "يتوفر تحديث جديد: $latest"
                                        )
                                    }
                                    updateResult is UpdateCheckResult.Error -> AppStrings.pick(
                                        appLang,
                                        "Could not reach GitHub — tap Open Releases below",
                                        "تعذر الاتصال بـ GitHub — يمكنك فتح صفحة الإصدارات"
                                    )
                                    else -> AppStrings.pick(
                                        appLang,
                                        "Check GitHub Releases & Komi Store",
                                        "فحص أحدث إصدار على GitHub و Komi Store"
                                    )
                                },
                                color = if (updateResult is UpdateCheckResult.UpdateAvailable) accent else inkSub,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (checkingUpdates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    }
                }

                when (val res = updateResult) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(res.releaseUrl))
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                AppStrings.pick(
                                    appLang,
                                    "Download ${res.latestVersion}",
                                    "تحميل الإصدار ${res.latestVersion}"
                                ),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.RELEASES_PAGE_URL))
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                AppStrings.pick(appLang, "Open GitHub Releases", "فتح صفحة الإصدارات"),
                                fontSize = 12.sp
                            )
                        }
                    }
                    else -> Unit
                }

                HorizontalDivider(color = dividerColor)

                // Source Code Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.REPO_URL))
                                )
                            }
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = AppStrings.pick(appLang, "Source Code", "الكود المصدري"),
                                color = ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "github.com/ammarmohammed79/AR-Ball-Compass",
                                color = inkSub,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = inkSub,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            }
        }
    }

    if (showAppLangPicker) {
        LanguagePickerDialog(
            title = AppStrings.pick(appLang, "App Language (30 Languages)", "لغة واجهة البرنامج (30 لغة)"),
            items = AppLanguage.entries.map { Triple(it.isoCode, it.nativeLabel, it.displayName) },
            selectedIsoCode = settings.appLanguage.isoCode,
            appLang = appLang,
            nightRed = nightRed,
            onSelectIso = { iso ->
                AppLanguage.entries.firstOrNull { it.isoCode == iso }?.let { chosen ->
                    onSettingsChanged(settings.copy(appLanguage = chosen))
                }
            },
            onDismiss = { showAppLangPicker = false }
        )
    }

    if (showCityLangPicker) {
        LanguagePickerDialog(
            title = AppStrings.pick(appLang, "City & Place Names Language (30)", "لغة أسماء المدن والمناطق (30 لغة)"),
            items = CityNameLanguage.entries.map { Triple(it.isoCode, it.nativeLabel, it.displayName) },
            selectedIsoCode = settings.cityNameLanguage.isoCode,
            appLang = appLang,
            nightRed = nightRed,
            onSelectIso = { iso ->
                CityNameLanguage.entries.firstOrNull { it.isoCode == iso }?.let { chosen ->
                    onSettingsChanged(settings.copy(cityNameLanguage = chosen))
                }
            },
            onDismiss = { showCityLangPicker = false }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String, color: Color) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.0.sp,
        modifier = Modifier.padding(top = M3Grid.Space4, start = M3Grid.Space4)
    )
}

@Composable
private fun NorthModeCard(
    mode: NorthMode,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    cardSoft: Color,
    borderDefault: Color,
    ink: Color,
    inkSub: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val cardR = rememberExpressiveMorphRadius(
        active = selected,
        inactiveDp = if (m3.concentricCorners) 24.dp else 16.dp,
        activeDp = if (m3.concentricCorners) 18.dp else 14.dp
    )
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else cardSoft
    val titleColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else ink
    val subColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else inkSub

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cardR))
            .background(bg)
            .clickable {
                m3.performTapHaptic(view, strong = true)
                onClick()
            }
            .padding(M3Grid.Space16)
    ) {
        Icon(
            imageVector = if (mode == NorthMode.TRUE_NORTH) Icons.Rounded.Public else Icons.Rounded.Explore,
            contentDescription = mode.displayName,
            tint = if (selected) MaterialTheme.colorScheme.primary else inkSub,
            modifier = Modifier.size(M3Grid.IconGlyph24)
        )
        Spacer(modifier = Modifier.height(M3Grid.Space8))
        Text(text = mode.displayName, color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, color = subColor, fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    ink: Color,
    inkSub: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val cardRadius = if (m3.concentricCorners) 20.dp else 14.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable {
                m3.performTapHaptic(view)
                onCheckedChange(!checked)
            }
            .padding(horizontal = M3Grid.Space16, vertical = M3Grid.Space12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = M3Grid.Space12),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = inkSub, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                m3.performTapHaptic(view)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    ink: Color,
    onValueChange: (Float) -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val cardRadius = if (m3.concentricCorners) 20.dp else 14.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = M3Grid.Space16, vertical = M3Grid.Space12)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = valueLabel,
                style = TextStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = m3.numericFeatureSettings
                )
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
private fun SegmentedOptionRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    cardSoft: Color,
    borderDefault: Color,
    ink: Color,
    inkSub: Color,
    onSelected: (Int) -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val outerRadius = if (m3.concentricCorners) 20.dp else 14.dp
    val innerActiveR = m3.innerRadius(outerRadius, 6.dp, minInner = 12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(outerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(M3Grid.Space12),
        verticalArrangement = Arrangement.spacedBy(M3Grid.Space8)
    ) {
        Text(
            text = label,
            color = ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = M3Grid.Space4)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { index, text ->
                val isSelected = index == selectedIndex
                val pillRadius = rememberExpressiveMorphRadius(
                    active = isSelected,
                    inactiveDp = 24.dp,
                    activeDp = innerActiveR
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(pillRadius))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable {
                            m3.performTapHaptic(view)
                            onSelected(index)
                        }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else inkSub,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDockDesignStyleSection(
    settings: CompassSettings,
    appLang: AppLanguage,
    accent: Color,
    ink: Color,
    surfaceContainer: Color,
    dividerColor: Color,
    onSettingsChanged: (CompassSettings) -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val hostView = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(M3Grid.Space8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsSectionHeader(
                AppStrings.pick(appLang, "QUICK DOCK DESIGN STYLE", "تصميم شريط الأدوات السريع"),
                accent
            )
            Text(
                text = "${settings.dockStyle.code} • ${if (appLang == AppLanguage.ARABIC) settings.dockStyle.arabicName else settings.dockStyle.displayName}",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        com.arballcompass.model.DockStyle.entries.chunked(2).forEach { rowStyles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8)
            ) {
                rowStyles.forEach { style ->
                    val selected = settings.dockStyle == style
                    val tileRadius = rememberExpressiveMorphRadius(
                        active = selected,
                        inactiveDp = 20.dp,
                        activeDp = if (m3.concentricCorners) 14.dp else 12.dp
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tileRadius))
                            .background(if (selected) accent else surfaceContainer)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onSettingsChanged(settings.copy(dockStyle = style))
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else accent.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = style.code,
                                color = if (selected) Color.White else accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (appLang == AppLanguage.ARABIC) style.arabicName else style.displayName,
                            color = if (selected) Color.White else ink,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                if (rowStyles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // #1 Bottom Action Bar Style Selector (B1–B4)
        Spacer(modifier = Modifier.height(M3Grid.Space4))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsSectionHeader(
                AppStrings.pick(appLang, "BOTTOM ACTION BAR STYLE", "تصميم الشريط السفلي"),
                accent
            )
            Text(
                text = "${settings.bottomBarStyle.code} • ${if (appLang == AppLanguage.ARABIC) settings.bottomBarStyle.arabicName else settings.bottomBarStyle.displayName}",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        com.arballcompass.model.BottomBarStyle.entries.chunked(2).forEach { rowBarStyles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8)
            ) {
                rowBarStyles.forEach { bStyle ->
                    val selected = settings.bottomBarStyle == bStyle
                    val tileRadius = rememberExpressiveMorphRadius(
                        active = selected,
                        inactiveDp = 20.dp,
                        activeDp = if (m3.concentricCorners) 14.dp else 12.dp
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tileRadius))
                            .background(if (selected) accent else surfaceContainer)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onSettingsChanged(settings.copy(bottomBarStyle = bStyle))
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else accent.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = bStyle.code,
                                color = if (selected) Color.White else accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (appLang == AppLanguage.ARABIC) bStyle.arabicName else bStyle.displayName,
                            color = if (selected) Color.White else ink,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // v2.4.0 AR Doodle Toolbar Style Selector (AD1–AD4)
        Spacer(modifier = Modifier.height(M3Grid.Space4))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsSectionHeader(
                AppStrings.pick(appLang, "AR DOODLE TOOLBAR STYLE", "تصميم شريط الرسم بالواقع المعزز"),
                accent
            )
            Text(
                text = "${settings.doodleToolbarStyle.code} • ${if (appLang == AppLanguage.ARABIC) settings.doodleToolbarStyle.arabicName else settings.doodleToolbarStyle.displayName}",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        com.arballcompass.model.DoodleToolbarStyle.entries.chunked(2).forEach { rowDoodleStyles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8)
            ) {
                rowDoodleStyles.forEach { dStyle ->
                    val selected = settings.doodleToolbarStyle == dStyle
                    val tileRadius = rememberExpressiveMorphRadius(
                        active = selected,
                        inactiveDp = 20.dp,
                        activeDp = if (m3.concentricCorners) 14.dp else 12.dp
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tileRadius))
                            .background(if (selected) accent else surfaceContainer)
                            .clickable {
                                m3.performTapHaptic(hostView)
                                onSettingsChanged(settings.copy(doodleToolbarStyle = dStyle))
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else accent.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = dStyle.code,
                                color = if (selected) Color.White else accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (appLang == AppLanguage.ARABIC) dStyle.arabicName else dStyle.displayName,
                            color = if (selected) Color.White else ink,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
    HorizontalDivider(color = dividerColor)
}

@Composable
private fun ExpressiveDesignOptionsSection(
    settings: CompassSettings,
    appLang: AppLanguage,
    accent: Color,
    ink: Color,
    inkSub: Color,
    dividerColor: Color,
    onSettingsChanged: (CompassSettings) -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val hostView = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsSectionHeader(
            AppStrings.pick(appLang, "EXPRESSIVE DESIGN OPTIONS", "خيارات التصميم التعبيري"),
            accent
        )
        TextButton(
            onClick = {
                m3.performTapHaptic(hostView)
                onSettingsChanged(
                    settings.copy(
                        concentricCornersEnabled = true,
                        expressiveSpringMotion = true,
                        tabularNumbersEnabled = true,
                        adaptiveEdgeScrim = true,
                        progressiveDisclosureMode = false,
                        edgeToEdgeThumbZone = true,
                        microHapticsEnabled = true
                    )
                )
            }
        ) {
            Text(
                AppStrings.pick(appLang, "Reset", "افتراضي"),
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Concentric Corners", "تطابق انحناء الزوايا"),
        subtitle = AppStrings.pick(appLang, "Matches inner corner radii mathematically to outer containers (outer - padding)", "مطابقة هندسية بين انحناء البطاقات الخارجية والعناصر الداخلية"),
        checked = settings.concentricCornersEnabled,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(concentricCornersEnabled = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Expressive Spring Motion", "الحركة الزنبركية التعبيرية"),
        subtitle = AppStrings.pick(appLang, "Bouncy spring shape-morphing (Pill ↔ Squircle) on active buttons & tabs", "حركة نابضية سلسة عند تحوّل الأزرار من دائرة إلى Squircle"),
        checked = settings.expressiveSpringMotion,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(expressiveSpringMotion = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Tabular Figures (tnum)", "ثبات عرض الأرقام المتحركة"),
        subtitle = AppStrings.pick(appLang, "Fixed-width numerals so live heading, pitch, altitude & hPa never jitter", "تثبيت عرض كل رقم لمنع اهتزاز قراءات البوصلة والارتفاع أثناء الحركة"),
        checked = settings.tabularNumbersEnabled,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(tabularNumbersEnabled = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Subtle Outdoor Edge Scrim", "تدرّج التباين أمام السماء الساطعة"),
        subtitle = AppStrings.pick(appLang, "Ultra-soft top sky gradient behind backgroundless telemetry for sunlight legibility", "تدرّج علوي شفاف جداً يضمن وضوح النصوص بدون خلفية أمام السماء المضيئة"),
        checked = settings.adaptiveEdgeScrim,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(adaptiveEdgeScrim = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Progressive Disclosure (Calm HUD)", "الواجهة الهادئة التدريجية"),
        subtitle = AppStrings.pick(appLang, "Hides idle top-right badges (0 km/h, 1.0x, idle calibrate) until needed", "إخفاء الشارات الثانوية غير النشطة تلقائياً ليبقى الأفق أكثر صفاءً"),
        checked = settings.progressiveDisclosureMode,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(progressiveDisclosureMode = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Edge-to-Edge & Thumb-Zone", "بيئة الإبهام والشاشة الكاملة"),
        subtitle = AppStrings.pick(appLang, "Ergonomic 52dp lower thumb-zone primary controls for one-handed use", "أزرار سفلية مريحة بارتفاع 52dp للاستخدام السهل بيد واحدة"),
        checked = settings.edgeToEdgeThumbZone,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(edgeToEdgeThumbZone = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Choreographed Micro-Haptics", "تناغم اللمس الاهتزازي"),
        subtitle = AppStrings.pick(appLang, "Crisp differentiated tactile clicks on dock buttons, toggles & FABs", "نقرات لمسية لطيفة ومميّزة مع كل تفاعل في الأزرار والقوائم"),
        checked = settings.microHapticsEnabled,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(microHapticsEnabled = it)) }
    )

    // #3 & #8 Smart Sensors & Eyes-Free Steering
    HorizontalDivider(color = dividerColor)
    SettingsSectionHeader(
        AppStrings.pick(appLang, "SMART SENSORS & STEERING", "المستشعرات الذكية والتوجيه"),
        accent
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Eyes-Free Haptic Steering", "التوجيه بالاهتزاز بدون النظر للشاشة"),
        subtitle = AppStrings.pick(appLang, "1 pulse = Left, 2 pulses = Right, soft tick = On-Course toward active target", "نبضة واحدة يسار، نبضتان يمين، ونبضة ناعمة عند استقامة المسار نحو الهدف"),
        checked = settings.hapticSteeringEnabled,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(hapticSteeringEnabled = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Auto Night-Vision Red (Lux Sensor)", "التبديل التلقائي للرؤية الليلية (حساس الضوء)"),
        subtitle = AppStrings.pick(appLang, "Automatically switches to Night-Vision Red in darkness and back to Light in daylight", "يتحول تلقائياً إلى الوضع الليلي الأحمر في الظلام ويعود للفاتح نهاراً"),
        checked = settings.autoNightVisionLuxEnabled,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(autoNightVisionLuxEnabled = it)) }
    )

    SettingsToggleRow(
        title = AppStrings.pick(appLang, "Show Ambient Light Lux Badge", "إظهار مقياس شدة الإضاءة (Lux)"),
        subtitle = AppStrings.pick(appLang, "Displays live light sensor reading (lx) & scene brightness on the HUD", "يعرض قراءة حساس الإضاءة المحيطة مباشرة على شاشة البوصلة"),
        checked = settings.showLuxBadge,
        ink = ink,
        inkSub = inkSub,
        onCheckedChange = { onSettingsChanged(settings.copy(showLuxBadge = it)) }
    )

    if (settings.autoNightVisionLuxEnabled) {
        SettingsSliderRow(
            title = AppStrings.pick(appLang, "Dark Switch Threshold", "عتبة التبديل للظلام"),
            valueLabel = "${settings.luxNightThreshold.roundToInt()} lx",
            value = settings.luxNightThreshold,
            valueRange = 2f..30f,
            ink = ink,
            onValueChange = { onSettingsChanged(settings.copy(luxNightThreshold = it)) }
        )
    }

    HorizontalDivider(color = dividerColor)
}

@Composable
private fun SavedWaypointMediaCard(
    wp: CustomWaypoint,
    settings: CompassSettings,
    location: LocationInfo,
    nightRed: Boolean,
    cardSoft: Color,
    ink: Color,
    inkSub: Color,
    appLang: AppLanguage,
    recordingTargetId: String?,
    playingAudioPath: String?,
    onAttachPhoto: () -> Unit,
    onViewPhoto: (String) -> Unit,
    onToggleRecordAudio: () -> Unit,
    onTogglePlayAudio: (String) -> Unit,
    onRemove: () -> Unit
) {
    val summary = if (location.hasFix) {
        val dist = GeoMath.distanceKm(location.latitude, location.longitude, wp.latitude, wp.longitude)
        val bearing = GeoMath.initialBearingDeg(location.latitude, location.longitude, wp.latitude, wp.longitude)
        "${GeoMath.formatHeading(bearing, settings.angleUnit)}  •  ${GeoMath.formatDistance(dist, settings.distanceUnit)}"
    } else {
        String.format(Locale.US, "%.4f°, %.4f°", wp.latitude, wp.longitude)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (nightRed) cardSoft else Color(0xFFEEF2FF))
            .border(1.dp, if (nightRed) NightRedBorder else Color(0xFFC7D2FE), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(wp.name, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(summary, color = Color(0xFF4338CA), fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove ${wp.name}", tint = inkSub, modifier = Modifier.size(18.dp))
            }
        }
        // #9 Photo & Voice Note attachments on each Saved Waypoint
        MediaAttachmentRow(
            photoPath = wp.photoPath,
            audioPath = wp.audioPath,
            isRecordingThis = recordingTargetId == "wp:${wp.id}",
            isPlayingThis = wp.audioPath != null && playingAudioPath == wp.audioPath,
            nightRed = nightRed,
            appLang = appLang,
            onAttachPhoto = onAttachPhoto,
            onViewPhoto = onViewPhoto,
            onToggleRecordAudio = onToggleRecordAudio,
            onTogglePlayAudio = onTogglePlayAudio
        )
    }
}
