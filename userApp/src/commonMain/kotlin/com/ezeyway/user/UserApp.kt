package com.ezeyway.user

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayTheme
import com.ezeyway.user.ui.components.ScanCounterQrSheet
import com.ezeyway.user.ui.screens.*
import kotlinx.coroutines.delay

@Composable
fun UserApp() {
    val store = remember { EzeywayStore(defaultRole = UserRole.USER) }
    val state = store.state
    val locationProvider = rememberLocationProvider()
    var scannerOpen by remember { mutableStateOf(false) }
    var initialGpsAttempted by remember { mutableStateOf(false) }

    val toast = store.toastMessage
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2800)
            store.dismissToast()
        }
    }

    // Request foreground location cleanly upon entering Customer experience; fallback gracefully to (27.7172, 85.3240)
    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated && !initialGpsAttempted) {
            initialGpsAttempted = true
            val result = locationProvider.fetchCurrentLocation()
            result.onSuccess { geo ->
                store.updateUserCoordinates(
                    latitude = geo.latitude,
                    longitude = geo.longitude,
                    locality = geo.locality,
                    district = geo.district,
                    fromGps = true,
                    accuracyMeters = 14,
                    silent = true
                )
            }.onFailure {
                store.applyDefaultKathmanduFallback(
                    "GPS is off or denied. Showing Kathmandu Valley (27.7172, 85.3240) — enable GPS or pick an area."
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            store.syncWithBackend()
            store.syncExternalVendorStoreIfChanged()
            delay(15000)
        }
    }

    LaunchedEffect(state.userLatitude, state.userLongitude, state.userRadiusKm) {
        store.syncWithBackend()
    }

    EzeywayTheme(darkMode = state.darkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !state.isAuthenticated || state.activeScreen == ScreenId.LOGIN -> {
                    UserLoginScreen(store = store)
                }
                state.activeScreen == ScreenId.USER_MARKETS -> UserNearbyMapScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.USER_PROFILE -> UserProfileScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.QR_REVIEW -> UserQrReviewScreen(store)
                state.activeScreen == ScreenId.OFFER_FLASH -> UserFlashDealScreen(store)
                state.activeScreen == ScreenId.OFFER_BUNDLE -> UserBundleOfferScreen(store)
                state.activeScreen == ScreenId.OFFER_GRAND -> UserGrandOpeningScreen(store)
                state.activeScreen == ScreenId.OFFER_LOYALTY -> UserLoyaltyStampScreen(store)
                else -> UserDiscoverScreen(store) { scannerOpen = true }
            }

            if (scannerOpen) {
                ScanCounterQrSheet(
                    store = store,
                    onDismiss = { scannerOpen = false }
                )
            }

            if (toast != null) {
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Text(toast)
                }
            }
        }
    }
}
