package com.arballcompass.ui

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Public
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AltitudeUnit
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.NorthMode
import com.arballcompass.model.SphereTheme
import com.arballcompass.model.UiVisualMode
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Settings bottom sheet supporting Light / White (default) and Night-Vision Red modes.
 * Configures North Reference, Horizon Cities & Peaks, Target City Sight Lines,
 * Qibla & Celestial AR layers, Custom Waypoints, Radar/Arrows/Haptics/Clinometer, FOV, and Units.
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val nightRed = settings.uiVisualMode == UiVisualMode.NIGHT_VISION_RED

    val sheetBg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val cardSoft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val dividerColor = if (nightRed) NightRedBorder else Color(0xFFE2E8F0)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary

    var cityQuery by remember { mutableStateOf("") }
    var isResolvingCity by remember { mutableStateOf(false) }
    var cityError by remember { mutableStateOf<String?>(null) }

    val offlineSuggestions = remember(cityQuery, settings.trackedCities) {
        val trackedNames = settings.trackedCities.map { it.name.lowercase(Locale.US) }.toSet()
        val lastToken = cityQuery.substringAfterLast(",").trim()
        WorldCitiesDatabase.searchOffline(lastToken, limit = 6)
            .filter { it.name.lowercase(Locale.US) !in trackedNames }
    }

    fun addCitiesFromInput() {
        val raw = cityQuery.trim()
        if (raw.isEmpty() || isResolvingCity) return
        val tokens = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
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
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Compass Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    Text(
                        text = "North mode, AR layers, horizon cities, waypoints & tools",
                        fontSize = 12.sp,
                        color = inkSub
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Settings", tint = inkSub)
                }
            }

            // SECTION 1: North Reference
            SettingsSectionHeader("NORTH REFERENCE", inkSub)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NorthModeCard(
                    mode = NorthMode.TRUE_NORTH,
                    subtitle = "Geographic pole via GPS",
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
                    subtitle = "Raw Earth magnetic field",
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
                Text("Local Magnetic Declination", color = inkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = if (location.hasFix) OrientationMath.formatDeclination(location.declinationDegrees) else "Waiting for GPS",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 2: Horizon Cities & Mountain Peaks
            SettingsSectionHeader("HORIZON CITIES & PEAKS", inkSub)

            SettingsToggleRow(
                title = "Show Horizon Cities",
                subtitle = "Display nearby cities along the horizon with distance",
                checked = settings.showHorizonCities,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showHorizonCities = it)) }
            )

            SettingsToggleRow(
                title = "Show Famous Peaks & Mountains",
                subtitle = "Display mountain summits and peak elevations on the horizon",
                checked = settings.showMountainPeaks,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showMountainPeaks = it)) }
            )

            if (settings.showHorizonCities || settings.showMountainPeaks) {
                val rangeText = GeoMath.formatDistance(settings.horizonRangeKm.toDouble(), settings.distanceUnit)
                val countSuffix = if (location.hasFix) " • $horizonCitiesInRangeCount in range" else ""

                SettingsSliderRow(
                    title = "Horizon Distance Range",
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
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 3: Target City Sight Lines
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader("TARGET CITY SIGHT LINES", inkSub)
                if (settings.trackedCities.size >= 2) {
                    TextButton(onClick = { onSettingsChanged(settings.copy(trackedCities = emptyList())) }) {
                        Text("Clear All", color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = "Add one or more cities or peaks to project a straight 3D line from you to each destination with its distance.",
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
                    placeholder = { Text("e.g. Makkah, Erbil, London", fontSize = 13.sp, color = InkMuted) },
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
                        Text("Add", fontWeight = FontWeight.Bold)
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
                            Text("${suggestion.name} (${suggestion.country})", color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
                            val bearing = GeoMath.initialBearingDeg(location.latitude, location.longitude, city.latitude, city.longitude).roundToInt() % 360
                            String.format(
                                Locale.US,
                                "%03d° %s  •  %s",
                                bearing,
                                OrientationMath.azimuthToCardinal(bearing.toFloat()),
                                GeoMath.formatDistance(dist, settings.distanceUnit)
                            )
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
                                        text = if (city.country.isNotBlank()) "${city.name}, ${city.country}" else city.name,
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

            // SECTION 4: Custom Saved Waypoints
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader("SAVED WAYPOINTS", inkSub)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSaveWaypoint()
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pin Spot", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (settings.customWaypoints.isEmpty()) {
                Text(
                    text = "No waypoints saved yet. Tap \"Pin Spot\" to save your parked car, camp, or custom coordinates.",
                    color = inkSub,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.customWaypoints.forEach { wp ->
                        val summary = if (location.hasFix) {
                            val dist = GeoMath.distanceKm(location.latitude, location.longitude, wp.latitude, wp.longitude)
                            val bearing = GeoMath.initialBearingDeg(location.latitude, location.longitude, wp.latitude, wp.longitude).roundToInt() % 360
                            String.format(Locale.US, "%03d°  •  %s", bearing, GeoMath.formatDistance(dist, settings.distanceUnit))
                        } else {
                            String.format(Locale.US, "%.4f°, %.4f°", wp.latitude, wp.longitude)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (nightRed) cardSoft else Color(0xFFEEF2FF))
                                .border(1.dp, if (nightRed) NightRedBorder else Color(0xFFC7D2FE), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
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
                                onClick = {
                                    onSettingsChanged(
                                        settings.copy(customWaypoints = settings.customWaypoints.filterNot { it.id == wp.id })
                                    )
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove ${wp.name}", tint = inkSub, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)

            // SECTION 5: AR Navigation & Celestial Layers
            SettingsSectionHeader("AR NAVIGATION & CELESTIAL LAYERS", inkSub)

            SettingsToggleRow(
                title = "Qibla AR Sight-Line",
                subtitle = "Project an emerald straight line toward the Kaaba with haptic lock",
                checked = settings.qiblaModeEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(qiblaModeEnabled = it)) }
            )

            SettingsToggleRow(
                title = "Sun & Moon AR Path",
                subtitle = "Display today's 3D Sun arc (sunrise to sunset) and Moon phase",
                checked = settings.showSunMoonPath,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showSunMoonPath = it)) }
            )

            SettingsToggleRow(
                title = "Off-Screen Target Arrows",
                subtitle = "Show left/right edge arrows guiding you toward off-screen targets",
                checked = settings.showOffScreenArrows,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showOffScreenArrows = it)) }
            )

            SettingsToggleRow(
                title = "Mini 360° Polar Radar",
                subtitle = "Compact circular radar showing all horizon & target directions",
                checked = settings.showMiniRadar,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showMiniRadar = it)) }
            )

            SettingsToggleRow(
                title = "Haptic Target Lock-On",
                subtitle = "Subtle vibration click when reticle aligns with Qibla, target, or North",
                checked = settings.hapticLockEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(hapticLockEnabled = it)) }
            )

            SettingsToggleRow(
                title = "Clinometer & Height Estimator",
                subtitle = "Display live slope angle, grade %, bubble level, and height calculator",
                checked = settings.showClinometer,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showClinometer = it)) }
            )

            HorizontalDivider(color = dividerColor)

            // SECTION 6: Visual Mode & 3D Sphere Appearance
            SettingsSectionHeader("APPEARANCE & 3D SPHERE", inkSub)

            SegmentedOptionRow(
                label = "Visual Theme Mode",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SphereTheme.entries.forEach { theme ->
                    val selected = settings.sphereTheme == theme
                    val themeColor = Color(theme.accentHex)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) themeColor.copy(alpha = 0.14f) else cardSoft)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) themeColor else dividerColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSettingsChanged(settings.copy(sphereTheme = theme)) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(themeColor))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = theme.displayName.substringAfter(" "),
                            color = if (selected) ink else inkSub,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            SettingsSliderRow(
                title = "Sphere Grid Opacity",
                valueLabel = "${(settings.gridOpacity * 100).roundToInt()}%",
                value = settings.gridOpacity,
                valueRange = 0.25f..1.0f,
                ink = ink,
                onValueChange = { onSettingsChanged(settings.copy(gridOpacity = it)) }
            )

            SettingsToggleRow(
                title = "Live AR Camera View",
                subtitle = "See the real horizon through the camera behind the sphere",
                checked = settings.arCameraEnabled,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(arCameraEnabled = it)) }
            )

            SettingsToggleRow(
                title = "Elevation Latitude Rings",
                subtitle = "Show ±15° to ±75° rings and Zenith / Nadir caps",
                checked = settings.showElevationRings,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showElevationRings = it)) }
            )

            SettingsToggleRow(
                title = "Horizon Degree Labels",
                subtitle = "Display 0° to 330° labels along the horizon",
                checked = settings.showDegreeLabels,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showDegreeLabels = it)) }
            )

            SettingsToggleRow(
                title = "Secondary North Marker (MN / TN)",
                subtitle = "Show offset diamond for the alternate North pole",
                checked = settings.showSecondaryNorthMarker,
                ink = ink,
                inkSub = inkSub,
                onCheckedChange = { onSettingsChanged(settings.copy(showSecondaryNorthMarker = it)) }
            )

            HorizontalDivider(color = dividerColor)

            // SECTION 7: Camera FOV & Smoothing
            SettingsSectionHeader("CAMERA FOV & SENSOR SMOOTHING", inkSub)

            SettingsToggleRow(
                title = "Auto-Match Camera FOV",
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
                title = "Sensor Responsiveness",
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

            // SECTION 8: Units
            SettingsSectionHeader("COORDINATES & UNITS", inkSub)

            SegmentedOptionRow(
                label = "Coordinate Format",
                options = CoordinateFormat.entries.map { it.displayName },
                selectedIndex = CoordinateFormat.entries.indexOf(settings.coordinateFormat),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(coordinateFormat = CoordinateFormat.entries[idx]))
                }
            )

            SegmentedOptionRow(
                label = "Distance Unit",
                options = DistanceUnit.entries.map { "${it.displayName} (${it.symbol})" },
                selectedIndex = DistanceUnit.entries.indexOf(settings.distanceUnit),
                cardSoft = cardSoft,
                borderDefault = dividerColor,
                ink = ink,
                inkSub = inkSub,
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(distanceUnit = DistanceUnit.entries[idx]))
                }
            )

            SegmentedOptionRow(
                label = "Altitude Unit",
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
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp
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
    val bg = if (selected) accentColor.copy(alpha = 0.12f) else cardSoft
    val border = if (selected) accentColor else borderDefault

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = if (mode == NorthMode.TRUE_NORTH) Icons.Rounded.Public else Icons.Rounded.Explore,
            contentDescription = mode.displayName,
            tint = if (selected) accentColor else inkSub,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = mode.displayName, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, color = inkSub, fontSize = 11.sp, lineHeight = 14.sp)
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = inkSub, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                text = valueLabel,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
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
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { index, text ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.14f) else cardSoft)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else borderDefault,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelected(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = if (isSelected) ink else inkSub,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
