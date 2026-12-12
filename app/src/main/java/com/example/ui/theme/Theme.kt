package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset
import com.example.model.UiSurfaceStyle

@Immutable
data class NexoraClayTokens(
    val isDark: Boolean,
    val surfaceStyle: UiSurfaceStyle,
    val accent: Color,
    val accentSoft: Color,
    val coderTeal: Color,
    val calmMint: Color,
    val codeSurface: Color,
    val metallicGold: Color,
    val champagneTint: Color,
    val bg: Color,
    val cardBase: Color,
    val cardElevated: Color,
    val glassSurface: Color,
    val glassHighlight: Color,
    val clayTopHighlight: Color,
    val clayBottomShadow: Color,
    val textPrimary: Color,
    val textMuted: Color
)

val LocalNexoraClay = staticCompositionLocalOf {
    NexoraClayTokens(
        isDark = true,
        surfaceStyle = UiSurfaceStyle.LIQUID_GLASS,
        accent = AccentZenTerminal,
        accentSoft = AccentZenTerminal.copy(alpha = 0.20f),
        coderTeal = ZenTeal,
        calmMint = ZenMint,
        codeSurface = ObsidianCodeBg,
        metallicGold = MetallicGold,
        champagneTint = ChampagneTint,
        bg = ObsidianBg,
        cardBase = ObsidianCard.copy(alpha = 0.78f),
        cardElevated = ObsidianElevated.copy(alpha = 0.85f),
        glassSurface = Color(0xFF0D1B2E).copy(alpha = 0.68f),
        glassHighlight = Color(0xFFB8F3EA).copy(alpha = 0.28f),
        clayTopHighlight = Color(0xFFCCFBF1).copy(alpha = 0.20f),
        clayBottomShadow = Color.Black.copy(alpha = 0.80f),
        textPrimary = ObsidianText,
        textMuted = ObsidianMuted
    )
}

@Composable
fun NexoraTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.ZEN_TERMINAL,
    surfaceStyle: UiSurfaceStyle = UiSurfaceStyle.LIQUID_GLASS,
    largeTextMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val accentColor = Color(accentPreset.hex)
    val clayTokens = if (darkTheme) {
        NexoraClayTokens(
            isDark = true,
            surfaceStyle = surfaceStyle,
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = 0.20f),
            coderTeal = ZenTeal,
            calmMint = ZenMint,
            codeSurface = ObsidianCodeBg,
            metallicGold = MetallicGold,
            champagneTint = ChampagneTint,
            bg = ObsidianBg,
            cardBase = ObsidianCard.copy(alpha = 0.78f),
            cardElevated = ObsidianElevated.copy(alpha = 0.86f),
            glassSurface = Color(0xFF0C1A2D).copy(alpha = 0.68f),
            glassHighlight = Color(0xFFB8F3EA).copy(alpha = 0.30f),
            clayTopHighlight = Color(0xFFCCFBF1).copy(alpha = 0.20f),
            clayBottomShadow = Color.Black.copy(alpha = 0.80f),
            textPrimary = ObsidianText,
            textMuted = ObsidianMuted
        )
    } else {
        NexoraClayTokens(
            isDark = false,
            surfaceStyle = surfaceStyle,
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = 0.16f),
            coderTeal = Color(0xFF0D9488),
            calmMint = Color(0xFF059669),
            codeSurface = ClayLightCodeBg,
            metallicGold = Color(0xFFB38D34),
            champagneTint = ChampagneTint,
            bg = ClayLightBg,
            cardBase = ClayLightSurface.copy(alpha = 0.84f),
            cardElevated = ClayLightElevated.copy(alpha = 0.88f),
            glassSurface = Color.White.copy(alpha = 0.76f),
            glassHighlight = Color.White.copy(alpha = 0.96f),
            clayTopHighlight = Color.White.copy(alpha = 0.94f),
            clayBottomShadow = Color(0xFF47606B).copy(alpha = 0.34f),
            textPrimary = ClayLightText,
            textMuted = ClayLightMuted
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF041418),
            primaryContainer = accentColor.copy(alpha = 0.20f),
            onPrimaryContainer = accentColor,
            secondary = StatusInfo,
            onSecondary = Color.White,
            secondaryContainer = ObsidianElevated,
            onSecondaryContainer = ObsidianText,
            tertiary = CalmIndigo,
            background = ObsidianBg,
            onBackground = ObsidianText,
            surface = ObsidianSurface,
            onSurface = ObsidianText,
            surfaceVariant = ObsidianCard,
            onSurfaceVariant = ObsidianMuted,
            outline = Color(0xFF7DD3FC).copy(alpha = 0.16f),
            error = StatusDanger
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            primaryContainer = accentColor.copy(alpha = 0.16f),
            onPrimaryContainer = ClayLightText,
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = ClayLightElevated,
            onSecondaryContainer = ClayLightText,
            tertiary = CalmIndigo,
            background = ClayLightBg,
            onBackground = ClayLightText,
            surface = ClayLightSurface,
            onSurface = ClayLightText,
            surfaceVariant = ClayLightCard,
            onSurfaceVariant = ClayLightMuted,
            outline = Color(0xFF94B5B0),
            error = StatusDanger
        )
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = remember(baseDensity, largeTextMode) {
        androidx.compose.ui.unit.Density(
            density = baseDensity.density,
            fontScale = if (largeTextMode) (baseDensity.fontScale * 1.14f).coerceAtMost(1.5f) else baseDensity.fontScale
        )
    }

    CompositionLocalProvider(
        LocalNexoraClay provides clayTokens,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexoraTypography,
            content = content
        )
    }
}
