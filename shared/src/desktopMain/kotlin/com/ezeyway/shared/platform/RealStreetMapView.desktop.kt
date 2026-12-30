package com.ezeyway.shared.platform

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.theme.EzeywayColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import java.awt.Desktop
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.*

private val memoryTileCache = ConcurrentHashMap<String, ImageBitmap>()
private val tileDiskDir: File by lazy {
    val dir = File(System.getProperty("user.home"), ".ezeyway/tiles")
    if (!dir.exists()) dir.mkdirs()
    dir
}

private fun lngToTileX(lng: Double, zoom: Int): Double =
    (lng + 180.0) / 360.0 * (1 shl zoom)

private fun latToTileY(lat: Double, zoom: Int): Double {
    val latRad = lat.coerceIn(-85.0, 85.0) * PI / 180.0
    return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * (1 shl zoom)
}

private fun tileXToLng(x: Double, zoom: Int): Double =
    x / (1 shl zoom) * 360.0 - 180.0

private fun tileYToLat(y: Double, zoom: Int): Double {
    val n = PI - 2.0 * PI * y / (1 shl zoom)
    return (180.0 / PI * atan(0.5 * (exp(n) - exp(-n)))).coerceIn(-85.0, 85.0)
}

private suspend fun loadStreetTile(z: Int, x: Int, y: Int): ImageBitmap? {
    val n = 1 shl z
    val wrappedX = ((x % n) + n) % n
    if (y < 0 || y >= n) return null
    val key = "${z}_${wrappedX}_$y"
    memoryTileCache[key]?.let { return it }

    return withContext(Dispatchers.IO) {
        val diskFile = File(tileDiskDir, "$key.png")
        if (diskFile.exists() && diskFile.length() > 2500) {
            runCatching {
                val bmp = Image.makeFromEncoded(diskFile.readBytes()).toComposeImageBitmap()
                memoryTileCache[key] = bmp
                return@withContext bmp
            }
        }

        val cartoKey = (System.getProperty("carto.api.key") ?: System.getenv("EZEYWAY_CARTO_API_KEY") ?: System.getenv("VITE_CARTO_API_KEY"))
            ?.trim()
            .orEmpty()
        val urls = buildList {
            if (cartoKey.length >= 8) {
                add("https://basemaps.cartocdn.com/rastertiles/voyager/$z/$wrappedX/$y.png?key=$cartoKey")
            }
            add("https://tile.openstreetmap.org/$z/$wrappedX/$y.png")
        }
        for (rawUrl in urls) {
            val loaded = runCatching {
                val conn = URL(rawUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 4500
                conn.readTimeout = 4500
                conn.setRequestProperty("User-Agent", "EzeywayKMP/1.0 (+https://ezeyway.com)")
                if (conn.responseCode == 200) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    // Guard against CARTO HTTP 200 "API KEY REQUIRED" placeholder PNG (~2049 bytes)
                    if (rawUrl.contains("cartocdn.com") && bytes.size <= 2500) {
                        null
                    } else {
                        runCatching { diskFile.writeBytes(bytes) }
                        Image.makeFromEncoded(bytes).toComposeImageBitmap()
                    }
                } else {
                    null
                }
            }.getOrNull()
            if (loaded != null) {
                memoryTileCache[key] = loaded
                return@withContext loaded
            }
        }
        null
    }
}

@Composable
actual fun RealStreetMapView(
    centerLat: Double,
    centerLng: Double,
    zoom: Int,
    pins: List<NativeMapPin>,
    userLat: Double?,
    userLng: Double?,
    draggablePinLat: Double?,
    draggablePinLng: Double?,
    draggablePinLabel: String?,
    radiusMeters: Double?,
    onPinDraggedOrTapped: ((Double, Double) -> Unit)?,
    onMarkerClicked: ((String) -> Unit)?,
    modifier: Modifier
) {
    var activeZoom by remember(zoom) { mutableStateOf(zoom.coerceIn(11, 18)) }
    var viewCenterLat by remember(centerLat) { mutableStateOf(centerLat) }
    var viewCenterLng by remember(centerLng) { mutableStateOf(centerLng) }
    var containerSize by remember { mutableStateOf(IntSize(600, 400)) }
    val density = LocalDensity.current
    val tilePx = 256f
    val scope = rememberCoroutineScope()
    var tileTick by remember { mutableStateOf(0) }

    val centerTileX = lngToTileX(viewCenterLng, activeZoom)
    val centerTileY = latToTileY(viewCenterLat, activeZoom)

    val halfTilesX = ceil(containerSize.width / (2f * tilePx)).toInt() + 1
    val halfTilesY = ceil(containerSize.height / (2f * tilePx)).toInt() + 1
    val baseTileX = floor(centerTileX).toInt()
    val baseTileY = floor(centerTileY).toInt()

    LaunchedEffect(baseTileX, baseTileY, activeZoom, halfTilesX, halfTilesY) {
        for (dx in -halfTilesX..halfTilesX) {
            for (dy in -halfTilesY..halfTilesY) {
                val tx = baseTileX + dx
                val ty = baseTileY + dy
                val key = "${activeZoom}_${((tx % (1 shl activeZoom)) + (1 shl activeZoom)) % (1 shl activeZoom)}_$ty"
                if (!memoryTileCache.containsKey(key)) {
                    scope.launch {
                        if (loadStreetTile(activeZoom, tx, ty) != null) {
                            tileTick += 1
                        }
                    }
                }
            }
        }
    }

    val updatedPinCallback by rememberUpdatedState(onPinDraggedOrTapped)
    val updatedCenterLat by rememberUpdatedState(viewCenterLat)
    val updatedCenterLng by rememberUpdatedState(viewCenterLng)
    val updatedZoom by rememberUpdatedState(activeZoom)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFEDEAE2))
            .border(1.dp, Color(0xFFE5E1EE), RoundedCornerShape(14.dp))
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val z = updatedZoom
                    val cx = lngToTileX(updatedCenterLng, z)
                    val cy = latToTileY(updatedCenterLat, z)
                    val targetX = cx + (tap.x - size.width / 2f) / tilePx
                    val targetY = cy + (tap.y - size.height / 2f) / tilePx
                    val tappedLat = tileYToLat(targetY, z)
                    val tappedLng = tileXToLng(targetX, z)
                    updatedPinCallback?.invoke(tappedLat, tappedLng)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val z = updatedZoom
                    val cx = lngToTileX(updatedCenterLng, z)
                    val cy = latToTileY(updatedCenterLat, z)
                    val nextLat = tileYToLat(cy - dragAmount.y / tilePx, z)
                    val nextLng = tileXToLng(cx - dragAmount.x / tilePx, z)
                    viewCenterLat = nextLat
                    viewCenterLng = nextLng
                    if (updatedPinCallback != null) {
                        updatedPinCallback?.invoke(nextLat, nextLng)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read tileTick to recompose canvas as OSM/CartoDB tiles finish downloading
            @Suppress("UNUSED_EXPRESSION")
            tileTick

            val w = size.width
            val h = size.height
            val cX = lngToTileX(viewCenterLng, activeZoom)
            val cY = latToTileY(viewCenterLat, activeZoom)
            val bX = floor(cX).toInt()
            val bY = floor(cY).toInt()
            val n = 1 shl activeZoom

            for (dx in -halfTilesX..halfTilesX) {
                for (dy in -halfTilesY..halfTilesY) {
                    val tx = bX + dx
                    val ty = bY + dy
                    if (ty in 0 until n) {
                        val wx = ((tx % n) + n) % n
                        val bmp = memoryTileCache["${activeZoom}_${wx}_$ty"]
                        val left = (w / 2f + (tx - cX) * tilePx).roundToInt()
                        val top = (h / 2f + (ty - cY) * tilePx).roundToInt()
                        if (bmp != null) {
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset(left, top),
                                dstSize = IntSize(ceil(tilePx).toInt(), ceil(tilePx).toInt())
                            )
                        }
                    }
                }
            }

            if (radiusMeters != null && radiusMeters > 0) {
                val rLat = draggablePinLat ?: userLat ?: viewCenterLat
                val rLng = draggablePinLng ?: userLng ?: viewCenterLng
                val rX = w / 2f + ((lngToTileX(rLng, activeZoom) - cX) * tilePx).toFloat()
                val rY = h / 2f + ((latToTileY(rLat, activeZoom) - cY) * tilePx).toFloat()
                val metersPerPixel = 156543.03392 * cos(rLat * PI / 180.0) / (1 shl activeZoom)
                val radiusPx = (radiusMeters / metersPerPixel).toFloat().coerceAtLeast(18f)
                drawCircle(
                    color = EzeywayColors.BrandPurple.copy(alpha = 0.14f),
                    radius = radiusPx,
                    center = Offset(rX, rY)
                )
                drawCircle(
                    color = EzeywayColors.BrandPurple.copy(alpha = 0.72f),
                    radius = radiusPx,
                    center = Offset(rX, rY),
                    style = Stroke(
                        width = 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }
        }

        // Render "You" GPS marker at exact projected coordinates
        if (userLat != null && userLng != null) {
            val px = containerSize.width / 2f + ((lngToTileX(userLng, activeZoom) - centerTileX) * tilePx).toFloat()
            val py = containerSize.height / 2f + ((latToTileY(userLat, activeZoom) - centerTileY) * tilePx).toFloat()
            if (px in -40f..(containerSize.width + 40f) && py in -40f..(containerSize.height + 40f)) {
                val xDp = with(density) { px.toDp() } - 26.dp
                val yDp = with(density) { py.toDp() } - 13.dp
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EzeywayColors.OpenPillBg,
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 4.dp,
                    modifier = Modifier.offset(x = xDp, y = yDp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(EzeywayColors.OpenDotGreen))
                        Text("You", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Render store markers at exact projected coordinates
        pins.forEach { pin ->
            val px = containerSize.width / 2f + ((lngToTileX(pin.longitude, activeZoom) - centerTileX) * tilePx).toFloat()
            val py = containerSize.height / 2f + ((latToTileY(pin.latitude, activeZoom) - centerTileY) * tilePx).toFloat()
            if (px in -60f..(containerSize.width + 60f) && py in -60f..(containerSize.height + 60f)) {
                val xDp = with(density) { px.toDp() } - 42.dp
                val yDp = with(density) { py.toDp() } - 26.dp
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (pin.selected) EzeywayColors.BrandPurple else Color.White,
                    border = BorderStroke(1.5.dp, if (pin.selected) Color.White else EzeywayColors.BrandPurple),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset(x = xDp, y = yDp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onMarkerClicked?.invoke(pin.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = if (pin.selected) Color.White else EzeywayColors.BrandPurple,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = pin.badgeLabel ?: pin.title.split(" ").first(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pin.selected) Color.White else EzeywayColors.OnSurfaceLight
                        )
                    }
                }
            }
        }

        // Draggable / tappable store or pickup pin
        if (draggablePinLat != null && draggablePinLng != null) {
            val px = containerSize.width / 2f + ((lngToTileX(draggablePinLng, activeZoom) - centerTileX) * tilePx).toFloat()
            val py = containerSize.height / 2f + ((latToTileY(draggablePinLat, activeZoom) - centerTileY) * tilePx).toFloat()
            val xDp = with(density) { px.toDp() } - 46.dp
            val yDp = with(density) { py.toDp() } - 28.dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(x = xDp, y = yDp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = EzeywayColors.BrandPurple, border = BorderStroke(2.dp, Color.White), shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(draggablePinLabel ?: "Store Pin", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(EzeywayColors.OpenDotGreen)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }

        // Zoom + / - controls
        Column(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable { activeZoom = (activeZoom + 1).coerceAtMost(18) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = EzeywayColors.OnSurfaceLight, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable { activeZoom = (activeZoom - 1).coerceAtLeast(11) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = EzeywayColors.OnSurfaceLight, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Attribution pill
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
        ) {
            Text(
                text = "© OpenStreetMap · CARTO",
                fontSize = 8.sp,
                color = EzeywayColors.OnSurfaceVariantLight,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

actual fun openGoogleMapsDirections(
    latitude: Double,
    longitude: Double,
    originLat: Double?,
    originLng: Double?,
    travelMode: String
) {
    if (Desktop.isDesktopSupported()) {
        runCatching {
            val originPart = if (originLat != null && originLng != null) "&origin=$originLat,$originLng" else ""
            Desktop.getDesktop().browse(URI("https://www.google.com/maps/dir/?api=1$originPart&destination=$latitude,$longitude&travelmode=$travelMode"))
        }
    }
}
