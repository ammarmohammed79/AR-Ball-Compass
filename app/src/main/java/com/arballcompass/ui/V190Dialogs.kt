package com.arballcompass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrackChanges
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.geo.ProCoordinatesMath
import com.arballcompass.geo.V190ToolsMath
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.CoordinateFormat
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.model.WaypointCategory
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
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// -----------------------------------------------------------------------------
// #1 Radar Scope Pro — Interactive Fullscreen Polar Radar
// -----------------------------------------------------------------------------

@Composable
fun RadarScopeDialog(
    uiState: CompassUiState,
    markers: List<ResolvedCityMarker>,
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

    val rangesKm = listOf(25f, 100f, 300f, 600f, 1500f)
    var rangeKm by remember { mutableFloatStateOf(settings.horizonRangeKm.coerceIn(25f, 1500f)) }
    var headUp by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<ResolvedCityMarker?>(null) }

    val inRange = remember(markers, rangeKm) {
        markers.filter { it.distanceKm <= rangeKm || it.isTrackedTarget }
    }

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
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Radar Scope Pro", "الرادار التفاعلي الموسّع"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${inRange.size} ${AppStrings.pick(appLang, "targets in", "هدف ضمن")} ${GeoMath.formatDistance(rangeKm.toDouble(), settings.distanceUnit)}",
                            color = muted,
                            fontSize = 11.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (headUp) accent else softBg)
                            .border(1.dp, if (headUp) accent else border, RoundedCornerShape(8.dp))
                            .clickable { headUp = !headUp }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (headUp) AppStrings.pick(appLang, "Head-Up", "أمامي") else AppStrings.pick(appLang, "North-Up", "شمالي"),
                            color = if (headUp) Color.White else ink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                    }
                }
            }

            // Range ring zoom selector
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rangesKm.forEach { r ->
                    val sel = kotlin.math.abs(rangeKm - r) < 1f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) accent else softBg)
                            .border(1.dp, if (sel) accent else border, RoundedCornerShape(9.dp))
                            .clickable { rangeKm = r }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${r.toInt()}km", color = if (sel) Color.White else ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Interactive Polar Radar Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(if (nightRed) Color(0xFF140505) else Color(0xFF0B1324))
                    .border(2.dp, if (nightRed) NightRedBorder else Color(0xFF1E3A5F), CircleShape)
                    .pointerInput(inRange, rangeKm, headUp, uiState.trueAzimuthDeg) {
                        detectTapGestures { tap ->
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val maxR = minOf(cx, cy) * 0.88f
                            var best: ResolvedCityMarker? = null
                            var bestDist = 42f
                            inRange.forEach { m ->
                                val relAz = if (headUp) {
                                    OrientationMath.normalizeDegrees(m.trueBearingDeg - uiState.trueAzimuthDeg)
                                } else {
                                    m.trueBearingDeg
                                }
                                val normR = (m.distanceKm.toFloat() / rangeKm).coerceIn(0.08f, 0.98f)
                                val rad = Math.toRadians(relAz.toDouble())
                                val px = cx + (sin(rad) * normR * maxR).toFloat()
                                val py = cy - (cos(rad) * normR * maxR).toFloat()
                                val d = hypot(tap.x - px, tap.y - py)
                                if (d < bestDist) {
                                    bestDist = d
                                    best = m
                                }
                            }
                            selected = best
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val maxR = minOf(cx, cy) * 0.88f
                    val ringColor = if (nightRed) Color(0x44FF4444) else Color(0x4438BDF8)

                    // 4 concentric range rings
                    for (i in 1..4) {
                        drawCircle(ringColor, radius = maxR * (i / 4f), center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                    }
                    // Crosshair N-S / E-W
                    drawLine(ringColor, Offset(cx, cy - maxR), Offset(cx, cy + maxR), strokeWidth = 1.dp.toPx())
                    drawLine(ringColor, Offset(cx - maxR, cy), Offset(cx + maxR, cy), strokeWidth = 1.dp.toPx())

                    // Camera FOV wedge
                    val camAngle = if (headUp) 0f else uiState.trueAzimuthDeg
                    val halfFov = (uiState.detectedCameraFovDeg ?: settings.fovDegrees) * 0.5f
                    val leftRad = Math.toRadians((camAngle - halfFov).toDouble())
                    val rightRad = Math.toRadians((camAngle + halfFov).toDouble())
                    val wedge = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx + (sin(leftRad) * maxR).toFloat(), cy - (cos(leftRad) * maxR).toFloat())
                        lineTo(cx + (sin(rightRad) * maxR).toFloat(), cy - (cos(rightRad) * maxR).toFloat())
                        close()
                    }
                    drawPath(wedge, color = if (nightRed) Color(0x33FF3B3B) else Color(0x3338BDF8))

                    // North indicator dot on outer ring
                    val northAz = if (headUp) OrientationMath.normalizeDegrees(-uiState.trueAzimuthDeg) else 0f
                    val nRad = Math.toRadians(northAz.toDouble())
                    val nx = cx + (sin(nRad) * (maxR + 7.dp.toPx())).toFloat()
                    val ny = cy - (cos(nRad) * (maxR + 7.dp.toPx())).toFloat()
                    drawCircle(NorthRed, radius = 5.dp.toPx(), center = Offset(nx, ny))

                    // Plot all markers
                    inRange.forEach { m ->
                        val relAz = if (headUp) {
                            OrientationMath.normalizeDegrees(m.trueBearingDeg - uiState.trueAzimuthDeg)
                        } else {
                            m.trueBearingDeg
                        }
                        val normR = (m.distanceKm.toFloat() / rangeKm).coerceIn(0.08f, 0.96f)
                        val rad = Math.toRadians(relAz.toDouble())
                        val px = cx + (sin(rad) * normR * maxR).toFloat()
                        val py = cy - (cos(rad) * normR * maxR).toFloat()
                        val dotCol = when (m.kind) {
                            MarkerKind.TRACKED_CITY -> NorthRed
                            MarkerKind.QIBLA -> Color(0xFF10B981)
                            MarkerKind.HORIZON_PEAK -> Color(0xFFF59E0B)
                            MarkerKind.HORIZON_LANDMARK -> Color(0xFFA855F7)
                            MarkerKind.HORIZON_AIRPORT -> Color(0xFF38BDF8)
                            MarkerKind.HORIZON_WATER -> Color(0xFF22D3EE)
                            MarkerKind.HORIZON_NATURE -> Color(0xFF4ADE80)
                            MarkerKind.CUSTOM_WAYPOINT -> Color(m.waypointCategory?.colorHex ?: 0xFF818CF8)
                            else -> Color(0xFF60A5FA)
                        }
                        if (m.kind == MarkerKind.TRACKED_CITY) {
                            drawLine(NorthRed.copy(alpha = 0.7f), Offset(cx, cy), Offset(px, py), strokeWidth = 1.6.dp.toPx())
                        }
                        val isSel = selected?.city?.name == m.city.name
                        if (isSel) {
                            drawCircle(Color.White.copy(alpha = 0.35f), radius = 12.dp.toPx(), center = Offset(px, py))
                        }
                        drawCircle(Color.White, radius = (if (isSel || m.isTrackedTarget) 6.dp else 4.dp).toPx(), center = Offset(px, py))
                        drawCircle(dotCol, radius = (if (isSel || m.isTrackedTarget) 4.5.dp else 3.dp).toPx(), center = Offset(px, py))
                    }

                    // Center user dot
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                }
            }

            // Selected marker card or quick hint
            val sel = selected
            if (sel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(softBg)
                        .border(1.dp, border, RoundedCornerShape(12.dp))
                        .padding(10.dp),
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
                        onClick = { onTrackMarker(sel); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Text(AppStrings.pick(appLang, "Red Line", "خط أحمر"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { onOpenInMaps(sel) }, shape = RoundedCornerShape(9.dp)) {
                        Text(AppStrings.pick(appLang, "Map", "خريطة"), fontSize = 11.sp)
                    }
                }
            } else {
                Text(
                    AppStrings.pick(appLang, "Tap any dot on the radar to inspect & project a red AR line.", "اضغط على أي نقطة داخل الرادار لعرض تفاصيلها وتتبعها بالخط الأحمر."),
                    color = muted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// #2 Coords Hub — All 5 Pro Formats Live + Universal Parser (DD / UTM / Plus Code)
// -----------------------------------------------------------------------------

@Composable
fun CoordsHubDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    onCopyText: (String) -> Unit,
    onTrackParsedPoint: (CityLocation) -> Unit,
    onSaveParsedWaypoint: (CustomWaypoint) -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    var inputText by remember { mutableStateOf("") }
    var targetLabel by remember { mutableStateOf(AppStrings.pick(appLang, "Coord Target", "هدف إحداثيات")) }
    val parsedCoords = remember(inputText) { ProCoordinatesMath.parseAnyCoordinate(inputText) }

    val activeLat = parsedCoords?.first ?: if (uiState.location.hasFix) uiState.location.latitude else 33.3152
    val activeLon = parsedCoords?.second ?: if (uiState.location.hasFix) uiState.location.longitude else 44.3661
    val hasDisplayCoords = parsedCoords != null || uiState.location.hasFix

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
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Pro Coordinates Hub", "محوّل الإحداثيات الاحترافي"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (parsedCoords != null) AppStrings.pick(appLang, "Showing converted input coordinates", "يعرض نتائج تحويل الإحداثيات المدخلة")
                            else AppStrings.pick(appLang, "Live GPS in all 5 global systems", "موقعك الحي بجميع الأنظمة العالمية الـ 5"),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            if (hasDisplayCoords) {
                val rows = listOf(
                    "DD" to String.format(Locale.US, "%.6f, %.6f", activeLat, activeLon),
                    "DMS" to "${OrientationMath.formatCoordinate(activeLat, true, CoordinateFormat.DMS)}  ${OrientationMath.formatCoordinate(activeLon, false, CoordinateFormat.DMS)}",
                    "UTM" to ProCoordinatesMath.latLonToUtm(activeLat, activeLon).formatted(),
                    "MGRS" to ProCoordinatesMath.latLonToMgrs(activeLat, activeLon),
                    "Plus+" to ProCoordinatesMath.latLonToPlusCode(activeLat, activeLon)
                )
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(softBg)
                            .border(1.dp, border, RoundedCornerShape(10.dp))
                            .clickable { onCopyText(value) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text(value, color = ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = muted, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Text(
                    AppStrings.pick(appLang, "Waiting for GPS fix, or paste coordinates below to convert.", "بانتظار إشارة GPS، أو الصق إحداثيات بالأسفل لتحويلها."),
                    color = muted,
                    fontSize = 12.sp
                )
            }

            HorizontalDivider(color = border)

            Text(
                AppStrings.pick(appLang, "Paste or Enter DD / UTM / Plus Code", "أدخل أو الصق إحداثيات DD أو UTM أو Plus Code"),
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("33.3152, 44.3661  /  38S 441016E 3686464N  /  8H568988+3C", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (parsedCoords != null) {
                OutlinedTextField(
                    value = targetLabel,
                    onValueChange = { targetLabel = it },
                    label = { Text(AppStrings.pick(appLang, "Target Name", "اسم الهدف"), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val clean = targetLabel.trim().ifBlank { "Coord Target" }
                            onTrackParsedPoint(CityLocation(clean, "Coords", parsedCoords.first, parsedCoords.second))
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(AppStrings.pick(appLang, "Track Red Line", "خط أحمر"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val clean = targetLabel.trim().ifBlank { "Coord Target" }
                            onSaveParsedWaypoint(
                                CustomWaypoint(
                                    id = UUID.randomUUID().toString(),
                                    name = clean,
                                    latitude = parsedCoords.first,
                                    longitude = parsedCoords.second,
                                    category = WaypointCategory.GENERAL
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(AppStrings.pick(appLang, "Save Pin", "حفظ نقطة"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (inputText.isNotBlank()) {
                Text(
                    AppStrings.pick(appLang, "Format not recognized yet — try DD, UTM, or Plus Code.", "الصيغة غير معروفة بعد — جرّب DD أو UTM أو Plus Code."),
                    color = WarnAmber,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// #3 Targets Board — Live Multi-Target Comparison with Rotating Arrows
// -----------------------------------------------------------------------------

@Composable
fun TargetsBoardDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    onTrackCity: (CityLocation) -> Unit,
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

    val items = remember(uiState.location, uiState.trueAzimuthDeg, settings) {
        V190ToolsMath.buildTargetBoard(uiState.location, uiState.trueAzimuthDeg, settings)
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Live Targets Board", "لوحة مقارنة الأهداف الحية"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            AppStrings.pick(appLang, "Sorted nearest-first • Live compass arrows", "مرتبة من الأقرب للأبعد • أسهم اتجاه حية"),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            if (items.isEmpty()) {
                Text(
                    AppStrings.pick(appLang, "Waiting for GPS fix to compute live target bearings.", "بانتظار إشارة GPS لحساب اتجاهات الأهداف."),
                    color = muted,
                    fontSize = 12.sp
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items.forEach { item ->
                        val aligned = kotlin.math.abs(item.relativeTurnDeg) <= 6f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (item.isPrimaryTracked) NorthRed.copy(alpha = 0.10f) else softBg)
                                .border(
                                    width = if (item.isPrimaryTracked || aligned) 1.5.dp else 1.dp,
                                    color = if (aligned) GpsGreen else if (item.isPrimaryTracked) NorthRed else border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onTrackCity(item.city)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (aligned) GpsGreen.copy(alpha = 0.16f) else accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    tint = if (aligned) GpsGreen else if (item.isPrimaryTracked) NorthRed else accent,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(item.relativeTurnDeg)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.city.displayName(cityLang),
                                    color = ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${GeoMath.formatHeading(item.trueBearingDeg, settings.angleUnit)} • ${OrientationMath.azimuthToCardinal(item.trueBearingDeg)}",
                                    color = muted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = GeoMath.formatDistance(item.distanceKm, settings.distanceUnit),
                                    color = accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = if (aligned) AppStrings.pick(appLang, "AHEAD", "أمامك") else String.format(Locale.US, "%+.0f°", item.relativeTurnDeg),
                                    color = if (aligned) GpsGreen else muted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// #4 Bezel Compass Pro — Precision Rotating Marine/Surveyor Compass Dial
// -----------------------------------------------------------------------------

@Composable
fun BezelCompassDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    var bezelTargetDeg by remember { mutableFloatStateOf(uiState.displayAzimuthDeg.roundToInt().toFloat()) }
    val deltaDeg = GeoMath.signedAzimuthDiffDeg(uiState.displayAzimuthDeg, bezelTargetDeg)
    val onCourse = kotlin.math.abs(deltaDeg) <= 3f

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Bezel Compass Pro", "بوصلة الإطار الدوّار الملاحية"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            AppStrings.pick(appLang, "Drag outer ring to set course heading", "أدِر الإطار الخارجي بإصبعك لتثبيت زاوية المسير"),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                }
            }

            // Interactive Rotating Bezel Dial
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val prev = change.previousPosition
                            val curr = change.position
                            val a0 = atan2((prev.x - cx).toDouble(), (cy - prev.y).toDouble())
                            val a1 = atan2((curr.x - cx).toDouble(), (cy - curr.y).toDouble())
                            val dDeg = Math.toDegrees(a1 - a0).toFloat()
                            bezelTargetDeg = OrientationMath.normalizeDegrees(bezelTargetDeg + dDeg)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val outerR = minOf(cx, cy) * 0.94f
                    val innerR = outerR * 0.78f

                    // Outer rotatable bezel track
                    drawCircle(
                        color = if (nightRed) Color(0xFF280C0C) else Color(0xFF0F172A),
                        radius = outerR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (nightRed) NightRedSurface else Color(0xFFF8FAFC),
                        radius = innerR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (onCourse) GpsGreen else accent,
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Bezel degree ticks rotated by bezelTargetDeg - currentHeading
                    val dialRot = -uiState.displayAzimuthDeg
                    rotate(degrees = dialRot, pivot = Offset(cx, cy)) {
                        for (deg in 0 until 360 step 5) {
                            val rad = Math.toRadians(deg.toDouble())
                            val isMajor = deg % 30 == 0
                            val isMid = deg % 10 == 0
                            val tickLen = when {
                                isMajor -> 12.dp.toPx()
                                isMid -> 8.dp.toPx()
                                else -> 5.dp.toPx()
                            }
                            val pOut = Offset(cx + (sin(rad) * innerR).toFloat(), cy - (cos(rad) * innerR).toFloat())
                            val pIn = Offset(cx + (sin(rad) * (innerR - tickLen)).toFloat(), cy - (cos(rad) * (innerR - tickLen)).toFloat())
                            drawLine(
                                color = if (deg == 0) NorthRed else if (isMajor) ink else muted.copy(alpha = 0.6f),
                                start = pOut,
                                end = pIn,
                                strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.dp.toPx()
                            )
                        }

                        // North Needle (Red = North, Slate = South)
                        val needleLen = innerR * 0.64f
                        val northPath = Path().apply {
                            moveTo(cx, cy - needleLen)
                            lineTo(cx - 8.dp.toPx(), cy)
                            lineTo(cx + 8.dp.toPx(), cy)
                            close()
                        }
                        val southPath = Path().apply {
                            moveTo(cx, cy + needleLen * 0.85f)
                            lineTo(cx - 7.dp.toPx(), cy)
                            lineTo(cx + 7.dp.toPx(), cy)
                            close()
                        }
                        drawPath(northPath, color = NorthRed)
                        drawPath(southPath, color = Color(0xFF64748B))
                    }

                    // User-set Bezel Bug Triangle on outer ring
                    rotate(degrees = bezelTargetDeg - uiState.displayAzimuthDeg, pivot = Offset(cx, cy)) {
                        val bug = Path().apply {
                            moveTo(cx, cy - outerR + 3.dp.toPx())
                            lineTo(cx - 9.dp.toPx(), cy - innerR - 2.dp.toPx())
                            lineTo(cx + 9.dp.toPx(), cy - innerR - 2.dp.toPx())
                            close()
                        }
                        drawPath(bug, color = if (onCourse) GpsGreen else Color(0xFFF59E0B))
                    }

                    // Fixed top lubber line
                    drawLine(
                        color = accent,
                        start = Offset(cx, cy - outerR - 4.dp.toPx()),
                        end = Offset(cx, cy - innerR + 10.dp.toPx()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Center pivot
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                }
            }

            // Readout row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(AppStrings.pick(appLang, "Heading", "الاتجاه"), color = muted, fontSize = 10.sp)
                    Text(
                        "${GeoMath.formatHeading(uiState.displayAzimuthDeg, settings.angleUnit)} ${uiState.cardinalDirection}",
                        color = ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(AppStrings.pick(appLang, "Bezel Course", "زاوية الإطار"), color = muted, fontSize = 10.sp)
                    Text(
                        String.format(Locale.US, "%03d°", bezelTargetDeg.roundToInt() % 360),
                        color = if (onCourse) GpsGreen else Color(0xFFD97706),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Δ / Mils", color = muted, fontSize = 10.sp)
                    Text(
                        String.format(Locale.US, "%+.0f° • %04d", deltaDeg, GeoMath.degreesToNatoMils(uiState.displayAzimuthDeg)),
                        color = if (onCourse) GpsGreen else accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Fine bezel buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { bezelTargetDeg = OrientationMath.normalizeDegrees(bezelTargetDeg - 5f) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("-5°", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { bezelTargetDeg = OrientationMath.normalizeDegrees(bezelTargetDeg - 1f) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("-1°", fontSize = 11.sp) }
                Button(
                    onClick = { bezelTargetDeg = uiState.displayAzimuthDeg.roundToInt().toFloat() },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1.4f)
                ) { Text(AppStrings.pick(appLang, "Lock Here", "تثبيت هنا"), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { bezelTargetDeg = OrientationMath.normalizeDegrees(bezelTargetDeg + 1f) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("+1°", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { bezelTargetDeg = OrientationMath.normalizeDegrees(bezelTargetDeg + 5f) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("+5°", fontSize = 11.sp) }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// #6 Live Elevation & Speed Telemetry Graph
// -----------------------------------------------------------------------------

@Composable
fun ElevSpeedGraphDialog(
    history: List<V190ToolsMath.TelemetryPoint>,
    settings: CompassSettings,
    nightRed: Boolean,
    onResetHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    val summary = remember(history) { V190ToolsMath.summarizeTelemetry(history) }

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
                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Elevation & Speed Graph", "مخطط الارتفاع والسرعة الحي"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${history.size} ${AppStrings.pick(appLang, "live samples", "قراءة حية")}", color = muted, fontSize = 11.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onResetHistory, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = muted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                    }
                }
            }

            // Stats Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(softBg).padding(8.dp)) {
                    Text(AppStrings.pick(appLang, "Alt Min / Max", "أدنى/أعلى ارتفاع"), color = muted, fontSize = 10.sp)
                    Text(
                        "${OrientationMath.formatAltitude(summary.minAltMeters, settings.altitudeUnit)} / ${OrientationMath.formatAltitude(summary.maxAltMeters, settings.altitudeUnit)}",
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(softBg).padding(8.dp)) {
                    Text(AppStrings.pick(appLang, "Gain / Loss", "صعود / هبوط"), color = muted, fontSize = 10.sp)
                    Text(
                        "+${summary.elevationGainMeters.roundToInt()}m / -${summary.elevationLossMeters.roundToInt()}m",
                        color = GpsGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(softBg).padding(8.dp)) {
                    Text(AppStrings.pick(appLang, "Max Speed", "أقصى سرعة"), color = muted, fontSize = 10.sp)
                    Text(
                        NavigationExtrasMath.formatSpeed(summary.maxSpeedMps, settings.distanceUnit),
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Altitude Line Chart
            Text(AppStrings.pick(appLang, "Altitude Profile", "منحنى الارتفاع"), color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(105.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg)
                    .border(1.dp, border, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                if (history.size < 2) {
                    Text(
                        AppStrings.pick(appLang, "Collecting GPS / barometric altitude points...", "جارٍ جمع قراءات الارتفاع الحية..."),
                        color = muted,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minV = history.minOf { it.altitudeMeters } - 2.0
                        val maxV = history.maxOf { it.altitudeMeters } + 2.0
                        val span = (maxV - minV).coerceAtLeast(5.0)
                        val line = Path()
                        val fill = Path()
                        history.forEachIndexed { idx, p ->
                            val x = (idx.toFloat() / history.lastIndex.coerceAtLeast(1)) * size.width
                            val y = size.height - (((p.altitudeMeters - minV) / span).toFloat() * size.height)
                            if (idx == 0) {
                                line.moveTo(x, y)
                                fill.moveTo(x, size.height)
                                fill.lineTo(x, y)
                            } else {
                                line.lineTo(x, y)
                                fill.lineTo(x, y)
                            }
                        }
                        fill.lineTo(size.width, size.height)
                        fill.close()
                        drawPath(fill, color = GpsGreen.copy(alpha = 0.16f))
                        drawPath(line, color = GpsGreen, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }

            // Speed Line Chart
            Text(AppStrings.pick(appLang, "Speed Profile", "منحنى السرعة"), color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg)
                    .border(1.dp, border, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                if (history.size < 2) {
                    Text(
                        AppStrings.pick(appLang, "Move to plot live speed graph...", "تحرّك لبدء رسم منحنى السرعة..."),
                        color = muted,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maxS = history.maxOf { it.speedMps }.coerceAtLeast(2f)
                        val line = Path()
                        history.forEachIndexed { idx, p ->
                            val x = (idx.toFloat() / history.lastIndex.coerceAtLeast(1)) * size.width
                            val y = size.height - ((p.speedMps / maxS) * size.height)
                            if (idx == 0) line.moveTo(x, y) else line.lineTo(x, y)
                        }
                        drawPath(line, color = accent, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// #7 Peaks Skyline — Surrounding Mountain Peaks Elevation & Relief Explorer
// -----------------------------------------------------------------------------

@Composable
fun PeaksSkylineDialog(
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    onTrackPeak: (CityLocation) -> Unit,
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

    var sortByAltitude by remember { mutableStateOf(true) }
    val lat = if (uiState.location.hasFix) uiState.location.latitude else 33.3152
    val lon = if (uiState.location.hasFix) uiState.location.longitude else 44.3661
    val alt = if (uiState.location.hasFix) uiState.location.altitudeMeters else 35.0

    val peaks = remember(lat, lon, alt, settings.horizonRangeKm, sortByAltitude) {
        val range = settings.horizonRangeKm.toDouble().coerceAtLeast(800.0)
        V190ToolsMath.buildPeaksSkyline(
            userLat = lat,
            userLon = lon,
            observerAltitudeMeters = alt,
            peaks = WorldCitiesDatabase.famousPeaks,
            maxRangeKm = range,
            sortByElevationDesc = sortByAltitude
        ).ifEmpty {
            V190ToolsMath.buildPeaksSkyline(
                userLat = lat,
                userLon = lon,
                observerAltitudeMeters = alt,
                peaks = WorldCitiesDatabase.famousPeaks,
                maxRangeKm = 20000.0,
                sortByElevationDesc = sortByAltitude
            )
        }
    }
    var selectedPeak by remember(peaks) { mutableStateOf(peaks.firstOrNull()) }
    val maxElev = (peaks.maxOfOrNull { it.elevationMeters } ?: 4000).coerceAtLeast(1000)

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
                    Icon(Icons.Rounded.Landscape, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            AppStrings.pick(appLang, "Peaks Skyline", "مخطط القمم والتضاريس"),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${peaks.size} ${AppStrings.pick(appLang, "summits profiled", "قمة جبلية")}", color = muted, fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(softBg)
                            .border(1.dp, border, RoundedCornerShape(8.dp))
                            .clickable { sortByAltitude = !sortByAltitude }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (sortByAltitude) AppStrings.pick(appLang, "By Height", "الأعلى")
                            else AppStrings.pick(appLang, "By Distance", "الأقرب"),
                            color = ink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted)
                    }
                }
            }

            // Visual Mountain Silhouette Bar Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (nightRed) Color(0xFF140505) else Color(0xFF0F172A))
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                val displayPeaks = peaks.take(10)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (displayPeaks.isEmpty()) return@Canvas
                    val stepW = size.width / displayPeaks.size
                    val baseY = size.height
                    displayPeaks.forEachIndexed { idx, entry ->
                        val frac = (entry.elevationMeters.toFloat() / maxElev.toFloat()).coerceIn(0.15f, 1f)
                        val peakH = frac * (size.height * 0.88f)
                        val cx = stepW * idx + stepW * 0.5f
                        val halfBase = stepW * 0.62f
                        val isSel = selectedPeak?.peak?.name == entry.peak.name
                        val tri = Path().apply {
                            moveTo(cx - halfBase, baseY)
                            lineTo(cx, baseY - peakH)
                            lineTo(cx + halfBase, baseY)
                            close()
                        }
                        drawPath(
                            tri,
                            color = when {
                                isSel -> Color(0xCCF59E0B)
                                nightRed -> Color(0x88FF4444)
                                else -> Color(0x990D9488)
                            }
                        )
                        drawCircle(
                            color = if (isSel) Color.White else Color(0xFF5EEAD4),
                            radius = if (isSel) 4.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(cx, baseY - peakH)
                        )
                    }
                }
            }

            // Scrollable peak selector list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 210.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                peaks.take(15).forEach { entry ->
                    val sel = selectedPeak?.peak?.name == entry.peak.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.14f) else softBg)
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) accent else border, RoundedCornerShape(10.dp))
                            .clickable { selectedPeak = entry }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.peak.displayName(cityLang), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${GeoMath.formatHeading(entry.trueBearingDeg, settings.angleUnit)} • ${GeoMath.formatDistance(entry.distanceKm, settings.distanceUnit)} • ∠${String.format(Locale.US, "%+.1f°", entry.elevationAngleDeg)}",
                                color = muted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            OrientationMath.formatAltitude(entry.elevationMeters.toDouble(), settings.altitudeUnit),
                            color = if (nightRed) NightRedInk else Color(0xFF0D9488),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            selectedPeak?.let { sel ->
                Button(
                    onClick = { onTrackPeak(sel.peak); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${AppStrings.pick(appLang, "Track Red Line", "تتبع بالخط الأحمر")}: ${sel.peak.displayName(cityLang)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
