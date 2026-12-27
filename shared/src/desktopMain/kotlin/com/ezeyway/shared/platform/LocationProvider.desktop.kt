package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ezeyway.shared.location.inferKathmanduArea
import kotlinx.coroutines.delay

actual class LocationProvider {
    actual suspend fun fetchCurrentLocation(): Result<GeoLocationResult> = runCatching {
        delay(350)
        val lat = 27.7154
        val lng = 85.3123
        val (locality, district) = inferKathmanduArea(lat, lng)
        GeoLocationResult(
            latitude = lat,
            longitude = lng,
            locality = locality,
            district = district,
            sourceLabel = "Kathmandu GPS Fix"
        )
    }
}

@Composable
actual fun rememberLocationProvider(): LocationProvider = remember { LocationProvider() }
