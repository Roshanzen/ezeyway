package com.ezeyway.app.model

enum class UserRole {
    USER,
    BUSINESS
}

enum class OfferTemplate(val label: String) {
    FLASH("Flash Deal"),
    BUNDLE("2-for-1 Bundle"),
    GRAND("Grand Opening"),
    LOYALTY("Loyalty Stamp")
}

enum class OfferStatus {
    LIVE,
    SCHEDULED,
    ENDED
}

enum class MarketCategory(val label: String) {
    BAKERY_CAFE("Bakery & Cafe"),
    TEA_MATCHA("Tea & Matcha"),
    ORGANIC_GROCER("Organic Grocer")
}

enum class ScreenId {
    LOGIN,
    USER_FEED,
    USER_MARKETS,
    USER_PROFILE,
    QR_REVIEW,
    OFFER_FLASH,
    OFFER_BUNDLE,
    OFFER_GRAND,
    OFFER_LOYALTY,
    BIZ_MARKETS,
    BIZ_STUDIO,
    BIZ_OFFERS,
    BIZ_INSIGHTS,
    BIZ_PROFILE,
    BIZ_QR_POSTER,
    BIZ_REVIEWS,
    LIST_NEW_MARKET
}

data class OfferComment(
    val id: String,
    val author: String,
    val text: String,
    val createdAt: String
)

data class BundleItem(
    val title: String,
    val subtitle: String,
    val priceLabel: String,
    val isFree: Boolean = false
)

data class Market(
    val id: String,
    val code: String,
    val name: String,
    val category: MarketCategory,
    val neighborhood: String,
    val address: String,
    val distanceKm: Double,
    val opens: String,
    val closes: String,
    val badge: String,
    val rating: Double,
    val reviewCount: Int,
    val ownedByBusiness: Boolean,
    val highlightDeal: String
)

data class Offer(
    val id: String,
    val marketId: String,
    val template: OfferTemplate,
    val status: OfferStatus,
    val title: String,
    val description: String,
    val badgeLabel: String,
    val qrCode: String,
    val qrSlug: String,
    val scheduleLabel: String,
    val validUntil: String,
    val rating: Double,
    val reviewCount: Int,
    val likes: Int,
    val likedByUser: Boolean,
    val savedByUser: Boolean,
    val claimedCount: Int,
    val scansToday: Int,
    val claimedByUser: Boolean = false,
    val priceCurrent: String? = null,
    val priceOriginal: String? = null,
    val stockRemaining: Int? = null,
    val stockTotal: Int? = null,
    val countdownSeconds: Int? = null,
    val savingsLabel: String? = null,
    val bundleItems: List<BundleItem> = emptyList(),
    val validDates: String? = null,
    val storeHours: String? = null,
    val limitLabel: String? = null,
    val cardCode: String? = null,
    val rewardText: String? = null,
    val comments: List<OfferComment> = emptyList()
)

data class Review(
    val id: String,
    val offerId: String,
    val marketId: String,
    val authorName: String,
    val authorHandle: String,
    val rating: Int,
    val tags: List<String>,
    val text: String,
    val qrCode: String,
    val timeAgo: String,
    val createdByCurrentUser: Boolean = false,
    val businessReply: String? = null,
    val repliedAt: String? = null
)

data class LoyaltyLogItem(
    val id: String,
    val offerTitle: String,
    val dateLabel: String,
    val qrCode: String,
    val deltaLabel: String
)

data class LoyaltyCard(
    val marketId: String,
    val cardCode: String,
    val stamps: Int,
    val goal: Int,
    val rewardTitle: String,
    val logs: List<LoyaltyLogItem>
)

data class StaffMember(
    val id: String,
    val name: String,
    val role: String,
    val active: Boolean
)

data class UserProfile(
    val name: String,
    val handle: String,
    val district: String,
    val countryCode: String,
    val phone: String,
    val mpin: String,
    val verified: Boolean = true
)

data class BusinessSettings(
    val businessName: String,
    val handle: String,
    val requireQrForReview: Boolean,
    val instantReviewAlerts: Boolean,
    val staff: List<StaffMember>
)

data class AppState(
    val isAuthenticated: Boolean = false,
    val webViewMode: Boolean = false,
    val role: UserRole = UserRole.USER,
    val activeScreen: ScreenId = ScreenId.LOGIN,
    val screenHistory: List<ScreenId> = emptyList(),
    val darkMode: Boolean = false,
    val user: UserProfile,
    val businessSettings: BusinessSettings,
    val markets: List<Market>,
    val offers: List<Offer>,
    val reviews: List<Review>,
    val loyaltyCard: LoyaltyCard,
    val selectedOfferId: String = "off-croissant",
    val selectedMarketId: String = "mkt-roast",
    val editingMarketId: String? = null,
    val studioTemplate: OfferTemplate = OfferTemplate.FLASH
)
