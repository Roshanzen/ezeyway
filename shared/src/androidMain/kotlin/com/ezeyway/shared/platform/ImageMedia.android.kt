package com.ezeyway.shared.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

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

@Composable
actual fun rememberProfileMediaPicker(
    onPicked: (String) -> Unit,
    onPermissionDenied: (String) -> Unit
): ProfileMediaPickerLaunchers {
    val context = LocalContext.current
    appContextHolder = context.applicationContext
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPicked(uri.toString())
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onPicked(uri.toString())
        }
    }

    fun startCamera() {
        runCatching {
            val file = File(context.cacheDir, "ezeyway_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            onPermissionDenied("Unable to open camera on this device.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            onPermissionDenied("Camera permission denied. Enable Camera in Settings or choose from Gallery.")
        }
    }

    return remember(galleryLauncher, permissionLauncher) {
        ProfileMediaPickerLaunchers(
            launchGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            launchCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) startCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        )
    }
}

actual suspend fun processAndCropProfileImage(
    imageRef: String,
    zoom: Float,
    rotationDegrees: Float,
    offsetX: Float,
    offsetY: Float
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val ctx = appContextHolder ?: error("Android context unavailable.")
        val rawBytes = if (imageRef.startsWith("/") || imageRef.startsWith("file:")) {
            val path = if (imageRef.startsWith("file:")) Uri.parse(imageRef).path ?: error("Invalid path") else imageRef
            File(path).readBytes()
        } else {
            ctx.contentResolver.openInputStream(Uri.parse(imageRef))?.use { it.readBytes() }
                ?: error("Unable to read selected image.")
        }
        require(rawBytes.isNotEmpty() && rawBytes.size <= 10 * 1024 * 1024) {
            "Image must be under 10 MB."
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
        val mime = opts.outMimeType?.lowercase().orEmpty()
        require(mime in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) {
            "Only JPG, PNG, or WebP images are supported."
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Could not decode image.")

        val rotated = if (rotationDegrees % 360f != 0f) {
            val m = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val minDim = min(rotated.width, rotated.height).toFloat()
        val cropSize = (minDim / zoom.coerceIn(1f, 3f)).roundToInt().coerceIn(1, minDim.toInt())
        val maxShiftX = ((rotated.width - cropSize) / 2f).coerceAtLeast(0f)
        val maxShiftY = ((rotated.height - cropSize) / 2f).coerceAtLeast(0f)
        val cx = (rotated.width / 2f - offsetX.coerceIn(-1f, 1f) * maxShiftX).roundToInt()
        val cy = (rotated.height / 2f - offsetY.coerceIn(-1f, 1f) * maxShiftY).roundToInt()
        val left = (cx - cropSize / 2).coerceIn(0, (rotated.width - cropSize).coerceAtLeast(0))
        val top = (cy - cropSize / 2).coerceIn(0, (rotated.height - cropSize).coerceAtLeast(0))

        val cropped = Bitmap.createBitmap(rotated, left, top, cropSize, cropSize)
        val scaled = if (cropSize != 512) Bitmap.createScaledBitmap(cropped, 512, 512, true) else cropped

        val outFile = File(ctx.cacheDir, "ezeyway_avatar_${System.currentTimeMillis()}.jpg")
        // Re-encoding via Bitmap.compress strips all EXIF metadata (including GPS location)
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
        }
        if (scaled !== cropped) scaled.recycle()
        if (cropped !== rotated) cropped.recycle()
        rotated.recycle()
        outFile.absolutePath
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
