@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceAndEta
import com.ezeyway.shared.location.calculateDistanceAwayLabel
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.formatHumanDistance
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.openGoogleMapsDirections
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.EzeywayTextStyles
import com.ezeyway.shared.ui.components.EzeywayQrCodeView
import com.ezeyway.user.ui.components.DirectionsSheet
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CounterQrVoucherSheet(
    currentOffer: Offer,
    market: Market?,
    elapsedSeconds: Int,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onOpenDirections: (Market, Offer) -> Unit,
    onNavigateReview: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EzeywayColors.BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Counter QR Voucher",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = EzeywayTextStyles.SheetTitle
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = market?.name ?: "Local Store",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = EzeywayTextStyles.Caption
                            )
                            if (market?.verified != false) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                val rawRemaining = (currentOffer.countdownSeconds ?: 7200) - elapsedSeconds
                val isOfferExpired = rawRemaining <= 0 || currentOffer.validUntil.contains("expired", ignoreCase = true)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isOfferExpired) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = EzeywayColors.Accent,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Offer ended",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = EzeywayTextStyles.SubheadingBold
                            )
                            Text(
                                text = "This flash offer has expired and can no longer be redeemed.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = EzeywayTextStyles.Caption
                            )
                        }
                    } else {
                    val remainingSecs = rawRemaining.coerceAtLeast(1)
                    val cdHrs = remainingSecs / 3600
                    val cdMins = (remainingSecs % 3600) / 60
                    val cdSecs = remainingSecs % 60
                    val expiryCountdown = "Ends in ${cdHrs.toString().padStart(2, '0')}:${cdMins.toString().padStart(2, '0')}:${cdSecs.toString().padStart(2, '0')}"
                    val qrPillLabel = if (currentOffer.qrCode.startsWith("QR", ignoreCase = true)) currentOffer.qrCode else "QR ${currentOffer.qrCode}"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            EzeywayQrCodeView(
                                payload = currentOffer.qrCode,
                                moduleColor = Color.Black,
                                backgroundColor = Color.White,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .size(200.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                        ) {
                            Text(
                                text = qrPillLabel,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                style = EzeywayTextStyles.PriceCurrentCompact
                            )
                        }
                        Text(
                            text = currentOffer.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = EzeywayTextStyles.CardTitleSemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentOffer.priceCurrent ?: currentOffer.badgeLabel,
                                color = EzeywayColors.Accent,
                                style = EzeywayTextStyles.SubheadingBold
                            )
                            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant, style = EzeywayTextStyles.Caption)
                            Text(
                                text = expiryCountdown,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                style = EzeywayTextStyles.actionLabel
                            )
                        }
                        Text(
                            text = "Show this QR at counter",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = EzeywayTextStyles.Caption
                        )
                    }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onDismiss() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Close",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = EzeywayTextStyles.ButtonLabel
                        )
                    }
                    Button(
                        onClick = {
                            if (market != null) {
                                onDismiss()
                                onOpenDirections(market, currentOffer)
                            } else {
                                val id = currentOffer.id
                                onDismiss()
                                onNavigateReview(id)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EzeywayColors.BrandPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Directions,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Get Directions", style = EzeywayTextStyles.ButtonLabel)
                    }
                }
            }
        }
}

@Composable
internal fun OfferCommentSheet(
    freshOffer: Offer,
    commentDraft: String,
    isDark: Boolean,
    onCommentDraftChange: (String) -> Unit,
    onPostComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Offer Discussion (${freshOffer.comments.size})",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = EzeywayTextStyles.SheetTitle
                )
                if (freshOffer.comments.isEmpty()) {
                    Text(
                        text = "No comments yet. Ask the store about batch freshness or pickup timing.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = EzeywayTextStyles.Caption
                    )
                } else {
                    freshOffer.comments.takeLast(4).forEach { c ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.author, style = EzeywayTextStyles.CaptionBold)
                                    Text(c.createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant, style = EzeywayTextStyles.Micro)
                                }
                                Text(c.text, color = MaterialTheme.colorScheme.onSurface, style = EzeywayTextStyles.BodyCompact)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { onCommentDraftChange(it) },
                        placeholder = { Text("Ask a question or leave a tip...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EzeywayColors.BrandPurple,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                onPostComment(commentDraft)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = EzeywayColors.BrandPurple, contentColor = Color.White),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Post", style = EzeywayTextStyles.DefaultBold)
                    }
                }
            }
        }
}
