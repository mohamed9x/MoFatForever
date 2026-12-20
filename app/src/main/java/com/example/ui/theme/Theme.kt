package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RomanticPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val primaryGlow: Color,
    val goldAccent: Color,
    val mutedText: Color
)

val LocalRomanticPalette = staticCompositionLocalOf {
    RomanticPalette(
        bgTop = VelvetBgDeep,
        bgMid = VelvetBgMid,
        bgBottom = VelvetBgSoft,
        glassSurface = VelvetSurface.copy(alpha = 0.78f),
        glassBorder = VelvetBorder,
        primaryGlow = VelvetPrimary,
        goldAccent = VelvetSecondary,
        mutedText = VelvetOnSurfaceMuted
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MoFatTheme(
    themePreset: String = "VELVET_ROSE",
    content: @Composable () -> Unit
) {
    val palette = when (themePreset) {
        "MIDNIGHT_GOLD" -> RomanticPalette(
            bgTop = GoldBgDeep,
            bgMid = GoldBgMid,
            bgBottom = Color(0xFF281C30),
            glassSurface = GoldSurface.copy(alpha = 0.80f),
            glassBorder = GoldPrimary.copy(alpha = 0.32f),
            primaryGlow = GoldPrimary,
            goldAccent = GoldSecondary,
            mutedText = Color(0xFFD9C9B8)
        )
        "SOFT_BLUSH" -> RomanticPalette(
            bgTop = BlushBgDeep,
            bgMid = BlushBgMid,
            bgBottom = Color(0xFF4F2243),
            glassSurface = BlushSurface.copy(alpha = 0.78f),
            glassBorder = BlushPrimary.copy(alpha = 0.35f),
            primaryGlow = BlushPrimary,
            goldAccent = BlushSecondary,
            mutedText = Color(0xFFEAC8D8)
        )
        "ROYAL_WINE" -> RomanticPalette(
            bgTop = WineBgDeep,
            bgMid = WineBgMid,
            bgBottom = Color(0xFF4B1224),
            glassSurface = WineSurface.copy(alpha = 0.82f),
            glassBorder = WinePrimary.copy(alpha = 0.35f),
            primaryGlow = WinePrimary,
            goldAccent = WineSecondary,
            mutedText = Color(0xFFE3B9C6)
        )
        else -> RomanticPalette(
            bgTop = VelvetBgDeep,
            bgMid = VelvetBgMid,
            bgBottom = VelvetBgSoft,
            glassSurface = VelvetSurface.copy(alpha = 0.78f),
            glassBorder = VelvetBorder,
            primaryGlow = VelvetPrimary,
            goldAccent = VelvetSecondary,
            mutedText = VelvetOnSurfaceMuted
        )
    }

    val colorScheme = darkColorScheme(
        primary = palette.primaryGlow,
        onPrimary = Color(0xFF240615),
        primaryContainer = palette.primaryGlow.copy(alpha = 0.22f),
        onPrimaryContainer = VelvetOnBg,
        secondary = palette.goldAccent,
        onSecondary = Color(0xFF221406),
        secondaryContainer = palette.goldAccent.copy(alpha = 0.20f),
        onSecondaryContainer = VelvetSecondarySoft,
        tertiary = VelvetTertiary,
        onTertiary = Color(0xFF06201A),
        background = palette.bgTop,
        onBackground = VelvetOnBg,
        surface = palette.glassSurface,
        onSurface = VelvetOnBg,
        surfaceVariant = VelvetSurfaceVariant,
        onSurfaceVariant = palette.mutedText,
        outline = palette.glassBorder,
        error = DangerRed,
        onError = Color(0xFF2B0606)
    )

    CompositionLocalProvider(LocalRomanticPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
