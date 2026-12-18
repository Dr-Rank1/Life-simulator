package com.maisha.game.data

/**
 * Wealth-tier achievement thresholds authored in Kenya-scale units; scaled per country via [EconomyScaler].
 */
object AchievementWealth {
    const val NEST_EGG_BASE_KENYA = 10_000
    const val COUNTRY_INSTRUMENT_BASE_KENYA = 50_000
    const val REMITTANCE_BASE_KENYA = 50_000
    const val SIX_FIGURES_BASE_KENYA = 100_000
    const val PORTFOLIO_BASE_KENYA = 250_000
    const val DEBT_FREE_HALF_MILLION_BASE_KENYA = 500_000
    const val FIRST_MILLION_BASE_KENYA = 1_000_000
    const val TEN_MILLION_BASE_KENYA = 10_000_000

    fun nestEggThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(NEST_EGG_BASE_KENYA, countryCode)

    fun countryInstrumentThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(COUNTRY_INSTRUMENT_BASE_KENYA, countryCode)

    fun remittanceThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(REMITTANCE_BASE_KENYA, countryCode)

    fun sixFiguresThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(SIX_FIGURES_BASE_KENYA, countryCode)

    fun portfolioThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(PORTFOLIO_BASE_KENYA, countryCode)

    fun debtFreeHalfMillionThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(DEBT_FREE_HALF_MILLION_BASE_KENYA, countryCode)

    fun firstMillionThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(FIRST_MILLION_BASE_KENYA, countryCode)

    fun tenMillionThreshold(countryCode: String): Int =
        EconomyScaler.scaleAmount(TEN_MILLION_BASE_KENYA, countryCode)
}
