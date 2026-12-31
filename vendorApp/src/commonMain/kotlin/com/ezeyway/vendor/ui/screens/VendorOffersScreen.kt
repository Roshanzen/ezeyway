package com.ezeyway.vendor.ui.screens

import com.ezeyway.shared.theme.EzeywayTextStyles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCode2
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
import com.ezeyway.shared.model.OfferStatus
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter
import com.ezeyway.vendor.ui.components.QuickFlashOfferComposerDialog
import com.ezeyway.vendor.ui.components.VendorShell

@Composable
fun VendorOffersScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val allOffers = store.state.offers
    var filterLiveOnly by remember { mutableStateOf<Boolean?>(null) }
    var showQuickComposer by remember { mutableStateOf(false) }

    val offers = allOffers.filter { offer ->
        when (filterLiveOnly) {
            true -> offer.status == OfferStatus.LIVE
            false -> offer.status != OfferStatus.LIVE
            null -> true
        }
    }

    VendorShell(store = store, activeTab = ScreenId.BIZ_OFFERS, onOpenScanner = onOpenScanner) { padding ->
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            null to "All (${allOffers.size})",
                            true to "Active (${allOffers.count { it.status == OfferStatus.LIVE }})",
                            false to "Paused (${allOffers.count { it.status != OfferStatus.LIVE }})"
                        ).forEach { (value, label) ->
                            val selected = filterLiveOnly == value
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) VendorColors.ChipSelectedTint else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { filterLiveOnly = value }
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = EzeywayTextStyles.ChipLabel
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { showQuickComposer = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", maxLines = 1, softWrap = false, style = EzeywayTextStyles.ChipLabel)
                    }
                }
            }
            items(offers, key = { it.id }) { offer ->
                val isLive = offer.status == OfferStatus.LIVE
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            StorePhotoImage(
                                imageRef = offer.imageUrl,
                                fallbackKey = offer.photoKey,
                                contentDescription = offer.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(offer.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = EzeywayTextStyles.CardTitle)
                                Text("${offer.qrCode} · ${offer.viewsCount} views · ${offer.claimedCount} claims", color = MaterialTheme.colorScheme.onSurfaceVariant, style = EzeywayTextStyles.CardSubtitle)
                            }
                            Switch(
                                checked = isLive,
                                onCheckedChange = { store.toggleOfferStatus(offer.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = VendorColors.BrandPurple
                                )
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { store.toggleOfferStatus(offer.id) },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, VendorColors.BrandPurple),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isLive) "Pause" else "Resume", color = VendorColors.BrandPurple, style = EzeywayTextStyles.ButtonLabel)
                            }
                            Button(
                                onClick = { store.navigate(ScreenId.BIZ_QR_POSTER, offerId = offer.id) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR Standee", style = EzeywayTextStyles.ButtonLabel)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickComposer) {
        QuickFlashOfferComposerDialog(store = store, onDismiss = { showQuickComposer = false })
    }
}
