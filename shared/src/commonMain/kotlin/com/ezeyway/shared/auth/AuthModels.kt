package com.ezeyway.shared.auth

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String
)

data class AuthUser(
    val id: String,
    val phoneE164: String,
    val phoneVerified: Boolean,
    val fullName: String,
    val email: String,
    val username: String = "",
    val avatarUrl: String? = null,
    val customerId: String? = null,
    val vendorId: String? = null,
    val storeId: String? = null,
    val vendorStatus: String? = null
)

data class AppMembershipInfo(
    val appCode: String,
    val status: String
)

data class OtpChallengeResponse(
    val challengeId: String,
    val phoneE164: String,
    val expiresInSeconds: Int,
    val resendAfterSeconds: Int,
    val message: String
)

data class OtpVerifyResponse(
    val tokens: AuthTokens,
    val isNewUser: Boolean,
    val user: AuthUser,
    val apps: List<AppMembershipInfo>,
    val userId: String = user.id,
    val phone: String = user.phoneE164,
    val customerId: String? = user.customerId,
    val vendorId: String? = user.vendorId,
    val storeId: String? = user.storeId,
    val vendorStatus: String? = user.vendorStatus
)

data class VendorAccessPayload(
    val detail: String,
    val userId: String,
    val vendorId: String?,
    val storeId: String?,
    val vendorStatus: String?
)

sealed class AuthError(override val message: String) : Exception(message) {
    class ValidationError(message: String) : AuthError(message)
    class RateLimited(message: String, val retryAfterSeconds: Int) : AuthError(message)
    class InvalidOtp(message: String, val code: String) : AuthError(message)
    class Unauthorized(message: String) : AuthError(message)
    class NetworkError(message: String) : AuthError(message)
    class Timeout(message: String) : AuthError(message)
    class ServerError(message: String, val statusCode: Int) : AuthError(message)
}

data class AuthHttpResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterHeader: String? = null
)
