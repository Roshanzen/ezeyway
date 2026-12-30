package com.ezeyway.shared.model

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
    BOOKS_STATIONERY("Books & Stationery"),
    FOOD_BAKERY("Food & Bakery"),
    TEA_COFFEE("Tea & Coffee"),
    GROCERIES("Groceries"),
    FASHION("Fashion"),
    SERVICES("Services")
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

data class VendorStore(
    val id: String = "mkt-himalayan",
    val storeName: String,
    val category: String,
    val shortDescription: String,
    val phoneNumber: String,
    val logoUrl: String? = null,
    val coverImageUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String,
    val district: String,
    val landmark: String,
    val isOpen: Boolean = true,
    val isProfileComplete: Boolean = false
) {
    fun initials(): String = storeName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "HB" }

    fun computeProfileComplete(): Boolean =
        storeName.isNotBlank() &&
            phoneNumber.isNotBlank() &&
            (!coverImageUrl.isNullOrBlank() || !logoUrl.isNullOrBlank()) &&
            latitude != null &&
            longitude != null
}

data class Market(
    val id: String,
    val code: String,
    val name: String,
    val category: MarketCategory,
    val neighborhood: String,
    val address: String,
    val distanceKm: Double,
    val etaMinutes: Int = 10,
    val verified: Boolean = true,
    val photoKey: String = "avatar_bakery",
    val opens: String,
    val closes: String,
    val badge: String,
    val rating: Double,
    val reviewCount: Int,
    val ownedByBusiness: Boolean,
    val highlightDeal: String,
    val shortDescription: String = "",
    val phoneNumber: String = "+977 980-412-8810",
    val logoUrl: String? = photoKey,
    val coverImageUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String = "",
    val district: String = "Kathmandu",
    val landmark: String = "",
    val isOpen: Boolean = true,
    val isProfileComplete: Boolean = true
) {
    fun toVendorStore(): VendorStore = VendorStore(
        id = id,
        storeName = name,
        category = category.label,
        shortDescription = shortDescription.ifBlank { highlightDeal },
        phoneNumber = phoneNumber,
        logoUrl = logoUrl,
        coverImageUrl = coverImageUrl,
        latitude = latitude,
        longitude = longitude,
        locality = locality.ifBlank { neighborhood.substringBefore(",").trim() },
        district = district.ifBlank { neighborhood.substringAfter(",", "Kathmandu").trim() },
        landmark = landmark.ifBlank { address },
        isOpen = isOpen,
        isProfileComplete = isProfileComplete
    )
}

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
    val viewsCount: Int = 140,
    val photoKey: String = "offer_bakery",
    val imageUrl: String? = null,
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
    val id: String = "",
    val customerId: String? = null,
    val vendorId: String? = null,
    val storeId: String? = null,
    val vendorStatus: String? = null,
    val name: String,
    val handle: String,
    val district: String,
    val countryCode: String,
    val phone: String,
    val mpin: String,
    val verified: Boolean = true,
    val avatarUrl: String? = null
) {
    fun initials(): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "EZ"
        }
    }
}

data class BusinessSettings(
    val businessName: String,
    val handle: String,
    val category: MarketCategory = MarketCategory.FOOD_BAKERY,
    val district: String = "Kathmandu",
    val phone: String = "+977 980-412-8810",
    val logoCode: String = "HB",
    val storeOpen: Boolean = true,
    val requireQrForReview: Boolean,
    val instantReviewAlerts: Boolean,
    val staff: List<StaffMember>
)

data class SavedLocation(
    val id: String,
    val areaName: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentGps: Boolean = false
) {
    val displayLabel: String get() = "$areaName, $city"
}

data class AppState(
    val isAuthenticated: Boolean = false,
    val webViewMode: Boolean = false,
    val role: UserRole = UserRole.USER,
    val hasBusinessProfile: Boolean = false,
    val languageRegion: String = "English (Nepal)",
    val activeScreen: ScreenId = ScreenId.LOGIN,
    val screenHistory: List<ScreenId> = emptyList(),
    val darkMode: Boolean = false,
    val userLatitude: Double = 27.7120,
    val userLongitude: Double = 85.3136,
    val userAreaLabel: String = "Thamel, Kathmandu",
    val isUsingFallbackGps: Boolean = false,
    val locationAccuracyMeters: Int? = 18,
    val userRadiusKm: Int = 3,
    val userOrdering: String = "distance",
    val savedLocations: List<SavedLocation> = emptyList(),
    val user: UserProfile,
    val businessSettings: BusinessSettings,
    val vendorStore: VendorStore,
    val markets: List<Market>,
    val offers: List<Offer>,
    val reviews: List<Review>,
    val loyaltyCard: LoyaltyCard,
    val selectedOfferId: String = "off-sourdough",
    val selectedMarketId: String = "mkt-himalayan",
    val editingMarketId: String? = null,
    val studioTemplate: OfferTemplate = OfferTemplate.FLASH
)
