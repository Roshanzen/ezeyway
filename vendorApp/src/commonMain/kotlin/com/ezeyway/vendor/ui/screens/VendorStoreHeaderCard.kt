@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun VendorStoreHeaderAndTabs(
    store: EzeywayStore,
    draftStore: VendorStore,
    storeName: String,
    logoUrl: String?,
    merchantCode: String,
    isProfileComplete: Boolean,
    isOpen: Boolean,
    activeTab: VendorSettingsTab,
    isDark: Boolean,
    cardBg: Color,
    secondaryBg: Color,
    borderColor: Color,
    primaryText: Color,
    mutedText: Color,
    brandAccent: Color,
    brandButton: Color,
    softTint: Color,
    onEditLogo: () -> Unit,
    onToggleStoreOpen: (Boolean) -> Unit,
    onSelectTab: (VendorSettingsTab) -> Unit
) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clickable { onEditLogo() }
                    ) {
                        if (!logoUrl.isNullOrBlank()) {
                            StorePhotoImage(
                                imageRef = logoUrl,
                                fallbackKey = "avatar_bakery",
                                contentDescription = storeName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(softTint)
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = draftStore.initials(),
                                    color = brandAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(CircleShape)
                                .background(cardBg)
                                .border(1.dp, borderColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Change Logo",
                                tint = primaryText,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = storeName.ifBlank { "My Store" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Merchant ID: $merchantCode",
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val liveReady = isProfileComplete && isOpen
                        val pillBg = when {
                            liveReady && isDark -> Color(0x3315803D)
                            liveReady -> Color(0xFFDCFCE7)
                            isDark -> Color(0x33B45309)
                            else -> Color(0xFFFEF3C7)
                        }
                        val pillFg = when {
                            liveReady && isDark -> Color(0xFF4ADE80)
                            liveReady -> Color(0xFF15803D)
                            isDark -> Color(0xFFFBBF24)
                            else -> Color(0xFFB45309)
                        }
                        val pillLabel = when {
                            liveReady -> "Live on Customer App"
                            !isOpen -> "Store Paused"
                            else -> "Complete GPS & Cover"
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pillBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pillFg)
                                )
                                Text(
                                    text = pillLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Switch(
                            checked = isOpen,
                            onCheckedChange = { next ->
                                onToggleStoreOpen(next)
                                store.toggleStoreOpen()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = brandButton,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = borderColor,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                        Text(
                            text = "Store Open",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 2. 3-Tab Segmented Navigation Bar
            Surface(
                shape = RoundedCornerShape(50),
                color = secondaryBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VendorSettingsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) brandButton else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectTab(tab) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else mutedText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else mutedText,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
}
