package com.ezeyway.shared.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ezeyway.shared.data.EzeywaySeedData
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LAT
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LNG
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.model.*
import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.auth.AuthRepository
import com.ezeyway.shared.auth.OtpChallengeResponse
import com.ezeyway.shared.auth.OtpVerifyResponse
import com.ezeyway.shared.auth.VendorAccessPayload
import com.ezeyway.shared.network.ApiAuthSession
import com.ezeyway.shared.network.EzeywayApiConfig
import com.ezeyway.shared.network.MarketplaceApi
import com.ezeyway.shared.network.RemoteOfferDto
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.phase1.buildWhatsAppOfferMessage
import com.ezeyway.shared.platform.CachedUserGeo
import com.ezeyway.shared.platform.FavouriteStoreCache
import com.ezeyway.shared.platform.LocalUserGeoCache
import com.ezeyway.shared.platform.LocalVendorStoreSync
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.futureIsoTimestamp
import com.ezeyway.shared.platform.shareOfferText

class EzeywayStore(internal val defaultRole: UserRole = UserRole.USER) {
    init {
        SecureTokenStorage.configureScope(if (defaultRole == UserRole.BUSINESS) "vendor" else "user")
    }

    var state by mutableStateOf(EzeywaySeedData.createInitialState(defaultRole))
        internal set

    var toastMessage by mutableStateOf<String?>(null)
        internal set

    var businessOnboardingOpen by mutableStateOf(false)
        internal set

    var userSearchQuery by mutableStateOf("")
        internal set

    var apiSession by mutableStateOf<ApiAuthSession?>(null)
        internal set

    val authRepository: AuthRepository = AuthRepository()
    val marketplaceApi: MarketplaceApi = MarketplaceApi()

    var backendConnected by mutableStateOf(false)
        internal set

    var favouriteStoreIds by mutableStateOf<Set<String>>(FavouriteStoreCache.loadIds())
        internal set

    fun isFavouriteStore(storeId: String): Boolean = favouriteStoreIds.contains(storeId)

    fun toggleFavouriteStore(storeId: String, storeName: String) {
        val next = favouriteStoreIds.toMutableSet()
        val added = if (next.contains(storeId)) {
            next.remove(storeId)
            false
        } else {
            next.add(storeId)
            true
        }
        favouriteStoreIds = next
        FavouriteStoreCache.saveIds(next)
        showToast(if (added) "Added $storeName to favourites" else "Removed $storeName from favourites")
    }

    fun shareOfferOnWhatsApp(
        shopName: String,
        offerTitle: String,
        discountLabel: String,
        expiresLabel: String,
        area: String
    ) {
        val msg = buildWhatsAppOfferMessage(shopName, offerTitle, discountLabel, expiresLabel, area)
        val openedSheet = shareOfferText(msg)
        if (!openedSheet) {
            showToast("Copied")
        }
    }

    internal var syncGeneration: Long = 0L

    internal fun mapRemoteOfferToOffer(
        ro: RemoteOfferDto,
        fallbackPhotoKey: String = "offer_bakery",
        localImageOverride: String? = null
    ): Offer = Offer(
        id = ro.id,
        marketId = ro.storeId,
        template = OfferTemplate.FLASH,
        status = if (ro.status.equals("PAUSED", ignoreCase = true)) OfferStatus.ENDED else OfferStatus.LIVE,
        title = ro.title,
        description = "${ro.storeName} · ${ro.locality}, ${ro.district}",
        badgeLabel = ro.badgeLabel.ifBlank { "FLASH DEAL" },
        qrCode = ro.qrCode.ifBlank { "QR #EZ-LIVE" },
        qrSlug = ro.qrCode.lowercase(),
        scheduleLabel = ro.distanceLabel?.let { "$it · 10 min pickup" } ?: "Live now",
        validUntil = "Active in Django DB",
        rating = 0.0,
        reviewCount = ro.reviewsCount,
        likes = ro.likesCount,
        likedByUser = ro.likedByUser,
        savedByUser = false,
        claimedCount = 0,
        scansToday = 0,
        photoKey = if (ro.badgeLabel.contains("BOGO", ignoreCase = true)) "offer_tea" else fallbackPhotoKey,
        imageUrl = ro.imageUrl ?: localImageOverride,
        priceOriginal = if (ro.originalPrice.isNotBlank()) "NPR ${ro.originalPrice}" else null,
        priceCurrent = if (ro.dealPrice.isNotBlank()) "NPR ${ro.dealPrice}" else null,
        stockRemaining = ro.remainingSlots,
        stockTotal = ro.remainingSlots.coerceAtLeast(1)
    )

    suspend fun syncWithBackend() {
        val requestGen = ++syncGeneration
        val healthy = marketplaceApi.checkHealth().getOrDefault(false)
        if (requestGen != syncGeneration) return
        backendConnected = healthy
        if (!healthy) return

        if (defaultRole == UserRole.BUSINESS) {
            if (state.isAuthenticated) {
                refreshAuthenticatedProfile()
            }
            // Sync the authenticated merchant's own store so Dashboard never shows a previous vendor's cached store
            marketplaceApi.fetchVendorStore().onSuccess { remoteStore ->
                if (remoteStore != null) {
                    val cat = MarketCategory.entries.firstOrNull {
                        it.label.equals(remoteStore.category, ignoreCase = true)
                    } ?: state.businessSettings.category
                    val syncedVendor = state.vendorStore.copy(
                        id = remoteStore.id,
                        storeName = remoteStore.name.ifBlank { state.vendorStore.storeName },
                        category = remoteStore.category.ifBlank { cat.label },
                        shortDescription = remoteStore.description.ifBlank { state.vendorStore.shortDescription },
                        phoneNumber = remoteStore.phoneNumber.ifBlank { state.vendorStore.phoneNumber },
                        logoUrl = remoteStore.logoUrl ?: state.vendorStore.logoUrl,
                        coverImageUrl = remoteStore.coverImageUrl ?: state.vendorStore.coverImageUrl,
                        locality = remoteStore.locality.ifBlank { state.vendorStore.locality },
                        district = remoteStore.district.ifBlank { state.vendorStore.district },
                        latitude = remoteStore.latitude ?: state.vendorStore.latitude,
                        longitude = remoteStore.longitude ?: state.vendorStore.longitude,
                        isOpen = remoteStore.isOpen
                    )
                    applySyncedVendorStore(syncedVendor, categoryOverride = cat)
                }
            }
            // Vendor App MUST ONLY load strictly tenant-scoped offers from /api/v1/vendor/offers/.
            // Never fall back to the public customer offers feed (/api/v1/offers/).
            val vendorResult = marketplaceApi.fetchVendorOffers()
            if (requestGen != syncGeneration) return
            vendorResult.onSuccess { remoteOffers ->
                val currentStoreId = state.vendorStore.id.ifBlank { state.user.storeId.orEmpty() }
                val scopedOffers = remoteOffers.filter { currentStoreId.isBlank() || it.storeId == currentStoreId }
                val existingById = state.offers.associateBy { it.id }
                val mappedOffers = scopedOffers.map { ro ->
                    val prev = existingById[ro.id]
                    mapRemoteOfferToOffer(
                        ro = ro,
                        fallbackPhotoKey = prev?.photoKey ?: "offer_bakery",
                        localImageOverride = prev?.imageUrl
                    )
                }
                state = state.copy(offers = mappedOffers)

                // Sync real customer reviews for this vendor's store
                marketplaceApi.fetchReviews(storeId = currentStoreId.ifBlank { null }).onSuccess { remoteReviews ->
                    val mappedReviews = remoteReviews.map { rr ->
                        Review(
                            id = rr.id,
                            offerId = rr.offerId,
                            marketId = rr.storeId,
                            authorName = rr.customerName,
                            authorHandle = "@customer",
                            rating = rr.rating,
                            tags = emptyList(),
                            text = rr.comment,
                            qrCode = rr.qrToken,
                            timeAgo = rr.createdAt.take(10).ifBlank { "Verified" },
                            businessReply = rr.merchantReply,
                            repliedAt = if (rr.merchantReply != null) "Replied" else null
                        )
                    }
                    state = state.copy(reviews = mappedReviews)
                }
            }.onFailure { err ->
                // Clear only when unauthorized; keep confirmed offers on transient network hiccups
                if (err is AuthError.Unauthorized) {
                    state = state.copy(offers = emptyList())
                }
            }
            return
        }

        // Customer App uses the public nearby discovery endpoints with active coordinates and radius
        val activeRadius = state.userRadiusKm.toDouble().coerceAtLeast(1.0)
        val remoteStoresResult = marketplaceApi.fetchPublicStores(
            lat = state.userLatitude,
            lng = state.userLongitude,
            radiusKm = activeRadius
        )
        val remoteOffersResult = marketplaceApi.fetchPublicOffers(
            lat = state.userLatitude,
            lng = state.userLongitude,
            radiusKm = activeRadius
        )
        if (requestGen != syncGeneration) return

        var nextMarkets = state.markets
        var nextOffers = state.offers

        remoteStoresResult.onSuccess { remoteStores ->
            nextMarkets = remoteStores.map { rs ->
                val cat = MarketCategory.entries.firstOrNull {
                    it.label.equals(rs.category, ignoreCase = true)
                } ?: MarketCategory.FOOD_BAKERY
                Market(
                    id = rs.id,
                    code = "EZ-${rs.id.take(4).uppercase()}",
                    name = rs.name,
                    category = cat,
                    neighborhood = listOf(rs.locality, rs.district).filter { it.isNotBlank() }.joinToString(", "),
                    address = listOf(rs.locality, rs.district).filter { it.isNotBlank() }.joinToString(", "),
                    distanceKm = if (rs.latitude != null && rs.longitude != null) {
                        calculateDistanceKm(state.userLatitude, state.userLongitude, rs.latitude, rs.longitude)
                    } else 0.0,
                    etaMinutes = 8,
                    verified = true,
                    photoKey = when (cat) {
                        MarketCategory.TEA_COFFEE -> "offer_tea"
                        MarketCategory.GROCERIES -> "offer_grocery"
                        MarketCategory.FASHION -> "offer_fashion"
                        MarketCategory.SERVICES, MarketCategory.BOOKS_STATIONERY -> "offer_service"
                        MarketCategory.FOOD_BAKERY -> "offer_bakery"
                    },
                    logoUrl = rs.logoUrl,
                    coverImageUrl = rs.coverImageUrl,
                    opens = "08:00 AM",
                    closes = "08:00 PM",
                    badge = "LIVE",
                    rating = rs.rating,
                    reviewCount = rs.reviewsCount,
                    ownedByBusiness = false,
                    highlightDeal = "Live Flash Deals",
                    latitude = rs.latitude,
                    longitude = rs.longitude,
                    locality = rs.locality,
                    district = rs.district,
                    isOpen = rs.isOpen
                )
            }
        }

        remoteOffersResult.onSuccess { remoteOffers ->
            nextOffers = remoteOffers.map { ro -> mapRemoteOfferToOffer(ro) }
        }

        var nextReviews = state.reviews
        marketplaceApi.fetchReviews().onSuccess { remoteReviews ->
            nextReviews = remoteReviews.map { rr ->
                Review(
                    id = rr.id,
                    offerId = rr.offerId.ifBlank { nextOffers.firstOrNull { it.marketId == rr.storeId }?.id.orEmpty() },
                    marketId = rr.storeId,
                    authorName = rr.customerName.ifBlank { "Customer" },
                    authorHandle = "@customer",
                    rating = rr.rating.coerceIn(1, 5),
                    tags = listOf("Verified QR"),
                    text = rr.comment,
                    qrCode = rr.qrToken,
                    timeAgo = rr.createdAt.take(10).ifBlank { "Verified" },
                    businessReply = rr.merchantReply,
                    repliedAt = if (rr.merchantReply != null) "Replied" else null
                )
            }
        }

        state = state.copy(markets = nextMarkets, offers = nextOffers, reviews = nextReviews)
    }

    var gpsBannerMessage by mutableStateOf<String?>(null)
        internal set

    var locationPickerOpen by mutableStateOf(false)
        internal set

    var lastOffersQueryUrl by mutableStateOf(
        EzeywayApiConfig.offersFeedUrl(27.7120, 85.3136, 3.0, "distance")
    )
        internal set

    init {
        LocalUserGeoCache.load()?.let { cached ->
            updateUserCoordinates(
                latitude = cached.latitude,
                longitude = cached.longitude,
                locality = cached.areaName,
                district = cached.city,
                isFallback = cached.isFallback,
                silent = true
            )
        }
        LocalVendorStoreSync.loadVendorStore()?.let { synced ->
            applySyncedVendorStore(synced)
        }
    }

    internal var idCounter = 100

    internal fun nextId(prefix: String): String {
        idCounter += 1
        return "$prefix-$idCounter"
    }

    fun showToast(message: String) {
        toastMessage = message
    }

    fun dismissToast() {
        toastMessage = null
    }

    fun updateUserSearchQuery(query: String) {
        userSearchQuery = query
    }

    fun getMarket(marketId: String): Market? = state.markets.find { it.id == marketId }

    fun getOffer(offerId: String): Offer? = state.offers.find { it.id == offerId }


    fun setLanguageRegion(region: String) {
        state = state.copy(languageRegion = region)
        showToast("Region updated to $region")
    }

    fun setUserDistrict(district: String) {
        val clean = district.trim().ifEmpty { "Kathmandu" }
        state = state.copy(user = state.user.copy(district = clean))
        showToast("Location set to $clean")
    }


    fun toggleWebViewMode() {
        val next = !state.webViewMode
        state = state.copy(webViewMode = next)
        showToast(if (next) "Opened Ezeyway WebView" else "Returned to native app")
    }

    fun toggleDarkMode() {
        val next = !state.darkMode
        state = state.copy(darkMode = next)
    }

    fun navigate(screen: ScreenId, offerId: String? = null, marketId: String? = null, editingMarketId: String? = null, template: OfferTemplate? = null) {
        val history = if (state.activeScreen != screen && state.activeScreen != ScreenId.LOGIN) {
            (state.screenHistory + state.activeScreen).takeLast(12)
        } else {
            state.screenHistory
        }
        state = state.copy(
            activeScreen = screen,
            screenHistory = history,
            selectedOfferId = offerId ?: state.selectedOfferId,
            selectedMarketId = marketId ?: state.selectedMarketId,
            editingMarketId = editingMarketId,
            studioTemplate = template ?: state.studioTemplate
        )
    }

    fun goBack() {
        val prev = state.screenHistory.lastOrNull()
        if (prev != null) {
            state = state.copy(
                activeScreen = prev,
                screenHistory = state.screenHistory.dropLast(1)
            )
        } else {
            state = state.copy(
                activeScreen = if (state.role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED
            )
        }
    }

    fun openOfferDetail(offerId: String) {
        val offer = getOffer(offerId) ?: return
        val target = when (offer.template) {
            OfferTemplate.FLASH -> ScreenId.OFFER_FLASH
            OfferTemplate.BUNDLE -> ScreenId.OFFER_BUNDLE
            OfferTemplate.GRAND -> ScreenId.OFFER_GRAND
            OfferTemplate.LOYALTY -> ScreenId.OFFER_LOYALTY
        }
        navigate(target, offerId = offer.id)
    }

}
