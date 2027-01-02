package com.arballcompass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.ProCoordinatesMath
import com.arballcompass.geo.V200ProMath
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.FieldLogEntry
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * #2 Bearing + Distance Forward Geodesic Projection Dialog.
 * Projects a new target coordinate from Current GPS or any saved Waypoint/City using bearing & distance,
 * then saves it offline or tracks it with a red sight-line on the AR horizon.
 */
@Composable
fun ProjectionDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    appLang: AppLanguage,
    nightRed: Boolean,
    onSaveWaypoint: (CustomWaypoint) -> Unit,
    onTrackCity: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val accent = MaterialTheme.colorScheme.primary

    data class OriginOption(val label: String, val lat: Double, val lon: Double)
    val origins = remember(uiState.location, settings.customWaypoints, settings.trackedCities, settings.parkedCarLocation) {
        buildList {
            if (uiState.location.hasFix) {
                add(
                    OriginOption(
                        AppStrings.pick(appLang, "Current GPS", "موقعي الحالي"),
                        uiState.location.latitude,
                        uiState.location.longitude
                    )
                )
            }
            settings.parkedCarLocation?.let {
                add(OriginOption(AppStrings.pick(appLang, "Parked Car", "موقع السيارة"), it.latitude, it.longitude))
            }
            settings.customWaypoints.take(6).forEach {
                add(OriginOption(it.name, it.latitude, it.longitude))
            }
            settings.trackedCities.take(4).forEach {
                add(OriginOption(it.displayName(settings.cityNameLanguage), it.latitude, it.longitude))
            }
            if (isEmpty()) {
                add(OriginOption("Baghdad (Ref)", 33.3152, 44.3661))
            }
        }
    }

    var selectedOriginIdx by remember { mutableIntStateOf(0) }
    val origin = origins.getOrElse(selectedOriginIdx) { origins.first() }
    var bearingInput by remember { mutableStateOf(String.format(Locale.US, "%.1f", uiState.displayAzimuthDeg)) }
    var distanceInput by remember { mutableStateOf("1000") }
    // 0 = m, 1 = km, 2 = mi, 3 = NM
    var unitIdx by remember { mutableIntStateOf(0) }
    var targetName by remember { mutableStateOf("") }

    val bearingVal = bearingInput.replace(",", ".").toDoubleOrNull()
    val distRaw = distanceInput.replace(",", ".").toDoubleOrNull()
    val distanceMeters = if (distRaw != null && distRaw > 0.0) {
        when (unitIdx) {
            0 -> distRaw
            1 -> distRaw * 1000.0
            2 -> distRaw * 1609.344
            else -> distRaw * 1852.0
        }
    } else null

    val projected = remember(origin, bearingVal, distanceMeters) {
        if (bearingVal != null && distanceMeters != null) {
            V200ProMath.projectDestination(origin.lat, origin.lon, bearingVal, distanceMeters)
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(1.2.dp, border, RoundedCornerShape(22.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        AppStrings.pick(appLang, "Bearing + Distance Projection", "حاسبة الإسقاط الجغرافي"),
                        color = ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        AppStrings.pick(appLang, "Compute exact destination coordinates from azimuth & range", "احسب إحداثيات هدف من الزاوية والمسافة وأضفه للأفق"),
                        color = muted,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            // Origin Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    AppStrings.pick(appLang, "Origin Point", "نقطة البداية"),
                    color = muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    origins.forEachIndexed { idx, opt ->
                        val sel = idx == selectedOriginIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) accent.copy(alpha = 0.16f) else softBg)
                                .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else border, RoundedCornerShape(50))
                                .clickable { selectedOriginIdx = idx }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                opt.label,
                                color = if (sel) ink else muted,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Bearing + Live Heading button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = bearingInput,
                    onValueChange = { bearingInput = it },
                    label = { Text(AppStrings.pick(appLang, "Bearing (°)", "الزاوية (°)"), fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { bearingInput = String.format(Locale.US, "%.1f", uiState.displayAzimuthDeg) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        String.format(Locale.US, "%.0f°", uiState.displayAzimuthDeg),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Distance + Units
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = distanceInput,
                    onValueChange = { distanceInput = it },
                    label = { Text(AppStrings.pick(appLang, "Distance", "المسافة"), fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                val units = listOf("m", "km", "mi", "NM")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    units.forEachIndexed { idx, u ->
                        val sel = unitIdx == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else softBg)
                                .border(1.dp, if (sel) accent else border, RoundedCornerShape(10.dp))
                                .clickable { unitIdx = idx }
                                .padding(horizontal = 9.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                u,
                                color = if (sel) Color.White else ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = targetName,
                onValueChange = { targetName = it },
                label = { Text(AppStrings.pick(appLang, "Target Label (optional)", "اسم الهدف (اختياري)"), fontSize = 12.sp) },
                placeholder = { Text("e.g. Ridge Point B", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Calculated Destination Preview
            if (projected != null) {
                val utm = remember(projected) { ProCoordinatesMath.latLonToUtm(projected.latitude, projected.longitude) }
                val plus = remember(projected) { ProCoordinatesMath.latLonToPlusCode(projected.latitude, projected.longitude) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(softBg)
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        AppStrings.pick(appLang, "Projected Destination", "إحداثيات الهدف المحسوبة"),
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%.6f°, %.6f°", projected.latitude, projected.longitude),
                        color = ink,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "UTM: $utm  •  Plus: $plus",
                        color = muted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f°", projected.initialBearingDeg)} ${OrientationMath.azimuthToCardinal(projected.initialBearingDeg.toFloat())}  •  ${GeoMath.formatDistance(projected.distanceMeters / 1000.0, settings.distanceUnit)}",
                        color = GpsGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val defaultLabel = targetName.trim().ifBlank {
                    String.format(Locale.US, "Proj %.0f° (%s)", projected.initialBearingDeg, GeoMath.formatDistance(projected.distanceMeters / 1000.0, settings.distanceUnit))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onTrackCity(
                                CityLocation(
                                    name = defaultLabel.take(32),
                                    country = "Projected",
                                    latitude = projected.latitude,
                                    longitude = projected.longitude
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(AppStrings.pick(appLang, "Track AR", "تتبع AR"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveWaypoint(
                                CustomWaypoint(
                                    id = UUID.randomUUID().toString(),
                                    name = defaultLabel.take(32),
                                    latitude = projected.latitude,
                                    longitude = projected.longitude,
                                    altitudeMeters = uiState.location.altitudeMeters
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(AppStrings.pick(appLang, "Save Pin", "حفظ نقطة"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * #3 Field Measurement Log Dialog + RFC-4180 CSV Export.
 * Captures instant timestamped readings (GPS, Heading, Pitch, Roll, Altitude, Pressure, Note)
 * into a persistent field log that can be exported to CSV for Excel / Google Sheets.
 */
@Composable
fun FieldLogDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    appLang: AppLanguage,
    nightRed: Boolean,
    onAddEntry: (FieldLogEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onTrackEntry: (FieldLogEntry) -> Unit,
    onExportCsv: () -> Unit,
    recordingTargetId: String? = null,
    playingAudioPath: String? = null,
    onAttachPhotoToEntry: (String) -> Unit = {},
    onViewPhoto: (String) -> Unit = {},
    onToggleRecordAudioForEntry: (String) -> Unit = {},
    onTogglePlayAudio: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val accent = MaterialTheme.colorScheme.primary

    var titleInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${AppStrings.pick(appLang, "Field Measurement Log", "دفتر القياسات الميدانية")} (${settings.fieldLogEntries.size})",
                        color = ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        AppStrings.pick(appLang, "Capture bearing, slope, GPS, photo & voice note • Export CSV", "سجّل الزاوية والميل والموقع مع صورة وصوت وصدّرها CSV"),
                        color = muted,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            // Live Capture Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(softBg)
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val baroPart = uiState.pressureHpa?.let { String.format(Locale.US, " • %.1f hPa", it) } ?: ""
                Text(
                    text = String.format(
                        Locale.US,
                        "HDG %.1f° • P %+.1f° • R %+.1f° • ALT %.0fm%s",
                        uiState.displayAzimuthDeg,
                        uiState.pitchDeg,
                        uiState.rollDeg,
                        uiState.location.altitudeMeters,
                        baroPart
                    ),
                    color = accent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        placeholder = { Text(AppStrings.pick(appLang, "Station / Title", "اسم النقطة"), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        placeholder = { Text(AppStrings.pick(appLang, "Note", "ملاحظة"), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val num = settings.fieldLogEntries.size + 1
                            val entry = FieldLogEntry(
                                id = UUID.randomUUID().toString(),
                                timestampMs = System.currentTimeMillis(),
                                title = titleInput.trim().ifBlank { "Reading #$num" }.take(36),
                                note = noteInput.trim().take(120),
                                latitude = uiState.location.latitude,
                                longitude = uiState.location.longitude,
                                altitudeMeters = uiState.location.altitudeMeters,
                                headingDeg = uiState.displayAzimuthDeg,
                                pitchDeg = uiState.pitchDeg,
                                rollDeg = uiState.rollDeg,
                                pressureHpa = uiState.pressureHpa
                            )
                            onAddEntry(entry)
                            titleInput = ""
                            noteInput = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.pick(appLang, "Capture Reading", "تسجيل القراءة"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = settings.fieldLogEntries.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider(color = border)

            if (settings.fieldLogEntries.isEmpty()) {
                Text(
                    AppStrings.pick(appLang, "No readings logged yet. Tap Capture Reading above to record your first field observation.", "لا توجد قياسات مسجّلة بعد. اضغط على تسجيل القراءة لحفظ أول رصد ميداني."),
                    color = muted,
                    fontSize = 12.sp
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    settings.fieldLogEntries.asReversed().forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .border(1.dp, border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeFmt.format(Date(entry.timestampMs)), color = muted, fontSize = 10.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(onClick = { onTrackEntry(entry) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = "Track", tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = NorthRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "HDG %.1f° • Pitch %+.1f° • Alt %.0fm%s",
                                    entry.headingDeg,
                                    entry.pitchDeg,
                                    entry.altitudeMeters,
                                    entry.pressureHpa?.let { String.format(Locale.US, " • %.1f hPa", it) } ?: ""
                                ),
                                color = accent,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(Locale.US, "%.5f°, %.5f°", entry.latitude, entry.longitude),
                                color = muted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, color = ink, fontSize = 11.sp)
                            }
                            // #9 Photo & Voice Note attachment controls
                            MediaAttachmentRow(
                                photoPath = entry.photoPath,
                                audioPath = entry.audioPath,
                                isRecordingThis = recordingTargetId == "log:${entry.id}",
                                isPlayingThis = entry.audioPath != null && playingAudioPath == entry.audioPath,
                                nightRed = nightRed,
                                appLang = appLang,
                                onAttachPhoto = { onAttachPhotoToEntry(entry.id) },
                                onViewPhoto = onViewPhoto,
                                onToggleRecordAudio = { onToggleRecordAudioForEntry(entry.id) },
                                onTogglePlayAudio = onTogglePlayAudio
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * #9 Circular Precision AR Aim Loupe overlay positioned near the top-center reticle.
 * Renders a magnified 0.5° vernier azimuth & pitch scale, live 0.1° precision readout,
 * nearest aligned horizon target inside the magnified FOV window, and a quick 2x/4x/6x magnification selector.
 */
@Composable
fun ArAimLoupeOverlay(
    uiState: CompassUiState,
    settings: CompassSettings,
    visibleMarkers: List<ResolvedCityMarker>,
    appLang: AppLanguage,
    nightRed: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var magLevel by remember { mutableIntStateOf(4) } // 2x, 4x, 6x
    val halfSpanDeg = when (magLevel) {
        2 -> 12f
        4 -> 6f
        else -> 3f
    }

    val ringBg = if (nightRed) Color(0xD6120202) else Color(0xCC0F172A)
    val ringBorder = if (nightRed) NightRedInk else Color(0xFF38BDF8)
    val tickColor = if (nightRed) NightRedInk else Color.White
    val accent = if (nightRed) NightRedInk else Color(0xFF38BDF8)

    val heading = uiState.displayAzimuthDeg
    val trueAz = uiState.trueAzimuthDeg
    fun signedDeltaDeg(fromDeg: Float, toDeg: Float): Float {
        var d = (toDeg - fromDeg) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }
    val nearestAligned = remember(visibleMarkers, trueAz, halfSpanDeg) {
        visibleMarkers.minByOrNull { m ->
            abs(signedDeltaDeg(trueAz, m.trueBearingDeg))
        }?.takeIf { m ->
            abs(signedDeltaDeg(trueAz, m.trueBearingDeg)) <= halfSpanDeg
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(134.dp)
                .clip(CircleShape)
                .background(ringBg)
                .border(2.dp, ringBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val pxPerDeg = (size.width * 0.44f) / halfSpanDeg

                // Magnified horizontal vernier azimuth ticks every 0.5°
                val startDeg = ((heading - halfSpanDeg) * 2f).roundToInt() / 2f
                val endDeg = ((heading + halfSpanDeg) * 2f).roundToInt() / 2f
                var d = startDeg
                while (d <= endDeg + 0.01f) {
                    val delta = signedDeltaDeg(heading, d)
                    val x = cx + delta * pxPerDeg
                    if (x in 10f..(size.width - 10f)) {
                        val isWhole5 = abs((d % 5f)) < 0.05f || abs((d % 5f) - 5f) < 0.05f
                        val isWhole1 = abs((d % 1f)) < 0.05f || abs((d % 1f) - 1f) < 0.05f
                        val tickH = when {
                            isWhole5 -> 16f
                            isWhole1 -> 10f
                            else -> 5f
                        }
                        drawLine(
                            color = if (isWhole5) accent else tickColor.copy(alpha = 0.65f),
                            start = Offset(x, cy - tickH),
                            end = Offset(x, cy + tickH),
                            strokeWidth = if (isWhole5) 2.2f else 1.2f
                        )
                    }
                    d += 0.5f
                }

                // Horizon axis line
                drawLine(
                    color = tickColor.copy(alpha = 0.35f),
                    start = Offset(12f, cy),
                    end = Offset(size.width - 12f, cy),
                    strokeWidth = 1f
                )

                // Plot magnified horizon markers within the loupe cone
                visibleMarkers.forEach { m ->
                    val dAz = signedDeltaDeg(trueAz, m.trueBearingDeg)
                    if (abs(dAz) <= halfSpanDeg) {
                        val mx = cx + dAz * pxPerDeg
                        val dEl = (m.elevationDeg - uiState.pitchDeg).coerceIn(-halfSpanDeg, halfSpanDeg)
                        val my = cy - dEl * pxPerDeg
                        val dotColor = if (m.isTrackedTarget) Color(0xFFF43F5E) else Color(0xFF34D399)
                        drawCircle(color = dotColor, radius = 5.5f, center = Offset(mx, my))
                    }
                }

                // Center precision crosshair & target ring
                drawCircle(
                    color = NorthRed.copy(alpha = 0.85f),
                    radius = 12f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
                )
                drawLine(
                    color = NorthRed,
                    start = Offset(cx, 10f),
                    end = Offset(cx, size.height - 10f),
                    strokeWidth = 1.6f
                )
            }

            // Top precision heading readout inside loupe
            Text(
                text = String.format(Locale.US, "%.1f°", heading),
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )

            // Bottom pitch readout inside loupe
            Text(
                text = String.format(Locale.US, "EL %+.1f°", uiState.pitchDeg),
                color = accent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }

        // Controls row below loupe: Mag toggle + aligned target lock + close
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ringBg)
                    .border(1.dp, ringBorder, RoundedCornerShape(50))
                    .clickable {
                        magLevel = when (magLevel) {
                            2 -> 4
                            4 -> 6
                            else -> 2
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("${magLevel}x", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }

            if (nearestAligned != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ringBg)
                        .border(1.dp, Color(0xFF34D399), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "${nearestAligned.city.displayName(settings.cityNameLanguage).take(14)} • ${GeoMath.formatDistance(nearestAligned.distanceKm, settings.distanceUnit)}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(ringBg)
                    .border(1.dp, ringBorder.copy(alpha = 0.7f), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Loupe", tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

/**
 * #8 Proximity Geofence Alert floating banner shown when entering the configured radius of a target.
 */
@Composable
fun ProximityAlertBanner(
    hit: V200ProMath.ProximityHit,
    appLang: AppLanguage,
    nightRed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface else Color(0xFFECFDF5)
    val border = if (nightRed) NightRedInk else GpsGreen
    val ink = if (nightRed) NightRedInk else Color(0xFF064E3B)
    val distStr = if (hit.distanceMeters < 1000.0) {
        "${hit.distanceMeters.roundToInt()} m"
    } else {
        String.format(Locale.US, "%.2f km", hit.distanceMeters / 1000.0)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.5.dp, border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = border, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                AppStrings.pick(appLang, "Proximity Alert: ${hit.target.name}", "تنبيه اقتراب: ${hit.target.name}"),
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                AppStrings.pick(appLang, "Within $distStr of target", "أصبحت على بُعد $distStr من الهدف"),
                color = ink.copy(alpha = 0.8f),
                fontSize = 11.sp
            )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = ink, modifier = Modifier.size(15.dp))
        }
    }
}
