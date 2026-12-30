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
    private var activeScope: String = "default"

    actual fun configureScope(scope: String) {
        val sanitized = scope.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        activeScope = sanitized.ifBlank { "default" }
    }

    private fun tokenFile(): File {
        val dir = File(System.getProperty("user.home"), ".ezeyway")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "auth_tokens_${activeScope}.dat")
    }

    actual fun saveTokens(tokens: AuthTokens) {
        runCatching {
            tokenFile().writeText("${tokens.accessToken}\n${tokens.refreshToken}")
        }
    }

    actual fun loadTokens(): AuthTokens? = runCatching {
        val file = tokenFile()
        if (!file.exists()) return@runCatching null
        val lines = file.readLines()
        if (lines.size < 2 || lines[0].isBlank() || lines[1].isBlank()) null
        else AuthTokens(lines[0], lines[1])
    }.getOrNull()

    actual fun clearTokens() {
        runCatching {
            val file = tokenFile()
            if (file.exists()) file.delete()
        }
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
    } catch (_: SocketTimeoutException) {
        throw AuthError.Timeout("Request timed out.")
    } finally {
        conn.disconnect()
    }
}
