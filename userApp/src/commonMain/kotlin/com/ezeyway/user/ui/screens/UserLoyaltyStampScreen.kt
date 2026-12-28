package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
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
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader

@Composable
fun UserLoyaltyStampScreen(store: EzeywayStore) {
    val isDark = store.state.darkMode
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
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(market?.name ?: "Himalayan Bakehouse", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "Reward: ${card.rewardTitle} · ${card.cardCode}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..card.goal).forEach { idx ->
                            val filled = idx <= card.stamps
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (filled) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.background)
                                    .border(
                                        width = 1.dp,
                                        color = if (filled) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (idx == card.goal) Icons.Filled.Redeem else Icons.Filled.Check,
                                    contentDescription = "Stamp $idx",
                                    tint = if (filled) Color.White else if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                                )
                            }
                        }
                    }

                    Text(
                        text = if (remaining == 0) "Reward unlocked! Show counter QR to redeem." else "$remaining more QR scan away from ${card.rewardTitle}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val enableDebugScan = false
            if (enableDebugScan) {
                Button(
                    onClick = { store.addStamp() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Simulate Counter QR Scan (+1 Stamp)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Text("Recent Stamp Activity", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            card.logs.forEach { log ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(log.offerTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("${log.dateLabel} · ${log.qrCode}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = log.deltaLabel,
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
