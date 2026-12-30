package com.ezeyway.shared.platform

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ezeyway.shared.theme.EzeywayColors
import kotlinx.coroutines.delay

private var androidDirectionsContext: Context? = null

private enum class MapLoadState { LOADING, READY, ERROR }

@SuppressLint("SetJavaScriptEnabled")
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
    val context = LocalContext.current
    androidDirectionsContext = context.applicationContext
    val updatedOnPin by rememberUpdatedState(onPinDraggedOrTapped)
    val updatedOnMarker by rememberUpdatedState(onMarkerClicked)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadState by remember { mutableStateOf(MapLoadState.LOADING) }
    var retryKey by remember { mutableStateOf(0) }

    LaunchedEffect(retryKey) {
        loadState = MapLoadState.LOADING
        delay(12_000)
        if (loadState == MapLoadState.LOADING) {
            loadState = MapLoadState.ERROR
        }
    }

    val bridge = remember {
        object {
            @JavascriptInterface
            fun onPinMoved(lat: Double, lng: Double) {
                webViewRef?.post { updatedOnPin?.invoke(lat, lng) }
            }

            @JavascriptInterface
            fun onMarkerTap(id: String) {
                webViewRef?.post { updatedOnMarker?.invoke(id) }
            }

            @JavascriptInterface
            fun onMapReady() {
                webViewRef?.post { loadState = MapLoadState.READY }
            }

            @JavascriptInterface
            fun onMapError() {
                webViewRef?.post { loadState = MapLoadState.ERROR }
            }
        }
    }

    val payloadJson = remember(centerLat, centerLng, zoom, pins, userLat, userLng, draggablePinLat, draggablePinLng, draggablePinLabel, radiusMeters) {
        val pinsJs = pins.joinToString(",") { p ->
            val safeTitle = p.title.replace("\\", "\\\\").replace("\"", "\\\"")
            val safeBadge = (p.badgeLabel ?: "").replace("\\", "\\\\").replace("\"", "\\\"")
            """{"id":"${p.id}","lat":${p.latitude},"lng":${p.longitude},"title":"$safeTitle","badge":"$safeBadge","selected":${p.selected}}"""
        }
        val safeDrag = (draggablePinLabel ?: "Store Pin").replace("\\", "\\\\").replace("\"", "\\\"")
        """{"centerLat":$centerLat,"centerLng":$centerLng,"zoom":$zoom,"userLat":${userLat ?: "null"},"userLng":${userLng ?: "null"},"dragLat":${draggablePinLat ?: "null"},"dragLng":${draggablePinLng ?: "null"},"dragLabel":"$safeDrag","radius":${radiusMeters ?: 0.0},"pins":[$pinsJs]}"""
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        key(retryKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowContentAccess = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Explicit app User-Agent prevents OpenStreetMap from blocking generic WebView traffic
                        settings.userAgentString = "EzeywayAndroid/1.0 (+https://ezeyway.com)"
                        addJavascriptInterface(bridge, "EzeywayBridge")
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                view?.evaluateJavascript("if(window.ezRender){window.ezRender($payloadJson);}", null)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    loadState = MapLoadState.ERROR
                                }
                            }
                        }
                        loadDataWithBaseURL("https://ezeyway.com", buildLeafletHtml(), "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                update = { view ->
                    view.evaluateJavascript("if(window.ezRender){window.ezRender($payloadJson);}", null)
                }
            )
        }

        if (loadState == MapLoadState.LOADING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = EzeywayColors.BrandPurple,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Loading street map...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (loadState == MapLoadState.ERROR) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOff,
                        contentDescription = "Map unavailable",
                        tint = EzeywayColors.BrandPurple,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Map tiles could not load",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Check your internet connection. Stores are still listed below.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { retryKey++ },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EzeywayColors.BrandPurple,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry loading map",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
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
    val ctx = androidDirectionsContext ?: return
    val originPart = if (originLat != null && originLng != null) "&origin=$originLat,$originLng" else ""
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1$originPart&destination=$latitude,$longitude&travelmode=$travelMode")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(intent) }
}

private fun buildLeafletHtml(): String = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#e9e6f0;}</style>
</head>
<body>
<div id="map"></div>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" onerror="EzeywayBridge.onMapError()"></script>
<script>
try {
  if (typeof L === 'undefined') {
    EzeywayBridge.onMapError();
  } else {
    var map = L.map('map', { zoomControl: true }).setView([27.7172, 85.3240], 15);
    var tileReady = false;
    var tileErrs = 0;
    var tiles = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);
    tiles.on('tileload', function() {
      if (!tileReady) { tileReady = true; EzeywayBridge.onMapReady(); }
    });
    tiles.on('tileerror', function() {
      tileErrs++;
      if (!tileReady && tileErrs >= 4) { EzeywayBridge.onMapError(); }
    });
    var layerGroup = L.layerGroup().addTo(map);
    map.on('click', function(e) { EzeywayBridge.onPinMoved(e.latlng.lat, e.latlng.lng); });
    window.ezRender = function(cfg) {
      layerGroup.clearLayers();
      map.setView([cfg.centerLat, cfg.centerLng], cfg.zoom);
      if (cfg.radius && cfg.radius > 0) {
        var cLat = cfg.dragLat || cfg.userLat || cfg.centerLat;
        var cLng = cfg.dragLng || cfg.userLng || cfg.centerLng;
        L.circle([cLat, cLng], { radius: cfg.radius, color: '#5B1EE6', weight: 1.5, dashArray: '6 5', fillOpacity: 0.12 }).addTo(layerGroup);
      }
      if (cfg.userLat !== null && cfg.userLng !== null) {
        var youIcon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-50%);background:#143D30;color:#fff;padding:3px 8px;border-radius:999px;border:2px solid #fff;font:700 11px sans-serif;white-space:nowrap;">You</div>' });
        L.marker([cfg.userLat, cfg.userLng], { icon: youIcon, zIndexOffset: 500 }).addTo(layerGroup);
      }
      (cfg.pins || []).forEach(function(p) {
        var bg = p.selected ? '#5B1EE6' : '#fff';
        var fg = p.selected ? '#fff' : '#181326';
        var icon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-100%);background:'+bg+';color:'+fg+';border:2px solid #5B1EE6;padding:3px 8px;border-radius:999px;font:700 11px sans-serif;white-space:nowrap;">'+(p.badge || p.title)+'</div>' });
        var m = L.marker([p.lat, p.lng], { icon: icon, zIndexOffset: p.selected ? 1000 : 100 }).addTo(layerGroup);
        m.on('click', function() { EzeywayBridge.onMarkerTap(p.id); });
      });
      if (cfg.dragLat !== null && cfg.dragLng !== null) {
        var pinIcon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-100%);background:#5B1EE6;color:#fff;border:2px solid #fff;padding:4px 9px;border-radius:999px;font:700 11px sans-serif;white-space:nowrap;">'+cfg.dragLabel+'</div>' });
        var dm = L.marker([cfg.dragLat, cfg.dragLng], { icon: pinIcon, draggable: true, zIndexOffset: 1000 }).addTo(layerGroup);
        dm.on('dragend', function(e) { var ll = e.target.getLatLng(); EzeywayBridge.onPinMoved(ll.lat, ll.lng); });
      }
      setTimeout(function() { map.invalidateSize(); }, 150);
    };
  }
} catch (err) {
  EzeywayBridge.onMapError();
}
</script>
</body>
</html>
""".trimIndent()
