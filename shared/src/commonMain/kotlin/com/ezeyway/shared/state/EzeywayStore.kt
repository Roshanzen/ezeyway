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
import com.ezeyway.shared.auth.AuthRepository
import com.ezeyway.shared.network.ApiAuthSession
import com.ezeyway.shared.network.EzeywayApiConfig
import com.ezeyway.shared.network.MarketplaceApi
import com.ezeyway.shared.phase1.buildWhatsAppOfferMessage
import com.ezeyway.shared.platform.CachedUserGeo
import com.ezeyway.shared.platform.FavouriteStoreCache
import com.ezeyway.shared.platform.LocalUserGeoCache
import com.ezeyway.shared.platform.LocalVendorStoreSync
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.shareOfferText

class EzeywayStore(private val defaultRole: UserRole = UserRole.USER) {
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

    suspend fun syncWithBackend() {
        val requestGen = ++syncGeneration
        val healthy = marketplaceApi.checkHealth().getOrDefault(false)
        if (requestGen != syncGeneration) return
        backendConnected = healthy
        if (!healthy) return

        if (defaultRole == UserRole.BUSINESS) {
            // Vendor App MUST ONLY load strictly tenant-scoped offers from /api/v1/vendor/offers/.
            // Never fall back to the public customer offers feed (/api/v1/offers/).
            val vendorResult = marketplaceApi.fetchVendorOffers()
            if (requestGen != syncGeneration) return
            vendorResult.onSuccess { remoteOffers ->
                val currentStoreId = state.vendorStore.id
                val scopedOffers = remoteOffers.filter { it.storeId == currentStoreId || currentStoreId.isBlank() }
                val mappedOffers = scopedOffers.map { ro ->
                    Offer(
                        id = ro.id,
                        marketId = ro.storeId,
                        template = OfferTemplate.FLASH,
                        status = OfferStatus.LIVE,
                        title = ro.title,
                        description = "${ro.storeName} · ${ro.locality}, ${ro.district}",
                        badgeLabel = ro.badgeLabel.ifBlank { "FLASH DEAL" },
                        qrCode = ro.qrCode.ifBlank { "EZ-LIVE" },
                        qrSlug = ro.qrCode.lowercase(),
                        scheduleLabel = "Live now",
                        validUntil = "Active in Django DB",
                        rating = 0.0,
                        reviewCount = 0,
                        likes = 0,
                        likedByUser = false,
                        savedByUser = false,
                        claimedCount = 0,
                        scansToday = 0,
                        photoKey = if (ro.badgeLabel.contains("BOGO", ignoreCase = true)) "offer_tea" else "offer_bakery",
                        priceCurrent = if (ro.dealPrice.isNotBlank()) "NPR ${ro.dealPrice}" else null,
                        stockRemaining = ro.remainingSlots,
                        stockTotal = ro.remainingSlots.coerceAtLeast(1)
                    )
                }
                state = state.copy(offers = mappedOffers)
            }.onFailure {
                // Unauthorized or no store: clear vendor offers rather than leaking stale/public data
                state = state.copy(offers = emptyList())
            }
            return
        }

        // Customer App uses the public nearby discovery endpoints
        val remoteStores = marketplaceApi.fetchPublicStores(
            lat = state.userLatitude,
            lng = state.userLongitude,
            radiusKm = 50.0
        ).getOrNull().orEmpty()
        val remoteOffers = marketplaceApi.fetchPublicOffers(
            lat = state.userLatitude,
            lng = state.userLongitude,
            radiusKm = 50.0
        ).getOrNull().orEmpty()
        if (requestGen != syncGeneration) return

        var nextMarkets = state.markets
        var nextOffers = state.offers

        if (remoteStores.isNotEmpty()) {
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
                    photoKey = if (cat == MarketCategory.TEA_COFFEE) "offer_tea" else "offer_bakery",
                    opens = "08:00 AM",
                    closes = "08:00 PM",
                    badge = "LIVE",
                    rating = 4.8,
                    reviewCount = 0,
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

        if (remoteOffers.isNotEmpty()) {
            nextOffers = remoteOffers.map { ro ->
                Offer(
                    id = ro.id,
                    marketId = ro.storeId,
                    template = OfferTemplate.FLASH,
                    status = OfferStatus.LIVE,
                    title = ro.title,
                    description = "${ro.storeName} · ${ro.locality}, ${ro.district}",
                    badgeLabel = ro.badgeLabel.ifBlank { "FLASH DEAL" },
                    qrCode = ro.qrCode.ifBlank { "EZ-LIVE" },
                    qrSlug = ro.qrCode.lowercase(),
                    scheduleLabel = "Live now",
                    validUntil = "Active in Django DB",
                    rating = 0.0,
                    reviewCount = 0,
                    likes = 0,
                    likedByUser = false,
                    savedByUser = false,
                    claimedCount = 0,
                    scansToday = 0,
                    photoKey = if (ro.badgeLabel.contains("BOGO", ignoreCase = true)) "offer_tea" else "offer_bakery",
                    priceCurrent = if (ro.dealPrice.isNotBlank()) "NPR ${ro.dealPrice}" else null,
                    stockRemaining = ro.remainingSlots,
                    stockTotal = ro.remainingSlots.coerceAtLeast(1)
                )
            }
        }

        state = state.copy(markets = nextMarkets, offers = nextOffers)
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
        state = state.copy(
            isAuthenticated = false,
            webViewMode = false,
            role = defaultRole,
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
