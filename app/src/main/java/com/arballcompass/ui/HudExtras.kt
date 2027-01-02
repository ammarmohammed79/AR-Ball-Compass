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
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.QiblaReference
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
 * (Qibla, Backtrack Start, Custom Waypoints, Tracked Cities) are outside the camera's field of view.
 */
@Composable
fun OffScreenTargetArrows(
    cameraTrueAzimuthDeg: Float,
    markers: List<ResolvedCityMarker>,
    distanceUnit: DistanceUnit,
    cityNameLanguage: CityNameLanguage,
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
                    cityNameLanguage = cityNameLanguage,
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
                    cityNameLanguage = cityNameLanguage,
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
    cityNameLanguage: CityNameLanguage,
    pointLeft: Boolean,
    nightRed: Boolean
) {
    val accentColor = when {
        nightRed -> NightRedInk
        marker.kind == MarkerKind.ACTIVE_ROUTE_STOP -> Color(0xFF0284C7)
        marker.kind == MarkerKind.QIBLA -> Color(0xFF059669)
        marker.kind == MarkerKind.BACKTRACK_START -> Color(0xFFD97706)
        marker.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(marker.waypointCategory?.colorHex ?: 0xFF4F46E5)
        else -> Color(0xFFE11D48)
    }
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val textColor = if (nightRed) NightRedInk else InkPrimary
    val label = when (marker.kind) {
        MarkerKind.QIBLA -> QiblaReference.shortLabel(cityNameLanguage)
        MarkerKind.BACKTRACK_START -> if (cityNameLanguage == CityNameLanguage.ARABIC) "البداية" else "Start"
        else -> marker.city.displayName(cityNameLanguage)
    }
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
 * horizon cities, peaks, tracked cities, Qibla, Backtrack Start, and custom waypoints.
 */
@Composable
fun MiniPolarRadar(
    cameraTrueAzimuthDeg: Float,
    markers: List<ResolvedCityMarker>,
    horizonRangeKm: Float,
    zoomRatio: Float = 1f,
    courseLockTrueAzimuthDeg: Float? = null,
    nightRed: Boolean,
    radarSize: androidx.compose.ui.unit.Dp = 62.dp,
    darkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = when {
        nightRed -> NightRedPill
        darkMode -> Color(0xFF1E293B)
        else -> LightSurfacePill
    }
    val border = when {
        nightRed -> NightRedBorder
        darkMode -> Color(0x33FFFFFF)
        else -> LightBorderSubtle
    }
    val ringColor = when {
        nightRed -> Color(0x55EF4444)
        darkMode -> Color(0x4D94A3B8)
        else -> Color(0x330F172A)
    }
    val coneColor = when {
        nightRed -> Color(0x30EF4444)
        darkMode -> Color(0x3838BDF8)
        else -> Color(0x280B57D0)
    }

    Box(
        modifier = modifier
            .size(radarSize)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size((radarSize - 4.dp).coerceAtLeast(36.dp))) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.43f

            drawCircle(color = ringColor, radius = maxR, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
            drawCircle(color = ringColor, radius = maxR * 0.52f, center = Offset(cx, cy), style = Stroke(0.8.dp.toPx()))

            // Forward Camera FOV cone scaled by current camera zoom
            val fovHalfDeg = (24.0 / zoomRatio.coerceIn(1f, 4f).toDouble()).coerceIn(6.0, 26.0)
            val fovHalfRad = Math.toRadians(fovHalfDeg)
            val conePath = Path().apply {
                moveTo(cx, cy)
                lineTo(cx - (maxR * sin(fovHalfRad)).toFloat(), cy - (maxR * cos(fovHalfRad)).toFloat())
                lineTo(cx + (maxR * sin(fovHalfRad)).toFloat(), cy - (maxR * cos(fovHalfRad)).toFloat())
                close()
            }
            drawPath(path = conePath, color = coneColor)

            // Locked Course ray if active
            if (courseLockTrueAzimuthDeg != null) {
                val courseDelta = GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, courseLockTrueAzimuthDeg)
                val courseRad = Math.toRadians(courseDelta.toDouble())
                val ex = cx + (maxR * sin(courseRad)).toFloat()
                val ey = cy - (maxR * cos(courseRad)).toFloat()
                val cColor = when {
                    nightRed -> NightRedInk
                    abs(courseDelta) > 10f -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
                drawLine(color = cColor, start = Offset(cx, cy), end = Offset(ex, ey), strokeWidth = 2.dp.toPx())
                drawCircle(color = cColor, radius = 3.dp.toPx(), center = Offset(ex, ey))
            }

            val northDeltaRad = Math.toRadians(GeoMath.signedAzimuthDiffDeg(cameraTrueAzimuthDeg, 0f).toDouble())
            val nx = cx + (maxR * sin(northDeltaRad)).toFloat()
            val ny = cy - (maxR * cos(northDeltaRad)).toFloat()
            drawCircle(color = NorthRed, radius = 3.4.dp.toPx(), center = Offset(nx, ny))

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
                    m.kind == MarkerKind.ACTIVE_ROUTE_STOP -> Color(0xFF0284C7)
                    m.kind == MarkerKind.QIBLA -> Color(0xFF059669)
                    m.kind == MarkerKind.BACKTRACK_START -> Color(0xFFD97706)
                    m.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(m.waypointCategory?.colorHex ?: 0xFF4F46E5)
                    m.kind == MarkerKind.TRACKED_CITY -> Color(0xFFE11D48)
                    m.kind == MarkerKind.HORIZON_PEAK -> Color(0xFF0D9488)
                    m.kind == MarkerKind.HORIZON_LANDMARK -> Color(0xFFD97706)
                    m.kind == MarkerKind.HORIZON_AIRPORT -> Color(0xFF7C3AED)
                    m.kind == MarkerKind.HORIZON_WATER -> Color(0xFF0891B2)
                    m.kind == MarkerKind.HORIZON_NATURE -> Color(0xFF15803D)
                    else -> Color(0xFF0284C7)
                }
                val dotR = if (m.isTrackedTarget) 3.3.dp.toPx() else 2.0.dp.toPx()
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

            drawCircle(
                color = if (nightRed) NightRedInk else InkPrimary,
                radius = 2.5.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Bearing Lock / Freeze & A–B Horizontal Angle Measurement Card.
 */
@Composable
fun BearingLockCard(
    currentAzimuthDeg: Float,
    lockedBearingA: Float,
    lockedBearingB: Float?,
    angleUnit: AngleUnit,
    nightRed: Boolean,
    appLang: AppLanguage,
    onCaptureB: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    val targetForDelta = lockedBearingB ?: currentAzimuthDeg
    val signedDelta = GeoMath.signedAzimuthDiffDeg(lockedBearingA, targetForDelta)
    val deltaStr = GeoMath.formatAngleDelta(signedDelta, angleUnit)
    val dirArrow = if (signedDelta >= 0f) "R →" else "← L"

    Column(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = AppStrings.pick(appLang, "BEARING LOCK", "قفل الزاوية"),
                color = muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear Lock",
                tint = muted,
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onClear)
            )
        }

        Text(
            text = "A: ${GeoMath.formatHeading(lockedBearingA, angleUnit)}",
            color = ink,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (lockedBearingB != null) {
                "B: ${GeoMath.formatHeading(lockedBearingB, angleUnit)}"
            } else {
                "LIVE: ${GeoMath.formatHeading(currentAzimuthDeg, angleUnit)}"
            },
            color = muted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Δ $deltaStr $dirArrow",
            color = accent,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.14f))
                .clickable(onClick = onCaptureB)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (lockedBearingB == null) {
                    AppStrings.pick(appLang, "Mark B", "تحديد B")
                } else {
                    AppStrings.pick(appLang, "Update B", "تحديث B")
                },
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Compact Camera Exposure (EV) Slider Strip.
 */
@Composable
fun ExposureSliderBar(
    exposureIndex: Int,
    minIndex: Int,
    maxIndex: Int,
    stepEv: Float,
    nightRed: Boolean,
    appLang: AppLanguage,
    onExposureChanged: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedPill else LightSurfacePill
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val evVal = exposureIndex * stepEv
        Text(
            text = String.format(Locale.US, "EV %+.1f", evVal),
            color = ink,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(62.dp)
        )
        Slider(
            value = exposureIndex.toFloat(),
            onValueChange = { onExposureChanged(it.roundToInt()) },
            valueRange = minIndex.toFloat()..maxIndex.coerceAtLeast(minIndex + 1).toFloat(),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
        )
        TextButton(onClick = { onExposureChanged(0) }) {
            Text(AppStrings.pick(appLang, "Reset", "إعادة"), fontSize = 11.sp)
        }
        IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close EV", tint = muted, modifier = Modifier.size(16.dp))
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
    appLang: AppLanguage = AppLanguage.ENGLISH,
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
                text = AppStrings.pick(appLang, "CLINOMETER & HEIGHT ESTIMATOR", "مقياس الميل وتقدير الارتفاع"),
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
                Text(AppStrings.pick(appLang, "SLOPE", "الميل"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.1f°", pitchDeg),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(AppStrings.pick(appLang, "GRADE", "الانحدار"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.0f%%", gradePct),
                    color = accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(AppStrings.pick(appLang, "EST. HEIGHT", "الارتفاع المقدر"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = String.format(Locale.US, "%+.1f m", estHeightMeters),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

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
            drawCircle(
                color = if (isLevel) Color(0xFF16A34A) else muted,
                radius = 5.dp.toPx(),
                center = Offset(midX, midY),
                style = Stroke(1.5.dp.toPx())
            )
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
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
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
    appLang: AppLanguage = AppLanguage.ENGLISH,
    onSaveWaypoint: (CustomWaypoint) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(AppStrings.pick(appLang, "Parked Car", "موقف السيارة")) }
    var selectedCategory by remember { mutableStateOf(com.arballcompass.model.WaypointCategory.GENERAL) }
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
            Text(
                AppStrings.pick(appLang, "Save Waypoint", "حفظ نقطة مسار"),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppStrings.pick(
                        appLang,
                        "Pin a spot to project a straight 3D sight-line back to it with live distance.",
                        "احفظ موقعاً لرسم خط توجيه ثلاثي الأبعاد مباشر نحوه مع المسافة."
                    ),
                    fontSize = 12.sp,
                    color = muted
                )

                val presets = if (appLang == AppLanguage.ARABIC) {
                    listOf("موقف السيارة", "المخيم", "نقطة التجمع", "الفندق")
                } else {
                    listOf("Parked Car", "Camp", "Meeting Point", "Hotel")
                }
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
                    label = { Text(AppStrings.pick(appLang, "Waypoint Name", "اسم الموقع")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                WaypointCategoryPickerRow(
                    selected = selectedCategory,
                    appLang = appLang,
                    nightRed = nightRed,
                    onSelect = { selectedCategory = it }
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
                            text = if (location.hasFix) {
                                AppStrings.pick(appLang, "Current GPS", "موقعي الحالي")
                            } else {
                                AppStrings.pick(appLang, "No GPS Fix", "لا يوجد GPS")
                            },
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
                            text = AppStrings.pick(appLang, "Custom Lat/Lon", "إحداثيات يدوية"),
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
                            label = { Text("Lat") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lonInput,
                            onValueChange = { lonInput = it; errorText = null },
                            label = { Text("Lon") },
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
                            altitudeMeters = if (useCurrentGps) location.altitudeMeters else 0.0,
                            category = selectedCategory
                        )
                    )
                }
            ) {
                Text(AppStrings.pick(appLang, "Save Pin", "حفظ النقطة"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.pick(appLang, "Cancel", "إلغاء"), color = InkMuted)
            }
        }
    )
}

/**
 * Interactive Tap-on-AR Info Card shown when the user taps any 3D city, peak,
 * landmark, airport, Qibla, route stop, or waypoint pill on the live compass sphere.
 */
@Composable
fun TappedMarkerInfoCard(
    marker: ResolvedCityMarker,
    distanceUnit: DistanceUnit,
    angleUnit: AngleUnit,
    cityNameLanguage: CityNameLanguage,
    appLang: AppLanguage,
    isCurrentlyTracked: Boolean,
    nightRed: Boolean,
    onToggleTrackRedLine: () -> Unit,
    onOpenInMaps: () -> Unit,
    onShareQr: () -> Unit = {},
    onAddToRoute: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedPill else LightSurfaceWhite.copy(alpha = 0.96f)
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = when {
        nightRed -> NightRedInk
        marker.kind == MarkerKind.ACTIVE_ROUTE_STOP -> Color(0xFF0284C7)
        marker.kind == MarkerKind.QIBLA -> Color(0xFF059669)
        marker.kind == MarkerKind.HORIZON_PEAK -> Color(0xFF0D9488)
        marker.kind == MarkerKind.HORIZON_LANDMARK -> Color(0xFFD97706)
        marker.kind == MarkerKind.HORIZON_AIRPORT -> Color(0xFF7C3AED)
        marker.kind == MarkerKind.HORIZON_WATER -> Color(0xFF0891B2)
        marker.kind == MarkerKind.HORIZON_NATURE -> Color(0xFF15803D)
        marker.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(marker.waypointCategory?.colorHex ?: 0xFF4F46E5)
        marker.kind == MarkerKind.TRACKED_CITY -> Color(0xFFE11D48)
        else -> MaterialTheme.colorScheme.primary
    }

    val categoryLabel = when (marker.kind) {
        MarkerKind.ACTIVE_ROUTE_STOP -> AppStrings.pick(appLang, "ACTIVE ROUTE STOP", "محطة المسار الحالية")
        MarkerKind.QIBLA -> AppStrings.pick(appLang, "QIBLA DIRECTION", "اتجاه القبلة")
        MarkerKind.HORIZON_PEAK -> AppStrings.pick(appLang, "MOUNTAIN PEAK", "قمة جبلية")
        MarkerKind.HORIZON_LANDMARK -> AppStrings.pick(appLang, "HISTORICAL LANDMARK", "معلم تاريخي")
        MarkerKind.HORIZON_AIRPORT -> AppStrings.pick(appLang, "INTERNATIONAL AIRPORT", "مطار دولي")
        MarkerKind.HORIZON_WATER -> AppStrings.pick(appLang, "RIVER / LAKE", "نهر / بحيرة")
        MarkerKind.HORIZON_NATURE -> AppStrings.pick(appLang, "FOREST / NATURE", "غابة / طبيعة")
        MarkerKind.CUSTOM_WAYPOINT -> AppStrings.pick(appLang, "SAVED WAYPOINT", "نقطة محفوظة")
        MarkerKind.BACKTRACK_START -> AppStrings.pick(appLang, "BACKTRACK START", "نقطة بداية المسار")
        MarkerKind.TRACKED_CITY -> AppStrings.pick(appLang, "TRACKED DESTINATION", "وجهة متتبّعة")
        MarkerKind.HORIZON_CITY -> AppStrings.pick(appLang, "HORIZON CITY", "مدينة على الأفق")
    }

    val displayName = when (marker.kind) {
        MarkerKind.QIBLA -> QiblaReference.shortLabel(cityNameLanguage)
        else -> marker.city.displayName(cityNameLanguage)
    }
    val secondaryName = if (cityNameLanguage == CityNameLanguage.ARABIC && marker.city.arabicName.isNotBlank()) {
        "${marker.city.name} • ${marker.city.country}"
    } else if (marker.city.arabicName.isNotBlank()) {
        "${marker.city.arabicName} • ${marker.city.country}"
    } else {
        marker.city.country
    }

    val canToggleRedTrack = marker.kind != MarkerKind.QIBLA &&
        marker.kind != MarkerKind.CUSTOM_WAYPOINT &&
        marker.kind != MarkerKind.BACKTRACK_START &&
        marker.kind != MarkerKind.ACTIVE_ROUTE_STOP

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.4.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryLabel,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = displayName,
                    color = ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (secondaryName.isNotBlank()) {
                    Text(
                        text = secondaryName,
                        color = muted,
                        fontSize = 12.sp
                    )
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(AppStrings.pick(appLang, "DISTANCE", "المسافة"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = GeoMath.formatDistance(marker.distanceKm, distanceUnit),
                    color = ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(AppStrings.pick(appLang, "BEARING", "الاتجاه"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${GeoMath.formatHeading(marker.trueBearingDeg, angleUnit)} ${com.arballcompass.sensor.OrientationMath.azimuthToCardinal(marker.trueBearingDeg)}",
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (marker.city.elevationMeters != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(AppStrings.pick(appLang, "ELEVATION", "الارتفاع"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${marker.city.elevationMeters} m",
                        color = ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Text(AppStrings.pick(appLang, "COORDS", "الإحداثيات"), color = muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = String.format(Locale.US, "%.2f°, %.2f°", marker.city.latitude, marker.city.longitude),
                        color = ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (canToggleRedTrack) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCurrentlyTracked) Color(0xFFE11D48).copy(alpha = 0.14f) else Color(0xFFE11D48))
                        .border(1.dp, Color(0xFFE11D48), RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleTrackRedLine)
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCurrentlyTracked) {
                            AppStrings.pick(appLang, "Untrack", "إزالة الخط")
                        } else {
                            AppStrings.pick(appLang, "Red Line", "خط أحمر")
                        },
                        color = if (isCurrentlyTracked) Color(0xFFE11D48) else Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onAddToRoute != null && marker.kind != MarkerKind.ACTIVE_ROUTE_STOP) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1E0284C7))
                        .border(1.dp, Color(0xFF0284C7), RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddToRoute)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AppStrings.pick(appLang, "+Route", "+مسار"),
                        color = Color(0xFF0284C7),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenInMaps)
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = AppStrings.pick(appLang, "Maps", "الخرائط"),
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft)
                    .border(1.dp, border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onShareQr)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "QR",
                    color = ink,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

