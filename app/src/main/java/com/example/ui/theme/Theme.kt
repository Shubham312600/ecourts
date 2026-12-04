package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class ECourtsExtendedColors(
    val cyanAccent: Color,
    val onCyanAccent: Color,
    val cyanBannerContainer: Color,
    val onCyanBanner: Color,
    val caseLinkBlue: Color,
    val orderLinkGreen: Color,
    val resetButtonContainer: Color,
    val resetButtonContent: Color,
    val sectionPillBackground: Color,
    val sectionPillContent: Color,
    val tableHeaderBackground: Color,
    val tableHeaderContent: Color,
    val requiredAsterisk: Color,
    val isDark: Boolean
)

val LocalECourtsColors = staticCompositionLocalOf {
    ECourtsExtendedColors(
        cyanAccent = ECourtsCyan,
        onCyanAccent = Color.Black,
        cyanBannerContainer = ECourtsCyan,
        onCyanBanner = Color.White,
        caseLinkBlue = ECourtsCyanDeep,
        orderLinkGreen = ECourtsLinkGreenLight,
        resetButtonContainer = ECourtsResetSurfaceLight,
        resetButtonContent = ECourtsResetContentLight,
        sectionPillBackground = ECourtsSectionPillLight,
        sectionPillContent = SlateOnSurfaceVariant,
        tableHeaderBackground = ECourtsCyanContainerLight,
        tableHeaderContent = JudicialNavy,
        requiredAsterisk = ECourtsRequiredRedLight,
        isDark = false
    )
}

private val LightExtendedColors = ECourtsExtendedColors(
    cyanAccent = ECourtsCyan,
    onCyanAccent = Color(0xFF00141F),
    cyanBannerContainer = ECourtsCyan,
    onCyanBanner = Color.White,
    caseLinkBlue = Color(0xFF0077B6),
    orderLinkGreen = ECourtsLinkGreenLight,
    resetButtonContainer = ECourtsResetSurfaceLight,
    resetButtonContent = ECourtsResetContentLight,
    sectionPillBackground = ECourtsSectionPillLight,
    sectionPillContent = Color(0xFF475569),
    tableHeaderBackground = Color(0xFFE0F4FD),
    tableHeaderContent = Color(0xFF0A2540),
    requiredAsterisk = ECourtsRequiredRedLight,
    isDark = false
)

private val DarkExtendedColors = ECourtsExtendedColors(
    cyanAccent = ECourtsCyanDarkTheme,
    onCyanAccent = OnECourtsCyanDark,
    cyanBannerContainer = Color(0xFF0284C7),
    onCyanBanner = Color.White,
    caseLinkBlue = Color(0xFF56CCF2),
    orderLinkGreen = ECourtsLinkGreenDark,
    resetButtonContainer = ECourtsResetSurfaceDark,
    resetButtonContent = ECourtsResetContentDark,
    sectionPillBackground = ECourtsSectionPillDark,
    sectionPillContent = Color(0xFFCBD5E1),
    tableHeaderBackground = Color(0xFF16324A),
    tableHeaderContent = Color(0xFFE0F2FE),
    requiredAsterisk = ECourtsRequiredRedDark,
    isDark = true
)

private val LightColorScheme = lightColorScheme(
    primary = ECourtsCyanDeep,
    onPrimary = Color.White,
    primaryContainer = ECourtsCyanContainerLight,
    onPrimaryContainer = Color(0xFF00283A),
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
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EFF7),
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
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalECourtsColors provides extendedColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
