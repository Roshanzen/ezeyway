package com.ezeyway.vendor.ui.screens

import com.ezeyway.shared.theme.EzeywayTextStyles

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.MarketCategory
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader

@Composable
fun VendorEditMarketScreen(store: EzeywayStore) {
    val existing = store.state.editingMarketId?.let { store.getMarket(it) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: MarketCategory.FOOD_BAKERY) }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var opens by remember { mutableStateOf(existing?.opens ?: "8:00 AM") }
    var closes by remember { mutableStateOf(existing?.closes ?: "8:00 PM") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = if (existing != null) "Edit Storefront" else "List New Storefront",
            onBack = { store.goBack() },
            rightBadge = existing?.code ?: "STORE #NEW",
            headerColor = VendorColors.BrandPurple
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Store name") }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MarketCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label, style = EzeywayTextStyles.Micro) })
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
                colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (existing != null) "Save Changes" else "Publish Storefront", style = EzeywayTextStyles.DefaultBold)
            }
        }
    }
}
