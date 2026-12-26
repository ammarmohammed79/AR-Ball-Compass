package com.arballcompass.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.CelestialMath
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.OpticalAlignmentMath
import com.arballcompass.geo.QrCodeGenerator
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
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
import com.arballcompass.ui.theme.WarnAmber
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Aviation-style linear horizontal compass heading tape displayed at the top of the AR HUD.
 * Displays 5°/10° ticks, cardinal markers, tracked target bugs, Course Lock bug, and a
 * boxed center lubber readout.
 */
@Composable
fun AviationHeadingTape(
    displayAzimuthDeg: Float,
    trueAzimuthDeg: Float,
    angleUnit: AngleUnit,
    markers: List<ResolvedCityMarker>,
    courseLockDisplayAzimuthDeg: Float?,
    isLiveCamera: Boolean,
    nightRed: Boolean,
    highContrast: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        nightRed -> NightRedPill.copy(alpha = if (highContrast) 0.96f else 0.80f)
        highContrast -> Color(0xE80F172A)
        isLiveCamera -> Color(0x660F172A)
        else -> LightSurfacePill.copy(alpha = 0.92f)
    }
    val borderColor = when {
        nightRed -> NightRedBorder
        highContrast -> Color.White
        isLiveCamera -> Color(0x66FFFFFF)
        else -> LightBorderSubtle
    }
    val tickColor = when {
        nightRed -> NightRedInk
        isLiveCamera || highContrast -> Color.White
        else -> InkPrimary
    }
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (highContrast) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val spanDeg = 100f // ±50° visible across tape width
            val pxPerDeg = w / spanDeg

            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    (tickColor.alpha * 255).toInt(),
                    (tickColor.red * 255).toInt(),
                    (tickColor.green * 255).toInt(),
                    (tickColor.blue * 255).toInt()
                )
                textSize = (if (highContrast) 11.5f else 10.5f) * density
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
            }
            val northPaint = android.graphics.Paint(textPaint).apply {
                color = android.graphics.Color.parseColor("#FF4D5A")
                textSize = (if (highContrast) 12.5f else 11.5f) * density
            }

            val startDeg = floor((displayAzimuthDeg - spanDeg * 0.5f) / 5f).toInt() * 5
            val endDeg = startDeg + spanDeg.toInt() + 10

            for (rawDeg in startDeg..endDeg step 5) {
                val delta = rawDeg - displayAzimuthDeg
                val x = cx + delta * pxPerDeg
                if (x < 6f || x > w - 6f) continue

                val norm = ((rawDeg % 360) + 360) % 360
                val isMajor = norm % 15 == 0
                val isCardinal = norm % 45 == 0
                val tickH = when {
                    isCardinal -> 12.dp.toPx()
                    isMajor -> 8.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val strokeW = when {
                    highContrast && isMajor -> 2.2.dp.toPx()
                    isMajor -> 1.5.dp.toPx()
                    else -> 1.0.dp.toPx()
                }
                val lineClr = if (norm == 0) Color(0xFFFF4D5A) else tickColor.copy(alpha = if (isMajor) 0.95f else 0.55f)
                drawLine(
                    color = lineClr,
                    start = Offset(x, h - tickH),
                    end = Offset(x, h - 1.dp.toPx()),
                    strokeWidth = strokeW
                )

                // Avoid colliding with the center digital readout box
                if (abs(x - cx) > 36.dp.toPx()) {
                    val label = when (norm) {
                        0 -> "N"
                        45 -> "NE"
                        90 -> "E"
                        135 -> "SE"
                        180 -> "S"
                        225 -> "SW"
                        270 -> "W"
                        315 -> "NW"
                        else -> if (norm % 30 == 0) String.format(Locale.US, "%03d", norm) else null
                    }
                    if (label != null) {
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            x,
                            18.dp.toPx(),
                            if (norm == 0) northPaint else textPaint
                        )
                    }
                }
            }

            // Tracked priority target bugs on tape
            for (m in markers.filter { it.isTrackedTarget }) {
                val delta = GeoMath.signedAzimuthDiffDeg(trueAzimuthDeg, m.trueBearingDeg)
                if (abs(delta) <= spanDeg * 0.48f) {
                    val tx = cx + delta * pxPerDeg
                    val bugColor = when {
                        nightRed -> NightRedInk
                        m.kind == MarkerKind.QIBLA -> Color(0xFF10B981)
                        m.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF818CF8)
                        else -> Color(0xFFFB7185)
                    }
                    drawCircle(color = bugColor, radius = 3.5.dp.toPx(), center = Offset(tx, h - 14.dp.toPx()))
                }
            }

            // Course Lock bug triangle on top edge of tape
            if (courseLockDisplayAzimuthDeg != null) {
                val delta = GeoMath.signedAzimuthDiffDeg(displayAzimuthDeg, courseLockDisplayAzimuthDeg)
                val clampedX = (cx + delta * pxPerDeg).coerceIn(10.dp.toPx(), w - 10.dp.toPx())
                val bugColor = if (abs(delta) > OpticalAlignmentMath.COURSE_DRIFT_THRESHOLD_DEG) WarnAmber else GpsGreen
                val bugPath = Path().apply {
                    moveTo(clampedX, 11.dp.toPx())
                    lineTo(clampedX - 5.dp.toPx(), 2.dp.toPx())
                    lineTo(clampedX + 5.dp.toPx(), 2.dp.toPx())
                    close()
                }
                drawPath(bugPath, color = bugColor)
            }

            // Center lubber pointer triangle
            val lubberPath = Path().apply {
                moveTo(cx, h - 12.dp.toPx())
                lineTo(cx - 5.dp.toPx(), h - 2.dp.toPx())
                lineTo(cx + 5.dp.toPx(), h - 2.dp.toPx())
                close()
            }
            drawPath(lubberPath, color = if (nightRed) NightRedInk else accent)
        }

        // Center boxed digital heading readout
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (nightRed) NightRedSurface else Color(0xF00F172A))
                .border(1.2.dp, if (nightRed) NightRedInk else accent, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = GeoMath.formatHeading(displayAzimuthDeg, angleUnit),
                color = if (nightRed) NightRedInk else Color.White,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/**
 * Compact Course Lock & Drift Alert HUD pill showing locked course heading and live
 * steering instruction when drifting > ±10° off course.
 */
@Composable
fun CourseLockBanner(
    driftState: OpticalAlignmentMath.CourseDriftState,
    angleUnit: AngleUnit,
    nightRed: Boolean,
    highContrast: Boolean,
    appLang: AppLanguage,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        nightRed -> NightRedPill
        highContrast -> Color.White
        else -> LightSurfacePill
    }
    val statusColor = when {
        nightRed -> NightRedInk
        driftState.isOffCourse -> NorthRed
        else -> GpsGreen
    }
    val ink = if (nightRed) NightRedInk else InkPrimary
    val deltaRounded = driftState.signedDriftDeg.roundToInt()

    val steerText = when (driftState.steerDirection) {
        OpticalAlignmentMath.SteerDirection.ON_COURSE ->
            AppStrings.pick(appLang, "ON COURSE ✓", "على المسار ✓")
        OpticalAlignmentMath.SteerDirection.TURN_LEFT ->
            AppStrings.pick(appLang, "DRIFT +${abs(deltaRounded)}°  ← TURN LEFT", "انحراف +${abs(deltaRounded)}° ← اتجه يساراً")
        OpticalAlignmentMath.SteerDirection.TURN_RIGHT ->
            AppStrings.pick(appLang, "DRIFT -${abs(deltaRounded)}°  TURN RIGHT →", "انحراف -${abs(deltaRounded)}° اتجه يميناً →")
    }

    Row(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (highContrast || driftState.isOffCourse) 1.8.dp else 1.2.dp, statusColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Navigation,
            contentDescription = "Course Lock",
            tint = statusColor,
            modifier = Modifier.size(16.dp)
        )
        Column {
            Text(
                text = "${AppStrings.pick(appLang, "COURSE", "المسار")} ${GeoMath.formatHeading(driftState.lockedCourseDeg, angleUnit)}",
                color = ink,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = steerText,
                color = statusColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Unlock Course",
            tint = if (nightRed) NightRedInkMuted else InkSecondary,
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onClear)
        )
    }
}

/**
 * Interactive Sun / Moon Optical True-North Alignment overlay.
 * Lets the user aim the center AR reticle directly at the real Sun or Moon in the camera
 * and tap "Align Now" to compute astronomical heading & pitch calibration offsets.
 */
@Composable
fun OpticalAlignmentOverlay(
    selectedTarget: OpticalAlignmentMath.CelestialTarget,
    celestialSnapshot: CelestialMath.CelestialSnapshot?,
    rawTrueAzimuthDeg: Float,
    rawPitchDeg: Float,
    currentHeadingOffsetDeg: Float,
    currentPitchOffsetDeg: Float,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSelectTarget: (OpticalAlignmentMath.CelestialTarget) -> Unit,
    onApplyAlignment: (headingOffsetDeg: Float, pitchOffsetDeg: Float) -> Unit,
    onResetOffset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite.copy(alpha = 0.96f)
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val border = if (nightRed) NightRedBorder else Color(0xFFF59E0B)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary

    val targetPos = when (selectedTarget) {
        OpticalAlignmentMath.CelestialTarget.SUN -> celestialSnapshot?.sun
        OpticalAlignmentMath.CelestialTarget.MOON -> celestialSnapshot?.moon?.position
    }

    val computed = targetPos?.let { pos ->
        OpticalAlignmentMath.computeOpticalAlignmentOffset(
            rawTrueAzimuthDeg = rawTrueAzimuthDeg,
            rawPitchDeg = rawPitchDeg,
            celestialAzimuthDeg = pos.azimuthDeg,
            celestialAltitudeDeg = pos.altitudeDeg
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.6.dp, border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, "SUN / MOON OPTICAL ALIGNMENT", "المعايرة البصرية بالشمس أو القمر"),
                color = if (nightRed) NightRedInk else Color(0xFFD97706),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Alignment", tint = muted, modifier = Modifier.size(18.dp))
            }
        }

        // Sun / Moon selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val sunSelected = selectedTarget == OpticalAlignmentMath.CelestialTarget.SUN
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sunSelected) Color(0x26F59E0B) else softBg)
                    .border(1.2.dp, if (sunSelected) Color(0xFFF59E0B) else LightBorderSubtle, RoundedCornerShape(10.dp))
                    .clickable { onSelectTarget(OpticalAlignmentMath.CelestialTarget.SUN) }
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = AppStrings.pick(appLang, "Align to Sun", "معايرة بالشمس"),
                    color = ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val moonSelected = selectedTarget == OpticalAlignmentMath.CelestialTarget.MOON
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (moonSelected) Color(0x266366F1) else softBg)
                    .border(1.2.dp, if (moonSelected) Color(0xFF6366F1) else LightBorderSubtle, RoundedCornerShape(10.dp))
                    .clickable { onSelectTarget(OpticalAlignmentMath.CelestialTarget.MOON) }
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = AppStrings.pick(appLang, "Align to Moon", "معايرة بالقمر"),
                    color = ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (targetPos == null) {
            Text(
                text = AppStrings.pick(
                    appLang,
                    "Waiting for GPS fix to compute exact astronomical Sun & Moon position...",
                    "بانتظار إشارة GPS لحساب الموقع الفلكي الدقيق للشمس والقمر..."
                ),
                color = NorthRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            val isVisible = targetPos.altitudeDeg > -1f
            Text(
                text = if (selectedTarget == OpticalAlignmentMath.CelestialTarget.SUN) {
                    AppStrings.pick(
                        appLang,
                        "Aim the center reticle at the real Sun on your screen (never stare directly at the Sun), then tap Align Now.",
                        "وجّه نقطة التصويب بالمنتصف نحو الشمس الحقيقية على شاشة الهاتف (لا تنظر للشمس مباشرة) ثم اضغط طابِق الآن."
                    )
                } else {
                    AppStrings.pick(
                        appLang,
                        "Aim the center reticle at the real Moon in the camera, then tap Align Now.",
                        "وجّه نقطة التصويب بالمنتصف نحو القمر الحقيقي في الكاميرا ثم اضغط طابِق الآن."
                    )
                },
                color = muted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(softBg)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(AppStrings.pick(appLang, "TRUE SKY POS", "الموقع الفلكي"), color = muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(Locale.US, "AZ %.0f° • EL %+.0f°", targetPos.azimuthDeg, targetPos.altitudeDeg),
                        color = if (isVisible) ink else NorthRed,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(AppStrings.pick(appLang, "COMPUTED TRIM", "التصحيح المحسوب"), color = muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (computed != null) {
                            String.format(Locale.US, "HDG %+.1f° • EL %+.1f°", computed.headingOffsetDeg, computed.pitchOffsetDeg)
                        } else "--",
                        color = if (nightRed) NightRedInk else Color(0xFF059669),
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (!isVisible) {
                Text(
                    text = AppStrings.pick(
                        appLang,
                        "Note: Selected body is currently below the horizon (${targetPos.altitudeDeg.roundToInt()}°).",
                        "ملاحظة: الجرم المختار تحت الأفق حالياً (${targetPos.altitudeDeg.roundToInt()}°)."
                    ),
                    color = WarnAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (currentHeadingOffsetDeg != 0f || currentPitchOffsetDeg != 0f) {
                OutlinedButton(
                    onClick = onResetOffset,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(AppStrings.pick(appLang, "Reset", "تصفير"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NorthRed)
                }
            }
            Button(
                onClick = {
                    computed?.let { onApplyAlignment(it.headingOffsetDeg, it.pitchOffsetDeg) }
                },
                enabled = computed != null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (nightRed) NightRedInk else Color(0xFF059669)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = AppStrings.pick(appLang, "Align Now ✓", "طابِق الآن ✓"),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/**
 * Target payload passed into [QrShareDialog].
 */
data class ShareableLocationTarget(
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val bearingText: String? = null,
    val distanceText: String? = null
)

/**
 * Instant QR Code & Text Card Share Dialog for either the user's current GPS position
 * or any tapped/tracked city, landmark, airport, peak, or custom waypoint.
 */
@Composable
fun QrShareDialog(
    initialTarget: ShareableLocationTarget,
    alternateTargets: List<ShareableLocationTarget> = emptyList(),
    nightRed: Boolean,
    appLang: AppLanguage,
    onCopiedToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTarget by remember(initialTarget) { mutableStateOf(initialTarget) }
    var linkFormat by remember { mutableStateOf(QrCodeGenerator.QrLinkFormat.GEO_URI) }

    val qrPayload = remember(selectedTarget, linkFormat) {
        QrCodeGenerator.buildLocationQrPayload(
            name = selectedTarget.title,
            latitude = selectedTarget.latitude,
            longitude = selectedTarget.longitude,
            format = linkFormat
        )
    }

    val qrBitmap = remember(qrPayload) {
        val matrix = QrCodeGenerator.encode(qrPayload)
        QrCodeGenerator.renderToBitmap(matrix, targetSizePx = 560)
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.pick(appLang, "Instant QR Location Share", "مشاركة الموقع عبر QR"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick target switcher when multiple targets are available
                val allOptions = remember(initialTarget, alternateTargets) {
                    (listOf(initialTarget) + alternateTargets).distinctBy {
                        "${it.title}_${(it.latitude * 1000).toInt()}_${(it.longitude * 1000).toInt()}"
                    }
                }
                if (allOptions.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allOptions.forEach { option ->
                            val isSelected = option == selectedTarget
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) accent.copy(alpha = 0.16f) else softBg)
                                    .border(1.dp, if (isSelected) accent else LightBorderSubtle, RoundedCornerShape(50))
                                    .clickable { selectedTarget = option }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = option.title.take(18),
                                    color = if (isSelected) accent else ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Pure-white scannable QR card
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.5.dp, if (nightRed) NightRedBorder else Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Location QR Code",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = selectedTarget.title,
                    color = ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = String.format(Locale.US, "%.5f°, %.5f°", selectedTarget.latitude, selectedTarget.longitude),
                    color = accent,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                // Format switcher: geo: URI vs Google Maps Link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QrCodeGenerator.QrLinkFormat.entries.forEach { fmt ->
                        val active = linkFormat == fmt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.14f) else softBg)
                                .border(1.dp, if (active) accent else LightBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { linkFormat = fmt }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (appLang == AppLanguage.ARABIC) fmt.arabicName else fmt.displayName,
                                color = if (active) ink else muted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Action buttons: Share text card + Copy coords
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val coords = String.format(Locale.US, "%.5f, %.5f", selectedTarget.latitude, selectedTarget.longitude)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Coordinates", coords))
                            onCopiedToast(AppStrings.pick(appLang, "Coordinates copied", "تم نسخ الإحداثيات"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(AppStrings.pick(appLang, "Copy", "نسخ"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val shareText = QrCodeGenerator.buildShareTextCard(
                                name = selectedTarget.title,
                                latitude = selectedTarget.latitude,
                                longitude = selectedTarget.longitude,
                                bearingText = selectedTarget.bearingText,
                                distanceText = selectedTarget.distanceText,
                                isArabic = appLang == AppLanguage.ARABIC
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, selectedTarget.title)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, selectedTarget.title))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(AppStrings.pick(appLang, "Share", "مشاركة"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.pick(appLang, "Done", "تم"), color = InkMuted, fontWeight = FontWeight.Bold)
            }
        }
    )
}
