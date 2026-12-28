package com.ezeyway.vendor.ui.screens

import androidx.compose.runtime.*
import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.ui.components.EzeywayLoginScaffold
import com.ezeyway.shared.ui.components.LoginFeatureHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val vendorHighlights = listOf(
    LoginFeatureHighlight("Flash Offers", "Publish in 1 click", "offer_bakery"),
    LoginFeatureHighlight("QR Verification", "Scan & verify instantly", "offer_service"),
    LoginFeatureHighlight("Live Redemptions", "Track real-time data", "story_cafe")
)

@Composable
fun VendorLoginScreen(store: EzeywayStore) {
    val state = store.state
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var businessName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf(state.user.countryCode) }
    var phone by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var challengeId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableStateOf(0) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000)
            cooldownSeconds--
        }
    }

    EzeywayLoginScaffold(
        darkMode = state.darkMode,
        highlights = vendorHighlights,
        heading = if (isSignUp) "Register Merchant Store" else "Vendor Portal Sign In",
        subtitle = "Publish flash offers, verify counter QR codes & track redemptions.",
        mobileLabel = "Merchant mobile",
        nameFieldLabel = "Store / Business name",
        nameFieldPlaceholder = "Himalayan Bakehouse",
        ctaLabel = when {
            challengeId == null -> "Send OTP"
            isSignUp -> "Verify & Register Store"
            else -> "Verify & Sign In"
        },
        footerPrompt = if (isSignUp) "Already registered? " else "New vendor on Ezeyway? ",
        footerActionLabel = if (isSignUp) "Sign in" else "Register store",
        isSignUp = isSignUp,
        nameValue = businessName,
        onNameChange = { businessName = it; error = null },
        countryCode = countryCode,
        onCountryCodeChange = { countryCode = it },
        phone = phone,
        onPhoneChange = { phone = it; error = null },
        mpin = otp,
        onMpinChange = { raw ->
            otp = raw.filter { it.isDigit() }.take(6)
            error = null
        },
        otpSent = challengeId != null,
        isLoading = isLoading,
        cooldownSeconds = cooldownSeconds,
        infoMessage = infoMessage,
        onResetOtp = {
            challengeId = null
            otp = ""
            infoMessage = null
            error = null
        },
        error = error,
        onSubmit = {
            val digitsCount = phone.count { it.isDigit() }
            when {
                digitsCount < 10 -> error = "Please enter a valid 10-digit Nepal mobile number."
                isSignUp && businessName.isBlank() -> error = "Please enter your store name."
                challengeId == null -> {
                    scope.launch {
                        isLoading = true
                        error = null
                        infoMessage = null
                        store.requestOtpForLogin(UserRole.BUSINESS, countryCode, phone)
                            .onSuccess { ch ->
                                challengeId = ch.challengeId
                                infoMessage = ch.message
                            }
                            .onFailure { exc ->
                                if (exc is AuthError.RateLimited) {
                                    cooldownSeconds = exc.retryAfterSeconds.coerceAtLeast(1)
                                }
                                error = exc.message ?: "Unable to send OTP."
                            }
                        isLoading = false
                    }
                }
                otp.length != 6 -> error = "Please enter the 6-digit OTP code."
                else -> {
                    val activeChallenge = challengeId ?: return@EzeywayLoginScaffold
                    scope.launch {
                        isLoading = true
                        error = null
                        store.verifyOtpAndCompleteLogin(
                            role = UserRole.BUSINESS,
                            challengeId = activeChallenge,
                            countryCode = countryCode,
                            phone = phone,
                            otp = otp,
                            displayName = if (isSignUp) businessName else null
                        ).onFailure { exc ->
                            error = exc.message ?: "OTP verification failed."
                        }
                        isLoading = false
                    }
                }
            }
        },
        onToggleSignUp = {
            isSignUp = !isSignUp
            challengeId = null
            otp = ""
            infoMessage = null
            error = null
        }
    )
}
