package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
    val primaryText: Color,
    val secondaryText: Color,
    val cardSurface: Color,
    val surfaceVariant: Color,
    val canvasBackground: Color,
    val isDark: Boolean
)

val LocalECourtsColors = staticCompositionLocalOf {
    LightExtendedColors
}

internal val LightExtendedColors = ECourtsExtendedColors(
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
    iconBadgeFill = Color(0xFFD6ECFF),
    iconBadgeTint = RoyalBlue,
    amberAlertFill = AmberAlertFill,
    amberAlertBorder = AmberAlertBorder,
    bottomBarSurface = PureWhite,
    bottomBarActivePill = Color(0xFFE0F0FF),
    primaryText = PrimaryInk,
    secondaryText = SecondaryInk,
    cardSurface = PureWhite,
    surfaceVariant = SlateSurfaceVariant,
    canvasBackground = LightJudicialBackground,
    isDark = false
)

internal val DarkExtendedColors = ECourtsExtendedColors(
    cyanAccent = ECourtsCyanDarkTheme,
    onCyanAccent = OnECourtsCyanDark,
    cyanBannerContainer = Color(0xFF0B4DB3),
    onCyanBanner = PureWhite,
    caseLinkBlue = Color(0xFF63D2FF),
    orderLinkGreen = ECourtsLinkGreenDark,
    resetButtonContainer = ECourtsResetSurfaceDark,
    resetButtonContent = ECourtsResetContentDark,
    sectionPillBackground = ECourtsSectionPillDark,
    sectionPillContent = Color(0xFFD2E1F5),
    tableHeaderBackground = Color(0xFF142D5C),
    tableHeaderContent = Color(0xFFE6F4FF),
    requiredAsterisk = ECourtsRequiredRedDark,
    cardBorder = DarkOutline,
    cardBorderSoft = Color(0xFF1C325C),
    iceSurface = Color(0xFF132952),
    fieldFill = Color(0xFF102244),
    iconBadgeFill = Color(0xFF16356A),
    iconBadgeTint = Color(0xFF4CC9FF),
    amberAlertFill = Color(0xFF2B2312),
    amberAlertBorder = Color(0xFF755A22),
    bottomBarSurface = Color(0xFF0A1630),
    bottomBarActivePill = Color(0xFF163163),
    primaryText = SoftIceText,
    secondaryText = MutedSteelText,
    cardSurface = DeepSlateSurface,
    surfaceVariant = DeepSlateContainer,
    canvasBackground = MidnightInk,
    isDark = true
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = IceBlue,
    onPrimaryContainer = DeepJudicialNavy,
    secondary = BurnishedGoldDark,
    onSecondary = PureWhite,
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
    surfaceContainer = Color(0xFFEFF6FF),
    surfaceContainerHigh = Color(0xFFE2EFFF),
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
    surfaceContainerLowest = Color(0xFF050D1E),
    surfaceContainerLow = Color(0xFF0B1730),
    surfaceContainer = DeepSlateSurface,
    surfaceContainerHigh = DeepSlateContainer,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D3461),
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
    val clampedScale = readingFontScale.coerceIn(0.85f, 1.40f)
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val scaledAppTypography = remember(clampedScale) {
        scaledTypography(AppTypography, clampedScale)
    }

    // Keep status bar icons crisp white over the dark Deep Judicial Navy top header,
    // and adapt Android bottom navigation bar icon contrast to Light vs Dark theme.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalECourtsColors provides extendedColors,
        LocalReadingFontScale provides clampedScale
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = scaledAppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
