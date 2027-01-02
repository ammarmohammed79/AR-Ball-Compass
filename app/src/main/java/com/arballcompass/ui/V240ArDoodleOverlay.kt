package com.arballcompass.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.V240ArDoodleMath
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.DoodleToolbarStyle
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
import com.arballcompass.ui.theme.LightSurfaceContainer
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.LocalM3ExpressiveConfig
import com.arballcompass.ui.theme.M3Grid
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedContainer
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NorthRed
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen live AR Doodle Canvas & Interactive Drawing Layer (v2.4.0).
 *
 * - Always renders existing strokes (WORLD_3D strokes track real-world buildings/peaks as you pan/tilt).
 * - When [drawModeActive] is true, captures smooth finger drags to draw Neon Glow, Solid Ink,
 *   Dashed Survey Lines, Direct Arrows, or Circle Callouts in 3D World-Lock or Screen-Lock mode.
 */
@Composable
fun ArDoodleCanvasLayer(
    uiState: CompassUiState,
    settings: CompassSettings,
    zoomRatio: Float,
    strokes: List<V240ArDoodleMath.DoodleStroke>,
    drawModeActive: Boolean,
    activeBrush: V240ArDoodleMath.BrushStyle,
    onStrokeCompleted: (V240ArDoodleMath.DoodleStroke) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var activeStroke by remember { mutableStateOf<V240ArDoodleMath.DoodleStroke?>(null) }
    var lastScreenX by remember { mutableStateOf(0f) }
    var lastScreenY by remember { mutableStateOf(0f) }

    val currentUiState by rememberUpdatedState(uiState)
    val currentSettings by rememberUpdatedState(settings)
    val currentZoom by rememberUpdatedState(zoomRatio)
    val currentBrush by rememberUpdatedState(activeBrush)
    val currentOnCompleted by rememberUpdatedState(onStrokeCompleted)

    fun buildParams(w: Float, h: Float): V240ArDoodleMath.CameraViewParams {
        return V240ArDoodleMath.CameraViewParams(
            trueAzimuthDeg = currentUiState.trueAzimuthDeg,
            pitchDeg = currentUiState.pitchDeg,
            rollDeg = currentUiState.rollDeg,
            verticalFovDeg = currentUiState.detectedCameraFovDeg ?: currentSettings.fovDegrees,
            zoomRatio = currentZoom,
            viewportWidthPx = w,
            viewportHeightPx = h
        )
    }

    val touchModifier = if (drawModeActive) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { startOffset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val anchor = if (currentSettings.doodleWorldLocked) {
                        V240ArDoodleMath.AnchorMode.WORLD_3D
                    } else {
                        V240ArDoodleMath.AnchorMode.SCREEN_2D
                    }
                    val firstPt = V240ArDoodleMath.screenToDoodlePoint(
                        screenX = startOffset.x,
                        screenY = startOffset.y,
                        params = buildParams(w, h),
                        anchor = anchor
                    )
                    lastScreenX = startOffset.x
                    lastScreenY = startOffset.y
                    activeStroke = V240ArDoodleMath.DoodleStroke(
                        id = UUID.randomUUID().toString(),
                        colorArgb = currentSettings.doodleColorArgb,
                        strokeWidthDp = currentSettings.doodleStrokeWidthDp,
                        brush = currentBrush,
                        anchor = anchor,
                        points = listOf(firstPt)
                    )
                },
                onDrag = { change, _ ->
                    change.consume()
                    val pos = change.position
                    val cur = activeStroke ?: return@detectDragGestures
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val isShape = cur.brush == V240ArDoodleMath.BrushStyle.ARROW ||
                        cur.brush == V240ArDoodleMath.BrushStyle.CIRCLE
                    if (!isShape && !V240ArDoodleMath.shouldAppendScreenSample(lastScreenX, lastScreenY, pos.x, pos.y, minStepPx = 5f)) {
                        return@detectDragGestures
                    }
                    lastScreenX = pos.x
                    lastScreenY = pos.y
                    val nextPt = V240ArDoodleMath.screenToDoodlePoint(
                        screenX = pos.x,
                        screenY = pos.y,
                        params = buildParams(w, h),
                        anchor = cur.anchor
                    )
                    activeStroke = if (isShape && cur.points.size >= 2) {
                        cur.copy(points = listOf(cur.points.first(), nextPt))
                    } else {
                        cur.copy(points = cur.points + nextPt)
                    }
                },
                onDragEnd = {
                    val finished = activeStroke
                    activeStroke = null
                    if (finished != null && finished.points.size >= 2) {
                        currentOnCompleted(finished)
                    }
                },
                onDragCancel = {
                    activeStroke = null
                }
            )
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .then(touchModifier)
    ) {
        if (strokes.isEmpty() && activeStroke == null) return@Canvas
        val params = V240ArDoodleMath.CameraViewParams(
            trueAzimuthDeg = uiState.trueAzimuthDeg,
            pitchDeg = uiState.pitchDeg,
            rollDeg = uiState.rollDeg,
            verticalFovDeg = uiState.detectedCameraFovDeg ?: settings.fovDegrees,
            zoomRatio = zoomRatio,
            viewportWidthPx = size.width,
            viewportHeightPx = size.height
        )
        for (st in strokes) {
            drawDoodleStrokeOnCanvas(st, params)
        }
        activeStroke?.let { drawDoodleStrokeOnCanvas(it, params) }
    }
}

private fun DrawScope.drawDoodleStrokeOnCanvas(
    st: V240ArDoodleMath.DoodleStroke,
    params: V240ArDoodleMath.CameraViewParams
) {
    if (st.points.size < 2) return
    val proj = st.points.map { V240ArDoodleMath.doodlePointToScreen(it, params, st.anchor) }
    if (proj.none { it.isInFront }) return

    val strokePx = st.strokeWidthDp.dp.toPx()
    val mainColor = Color(st.colorArgb)
    val dashEffect = if (st.brush == V240ArDoodleMath.BrushStyle.DASHED) {
        PathEffect.dashPathEffect(floatArrayOf(strokePx * 2.3f, strokePx * 1.5f), 0f)
    } else null

    fun renderPass(color: Color, widthPx: Float, effect: PathEffect? = dashEffect) {
        val style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)
        when (st.brush) {
            V240ArDoodleMath.BrushStyle.ARROW -> {
                val a = proj.first()
                val b = proj.last()
                if (!a.isInFront && !b.isInFront) return
                drawLine(color = color, start = Offset(a.x, a.y), end = Offset(b.x, b.y), strokeWidth = widthPx, cap = StrokeCap.Round)
                val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
                val headLen = (strokePx * 3.0f).coerceAtLeast(16.dp.toPx())
                val leftTip = Offset(
                    b.x - (headLen * cos(angle - Math.PI / 6.0)).toFloat(),
                    b.y - (headLen * sin(angle - Math.PI / 6.0)).toFloat()
                )
                val rightTip = Offset(
                    b.x - (headLen * cos(angle + Math.PI / 6.0)).toFloat(),
                    b.y - (headLen * sin(angle + Math.PI / 6.0)).toFloat()
                )
                drawLine(color = color, start = Offset(b.x, b.y), end = leftTip, strokeWidth = widthPx, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(b.x, b.y), end = rightTip, strokeWidth = widthPx, cap = StrokeCap.Round)
            }
            V240ArDoodleMath.BrushStyle.CIRCLE -> {
                val a = proj.first()
                val b = proj.last()
                if (!a.isInFront) return
                val r = hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat()
                if (r > 3f) {
                    drawCircle(color = color, radius = r, center = Offset(a.x, a.y), style = style)
                }
            }
            else -> {
                val path = Path()
                var started = false
                for (pt in proj) {
                    if (!pt.isInFront) {
                        started = false
                        continue
                    }
                    if (!started) {
                        path.moveTo(pt.x, pt.y)
                        started = true
                    } else {
                        path.lineTo(pt.x, pt.y)
                    }
                }
                drawPath(path = path, color = color, style = style)
            }
        }
    }

    when (st.brush) {
        V240ArDoodleMath.BrushStyle.NEON -> {
            // Vivid outer neon glow + crisp core
            renderPass(mainColor.copy(alpha = 0.28f), strokePx * 2.5f)
            renderPass(mainColor.copy(alpha = 0.55f), strokePx * 1.45f)
            renderPass(mainColor, strokePx)
        }
        else -> {
            // Outdoor contrast halo + crisp foreground ink
            renderPass(Color.Black.copy(alpha = 0.42f), strokePx + 2.4.dp.toPx())
            renderPass(mainColor, strokePx)
        }
    }
}

/**
 * Renders all 4 selectable AR Doodle Toolbar Designs (AD1–AD4) from the interactive catalog:
 * - AD1: Floating Side Capsule (vertical edge pill + slim top action strip)
 * - AD2: Bottom Expressive Drawer (full Material 3 drawer replacing Quick Dock while drawing)
 * - AD3: Compact Floating Pill (minimal corner chip that expands on tap)
 * - AD4: Surveyor Callout Suite (dark tactical bottom bar with Pen / Arrow / Circle / Dash / Neon)
 */
@Composable
fun ArDoodleToolbarOverlay(
    settings: CompassSettings,
    activeBrush: V240ArDoodleMath.BrushStyle,
    strokeCount: Int,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSelectBrush: (V240ArDoodleMath.BrushStyle) -> Unit,
    onSelectColor: (Long) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onToggleWorldLock: () -> Unit,
    onSelectToolbarStyle: (DoodleToolbarStyle) -> Unit,
    onUndo: () -> Unit,
    onClearAll: () -> Unit,
    onSnapPhoto: () -> Unit,
    onExitDrawMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val accent = MaterialTheme.colorScheme.primary
    val pillBg = if (nightRed) NightRedPill else LightSurfacePill
    val cardBg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedContainer else LightSurfaceContainer
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInk.copy(alpha = 0.72f) else InkSecondary

    var ad3Expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Slim Top Status & Action Bar (AD1–AD4 Layout Cycle + 3D Lock + Undo + Clear + Snap + Done)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                .shadow(5.dp, RoundedCornerShape(M3Grid.PillCorner))
                .clip(RoundedCornerShape(M3Grid.PillCorner))
                .background(if (settings.doodleToolbarStyle == DoodleToolbarStyle.SURVEYOR_SUITE && !nightRed) Color(0xEB0F172A) else pillBg)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isDarkBar = settings.doodleToolbarStyle == DoodleToolbarStyle.SURVEYOR_SUITE && !nightRed
            val topInk = if (isDarkBar) Color.White else ink

            // Cycle AD1..AD4 live!
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (isDarkBar) 0.28f else 0.14f))
                    .clickable {
                        m3.performTapHaptic(view)
                        val all = DoodleToolbarStyle.entries
                        val next = all[(all.indexOf(settings.doodleToolbarStyle) + 1) % all.size]
                        onSelectToolbarStyle(next)
                    }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = settings.doodleToolbarStyle.code,
                    color = if (isDarkBar) Color(0xFF38BDF8) else accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            // World-3D vs Screen-2D Toggle
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (settings.doodleWorldLocked) accent else if (isDarkBar) Color(0x26FFFFFF) else softBg)
                    .clickable {
                        m3.performTapHaptic(view)
                        onToggleWorldLock()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (settings.doodleWorldLocked) Icons.Rounded.Public else Icons.Rounded.Smartphone,
                    contentDescription = null,
                    tint = if (settings.doodleWorldLocked) Color.White else topInk,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (settings.doodleWorldLocked) "3D" else "2D",
                    color = if (settings.doodleWorldLocked) Color.White else topInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            IconButton(onClick = { m3.performTapHaptic(view); onUndo() }, enabled = strokeCount > 0, modifier = Modifier.size(28.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (strokeCount > 0) topInk else topInk.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { m3.performTapHaptic(view); onClearAll() }, enabled = strokeCount > 0, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = if (strokeCount > 0) NorthRed else topInk.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { m3.performTapHaptic(view); onSnapPhoto() }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Snap AR Photo", tint = if (isDarkBar) Color(0xFF38BDF8) else accent, modifier = Modifier.size(18.dp))
            }

            // Exit Draw Mode (keeps drawings visible in 3D!)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent)
                    .clickable {
                        m3.performTapHaptic(view)
                        onExitDrawMode()
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                Text(AppStrings.pick(appLang, "Done", "تم"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Toolbar Layout Variants (AD1–AD4)
        when (settings.doodleToolbarStyle) {
            DoodleToolbarStyle.SIDE_CAPSULE -> {
                // AD1: Floating Vertical Side Capsule on right edge + compact brush pills at bottom
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .shadow(6.dp, RoundedCornerShape(M3Grid.PillCorner))
                        .clip(RoundedCornerShape(M3Grid.PillCorner))
                        .background(pillBg)
                        .padding(horizontal = 7.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    V240ArDoodleMath.paletteHexColors.forEach { (hex, _) ->
                        val sel = settings.doodleColorArgb == hex
                        Box(
                            modifier = Modifier
                                .size(if (sel) 24.dp else 19.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (sel) 2.2.dp else 1.dp,
                                    color = if (sel) accent else Color(0x55000000),
                                    shape = CircleShape
                                )
                                .clickable {
                                    m3.performTapHaptic(view)
                                    onSelectColor(hex)
                                }
                        )
                    }
                    Box(modifier = Modifier.width(18.dp).height(1.dp).background(ink.copy(alpha = 0.2f)))
                    // Quick size cycle dot
                    listOf(3f, 6f, 11f, 18f).forEach { sz ->
                        val sel = kotlin.math.abs(settings.doodleStrokeWidthDp - sz) < 2f
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (sel) accent.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable {
                                    m3.performTapHaptic(view)
                                    onStrokeWidthChange(sz)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((sz * 0.72f).coerceIn(4f, 14f).dp)
                                    .clip(CircleShape)
                                    .background(if (sel) accent else ink)
                            )
                        }
                    }
                }

                // Compact Brush Mode Strip at bottom
                DoodleBrushStrip(
                    activeBrush = activeBrush,
                    darkMode = false,
                    nightRed = nightRed,
                    appLang = appLang,
                    onSelectBrush = onSelectBrush,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }

            DoodleToolbarStyle.BOTTOM_DRAWER -> {
                // AD2: Full Bottom Material 3 Expressive Drawer
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .shadow(8.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 8 Colors Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        V240ArDoodleMath.paletteHexColors.forEach { (hex, _) ->
                            val sel = settings.doodleColorArgb == hex
                            Box(
                                modifier = Modifier
                                    .size(if (sel) 30.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (sel) 2.5.dp else 1.dp,
                                        color = if (sel) accent else Color(0x55000000),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        m3.performTapHaptic(view)
                                        onSelectColor(hex)
                                    }
                            )
                        }
                    }

                    // Continuous Stroke Size Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${settings.doodleStrokeWidthDp.roundToInt()}dp",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(38.dp)
                        )
                        Slider(
                            value = settings.doodleStrokeWidthDp,
                            onValueChange = onStrokeWidthChange,
                            valueRange = 2f..22f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Brush Modes Row
                    DoodleBrushStrip(
                        activeBrush = activeBrush,
                        darkMode = false,
                        nightRed = nightRed,
                        appLang = appLang,
                        onSelectBrush = onSelectBrush
                    )
                }
            }

            DoodleToolbarStyle.COMPACT_PILL -> {
                // AD3: Minimal Floating Corner Pill that expands only when tapped
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 14.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = ad3Expanded, enter = fadeIn(), exit = fadeOut()) {
                        Column(
                            modifier = Modifier
                                .width(270.dp)
                                .shadow(8.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(cardBg)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                V240ArDoodleMath.paletteHexColors.forEach { (hex, _) ->
                                    val sel = settings.doodleColorArgb == hex
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(if (sel) 2.2.dp else 1.dp, if (sel) accent else Color(0x55000000), CircleShape)
                                            .clickable {
                                                m3.performTapHaptic(view)
                                                onSelectColor(hex)
                                            }
                                    )
                                }
                            }
                            Slider(
                                value = settings.doodleStrokeWidthDp,
                                onValueChange = onStrokeWidthChange,
                                valueRange = 2f..22f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                            DoodleBrushStrip(
                                activeBrush = activeBrush,
                                darkMode = false,
                                nightRed = nightRed,
                                appLang = appLang,
                                onSelectBrush = onSelectBrush
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .shadow(6.dp, RoundedCornerShape(M3Grid.PillCorner))
                            .clip(RoundedCornerShape(M3Grid.PillCorner))
                            .background(pillBg)
                            .clickable {
                                m3.performTapHaptic(view)
                                ad3Expanded = !ad3Expanded
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(settings.doodleColorArgb))
                                .border(1.dp, Color(0x55000000), CircleShape)
                        )
                        Text(
                            text = "${settings.doodleStrokeWidthDp.roundToInt()}dp • ${if (appLang == AppLanguage.ARABIC) activeBrush.arabicName else activeBrush.displayName}",
                            color = ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                }
            }

            DoodleToolbarStyle.SURVEYOR_SUITE -> {
                // AD4: Dark Obsidian Tactical Surveyor Callout Suite
                val darkBg = if (nightRed) NightRedSurface else Color(0xEB0F172A)
                val darkFg = if (nightRed) NightRedInk else Color.White
                val darkSub = if (nightRed) NightRedInk.copy(alpha = 0.7f) else Color(0xFF94A3B8)

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .shadow(8.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(darkBg)
                        .border(1.dp, if (nightRed) NightRedBorder else Color(0x2EFFFFFF), RoundedCornerShape(22.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Surveyor Tools Strip (Neon / Solid / Dashed / Arrow / Circle)
                    DoodleBrushStrip(
                        activeBrush = activeBrush,
                        darkMode = !nightRed,
                        nightRed = nightRed,
                        appLang = appLang,
                        onSelectBrush = onSelectBrush
                    )

                    // Colors + Quick Size Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            V240ArDoodleMath.paletteHexColors.take(6).forEach { (hex, _) ->
                                val sel = settings.doodleColorArgb == hex
                                Box(
                                    modifier = Modifier
                                        .size(if (sel) 24.dp else 19.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (sel) 2.dp else 1.dp, if (sel) Color.White else Color(0x44FFFFFF), CircleShape)
                                        .clickable {
                                            m3.performTapHaptic(view)
                                            onSelectColor(hex)
                                        }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("S" to 3f, "M" to 6f, "L" to 11f, "XL" to 18f).forEach { (lbl, sz) ->
                                val sel = kotlin.math.abs(settings.doodleStrokeWidthDp - sz) < 2f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) Color(0xFF0284C7) else Color(0x1FFFFFFF))
                                        .clickable {
                                            m3.performTapHaptic(view)
                                            onStrokeWidthChange(sz)
                                        }
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Text(lbl, color = if (sel) Color.White else darkSub, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoodleBrushStrip(
    activeBrush: V240ArDoodleMath.BrushStyle,
    darkMode: Boolean,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSelectBrush: (V240ArDoodleMath.BrushStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val accent = MaterialTheme.colorScheme.primary
    val pillBg = when {
        darkMode -> Color(0x26FFFFFF)
        nightRed -> NightRedContainer
        else -> LightSurfacePill
    }
    val fg = if (darkMode) Color.White else if (nightRed) NightRedInk else InkPrimary

    val items = listOf(
        Triple(V240ArDoodleMath.BrushStyle.NEON, Icons.Rounded.Brush, AppStrings.pick(appLang, "Neon", "نيون")),
        Triple(V240ArDoodleMath.BrushStyle.SOLID, Icons.Rounded.Edit, AppStrings.pick(appLang, "Ink", "حبر")),
        Triple(V240ArDoodleMath.BrushStyle.DASHED, Icons.Rounded.LinearScale, AppStrings.pick(appLang, "Dash", "متقطّع")),
        Triple(V240ArDoodleMath.BrushStyle.ARROW, Icons.Rounded.NorthEast, AppStrings.pick(appLang, "Arrow", "سهم")),
        Triple(V240ArDoodleMath.BrushStyle.CIRCLE, Icons.Rounded.RadioButtonUnchecked, AppStrings.pick(appLang, "Circle", "دائرة"))
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (brush, icon, label) ->
            val sel = brush == activeBrush
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(if (sel) 12.dp else 18.dp))
                    .background(if (sel) accent else pillBg)
                    .clickable {
                        m3.performTapHaptic(view)
                        onSelectBrush(brush)
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = label, tint = if (sel) Color.White else fg, modifier = Modifier.size(15.dp))
                Text(
                    text = label,
                    color = if (sel) Color.White else fg,
                    fontSize = 11.sp,
                    fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
