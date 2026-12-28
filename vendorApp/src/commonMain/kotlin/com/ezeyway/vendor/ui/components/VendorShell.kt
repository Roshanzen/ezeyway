package com.ezeyway.vendor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.OfferStatus
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.VendorColors

private data class VendorNavTab(
    val id: ScreenId,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val badgeText: String? = null,
    val badgeDotColor: Color? = null,
    val badgeContainerColor: Color = VendorColors.BrandPurple,
    val onClick: (() -> Unit)? = null
)

@Composable
fun VendorShell(
    store: EzeywayStore,
    activeTab: ScreenId,
    onOpenScanner: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val state = store.state
    val biz = state.businessSettings
    var showNotifications by remember { mutableStateOf(false) }
    var hasUnreadNotifications by remember { mutableStateOf(true) }
    var districtMenuOpen by remember { mutableStateOf(false) }
    val districts = listOf("Kathmandu", "Thamel", "Lalitpur", "Patan")

    val liveOffersCount = state.offers.count { it.status == OfferStatus.LIVE }
    val scansTodayCount = state.offers.sumOf { it.scansToday }

    val tabs = listOf(
        VendorNavTab(
            id = ScreenId.BIZ_INSIGHTS,
            label = "Dashboard",
            activeIcon = Icons.Filled.SpaceDashboard,
            inactiveIcon = Icons.Outlined.SpaceDashboard,
            badgeDotColor = if (hasUnreadNotifications) VendorColors.ErrorRed else null
        ),
        VendorNavTab(
            id = ScreenId.BIZ_OFFERS,
            label = "My Offers",
            activeIcon = Icons.Filled.LocalOffer,
            inactiveIcon = Icons.Outlined.LocalOffer,
            badgeText = if (liveOffersCount > 0) "$liveOffersCount" else null,
            badgeContainerColor = VendorColors.BrandPurple
        ),
        VendorNavTab(
            id = ScreenId.BIZ_QR_POSTER,
            label = "Scan QR",
            activeIcon = Icons.Filled.QrCodeScanner,
            inactiveIcon = Icons.Outlined.QrCode2,
            badgeText = if (scansTodayCount > 0) "$scansTodayCount" else null,
            badgeContainerColor = EzeywayColors.Accent,
            onClick = onOpenScanner
        ),
        VendorNavTab(
            id = ScreenId.BIZ_PROFILE,
            label = "Settings",
            activeIcon = Icons.Filled.Storefront,
            inactiveIcon = Icons.Outlined.Storefront,
            badgeDotColor = if (biz.storeOpen) VendorColors.OpenDotGreen else EzeywayColors.Warning
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = VendorColors.BrandPurple, contentColor = Color.White) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "EZEYWAY",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clickable { store.navigate(ScreenId.BIZ_INSIGHTS) }
                    )

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { districtMenuOpen = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Store district",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = biz.district.ifBlank { "Kathmandu" },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change store district",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = districtMenuOpen,
                            onDismissRequest = { districtMenuOpen = false }
                        ) {
                            districts.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d, fontWeight = if (d == biz.district) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        store.updateBusinessSettings(
                                            requireQr = biz.requireQrForReview,
                                            alerts = biz.instantReviewAlerts,
                                            district = d
                                        )
                                        districtMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                hasUnreadNotifications = false
                                showNotifications = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hasUnreadNotifications && activeTab == ScreenId.BIZ_INSIGHTS) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-5).dp, y = 5.dp)
                                    .clip(CircleShape)
                                    .background(VendorColors.ErrorRed)
                                    .border(1.5.dp, VendorColors.BrandPurple, CircleShape)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (state.darkMode) EzeywayColors.DarkCard else VendorColors.CardWhite)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (state.darkMode) EzeywayColors.DarkOutlineVariant else VendorColors.NavDivider
                )
                NavigationBar(
                    containerColor = if (state.darkMode) EzeywayColors.DarkCard else VendorColors.CardWhite,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(72.dp)
                ) {
                    tabs.forEach { tab ->
                        val active = activeTab == tab.id
                        NavigationBarItem(
                            selected = active,
                            onClick = { tab.onClick?.invoke() ?: store.navigate(tab.id) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        when {
                                            tab.badgeText != null -> {
                                                Badge(
                                                    containerColor = tab.badgeContainerColor,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(
                                                        text = tab.badgeText,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            tab.badgeDotColor != null -> {
                                                Badge(
                                                    containerColor = tab.badgeDotColor,
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = if (state.darkMode) EzeywayColors.DarkCard else VendorColors.CardWhite,
                                                            shape = CircleShape
                                                        )
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (active) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = if (state.darkMode) EzeywayColors.DarkPrimary else VendorColors.BrandPurple,
                                selectedTextColor = if (state.darkMode) EzeywayColors.DarkPrimary else VendorColors.BrandPurple,
                                indicatorColor = if (state.darkMode) EzeywayColors.DarkSecondaryContainer else VendorColors.PurpleTint,
                                unselectedIconColor = if (state.darkMode) EzeywayColors.DarkOnSurfaceVariant else VendorColors.InactiveNav,
                                unselectedTextColor = if (state.darkMode) EzeywayColors.DarkOnSurfaceVariant else VendorColors.InactiveNav
                            )
                        )
                    }
                }
            }
        },
        content = content
    )

    if (showNotifications) {
        val liveCount = state.offers.count { it.status == OfferStatus.LIVE }
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            title = { Text("Merchant Alerts", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "$liveCount active offers · ${state.offers.sumOf { it.scansToday }} QR scans today.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.reviews.take(3).forEach { rev ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = VendorColors.BrandPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("${rev.authorName} verified ${rev.qrCode} (${rev.timeAgo})", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Done") }
            }
        )
    }
}
