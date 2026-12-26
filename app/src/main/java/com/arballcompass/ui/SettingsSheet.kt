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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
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
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NorthRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Light / White English Settings bottom sheet for AR Ball Compass.
 * Includes:
 * - True North vs Magnetic North with live GPS declination
 * - Horizon Cities display & configurable Horizon Distance Range (e.g. 600 km)
 * - Target City Sight Lines (add one or more cities to draw straight 3D lines from you to each city)
 * - 3D sphere visual controls, FOV calibration, motion smoothing, and units
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: CompassSettings,
    location: LocationInfo,
    horizonCitiesInRangeCount: Int,
    detectedCameraFovDeg: Float?,
    onSettingsChanged: (CompassSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary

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
                    val key = city.name.lowercase(Locale.US)
                    if (existingNames.add(key)) {
                        merged.add(city)
                    }
                }
                onSettingsChanged(settings.copy(trackedCities = merged))
                cityQuery = ""
            }
            cityError = if (notFound.isNotEmpty()) {
                "Could not find: ${notFound.joinToString(", ")}"
            } else {
                null
            }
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
        containerColor = LightSurfaceWhite,
        contentColor = InkPrimary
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
            // Sheet Header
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
                        color = InkPrimary
                    )
                    Text(
                        text = "North reference, horizon cities, target sight lines & sphere",
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Settings",
                        tint = InkSecondary
                    )
                }
            }

            // SECTION 1: North Reference (True North vs Magnetic North)
            SettingsSectionHeader("NORTH REFERENCE")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NorthModeCard(
                    mode = NorthMode.TRUE_NORTH,
                    subtitle = "Geographic pole via GPS",
                    selected = settings.northMode == NorthMode.TRUE_NORTH,
                    accentColor = Color(0xFF059669),
                    onClick = { onSettingsChanged(settings.copy(northMode = NorthMode.TRUE_NORTH)) },
                    modifier = Modifier.weight(1f)
                )
                NorthModeCard(
                    mode = NorthMode.MAGNETIC_NORTH,
                    subtitle = "Raw Earth magnetic field",
                    selected = settings.northMode == NorthMode.MAGNETIC_NORTH,
                    accentColor = Color(0xFFD97706),
                    onClick = { onSettingsChanged(settings.copy(northMode = NorthMode.MAGNETIC_NORTH)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightSurfaceSoft)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Local Magnetic Declination",
                    color = InkSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (location.hasFix) {
                        OrientationMath.formatDeclination(location.declinationDegrees)
                    } else {
                        "Waiting for GPS"
                    },
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // SECTION 2: Horizon Cities within Custom Distance Range
            SettingsSectionHeader("HORIZON CITIES & RANGE")

            SettingsToggleRow(
                title = "Show Horizon Cities",
                subtitle = "Display all cities on the horizon with distance within your range",
                checked = settings.showHorizonCities,
                onCheckedChange = { onSettingsChanged(settings.copy(showHorizonCities = it)) }
            )

            if (settings.showHorizonCities) {
                val rangeText = GeoMath.formatDistance(settings.horizonRangeKm.toDouble(), settings.distanceUnit)
                val countSuffix = if (location.hasFix) " • $horizonCitiesInRangeCount cities" else ""

                SettingsSliderRow(
                    title = "Horizon Distance Range",
                    valueLabel = "$rangeText$countSuffix",
                    value = settings.horizonRangeKm.coerceIn(50f, 5000f),
                    valueRange = 50f..5000f,
                    onValueChange = { rawKm ->
                        val snapped = ((rawKm / 50f).roundToInt() * 50f).coerceIn(50f, 5000f)
                        onSettingsChanged(settings.copy(horizonRangeKm = snapped))
                    }
                )

                // Quick range preset chips (including 600 km)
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
                                .background(if (isSelected) accent.copy(alpha = 0.14f) else LightSurfaceSoft)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { onSettingsChanged(settings.copy(horizonRangeKm = preset)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = GeoMath.formatDistance(preset.toDouble(), settings.distanceUnit),
                                color = if (isSelected) accent else InkSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // SECTION 3: Target City Sight Lines (Straight 3D line from user to selected city/cities)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsSectionHeader("TARGET CITY SIGHT LINES")
                if (settings.trackedCities.size >= 2) {
                    TextButton(
                        onClick = { onSettingsChanged(settings.copy(trackedCities = emptyList())) }
                    ) {
                        Text("Clear All", color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = "Add one or more cities to project a straight line from you to each city on the compass horizon with its distance.",
                color = InkSecondary,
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
                    onValueChange = {
                        cityQuery = it
                        cityError = null
                    },
                    placeholder = {
                        Text(
                            text = "e.g. Makkah, Erbil, London",
                            fontSize = 13.sp,
                            color = InkMuted
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocationCity,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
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
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add City",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Autocomplete suggestion chips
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
                                .background(Color(0xFFFFF1F2))
                                .border(1.dp, Color(0xFFFDA4AF), RoundedCornerShape(50))
                                .clickable { addCityDirect(suggestion) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${suggestion.name} (${suggestion.country})",
                                color = InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (cityError != null) {
                Text(
                    text = cityError!!,
                    color = NorthRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Active Tracked Target Cities List
            if (settings.trackedCities.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.trackedCities.forEach { city ->
                        val distanceAndBearing = if (location.hasFix) {
                            val dist = GeoMath.distanceKm(
                                location.latitude,
                                location.longitude,
                                city.latitude,
                                city.longitude
                            )
                            val bearing = GeoMath.initialBearingDeg(
                                location.latitude,
                                location.longitude,
                                city.latitude,
                                city.longitude
                            ).roundToInt() % 360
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
                                .background(Color(0xFFFFF1F2))
                                .border(1.dp, Color(0xFFFECDD3), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = Color(0xFFE11D48),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (city.country.isNotBlank()) "${city.name}, ${city.country}" else city.name,
                                        color = InkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = distanceAndBearing,
                                        color = Color(0xFFBE123C),
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onSettingsChanged(
                                        settings.copy(
                                            trackedCities = settings.trackedCities.filterNot {
                                                it.name.equals(city.name, ignoreCase = true)
                                            }
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove ${city.name}",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // SECTION 4: 3D Sphere Appearance
            SettingsSectionHeader("3D SPHERE APPEARANCE")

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
                            .background(if (selected) themeColor.copy(alpha = 0.14f) else LightSurfaceSoft)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) themeColor else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSettingsChanged(settings.copy(sphereTheme = theme)) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(themeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = theme.displayName.substringAfter(" "),
                            color = if (selected) InkPrimary else InkSecondary,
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
                onValueChange = { onSettingsChanged(settings.copy(gridOpacity = it)) }
            )

            SettingsToggleRow(
                title = "Live AR Camera View",
                subtitle = "See the real horizon through the camera behind the sphere",
                checked = settings.arCameraEnabled,
                onCheckedChange = { onSettingsChanged(settings.copy(arCameraEnabled = it)) }
            )

            SettingsToggleRow(
                title = "Elevation Latitude Rings",
                subtitle = "Show ±15° to ±75° rings and Zenith / Nadir caps",
                checked = settings.showElevationRings,
                onCheckedChange = { onSettingsChanged(settings.copy(showElevationRings = it)) }
            )

            SettingsToggleRow(
                title = "Horizon Degree Labels",
                subtitle = "Display 0° to 330° labels along the horizon",
                checked = settings.showDegreeLabels,
                onCheckedChange = { onSettingsChanged(settings.copy(showDegreeLabels = it)) }
            )

            SettingsToggleRow(
                title = "Secondary North Marker (MN / TN)",
                subtitle = "Show offset diamond for the alternate North pole",
                checked = settings.showSecondaryNorthMarker,
                onCheckedChange = { onSettingsChanged(settings.copy(showSecondaryNorthMarker = it)) }
            )

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // SECTION 5: AR Alignment & Sensor Smoothing
            SettingsSectionHeader("CAMERA FOV & SENSOR SMOOTHING")

            SettingsToggleRow(
                title = "Auto-Match Camera FOV",
                subtitle = detectedCameraFovDeg?.let {
                    String.format(Locale.US, "Detected lens vertical FOV: %.0f°", it)
                } ?: "Aligns 3D sphere perspective with rear camera lens",
                checked = settings.autoMatchCameraFov,
                onCheckedChange = { onSettingsChanged(settings.copy(autoMatchCameraFov = it)) }
            )

            if (!settings.autoMatchCameraFov) {
                SettingsSliderRow(
                    title = "Manual Sphere FOV",
                    valueLabel = "${settings.fovDegrees.roundToInt()}°",
                    value = settings.fovDegrees,
                    valueRange = 40f..90f,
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
                onValueChange = { onSettingsChanged(settings.copy(smoothingFactor = it)) }
            )

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // SECTION 6: Units & Coordinates
            SettingsSectionHeader("COORDINATES & UNITS")

            SegmentedOptionRow(
                label = "Coordinate Format",
                options = CoordinateFormat.entries.map { it.displayName },
                selectedIndex = CoordinateFormat.entries.indexOf(settings.coordinateFormat),
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(coordinateFormat = CoordinateFormat.entries[idx]))
                }
            )

            SegmentedOptionRow(
                label = "Distance Unit",
                options = DistanceUnit.entries.map { "${it.displayName} (${it.symbol})" },
                selectedIndex = DistanceUnit.entries.indexOf(settings.distanceUnit),
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(distanceUnit = DistanceUnit.entries[idx]))
                }
            )

            SegmentedOptionRow(
                label = "Altitude Unit",
                options = AltitudeUnit.entries.map { "${it.displayName} (${it.symbol})" },
                selectedIndex = AltitudeUnit.entries.indexOf(settings.altitudeUnit),
                onSelected = { idx ->
                    onSettingsChanged(settings.copy(altitudeUnit = AltitudeUnit.entries[idx]))
                }
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = InkMuted,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) accentColor.copy(alpha = 0.10f) else LightSurfaceSoft
    val border = if (selected) accentColor else Color(0xFFE2E8F0)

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
            tint = if (selected) accentColor else InkMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mode.displayName,
            color = InkPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = InkSecondary,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = InkSecondary, fontSize = 12.sp)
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
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, color = InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                text = valueLabel,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun SegmentedOptionRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, color = InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                        .background(if (isSelected) accent.copy(alpha = 0.12f) else LightSurfaceSoft)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else Color(0xFFE2E8F0),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelected(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = if (isSelected) InkPrimary else InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
