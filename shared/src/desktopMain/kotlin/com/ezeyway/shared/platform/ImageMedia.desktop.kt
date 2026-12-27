package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual fun decodeLocalImageBitmap(imageRef: String): ImageBitmap? = runCatching {
    val file = File(imageRef)
    if (!file.exists() || !file.isFile) return@runCatching null
    Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
}.getOrNull()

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
