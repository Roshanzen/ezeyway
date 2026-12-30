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

class EzeywayStore(private val defaultRole: UserRole = UserRole.USER) {
    init {
        SecureTokenStorage.configureScope(if (defaultRole == UserRole.BUSINESS) "vendor" else "user")
    }

    var state by mutableStateOf(EzeywaySeedData.createInitialState(defaultRole))
        private set

    var toastMessage by mutableStateOf<String?>(null)
        private set

    var businessOnboardingOpen by mutableStateOf(false)
        private set

    var userSearchQuery by mutableStateOf("")
        private set

    var apiSession by mutableStateOf<ApiAuthSession?>(null)
        private set

    val authRepository: AuthRepository = AuthRepository()
    val marketplaceApi: MarketplaceApi = MarketplaceApi()

    var backendConnected by mutableStateOf(false)
        private set

    var favouriteStoreIds by mutableStateOf<Set<String>>(FavouriteStoreCache.loadIds())
        private set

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

    private var syncGeneration: Long = 0L

    private fun mapRemoteOfferToOffer(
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
        private set

    var locationPickerOpen by mutableStateOf(false)
        private set

    var lastOffersQueryUrl by mutableStateOf(
        EzeywayApiConfig.offersFeedUrl(27.7120, 85.3136, 3.0, "distance")
    )
        private set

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

    private var idCounter = 100

    private fun nextId(prefix: String): String {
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

    suspend fun requestOtpForLogin(
        role: UserRole = defaultRole,
        countryCode: String,
        phone: String
    ): Result<OtpChallengeResponse> {
        val fullPhone = "${countryCode.trim()}${phone.filter { it.isDigit() }}"
        val appContext = if (role == UserRole.BUSINESS) "vendor" else "customer"
        return authRepository.requestOtp(phone = fullPhone, appContext = appContext)
    }

    suspend fun verifyOtpAndCompleteLogin(
        role: UserRole = defaultRole,
        challengeId: String,
        countryCode: String,
        phone: String,
        otp: String,
        displayName: String? = null
    ): Result<OtpVerifyResponse> {
        val fullPhone = "${countryCode.trim()}${phone.filter { it.isDigit() }}"
        val appContext = if (role == UserRole.BUSINESS) "vendor" else "customer"
        val res = authRepository.verifyOtpAndSaveSession(
            challengeId = challengeId,
            phone = fullPhone,
            otp = otp.trim(),
            appContext = appContext
        )
        res.onSuccess { auth ->
            val trimmedName = displayName?.trim().orEmpty()
            if (trimmedName.isNotEmpty() && role == UserRole.USER) {
                authRepository.updateProfile(trimmedName)
            }
            val meUser = authRepository.getMe().getOrNull()
            val resolvedName = trimmedName.ifEmpty {
                meUser?.fullName?.ifBlank { null }
                    ?: auth.user.fullName.ifBlank { "" }
            }
            val resolvedUsername = meUser?.username?.ifBlank { null }
                ?: auth.user.username.ifBlank { null }
            val resolvedAvatar = meUser?.avatarUrl ?: auth.user.avatarUrl
            val resolvedVerified = meUser?.phoneVerified ?: auth.user.phoneVerified
            val resolvedUserId = meUser?.id?.ifBlank { null } ?: auth.userId
            val resolvedCustomerId = meUser?.customerId ?: auth.customerId
            val resolvedVendorId = meUser?.vendorId ?: auth.vendorId
            val resolvedStoreId = meUser?.storeId ?: auth.storeId
            val resolvedVendorStatus = meUser?.vendorStatus ?: auth.vendorStatus
            val cleanDigits = phone.filter { it.isDigit() }.let { if (it.startsWith("977") && it.length > 10) it.removePrefix("977") else it }

            val updatedUser = state.user.copy(
                id = resolvedUserId,
                customerId = resolvedCustomerId,
                vendorId = resolvedVendorId,
                storeId = resolvedStoreId,
                vendorStatus = resolvedVendorStatus,
                countryCode = countryCode,
                phone = cleanDigits.ifBlank { phone.trim() },
                name = resolvedName,
                handle = when {
                    resolvedUsername != null -> "@${resolvedUsername.removePrefix("@")}"
                    resolvedName.isNotBlank() -> "@" + resolvedName.lowercase().replace(Regex("[^a-z0-9]"), "").take(12).ifEmpty { "ezeyway" }
                    else -> ""
                },
                verified = resolvedVerified,
                avatarUrl = resolvedAvatar
            )
            apiSession = ApiAuthSession(
                role = role,
                authEndpoint = EzeywayApiConfig.OTP_VERIFY_ENDPOINT,
                userId = resolvedUserId,
                customerId = resolvedCustomerId,
                vendorId = resolvedVendorId,
                storeId = resolvedStoreId,
                vendorStatus = resolvedVendorStatus
            )
            val hasVendor = !resolvedVendorId.isNullOrBlank()
            state = state.copy(
                isAuthenticated = true,
                role = role,
                hasBusinessProfile = hasVendor,
                user = updatedUser,
                vendorStore = state.vendorStore.copy(id = resolvedStoreId.orEmpty()),
                activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
                screenHistory = emptyList()
            )
            if (role == UserRole.BUSINESS && !hasVendor && trimmedName.isNotEmpty()) {
                submitVendorOnboarding(
                    businessName = trimmedName,
                    category = state.businessSettings.category,
                    district = state.user.district,
                    locality = state.vendorStore.locality,
                    phone = fullPhone
                )
            }
            syncWithBackend()
            showToast(if (role == UserRole.BUSINESS) "Signed in to Ezeyway Vendor" else "Signed in to Ezeyway")
        }
        return res
    }

    suspend fun submitVendorOnboarding(
        businessName: String,
        category: MarketCategory,
        district: String,
        locality: String,
        phone: String
    ): Result<VendorAccessPayload> {
        val res = authRepository.requestVendorAccess(
            businessName = businessName.trim(),
            category = category.label,
            locality = locality.trim(),
            district = district.trim(),
            phoneContact = phone.trim()
        )
        res.onSuccess { payload ->
            val updatedUser = state.user.copy(
                vendorId = payload.vendorId,
                storeId = payload.storeId,
                vendorStatus = payload.vendorStatus
            )
            apiSession = apiSession?.copy(
                vendorId = payload.vendorId,
                storeId = payload.storeId,
                vendorStatus = payload.vendorStatus
            )
            val updatedStore = state.vendorStore.copy(
                id = payload.storeId.orEmpty(),
                storeName = businessName.trim(),
                category = category.label,
                phoneNumber = phone.trim(),
                district = district.trim(),
                locality = locality.trim(),
                isOpen = true
            )
            applySyncedVendorStore(updatedStore, categoryOverride = category)
            LocalVendorStoreSync.saveVendorStore(updatedStore)
            state = state.copy(
                hasBusinessProfile = !payload.vendorId.isNullOrBlank(),
                user = updatedUser,
                offers = emptyList(),
                activeScreen = ScreenId.BIZ_INSIGHTS
            )
            showToast(payload.detail)
        }
        return res
    }

    suspend fun refreshAuthenticatedProfile() {
        val me = authRepository.getMe().getOrNull() ?: return
        state = state.copy(
            hasBusinessProfile = !me.vendorId.isNullOrBlank(),
            user = state.user.copy(
                id = me.id,
                customerId = me.customerId,
                vendorId = me.vendorId,
                storeId = me.storeId,
                vendorStatus = me.vendorStatus,
                name = me.fullName.ifBlank { if (state.user.name.startsWith("+")) "" else state.user.name },
                handle = if (me.username.isNotBlank()) "@${me.username.removePrefix("@")}" else state.user.handle,
                verified = me.phoneVerified,
                avatarUrl = me.avatarUrl ?: state.user.avatarUrl
            ),
            vendorStore = state.vendorStore.copy(id = me.storeId.orEmpty())
        )
    }

    suspend fun uploadAndSaveProfileAvatar(croppedFileRef: String): Result<String> {
        val uploadedUrl = marketplaceApi.uploadImage(croppedFileRef).getOrElse { err ->
            return Result.failure(err)
        }
        if (state.isAuthenticated) {
            authRepository.updateProfile(avatarUrl = uploadedUrl).onFailure { err ->
                return Result.failure(err)
            }
        }
        state = state.copy(user = state.user.copy(avatarUrl = uploadedUrl))
        showToast("Profile photo updated")
        return Result.success(uploadedUrl)
    }

    suspend fun removeProfileAvatar(): Result<Unit> {
        if (state.isAuthenticated) {
            authRepository.updateProfile(avatarUrl = "").onFailure { err ->
                showToast(err.message ?: "Failed to remove photo")
                return Result.failure(err)
            }
        }
        state = state.copy(user = state.user.copy(avatarUrl = null))
        showToast("Profile photo removed")
        return Result.success(Unit)
    }

    suspend fun updateCustomerProfileDetails(displayName: String, username: String): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanUsername = username.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "")
        if (state.isAuthenticated) {
            authRepository.updateProfile(fullName = cleanName, username = cleanUsername).onFailure { err ->
                showToast(err.message ?: "Failed to update profile")
                return Result.failure(err)
            }
        }
        state = state.copy(
            user = state.user.copy(
                name = cleanName,
                handle = if (cleanUsername.isNotEmpty()) "@$cleanUsername" else ""
            )
        )
        showToast("Profile updated")
        return Result.success(Unit)
    }

    fun signIn(role: UserRole = defaultRole, countryCode: String, phone: String, mpin: String, displayName: String?) {
        val trimmedName = displayName?.trim().orEmpty()
        val updatedUser = state.user.copy(
            countryCode = countryCode,
            phone = phone.trim(),
            mpin = mpin,
            name = if (trimmedName.isNotEmpty()) trimmedName else state.user.name,
            handle = if (trimmedName.isNotEmpty()) {
                "@" + trimmedName.lowercase().replace(Regex("[^a-z0-9]"), "").take(12)
            } else {
                state.user.handle
            }
        )
        apiSession = ApiAuthSession(
            role = role,
            authEndpoint = EzeywayApiConfig.authEndpoint(role, isSignUp = trimmedName.isNotEmpty())
        )
        state = state.copy(
            isAuthenticated = true,
            role = role,
            hasBusinessProfile = role == UserRole.BUSINESS || state.hasBusinessProfile,
            user = updatedUser,
            activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
            screenHistory = emptyList()
        )
        showToast(if (role == UserRole.BUSINESS) "Signed in to Ezeyway Vendor" else "Signed in to Ezeyway")
    }

    fun signOut() {
        syncGeneration++
        SecureTokenStorage.clearTokens()
        businessOnboardingOpen = false
        apiSession = null
        val blankStore = VendorStore(
            id = "",
            storeName = "",
            category = MarketCategory.FOOD_BAKERY.label,
            shortDescription = "",
            phoneNumber = "",
            locality = "",
            district = "Kathmandu",
            landmark = "",
            isOpen = false,
            isProfileComplete = false
        )
        LocalVendorStoreSync.saveVendorStore(blankStore)
        state = state.copy(
            isAuthenticated = false,
            webViewMode = false,
            role = defaultRole,
            hasBusinessProfile = false,
            user = state.user.copy(
                id = "",
                customerId = null,
                vendorId = null,
                storeId = null,
                vendorStatus = null
            ),
            vendorStore = blankStore,
            businessSettings = state.businessSettings.copy(
                businessName = "",
                logoCode = "EZ",
                storeOpen = false
            ),
            activeScreen = ScreenId.LOGIN,
            screenHistory = emptyList(),
            offers = if (defaultRole == UserRole.BUSINESS) emptyList() else state.offers
        )
        showToast("Signed out")
    }

    fun setRole(role: UserRole) {
        if (role == UserRole.BUSINESS && !state.hasBusinessProfile) {
            businessOnboardingOpen = true
            return
        }
        state = state.copy(
            role = role,
            activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
            screenHistory = emptyList()
        )
        showToast(if (role == UserRole.BUSINESS) "Switched to Business portal" else "Switched to Customer feed")
    }

    fun dismissBusinessOnboarding() {
        businessOnboardingOpen = false
    }

    fun completeBusinessOnboarding(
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

    fun toggleStoreOpen() {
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

    fun setLanguageRegion(region: String) {
        state = state.copy(languageRegion = region)
        showToast("Region updated to $region")
    }

    fun setUserDistrict(district: String) {
        val clean = district.trim().ifEmpty { "Kathmandu" }
        state = state.copy(user = state.user.copy(district = clean))
        showToast("Location set to $clean")
    }

    suspend fun verifyVoucherInBackend(rawCode: String): Result<RemoteVoucherDto> {
        val cleaned = rawCode.trim().removePrefix("QR").trim().removePrefix("#").trim().uppercase()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a voucher code (e.g. EZV-...)."))
        }
        return marketplaceApi.verifyVoucherQr(cleaned).onSuccess { redeemed ->
            state = state.copy(
                offers = state.offers.map { offer ->
                    if (offer.id == redeemed.offerId) {
                        offer.copy(scansToday = offer.scansToday + 1)
                    } else offer
                }
            )
            syncWithBackend()
            showToast("Redeemed ${redeemed.qrToken} for ${redeemed.offerTitle}!")
        }.onFailure { err ->
            showToast(err.message ?: "QR verification failed.")
        }
    }

    fun verifyMerchantQr(rawCode: String): Offer? {
        val cleaned = rawCode.trim().lowercase().removePrefix("qr").trim().removePrefix("#")
        if (cleaned.isEmpty()) return null
        val match = state.offers.find {
            it.qrSlug.lowercase() == cleaned || it.qrCode.lowercase().contains(cleaned)
        } ?: return null

        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == match.id) {
                    offer.copy(
                        scansToday = offer.scansToday + 1,
                        claimedCount = offer.claimedCount + 1,
                        viewsCount = offer.viewsCount + 1
                    )
                } else {
                    offer
                }
            }
        )
        showToast("Verified & redeemed ${match.qrCode}!")
        return match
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

    fun toggleLike(offerId: String) {
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id != offerId) offer
                else {
                    val liked = !offer.likedByUser
                    offer.copy(likedByUser = liked, likes = if (liked) offer.likes + 1 else (offer.likes - 1).coerceAtLeast(0))
                }
            }
        )
    }

    suspend fun toggleLikeInBackend(offerId: String) {
        toggleLike(offerId)
        if (!state.isAuthenticated) return
        marketplaceApi.toggleOfferLike(offerId).onSuccess { (liked, count) ->
            state = state.copy(
                offers = state.offers.map { offer ->
                    if (offer.id == offerId) offer.copy(likedByUser = liked, likes = count)
                    else offer
                }
            )
        }.onFailure { err ->
            // Revert optimistic toggle if backend rejected it
            toggleLike(offerId)
            showToast(err.message ?: "Unable to update like.")
        }
    }

    fun toggleSave(offerId: String) {
        var nowSaved = false
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id != offerId) offer
                else {
                    nowSaved = !offer.savedByUser
                    offer.copy(savedByUser = nowSaved)
                }
            }
        )
        showToast(if (nowSaved) "Saved to My Vouchers" else "Removed from saved offers")
    }

    fun addComment(offerId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val comment = OfferComment(
            id = nextId("cmt"),
            author = state.user.name.split(" ").firstOrNull() ?: "Aarav",
            text = clean,
            createdAt = "Just now"
        )
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == offerId) offer.copy(comments = offer.comments + comment) else offer
            }
        )
        showToast("Comment posted")
    }

    suspend fun loadOfferCommentsFromBackend(offerId: String) {
        marketplaceApi.fetchOfferComments(offerId).onSuccess { remoteComments ->
            val mapped = remoteComments.map { rc ->
                OfferComment(
                    id = rc.id,
                    author = rc.authorName,
                    text = rc.text,
                    createdAt = rc.createdAt.take(10).ifBlank { "Today" }
                )
            }
            state = state.copy(
                offers = state.offers.map { offer ->
                    if (offer.id == offerId) offer.copy(comments = mapped) else offer
                }
            )
        }
    }

    suspend fun addCommentInBackend(offerId: String, text: String, rating: Int = 5): Result<OfferComment> {
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        if (!state.isAuthenticated) {
            addComment(offerId, clean)
            return Result.success(
                OfferComment(id = "local", author = state.user.name, text = clean, createdAt = "Just now")
            )
        }
        return marketplaceApi.postOfferComment(offerId, clean, rating).map { rc ->
            val created = OfferComment(
                id = rc.id,
                author = rc.authorName,
                text = rc.text,
                createdAt = "Just now"
            )
            state = state.copy(
                offers = state.offers.map { offer ->
                    if (offer.id == offerId) {
                        offer.copy(
                            comments = listOf(created) + offer.comments.filterNot { it.id == created.id },
                            reviewCount = offer.reviewCount + 1
                        )
                    } else offer
                }
            )
            showToast("Review posted to backend!")
            created
        }.onFailure { err ->
            showToast(err.message ?: "Unable to post review.")
        }
    }

    fun claimOffer(offerId: String) {
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id != offerId || offer.claimedByUser) offer
                else offer.copy(
                    claimedByUser = true,
                    claimedCount = offer.claimedCount + 1,
                    stockRemaining = offer.stockRemaining?.let { (it - 1).coerceAtLeast(0) }
                )
            }
        )
        showToast("Offer pass claimed!")
    }

    suspend fun claimOfferInBackend(offerId: String) {
        if (!state.isAuthenticated) {
            claimOffer(offerId)
            return
        }
        marketplaceApi.claimVoucher(offerId).onSuccess { voucher ->
            state = state.copy(
                offers = state.offers.map { offer ->
                    if (offer.id != offerId) offer
                    else offer.copy(
                        claimedByUser = true,
                        qrCode = voucher.qrToken.ifBlank { offer.qrCode },
                        claimedCount = offer.claimedCount + 1,
                        stockRemaining = offer.stockRemaining?.let { (it - 1).coerceAtLeast(0) }
                    )
                }
            )
            showToast("QR voucher claimed!")
        }.onFailure {
            claimOffer(offerId)
        }
    }

    fun addStamp() {
        val current = state.loyaltyCard
        val nextStamps = if (current.stamps >= current.goal) 1 else current.stamps + 1
        val newLog = LoyaltyLogItem(
            id = nextId("log"),
            offerTitle = "Counter QR Scan",
            dateLabel = "Today",
            qrCode = current.cardCode,
            deltaLabel = if (nextStamps == current.goal) "Reward Ready!" else "+1 Stamp"
        )
        state = state.copy(
            loyaltyCard = current.copy(
                stamps = nextStamps,
                logs = listOf(newLog) + current.logs
            )
        )
        showToast(if (nextStamps >= current.goal) "Reward unlocked: ${current.rewardTitle}!" else "Stamp added ($nextStamps/${current.goal})")
    }

    suspend fun submitReviewToBackend(offerId: String, rating: Int, tags: List<String>, text: String): Result<Review> {
        val offer = getOffer(offerId)
        val vouchersRes = marketplaceApi.fetchMyVouchers()
        val vouchers = vouchersRes.getOrElse { err ->
            showToast(err.message ?: "Unable to verify your voucher.")
            return Result.failure(err)
        }
        val redeemedVoucher = vouchers.firstOrNull { it.offerId == offerId && it.status == "REDEEMED" }
            ?: vouchers.firstOrNull { it.status == "REDEEMED" }
            ?: run {
                showToast("Scan & verify your QR voucher in-store first.")
                return Result.failure(
                    IllegalStateException("Scan & verify your QR voucher in-store first before submitting a review.")
                )
            }

        val combinedComment = buildString {
            if (text.isNotBlank()) append(text.trim())
            if (tags.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append(tags.joinToString(", "))
            }
            if (isEmpty()) append("Verified QR pickup.")
        }

        val res = marketplaceApi.submitReview(redeemedVoucher.id, rating, combinedComment)
        return res.map { rr ->
            val created = Review(
                id = rr.id,
                offerId = rr.offerId.ifBlank { offerId },
                marketId = rr.storeId.ifBlank { offer?.marketId.orEmpty() },
                authorName = rr.customerName,
                authorHandle = state.user.handle,
                rating = rr.rating,
                tags = tags,
                text = rr.comment,
                qrCode = rr.qrToken.ifBlank { offer?.qrCode.orEmpty() },
                timeAgo = "Just now",
                createdByCurrentUser = true
            )
            state = state.copy(
                reviews = listOf(created) + state.reviews.filterNot { it.id == created.id },
                offers = state.offers.map { item ->
                    if (item.id == offerId) item.copy(reviewCount = item.reviewCount + 1) else item
                },
                activeScreen = ScreenId.USER_FEED
            )
            showToast("Verified QR review saved!")
            created
        }.onFailure { err ->
            showToast(err.message ?: "Unable to submit review.")
        }
    }

    suspend fun replyToReviewInBackend(reviewId: String, reply: String) {
        val clean = reply.trim()
        if (clean.isEmpty()) return
        marketplaceApi.replyToReview(reviewId, clean).onSuccess { rr ->
            state = state.copy(
                reviews = state.reviews.map { r ->
                    if (r.id == reviewId) r.copy(businessReply = rr.merchantReply ?: clean, repliedAt = "Just now") else r
                }
            )
            showToast("Reply posted")
        }.onFailure { err ->
            showToast(err.message ?: "Failed to post reply.")
        }
    }

    fun submitReview(offerId: String, rating: Int, tags: List<String>, text: String) {
        val offer = getOffer(offerId) ?: return
        val newReview = Review(
            id = nextId("rev"),
            offerId = offer.id,
            marketId = offer.marketId,
            authorName = state.user.name,
            authorHandle = state.user.handle,
            rating = rating,
            tags = tags,
            text = text.ifBlank { "Verified QR pickup at ${getMarket(offer.marketId)?.name ?: "store"}." },
            qrCode = offer.qrCode,
            timeAgo = "Just now",
            createdByCurrentUser = true
        )
        state = state.copy(
            reviews = listOf(newReview) + state.reviews,
            offers = state.offers.map { item ->
                if (item.id == offerId) item.copy(reviewCount = item.reviewCount + 1, scansToday = item.scansToday + 1)
                else item
            },
            activeScreen = ScreenId.USER_FEED
        )
        showToast("Verified QR review published!")
    }

    fun toggleOfferStatus(offerId: String) {
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id != offerId) offer
                else offer.copy(status = if (offer.status == OfferStatus.LIVE) OfferStatus.ENDED else OfferStatus.LIVE)
            }
        )
        showToast("Offer status updated")
    }

    suspend fun publishOfferToBackend(
        template: OfferTemplate,
        title: String,
        badgeLabel: String,
        description: String,
        durationHours: Int = 4,
        imageUrl: String? = null,
        localImagePath: String? = null,
        photoKey: String = "offer_bakery",
        stockLimit: Int = 25,
        priceOriginal: String = "500",
        priceCurrent: String = "350"
    ): Result<Offer> {
        var resolvedImageUrl = imageUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        val pickedLocal = localImagePath?.trim()?.takeIf { it.isNotEmpty() }
        if (pickedLocal != null) {
            val uploaded = marketplaceApi.uploadImage(pickedLocal)
            if (uploaded.isSuccess) {
                resolvedImageUrl = uploaded.getOrNull()
            } else {
                val errMsg = uploaded.exceptionOrNull()?.message ?: "Image upload failed"
                showToast(errMsg)
                return Result.failure(uploaded.exceptionOrNull() ?: IllegalStateException(errMsg))
            }
        }
        val codeNum = kotlin.random.Random.nextInt(1000, 99999)
        val qrCode = "QR #EZ-$codeNum"
        val result = marketplaceApi.createVendorOffer(
            title = title.trim(),
            description = description.trim(),
            badgeLabel = badgeLabel.trim().ifEmpty { template.label },
            qrCode = qrCode,
            originalPrice = priceOriginal,
            dealPrice = priceCurrent,
            totalSlots = stockLimit.coerceAtLeast(1),
            expiresAtIso = futureIsoTimestamp(durationHours),
            imageUrl = resolvedImageUrl,
            storeId = state.vendorStore.id.ifBlank { state.user.storeId }
        )
        return result.map { ro ->
            val mapped = mapRemoteOfferToOffer(
                ro = ro,
                fallbackPhotoKey = photoKey,
                localImageOverride = resolvedImageUrl ?: pickedLocal
            )
            state = state.copy(
                offers = listOf(mapped) + state.offers.filterNot { it.id == mapped.id },
                selectedOfferId = mapped.id,
                activeScreen = ScreenId.BIZ_OFFERS
            )
            showToast("Published \"${mapped.title}\" with ${mapped.qrCode}")
            mapped
        }.onFailure { err ->
            showToast("Failed to publish offer: ${err.message ?: "API error"}")
        }
    }

    fun publishOffer(
        marketId: String,
        template: OfferTemplate,
        title: String,
        badgeLabel: String,
        description: String,
        validUntil: String = "Ends in 04:00:00",
        imageUrl: String? = null,
        photoKey: String = "offer_bakery",
        stockLimit: Int = 25,
        countdownSeconds: Int = 4 * 3600,
        priceOriginal: String = "NPR 500",
        priceCurrent: String = "NPR 350"
    ) {
        val id = nextId("off")
        val codeNum = 600 + idCounter
        val newOffer = Offer(
            id = id,
            marketId = marketId,
            template = template,
            status = OfferStatus.LIVE,
            title = title.trim(),
            description = description.trim(),
            badgeLabel = badgeLabel.trim().ifEmpty { template.label },
            qrCode = "QR #EZ-$codeNum",
            qrSlug = "ez-$codeNum",
            scheduleLabel = "0.4 km · 10 min pickup",
            validUntil = validUntil.ifBlank { "Ends in 04:00:00" },
            rating = 5.0,
            reviewCount = 0,
            likes = 1,
            likedByUser = false,
            savedByUser = false,
            claimedCount = 0,
            scansToday = 0,
            viewsCount = 1,
            photoKey = photoKey,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() },
            priceOriginal = priceOriginal,
            priceCurrent = priceCurrent,
            stockRemaining = stockLimit,
            stockTotal = stockLimit,
            countdownSeconds = countdownSeconds
        )
        state = state.copy(
            offers = listOf(newOffer) + state.offers,
            selectedOfferId = id,
            activeScreen = ScreenId.BIZ_OFFERS
        )
        showToast("Published \"$title\" with ${newOffer.qrCode}")
    }

    fun saveMarket(name: String, category: MarketCategory, address: String, opens: String, closes: String) {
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

    fun replyToReview(reviewId: String, reply: String) {
        val clean = reply.trim()
        if (clean.isEmpty()) return
        state = state.copy(
            reviews = state.reviews.map { r ->
                if (r.id == reviewId) r.copy(businessReply = clean, repliedAt = "Just now") else r
            }
        )
        showToast("Reply posted")
    }

    fun updateBusinessSettings(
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

    fun saveVendorStoreProfile(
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

    fun setUserRadiusKm(radiusKm: Int) {
        state = state.copy(userRadiusKm = radiusKm)
        lastOffersQueryUrl = EzeywayApiConfig.offersFeedUrl(
            state.userLatitude,
            state.userLongitude,
            radiusKm.toDouble(),
            state.userOrdering
        )
    }

    fun setUserOrdering(ordering: String) {
        state = state.copy(userOrdering = ordering)
        lastOffersQueryUrl = EzeywayApiConfig.offersFeedUrl(
            state.userLatitude,
            state.userLongitude,
            state.userRadiusKm.toDouble(),
            ordering
        )
    }

    fun dismissGpsBanner() {
        gpsBannerMessage = null
    }

    fun openLocationPicker() {
        locationPickerOpen = true
    }

    fun dismissLocationPicker() {
        locationPickerOpen = false
    }

    fun applyDefaultKathmanduFallback(reason: String = "Location permission denied. Showing Kathmandu Valley deals.") {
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

    fun updateUserCoordinates(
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

    fun syncExternalVendorStoreIfChanged() {
        val external = LocalVendorStoreSync.loadVendorStore() ?: return
        if (external != state.vendorStore) {
            applySyncedVendorStore(external)
        }
    }

    private fun applySyncedVendorStore(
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
}
