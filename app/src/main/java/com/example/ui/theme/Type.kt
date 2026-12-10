package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R

val DisplaySerifFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val BodySansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val DocketMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.05.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodySansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.15.sp
    )
)

private fun TextStyle.scaleBy(factor: Float): TextStyle {
    val scaledSize = if (fontSize != TextUnit.Unspecified) fontSize * factor else fontSize
    val scaledLine = if (lineHeight != TextUnit.Unspecified) lineHeight * factor else lineHeight
    return copy(fontSize = scaledSize, lineHeight = scaledLine)
}

/**
 * Pure typography scaler so the user's Reading Font Scale setting actually scales
 * all MaterialTheme typography slots proportionally across every screen.
 */
fun scaledTypography(
    base: Typography = AppTypography,
    scale: Float = 1.0f
): Typography {
    val clamped = scale.coerceIn(0.85f, 1.40f)
    if (clamped == 1.0f) return base
    return Typography(
        displayLarge = base.displayLarge.scaleBy(clamped),
        displayMedium = base.displayMedium.scaleBy(clamped),
        displaySmall = base.displaySmall.scaleBy(clamped),
        headlineLarge = base.headlineLarge.scaleBy(clamped),
        headlineMedium = base.headlineMedium.scaleBy(clamped),
        headlineSmall = base.headlineSmall.scaleBy(clamped),
        titleLarge = base.titleLarge.scaleBy(clamped),
        titleMedium = base.titleMedium.scaleBy(clamped),
        titleSmall = base.titleSmall.scaleBy(clamped),
        bodyLarge = base.bodyLarge.scaleBy(clamped),
        bodyMedium = base.bodyMedium.scaleBy(clamped),
        bodySmall = base.bodySmall.scaleBy(clamped),
        labelLarge = base.labelLarge.scaleBy(clamped),
        labelMedium = base.labelMedium.scaleBy(clamped),
        labelSmall = base.labelSmall.scaleBy(clamped)
    )
}
