// app/src/main/java/com/maisha/game/ui/theme/Type.kt
package com.maisha.game.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.util.LocaleManager
import java.util.Locale

val MaishaFontFamily = FontFamily(
    Font(resId = R.font.plus_jakarta_sans_regular, weight = FontWeight.Light),
    Font(resId = R.font.plus_jakarta_sans_regular, weight = FontWeight.Normal),
    Font(resId = R.font.plus_jakarta_sans_medium, weight = FontWeight.Medium),
    Font(resId = R.font.plus_jakarta_sans_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.plus_jakarta_sans_bold, weight = FontWeight.Bold),
    Font(resId = R.font.plus_jakarta_sans_extrabold, weight = FontWeight.ExtraBold),
    Font(resId = R.font.plus_jakarta_sans_extrabold, weight = FontWeight.Black)
)

/**
 * Languages whose primary writing system (Arabic, Devanagari, Japanese) is outside Fredoka's
 * Latin glyph coverage and therefore render using the system sans-serif family.
 */
val NON_LATIN_SCRIPT_LANGUAGES: Set<String> = setOf(
    LocaleManager.LANG_AR,
    LocaleManager.LANG_HI,
    LocaleManager.LANG_JA
)

/** Resolves the display [FontFamily] for a normalized language tag. */
fun fontFamilyForLanguageTag(languageTag: String): FontFamily {
    val normalized = LocaleManager.normalizeLanguageCode(languageTag)
    return if (normalized in NON_LATIN_SCRIPT_LANGUAGES) FontFamily.SansSerif else MaishaFontFamily
}

/** Resolves the display [FontFamily] for a [Locale]. */
fun fontFamilyForLocale(locale: Locale = Locale.getDefault()): FontFamily =
    fontFamilyForLanguageTag(locale.toLanguageTag().ifBlank { locale.language })

/** Provides the locale-appropriate font family for call sites inside [MaishaTheme]. */
val LocalMaishaFontFamily = staticCompositionLocalOf { MaishaFontFamily }

/** Builds Maisha's typographic scale with [fontFamily] and tabular numerals (`tnum`). */
fun buildMaishaTypography(fontFamily: FontFamily = MaishaFontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.5.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum"
    )
)

val MaishaTypography = buildMaishaTypography(MaishaFontFamily)

/**
 * Dedicated tabular figure text style for strict numeric alignment.
 * Prevents horizontal jitter for ages, cash balances, and percentages.
 */
val TabularFigures = TextStyle(
    fontFamily = MaishaFontFamily,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum"
)

/**
 * Convenience extension to enforce tabular figures on any existing TextStyle.
 */
fun TextStyle.tabular(): TextStyle = this.copy(
    fontFeatureSettings = "tnum"
)
