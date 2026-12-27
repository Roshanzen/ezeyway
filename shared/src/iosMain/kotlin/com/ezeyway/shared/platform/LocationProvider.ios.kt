package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ezeyway.shared.location.inferKathmanduArea
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreLocation.*
import platform.Foundation.NSError
import platform.darwin.NSObject
import kotlin.coroutines.resume

actual class LocationProvider {
    @OptIn(ExperimentalForeignApi::class)
    actual suspend fun fetchCurrentLocation(): Result<GeoLocationResult> =
        suspendCancellableCoroutine { cont ->
            val manager = CLLocationManager()
            val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
                override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
                    val loc = didUpdateLocations.lastOrNull() as? CLLocation
                    manager.stopUpdatingLocation()
                    if (loc == null) {
                        if (cont.isActive) {
                            cont.resume(Result.success(GeoLocationResult(27.7154, 85.3123, "Thamel", "Kathmandu", "iOS Default")))
                        }
                        return
                    }
                    val lat = loc.coordinate.useContents { latitude }
                    val lng = loc.coordinate.useContents { longitude }
                    val fallback = inferKathmanduArea(lat, lng)
                    CLGeocoder().reverseGeocodeLocation(loc) { placemarks, _ ->
                        val mark = placemarks?.firstOrNull() as? CLPlacemark
                        val area = mark?.subLocality ?: mark?.thoroughfare ?: fallback.first
                        val dist = mark?.locality ?: mark?.administrativeArea ?: fallback.second
                        if (cont.isActive) {
                            cont.resume(Result.success(GeoLocationResult(lat, lng, area, dist, "CoreLocation")))
                        }
                    }
                }

                override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
                    if (cont.isActive) {
                        cont.resume(Result.success(GeoLocationResult(27.7154, 85.3123, "Thamel", "Kathmandu", "Kathmandu Default")))
                    }
                }
            }
            manager.delegate = delegate
            manager.desiredAccuracy = kCLLocationAccuracyBest
            val status = CLLocationManager.authorizationStatus()
            if (status == kCLAuthorizationStatusNotDetermined) {
                manager.requestWhenInUseAuthorization()
            }
            manager.requestLocation()
            cont.invokeOnCancellation {
                manager.stopUpdatingLocation()
                manager.delegate = null
            }
        }
}

@Composable
actual fun rememberLocationProvider(): LocationProvider = remember { LocationProvider() }
