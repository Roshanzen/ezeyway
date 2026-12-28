package com.ezeyway.shared.platform

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.auth.AuthHttpResponse
import com.ezeyway.shared.auth.AuthTokens
import kotlinx.cinterop.*
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.*
import platform.Security.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val KEYCHAIN_SERVICE = "com.ezeyway.auth"

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun keychainSave(account: String, value: String) {
    keychainDelete(account)
    val data = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
    val query = CFDictionaryCreateMutable(null, 4, null, null)
    CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
    CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(KEYCHAIN_SERVICE))
    CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(account))
    CFDictionaryAddValue(query, kSecValueData, CFBridgingRetain(data))
    SecItemAdd(query, null)
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun keychainRead(account: String): String? = memScoped {
    val query = CFDictionaryCreateMutable(null, 5, null, null)
    CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
    CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(KEYCHAIN_SERVICE))
    CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(account))
    CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
    CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
    val result = alloc<CFTypeRefVar>()
    val status = SecItemCopyMatching(query, result.ptr)
    if (status != errSecSuccess) return@memScoped null
    val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
    NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
}

@OptIn(ExperimentalForeignApi::class)
private fun keychainDelete(account: String) {
    val query = CFDictionaryCreateMutable(null, 3, null, null)
    CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
    CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(KEYCHAIN_SERVICE))
    CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(account))
    SecItemDelete(query)
}

actual object SecureTokenStorage {
    private var activeScope: String = "default"

    actual fun configureScope(scope: String) {
        activeScope = scope.trim().lowercase().ifBlank { "default" }
    }

    actual fun saveTokens(tokens: AuthTokens) {
        keychainSave("${activeScope}_access_token", tokens.accessToken)
        keychainSave("${activeScope}_refresh_token", tokens.refreshToken)
    }

    actual fun loadTokens(): AuthTokens? {
        val access = keychainRead("${activeScope}_access_token") ?: return null
        val refresh = keychainRead("${activeScope}_refresh_token") ?: return null
        return AuthTokens(access, refresh)
    }

    actual fun clearTokens() {
        keychainDelete("${activeScope}_access_token")
        keychainDelete("${activeScope}_refresh_token")
    }
}

actual suspend fun performAuthHttpRequest(
    method: String,
    url: String,
    jsonBody: String?,
    bearerToken: String?,
    timeoutMs: Int
): AuthHttpResponse = suspendCancellableCoroutine { cont ->
    val nsUrl = NSURL.URLWithString(url) ?: run {
        cont.resumeWithException(AuthError.NetworkError("Invalid URL"))
        return@suspendCancellableCoroutine
    }
    val request = NSMutableURLRequest.requestWithURL(nsUrl).apply {
        setHTTPMethod(method)
        setTimeoutInterval(timeoutMs / 1000.0)
        setValue("application/json", forHTTPHeaderField = "Accept")
        if (bearerToken != null) {
            setValue("Bearer $bearerToken", forHTTPHeaderField = "Authorization")
        }
        if (jsonBody != null) {
            setValue("application/json; charset=utf-8", forHTTPHeaderField = "Content-Type")
            setHTTPBody((jsonBody as NSString).dataUsingEncoding(NSUTF8StringEncoding))
        }
    }
    val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
        if (error != null) {
            cont.resumeWithException(AuthError.NetworkError(error.localizedDescription))
            return@dataTaskWithRequest
        }
        val httpResp = response as? NSHTTPURLResponse
        val statusCode = httpResp?.statusCode?.toInt() ?: 0
        val body = data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }.orEmpty()
        val retryAfter = httpResp?.valueForHTTPHeaderField("Retry-After")
        cont.resume(AuthHttpResponse(statusCode, body, retryAfter))
    }
    cont.invokeOnCancellation { task.cancel() }
    task.resume()
}
