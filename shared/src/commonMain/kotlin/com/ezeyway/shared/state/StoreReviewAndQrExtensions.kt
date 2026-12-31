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

suspend fun EzeywayStore.verifyVoucherInBackend(rawCode: String): Result<RemoteVoucherDto> {
    val cleaned = rawCode.trim().removePrefix("QR").trim().removePrefix("#").trim().uppercase()
    if (cleaned.isEmpty()) {
        return Result.failure(IllegalArgumentException("Enter a voucher code (e.g. EZV-...)."))
    }
    return marketplaceApi.verifyVoucherQr(cleaned).onSuccess { redeemed ->
        state = state.copy(
            offers = state.offers.map { offer ->
                if (offer.id == redeemed.offerId) {
                    offer.copy(scansToday = offer.scansToday + 1)
                } else offer
            }
        )
        syncWithBackend()
        showToast("Redeemed ${redeemed.qrToken} for ${redeemed.offerTitle}!")
    }.onFailure { err ->
        showToast(err.message ?: "QR verification failed.")
    }
}

fun EzeywayStore.verifyMerchantQr(rawCode: String): Offer? {
    val cleaned = rawCode.trim().lowercase().removePrefix("qr").trim().removePrefix("#")
    if (cleaned.isEmpty()) return null
    val match = state.offers.find {
        it.qrSlug.lowercase() == cleaned || it.qrCode.lowercase().contains(cleaned)
    } ?: return null

    state = state.copy(
        offers = state.offers.map { offer ->
            if (offer.id == match.id) {
                offer.copy(
                    scansToday = offer.scansToday + 1,
                    claimedCount = offer.claimedCount + 1,
                    viewsCount = offer.viewsCount + 1
                )
            } else {
                offer
            }
        }
    )
    showToast("Verified & redeemed ${match.qrCode}!")
    return match
}


fun EzeywayStore.addStamp() {
    val current = state.loyaltyCard
    val nextStamps = if (current.stamps >= current.goal) 1 else current.stamps + 1
    val newLog = LoyaltyLogItem(
        id = nextId("log"),
        offerTitle = "Counter QR Scan",
        dateLabel = "Today",
        qrCode = current.cardCode,
        deltaLabel = if (nextStamps == current.goal) "Reward Ready!" else "+1 Stamp"
    )
    state = state.copy(
        loyaltyCard = current.copy(
            stamps = nextStamps,
            logs = listOf(newLog) + current.logs
        )
    )
    showToast(if (nextStamps >= current.goal) "Reward unlocked: ${current.rewardTitle}!" else "Stamp added ($nextStamps/${current.goal})")
}

suspend fun EzeywayStore.submitReviewToBackend(offerId: String, rating: Int, tags: List<String>, text: String): Result<Review> {
    val offer = getOffer(offerId)
    val vouchersRes = marketplaceApi.fetchMyVouchers()
    val vouchers = vouchersRes.getOrElse { err ->
        showToast(err.message ?: "Unable to verify your voucher.")
        return Result.failure(err)
    }
    val redeemedVoucher = vouchers.firstOrNull { it.offerId == offerId && it.status == "REDEEMED" }
        ?: vouchers.firstOrNull { it.status == "REDEEMED" }
        ?: run {
            showToast("Scan & verify your QR voucher in-store first.")
            return Result.failure(
                IllegalStateException("Scan & verify your QR voucher in-store first before submitting a review.")
            )
        }

    val combinedComment = buildString {
        if (text.isNotBlank()) append(text.trim())
        if (tags.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(tags.joinToString(", "))
        }
        if (isEmpty()) append("Verified QR pickup.")
    }

    val res = marketplaceApi.submitReview(redeemedVoucher.id, rating, combinedComment)
    return res.map { rr ->
        val created = Review(
            id = rr.id,
            offerId = rr.offerId.ifBlank { offerId },
            marketId = rr.storeId.ifBlank { offer?.marketId.orEmpty() },
            authorName = rr.customerName,
            authorHandle = state.user.handle,
            rating = rr.rating,
            tags = tags,
            text = rr.comment,
            qrCode = rr.qrToken.ifBlank { offer?.qrCode.orEmpty() },
            timeAgo = "Just now",
            createdByCurrentUser = true
        )
        state = state.copy(
            reviews = listOf(created) + state.reviews.filterNot { it.id == created.id },
            offers = state.offers.map { item ->
                if (item.id == offerId) item.copy(reviewCount = item.reviewCount + 1) else item
            },
            activeScreen = ScreenId.USER_FEED
        )
        showToast("Verified QR review saved!")
        created
    }.onFailure { err ->
        showToast(err.message ?: "Unable to submit review.")
    }
}

suspend fun EzeywayStore.replyToReviewInBackend(reviewId: String, reply: String) {
    val clean = reply.trim()
    if (clean.isEmpty()) return
    marketplaceApi.replyToReview(reviewId, clean).onSuccess { rr ->
        state = state.copy(
            reviews = state.reviews.map { r ->
                if (r.id == reviewId) r.copy(businessReply = rr.merchantReply ?: clean, repliedAt = "Just now") else r
            }
        )
        showToast("Reply posted")
    }.onFailure { err ->
        showToast(err.message ?: "Failed to post reply.")
    }
}

fun EzeywayStore.submitReview(offerId: String, rating: Int, tags: List<String>, text: String) {
    val offer = getOffer(offerId) ?: return
    val newReview = Review(
        id = nextId("rev"),
        offerId = offer.id,
        marketId = offer.marketId,
        authorName = state.user.name,
        authorHandle = state.user.handle,
        rating = rating,
        tags = tags,
        text = text.ifBlank { "Verified QR pickup at ${getMarket(offer.marketId)?.name ?: "store"}." },
        qrCode = offer.qrCode,
        timeAgo = "Just now",
        createdByCurrentUser = true
    )
    state = state.copy(
        reviews = listOf(newReview) + state.reviews,
        offers = state.offers.map { item ->
            if (item.id == offerId) item.copy(reviewCount = item.reviewCount + 1, scansToday = item.scansToday + 1)
            else item
        },
        activeScreen = ScreenId.USER_FEED
    )
    showToast("Verified QR review published!")
}


fun EzeywayStore.replyToReview(reviewId: String, reply: String) {
    val clean = reply.trim()
    if (clean.isEmpty()) return
    state = state.copy(
        reviews = state.reviews.map { r ->
            if (r.id == reviewId) r.copy(businessReply = clean, repliedAt = "Just now") else r
        }
    )
    showToast("Reply posted")
}

