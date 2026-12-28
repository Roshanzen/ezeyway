package com.ezeyway.user.ui.screens

import androidx.compose.runtime.*
import com.ezeyway.shared.auth.AuthError
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.ui.components.EzeywayLoginScaffold
import com.ezeyway.shared.ui.components.LoginFeatureHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val customerHighlights = listOf(
    LoginFeatureHighlight("Kathmandu Drops", null, "offer_fashion"),
    LoginFeatureHighlight("Buy 1 Get 1", "Chiya & Snacks", "offer_tea"),
    LoginFeatureHighlight("Instant QR", "Claim in seconds", "offer_service")
)

@Composable
fun UserLoginScreen(store: EzeywayStore) {
    val state = store.state
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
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
        highlights = customerHighlights,
        heading = if (isSignUp) "Create Customer Account" else "Customer Sign In",
        subtitle = "Discover local ${state.user.district} flash deals & QR vouchers.",
        mobileLabel = "Mobile number",
        nameFieldLabel = "Your name",
        nameFieldPlaceholder = "Aarav Shrestha",
        ctaLabel = when {
            challengeId == null -> "Send OTP"
            isSignUp -> "Verify & Create Account"
            else -> "Verify & Sign In"
        },
        footerPrompt = if (isSignUp) "Already have an account? " else "New to Ezeyway? ",
        footerActionLabel = if (isSignUp) "Sign in" else "Create account",
        isSignUp = isSignUp,
        nameValue = name,
        onNameChange = { name = it; error = null },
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
                isSignUp && name.isBlank() -> error = "Please enter your display name."
                challengeId == null -> {
                    scope.launch {
                        isLoading = true
                        error = null
                        infoMessage = null
                        store.requestOtpForLogin(UserRole.USER, countryCode, phone)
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
                            role = UserRole.USER,
                            challengeId = activeChallenge,
                            countryCode = countryCode,
                            phone = phone,
                            otp = otp,
                            displayName = if (isSignUp) name else null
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
