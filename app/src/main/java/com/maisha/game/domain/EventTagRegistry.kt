package com.maisha.game.domain

import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.SchoolClique
import com.maisha.game.data.model.SkillType

/**
 * Canonical registry of valid [com.maisha.game.data.model.LifeEvent.tags] values and known
 * Schema 2.0 `trait:` identifiers. Used by [EventConditionEngine] and `EventContentLintTest`.
 */
object EventTagRegistry {

    /** Canonical base/category/lifecycle tags permitted on authored events. */
    val BASE_TAGS: Set<String> = setOf(
        "general",
        "milestone",
        "education",
        "school",
        "teen",
        "study_effort",
        "career",
        "job",
        "work_effort",
        "gig",
        "politics",
        "finance",
        "relationship",
        "family",
        "health",
        "crime",
        "prison",
        "social_media",
        "holiday",
        "positive",
        "negative",
        "one_time",
        "scheduled_only"
    )

    /** Engine-reserved system tags excluded from random annual picks unless explicitly triggered. */
    val SYSTEM_RESERVED_TAGS: Set<String> = setOf(
        "exam_system",
        "career_system",
        "relocation_system",
        "politics_system"
    )

    /** Content comfort & safe-messaging tags audited by [ContentSafetyCatalog]. */
    val COMFORT_TAGS: Set<String> = ContentSafetyCatalog.allComfortTags +
        ContentSafetyCatalog.TAG_SELF_HARM_SUPPORT

    /** Static gate tags evaluated by `EventRepository`. */
    val STATIC_GATE_TAGS: Set<String> = setOf(
        "requires_job",
        "requires_military",
        "requires_office",
        "requires_rental",
        "requires_portfolio",
        "requires_business",
        "requires_vehicle",
        "requires_social_media",
        "requires_spouse",
        "requires_married",
        "requires_single",
        "requires_parent",
        "requires_child",
        "requires_child_toddler",
        "requires_child_primary",
        "requires_child_teen",
        "requires_child_school_age",
        "requires_friend",
        "requires_best_friend",
        "requires_enemy",
        "requires_pet",
        "requires_mixed_heritage",
        "requires_mixed_heritage_child",
        "requires_relocation",
        "requires_expat",
        "requires_non_citizen",
        "requires_incarcerated",
        "requires_employer_startup",
        "requires_employer_bureaucracy",
        "requires_employer_family",
        "requires_employer_multinational",
        "requires_management",
        "requires_senior_level",
        "requires_exec_level",
        "requires_unemployed",
        "requires_late_career"
    )

    /**
     * Canonical character trait identifiers supported in Schema 2.0 `trait:<ID>` conditions
     * and the Traits system.
     */
    val KNOWN_TRAIT_IDS: Set<String> = setOf(
        "QUICK_LEARNER",
        "SMOOTH_TALKER",
        "HUSTLER",
        "PEACEMAKER",
        "SHORT_FUSE",
        "LUCKY",
        "PERFECTIONIST",
        "WANDERER",
        "FRUGAL",
        "NIGHT_OWL",
        "HARDENED",
        "EMPATH",
        "STUBBORN",
        "DARING",
        "BOOKWORM",
        "CHARISMATIC",
        "CYNIC",
        "RESILIENT",
        "IMPULSIVE",
        "GREENTHUMB",
        "WORKAHOLIC",
        "DAYDREAMER",
        "LOYAL",
        "AMBITIOUS",
        "GENEROUS",
        "PARANOID",
        "STOIC",
        "CURIOUS",
        "DRAMATIC",
        "PRAGMATIC"
    )

    private val VALID_APTITUDE_SLUGS: Set<String> = ChildhoodAptitude.entries.map { it.name.lowercase() }.toSet()
    private val VALID_CLIQUE_SLUGS: Set<String> = SchoolClique.entries.map { it.name.lowercase() }.toSet()
    private val IDENTIFIER_REGEX = Regex("^[A-Za-z0-9_.-]+$")

    /** Returns `true` if [tag] is a known static tag or well-formed parameterized tag. */
    fun isKnownTag(tag: String): Boolean {
        val raw = tag.trim()
        if (raw.isEmpty()) return false
        val lower = raw.lowercase()
        if (lower in BASE_TAGS || lower in COMFORT_TAGS || lower in STATIC_GATE_TAGS || lower in SYSTEM_RESERVED_TAGS) {
            return true
        }
        return when {
            lower.startsWith("requires_event_") ->
                raw.removePrefix("requires_event_").matches(IDENTIFIER_REGEX)
            lower.startsWith("conflicts_with_event_") ->
                raw.removePrefix("conflicts_with_event_").matches(IDENTIFIER_REGEX)
            lower.startsWith("requires_flag_") ->
                raw.removePrefix("requires_flag_").matches(IDENTIFIER_REGEX)
            lower.startsWith("requires_skill_") ->
                SkillEngine.parseSkillRequirementTag(raw) != null &&
                    SkillType.entries.any { lower.startsWith("requires_skill_${it.name.lowercase()}_") }
            lower.startsWith("requires_aptitude_") ->
                lower.removePrefix("requires_aptitude_") in VALID_APTITUDE_SLUGS
            lower.startsWith("requires_passion_") ->
                lower.removePrefix("requires_passion_") in VALID_APTITUDE_SLUGS
            lower.startsWith("requires_clique_") ->
                lower.removePrefix("requires_clique_") in VALID_CLIQUE_SLUGS
            lower.startsWith("requires_industry_") ->
                raw.removePrefix("requires_industry_").matches(IDENTIFIER_REGEX)
            lower.startsWith("requires_career_path_") ->
                raw.removePrefix("requires_career_path_").matches(IDENTIFIER_REGEX)
            lower.startsWith("add_trait_") ->
                raw.removePrefix("add_trait_").uppercase() in KNOWN_TRAIT_IDS
            lower.startsWith("remove_trait_") ->
                raw.removePrefix("remove_trait_").uppercase() in KNOWN_TRAIT_IDS
            else -> false
        }
    }
}
