package com.ezeyway.shared.network

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.performAuthHttpRequest
import com.ezeyway.shared.platform.uploadImageFile

data class RemoteStoreDto(
    val id: String,
    val name: String,
    val category: String,
    val locality: String,
    val district: String,
    val latitude: Double?,
    val longitude: Double?,
    val isOpen: Boolean,
    val distanceLabel: String?,
    val logoUrl: String? = null,
    val coverImageUrl: String? = null,
    val description: String = "",
    val phoneNumber: String = "",
    val rating: Double = 0.0,
    val reviewsCount: Int = 0
)

data class RemoteOfferDto(
    val id: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val badgeLabel: String,
    val qrCode: String,
    val originalPrice: String = "",
    val dealPrice: String,
    val remainingSlots: Int,
    val status: String = "LIVE",
    val imageUrl: String? = null,
    val locality: String,
    val district: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceLabel: String?,
    val likesCount: Int = 0,
    val likedByUser: Boolean = false,
    val reviewsCount: Int = 0
)

data class RemoteVoucherDto(
    val id: String,
    val offerId: String,
    val offerTitle: String,
    val storeName: String,
    val qrToken: String,
    val status: String,
    val customerName: String = "",
    val customerPhone: String = "",
    val dealPrice: String = "",
    val redeemedAt: String? = null
)

data class RemoteReviewDto(
    val id: String,
    val voucherId: String,
    val offerId: String,
    val storeId: String,
    val storeName: String,
    val customerName: String,
    val rating: Int,
    val comment: String,
    val merchantReply: String?,
    val qrToken: String,
    val createdAt: String
)

data class RemoteOfferCommentDto(
    val id: String,
    val offerId: String,
    val authorName: String,
    val text: String,
    val rating: Int,
    val createdAt: String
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
                distanceLabel = jStr(obj, "distance_label"),
                logoUrl = jStr(obj, "logo_url")?.takeIf { it.isNotBlank() },
                coverImageUrl = jStr(obj, "cover_image_url")?.takeIf { it.isNotBlank() },
                description = jStr(obj, "description").orEmpty(),
                phoneNumber = jStr(obj, "phone") ?: jStr(obj, "phone_number").orEmpty(),
                rating = jNum(obj, "rating") ?: 0.0,
                reviewsCount = jInt(obj, "reviews_count") ?: 0
            )
        }
    }

    suspend fun fetchVendorStore(): Result<RemoteStoreDto?> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor authentication required.")
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.VENDOR_STORES_ENDPOINT, bearerToken = access)
        if (resp.statusCode == 401 || resp.statusCode == 403) {
            throw AuthError.Unauthorized(jStr(resp.body, "detail") ?: "Unauthorized vendor session.")
        }
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load vendor store.", resp.statusCode)
        }
        splitJsonObjectsInResults(resp.body).firstOrNull()?.let { obj ->
            val id = jStr(obj, "id") ?: return@let null
            RemoteStoreDto(
                id = id,
                name = jStr(obj, "name").orEmpty(),
                category = jStr(obj, "category").orEmpty(),
                locality = jStr(obj, "locality").orEmpty(),
                district = jStr(obj, "district").orEmpty(),
                latitude = jNum(obj, "latitude"),
                longitude = jNum(obj, "longitude"),
                isOpen = jBool(obj, "is_open"),
                distanceLabel = jStr(obj, "distance_label"),
                logoUrl = jStr(obj, "logo_url")?.takeIf { it.isNotBlank() },
                coverImageUrl = jStr(obj, "cover_image_url")?.takeIf { it.isNotBlank() },
                description = jStr(obj, "description").orEmpty(),
                phoneNumber = jStr(obj, "phone") ?: jStr(obj, "phone_number").orEmpty(),
                rating = jNum(obj, "rating") ?: 0.0,
                reviewsCount = jInt(obj, "reviews_count") ?: 0
            )
        }
    }

    suspend fun fetchPublicOffers(lat: Double, lng: Double, radiusKm: Double = 3.0): Result<List<RemoteOfferDto>> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.offersFeedUrl(lat, lng, radiusKm), bearerToken = access)
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load offers.", resp.statusCode)
        }
        parseOfferResults(resp.body)
    }

    suspend fun toggleOfferLike(offerId: String): Result<Pair<Boolean, Int>> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Sign in required to like offers.")
        val resp = performAuthHttpRequest(
            method = "POST",
            url = "${EzeywayApiConfig.OFFERS_ENDPOINT}$offerId/like/",
            jsonBody = "{}",
            bearerToken = access
        )
        if (resp.statusCode == 401 || resp.statusCode == 403) {
            throw AuthError.Unauthorized(jStr(resp.body, "detail") ?: "Sign in required to like offers.")
        }
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(jStr(resp.body, "detail") ?: "Failed to update like.", resp.statusCode)
        }
        val liked = jBool(resp.body, "liked")
        val count = jInt(resp.body, "likes_count") ?: 0
        liked to count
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

    private fun parseOfferObject(obj: String): RemoteOfferDto? {
        val id = jStr(obj, "id") ?: return null
        return RemoteOfferDto(
            id = id,
            storeId = jStr(obj, "store_id") ?: jStr(obj, "store").orEmpty(),
            storeName = jStr(obj, "store_name").orEmpty(),
            title = jStr(obj, "title").orEmpty(),
            badgeLabel = jStr(obj, "badge_label") ?: jStr(obj, "discount_label").orEmpty(),
            qrCode = jStr(obj, "qr_code").orEmpty(),
            originalPrice = jStr(obj, "original_price").orEmpty(),
            dealPrice = jStr(obj, "deal_price").orEmpty(),
            remainingSlots = jInt(obj, "remaining_slots") ?: 0,
            status = jStr(obj, "status") ?: "LIVE",
            imageUrl = jStr(obj, "image_url")?.takeIf { it.isNotBlank() },
            locality = jStr(obj, "locality").orEmpty(),
            district = jStr(obj, "district").orEmpty(),
            latitude = jNum(obj, "latitude"),
            longitude = jNum(obj, "longitude"),
            distanceLabel = jStr(obj, "distance_label"),
            likesCount = jInt(obj, "likes_count") ?: 0,
            likedByUser = jBool(obj, "liked_by_user"),
            reviewsCount = jInt(obj, "reviews_count") ?: 0
        )
    }

    private fun parseOfferResults(body: String): List<RemoteOfferDto> =
        splitJsonObjectsInResults(body).mapNotNull(::parseOfferObject)

    suspend fun uploadImage(localFileRef: String): Result<String> {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: return Result.failure(AuthError.Unauthorized("Sign in required to upload images."))
        return uploadImageFile(
            uploadUrl = EzeywayApiConfig.UPLOADS_ENDPOINT,
            fileRef = localFileRef,
            bearerToken = access
        )
    }

    suspend fun createVendorOffer(
        title: String,
        description: String,
        badgeLabel: String,
        qrCode: String,
        originalPrice: String,
        dealPrice: String,
        totalSlots: Int,
        expiresAtIso: String,
        imageUrl: String? = null,
        storeId: String? = null
    ): Result<RemoteOfferDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor authentication required.")
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
        val cleanOrig = originalPrice.filter { it.isDigit() || it == '.' }.ifBlank { dealPrice.filter { it.isDigit() || it == '.' }.ifBlank { "500" } }
        val cleanDeal = dealPrice.filter { it.isDigit() || it == '.' }.ifBlank { "350" }
        val safeImageUrl = imageUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
        val storeField = if (!storeId.isNullOrBlank()) ""","store_id":"${esc(storeId)}"""" else ""
        val body = """{"title":"${esc(title)}","description":"${esc(description)}","badge_label":"${esc(badgeLabel)}","qr_code":"${esc(qrCode)}","original_price":"$cleanOrig","deal_price":"$cleanDeal","total_slots":$totalSlots,"status":"LIVE","expires_at":"${esc(expiresAtIso)}","image_url":"${esc(safeImageUrl)}"$storeField}"""
        val resp = performAuthHttpRequest(
            method = "POST",
            url = EzeywayApiConfig.VENDOR_SCOPED_OFFERS_ENDPOINT,
            jsonBody = body,
            bearerToken = access
        )
        if (resp.statusCode == 401 || resp.statusCode == 403) {
            throw AuthError.Unauthorized(jStr(resp.body, "detail") ?: "Vendor approval required to publish offers.")
        }
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(
                jStr(resp.body, "detail") ?: resp.body.take(200).ifBlank { "Failed to publish offer (HTTP ${resp.statusCode})." },
                resp.statusCode
            )
        }
        parseOfferObject(resp.body) ?: throw AuthError.ServerError("Invalid offer response from server.", resp.statusCode)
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
            status = jStr(resp.body, "status") ?: "ACTIVE",
            customerName = jStr(resp.body, "customer_name").orEmpty(),
            customerPhone = jStr(resp.body, "customer_phone").orEmpty(),
            dealPrice = jStr(resp.body, "deal_price").orEmpty(),
            redeemedAt = jStr(resp.body, "redeemed_at")?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun verifyVoucherQr(qrToken: String): Result<RemoteVoucherDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor sign-in required to verify QR.")
        val safeToken = qrToken.trim().uppercase().replace("\"", "")
        val resp = performAuthHttpRequest(
            method = "POST",
            url = "${EzeywayApiConfig.OFFERS_ENDPOINT}redeem/",
            jsonBody = """{"voucher_code":"$safeToken","qr_token":"$safeToken"}""",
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
            status = jStr(resp.body, "status") ?: "REDEEMED",
            customerName = jStr(resp.body, "customer_name").orEmpty(),
            customerPhone = jStr(resp.body, "customer_phone").orEmpty(),
            dealPrice = jStr(resp.body, "deal_price").orEmpty(),
            redeemedAt = jStr(resp.body, "redeemed_at")?.takeIf { it.isNotBlank() }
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

    suspend fun fetchMyVouchers(): Result<List<RemoteVoucherDto>> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Sign in required.")
        val resp = performAuthHttpRequest("GET", EzeywayApiConfig.VOUCHERS_MINE_ENDPOINT, bearerToken = access)
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load vouchers.", resp.statusCode)
        }
        splitJsonObjectsInResults(resp.body).mapNotNull { obj ->
            val id = jStr(obj, "id") ?: return@mapNotNull null
            RemoteVoucherDto(
                id = id,
                offerId = jStr(obj, "offer").orEmpty(),
                offerTitle = jStr(obj, "offer_title").orEmpty(),
                storeName = jStr(obj, "store_name").orEmpty(),
                qrToken = jStr(obj, "qr_token").orEmpty(),
                status = jStr(obj, "status") ?: "ACTIVE",
                customerName = jStr(obj, "customer_name").orEmpty(),
                customerPhone = jStr(obj, "customer_phone").orEmpty(),
                dealPrice = jStr(obj, "deal_price").orEmpty(),
                redeemedAt = jStr(obj, "redeemed_at")?.takeIf { it.isNotBlank() }
            )
        }
    }

    private fun parseReviewObject(obj: String): RemoteReviewDto? {
        val id = jStr(obj, "id") ?: return null
        return RemoteReviewDto(
            id = id,
            voucherId = jStr(obj, "voucher").orEmpty(),
            offerId = jStr(obj, "offer_id").orEmpty(),
            storeId = jStr(obj, "store").orEmpty(),
            storeName = jStr(obj, "store_name").orEmpty(),
            customerName = jStr(obj, "customer_name").orEmpty().ifBlank { "Verified Customer" },
            rating = jInt(obj, "rating") ?: 5,
            comment = jStr(obj, "comment").orEmpty(),
            merchantReply = jStr(obj, "merchant_reply")?.takeIf { it.isNotBlank() },
            qrToken = jStr(obj, "qr_token").orEmpty(),
            createdAt = jStr(obj, "created_at").orEmpty()
        )
    }

    suspend fun fetchReviews(storeId: String? = null): Result<List<RemoteReviewDto>> = runCatching {
        val url = if (!storeId.isNullOrBlank()) {
            "${EzeywayApiConfig.REVIEWS_ENDPOINT}?store_id=$storeId"
        } else {
            EzeywayApiConfig.REVIEWS_ENDPOINT
        }
        val resp = performAuthHttpRequest("GET", url)
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load reviews.", resp.statusCode)
        }
        splitJsonObjectsInResults(resp.body).mapNotNull(::parseReviewObject)
    }

    suspend fun submitReview(voucherId: String, rating: Int, comment: String): Result<RemoteReviewDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Sign in required to submit a review.")
        val safeComment = comment.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
        val body = """{"voucher":"$voucherId","rating":$rating,"comment":"$safeComment"}"""
        val resp = performAuthHttpRequest(
            method = "POST",
            url = EzeywayApiConfig.REVIEWS_ENDPOINT,
            jsonBody = body,
            bearerToken = access
        )
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(
                jStr(resp.body, "detail")
                    ?: jStr(resp.body, "voucher")
                    ?: "Unable to submit review (HTTP ${resp.statusCode}).",
                resp.statusCode
            )
        }
        parseReviewObject(resp.body) ?: throw AuthError.ServerError("Invalid review response.", resp.statusCode)
    }

    suspend fun replyToReview(reviewId: String, reply: String): Result<RemoteReviewDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Vendor sign-in required.")
        val safeReply = reply.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
        val resp = performAuthHttpRequest(
            method = "PATCH",
            url = "${EzeywayApiConfig.REVIEWS_ENDPOINT}$reviewId/reply/",
            jsonBody = """{"merchant_reply":"$safeReply"}""",
            bearerToken = access
        )
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(jStr(resp.body, "detail") ?: "Failed to post reply.", resp.statusCode)
        }
        parseReviewObject(resp.body) ?: throw AuthError.ServerError("Invalid reply response.", resp.statusCode)
    }

    private fun parseOfferCommentObject(obj: String): RemoteOfferCommentDto? {
        val id = jStr(obj, "id") ?: return null
        return RemoteOfferCommentDto(
            id = id,
            offerId = jStr(obj, "offer_id").orEmpty(),
            authorName = jStr(obj, "author_name").orEmpty().ifBlank { "Customer" },
            text = jStr(obj, "text").orEmpty(),
            rating = jInt(obj, "rating") ?: 5,
            createdAt = jStr(obj, "created_at").orEmpty()
        )
    }

    suspend fun fetchOfferComments(offerId: String): Result<List<RemoteOfferCommentDto>> = runCatching {
        val resp = performAuthHttpRequest("GET", "${EzeywayApiConfig.OFFERS_ENDPOINT}$offerId/comments/")
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError("Failed to load comments.", resp.statusCode)
        }
        splitJsonObjectsInResults(resp.body).mapNotNull(::parseOfferCommentObject)
    }

    suspend fun postOfferComment(offerId: String, text: String, rating: Int = 5): Result<RemoteOfferCommentDto> = runCatching {
        val access = SecureTokenStorage.loadTokens()?.accessToken
            ?: throw AuthError.Unauthorized("Sign in required to post a review.")
        val safeText = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
        val resp = performAuthHttpRequest(
            method = "POST",
            url = "${EzeywayApiConfig.OFFERS_ENDPOINT}$offerId/comments/",
            jsonBody = """{"text":"$safeText","rating":$rating}""",
            bearerToken = access
        )
        if (resp.statusCode == 401 || resp.statusCode == 403) {
            throw AuthError.Unauthorized(jStr(resp.body, "detail") ?: "Sign in required to post a review.")
        }
        if (resp.statusCode !in 200..299) {
            throw AuthError.ServerError(jStr(resp.body, "detail") ?: "Unable to post review.", resp.statusCode)
        }
        parseOfferCommentObject(resp.body) ?: throw AuthError.ServerError("Invalid comment response.", resp.statusCode)
    }
}
