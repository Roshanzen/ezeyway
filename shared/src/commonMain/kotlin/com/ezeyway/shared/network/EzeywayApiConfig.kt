package com.ezeyway.shared.network

import com.ezeyway.shared.location.roundCoord4
import com.ezeyway.shared.model.UserRole

object EzeywayApiConfig {
    const val LOCAL_DEV_BASE_URL: String = "http://127.0.0.1:8000/api/v1"
    const val ANDROID_EMULATOR_BASE_URL: String = "http://10.0.2.2:8000/api/v1"
    const val PRODUCTION_BASE_URL: String = "https://ezeyway.com/api/v1"

    // Defaults to local Django server for development; override at app startup for staging/production.
    var BASE_URL: String = LOCAL_DEV_BASE_URL
        private set

    fun configureBaseUrl(url: String) {
        BASE_URL = url.trimEnd('/')
    }

    val HEALTH_ENDPOINT: String get() = "$BASE_URL/health/"
    val CUSTOMER_LOGIN_ENDPOINT: String get() = "$BASE_URL/auth/customer/login/"
    val CUSTOMER_REGISTER_ENDPOINT: String get() = "$BASE_URL/auth/customer/register/"
    val VENDOR_LOGIN_ENDPOINT: String get() = "$BASE_URL/auth/vendor/login/"
    val VENDOR_REGISTER_ENDPOINT: String get() = "$BASE_URL/auth/vendor/register/"
    val STORES_ENDPOINT: String get() = "$BASE_URL/stores/"
    val VENDOR_STORES_ENDPOINT: String get() = "$BASE_URL/stores/vendor/"
    val VENDORS_ENDPOINT: String get() = "$BASE_URL/vendors/"
    val OFFERS_ENDPOINT: String get() = "$BASE_URL/offers/"
    val VENDOR_OFFERS_ENDPOINT: String get() = "$BASE_URL/offers/vendor/"
    val VENDOR_SCOPED_OFFERS_ENDPOINT: String get() = "$BASE_URL/vendor/offers/"
    val UPLOADS_ENDPOINT: String get() = "$BASE_URL/uploads/"
    val REELS_ENDPOINT: String get() = "$BASE_URL/reels/"
    val REVERSE_GEO_ENDPOINT: String get() = "$BASE_URL/geo/reverse/"
    val VOUCHERS_MINE_ENDPOINT: String get() = "$BASE_URL/vouchers/mine/"
    val VOUCHERS_CLAIM_ENDPOINT: String get() = "$BASE_URL/vouchers/claim/"
    val QR_VERIFY_ENDPOINT: String get() = "$BASE_URL/vouchers/verify/"
    val REVIEWS_ENDPOINT: String get() = "$BASE_URL/reviews/"
    val OTP_REQUEST_ENDPOINT: String get() = "$BASE_URL/auth/otp/request/"
    val OTP_VERIFY_ENDPOINT: String get() = "$BASE_URL/auth/otp/verify/"
    val TOKEN_REFRESH_ENDPOINT: String get() = "$BASE_URL/auth/token/refresh/"
    val LOGOUT_ENDPOINT: String get() = "$BASE_URL/auth/logout/"
    val ME_ENDPOINT: String get() = "$BASE_URL/auth/me/"
    val ME_APPS_ENDPOINT: String get() = "$BASE_URL/auth/me/apps/"
    val VENDOR_ACCESS_ENDPOINT: String get() = "$BASE_URL/auth/vendor/access/"

    fun vendorStoreLocationUrl(storeId: String): String =
        "$VENDOR_STORES_ENDPOINT$storeId/location/"

    fun authEndpoint(role: UserRole, isSignUp: Boolean): String = when (role) {
        UserRole.USER -> if (isSignUp) CUSTOMER_REGISTER_ENDPOINT else CUSTOMER_LOGIN_ENDPOINT
        UserRole.BUSINESS -> if (isSignUp) VENDOR_REGISTER_ENDPOINT else VENDOR_LOGIN_ENDPOINT
    }

    fun storesFeedUrl(
        lat: Double,
        lng: Double,
        radiusKm: Double = 3.0
    ): String = "$STORES_ENDPOINT?lat=${roundCoord4(lat)}&lng=${roundCoord4(lng)}&radius_km=$radiusKm"

    fun offersFeedUrl(
        lat: Double,
        lng: Double,
        radiusKm: Double = 3.0,
        ordering: String = "distance"
    ): String = "$OFFERS_ENDPOINT?lat=${roundCoord4(lat)}&lng=${roundCoord4(lng)}&radius_km=$radiusKm&ordering=$ordering"

    fun reelsFeedUrl(
        lat: Double,
        lng: Double,
        radiusKm: Double = 3.0,
        ordering: String = "distance"
    ): String = "$REELS_ENDPOINT?lat=${roundCoord4(lat)}&lng=${roundCoord4(lng)}&radius_km=$radiusKm&ordering=$ordering"

    fun vendorsFeedUrl(
        lat: Double,
        lng: Double,
        radiusKm: Double = 3.0,
        ordering: String = "distance"
    ): String = "$VENDORS_ENDPOINT?lat=${roundCoord4(lat)}&lng=${roundCoord4(lng)}&radius_km=$radiusKm&ordering=$ordering"

    fun reverseGeocodeUrl(lat: Double, lng: Double): String =
        "$REVERSE_GEO_ENDPOINT?lat=${roundCoord4(lat)}&lng=${roundCoord4(lng)}"
}

data class ApiAuthSession(
    val role: UserRole,
    val apiBaseUrl: String = EzeywayApiConfig.BASE_URL,
    val authEndpoint: String,
    val userId: String = "",
    val customerId: String? = null,
    val vendorId: String? = null,
    val storeId: String? = null,
    val vendorStatus: String? = null
)
