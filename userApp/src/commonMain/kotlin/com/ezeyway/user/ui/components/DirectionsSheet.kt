@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceAwayLabel
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.formatLatLng
import com.ezeyway.shared.model.Market
import com.ezeyway.shared.model.Offer
import com.ezeyway.shared.platform.openGoogleMapsDirections
import com.ezeyway.shared.theme.EzeywayColors

@Composable
fun DirectionsSheet(
    market: Market,
    activeOffer: Offer?,
    userLat: Double,
    userLng: Double,
    userAreaLabel: String,
    isDark: Boolean,
    hasUserLocation: Boolean = !(userLat == 0.0 && userLng == 0.0),
    onOpenOffer: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentBlue = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
    val cardBg = if (isDark) EzeywayColors.DarkCard else Color.White
    val hasDestCoords = market.latitude != null && market.longitude != null
    val awayLabel = calculateDistanceAwayLabel(userLat, userLng, market.latitude, market.longitude)
    val walkMin = if (hasUserLocation && hasDestCoords) {
        calculateEtaMinutes(calculateDistanceKm(userLat, userLng, market.latitude!!, market.longitude!!))
    } else null
    val subtitleText = if (hasUserLocation && walkMin != null) {
        "$awayLabel · $walkMin min walk"
    } else {
        "Location unavailable"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cardBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(EzeywayColors.BrandPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(market.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                        if (market.verified) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = accentBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(subtitleText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accentBlue)
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = if (hasUserLocation) EzeywayColors.OpenDotGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (hasUserLocation) "Start · $userAreaLabel" else "Start · Location unavailable",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasUserLocation) formatLatLng(userLat, userLng) else "GPS permission denied or location off",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Destination · ${market.locality.ifBlank { market.neighborhood }}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasDestCoords) {
                                    "${market.landmark.ifBlank { market.address }} (${formatLatLng(market.latitude, market.longitude)})"
                                } else {
                                    "${market.landmark.ifBlank { market.address }} (Store GPS unavailable)"
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val destLat = market.latitude ?: return@Button
                    val destLng = market.longitude ?: return@Button
                    openGoogleMapsDirections(
                        latitude = destLat,
                        longitude = destLng,
                        originLat = if (hasUserLocation) userLat else null,
                        originLng = if (hasUserLocation) userLng else null,
                        travelMode = "walking"
                    )
                },
                enabled = hasDestCoords,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Get Directions in Google Maps", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }

            if (activeOffer != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenOffer(activeOffer.id)
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = cardBg,
                        contentColor = accentBlue
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = "View ${activeOffer.badgeLabel} Offer & Get QR",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = accentBlue
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = accentBlue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}
