package com.ezeyway.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.app.model.*
import com.ezeyway.app.state.EzeywayStore
import com.ezeyway.app.ui.components.EzeywayContextualHeader
import com.ezeyway.app.ui.components.EzeywayShell

@Composable
fun BusinessMarketsScreen(store: EzeywayStore) {
    val myMarkets = store.state.markets.filter { it.ownedByBusiness }
    EzeywayShell(store = store, activeTab = ScreenId.BIZ_MARKETS, onOpenScanner = {}) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Your Markets", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("${myMarkets.size} active storefronts", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { store.navigate(ScreenId.LIST_NEW_MARKET, editingMarketId = null) }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("List Market")
                    }
                }
            }

            items(myMarkets, key = { it.id }) { market ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(market.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(market.code, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${market.category.label} · ${market.address}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { store.navigate(ScreenId.LIST_NEW_MARKET, editingMarketId = market.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit")
                            }
                            Button(
                                onClick = { store.navigate(ScreenId.BIZ_STUDIO, marketId = market.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("New Offer")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessOfferStudioScreen(store: EzeywayStore) {
    val myMarkets = store.state.markets.filter { it.ownedByBusiness }
    var selectedMarketId by remember { mutableStateOf(myMarkets.firstOrNull()?.id ?: store.state.markets.first().id) }
    var template by remember { mutableStateOf(store.state.studioTemplate) }
    var title by remember { mutableStateOf("Afternoon Espresso & Tart") }
    var badge by remember { mutableStateOf("25% OFF") }
    var description by remember { mutableStateOf("Pair any artisan coffee with a seasonal fruit tart. Scan counter QR at pickup.") }

    EzeywayShell(store = store, activeTab = ScreenId.BIZ_STUDIO, onOpenScanner = {}) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Offer Studio", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Choose a template and publish a live QR offer.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OfferTemplate.entries.forEach { t ->
                    FilterChip(
                        selected = template == t,
                        onClick = { template = t },
                        label = { Text(t.label, fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Offer title") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = badge,
                onValueChange = { badge = it },
                label = { Text("Badge label") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Offer description") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        store.publishOffer(selectedMarketId, template, title, badge, description)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Publish Live Offer & Generate QR")
            }
        }
    }
}

@Composable
fun BusinessOffersScreen(store: EzeywayStore) {
    val offers = store.state.offers
    EzeywayShell(store = store, activeTab = ScreenId.BIZ_OFFERS, onOpenScanner = {}) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Manage Offers (${offers.size})", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            items(offers, key = { it.id }) { offer ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(offer.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text(offer.status.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Text("${offer.qrCode} · ${offer.claimedCount} claimed · ${offer.scansToday} scans today", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { store.toggleOfferStatus(offer.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (offer.status == OfferStatus.LIVE) "Pause" else "Re-open")
                            }
                            Button(
                                onClick = { store.navigate(ScreenId.BIZ_QR_POSTER, offerId = offer.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR Poster")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessInsightsScreen(store: EzeywayStore) {
    val state = store.state
    val totalScans = state.offers.sumOf { it.scansToday }
    val totalClaimed = state.offers.sumOf { it.claimedCount }

    EzeywayShell(store = store, activeTab = ScreenId.BIZ_INSIGHTS, onOpenScanner = {}) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Business Insights", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("QR Scans Today", "$totalScans", Modifier.weight(1f))
                MetricBox("Total Claims", "$totalClaimed", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Verified Reviews", "${state.reviews.size}", Modifier.weight(1f))
                MetricBox("Active Markets", "${state.markets.count { it.ownedByBusiness }}", Modifier.weight(1f))
            }

            Button(
                onClick = { store.navigate(ScreenId.BIZ_REVIEWS) },
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Open QR Reviews Inbox (${state.reviews.size})")
            }
            OutlinedButton(
                onClick = { store.navigate(ScreenId.BIZ_PROFILE) },
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Business Profile & Staff")
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun BusinessProfileScreen(store: EzeywayStore) {
    val biz = store.state.businessSettings
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Business Profile", onBack = { store.goBack() })
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(biz.businessName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(biz.handle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Require QR scan for reviews")
                Switch(
                    checked = biz.requireQrForReview,
                    onCheckedChange = { store.updateBusinessSettings(it, biz.instantReviewAlerts) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Instant review alerts")
                Switch(
                    checked = biz.instantReviewAlerts,
                    onCheckedChange = { store.updateBusinessSettings(biz.requireQrForReview, it) }
                )
            }
            Text("Staff Members", fontWeight = FontWeight.Bold)
            biz.staff.forEach { member ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(member.name, fontWeight = FontWeight.SemiBold)
                            Text(member.role, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (member.active) "Active" else "Inactive", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            OutlinedButton(onClick = { store.signOut() }, modifier = Modifier.fillMaxWidth()) {
                Text("Sign Out")
            }
        }
    }
}

@Composable
fun BusinessQrPosterScreen(store: EzeywayStore) {
    val offer = store.getOffer(store.state.selectedOfferId) ?: store.state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Counter QR Poster", onBack = { store.goBack() }, rightBadge = offer.qrCode)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(market?.name ?: "Market", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(offer.title, fontSize = 15.sp)
                    Icon(Icons.Filled.QrCode2, contentDescription = offer.qrCode, modifier = Modifier.size(140.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(offer.qrCode, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Scan at counter to claim & review", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun BusinessReviewsScreen(store: EzeywayStore) {
    val reviews = store.state.reviews
    var replyingId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "QR Reviews Inbox", onBack = { store.goBack() }, rightBadge = "${reviews.size} verified")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reviews, key = { it.id }) { rev ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rev.authorName} · ★ ${rev.rating}", fontWeight = FontWeight.Bold)
                            Text(rev.qrCode, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(rev.text, fontSize = 13.sp)
                        if (rev.businessReply != null) {
                            Text("Owner reply: ${rev.businessReply}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        } else if (replyingId == rev.id) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, modifier = Modifier.weight(1f), singleLine = true)
                                Button(onClick = {
                                    store.replyToReview(rev.id, replyText)
                                    replyText = ""
                                    replyingId = null
                                }) { Text("Send") }
                            }
                        } else {
                            Text(
                                "Reply",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { replyingId = rev.id }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListNewMarketScreen(store: EzeywayStore) {
    val existing = store.state.editingMarketId?.let { store.getMarket(it) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: MarketCategory.BAKERY_CAFE) }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var opens by remember { mutableStateOf(existing?.opens ?: "8:00 AM") }
    var closes by remember { mutableStateOf(existing?.closes ?: "6:00 PM") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = if (existing != null) "Edit Market" else "List New Market",
            onBack = { store.goBack() },
            rightBadge = existing?.code ?: "STORE #NEW"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Market name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MarketCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label, fontSize = 11.sp) })
                }
            }
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Street address") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = opens, onValueChange = { opens = it }, label = { Text("Opens") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = closes, onValueChange = { closes = it }, label = { Text("Closes") }, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    if (name.isNotBlank() && address.isNotBlank()) {
                        store.saveMarket(name, category, address, opens, closes)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (existing != null) "Save Changes" else "Publish Market")
            }
        }
    }
}
