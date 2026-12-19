// app/src/main/java/com/maisha/game/util/FormatUtils.kt
package com.maisha.game.util

import androidx.appcompat.app.AppCompatDelegate
import com.maisha.game.data.CountryCatalog
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val threadNumberFormats: ThreadLocal<MutableMap<String, NumberFormat>> =
    ThreadLocal.withInitial { HashMap() }

private fun resolveDisplayLocale(): Locale {
    val appLocale = runCatching {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (!locales.isEmpty) locales[0] else null
    }.getOrNull()
    return appLocale ?: Locale.getDefault()
}

private fun localeForCountryAndUi(countryCode: String, uiLocale: Locale): Locale {
    val country = CountryCatalog.getCountry(countryCode)
    val builder = Locale.Builder()
    val lang = uiLocale.language.takeIf { it.isNotBlank() } ?: "en"
    builder.setLanguage(lang)
    if (uiLocale.script.isNotBlank()) builder.setScript(uiLocale.script)
    val region = when {
        country.code.length == 2 && country.code != "XX" -> country.code
        uiLocale.country.length == 2 -> uiLocale.country
        else -> ""
    }
    if (region.isNotBlank()) builder.setRegion(region)
    return builder.build()
}

private fun numberFormatFor(locale: Locale, maxFractionDigits: Int = 0, grouping: Boolean = true): NumberFormat {
    val key = "${locale.toLanguageTag()}|$maxFractionDigits|$grouping"
    val cache = threadNumberFormats.get() ?: HashMap<String, NumberFormat>().also {
        threadNumberFormats.set(it)
    }
    return cache.getOrPut(key) {
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = maxFractionDigits
            minimumFractionDigits = 0
            isGroupingUsed = grouping
        }
    }
}

/** Formats an integer using the active UI locale's grouping and digit conventions. */
fun formatNumber(value: Number, locale: Locale = resolveDisplayLocale()): String =
    numberFormatFor(locale, maxFractionDigits = 0, grouping = true).format(value)

/** Formats a currency amount using the character's country symbol and locale-aware separators. */
fun formatMoney(
    amount: Int,
    countryCode: String = "XX",
    locale: Locale = resolveDisplayLocale()
): String {
    val country = CountryCatalog.getCountry(countryCode)
    val targetLocale = localeForCountryAndUi(countryCode, locale)
    val formatted = numberFormatFor(targetLocale, maxFractionDigits = 0, grouping = true).format(amount)
    return "${country.currencySymbol} $formatted"
}

/** Formats a compact currency string (K/M/B) with locale-aware decimal separators. */
fun formatCompactMoney(
    amount: Int,
    countryCode: String = "XX",
    locale: Locale = resolveDisplayLocale()
): String {
    val country = CountryCatalog.getCountry(countryCode)
    val absValue = abs(amount.toLong())
    val sign = if (amount < 0) "-" else ""
    val compactFormat = numberFormatFor(locale, maxFractionDigits = 1, grouping = false)
    val body = when {
        absValue >= 1_000_000_000L -> "${compactFormat.format(absValue / 1_000_000_000.0)}B"
        absValue >= 1_000_000L -> "${compactFormat.format(absValue / 1_000_000.0)}M"
        absValue >= 1_000L -> "${compactFormat.format(absValue / 1_000.0)}K"
        else -> formatNumber(absValue, locale)
    }
    return "$sign${country.currencySymbol}$body"
}

fun formatAge(age: Int, locale: Locale = resolveDisplayLocale()): String =
    "Age ${formatNumber(age, locale)}"
