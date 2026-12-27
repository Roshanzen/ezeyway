package com.ezeyway.shared.auth

import com.ezeyway.shared.network.EzeywayApiConfig
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.performAuthHttpRequest

private fun extractJsonString(json: String, key: String): String? {
    val regex = Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"")
    return regex.find(json)?.groupValues?.getOrNull(1)
}

private fun extractJsonInt(json: String, key: String): Int? {
    val regex = Regex("\"$key\"\\s*:\\s*(\\d+)")
    return regex.find(json)?.groupValues?.getOrNull(1)?.toIntOrNull()
}

private fun extractJsonBoolean(json: String, key: String): Boolean =
    Regex("\"$key\"\\s*:\\s*true").containsMatchIn(json)

private fun escapeJson(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

class AuthApi {
    suspend fun requestOtp(phone: String, deviceId: String = ""): Result<OtpChallengeResponse> = runCatching {
        val body = """{"phone":"${escapeJson(phone)}","device_id":"${escapeJson(deviceId)}"}"""
        val resp = performAuthHttpRequest("POST", EzeywayApiConfig.OTP_REQUEST_ENDPOINT, jsonBody = body)
        when (resp.statusCode) {
            in 200..299 -> OtpChallengeResponse(
                challengeId = extractJsonString(resp.body, "challenge_id") ?: throw AuthError.ServerError("Missing challenge_id", resp.statusCode),
                phoneE164 = extractJsonString(resp.body, "phone") ?: phone,
                expiresInSeconds = extractJsonInt(resp.body, "expires_in") ?: 300,
                resendAfterSeconds = extractJsonInt(resp.body, "resend_after") ?: 60,
                message = extractJsonString(resp.body, "message") ?: "Verification code requested."
            )
            429 -> throw AuthError.RateLimited(
                message = extractJsonString(resp.body, "detail") ?: "Too many OTP requests.",
                retryAfterSeconds = resp.retryAfterHeader?.toIntOrNull() ?: extractJsonInt(resp.body, "retry_after") ?: 60
            )
            400 -> throw AuthError.ValidationError(extractJsonString(resp.body, "detail") ?: "Invalid Nepal mobile number.")
            else -> throw AuthError.ServerError(extractJsonString(resp.body, "detail") ?: "Unable to request OTP.", resp.statusCode)
        }
    }

    suspend fun verifyOtp(
        challengeId: String,
        phone: String,
        otp: String,
        deviceId: String = ""
    ): Result<OtpVerifyResponse> = runCatching {
        val body = """{"challenge_id":"${escapeJson(challengeId)}","phone":"${escapeJson(phone)}","otp":"${escapeJson(otp)}","device_id":"${escapeJson(deviceId)}"}"""
        val resp = performAuthHttpRequest("POST", EzeywayApiConfig.OTP_VERIFY_ENDPOINT, jsonBody = body)
        when (resp.statusCode) {
            in 200..299 -> {
                val access = extractJsonString(resp.body, "access") ?: throw AuthError.ServerError("Missing access token", resp.statusCode)
                val refresh = extractJsonString(resp.body, "refresh") ?: throw AuthError.ServerError("Missing refresh token", resp.statusCode)
                val user = AuthUser(
                    id = extractJsonString(resp.body, "id").orEmpty(),
                    phoneE164 = extractJsonString(resp.body, "phone_e164") ?: phone,
                    phoneVerified = extractJsonBoolean(resp.body, "phone_verified"),
                    fullName = extractJsonString(resp.body, "full_name").orEmpty(),
                    email = extractJsonString(resp.body, "email").orEmpty()
                )
                val apps = Regex("\\{\\s*\"app_code\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"status\"\\s*:\\s*\"([^\"]+)\"")
                    .findAll(resp.body)
                    .map { AppMembershipInfo(it.groupValues[1], it.groupValues[2]) }
                    .toList()
                OtpVerifyResponse(
                    tokens = AuthTokens(access, refresh),
                    isNewUser = extractJsonBoolean(resp.body, "is_new_user"),
                    user = user,
                    apps = apps
                )
            }
            400 -> throw AuthError.InvalidOtp(
                message = extractJsonString(resp.body, "detail") ?: "Invalid verification code.",
                code = extractJsonString(resp.body, "code") ?: "invalid_otp"
            )
            else -> throw AuthError.ServerError(extractJsonString(resp.body, "detail") ?: "Verification failed.", resp.statusCode)
        }
    }

    suspend fun refreshTokens(refreshToken: String, deviceId: String = ""): Result<AuthTokens> = runCatching {
        val body = """{"refresh":"${escapeJson(refreshToken)}","device_id":"${escapeJson(deviceId)}"}"""
        val resp = performAuthHttpRequest("POST", EzeywayApiConfig.TOKEN_REFRESH_ENDPOINT, jsonBody = body)
        when (resp.statusCode) {
            in 200..299 -> AuthTokens(
                accessToken = extractJsonString(resp.body, "access") ?: throw AuthError.Unauthorized("Missing access token"),
                refreshToken = extractJsonString(resp.body, "refresh") ?: throw AuthError.Unauthorized("Missing refresh token")
            )
            401 -> throw AuthError.Unauthorized(extractJsonString(resp.body, "detail") ?: "Session expired.")
            else -> throw AuthError.ServerError("Token refresh failed.", resp.statusCode)
        }
    }

    suspend fun getMe(accessToken: String): Result<AuthUser> = runCatching {
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.ME_ENDPOINT, bearerToken = accessToken)
        when (resp.statusCode) {
            in 200..299 -> AuthUser(
                id = extractJsonString(resp.body, "id").orEmpty(),
                phoneE164 = extractJsonString(resp.body, "phone_e164").orEmpty(),
                phoneVerified = extractJsonBoolean(resp.body, "phone_verified"),
                fullName = extractJsonString(resp.body, "full_name").orEmpty(),
                email = extractJsonString(resp.body, "email").orEmpty()
            )
            401 -> throw AuthError.Unauthorized("Session expired.")
            else -> throw AuthError.ServerError("Unable to load user profile.", resp.statusCode)
        }
    }

    suspend fun getMyApps(accessToken: String): Result<List<AppMembershipInfo>> = runCatching {
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.ME_APPS_ENDPOINT, bearerToken = accessToken)
        when (resp.statusCode) {
            in 200..299 -> Regex("\\{\\s*\"app_code\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"status\"\\s*:\\s*\"([^\"]+)\"")
                .findAll(resp.body)
                .map { AppMembershipInfo(it.groupValues[1], it.groupValues[2]) }
                .toList()
            401 -> throw AuthError.Unauthorized("Session expired.")
            else -> throw AuthError.ServerError("Unable to load app memberships.", resp.statusCode)
        }
    }

    suspend fun logout(accessToken: String, refreshToken: String): Result<Unit> = runCatching {
        val body = """{"refresh":"${escapeJson(refreshToken)}"}"""
        performAuthHttpRequest("POST", EzeywayApiConfig.LOGOUT_ENDPOINT, jsonBody = body, bearerToken = accessToken)
        Unit
    }
}

class AuthRepository(private val api: AuthApi = AuthApi()) {
    fun currentTokens(): AuthTokens? = SecureTokenStorage.loadTokens()

    suspend fun requestOtp(phone: String, deviceId: String = ""): Result<OtpChallengeResponse> =
        api.requestOtp(phone, deviceId)

    suspend fun verifyOtpAndSaveSession(
        challengeId: String,
        phone: String,
        otp: String,
        deviceId: String = ""
    ): Result<OtpVerifyResponse> {
        val res = api.verifyOtp(challengeId, phone, otp, deviceId)
        res.onSuccess { SecureTokenStorage.saveTokens(it.tokens) }
        return res
    }

    suspend fun refreshSession(deviceId: String = ""): Result<AuthTokens> {
        val existing = SecureTokenStorage.loadTokens() ?: return Result.failure(AuthError.Unauthorized("No active session."))
        val res = api.refreshTokens(existing.refreshToken, deviceId)
        res.onSuccess { SecureTokenStorage.saveTokens(it) }
        res.onFailure { if (it is AuthError.Unauthorized) SecureTokenStorage.clearTokens() }
        return res
    }

    suspend fun getMe(): Result<AuthUser> {
        val existing = SecureTokenStorage.loadTokens() ?: return Result.failure(AuthError.Unauthorized("Not signed in."))
        val first = api.getMe(existing.accessToken)
        if (first.isSuccess) return first
        if (first.exceptionOrNull() is AuthError.Unauthorized) {
            val refreshed = refreshSession().getOrElse { return Result.failure(it) }
            return api.getMe(refreshed.accessToken)
        }
        return first
    }

    suspend fun getMyApps(): Result<List<AppMembershipInfo>> {
        val existing = SecureTokenStorage.loadTokens() ?: return Result.failure(AuthError.Unauthorized("Not signed in."))
        return api.getMyApps(existing.accessToken)
    }

    suspend fun logout() {
        val existing = SecureTokenStorage.loadTokens()
        if (existing != null) {
            api.logout(existing.accessToken, existing.refreshToken)
        }
        SecureTokenStorage.clearTokens()
    }
}
