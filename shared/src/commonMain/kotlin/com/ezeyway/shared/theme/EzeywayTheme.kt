package com.ezeyway.shared.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EzeywayColors {
    // Customer purple brand palette (unified with VendorTokens)
    val BrandPurple = Color(0xFF5B1EE6)
    val PrimaryContainer = Color(0xFF7C3AED)
    val SecondaryLight = Color(0xFF6B667A)
    val SecondaryContainerLight = Color(0xFFEFE9FE)
    val OnSecondaryContainerLight = Color(0xFF5B1EE6)
    val ChipSelectedTint = Color(0xFFF5F2FF)
    val DarkHeaderCard = Color(0xFF161426)
    val OpenPillBg = Color(0xFF143D30)
    val OpenDotGreen = Color(0xFF22C55E)
    val NavDivider = Color(0xFFECE9F4)
    val InactiveNav = Color(0xFF5F5A6E)

    // Light canvas & card surfaces (#F7F6FA / #FFFFFF / #E5E1EE)
    val SurfaceLight = Color(0xFFF7F6FA)
    val SurfaceLowLight = Color(0xFFFFFFFF)
    val CardLight = Color(0xFFFFFFFF)
    val OnSurfaceLight = Color(0xFF181326)
    val OnSurfaceVariantLight = Color(0xFF6B667A)
    val OutlineVariantLight = Color(0xFFE5E1EE)

    // Business executive slate & indigo palette
    val BizHeaderSlate = Color(0xFF0F172A)
    val BizSurfaceSlate = Color(0xFF1E293B)
    val BizIndigo = Color(0xFF4F46E5)
    val BizIndigoSoft = Color(0xFFE0E7FF)

    // Dark theme palette
    val DarkPrimary = Color(0xFFA78BFA)
    val DarkOnPrimary = Color(0xFF1E1B4B)
    val DarkPrimaryContainer = Color(0xFF5B1EE6)
    val DarkSecondaryContainer = Color(0xFF2E2252)
    val DarkOnSecondaryContainer = Color(0xFFEFE9FE)
    val DarkSurface = Color(0xFF0F101C)
    val DarkCard = Color(0xFF191A2B)
    val DarkOnSurface = Color(0xFFF8FAFC)
    val DarkOnSurfaceVariant = Color(0xFFA09CB5)
    val DarkOutlineVariant = Color(0xFF2F2D45)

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
        content = content
    )
}

object VendorColors {
    val BrandPurple = Color(0xFF5B1EE6)
    val PurpleTint = Color(0xFFEFE9FE)
    val ChipSelectedTint = Color(0xFFF5F2FF)
    val DarkHeaderCard = Color(0xFF161426)
    val OpenPillBg = Color(0xFF143D30)
    val OpenDotGreen = Color(0xFF22C55E)
    val Canvas = Color(0xFFF7F6FA)
    val CardWhite = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFE5E1EE)
    val NavDivider = Color(0xFFECE9F4)
    val TextPrimary = Color(0xFF181326)
    val TextSecondary = Color(0xFF6B667A)
    val InactiveNav = Color(0xFF5F5A6E)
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
        content = content
    )
}
