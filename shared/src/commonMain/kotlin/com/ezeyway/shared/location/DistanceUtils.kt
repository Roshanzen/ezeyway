package com.ezeyway.shared.location

import kotlin.math.*

private const val EARTH_RADIUS_KM = 6371.0

const val DEFAULT_KATHMANDU_LAT: Double = 27.7172
const val DEFAULT_KATHMANDU_LNG: Double = 85.3240

data class NepalPlacePreset(
    val id: String,
    val areaName: String,
    val city: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String get() = "$areaName, $city"
}

val NEPAL_PLACE_PRESETS: List<NepalPlacePreset> = listOf(
    NepalPlacePreset("np-thamel", "Thamel", "Kathmandu", 27.7154, 85.3123),
    NepalPlacePreset("np-baneshwor", "New Baneshwor", "Kathmandu", 27.6915, 85.3420),
    NepalPlacePreset("np-lokanthali", "Lokanthali", "Bhaktapur", 27.6744, 85.3601),
    NepalPlacePreset("np-jhamsikhel", "Jhamsikhel", "Lalitpur", 27.6789, 85.3095),
    NepalPlacePreset("np-patan", "Patan Dhoka", "Lalitpur", 27.6752, 85.3248),
    NepalPlacePreset("np-durbarmarg", "Durbar Marg", "Kathmandu", 27.7107, 85.3175),
    NepalPlacePreset("np-lazimpat", "Lazimpat", "Kathmandu", 27.7218, 85.3202),
    NepalPlacePreset("np-pulchowk", "Pulchowk", "Lalitpur", 27.6782, 85.3169),
    NepalPlacePreset("np-boudha", "Boudha", "Kathmandu", 27.7215, 85.3620),
    NepalPlacePreset("np-koteshwor", "Koteshwor", "Kathmandu", 27.6781, 85.3497),
    NepalPlacePreset("np-suryabinayak", "Suryabinayak", "Bhaktapur", 27.6647, 85.4241),
    NepalPlacePreset("np-valley", "Kathmandu Valley", "Kathmandu", DEFAULT_KATHMANDU_LAT, DEFAULT_KATHMANDU_LNG)
)

fun calculateDistanceKm(
    userLat: Double,
    userLng: Double,
    storeLat: Double,
    storeLng: Double
): Double {
    val dLat = (storeLat - userLat) * PI / 180.0
    val dLon = (storeLng - userLng) * PI / 180.0
    val lat1 = userLat * PI / 180.0
    val lat2 = storeLat * PI / 180.0

    val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return EARTH_RADIUS_KM * c
}

fun calculateEtaMinutes(distanceKm: Double): Int =
    (5 + (distanceKm * 12).roundToInt()).coerceIn(3, 90)

fun formatHumanDistance(distanceKm: Double): String {
    return if (distanceKm < 1.0) {
        val meters = (distanceKm * 1000.0).roundToInt().coerceAtLeast(50)
        "$meters m"
    } else {
        val roundedTenths = (distanceKm * 10.0).roundToInt().coerceAtLeast(10)
        "${roundedTenths / 10}.${roundedTenths % 10} km"
    }
}

fun calculateDistanceAndEta(
    userLat: Double,
    userLng: Double,
    storeLat: Double,
    storeLng: Double
): String {
    val rawKm = calculateDistanceKm(userLat, userLng, storeLat, storeLng)
    val etaMin = calculateEtaMinutes(rawKm)
    return "${formatHumanDistance(rawKm)} · $etaMin min"
}

fun calculateDistanceAndEta(
    userLat: Double,
    userLng: Double,
    storeLat: Double?,
    storeLng: Double?
): String {
    if (storeLat == null || storeLng == null) return "GPS pending"
    return calculateDistanceAndEta(userLat, userLng, storeLat, storeLng)
}

fun calculateDistanceAwayLabel(
    userLat: Double,
    userLng: Double,
    storeLat: Double?,
    storeLng: Double?
): String {
    if (storeLat == null || storeLng == null) return "Nearby"
    val rawKm = calculateDistanceKm(userLat, userLng, storeLat, storeLng)
    return "${formatHumanDistance(rawKm)} away"
}

fun formatLatLng(lat: Double?, lng: Double?): String {
    if (lat == null || lng == null) return "No GPS pinned"
    val latDir = if (lat >= 0) "N" else "S"
    val lngDir = if (lng >= 0) "E" else "W"
    return "${formatCoord(abs(lat))}° $latDir, ${formatCoord(abs(lng))}° $lngDir"
}

fun roundCoord4(value: Double): String = formatCoord(value)

private fun formatCoord(value: Double): String {
    val sign = if (value < 0) "-" else ""
    val scaled = (abs(value) * 10000.0).roundToInt()
    val whole = scaled / 10000
    val frac = (scaled % 10000).toString().padStart(4, '0')
    return "$sign$whole.$frac"
}

fun inferKathmanduArea(lat: Double, lng: Double): Pair<String, String> {
    val nearest = NEPAL_PLACE_PRESETS.minByOrNull { hub ->
        calculateDistanceKm(lat, lng, hub.latitude, hub.longitude)
    }
    return if (nearest != null) nearest.areaName to nearest.city else "Thamel" to "Kathmandu"
}

fun searchNepalPlaces(query: String): List<NepalPlacePreset> {
    val clean = query.trim().lowercase()
    if (clean.isEmpty()) return NEPAL_PLACE_PRESETS
    return NEPAL_PLACE_PRESETS.filter {
        it.areaName.lowercase().contains(clean) || it.city.lowercase().contains(clean)
    }
}
