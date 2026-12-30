package com.arballcompass.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arballcompass.geo.GeoMath
import com.arballcompass.geo.NavigationExtrasMath
import com.arballcompass.geo.OnlinePlaceSearch
import com.arballcompass.geo.WorldCitiesDatabase
import com.arballcompass.model.AngleUnit
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CityLocation
import com.arballcompass.model.CityNameLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.CustomWaypoint
import com.arballcompass.model.DistanceUnit
import com.arballcompass.model.LocationInfo
import com.arballcompass.model.RouteStop
import com.arballcompass.model.WaypointCategory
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private object OsmTileCache {
    private val cache = object : LruCache<String, Bitmap>(64) {}

    fun get(key: String): Bitmap? = cache.get(key)

    fun fetchTile(z: Int, x: Int, y: Int): Bitmap? {
        val key = "$z/$x/$y"
        cache.get(key)?.let { return it }
        return runCatching {
            val conn = (URL("https://tile.openstreetmap.org/$z/$x/$y.png").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("User-Agent", "ARBallCompass/${com.arballcompass.BuildConfig.VERSION_NAME} (https://github.com/ammarmohammed79/AR-Ball-Compass)")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val bmp = BitmapFactory.decodeStream(conn.inputStream)
                    if (bmp != null) cache.put(key, bmp)
                    bmp
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}

/**
 * Interactive Map Picker + Geodesic Distance & Area Ruler (m², ha, Iraqi Donum 2,500 m², Acres).
 */
@Composable
fun InteractiveMapPickerDialog(
    location: LocationInfo,
    cameraTrueAzimuthDeg: Float,
    settings: CompassSettings,
    nightRed: Boolean,
    onTrackPoint: (CityLocation) -> Unit,
    onSaveWaypoint: (CustomWaypoint) -> Unit,
    onAddRouteStop: (RouteStop) -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val scope = rememberCoroutineScope()
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary
    val borderCol = if (nightRed) NightRedBorder else LightBorderSubtle

    var centerLat by remember { mutableDoubleStateOf(if (location.hasFix) location.latitude else 33.3152) }
    var centerLon by remember { mutableDoubleStateOf(if (location.hasFix) location.longitude else 44.3661) }
    var zoom by remember { mutableIntStateOf(if (location.hasFix) 14 else 6) }
    var rulerMode by remember { mutableStateOf(false) }
    var closeRulerPolygon by remember { mutableStateOf(true) }
    var rulerPoints by remember { mutableStateOf<List<com.arballcompass.geo.V180ProMath.LatLon>>(emptyList()) }
    var pickedLatLon by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var pinName by remember { mutableStateOf(AppStrings.pick(appLang, "Map Pin", "نقطة خريطة")) }
    var pinCategory by remember { mutableStateOf(WaypointCategory.GENERAL) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var tileTick by remember { mutableIntStateOf(0) }

    val tilePx = 256f
    val (centerTileX, centerTileY) = NavigationExtrasMath.latLonToTileXY(centerLat, centerLon, zoom)
    val maxTile = (1 shl zoom)

    LaunchedEffect(zoom, centerTileX.roundToInt(), centerTileY.roundToInt(), canvasSize) {
        if (canvasSize.width <= 1 || canvasSize.height <= 1) return@LaunchedEffect
        val halfCols = (canvasSize.width / tilePx / 2f).toInt() + 1
        val halfRows = (canvasSize.height / tilePx / 2f).toInt() + 1
        val cxTile = floor(centerTileX).toInt()
        val cyTile = floor(centerTileY).toInt()
        for (dy in -halfRows..halfRows) {
            val ty = cyTile + dy
            if (ty !in 0 until maxTile) continue
            for (dx in -halfCols..halfCols) {
                val tx = ((cxTile + dx) % maxTile + maxTile) % maxTile
                val key = "$zoom/$tx/$ty"
                if (OsmTileCache.get(key) == null) {
                    scope.launch(Dispatchers.IO) {
                        val bmp = OsmTileCache.fetchTile(zoom, tx, ty)
                        if (bmp != null) {
                            withContext(Dispatchers.Main) { tileTick++ }
                        }
                    }
                }
            }
        }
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
                .border(1.2.dp, borderCol, RoundedCornerShape(22.dp))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (rulerMode) {
                            AppStrings.pick(appLang, "Ruler & Area", "المسطرة وقياس المساحة")
                        } else {
                            AppStrings.pick(appLang, "Interactive Map Picker", "اختيار موقع من الخريطة")
                        },
                        color = ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (rulerMode) {
                            AppStrings.pick(appLang, "Tap corners to measure distance & land area (m², ha, Donum, ac)", "اضغط زوايا الأرض لقياس المسافة والمساحة (م²، هكتار، دونم، فدان)")
                        } else {
                            AppStrings.pick(appLang, "Drag to pan • Tap map to drop target pin", "اسحب للتحريك • اضغط على الخريطة لإسقاط دبوس")
                        },
                        color = muted,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Map", tint = muted)
                }
            }

            // Mode Switcher: Drop Pin vs Ruler & Area
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    false to AppStrings.pick(appLang, "Drop Pin", "إسقاط دبوس"),
                    true to AppStrings.pick(appLang, "Ruler & Area", "مسطرة ومساحة")
                ).forEach { (isRuler, label) ->
                    val sel = rulerMode == isRuler
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent else softBg)
                            .border(1.dp, if (sel) accent else borderCol, RoundedCornerShape(10.dp))
                            .clickable { rulerMode = isRuler }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color.White else ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Interactive OSM Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(325.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (nightRed) Color(0xFF1A0909) else Color(0xFFE8EEF5))
                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(zoom) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val (tx, ty) = NavigationExtrasMath.latLonToTileXY(centerLat, centerLon, zoom)
                            val newTx = tx - pan.x / tilePx
                            val newTy = (ty - pan.y / tilePx).coerceIn(0.05, (1 shl zoom) - 0.05)
                            val (nLat, nLon) = NavigationExtrasMath.tileXYToLatLon(newTx, newTy, zoom)
                            centerLat = nLat
                            centerLon = nLon
                            if (gestureZoom > 1.28f && zoom < 18) zoom++
                            else if (gestureZoom < 0.76f && zoom > 3) zoom--
                        }
                    }
                    .pointerInput(zoom, centerLat, centerLon, canvasSize, rulerMode) {
                        detectTapGestures { offset ->
                            val (tx, ty) = NavigationExtrasMath.latLonToTileXY(centerLat, centerLon, zoom)
                            val tapTx = tx + (offset.x - canvasSize.width * 0.5f) / tilePx
                            val tapTy = (ty + (offset.y - canvasSize.height * 0.5f) / tilePx)
                                .coerceIn(0.01, (1 shl zoom) - 0.01)
                            val (lat, lon) = NavigationExtrasMath.tileXYToLatLon(tapTx, tapTy, zoom)
                            if (rulerMode) {
                                rulerPoints = rulerPoints + com.arballcompass.geo.V180ProMath.LatLon(lat, lon)
                            } else {
                                pickedLatLon = lat to lon
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val refresh = tileTick
                    val w = size.width
                    val h = size.height
                    val halfW = w * 0.5f
                    val halfH = h * 0.5f
                    val (cTx, cTy) = NavigationExtrasMath.latLonToTileXY(centerLat, centerLon, zoom)

                    fun latLonToScreen(lat: Double, lon: Double): Offset {
                        val (tX, tY) = NavigationExtrasMath.latLonToTileXY(lat, lon, zoom)
                        return Offset(
                            x = halfW + ((tX - cTx) * tilePx).toFloat(),
                            y = halfH + ((tY - cTy) * tilePx).toFloat()
                        )
                    }

                    val cxTile = floor(cTx).toInt()
                    val cyTile = floor(cTy).toInt()
                    val halfCols = (w / tilePx / 2f).toInt() + 1
                    val halfRows = (h / tilePx / 2f).toInt() + 1
                    for (dy in -halfRows..halfRows) {
                        val ty = cyTile + dy
                        if (ty !in 0 until maxTile) continue
                        for (dx in -halfCols..halfCols) {
                            val tx = ((cxTile + dx) % maxTile + maxTile) % maxTile
                            val screenX = (halfW + ((cxTile + dx - cTx) * tilePx)).roundToInt()
                            val screenY = (halfH + ((ty - cTy) * tilePx)).roundToInt()
                            val bmp = OsmTileCache.get("$zoom/$tx/$ty")
                            if (bmp != null) {
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(screenX, screenY),
                                    dstSize = IntSize(tilePx.toInt() + 1, tilePx.toInt() + 1)
                                )
                            } else {
                                drawRect(
                                    color = if (nightRed) Color(0xFF280D0D) else Color(0xFFDCE5F0),
                                    topLeft = Offset(screenX.toFloat(), screenY.toFloat()),
                                    size = androidx.compose.ui.geometry.Size(tilePx, tilePx),
                                    style = Stroke(1f)
                                )
                            }
                        }
                    }

                    // Draw Multi-Stop Route polyline
                    if (settings.routeStops.size >= 2) {
                        for (i in 0 until settings.routeStops.lastIndex) {
                            val p1 = latLonToScreen(settings.routeStops[i].latitude, settings.routeStops[i].longitude)
                            val p2 = latLonToScreen(settings.routeStops[i + 1].latitude, settings.routeStops[i + 1].longitude)
                            drawLine(Color(0xFF0284C7), p1, p2, strokeWidth = 4.dp.toPx())
                        }
                    }
                    settings.routeStops.forEachIndexed { idx, stop ->
                        val p = latLonToScreen(stop.latitude, stop.longitude)
                        val isCur = idx == settings.activeRouteStopIndex
                        drawCircle(Color.White, radius = (if (isCur) 7.dp else 5.dp).toPx(), center = p)
                        drawCircle(if (isCur) Color(0xFF0284C7) else Color(0xFF64748B), radius = (if (isCur) 5.dp else 3.5.dp).toPx(), center = p)
                    }

                    // Draw Saved Waypoints in their category color
                    settings.customWaypoints.forEach { wp ->
                        val p = latLonToScreen(wp.latitude, wp.longitude)
                        val c = Color(wp.category.colorHex)
                        drawCircle(Color.White, radius = 6.dp.toPx(), center = p)
                        drawCircle(c, radius = 4.5.dp.toPx(), center = p)
                    }

                    // Draw Tracked Cities
                    settings.trackedCities.forEach { city ->
                        val p = latLonToScreen(city.latitude, city.longitude)
                        drawCircle(Color.White, radius = 6.dp.toPx(), center = p)
                        drawCircle(Color(0xFFE11D48), radius = 4.5.dp.toPx(), center = p)
                    }

                    // Draw User Live GPS + Rotating Camera FOV Cone
                    if (location.hasFix) {
                        val u = latLonToScreen(location.latitude, location.longitude)
                        val coneR = 46.dp.toPx()
                        val leftRad = Math.toRadians((cameraTrueAzimuthDeg - 26f).toDouble())
                        val rightRad = Math.toRadians((cameraTrueAzimuthDeg + 26f).toDouble())
                        val cone = Path().apply {
                            moveTo(u.x, u.y)
                            lineTo(u.x + (coneR * sin(leftRad)).toFloat(), u.y - (coneR * cos(leftRad)).toFloat())
                            lineTo(u.x + (coneR * sin(rightRad)).toFloat(), u.y - (coneR * cos(rightRad)).toFloat())
                            close()
                        }
                        drawPath(cone, color = Color(0x450284C7))
                        drawCircle(Color.White, radius = 7.dp.toPx(), center = u)
                        drawCircle(Color(0xFF0284C7), radius = 5.dp.toPx(), center = u)
                    }

                    // Draw Ruler / Area Polygon Overlay
                    if (rulerPoints.isNotEmpty()) {
                        val screenPts = rulerPoints.map { latLonToScreen(it.latitude, it.longitude) }
                        if (closeRulerPolygon && screenPts.size >= 3) {
                            val poly = Path().apply {
                                moveTo(screenPts.first().x, screenPts.first().y)
                                for (i in 1 until screenPts.size) {
                                    lineTo(screenPts[i].x, screenPts[i].y)
                                }
                                close()
                            }
                            drawPath(poly, color = Color(0x38059669))
                        }
                        for (i in 0 until screenPts.lastIndex) {
                            drawLine(Color(0xFF059669), screenPts[i], screenPts[i + 1], strokeWidth = 3.dp.toPx())
                        }
                        if (closeRulerPolygon && screenPts.size >= 3) {
                            drawLine(Color(0xFF059669), screenPts.last(), screenPts.first(), strokeWidth = 2.5.dp.toPx())
                        }
                        screenPts.forEachIndexed { idx, p ->
                            drawCircle(Color.White, radius = 7.dp.toPx(), center = p)
                            drawCircle(if (idx == 0) Color(0xFFD97706) else Color(0xFF059669), radius = 5.dp.toPx(), center = p)
                        }
                    }

                    // Draw newly dropped target pin (Pin Mode)
                    if (!rulerMode) {
                        pickedLatLon?.let { (pLat, pLon) ->
                            val p = latLonToScreen(pLat, pLon)
                            if (location.hasFix) {
                                val u = latLonToScreen(location.latitude, location.longitude)
                                drawLine(Color(0xFFE11D48), u, p, strokeWidth = 2.5.dp.toPx())
                            }
                            drawCircle(Color(0x38E11D48), radius = 16.dp.toPx(), center = p)
                            drawCircle(Color.White, radius = 8.dp.toPx(), center = p)
                            drawCircle(Color(0xFFE11D48), radius = 6.dp.toPx(), center = p)
                        }
                    }
                }

                // Map zoom & center-on-me floating controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapMiniIconBtn(Icons.Rounded.Add, "Zoom In", nightRed) { if (zoom < 18) zoom++ }
                    MapMiniIconBtn(Icons.Rounded.Remove, "Zoom Out", nightRed) { if (zoom > 3) zoom-- }
                    if (location.hasFix) {
                        MapMiniIconBtn(Icons.Rounded.MyLocation, "Center GPS", nightRed) {
                            centerLat = location.latitude
                            centerLon = location.longitude
                            if (zoom < 15) zoom = 15
                        }
                    }
                }

                // OSM attribution tag
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAAFFFFFF))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("© OpenStreetMap", fontSize = 9.sp, color = InkPrimary, fontWeight = FontWeight.Medium)
                }
            }

            if (rulerMode) {
                // #2 Map Distance & Land Area Ruler Readout
                val totalDistM = com.arballcompass.geo.V180ProMath.computePathDistanceMeters(
                    rulerPoints,
                    closePolygon = closeRulerPolygon && rulerPoints.size >= 3
                )
                val area = com.arballcompass.geo.V180ProMath.computeAreaBreakdown(rulerPoints)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(softBg)
                        .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${AppStrings.pick(appLang, "Distance", "المسافة")}: ${GeoMath.formatDistance(totalDistM / 1000.0, settings.distanceUnit)}",
                            color = ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${rulerPoints.size} pts",
                            color = muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (rulerPoints.size >= 3 && closeRulerPolygon) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.arballcompass.geo.V180ProMath.formatMetricArea(area.squareMeters),
                                    color = if (nightRed) NightRedInk else Color(0xFF059669),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = String.format(Locale.US, "%.3f ha  •  %.3f ac", area.hectares, area.acres),
                                    color = muted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${com.arballcompass.geo.V180ProMath.formatDonum(area.iraqiDonums)} ${AppStrings.pick(appLang, "Donum", "دونم")}",
                                    color = accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = AppStrings.pick(appLang, "Iraqi (2,500 m²)", "عراقي (2500 م²)"),
                                    color = muted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = AppStrings.pick(
                                appLang,
                                "Tap 2+ points for distance, or 3+ corners for closed land area (m², ha, Donum, Acres).",
                                "اضغط نقطتين لقياس المسافة، أو 3 زوايا فأكثر لحساب المساحة (م²، هكتار، دونم، فدان)."
                            ),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (rulerPoints.isNotEmpty()) rulerPoints = rulerPoints.dropLast(1) },
                            enabled = rulerPoints.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppStrings.pick(appLang, "Undo", "تراجع"), fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { closeRulerPolygon = !closeRulerPolygon },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (closeRulerPolygon) AppStrings.pick(appLang, "Area ON", "مساحة ✓")
                                else AppStrings.pick(appLang, "Line Only", "خط فقط"),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { rulerPoints = emptyList() },
                            enabled = rulerPoints.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppStrings.pick(appLang, "Clear", "مسح"), fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    if (rulerPoints.size >= 3) {
                        Button(
                            onClick = {
                                val cLat = rulerPoints.map { it.latitude }.average()
                                val cLon = rulerPoints.map { it.longitude }.average()
                                val label = "${AppStrings.pick(appLang, "Plot", "أرض")} (${com.arballcompass.geo.V180ProMath.formatDonum(area.iraqiDonums)} ${AppStrings.pick(appLang, "Donum", "دونم")})"
                                onSaveWaypoint(
                                    CustomWaypoint(
                                        id = UUID.randomUUID().toString(),
                                        name = label,
                                        latitude = cLat,
                                        longitude = cLon,
                                        category = WaypointCategory.WORK
                                    )
                                )
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                AppStrings.pick(appLang, "Save Land Center as Waypoint", "حفظ مركز الأرض كنقطة"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Selected pin info + Name + Category + Actions
                val picked = pickedLatLon
                if (picked != null) {
                    val (pLat, pLon) = picked
                    val summary = if (location.hasFix) {
                        val d = GeoMath.distanceKm(location.latitude, location.longitude, pLat, pLon)
                        val b = GeoMath.initialBearingDeg(location.latitude, location.longitude, pLat, pLon)
                        "${GeoMath.formatHeading(b, settings.angleUnit)} • ${GeoMath.formatDistance(d, settings.distanceUnit)} • ${com.arballcompass.geo.ProCoordinatesMath.formatSingleLine(pLat, pLon, settings.coordinateFormat)}"
                    } else {
                        com.arballcompass.geo.ProCoordinatesMath.formatSingleLine(pLat, pLon, settings.coordinateFormat)
                    }
                    Text(summary, color = accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = pinName,
                        onValueChange = { pinName = it },
                        label = { Text(AppStrings.pick(appLang, "Pin Label", "اسم النقطة"), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    WaypointCategoryPickerRow(
                        selected = pinCategory,
                        appLang = appLang,
                        nightRed = nightRed,
                        onSelect = { pinCategory = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                val clean = pinName.trim().ifBlank { "Map Pin" }
                                onTrackPoint(CityLocation(name = clean, country = "Map", latitude = pLat, longitude = pLon))
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppStrings.pick(appLang, "Red Line", "خط أحمر"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val clean = pinName.trim().ifBlank { "Map Pin" }
                                onSaveWaypoint(
                                    CustomWaypoint(
                                        id = UUID.randomUUID().toString(),
                                        name = clean,
                                        latitude = pLat,
                                        longitude = pLon,
                                        category = pinCategory
                                    )
                                )
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppStrings.pick(appLang, "Save Pin", "حفظ نقطة"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val clean = pinName.trim().ifBlank { "Map Stop" }
                                onAddRouteStop(
                                    RouteStop(
                                        id = UUID.randomUUID().toString(),
                                        name = clean,
                                        latitude = pLat,
                                        longitude = pLon
                                    )
                                )
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppStrings.pick(appLang, "+ Route", "+ مسار"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                } else {
                    Text(
                        text = AppStrings.pick(
                            appLang,
                            "Tap anywhere on the map above to drop a pin and project a straight red AR line or add it to your route.",
                            "اضغط على أي مكان في الخريطة أعلاه لإسقاط دبوس وتتبع اتجاهه بالخط الأحمر أو إضافته لمسارك."
                        ),
                        color = muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapMiniIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    nightRed: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(if (nightRed) NightRedPill else LightSurfaceWhite)
            .border(1.dp, if (nightRed) NightRedBorder else LightBorderSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = if (nightRed) NightRedInk else InkPrimary, modifier = Modifier.size(18.dp))
    }
}

/**
 * Reusable colored Waypoint Category chip selector.
 */
@Composable
fun WaypointCategoryPickerRow(
    selected: WaypointCategory,
    appLang: AppLanguage,
    nightRed: Boolean,
    onSelect: (WaypointCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WaypointCategory.entries.forEach { cat ->
            val active = cat == selected
            val c = Color(cat.colorHex)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) c.copy(alpha = 0.18f) else if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft)
                    .border(if (active) 1.5.dp else 1.dp, if (active) c else LightBorderSubtle, RoundedCornerShape(50))
                    .clickable { onSelect(cat) }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (appLang == AppLanguage.ARABIC) cat.arabicName else cat.displayName,
                    color = if (active) c else if (nightRed) NightRedInk else InkPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * #8 Floating On-Screen Quick Search & Colored Waypoint Category Filter Dialog.
 */
@Composable
fun QuickSearchDialog(
    settings: CompassSettings,
    location: LocationInfo,
    nightRed: Boolean,
    onToggleCategoryVisibility: (WaypointCategory) -> Unit,
    onTrackCity: (CityLocation) -> Unit,
    onAddRouteStop: (RouteStop) -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searchingOnline by remember { mutableStateOf(false) }
    var onlineResults by remember { mutableStateOf<List<OnlinePlaceSearch.OnlinePlaceResult>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val offlineMatches = remember(query) {
        if (query.trim().isEmpty()) emptyList()
        else WorldCitiesDatabase.searchOffline(query.trim(), limit = 8)
    }

    val matchingWaypoints = remember(query, settings.customWaypoints) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) settings.customWaypoints
        else settings.customWaypoints.filter {
            it.name.lowercase(Locale.US).contains(q) || it.category.displayName.lowercase(Locale.US).contains(q)
        }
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
                    AppStrings.pick(appLang, "Quick Search & Groups", "البحث السريع ومجموعات النقاط"),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; errorMsg = null },
                    placeholder = {
                        Text(AppStrings.pick(appLang, "City, landmark, airport, village...", "مدينة، معلم، مطار، قرية..."), fontSize = 13.sp)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Waypoint color group visibility chips
                Text(
                    AppStrings.pick(appLang, "WAYPOINT COLOR GROUPS (TAP TO SHOW/HIDE)", "مجموعات النقاط الملونة (اضغط للإظهار/الإخفاء)"),
                    color = muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WaypointCategory.entries.forEach { cat ->
                        val visible = cat !in settings.hiddenWaypointCategories
                        val c = Color(cat.colorHex)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (visible) c.copy(alpha = 0.16f) else softBg)
                                .border(1.2.dp, if (visible) c else LightBorderSubtle, RoundedCornerShape(50))
                                .clickable { onToggleCategoryVisibility(cat) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (visible) c else InkMuted))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (appLang == AppLanguage.ARABIC) cat.arabicName else cat.displayName,
                                color = if (visible) ink else muted,
                                fontSize = 11.sp,
                                fontWeight = if (visible) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                if (query.trim().length >= 2) {
                    OutlinedButton(
                        onClick = {
                            if (searchingOnline) return@OutlinedButton
                            searchingOnline = true
                            errorMsg = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    OnlinePlaceSearch.searchOnline(query.trim(), settings.cityNameLanguage, limit = 5)
                                }
                                res.onSuccess { list ->
                                    onlineResults = list
                                    if (list.isEmpty()) errorMsg = AppStrings.pick(appLang, "No online results", "لا توجد نتائج أونلاين")
                                }.onFailure {
                                    errorMsg = AppStrings.pick(appLang, "Online search unavailable", "البحث أونلاين غير متاح حالياً")
                                }
                                searchingOnline = false
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (searchingOnline) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(AppStrings.pick(appLang, "Search Worldwide Online", "بحث عالمي أونلاين"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = NorthRed, fontSize = 11.sp)
                }

                // Online results
                onlineResults.forEach { r ->
                    QuickSearchResultRow(
                        title = r.name,
                        subtitle = r.subtitle,
                        dotColor = accent,
                        lat = r.latitude,
                        lon = r.longitude,
                        location = location,
                        distanceUnit = settings.distanceUnit,
                        ink = ink,
                        muted = muted,
                        softBg = softBg,
                        appLang = appLang,
                        onTrack = { onTrackCity(r.toCityLocation()); onDismiss() },
                        onAddRoute = {
                            onAddRouteStop(RouteStop(UUID.randomUUID().toString(), r.name, r.latitude, r.longitude, r.arabicName))
                            onDismiss()
                        }
                    )
                }

                // Offline DB matches
                offlineMatches.forEach { c ->
                    QuickSearchResultRow(
                        title = c.displayName(settings.cityNameLanguage),
                        subtitle = c.country,
                        dotColor = Color(0xFFE11D48),
                        lat = c.latitude,
                        lon = c.longitude,
                        location = location,
                        distanceUnit = settings.distanceUnit,
                        ink = ink,
                        muted = muted,
                        softBg = softBg,
                        appLang = appLang,
                        onTrack = { onTrackCity(c); onDismiss() },
                        onAddRoute = {
                            onAddRouteStop(RouteStop(UUID.randomUUID().toString(), c.name, c.latitude, c.longitude, c.arabicName))
                            onDismiss()
                        }
                    )
                }

                // Saved colored waypoints
                if (matchingWaypoints.isNotEmpty()) {
                    Text(
                        AppStrings.pick(appLang, "SAVED WAYPOINTS", "النقاط المحفوظة"),
                        color = muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    matchingWaypoints.take(6).forEach { wp ->
                        QuickSearchResultRow(
                            title = wp.name,
                            subtitle = if (appLang == AppLanguage.ARABIC) wp.category.arabicName else wp.category.displayName,
                            dotColor = Color(wp.category.colorHex),
                            lat = wp.latitude,
                            lon = wp.longitude,
                            location = location,
                            distanceUnit = settings.distanceUnit,
                            ink = ink,
                            muted = muted,
                            softBg = softBg,
                            appLang = appLang,
                            onTrack = {
                                onTrackCity(CityLocation(wp.name, wp.category.displayName, wp.latitude, wp.longitude))
                                onDismiss()
                            },
                            onAddRoute = {
                                onAddRouteStop(RouteStop(UUID.randomUUID().toString(), wp.name, wp.latitude, wp.longitude))
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.pick(appLang, "Close", "إغلاق"), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun QuickSearchResultRow(
    title: String,
    subtitle: String,
    dotColor: Color,
    lat: Double,
    lon: Double,
    location: LocationInfo,
    distanceUnit: DistanceUnit,
    ink: Color,
    muted: Color,
    softBg: Color,
    appLang: AppLanguage,
    onTrack: () -> Unit,
    onAddRoute: () -> Unit
) {
    val distText = if (location.hasFix) {
        GeoMath.formatDistance(GeoMath.distanceKm(location.latitude, location.longitude, lat, lon), distanceUnit)
    } else ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(softBg)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    listOf(subtitle, distText).filter { it.isNotBlank() }.joinToString(" • "),
                    color = muted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE11D48))
                    .clickable(onClick = onTrack)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(AppStrings.pick(appLang, "Track", "تتبع"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x220284C7))
                    .clickable(onClick = onAddRoute)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text("+R", color = Color(0xFF0284C7), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * #5 Multi-Stop Route Planner Dialog (ordered stops, reorder, jump, auto-advance radius, quick add).
 */
@Composable
fun RoutePlannerDialog(
    settings: CompassSettings,
    location: LocationInfo,
    nightRed: Boolean,
    onUpdateRoute: (stops: List<RouteStop>, activeIndex: Int, arrivalRadiusMeters: Int) -> Unit,
    onOpenMapPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    val appLang = settings.appLanguage
    val bg = if (nightRed) NightRedSurface else LightSurfaceWhite
    val softBg = if (nightRed) NightRedSurfaceSoft else LightSurfaceSoft
    val ink = if (nightRed) NightRedInk else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = MaterialTheme.colorScheme.primary

    val stops = settings.routeStops
    val activeIdx = settings.activeRouteStopIndex.coerceIn(0, (stops.size - 1).coerceAtLeast(0))
    val radius = settings.routeArrivalRadiusMeters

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
                    AppStrings.pick(appLang, "Multi-Stop Route", "مسار متعدد المحطات"),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Auto-advance arrival radius chips
                Text(
                    AppStrings.pick(appLang, "AUTO-ADVANCE ARRIVAL RADIUS", "نطاق الانتقال التلقائي للمحطة التالية"),
                    color = muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(25, 50, 100, 250).forEach { r ->
                        val sel = radius == r
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) accent.copy(alpha = 0.16f) else softBg)
                                .border(1.dp, if (sel) accent else LightBorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { onUpdateRoute(stops, activeIdx, r) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${r}m", color = if (sel) accent else ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (stops.isEmpty()) {
                    Text(
                        AppStrings.pick(
                            appLang,
                            "No stops yet. Add stops from the Map Picker, Quick Search, or tap your Tracked Cities / Waypoints below.",
                            "لا توجد محطات بعد. أضف محطات من الخريطة أو البحث السريع أو من مدنك ونقاطك المحفوظة أدناه."
                        ),
                        color = muted,
                        fontSize = 12.sp
                    )
                } else {
                    stops.forEachIndexed { idx, stop ->
                        val isCur = idx == activeIdx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCur) accent.copy(alpha = 0.14f) else softBg)
                                .border(if (isCur) 1.5.dp else 1.dp, if (isCur) accent else LightBorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onUpdateRoute(stops, idx, radius) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isCur) accent else muted.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stop.displayName(settings.cityNameLanguage), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (location.hasFix) {
                                    val d = GeoMath.distanceKm(location.latitude, location.longitude, stop.latitude, stop.longitude)
                                    Text(GeoMath.formatDistance(d, settings.distanceUnit), color = muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = {
                                        val m = stops.toMutableList()
                                        val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                        onUpdateRoute(m, activeIdx, radius)
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = muted, modifier = Modifier.size(16.dp)) }
                            }
                            if (idx < stops.lastIndex) {
                                IconButton(
                                    onClick = {
                                        val m = stops.toMutableList()
                                        val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                        onUpdateRoute(m, activeIdx, radius)
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = muted, modifier = Modifier.size(16.dp)) }
                            }
                            IconButton(
                                onClick = {
                                    val updated = stops.filterIndexed { i, _ -> i != idx }
                                    onUpdateRoute(updated, activeIdx.coerceIn(0, (updated.size - 1).coerceAtLeast(0)), radius)
                                },
                                modifier = Modifier.size(26.dp)
                            ) { Icon(Icons.Rounded.Close, contentDescription = "Delete", tint = NorthRed, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }

                // Quick add from Tracked Cities & Saved Waypoints
                val quickSources = buildList {
                    settings.trackedCities.forEach { c ->
                        add(RouteStop(UUID.randomUUID().toString(), c.name, c.latitude, c.longitude, c.arabicName))
                    }
                    settings.customWaypoints.forEach { wp ->
                        add(RouteStop(UUID.randomUUID().toString(), wp.name, wp.latitude, wp.longitude))
                    }
                }
                if (quickSources.isNotEmpty()) {
                    Text(
                        AppStrings.pick(appLang, "ADD FROM SAVED TARGETS", "إضافة من الأهداف المحفوظة"),
                        color = muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSources.forEach { cand ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(softBg)
                                    .border(1.dp, LightBorderSubtle, RoundedCornerShape(50))
                                    .clickable { onUpdateRoute(stops + cand, activeIdx, radius) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("+ ${cand.displayName(settings.cityNameLanguage)}", color = ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenMapPicker() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(AppStrings.pick(appLang, "Pick on Map", "اختر من الخريطة"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (stops.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onUpdateRoute(emptyList(), 0, radius) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(AppStrings.pick(appLang, "Clear", "مسح"), color = NorthRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.pick(appLang, "Done", "تم"), fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * #5 Compact Multi-Stop Route live progress HUD banner.
 */
@Composable
fun RouteProgressHudCard(
    progress: NavigationExtrasMath.RouteProgress,
    cityLang: CityNameLanguage,
    distanceUnit: DistanceUnit,
    angleUnit: AngleUnit,
    etaText: String?,
    nightRed: Boolean,
    highContrast: Boolean,
    appLang: AppLanguage,
    onPrevStop: () -> Unit,
    onNextStop: () -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        nightRed -> NightRedPill
        highContrast -> Color.White
        else -> LightSurfacePill
    }
    val ink = if (nightRed) NightRedInk else if (highContrast) Color.Black else InkPrimary
    val muted = if (nightRed) NightRedInkMuted else InkSecondary
    val accent = if (nightRed) NightRedInk else Color(0xFF0284C7)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(if (highContrast) 1.8.dp else 1.2.dp, accent, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenPlanner)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Route, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${AppStrings.pick(appLang, "STOP", "محطة")} ${progress.activeIndex + 1}/${progress.totalStops} • ${progress.activeStop.displayName(cityLang)}",
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            val legStr = GeoMath.formatDistance(progress.legDistanceKm, distanceUnit)
            val totStr = GeoMath.formatDistance(progress.totalRemainingKm, distanceUnit)
            val brgStr = GeoMath.formatHeading(progress.legBearingDeg, angleUnit)
            val etaPart = if (!etaText.isNullOrBlank() && etaText != "--") " • ETA $etaText" else ""
            Text(
                text = "$legStr ($brgStr)$etaPart • ${AppStrings.pick(appLang, "Total", "الكل")} $totStr",
                color = muted,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        IconButton(onClick = onPrevStop, enabled = progress.activeIndex > 0, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Stop", tint = if (progress.activeIndex > 0) accent else muted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onNextStop, enabled = progress.hasNextStop, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next Stop", tint = if (progress.hasNextStop) accent else muted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * #2 Built-in Live QR Target Scanner Viewfinder Overlay (directly over the active AR camera).
 */
@Composable
fun QrScannerOverlay(
    torchEnabled: Boolean,
    hasFlashUnit: Boolean,
    nightRed: Boolean,
    appLang: AppLanguage,
    onToggleTorch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frameColor = if (nightRed) NightRedInk else Color(0xFF38BDF8)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x66000000))
    ) {
        // Center QR corner-bracket reticle
        Canvas(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.Center)
        ) {
            val w = size.width
            val h = size.height
            val c = 36.dp.toPx()
            val stroke = 4.dp.toPx()
            // Top-Left
            drawLine(frameColor, Offset(0f, 0f), Offset(c, 0f), stroke)
            drawLine(frameColor, Offset(0f, 0f), Offset(0f, c), stroke)
            // Top-Right
            drawLine(frameColor, Offset(w - c, 0f), Offset(w, 0f), stroke)
            drawLine(frameColor, Offset(w, 0f), Offset(w, c), stroke)
            // Bottom-Left
            drawLine(frameColor, Offset(0f, h), Offset(c, h), stroke)
            drawLine(frameColor, Offset(0f, h - c), Offset(0f, h), stroke)
            // Bottom-Right
            drawLine(frameColor, Offset(w - c, h), Offset(w, h), stroke)
            drawLine(frameColor, Offset(w, h - c), Offset(w, h), stroke)
            // Subtle center scan line
            drawLine(frameColor.copy(alpha = 0.55f), Offset(16.dp.toPx(), h * 0.5f), Offset(w - 16.dp.toPx(), h * 0.5f), 1.8.dp.toPx())
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 110.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xD80F172A))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = AppStrings.pick(
                        appLang,
                        "Point camera at an AR Ball Compass or Maps QR code",
                        "وجّه الكاميرا نحو رمز QR للموقع لإضافته فوراً بالخط الأحمر"
                    ),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasFlashUnit) {
                    Button(
                        onClick = onToggleTorch,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppStrings.pick(appLang, "Torch", "فلاش"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = NorthRed),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppStrings.pick(appLang, "Cancel Scan", "إلغاء المسح"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
