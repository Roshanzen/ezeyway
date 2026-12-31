@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkRemove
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
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.ui.components.EzeywayQrCodeView

@Composable
internal fun ClaimedQrHistorySheet(
    store: EzeywayStore,
    claimedCount: Int,
    claimedOffers: List<Offer>,
    cardBg: Color,
    canvasBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    onDismiss: () -> Unit
) {
        var remoteVouchers by remember { mutableStateOf<List<RemoteVoucherDto>>(emptyList()) }
        var loadingVouchers by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            loadingVouchers = true
            store.marketplaceApi.fetchMyVouchers().onSuccess { remoteVouchers = it }
            loadingVouchers = false
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val totalCount = if (remoteVouchers.isNotEmpty()) remoteVouchers.size else claimedCount
                Text(
                    text = "Claimed QR History ($totalCount)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                if (loadingVouchers) {
                    CircularProgressIndicator(color = AccountPurple, modifier = Modifier.size(28.dp))
                } else if (remoteVouchers.isNotEmpty()) {
                    remoteVouchers.forEach { v ->
                        val isRedeemed = v.status.equals("REDEEMED", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    store.navigate(ScreenId.QR_REVIEW, offerId = v.offerId)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EzeywayQrCodeView(
                                    payload = v.qrToken,
                                    modifier = Modifier.size(62.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = v.offerTitle.ifBlank { "Flash Offer Voucher" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${v.qrToken} · ${v.storeName}",
                                        fontSize = 12.sp,
                                        color = subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isRedeemed) Color(0xFFDCFCE7) else AccountPurpleSoft
                                ) {
                                    Text(
                                        text = if (isRedeemed) "Redeemed" else "Active",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRedeemed) Color(0xFF15803D) else iconTint,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (claimedOffers.isEmpty()) {
                    Text(
                        text = "No claimed QR vouchers yet. Claim a flash deal from Discover to get your counter QR.",
                        fontSize = 13.sp,
                        color = subtitleColor
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            store.navigate(ScreenId.USER_FEED)
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Explore Deals", fontWeight = FontWeight.Bold)
                    }
                } else {
                    claimedOffers.forEach { offer ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    store.navigate(ScreenId.QR_REVIEW, offerId = offer.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = offer.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${offer.qrCode} · ${offer.priceCurrent ?: offer.badgeLabel}",
                                        fontSize = 12.sp,
                                        color = subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Scan & Review",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = iconTint
                                )
                            }
                        }
                    }
                }
            }
        }
}

@Composable
internal fun SavedOffersSheet(
    store: EzeywayStore,
    savedOffers: List<Offer>,
    cardBg: Color,
    canvasBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    onDismiss: () -> Unit
) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Saved Offers (${savedOffers.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                if (savedOffers.isEmpty()) {
                    Text(
                        text = "Bookmark deals from Discover to keep your favorite local drops here.",
                        fontSize = 13.sp,
                        color = subtitleColor
                    )
                } else {
                    savedOffers.forEach { offer ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = canvasBg,
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    store.openOfferDetail(offer.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StorePhotoImage(
                                    imageRef = offer.imageUrl,
                                    fallbackKey = offer.photoKey,
                                    contentDescription = offer.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = offer.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${offer.qrCode} · ${offer.priceCurrent ?: offer.badgeLabel}",
                                        fontSize = 12.sp,
                                        color = subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { store.toggleSave(offer.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkRemove,
                                        contentDescription = "Unsave",
                                        tint = subtitleColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
}

@Composable
internal fun LoyaltyStampSheet(
    store: EzeywayStore,
    state: AppState,
    cardBg: Color,
    canvasBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    onDismiss: () -> Unit
) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Loyalty Stamp Card",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(
                    text = state.loyaltyCard.rewardTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = iconTint
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..state.loyaltyCard.goal) {
                        val earned = i <= state.loyaltyCard.stamps
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (earned) AccountPurple else canvasBg)
                                .border(1.dp, if (earned) AccountPurple else dividerColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (earned) "✓" else "$i",
                                color = if (earned) Color.White else subtitleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Text(
                    text = "${state.loyaltyCard.stamps} of ${state.loyaltyCard.goal} stamps collected. Scan & redeem one more QR deal to unlock your reward.",
                    fontSize = 12.sp,
                    color = subtitleColor
                )
                Button(
                    onClick = {
                        onDismiss()
                        store.navigate(ScreenId.OFFER_LOYALTY)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Full Loyalty Card", fontWeight = FontWeight.Bold)
                }
            }
        }
}
