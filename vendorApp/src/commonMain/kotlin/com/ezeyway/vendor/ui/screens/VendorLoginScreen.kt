package com.ezeyway.vendor.ui.screens

import androidx.compose.runtime.*
import com.ezeyway.shared.model.UserRole
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.ui.components.EzeywayLoginScaffold
import com.ezeyway.shared.ui.components.LoginFeatureHighlight

private val vendorHighlights = listOf(
    LoginFeatureHighlight("Flash Offers", "Publish in 1 click", "offer_bakery"),
    LoginFeatureHighlight("QR Verification", "Scan & verify instantly", "offer_service"),
    LoginFeatureHighlight("Live Redemptions", "Track real-time data", "story_cafe")
)

@Composable
fun VendorLoginScreen(store: EzeywayStore) {
    val state = store.state
    var isSignUp by remember { mutableStateOf(false) }
    var businessName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf(state.user.countryCode) }
    var phone by remember { mutableStateOf(state.user.phone) }
    var mpin by remember { mutableStateOf(state.user.mpin) }
    var error by remember { mutableStateOf<String?>(null) }

    EzeywayLoginScaffold(
        darkMode = state.darkMode,
        highlights = vendorHighlights,
        heading = if (isSignUp) "Register Merchant Store" else "Vendor Portal Sign In",
        subtitle = "Publish flash offers, verify counter QR codes & track redemptions.",
        mobileLabel = "Merchant mobile",
        nameFieldLabel = "Store / Business name",
        nameFieldPlaceholder = "Himalayan Bakehouse",
        ctaLabel = if (isSignUp) "Launch Vendor Store" else "Sign In to Vendor Dashboard",
        footerPrompt = if (isSignUp) "Already registered? " else "New vendor on Ezeyway? ",
        footerActionLabel = if (isSignUp) "Sign in" else "Register store",
        isSignUp = isSignUp,
        nameValue = businessName,
        onNameChange = { businessName = it; error = null },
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
                isSignUp && businessName.isBlank() -> error = "Please enter your store name."
                else -> store.signIn(UserRole.BUSINESS, countryCode, phone, mpin, if (isSignUp) businessName else null)
            }
        },
        onToggleSignUp = {
            isSignUp = !isSignUp
            error = null
        }
    )
}
