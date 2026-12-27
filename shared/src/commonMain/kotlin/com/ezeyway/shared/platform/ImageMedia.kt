package com.ezeyway.shared.platform

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.ezeyway.shared.ui.components.ezeywayPhotoPainter

expect fun decodeLocalImageBitmap(imageRef: String): ImageBitmap?

@Composable
expect fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit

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

@Composable
fun StorePhotoImage(
    imageRef: String?,
    fallbackKey: String,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val cleanRef = imageRef?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanRef != null && !bundledPhotoKeys.contains(cleanRef)) {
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
