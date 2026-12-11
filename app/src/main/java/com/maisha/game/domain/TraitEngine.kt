package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.GraduationHonors
import kotlin.math.roundToInt

/**
 * Metadata and mechanical balance profile for one personality/life [TraitDefinition].
 *
 * Every trait pairs at least one constructive bonus with at least one meaningful flaw
 * so character builds create genuine trade-offs without locking any progression gate.
 */
data class TraitDefinition(
    val id: String,
    val nameKey: String,
    val descKey: String,
    val studyGpaDelta: Float = 0f,
    val studySmartsDelta: Int = 0,
    val hireChanceDelta: Float = 0f,
    val promotionOddsDelta: Float = 0f,
    val relationshipDecayDelta: Int = 0,
    val crimeSuccessDelta: Float = 0f,
    val mortalityRiskDelta: Float = 0f,
    val livingExpenseDelta: Float = 0f,
    val startingEligible: Boolean = true
) {
    init {
        val hasPositive = studyGpaDelta > 0f ||
            studySmartsDelta > 0 ||
            hireChanceDelta > 0f ||
            promotionOddsDelta > 0f ||
            relationshipDecayDelta < 0 ||
            crimeSuccessDelta > 0f ||
            mortalityRiskDelta < 0f ||
            livingExpenseDelta < 0f
        val hasFlaw = studyGpaDelta < 0f ||
            studySmartsDelta < 0 ||
            hireChanceDelta < 0f ||
            promotionOddsDelta < 0f ||
            relationshipDecayDelta > 0 ||
            crimeSuccessDelta < 0f ||
            mortalityRiskDelta > 0f ||
            livingExpenseDelta > 0f
        require(hasPositive && hasFlaw) {
            "Trait $id must combine a real bonus and a real flaw."
        }
    }
}

/**
 * Aggregated single-pass modifiers for a character's distinct active traits.
 *
 * Each domain engine reads its corresponding field at most once per calculation to prevent
 * accidental double-counting across nested helper calls.
 */
data class TraitModifiers(
    val studyGpaDelta: Float = 0f,
    val studySmartsDelta: Int = 0,
    val hireChanceDelta: Float = 0f,
    val promotionOddsDelta: Float = 0f,
    val relationshipDecayDelta: Int = 0,
    val crimeSuccessDelta: Float = 0f,
    val mortalityRiskMultiplier: Float = 1f,
    val livingExpenseMultiplier: Float = 1f
)

/** Catalog of all 30 canonical character traits aligned 1:1 with [EventTagRegistry.KNOWN_TRAIT_IDS]. */
object TraitCatalog {

    val ALL: List<TraitDefinition> = listOf(
        TraitDefinition(
            id = "QUICK_LEARNER",
            nameKey = "trait_quick_learner_name",
            descKey = "trait_quick_learner_desc",
            studyGpaDelta = 0.06f,
            studySmartsDelta = 1,
            hireChanceDelta = -0.04f
        ),
        TraitDefinition(
            id = "SMOOTH_TALKER",
            nameKey = "trait_smooth_talker_name",
            descKey = "trait_smooth_talker_desc",
            hireChanceDelta = 0.08f,
            relationshipDecayDelta = -1,
            crimeSuccessDelta = -0.05f
        ),
        TraitDefinition(
            id = "HUSTLER",
            nameKey = "trait_hustler_name",
            descKey = "trait_hustler_desc",
            crimeSuccessDelta = 0.07f,
            promotionOddsDelta = 0.03f,
            hireChanceDelta = -0.05f
        ),
        TraitDefinition(
            id = "PEACEMAKER",
            nameKey = "trait_peacemaker_name",
            descKey = "trait_peacemaker_desc",
            relationshipDecayDelta = -2,
            crimeSuccessDelta = -0.07f
        ),
        TraitDefinition(
            id = "SHORT_FUSE",
            nameKey = "trait_short_fuse_name",
            descKey = "trait_short_fuse_desc",
            crimeSuccessDelta = 0.04f,
            relationshipDecayDelta = 2,
            hireChanceDelta = -0.06f
        ),
        TraitDefinition(
            id = "LUCKY",
            nameKey = "trait_lucky_name",
            descKey = "trait_lucky_desc",
            mortalityRiskDelta = -0.15f,
            hireChanceDelta = 0.04f,
            studyGpaDelta = -0.04f
        ),
        TraitDefinition(
            id = "PERFECTIONIST",
            nameKey = "trait_perfectionist_name",
            descKey = "trait_perfectionist_desc",
            studyGpaDelta = 0.08f,
            promotionOddsDelta = 0.05f,
            livingExpenseDelta = 0.10f
        ),
        TraitDefinition(
            id = "WANDERER",
            nameKey = "trait_wanderer_name",
            descKey = "trait_wanderer_desc",
            livingExpenseDelta = -0.10f,
            hireChanceDelta = 0.03f,
            relationshipDecayDelta = 1
        ),
        TraitDefinition(
            id = "FRUGAL",
            nameKey = "trait_frugal_name",
            descKey = "trait_frugal_desc",
            livingExpenseDelta = -0.15f,
            relationshipDecayDelta = 1
        ),
        TraitDefinition(
            id = "NIGHT_OWL",
            nameKey = "trait_night_owl_name",
            descKey = "trait_night_owl_desc",
            crimeSuccessDelta = 0.06f,
            studyGpaDelta = 0.05f,
            hireChanceDelta = -0.04f
        ),
        TraitDefinition(
            id = "HARDENED",
            nameKey = "trait_hardened_name",
            descKey = "trait_hardened_desc",
            crimeSuccessDelta = 0.08f,
            mortalityRiskDelta = -0.10f,
            relationshipDecayDelta = 2,
            hireChanceDelta = -0.08f,
            startingEligible = false
        ),
        TraitDefinition(
            id = "EMPATH",
            nameKey = "trait_empath_name",
            descKey = "trait_empath_desc",
            relationshipDecayDelta = -2,
            hireChanceDelta = 0.04f,
            crimeSuccessDelta = -0.05f,
            livingExpenseDelta = 0.05f
        ),
        TraitDefinition(
            id = "STUBBORN",
            nameKey = "trait_stubborn_name",
            descKey = "trait_stubborn_desc",
            mortalityRiskDelta = -0.08f,
            promotionOddsDelta = -0.05f,
            relationshipDecayDelta = 1
        ),
        TraitDefinition(
            id = "DARING",
            nameKey = "trait_daring_name",
            descKey = "trait_daring_desc",
            crimeSuccessDelta = 0.06f,
            promotionOddsDelta = 0.04f,
            mortalityRiskDelta = 0.12f
        ),
        TraitDefinition(
            id = "BOOKWORM",
            nameKey = "trait_bookworm_name",
            descKey = "trait_bookworm_desc",
            studyGpaDelta = 0.10f,
            studySmartsDelta = 1,
            relationshipDecayDelta = 1,
            crimeSuccessDelta = -0.04f
        ),
        TraitDefinition(
            id = "CHARISMATIC",
            nameKey = "trait_charismatic_name",
            descKey = "trait_charismatic_desc",
            hireChanceDelta = 0.09f,
            relationshipDecayDelta = -1,
            livingExpenseDelta = 0.08f
        ),
        TraitDefinition(
            id = "CYNIC",
            nameKey = "trait_cynic_name",
            descKey = "trait_cynic_desc",
            crimeSuccessDelta = 0.04f,
            relationshipDecayDelta = 2,
            promotionOddsDelta = -0.03f
        ),
        TraitDefinition(
            id = "RESILIENT",
            nameKey = "trait_resilient_name",
            descKey = "trait_resilient_desc",
            mortalityRiskDelta = -0.14f,
            studyGpaDelta = -0.03f
        ),
        TraitDefinition(
            id = "IMPULSIVE",
            nameKey = "trait_impulsive_name",
            descKey = "trait_impulsive_desc",
            crimeSuccessDelta = 0.05f,
            livingExpenseDelta = 0.12f,
            mortalityRiskDelta = 0.08f
        ),
        TraitDefinition(
            id = "GREENTHUMB",
            nameKey = "trait_greenthumb_name",
            descKey = "trait_greenthumb_desc",
            mortalityRiskDelta = -0.10f,
            livingExpenseDelta = -0.05f,
            hireChanceDelta = -0.04f
        ),
        TraitDefinition(
            id = "WORKAHOLIC",
            nameKey = "trait_workaholic_name",
            descKey = "trait_workaholic_desc",
            promotionOddsDelta = 0.07f,
            hireChanceDelta = 0.05f,
            relationshipDecayDelta = 2,
            mortalityRiskDelta = 0.08f
        ),
        TraitDefinition(
            id = "DAYDREAMER",
            nameKey = "trait_daydreamer_name",
            descKey = "trait_daydreamer_desc",
            studyGpaDelta = 0.04f,
            livingExpenseDelta = -0.05f,
            hireChanceDelta = -0.05f
        ),
        TraitDefinition(
            id = "LOYAL",
            nameKey = "trait_loyal_name",
            descKey = "trait_loyal_desc",
            relationshipDecayDelta = -2,
            promotionOddsDelta = 0.04f,
            crimeSuccessDelta = -0.04f
        ),
        TraitDefinition(
            id = "AMBITIOUS",
            nameKey = "trait_ambitious_name",
            descKey = "trait_ambitious_desc",
            hireChanceDelta = 0.06f,
            promotionOddsDelta = 0.06f,
            relationshipDecayDelta = 1,
            livingExpenseDelta = 0.07f
        ),
        TraitDefinition(
            id = "GENEROUS",
            nameKey = "trait_generous_name",
            descKey = "trait_generous_desc",
            relationshipDecayDelta = -2,
            livingExpenseDelta = 0.12f
        ),
        TraitDefinition(
            id = "PARANOID",
            nameKey = "trait_paranoid_name",
            descKey = "trait_paranoid_desc",
            crimeSuccessDelta = 0.05f,
            mortalityRiskDelta = -0.06f,
            relationshipDecayDelta = 2,
            hireChanceDelta = -0.05f
        ),
        TraitDefinition(
            id = "STOIC",
            nameKey = "trait_stoic_name",
            descKey = "trait_stoic_desc",
            mortalityRiskDelta = -0.10f,
            studyGpaDelta = 0.03f,
            relationshipDecayDelta = 1
        ),
        TraitDefinition(
            id = "CURIOUS",
            nameKey = "trait_curious_name",
            descKey = "trait_curious_desc",
            studyGpaDelta = 0.06f,
            studySmartsDelta = 1,
            livingExpenseDelta = 0.06f,
            mortalityRiskDelta = 0.04f
        ),
        TraitDefinition(
            id = "DRAMATIC",
            nameKey = "trait_dramatic_name",
            descKey = "trait_dramatic_desc",
            hireChanceDelta = 0.04f,
            relationshipDecayDelta = 2,
            livingExpenseDelta = 0.08f
        ),
        TraitDefinition(
            id = "PRAGMATIC",
            nameKey = "trait_pragmatic_name",
            descKey = "trait_pragmatic_desc",
            hireChanceDelta = 0.05f,
            livingExpenseDelta = -0.08f,
            crimeSuccessDelta = -0.03f,
            relationshipDecayDelta = 1
        )
    )

    val BY_ID: Map<String, TraitDefinition> = ALL.associateBy { it.id }

    val STARTING_IDS: List<String> = ALL.filter { it.startingEligible }.map { it.id }

    fun find(id: String): TraitDefinition? = BY_ID[id.trim().uppercase()]

    fun displayFallback(id: String): String =
        id.trim()
            .lowercase()
            .split('_')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}

/**
 * Pure-Kotlin trait assignment, inheritance, lifecycle evolution, and modifier engine.
 */
object TraitEngine {

    const val STARTING_TRAIT_COUNT = 2
    const val MAX_ACTIVE_TRAITS = 4

    /** Rolls [count] distinct starting traits using [rng]. */
    fun rollStartingTraits(
        rng: GameRandom,
        excluded: Set<String> = emptySet(),
        count: Int = STARTING_TRAIT_COUNT
    ): List<String> {
        val pool = TraitCatalog.STARTING_IDS.filterNot { it in excluded }
            .ifEmpty { TraitCatalog.STARTING_IDS }
        return pool.shuffledWith(rng).take(count)
    }

    /** Assigns 1–2 personality traits for generated NPCs via [rng]. */
    fun rollNpcTraits(rng: GameRandom, count: Int = STARTING_TRAIT_COUNT): List<String> =
        TraitCatalog.STARTING_IDS.shuffledWith(rng).take(count.coerceIn(1, 2))

    /**
     * Inherits up to one parent trait onto an heir and fills remaining slots up to
     * [STARTING_TRAIT_COUNT] with fresh rolled traits via [rng].
     */
    fun inheritHeirTraits(
        parentTraits: List<String>,
        rng: GameRandom,
        heirExistingTraits: List<String> = emptyList()
    ): List<String> {
        val validParent = parentTraits.mapNotNull { TraitCatalog.find(it)?.id }.distinct()
        val inherited = validParent.pickRandomOrNull(rng)
        val seedList = buildList {
            if (inherited != null) add(inherited)
            heirExistingTraits.mapNotNull { TraitCatalog.find(it)?.id }.forEach { id ->
                if (id !in this && size < STARTING_TRAIT_COUNT) add(id)
            }
        }
        val needed = (STARTING_TRAIT_COUNT - seedList.size).coerceAtLeast(0)
        if (needed == 0) return seedList
        val extra = rollStartingTraits(rng, excluded = seedList.toSet(), count = needed)
        return (seedList + extra).distinct()
    }

    /** Computes combined modifiers once across all distinct recognized traits in [traitIds]. */
    fun modifiersFor(traitIds: List<String>): TraitModifiers {
        if (traitIds.isEmpty()) return TraitModifiers()
        var studyGpa = 0f
        var studySmarts = 0
        var hireDelta = 0f
        var promoDelta = 0f
        var decayDelta = 0
        var crimeDelta = 0f
        var mortalityDelta = 0f
        var expenseDelta = 0f

        traitIds.mapNotNull { TraitCatalog.find(it) }
            .distinctBy { it.id }
            .forEach { def ->
                studyGpa += def.studyGpaDelta
                studySmarts += def.studySmartsDelta
                hireDelta += def.hireChanceDelta
                promoDelta += def.promotionOddsDelta
                decayDelta += def.relationshipDecayDelta
                crimeDelta += def.crimeSuccessDelta
                mortalityDelta += def.mortalityRiskDelta
                expenseDelta += def.livingExpenseDelta
            }

        // Clamp combined modifiers so no trait pairing ever soft-locks a progression gate.
        return TraitModifiers(
            studyGpaDelta = studyGpa.coerceIn(-0.08f, 0.25f),
            studySmartsDelta = studySmarts.coerceIn(-1, 3),
            hireChanceDelta = hireDelta.coerceIn(-0.18f, 0.22f),
            promotionOddsDelta = promoDelta.coerceIn(-0.12f, 0.20f),
            relationshipDecayDelta = decayDelta.coerceIn(-4, 4),
            crimeSuccessDelta = crimeDelta.coerceIn(-0.14f, 0.20f),
            mortalityRiskMultiplier = (1f + mortalityDelta).coerceIn(0.75f, 1.35f),
            livingExpenseMultiplier = (1f + expenseDelta).coerceIn(0.72f, 1.38f)
        )
    }

    fun modifiersFor(character: Character): TraitModifiers = modifiersFor(character.traits)

    /** Grants [traitId] when valid and not already held, logging a concise life chronicle entry. */
    fun grantTrait(
        character: Character,
        traitId: String,
        reasonLog: String? = null
    ): Character {
        val def = TraitCatalog.find(traitId) ?: return character
        if (character.hasTrait(def.id)) return character
        val nextTraits = if (character.traits.size >= MAX_ACTIVE_TRAITS) {
            character.traits.drop(1) + def.id
        } else {
            character.traits + def.id
        }
        val label = TraitCatalog.displayFallback(def.id)
        val line = reasonLog ?: "You developed a defining trait: $label."
        return character.copy(
            traits = nextTraits,
            eventLog = EventLogCap.prepend(character.eventLog, line)
        )
    }

    /** Removes [traitId] if held, returning an unchanged copy otherwise. */
    fun loseTrait(
        character: Character,
        traitId: String,
        reasonLog: String? = null
    ): Character {
        val def = TraitCatalog.find(traitId) ?: return character
        if (!character.hasTrait(def.id)) return character
        val nextTraits = character.traits.filterNot { it.equals(def.id, ignoreCase = true) }
        val label = TraitCatalog.displayFallback(def.id)
        val line = reasonLog ?: "Your years reshaped you — you are no longer $label."
        return character.copy(
            traits = nextTraits,
            eventLog = EventLogCap.prepend(character.eventLog, line)
        )
    }

    /**
     * Checks lifecycle milestones once per age-up (e.g. surviving release from prison
     * grants `HARDENED`; surviving severe illness or reaching elder resilience can grant `RESILIENT`;
     * top university honors can cultivate `PERFECTIONIST`).
     */
    fun applyLifecycleEvolution(
        beforeYear: Character,
        afterYear: Character,
        rng: GameRandom
    ): Character {
        if (!afterYear.alive) return afterYear
        var current = afterYear

        // Surviving prison release adds HARDENED
        val releasedFromPrison = beforeYear.criminalRecord.currentlyIncarcerated &&
            !afterYear.criminalRecord.currentlyIncarcerated
        if (releasedFromPrison && !current.hasTrait("HARDENED")) {
            current = grantTrait(
                current,
                "HARDENED",
                "Years behind bars left you Hardened by experience."
            )
            // Surviving prison can also shed naive Daydreamer outlook
            if (current.hasTrait("DAYDREAMER") && rng.nextFloat() < 0.50f) {
                current = loseTrait(
                    current,
                    "DAYDREAMER",
                    "Hard reality stripped away your Daydreamer illusions."
                )
            }
        }

        // Recovering/surviving critical health brush can leave the survivor Resilient
        val survivedCriticalHealth = beforeYear.stats.health in 1..15 &&
            afterYear.stats.health >= 40 &&
            !current.hasTrait("RESILIENT") &&
            rng.nextFloat() < 0.45f
        if (survivedCriticalHealth && current.traits.size < MAX_ACTIVE_TRAITS) {
            current = grantTrait(
                current,
                "RESILIENT",
                "Coming back from the brink made you truly Resilient."
            )
        }

        // Graduating Summa Cum Laude or First Class Honours with room can sharpen Perfectionist
        val topHonorsJustEarned = beforeYear.education.graduationHonors == GraduationHonors.NONE &&
            (afterYear.education.graduationHonors == GraduationHonors.SUMMA_CUM_LAUDE ||
                afterYear.education.graduationHonors == GraduationHonors.FIRST_CLASS)
        if (topHonorsJustEarned &&
            !current.hasTrait("PERFECTIONIST") &&
            current.traits.size < MAX_ACTIVE_TRAITS &&
            rng.nextFloat() < 0.50f
        ) {
            current = grantTrait(
                current,
                "PERFECTIONIST",
                "Relentless honors study forged you into a Perfectionist."
            )
        }

        return current
    }

    /** Formats a UI bonus/flaw hint count (used for pure-Kotlin validation tests). */
    fun summarizeBalance(def: TraitDefinition): Pair<Int, Int> {
        val positives = listOf(
            def.studyGpaDelta > 0f,
            def.studySmartsDelta > 0,
            def.hireChanceDelta > 0f,
            def.promotionOddsDelta > 0f,
            def.relationshipDecayDelta < 0,
            def.crimeSuccessDelta > 0f,
            def.mortalityRiskDelta < 0f,
            def.livingExpenseDelta < 0f
        ).count { it }
        val flaws = listOf(
            def.studyGpaDelta < 0f,
            def.studySmartsDelta < 0,
            def.hireChanceDelta < 0f,
            def.promotionOddsDelta < 0f,
            def.relationshipDecayDelta > 0,
            def.crimeSuccessDelta < 0f,
            def.mortalityRiskDelta > 0f,
            def.livingExpenseDelta > 0f
        ).count { it }
        return positives to flaws
    }

    fun calculateEffectivePromotionPercent(baseOddsPercent: Int, traits: List<String>): Int {
        if (baseOddsPercent <= 0) return 0
        val deltaPts = (modifiersFor(traits).promotionOddsDelta * 100f).roundToInt()
        return (baseOddsPercent + deltaPts).coerceIn(1, 100)
    }
}
