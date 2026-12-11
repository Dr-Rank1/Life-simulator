// app/src/main/java/com/maisha/game/util/FormatUtils.kt (modified — country-aware money)
package com.maisha.game.util

import com.maisha.game.data.CountryCatalog
import java.text.NumberFormat
import java.util.Locale

private val numberFormats = mutableMapOf<String, NumberFormat>()

private fun numberFormatFor(countryCode: String): NumberFormat {
    return numberFormats.getOrPut(countryCode) {
        val country = CountryCatalog.getCountry(countryCode)
        NumberFormat.getNumberInstance(Locale("", country.code))
    }
}

fun formatMoney(amount: Int, countryCode: String = "XX"): String {
    val country = CountryCatalog.getCountry(countryCode)
    val formatted = numberFormatFor(countryCode).format(amount)
    return "${country.currencySymbol} $formatted"
}

fun formatCompactMoney(amount: Int, countryCode: String = "XX"): String {
    val country = CountryCatalog.getCountry(countryCode)
    val abs = kotlin.math.abs(amount.toLong())
    val sign = if (amount < 0) "-" else ""
    val body = when {
        abs >= 1_000_000_000L -> {
            val raw = String.format(Locale.US, "%.1f", abs / 1_000_000_000.0).removeSuffix(".0")
            "${raw}B"
        }
        abs >= 1_000_000L -> {
            val raw = String.format(Locale.US, "%.1f", abs / 1_000_000.0).removeSuffix(".0")
            "${raw}M"
        }
        abs >= 1_000L -> {
            val raw = String.format(Locale.US, "%.1f", abs / 1_000.0).removeSuffix(".0")
            "${raw}K"
        }
        else -> abs.toString()
    }
    return "$sign${country.currencySymbol}$body"
}

fun formatAge(age: Int): String = "Age $age"
