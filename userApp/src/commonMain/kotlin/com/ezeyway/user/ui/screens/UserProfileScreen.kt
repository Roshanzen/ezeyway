package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Loyalty
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.decodeLocalImageBitmap
import com.ezeyway.shared.platform.processAndCropProfileImage
import com.ezeyway.shared.platform.rememberProfileMediaPicker
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.ui.components.EzeywayQrCodeView
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.launch

private val AccountCanvasLight = Color(0xFFF7F8FA)
private val AccountCanvasDark = Color(0xFF0F172A)
private val AccountCardDark = Color(0xFF1E293B)
private val AccountHeaderBorderLight = Color(0xFFECEEF2)
private val AccountCircleBtnLight = Color(0xFFF3F4F6)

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
    var showPhotoOptionsSheet by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editNameDraft by remember(state.user.name) { mutableStateOf(if (state.user.name.startsWith("+")) "" else state.user.name) }
    var editHandleDraft by remember(state.user.handle) { mutableStateOf(state.user.handle.removePrefix("@")) }

    val scope = rememberCoroutineScope()
    val mediaPicker = rememberProfileMediaPicker(
        onPicked = { pickedRef ->
            showPhotoOptionsSheet = false
            pendingCropUri = pickedRef
        },
        onPermissionDenied = { msg ->
            showPhotoOptionsSheet = false
            store.showToast(msg)
        }
    )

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
                ProfileHeaderCard(
                    user = state.user,
                    userAreaLabel = state.userAreaLabel,
                    isDark = isDark,
                    cardBg = cardBg,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    iconTint = iconTint,
                    dividerColor = dividerColor,
                    onOpenPhotoOptions = { showPhotoOptionsSheet = true },
                    onOpenEditProfile = { showEditProfileDialog = true }
                )
            }

            accountMenuSections(
                cardBg = cardBg,
                dividerColor = dividerColor,
                titleColor = titleColor,
                subtitleColor = subtitleColor,
                iconTint = iconTint,
                isDark = isDark,
                isNepali = isNepali,
                savedOffersCount = savedOffers.size,
                loyaltyRewardTitle = state.loyaltyCard.rewardTitle,
                loyaltyStamps = state.loyaltyCard.stamps,
                loyaltyGoal = state.loyaltyCard.goal,
                userAreaLabel = state.userAreaLabel,
                userRadiusKm = state.userRadiusKm,
                dealAlertsEnabled = dealAlertsEnabled,
                onDealAlertsChange = { dealAlertsEnabled = it },
                onOpenClaimedQr = { showClaimedQrSheet = true },
                onOpenLoyalty = { showLoyaltySheet = true },
                onOpenSavedOffers = { showSavedOffersSheet = true },
                onOpenNearby = { store.navigate(ScreenId.USER_MARKETS) },
                onOpenLocationRadius = { showLocationRadiusSheet = true },
                onToggleDarkMode = { store.toggleDarkMode() },
                onSetLanguageRegion = { store.setLanguageRegion(it) },
                onShowToast = { store.showToast(it) },
                onOpenRateApp = { showRateAppDialog = true },
                onSignOut = { store.signOut() }
            )
        }
    }

    if (showClaimedQrSheet) {
        ClaimedQrHistorySheet(
            store = store,
            claimedCount = claimedCount,
            claimedOffers = claimedOffers,
            cardBg = cardBg,
            canvasBg = canvasBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            iconTint = iconTint,
            onDismiss = { showClaimedQrSheet = false }
        )
    }

    if (showSavedOffersSheet) {
        SavedOffersSheet(
            store = store,
            savedOffers = savedOffers,
            cardBg = cardBg,
            canvasBg = canvasBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            onDismiss = { showSavedOffersSheet = false }
        )
    }

    if (showLoyaltySheet) {
        LoyaltyStampSheet(
            store = store,
            state = state,
            cardBg = cardBg,
            canvasBg = canvasBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            iconTint = iconTint,
            onDismiss = { showLoyaltySheet = false }
        )
    }

    if (showLocationRadiusSheet) {
        LocationRadiusSheet(
            store = store,
            state = state,
            cardBg = cardBg,
            canvasBg = canvasBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            onDismiss = { showLocationRadiusSheet = false }
        )
    }

    if (showRateAppDialog) {
        RateAppDialog(
            store = store,
            cardBg = cardBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            onDismiss = { showRateAppDialog = false }
        )
    }

    if (showPhotoOptionsSheet) {
        PhotoOptionsSheet(
            store = store,
            scope = scope,
            onLaunchCamera = { mediaPicker.launchCamera() },
            onLaunchGallery = { mediaPicker.launchGallery() },
            hasAvatar = !state.user.avatarUrl.isNullOrBlank(),
            cardBg = cardBg,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            iconTint = iconTint,
            onDismiss = { showPhotoOptionsSheet = false }
        )
    }

    if (pendingCropUri != null) {
        CropProfilePhotoDialog(
            store = store,
            scope = scope,
            cropUri = pendingCropUri!!,
            cardBg = cardBg,
            canvasBg = canvasBg,
            dividerColor = dividerColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            iconTint = iconTint,
            onDismiss = { pendingCropUri = null }
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            store = store,
            scope = scope,
            initialName = if (state.user.name.startsWith("+")) "" else state.user.name,
            initialHandle = state.user.handle.removePrefix("@"),
            cardBg = cardBg,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            onDismiss = { showEditProfileDialog = false }
        )
    }
}