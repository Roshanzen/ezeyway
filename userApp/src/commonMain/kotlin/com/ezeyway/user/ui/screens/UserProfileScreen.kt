package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Loyalty
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayQrCodeView
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter
import com.ezeyway.user.ui.components.UserShell

private val AccountPurple = EzeywayColors.BrandPurple
private val AccountPurpleSoft = EzeywayColors.SecondaryContainerLight
private val AccountCanvasLight = Color(0xFFF7F8FA)
private val AccountCanvasDark = Color(0xFF0F172A)
private val AccountCardDark = Color(0xFF1E293B)
private val AccountHeaderBorderLight = Color(0xFFECEEF2)
private val AccountCircleBtnLight = Color(0xFFF3F4F6)
private val AccountSubtitleLight = Color(0xFF6B7280)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    store: EzeywayStore,
    onOpenScanner: () -> Unit
) {
    val state = store.state
    val isDark = state.darkMode
    val savedOffers = state.offers.filter { it.savedByUser }
    val claimedOffers = state.offers.filter { it.claimedByUser }
    val claimedCount = claimedOffers.size
    var dealAlertsEnabled by remember { mutableStateOf(true) }
    var showSavedOffersSheet by remember { mutableStateOf(false) }
    var showClaimedQrSheet by remember { mutableStateOf(false) }
    var showLoyaltySheet by remember { mutableStateOf(false) }
    var showLocationRadiusSheet by remember { mutableStateOf(false) }
    var showRateAppDialog by remember { mutableStateOf(false) }
    var appStarRating by remember { mutableStateOf(5) }
    var appFeedbackNote by remember { mutableStateOf("") }

    val isNepali = state.languageRegion.contains("Nepali", ignoreCase = true) ||
        state.languageRegion.contains("नेपाली")
    val canvasBg = if (isDark) AccountCanvasDark else AccountCanvasLight
    val cardBg = if (isDark) AccountCardDark else Color.White
    val iconTint = if (isDark) EzeywayColors.DarkPrimary else AccountPurple
    val titleColor = if (isDark) Color.White else Color(0xFF111827)
    val subtitleColor = if (isDark) Color(0xFF94A3B8) else AccountSubtitleLight
    val dividerColor = if (isDark) Color(0xFF334155) else AccountHeaderBorderLight

    UserShell(
        store = store,
        activeTab = ScreenId.USER_PROFILE,
        onOpenScanner = onOpenScanner,
        customTopBar = { onOpenSearch, onOpenNotifications, hasUnread ->
            Surface(
                color = if (isDark) AccountCardDark else Color.White,
                contentColor = titleColor
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { store.goBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = titleColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "My Account",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else AccountCircleBtnLight)
                                .clickable(onClick = onOpenSearch),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = titleColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else AccountCircleBtnLight)
                                .clickable(onClick = onOpenNotifications),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = titleColor,
                                modifier = Modifier.size(19.dp)
                            )
                            if (hasUnread) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-7).dp, y = 7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                        .border(1.5.dp, if (isDark) AccountCardDark else AccountCircleBtnLight, CircleShape)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(canvasBg),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // User Details Card
            item {
                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = ezeywayPhotoPainter("avatar_user"),
                            contentDescription = state.user.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(2.dp, AccountPurple, CircleShape)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = state.user.name.ifBlank { "Ezeyway User" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.user.handle} · ${state.userAreaLabel.ifBlank { state.user.district }}",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.user.countryCode} ${state.user.phone}",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0x3315803D) else Color(0xFFDCFCE7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D))
                                )
                                Text(
                                    text = "Verified",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Compact Top Summary Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatPill(
                        text = "$claimedCount Claimed QR",
                        isDark = isDark,
                        cardBg = cardBg,
                        accentColor = iconTint,
                        borderColor = dividerColor,
                        onClick = { showClaimedQrSheet = true }
                    )
                    SummaryStatPill(
                        text = "${savedOffers.size} Saved Deals",
                        isDark = isDark,
                        cardBg = cardBg,
                        accentColor = iconTint,
                        borderColor = dividerColor,
                        onClick = { showSavedOffersSheet = true }
                    )
                    SummaryStatPill(
                        text = "${state.loyaltyCard.stamps}/${state.loyaltyCard.goal} Stamps",
                        isDark = isDark,
                        cardBg = cardBg,
                        accentColor = iconTint,
                        borderColor = dividerColor,
                        onClick = { showLoyaltySheet = true }
                    )
                }
            }

            // Section 1 Card: Activity & Rewards
            item {
                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    AccountMenuRow(
                        icon = Icons.Outlined.ConfirmationNumber,
                        iconTint = iconTint,
                        title = "Claimed QR History",
                        subtitle = "View active & redeemed deal vouchers",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        onClick = { showClaimedQrSheet = true }
                    )
                    AccountRowSpacer()
                    AccountMenuRow(
                        icon = Icons.Outlined.Loyalty,
                        iconTint = iconTint,
                        title = "Loyalty Stamp Card",
                        subtitle = "${state.loyaltyCard.rewardTitle} · ${state.loyaltyCard.stamps}/${state.loyaltyCard.goal} stamps",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) Color(0xFF312E81) else AccountPurpleSoft
                                ) {
                                    Text(
                                        text = "${state.loyaltyCard.stamps}/${state.loyaltyCard.goal}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = iconTint,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = subtitleColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        onClick = { showLoyaltySheet = true }
                    )
                    AccountRowSpacer()
                    AccountMenuRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        iconTint = iconTint,
                        title = "Saved Offers",
                        subtitle = "Manage your bookmarked local deals (${savedOffers.size} saved)",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        onClick = { showSavedOffersSheet = true }
                    )
                }
            }

            // Section 2: Discovery & Nearby
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Discovery & Nearby",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                        AccountMenuRow(
                            icon = Icons.Outlined.Explore,
                            iconTint = iconTint,
                            title = "Nearby Stores Map",
                            subtitle = "Explore open stores & flash reels near you",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { store.navigate(ScreenId.USER_MARKETS) }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.LocationOn,
                            iconTint = iconTint,
                            title = "Location & Radius",
                            subtitle = "${state.userAreaLabel.ifBlank { state.user.district }} · Within ${state.userRadiusKm} km",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { showLocationRadiusSheet = true }
                        )
                    }
                }
            }

            // Section 3: Preferences & Settings
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Preferences & Settings",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                        AccountMenuRow(
                            icon = Icons.Outlined.DarkMode,
                            iconTint = iconTint,
                            title = "Dark Mode",
                            subtitle = "Switch between light & midnight surfaces",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                Switch(
                                    checked = state.darkMode,
                                    onCheckedChange = { store.toggleDarkMode() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AccountPurple,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFD1D5DB),
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            },
                            onClick = { store.toggleDarkMode() }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.Language,
                            iconTint = iconTint,
                            title = "Language",
                            subtitle = "Choose your preferred language",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                CompactEnNpPillSwitch(
                                    isNepali = isNepali,
                                    isDark = isDark,
                                    onToggle = { nextNepali ->
                                        store.setLanguageRegion(
                                            if (nextNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                        )
                                    }
                                )
                            },
                            onClick = {
                                store.setLanguageRegion(
                                    if (!isNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                )
                            }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.NotificationsActive,
                            iconTint = iconTint,
                            title = "Deal Alerts & Notifications",
                            subtitle = "Manage flash drop alerts & reminders",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                Switch(
                                    checked = dealAlertsEnabled,
                                    onCheckedChange = { enabled ->
                                        dealAlertsEnabled = enabled
                                        store.showToast(
                                            if (enabled) "Flash deal alerts enabled"
                                            else "Flash deal alerts muted"
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AccountPurple,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFD1D5DB),
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            },
                            onClick = {
                                dealAlertsEnabled = !dealAlertsEnabled
                                store.showToast(
                                    if (dealAlertsEnabled) "Flash deal alerts enabled"
                                    else "Flash deal alerts muted"
                                )
                            }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.StarOutline,
                            iconTint = iconTint,
                            title = "Rate App",
                            subtitle = "Share your Ezeyway experience",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { showRateAppDialog = true }
                        )
                    }
                }
            }

            // Bottom Standalone Logout Card
            item {
                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { store.signOut() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                            contentDescription = "Logout",
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Logout",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = subtitleColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Claimed QR History Bottom Sheet
    if (showClaimedQrSheet) {
        var remoteVouchers by remember { mutableStateOf<List<RemoteVoucherDto>>(emptyList()) }
        var loadingVouchers by remember { mutableStateOf(true) }
        LaunchedEffect(showClaimedQrSheet) {
            loadingVouchers = true
            store.marketplaceApi.fetchMyVouchers().onSuccess { remoteVouchers = it }
            loadingVouchers = false
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showClaimedQrSheet = false },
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
                                    showClaimedQrSheet = false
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
                            showClaimedQrSheet = false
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
                                    showClaimedQrSheet = false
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

    // Saved Offers Bottom Sheet
    if (showSavedOffersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSavedOffersSheet = false },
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
                                    showSavedOffersSheet = false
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

    // Loyalty Stamp Card Modal
    if (showLoyaltySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLoyaltySheet = false },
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
                        showLoyaltySheet = false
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

    // Location & Radius Selector Sheet
    if (showLocationRadiusSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLocationRadiusSheet = false },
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
                    text = "Location & Distance Radius",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(
                    text = "Current area: ${state.userAreaLabel.ifBlank { state.user.district }}",
                    fontSize = 13.sp,
                    color = subtitleColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 3, 5, 10).forEach { r ->
                        val selected = state.userRadiusKm == r
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) AccountPurple else canvasBg,
                            border = BorderStroke(1.dp, if (selected) AccountPurple else dividerColor),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { store.setUserRadiusKm(r) }
                        ) {
                            Text(
                                text = "$r km",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else titleColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 8.dp).wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        showLocationRadiusSheet = false
                        store.openLocationPicker()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Change Map Location Pin", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // 5-Star Quick Feedback Dialog
    if (showRateAppDialog) {
        AlertDialog(
            onDismissRequest = { showRateAppDialog = false },
            containerColor = cardBg,
            title = {
                Text("Rate Ezeyway", fontWeight = FontWeight.Bold, color = titleColor)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How is your local deal discovery experience?", fontSize = 13.sp, color = subtitleColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { appStarRating = star },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= appStarRating) Color(0xFFF59E0B) else dividerColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = appFeedbackNote,
                        onValueChange = { appFeedbackNote = it },
                        label = { Text("Optional feedback") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRateAppDialog = false
                        store.showToast("Thanks for your $appStarRating-star feedback!")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White)
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRateAppDialog = false }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
    }
}

@Composable
private fun SummaryStatPill(
    text: String,
    isDark: Boolean,
    cardBg: Color,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun AccountGroupCard(
    cardBg: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun AccountRowSpacer() {
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color,
    subtitleColor: Color,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactEnNpPillSwitch(
    isNepali: Boolean,
    isDark: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val activeColor = if (isDark) EzeywayColors.DarkPrimary else AccountPurple
    val inactiveColor = if (isDark) Color(0xFF94A3B8) else AccountSubtitleLight
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EN",
            fontSize = 11.sp,
            fontWeight = if (!isNepali) FontWeight.Bold else FontWeight.Medium,
            color = if (!isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(false) }
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(AccountPurple)
                .clickable { onToggle(!isNepali) }
                .padding(2.dp),
            contentAlignment = if (isNepali) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = "NP",
            fontSize = 11.sp,
            fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Medium,
            color = if (isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(true) }
        )
    }
}
