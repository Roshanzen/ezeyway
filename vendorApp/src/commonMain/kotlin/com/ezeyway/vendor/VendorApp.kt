package com.ezeyway.vendor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ezeyway.shared.data.EzeywaySeedData
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.platform.EzeywayWebView
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.theme.VendorTheme
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import com.ezeyway.vendor.ui.components.ScanCustomerQrSheet
import com.ezeyway.vendor.ui.screens.*
import kotlinx.coroutines.delay

@Composable
fun VendorApp() {
    val store = remember { EzeywayStore(defaultRole = UserRole.BUSINESS) }
    val state = store.state
    var scannerOpen by remember { mutableStateOf(false) }

    val toast = store.toastMessage
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2800)
            store.dismissToast()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            store.syncWithBackend()
            delay(15000)
        }
    }

    VendorTheme(darkMode = state.darkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.webViewMode -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        EzeywayContextualHeader(
                            title = "Ezeyway Web",
                            onBack = { store.toggleWebViewMode() },
                            rightBadge = "Web Mode",
                            headerColor = VendorColors.BrandPurple
                        )
                        EzeywayWebView(
                            url = EzeywaySeedData.PREVIOUS_WEB_APP_URL,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                !state.isAuthenticated || state.activeScreen == ScreenId.LOGIN -> {
                    VendorLoginScreen(store = store)
                }
                state.user.vendorId.isNullOrBlank() || state.user.vendorStatus != "APPROVED" -> {
                    VendorOnboardingScreen(store = store)
                }
                state.activeScreen == ScreenId.BIZ_OFFERS -> VendorOffersScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.BIZ_STUDIO -> VendorCreateOfferScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.BIZ_MARKETS -> VendorMarketsScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.BIZ_PROFILE -> VendorSettingsScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.BIZ_QR_POSTER -> VendorQrPosterScreen(store)
                state.activeScreen == ScreenId.BIZ_REVIEWS -> VendorReviewsScreen(store)
                state.activeScreen == ScreenId.LIST_NEW_MARKET -> VendorEditMarketScreen(store)
                else -> VendorDashboardScreen(store) { scannerOpen = true }
            }

            if (scannerOpen) {
                ScanCustomerQrSheet(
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
