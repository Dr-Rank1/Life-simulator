package com.maisha.game.ui.summary

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.HighlightCategory
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatCompactMoney

/**
 * Shared category, icon, tone, and localized text resolvers used across both the 7-beat
 * documentary UI ([LifeSummaryScreen]) and the 4-template offscreen share suite ([ShareCardComposable]).
 */
internal object LifeSummaryFormatters {

    fun categoryIcon(category: HighlightCategory): ImageVector = when (category) {
        HighlightCategory.MARRIAGE -> AppIcons.Relationship
        HighlightCategory.CHILD -> AppIcons.Family
        HighlightCategory.CAREER -> AppIcons.Career
        HighlightCategory.CRIME -> AppIcons.Mischief
        HighlightCategory.BIG_MONEY -> AppIcons.Wealth
        HighlightCategory.MILESTONE -> AppIcons.Achievements
    }

    fun categoryTone(category: HighlightCategory): Tone = when (category) {
        HighlightCategory.MARRIAGE -> Tone.WARM
        HighlightCategory.CHILD -> Tone.POSITIVE
        HighlightCategory.CAREER -> Tone.BRAND
        HighlightCategory.CRIME -> Tone.DANGER
        HighlightCategory.BIG_MONEY -> Tone.POSITIVE
        HighlightCategory.MILESTONE -> Tone.INFO
    }

    @Composable
    fun categoryLabel(category: HighlightCategory): String = when (category) {
        HighlightCategory.MARRIAGE -> stringResource(R.string.highlight_cat_marriage)
        HighlightCategory.CHILD -> stringResource(R.string.highlight_cat_child)
        HighlightCategory.CAREER -> stringResource(R.string.highlight_cat_career)
        HighlightCategory.CRIME -> stringResource(R.string.highlight_cat_crime)
        HighlightCategory.BIG_MONEY -> stringResource(R.string.highlight_cat_big_money)
        HighlightCategory.MILESTONE -> stringResource(R.string.highlight_cat_milestone)
    }

    @Composable
    fun formatHighlightTitle(
        highlight: LifeHighlight,
        countryCode: String
    ): String = when (highlight.titleKey) {
        "highlight_title_married" -> stringResource(R.string.highlight_title_married, highlight.detailArg)
        "highlight_title_married_milestone" -> stringResource(R.string.highlight_title_married_milestone)
        "highlight_title_child_born" -> stringResource(R.string.highlight_title_child_born, highlight.detailArg)
        "highlight_title_dynasty_parent" -> stringResource(R.string.highlight_title_dynasty_parent, highlight.amount)
        "highlight_title_became_parent" -> stringResource(R.string.highlight_title_became_parent)
        "highlight_title_elected_office" -> stringResource(
            R.string.highlight_title_elected_office,
            highlight.detailArg.lowercase().replaceFirstChar { it.titlecase() }
        )
        "highlight_title_career_peak" -> stringResource(
            R.string.highlight_title_career_peak,
            highlight.detailArg,
            highlight.secondaryArg.ifBlank { "1" }
        )
        "highlight_title_former_career" -> stringResource(R.string.highlight_title_former_career, highlight.detailArg)
        "highlight_title_business_owner" -> stringResource(R.string.highlight_title_business_owner, highlight.detailArg)
        "highlight_title_graduated" -> stringResource(R.string.highlight_title_graduated)
        "highlight_title_crime_arrested" -> {
            val times = highlight.amount.coerceAtLeast(1)
            pluralStringResource(R.plurals.highlight_title_crime_arrested, times, times)
        }
        "highlight_title_crime_escape" -> {
            val escapes = highlight.amount.coerceAtLeast(1)
            pluralStringResource(R.plurals.highlight_title_crime_escape, escapes, escapes)
        }
        "highlight_title_double_life" -> stringResource(R.string.highlight_title_double_life, highlight.detailArg)
        "highlight_title_underworld" -> stringResource(R.string.highlight_title_underworld, highlight.amount)
        "highlight_title_fortune_millionaire" -> stringResource(
            R.string.highlight_title_fortune_millionaire,
            formatCompactMoney(highlight.amount, countryCode)
        )
        "highlight_title_peak_wealth" -> stringResource(
            R.string.highlight_title_peak_wealth,
            formatCompactMoney(highlight.amount, countryCode)
        )
        "highlight_title_big_purchase" -> stringResource(R.string.highlight_title_big_purchase, highlight.detailArg)
        "highlight_title_dynasty_heir" -> stringResource(R.string.highlight_title_dynasty_heir, highlight.amount.coerceAtLeast(1))
        "highlight_title_relocated" -> stringResource(
            R.string.highlight_title_relocated,
            CountryCatalog.getCountry(highlight.detailArg).displayName
        )
        "highlight_title_centenarian" -> stringResource(R.string.highlight_title_centenarian)
        "highlight_title_journal_moment" -> stringResource(R.string.highlight_title_journal_moment, highlight.detailArg)
        "highlight_title_family_bond" -> stringResource(R.string.highlight_title_family_bond, highlight.detailArg)
        "highlight_title_born" -> stringResource(
            R.string.highlight_title_born,
            CountryCatalog.getCountry(highlight.detailArg).displayName
        )
        "highlight_title_bright_spark" -> stringResource(R.string.highlight_title_bright_spark, highlight.amount)
        "highlight_title_sunny_spirit" -> stringResource(R.string.highlight_title_sunny_spirit, highlight.amount)
        "highlight_title_quiet_soul" -> stringResource(R.string.highlight_title_quiet_soul)
        else -> highlight.detailArg.ifBlank { stringResource(R.string.highlight_title_quiet_soul) }
    }

    @Composable
    fun milestoneLabel(milestoneId: String): String = when (milestoneId) {
        MilestoneEngine.ID_AGE_18 -> stringResource(R.string.milestone_age_18)
        MilestoneEngine.ID_AGE_50 -> stringResource(R.string.milestone_age_50)
        MilestoneEngine.ID_AGE_75 -> stringResource(R.string.milestone_age_75)
        MilestoneEngine.ID_AGE_100 -> stringResource(R.string.milestone_age_100)
        MilestoneEngine.ID_FIRST_JOB -> stringResource(R.string.milestone_first_job)
        MilestoneEngine.ID_DRIVING -> stringResource(R.string.milestone_driving_license)
        MilestoneEngine.ID_MARRIAGE -> stringResource(R.string.milestone_marriage)
        MilestoneEngine.ID_FIRST_CHILD -> stringResource(R.string.milestone_first_child)
        MilestoneEngine.ID_FIRST_HOME -> stringResource(R.string.milestone_first_home)
        MilestoneEngine.ID_FIRST_BUSINESS -> stringResource(R.string.milestone_first_business)
        MilestoneEngine.ID_ELECTED -> stringResource(R.string.milestone_elected)
        MilestoneEngine.ID_VERIFIED -> stringResource(R.string.milestone_verified)
        MilestoneEngine.ID_GRADUATED -> stringResource(R.string.milestone_graduated)
        MilestoneEngine.ID_WEALTHY -> stringResource(R.string.milestone_wealthy)
        else -> stringResource(R.string.life_milestone_unknown)
    }

    @Composable
    fun relationLabel(relation: RelationType): String = when (relation) {
        RelationType.SPOUSE -> stringResource(R.string.summary_family_relation_spouse)
        RelationType.CHILD -> stringResource(R.string.summary_family_relation_child)
        RelationType.GRANDCHILD -> stringResource(R.string.summary_family_relation_grandchild)
        RelationType.MOTHER, RelationType.FATHER -> stringResource(R.string.summary_family_relation_parent)
        RelationType.SIBLING -> stringResource(R.string.summary_family_relation_sibling)
        RelationType.FRIEND, RelationType.BEST_FRIEND -> stringResource(R.string.summary_family_relation_friend)
        RelationType.ENEMY -> stringResource(R.string.summary_family_relation_other)
    }

    fun formatHighlightPlainText(
        context: Context,
        highlight: LifeHighlight,
        countryCode: String
    ): String = when (highlight.titleKey) {
        "highlight_title_married" -> context.getString(R.string.highlight_title_married, highlight.detailArg)
        "highlight_title_child_born" -> context.getString(R.string.highlight_title_child_born, highlight.detailArg)
        "highlight_title_career_peak" -> context.getString(
            R.string.highlight_title_career_peak,
            highlight.detailArg,
            highlight.secondaryArg.ifBlank { "1" }
        )
        else -> highlight.detailArg.ifBlank { context.getString(R.string.highlight_title_quiet_soul) }
    }
}
