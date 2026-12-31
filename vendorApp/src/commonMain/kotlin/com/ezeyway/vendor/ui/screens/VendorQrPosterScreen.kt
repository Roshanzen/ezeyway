package com.ezeyway.vendor.ui.screens

import com.ezeyway.shared.theme.EzeywayTextStyles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import com.ezeyway.shared.ui.components.EzeywayQrCodeView

@Composable
fun VendorQrPosterScreen(store: EzeywayStore) {
    val offer = store.getOffer(store.state.selectedOfferId) ?: store.state.offers.first()
    val market = store.getMarket(offer.marketId)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = "Counter QR Standee",
            onBack = { store.goBack() },
            rightBadge = offer.qrCode,
            headerColor = VendorColors.BrandPurple
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(market?.name ?: "Storefront", style = EzeywayTextStyles.SheetTitle)
                    Text(offer.title, style = EzeywayTextStyles.BodyLarge)
                    EzeywayQrCodeView(
                        payload = offer.qrCode,
                        modifier = Modifier.size(164.dp)
                    )
                    Text(offer.qrCode, color = VendorColors.BrandPurple, style = EzeywayTextStyles.DefaultBold)
                    Text("Scan at counter to claim & review", color = MaterialTheme.colorScheme.onSurfaceVariant, style = EzeywayTextStyles.Caption)
                }
            }
        }
    }
}
