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

suspend fun EzeywayStore.requestOtpForLogin(
    role: UserRole = defaultRole,
    countryCode: String,
    phone: String
): Result<OtpChallengeResponse> {
    val fullPhone = "${countryCode.trim()}${phone.filter { it.isDigit() }}"
    val appContext = if (role == UserRole.BUSINESS) "vendor" else "customer"
    return authRepository.requestOtp(phone = fullPhone, appContext = appContext)
}

suspend fun EzeywayStore.verifyOtpAndCompleteLogin(
    role: UserRole = defaultRole,
    challengeId: String,
    countryCode: String,
    phone: String,
    otp: String,
    displayName: String? = null
): Result<OtpVerifyResponse> {
    val fullPhone = "${countryCode.trim()}${phone.filter { it.isDigit() }}"
    val appContext = if (role == UserRole.BUSINESS) "vendor" else "customer"
    val res = authRepository.verifyOtpAndSaveSession(
        challengeId = challengeId,
        phone = fullPhone,
        otp = otp.trim(),
        appContext = appContext
    )
    res.onSuccess { auth ->
        val trimmedName = displayName?.trim().orEmpty()
        if (trimmedName.isNotEmpty() && role == UserRole.USER) {
            authRepository.updateProfile(trimmedName)
        }
        val meUser = authRepository.getMe().getOrNull()
        val resolvedName = trimmedName.ifEmpty {
            meUser?.fullName?.ifBlank { null }
                ?: auth.user.fullName.ifBlank { "" }
        }
        val resolvedUsername = meUser?.username?.ifBlank { null }
            ?: auth.user.username.ifBlank { null }
        val resolvedAvatar = meUser?.avatarUrl ?: auth.user.avatarUrl
        val resolvedVerified = meUser?.phoneVerified ?: auth.user.phoneVerified
        val resolvedUserId = meUser?.id?.ifBlank { null } ?: auth.userId
        val resolvedCustomerId = meUser?.customerId ?: auth.customerId
        val resolvedVendorId = meUser?.vendorId ?: auth.vendorId
        val resolvedStoreId = meUser?.storeId ?: auth.storeId
        val resolvedVendorStatus = meUser?.vendorStatus ?: auth.vendorStatus
        val cleanDigits = phone.filter { it.isDigit() }.let { if (it.startsWith("977") && it.length > 10) it.removePrefix("977") else it }

        val updatedUser = state.user.copy(
            id = resolvedUserId,
            customerId = resolvedCustomerId,
            vendorId = resolvedVendorId,
            storeId = resolvedStoreId,
            vendorStatus = resolvedVendorStatus,
            countryCode = countryCode,
            phone = cleanDigits.ifBlank { phone.trim() },
            name = resolvedName,
            handle = when {
                resolvedUsername != null -> "@${resolvedUsername.removePrefix("@")}"
                resolvedName.isNotBlank() -> "@" + resolvedName.lowercase().replace(Regex("[^a-z0-9]"), "").take(12).ifEmpty { "ezeyway" }
                else -> ""
            },
            verified = resolvedVerified,
            avatarUrl = resolvedAvatar
        )
        apiSession = ApiAuthSession(
            role = role,
            authEndpoint = EzeywayApiConfig.OTP_VERIFY_ENDPOINT,
            userId = resolvedUserId,
            customerId = resolvedCustomerId,
            vendorId = resolvedVendorId,
            storeId = resolvedStoreId,
            vendorStatus = resolvedVendorStatus
        )
        val hasVendor = !resolvedVendorId.isNullOrBlank()
        state = state.copy(
            isAuthenticated = true,
            role = role,
            hasBusinessProfile = hasVendor,
            user = updatedUser,
            vendorStore = state.vendorStore.copy(id = resolvedStoreId.orEmpty()),
            activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
            screenHistory = emptyList()
        )
        if (role == UserRole.BUSINESS && !hasVendor && trimmedName.isNotEmpty()) {
            submitVendorOnboarding(
                businessName = trimmedName,
                category = state.businessSettings.category,
                district = state.user.district,
                locality = state.vendorStore.locality,
                phone = fullPhone
            )
        }
        syncWithBackend()
        showToast(if (role == UserRole.BUSINESS) "Signed in to Ezeyway Vendor" else "Signed in to Ezeyway")
    }
    return res
}

suspend fun EzeywayStore.submitVendorOnboarding(
    businessName: String,
    category: MarketCategory,
    district: String,
    locality: String,
    phone: String
): Result<VendorAccessPayload> {
    val res = authRepository.requestVendorAccess(
        businessName = businessName.trim(),
        category = category.label,
        locality = locality.trim(),
        district = district.trim(),
        phoneContact = phone.trim()
    )
    res.onSuccess { payload ->
        val updatedUser = state.user.copy(
            vendorId = payload.vendorId,
            storeId = payload.storeId,
            vendorStatus = payload.vendorStatus
        )
        apiSession = apiSession?.copy(
            vendorId = payload.vendorId,
            storeId = payload.storeId,
            vendorStatus = payload.vendorStatus
        )
        val updatedStore = state.vendorStore.copy(
            id = payload.storeId.orEmpty(),
            storeName = businessName.trim(),
            category = category.label,
            phoneNumber = phone.trim(),
            district = district.trim(),
            locality = locality.trim(),
            isOpen = true
        )
        applySyncedVendorStore(updatedStore, categoryOverride = category)
        LocalVendorStoreSync.saveVendorStore(updatedStore)
        state = state.copy(
            hasBusinessProfile = !payload.vendorId.isNullOrBlank(),
            user = updatedUser,
            offers = emptyList(),
            activeScreen = ScreenId.BIZ_INSIGHTS
        )
        showToast(payload.detail)
    }
    return res
}

suspend fun EzeywayStore.refreshAuthenticatedProfile() {
    val me = authRepository.getMe().getOrNull() ?: return
    state = state.copy(
        hasBusinessProfile = !me.vendorId.isNullOrBlank(),
        user = state.user.copy(
            id = me.id,
            customerId = me.customerId,
            vendorId = me.vendorId,
            storeId = me.storeId,
            vendorStatus = me.vendorStatus,
            name = me.fullName.ifBlank { if (state.user.name.startsWith("+")) "" else state.user.name },
            handle = if (me.username.isNotBlank()) "@${me.username.removePrefix("@")}" else state.user.handle,
            verified = me.phoneVerified,
            avatarUrl = me.avatarUrl ?: state.user.avatarUrl
        ),
        vendorStore = state.vendorStore.copy(id = me.storeId.orEmpty())
    )
}

suspend fun EzeywayStore.uploadAndSaveProfileAvatar(croppedFileRef: String): Result<String> {
    val uploadedUrl = marketplaceApi.uploadImage(croppedFileRef).getOrElse { err ->
        return Result.failure(err)
    }
    if (state.isAuthenticated) {
        authRepository.updateProfile(avatarUrl = uploadedUrl).onFailure { err ->
            return Result.failure(err)
        }
    }
    state = state.copy(user = state.user.copy(avatarUrl = uploadedUrl))
    showToast("Profile photo updated")
    return Result.success(uploadedUrl)
}

suspend fun EzeywayStore.removeProfileAvatar(): Result<Unit> {
    if (state.isAuthenticated) {
        authRepository.updateProfile(avatarUrl = "").onFailure { err ->
            showToast(err.message ?: "Failed to remove photo")
            return Result.failure(err)
        }
    }
    state = state.copy(user = state.user.copy(avatarUrl = null))
    showToast("Profile photo removed")
    return Result.success(Unit)
}

suspend fun EzeywayStore.updateCustomerProfileDetails(displayName: String, username: String): Result<Unit> {
    val cleanName = displayName.trim()
    val cleanUsername = username.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "")
    if (state.isAuthenticated) {
        authRepository.updateProfile(fullName = cleanName, username = cleanUsername).onFailure { err ->
            showToast(err.message ?: "Failed to update profile")
            return Result.failure(err)
        }
    }
    state = state.copy(
        user = state.user.copy(
            name = cleanName,
            handle = if (cleanUsername.isNotEmpty()) "@$cleanUsername" else ""
        )
    )
    showToast("Profile updated")
    return Result.success(Unit)
}

fun EzeywayStore.signIn(role: UserRole = defaultRole, countryCode: String, phone: String, mpin: String, displayName: String?) {
    val trimmedName = displayName?.trim().orEmpty()
    val updatedUser = state.user.copy(
        countryCode = countryCode,
        phone = phone.trim(),
        mpin = mpin,
        name = if (trimmedName.isNotEmpty()) trimmedName else state.user.name,
        handle = if (trimmedName.isNotEmpty()) {
            "@" + trimmedName.lowercase().replace(Regex("[^a-z0-9]"), "").take(12)
        } else {
            state.user.handle
        }
    )
    apiSession = ApiAuthSession(
        role = role,
        authEndpoint = EzeywayApiConfig.authEndpoint(role, isSignUp = trimmedName.isNotEmpty())
    )
    state = state.copy(
        isAuthenticated = true,
        role = role,
        hasBusinessProfile = role == UserRole.BUSINESS || state.hasBusinessProfile,
        user = updatedUser,
        activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
        screenHistory = emptyList()
    )
    showToast(if (role == UserRole.BUSINESS) "Signed in to Ezeyway Vendor" else "Signed in to Ezeyway")
}

fun EzeywayStore.signOut() {
    syncGeneration++
    SecureTokenStorage.clearTokens()
    businessOnboardingOpen = false
    apiSession = null
    val blankStore = VendorStore(
        id = "",
        storeName = "",
        category = MarketCategory.FOOD_BAKERY.label,
        shortDescription = "",
        phoneNumber = "",
        locality = "",
        district = "Kathmandu",
        landmark = "",
        isOpen = false,
        isProfileComplete = false
    )
    LocalVendorStoreSync.saveVendorStore(blankStore)
    state = state.copy(
        isAuthenticated = false,
        webViewMode = false,
        role = defaultRole,
        hasBusinessProfile = false,
        user = state.user.copy(
            id = "",
            customerId = null,
            vendorId = null,
            storeId = null,
            vendorStatus = null
        ),
        vendorStore = blankStore,
        businessSettings = state.businessSettings.copy(
            businessName = "",
            logoCode = "EZ",
            storeOpen = false
        ),
        activeScreen = ScreenId.LOGIN,
        screenHistory = emptyList(),
        offers = if (defaultRole == UserRole.BUSINESS) emptyList() else state.offers
    )
    showToast("Signed out")
}

fun EzeywayStore.setRole(role: UserRole) {
    if (role == UserRole.BUSINESS && !state.hasBusinessProfile) {
        businessOnboardingOpen = true
        return
    }
    state = state.copy(
        role = role,
        activeScreen = if (role == UserRole.BUSINESS) ScreenId.BIZ_INSIGHTS else ScreenId.USER_FEED,
        screenHistory = emptyList()
    )
    showToast(if (role == UserRole.BUSINESS) "Switched to Business portal" else "Switched to Customer feed")
}

