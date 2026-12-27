package com.ezeyway.shared.platform

import android.content.Context
import android.content.SharedPreferences

private var geoPrefs: SharedPreferences? = null

fun initAndroidGeoCacheContext(context: Context) {
    if (geoPrefs == null) {
        geoPrefs = context.applicationContext.getSharedPreferences("ezeyway_user_geo_cache", Context.MODE_PRIVATE)
    }
}

actual object LocalUserGeoCache {
    actual fun save(geo: CachedUserGeo) {
        geoPrefs?.edit()?.apply {
            putString("lat", geo.latitude.toString())
            putString("lng", geo.longitude.toString())
            putString("area", geo.areaName)
            putString("city", geo.city)
            putBoolean("fallback", geo.isFallback)
            apply()
        }
    }

    actual fun load(): CachedUserGeo? {
        val prefs = geoPrefs ?: return null
        val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString("lng", null)?.toDoubleOrNull() ?: return null
        val area = prefs.getString("area", null)?.takeIf { it.isNotBlank() } ?: "Thamel"
        val city = prefs.getString("city", null)?.takeIf { it.isNotBlank() } ?: "Kathmandu"
        val fallback = prefs.getBoolean("fallback", false)
        return CachedUserGeo(lat, lng, area, city, fallback)
    }
}
