package com.ezeyway.vendor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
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
import com.ezeyway.shared.model.OfferTemplate
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickFlashOfferComposerDialog(
    store: EzeywayStore,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = store.state.darkMode
    val myMarkets = store.state.markets.filter { it.ownedByBusiness }
    val selectedMarketId = myMarkets.firstOrNull()?.id ?: store.state.markets.first().id

    var title by remember { mutableStateOf("Evening Pastry & Chiya Combo") }
    var discountLabel by remember { mutableStateOf("30% OFF") }
    var durationHours by remember { mutableStateOf(4) }
    var stockLimit by remember { mutableStateOf("25") }
    var photoKey by remember { mutableStateOf("offer_bakery") }
    var originalPrice by remember { mutableStateOf("NPR 500") }
    var discountedPrice by remember { mutableStateOf("NPR 350") }

    val photos = listOf(
        "offer_bakery" to "Bakery",
        "offer_tea" to "Tea",
        "offer_grocery" to "Groceries",
        "offer_fashion" to "Fashion"
    )
    val discounts = listOf("20% OFF", "30% OFF", "50% OFF", "Buy 1 Get 1")
    val durations = listOf(2, 4, 8, 24)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isDark) MaterialTheme.colorScheme.surface else VendorColors.CardWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: 38.dp solid #5B1EE6 circle with white flash-tag icon + bold title + subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(VendorColors.BrandPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Create New Flash Offer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "1-tap publish with auto-generated QR #EZ- code",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Offer Title (14.dp radius outlined field with floating label)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Offer Title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Discount % Chips (12.dp radius)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Discount %",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    discounts.forEach { d ->
                        val selected = discountLabel == d
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VendorColors.ChipSelectedTint else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { discountLabel = d }
                        ) {
                            Text(
                                text = d,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Valid Duration Chips (12.dp radius)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Valid Duration",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durations.forEach { hrs ->
                        val selected = durationHours == hrs
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VendorColors.ChipSelectedTint else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { durationHours = hrs }
                        ) {
                            Text(
                                text = "${hrs}h",
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Pricing & Stock Row (3 equal-width outlined fields)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = originalPrice,
                    onValueChange = { originalPrice = it },
                    label = { Text("Original") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = discountedPrice,
                    onValueChange = { discountedPrice = it },
                    label = { Text("Deal Price") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stockLimit,
                    onValueChange = { stockLimit = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Photo Picker Row (72.dp wide, 14.dp radius thumbnail cards)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Photo",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    photos.forEach { (key, label) ->
                        val active = photoKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) VendorColors.ChipSelectedTint else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { photoKey = key }
                                .padding(6.dp)
                        ) {
                            Image(
                                painter = ezeywayPhotoPainter(key),
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) VendorColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Footer Action Row: Left Cancel text button + right wide solid #5B1EE6 stadium pill
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(
                        text = "Cancel",
                        color = VendorColors.BrandPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            store.publishOffer(
                                marketId = selectedMarketId,
                                template = OfferTemplate.FLASH,
                                title = title,
                                badgeLabel = discountLabel,
                                description = "Limited ${durationHours}h flash offer (${stockLimit.ifBlank { "25" }} passes). Claim & scan QR at counter.",
                                validUntil = "Ends in ${durationHours.toString().padStart(2, '0')}:00:00",
                                photoKey = photoKey,
                                stockLimit = stockLimit.toIntOrNull() ?: 25,
                                countdownSeconds = durationHours * 3600,
                                priceOriginal = originalPrice,
                                priceCurrent = discountedPrice
                            )
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VendorColors.BrandPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Publish Offer", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
