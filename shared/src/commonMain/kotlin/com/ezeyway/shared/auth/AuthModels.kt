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
    val email: String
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
    val apps: List<AppMembershipInfo>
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
