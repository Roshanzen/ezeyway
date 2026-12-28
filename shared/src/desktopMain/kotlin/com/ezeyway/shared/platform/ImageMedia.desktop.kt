package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = runCatching {
    val file = File(imageRef)
    if (!file.exists() || !file.isFile) return@runCatching null
    Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
}.getOrNull()

actual suspend fun fetchRemoteImageBitmap(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 10000
        }
        if (conn.responseCode !in 200..299) return@runCatching null
        val bytes = conn.inputStream.use { it.readBytes() }
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit {
    return remember(onPicked) {
        {
            runCatching {
                val dialog = FileDialog(null as Frame?, "Select Store Photo", FileDialog.LOAD)
                dialog.setFilenameFilter { _, name ->
                    val lower = name.lowercase()
                    lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
                }
                dialog.isVisible = true
                val dir = dialog.directory
                val file = dialog.file
                if (!dir.isNullOrBlank() && !file.isNullOrBlank()) {
                    onPicked(File(dir, file).absolutePath)
                }
            }
            Unit
        }
    }
}

actual suspend fun uploadImageFile(
    uploadUrl: String,
    fileRef: String,
    bearerToken: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(fileRef)
        require(file.exists() && file.isFile) { "Selected image file not found." }
        val boundary = "----EzeywayBoundary${UUID.randomUUID().toString().replace("-", "")}"
        val conn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        DataOutputStream(conn.outputStream).use { out ->
            out.writeBytes("--$boundary\r\n")
            out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"${file.name}\"\r\n")
            out.writeBytes("Content-Type: application/octet-stream\r\n\r\n")
            out.write(file.readBytes())
            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val baseOrigin = uploadUrl.substringBefore("/api/")
        parseUploadResponseUrl(code, body, baseOrigin).getOrThrow()
    }
}
