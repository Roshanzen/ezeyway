package com.ezeyway.shared.platform

import platform.Foundation.NSUserDefaults
import platform.UIKit.UIPasteboard

actual fun shareOfferText(text: String): Boolean {
    UIPasteboard.generalPasteboard.string = text
    return false // Clipboard fallback; wire UIActivityViewController in iOS host when building on macOS
}

actual object FavouriteStoreCache {
    private const val KEY = "ezeyway_favourite_store_ids"

    actual fun loadIds(): Set<String> {
        val list = NSUserDefaults.standardUserDefaults.arrayForKey(KEY) ?: return emptySet()
        return list.mapNotNull { it as? String }.toSet()
    }

    actual fun saveIds(ids: Set<String>) {
        NSUserDefaults.standardUserDefaults.setObject(ids.toList(), forKey = KEY)
    }
}
