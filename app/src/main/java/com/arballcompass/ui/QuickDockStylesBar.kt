package com.arballcompass.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.DockStyle
import com.arballcompass.model.ResolvedCityMarker
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.LightSurfaceContainer
import com.arballcompass.ui.theme.LightSurfaceContainerHigh
import com.arballcompass.ui.theme.LightSurfacePill
import com.arballcompass.ui.theme.LightSurfaceWhite
import com.arballcompass.ui.theme.LocalM3ExpressiveConfig
import com.arballcompass.ui.theme.M3Grid
import com.arballcompass.ui.theme.NightRedBorder
import com.arballcompass.ui.theme.NightRedContainer
import com.arballcompass.ui.theme.NightRedInk
import com.arballcompass.ui.theme.NightRedPill
import com.arballcompass.ui.theme.NightRedSurface
import com.arballcompass.ui.theme.NightRedSurfaceSoft
import com.arballcompass.ui.theme.rememberExpressiveMorphRadius

/**
 * Renders all 10 selectable Material 3 Expressive Quick Dock design styles (D1–D10).
 * Never draws black borders around dock tools when High Contrast mode is toggled ON.
 */
@Composable
fun QuickDockStyledBar(
    uiState: CompassUiState,
    settings: CompassSettings,
    visibleMarkers: List<ResolvedCityMarker>,
    zoomRatio: Float,
    courseLockTrueAzimuthDeg: Float?,
    barSpecs: List<QuickDockItemSpec>,
    showMoreActive: Boolean,
    nightRed: Boolean,
    highContrast: Boolean,
    appLang: AppLanguage,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m3 = LocalM3ExpressiveConfig.current
    val accent = MaterialTheme.colorScheme.primary
    val moreSpec = QuickDockItemSpec(
        tool = com.arballcompass.model.QuickTool.BALL_STYLE, // placeholder; rendered as More button
        icon = Icons.Rounded.GridView,
        label = AppStrings.pick(appLang, "More", "المزيد"),
        active = showMoreActive,
        activeColor = if (nightRed) NightRedInk else accent,
        onClick = onOpenMore
    )
    val itemsWithMore = barSpecs + moreSpec

    @Composable
    fun RadarNode(size: Dp, dark: Boolean = false) {
        if (settings.showMiniRadar) {
            MiniPolarRadar(
                cameraTrueAzimuthDeg = uiState.trueAzimuthDeg,
                markers = visibleMarkers,
                horizonRangeKm = settings.horizonRangeKm,
                zoomRatio = zoomRatio,
                courseLockTrueAzimuthDeg = courseLockTrueAzimuthDeg,
                nightRed = nightRed,
                radarSize = size,
                darkMode = dark
            )
        }
    }

    val outerR = if (m3.concentricCorners) M3Grid.SheetCorner28 else 20.dp
    val surfaceBg = if (nightRed) NightRedPill else LightSurfacePill
    val tileSoftBg = if (nightRed) NightRedContainer else Color(0xFFEDF2FA)
    val tileElevatedBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceWhite
    val trayContBg = if (nightRed) NightRedContainer else LightSurfaceContainerHigh

    when (settings.dockStyle) {
        // D1: Detached Circular Radar Pod + Sleeker Floating M3 Pill Bar
        DockStyle.SPLIT_ISLAND -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showMiniRadar) {
                    Box(
                        modifier = Modifier
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(surfaceBg)
                            .padding(3.dp)
                    ) {
                        RadarNode(size = 56.dp)
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .shadow(6.dp, RoundedCornerShape(outerR))
                        .clip(RoundedCornerShape(outerR))
                        .background(surfaceBg)
                        .padding(6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = tileSoftBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D2: Translucent Frosted Crystal Glass Capsule
        DockStyle.FROSTED_GLASS -> {
            val glassBg = if (nightRed) NightRedSurface.copy(alpha = 0.78f) else Color(0xC7FFFFFF)
            val glassRim = if (nightRed) NightRedBorder else Color(0xB8FFFFFF)
            val glassTile = if (nightRed) NightRedContainer.copy(alpha = 0.72f) else Color(0xB3FFFFFF)
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(outerR))
                    .clip(RoundedCornerShape(outerR))
                    .background(glassBg)
                    .border(1.2.dp, glassRim, RoundedCornerShape(outerR))
                    .padding(M3Grid.Space8),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 56.dp)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = glassTile,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D3: Two-Tone Split Capsule (Tinted Radar Bay + Recessed Tool Deck)
        DockStyle.TWO_TONE_SPLIT -> {
            val innerBayR = m3.innerRadius(outerR, 6.dp, minInner = 16.dp)
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(outerR))
                    .clip(RoundedCornerShape(outerR))
                    .background(surfaceBg)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showMiniRadar) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(innerBayR))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(5.dp)
                    ) {
                        RadarNode(size = 52.dp)
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(innerBayR))
                        .background(tileSoftBg)
                        .padding(5.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = tileElevatedBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D4: Expandable Icon-Only Pills (Active Tool Expands to Show Label!)
        DockStyle.EXPANDABLE_PILLS -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(surfaceBg)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 48.dp)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockExpandablePillButton(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = tileSoftBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D5: Pop-Out Raised Radar + Slim Horizontal Rail
        DockStyle.POP_OUT_RADAR -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomStart
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .shadow(6.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(surfaceBg)
                        .padding(
                            start = if (settings.showMiniRadar) 74.dp else 8.dp,
                            end = 8.dp,
                            top = 6.dp,
                            bottom = 6.dp
                        )
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = tileSoftBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            compact = true,
                            onClick = spec.onClick
                        )
                    }
                }
                if (settings.showMiniRadar) {
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp, bottom = 2.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(surfaceBg)
                            .border(2.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .padding(3.dp)
                    ) {
                        RadarNode(size = 62.dp)
                    }
                }
            }
        }

        // D6: Dual-Row Compact Bento Dock (Shows 6+ Tools at Once Without Scrolling)
        DockStyle.BENTO_DUAL_ROW -> {
            val topRow = itemsWithMore.filterIndexed { idx, _ -> idx % 2 == 0 }
            val botRow = itemsWithMore.filterIndexed { idx, _ -> idx % 2 == 1 }
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(outerR))
                    .clip(RoundedCornerShape(outerR))
                    .background(surfaceBg)
                    .padding(M3Grid.Space8),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 64.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(topRow, botRow).forEach { rowSpecs ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowSpecs.forEach { spec ->
                                DockBentoChip(
                                    icon = spec.icon,
                                    label = spec.label,
                                    active = spec.active,
                                    activeColor = spec.activeColor,
                                    inactiveBg = tileSoftBg,
                                    inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                                    nightRed = nightRed,
                                    highContrast = highContrast,
                                    onClick = spec.onClick
                                )
                            }
                        }
                    }
                }
            }
        }

        // D7: Dark Obsidian Smoked Tactical Dock (Max Sunlight Contrast)
        DockStyle.OBSIDIAN_TACTICAL -> {
            val darkBarBg = if (nightRed) Color(0xEB180303) else Color(0xDE0F172A)
            val darkTileBg = if (nightRed) Color(0xFF330A0A) else Color(0x22FFFFFF)
            val darkFg = if (nightRed) NightRedInk else Color(0xFFF8FAFC)
            val darkActiveBg = if (nightRed) MaterialTheme.colorScheme.primary else Color(0xFF38BDF8)
            val darkActiveFg = if (nightRed) MaterialTheme.colorScheme.onPrimary else Color(0xFF0F172A)

            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(outerR))
                    .clip(RoundedCornerShape(outerR))
                    .background(darkBarBg)
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(outerR))
                    .padding(M3Grid.Space8),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 56.dp, dark = true)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = darkActiveBg,
                            activeContentColor = darkActiveFg,
                            inactiveBg = darkTileBg,
                            inactiveFg = darkFg,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D8: Frameless Floating Chips Strip (No Outer Container Box!)
        DockStyle.FRAMELESS_CHIPS -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 56.dp)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = surfaceBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            elevated = true,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D9: Cool Tonal Outer Tray + Crisp Pure-White Elevated Squircle Deck
        DockStyle.ELEVATED_DECK -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(outerR))
                    .clip(RoundedCornerShape(outerR))
                    .background(trayContBg)
                    .padding(M3Grid.Space8),
                horizontalArrangement = Arrangement.spacedBy(M3Grid.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarNode(size = 56.dp)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsWithMore.forEach { spec ->
                        DockToolTile(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            activeColor = spec.activeColor,
                            inactiveBg = tileElevatedBg,
                            inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                            nightRed = nightRed,
                            highContrast = highContrast,
                            elevated = true,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }

        // D10: Collapsible Expandable Tray Dock (Top 3 Favorites + Expandable Tray Above)
        DockStyle.EXPANDABLE_TRAY -> {
            var trayExpanded by remember { mutableStateOf(false) }
            val primaryItems = barSpecs.take(3)
            val extraItems = barSpecs.drop(3) + moreSpec
            val view = LocalView.current

            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(M3Grid.Space8)
            ) {
                AnimatedVisibility(
                    visible = trayExpanded && extraItems.isNotEmpty(),
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(6.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(surfaceBg)
                            .padding(M3Grid.Space8),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        extraItems.chunked(4).forEach { rowChunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowChunk.forEach { spec ->
                                    DockToolTile(
                                        icon = spec.icon,
                                        label = spec.label,
                                        active = spec.active,
                                        activeColor = spec.activeColor,
                                        inactiveBg = tileSoftBg,
                                        inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                                        nightRed = nightRed,
                                        highContrast = highContrast,
                                        modifier = Modifier.weight(1f),
                                        onClick = spec.onClick
                                    )
                                }
                                repeat(4 - rowChunk.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(outerR))
                        .clip(RoundedCornerShape(outerR))
                        .background(surfaceBg)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadarNode(size = 52.dp)
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        primaryItems.forEach { spec ->
                            DockToolTile(
                                icon = spec.icon,
                                label = spec.label,
                                active = spec.active,
                                activeColor = spec.activeColor,
                                inactiveBg = tileSoftBg,
                                inactiveFg = if (nightRed) NightRedInk else InkPrimary,
                                nightRed = nightRed,
                                highContrast = highContrast,
                                modifier = Modifier.weight(1f),
                                onClick = spec.onClick
                            )
                        }
                        val toggleR = rememberExpressiveMorphRadius(
                            active = trayExpanded,
                            inactiveDp = 22.dp,
                            activeDp = 14.dp
                        )
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(toggleR))
                                .background(
                                    if (trayExpanded) accent
                                    else MaterialTheme.colorScheme.primaryContainer
                                )
                                .clickable {
                                    m3.performTapHaptic(view)
                                    trayExpanded = !trayExpanded
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Icon(
                                imageVector = if (trayExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Toggle Tools Tray",
                                tint = if (trayExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = AppStrings.pick(appLang, "Tools", "أدوات"),
                                color = if (trayExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockToolTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveBg: Color,
    inactiveFg: Color,
    nightRed: Boolean,
    highContrast: Boolean,
    activeContentColor: Color? = null,
    compact: Boolean = false,
    elevated: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val activeRadius = m3.innerRadius(outer = M3Grid.SheetCorner28, padding = 14.dp, minInner = 14.dp)
    val cornerRadius = rememberExpressiveMorphRadius(
        active = active,
        inactiveDp = if (compact) 20.dp else 22.dp,
        activeDp = activeRadius
    )
    val shape = RoundedCornerShape(cornerRadius)

    val bg = when {
        nightRed && active -> MaterialTheme.colorScheme.primary
        active -> activeColor
        else -> inactiveBg
    }
    val fg = when {
        active && activeContentColor != null -> activeContentColor
        nightRed && active -> MaterialTheme.colorScheme.onPrimary
        active -> Color.White
        else -> inactiveFg
    }

    Column(
        modifier = modifier
            .let { if (elevated) it.shadow(3.dp, shape) else it }
            .clip(shape)
            .background(bg)
            .clickable {
                m3.performTapHaptic(view)
                onClick()
            }
            .padding(
                horizontal = if (compact) 9.dp else 10.dp,
                vertical = if (compact) 6.dp else 7.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(if (compact) 18.dp else M3Grid.IconGlyph20)
        )
        Text(
            text = label,
            color = fg,
            fontSize = if (compact) 9.sp else 9.5.sp,
            fontWeight = if (active || highContrast) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockExpandablePillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveBg: Color,
    inactiveFg: Color,
    nightRed: Boolean,
    highContrast: Boolean,
    onClick: () -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val cornerRadius = rememberExpressiveMorphRadius(
        active = active,
        inactiveDp = 24.dp,
        activeDp = 16.dp
    )
    val shape = RoundedCornerShape(cornerRadius)
    val bg = when {
        nightRed && active -> MaterialTheme.colorScheme.primary
        active -> activeColor
        else -> inactiveBg
    }
    val fg = when {
        nightRed && active -> MaterialTheme.colorScheme.onPrimary
        active -> Color.White
        else -> inactiveFg
    }

    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .clickable {
                m3.performTapHaptic(view)
                onClick()
            }
            .padding(horizontal = if (active) 13.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(M3Grid.IconGlyph20)
        )
        if (active) {
            Text(
                text = label,
                color = fg,
                fontSize = 11.sp,
                fontWeight = if (highContrast) FontWeight.Black else FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DockBentoChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveBg: Color,
    inactiveFg: Color,
    nightRed: Boolean,
    highContrast: Boolean,
    onClick: () -> Unit
) {
    val m3 = LocalM3ExpressiveConfig.current
    val view = LocalView.current
    val cornerRadius = rememberExpressiveMorphRadius(
        active = active,
        inactiveDp = 16.dp,
        activeDp = 10.dp
    )
    val shape = RoundedCornerShape(cornerRadius)
    val bg = when {
        nightRed && active -> MaterialTheme.colorScheme.primary
        active -> activeColor
        else -> inactiveBg
    }
    val fg = when {
        nightRed && active -> MaterialTheme.colorScheme.onPrimary
        active -> Color.White
        else -> inactiveFg
    }

    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(shape)
            .background(bg)
            .clickable {
                m3.performTapHaptic(view)
                onClick()
            }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = if (active || highContrast) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1
        )
    }
}
