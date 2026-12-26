package com.arballcompass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.GeoMath
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.MarkerKind
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightBorderSubtle
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NorthRed
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Top-down Flat-Table Compass Mode with precision 2-Axis Bubble Level.
 * Activates smoothly when the phone is placed flat face-up on a surface or toggled manually.
 */
@Composable
fun FlatCompassOverlay(
    azimuthDeg: Float,
    trueAzimuthDeg: Float,
    pitchDeg: Float,
    rollDeg: Float,
    cardinal: String,
    angleUnit: AngleUnit,
    markers: List<ResolvedCityMarker>,
    nightRed: Boolean,
    appLang: AppLanguage,
    onDismissFlatMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.96f) else LightSurfaceWhite.copy(alpha = 0.95f)
    val dialBg = if (nightRed) Color(0xFF1A0606) else Color(0xFFF8FAFC)
    val border = if (nightRed) NightRedBorder else LightBorderSubtle
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) Color(0xFFB91C1C) else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    // Flat pitch is around -90° when screen faces up; offset relative to -90° gives tilt from flat
    val flatPitchOffset = (pitchDeg + 90f).coerceIn(-30f, 30f)
    val flatRollOffset = rollDeg.coerceIn(-30f, 30f)
    val isLevel = abs(flatPitchOffset) < 2.2f && abs(flatRollOffset) < 2.2f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = AppStrings.pick(appLang, "FLAT COMPASS & BUBBLE LEVEL", "البوصلة الأفقية وميزان الفقاعة"),
                color = muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${GeoMath.formatHeading(azimuthDeg, angleUnit)}  $cardinal",
                color = ink,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Top-down rotating compass dial + 2-axis center bubble level
            Box(
                modifier = Modifier
                    .size(268.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(dialBg)
                    .border(2.dp, border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(258.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension * 0.46f

                    // Fixed top lubber triangle (phone nose direction)
                    val lubber = Path().apply {
                        moveTo(cx, cy - outerR - 8.dp.toPx())
                        lineTo(cx - 6.dp.toPx(), cy - outerR + 3.dp.toPx())
                        lineTo(cx + 6.dp.toPx(), cy - outerR + 3.dp.toPx())
                        close()
                    }
                    drawPath(lubber, color = accent)

                    // Rotating compass rose
                    rotate(degrees = -azimuthDeg, pivot = Offset(cx, cy)) {
                        for (deg in 0 until 360 step 5) {
                            val rad = Math.toRadians(deg.toDouble())
                            val isCard = deg % 90 == 0
                            val isMajor = deg % 30 == 0
                            val tickLen = when {
                                isCard -> 16.dp.toPx()
                                isMajor -> 11.dp.toPx()
                                else -> 5.dp.toPx()
                            }
                            val x1 = cx + outerR * sin(rad).toFloat()
                            val y1 = cy - outerR * cos(rad).toFloat()
                            val x2 = cx + (outerR - tickLen) * sin(rad).toFloat()
                            val y2 = cy - (outerR - tickLen) * cos(rad).toFloat()
                            drawLine(
                                color = when {
                                    deg == 0 -> NorthRed
                                    isCard -> ink
                                    isMajor -> muted
                                    else -> border
                                },
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = if (isCard) 3.dp.toPx() else if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Bold North pointer diamond inside dial
                        val northNeedle = Path().apply {
                            moveTo(cx, cy - outerR + 20.dp.toPx())
                            lineTo(cx - 9.dp.toPx(), cy - outerR + 40.dp.toPx())
                            lineTo(cx + 9.dp.toPx(), cy - outerR + 40.dp.toPx())
                            close()
                        }
                        drawPath(northNeedle, color = NorthRed)
                    }

                    // Priority target direction markers around perimeter (Qibla, Waypoints, Tracked Cities)
                    for (m in markers.filter { it.isTrackedTarget }) {
                        val deltaRad = Math.toRadians(GeoMath.signedAzimuthDiffDeg(trueAzimuthDeg, m.trueBearingDeg).toDouble())
                        val mx = cx + (outerR - 22.dp.toPx()) * sin(deltaRad).toFloat()
                        val my = cy - (outerR - 22.dp.toPx()) * cos(deltaRad).toFloat()
                        val c = when {
                            nightRed -> NightRedInk
                            m.kind == MarkerKind.QIBLA -> Color(0xFF059669)
                            m.kind == MarkerKind.BACKTRACK_START -> Color(0xFFD97706)
                            m.kind == MarkerKind.CUSTOM_WAYPOINT -> Color(0xFF4F46E5)
                            else -> Color(0xFFE11D48)
                        }
                        drawLine(
                            color = c.copy(alpha = 0.45f),
                            start = Offset(cx, cy),
                            end = Offset(mx, my),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawCircle(color = c, radius = 5.5.dp.toPx(), center = Offset(mx, my))
                    }

                    // Center 2-Axis Bubble Level Circle
                    val levelR = 46.dp.toPx()
                    drawCircle(
                        color = if (isLevel) GpsGreen.copy(alpha = 0.14f) else border.copy(alpha = 0.25f),
                        radius = levelR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (isLevel) GpsGreen else muted.copy(alpha = 0.6f),
                        radius = levelR,
                        center = Offset(cx, cy),
                        style = Stroke(1.6.dp.toPx())
                    )
                    // Bullseye target ring
                    drawCircle(
                        color = if (isLevel) GpsGreen else muted.copy(alpha = 0.5f),
                        radius = 12.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(1.4.dp.toPx())
                    )
                    // Moving 2-axis bubble
                    val bx = cx + (flatRollOffset / 25f).coerceIn(-1f, 1f) * (levelR - 11.dp.toPx())
                    val by = cy + (flatPitchOffset / 25f).coerceIn(-1f, 1f) * (levelR - 11.dp.toPx())
                    drawCircle(
                        color = if (isLevel) GpsGreen else accent,
                        radius = 10.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = if (isLevel) {
                        AppStrings.pick(appLang, "LEVEL ✓", "مستوٍ تماماً ✓")
                    } else {
                        String.format("TILT %+.1f° / %+.1f°", flatPitchOffset, flatRollOffset)
                    },
                    color = if (isLevel) GpsGreen else muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent, RoundedCornerShape(50))
                    .clickable(onClick = onDismissFlatMode)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = AppStrings.pick(appLang, "Return to 3D AR Sphere", "العودة للبوصلة ثلاثية الأبعاد"),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
