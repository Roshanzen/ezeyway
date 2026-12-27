package com.ezeyway.shared.platform

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private var androidDirectionsContext: Context? = null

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
        }
    }

    val payloadJson = remember(centerLat, centerLng, zoom, pins, userLat, userLng, draggablePinLat, draggablePinLng, draggablePinLabel, radiusMeters) {
        val pinsJs = pins.joinToString(",") { p ->
            val safeTitle = p.title.replace("\"", "\\\"")
            val safeBadge = (p.badgeLabel ?: "").replace("\"", "\\\"")
            """{"id":"${p.id}","lat":${p.latitude},"lng":${p.longitude},"title":"$safeTitle","badge":"$safeBadge","selected":${p.selected}}"""
        }
        val safeDrag = (draggablePinLabel ?: "Store Pin").replace("\"", "\\\"")
        """{"centerLat":$centerLat,"centerLng":$centerLng,"zoom":$zoom,"userLat":${userLat ?: "null"},"userLng":${userLng ?: "null"},"dragLat":${draggablePinLat ?: "null"},"dragLng":${draggablePinLng ?: "null"},"dragLabel":"$safeDrag","radius":${radiusMeters ?: 0.0},"pins":[$pinsJs]}"""
    }

    AndroidView(
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                addJavascriptInterface(bridge, "EzeywayBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript("window.ezRender($payloadJson);", null)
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

actual fun openGoogleMapsDirections(latitude: Double, longitude: Double) {
    val ctx = androidDirectionsContext ?: return
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(intent) }
}

private fun buildLeafletHtml(): String = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#EDEAE2;}</style>
</head>
<body>
<div id="map"></div>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
var map = L.map('map', { zoomControl: true }).setView([27.7172, 85.3240], 15);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(map);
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
    var youIcon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-50%);background:#143D30;color:#fff;padding:2px 7px;border-radius:999px;border:2px solid #fff;font:700 10px sans-serif;">You</div>' });
    L.marker([cfg.userLat, cfg.userLng], { icon: youIcon }).addTo(layerGroup);
  }
  (cfg.pins || []).forEach(function(p) {
    var bg = p.selected ? '#5B1EE6' : '#fff';
    var fg = p.selected ? '#fff' : '#181326';
    var icon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-100%);background:'+bg+';color:'+fg+';border:2px solid #5B1EE6;padding:3px 8px;border-radius:999px;font:700 10px sans-serif;white-space:nowrap;">'+(p.badge || p.title)+'</div>' });
    var m = L.marker([p.lat, p.lng], { icon: icon }).addTo(layerGroup);
    m.on('click', function() { EzeywayBridge.onMarkerTap(p.id); });
  });
  if (cfg.dragLat !== null && cfg.dragLng !== null) {
    var pinIcon = L.divIcon({ className:'', html:'<div style="transform:translate(-50%,-100%);background:#5B1EE6;color:#fff;border:2px solid #fff;padding:4px 9px;border-radius:999px;font:700 10px sans-serif;white-space:nowrap;">'+cfg.dragLabel+'</div>' });
    var dm = L.marker([cfg.dragLat, cfg.dragLng], { icon: pinIcon, draggable: true }).addTo(layerGroup);
    dm.on('dragend', function(e) { var ll = e.target.getLatLng(); EzeywayBridge.onPinMoved(ll.lat, ll.lng); });
  }
};
</script>
</body>
</html>
""".trimIndent()
