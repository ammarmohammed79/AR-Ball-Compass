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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.model.SensorAccuracy
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.NorthRed
import com.arballcompass.ui.theme.WarnAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Light / White animated Figure-8 magnetometer calibration guide dialog.
 */
@Composable
fun CalibrationDialog(
    accuracy: SensorAccuracy,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "figure8")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "figure8Phase"
    )

    val accColor = when (accuracy) {
        SensorAccuracy.HIGH -> GpsGreen
        SensorAccuracy.MEDIUM -> accent
        SensorAccuracy.LOW -> WarnAmber
        SensorAccuracy.UNRELIABLE -> NorthRed
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurfaceWhite,
        titleContentColor = InkPrimary,
        textContentColor = InkSecondary,
        title = {
            Text(
                text = "Compass Calibration",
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
                        .height(120.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rx = size.width * 0.34f
                    val ry = size.height * 0.34f

                    val path = Path()
                    val steps = 80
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
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = 14.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                    drawCircle(
                        color = accent,
                        radius = 7.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Current Sensor Accuracy: ${accuracy.label}",
                    color = accColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Move your phone smoothly in a figure-8 pattern in mid-air while rotating your wrist. Keep away from magnetic phone cases, metal desks, and speakers for optimal AR sphere precision.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = InkSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
