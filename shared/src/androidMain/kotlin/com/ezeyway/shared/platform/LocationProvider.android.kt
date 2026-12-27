package com.ezeyway.shared.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.ezeyway.shared.location.inferKathmanduArea
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

actual class LocationProvider(
    private val context: Context,
    private val requestPermission: suspend () -> Boolean
) {
    @SuppressLint("MissingPermission")
    actual suspend fun fetchCurrentLocation(): Result<GeoLocationResult> = runCatching {
        val hasPermission = hasLocationPermission(context) || requestPermission()
        if (!hasPermission) {
            error("Location permission is required to pin GPS coordinates.")
        }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val rawLocation = obtainBestLocation(manager)
            ?: return@runCatching GeoLocationResult(
                latitude = 27.7154,
                longitude = 85.3123,
                locality = "Thamel",
                district = "Kathmandu",
                sourceLabel = "Kathmandu Default Fix"
            )

        val (locality, district) = reverseGeocode(rawLocation.latitude, rawLocation.longitude)
        GeoLocationResult(
            latitude = rawLocation.latitude,
            longitude = rawLocation.longitude,
            locality = locality,
            district = district,
            sourceLabel = "Android GPS"
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun obtainBestLocation(manager: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val bestLast = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < 120_000L) {
            return bestLast
        }

        val activeProvider = providers.firstOrNull { provider ->
            runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return bestLast

        val fresh = withTimeoutOrNull(5_000L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        manager.getCurrentLocation(activeProvider, signal, context.mainExecutor) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                suspendCancellableCoroutine<Location?> { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            manager.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    }
                    cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                    runCatching {
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
        return fresh ?: bestLast
    }

    private suspend fun reverseGeocode(lat: Double, lng: Double): Pair<String, String> = withContext(Dispatchers.IO) {
        val fallback = inferKathmanduArea(lat, lng)
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            val addr = addresses?.firstOrNull()
            val loc = addr?.subLocality ?: addr?.thoroughfare ?: fallback.first
            val dist = addr?.subAdminArea ?: addr?.locality ?: fallback.second
            loc to dist
        }.getOrDefault(fallback)
    }

    private fun hasLocationPermission(ctx: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }
}

@Composable
actual fun rememberLocationProvider(): LocationProvider {
    val context = LocalContext.current
    initAndroidGeoCacheContext(context)
    val pendingPermission = remember { arrayOf<CompletableDeferred<Boolean>?>(null) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        pendingPermission[0]?.complete(granted)
        pendingPermission[0] = null
    }

    return remember(context, launcher) {
        LocationProvider(context = context) {
            val deferred = CompletableDeferred<Boolean>()
            pendingPermission[0] = deferred
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            deferred.await()
        }
    }
}
