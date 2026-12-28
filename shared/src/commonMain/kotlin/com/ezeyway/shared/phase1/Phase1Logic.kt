package com.ezeyway.shared.phase1

import kotlin.math.roundToInt

enum class VoucherExpiryKind {
    EXPIRED,
    EXPIRES_TODAY,
    EXPIRES_TOMORROW,
    DAYS_LEFT
}

data class VoucherExpiryBadge(
    val kind: VoucherExpiryKind,
    val label: String,
    val urgent: Boolean
)

/**
 * Pure expiry badge calculation from remaining hours.
 */
fun calculateExpiryBadge(hoursRemaining: Long): VoucherExpiryBadge = when {
    hoursRemaining <= 0L -> VoucherExpiryBadge(VoucherExpiryKind.EXPIRED, "Expired", urgent = false)
    hoursRemaining < 24L -> VoucherExpiryBadge(VoucherExpiryKind.EXPIRES_TODAY, "Expires today", urgent = true)
    hoursRemaining < 48L -> VoucherExpiryBadge(VoucherExpiryKind.EXPIRES_TOMORROW, "Expires tomorrow", urgent = true)
    else -> {
        val days = (hoursRemaining / 24L).coerceAtLeast(2L)
        VoucherExpiryBadge(VoucherExpiryKind.DAYS_LEFT, "$days days left", urgent = false)
    }
}

/**
 * Safe visited / claimed conversion percentage (rounded to 1 decimal place).
 */
fun calculateConversionPercent(claimed: Int, visited: Int): Double {
    if (claimed <= 0 || visited <= 0) return 0.0
    val raw = (visited.toDouble() / claimed.toDouble()) * 100.0
    return (raw * 10.0).roundToInt() / 10.0
}

/**
 * Server-aligned boost active check (never relies solely on client flags without expiry).
 */
fun isBoostCurrentlyActive(status: String, expiresAtEpochMs: Long?, nowEpochMs: Long): Boolean =
    status.equals("ACTIVE", ignoreCase = true) &&
        expiresAtEpochMs != null &&
        nowEpochMs < expiresAtEpochMs

/**
 * Friendly English + Roman Nepali WhatsApp share message builder.
 */
fun buildWhatsAppOfferMessage(
    shopName: String,
    offerTitle: String,
    discountLabel: String,
    expiresLabel: String,
    area: String
): String {
    val cleanArea = area.ifBlank { "Kathmandu" }
    val cleanExp = expiresLabel.ifBlank { "Limited time" }
    return "Namaste! $shopName ma $offerTitle — $discountLabel off. Ezeyway app ma voucher claim garnus. Expires: $cleanExp. Location: $cleanArea"
}

data class BoostPlanOption(
    val durationDays: Int,
    val label: String,
    val priceNpr: Int
)

val DEFAULT_BOOST_PLANS: List<BoostPlanOption> = listOf(
    BoostPlanOption(1, "1 day", 199),
    BoostPlanOption(3, "3 days", 499),
    BoostPlanOption(7, "7 days", 999)
)
