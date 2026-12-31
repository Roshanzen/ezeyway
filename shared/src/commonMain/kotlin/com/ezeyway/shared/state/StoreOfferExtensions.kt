package com.ezeyway.shared.state

import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.auth.OtpChallengeResponse
import com.ezeyway.shared.auth.OtpVerifyResponse
import com.ezeyway.shared.auth.VendorAccessPayload
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LAT
import com.ezeyway.shared.location.DEFAULT_KATHMANDU_LNG
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.calculateEtaMinutes
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.model.*
import com.ezeyway.shared.network.ApiAuthSession
import com.ezeyway.shared.network.EzeywayApiConfig
import com.ezeyway.shared.network.RemoteVoucherDto
import com.ezeyway.shared.platform.CachedUserGeo
import com.ezeyway.shared.platform.LocalUserGeoCache
import com.ezeyway.shared.platform.LocalVendorStoreSync
import com.ezeyway.shared.platform.SecureTokenStorage
import com.ezeyway.shared.platform.futureIsoTimestamp

fun EzeywayStore.toggleLike(offerId: String) {
    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id != offerId) offer
            else {
                val liked = !offer.likedByUser
                offer.copy(likedByUser = liked, likes = if (liked) offer.likes + 1 else (offer.likes - 1).coerceAtLeast(0))
            }
        }
    )
}

suspend fun EzeywayStore.toggleLikeInBackend(offerId: String) {
    toggleLike(offerId)
    if (!state.isAuthenticated) return
    marketplaceApi.toggleOfferLike(offerId).onSuccess { (liked, count) ->
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == offerId) offer.copy(likedByUser = liked, likes = count)
                else offer
            }
        )
    }.onFailure { err ->
        // Revert optimistic toggle if backend rejected it
        toggleLike(offerId)
        showToast(err.message ?: "Unable to update like.")
    }
}

fun EzeywayStore.toggleSave(offerId: String) {
    var nowSaved = false
    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id != offerId) offer
            else {
                nowSaved = !offer.savedByUser
                offer.copy(savedByUser = nowSaved)
            }
        }
    )
    showToast(if (nowSaved) "Saved to My Vouchers" else "Removed from saved offers")
}

fun EzeywayStore.addComment(offerId: String, text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    val comment = OfferComment(
        id = nextId("cmt"),
        author = state.user.name.split(" ").firstOrNull() ?: "Aarav",
        text = clean,
        createdAt = "Just now"
    )
    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id == offerId) offer.copy(comments = offer.comments + comment) else offer
        }
    )
    showToast("Comment posted")
}

suspend fun EzeywayStore.loadOfferCommentsFromBackend(offerId: String) {
    marketplaceApi.fetchOfferComments(offerId).onSuccess { remoteComments ->
        val mapped = remoteComments.map { rc ->
            OfferComment(
                id = rc.id,
                author = rc.authorName,
                text = rc.text,
                createdAt = rc.createdAt.take(10).ifBlank { "Today" }
            )
        }
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == offerId) offer.copy(comments = mapped) else offer
            }
        )
    }
}

suspend fun EzeywayStore.addCommentInBackend(offerId: String, text: String, rating: Int = 5): Result<OfferComment> {
    val clean = text.trim()
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
    if (!state.isAuthenticated) {
        addComment(offerId, clean)
        return Result.success(
            OfferComment(id = "local", author = state.user.name, text = clean, createdAt = "Just now")
        )
    }
    return marketplaceApi.postOfferComment(offerId, clean, rating).map { rc ->
        val created = OfferComment(
            id = rc.id,
            author = rc.authorName,
            text = rc.text,
            createdAt = "Just now"
        )
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == offerId) {
                    offer.copy(
                        comments = listOf(created) + offer.comments.filterNot { it.id == created.id },
                        reviewCount = offer.reviewCount + 1
                    )
                } else offer
            }
        )
        showToast("Review posted to backend!")
        created
    }.onFailure { err ->
        showToast(err.message ?: "Unable to post review.")
    }
}

fun EzeywayStore.claimOffer(offerId: String) {
    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id != offerId || offer.claimedByUser) offer
            else offer.copy(
                claimedByUser = true,
                claimedCount = offer.claimedCount + 1,
                stockRemaining = offer.stockRemaining?.let { (it - 1).coerceAtLeast(0) }
            )
        }
    )
    showToast("Offer pass claimed!")
}

suspend fun EzeywayStore.claimOfferInBackend(offerId: String) {
    if (!state.isAuthenticated) {
        claimOffer(offerId)
        return
    }
    marketplaceApi.claimVoucher(offerId).onSuccess { voucher ->
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id != offerId) offer
                else offer.copy(
                    claimedByUser = true,
                    qrCode = voucher.qrToken.ifBlank { offer.qrCode },
                    claimedCount = offer.claimedCount + 1,
                    stockRemaining = offer.stockRemaining?.let { (it - 1).coerceAtLeast(0) }
                )
            }
        )
        showToast("QR voucher claimed!")
    }.onFailure {
        claimOffer(offerId)
    }
}


fun EzeywayStore.toggleOfferStatus(offerId: String) {
    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id != offerId) offer
            else offer.copy(status = if (offer.status == OfferStatus.LIVE) OfferStatus.ENDED else OfferStatus.LIVE)
        }
    )
    showToast("Offer status updated")
}

suspend fun EzeywayStore.publishOfferToBackend(
    template: OfferTemplate,
    title: String,
    badgeLabel: String,
    description: String,
    durationHours: Int = 4,
    imageUrl: String? = null,
    localImagePath: String? = null,
    photoKey: String = "offer_bakery",
    stockLimit: Int = 25,
    priceOriginal: String = "500",
    priceCurrent: String = "350"
): Result<Offer> {
    var resolvedImageUrl = imageUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    val pickedLocal = localImagePath?.trim()?.takeIf { it.isNotEmpty() }
    if (pickedLocal != null) {
        val uploaded = marketplaceApi.uploadImage(pickedLocal)
        if (uploaded.isSuccess) {
            resolvedImageUrl = uploaded.getOrNull()
        } else {
            val errMsg = uploaded.exceptionOrNull()?.message ?: "Image upload failed"
            showToast(errMsg)
            return Result.failure(uploaded.exceptionOrNull() ?: IllegalStateException(errMsg))
        }
    }
    val codeNum = kotlin.random.Random.nextInt(1000, 99999)
    val qrCode = "QR #EZ-$codeNum"
    val result = marketplaceApi.createVendorOffer(
        title = title.trim(),
        description = description.trim(),
        badgeLabel = badgeLabel.trim().ifEmpty { template.label },
        qrCode = qrCode,
        originalPrice = priceOriginal,
        dealPrice = priceCurrent,
        totalSlots = stockLimit.coerceAtLeast(1),
        expiresAtIso = futureIsoTimestamp(durationHours),
        imageUrl = resolvedImageUrl,
        storeId = state.vendorStore.id.ifBlank { state.user.storeId }
    )
    return result.map { ro ->
        val mapped = mapRemoteOfferToOffer(
            ro = ro,
            fallbackPhotoKey = photoKey,
            localImageOverride = resolvedImageUrl ?: pickedLocal
        )
        state = state.copy(
            offers = listOf(mapped) + state.offers.filterNot { it.id == mapped.id },
            selectedOfferId = mapped.id,
            activeScreen = ScreenId.BIZ_OFFERS
        )
        showToast("Published \"${mapped.title}\" with ${mapped.qrCode}")
        mapped
    }.onFailure { err ->
        showToast("Failed to publish offer: ${err.message ?: "API error"}")
    }
}

fun EzeywayStore.publishOffer(
    marketId: String,
    template: OfferTemplate,
    title: String,
    badgeLabel: String,
    description: String,
    validUntil: String = "Ends in 04:00:00",
    imageUrl: String? = null,
    photoKey: String = "offer_bakery",
    stockLimit: Int = 25,
    countdownSeconds: Int = 4 * 3600,
    priceOriginal: String = "NPR 500",
    priceCurrent: String = "NPR 350"
) {
    val id = nextId("off")
    val codeNum = 600 + idCounter
    val newOffer = Offer(
        id = id,
        marketId = marketId,
        template = template,
        status = OfferStatus.LIVE,
        title = title.trim(),
        description = description.trim(),
        badgeLabel = badgeLabel.trim().ifEmpty { template.label },
        qrCode = "QR #EZ-$codeNum",
        qrSlug = "ez-$codeNum",
        scheduleLabel = "0.4 km · 10 min pickup",
        validUntil = validUntil.ifBlank { "Ends in 04:00:00" },
        rating = 5.0,
        reviewCount = 0,
        likes = 1,
        likedByUser = false,
        savedByUser = false,
        claimedCount = 0,
        scansToday = 0,
        viewsCount = 1,
        photoKey = photoKey,
        imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() },
        priceOriginal = priceOriginal,
        priceCurrent = priceCurrent,
        stockRemaining = stockLimit,
        stockTotal = stockLimit,
        countdownSeconds = countdownSeconds
    )
    state = state.copy(
        offers = listOf(newOffer) + state.offers,
        selectedOfferId = id,
        activeScreen = ScreenId.BIZ_OFFERS
    )
    showToast("Published \"$title\" with ${newOffer.qrCode}")
}

