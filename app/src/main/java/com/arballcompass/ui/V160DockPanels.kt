package com.arballcompass.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arballcompass.geo.DockToolsMath
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CompassUiState
import com.arballcompass.model.QuickTool
import com.arballcompass.model.SphereLayout
import com.arballcompass.model.SphereTheme
import com.arballcompass.sensor.OrientationMath
import com.arballcompass.ui.theme.GpsGreen
import com.arballcompass.ui.theme.InkMuted
import com.arballcompass.ui.theme.InkPrimary
import com.arballcompass.ui.theme.InkSecondary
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
import kotlin.math.abs

/**
 * Single source of truth describing a Quick Dock tool button for both the main bottom dock
 * and the expandable "More" grid drawer.
 */
data class QuickDockItemSpec(
    val tool: QuickTool,
    val icon: ImageVector,
    val label: String,
    val active: Boolean,
    val activeColor: Color,
    val visible: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Compact state & callback bundle wiring all v1.6.0 Quick Dock tools (#1–#16)
 * into CompassHudOverlay without exploding composable parameter lists.
 */
data class QuickDockV160Controller(
    val sosFlashEnabled: Boolean = false,
    val manualFlat2DEnabled: Boolean = false,
    val showLayersPanel: Boolean = false,
    val showTriangulatePanel: Boolean = false,
    val showAnglePanel: Boolean = false,
    val showParkedCarPanel: Boolean = false,
    val showTripStatsPanel: Boolean = false,
    val showBallStylePanel: Boolean = false,
    val showBarometerPanel: Boolean = false,
    val showStadiaPanel: Boolean = false,
    val showProfilesPanel: Boolean = false,
    val showMoreSheet: Boolean = false,
    val pressureHistory: List<com.arballcompass.geo.V180ProMath.PressureSample> = emptyList(),
    val stadiaSpanFraction: Float = 0.28f,
    val triStation1: DockToolsMath.TriangulationStation? = null,
    val triOutcome: DockToolsMath.TriangulationOutcome? = null,
    val anglePointA: Pair<Double, Double>? = null,
    val angleRefDistMeters: Double? = null,
    val tripStats: DockToolsMath.TripStatsState = DockToolsMath.TripStatsState(),
    val tripNowMs: Long = System.currentTimeMillis(),
    val onToggleTriangulate: () -> Unit = {},
    val onCopyGps: () -> Unit = {},
    val onToggleSosFlash: () -> Unit = {},
    val onCycleOrClearTarget: () -> Unit = {},
    val onToggleLayersPanel: () -> Unit = {},
    val onToggleNightVision: () -> Unit = {},
    val onToggleCityLang: () -> Unit = {},
    val onCycleHudReticle: () -> Unit = {},
    val onCycleCamEco: () -> Unit = {},
    val onToggleAnglePanel: () -> Unit = {},
    val onTapParkHome: () -> Unit = {},
    val onToggleFlat2D: () -> Unit = {},
    val onToggleTripStatsPanel: () -> Unit = {},
    val onToggleBallStylePanel: () -> Unit = {},
    val onToggleBarometerPanel: () -> Unit = {},
    val onToggleStadiaPanel: () -> Unit = {},
    val onToggleProfilesPanel: () -> Unit = {},
    val onOpenPanorama360: () -> Unit = {},
    val onOpenRadarScope: () -> Unit = {},
    val onOpenCoordsHub: () -> Unit = {},
    val onOpenTargetsBoard: () -> Unit = {},
    val onOpenBezelCompass: () -> Unit = {},
    val onOpenElevSpeedGraph: () -> Unit = {},
    val onOpenPeaksSkyline: () -> Unit = {},
    // v2.0.0 callbacks & state
    val activeProximityHit: com.arballcompass.geo.V200ProMath.ProximityHit? = null,
    val onDismissProximityHit: () -> Unit = {},
    val onOpenProjection: () -> Unit = {},
    val onOpenFieldLog: () -> Unit = {},
    val onToggleAimLoupe: () -> Unit = {},
    val onToggleProximityAlert: () -> Unit = {},
    val onEnterCleanHud: () -> Unit = {},
    // v2.3.0 callbacks & state (#1, #3, #6, #8, #10)
    val showGhostPanel: Boolean = false,
    val activeGhost: com.arballcompass.model.GhostReference? = null,
    val ghostOpacity: Float = 0.42f,
    val hapticSteeringSummary: String? = null,
    val onToggleHapticSteering: () -> Unit = {},
    val onToggleGhostPanel: () -> Unit = {},
    val onGhostOpacityChanged: (Float) -> Unit = {},
    val onCaptureGhostReference: () -> Unit = {},
    val onSelectGhostReference: (com.arballcompass.model.GhostReference?) -> Unit = {},
    val onDeleteGhostReference: (String) -> Unit = {},
    val onToggleLuxAutoNight: () -> Unit = {},
    val onOpenP2pCalc: () -> Unit = {},
    // v2.4.0 AR Doodle state & callback
    val doodleModeActive: Boolean = false,
    val doodleStrokeCount: Int = 0,
    val onToggleDoodleMode: () -> Unit = {},
    val onSelectCustomProfile: (com.arballcompass.model.CustomProfile) -> Unit = {},
    val onSaveCustomProfile: (String) -> Unit = {},
    val onDeleteCustomProfile: (String) -> Unit = {},
    val onStadiaSpanChanged: (Float) -> Unit = {},
    val onSelectProfile: (com.arballcompass.model.CompassProfile?) -> Unit = {},
    val onUpdateBaroQnh: (Float) -> Unit = {},
    val onSyncBaroQnhToGps: () -> Unit = {},
    val onToggleMoreSheet: (Boolean) -> Unit = {},
    val onTogglePinTool: (QuickTool) -> Unit = {},
    val onToggleCompactDock: () -> Unit = {},
    val onSettingsChanged: (CompassSettings) -> Unit = {},
    val onSightTriPos1: () -> Unit = {},
    val onSightTriPos2: () -> Unit = {},
    val onTrackAndSaveTri: (DockToolsMath.TriangulationOutcome.Success) -> Unit = {},
    val onResetTri: () -> Unit = {},
    val onSetAngleA: () -> Unit = {},
    val onClearAngleA: () -> Unit = {},
    val onSelectAngleRefDist: (Double?) -> Unit = {},
    val onTrackParkedCar: () -> Unit = {},
    val onUpdateParkedCar: () -> Unit = {},
    val onClearParkedCar: () -> Unit = {},
    val onResetTripStats: () -> Unit = {},
    val onCloseActivePanel: () -> Unit = {}
)

/**
 * #11 Smart Organized Quick Dock "More" Drawer with 1-tap execution + Pin/Unpin to Main Dock.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDockMoreSheet(
    items: List<QuickDockItemSpec>,
    pinnedTools: Set<QuickTool>,
    compactDockWithMore: Boolean,
    dockStyle: com.arballcompass.model.DockStyle = com.arballcompass.model.DockStyle.SPLIT_ISLAND,
    bottomBarStyle: com.arballcompass.model.BottomBarStyle = com.arballcompass.model.BottomBarStyle.CLASSIC_FULL,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSelectDockStyle: (com.arballcompass.model.DockStyle) -> Unit = {},
    onSelectBottomBarStyle: (com.arballcompass.model.BottomBarStyle) -> Unit = {},
    onTogglePin: (QuickTool) -> Unit,
    onToggleCompactMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val cardSoft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFE2E8F0)

    var pinEditMode by remember { mutableStateOf(false) }
    val visibleItems = items.filter { it.visible }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(appLang, "Quick Dock Tools", "أدوات الشريط السريع"),
                        color = ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (pinEditMode) {
                            AppStrings.pick(appLang, "Tap any tool to pin/unpin it on the main bar", "اضغط على أي أداة لتثبيتها أو إزالتها من الشريط الرئيسي")
                        } else {
                            AppStrings.pick(appLang, "${pinnedTools.size} pinned on main bar • ${visibleItems.size} tools", "${pinnedTools.size} مثبتة في الشريط • ${visibleItems.size} أداة")
                        },
                        color = inkSub,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (pinEditMode) accent else cardSoft)
                            .border(1.dp, if (pinEditMode) accent else border, RoundedCornerShape(10.dp))
                            .clickable { pinEditMode = !pinEditMode }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = if (pinEditMode) Color.White else ink,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (pinEditMode) AppStrings.pick(appLang, "Done", "تم") else AppStrings.pick(appLang, "Pin", "تثبيت"),
                                color = if (pinEditMode) Color.White else ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardSoft)
                            .border(1.dp, border, RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleCompactMode)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (compactDockWithMore) AppStrings.pick(appLang, "Compact", "مضغوط") else AppStrings.pick(appLang, "Show All", "الكل"),
                            color = ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Live 1-tap Dock Style Switcher (D1–D10)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = AppStrings.pick(appLang, "Dock Style (${dockStyle.code} • ${dockStyle.displayName})", "تصميم الشريط (${dockStyle.code} • ${dockStyle.arabicName})"),
                    color = inkSub,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.arballcompass.model.DockStyle.entries.forEach { style ->
                        val selected = style == dockStyle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (selected) 10.dp else 18.dp))
                                .background(if (selected) accent else cardSoft)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else border,
                                    shape = RoundedCornerShape(if (selected) 10.dp else 18.dp)
                                )
                                .clickable { onSelectDockStyle(style) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${style.code} ${if (appLang == AppLanguage.ARABIC) style.arabicName else style.displayName}",
                                color = if (selected) Color.White else ink,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Live 1-tap Bottom Action Bar Style Switcher (B1–B4)
                Text(
                    text = AppStrings.pick(appLang, "Bottom Bar (${bottomBarStyle.code} • ${bottomBarStyle.displayName})", "الشريط السفلي (${bottomBarStyle.code} • ${bottomBarStyle.arabicName})"),
                    color = inkSub,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.arballcompass.model.BottomBarStyle.entries.forEach { bStyle ->
                        val sel = bStyle == bottomBarStyle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (sel) 10.dp else 18.dp))
                                .background(if (sel) accent else cardSoft)
                                .border(
                                    width = if (sel) 1.5.dp else 1.dp,
                                    color = if (sel) accent else border,
                                    shape = RoundedCornerShape(if (sel) 10.dp else 18.dp)
                                )
                                .clickable { onSelectBottomBarStyle(bStyle) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${bStyle.code} ${if (appLang == AppLanguage.ARABIC) bStyle.arabicName else bStyle.displayName}",
                                color = if (sel) Color.White else ink,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = border)

            // 4-column responsive tool grid
            visibleItems.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { spec ->
                        val isPinned = spec.tool in pinnedTools
                        val tileBg = when {
                            pinEditMode && isPinned -> accent.copy(alpha = 0.16f)
                            !pinEditMode && spec.active -> spec.activeColor.copy(alpha = 0.16f)
                            else -> cardSoft
                        }
                        val tileBorder = when {
                            pinEditMode && isPinned -> accent
                            !pinEditMode && spec.active -> spec.activeColor
                            else -> border
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(tileBg)
                                .border(
                                    width = if ((pinEditMode && isPinned) || (!pinEditMode && spec.active)) 1.5.dp else 1.dp,
                                    color = tileBorder,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .clickable {
                                    if (pinEditMode) {
                                        onTogglePin(spec.tool)
                                    } else {
                                        spec.onClick()
                                        onDismiss()
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                        ) {
                            if (isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = if (nightRed) NightRedInk else accent,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(11.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.label,
                                    tint = if (!pinEditMode && spec.active) spec.activeColor else ink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = spec.label,
                                    color = if (!pinEditMode && spec.active) spec.activeColor else ink,
                                    fontSize = 10.sp,
                                    fontWeight = if (spec.active || isPinned) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * #6 Quick Horizon Layers & Range Panel floating directly above the Dock.
 */
@Composable
fun QuickLayersPanel(
    settings: CompassSettings,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSettingsChanged: (CompassSettings) -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.94f) else Color(0xF5FFFFFF)
    val soft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, "Quick Horizon Layers", "طبقات الأفق السريعة"),
                color = ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
            }
        }

        val toggles = listOf(
            Triple(AppStrings.pick(appLang, "Cities", "المدن"), settings.showHorizonCities) {
                onSettingsChanged(settings.copy(showHorizonCities = !settings.showHorizonCities))
            },
            Triple(AppStrings.pick(appLang, "Peaks", "القمم"), settings.showMountainPeaks) {
                onSettingsChanged(settings.copy(showMountainPeaks = !settings.showMountainPeaks))
            },
            Triple(AppStrings.pick(appLang, "Landmarks", "المعالم"), settings.showLandmarks) {
                onSettingsChanged(settings.copy(showLandmarks = !settings.showLandmarks))
            },
            Triple(AppStrings.pick(appLang, "Airports", "المطارات"), settings.showAirports) {
                onSettingsChanged(settings.copy(showAirports = !settings.showAirports))
            },
            Triple(AppStrings.pick(appLang, "Rivers/Lakes", "أنهار وبحيرات"), settings.showRiversAndLakes) {
                onSettingsChanged(settings.copy(showRiversAndLakes = !settings.showRiversAndLakes))
            },
            Triple(AppStrings.pick(appLang, "Forests", "غابات وطبيعة"), settings.showForestsAndNature) {
                onSettingsChanged(settings.copy(showForestsAndNature = !settings.showForestsAndNature))
            },
            Triple(AppStrings.pick(appLang, "Sun/Moon", "الشمس/القمر"), settings.showSunMoonPath) {
                onSettingsChanged(settings.copy(showSunMoonPath = !settings.showSunMoonPath))
            },
            Triple(AppStrings.pick(appLang, "Stars", "النجوم"), settings.showStarsOverlay) {
                onSettingsChanged(settings.copy(showStarsOverlay = !settings.showStarsOverlay))
            },
            Triple(AppStrings.pick(appLang, "Celest. Eq", "خط الاستواء"), settings.showCelestialEquator) {
                onSettingsChanged(settings.copy(showCelestialEquator = !settings.showCelestialEquator))
            }
        )

        toggles.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { (label, active, action) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) accent.copy(alpha = 0.16f) else soft)
                            .border(if (active) 1.5.dp else 1.dp, if (active) accent else border, RoundedCornerShape(10.dp))
                            .clickable(onClick = action)
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) (if (nightRed) NightRedInk else accent) else inkSub,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, "Size:", "الحجم:"),
                color = inkSub,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            com.arballcompass.model.HorizonLabelScale.entries.forEach { sc ->
                val active = settings.horizonLabelScale == sc
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) accent.copy(alpha = 0.16f) else soft)
                        .border(if (active) 1.5.dp else 1.dp, if (active) accent else border, RoundedCornerShape(8.dp))
                        .clickable { onSettingsChanged(settings.copy(horizonLabelScale = sc)) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AppStrings.pick(appLang, sc.displayName, sc.arabicName),
                        color = if (active) (if (nightRed) NightRedInk else accent) else inkSub,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, "Range:", "المدى:"),
                color = inkSub,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            listOf(100f, 300f, 600f, 1500f).forEach { km ->
                val sel = abs(settings.horizonRangeKm - km) < 25f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) accent else soft)
                        .clickable { onSettingsChanged(settings.copy(horizonRangeKm = km)) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${km.toInt()}km",
                        color = if (sel) Color.White else ink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * #1 2-Point Bearing Triangulation floating surveyor panel.
 */
@Composable
fun TriangulationPanel(
    uiState: CompassUiState,
    settings: CompassSettings,
    station1: DockToolsMath.TriangulationStation?,
    outcome: DockToolsMath.TriangulationOutcome?,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSightPos1: () -> Unit,
    onSightPos2: () -> Unit,
    onTrackAndSave: (DockToolsMath.TriangulationOutcome.Success) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.94f) else Color(0xF5FFFFFF)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = AppStrings.pick(appLang, "2-Point Bearing Triangulation", "التقاطع التثليثي لهدف بعيد"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
            }
        }

        when (outcome) {
            is DockToolsMath.TriangulationOutcome.Success -> {
                Text(
                    text = String.format(Locale.US, "Target: %.5f°, %.5f°", outcome.targetLatitude, outcome.targetLongitude),
                    color = if (nightRed) NightRedInk else GpsGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Dist P2: ${DockToolsMath.formatCompactDistance(outcome.distanceFromStation2M, settings.distanceUnit)} • Base: ${DockToolsMath.formatCompactDistance(outcome.baselineMeters, settings.distanceUnit)} • Δ ${String.format(Locale.US, "%.1f°", outcome.intersectionAngleDeg)}",
                    color = inkSub,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onTrackAndSave(outcome) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            AppStrings.pick(appLang, "Track Red Line & Save", "رسم الخط الأحمر وحفظ"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(onClick = onReset, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                    }
                }
            }
            is DockToolsMath.TriangulationOutcome.Error -> {
                Text(text = outcome.message, color = NorthRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onSightPos2, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text(AppStrings.pick(appLang, "Re-Sight Pos 2", "إعادة رصد الموقع 2"), fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onReset, shape = RoundedCornerShape(10.dp)) {
                        Text(AppStrings.pick(appLang, "Reset", "إعادة"), fontSize = 12.sp)
                    }
                }
            }
            null -> {
                val loc = uiState.location
                val liveBrg = uiState.trueAzimuthDeg.toDouble()
                if (station1 == null) {
                    Text(
                        text = AppStrings.pick(
                            appLang,
                            "Aim at distant target (${String.format(Locale.US, "%05.1f° T", liveBrg)}) and capture Pos 1.",
                            "صوّب نحو الهدف البعيد (${String.format(Locale.US, "%05.1f°", liveBrg)}) ثم احفظ الموقع 1."
                        ),
                        color = inkSub,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = onSightPos1,
                        enabled = loc.hasFix,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (loc.hasFix) AppStrings.pick(appLang, "1. Sight Target (Pos 1)", "1. رصد الهدف (الموقع 1)")
                            else AppStrings.pick(appLang, "Waiting for GPS Fix…", "بانتظار إشارة GPS…"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    val movedM = if (loc.hasFix) {
                        DockToolsMath.haversineMeters(station1.latitude, station1.longitude, loc.latitude, loc.longitude)
                    } else 0.0
                    val convDeg = abs(DockToolsMath.shortestAngleDeltaDeg(station1.trueBearingDeg, liveBrg))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Pos 1: %05.1f°  •  Moved %.1fm  •  Angle Δ %.1f°",
                            station1.trueBearingDeg, movedM, convDeg
                        ),
                        color = if (convDeg in 20.0..160.0) GpsGreen else WarnAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onSightPos2,
                            enabled = loc.hasFix,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(AppStrings.pick(appLang, "2. Sight Target (Pos 2)", "2. رصد الهدف (الموقع 2)"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onReset, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * #12 Angular Span A↔B floating measurement panel.
 */
@Composable
fun AngleMeasurePanel(
    currentAzimuthDeg: Double,
    currentPitchDeg: Double,
    pointA: Pair<Double, Double>?,
    referenceDistMeters: Double?,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSetPointA: () -> Unit,
    onClearPointA: () -> Unit,
    onSelectRefDist: (Double?) -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.94f) else Color(0xF5FFFFFF)
    val soft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    val span = pointA?.let { (azA, elA) ->
        DockToolsMath.computeAngularSpan(azA, elA, currentAzimuthDeg, currentPitchDeg, referenceDistMeters)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Straighten, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = AppStrings.pick(appLang, "Angle Span (A ↔ B)", "قياس الزاوية بين نقطتين A↔B"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
            }
        }

        if (span == null) {
            Text(
                text = AppStrings.pick(appLang, "Aim at Point A and tap Lock Point A, then pan to Point B.", "صوّب نحو النقطة A واضغط تثبيت، ثم حرّك الهاتف للنقطة B."),
                color = inkSub,
                fontSize = 11.sp
            )
            Button(onClick = onSetPointA, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                Text(AppStrings.pick(appLang, "Lock Point A", "تثبيت النقطة A"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("ΔAz", String.format(Locale.US, "%.1f°", span.deltaAzimuthDeg), accent, inkSub)
                MetricCol("ΔElev", String.format(Locale.US, "%.1f°", span.deltaElevationDeg), accent, inkSub)
                MetricCol("Δ3D", String.format(Locale.US, "%.1f°", span.total3DAngleDeg), ink, inkSub)
                if (span.estimatedTotalSpanMeters != null) {
                    MetricCol("Size", String.format(Locale.US, "%.1fm", span.estimatedTotalSpanMeters), GpsGreen, inkSub)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dist:", color = inkSub, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                listOf(null to "Off", 10.0 to "10m", 50.0 to "50m", 100.0 to "100m", 500.0 to "500m").forEach { (d, lbl) ->
                    val sel = referenceDistMeters == d
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) accent else soft)
                            .clickable { onSelectRefDist(d) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, color = if (sel) Color.White else ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onSetPointA, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text(AppStrings.pick(appLang, "Re-Lock A", "إعادة A"), fontSize = 12.sp)
                }
                TextButton(onClick = onClearPointA) {
                    Text(AppStrings.pick(appLang, "Clear", "مسح"), color = NorthRed, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * #14 Parked Car / Home quick return panel.
 */
@Composable
fun ParkedCarPanel(
    parkedCar: CityLocation,
    uiState: CompassUiState,
    settings: CompassSettings,
    nightRed: Boolean,
    appLang: AppLanguage,
    onTrackRedLine: () -> Unit,
    onUpdateHere: () -> Unit,
    onClearSpot: () -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.94f) else Color(0xF5FFFFFF)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    val distM = if (uiState.location.hasFix) {
        DockToolsMath.haversineMeters(
            uiState.location.latitude, uiState.location.longitude,
            parkedCar.latitude, parkedCar.longitude
        )
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = AppStrings.pick(appLang, "Parked Car / Home Spot", "موقع السيارة / نقطة الانطلاق"),
                        color = ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (distM != null) {
                            "${DockToolsMath.formatCompactDistance(distM, settings.distanceUnit)} • ${DockToolsMath.formatWalkingEta(distM)}"
                        } else {
                            String.format(Locale.US, "%.5f, %.5f", parkedCar.latitude, parkedCar.longitude)
                        },
                        color = if (nightRed) NightRedInk else GpsGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onTrackRedLine,
                modifier = Modifier.weight(1.3f),
                colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(AppStrings.pick(appLang, "Red Line Back", "الخط الأحمر للعودة"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onUpdateHere, modifier = Modifier.weight(0.9f), shape = RoundedCornerShape(10.dp)) {
                Text(AppStrings.pick(appLang, "Update", "تحديث"), fontSize = 11.sp)
            }
            TextButton(onClick = onClearSpot) {
                Text(AppStrings.pick(appLang, "Clear", "حذف"), color = NorthRed, fontSize = 11.sp)
            }
        }
    }
}

/**
 * #16 Live Trip Computer statistics panel.
 */
@Composable
fun TripStatsPanel(
    tripStats: DockToolsMath.TripStatsState,
    currentSpeedMps: Float,
    settings: CompassSettings,
    nowMs: Long,
    nightRed: Boolean,
    appLang: AppLanguage,
    onResetTrip: () -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.94f) else Color(0xF5FFFFFF)
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    val distStr = DockToolsMath.formatCompactDistance(tripStats.totalDistanceMeters, settings.distanceUnit)
    val avgSpd = NavigationExtrasMath.formatSpeed(tripStats.averageSpeedMps(nowMs), settings.distanceUnit)
    val maxSpd = NavigationExtrasMath.formatSpeed(maxOf(tripStats.maxSpeedMps, currentSpeedMps), settings.distanceUnit)
    val minAlt = tripStats.minAltitudeMeters?.let { OrientationMath.formatAltitude(it, settings.altitudeUnit) } ?: "—"
    val maxAlt = tripStats.maxAltitudeMeters?.let { OrientationMath.formatAltitude(it, settings.altitudeUnit) } ?: "—"
    val durStr = DockToolsMath.formatDuration(nowMs - tripStats.startTimeMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(appLang, "Live Trip Stats • $durStr", "إحصائيات الرحلة • $durStr"),
                color = ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onResetTrip) {
                    Text(AppStrings.pick(appLang, "Reset", "تصفير"), color = NorthRed, fontSize = 11.sp)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricCol(AppStrings.pick(appLang, "Distance", "المسافة"), distStr, accent, inkSub)
            MetricCol(AppStrings.pick(appLang, "Avg Speed", "المتوسط"), avgSpd, ink, inkSub)
            MetricCol(AppStrings.pick(appLang, "Max Speed", "القصوى"), maxSpd, GpsGreen, inkSub)
            MetricCol(AppStrings.pick(appLang, "Alt Min/Max", "الارتفاع"), "$minAlt/$maxAlt", inkSub, inkSub)
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String, valueColor: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = labelColor, fontSize = 10.sp)
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * Live Quick Dock floating picker for all 7 AR Ball 3D Layouts (L1–L7) and all 9 Color Styles.
 * Lets the user tap any layout or color and watch the 3D sphere morph live behind the panel.
 */
@Composable
fun BallStyleQuickPanel(
    settings: CompassSettings,
    nightRed: Boolean,
    appLang: AppLanguage,
    onSettingsChanged: (CompassSettings) -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = if (nightRed) NightRedSurface.copy(alpha = 0.92f) else Color(0xECFFFFFF)
    val soft = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val inkSub = if (nightRed) NightRedInkMuted else InkSecondary
    val border = if (nightRed) NightRedBorder else Color(0xFFDDE5F0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = AppStrings.pick(appLang, "AR Ball Layout & Color Style", "شكل وألوان كرة البوصلة 3D"),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkSub, modifier = Modifier.size(16.dp))
            }
        }

        // Row 1: 7 3D Layouts (L1–L7)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SphereLayout.entries.forEach { layout ->
                val sel = settings.sphereLayout == layout
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) accent else soft)
                        .border(1.dp, if (sel) accent else border, RoundedCornerShape(10.dp))
                        .clickable { onSettingsChanged(settings.copy(sphereLayout = layout)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (appLang == AppLanguage.ARABIC) layout.arabicName else layout.shortLabel,
                        color = if (sel) Color.White else ink,
                        fontSize = 11.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Row 2: 9 Color Styles (full-fill color chips, white text except black on White)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SphereTheme.entries.forEach { theme ->
                val sel = settings.sphereTheme == theme
                val isWhite = theme == SphereTheme.PURE_WHITE_GLASS
                val fillColor = if (isWhite) Color.White else Color(theme.accentHex)
                val labelColor = if (isWhite) Color.Black else Color.White
                val chipBorder = when {
                    sel && nightRed -> NightRedInk
                    sel -> Color(0xFF0F172A)
                    isWhite -> border
                    else -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(fillColor)
                        .border(if (sel) 2.2.dp else if (isWhite) 1.dp else 0.dp, chipBorder, RoundedCornerShape(11.dp))
                        .clickable { onSettingsChanged(settings.copy(sphereTheme = theme)) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (appLang == AppLanguage.ARABIC) theme.arabicName else theme.displayName.substringAfter(" "),
                        color = labelColor,
                        fontSize = 11.sp,
                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Bold
                    )
                }
            }
        }
    }
}
