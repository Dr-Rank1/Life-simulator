package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.maisha.game.R
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.PassionTier
import com.maisha.game.domain.TraitCatalog
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.Tone

/**
 * Shared Compose localization and semantic styling helpers for canonical [TraitCatalog] traits
 * and unified [PassionTier] tracks so Creation, Dossier, PersonDetail, EventDialog, and Career
 * reuse one single mapping without duplicating string tables.
 */
object TraitUiHelper {

    /** Returns the string resource ID for a canonical trait name, or null if unknown. */
    @StringRes
    fun traitNameRes(traitId: String): Int? = when (traitId.trim().uppercase()) {
        "QUICK_LEARNER" -> R.string.trait_quick_learner_name
        "SMOOTH_TALKER" -> R.string.trait_smooth_talker_name
        "HUSTLER" -> R.string.trait_hustler_name
        "PEACEMAKER" -> R.string.trait_peacemaker_name
        "SHORT_FUSE" -> R.string.trait_short_fuse_name
        "LUCKY" -> R.string.trait_lucky_name
        "PERFECTIONIST" -> R.string.trait_perfectionist_name
        "WANDERER" -> R.string.trait_wanderer_name
        "FRUGAL" -> R.string.trait_frugal_name
        "NIGHT_OWL" -> R.string.trait_night_owl_name
        "HARDENED" -> R.string.trait_hardened_name
        "EMPATH" -> R.string.trait_empath_name
        "STUBBORN" -> R.string.trait_stubborn_name
        "DARING" -> R.string.trait_daring_name
        "BOOKWORM" -> R.string.trait_bookworm_name
        "CHARISMATIC" -> R.string.trait_charismatic_name
        "CYNIC" -> R.string.trait_cynic_name
        "RESILIENT" -> R.string.trait_resilient_name
        "IMPULSIVE" -> R.string.trait_impulsive_name
        "GREENTHUMB" -> R.string.trait_greenthumb_name
        "WORKAHOLIC" -> R.string.trait_workaholic_name
        "DAYDREAMER" -> R.string.trait_daydreamer_name
        "LOYAL" -> R.string.trait_loyal_name
        "AMBITIOUS" -> R.string.trait_ambitious_name
        "GENEROUS" -> R.string.trait_generous_name
        "PARANOID" -> R.string.trait_paranoid_name
        "STOIC" -> R.string.trait_stoic_name
        "CURIOUS" -> R.string.trait_curious_name
        "DRAMATIC" -> R.string.trait_dramatic_name
        "PRAGMATIC" -> R.string.trait_pragmatic_name
        else -> null
    }

    /** Returns the string resource ID describing a trait's bonus and trade-off, or null if unknown. */
    @StringRes
    fun traitDescRes(traitId: String): Int? = when (traitId.trim().uppercase()) {
        "QUICK_LEARNER" -> R.string.trait_quick_learner_desc
        "SMOOTH_TALKER" -> R.string.trait_smooth_talker_desc
        "HUSTLER" -> R.string.trait_hustler_desc
        "PEACEMAKER" -> R.string.trait_peacemaker_desc
        "SHORT_FUSE" -> R.string.trait_short_fuse_desc
        "LUCKY" -> R.string.trait_lucky_desc
        "PERFECTIONIST" -> R.string.trait_perfectionist_desc
        "WANDERER" -> R.string.trait_wanderer_desc
        "FRUGAL" -> R.string.trait_frugal_desc
        "NIGHT_OWL" -> R.string.trait_night_owl_desc
        "HARDENED" -> R.string.trait_hardened_desc
        "EMPATH" -> R.string.trait_empath_desc
        "STUBBORN" -> R.string.trait_stubborn_desc
        "DARING" -> R.string.trait_daring_desc
        "BOOKWORM" -> R.string.trait_bookworm_desc
        "CHARISMATIC" -> R.string.trait_charismatic_desc
        "CYNIC" -> R.string.trait_cynic_desc
        "RESILIENT" -> R.string.trait_resilient_desc
        "IMPULSIVE" -> R.string.trait_impulsive_desc
        "GREENTHUMB" -> R.string.trait_greenthumb_desc
        "WORKAHOLIC" -> R.string.trait_workaholic_desc
        "DAYDREAMER" -> R.string.trait_daydreamer_desc
        "LOYAL" -> R.string.trait_loyal_desc
        "AMBITIOUS" -> R.string.trait_ambitious_desc
        "GENEROUS" -> R.string.trait_generous_desc
        "PARANOID" -> R.string.trait_paranoid_desc
        "STOIC" -> R.string.trait_stoic_desc
        "CURIOUS" -> R.string.trait_curious_desc
        "DRAMATIC" -> R.string.trait_dramatic_desc
        "PRAGMATIC" -> R.string.trait_pragmatic_desc
        else -> null
    }

    /** Localized trait label for any canonical [traitId]. */
    @Composable
    fun traitDisplayName(traitId: String): String {
        val res = traitNameRes(traitId)
        return if (res != null) stringResource(res) else TraitCatalog.displayFallback(traitId)
    }

    /** Localized summary of a trait's mechanical bonus and trade-off. */
    @Composable
    fun traitDescription(traitId: String): String {
        val res = traitDescRes(traitId)
        return if (res != null) stringResource(res) else ""
    }

    /** Semantic [Tone] paired with an icon so color is never the sole carrier of meaning. */
    fun traitTone(traitId: String): Tone = when (traitId.trim().uppercase()) {
        "PEACEMAKER", "LUCKY", "EMPATH", "RESILIENT", "GREENTHUMB", "LOYAL", "GENEROUS" -> Tone.POSITIVE
        "QUICK_LEARNER", "PERFECTIONIST", "FRUGAL", "BOOKWORM", "STOIC", "CURIOUS", "PRAGMATIC" -> Tone.INFO
        "SMOOTH_TALKER", "HUSTLER", "CHARISMATIC", "AMBITIOUS", "DRAMATIC" -> Tone.WARM
        "SHORT_FUSE", "STUBBORN", "DARING", "IMPULSIVE", "WORKAHOLIC", "PARANOID" -> Tone.WARNING
        "HARDENED" -> Tone.DANGER
        else -> Tone.NEUTRAL
    }

    /** Vector glyph mapped to each trait for non-color visual distinction. */
    fun traitIcon(traitId: String): ImageVector = when (traitId.trim().uppercase()) {
        "QUICK_LEARNER" -> AppIcons.Smarts
        "SMOOTH_TALKER" -> AppIcons.Compliment
        "HUSTLER" -> AppIcons.SideHustle
        "PEACEMAKER" -> AppIcons.Peaceful
        "SHORT_FUSE" -> AppIcons.UnderworldHeat
        "LUCKY" -> AppIcons.Dice
        "PERFECTIONIST" -> AppIcons.Achievements
        "WANDERER" -> AppIcons.RelocationCompass
        "FRUGAL" -> AppIcons.BankVault
        "NIGHT_OWL" -> AppIcons.Mischief
        "HARDENED" -> AppIcons.PrisonBars
        "EMPATH" -> AppIcons.Relationship
        "STUBBORN" -> AppIcons.MilitaryShield
        "DARING" -> AppIcons.Rocket
        "BOOKWORM" -> AppIcons.Education
        "CHARISMATIC" -> AppIcons.SparkMatch
        "CYNIC" -> AppIcons.Argue
        "RESILIENT" -> AppIcons.Health
        "IMPULSIVE" -> AppIcons.Activity
        "GREENTHUMB" -> AppIcons.Longevity
        "WORKAHOLIC" -> AppIcons.Career
        "DAYDREAMER" -> AppIcons.Sunrise
        "LOYAL" -> AppIcons.Family
        "AMBITIOUS" -> AppIcons.Performance
        "GENEROUS" -> AppIcons.Philanthropy
        "PARANOID" -> AppIcons.Lock
        "STOIC" -> AppIcons.MindBody
        "CURIOUS" -> AppIcons.QuestionMark
        "DRAMATIC" -> AppIcons.Megaphone
        "PRAGMATIC" -> AppIcons.Condition
        else -> AppIcons.SkillCraft
    }

    /** Returns the localized track label for a [ChildhoodAptitude] / lifelong Passion track. */
    @StringRes
    fun passionTrackRes(track: ChildhoodAptitude): Int = when (track) {
        ChildhoodAptitude.NONE -> R.string.aptitude_none
        ChildhoodAptitude.ATHLETICS -> R.string.aptitude_athletics
        ChildhoodAptitude.ARTS_MUSIC -> R.string.aptitude_arts_music
        ChildhoodAptitude.TECH_TINKERING -> R.string.aptitude_tech_tinkering
        ChildhoodAptitude.ACADEMICS -> R.string.aptitude_academics
        ChildhoodAptitude.STREET_HUSTLE -> R.string.aptitude_street_hustle
    }

    /** Returns the localized [PassionTier] badge label. */
    @StringRes
    fun passionTierRes(tier: PassionTier): Int = when (tier) {
        PassionTier.UNEXPLORED -> R.string.passion_tier_unexplored
        PassionTier.SPARK -> R.string.passion_tier_spark
        PassionTier.HOBBY -> R.string.passion_tier_hobby
        PassionTier.DEDICATED -> R.string.passion_tier_dedicated
        PassionTier.VIRTUOSO -> R.string.passion_tier_virtuoso
        PassionTier.MASTER -> R.string.passion_tier_master
    }

    /** Semantic [Tone] for a [PassionTier] badge. */
    fun passionTierTone(tier: PassionTier): Tone = when (tier) {
        PassionTier.UNEXPLORED -> Tone.NEUTRAL
        PassionTier.SPARK, PassionTier.HOBBY -> Tone.INFO
        PassionTier.DEDICATED -> Tone.WARM
        PassionTier.VIRTUOSO, PassionTier.MASTER -> Tone.POSITIVE
    }
}
