package com.ezeyway.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ezeyway.app.data.EzeywaySeedData
import com.ezeyway.app.model.ScreenId
import com.ezeyway.app.platform.EzeywayWebView
import com.ezeyway.app.state.EzeywayStore
import com.ezeyway.app.theme.EzeywayTheme
import com.ezeyway.app.ui.components.EzeywayContextualHeader
import com.ezeyway.app.ui.screens.*
import kotlinx.coroutines.delay

@Composable
fun EzeywayApp() {
    val store = remember { EzeywayStore() }
    val state = store.state
    var scannerOpen by remember { mutableStateOf(false) }

    // Auto-dismiss toast notifications
    val toast = store.toastMessage
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2800)
            store.dismissToast()
        }
    }

    EzeywayTheme(darkMode = state.darkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.webViewMode -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        EzeywayContextualHeader(
                            title = "Ezeyway WebView",
                            onBack = { store.toggleWebViewMode() },
                            rightBadge = "Web Mode"
                        )
                        EzeywayWebView(
                            url = EzeywaySeedData.PREVIOUS_WEB_APP_URL,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                !state.isAuthenticated || state.activeScreen == ScreenId.LOGIN -> {
                    LoginScreen(store = store)
                }
                state.activeScreen == ScreenId.USER_FEED -> UserOfferFeedScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.USER_MARKETS -> UserMarketsScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.USER_PROFILE -> UserProfileScreen(store) { scannerOpen = true }
                state.activeScreen == ScreenId.QR_REVIEW -> QrOfferReviewScreen(store)
                state.activeScreen == ScreenId.OFFER_FLASH -> FlashDealScreen(store)
                state.activeScreen == ScreenId.OFFER_BUNDLE -> BundleOfferScreen(store)
                state.activeScreen == ScreenId.OFFER_GRAND -> GrandOpeningScreen(store)
                state.activeScreen == ScreenId.OFFER_LOYALTY -> LoyaltyStampScreen(store)
                state.activeScreen == ScreenId.BIZ_MARKETS -> BusinessMarketsScreen(store)
                state.activeScreen == ScreenId.BIZ_STUDIO -> BusinessOfferStudioScreen(store)
                state.activeScreen == ScreenId.BIZ_OFFERS -> BusinessOffersScreen(store)
                state.activeScreen == ScreenId.BIZ_INSIGHTS -> BusinessInsightsScreen(store)
                state.activeScreen == ScreenId.BIZ_PROFILE -> BusinessProfileScreen(store)
                state.activeScreen == ScreenId.BIZ_QR_POSTER -> BusinessQrPosterScreen(store)
                state.activeScreen == ScreenId.BIZ_REVIEWS -> BusinessReviewsScreen(store)
                state.activeScreen == ScreenId.LIST_NEW_MARKET -> ListNewMarketScreen(store)
            }

            if (scannerOpen) {
                AlertDialog(
                    onDismissRequest = { scannerOpen = false },
                    title = { Text("Scan Counter QR") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Select a live market QR code to verify and review:")
                            state.offers.take(4).forEach { offer ->
                                OutlinedButton(
                                    onClick = {
                                        scannerOpen = false
                                        store.navigate(ScreenId.QR_REVIEW, offerId = offer.id)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${offer.qrCode} · ${offer.title}")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { scannerOpen = false }) { Text("Close") }
                    }
                )
            }

            if (toast != null) {
                Snackbar(
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Text(toast)
                }
            }
        }
    }
}
