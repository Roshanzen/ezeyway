package com.ezeyway.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ezeyway.app.data.EzeywaySeedData
import com.ezeyway.app.model.*

class EzeywayStore {
    var state by mutableStateOf(EzeywaySeedData.createInitialState())
        private set

    var toastMessage by mutableStateOf<String?>(null)
        private set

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

    fun getMarket(marketId: String): Market? = state.markets.find { it.id == marketId }

    fun getOffer(offerId: String): Offer? = state.offers.find { it.id == offerId }

    fun signIn(role: UserRole, countryCode: String, phone: String, mpin: String, displayName: String?) {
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
        state = state.copy(
            isAuthenticated = true,
            role = role,
            user = updatedUser,
            activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_MARKETS else ScreenId.USER_FEED,
            screenHistory = emptyList()
        )
        showToast(if (role == UserRole.BUSINESS) "Welcome to Ezeyway Business Studio" else "Signed in to Ezeyway")
    }

    fun signOut() {
        state = state.copy(
            isAuthenticated = false,
            webViewMode = false,
            activeScreen = ScreenId.LOGIN,
            screenHistory = emptyList()
        )
        showToast("Signed out of Ezeyway")
    }

    fun setRole(role: UserRole) {
        state = state.copy(
            role = role,
            activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_MARKETS else ScreenId.USER_FEED,
            screenHistory = emptyList()
        )
        showToast(if (role == UserRole.BUSINESS) "Switched to Business portal" else "Switched to User feed")
    }

    fun toggleWebViewMode() {
        val next = !state.webViewMode
        state = state.copy(webViewMode = next)
        showToast(if (next) "Opened Ezeyway WebView" else "Returned to native Compose view")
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
                activeScreen = if (state.role == UserRole.BUSINESS) ScreenId.BIZ_MARKETS else ScreenId.USER_FEED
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
        showToast(if (nowSaved) "Saved to your profile" else "Removed from saved offers")
    }

    fun addComment(offerId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val comment = OfferComment(
            id = nextId("cmt"),
            author = state.user.name.split(" ").firstOrNull() ?: "Maya",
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
            text = text.ifBlank { "Verified QR pickup at ${getMarket(offer.marketId)?.name ?: "market"}." },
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

    fun publishOffer(marketId: String, template: OfferTemplate, title: String, badgeLabel: String, description: String) {
        val id = nextId("off")
        val codeNum = 430 + idCounter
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
            scheduleLabel = "Live now · Today",
            validUntil = "Today 8:00 PM",
            rating = 5.0,
            reviewCount = 0,
            likes = 1,
            likedByUser = false,
            savedByUser = false,
            claimedCount = 0,
            scansToday = 0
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
        if (editingId != null) {
            state = state.copy(
                markets = state.markets.map { m ->
                    if (m.id == editingId) m.copy(name = name.trim(), category = category, address = address.trim(), opens = opens, closes = closes) else m
                },
                editingMarketId = null,
                activeScreen = ScreenId.BIZ_MARKETS
            )
            showToast("Market updated")
        } else {
            val newId = nextId("mkt")
            val newMarket = Market(
                id = newId,
                code = "STORE #EZ-$idCounter",
                name = name.trim(),
                category = category,
                neighborhood = "Downtown",
                address = address.trim(),
                distanceKm = 0.2,
                opens = opens,
                closes = closes,
                badge = "New",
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
            showToast("New market published to Ezeyway!")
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

    fun updateBusinessSettings(requireQr: Boolean, alerts: Boolean) {
        state = state.copy(
            businessSettings = state.businessSettings.copy(
                requireQrForReview = requireQr,
                instantReviewAlerts = alerts
            )
        )
    }
}
