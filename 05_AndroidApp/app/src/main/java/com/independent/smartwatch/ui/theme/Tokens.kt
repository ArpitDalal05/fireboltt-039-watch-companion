package com.independent.smartwatch.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.independent.smartwatch.data.AppThemeMode

object PalettePrimitives {
    val HotPink = Color(0xFFFC60A8)
    val DarkAmaranth = Color(0xFF710627)
    val DimGrey = Color(0xFF6B6D76)
    val Bone = Color(0xFFE7DECD)
    val BrightFern = Color(0xFF38A700)

    val CreamBackground = Color(0xFFFAF6EE)
    val SoftWhiteCard = Color(0xFFFFFFFF)
    val SoftPinkTint = Color(0xFFFDEAF2)
    val SoftGreenTint = Color(0xFFEAF6E3)
    val SoftBoneTint = Color(0xFFF4EFE6)
    val InkPrimary = Color(0xFF1F161A)
}

data class ThemePalette(
    val isDark: Boolean,
    val canvasBg: Color,
    val surfaceCard: Color,
    val surfaceBezel: Color,
    val surfaceElevated: Color,
    val borderHairline: Color,
    val primary: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val semanticSuccess: Color,
    val semanticInfo: Color,
    val semanticDanger: Color,
    val semanticWarning: Color,
    val semanticSleep: Color,
    val tintPink: Color,
    val tintGreen: Color,
    val tintBone: Color
) {
    companion object {
        val WarmBone = ThemePalette(
            isDark = false,
            canvasBg = PalettePrimitives.CreamBackground,
            surfaceCard = PalettePrimitives.SoftWhiteCard,
            surfaceBezel = PalettePrimitives.Bone,
            surfaceElevated = PalettePrimitives.SoftBoneTint,
            borderHairline = PalettePrimitives.Bone,
            primary = PalettePrimitives.HotPink,
            secondary = PalettePrimitives.DarkAmaranth,
            textPrimary = PalettePrimitives.InkPrimary,
            textSecondary = PalettePrimitives.DimGrey,
            textMuted = PalettePrimitives.DimGrey.copy(alpha = 0.78f),
            semanticSuccess = PalettePrimitives.BrightFern,
            semanticInfo = PalettePrimitives.HotPink,
            semanticDanger = PalettePrimitives.HotPink,
            semanticWarning = PalettePrimitives.DarkAmaranth,
            semanticSleep = PalettePrimitives.DimGrey,
            tintPink = PalettePrimitives.SoftPinkTint,
            tintGreen = PalettePrimitives.SoftGreenTint,
            tintBone = PalettePrimitives.SoftBoneTint
        )

        val NeonCyberpunk = ThemePalette(
            isDark = true,
            canvasBg = Color(0xFF1D0225),
            surfaceCard = Color(0xFF260B68),
            surfaceBezel = Color(0xFF4C5DD7),
            surfaceElevated = Color(0xFF2F117D),
            borderHairline = Color(0xFF4C5DD7),
            primary = Color(0xFFC231C9),
            secondary = Color(0xFF68A2EB),
            textPrimary = Color(0xFFF6F2FF),
            textSecondary = Color(0xFF9FBDF5),
            textMuted = Color(0xFF8A96DB),
            semanticSuccess = Color(0xFF68A2EB),
            semanticInfo = Color(0xFF4C5DD7),
            semanticDanger = Color(0xFFC231C9),
            semanticWarning = Color(0xFFE066FF),
            semanticSleep = Color(0xFF68A2EB),
            tintPink = Color(0xFF3B105E),
            tintGreen = Color(0xFF1D246E),
            tintBone = Color(0xFF2B1269)
        )

        val MinimalGlass = ThemePalette(
            isDark = false,
            canvasBg = Color(0xFFF1F5F9),
            surfaceCard = Color(0xE6FFFFFF),
            surfaceBezel = Color(0xFFE2E8F0),
            surfaceElevated = Color(0xFFF8FAFC),
            borderHairline = Color(0xFFCBD5E1),
            primary = Color(0xFF4F46E5),
            secondary = Color(0xFF0F172A),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            semanticSuccess = Color(0xFF10B981),
            semanticInfo = Color(0xFF0EA5E9),
            semanticDanger = Color(0xFFF43F5E),
            semanticWarning = Color(0xFFF59E0B),
            semanticSleep = Color(0xFF6366F1),
            tintPink = Color(0xFFEEF2FF),
            tintGreen = Color(0xFFECFDF5),
            tintBone = Color(0xFFF8FAFC)
        )

        fun forMode(mode: AppThemeMode): ThemePalette = when (mode) {
            AppThemeMode.WARM_BONE -> WarmBone
            AppThemeMode.NEON_CYBERPUNK -> NeonCyberpunk
            AppThemeMode.MINIMAL_GLASS -> MinimalGlass
        }
    }
}

object AppTokens {
    var activePalette by mutableStateOf(ThemePalette.WarmBone)

    val CanvasBg: Color get() = activePalette.canvasBg
    val SurfaceCard: Color get() = activePalette.surfaceCard
    val SurfaceBezel: Color get() = activePalette.surfaceBezel
    val SurfaceElevated: Color get() = activePalette.surfaceElevated
    val BorderHairline: Color get() = activePalette.borderHairline

    val Primary: Color get() = activePalette.primary
    val Secondary: Color get() = activePalette.secondary
    val TextPrimary: Color get() = activePalette.textPrimary
    val TextSecondary: Color get() = activePalette.textSecondary
    val TextMuted: Color get() = activePalette.textMuted

    val SemanticSuccess: Color get() = activePalette.semanticSuccess
    val SemanticInfo: Color get() = activePalette.semanticInfo
    val SemanticDanger: Color get() = activePalette.semanticDanger
    val SemanticWarning: Color get() = activePalette.semanticWarning
    val SemanticSleep: Color get() = activePalette.semanticSleep

    val TintPink: Color get() = activePalette.tintPink
    val TintGreen: Color get() = activePalette.tintGreen
    val TintBone: Color get() = activePalette.tintBone

    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space20 = 20.dp
    val Space24 = 24.dp

    val RadiusOuter = 20.dp
    val RadiusInner = 16.dp
    val RadiusChip = 12.dp
    val RadiusIconBox = 12.dp
    val RadiusPill = 999.dp

    val MinTouchTarget = 48.dp
}
