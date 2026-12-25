package com.ezeyway.app.data

import com.ezeyway.app.model.*

object EzeywaySeedData {
    // Points to the preserved previous React + Vite web experience when opened in native WebView mode
    const val PREVIOUS_WEB_APP_URL: String = "https://ais-dev-refvppar4c5st73runju5f-621398588069.asia-southeast1.run.app"

    fun createInitialState(): AppState = AppState(
        isAuthenticated = false,
        webViewMode = false,
        role = UserRole.USER,
        activeScreen = ScreenId.LOGIN,
        screenHistory = emptyList(),
        darkMode = false,
        user = UserProfile(
            name = "Maya Kapoor",
            handle = "@mayak",
            district = "Downtown District",
            countryCode = "+1",
            phone = "(415) 890-4312",
            mpin = "4829",
            verified = true
        ),
        businessSettings = BusinessSettings(
            businessName = "Roast & Crumb Group",
            handle = "@roastandcrumb",
            requireQrForReview = true,
            instantReviewAlerts = true,
            staff = listOf(
                StaffMember("st-1", "Elena Rostova", "Head Baker & Manager", true),
                StaffMember("st-2", "Marcus Chen", "Counter Barista", true),
                StaffMember("st-3", "Priya Nair", "Market Square Lead", true)
            )
        ),
        markets = listOf(
            Market(
                id = "mkt-roast",
                code = "STORE #RC-01",
                name = "Roast & Crumb Bakery",
                category = MarketCategory.BAKERY_CAFE,
                neighborhood = "Downtown",
                address = "108 Market Ave, Downtown",
                distanceKm = 0.4,
                opens = "7:00 AM",
                closes = "5:00 PM",
                badge = "Open Now",
                rating = 4.9,
                reviewCount = 142,
                ownedByBusiness = true,
                highlightDeal = "Roast & Crumb · 30%"
            ),
            Market(
                id = "mkt-matcha",
                code = "STORE #KM-04",
                name = "Kanso Matcha Bar",
                category = MarketCategory.TEA_MATCHA,
                neighborhood = "Arts Quarter",
                address = "42 Linden Walk, Downtown",
                distanceKm = 0.7,
                opens = "9:00 AM",
                closes = "7:00 PM",
                badge = "Popular",
                rating = 4.8,
                reviewCount = 89,
                ownedByBusiness = false,
                highlightDeal = "Kanso Matcha · 2x1"
            ),
            Market(
                id = "mkt-greenleaf",
                code = "STORE #GO-02",
                name = "Greenleaf Organic Market",
                category = MarketCategory.ORGANIC_GROCER,
                neighborhood = "Market Square",
                address = "89 Cedar Plaza, Market Square",
                distanceKm = 0.3,
                opens = "8:00 AM",
                closes = "8:00 PM",
                badge = "New",
                rating = 4.8,
                reviewCount = 38,
                ownedByBusiness = true,
                highlightDeal = "Greenleaf · Free Tote"
            )
        ),
        offers = listOf(
            Offer(
                id = "off-croissant",
                marketId = "mkt-roast",
                template = OfferTemplate.FLASH,
                status = OfferStatus.LIVE,
                title = "Morning Croissant Box",
                description = "Four warm butter croissants straight from the morning bake. Scan the counter QR at pickup to leave a verified review.",
                badgeLabel = "30% OFF",
                qrCode = "QR #RC-408",
                qrSlug = "rc-408",
                scheduleLabel = "0.4 km away · Ends in 2h 15m",
                validUntil = "11:00 AM",
                rating = 4.9,
                reviewCount = 142,
                likes = 218,
                likedByUser = false,
                savedByUser = true,
                claimedCount = 18,
                scansToday = 32,
                priceCurrent = "$11.20",
                priceOriginal = "$16.00",
                stockRemaining = 7,
                stockTotal = 25,
                countdownSeconds = 2 * 3600 + 14 * 60 + 38,
                comments = listOf(
                    OfferComment("c-1", "Sam P.", "Grabbed one at 8:15 AM — still steaming warm!", "24m ago"),
                    OfferComment("c-2", "Nina W.", "Best butter layers in the district.", "1h ago")
                )
            ),
            Offer(
                id = "off-matcha",
                marketId = "mkt-matcha",
                template = OfferTemplate.BUNDLE,
                status = OfferStatus.LIVE,
                title = "Ceremonial Iced Matcha Pair",
                description = "Bring a friend for afternoon Uji matcha over oat or whole milk. Scan QR at the bar to rate your drink.",
                badgeLabel = "2-FOR-1",
                qrCode = "QR #KM-112",
                qrSlug = "km-112",
                scheduleLabel = "0.7 km away · Today 2–5 PM",
                validUntil = "5:00 PM",
                rating = 4.8,
                reviewCount = 89,
                likes = 164,
                likedByUser = true,
                savedByUser = true,
                claimedCount = 29,
                scansToday = 24,
                savingsLabel = "Save $6.50",
                bundleItems = listOf(
                    BundleItem("1st Ceremonial Matcha", "Oat or whole milk · 12 oz", "$6.50", false),
                    BundleItem("2nd Ceremonial Matcha", "Equal or lesser value", "FREE", true)
                ),
                comments = listOf(
                    OfferComment("c-3", "Tariq A.", "Oat milk ceremonial iced is unbeatable at 2 PM.", "2h ago")
                )
            ),
            Offer(
                id = "off-greenleaf-opening",
                marketId = "mkt-greenleaf",
                template = OfferTemplate.GRAND,
                status = OfferStatus.LIVE,
                title = "Free Canvas Tote + 20% Off First Basket",
                description = "Celebrate our neighborhood opening! First-time visitors receive a reusable market tote and 20% off fresh produce.",
                badgeLabel = "Welcome",
                qrCode = "QR #GO-201",
                qrSlug = "go-201",
                scheduleLabel = "0.3 km away · Ends Dec 31",
                validUntil = "Dec 31",
                rating = 4.8,
                reviewCount = 38,
                likes = 112,
                likedByUser = false,
                savedByUser = true,
                claimedCount = 41,
                scansToday = 19,
                validDates = "Dec 24 – Dec 31",
                storeHours = "8 AM – 8 PM",
                limitLabel = "1 per user"
            ),
            Offer(
                id = "off-loyalty-croissant",
                marketId = "mkt-roast",
                template = OfferTemplate.LOYALTY,
                status = OfferStatus.LIVE,
                title = "5-Stamp Croissant Card",
                description = "Collect a stamp on every counter QR scan at Roast & Crumb Bakery. Your 5th scan unlocks a free morning croissant box.",
                badgeLabel = "Active",
                qrCode = "CARD #LS-509",
                qrSlug = "ls-509",
                scheduleLabel = "Ongoing · 1 away from reward",
                validUntil = "Ongoing",
                rating = 4.9,
                reviewCount = 29,
                likes = 88,
                likedByUser = false,
                savedByUser = true,
                claimedCount = 64,
                scansToday = 14,
                cardCode = "CARD #LS-509",
                rewardText = "1 Free Croissant Box"
            ),
            Offer(
                id = "off-weekend-sourdough",
                marketId = "mkt-roast",
                template = OfferTemplate.FLASH,
                status = OfferStatus.SCHEDULED,
                title = "Weekend Sourdough Loaf Drop",
                description = "Freshly baked country sourdough loaves coming out Saturday at 9 AM. Pre-claim pass for 20% off.",
                badgeLabel = "20% OFF",
                qrCode = "QR #RC-420",
                qrSlug = "rc-420",
                scheduleLabel = "Starts Sat 9:00 AM",
                validUntil = "Sat 1:00 PM",
                rating = 4.9,
                reviewCount = 0,
                likes = 42,
                likedByUser = false,
                savedByUser = false,
                claimedCount = 0,
                scansToday = 0,
                priceCurrent = "$6.40",
                priceOriginal = "$8.00",
                stockRemaining = 30,
                stockTotal = 30,
                countdownSeconds = 36 * 3600
            )
        ),
        reviews = listOf(
            Review(
                id = "rev-1",
                offerId = "off-croissant",
                marketId = "mkt-roast",
                authorName = "Maya K.",
                authorHandle = "@mayak",
                rating = 5,
                tags = listOf("Fresh & Warm", "Fast Pickup"),
                text = "Still flaky and warm right out of the oven. Pickup at the counter took less than two minutes.",
                qrCode = "QR #RC-408",
                timeAgo = "18m ago",
                createdByCurrentUser = true
            ),
            Review(
                id = "rev-2",
                offerId = "off-greenleaf-opening",
                marketId = "mkt-greenleaf",
                authorName = "Devon R.",
                authorHandle = "@devonr",
                rating = 5,
                tags = listOf("Great Value", "Friendly Staff"),
                text = "Loved the canvas tote welcome gift and fresh heirloom tomatoes.",
                qrCode = "QR #GO-201",
                timeAgo = "Yesterday"
            ),
            Review(
                id = "rev-3",
                offerId = "off-matcha",
                marketId = "mkt-matcha",
                authorName = "Maya K.",
                authorHandle = "@mayak",
                rating = 5,
                tags = listOf("Great Value", "Fast Pickup"),
                text = "Smooth ceremonial matcha and quick 2-for-1 afternoon pickup.",
                qrCode = "QR #KM-112",
                timeAgo = "2d ago",
                createdByCurrentUser = true,
                businessReply = "Thank you Maya! See you next afternoon for Uji matcha.",
                repliedAt = "1d ago"
            )
        ),
        loyaltyCard = LoyaltyCard(
            marketId = "mkt-roast",
            cardCode = "CARD #LS-509",
            stamps = 4,
            goal = 5,
            rewardTitle = "1 Free Croissant Box",
            logs = listOf(
                LoyaltyLogItem("log-1", "Morning Croissant Box", "Dec 22", "QR #RC-408", "+1 Stamp"),
                LoyaltyLogItem("log-2", "Sourdough Country Loaf", "Dec 18", "QR #RC-392", "+1 Stamp")
            )
        )
    )
}
