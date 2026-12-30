package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

data class NativeMapPin(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val badgeLabel: String? = null,
    val selected: Boolean = false
)

@Composable
expect fun RealStreetMapView(
    centerLat: Double,
    centerLng: Double,
    zoom: Int = 15,
    pins: List<NativeMapPin> = emptyList(),
    userLat: Double? = null,
    userLng: Double? = null,
    draggablePinLat: Double? = null,
    draggablePinLng: Double? = null,
    draggablePinLabel: String? = null,
    radiusMeters: Double? = null,
    onPinDraggedOrTapped: ((Double, Double) -> Unit)? = null,
    onMarkerClicked: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
)

expect fun openGoogleMapsDirections(
    latitude: Double,
    longitude: Double,
    originLat: Double? = null,
    originLng: Double? = null,
    travelMode: String = "walking"
)
