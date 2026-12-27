package com.ezeyway.shared.platform

data class CachedUserGeo(
    val latitude: Double,
    val longitude: Double,
    val areaName: String,
    val city: String,
    val isFallback: Boolean = false
)

expect object LocalUserGeoCache {
    fun save(geo: CachedUserGeo)
    fun load(): CachedUserGeo?
}
