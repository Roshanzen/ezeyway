package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = null

actual suspend fun fetchRemoteImageBitmap(url: String): ImageBitmap? = null

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit = {}

@Composable
actual fun rememberProfileMediaPicker(
    onPicked: (String) -> Unit,
    onPermissionDenied: (String) -> Unit
): ProfileMediaPickerLaunchers = ProfileMediaPickerLaunchers(
    launchGallery = { onPermissionDenied("Photo picker is not available on this iOS simulator build.") },
    launchCamera = { onPermissionDenied("Camera is not available on this iOS simulator build.") }
)

actual suspend fun processAndCropProfileImage(
    imageRef: String,
    zoom: Float,
    rotationDegrees: Float,
    offsetX: Float,
    offsetY: Float
): Result<String> = Result.failure(UnsupportedOperationException("Image crop not implemented on iOS"))

actual suspend fun uploadImageFile(
    uploadUrl: String,
    fileRef: String,
    bearerToken: String
): Result<String> = Result.failure(UnsupportedOperationException("Multipart upload not implemented on iOS"))
