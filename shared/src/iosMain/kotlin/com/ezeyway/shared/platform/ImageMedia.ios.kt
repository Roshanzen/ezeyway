package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = null

actual suspend fun fetchRemoteImageBitmap(url: String): ImageBitmap? = null

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit = {}

actual suspend fun uploadImageFile(
    uploadUrl: String,
    fileRef: String,
    bearerToken: String
): Result<String> = Result.failure(UnsupportedOperationException("Multipart upload not implemented on iOS"))
