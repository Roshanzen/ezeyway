package com.ezeyway.shared.platform

import platform.Foundation.NSUserDefaults

actual object LocalUserGeoCache {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun save(geo: CachedUserGeo) {
        defaults.setDouble(geo.latitude, forKey = "ezeyway_geo_lat")
        defaults.setDouble(geo.longitude, forKey = "ezeyway_geo_lng")
        defaults.setObject(geo.areaName, forKey = "ezeyway_geo_area")
        defaults.setObject(geo.city, forKey = "ezeyway_geo_city")
        defaults.setBool(geo.isFallback, forKey = "ezeyway_geo_fallback")
    }

    actual fun load(): CachedUserGeo? {
        val area = defaults.stringForKey("ezeyway_geo_area") ?: return null
        val city = defaults.stringForKey("ezeyway_geo_city") ?: "Kathmandu"
        val lat = defaults.doubleForKey("ezeyway_geo_lat")
        val lng = defaults.doubleForKey("ezeyway_geo_lng")
        if (lat == 0.0 && lng == 0.0) return null
        val fallback = defaults.boolForKey("ezeyway_geo_fallback")
        return CachedUserGeo(lat, lng, area, city, fallback)
    }
}
