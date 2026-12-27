package com.independent.smartwatch.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.independent.smartwatch.data.AppThemeMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColorScheme = lightColorScheme(
    primary = AppTokens.Primary,
    onPrimary = AppTokens.SurfaceCard,
    secondary = AppTokens.Secondary,
    onSecondary = AppTokens.SurfaceCard,
    background = AppTokens.CanvasBg,
    onBackground = AppTokens.TextPrimary,
    surface = AppTokens.SurfaceCard,
    onSurface = AppTokens.TextPrimary,
    surfaceVariant = AppTokens.SurfaceElevated,
    onSurfaceVariant = AppTokens.TextSecondary,
    outline = AppTokens.BorderHairline,
    error = AppTokens.Secondary
)

val TelemetryTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun WatchCompanionTheme(
    themeMode: AppThemeMode = AppThemeMode.WARM_BONE,
    content: @Composable () -> Unit
) {
    val palette = ThemePalette.forMode(themeMode)
    AppTokens.activePalette = palette
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.canvasBg,
            secondary = palette.secondary,
            onSecondary = palette.canvasBg,
            background = palette.canvasBg,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHairline,
            error = palette.semanticDanger
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.surfaceCard,
            secondary = palette.secondary,
            onSecondary = palette.surfaceCard,
            background = palette.canvasBg,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHairline,
            error = palette.secondary
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = TelemetryTypography,
        content = content
    )
}
