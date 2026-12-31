@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.EzeywayTextStyles
import com.ezeyway.user.ui.components.DirectionsSheet
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UserDiscoverScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    val isDark = state.darkMode
    val scope = rememberCoroutineScope()
    val locationProvider = rememberLocationProvider()
    var selectedCategory by remember { mutableStateOf<MarketCategory?>(null) }
    var isMapView by remember { mutableStateOf(false) }
    var selectedPinMarketId by remember { mutableStateOf<String?>(null) }
    var directionsTarget by remember { mutableStateOf<Pair<Market, Offer?>?>(null) }
    val selectedRadiusKm = state.userRadiusKm
    val searchQuery = store.userSearchQuery
    var voucherOffer by remember { mutableStateOf<Offer?>(null) }
    var commentOffer by remember { mutableStateOf<Offer?>(null) }
    var commentDraft by remember { mutableStateOf("") }

    var elapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    val liveOffers = remember(
        state.offers,
        state.markets,
        state.userLatitude,
        state.userLongitude,
        selectedCategory,
        selectedRadiusKm,
        state.userOrdering,
        searchQuery
    ) {
        val q = searchQuery.trim().lowercase()
        val filtered = state.offers.filter { offer ->
            if (offer.status != OfferStatus.LIVE) return@filter false
            val market = store.getMarket(offer.marketId) ?: return@filter false
            val sLat = market.latitude
            val sLng = market.longitude
            if (!market.isOpen || sLat == null || sLng == null) return@filter false
            val catMatch = selectedCategory == null || market.category == selectedCategory
            val distKm = calculateDistanceKm(state.userLatitude, state.userLongitude, sLat, sLng)
            val radiusMatch = distKm <= selectedRadiusKm.toDouble()
            val qMatch = q.isEmpty() ||
                offer.title.lowercase().contains(q) ||
                offer.description.lowercase().contains(q) ||
                offer.qrCode.lowercase().contains(q) ||
                offer.badgeLabel.lowercase().contains(q) ||
                market.name.lowercase().contains(q) ||
                market.locality.lowercase().contains(q) ||
                market.neighborhood.lowercase().contains(q)
            catMatch && radiusMatch && qMatch
        }
        if (state.userOrdering == "popularity") {
            filtered.sortedByDescending { it.likes + it.claimedCount * 2 }
        } else {
            filtered.sortedBy { offer ->
                val market = store.getMarket(offer.marketId)
                if (market?.latitude != null && market.longitude != null) {
                    calculateDistanceKm(state.userLatitude, state.userLongitude, market.latitude!!, market.longitude!!)
                } else {
                    999.0
                }
            }
        }
    }

    val liveReels = remember(state.offers, state.markets, state.userLatitude, state.userLongitude, selectedRadiusKm) {
        state.offers.filter { offer ->
            if (offer.status != OfferStatus.LIVE) return@filter false
            val market = store.getMarket(offer.marketId) ?: return@filter false
            val sLat = market.latitude
            val sLng = market.longitude
            market.isOpen && sLat != null && sLng != null &&
                calculateDistanceKm(state.userLatitude, state.userLongitude, sLat, sLng) <= selectedRadiusKm.toDouble()
        }
    }

    UserShell(store = store, activeTab = ScreenId.USER_FEED, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (isDark) MaterialTheme.colorScheme.background else Color.White),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (store.gpsBannerMessage != null) {
                item {
                    GpsFallbackBanner(
                        message = store.gpsBannerMessage!!,
                        isDark = isDark,
                        onRetryGps = {
                            scope.launch {
                                val res = locationProvider.fetchCurrentLocation()
                                res.onSuccess { geo ->
                                    store.updateUserCoordinates(geo.latitude, geo.longitude, geo.locality, geo.district, fromGps = true, accuracyMeters = 14)
                                }
                            }
                        },
                        onPickArea = { store.openLocationPicker() },
                        onDismiss = { store.dismissGpsBanner() }
                    )
                }
            }

            item {
                OfferStoryReels(
                    offers = liveReels,
                    store = store,
                    radiusKm = selectedRadiusKm,
                    ordering = state.userOrdering,
                    isMapView = isMapView,
                    isDark = isDark,
                    onSelectRadius = { store.setUserRadiusKm(it) },
                    onToggleOrdering = {
                        store.setUserOrdering(if (state.userOrdering == "distance") "popularity" else "distance")
                    },
                    onToggleMapView = { isMapView = it },
                    onOpenReel = { offer ->
                        val expired = ((offer.countdownSeconds ?: 7200) - elapsedSeconds) <= 0 ||
                            offer.validUntil.contains("expired", ignoreCase = true)
                        if (expired || offer.claimedByUser) {
                            voucherOffer = offer
                        } else {
                            scope.launch {
                                store.claimOfferInBackend(offer.id)
                                voucherOffer = store.getOffer(offer.id) ?: offer
                            }
                        }
                    }
                )
            }

            item {
                CustomerCategoryChips(
                    selectedCategory = selectedCategory,
                    isDark = isDark,
                    onSelectCategory = { selectedCategory = it }
                )
            }

            if (isMapView) {
                item {
                    DiscoverInteractiveMapSection(
                        offers = liveOffers,
                        store = store,
                        selectedPinMarketId = selectedPinMarketId,
                        isDark = isDark,
                        onSelectPin = { selectedPinMarketId = it },
                        onOpenDirections = { market, offer -> directionsTarget = market to offer },
                        onClaimOffer = { offer ->
                            store.claimOffer(offer.id)
                            voucherOffer = store.getOffer(offer.id) ?: offer
                        },
                        onOpenOfferDetails = { store.openOfferDetail(it) }
                    )
                }
            } else if (liveOffers.isEmpty()) {
                item {
                    EmptyCustomerFeedCard(
                        isDark = isDark,
                        onReset = {
                            selectedCategory = null
                            store.setUserRadiusKm(10)
                            store.updateUserSearchQuery("")
                        }
                    )
                }
            } else {
                    items(liveOffers, key = { it.id }) { offer ->
                        val market = store.getMarket(offer.marketId)
                        EditorialOfferCard(
                            offer = offer,
                            market = market,
                            userLat = state.userLatitude,
                            userLng = state.userLongitude,
                            elapsedSeconds = elapsedSeconds,
                            isDark = isDark,
                            onToggleLike = { scope.launch { store.toggleLikeInBackend(offer.id) } },
                            onOpenComments = {
                                commentDraft = ""
                                commentOffer = offer
                            },
                            onToggleSave = { store.toggleSave(offer.id) },
                            onOpenDetails = { store.openOfferDetail(offer.id) },
                            onClaimGetQr = {
                                val expired = ((offer.countdownSeconds ?: 7200) - elapsedSeconds) <= 0 ||
                                    offer.validUntil.contains("expired", ignoreCase = true)
                                if (expired || offer.claimedByUser) {
                                    voucherOffer = offer
                                } else {
                                    scope.launch {
                                        store.claimOfferInBackend(offer.id)
                                        voucherOffer = store.getOffer(offer.id) ?: offer
                                    }
                                }
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(if (isDark) EzeywayColors.DarkSurface else Color(0xFFE4E6EB))
                        )
                    }
                }
            }
        }

    if (voucherOffer != null) {
        val currentOffer = store.getOffer(voucherOffer!!.id) ?: voucherOffer!!
        val market = store.getMarket(currentOffer.marketId)
        CounterQrVoucherSheet(
            currentOffer = currentOffer,
            market = market,
            elapsedSeconds = elapsedSeconds,
            isDark = isDark,
            onDismiss = { voucherOffer = null },
            onOpenDirections = { m, o -> directionsTarget = m to o },
            onNavigateReview = { id -> store.navigate(ScreenId.QR_REVIEW, offerId = id) }
        )
    }

    if (commentOffer != null) {
        val freshOffer = store.getOffer(commentOffer!!.id) ?: commentOffer!!
        LaunchedEffect(freshOffer.id) {
            store.loadOfferCommentsFromBackend(freshOffer.id)
        }
        OfferCommentSheet(
            freshOffer = freshOffer,
            commentDraft = commentDraft,
            isDark = isDark,
            onCommentDraftChange = { commentDraft = it },
            onPostComment = { textToPost ->
                commentDraft = ""
                scope.launch {
                    store.addCommentInBackend(freshOffer.id, textToPost)
                }
            },
            onDismiss = { commentOffer = null }
        )
    }
    if (directionsTarget != null) {
        val (targetMarket, targetOffer) = directionsTarget!!
        DirectionsSheet(
            market = targetMarket,
            activeOffer = targetOffer,
            userLat = state.userLatitude,
            userLng = state.userLongitude,
            userAreaLabel = state.userAreaLabel,
            isDark = isDark,
            hasUserLocation = !state.isUsingFallbackGps && !(state.userLatitude == 0.0 && state.userLongitude == 0.0),
            onOpenOffer = { offerId ->
                val target = store.getOffer(offerId)
                if (target != null) {
                    val expired = ((target.countdownSeconds ?: 7200) - elapsedSeconds) <= 0 ||
                        target.validUntil.contains("expired", ignoreCase = true)
                    if (expired || target.claimedByUser) {
                        voucherOffer = target
                    } else {
                        scope.launch {
                            store.claimOfferInBackend(target.id)
                            voucherOffer = store.getOffer(target.id) ?: target
                        }
                    }
                }
            },
            onDismiss = { directionsTarget = null }
        )
    }
}

@Composable
private fun GpsFallbackBanner(
    message: String,
    isDark: Boolean,
    onRetryGps: () -> Unit,
    onPickArea: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
        ),
        border = BorderStroke(1.dp, EzeywayColors.BrandPurple.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LocationOff, contentDescription = null, tint = EzeywayColors.BrandPurple, modifier = Modifier.size(18.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    style = EzeywayTextStyles.CaptionMedium
                )
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp).clickable(onClick = onDismiss)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EzeywayColors.BrandPurple,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onRetryGps)
                ) {
                    Text("Enable GPS", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = EzeywayTextStyles.MicroBold)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onPickArea)
                ) {
                    Text("Pick Area", color = EzeywayColors.BrandPurple, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = EzeywayTextStyles.MicroBold)
                }
            }
        }
    }
}

@Composable
private fun EmptyCustomerFeedCard(isDark: Boolean, onReset: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) EzeywayColors.DarkCard else Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SearchOff,
                contentDescription = null,
                tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                modifier = Modifier.size(32.dp)
            )
            Text("No offers within this filter", style = EzeywayTextStyles.SubheadingBold)
            Text("Try expanding the radius or switching back to All.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = EzeywayTextStyles.Caption)
            Button(
                onClick = onReset,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White)
            ) {
                Text("Reset Filters", style = EzeywayTextStyles.DefaultBold)
            }
        }
    }
}
