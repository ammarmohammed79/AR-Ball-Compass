package com.arballcompass.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.EmfStatus
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedInkMuted
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 3D Figure-8 magnetometer calibration guide dialog.
 * Shows an animated phone tracing a figure-8 path, live µT EMF reading,
 * and auto-closes cleanly once accuracy reaches HIGH (when opened by auto-prompt).
 */
@Composable
fun CalibrationDialog(
    accuracy: SensorAccuracy,
    magneticFieldMicroTesla: Float = 0f,
    emfStatus: EmfStatus = EmfStatus.NORMAL,
    autoCloseOnHigh: Boolean = false,
    nightRed: Boolean = false,
    appLang: AppLanguage = AppLanguage.ENGLISH,
    onOpenSunMoonAlignment: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary

    LaunchedEffect(accuracy, emfStatus, autoCloseOnHigh) {
        if (autoCloseOnHigh && accuracy == SensorAccuracy.HIGH && emfStatus == EmfStatus.NORMAL) {
            delay(1200L)
            onDismiss()
        }
    }

    val transition = rememberInfiniteTransition(label = "figure8")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "figure8Phase"
    )

    val accColor = when {
        nightRed -> NightRedInk
        accuracy == SensorAccuracy.HIGH -> GpsGreen
        accuracy == SensorAccuracy.MEDIUM -> accent
        accuracy == SensorAccuracy.LOW -> WarnAmber
        else -> NorthRed
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bg,
        titleContentColor = ink,
        textContentColor = muted,
        title = {
            Text(
                text = AppStrings.pick(appLang, "3D Compass Calibration", "معايرة البوصلة ثلاثية الأبعاد"),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rx = size.width * 0.35f
                    val ry = size.height * 0.34f

                    val path = Path()
                    val steps = 90
                    for (i in 0..steps) {
                        val t = (i.toFloat() / steps) * (2.0 * PI).toFloat()
                        val px = cx + rx * sin(t)
                        val py = cy + ry * sin(t) * cos(t) * 1.9f
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = 0.28f),
                        style = Stroke(width = 4.dp.toPx())
                    )

                    val dotX = cx + rx * sin(phase)
                    val dotY = cy + ry * sin(phase) * cos(phase) * 1.9f
                    val tiltAngle = (cos(phase) * 35f)
                    drawCircle(
                        color = accent.copy(alpha = 0.16f),
                        radius = 20.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                    // Animated miniature phone silhouette rotating along the figure-8
                    rotate(degrees = tiltAngle, pivot = Offset(dotX, dotY)) {
                        val pw = 16.dp.toPx()
                        val ph = 26.dp.toPx()
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(dotX - pw / 2f, dotY - ph / 2f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawRoundRect(
                            color = bg,
                            topLeft = Offset(dotX - pw / 2f + 2.5.dp.toPx(), dotY - ph / 2f + 3.dp.toPx()),
                            size = Size(pw - 5.dp.toPx(), ph - 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (accuracy == SensorAccuracy.HIGH && emfStatus == EmfStatus.NORMAL) {
                        AppStrings.pick(appLang, "Accuracy: HIGH ✓ (Calibrated)", "الدقة: عالية ✓ (تمت المعايرة)")
                    } else {
                        "${AppStrings.pick(appLang, "Sensor Accuracy", "دقة الحساس")}: ${accuracy.label.uppercase()}"
                    },
                    color = accColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                if (magneticFieldMicroTesla > 0.5f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "EMF: ${magneticFieldMicroTesla.roundToInt()} µT (${emfStatus.label} • Earth ~25–65 µT)",
                        color = if (emfStatus == EmfStatus.INTERFERENCE) NorthRed else muted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = AppStrings.pick(
                        appLang,
                        "Move your phone smoothly in a figure-8 pattern while rotating your wrist. Keep away from magnetic cases, metal desks, and speakers.",
                        "حرّك هاتفك بسلاسة على شكل الرقم 8 في الهواء مع تدوير معصمك، وابتعد عن الأغلفة المغناطيسية والمعادن والسماعات."
                    ),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = muted
                )
            }
        },
        dismissButton = if (onOpenSunMoonAlignment != null) {
            {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenSunMoonAlignment()
                    }
                ) {
                    Text(
                        text = AppStrings.pick(appLang, "Align w/ Sun/Moon", "معايرة بالشمس/القمر"),
                        color = WarnAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else null,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = AppStrings.pick(appLang, "Done", "تم"),
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
