package com.ezeyway.shared.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

private var phase1AppContext: Context? = null

fun initAndroidPhase1Platform(context: Context) {
    phase1AppContext = context.applicationContext
}

actual fun shareOfferText(text: String): Boolean {
    val ctx = phase1AppContext ?: return false
    return try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Offer via WhatsApp or Apps").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(chooser)
        true
    } catch (_: Exception) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Ezeyway Offer", text))
        false
    }
}

actual object FavouriteStoreCache {
    private const val PREFS = "ezeyway_favourites"
    private const val KEY = "store_ids"

    actual fun loadIds(): Set<String> {
        val ctx = phase1AppContext ?: return emptySet()
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet())
            .orEmpty()
    }

    actual fun saveIds(ids: Set<String>) {
        val ctx = phase1AppContext ?: return
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY, ids)
            .apply()
    }
}

actual fun futureIsoTimestamp(hoursFromNow: Int): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
    val targetMs = System.currentTimeMillis() + hoursFromNow.coerceAtLeast(1) * 3600_000L
    return sdf.format(java.util.Date(targetMs))
}
