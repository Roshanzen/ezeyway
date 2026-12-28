package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter

@Composable
fun UserBundleOfferScreen(store: EzeywayStore) {
    val state = store.state
    val isDark = state.darkMode
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Buy 1 Get 1", onBack = { store.goBack() }, rightBadge = offer.savingsLabel ?: "Bundle")
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StorePhotoImage(
                        imageRef = offer.imageUrl,
                        fallbackKey = offer.photoKey,
                        contentDescription = offer.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(market?.name ?: "Store", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(offer.title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(offer.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    offer.bundleItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(item.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text(item.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = item.priceLabel,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isFree) {
                                    if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { store.claimOffer(offer.id) },
                enabled = !offer.claimedByUser,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (offer.claimedByUser) "Bundle Claimed" else "Claim Bundle Pass", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
