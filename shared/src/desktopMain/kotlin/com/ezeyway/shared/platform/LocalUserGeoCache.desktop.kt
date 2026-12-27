package com.ezeyway.shared.platform

import java.io.File

actual object LocalUserGeoCache {
    private val cacheFile: File by lazy {
        val dir = File(System.getProperty("user.home"), ".ezeyway")
        if (!dir.exists()) dir.mkdirs()
        File(dir, "user_geo_cache.txt")
    }

    actual fun save(geo: CachedUserGeo) {
        runCatching {
            val lines = listOf(
                "lat=${geo.latitude}",
                "lng=${geo.longitude}",
                "area=${geo.areaName.replace('\n', ' ')}",
                "city=${geo.city.replace('\n', ' ')}",
                "fallback=${geo.isFallback}"
            )
            cacheFile.writeText(lines.joinToString("\n"))
        }
    }

    actual fun load(): CachedUserGeo? = runCatching {
        if (!cacheFile.exists()) return@runCatching null
        val map = cacheFile.readLines().mapNotNull { line ->
            val idx = line.indexOf('=')
            if (idx <= 0) null else line.substring(0, idx) to line.substring(idx + 1)
        }.toMap()
        val lat = map["lat"]?.toDoubleOrNull() ?: return@runCatching null
        val lng = map["lng"]?.toDoubleOrNull() ?: return@runCatching null
        val area = map["area"]?.takeIf { it.isNotBlank() } ?: "Thamel"
        val city = map["city"]?.takeIf { it.isNotBlank() } ?: "Kathmandu"
        val fallback = map["fallback"]?.toBooleanStrictOrNull() ?: false
        CachedUserGeo(lat, lng, area, city, fallback)
    }.getOrNull()
}
