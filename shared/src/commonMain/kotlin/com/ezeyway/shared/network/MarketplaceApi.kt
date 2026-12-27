package com.ezeyway.shared.network

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.performAuthHttpRequest

data class RemoteStoreDto(
    val id: String,
    val name: String,
    val category: String,
    val locality: String,
    val district: String,
    val latitude: Double?,
    val longitude: Double?,
    val isOpen: Boolean,
    val distanceLabel: String?
)

data class RemoteOfferDto(
    val id: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val badgeLabel: String,
    val qrCode: String,
    val dealPrice: String,
    val remainingSlots: Int,
    val locality: String,
    val district: String,
    val distanceLabel: String?
)

data class RemoteVoucherDto(
    val id: String,
    val offerId: String,
    val offerTitle: String,
    val storeName: String,
    val qrToken: String,
    val status: String
)

private fun jStr(obj: String, key: String): String? =
    Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(obj)?.groupValues?.getOrNull(1)

private fun jNum(obj: String, key: String): Double? =
    Regex("\"$key\"\\s*:\\s*\"?(-?\\d+(?:\\.\\d+)?)\"?").find(obj)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

private fun jInt(obj: String, key: String): Int? =
    Regex("\"$key\"\\s*:\\s*(\\d+)").find(obj)?.groupValues?.getOrNull(1)?.toIntOrNull()

private fun jBool(obj: String, key: String): Boolean =
    Regex("\"$key\"\\s*:\\s*true").containsMatchIn(obj)

private fun splitJsonObjectsInResults(json: String): List<String> {
    val idx = json.indexOf("\"results\"")
    if (idx < 0) return emptyList()
    val start = json.indexOf('[', idx)
    val end = json.lastIndexOf(']')
    if (start < 0 || end <= start) return emptyList()
    val arrayBody = json.substring(start + 1, end).trim()
    if (arrayBody.isEmpty()) return emptyList()
    val objects = mutableListOf<String>()
    var depth = 0
    var objStart = -1
    for (i in arrayBody.indices) {
        when (arrayBody[i]) {
            '{' -> {
                if (depth == 0) objStart = i
                depth++
            }
            '}' -> {
                depth--
                if (depth == 0 && objStart >= 0) {
                    objects.add(arrayBody.substring(objStart, i + 1))
                    objStart = -1
                }
            }
        }
    }
    return objects
}

class MarketplaceApi {
    suspend fun checkHealth(): Result<Boolean> = runCatching {
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.HEALTH_ENDPOINT)
        resp.statusCode in 200..299
    }

    suspend fun fetchPublicStores(lat: Double, lng: Double, radiusKm: Double = 3.0): Result<List<RemoteStoreDto>> = runCatching {
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.storesFeedUrl(lat, lng, radiusKm))
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load stores.", resp.statusCode)
        }
        splitJsonObjectsInResults(resp.body).mapNotNull { obj ->
            val id = jStr(obj, "id") ?: return@mapNotNull null
            RemoteStoreDto(
                id = id,
                name = jStr(obj, "name").orEmpty(),
                category = jStr(obj, "category").orEmpty(),
                locality = jStr(obj, "locality").orEmpty(),
                district = jStr(obj, "district").orEmpty(),
                latitude = jNum(obj, "latitude"),
                longitude = jNum(obj, "longitude"),
                isOpen = jBool(obj, "is_open"),
                distanceLabel = jStr(obj, "distance_label")
            )
        }
    }

    suspend fun fetchPublicOffers(lat: Double, lng: Double, radiusKm: Double = 3.0): Result<List<RemoteOfferDto>> = runCatching {
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.offersFeedUrl(lat, lng, radiusKm))
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load offers.", resp.statusCode)
        }
        parseOfferResults(resp.body)
    }

    /**
     * Strictly vendor-scoped authenticated offers endpoint (/api/v1/vendor/offers/).
     * Never falls back to the public customer offers feed.
     */
    suspend fun fetchVendorOffers(): Result<List<RemoteOfferDto>> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor authentication required.")
        val resp = performAuthHttpRequest(
            method = "GET",
            url = EzeywayApiConfig.VENDOR_SCOPED_OFFERS_ENDPOINT,
            bearerToken = access
        )
        if (resp.statusCode == 401 || resp.statusCode == 403) {
            throw AuthError.Unauthorized(jStr(resp.body, "detail") ?: "Unauthorized vendor session.")
        }
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load vendor offers.", resp.statusCode)
        }
        parseOfferResults(resp.body)
    }

    private fun parseOfferResults(body: String): List<RemoteOfferDto> =
        splitJsonObjectsInResults(body).mapNotNull { obj ->
            val id = jStr(obj, "id") ?: return@mapNotNull null
            RemoteOfferDto(
                id = id,
                storeId = jStr(obj, "store_id") ?: jStr(obj, "store").orEmpty(),
                storeName = jStr(obj, "store_name").orEmpty(),
                title = jStr(obj, "title").orEmpty(),
                badgeLabel = jStr(obj, "badge_label").orEmpty(),
                qrCode = jStr(obj, "qr_code").orEmpty(),
                dealPrice = jStr(obj, "deal_price").orEmpty(),
                remainingSlots = jInt(obj, "remaining_slots") ?: 0,
                locality = jStr(obj, "locality").orEmpty(),
                district = jStr(obj, "district").orEmpty(),
                distanceLabel = jStr(obj, "distance_label")
            )
        }

    suspend fun claimVoucher(offerId: String): Result<RemoteVoucherDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Sign in required to claim voucher.")
        val resp = performAuthHttpRequest(
            method = "POST",
            url = EzeywayApiConfig.VOUCHERS_CLAIM_ENDPOINT,
            jsonBody = """{"offer_id":"$offerId"}""",
            bearerToken = access
        )
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(jStr(resp.body, "detail") ?: "Unable to claim voucher.", resp.statusCode)
        }
        RemoteVoucherDto(
            id = jStr(resp.body, "id").orEmpty(),
            offerId = jStr(resp.body, "offer") ?: offerId,
            offerTitle = jStr(resp.body, "offer_title").orEmpty(),
            storeName = jStr(resp.body, "store_name").orEmpty(),
            qrToken = jStr(resp.body, "qr_token").orEmpty(),
            status = jStr(resp.body, "status") ?: "ACTIVE"
        )
    }

    suspend fun verifyVoucherQr(qrToken: String): Result<RemoteVoucherDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor sign-in required to verify QR.")
        val safeToken = qrToken.trim().uppercase().replace("\"", "")
        val resp = performAuthHttpRequest(
            method = "POST",
            url = EzeywayApiConfig.QR_VERIFY_ENDPOINT,
            jsonBody = """{"qr_token":"$safeToken"}""",
            bearerToken = access
        )
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(jStr(resp.body, "detail") ?: "QR verification failed.", resp.statusCode)
        }
        RemoteVoucherDto(
            id = jStr(resp.body, "id").orEmpty(),
            offerId = jStr(resp.body, "offer").orEmpty(),
            offerTitle = jStr(resp.body, "offer_title").orEmpty(),
            storeName = jStr(resp.body, "store_name").orEmpty(),
            qrToken = jStr(resp.body, "qr_token") ?: safeToken,
            status = jStr(resp.body, "status") ?: "REDEEMED"
        )
    }

    suspend fun updateStoreLocation(
        storeId: String,
        latitude: Double,
        longitude: Double,
        locality: String,
        municipality: String,
        district: String,
        landmark: String
    ): Result<Boolean> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor sign-in required.")
        val body = """{"latitude":$latitude,"longitude":$longitude,"locality":"${locality.replace("\"", "")}","municipality":"${municipality.replace("\"", "")}","district":"${district.replace("\"", "")}","landmark":"${landmark.replace("\"", "")}"}"""
        val resp = performAuthHttpRequest(
            method = "PATCH",
            url = EzeywayApiConfig.vendorStoreLocationUrl(storeId),
            jsonBody = body,
            bearerToken = access
        )
        resp.statusCode in 200..299
    }
}
