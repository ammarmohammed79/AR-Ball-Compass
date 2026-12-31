package com.arballcompass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PanoramaHorizontal
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.V180ProMath
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassProfile
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Reusable searchable 30-Language Picker Dialog for both App UI Language and Place/City Names Language.
 */
@Composable
fun LanguagePickerDialog(
    title: String,
    items: List<Triple<String, String, String>>, // (isoCode, nativeLabel, englishName)
    selectedIsoCode: String,
    appLang: AppLanguage,
    nightRed: Boolean,
    onSelectIso: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val accent = MaterialTheme.colorScheme.primary

    var query by remember { mutableStateOf("") }
    val filtered = remember(query, items) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) items
        else items.filter { (iso, native, en) ->
            iso.lowercase(Locale.ROOT).contains(q) ||
                native.lowercase(Locale.ROOT).contains(q) ||
                en.lowercase(Locale.ROOT).contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(1.2.dp, border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(AppStrings.pick(appLang, "Search 30 languages...", "ابحث بين 30 لغة..."), fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filtered.forEach { (iso, nativeLabel, englishName) ->
                    val selected = iso == selectedIsoCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.14f) else softBg)
                            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else border, RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectIso(iso)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nativeLabel, color = ink, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
                            Text("$englishName • ${iso.uppercase(Locale.US)}", color = muted, fontSize = 11.sp)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * #8 & #5 One-Tap Smart Profiles + Custom User Profiles Floating Quick Dock Panel.
 */
@Composable
fun SmartProfilesPanel(
    activeProfile: CompassProfile?,
    activeCustomProfileId: String? = null,
    customProfiles: List<com.arballcompass.model.CustomProfile> = emptyList(),
    appLang: AppLanguage,
    nightRed: Boolean,
    onSelectProfile: (CompassProfile?) -> Unit,
    onSelectCustomProfile: (com.arballcompass.model.CustomProfile) -> Unit = {},
    onSaveCustomProfile: (String) -> Unit = {},
    onDeleteCustomProfile: (String) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.96f) else LightSurfaceWhite.copy(alpha = 0.96f)
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    var showCreateInput by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    AppStrings.pick(appLang, "Smart Profiles", "الأوضاع الذكية الجاهزة"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .clickable { showCreateInput = !showCreateInput }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        AppStrings.pick(appLang, "+ Save", "+ حفظ"),
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (showCreateInput) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    placeholder = { Text(AppStrings.pick(appLang, "Profile name...", "اسم البروفيل..."), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newProfileName.isNotBlank()) {
                            onSaveCustomProfile(newProfileName.trim())
                            newProfileName = ""
                            showCreateInput = false
                        }
                    },
                    enabled = newProfileName.isNotBlank(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(AppStrings.pick(appLang, "Save", "حفظ"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Off (Standard / Manual Mode) option
        val isOff = activeProfile == null && activeCustomProfileId == null
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isOff) accent.copy(alpha = 0.14f) else softBg)
                .border(if (isOff) 1.5.dp else 1.dp, if (isOff) accent else border, RoundedCornerShape(12.dp))
                .clickable { onSelectProfile(null) }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppStrings.pick(appLang, "Off", "إيقاف (Off)"),
                    color = ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = AppStrings.pick(appLang, "Standard default compass & manual settings", "الوضع الافتراضي العادي وإعداداتك اليدوية"),
                    color = muted,
                    fontSize = 10.sp
                )
            }
            if (isOff) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }

        CompassProfile.entries.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { profile ->
                    val selected = activeProfile == profile && activeCustomProfileId == null
                    val icon = when (profile) {
                        CompassProfile.CITY_DRIVE -> Icons.Rounded.DirectionsCar
                        CompassProfile.HIKING -> Icons.Rounded.Terrain
                        CompassProfile.ASTRONOMY -> Icons.Rounded.NightsStay
                        CompassProfile.SURVEYOR -> Icons.Rounded.Straighten
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.14f) else softBg)
                            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else border, RoundedCornerShape(12.dp))
                            .clickable { onSelectProfile(profile) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) accent else muted, modifier = Modifier.size(15.dp))
                            Text(
                                text = AppStrings.pick(appLang, profile.displayName, profile.arabicName),
                                color = ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = AppStrings.pick(appLang, profile.subtitleEn, profile.subtitleAr),
                            color = muted,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (customProfiles.isNotEmpty()) {
            HorizontalDivider(color = border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                customProfiles.forEach { cp ->
                    val sel = activeCustomProfileId == cp.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.16f) else softBg)
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else border, RoundedCornerShape(10.dp))
                            .clickable { onSelectCustomProfile(cp) }
                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            cp.name,
                            color = if (sel) ink else muted,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                        IconButton(
                            onClick = { onDeleteCustomProfile(cp.id) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete", tint = muted, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * #5 Barometric Altimeter & Atmospheric Pressure Weather Trend Panel.
 */
@Composable
fun BarometerPanel(
    uiState: CompassUiState,
    settings: CompassSettings,
    pressureHistory: List<V180ProMath.PressureSample>,
    appLang: AppLanguage,
    nightRed: Boolean,
    onUpdateQnh: (Float) -> Unit,
    onSyncQnhToGps: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.96f) else LightSurfaceWhite.copy(alpha = 0.96f)
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    AppStrings.pick(appLang, "Barometric Altimeter & Weather", "الارتفاع البارومتري والطقس"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(16.dp))
            }
        }

        val pressure = uiState.pressureHpa
        if (!uiState.hasBarometer || pressure == null) {
            Text(
                text = AppStrings.pick(
                    appLang,
                    "No hardware barometer sensor detected on this device. GPS altitude remains active.",
                    "لا يتوفر حساس ضغط جوي (بارومتر) في هذا الجهاز. ارتفاع GPS يعمل بشكل طبيعي."
                ),
                color = muted,
                fontSize = 12.sp
            )
            return@Column
        }

        val baroAltM = V180ProMath.pressureToAltitudeMeters(
            pressureHpa = pressure.toDouble(),
            seaLevelQnhHpa = settings.baroSeaLevelQnhHpa.toDouble()
        )
        val trendAnalysis = remember(pressureHistory) { V180ProMath.analyzePressureTrend(pressureHistory) }
        val trendColor = when (trendAnalysis.trend) {
            V180ProMath.PressureTrend.RISING_FAIR -> GpsGreen
            V180ProMath.PressureTrend.STEADY -> accent
            V180ProMath.PressureTrend.FALLING_CHANGE -> WarnAmber
            V180ProMath.PressureTrend.RAPID_DROP_STORM -> NorthRed
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg)
                    .padding(10.dp)
            ) {
                Text(AppStrings.pick(appLang, "Pressure", "الضغط الجوي"), color = muted, fontSize = 10.sp)
                Text(
                    text = String.format(Locale.US, "%.1f hPa", pressure),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg)
                    .padding(10.dp)
            ) {
                Text(AppStrings.pick(appLang, "Baro Altitude", "الارتفاع البارومتري"), color = muted, fontSize = 10.sp)
                Text(
                    text = OrientationMath.formatAltitude(baroAltM, settings.altitudeUnit),
                    color = accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Weather trend pill + sparkline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(trendColor.copy(alpha = 0.12f))
                .border(1.dp, trendColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, trendAnalysis.trend.labelEn, trendAnalysis.trend.labelAr),
                color = if (nightRed) NightRedInk else trendColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format(Locale.US, "%+.2f hPa/h", trendAnalysis.deltaHpaPerHour),
                color = muted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        if (pressureHistory.size >= 2) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(softBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val minP = pressureHistory.minOf { it.pressureHpa } - 0.2f
                val maxP = pressureHistory.maxOf { it.pressureHpa } + 0.2f
                val range = (maxP - minP).coerceAtLeast(0.5f)
                val path = Path()
                pressureHistory.forEachIndexed { idx, s ->
                    val x = (idx.toFloat() / (pressureHistory.lastIndex).coerceAtLeast(1)) * size.width
                    val y = size.height - ((s.pressureHpa - minP) / range) * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = accent, style = Stroke(width = 2.2.dp.toPx()))
            }
        }

        // QNH calibration row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "QNH %.1f", settings.baroSeaLevelQnhHpa),
                color = muted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = { onUpdateQnh((settings.baroSeaLevelQnhHpa - 1f).coerceIn(870f, 1085f)) },
                shape = RoundedCornerShape(8.dp)
            ) { Text("-1", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { onUpdateQnh((settings.baroSeaLevelQnhHpa + 1f).coerceIn(870f, 1085f)) },
                shape = RoundedCornerShape(8.dp)
            ) { Text("+1", fontSize = 11.sp) }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onSyncQnhToGps,
                enabled = uiState.location.hasFix,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(AppStrings.pick(appLang, "Sync GPS", "معايرة GPS"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * #7 Visual AR Stadia Rangefinder / Height Estimator — Full-Screen Bracket Reticle Overlay (No GPS Needed).
 */
@Composable
fun StadiaRangefinderOverlay(
    spanFraction: Float,
    nightRed: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (nightRed) NightRedInk else Color(0xFF38BDF8)
    val accentTick = if (nightRed) NightRedInk else Color(0xFFFDE047)
    Canvas(modifier = modifier.fillMaxSize()) {
        val cy = size.height * 0.5f
        val halfSpanPx = (size.height * spanFraction.coerceIn(0.04f, 0.78f)) * 0.5f
        val topY = cy - halfSpanPx
        val botY = cy + halfSpanPx
        val cx = size.width * 0.5f
        val barHalfW = size.width * 0.24f
        val strokePx = 2.5.dp.toPx()

        // Vertical guide line
        drawLine(
            color = lineColor.copy(alpha = 0.65f),
            start = Offset(cx, topY),
            end = Offset(cx, botY),
            strokeWidth = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
        // Top & Bottom horizontal bracket bars
        drawLine(accentTick, Offset(cx - barHalfW, topY), Offset(cx + barHalfW, topY), strokeWidth = strokePx)
        drawLine(accentTick, Offset(cx - barHalfW, botY), Offset(cx + barHalfW, botY), strokeWidth = strokePx)
        // Corner ticks
        val tick = 10.dp.toPx()
        drawLine(accentTick, Offset(cx - barHalfW, topY), Offset(cx - barHalfW, topY + tick), strokeWidth = strokePx)
        drawLine(accentTick, Offset(cx + barHalfW, topY), Offset(cx + barHalfW, topY + tick), strokeWidth = strokePx)
        drawLine(accentTick, Offset(cx - barHalfW, botY), Offset(cx - barHalfW, botY - tick), strokeWidth = strokePx)
        drawLine(accentTick, Offset(cx + barHalfW, botY), Offset(cx + barHalfW, botY - tick), strokeWidth = strokePx)
    }
}

/**
 * #7 Visual AR Stadia Rangefinder Floating Controls Panel.
 */
@Composable
fun StadiaRangefinderPanel(
    verticalFovDeg: Float,
    zoomRatio: Float,
    spanFraction: Float,
    onSpanFractionChanged: (Float) -> Unit,
    appLang: AppLanguage,
    nightRed: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.96f) else LightSurfaceWhite.copy(alpha = 0.96f)
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    var estimateHeightMode by remember { mutableStateOf(false) }
    var knownHeightM by remember { mutableDoubleStateOf(1.70) }
    var knownDistanceM by remember { mutableDoubleStateOf(15.0) }

    val angularSpanDeg = V180ProMath.fractionToAngularSpanDeg(
        screenHeightFraction = spanFraction.toDouble(),
        verticalFovDeg = verticalFovDeg.toDouble(),
        zoomRatio = zoomRatio.toDouble()
    )
    val resultMeters = if (estimateHeightMode) {
        V180ProMath.stadiaHeightMeters(knownDistanceM, angularSpanDeg)
    } else {
        V180ProMath.stadiaDistanceMeters(knownHeightM, angularSpanDeg)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    AppStrings.pick(appLang, "AR Stadia Rangefinder", "مقياس المسافة والارتفاع البصري"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    AppStrings.pick(appLang, "Bracket object top & bottom • No GPS needed", "طابق الخطين على أعلى وأسفل الجسم • بدون GPS"),
                    color = muted,
                    fontSize = 10.sp
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(16.dp))
            }
        }

        // Mode switcher: Distance vs Height
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                false to AppStrings.pick(appLang, "Distance", "حساب المسافة"),
                true to AppStrings.pick(appLang, "Height", "حساب الارتفاع")
            ).forEach { (isHeight, label) ->
                val sel = estimateHeightMode == isHeight
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) accent else softBg)
                        .border(1.dp, if (sel) accent else border, RoundedCornerShape(9.dp))
                        .clickable { estimateHeightMode = isHeight }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (sel) Color.White else ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Big live readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(softBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (estimateHeightMode) {
                    AppStrings.pick(appLang, "Estimated Height", "الارتفاع التقديري")
                } else {
                    AppStrings.pick(appLang, "Estimated Distance", "المسافة التقديرية")
                },
                color = muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = String.format(Locale.US, "%.2f m  (%.1f°)", resultMeters, angularSpanDeg),
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }

        // Bracket size slider
        Slider(
            value = spanFraction,
            onValueChange = onSpanFractionChanged,
            valueRange = 0.05f..0.75f
        )

        if (!estimateHeightMode) {
            // Known target height presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                V180ProMath.StadiaPreset.entries.forEach { preset ->
                    val sel = abs(knownHeightM - preset.heightMeters) < 0.05
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) accent else softBg)
                            .border(1.dp, if (sel) accent else border, RoundedCornerShape(8.dp))
                            .clickable { knownHeightM = preset.heightMeters }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = AppStrings.pick(appLang, preset.labelEn, preset.labelAr),
                            color = if (sel) Color.White else ink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            // Known distance quick adjuster
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${AppStrings.pick(appLang, "Known Distance", "المسافة المعروفة")}: ${String.format(Locale.US, "%.0f m", knownDistanceM)}",
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(-10.0, -1.0, 1.0, 10.0).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(softBg)
                                .border(1.dp, border, RoundedCornerShape(7.dp))
                                .clickable { knownDistanceM = (knownDistanceM + delta).coerceIn(1.0, 500.0) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (delta > 0) "+${delta.toInt()}" else "${delta.toInt()}",
                                color = ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * #6 360° Interactive Horizon Panorama Strip Dialog — flat scrollable 360° explorer showing
 * live camera FOV window, Cities, Mountain Peaks, Landmarks, Airports, Qibla, Tracked Targets, and Sun/Moon.
 */
@Composable
fun HorizonPanoramaDialog(
    cameraTrueAzimuthDeg: Float,
    cameraFovDeg: Float,
    markers: List<ResolvedCityMarker>,
    celestialSnapshot: CelestialMath.CelestialSnapshot?,
    settings: CompassSettings,
    nightRed: Boolean,
    onTrackMarker: (ResolvedCityMarker) -> Unit,
    onOpenInMaps: (ResolvedCityMarker) -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val cityLang = settings.cityNameLanguage
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    var viewCenterAz by remember { mutableFloatStateOf(cameraTrueAzimuthDeg) }
    var followLive by remember { mutableStateOf(true) }
    var selectedMarker by remember { mutableStateOf<ResolvedCityMarker?>(null) }

    val centerAz = if (followLive) cameraTrueAzimuthDeg else viewCenterAz
    val visibleSpanDeg = 180f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(1.2.dp, border, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PanoramaHorizontal, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "360° Horizon Panorama", "بانوراما الأفق 360°"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${GeoMath.formatHeading(centerAz, settings.angleUnit)} ${OrientationMath.azimuthToCardinal(centerAz)} • ${markers.size} ${AppStrings.pick(appLang, "markers", "معلم")}",
                            color = muted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (followLive) accent else softBg)
                            .border(1.dp, if (followLive) accent else border, RoundedCornerShape(9.dp))
                            .clickable {
                                followLive = true
                                viewCenterAz = cameraTrueAzimuthDeg
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            AppStrings.pick(appLang, "Sync Live", "تزامن حي"),
                            color = if (followLive) Color.White else ink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                    }
                }
            }

            // Interactive 360° Panorama Skyline Canvas (drag left/right to pan all 360°)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (nightRed) Color(0xFF140505) else Color(0xFF0F172A))
                    .border(1.dp, border, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            followLive = false
                            val degPerPx = visibleSpanDeg / size.width.coerceAtLeast(1)
                            viewCenterAz = OrientationMath.normalizeDegrees(viewCenterAz - dragAmount * degPerPx)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val horizonY = h * 0.68f

                    // Horizon baseline
                    drawLine(
                        color = if (nightRed) Color(0x66FF4444) else Color(0x8838BDF8),
                        start = Offset(0f, horizonY),
                        end = Offset(w, horizonY),
                        strokeWidth = 1.6.dp.toPx()
                    )

                    // Live camera FOV highlight window
                    val camDelta = GeoMath.signedAzimuthDiffDeg(centerAz, cameraTrueAzimuthDeg)
                    val fovLeftX = w * 0.5f + ((camDelta - cameraFovDeg * 0.5f) / visibleSpanDeg) * w
                    val fovWidthPx = (cameraFovDeg / visibleSpanDeg) * w
                    drawRect(
                        color = if (nightRed) Color(0x28FF3B3B) else Color(0x2638BDF8),
                        topLeft = Offset(fovLeftX, 0f),
                        size = Size(fovWidthPx, h)
                    )

                    // Degree ticks every 15°
                    for (deg in 0 until 360 step 15) {
                        val delta = GeoMath.signedAzimuthDiffDeg(centerAz, deg.toFloat())
                        if (abs(delta) > visibleSpanDeg * 0.52f) continue
                        val x = w * 0.5f + (delta / visibleSpanDeg) * w
                        val isCardinal = deg % 90 == 0
                        val tickH = if (isCardinal) 14.dp.toPx() else 7.dp.toPx()
                        drawLine(
                            color = if (deg == 0) NorthRed else if (isCardinal) Color.White else Color(0x6694A3B8),
                            start = Offset(x, horizonY - tickH * 0.5f),
                            end = Offset(x, horizonY + tickH * 0.5f),
                            strokeWidth = if (isCardinal) 2.2.dp.toPx() else 1.dp.toPx()
                        )
                    }

                    // Sun & Moon dots
                    celestialSnapshot?.let { cel ->
                        val sunDelta = GeoMath.signedAzimuthDiffDeg(centerAz, cel.sun.azimuthDeg)
                        if (abs(sunDelta) <= visibleSpanDeg * 0.52f) {
                            val sx = w * 0.5f + (sunDelta / visibleSpanDeg) * w
                            val sy = (horizonY - (cel.sun.altitudeDeg / 70f) * (horizonY - 16f)).coerceIn(14f, h - 14f)
                            drawCircle(Color(0x55F59E0B), radius = 12.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(Color(0xFFFBBF24), radius = 6.dp.toPx(), center = Offset(sx, sy))
                        }
                        val moonDelta = GeoMath.signedAzimuthDiffDeg(centerAz, cel.moon.position.azimuthDeg)
                        if (abs(moonDelta) <= visibleSpanDeg * 0.52f) {
                            val mx = w * 0.5f + (moonDelta / visibleSpanDeg) * w
                            val my = (horizonY - (cel.moon.position.altitudeDeg / 70f) * (horizonY - 16f)).coerceIn(14f, h - 14f)
                            drawCircle(Color(0xFF93C5FD), radius = 5.dp.toPx(), center = Offset(mx, my))
                        }
                    }

                    // Plot all visible markers (Peaks plotted above horizon, tracked cities in red)
                    markers.forEach { m ->
                        val delta = GeoMath.signedAzimuthDiffDeg(centerAz, m.trueBearingDeg)
                        if (abs(delta) > visibleSpanDeg * 0.52f) return@forEach
                        val x = w * 0.5f + (delta / visibleSpanDeg) * w
                        val elevOffset = if (m.kind == MarkerKind.HORIZON_PEAK) {
                            (m.trueElevationDeg.coerceIn(1f, 30f) / 30f) * (horizonY * 0.55f)
                        } else {
                            (m.elevationDeg.coerceIn(2f, 24f) / 30f) * (horizonY * 0.42f)
                        }
                        val y = (horizonY - elevOffset).coerceIn(18f, horizonY - 4f)
                        val dotColor = when (m.kind) {
                            MarkerKind.TRACKED_CITY -> NorthRed
                            MarkerKind.QIBLA -> Color(0xFF10B981)
                            MarkerKind.HORIZON_PEAK -> Color(0xFFF59E0B)
                            MarkerKind.HORIZON_LANDMARK -> Color(0xFFA855F7)
                            MarkerKind.HORIZON_AIRPORT -> Color(0xFF06B6D4)
                            MarkerKind.HORIZON_WATER -> Color(0xFF22D3EE)
                            MarkerKind.HORIZON_NATURE -> Color(0xFF4ADE80)
                            else -> Color(0xFF38BDF8)
                        }
                        drawLine(dotColor.copy(alpha = 0.45f), Offset(x, horizonY), Offset(x, y), strokeWidth = 1.dp.toPx())
                        drawCircle(Color.White, radius = if (m == selectedMarker) 6.dp.toPx() else 4.dp.toPx(), center = Offset(x, y))
                        drawCircle(dotColor, radius = if (m == selectedMarker) 4.5.dp.toPx() else 3.dp.toPx(), center = Offset(x, y))
                    }
                }

                // Cardinal labels N / E / S / W overlay
                listOf(0f to "N", 90f to "E", 180f to "S", 270f to "W").forEach { (deg, lbl) ->
                    val delta = GeoMath.signedAzimuthDiffDeg(centerAz, deg)
                    if (abs(delta) <= visibleSpanDeg * 0.46f) {
                        val bias = ((delta / (visibleSpanDeg * 0.5f))).coerceIn(-0.95f, 0.95f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                val leftWeight = ((bias + 1f) * 0.5f).coerceIn(0.02f, 0.98f)
                                Spacer(modifier = Modifier.weight(leftWeight))
                                Text(
                                    text = lbl,
                                    color = if (deg == 0f) NorthRed else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.weight((1f - leftWeight).coerceAtLeast(0.02f)))
                            }
                        }
                    }
                }
            }

            // Interactive horizontal marker pills sorted by proximity to current centerAz
            val sortedMarkers = remember(markers, centerAz) {
                markers.sortedBy { GeoMath.angularDiffDeg(centerAz, it.trueBearingDeg) }.take(24)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sortedMarkers.forEach { m ->
                    val isSel = selectedMarker?.city?.name == m.city.name
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) accent.copy(alpha = 0.16f) else softBg)
                            .border(if (isSel) 1.5.dp else 1.dp, if (isSel) accent else border, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedMarker = m
                                followLive = false
                                viewCenterAz = m.trueBearingDeg
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = m.city.displayName(cityLang),
                            color = ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${GeoMath.formatHeading(m.trueBearingDeg, settings.angleUnit)} • ${GeoMath.formatDistance(m.distanceKm, settings.distanceUnit)}",
                            color = muted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Selected marker quick actions
            selectedMarker?.let { sel ->
                HorizontalDivider(color = border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sel.city.displayName(cityLang), color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${GeoMath.formatHeading(sel.trueBearingDeg, settings.angleUnit)} • ${GeoMath.formatDistance(sel.distanceKm, settings.distanceUnit)}",
                            color = accent,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            onTrackMarker(sel)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(AppStrings.pick(appLang, "Track Red Line", "خط أحمر"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onOpenInMaps(sel) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(AppStrings.pick(appLang, "Map", "خريطة"), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
