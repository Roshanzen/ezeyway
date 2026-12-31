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

internal enum class VendorSettingsTab(val label: String, val icon: ImageVector) {
    STOREFRONT("Storefront", Icons.Outlined.Storefront),
    LOCATION_HOURS("Location", Icons.Outlined.LocationOn),
    ACCOUNT_APP("Account", Icons.Outlined.Tune)
}

internal data class MediaPreset(val key: String, val label: String)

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
            VendorStoreHeaderAndTabs(
                store = store,
                draftStore = draftStore,
                storeName = storeName,
                logoUrl = logoUrl,
                merchantCode = merchantCode,
                isProfileComplete = isProfileComplete,
                isOpen = isOpen,
                activeTab = activeTab,
                isDark = isDark,
                cardBg = cardBg,
                secondaryBg = secondaryBg,
                borderColor = borderColor,
                primaryText = primaryText,
                mutedText = mutedText,
                brandAccent = brandAccent,
                brandButton = brandButton,
                softTint = softTint,
                onEditLogo = { activeMediaPicker = "logo" },
                onToggleStoreOpen = { isOpen = it },
                onSelectTab = { activeTab = it }
            )

            when (activeTab) {
                VendorSettingsTab.STOREFRONT -> {
                    VendorStorefrontTabContent(
                        storeName = storeName,
                        category = category,
                        shortDescription = shortDescription,
                        phoneNumber = phoneNumber,
                        logoUrl = logoUrl,
                        coverImageUrl = coverImageUrl,
                        initials = draftStore.initials(),
                        canvasBg = canvasBg,
                        cardBg = cardBg,
                        secondaryBg = secondaryBg,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        brandAccent = brandAccent,
                        brandButton = brandButton,
                        softTint = softTint,
                        fieldColors = fieldColors,
                        onPickLogo = { activeMediaPicker = "logo" },
                        onPickCover = { activeMediaPicker = "cover" },
                        onStoreNameChange = { storeName = it },
                        onCategoryChange = { category = it },
                        onShortDescriptionChange = { shortDescription = it },
                        onPhoneNumberChange = { phoneNumber = it }
                    )
                }

                VendorSettingsTab.LOCATION_HOURS -> {
                    VendorLocationTabContent(
                        store = store,
                        scope = scope,
                        locationProvider = locationProvider,
                        storeName = storeName,
                        latitude = latitude,
                        longitude = longitude,
                        locality = locality,
                        district = district,
                        landmark = landmark,
                        openingHours = openingHours,
                        showReachRing = showReachRing,
                        isDark = isDark,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        brandAccent = brandAccent,
                        brandButton = brandButton,
                        softTint = softTint,
                        fieldColors = fieldColors,
                        onCoordinatesChange = { lat, lng ->
                            latitude = lat
                            longitude = lng
                        },
                        onClearCoordinates = {
                            latitude = null
                            longitude = null
                        },
                        onShowReachRingChange = { showReachRing = it },
                        onLocalityChange = { locality = it },
                        onDistrictChange = { district = it },
                        onLandmarkChange = { landmark = it },
                        onOpeningHoursChange = { openingHours = it }
                    )
                }

                VendorSettingsTab.ACCOUNT_APP -> {
                    VendorAccountTabContent(
                        store = store,
                        state = state,
                        draftStoreName = draftStore.storeName,
                        isDark = isDark,
                        isNepali = isNepali,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        brandAccent = brandAccent,
                        brandButton = brandButton
                    )
                }
            }
        }
    }

    if (activeMediaPicker != null) {
        VendorMediaPickerSheet(
            activeMediaPicker = activeMediaPicker!!,
            logoUrl = logoUrl,
            coverImageUrl = coverImageUrl,
            initials = draftStore.initials(),
            logoPresets = logoPresets,
            coverPresets = coverPresets,
            cardBg = cardBg,
            borderColor = borderColor,
            primaryText = primaryText,
            mutedText = mutedText,
            brandAccent = brandAccent,
            brandButton = brandButton,
            softTint = softTint,
            onPickLogoFromDevice = { pickLogoFromDevice() },
            onPickCoverFromDevice = { pickCoverFromDevice() },
            onSelectLogoPreset = { logoUrl = it },
            onSelectCoverPreset = { coverImageUrl = it },
            onDismiss = { activeMediaPicker = null }
        )
    }
}
