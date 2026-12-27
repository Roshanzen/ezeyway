package com.ezeyway.user.ui.screens

import androidx.compose.runtime.*
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.ui.components.EzeywayLoginScaffold
import com.ezeyway.shared.ui.components.LoginFeatureHighlight

private val customerHighlights = listOf(
    LoginFeatureHighlight("Kathmandu Drops", null, "offer_fashion"),
    LoginFeatureHighlight("Buy 1 Get 1", "Chiya & Snacks", "offer_tea"),
    LoginFeatureHighlight("Instant QR", "Claim in seconds", "offer_service")
)

@Composable
fun UserLoginScreen(store: EzeywayStore) {
    val state = store.state
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf(state.user.countryCode) }
    var phone by remember { mutableStateOf(state.user.phone) }
    var mpin by remember { mutableStateOf(state.user.mpin) }
    var error by remember { mutableStateOf<String?>(null) }

    EzeywayLoginScaffold(
        darkMode = state.darkMode,
        highlights = customerHighlights,
        heading = if (isSignUp) "Create Customer Account" else "Customer Sign In",
        subtitle = "Discover local ${state.user.district} flash deals & QR vouchers.",
        mobileLabel = "Mobile number",
        nameFieldLabel = "Your name",
        nameFieldPlaceholder = "Aarav Shrestha",
        ctaLabel = if (isSignUp) "Create Account" else "Sign In with MPIN",
        footerPrompt = if (isSignUp) "Already have an account? " else "New to Ezeyway? ",
        footerActionLabel = if (isSignUp) "Sign in" else "Create account",
        isSignUp = isSignUp,
        nameValue = name,
        onNameChange = { name = it; error = null },
        countryCode = countryCode,
        onCountryCodeChange = { countryCode = it },
        phone = phone,
        onPhoneChange = { phone = it; error = null },
        mpin = mpin,
        onMpinChange = { raw ->
            mpin = raw.filter { it.isDigit() }.take(4)
            error = null
        },
        error = error,
        onSubmit = {
            val digitsCount = phone.count { it.isDigit() }
            when {
                digitsCount < 7 -> error = "Please enter a valid mobile number."
                mpin.length != 4 -> error = "Please enter all 4 digits of your MPIN."
                isSignUp && name.isBlank() -> error = "Please enter your display name."
                else -> store.signIn(UserRole.USER, countryCode, phone, mpin, if (isSignUp) name else null)
            }
        },
        onToggleSignUp = {
            isSignUp = !isSignUp
            error = null
        }
    )
}
