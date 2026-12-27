@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceAndEta
import com.ezeyway.shared.location.calculateDistanceAwayLabel
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.formatHumanDistance
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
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
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    onOpenReel = { voucherOffer = it }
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
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EditorialOfferCard(
                                offer = offer,
                                market = market,
                                userLat = state.userLatitude,
                                userLng = state.userLongitude,
                                elapsedSeconds = elapsedSeconds,
                                isDark = isDark,
                                onToggleLike = { store.toggleLike(offer.id) },
                                onOpenComments = {
                                    commentDraft = ""
                                    commentOffer = offer
                                },
                                onToggleSave = { store.toggleSave(offer.id) },
                                onOpenDetails = { store.openOfferDetail(offer.id) },
                                onClaimGetQr = {
                                    store.claimOffer(offer.id)
                                    voucherOffer = store.getOffer(offer.id) ?: offer
                                }
                            )
                        }
                    }
                }
            }
        }

    if (voucherOffer != null) {
        val currentOffer = store.getOffer(voucherOffer!!.id) ?: voucherOffer!!
        val market = store.getMarket(currentOffer.marketId)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { voucherOffer = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EzeywayColors.BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Counter QR Voucher",
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = market?.name ?: "Local Store",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                        ) {
                            Text(
                                text = currentOffer.qrCode,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = currentOffer.qrCode,
                            tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            modifier = Modifier.size(120.dp)
                        )
                        Text(
                            text = currentOffer.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Show at counter to redeem ${currentOffer.priceCurrent ?: currentOffer.badgeLabel}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { voucherOffer = null }) {
                        Text(
                            text = "Done",
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            val id = currentOffer.id
                            voucherOffer = null
                            store.navigate(ScreenId.QR_REVIEW, offerId = id)
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EzeywayColors.BrandPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Scan & Review", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (commentOffer != null) {
        val freshOffer = store.getOffer(commentOffer!!.id) ?: commentOffer!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { commentOffer = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Offer Discussion (${freshOffer.comments.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (freshOffer.comments.isEmpty()) {
                    Text(
                        text = "No comments yet. Ask the store about batch freshness or pickup timing.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    freshOffer.comments.takeLast(4).forEach { c ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.author, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(c.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(c.text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        placeholder = { Text("Ask a question or leave a tip...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EzeywayColors.BrandPurple,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                store.addComment(freshOffer.id, commentDraft)
                                commentDraft = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Post", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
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
            onOpenOffer = { store.openOfferDetail(it) },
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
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
                    Text("Enable GPS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onPickArea)
                ) {
                    Text("Pick Area", color = EzeywayColors.BrandPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun DiscoverInteractiveMapSection(
    offers: List<Offer>,
    store: EzeywayStore,
    selectedPinMarketId: String?,
    isDark: Boolean,
    onSelectPin: (String?) -> Unit,
    onOpenDirections: (Market, Offer?) -> Unit,
    onClaimOffer: (Offer) -> Unit,
    onOpenOfferDetails: (String) -> Unit
) {
    val state = store.state
    val pinnedPairs = remember(offers) {
        offers.mapNotNull { offer ->
            val m = store.getMarket(offer.marketId)
            if (m?.latitude != null && m.longitude != null) m to offer else null
        }.distinctBy { it.first.id }
    }
    val activePair = pinnedPairs.firstOrNull { it.first.id == selectedPinMarketId } ?: pinnedPairs.firstOrNull()

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = EzeywayColors.DarkHeaderCard),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(250.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(EzeywayColors.DarkHeaderCard)) {
                val boxWidth = maxWidth
                val boxHeight = maxHeight

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val grid = Color.White.copy(alpha = 0.08f)
                    for (i in 1..6) {
                        val y = size.height * i / 7f
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.4f)
                    }
                    for (i in 1..6) {
                        val x = size.width * i / 7f
                        drawLine(grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.4f)
                    }
                    drawCircle(
                        color = EzeywayColors.BrandPurple.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                    drawCircle(
                        color = EzeywayColors.BrandPurple.copy(alpha = 0.55f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(EzeywayColors.OpenDotGreen)
                        .border(2.5.dp, Color.White, CircleShape)
                )

                pinnedPairs.take(8).forEach { (market, offer) ->
                    val sLat = market.latitude!!
                    val sLng = market.longitude!!
                    val normX = (0.5f + ((sLng - state.userLongitude) / 0.070).toFloat()).coerceIn(0.10f, 0.80f)
                    val normY = (0.5f - ((sLat - state.userLatitude) / 0.065).toFloat()).coerceIn(0.14f, 0.80f)
                    val selected = activePair?.first?.id == market.id

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) EzeywayColors.BrandPurple else Color.White,
                        border = BorderStroke(1.5.dp, if (selected) Color.White else EzeywayColors.BrandPurple),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .offset(x = boxWidth * normX - 40.dp, y = boxHeight * normY - 14.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPin(market.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (selected) Color.White else EzeywayColors.BrandPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = offer.badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) Color.White else EzeywayColors.OnSurfaceLight
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = "${pinnedPairs.size} stores within ${state.userRadiusKm} km",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (activePair != null) {
            val (market, offer) = activePair
            val awayLabel = calculateDistanceAwayLabel(state.userLatitude, state.userLongitude, market.latitude, market.longitude)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) EzeywayColors.DarkCard else Color.White),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable { onOpenOfferDetails(offer.id) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StorePhotoImage(
                            imageRef = market.logoUrl ?: market.coverImageUrl,
                            fallbackKey = market.photoKey,
                            contentDescription = market.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(market.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "$awayLabel · ${market.locality.ifBlank { market.neighborhood }}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenDirections(market, offer) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, tint = EzeywayColors.BrandPurple, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Directions", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EzeywayColors.BrandPurple)
                        }
                    }
                    Text(offer.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${offer.priceCurrent ?: offer.badgeLabel} · ${offer.qrCode}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = EzeywayColors.BrandPurple
                        )
                        Button(
                            onClick = { onClaimOffer(offer) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(if (offer.claimedByUser) "View QR" else "Claim QR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferStoryReels(
    offers: List<Offer>,
    store: EzeywayStore,
    radiusKm: Int,
    ordering: String,
    isMapView: Boolean,
    isDark: Boolean,
    onSelectRadius: (Int) -> Unit,
    onToggleOrdering: () -> Unit,
    onToggleMapView: (Boolean) -> Unit,
    onOpenReel: (Offer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Flash Reels (${offers.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // List / Map View Toggle Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    listOf(false to "List", true to "Map").forEach { (mapOpt, label) ->
                        val active = isMapView == mapOpt
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) EzeywayColors.BrandPurple else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleMapView(mapOpt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (mapOpt) Icons.Filled.Map else Icons.Filled.ViewAgenda,
                                    contentDescription = label,
                                    tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selectable Radius Filter Pills (1 km, 3 km, 5 km, 10 km) + Ordering Pill
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf(1, 3, 5, 10), key = { "rad-$it" }) { km ->
                val selected = radiusKm == km
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectRadius(km) }
                ) {
                    Text(
                        text = "Within $km km",
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleOrdering)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.SwapVert, contentDescription = null, tint = EzeywayColors.BrandPurple, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (ordering == "distance") "Nearest" else "Popular",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(offers, key = { "reel-${it.id}" }) { offer ->
                val market = store.getMarket(offer.marketId)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .width(74.dp)
                        .clickable { onOpenReel(offer) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(EzeywayColors.BrandPurple, EzeywayColors.Accent)))
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                    ) {
                        val logoRef = market?.logoUrl
                        if (!logoRef.isNullOrBlank()) {
                            StorePhotoImage(
                                imageRef = logoRef,
                                fallbackKey = offer.photoKey,
                                contentDescription = offer.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(EzeywayColors.BrandPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = market?.toVendorStore()?.initials() ?: "EZ",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EzeywayColors.Accent,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            Text(
                                text = offer.badgeLabel,
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = market?.name?.split(" ")?.firstOrNull() ?: "Store",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class CustomerCategoryChip(
    val category: MarketCategory?,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun CustomerCategoryChips(
    selectedCategory: MarketCategory?,
    isDark: Boolean,
    onSelectCategory: (MarketCategory?) -> Unit
) {
    val chips = remember {
        listOf(
            CustomerCategoryChip(null, "All", Icons.Filled.GridView),
            CustomerCategoryChip(MarketCategory.FOOD_BAKERY, "Food & Bakery", Icons.Filled.BakeryDining),
            CustomerCategoryChip(MarketCategory.TEA_COFFEE, "Tea & Coffee", Icons.Filled.EmojiFoodBeverage),
            CustomerCategoryChip(MarketCategory.GROCERIES, "Groceries", Icons.Filled.LocalGroceryStore),
            CustomerCategoryChip(MarketCategory.FASHION, "Fashion", Icons.Filled.Checkroom),
            CustomerCategoryChip(MarketCategory.SERVICES, "Services", Icons.Filled.Build)
        )
    }

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(chips, key = { it.label }) { item ->
            val selected = selectedCategory == item.category
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    selected && !isDark -> EzeywayColors.ChipSelectedTint
                    selected && isDark -> EzeywayColors.DarkSecondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectCategory(item.category) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) {
                            if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialOfferCard(
    offer: Offer,
    market: Market?,
    userLat: Double,
    userLng: Double,
    elapsedSeconds: Int,
    isDark: Boolean,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenDetails: () -> Unit,
    onClaimGetQr: () -> Unit
) {
    val cardBg = if (isDark) EzeywayColors.DarkCard else Color.White
    val remaining = ((offer.countdownSeconds ?: 7200) - elapsedSeconds).coerceAtLeast(60)
    val hrs = remaining / 3600
    val mins = (remaining % 3600) / 60
    val secs = remaining % 60
    val countdownLabel = "Ends in ${hrs.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val logoRef = market?.logoUrl
                    if (!logoRef.isNullOrBlank()) {
                        StorePhotoImage(
                            imageRef = logoRef,
                            fallbackKey = market?.photoKey ?: "avatar_bakery",
                            contentDescription = market?.name ?: "Store",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EzeywayColors.BrandPurple),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = market?.toVendorStore()?.initials() ?: "EZ",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = market?.name ?: "Local Store",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (market?.verified != false) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = calculateDistanceAndEta(userLat, userLng, market?.latitude, market?.longitude),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Icon(
                        imageVector = if (offer.savedByUser) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Save offer",
                        tint = if (offer.savedByUser) {
                            if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .padding(horizontal = 14.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                StorePhotoImage(
                    imageRef = offer.imageUrl ?: market?.coverImageUrl,
                    fallbackKey = offer.photoKey,
                    contentDescription = offer.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.50f)
                                )
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EzeywayColors.Accent,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = offer.badgeLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EzeywayColors.DarkHeaderCard.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = offer.qrCode,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC161426),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = countdownLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = offer.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = offer.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (offer.reviewCount == 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                        ) {
                            Text(
                                text = "New Offer",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "★ ${offer.rating} (${offer.reviewCount})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (offer.priceOriginal != null) {
                        Text(
                            text = offer.priceOriginal!!,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Text(
                        text = offer.priceCurrent ?: offer.badgeLabel,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onToggleLike)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (offer.likedByUser) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (offer.likedByUser) EzeywayColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${offer.likes}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenComments)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "${offer.comments.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onClaimGetQr,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (offer.claimedByUser) EzeywayColors.OpenPillBg else EzeywayColors.BrandPurple,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        if (offer.claimedByUser) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(EzeywayColors.OpenDotGreen)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("View QR Pass", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        } else {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Claim Offer / Get QR", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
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
            Text("No offers within this filter", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Try expanding the radius or switching back to All.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onReset,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White)
            ) {
                Text("Reset Filters", fontWeight = FontWeight.Bold)
            }
        }
    }
}
