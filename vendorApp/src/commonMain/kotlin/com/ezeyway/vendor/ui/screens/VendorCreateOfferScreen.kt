package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.OfferTemplate
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell

@Composable
fun VendorCreateOfferScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val myMarkets = store.state.markets.filter { it.ownedByBusiness }
    val selectedMarketId = myMarkets.firstOrNull()?.id ?: store.state.markets.first().id
    var template by remember { mutableStateOf(store.state.studioTemplate) }
    var title by remember { mutableStateOf("Warm Sourdough & Masala Chiya") }
    var badge by remember { mutableStateOf("30% OFF") }
    var durationHours by remember { mutableStateOf(4) }
    var stockLimit by remember { mutableStateOf("25") }
    var description by remember { mutableStateOf("Freshly baked batch paired with spiced Ilam chiya. Scan counter QR to redeem.") }

    VendorShell(store = store, activeTab = ScreenId.BIZ_OFFERS, onOpenScanner = onOpenScanner) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("+ Create New Flash Offer", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OfferTemplate.entries.forEach { t ->
                    FilterChip(selected = template == t, onClick = { template = t }, label = { Text(t.label, fontSize = 11.sp) })
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Discount %") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = stockLimit, onValueChange = { stockLimit = it.filter { c -> c.isDigit() } }, label = { Text("Stock Limit") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 4, 8, 24).forEach { hrs ->
                    FilterChip(selected = durationHours == hrs, onClick = { durationHours = hrs }, label = { Text("${hrs}h") })
                }
            }
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        store.publishOffer(
                            marketId = selectedMarketId,
                            template = template,
                            title = title,
                            badgeLabel = badge,
                            description = description,
                            validUntil = "Ends in ${durationHours.toString().padStart(2, '0')}:00:00",
                            stockLimit = stockLimit.toIntOrNull() ?: 25,
                            countdownSeconds = durationHours * 3600
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Publish Live Offer & Generate QR", fontWeight = FontWeight.Bold)
            }
        }
    }
}
