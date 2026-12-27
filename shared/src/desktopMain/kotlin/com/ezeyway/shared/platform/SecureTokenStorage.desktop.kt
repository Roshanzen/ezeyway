package com.ezeyway.shared.platform

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.auth.AuthHttpResponse
import com.ezeyway.shared.auth.AuthTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

actual object SecureTokenStorage {
    private val tokenFile: File by lazy {
        val dir = File(System.getProperty("user.home"), ".ezeyway")
        if (!dir.exists()) dir.mkdirs()
        File(dir, "auth_tokens.dat")
    }

    actual fun saveTokens(tokens: AuthTokens) {
        runCatching {
            tokenFile.writeText("${tokens.accessToken}\n${tokens.refreshToken}")
        }
    }

    actual fun loadTokens(): AuthTokens? = runCatching {
        if (!tokenFile.exists()) return@runCatching null
        val lines = tokenFile.readLines()
        if (lines.size < 2 || lines[0].isBlank() || lines[1].isBlank()) null
        else AuthTokens(lines[0], lines[1])
    }.getOrNull()

    actual fun clearTokens() {
        runCatching { if (tokenFile.exists()) tokenFile.delete() }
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
        requestMethod = method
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
    } catch (_: SocketTimeoutException) {
        throw AuthError.Timeout("Request timed out.")
    } finally {
        conn.disconnect()
    }
}
