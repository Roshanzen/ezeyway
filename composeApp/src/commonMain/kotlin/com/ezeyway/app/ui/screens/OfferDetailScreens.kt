package com.ezeyway.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.app.model.ScreenId
import com.ezeyway.app.state.EzeywayStore
import com.ezeyway.app.theme.EzeywayColors
import com.ezeyway.app.ui.components.EzeywayContextualHeader

@Composable
fun FlashDealScreen(store: EzeywayStore) {
    val state = store.state
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Flash Deal", onBack = { store.goBack() }, rightBadge = offer.badgeLabel)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(market?.name ?: "Market", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(offer.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(offer.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(offer.priceCurrent ?: "$11.20", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EzeywayColors.Accent)
                        Text(offer.priceOriginal ?: "$16.00", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Stock left: ${offer.stockRemaining ?: 7} of ${offer.stockTotal ?: 25}", fontSize = 12.sp)
                    Text("Counter Code: ${offer.qrCode}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
            Button(
                onClick = { store.claimOffer(offer.id) },
                enabled = !offer.claimedByUser,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (offer.claimedByUser) "Pass Claimed (${offer.qrCode})" else "Claim Flash Deal Pass")
            }
            OutlinedButton(
                onClick = { store.navigate(ScreenId.QR_REVIEW, offerId = offer.id) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Scan Counter QR & Review")
            }
        }
    }
}

@Composable
fun BundleOfferScreen(store: EzeywayStore) {
    val state = store.state
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "2-for-1 Bundle", onBack = { store.goBack() }, rightBadge = offer.savingsLabel ?: "2-for-1")
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(market?.name ?: "Market", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(offer.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(offer.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    offer.bundleItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(item.title, fontWeight = FontWeight.SemiBold)
                                Text(item.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                item.priceLabel,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { store.claimOffer(offer.id) },
                enabled = !offer.claimedByUser,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (offer.claimedByUser) "Bundle Claimed" else "Claim 2-for-1 Bundle")
            }
        }
    }
}

@Composable
fun GrandOpeningScreen(store: EzeywayStore) {
    val state = store.state
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Grand Opening", onBack = { store.goBack() }, rightBadge = offer.badgeLabel)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(market?.name ?: "Market", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(offer.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(offer.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Valid: ${offer.validDates ?: "Limited Time"} · ${offer.storeHours ?: "Store Hours"}", fontSize = 12.sp)
                    Text(offer.qrCode, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
            Button(
                onClick = { store.claimOffer(offer.id) },
                enabled = !offer.claimedByUser,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (offer.claimedByUser) "Welcome Pass Claimed" else "Claim Welcome Offer")
            }
        }
    }
}

@Composable
fun LoyaltyStampScreen(store: EzeywayStore) {
    val card = store.state.loyaltyCard
    val market = store.getMarket(card.marketId)
    val remaining = (card.goal - card.stamps).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = "Loyalty Stamp",
            onBack = { store.goBack() },
            rightBadge = "${card.stamps}/${card.goal}"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(market?.name ?: "Roast & Crumb Bakery", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Reward: ${card.rewardTitle} · ${card.cardCode}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..card.goal).forEach { idx ->
                            val filled = idx <= card.stamps
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (idx == card.goal) Icons.Filled.Redeem else Icons.Filled.Check,
                                    contentDescription = "Stamp $idx",
                                    tint = if (filled) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Text(
                        text = if (remaining == 0) "Reward unlocked! Show counter QR to redeem." else "$remaining more QR scan away from ${card.rewardTitle}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Button(
                onClick = { store.addStamp() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Simulate Counter QR Scan (+1 Stamp)")
            }

            Text("Recent Stamp Activity", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            card.logs.forEach { log ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(log.offerTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${log.dateLabel} · ${log.qrCode}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(log.deltaLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
