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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.GeoMath
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.LightSurfaceSoft
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.NorthRed
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Floating directional arrows pinned to the left/right edges when priority targets
 * (Qibla, Custom Waypoints, Tracked Cities) are currently outside the camera's field of view.
 */
@Composable
fun OffScreenTargetArrows(
    cameraTrueAzimuthDeg: Float,
    markers: List<ResolvedCityMarker>,
    distanceUnit: DistanceUnit,
    nightRed: Boolean,
    modifier: Modifier = Modifier
) {
    val priorityTargets = markers.filter { it.isTrackedTarget }
    if (priorityTargets.isEmpty()) return

    val leftTargets = mutableListOf<Pair<ResolvedCityMarker, Float>>()
    val rightTargets = mutableListOf<Pair<ResolvedCityMarker, Float>>()

    for (m in priorityTargets) {
        val delta = GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, m.trueBearingDeg)
        if (delta < -22f) {
            leftTargets.add(m to abs(delta))
        } else if (delta > 22f) {
            rightTargets.add(m to abs(delta))
        }
    }

    if (leftTargets.isEmpty() && rightTargets.isEmpty()) return

    val topLeft = leftTargets.sortedBy { it.second }.take(3)
    val topRight = rightTargets.sortedBy { it.second }.take(3)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.Start
        ) {
            topLeft.forEach { (marker, _) ->
                OffScreenArrowPill(
                    marker = marker,
                    distanceUnit = distanceUnit,
                    pointLeft = true,
                    nightRed = nightRed
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            topRight.forEach { (marker, _) ->
                OffScreenArrowPill(
                    marker = marker,
                    distanceUnit = distanceUnit,
                    pointLeft = false,
                    nightRed = nightRed
                )
            }
        }
    }
}

@Composable
private fun OffScreenArrowPill(
    marker: ResolvedCityMarker,
    distanceUnit: DistanceUnit,
    pointLeft: Boolean,
    nightRed: Boolean
) {
    val accentColor = when {
        nightRed -> NightRedInk
        marker.kind == MarkerKind.QIBLA -> Color(0xFF059669)
        marker.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF4F46E5)
        else -> Color(0xFFE11D48)
    }
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val textColor = if (nightRed) NightRedInk else InkPrimary
    val label = if (marker.kind == MarkerKind.QIBLA) "Qibla" else marker.city.name
    val dist = GeoMath.formatDistance(marker.distanceKm, distanceUnit)

    Row(
        modifier = Modifier
            .shadow(3.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.2.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (pointLeft) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Turn Left",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$label • $dist",
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        if (!pointLeft) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Turn Right",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Compact 360° Polar Mini-Radar showing the camera's live FOV cone, North pole,
 * horizon cities, peaks, tracked cities, Qibla, and custom waypoints at a glance.
 */
@Composable
fun MiniPolarRadar(
    cameraTrueAzimuthDeg: Float,
    markers: List<ResolvedCityMarker>,
    horizonRangeKm: Float,
    nightRed: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ringColor = if (nightRed) Color(0x55EF4444) else Color(0x330F172A)
    val coneColor = if (nightRed) Color(0x30EF4444) else Color(0x280284C7)

    Box(
        modifier = modifier
            .size(84.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .border(1.2.dp, border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(80.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.43f

            // Concentric radar rings
            drawCircle(color = ringColor, radius = maxR, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
            drawCircle(color = ringColor, radius = maxR * 0.52f, center = Offset(cx, cy), style = Stroke(0.8.dp.toPx()))

            // Forward Camera FOV cone (~48° wide, pointing straight UP on radar)
            val fovHalfRad = Math.toRadians(24.0)
            val conePath = Path().apply {
                moveTo(cx, cy)
                lineTo(cx - (maxR * sin(fovHalfRad)).toFloat(), cy - (maxR * cos(fovHalfRad)).toFloat())
                lineTo(cx + (maxR * sin(fovHalfRad)).toFloat(), cy - (maxR * cos(fovHalfRad)).toFloat())
                close()
            }
            drawPath(path = conePath, color = coneColor)

            // True North indicator dot on outer ring (rotated relative to camera azimuth)
            val northDeltaRad = Math.toRadians(GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, 0f).toDouble())
            val nx = cx + (maxR * sin(northDeltaRad)).toFloat()
            val ny = cy - (maxR * cos(northDeltaRad)).toFloat()
            drawCircle(color = NorthRed, radius = 3.5.dp.toPx(), center = Offset(nx, ny))

            // Plot markers
            val maxRange = horizonRangeKm.coerceAtLeast(100f).toDouble()
            for (m in markers) {
                val relRad = Math.toRadians(GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, m.trueBearingDeg).toDouble())
                val normDist = if (m.isTrackedTarget) {
                    (m.distanceKm / maxRange).toFloat().coerceIn(0.28f, 0.96f)
                } else {
                    (m.distanceKm / maxRange).toFloat().coerceIn(0.18f, 0.90f)
                }
                val r = maxR * normDist
                val px = cx + (r * sin(relRad)).toFloat()
                val py = cy - (r * cos(relRad)).toFloat()

                val dotColor = when {
                    nightRed && m.isTrackedTarget -> Color(0xFFFF6B6B)
                    nightRed -> Color(0xAAEF4444)
                    m.kind == MarkerKind.QIBLA -> Color(0xFF059669)
                    m.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF4F46E5)
                    m.kind == MarkerKind.TRACKED_CITY -> Color(0xFFE11D48)
                    m.kind == MarkerKind.HORIZON_PEAK -> Color(0xFF0D9488)
                    else -> Color(0xFF0284C7)
                }
                val dotR = if (m.isTrackedTarget) 3.4.dp.toPx() else 2.0.dp.toPx()
                if (m.isTrackedTarget) {
                    drawLine(
                        color = dotColor.copy(alpha = 0.55f),
                        start = Offset(cx, cy),
                        end = Offset(px, py),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
                drawCircle(color = dotColor, radius = dotR, center = Offset(px, py))
            }

            // Center user dot
            drawCircle(
                color = if (nightRed) NightRedInk else InkPrimary,
                radius = 2.6.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Interactive Clinometer (Slope Angle, Grade %, Bubble Level & Object Height Estimator).
 */
@Composable
fun ClinometerPanel(
    pitchDeg: Float,
    rollDeg: Float,
    nightRed: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var estDistanceMeters by remember { mutableFloatStateOf(50f) }
    val gradePct = GeoMath.slopeGradePercent(pitchDeg)
    val estHeightMeters = GeoMath.estimateObjectHeightMeters(estDistanceMeters.toDouble(), pitchDeg)

    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLINOMETER & HEIGHT ESTIMATOR",
                color = muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Clinometer",
                    tint = muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("SLOPE", color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.1f°", pitchDeg),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("GRADE", color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.0f%%", gradePct),
                    color = accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("EST. HEIGHT", color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.1f m", estHeightMeters),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Bubble level bar for roll
        val clampedRoll = (rollDeg / 45f).coerceIn(-1f, 1f)
        val isLevel = abs(rollDeg) < 1.5f
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val midX = size.width / 2f
            val midY = size.height / 2f
            drawLine(
                color = border,
                start = Offset(10f, midY),
                end = Offset(size.width - 10f, midY),
                strokeWidth = 3.dp.toPx()
            )
            // Center level bracket
            drawCircle(
                color = if (isLevel) Color(0xFF16A34A) else muted,
                radius = 5.dp.toPx(),
                center = Offset(midX, midY),
                style = Stroke(1.5.dp.toPx())
            )
            // Moving bubble
            val bx = midX + clampedRoll * (size.width * 0.42f)
            drawCircle(
                color = if (isLevel) Color(0xFF16A34A) else accent,
                radius = 4.5.dp.toPx(),
                center = Offset(bx, midY)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dist: ${estDistanceMeters.roundToInt()} m",
                color = muted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(86.dp)
            )
            Slider(
                value = estDistanceMeters,
                onValueChange = { estDistanceMeters = it },
                valueRange = 5f..500f,
                modifier = Modifier.weight(1f).height(26.dp)
            )
        }
    }
}

/**
 * Dialog to save either the current GPS spot (Car / Camp / Meeting Point) or custom coordinates
 * as a persistent Waypoint with its own straight 3D sight-line.
 */
@Composable
fun SaveWaypointDialog(
    location: LocationInfo,
    nightRed: Boolean,
    onSaveWaypoint: (CustomWaypoint) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Parked Car") }
    var useCurrentGps by remember { mutableStateOf(location.hasFix) }
    var latInput by remember {
        mutableStateOf(if (location.hasFix) String.format(Locale.US, "%.5f", location.latitude) else "")
    }
    var lonInput by remember {
        mutableStateOf(if (location.hasFix) String.format(Locale.US, "%.5f", location.longitude) else "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        titleContentColor = ink,
        textContentColor = muted,
        title = {
            Text("Save Waypoint", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pin a spot to project a straight 3D sight-line back to it with live distance.",
                    fontSize = 12.sp,
                    color = muted
                )

                // Quick preset chips
                val presets = listOf("Parked Car", "Camp", "Meeting Point", "Hotel")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = name == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accent.copy(alpha = 0.16f) else softBg)
                                .border(1.dp, if (selected) accent else Color(0xFFE2E8F0), RoundedCornerShape(50))
                                .clickable { name = preset }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(preset, fontSize = 11.sp, color = if (selected) accent else ink, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Waypoint Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (useCurrentGps) accent.copy(alpha = 0.15f) else softBg)
                            .border(1.dp, if (useCurrentGps) accent else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable(enabled = location.hasFix) { useCurrentGps = true }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (location.hasFix) "Current GPS" else "No GPS Fix",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (useCurrentGps) accent else muted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!useCurrentGps) accent.copy(alpha = 0.15f) else softBg)
                            .border(1.dp, if (!useCurrentGps) accent else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable { useCurrentGps = false }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Custom Lat/Lon",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!useCurrentGps) accent else muted
                        )
                    }
                }

                if (!useCurrentGps) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latInput,
                            onValueChange = { latInput = it; errorText = null },
                            label = { Text("Latitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lonInput,
                            onValueChange = { lonInput = it; errorText = null },
                            label = { Text("Longitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (location.hasFix) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Pinned at %.5f°, %.5f°",
                            location.latitude,
                            location.longitude
                        ),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = accent
                    )
                }

                if (errorText != null) {
                    Text(errorText!!, color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorText = "Please enter a name."
                        return@Button
                    }
                    val lat: Double
                    val lon: Double
                    if (useCurrentGps && location.hasFix) {
                        lat = location.latitude
                        lon = location.longitude
                    } else {
                        val parsedLat = latInput.trim().toDoubleOrNull()
                        val parsedLon = lonInput.trim().toDoubleOrNull()
                        if (parsedLat == null || parsedLon == null || parsedLat !in -90.0..90.0 || parsedLon !in -180.0..180.0) {
                            errorText = "Enter valid latitude (-90..90) and longitude (-180..180)."
                            return@Button
                        }
                        lat = parsedLat
                        lon = parsedLon
                    }
                    onSaveWaypoint(
                        CustomWaypoint(
                            id = UUID.randomUUID().toString(),
                            name = cleanName,
                            latitude = lat,
                            longitude = lon,
                            altitudeMeters = if (useCurrentGps) location.altitudeMeters else 0.0
                        )
                    )
                }
            ) {
                Text("Save Pin", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    )
}
