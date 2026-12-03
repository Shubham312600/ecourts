package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = JudicialNavy,
    onPrimary = Color.White,
    primaryContainer = JudicialNavyContainer,
    onPrimaryContainer = OnJudicialNavyContainer,
    secondary = BurnishedGold,
    onSecondary = Color(0xFF1F1602),
    secondaryContainer = BurnishedGoldContainer,
    onSecondaryContainer = OnBurnishedGoldContainer,
    tertiary = CrimsonDocket,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonDocketContainer,
    onTertiaryContainer = OnCrimsonDocketContainer,
    background = AlabasterBackground,
    onBackground = SlateOnSurface,
    surface = CrispWhiteSurface,
    onSurface = SlateOnSurface,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateOnSurfaceVariant,
    surfaceContainerLowest = CrispWhiteSurface,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF1F4F9),
    surfaceContainerHigh = Color(0xFFE9EEF6),
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
    error = CrimsonDocket,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkNavyPrimary,
    onPrimary = OnDarkNavyPrimary,
    primaryContainer = DarkNavyContainer,
    onPrimaryContainer = SoftIceText,
    secondary = DarkGoldSecondary,
    onSecondary = OnDarkGoldSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFFDEBC0),
    tertiary = DarkCrimsonTertiary,
    onTertiary = Color(0xFF560A18),
    tertiaryContainer = DarkCrimsonContainer,
    onTertiaryContainer = Color(0xFFFFDADE),
    background = MidnightInk,
    onBackground = SoftIceText,
    surface = DeepSlateSurface,
    onSurface = SoftIceText,
    surfaceVariant = DeepSlateContainer,
    onSurfaceVariant = MutedSteelText,
    surfaceContainerLowest = Color(0xFF0A101D),
    surfaceContainerLow = Color(0xFF10192A),
    surfaceContainer = DeepSlateSurface,
    surfaceContainerHigh = DeepSlateContainer,
    outline = DarkOutline,
    outlineVariant = Color(0xFF22304A),
    error = Color(0xFFFF8A98),
    onError = Color(0xFF4D0A14)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ECourtsAiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
