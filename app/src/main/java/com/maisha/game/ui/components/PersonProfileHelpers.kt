package com.maisha.game.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.maisha.game.R
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.domain.InteractionType
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.Tone

@Immutable
data class PersonalityTagSpec(
    val label: String,
    val tone: Tone,
    val icon: ImageVector? = null
)

@Immutable
data class PersonTimelineEntry(
    val ageAtEvent: Int,
    val summary: String,
    val tone: Tone,
    val icon: ImageVector
)

@Immutable
data class DatingCompatibilitySpec(
    val headline: String,
    val tone: Tone,
    val scorePercent: Int = 65
)

/**
 * Pure UI mapping from [Person] traits/social bond to localized personality [TagChip] specs.
 * Reads existing fields only; no simulation mutations.
 */
@Composable
fun personalityTagSpecs(person: Person): List<PersonalityTagSpec> {
    val tags = ArrayList<PersonalityTagSpec>(3)
    val temperamentSpec = when {
        person.crazy >= 70 -> PersonalityTagSpec(
            label = stringResource(R.string.person_trait_volatile),
            tone = Tone.DANGER,
            icon = AppIcons.UnderworldHeat
        )
        person.crazy <= 30 -> PersonalityTagSpec(
            label = stringResource(R.string.person_trait_calm),
            tone = Tone.POSITIVE,
            icon = AppIcons.Peaceful
        )
        person.stats.smarts >= 75 -> PersonalityTagSpec(
            label = stringResource(R.string.person_trait_sharp),
            tone = Tone.INFO,
            icon = AppIcons.Smarts
        )
        person.stats.happiness >= 75 -> PersonalityTagSpec(
            label = stringResource(R.string.person_trait_sunny),
            tone = Tone.WARM,
            icon = AppIcons.Happiness
        )
        else -> PersonalityTagSpec(
            label = stringResource(R.string.person_trait_steady),
            tone = Tone.NEUTRAL,
            icon = AppIcons.Relationship
        )
    }
    tags.add(temperamentSpec)

    if (person.isAdopted) {
        tags.add(
            PersonalityTagSpec(
                label = stringResource(R.string.person_trait_adopted),
                tone = Tone.INFO,
                icon = AppIcons.Family
            )
        )
    }

    when (person.socialBond) {
        SocialBondType.RECURRING_RIVAL -> tags.add(
            PersonalityTagSpec(
                label = stringResource(R.string.badge_rival),
                tone = Tone.WARNING,
                icon = AppIcons.Argue
            )
        )
        SocialBondType.BENEFACTOR_MENTOR -> tags.add(
            PersonalityTagSpec(
                label = stringResource(R.string.badge_benefactor),
                tone = Tone.INFO,
                icon = AppIcons.Achievements
            )
        )
        SocialBondType.FAMILY_FEUD -> tags.add(
            PersonalityTagSpec(
                label = stringResource(R.string.badge_feud),
                tone = Tone.DANGER,
                icon = AppIcons.UnderworldHeat
            )
        )
        SocialBondType.FAMILY_ALLY -> tags.add(
            PersonalityTagSpec(
                label = stringResource(R.string.badge_ally),
                tone = Tone.POSITIVE,
                icon = AppIcons.Philanthropy
            )
        )
        SocialBondType.NONE -> Unit
    }
    return tags
}

/**
 * Returns the 3 most recent shared milestones (newest first) using existing [Person.milestones].
 */
fun recentSharedMilestones(person: Person, limit: Int = 3): List<RelationshipMilestone> =
    person.milestones
        .sortedByDescending { it.ageAtEvent }
        .take(limit)

/**
 * Resolves a concise one-line `"Last time: ..."` memory summary from [person]'s latest
 * interaction, [recentInteraction], or latest [RelationshipMilestone].
 */
@Composable
fun recentMemorySummaryLine(
    person: Person,
    recentInteraction: InteractionType?
): String {
    val actionPhrase = recentInteraction?.let { interactionMemoryPhrase(it) }
        ?: person.milestones.maxByOrNull { it.ageAtEvent }?.let { latest ->
            latest.interactionType?.let { raw ->
                runCatching { InteractionType.valueOf(raw) }.getOrNull()?.let { interactionMemoryPhrase(it) }
            } ?: milestoneMemorySnippet(latest)
        }
        ?: person.interactedTypesThisYear.lastOrNull()?.let { raw ->
            runCatching { InteractionType.valueOf(raw) }.getOrNull()?.let { interactionMemoryPhrase(it) }
        }

    return if (actionPhrase.isNullOrBlank()) {
        stringResource(R.string.person_last_time_none)
    } else {
        stringResource(R.string.person_last_time_fmt, actionPhrase)
    }
}

@Composable
private fun interactionMemoryPhrase(type: InteractionType): String = when (type) {
    InteractionType.COMPLIMENT -> stringResource(R.string.person_last_time_compliment)
    InteractionType.GIFT -> stringResource(R.string.person_last_time_gift)
    InteractionType.ARGUE, InteractionType.INSULT -> stringResource(R.string.person_last_time_argue)
    InteractionType.PRANK, InteractionType.SIBLING_COMPETE -> stringResource(R.string.person_last_time_prank)
    InteractionType.ASK_FOR_MONEY -> stringResource(R.string.person_last_time_money)
    InteractionType.SPEND_TIME -> stringResource(R.string.person_last_time_time)
    InteractionType.ASK_FOR_ADVICE, InteractionType.DISCUSS_LIFE_CHOICES -> stringResource(R.string.person_last_time_advice)
    InteractionType.TRAVEL_TOGETHER -> stringResource(R.string.person_last_time_travel)
    InteractionType.DATE_NIGHT, InteractionType.SET_UP_ON_DATE -> stringResource(R.string.person_last_time_date_night)
    InteractionType.FINANCIAL_SUPPORT -> stringResource(R.string.person_last_time_support)
    InteractionType.CELEBRATE_MILESTONE -> stringResource(R.string.person_last_time_celebrate)
    InteractionType.HELP_WITH_HOMEWORK -> stringResource(R.string.person_last_time_homework)
    InteractionType.PAY_ALLOWANCE -> stringResource(R.string.person_last_time_allowance)
    InteractionType.DISCIPLINE -> stringResource(R.string.person_last_time_discipline)
    InteractionType.MAKE_PEACE -> stringResource(R.string.person_last_time_peace)
    InteractionType.SIBLING_TEAM_UP, InteractionType.SIBLING_BORROW_ITEM -> stringResource(R.string.person_last_time_sibling_team)
}

@Composable
private fun milestoneMemorySnippet(milestone: RelationshipMilestone): String {
    val kind = milestone.kind?.let { runCatching { MilestoneKind.valueOf(it) }.getOrNull() }
    return when (kind) {
        MilestoneKind.STARTED_DATING -> stringResource(R.string.person_last_time_date_night)
        MilestoneKind.MARRIED -> stringResource(R.string.person_last_time_celebrate)
        MilestoneKind.QUALITY_TIME -> stringResource(R.string.person_last_time_time)
        MilestoneKind.BIG_ARGUMENT -> stringResource(R.string.person_last_time_argue)
        MilestoneKind.THOUGHTFUL_GIFT -> stringResource(R.string.person_last_time_gift)
        MilestoneKind.INSULTED -> stringResource(R.string.person_last_time_argue)
        MilestoneKind.TRAVELED_TOGETHER -> stringResource(R.string.person_last_time_travel)
        MilestoneKind.SET_UP_ON_DATE -> stringResource(R.string.person_last_time_date_night)
        MilestoneKind.LEGACY_CONTINUED -> stringResource(R.string.person_last_time_celebrate)
        MilestoneKind.GRUDGE -> stringResource(R.string.person_last_time_argue)
        MilestoneKind.CAREER_MILESTONE, MilestoneKind.VENTURE_LAUNCHED -> milestoneDescription(milestone)
        null -> milestone.description.ifBlank { milestoneDescription(milestone) }
    }
}

/**
 * Derives a compact chronological per-person timeline (e.g. `"Met at 14, first date at 19"`)
 * purely from existing [Person] fields and [playerAge].
 */
@Composable
fun buildPersonTimelineChapters(
    person: Person,
    playerAge: Int
): Pair<String, List<PersonTimelineEntry>> {
    val chapters = mutableListOf<PersonTimelineEntry>()
    val firstMilestoneAge = person.milestones.minOfOrNull { it.ageAtEvent }
    val estimatedMetAge = when (person.relation) {
        RelationType.MOTHER, RelationType.FATHER -> 0
        RelationType.SIBLING -> (playerAge - person.age).coerceAtLeast(0)
        RelationType.CHILD -> (playerAge - person.age).coerceAtLeast(0)
        RelationType.GRANDCHILD -> (playerAge - person.age).coerceAtLeast(0)
        RelationType.SPOUSE -> listOfNotNull(firstMilestoneAge, person.dateOfPartnership).minOrNull() ?: (playerAge - 1).coerceAtLeast(0)
        else -> firstMilestoneAge ?: person.dateOfPartnership ?: (playerAge - 1).coerceAtLeast(0)
    }

    if (person.relation == RelationType.MOTHER ||
        person.relation == RelationType.FATHER ||
        (person.relation == RelationType.SIBLING && estimatedMetAge <= 2)
    ) {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = estimatedMetAge,
                summary = stringResource(R.string.person_timeline_born_same_year),
                tone = Tone.INFO,
                icon = AppIcons.Family
            )
        )
    } else {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = estimatedMetAge,
                summary = stringResource(R.string.person_timeline_met_age_fmt, estimatedMetAge),
                tone = Tone.INFO,
                icon = AppIcons.Relationship
            )
        )
    }

    val datingAge = person.milestones
        .firstOrNull { it.kind == MilestoneKind.STARTED_DATING.name }
        ?.ageAtEvent
        ?: person.dateOfPartnership?.takeIf { person.relation == RelationType.SPOUSE }
    if (datingAge != null && (person.relation == RelationType.SPOUSE || person.dateOfPartnership != null)) {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = datingAge,
                summary = stringResource(R.string.person_timeline_first_date_fmt, datingAge),
                tone = Tone.BRAND,
                icon = AppIcons.SetUpDate
            )
        )
    }

    val marriedAge = person.milestones
        .firstOrNull { it.kind == MilestoneKind.MARRIED.name }
        ?.ageAtEvent
    if (marriedAge != null) {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = marriedAge,
                summary = stringResource(R.string.person_timeline_married_fmt, marriedAge),
                tone = Tone.WARM,
                icon = AppIcons.HeirCrown
            )
        )
    } else if (person.isMarried) {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = playerAge,
                summary = stringResource(R.string.stage_married),
                tone = Tone.WARM,
                icon = AppIcons.HeirCrown
            )
        )
    } else if (person.stage == RelationshipStage.EXCLUSIVE && person.relation == RelationType.SPOUSE) {
        chapters.add(
            PersonTimelineEntry(
                ageAtEvent = playerAge,
                summary = stringResource(R.string.person_timeline_exclusive),
                tone = Tone.POSITIVE,
                icon = AppIcons.Relationship
            )
        )
    }

    person.milestones
        .filter {
            it.kind != MilestoneKind.STARTED_DATING.name &&
                it.kind != MilestoneKind.MARRIED.name
        }
        .sortedBy { it.ageAtEvent }
        .takeLast(2)
        .forEach { beat ->
            chapters.add(
                PersonTimelineEntry(
                    ageAtEvent = beat.ageAtEvent,
                    summary = stringResource(
                        R.string.person_timeline_milestone_fmt,
                        milestoneDescription(beat),
                        beat.ageAtEvent
                    ),
                    tone = if (beat.kind == MilestoneKind.BIG_ARGUMENT.name ||
                        beat.kind == MilestoneKind.INSULTED.name ||
                        beat.kind == MilestoneKind.GRUDGE.name
                    ) Tone.DANGER else Tone.POSITIVE,
                    icon = AppIcons.Timeline
                )
            )
        }

    val deduped = chapters
        .distinctBy { it.summary.lowercase() }
        .sortedBy { it.ageAtEvent }

    val headline = deduped
        .take(3)
        .joinToString(separator = ", ") { it.summary }
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    return headline to deduped
}

/**
 * Pure read-only compatibility hint for dating prospects in [DatingMatchSheet].
 */
@Composable
fun datingCompatibilityHint(
    prospect: Person,
    playerSmarts: Int = 55,
    playerLooks: Int = 55
): DatingCompatibilitySpec {
    val smartGap = kotlin.math.abs(prospect.stats.smarts - playerSmarts)
    val looksAvg = (prospect.stats.looks + playerLooks) / 2
    val rawScore = (
        (prospect.relationshipLevel * 0.45f) +
            ((100 - smartGap) * 0.25f) +
            (looksAvg * 0.2f) +
            ((100 - prospect.crazy) * 0.1f)
        ).toInt().coerceIn(22, 99)
    return when {
        prospect.relationshipLevel >= 65 && prospect.crazy <= 45 ->
            DatingCompatibilitySpec(stringResource(R.string.dating_compat_great), Tone.POSITIVE, rawScore.coerceAtLeast(78))
        prospect.crazy >= 70 && (prospect.relationshipLevel >= 55 || looksAvg >= 65) ->
            DatingCompatibilitySpec(stringResource(R.string.dating_compat_fiery), Tone.WARM, rawScore.coerceAtLeast(70))
        prospect.crazy <= 35 && smartGap <= 25 ->
            DatingCompatibilitySpec(stringResource(R.string.dating_compat_steady), Tone.INFO, rawScore.coerceAtLeast(66))
        prospect.crazy >= 70 ->
            DatingCompatibilitySpec(stringResource(R.string.dating_compat_wild), Tone.DANGER, rawScore.coerceAtMost(58))
        else ->
            DatingCompatibilitySpec(stringResource(R.string.dating_compat_cautious), Tone.NEUTRAL, rawScore)
    }
}

/**
 * Semantic [Tone] corresponding to a [Person.relation] for borders, badges, and rings.
 */
fun relationSemanticTone(relation: RelationType): Tone = when (relation) {
    RelationType.MOTHER, RelationType.FATHER -> Tone.INFO
    RelationType.SIBLING -> Tone.BRAND
    RelationType.SPOUSE -> Tone.WARM
    RelationType.CHILD, RelationType.GRANDCHILD -> Tone.POSITIVE
    RelationType.FRIEND -> Tone.INFO
    RelationType.BEST_FRIEND -> Tone.WARM
    RelationType.ENEMY -> Tone.DANGER
}
