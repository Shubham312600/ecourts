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
    val cardBorder: Color,
    val cardBorderSoft: Color,
    val iceSurface: Color,
    val fieldFill: Color,
    val iconBadgeFill: Color,
    val iconBadgeTint: Color,
    val amberAlertFill: Color,
    val amberAlertBorder: Color,
    val bottomBarSurface: Color,
    val bottomBarActivePill: Color,
    val isDark: Boolean,
    val canvasBackground: Color,
    val cardSurface: Color,
    val surfaceVariant: Color,
    val primaryText: Color,
    val secondaryText: Color
)

val LocalECourtsColors = staticCompositionLocalOf {
    LightExtendedColors
}

private val LightExtendedColors = ECourtsExtendedColors(
    cyanAccent = CyanHighlight,
    onCyanAccent = DeepJudicialNavy,
    cyanBannerContainer = RoyalBlue,
    onCyanBanner = PureWhite,
    caseLinkBlue = RoyalBlue,
    orderLinkGreen = SuccessGreen,
    resetButtonContainer = ECourtsResetSurfaceLight,
    resetButtonContent = ECourtsResetContentLight,
    sectionPillBackground = ECourtsSectionPillLight,
    sectionPillContent = SecondaryInk,
    tableHeaderBackground = IceBlue,
    tableHeaderContent = DeepJudicialNavy,
    requiredAsterisk = ErrorRed,
    cardBorder = CardBorderIce,
    cardBorderSoft = CardBorderSoft,
    iceSurface = IceBlue,
    fieldFill = FieldFillIce,
    iconBadgeFill = Color(0xFFD6EEFF),
    iconBadgeTint = RoyalBlue,
    amberAlertFill = AmberAlertFill,
    amberAlertBorder = AmberAlertBorder,
    bottomBarSurface = PureWhite,
    bottomBarActivePill = Color(0xFFE3F2FF),
    isDark = false,
    canvasBackground = LightJudicialBackground,
    cardSurface = PureWhite,
    surfaceVariant = SlateSurfaceVariant,
    primaryText = PrimaryInk,
    secondaryText = SecondaryInk
)

private val DarkExtendedColors = ECourtsExtendedColors(
    cyanAccent = ECourtsCyanDarkTheme,
    onCyanAccent = OnECourtsCyanDark,
    cyanBannerContainer = Color(0xFF0A47A6),
    onCyanBanner = PureWhite,
    caseLinkBlue = Color(0xFF56CCF2),
    orderLinkGreen = ECourtsLinkGreenDark,
    resetButtonContainer = ECourtsResetSurfaceDark,
    resetButtonContent = ECourtsResetContentDark,
    sectionPillBackground = ECourtsSectionPillDark,
    sectionPillContent = Color(0xFFCBD9ED),
    tableHeaderBackground = Color(0xFF132C57),
    tableHeaderContent = Color(0xFFE0F2FE),
    requiredAsterisk = ECourtsRequiredRedDark,
    cardBorder = Color(0xFF233C6B),
    cardBorderSoft = Color(0xFF1B3058),
    iceSurface = Color(0xFF122850),
    fieldFill = Color(0xFF112347),
    iconBadgeFill = Color(0xFF153466),
    iconBadgeTint = Color(0xFF38C6FF),
    amberAlertFill = Color(0xFF2E2614),
    amberAlertBorder = Color(0xFF6B5320),
    bottomBarSurface = Color(0xFF0A1836),
    bottomBarActivePill = Color(0xFF142E5E),
    isDark = true,
    canvasBackground = MidnightInk,
    cardSurface = Color(0xFF0F2144),
    surfaceVariant = Color(0xFF162C58),
    primaryText = SoftIceText,
    secondaryText = Color(0xFFA8BCD8)
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = IceBlue,
    onPrimaryContainer = DeepJudicialNavy,
    secondary = GoldAccent,
    onSecondary = Color(0xFF1F1602),
    secondaryContainer = BurnishedGoldContainer,
    onSecondaryContainer = OnBurnishedGoldContainer,
    tertiary = ErrorRed,
    onTertiary = PureWhite,
    tertiaryContainer = CrimsonDocketContainer,
    onTertiaryContainer = OnCrimsonDocketContainer,
    background = LightJudicialBackground,
    onBackground = PrimaryInk,
    surface = PureWhite,
    onSurface = PrimaryInk,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SecondaryInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFFAFCFF),
    surfaceContainer = Color(0xFFF0F6FF),
    surfaceContainerHigh = Color(0xFFE4F0FF),
    outline = HairlineOutline,
    outlineVariant = CardBorderIce,
    error = ErrorRed,
    onError = PureWhite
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
    surfaceContainerLowest = Color(0xFF050E22),
    surfaceContainerLow = Color(0xFF0A1734),
    surfaceContainer = DeepSlateSurface,
    surfaceContainerHigh = DeepSlateContainer,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D335E),
    error = Color(0xFFFF8A98),
    onError = Color(0xFF4D0A14)
)

val LocalReadingFontScale = staticCompositionLocalOf { 1.0f }

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun ECourtsAiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    readingFontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalECourtsColors provides extendedColors,
        LocalReadingFontScale provides readingFontScale.coerceIn(0.85f, 1.40f)
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
