package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = null

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String) -> Unit): () -> Unit = {}
