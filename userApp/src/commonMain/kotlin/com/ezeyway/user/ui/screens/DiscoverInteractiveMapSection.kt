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
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.openGoogleMapsDirections
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayQrCodeView
import com.ezeyway.user.ui.components.DirectionsSheet
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun DiscoverInteractiveMapSection(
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
        val focusMarket = if (selectedPinMarketId != null) activePair?.first else null
        val mapCenterLat = focusMarket?.latitude ?: state.userLatitude
        val mapCenterLng = focusMarket?.longitude ?: state.userLongitude
        val mapPins = remember(pinnedPairs, activePair) {
            pinnedPairs.map { (market, offer) ->
                NativeMapPin(
                    id = market.id,
                    latitude = market.latitude!!,
                    longitude = market.longitude!!,
                    title = market.name,
                    badgeLabel = offer.badgeLabel,
                    selected = activePair?.first?.id == market.id
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(265.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                RealStreetMapView(
                    centerLat = mapCenterLat,
                    centerLng = mapCenterLng,
                    zoom = 15,
                    pins = mapPins,
                    userLat = state.userLatitude,
                    userLng = state.userLongitude,
                    radiusMeters = state.userRadiusKm * 1000.0,
                    onMarkerClicked = { onSelectPin(it) },
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.68f),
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
                            Text(market.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
                            Text(
                                text = "$awayLabel · ${market.locality.ifBlank { market.neighborhood }}",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val sLat = market.latitude
                                val sLng = market.longitude
                                if (sLat != null && sLng != null) {
                                    openGoogleMapsDirections(sLat, sLng)
                                } else {
                                    onOpenDirections(market, offer)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, tint = EzeywayColors.BrandPurple, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Get Directions", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = EzeywayColors.BrandPurple, maxLines = 1, softWrap = false)
                        }
                    }
                    Text(offer.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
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
                            Text(if (offer.claimedByUser) "View QR" else "Claim QR", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
