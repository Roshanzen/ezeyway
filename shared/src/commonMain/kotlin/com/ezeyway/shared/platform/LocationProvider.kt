package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable

data class GeoLocationResult(
    val latitude: Double,
    val longitude: Double,
    val locality: String,
    val district: String,
    val sourceLabel: String = "GPS"
)

expect class LocationProvider {
    suspend fun fetchCurrentLocation(): Result<GeoLocationResult>
}

@Composable
expect fun rememberLocationProvider(): LocationProvider
