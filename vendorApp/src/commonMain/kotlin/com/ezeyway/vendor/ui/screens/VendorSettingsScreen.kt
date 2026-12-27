@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.formatLatLng
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.model.MarketCategory
import com.ezeyway.shared.model.ScreenId
import com.ezeyway.shared.model.VendorStore
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.platform.rememberPlatformImagePicker
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.launch

private data class MediaPreset(val key: String, val label: String)

private val coverPresets = listOf(
    MediaPreset("offer_bakery", "Bakery Counter"),
    MediaPreset("offer_tea", "Tea & Chiya"),
    MediaPreset("offer_grocery", "Organic Market"),
    MediaPreset("offer_fashion", "Boutique Studio"),
    MediaPreset("story_cafe", "Cafe Lounge")
)

private val logoPresets = listOf(
    MediaPreset("avatar_bakery", "Bakery Badge"),
    MediaPreset("avatar_tea", "Chiya Emblem"),
    MediaPreset("offer_grocery", "Fresh Leaf"),
    MediaPreset("offer_fashion", "Studio Crest")
)

@Composable
fun VendorSettingsScreen(store: EzeywayStore, onOpenScanner: () -> Unit = {}) {
    val state = store.state
    val isDark = state.darkMode
    val vendor = state.vendorStore
    val scope = rememberCoroutineScope()
    val locationProvider = rememberLocationProvider()

    var storeName by remember(vendor.storeName) { mutableStateOf(vendor.storeName) }
    var category by remember(vendor.category) {
        mutableStateOf(
            MarketCategory.entries.firstOrNull { it.label.equals(vendor.category, ignoreCase = true) }
                ?: state.businessSettings.category
        )
    }
    var shortDescription by remember(vendor.shortDescription) { mutableStateOf(vendor.shortDescription) }
    var phoneNumber by remember(vendor.phoneNumber) { mutableStateOf(vendor.phoneNumber) }
    var logoUrl by remember(vendor.logoUrl) { mutableStateOf(vendor.logoUrl) }
    var coverImageUrl by remember(vendor.coverImageUrl) { mutableStateOf(vendor.coverImageUrl) }
    var latitude by remember(vendor.latitude) { mutableStateOf(vendor.latitude) }
    var longitude by remember(vendor.longitude) { mutableStateOf(vendor.longitude) }
    var locality by remember(vendor.locality) { mutableStateOf(vendor.locality) }
    var district by remember(vendor.district) { mutableStateOf(vendor.district) }
    var landmark by remember(vendor.landmark) { mutableStateOf(vendor.landmark) }
    var isOpen by remember(vendor.isOpen) { mutableStateOf(vendor.isOpen) }

    var fetchingGps by remember { mutableStateOf(false) }
    var activeMediaPicker by remember { mutableStateOf<String?>(null) } // "cover" or "logo"

    val pickCoverFromDevice = rememberPlatformImagePicker { path ->
        coverImageUrl = path
        activeMediaPicker = null
    }
    val pickLogoFromDevice = rememberPlatformImagePicker { path ->
        logoUrl = path
        activeMediaPicker = null
    }

    val draftStore = VendorStore(
        id = vendor.id,
        storeName = storeName,
        category = category.label,
        shortDescription = shortDescription,
        phoneNumber = phoneNumber,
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
    val regions = listOf("English (Nepal)", "नेपाली (Nepali)", "English (US)")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VendorColors.BrandPurple,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
    )

    VendorShell(store = store, activeTab = ScreenId.BIZ_PROFILE, onOpenScanner = onOpenScanner) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Go Live & Store Profile",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1. Store Status & Live Readiness Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Store Status",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isOpen) "Open for customer QR redemptions" else "Paused — hidden from Customer App",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isOpen,
                            onCheckedChange = { next ->
                                isOpen = next
                                store.toggleStoreOpen()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VendorColors.BrandPurple,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                    }

                    // Live Readiness Status Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isProfileComplete) {
                            if (isDark) VendorColors.OpenPillBg else Color(0xFFDCFCE7)
                        } else {
                            if (isDark) EzeywayColors.DarkSecondaryContainer else VendorColors.PurpleTint
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isProfileComplete) VendorColors.OpenDotGreen else VendorColors.BrandPurple
                                    )
                            )
                            Text(
                                text = if (isProfileComplete) "Live on Customer App" else "Complete GPS & Cover to Go Live",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfileComplete) {
                                    if (isDark) Color.White else Color(0xFF15803D)
                                } else {
                                    if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple
                                }
                            )
                        }
                    }
                }
            }

            // 2. Storefront Visuals (Logo & Cover Banner)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Storefront Visuals",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                        // Full-width 150.dp height 14.dp rounded dashed cover upload box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) EzeywayColors.DarkSurface else VendorColors.Canvas)
                                .clickable { activeMediaPicker = "cover" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!coverImageUrl.isNullOrBlank()) {
                                StorePhotoImage(
                                    imageRef = coverImageUrl,
                                    fallbackKey = "offer_bakery",
                                    contentDescription = "Storefront Cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VendorColors.BrandPurple,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        Text("Edit Cover", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                val strokeColor = VendorColors.BrandPurple.copy(alpha = 0.5f)
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        color = strokeColor,
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                        )
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = "Upload cover",
                                        tint = VendorColors.BrandPurple,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(
                                        text = "Upload Storefront Cover Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple
                                    )
                                }
                            }
                        }

                        // Overlapping 64.dp Store Logo Avatar (2.dp #5B1EE6 border) + Camera Badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = 14.dp, y = 20.dp)
                                .size(68.dp)
                                .clickable { activeMediaPicker = "logo" }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) EzeywayColors.DarkCard else VendorColors.PurpleTint)
                                    .border(2.dp, VendorColors.BrandPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!logoUrl.isNullOrBlank()) {
                                    StorePhotoImage(
                                        imageRef = logoUrl,
                                        fallbackKey = "avatar_bakery",
                                        contentDescription = "Store Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = draftStore.initials(),
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(VendorColors.BrandPurple)
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Change Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tap the banner or logo badge to pick a custom photo or preset.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Business Details Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Business Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        label = { Text("Business Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(listOf(MarketCategory.FOOD_BAKERY, MarketCategory.TEA_COFFEE, MarketCategory.GROCERIES, MarketCategory.FASHION, MarketCategory.SERVICES)) { cat ->
                            val selected = category == cat
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) {
                                    if (isDark) EzeywayColors.DarkSecondaryContainer else VendorColors.ChipSelectedTint
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { category = cat }
                            ) {
                                Text(
                                    text = cat.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = shortDescription,
                        onValueChange = { shortDescription = it },
                        label = { Text("Short Store Description") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. GPS Store Locator Card (OyoPasal Style)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Store GPS Location",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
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
                                containerColor = VendorColors.BrandPurple,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            if (fetchingGps) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Use Current GPS",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Use Current GPS", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Interactive Map Preview (180.dp height, 14.dp rounded)
                    OyoPasalMapLocator(
                        latitude = latitude,
                        longitude = longitude,
                        locality = locality,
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
                            color = if (isDark) EzeywayColors.DarkSecondaryContainer else VendorColors.PurpleTint
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PinDrop,
                                    contentDescription = null,
                                    tint = if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = formatLatLng(latitude, longitude),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) EzeywayColors.DarkPrimary else VendorColors.BrandPurple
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = locality,
                            onValueChange = { locality = it },
                            label = { Text("Locality / Area") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text("District") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text("Landmark / Floor") },
                        placeholder = { Text("e.g. Ground Floor, Opp. Mandala Book Point") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 5. Save & Go Live CTA (Full-width solid #5B1EE6 stadium pill, 52.dp height)
            Button(
                onClick = {
                    store.saveVendorStoreProfile(
                        storeName = storeName,
                        category = category,
                        shortDescription = shortDescription,
                        phoneNumber = phoneNumber,
                        logoUrl = logoUrl,
                        coverImageUrl = coverImageUrl,
                        latitude = latitude,
                        longitude = longitude,
                        locality = locality,
                        district = district,
                        landmark = landmark,
                        isOpen = isOpen
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VendorColors.BrandPurple,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save & Publish Store Live", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // Secondary Preferences Card (preserving existing toggles & routes)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark appearance", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = state.darkMode,
                            onCheckedChange = { store.toggleDarkMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VendorColors.BrandPurple
                            )
                        )
                    }

                    Text("Language & Region", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regions.forEach { reg ->
                            val active = state.languageRegion == reg
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) VendorColors.ChipSelectedTint else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { store.setLanguageRegion(reg) }
                            ) {
                                Text(
                                    text = reg,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) VendorColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { store.navigate(ScreenId.BIZ_MARKETS) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, VendorColors.BrandPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Manage Owned Storefronts (${state.markets.count { it.ownedByBusiness }})",
                            color = VendorColors.BrandPurple,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = { store.signOut() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sign Out")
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
                    text = if (isCover) "Storefront Cover Photo" else "Store Logo Avatar",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = { if (isCover) pickCoverFromDevice() else pickLogoFromDevice() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VendorColors.BrandPurple,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    color = if (active) VendorColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant,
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
                        Text("Close", color = VendorColors.BrandPurple, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OyoPasalMapLocator(
    latitude: Double?,
    longitude: Double?,
    locality: String,
    onAdjustCoordinates: (Double, Double) -> Unit
) {
    val activeLat = latitude ?: 27.7154
    val activeLng = longitude ?: 85.3123
    val currentLatState by rememberUpdatedState(activeLat)
    val currentLngState by rememberUpdatedState(activeLng)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VendorColors.DarkHeaderCard)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val dx = (offset.x - size.width / 2f) / size.width
                    val dy = (offset.y - size.height / 2f) / size.height
                    val newLat = (currentLatState - dy * 0.012).coerceIn(27.60, 27.80)
                    val newLng = (currentLngState + dx * 0.015).coerceIn(85.20, 85.45)
                    onAdjustCoordinates(newLat, newLng)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val newLat = (currentLatState + dragAmount.y * 0.00004).coerceIn(27.60, 27.80)
                    val newLng = (currentLngState - dragAmount.x * 0.00004).coerceIn(85.20, 85.45)
                    onAdjustCoordinates(newLat, newLng)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grid = Color.White.copy(alpha = 0.09f)
            val avenue = Color(0xFF8B5CF6).copy(alpha = 0.28f)
            val shiftX = (((activeLng - 85.3123) * 1800.0).toFloat() % 48f)
            val shiftY = (((activeLat - 27.7154) * 1800.0).toFloat() % 48f)

            for (i in -1..9) {
                val x = i * 48f - shiftX
                drawLine(if (i % 3 == 0) avenue else grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = if (i % 3 == 0) 3f else 1.2f)
            }
            for (i in -1..6) {
                val y = i * 44f + shiftY
                drawLine(if (i % 2 == 0) avenue else grid, Offset(0f, y), Offset(size.width, y), strokeWidth = if (i % 2 == 0) 3f else 1.2f)
            }
        }

        // Center #5B1EE6 Pin Marker
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = VendorColors.BrandPurple,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (latitude != null) locality.ifBlank { "Shop Pin" } else "Tap or Drag Pin",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(VendorColors.OpenDotGreen)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = "Drag map or tap to fine-tune shop pin",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
