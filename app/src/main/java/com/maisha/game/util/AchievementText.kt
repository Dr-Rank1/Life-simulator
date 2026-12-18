package com.maisha.game.util

import android.content.Context
import com.maisha.game.R
import com.maisha.game.data.AchievementWealth
import com.maisha.game.data.model.Achievement

/**
 * Resolves achievement description copy at display time so wealth tiers use [formatMoney] for the player's country.
 */
fun achievementDescription(
    context: Context,
    achievement: Achievement,
    countryCode: String
): String = when (achievement.id) {
    "six_figures" -> context.getString(
        R.string.achievement_six_figures_description,
        formatMoney(AchievementWealth.sixFiguresThreshold(countryCode), countryCode)
    )
    "first_million" -> context.getString(
        R.string.achievement_first_million_description,
        formatMoney(AchievementWealth.firstMillionThreshold(countryCode), countryCode)
    )
    "first_nest_egg" -> context.getString(
        R.string.achievement_first_nest_egg_description,
        formatMoney(AchievementWealth.nestEggThreshold(countryCode), countryCode)
    )
    "ten_millionaire" -> context.getString(
        R.string.achievement_ten_millionaire_description,
        formatMoney(AchievementWealth.tenMillionThreshold(countryCode), countryCode)
    )
    "market_investor" -> context.getString(
        R.string.achievement_market_investor_description,
        formatMoney(AchievementWealth.portfolioThreshold(countryCode), countryCode)
    )
    "country_saver" -> context.getString(
        R.string.achievement_country_saver_description,
        formatMoney(AchievementWealth.countryInstrumentThreshold(countryCode), countryCode)
    )
    "zero_overdraft_pro" -> context.getString(
        R.string.achievement_zero_overdraft_pro_description,
        formatMoney(AchievementWealth.debtFreeHalfMillionThreshold(countryCode), countryCode)
    )
    "remittance_hero" -> context.getString(
        R.string.achievement_remittance_hero_description,
        formatMoney(AchievementWealth.remittanceThreshold(countryCode), countryCode)
    )
    else -> context.getString(achievement.descriptionRes)
}
