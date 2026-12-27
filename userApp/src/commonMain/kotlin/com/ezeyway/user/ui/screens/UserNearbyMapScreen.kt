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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Verified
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
import com.ezeyway.shared.location.calculateDistanceAndEta
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.model.Market
import com.ezeyway.shared.model.Offer
import com.ezeyway.shared.model.ScreenId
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby Map · ${state.userAreaLabel}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${openLiveStores.size} open stores within ${state.userRadiusKm} km",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EzeywayColors.BrandPurple,
                        modifier = Modifier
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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (updatingGps) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Use My GPS",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "Use My GPS",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EzeywayColors.DarkHeaderCard),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(204.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(EzeywayColors.DarkHeaderCard)
                    ) {
                        val boxWidth = maxWidth
                        val boxHeight = maxHeight

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val gridColor = Color.White.copy(alpha = 0.08f)
                            for (i in 1..5) {
                                val y = size.height * i / 6f
                                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                            }
                            for (i in 1..5) {
                                val x = size.width * i / 6f
                                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                            }
                        }

                        // Customer Center GPS Marker
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(EzeywayColors.OpenDotGreen)
                                .border(2.5.dp, Color.White, CircleShape)
                        )

                        // Plot each live open store using relative lat/lng coordinates
                        openLiveStores.take(6).forEach { market ->
                            val sLat = market.latitude ?: return@forEach
                            val sLng = market.longitude ?: return@forEach
                            val normX = (0.5f + ((sLng - state.userLongitude) / 0.065).toFloat()).coerceIn(0.10f, 0.80f)
                            val normY = (0.5f - ((sLat - state.userLatitude) / 0.060).toFloat()).coerceIn(0.12f, 0.82f)
                            val active = selectedMarketId == market.id

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) EzeywayColors.BrandPurple else Color.White,
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = if (active) Color.White else EzeywayColors.BrandPurple.copy(alpha = 0.45f)
                                ),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .offset(x = boxWidth * normX - 36.dp, y = boxHeight * normY - 14.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedMarketId = if (active) null else market.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = if (active) Color.White else EzeywayColors.BrandPurple,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = market.name.split(" ").first(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else EzeywayColors.OnSurfaceLight
                                    )
                                }
                            }
                        }
                    }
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
                val distEtaLabel = calculateDistanceAndEta(state.userLatitude, state.userLongitude, market.latitude, market.longitude)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (matchingOffer != null) store.openOfferDetail(matchingOffer.id)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val logoRef = market.logoUrl ?: market.coverImageUrl
                        if (!logoRef.isNullOrBlank()) {
                            StorePhotoImage(
                                imageRef = logoRef,
                                fallbackKey = market.photoKey,
                                contentDescription = market.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EzeywayColors.BrandPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = market.toVendorStore().initials(),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = market.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (market.verified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${market.category.label} · ${market.locality.ifBlank { market.neighborhood }}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$distEtaLabel · ★ ${market.rating}",
                                fontSize = 11.sp,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        IconButton(onClick = { directionsTarget = market to matchingOffer }) {
                            Icon(
                                imageVector = Icons.Filled.Directions,
                                contentDescription = "Directions",
                                tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                            )
                        }

                        if (matchingOffer != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                            ) {
                                Text(
                                    text = matchingOffer.badgeLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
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
            onOpenOffer = { store.openOfferDetail(it) },
            onDismiss = { directionsTarget = null }
        )
    }
}
