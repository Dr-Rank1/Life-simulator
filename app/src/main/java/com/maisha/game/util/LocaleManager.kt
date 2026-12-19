// app/src/main/java/com/maisha/game/util/LocaleManager.kt
package com.maisha.game.util

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.maisha.game.R
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    @StringRes val labelRes: Int
)

object LocaleManager {

    const val LANG_EN = "en"
    const val LANG_SW = "sw"
    const val LANG_AR = "ar"
    const val LANG_FR = "fr"
    const val LANG_PT = "pt"
    const val LANG_ES = "es"
    const val LANG_DE = "de"
    const val LANG_HI = "hi"
    const val LANG_ID = "id"
    const val LANG_JA = "ja"
    const val LANG_FIL = "fil"

    val supportedLanguages: List<SupportedLanguage> = listOf(
        SupportedLanguage(LANG_EN, R.string.settings_language_english),
        SupportedLanguage(LANG_SW, R.string.settings_language_swahili),
        SupportedLanguage(LANG_AR, R.string.settings_language_arabic),
        SupportedLanguage(LANG_FR, R.string.settings_language_french),
        SupportedLanguage(LANG_PT, R.string.settings_language_portuguese),
        SupportedLanguage(LANG_ES, R.string.settings_language_spanish),
        SupportedLanguage(LANG_DE, R.string.settings_language_german),
        SupportedLanguage(LANG_HI, R.string.settings_language_hindi),
        SupportedLanguage(LANG_ID, R.string.settings_language_indonesian),
        SupportedLanguage(LANG_JA, R.string.settings_language_japanese),
        SupportedLanguage(LANG_FIL, R.string.settings_language_filipino)
    )

    private val supportedCodes: Set<String> = supportedLanguages.map { it.code }.toSet()
    private val rtlLanguageCodes: Set<String> = setOf(LANG_AR)

    /** Normalizes Java legacy language codes ("in" -> "id", "tl" -> "fil") and regional tags. */
    fun normalizeLanguageCode(rawCode: String?): String {
        val base = rawCode
            .orEmpty()
            .trim()
            .substringBefore(',')
            .substringBefore('-')
            .substringBefore('_')
            .lowercase(Locale.ROOT)
        val canonical = when (base) {
            "in" -> LANG_ID
            "tl" -> LANG_FIL
            else -> base
        }
        return if (canonical in supportedCodes) canonical else LANG_EN
    }

    fun isRtlLanguage(languageCode: String): Boolean =
        normalizeLanguageCode(languageCode) in rtlLanguageCodes

    fun currentLanguageCode(fallbackLocale: Locale = Locale.getDefault()): String {
        val appLocales = runCatching { AppCompatDelegate.getApplicationLocales() }.getOrNull()
        if (appLocales != null && !appLocales.isEmpty) {
            val tag = appLocales[0]?.toLanguageTag().orEmpty()
            if (tag.isNotBlank()) return normalizeLanguageCode(tag)
        }
        return normalizeLanguageCode(fallbackLocale.toLanguageTag().ifBlank { fallbackLocale.language })
    }

    fun currentLocale(fallbackLocale: Locale = Locale.getDefault()): Locale {
        val appLocales = runCatching { AppCompatDelegate.getApplicationLocales() }.getOrNull()
        if (appLocales != null && !appLocales.isEmpty) {
            appLocales[0]?.let { return it }
        }
        return fallbackLocale
    }

    fun applyLocale(languageCode: String) {
        val tag = normalizeLanguageCode(languageCode)
        val currentTags = runCatching { AppCompatDelegate.getApplicationLocales().toLanguageTags() }.getOrDefault("")
        if (currentTags.isNotBlank() && normalizeLanguageCode(currentTags) == tag) return
        if (currentTags.isEmpty() && normalizeLanguageCode(Locale.getDefault().language) == tag) return
        runCatching {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }
    }

    fun systemDefaultLanguage(): String {
        val systemLang = runCatching { AppCompatDelegate.getApplicationLocales().toLanguageTags() }.getOrDefault("")
        if (systemLang.isNotBlank()) {
            return normalizeLanguageCode(systemLang)
        }
        return normalizeLanguageCode(Locale.getDefault().language)
    }
}
