package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.Offer
import com.ezeyway.shared.model.OfferStatus
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayTextStyles
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter
import com.ezeyway.vendor.ui.components.QuickFlashOfferComposerDialog
import com.ezeyway.vendor.ui.components.VendorShell

@Composable
fun VendorDashboardScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val state = store.state
    val biz = state.businessSettings
    val activeOffers = state.offers.count { it.status == OfferStatus.LIVE }
    val qrClaimsToday = state.offers.sumOf { it.claimedCount }
    val storeViews = state.offers.sumOf { it.viewsCount }
    var showQuickComposer by remember { mutableStateOf(false) }

    VendorShell(store = store, activeTab = ScreenId.BIZ_INSIGHTS, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Store Identity Banner Card (#161426, 20.dp radius, 16.dp padding)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VendorColors.DarkHeaderCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VendorColors.BrandPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                val logoRef = state.vendorStore.logoUrl
                                if (!logoRef.isNullOrBlank()) {
                                    StorePhotoImage(
                                        imageRef = logoRef,
                                        fallbackKey = "avatar_bakery",
                                        contentDescription = biz.businessName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = biz.logoCode,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = state.vendorStore.storeName.ifBlank { biz.businessName },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.vendorStore.district.ifBlank { biz.district }} · ${state.vendorStore.category.ifBlank { biz.category.label }}",
                                    color = Color(0xFFB3AEC4),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (biz.storeOpen) VendorColors.OpenPillBg else Color(0xFF451A03),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { store.toggleStoreOpen() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (biz.storeOpen) VendorColors.OpenDotGreen else Color(0xFFFBBF24))
                                )
                                Text(
                                    text = if (biz.storeOpen) "Open" else "Paused",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Today's Snapshot Section (16.sp bold + 3 equal-width cards, 10.dp gap)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Today's Snapshot",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SnapshotMetricCard("Active Offers", "$activeOffers", Modifier.weight(1f))
                        SnapshotMetricCard("QR Claims Today", "$qrClaimsToday", Modifier.weight(1f))
                        SnapshotMetricCard("Store Views", "$storeViews", Modifier.weight(1f))
                    }
                }
            }

            // 3. Primary Action Buttons Stack (52.dp stadium pills)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showQuickComposer = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VendorColors.BrandPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "+ Create New Flash Offer",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenScanner,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = VendorColors.BrandPurple
                        ),
                        border = BorderStroke(1.5.dp, VendorColors.BrandPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = VendorColors.BrandPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Scan Customer QR",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VendorColors.BrandPurple
                        )
                    }
                }
            }

            // 4. Live & Paused Offers Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live & Paused Offers",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View All (${state.offers.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VendorColors.BrandPurple,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { store.navigate(ScreenId.BIZ_OFFERS) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "Reviews (${state.reviews.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VendorColors.BrandPurple,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { store.navigate(ScreenId.BIZ_REVIEWS) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            items(state.offers, key = { "dash-${it.id}" }) { offer ->
                DashboardOfferRowCard(
                    offer = offer,
                    onToggle = { store.toggleOfferStatus(offer.id) },
                    onOpenPoster = { store.navigate(ScreenId.BIZ_QR_POSTER, offerId = offer.id) }
                )
            }
        }
    }

    if (showQuickComposer) {
        QuickFlashOfferComposerDialog(store = store, onDismiss = { showQuickComposer = false })
    }
}

@Composable
private fun SnapshotMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = EzeywayTextStyles.MetricNumber,
                color = VendorColors.BrandPurple
            )
        }
    }
}

@Composable
private fun DashboardOfferRowCard(
    offer: Offer,
    onToggle: () -> Unit,
    onOpenPoster: () -> Unit
) {
    val isLive = offer.status == OfferStatus.LIVE
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPoster)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StorePhotoImage(
                imageRef = offer.imageUrl,
                fallbackKey = offer.photoKey,
                contentDescription = offer.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = offer.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${offer.qrCode} · ${offer.badgeLabel} · ${offer.claimedCount} claims",
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = isLive,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = VendorColors.BrandPurple,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }
    }
}
