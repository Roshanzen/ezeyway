package com.ezeyway.shared.state

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.auth.OtpChallengeResponse
import com.ezeyway.shared.auth.OtpVerifyResponse
import com.ezeyway.shared.auth.VendorAccessPayload
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LAT
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LNG
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.model.*
import com.ezeyway.shared.network.ApiAuthSession
import com.ezeyway.shared.network.EzeywayApiConfig
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.platform.CachedUserGeo
import com.ezeyway.shared.platform.LocalUserGeoCache
import com.ezeyway.shared.platform.LocalVendorStoreSync
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.futureIsoTimestamp

fun EzeywayStore.dismissBusinessOnboarding() {
    businessOnboardingOpen = false
}

fun EzeywayStore.completeBusinessOnboarding(
    businessName: String,
    category: MarketCategory,
    district: String,
    logoCode: String,
    phone: String
) {
    val cleanName = businessName.trim()
    if (cleanName.isEmpty()) return
    val cleanDistrict = district.trim().ifEmpty { "Kathmandu" }
    val cleanPhone = phone.trim().ifEmpty { state.user.phone }
    val cleanLogo = logoCode.trim().uppercase().take(3).ifEmpty {
        cleanName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "EZ" }
    }
    val cleanHandle = "@" + cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16)
    val photoKey = when (category) {
        MarketCategory.BOOKS_STATIONERY -> "offer_service"
        MarketCategory.FOOD_BAKERY -> "avatar_bakery"
        MarketCategory.TEA_COFFEE -> "avatar_tea"
        MarketCategory.GROCERIES -> "offer_grocery"
        MarketCategory.FASHION -> "offer_fashion"
        MarketCategory.SERVICES -> "offer_service"
    }
    val newMarketId = nextId("mkt")
    val newMarket = Market(
        id = newMarketId,
        code = "STORE #EZ-$idCounter",
        name = cleanName,
        category = category,
        neighborhood = cleanDistrict,
        address = "Mandala Lane, $cleanDistrict",
        distanceKm = 0.3,
        etaMinutes = 10,
        verified = true,
        photoKey = photoKey,
        opens = "8:00 AM",
        closes = "8:00 PM",
        badge = "Open Now",
        rating = 5.0,
        reviewCount = 0,
        ownedByBusiness = true,
        highlightDeal = "$cleanName · New"
    )

    businessOnboardingOpen = false
    state = state.copy(
        hasBusinessProfile = true,
        role = UserRole.BUSINESS,
        activeScreen = ScreenId.BIZ_INSIGHTS,
        screenHistory = emptyList(),
        selectedMarketId = newMarketId,
        markets = listOf(newMarket) + state.markets,
        businessSettings = state.businessSettings.copy(
            businessName = cleanName,
            handle = cleanHandle,
            category = category,
            district = cleanDistrict,
            phone = cleanPhone,
            logoCode = cleanLogo,
            storeOpen = true
        )
    )
    showToast("Business profile created!")
}

fun EzeywayStore.toggleStoreOpen() {
    val nextOpen = !state.businessSettings.storeOpen
    val updatedVendor = state.vendorStore.copy(isOpen = nextOpen)
    state = state.copy(
        businessSettings = state.businessSettings.copy(storeOpen = nextOpen),
        vendorStore = updatedVendor,
        markets = state.markets.map { m ->
            if (m.id == updatedVendor.id) m.copy(isOpen = nextOpen) else m
        }
    )
    LocalVendorStoreSync.saveVendorStore(updatedVendor)
    showToast(if (nextOpen) "Storefront is now OPEN" else "Storefront PAUSED")
}


fun EzeywayStore.saveMarket(name: String, category: MarketCategory, address: String, opens: String, closes: String) {
    val editingId = state.editingMarketId
    val cleanDistrict = address.trim().split(",").lastOrNull()?.trim().orEmpty().ifEmpty { "Kathmandu" }
    val photoKey = when (category) {
        MarketCategory.BOOKS_STATIONERY -> "offer_service"
        MarketCategory.FOOD_BAKERY -> "avatar_bakery"
        MarketCategory.TEA_COFFEE -> "avatar_tea"
        MarketCategory.GROCERIES -> "offer_grocery"
        MarketCategory.FASHION -> "offer_fashion"
        MarketCategory.SERVICES -> "offer_service"
    }
    if (editingId != null) {
        state = state.copy(
            markets = state.markets.map { m ->
                if (m.id == editingId) m.copy(name = name.trim(), category = category, address = address.trim(), opens = opens, closes = closes, photoKey = photoKey) else m
            },
            editingMarketId = null,
            activeScreen = ScreenId.BIZ_MARKETS
        )
        showToast("Storefront updated")
    } else {
        val newId = nextId("mkt")
        val newMarket = Market(
            id = newId,
            code = "STORE #EZ-$idCounter",
            name = name.trim(),
            category = category,
            neighborhood = cleanDistrict,
            address = address.trim(),
            distanceKm = 0.2,
            etaMinutes = 8,
            verified = true,
            photoKey = photoKey,
            opens = opens,
            closes = closes,
            badge = "Open Now",
            rating = 5.0,
            reviewCount = 0,
            ownedByBusiness = true,
            highlightDeal = "${name.trim()} · New"
        )
        state = state.copy(
            markets = listOf(newMarket) + state.markets,
            selectedMarketId = newId,
            activeScreen = ScreenId.BIZ_MARKETS
        )
        showToast("New storefront published!")
    }
}


fun EzeywayStore.updateBusinessSettings(
    requireQr: Boolean,
    alerts: Boolean,
    businessName: String = state.businessSettings.businessName,
    category: MarketCategory = state.businessSettings.category,
    district: String = state.businessSettings.district,
    phone: String = state.businessSettings.phone,
    logoCode: String = state.businessSettings.logoCode
) {
    val cleanName = businessName.trim().ifEmpty { state.businessSettings.businessName }
    state = state.copy(
        businessSettings = state.businessSettings.copy(
            businessName = cleanName,
            category = category,
            district = district.trim().ifEmpty { state.businessSettings.district },
            phone = phone.trim().ifEmpty { state.businessSettings.phone },
            logoCode = logoCode.trim().uppercase().take(3).ifEmpty { state.businessSettings.logoCode },
            requireQrForReview = requireQr,
            instantReviewAlerts = alerts
        )
    )
}

fun EzeywayStore.saveVendorStoreProfile(
    storeName: String,
    category: MarketCategory,
    shortDescription: String,
    phoneNumber: String,
    logoUrl: String?,
    coverImageUrl: String?,
    latitude: Double?,
    longitude: Double?,
    locality: String,
    district: String,
    landmark: String,
    isOpen: Boolean
) {
    val cleanName = storeName.trim().ifEmpty { state.vendorStore.storeName }
    val cleanPhone = phoneNumber.trim()
    val cleanDesc = shortDescription.trim()
    val cleanLocality = locality.trim()
    val cleanDistrict = district.trim().ifEmpty { "Kathmandu" }
    val cleanLandmark = landmark.trim()
    val draft = VendorStore(
        id = state.vendorStore.id,
        storeName = cleanName,
        category = category.label,
        shortDescription = cleanDesc,
        phoneNumber = cleanPhone,
        logoUrl = logoUrl?.trim()?.takeIf { it.isNotEmpty() },
        coverImageUrl = coverImageUrl?.trim()?.takeIf { it.isNotEmpty() },
        latitude = latitude,
        longitude = longitude,
        locality = cleanLocality,
        district = cleanDistrict,
        landmark = cleanLandmark,
        isOpen = isOpen
    )
    val complete = draft.computeProfileComplete()
    val savedStore = draft.copy(isProfileComplete = complete)
    val newHandle = "@" + cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16).ifEmpty { "store" }

    applySyncedVendorStore(savedStore, categoryOverride = category, handleOverride = newHandle)
    LocalVendorStoreSync.saveVendorStore(savedStore)
    showToast(
        when {
            complete && savedStore.isOpen -> "Store saved & live on Ezeyway!"
            complete -> "Store saved (currently paused)"
            else -> "Saved! Complete GPS & cover photo to go live."
        }
    )
}

fun EzeywayStore.setUserRadiusKm(radiusKm: Int) {
    state = state.copy(userRadiusKm = radiusKm)
    lastOffersQueryUrl = EzeywayApiConfig.offersFeedUrl(
        state.userLatitude,
        state.userLongitude,
        radiusKm.toDouble(),
        state.userOrdering
    )
}

fun EzeywayStore.setUserOrdering(ordering: String) {
    state = state.copy(userOrdering = ordering)
    lastOffersQueryUrl = EzeywayApiConfig.offersFeedUrl(
        state.userLatitude,
        state.userLongitude,
        state.userRadiusKm.toDouble(),
        ordering
    )
}

fun EzeywayStore.dismissGpsBanner() {
    gpsBannerMessage = null
}

fun EzeywayStore.openLocationPicker() {
    locationPickerOpen = true
}

fun EzeywayStore.dismissLocationPicker() {
    locationPickerOpen = false
}

fun EzeywayStore.applyDefaultKathmanduFallback(reason: String = "Location permission denied. Showing Kathmandu Valley deals.") {
    updateUserCoordinates(
        latitude = DEFAULT_KATHMANDU_LAT,
        longitude = DEFAULT_KATHMANDU_LNG,
        locality = "Kathmandu Valley",
        district = "Kathmandu",
        fromGps = false,
        isFallback = true,
        accuracyMeters = null,
        silent = true
    )
    gpsBannerMessage = reason
}

fun EzeywayStore.updateUserCoordinates(
    latitude: Double,
    longitude: Double,
    locality: String? = null,
    district: String? = null,
    fromGps: Boolean = false,
    isFallback: Boolean = false,
    accuracyMeters: Int? = 15,
    silent: Boolean = false
) {
    val inferred = inferKathmanduArea(latitude, longitude)
    val cleanArea = locality?.trim()?.takeIf { it.isNotBlank() } ?: inferred.first
    val cleanCity = district?.trim()?.takeIf { it.isNotBlank() } ?: inferred.second
    val fullLabel = if (cleanArea.equals(cleanCity, ignoreCase = true)) cleanCity else "$cleanArea, $cleanCity"
    val newSaved = SavedLocation(
        id = "loc-${cleanArea.lowercase().replace(Regex("[^a-z0-9]"), "")}",
        areaName = cleanArea,
        city = cleanCity,
        latitude = latitude,
        longitude = longitude,
        isCurrentGps = fromGps
    )
    val updatedSaved = (listOf(newSaved) + state.savedLocations.filter { it.displayLabel != fullLabel }).take(5)

    state = state.copy(
        userLatitude = latitude,
        userLongitude = longitude,
        userAreaLabel = fullLabel,
        isUsingFallbackGps = isFallback,
        locationAccuracyMeters = accuracyMeters,
        savedLocations = updatedSaved,
        user = state.user.copy(district = cleanCity),
        markets = state.markets.map { m ->
            val sLat = m.latitude
            val sLng = m.longitude
            if (sLat != null && sLng != null) {
                val dist = calculateDistanceKm(latitude, longitude, sLat, sLng)
                m.copy(distanceKm = dist, etaMinutes = calculateEtaMinutes(dist))
            } else {
                m
            }
        }
    )
    if (!isFallback) {
        gpsBannerMessage = null
    }
    lastOffersQueryUrl = EzeywayApiConfig.offersFeedUrl(
        latitude,
        longitude,
        state.userRadiusKm.toDouble(),
        state.userOrdering
    )
    LocalUserGeoCache.save(CachedUserGeo(latitude, longitude, cleanArea, cleanCity, isFallback))
    if (!silent) {
        showToast("Discovering near $fullLabel")
    }
}

fun EzeywayStore.syncExternalVendorStoreIfChanged() {
    val external = LocalVendorStoreSync.loadVendorStore() ?: return
    if (external != state.vendorStore) {
        applySyncedVendorStore(external)
    }
}

internal fun EzeywayStore.applySyncedVendorStore(
    vendor: VendorStore,
    categoryOverride: MarketCategory? = null,
    handleOverride: String? = null
) {
    val resolvedCategory = categoryOverride
        ?: MarketCategory.entries.firstOrNull { it.label.equals(vendor.category, ignoreCase = true) }
        ?: state.businessSettings.category
    val distKm = if (vendor.latitude != null && vendor.longitude != null) {
        calculateDistanceKm(state.userLatitude, state.userLongitude, vendor.latitude, vendor.longitude)
    } else {
        0.4
    }
    val etaMin = calculateEtaMinutes(distKm)

    state = state.copy(
        vendorStore = vendor,
        businessSettings = state.businessSettings.copy(
            businessName = vendor.storeName,
            handle = handleOverride ?: state.businessSettings.handle,
            category = resolvedCategory,
            district = vendor.district,
            phone = vendor.phoneNumber,
            logoCode = vendor.initials(),
            storeOpen = vendor.isOpen
        ),
        markets = state.markets.map { market ->
            if (market.id == vendor.id) {
                market.copy(
                    name = vendor.storeName,
                    category = resolvedCategory,
                    neighborhood = listOf(vendor.locality, vendor.district).filter { it.isNotBlank() }.joinToString(", "),
                    address = vendor.landmark.ifBlank { vendor.locality },
                    distanceKm = distKm,
                    etaMinutes = etaMin,
                    photoKey = vendor.logoUrl ?: market.photoKey,
                    shortDescription = vendor.shortDescription,
                    phoneNumber = vendor.phoneNumber,
                    logoUrl = vendor.logoUrl,
                    coverImageUrl = vendor.coverImageUrl,
                    latitude = vendor.latitude,
                    longitude = vendor.longitude,
                    locality = vendor.locality,
                    district = vendor.district,
                    landmark = vendor.landmark,
                    isOpen = vendor.isOpen,
                    isProfileComplete = vendor.isProfileComplete,
                    badge = if (vendor.isOpen) "Open Now" else "Paused"
                )
            } else {
                market
            }
        }
    )
}
