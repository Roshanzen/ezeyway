package com.ezeyway.shared.platform

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter

expect fun decodeLocalImageBitmap(imageRef: String): ImageBitmap?

expect suspend fun fetchRemoteImageBitmap(url: String): ImageBitmap?

data class ProfileMediaPickerLaunchers(
    val launchGallery: () -> Unit,
    val launchCamera: () -> Unit
)

@Composable
expect fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit

@Composable
expect fun rememberProfileMediaPicker(
    onPicked: (String) -> Unit,
    onPermissionDenied: (String) -> Unit
): ProfileMediaPickerLaunchers

expect suspend fun processAndCropProfileImage(
    imageRef: String,
    zoom: Float = 1f,
    rotationDegrees: Float = 0f,
    offsetX: Float = 0f,
    offsetY: Float = 0f
): Result<String>

expect suspend fun uploadImageFile(
    uploadUrl: String,
    fileRef: String,
    bearerToken: String
): Result<String>

fun parseUploadResponseUrl(
    statusCode: Int,
    body: String,
    baseOrigin: String = ""
): Result<String> {
    if (statusCode !in 200..299) {
        val detail = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
        return Result.failure(
            IllegalStateException(detail ?: "Upload failed (HTTP $statusCode): ${body.take(200)}")
        )
    }
    val keys = listOf("url", "image_url", "file_url", "image", "file", "src", "path", "location")
    var extracted = keys
        .firstNotNullOfOrNull { key ->
            Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
        }
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    if (extracted == null) {
        extracted = listOf("images", "files")
            .firstNotNullOfOrNull { arrKey ->
                Regex("\"$arrKey\"\\s*:\\s*\\[\\s*\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
            }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    if (extracted != null) {
        val resolved = if (extracted.startsWith("/") && baseOrigin.isNotBlank()) {
            "${baseOrigin.trimEnd('/')}$extracted"
        } else {
            extracted
        }
        return Result.success(resolved)
    }
    return Result.failure(
        IllegalStateException("Upload succeeded (HTTP $statusCode) but response had no URL. Body: ${body.take(250)}")
    )
}

private val bundledPhotoKeys = setOf(
    "offer_bakery",
    "offer_tea",
    "offer_grocery",
    "offer_fashion",
    "offer_service",
    "story_cafe",
    "avatar_bakery",
    "avatar_tea",
    "avatar_user"
)

private val remoteImageCache = mutableMapOf<String, ImageBitmap>()

@Composable
fun StorePhotoImage(
    imageRef: String?,
    fallbackKey: String,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val cleanRef = imageRef?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanRef != null && (cleanRef.startsWith("http://") || cleanRef.startsWith("https://"))) {
        val remoteBitmap by produceState<ImageBitmap?>(
            initialValue = remoteImageCache[cleanRef],
            key1 = cleanRef
        ) {
            if (value == null) {
                val loaded = fetchRemoteImageBitmap(cleanRef)
                if (loaded != null) {
                    remoteImageCache[cleanRef] = loaded
                    value = loaded
                }
            }
        }
        val bitmap = remoteBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
            return
        }
    } else if (cleanRef != null && !bundledPhotoKeys.contains(cleanRef)) {
        val localBitmap = remember(cleanRef) { decodeLocalImageBitmap(cleanRef) }
        if (localBitmap != null) {
            Image(
                bitmap = localBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
            return
        }
    }

    val assetKey = if (cleanRef != null && bundledPhotoKeys.contains(cleanRef)) cleanRef else fallbackKey
    Image(
        painter = ezeywayPhotoPainter(assetKey),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}
