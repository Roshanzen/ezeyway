package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.formatHumanDistance
import com.ezeyway.shared.model.Market
import com.ezeyway.shared.model.Offer
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.user.ui.components.DirectionsSheet
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.launch

@Composable
fun UserNearbyMapScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    val isDark = state.darkMode
    val scope = rememberCoroutineScope()
    val locationProvider = rememberLocationProvider()
    var selectedMarketId by remember { mutableStateOf<String?>(null) }
    var updatingGps by remember { mutableStateOf(false) }
    var directionsTarget by remember { mutableStateOf<Pair<Market, Offer?>?>(null) }

    val openLiveStores = remember(state.markets, state.userLatitude, state.userLongitude, state.userRadiusKm) {
        state.markets
            .filter {
                it.isOpen && it.latitude != null && it.longitude != null &&
                    calculateDistanceKm(state.userLatitude, state.userLongitude, it.latitude!!, it.longitude!!) <= state.userRadiusKm.toDouble()
            }
            .sortedBy { calculateDistanceKm(state.userLatitude, state.userLongitude, it.latitude!!, it.longitude!!) }
    }

    UserShell(store = store, activeTab = ScreenId.USER_MARKETS, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby Map · ${state.userAreaLabel}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${openLiveStores.size} open stores within ${state.userRadiusKm} km",
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EzeywayColors.BrandPurple,
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (!updatingGps) {
                                    updatingGps = true
                                    scope.launch {
                                        val res = locationProvider.fetchCurrentLocation()
                                        updatingGps = false
                                        res.onSuccess { geo ->
                                            store.updateUserCoordinates(geo.latitude, geo.longitude, geo.locality, geo.district)
                                        }.onFailure { err ->
                                            store.showToast(err.message ?: "Unable to fetch GPS")
                                        }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (updatingGps) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Use My GPS",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "GPS",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            item {
                val selectedMarket = openLiveStores.firstOrNull { it.id == selectedMarketId }
                val mapCenterLat = selectedMarket?.latitude ?: state.userLatitude
                val mapCenterLng = selectedMarket?.longitude ?: state.userLongitude
                val mapPins = remember(openLiveStores, selectedMarketId, state.offers) {
                    openLiveStores.mapNotNull { market ->
                        val sLat = market.latitude ?: return@mapNotNull null
                        val sLng = market.longitude ?: return@mapNotNull null
                        val firstOffer = state.offers.firstOrNull { it.marketId == market.id }
                        NativeMapPin(
                            id = market.id,
                            latitude = sLat,
                            longitude = sLng,
                            title = market.name,
                            badgeLabel = firstOffer?.badgeLabel,
                            selected = selectedMarketId == market.id
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(232.dp)
                ) {
                    RealStreetMapView(
                        centerLat = mapCenterLat,
                        centerLng = mapCenterLng,
                        zoom = 15,
                        pins = mapPins,
                        userLat = state.userLatitude,
                        userLng = state.userLongitude,
                        radiusMeters = state.userRadiusKm * 1000.0,
                        onMarkerClicked = { clickedId ->
                            selectedMarketId = if (selectedMarketId == clickedId) null else clickedId
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (selectedMarketId != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filtered store pin",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Show All Stores",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            modifier = Modifier.clickable { selectedMarketId = null }
                        )
                    }
                }
            }

            val q = store.userSearchQuery.trim().lowercase()
            val baseMarkets = if (selectedMarketId == null) openLiveStores else openLiveStores.filter { it.id == selectedMarketId }
            val visibleMarkets = if (q.isEmpty()) baseMarkets else baseMarkets.filter { m ->
                m.name.lowercase().contains(q) ||
                    m.category.label.lowercase().contains(q) ||
                    m.locality.lowercase().contains(q) ||
                    m.neighborhood.lowercase().contains(q) ||
                    m.highlightDeal.lowercase().contains(q)
            }

            items(visibleMarkets, key = { it.id }) { market ->
                val matchingOffer = state.offers.firstOrNull { it.marketId == market.id }
                val distKm = if (market.latitude != null && market.longitude != null) {
                    calculateDistanceKm(state.userLatitude, state.userLongitude, market.latitude!!, market.longitude!!)
                } else {
                    0.05
                }
                val distText = formatHumanDistance(distKm)
                val walkMin = calculateEtaMinutes(distKm)
                val statusLabel = if (market.isOpen) "Open" else "Paused"
                val accentBlue = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                val isFav = store.isFavouriteStore(market.id)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) EzeywayColors.DarkCard else Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (matchingOffer != null) store.openOfferDetail(matchingOffer.id)
                        }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top Row: 48dp Store Avatar + Name/Verified/Category·Locality + Offer Discount Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val logoRef = market.logoUrl ?: market.coverImageUrl ?: matchingOffer?.imageUrl
                            if (!logoRef.isNullOrBlank()) {
                                StorePhotoImage(
                                    imageRef = logoRef,
                                    fallbackKey = market.photoKey,
                                    contentDescription = market.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EzeywayColors.BrandPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = market.toVendorStore().initials(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = market.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (market.verified) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified store",
                                            tint = accentBlue,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${market.category.label} · ${market.locality.ifBlank { market.neighborhood }}",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val badgeText = matchingOffer?.badgeLabel ?: market.highlightDeal.ifBlank { null }
                            if (badgeText != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // Bottom Row: Distance · Walk ETA · Open + Heart / Share / Directions icons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$distText · $walkMin min walk · $statusLabel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { store.toggleFavouriteStore(market.id, market.name) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = if (isFav) "Remove ${market.name} from favourites" else "Add ${market.name} to favourites",
                                        tint = if (isFav) EzeywayColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            store.shareOfferOnWhatsApp(
                                                shopName = market.name,
                                                offerTitle = matchingOffer?.title ?: market.highlightDeal.ifBlank { "Flash Deals" },
                                                discountLabel = matchingOffer?.badgeLabel ?: "Special Offer",
                                                expiresLabel = matchingOffer?.validUntil ?: "Today",
                                                area = market.locality.ifBlank { market.district }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Share ${market.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { directionsTarget = market to matchingOffer },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Directions,
                                        contentDescription = "Get directions to ${market.name}",
                                        tint = accentBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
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
            hasUserLocation = !state.isUsingFallbackGps && !(state.userLatitude == 0.0 && state.userLongitude == 0.0),
            onOpenOffer = { store.openOfferDetail(it) },
            onDismiss = { directionsTarget = null }
        )
    }
}
