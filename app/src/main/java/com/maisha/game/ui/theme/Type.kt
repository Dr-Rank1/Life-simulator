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

private fun fredoka(weight: FontWeight) = Font(
    resId = R.font.fredoka,
    weight = weight
)

val MaishaFontFamily = FontFamily(
    fredoka(FontWeight.Light),
    fredoka(FontWeight.Normal),
    fredoka(FontWeight.Medium),
    fredoka(FontWeight.SemiBold),
    fredoka(FontWeight.Bold),
    fredoka(FontWeight.ExtraBold),
    fredoka(FontWeight.Black)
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
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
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
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

val MaishaTypography = buildMaishaTypography(MaishaFontFamily)

/**
 * Dedicated tabular figure text style for strict monospace/numeric alignment.
 * Prevents horizontal jitter for ages, cash balances, and percentages.
 */
val TabularFigures = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum"
)

/**
 * Convenience extension to enforce tabular figures on any existing TextStyle.
 */
fun TextStyle.tabular(): TextStyle = this.copy(
    fontFeatureSettings = "tnum"
)
