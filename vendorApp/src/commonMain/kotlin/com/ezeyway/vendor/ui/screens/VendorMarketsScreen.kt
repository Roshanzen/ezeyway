package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell

@Composable
fun VendorMarketsScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val myMarkets = store.state.markets.filter { it.ownedByBusiness }
    VendorShell(store = store, activeTab = ScreenId.BIZ_PROFILE, onOpenScanner = onOpenScanner) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Your Storefronts", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("${myMarkets.size} active storefronts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { store.navigate(ScreenId.LIST_NEW_MARKET, editingMarketId = null) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("List Store")
                    }
                }
            }
            items(myMarkets, key = { it.id }) { market ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(market.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(market.code, fontSize = 12.sp, color = VendorColors.BrandPurple, fontWeight = FontWeight.SemiBold)
                        }
                        Text("${market.category.label} · ${market.address}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { store.navigate(ScreenId.LIST_NEW_MARKET, editingMarketId = market.id) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit")
                            }
                            Button(
                                onClick = { store.navigate(ScreenId.BIZ_STUDIO, marketId = market.id) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple, contentColor = Color.White),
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
