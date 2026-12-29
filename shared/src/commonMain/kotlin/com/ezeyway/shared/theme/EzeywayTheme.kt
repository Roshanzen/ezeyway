package com.ezeyway.shared.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object EzeywayTextStyles {
    val BrandWordmark = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.6.sp,
        lineHeight = 20.sp
    )
    val PageTitle = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 22.sp
    )
    val SectionHeading = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp
    )
    val CardTitle = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp
    )
    val CardSubtitle = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 15.sp
    )
    val InputLabel = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp
    )
    val InputValue = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp
    )
    val MetricNumber = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    )
    val ChipLabel = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 15.sp
    )
    val ButtonLabel = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 17.sp
    )
}

val EzeywayTypography = Typography(
    headlineSmall = EzeywayTextStyles.MetricNumber,
    titleLarge = EzeywayTextStyles.PageTitle,
    titleMedium = EzeywayTextStyles.SectionHeading,
    titleSmall = EzeywayTextStyles.CardTitle,
    bodyLarge = EzeywayTextStyles.InputValue,
    bodyMedium = EzeywayTextStyles.CardSubtitle,
    bodySmall = EzeywayTextStyles.CardSubtitle,
    labelLarge = EzeywayTextStyles.ButtonLabel,
    labelMedium = EzeywayTextStyles.ChipLabel,
    labelSmall = EzeywayTextStyles.InputLabel
)

object EzeywayColors {
    // Unified Ezeyway Facebook Blue brand palette (#1877F2)
    val BrandPurple = Color(0xFF1877F2)
    val PrimaryContainer = Color(0xFF166FE5)
    val SecondaryLight = Color(0xFF6B7280)
    val SecondaryContainerLight = Color(0xFFE7F3FF)
    val OnSecondaryContainerLight = Color(0xFF1877F2)
    val ChipSelectedTint = Color(0xFFE7F3FF)
    val DarkHeaderCard = Color(0xFF1E293B)
    val OpenPillBg = Color(0x3315803D)
    val OpenDotGreen = Color(0xFF22C55E)
    val NavDivider = Color(0xFFECEEF2)
    val InactiveNav = Color(0xFF6B7280)

    // Light canvas & card surfaces (#F7F8FA / #FFFFFF / #F3F4F6 / #ECEEF2)
    val SurfaceLight = Color(0xFFF7F8FA)
    val SurfaceLowLight = Color(0xFFF3F4F6)
    val CardLight = Color(0xFFFFFFFF)
    val OnSurfaceLight = Color(0xFF111827)
    val OnSurfaceVariantLight = Color(0xFF6B7280)
    val OutlineVariantLight = Color(0xFFECEEF2)

    // Business executive slate & Facebook Blue palette
    val BizHeaderSlate = Color(0xFF0F172A)
    val BizSurfaceSlate = Color(0xFF1E293B)
    val BizIndigo = Color(0xFF1877F2)
    val BizIndigoSoft = Color(0xFFE7F3FF)

    // Dark theme palette (#0F172A / #1E293B / #334155)
    val DarkPrimary = Color(0xFF4599FF)
    val DarkOnPrimary = Color(0xFF0A192F)
    val DarkPrimaryContainer = Color(0xFF1877F2)
    val DarkSecondaryContainer = Color(0x241877F2)
    val DarkOnSecondaryContainer = Color(0xFFE7F3FF)
    val DarkSurface = Color(0xFF0F172A)
    val DarkCard = Color(0xFF1E293B)
    val DarkOnSurface = Color(0xFFF8FAFC)
    val DarkOnSurfaceVariant = Color(0xFF94A3B8)
    val DarkOutlineVariant = Color(0xFF334155)

    val Accent = Color(0xFFE11D48)
    val Success = Color(0xFF15803D)
    val Warning = Color(0xFFD97706)
}

private val LightColors = lightColorScheme(
    primary = EzeywayColors.BrandPurple,
    onPrimary = Color.White,
    primaryContainer = EzeywayColors.PrimaryContainer,
    onPrimaryContainer = Color.White,
    secondary = EzeywayColors.SecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = EzeywayColors.SecondaryContainerLight,
    onSecondaryContainer = EzeywayColors.OnSecondaryContainerLight,
    background = EzeywayColors.SurfaceLight,
    onBackground = EzeywayColors.OnSurfaceLight,
    surface = EzeywayColors.SurfaceLight,
    onSurface = EzeywayColors.OnSurfaceLight,
    surfaceVariant = EzeywayColors.SurfaceLowLight,
    onSurfaceVariant = EzeywayColors.OnSurfaceVariantLight,
    outlineVariant = EzeywayColors.OutlineVariantLight
)

private val DarkColors = darkColorScheme(
    primary = EzeywayColors.DarkPrimary,
    onPrimary = EzeywayColors.DarkOnPrimary,
    primaryContainer = EzeywayColors.DarkPrimaryContainer,
    onPrimaryContainer = Color.White,
    secondary = EzeywayColors.DarkPrimary,
    onSecondary = EzeywayColors.DarkOnPrimary,
    secondaryContainer = EzeywayColors.DarkSecondaryContainer,
    onSecondaryContainer = EzeywayColors.DarkOnSecondaryContainer,
    background = EzeywayColors.DarkSurface,
    onBackground = EzeywayColors.DarkOnSurface,
    surface = EzeywayColors.DarkSurface,
    onSurface = EzeywayColors.DarkOnSurface,
    surfaceVariant = EzeywayColors.DarkCard,
    onSurfaceVariant = EzeywayColors.DarkOnSurfaceVariant,
    outlineVariant = EzeywayColors.DarkOutlineVariant
)

@Composable
fun EzeywayTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkMode) DarkColors else LightColors,
        typography = EzeywayTypography,
        content = content
    )
}

object VendorColors {
    val BrandPurple get() = EzeywayColors.BrandPurple
    val PurpleTint get() = EzeywayColors.SecondaryContainerLight
    val ChipSelectedTint get() = EzeywayColors.ChipSelectedTint
    val DarkHeaderCard get() = EzeywayColors.DarkHeaderCard
    val OpenPillBg get() = EzeywayColors.OpenPillBg
    val OpenDotGreen get() = EzeywayColors.OpenDotGreen
    val Canvas get() = EzeywayColors.SurfaceLight
    val CardWhite = Color(0xFFFFFFFF)
    val CardBorder get() = EzeywayColors.OutlineVariantLight
    val NavDivider get() = EzeywayColors.NavDivider
    val TextPrimary get() = EzeywayColors.OnSurfaceLight
    val TextSecondary get() = EzeywayColors.OnSurfaceVariantLight
    val InactiveNav get() = EzeywayColors.InactiveNav
    val ErrorRed = Color(0xFFDC2626)
}

private val VendorLightColors = lightColorScheme(
    primary = VendorColors.BrandPurple,
    onPrimary = Color.White,
    primaryContainer = VendorColors.BrandPurple,
    onPrimaryContainer = Color.White,
    secondary = VendorColors.TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = VendorColors.PurpleTint,
    onSecondaryContainer = VendorColors.BrandPurple,
    background = VendorColors.Canvas,
    onBackground = VendorColors.TextPrimary,
    surface = VendorColors.CardWhite,
    onSurface = VendorColors.TextPrimary,
    surfaceVariant = VendorColors.CardWhite,
    onSurfaceVariant = VendorColors.TextSecondary,
    outlineVariant = VendorColors.CardBorder,
    error = VendorColors.ErrorRed
)

@Composable
fun VendorTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkMode) DarkColors else VendorLightColors,
        typography = EzeywayTypography,
        content = content
    )
}
