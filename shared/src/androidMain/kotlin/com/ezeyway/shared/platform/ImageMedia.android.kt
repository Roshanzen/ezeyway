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
import java.io.File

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
