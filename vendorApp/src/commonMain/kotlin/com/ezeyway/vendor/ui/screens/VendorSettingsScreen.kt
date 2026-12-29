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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.formatLatLng
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.model.MarketCategory
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.model.VendorStore
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.platform.rememberPlatformImagePicker
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.launch

private enum class VendorSettingsTab(val label: String, val icon: ImageVector) {
    STOREFRONT("Storefront", Icons.Outlined.Storefront),
    LOCATION_HOURS("Location", Icons.Outlined.LocationOn),
    ACCOUNT_APP("Account", Icons.Outlined.Tune)
}

private data class MediaPreset(val key: String, val label: String)

private val coverPresets = listOf(
    MediaPreset("offer_bakery", "Store Counter"),
    MediaPreset("offer_tea", "Cafe & Drinks"),
    MediaPreset("offer_grocery", "Market Shelf"),
    MediaPreset("offer_fashion", "Boutique Rack"),
    MediaPreset("story_cafe", "Indoor Lounge")
)

private val logoPresets = listOf(
    MediaPreset("avatar_bakery", "Store Badge"),
    MediaPreset("avatar_tea", "Leaf Emblem"),
    MediaPreset("offer_grocery", "Market Crest"),
    MediaPreset("offer_fashion", "Studio Mark")
)

@Composable
fun VendorSettingsScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val state = store.state
    val isDark = state.darkMode
    val vendor = state.vendorStore
    val scope = rememberCoroutineScope()
    val locationProvider = rememberLocationProvider()

    var activeTab by remember { mutableStateOf(VendorSettingsTab.STOREFRONT) }

    var storeName by remember(vendor.storeName) { mutableStateOf(vendor.storeName) }
    var category by remember(vendor.category) {
        mutableStateOf(
            MarketCategory.entries.firstOrNull { it.label.equals(vendor.category, ignoreCase = true) }
                ?: state.businessSettings.category
        )
    }
    var shortDescription by remember(vendor.shortDescription) { mutableStateOf(vendor.shortDescription) }
    var phoneNumber by remember(vendor.phoneNumber) {
        mutableStateOf(
            vendor.phoneNumber.removePrefix("+977").trim()
        )
    }
    var logoUrl by remember(vendor.logoUrl) { mutableStateOf(vendor.logoUrl) }
    var coverImageUrl by remember(vendor.coverImageUrl) { mutableStateOf(vendor.coverImageUrl) }
    var latitude by remember(vendor.latitude) { mutableStateOf(vendor.latitude) }
    var longitude by remember(vendor.longitude) { mutableStateOf(vendor.longitude) }
    var locality by remember(vendor.locality) { mutableStateOf(vendor.locality) }
    var district by remember(vendor.district) { mutableStateOf(vendor.district) }
    var landmark by remember(vendor.landmark) { mutableStateOf(vendor.landmark) }
    var openingHours by remember { mutableStateOf("08:00 AM - 08:00 PM") }
    var isOpen by remember(vendor.isOpen) { mutableStateOf(vendor.isOpen) }

    var fetchingGps by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showReachRing by remember { mutableStateOf(true) }
    var activeMediaPicker by remember { mutableStateOf<String?>(null) }

    val pickCoverFromDevice = rememberPlatformImagePicker { path ->
        coverImageUrl = path
        activeMediaPicker = null
        scope.launch {
            store.marketplaceApi.uploadImage(path).onSuccess { uploadedUrl ->
                coverImageUrl = uploadedUrl
                store.showToast("Cover photo uploaded")
            }.onFailure { err ->
                store.showToast(err.message ?: "Cover selected locally")
            }
        }
    }
    val pickLogoFromDevice = rememberPlatformImagePicker { path ->
        logoUrl = path
        activeMediaPicker = null
        scope.launch {
            store.marketplaceApi.uploadImage(path).onSuccess { uploadedUrl ->
                logoUrl = uploadedUrl
                store.showToast("Logo uploaded")
            }.onFailure { err ->
                store.showToast(err.message ?: "Logo selected locally")
            }
        }
    }

    val normalizedPhone = phoneNumber.filter { it.isDigit() }.take(10)
    val fullPhone = if (normalizedPhone.isNotEmpty()) "+977 $normalizedPhone" else ""
    val draftStore = VendorStore(
        id = vendor.id,
        storeName = storeName,
        category = category.label,
        shortDescription = shortDescription,
        phoneNumber = fullPhone,
        logoUrl = logoUrl,
        coverImageUrl = coverImageUrl,
        latitude = latitude,
        longitude = longitude,
        locality = locality,
        district = district,
        landmark = landmark,
        isOpen = isOpen
    )
    val isProfileComplete = draftStore.computeProfileComplete()
    val merchantCode = "#EZ-${vendor.id.filter { it.isLetterOrDigit() }.take(4).uppercase().ifBlank { "1048" }}"

    val brandAccent = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
    val brandButton = EzeywayColors.BrandPurple
    val canvasBg = if (isDark) EzeywayColors.DarkSurface else EzeywayColors.SurfaceLight
    val cardBg = if (isDark) EzeywayColors.DarkCard else EzeywayColors.CardLight
    val secondaryBg = if (isDark) EzeywayColors.DarkOutlineVariant else EzeywayColors.SurfaceLowLight
    val borderColor = if (isDark) EzeywayColors.DarkOutlineVariant else EzeywayColors.OutlineVariantLight
    val primaryText = if (isDark) EzeywayColors.DarkOnSurface else EzeywayColors.OnSurfaceLight
    val mutedText = if (isDark) EzeywayColors.DarkOnSurfaceVariant else EzeywayColors.OnSurfaceVariantLight
    val softTint = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = brandAccent,
        unfocusedBorderColor = borderColor,
        focusedLabelColor = brandAccent,
        unfocusedLabelColor = mutedText,
        focusedTextColor = primaryText,
        unfocusedTextColor = primaryText
    )

    val isNepali = state.languageRegion.contains("Nepali", ignoreCase = true) ||
        state.languageRegion.contains("नेपाली")

    VendorShell(
        store = store,
        activeTab = ScreenId.BIZ_PROFILE,
        onOpenScanner = onOpenScanner,
        bottomStickyBar = if (activeTab != VendorSettingsTab.ACCOUNT_APP) {
            {
                Surface(color = cardBg) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 1.dp, color = borderColor)
                        Button(
                            onClick = {
                                if (!isSaving) {
                                    isSaving = true
                                    store.saveVendorStoreProfile(
                                        storeName = storeName.ifBlank { vendor.storeName },
                                        category = category,
                                        shortDescription = shortDescription,
                                        phoneNumber = fullPhone,
                                        logoUrl = logoUrl,
                                        coverImageUrl = coverImageUrl,
                                        latitude = latitude,
                                        longitude = longitude,
                                        locality = locality,
                                        district = district,
                                        landmark = landmark,
                                        isOpen = isOpen
                                    )
                                    isSaving = false
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brandButton,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSaving) "Saving..." else "Save & Publish Live",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        } else null
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(canvasBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Compact Store Status Header Card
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
                            .clickable { activeMediaPicker = "logo" }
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
                                isOpen = next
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
                                .clickable { activeTab = tab }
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

            when (activeTab) {
                VendorSettingsTab.STOREFRONT -> {
                    // Card 1: Storefront Visuals (Side-by-side Logo + Cover Banner)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Storefront Visuals",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Left (~38%): Store Logo
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = canvasBg,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .weight(0.38f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { activeMediaPicker = "logo" }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!logoUrl.isNullOrBlank()) {
                                            StorePhotoImage(
                                                imageRef = logoUrl,
                                                fallbackKey = "avatar_bakery",
                                                contentDescription = "Store Logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(softTint),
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
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = cardBg,
                                            border = BorderStroke(1.dp, borderColor)
                                        ) {
                                            Text(
                                                text = "Change Logo",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "Store Logo",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 18.sp,
                                            color = primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "64x64px view",
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp,
                                            color = mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Right (~62%): Store Cover Banner
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = canvasBg,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { activeMediaPicker = "cover" }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(softTint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!coverImageUrl.isNullOrBlank()) {
                                                StorePhotoImage(
                                                    imageRef = coverImageUrl,
                                                    fallbackKey = "offer_bakery",
                                                    contentDescription = "Store Cover Banner",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Storefront,
                                                    contentDescription = null,
                                                    tint = brandAccent.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.White.copy(alpha = 0.94f),
                                                shadowElevation = 2.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PhotoCamera,
                                                        contentDescription = null,
                                                        tint = Color(0xFF111827),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Edit Cover",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF111827),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Store Cover Banner",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 18.sp,
                                            color = primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap banner to change photo",
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp,
                                            color = mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card 2: Store Identity
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Store Identity",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText
                            )

                            OutlinedTextField(
                                value = storeName,
                                onValueChange = { storeName = it },
                                label = { Text("Store Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Categories",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryText
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(MarketCategory.entries) { cat ->
                                        val selected = category == cat
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) brandButton else secondaryBg,
                                            border = if (selected) null else BorderStroke(1.dp, borderColor),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { category = cat }
                                        ) {
                                            Text(
                                                text = cat.label,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else primaryText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = shortDescription,
                                onValueChange = { shortDescription = it },
                                label = { Text("Short Bio / Tagline") },
                                placeholder = { Text("Describe what your store offers...") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { raw -> phoneNumber = raw.filter { it.isDigit() }.take(10) },
                                label = { Text("Customer Contact Phone") },
                                leadingIcon = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                                    ) {
                                        Text(
                                            text = "+977",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryText
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(20.dp)
                                                .background(borderColor)
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                VendorSettingsTab.LOCATION_HOURS -> {
                    // Card 1: Interactive GPS Map Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Store GPS Location",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (!fetchingGps) {
                                            fetchingGps = true
                                            scope.launch {
                                                val res = locationProvider.fetchCurrentLocation()
                                                fetchingGps = false
                                                res.onSuccess { geo ->
                                                    latitude = geo.latitude
                                                    longitude = geo.longitude
                                                    locality = geo.locality
                                                    district = geo.district
                                                    store.showToast("Pinned ${geo.locality} (${geo.sourceLabel})")
                                                }.onFailure { err ->
                                                    store.showToast(err.message ?: "Unable to get GPS location")
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = brandButton,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    if (fetchingGps) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.MyLocation,
                                            contentDescription = "Use Current GPS",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Use Current GPS",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            OyoPasalMapLocator(
                                latitude = latitude,
                                longitude = longitude,
                                locality = locality,
                                showReachRing = showReachRing,
                                borderColor = borderColor,
                                onAdjustCoordinates = { newLat, newLng ->
                                    latitude = newLat
                                    longitude = newLng
                                    val (inferredLocality, inferredDistrict) = inferKathmanduArea(newLat, newLng)
                                    locality = inferredLocality
                                    district = inferredDistrict
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = softTint
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PinDrop,
                                            contentDescription = null,
                                            tint = brandAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = formatLatLng(latitude, longitude),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandAccent
                                        )
                                    }
                                }
                                if (latitude != null && longitude != null) {
                                    Text(
                                        text = "Clear Pin",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VendorColors.ErrorRed,
                                        modifier = Modifier.clickable {
                                            latitude = null
                                            longitude = null
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "3 km Customer Reach Ring",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = showReachRing,
                                    onCheckedChange = { showReachRing = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = brandButton,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = borderColor,
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    }

                    // Card 2: Address & Operating Hours
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Address & Operating Hours",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = locality,
                                    onValueChange = { locality = it },
                                    label = { Text("Locality / Area") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = { district = it },
                                    label = { Text("District") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = landmark,
                                onValueChange = { landmark = it },
                                label = { Text("Street / Landmark / Floor") },
                                placeholder = { Text("e.g. Ground Floor, Main Chowk") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = openingHours,
                                onValueChange = { openingHours = it },
                                label = { Text("Opening Hours") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                VendorSettingsTab.ACCOUNT_APP -> {
                    // Grouped Account & App Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            VendorAccountRow(
                                icon = Icons.Outlined.Storefront,
                                iconTint = brandAccent,
                                title = "Manage Owned Storefronts",
                                subtitle = "Switch active store · ${storeName.ifBlank { "My Store" }}",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                onClick = { store.navigate(ScreenId.BIZ_MARKETS) }
                            )

                            VendorAccountRow(
                                icon = Icons.Outlined.DarkMode,
                                iconTint = brandAccent,
                                title = "Dark Mode",
                                subtitle = "Switch between light & dark merchant surfaces",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                trailing = {
                                    Switch(
                                        checked = state.darkMode,
                                        onCheckedChange = { store.toggleDarkMode() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = brandButton,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = borderColor,
                                            uncheckedBorderColor = Color.Transparent
                                        )
                                    )
                                },
                                onClick = { store.toggleDarkMode() }
                            )

                            VendorAccountRow(
                                icon = Icons.Outlined.Language,
                                iconTint = brandAccent,
                                title = "Language",
                                subtitle = "Choose interface language",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                trailing = {
                                    VendorCompactEnNpSwitch(
                                        isNepali = isNepali,
                                        activeColor = brandAccent,
                                        inactiveColor = mutedText,
                                        trackColor = brandButton,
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
                        }
                    }

                    // Standalone Sign Out Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { store.signOut() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = "Sign Out",
                                tint = brandAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Sign Out",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (activeMediaPicker != null) {
        val isCover = activeMediaPicker == "cover"
        val presets = if (isCover) coverPresets else logoPresets
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeMediaPicker = null },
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
                        .background(borderColor)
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
                    text = if (isCover) "Store Cover Banner" else "Store Logo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = primaryText
                )

                Button(
                    onClick = { if (isCover) pickCoverFromDevice() else pickLogoFromDevice() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brandButton,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Photo from Device", fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "Or select a storefront preset:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mutedText
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presets, key = { it.key }) { preset ->
                        val active = (if (isCover) coverImageUrl else logoUrl) == preset.key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) brandAccent else borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isCover) coverImageUrl = preset.key else logoUrl = preset.key
                                    activeMediaPicker = null
                                }
                                .padding(6.dp)
                        ) {
                            StorePhotoImage(
                                imageRef = preset.key,
                                fallbackKey = preset.key,
                                contentDescription = preset.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = preset.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (isCover) coverImageUrl = null else logoUrl = null
                            activeMediaPicker = null
                        }
                    ) {
                        Text(
                            text = if (isCover) "Remove Cover" else "Use Initials (${draftStore.initials()})",
                            color = VendorColors.ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = { activeMediaPicker = null }) {
                        Text("Close", color = brandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorAccountRow(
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
private fun VendorCompactEnNpSwitch(
    isNepali: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    trackColor: Color,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EN",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (!isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(false) }
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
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
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(true) }
        )
    }
}

@Composable
private fun OyoPasalMapLocator(
    latitude: Double?,
    longitude: Double?,
    locality: String,
    showReachRing: Boolean,
    borderColor: Color,
    onAdjustCoordinates: (Double, Double) -> Unit
) {
    val activeLat = latitude ?: 27.7154
    val activeLng = longitude ?: 85.3123

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
    ) {
        RealStreetMapView(
            centerLat = activeLat,
            centerLng = activeLng,
            zoom = 17,
            draggablePinLat = activeLat,
            draggablePinLng = activeLng,
            draggablePinLabel = if (latitude != null) locality.ifBlank { "Shop Pin" } else "Tap or drag shop pin",
            radiusMeters = if (showReachRing && latitude != null && longitude != null) 3000.0 else null,
            onPinDraggedOrTapped = { newLat, newLng ->
                onAdjustCoordinates(newLat, newLng)
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = "Tap or drag map to move storefront pin",
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
