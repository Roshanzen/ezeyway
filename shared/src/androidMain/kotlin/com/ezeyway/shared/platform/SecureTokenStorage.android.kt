package com.ezeyway.shared.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.ezeyway.shared.auth.AuthHttpResponse
import com.ezeyway.shared.auth.AuthTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEY_ALIAS = "ezeyway_auth_aes_key"
private const val PREFS_NAME = "ezeyway_secure_tokens"
private const val KEY_ACCESS = "access_enc"
private const val KEY_REFRESH = "refresh_enc"
private const val GCM_TAG_BITS = 128

private var tokenAppContext: Context? = null

fun initAndroidSecureTokenStorage(context: Context) {
    tokenAppContext = context.applicationContext
}

private fun getOrCreateAesKey(): SecretKey {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val existing = ks.getKey(KEY_ALIAS, null)
    if (existing is SecretKey) return existing

    val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    gen.init(
        KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
    )
    return gen.generateKey()
}

private fun encryptString(plain: String): String {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
    val iv = cipher.iv
    val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    val combined = ByteArray(1 + iv.size + ct.size)
    combined[0] = iv.size.toByte()
    System.arraycopy(iv, 0, combined, 1, iv.size)
    System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
    return Base64.encodeToString(combined, Base64.NO_WRAP)
}

private fun decryptString(encoded: String): String? = runCatching {
    val combined = Base64.decode(encoded, Base64.NO_WRAP)
    val ivLen = combined[0].toInt() and 0xFF
    val iv = combined.copyOfRange(1, 1 + ivLen)
    val ct = combined.copyOfRange(1 + ivLen, combined.size)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
    String(cipher.doFinal(ct), Charsets.UTF_8)
}.getOrNull()

actual object SecureTokenStorage {
    actual fun configureScope(scope: String) {
        // Android apps already have isolated app-private SharedPreferences sandboxes.
    }

    actual fun saveTokens(tokens: AuthTokens) {
        val ctx = tokenAppContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ACCESS, encryptString(tokens.accessToken))
            .putString(KEY_REFRESH, encryptString(tokens.refreshToken))
            .apply()
    }

    actual fun loadTokens(): AuthTokens? {
        val ctx = tokenAppContext ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encAccess = prefs.getString(KEY_ACCESS, null) ?: return null
        val encRefresh = prefs.getString(KEY_REFRESH, null) ?: return null
        val access = decryptString(encAccess) ?: return null
        val refresh = decryptString(encRefresh) ?: return null
        return AuthTokens(access, refresh)
    }

    actual fun clearTokens() {
        val ctx = tokenAppContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

actual suspend fun performAuthHttpRequest(
    method: String,
    url: String,
    jsonBody: String?,
    bearerToken: String?,
    timeoutMs: Int
): AuthHttpResponse = withContext(Dispatchers.IO) {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        if (method.equals("PATCH", ignoreCase = true)) {
            requestMethod = "POST"
            setRequestProperty("X-HTTP-Method-Override", "PATCH")
        } else {
            requestMethod = method
        }
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        setRequestProperty("Accept", "application/json")
        if (bearerToken != null) {
            setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        if (jsonBody != null) {
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
        }
    }
    try {
        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        AuthHttpResponse(status, body, conn.getHeaderField("Retry-After"))
    } catch (e: SocketTimeoutException) {
        throw com.ezeyway.shared.auth.AuthError.Timeout("Request timed out.")
    } finally {
        conn.disconnect()
    }
}
