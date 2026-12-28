package com.ezeyway.shared.platform

import com.ezeyway.shared.auth.AuthHttpResponse
import com.ezeyway.shared.auth.AuthTokens

/**
 * Platform-specific secure token storage:
 * - Android: Android Keystore AES-256-GCM encrypted SharedPreferences
 * - iOS: Keychain Services (SecItemAdd / SecItemCopyMatching / SecItemDelete)
 * - Desktop: Local user-home credential file
 */
expect object SecureTokenStorage {
    fun configureScope(scope: String)
    fun saveTokens(tokens: AuthTokens)
    fun loadTokens(): AuthTokens?
    fun clearTokens()
}

expect suspend fun performAuthHttpRequest(
    method: String,
    url: String,
    jsonBody: String? = null,
    bearerToken: String? = null,
    timeoutMs: Int = 10_000
): AuthHttpResponse
