@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.OfferStatus
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.EzeywayHeaderLogo
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter

private data class UserNavTab(
    val id: ScreenId,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val onClick: (() -> Unit)? = null
)

@Composable
fun UserShell(
    store: EzeywayStore,
    activeTab: ScreenId,
    onOpenScanner: () -> Unit,
    customTopBar: (@Composable (onOpenSearch: () -> Unit, onOpenNotifications: () -> Unit, hasUnread: Boolean) -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val state = store.state
    val isDark = state.darkMode
    var showNotifications by remember { mutableStateOf(false) }
    var hasUnreadNotifications by remember { mutableStateOf(true) }
    var showVouchersModal by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(store.userSearchQuery.isNotEmpty()) }
    val searchFocusRequester = remember { FocusRequester() }
    val headerBg = if (isDark) EzeywayColors.DarkCard else Color.White
    val facebookBlue = Color(0xFF1877F2)
    val headerIconTint = if (isDark) Color.White else Color(0xFF374151)
    val searchSurfaceBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFF0F2F5)

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val tabs = listOf(
        UserNavTab(ScreenId.USER_FEED, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
        UserNavTab(ScreenId.USER_MARKETS, "Nearby", Icons.Filled.Map, Icons.Outlined.Map),
        UserNavTab(
            ScreenId.QR_REVIEW,
            "Vouchers",
            Icons.Filled.ConfirmationNumber,
            Icons.Outlined.ConfirmationNumber,
            onClick = { showVouchersModal = true }
        ),
        UserNavTab(ScreenId.USER_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = headerBg, contentColor = headerIconTint) {
                Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedContent(
                    targetState = isSearchExpanded,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "UserHeaderSearchTransition"
                ) { expanded ->
                    if (!expanded && customTopBar != null) {
                        customTopBar(
                            { isSearchExpanded = true },
                            {
                                hasUnreadNotifications = false
                                showNotifications = true
                            },
                            hasUnreadNotifications
                        )
                    } else if (!expanded) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            val isCompact = maxWidth < 380.dp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EzeywayHeaderLogo(
                                    isDark = isDark,
                                    isCompact = isCompact,
                                    onClick = { store.navigate(ScreenId.USER_FEED) },
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Location Icon Button (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { store.openLocationPicker() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = "Discovery location",
                                            tint = headerIconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    // Search Icon Button (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { isSearchExpanded = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Search deals",
                                            tint = headerIconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    // Notification Bell Icon Button (48.dp touch target)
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
                                        Icon(
                                            imageVector = Icons.Outlined.Notifications,
                                            contentDescription = "Notifications",
                                            tint = headerIconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (hasUnreadNotifications) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = (-10).dp, y = 10.dp)
                                                    .clip(CircleShape)
                                                    .background(EzeywayColors.Accent)
                                                    .border(1.5.dp, headerBg, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Expanded Interactive Search Bar Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    store.updateUserSearchQuery("")
                                    isSearchExpanded = false
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(searchSurfaceBg)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Close search",
                                    tint = headerIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = searchSurfaceBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = headerIconTint.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (store.userSearchQuery.isEmpty()) {
                                            Text(
                                                text = "Search deals...",
                                                fontSize = 14.sp,
                                                color = headerIconTint.copy(alpha = 0.55f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = store.userSearchQuery,
                                            onValueChange = { next ->
                                                store.updateUserSearchQuery(next)
                                                if (activeTab != ScreenId.USER_FEED && activeTab != ScreenId.USER_MARKETS && next.isNotEmpty()) {
                                                    store.navigate(ScreenId.USER_FEED)
                                                }
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontSize = 14.sp,
                                                color = headerIconTint,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            cursorBrush = SolidColor(facebookBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchFocusRequester)
                                        )
                                    }
                                    if (store.userSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { store.updateUserSearchQuery("") },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Clear search",
                                                tint = headerIconTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (isDark) EzeywayColors.DarkOutlineVariant else Color(0xFFE5E7EB)
                )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) EzeywayColors.DarkCard else Color.White)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (isDark) EzeywayColors.DarkOutlineVariant else EzeywayColors.NavDivider
                )
                NavigationBar(
                    containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(72.dp)
                ) {
                    tabs.forEach { tab ->
                        val active = if (tab.id == ScreenId.QR_REVIEW) showVouchersModal else activeTab == tab.id
                        NavigationBarItem(
                            selected = active,
                            onClick = { tab.onClick?.invoke() ?: store.navigate(tab.id) },
                            icon = {
                                Icon(
                                    imageVector = if (active) tab.activeIcon else tab.inactiveIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
                                )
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
                                selectedIconColor = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                selectedTextColor = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                unselectedIconColor = if (isDark) EzeywayColors.DarkOnSurfaceVariant else EzeywayColors.InactiveNav,
                                unselectedTextColor = if (isDark) EzeywayColors.DarkOnSurfaceVariant else EzeywayColors.InactiveNav,
                                indicatorColor = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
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
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Local Deal Alerts",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$liveCount live flash drops active near ${state.userAreaLabel.ifBlank { state.user.district }}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val liveDeals = state.offers.filter { it.status == OfferStatus.LIVE }.take(5)
                if (liveDeals.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No live deals nearby right now",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Check back soon or expand your discovery radius.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    liveDeals.forEach { deal ->
                        val dealMarket = store.getMarket(deal.marketId)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showNotifications = false
                                    store.openOfferDetail(deal.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StorePhotoImage(
                                    imageRef = deal.imageUrl ?: dealMarket?.coverImageUrl,
                                    fallbackKey = deal.photoKey,
                                    contentDescription = deal.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = deal.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${dealMarket?.name ?: "Local Store"} · ${deal.priceCurrent ?: deal.badgeLabel}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                                ) {
                                    Text(
                                        text = deal.badgeLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showNotifications = false }) {
                        Text(
                            text = "Close",
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showVouchersModal) {
        val voucherOffers = state.offers.filter { it.claimedByUser || it.savedByUser }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVouchersModal = false },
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                                imageVector = Icons.Filled.ConfirmationNumber,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "My Vouchers (QR)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap any voucher pass to open QR or review",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                    ) {
                        Text(
                            text = "${voucherOffers.size} passes",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (voucherOffers.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Claim or save any offer from Discover to keep your QR vouchers ready at the counter.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        voucherOffers.forEach { offer ->
                            val market = store.getMarket(offer.marketId)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        showVouchersModal = false
                                        store.navigate(ScreenId.QR_REVIEW, offerId = offer.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
                                            ) {
                                                Text(
                                                    text = offer.qrCode,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = if (offer.claimedByUser) "Claimed Pass" else "Saved Deal",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = offer.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = market?.name ?: "Local Store",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        showVouchersModal = false
                        onOpenScanner()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EzeywayColors.BrandPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan Counter QR", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showVouchersModal = false }) {
                        Text(
                            text = "Close",
                            color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (store.locationPickerOpen) {
        LocationPickerSheet(
            store = store,
            onDismiss = { store.dismissLocationPicker() }
        )
    }
}
