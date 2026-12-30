package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.formatHumanDistance
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import kotlinx.coroutines.launch

@Composable
fun UserFlashDealScreen(store: EzeywayStore) {
    val state = store.state
    val isDark = state.darkMode
    val scope = rememberCoroutineScope()
    val offer = store.getOffer(state.selectedOfferId) ?: state.offers.first()
    val market = store.getMarket(offer.marketId)

    val accentBlue = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
    val cardBg = if (isDark) EzeywayColors.DarkCard else Color.White
    val softBlueBg = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight

    val distKm = if (market?.latitude != null && market.longitude != null) {
        calculateDistanceKm(state.userLatitude, state.userLongitude, market.latitude!!, market.longitude!!)
    } else {
        0.05
    }
    val distText = formatHumanDistance(distKm)
    val walkMin = calculateEtaMinutes(distKm)
    val locationLabel = buildString {
        val loc = market?.locality?.ifBlank { market.neighborhood } ?: state.userAreaLabel
        append(loc)
        val dist = market?.district.orEmpty()
        if (dist.isNotBlank() && !loc.contains(dist, ignoreCase = true)) {
            append(", ")
            append(dist)
        }
    }

    val stockRemaining = offer.stockRemaining ?: 24
    val stockTotal = (offer.stockTotal ?: 24).coerceAtLeast(stockRemaining).coerceAtLeast(1)
    val stockProgress = (stockRemaining.toFloat() / stockTotal.toFloat()).coerceIn(0f, 1f)
    val qrLabel = if (offer.qrCode.startsWith("QR", ignoreCase = true)) offer.qrCode else "QR ${offer.qrCode}"

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(title = "Flash Deal", onBack = { store.goBack() }, rightBadge = offer.badgeLabel)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        StorePhotoImage(
                            imageRef = offer.imageUrl ?: market?.coverImageUrl,
                            fallbackKey = offer.photoKey,
                            contentDescription = offer.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EzeywayColors.BrandPurple,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = offer.badgeLabel,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = market?.name ?: "Local Store",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (market?.verified != false) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified",
                                        tint = accentBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = locationLabel,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$distText · $walkMin min walk",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = offer.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = offer.priceCurrent ?: offer.badgeLabel,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = EzeywayColors.Accent
                        )
                        if (offer.priceOriginal != null) {
                            Text(
                                text = offer.priceOriginal!!,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Stock left: $stockRemaining of $stockTotal",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = softBlueBg
                            ) {
                                Text(
                                    text = qrLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { stockProgress },
                            color = EzeywayColors.BrandPurple,
                            trackColor = softBlueBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            Button(
                onClick = { scope.launch { store.claimOfferInBackend(offer.id) } },
                enabled = !offer.claimedByUser,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EzeywayColors.BrandPurple,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (offer.claimedByUser) "Pass Claimed (${offer.qrCode})" else "Claim Flash Deal Pass",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { store.navigate(ScreenId.QR_REVIEW, offerId = offer.id) },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, EzeywayColors.BrandPurple),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = cardBg,
                    contentColor = accentBlue
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = accentBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Scan Counter QR & Review",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }

            Text(
                text = "Show your claimed pass at the ${market?.name ?: "store"} counter to\nredeem ${offer.priceCurrent ?: offer.badgeLabel} pricing.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }
    }
}
