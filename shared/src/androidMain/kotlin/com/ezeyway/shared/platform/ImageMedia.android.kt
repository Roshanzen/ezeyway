package com.ezeyway.shared.platform

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private var appContextHolder: Context? = null

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = runCatching {
    if (imageRef.startsWith("/") || imageRef.startsWith("file:")) {
        val path = if (imageRef.startsWith("file:")) Uri.parse(imageRef).path ?: return@runCatching null else imageRef
        val file = File(path)
        if (!file.exists()) return@runCatching null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } else {
        val ctx = appContextHolder ?: return@runCatching null
        ctx.contentResolver.openInputStream(Uri.parse(imageRef))?.use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    }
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
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    appContextHolder = context.applicationContext
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPicked(uri.toString())
        }
    }
    return remember(launcher) {
        { launcher.launch("image/*") }
    }
}

actual suspend fun uploadImageFile(
    uploadUrl: String,
    fileRef: String,
    bearerToken: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val bytes = if (fileRef.startsWith("/") || fileRef.startsWith("file:")) {
            val path = if (fileRef.startsWith("file:")) Uri.parse(fileRef).path ?: error("Invalid file URI") else fileRef
            File(path).readBytes()
        } else {
            val ctx = appContextHolder ?: error("Android context unavailable for image upload.")
            ctx.contentResolver.openInputStream(Uri.parse(fileRef))?.use { it.readBytes() }
                ?: error("Unable to read selected image.")
        }
        val fileName = fileRef.substringAfterLast('/').substringBefore('?').ifBlank { "offer.jpg" }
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
            out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"$fileName\"\r\n")
            out.writeBytes("Content-Type: application/octet-stream\r\n\r\n")
            out.write(bytes)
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
