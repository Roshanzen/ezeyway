package com.ezeyway.shared.platform

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

actual fun shareOfferText(text: String): Boolean {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
    return false // Copied to clipboard on desktop
}

actual object FavouriteStoreCache {
    private val file: File by lazy {
        val dir = File(System.getProperty("user.home"), ".ezeyway")
        if (!dir.exists()) dir.mkdirs()
        File(dir, "favourite_stores.txt")
    }

    actual fun loadIds(): Set<String> = runCatching {
        if (!file.exists()) return@runCatching emptySet()
        file.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }.getOrDefault(emptySet())

    actual fun saveIds(ids: Set<String>) {
        runCatching {
            file.writeText(ids.joinToString("\n"))
        }
    }
}

actual fun futureIsoTimestamp(hoursFromNow: Int): String =
    java.time.Instant.now().plusSeconds(hoursFromNow.coerceAtLeast(1) * 3600L).toString()
