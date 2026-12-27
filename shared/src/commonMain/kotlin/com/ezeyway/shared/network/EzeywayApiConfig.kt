package com.ezeyway.shared.network

import com.ezeyway.shared.location.roundCoord4
import com.ezeyway.shared.model.UserRole

object EzeywayApiConfig {
    const val BASE_URL: String = "https://ezeyway.com/api/v1"
    const val CUSTOMER_LOGIN_ENDPOINT: String = "$BASE_URL/auth/customer/login/"
    const val CUSTOMER_REGISTER_ENDPOINT: String = "$BASE_URL/auth/customer/register/"
    const val VENDOR_LOGIN_ENDPOINT: String = "$BASE_URL/auth/vendor/login/"
    const val VENDOR_REGISTER_ENDPOINT: String = "$BASE_URL/auth/vendor/register/"
    const val STORES_ENDPOINT: String = "$BASE_URL/stores/"
    const val VENDORS_ENDPOINT: String = "$BASE_URL/vendors/"
    const val OFFERS_ENDPOINT: String = "$BASE_URL/offers/"
    const val REELS_ENDPOINT: String = "$BASE_URL/reels/"
    const val REVERSE_GEO_ENDPOINT: String = "$BASE_URL/geo/reverse/"
    const val QR_VERIFY_ENDPOINT: String = "$BASE_URL/qr/verify/"

    fun authEndpoint(role: UserRole, isSignUp: Boolean): String = when (role) {
        UserRole.USER -> if (isSignUp) CUSTOMER_REGISTER_ENDPOINT else CUSTOMER_LOGIN_ENDPOINT
        UserRole.BUSINESS -> if (isSignUp) VENDOR_REGISTER_ENDPOINT else VENDOR_LOGIN_ENDPOINT
    }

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
    val authEndpoint: String
)
