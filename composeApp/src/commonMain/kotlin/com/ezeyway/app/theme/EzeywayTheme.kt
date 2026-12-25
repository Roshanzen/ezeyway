package com.ezeyway.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EzeywayColors {
    val BrandPurple = Color(0xFF6D16A1)
    val PrimaryContainer = Color(0xFF8023BA)
    val SecondaryLight = Color(0xFF5E4B73)
    val SecondaryContainerLight = Color(0xFFEBD8FA)
    val OnSecondaryContainerLight = Color(0xFF2B0942)
    val SurfaceLight = Color(0xFFFAF7FD)
    val SurfaceLowLight = Color(0xFFF4EFFA)
    val CardLight = Color(0xFFFFFFFF)
    val OnSurfaceLight = Color(0xFF1C1621)
    val OnSurfaceVariantLight = Color(0xFF4B4157)
    val OutlineVariantLight = Color(0xFFCFC4DC)

    val DarkPrimary = Color(0xFFC77DFF)
    val DarkOnPrimary = Color(0xFF340057)
    val DarkPrimaryContainer = Color(0xFF9333EA)
    val DarkSecondaryContainer = Color(0xFF4E276E)
    val DarkOnSecondaryContainer = Color(0xFFEBD8FA)
    val DarkSurface = Color(0xFF130E18)
    val DarkCard = Color(0xFF1B1422)
    val DarkOnSurface = Color(0xFFEAE2F2)
    val DarkOnSurfaceVariant = Color(0xFFCFC4DC)
    val DarkOutlineVariant = Color(0xFF463A52)

    val Accent = Color(0xFFE11D48)
    val Success = Color(0xFF15803D)
    val Warning = Color(0xFFB45309)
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
