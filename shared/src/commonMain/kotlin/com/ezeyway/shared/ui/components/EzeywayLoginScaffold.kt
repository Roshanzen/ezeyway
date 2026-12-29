package com.ezeyway.shared.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.theme.EzeywayColors

data class LoginFeatureHighlight(
    val title: String,
    val subtitle: String?,
    val photoKey: String
)

private val IndigoDeep = EzeywayColors.PrimaryContainer
private val VioletPrimary = EzeywayColors.BrandPurple
private val LavenderTop = Color(0xFFFFFFFF)
private val LavenderBottom = Color(0xFFFFFFFF)
private val HeadingSlate = Color(0xFF111827)
private val SubtitleGray = Color(0xFF4B5563)
private val MutedGray = Color(0xFF6B7280)
private val CardBorder = Color(0xFFE5E7EB)
private val ShadowTint = Color(0x281877F2)

@Composable
fun EzeywayLoginScaffold(
    darkMode: Boolean,
    highlights: List<LoginFeatureHighlight>,
    heading: String,
    subtitle: String,
    mobileLabel: String,
    nameFieldLabel: String?,
    nameFieldPlaceholder: String,
    ctaLabel: String,
    footerPrompt: String,
    footerActionLabel: String,
    isSignUp: Boolean,
    nameValue: String,
    onNameChange: (String) -> Unit,
    countryCode: String,
    onCountryCodeChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    mpin: String,
    onMpinChange: (String) -> Unit,
    otpSent: Boolean = false,
    isLoading: Boolean = false,
    cooldownSeconds: Int = 0,
    infoMessage: String? = null,
    onResetOtp: (() -> Unit)? = null,
    error: String?,
    onSubmit: () -> Unit,
    onToggleSignUp: () -> Unit
) {
    var showMpin by remember { mutableStateOf(false) }
    var codeMenuOpen by remember { mutableStateOf(false) }
    val countryCodes = listOf("+977", "+91", "+1", "+44")

    val purpleGradient = Brush.horizontalGradient(listOf(IndigoDeep, VioletPrimary))
    val screenBg = if (darkMode) {
        Brush.verticalGradient(listOf(EzeywayColors.DarkSurface, Color(0xFF0B192C)))
    } else {
        Brush.verticalGradient(listOf(LavenderTop, LavenderBottom))
    }
    val cardBg = if (darkMode) EzeywayColors.DarkCard else Color.White
    val cardBorder = if (darkMode) EzeywayColors.DarkOutlineVariant else CardBorder
    val titleColor = if (darkMode) EzeywayColors.DarkOnSurface else HeadingSlate
    val subtitleColor = if (darkMode) EzeywayColors.DarkOnSurfaceVariant else SubtitleGray
    val labelMuted = if (darkMode) EzeywayColors.DarkOnSurfaceVariant else MutedGray
    val accentPurple = if (darkMode) EzeywayColors.DarkPrimary else VioletPrimary

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VioletPrimary,
        unfocusedBorderColor = cardBorder,
        focusedLabelColor = VioletPrimary,
        unfocusedLabelColor = labelMuted,
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        focusedContainerColor = cardBg,
        unfocusedContainerColor = cardBg
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        // Subtle translucent radial glow overlays (dark mode only; light mode stays pure white)
        if (darkMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(VioletPrimary.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.18f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(IndigoDeep.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.78f),
                        radius = size.maxDimension * 0.42f
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.88f, size.height * 0.78f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 2. Top Header Bar (Official EZEYWAY Title Logo — no container, no cross-app links)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = ezeywayPhotoPainter("ezeyway_title_logo"),
                        contentDescription = "EZEYWAY",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(58.dp)
                    )
                }

                // 3. Horizontal Feature Highlight Carousel (3 Cards, ~3:4 ratio, 16dp corners)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    highlights.forEach { card ->
                        Box(
                            modifier = Modifier
                                .width(122.dp)
                                .aspectRatio(0.75f)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = ShadowTint,
                                    spotColor = ShadowTint
                                )
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                painter = ezeywayPhotoPainter(card.photoKey),
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0x660A2540),
                                                Color(0xE6081B33)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = card.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!card.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = card.subtitle,
                                        color = Color(0xFFDBEAFE),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Main Sign-In Form Card (24.dp padding, 24.dp radius, soft shadow)
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = heading,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 22.sp,
                                color = titleColor
                            )
                            Text(
                                text = subtitle,
                                fontSize = 11.5.sp,
                                color = subtitleColor,
                                lineHeight = 15.sp
                            )
                        }

                        if (isSignUp && nameFieldLabel != null) {
                            OutlinedTextField(
                                value = nameValue,
                                onValueChange = onNameChange,
                                label = { Text(nameFieldLabel) },
                                placeholder = { Text(nameFieldPlaceholder) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = inputColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Phone Number Row (~32% Code Dropdown + ~68% Mobile Input)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(0.33f)) {
                                OutlinedTextField(
                                    value = countryCode,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = {
                                        Text(
                                            text = "Code",
                                            color = accentPurple,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Select country code",
                                            tint = subtitleColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = inputColors.copy(
                                        unfocusedLabelColor = accentPurple,
                                        focusedLabelColor = accentPurple
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { codeMenuOpen = true }
                                )
                                DropdownMenu(
                                    expanded = codeMenuOpen,
                                    onDismissRequest = { codeMenuOpen = false }
                                ) {
                                    countryCodes.forEach { code ->
                                        DropdownMenuItem(
                                            text = { Text(code, fontWeight = if (code == countryCode) FontWeight.Bold else FontWeight.Normal) },
                                            onClick = {
                                                onCountryCodeChange(code)
                                                codeMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = phone,
                                onValueChange = onPhoneChange,
                                label = { Text(mobileLabel) },
                                placeholder = { Text("980-412-8810") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Smartphone,
                                        contentDescription = null,
                                        tint = labelMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = inputColors,
                                modifier = Modifier.weight(0.67f)
                            )
                        }

                        // 6-digit OTP Input (shown once OTP is requested)
                        if (otpSent) {
                            OutlinedTextField(
                                value = mpin,
                                onValueChange = onMpinChange,
                                label = { Text("6-digit OTP") },
                                placeholder = { Text("123456") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = inputColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = if (showMpin) VisualTransformation.None else PasswordVisualTransformation('\u2022'),
                                trailingIcon = {
                                    IconButton(onClick = { showMpin = !showMpin }) {
                                        Icon(
                                            imageVector = if (showMpin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (showMpin) "Hide OTP" else "Show OTP",
                                            tint = labelMuted
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (onResetOtp != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "Change number / Resend",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPurple,
                                        modifier = Modifier.clickable(enabled = !isLoading, onClick = onResetOtp)
                                    )
                                }
                            }
                        }

                        if (!infoMessage.isNullOrBlank()) {
                            Text(
                                text = infoMessage,
                                color = accentPurple,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (error != null) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Primary CTA Button (Full-width pill, 52.dp height, gradient purple + right arrow)
                        val buttonBlocked = isLoading || (!otpSent && cooldownSeconds > 0)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = RoundedCornerShape(50),
                                    ambientColor = ShadowTint,
                                    spotColor = ShadowTint
                                )
                                .clip(RoundedCornerShape(50))
                                .background(purpleGradient)
                                .clickable(enabled = !buttonBlocked, onClick = onSubmit),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (!otpSent && cooldownSeconds > 0) "Retry in ${cooldownSeconds}s" else ctaLabel,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Bottom Registration Footer Card (16.dp radius, 16.dp padding)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = footerPrompt,
                            fontSize = 13.sp,
                            color = subtitleColor
                        )
                        Text(
                            text = footerActionLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentPurple,
                            modifier = Modifier.clickable(onClick = onToggleSignUp)
                        )
                    }
                }
            }
        }
    }
}
