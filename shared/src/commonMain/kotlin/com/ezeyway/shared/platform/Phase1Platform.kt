package com.ezeyway.shared.platform

/**
 * Shares an offer message via the native OS share sheet (WhatsApp-friendly)
 * with copy-to-clipboard fallback. Returns true if native share opened, false if copied.
 */
expect fun shareOfferText(text: String): Boolean

/**
 * Local offline persistence for guest & logged-in favourite shop IDs.
 */
expect object FavouriteStoreCache {
    fun loadIds(): Set<String>
    fun saveIds(ids: Set<String>)
}

expect fun futureIsoTimestamp(hoursFromNow: Int): String
