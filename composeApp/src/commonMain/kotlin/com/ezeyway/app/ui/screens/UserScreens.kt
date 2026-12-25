package com.ezeyway.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.ezeyway.app.model.*
import com.ezeyway.app.state.EzeywayStore
import com.ezeyway.app.theme.EzeywayColors
import com.ezeyway.app.ui.components.EzeywayContextualHeader
import com.ezeyway.app.ui.components.EzeywayShell

@Composable
fun UserOfferFeedScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    var selectedCategory by remember { mutableStateOf<MarketCategory?>(null) }
    var commentOfferId by remember { mutableStateOf<String?>(null) }
    var commentDraft by remember { mutableStateOf("") }

    val liveOffers = state.offers.filter { offer ->
        offer.status == OfferStatus.LIVE && (selectedCategory == null || store.getMarket(offer.marketId)?.category == selectedCategory)
    }

    EzeywayShell(store = store, activeTab = ScreenId.USER_FEED, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Downtown Market District", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "${state.markets.size} live markets · ${liveOffers.size} active offers",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All Markets") }
                            )
                            MarketCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                    }
                }
            }

            items(liveOffers, key = { it.id }) { offer ->
                val market = store.getMarket(offer.marketId)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth().clickable { store.openOfferDetail(offer.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(market?.name ?: "Local Market", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(offer.scheduleLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = if (offer.template == OfferTemplate.FLASH) EzeywayColors.Accent else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = offer.badgeLabel,
                                    color = if (offer.template == OfferTemplate.FLASH) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(offer.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(offer.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "★ ${offer.rating} (${offer.reviewCount} QR reviews)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                offer.qrCode,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    modifier = Modifier.clickable { store.toggleLike(offer.id) },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (offer.likedByUser) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (offer.likedByUser) EzeywayColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("${offer.likes}", fontSize = 12.sp)
                                }

                                Row(
                                    modifier = Modifier.clickable {
                                        commentOfferId = if (commentOfferId == offer.id) null else offer.id
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Comments", modifier = Modifier.size(18.dp))
                                    Text("${offer.comments.size}", fontSize = 12.sp)
                                }

                                Icon(
                                    imageVector = if (offer.savedByUser) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Save",
                                    tint = if (offer.savedByUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp).clickable { store.toggleSave(offer.id) }
                                )
                            }

                            Button(
                                onClick = { store.navigate(ScreenId.QR_REVIEW, offerId = offer.id) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Review via QR", fontSize = 12.sp)
                            }
                        }

                        if (commentOfferId == offer.id) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                offer.comments.forEach { c ->
                                    Text("${c.author}: ${c.text}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = commentDraft,
                                        onValueChange = { commentDraft = it },
                                        placeholder = { Text("Add a quick note...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        store.addComment(offer.id, commentDraft)
                                        commentDraft = ""
                                    }) {
                                        Text("Post")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserMarketsScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    EzeywayShell(store = store, activeTab = ScreenId.USER_MARKETS, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Neighborhood Markets", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("${state.markets.size} verified storefronts in Downtown Market District", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(state.markets, key = { it.id }) { market ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(market.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(market.badge, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("${market.category.label} · ${market.address}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Open ${market.opens} – ${market.closes} · ★ ${market.rating} (${market.reviewCount})", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun UserProfileScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    val savedOffers = state.offers.filter { it.savedByUser }

    EzeywayShell(store = store, activeTab = ScreenId.USER_PROFILE, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.user.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("${state.user.handle} · ${state.user.district}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.user.countryCode} ${state.user.phone}", fontSize = 12.sp)

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dark mode", fontWeight = FontWeight.Medium)
                            Switch(checked = state.darkMode, onCheckedChange = { store.toggleDarkMode() })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { store.navigate(ScreenId.OFFER_LOYALTY) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Loyalty (${state.loyaltyCard.stamps}/${state.loyaltyCard.goal})")
                            }
                            OutlinedButton(
                                onClick = { store.signOut() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            item {
                Text("Saved Offers (${savedOffers.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            items(savedOffers, key = { it.id }) { offer ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth().clickable { store.openOfferDetail(offer.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(offer.title, fontWeight = FontWeight.SemiBold)
                            Text(offer.qrCode, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(offer.badgeLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun QrOfferReviewScreen(store: EzeywayStore) {
    val state = store.state
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)
    var rating by remember { mutableStateOf(5) }
    var reviewText by remember { mutableStateOf("") }
    val allTags = listOf("Fresh & Warm", "Fast Pickup", "Great Value", "Friendly Staff")
    var selectedTags by remember { mutableStateOf(setOf("Fresh & Warm")) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = "QR Offer Review",
            onBack = { store.goBack() },
            rightBadge = "Verified QR"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(market?.name ?: "Market", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(offer.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(offer.qrCode, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }

            Text("Tap to rate", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { star ->
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "$star stars",
                        tint = if (star <= rating) EzeywayColors.Warning else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(34.dp).clickable { rating = star }
                    )
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                allTags.forEach { tag ->
                    val active = selectedTags.contains(tag)
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedTags = if (active) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }

            OutlinedTextField(
                value = reviewText,
                onValueChange = { reviewText = it },
                label = { Text("Share your pickup experience") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { store.submitReview(offer.id, rating, selectedTags.toList(), reviewText) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Submit Verified QR Review")
            }
        }
    }
}
