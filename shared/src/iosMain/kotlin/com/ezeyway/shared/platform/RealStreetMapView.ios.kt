package com.ezeyway.shared.platform

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.WebKit.WKWebView

@OptIn(ExperimentalForeignApi::class)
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
    UIKitView(
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
        factory = {
            WKWebView().apply {
                val html = """
                    <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                    <style>html,body,#map{margin:0;padding:0;width:100%;height:100%;}</style></head>
                    <body><div id="map"></div>
                    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                    <script>
                    var map=L.map('map').setView([$centerLat,$centerLng],$zoom);
                    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);
                    </script></body></html>
                """.trimIndent()
                loadHTMLString(html, baseURL = NSURL.URLWithString("https://ezeyway.com"))
            }
        }
    )
}

actual fun openGoogleMapsDirections(
    latitude: Double,
    longitude: Double,
    originLat: Double?,
    originLng: Double?,
    travelMode: String
) {
    val originPart = if (originLat != null && originLng != null) "&origin=$originLat,$originLng" else ""
    NSURL.URLWithString("https://www.google.com/maps/dir/?api=1$originPart&destination=$latitude,$longitude&travelmode=$travelMode")?.let { url ->
        UIApplication.sharedApplication.openURL(url)
    }
}
