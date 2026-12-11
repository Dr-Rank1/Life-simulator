package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.CommunityStandingTier
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SchoolClique
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.util.clampStat
import kotlinx.serialization.Serializable

@Serializable
enum class HighlightCategory {
    MARRIAGE,
    CHILD,
    CAREER,
    CRIME,
    BIG_MONEY,
    MILESTONE
}

@Serializable
data class LifeHighlight(
    val id: String,
    val age: Int,
    val category: HighlightCategory,
    val score: Int,
    val titleKey: String,
    val detailArg: String = "",
    val secondaryArg: String = "",
    val amount: Int = 0
)

@Serializable
data class MilestonePin(
    val age: Int,
    val milestoneId: String
)

@Serializable
data class LifeCurvePoint(
    val age: Int,
    val health: Int,
    val happiness: Int,
    val netWorth: Int,
    val smarts: Int
)

@Serializable
enum class ScenarioPreset(
    val titleKey: String,
    val descKey: String
) {
    CLASSIC_BALANCED("scenario_classic_title", "scenario_classic_desc"),
    ORPHAN_FROM_SCRATCH("scenario_orphan_title", "scenario_orphan_desc"),
    POLITICAL_DYNASTY("scenario_dynasty_title", "scenario_dynasty_desc"),
    HARDCORE_ECONOMY("scenario_hardcore_title", "scenario_hardcore_desc"),
    UNDERWORLD_HUSTLE("scenario_underworld_title", "scenario_underworld_desc")
}

@Serializable
enum class StartingStatArchetype(
    val titleKey: String,
    val descriptionKey: String,
    val health: Int,
    val happiness: Int,
    val smarts: Int,
    val looks: Int
) {
    BALANCED(
        titleKey = "archetype_preset_balanced",
        descriptionKey = "archetype_preset_balanced_desc",
        health = 75,
        happiness = 75,
        smarts = 75,
        looks = 75
    ),
    PRODIGY(
        titleKey = "archetype_preset_prodigy",
        descriptionKey = "archetype_preset_prodigy_desc",
        health = 70,
        happiness = 70,
        smarts = 95,
        looks = 65
    ),
    ATHLETE(
        titleKey = "archetype_preset_athlete",
        descriptionKey = "archetype_preset_athlete_desc",
        health = 95,
        happiness = 80,
        smarts = 60,
        looks = 80
    ),
    CHARMER(
        titleKey = "archetype_preset_charmer",
        descriptionKey = "archetype_preset_charmer_desc",
        health = 70,
        happiness = 85,
        smarts = 65,
        looks = 95
    ),
    HUSTLER(
        titleKey = "archetype_preset_hustler",
        descriptionKey = "archetype_preset_hustler_desc",
        health = 75,
        happiness = 75,
        smarts = 85,
        looks = 80
    );

    fun buildInitialStats(): Stats = Stats(
        health = health,
        happiness = happiness,
        smarts = smarts,
        looks = looks,
        money = 0,
        karma = 50
    )
}

@Serializable
enum class LifeRibbon(
    val titleKey: String,
    val descriptionKey: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long
) {
    LOADED("ribbon_loaded", "ribbon_loaded_desc", 0xFFF59E0B, 0xFFD97706),
    ACADEMIC("ribbon_academic", "ribbon_academic_desc", 0xFF6366F1, 0xFF4F46E5),
    CUNNING("ribbon_cunning", "ribbon_cunning_desc", 0xFF8B5CF6, 0xFF7C3AED),
    FAMILY_ANCHOR("ribbon_family", "ribbon_family_desc", 0xFFEC4899, 0xFFDB2777),
    FAME_ICON("ribbon_fame", "ribbon_fame_desc", 0xFFE11D48, 0xFFBE123C),
    SAINT("ribbon_saint", "ribbon_saint_desc", 0xFF10B981, 0xFF059669),
    SCANDALOUS("ribbon_scandalous", "ribbon_scandalous_desc", 0xFFEF4444, 0xFFDC2626),
    WORKAHOLIC("ribbon_workaholic", "ribbon_workaholic_desc", 0xFF0EA5E9, 0xFF0284C7),
    MEDIOCRE("ribbon_mediocre", "ribbon_mediocre_desc", 0xFF64748B, 0xFF475569)
}

/**
 * Ribbon-lite life label shown on the memorial screen — derived from how the character lived.
 */
object LifeArchetypeEngine {

    fun evaluateRibbon(character: Character, netWorth: Int): LifeRibbon {
        val livingChildren = character.family.count { it.relation == RelationType.CHILD && it.alive }
        val timesArrested = character.criminalRecord.timesArrested

        return when {
            netWorth >= 2_000_000 -> LifeRibbon.LOADED
            character.career.fame >= 60 || character.socialMedia.followers >= 100_000 -> LifeRibbon.FAME_ICON
            character.criminalRecord.notoriety >= 50 || (character.criminalRecord.hasRecord && character.stats.money >= 500_000) -> LifeRibbon.CUNNING
            timesArrested >= 3 || character.criminalRecord.currentlyIncarcerated -> LifeRibbon.SCANDALOUS
            character.stats.karma >= 80 && timesArrested == 0 && character.stats.happiness >= 60 -> LifeRibbon.SAINT
            character.education.stage == SchoolStage.GRADUATED && character.stats.smarts >= 80 -> LifeRibbon.ACADEMIC
            livingChildren >= 3 && character.stats.happiness >= 65 -> LifeRibbon.FAMILY_ANCHOR
            character.career.yearsAtCurrentJob >= 20 || character.career.promotionsEarned >= 3 -> LifeRibbon.WORKAHOLIC
            else -> LifeRibbon.MEDIOCRE
        }
    }

    fun resolveTitleKey(character: Character, netWorth: Int): String {
        val scores = mutableMapOf<String, Int>()

        fun bump(key: String, amount: Int) {
            scores[key] = (scores[key] ?: 0) + amount
        }

        when (character.education.stage) {
            SchoolStage.GRADUATED -> bump("archetype_scholar", 40)
            SchoolStage.UNIVERSITY -> bump("archetype_scholar", 25)
            else -> if (character.education.gpa >= 3.5f) bump("archetype_scholar", 15)
        }

        if (netWorth >= 2_000_000) bump("archetype_builder", 35)
        else if (netWorth >= 500_000) bump("archetype_builder", 20)

        if (character.politics.currentOffice != null) bump("archetype_public_servant", 45)
        if (character.businesses.isNotEmpty()) bump("archetype_builder", 15)

        if (character.isLivingAbroad() || character.ancestryHistory.size >= 2) {
            bump("archetype_globetrotter", 20)
        }

        val livingChildren = character.family.count { it.relation == RelationType.CHILD && it.alive }
        if (livingChildren >= 2 || character.generationNumber >= 2) {
            bump("archetype_patriarch", 25)
        }

        when (character.career.careerTrack) {
            CareerTrack.ENTERTAINMENT -> bump("archetype_artist", 30 + character.career.trackLevel * 10)
            CareerTrack.PRO_SPORTS -> bump("archetype_athlete", 30 + character.career.trackLevel * 10)
            CareerTrack.MEDICAL -> bump("archetype_healer", 35 + character.career.trackLevel * 10)
            CareerTrack.LEGAL -> bump("archetype_counsel", 35 + character.career.trackLevel * 10)
            CareerTrack.SOFTWARE -> bump("archetype_scholar", 30 + character.career.trackLevel * 10)
            CareerTrack.CORPORATE -> bump("archetype_tycoon", 30 + character.career.trackLevel * 10)
            CareerTrack.NONE -> Unit
        }

        if (character.criminalRecord.recordExpunged) bump("archetype_reformed", 25)

        if (character.socialMedia.followers >= 50_000) bump("archetype_artist", 20)
        if (character.criminalRecord.timesArrested >= 2) bump("archetype_reformed", 15)
        if (character.stats.karma >= 75) bump("archetype_model_citizen", 25)

        val top = scores.maxByOrNull { it.value }
        return top?.key ?: when {
            character.age >= 70 -> "archetype_elder"
            character.stats.karma >= 60 -> "archetype_model_citizen"
            else -> "archetype_everyday"
        }
    }

    /**
     * Resolves a dynamic era/chapter title representing the character's dominant life trajectory.
     */
    fun resolveChapterKey(character: Character, netWorth: Int = 0): String {
        val age = character.age
        return when {
            // Era 1: Infancy (0–2)
            age <= 2 -> when {
                character.stats.health < 40 -> "chapter_fragile_beginnings"
                character.stats.happiness >= 70 -> "chapter_sunlit_nursery"
                else -> "chapter_first_steps"
            }
            // Era 2: Early Childhood (3–5)
            age <= 5 -> when {
                character.stats.smarts >= 70 -> "chapter_little_wonder"
                character.stats.happiness >= 70 -> "chapter_carefree_days"
                else -> "chapter_curious_explorer"
            }
            // Era 3: Primary School & Aptitudes (6–10)
            age <= 10 -> when (character.education.childhoodAptitude) {
                ChildhoodAptitude.ATHLETICS -> "chapter_playground_champion"
                ChildhoodAptitude.ARTS_MUSIC -> "chapter_budding_artist"
                ChildhoodAptitude.TECH_TINKERING -> "chapter_young_tinkerer"
                ChildhoodAptitude.ACADEMICS -> "chapter_classroom_prodigy"
                ChildhoodAptitude.STREET_HUSTLE -> "chapter_streetwise_kid"
                ChildhoodAptitude.NONE -> if (character.stats.smarts >= 70) "chapter_classroom_prodigy" else "chapter_schoolyard_days"
            }
            // Era 4: Middle School & Cliques (11–14)
            age <= 14 -> when {
                character.criminalRecord.heatLevel >= 25 || character.criminalRecord.timesArrested > 0 -> "chapter_troubled_youth"
                character.education.schoolClique == SchoolClique.REBELS -> "chapter_reckless_rebel"
                character.education.schoolClique == SchoolClique.JOCKS -> "chapter_varsity_aspirant"
                character.education.schoolClique == SchoolClique.NERDS -> "chapter_academic_focus"
                character.education.schoolClique == SchoolClique.POPULARS -> "chapter_social_star"
                character.education.schoolClique == SchoolClique.OUTCASTS -> "chapter_lone_wolf"
                else -> "chapter_crossing_thresholds"
            }
            // Era 5: High School & Identity (15–18)
            age <= 18 -> when {
                character.criminalRecord.currentlyIncarcerated -> "chapter_juvenile_outlaw"
                character.career.careerTrack == CareerTrack.PRO_SPORTS || character.career.careerTrack == CareerTrack.ENTERTAINMENT -> "chapter_rising_contender"
                character.education.gpa >= 3.6f -> "chapter_honor_roll_bound"
                character.stats.money >= 3_000 -> "chapter_teenage_breadwinner"
                character.criminalRecord.hasRecord -> "chapter_troubled_youth"
                else -> "chapter_crossroads_of_youth"
            }
            // Era 6: Young Adulthood (19–25)
            age <= 25 -> when {
                character.criminalRecord.currentlyIncarcerated -> "chapter_behind_bars"
                character.doubleLife.activeSecret != null -> "chapter_covert_double_life"
                character.education.stage == SchoolStage.UNIVERSITY -> "chapter_campus_grind"
                character.businesses.isNotEmpty() -> "chapter_bootstrap_hustle"
                character.career.currentJob != null -> "chapter_climbing_the_ladder"
                character.career.careerTrack != CareerTrack.NONE -> "chapter_chasing_the_dream"
                else -> "chapter_charting_the_path"
            }
            // Era 7: Prime Career & Family (26–45)
            age <= 45 -> when {
                character.criminalRecord.currentlyIncarcerated -> "chapter_serving_time"
                character.politics.currentOffice != null -> "chapter_hall_of_power"
                character.doubleLife.activeSecret != null -> "chapter_master_of_disguise"
                character.criminalRecord.notoriety >= 40 -> "chapter_underworld_syndicate"
                netWorth >= 1_000_000 -> "chapter_wealth_and_influence"
                character.businesses.isNotEmpty() -> "chapter_venture_builder"
                character.socialEcosystem.currentStandingTier == CommunityStandingTier.PILLAR_OF_SOCIETY -> "chapter_pillar_of_society"
                character.family.count { it.relation == RelationType.CHILD && it.alive } >= 2 -> "chapter_family_anchor"
                character.career.currentJob != null && character.career.performance >= 70f -> "chapter_corporate_commander"
                else -> "chapter_the_working_years"
            }
            // Era 8: Mature Adulthood & Midlife (46–65)
            age <= 65 -> when {
                character.criminalRecord.currentlyIncarcerated -> "chapter_hardened_convict"
                character.politics.currentOffice != null -> "chapter_statesperson"
                netWorth >= 2_000_000 -> "chapter_empire_builder"
                character.stats.karma >= 75 && character.socialEcosystem.familyHeritage == FamilyHeritageTag.HONORED_PHILANTHROPISTS -> "chapter_honored_patron"
                character.criminalRecord.recordExpunged -> "chapter_repentant_soul"
                character.family.count { it.relation == RelationType.CHILD && it.alive } >= 2 -> {
                    if (character.gender == Gender.FEMALE) "chapter_beloved_matriarch" else "chapter_beloved_patriarch"
                }
                character.career.currentJob != null -> "chapter_seasoned_veteran"
                else -> "chapter_autumn_wisdom"
            }
            // Era 9: Senior & Golden Twilight (66+)
            else -> when {
                character.criminalRecord.currentlyIncarcerated -> "chapter_end_of_the_line"
                character.socialEcosystem.familyHeritage == FamilyHeritageTag.HONORED_PHILANTHROPISTS || character.stats.karma >= 80 -> "chapter_venerable_philanthropist"
                netWorth >= 1_500_000 -> "chapter_dynasty_elder"
                character.socialEcosystem.currentStandingTier == CommunityStandingTier.NOTORIOUS_PARIAH || character.criminalRecord.notoriety >= 50 -> "chapter_unforgiven_outlaw"
                character.family.any { it.relation == RelationType.CHILD } -> "chapter_honored_grandparent"
                character.career.currentJob == null -> "chapter_quiet_retirement"
                else -> "chapter_the_golden_twilight"
            }
        }
    }

    /**
     * Resolves an evocative narrative epitaph honoring how the character lived and affected others.
     */
    fun resolveEpitaphKey(character: Character, netWorth: Int = 0): String {
        val livingChildren = character.family.count { it.relation == RelationType.CHILD && it.alive }
        val timesArrested = character.criminalRecord.timesArrested

        return when {
            character.stats.karma >= 75 && timesArrested == 0 && character.stats.happiness >= 50 -> {
                "epitaph_saintly_benefactor"
            }
            netWorth >= 1_000_000 -> {
                "epitaph_tycoon_builder"
            }
            character.politics.currentOffice != null -> {
                "epitaph_public_champion"
            }
            character.doubleLife.activeSecret != null || character.criminalRecord.notoriety >= 45 || (character.criminalRecord.hasRecord && character.stats.money >= 300_000) -> {
                "epitaph_shadow_operator"
            }
            timesArrested >= 3 || character.criminalRecord.currentlyIncarcerated || character.socialEcosystem.currentStandingTier == CommunityStandingTier.NOTORIOUS_PARIAH -> {
                "epitaph_unforgiven_pariah"
            }
            livingChildren >= 2 && character.stats.happiness >= 55 -> {
                "epitaph_family_pillar"
            }
            character.education.stage == SchoolStage.GRADUATED && character.stats.smarts >= 80 -> {
                "epitaph_scholar_polymath"
            }
            character.family.none { it.relation == RelationType.SPOUSE || it.relation == RelationType.CHILD } && (character.isLivingAbroad() || character.ancestryHistory.isNotEmpty()) -> {
                "epitaph_solitary_wanderer"
            }
            else -> {
                "epitaph_everyday_endurance"
            }
        }
    }

    /**
     * Resolves a multi-generational legacy stamp summarizing the character's lasting family footprint.
     */
    fun resolveLegacyStampKey(character: Character, netWorth: Int = 0): String {
        val hasChildren = character.family.any { it.relation == RelationType.CHILD }
        return when {
            netWorth >= 500_000 && hasChildren -> "stamp_dynasty_founder"
            character.politics.currentOffice != null || character.socialEcosystem.currentStandingTier == CommunityStandingTier.PILLAR_OF_SOCIETY -> "stamp_civic_luminary"
            hasChildren && character.stats.karma >= 65 -> "stamp_honored_ancestor"
            character.criminalRecord.notoriety >= 40 || character.doubleLife.activeSecret != null -> "stamp_renegade_legend"
            character.isLivingAbroad() && !hasChildren -> "stamp_solitary_pioneer"
            character.generationNumber >= 2 -> "stamp_steadfast_torchbearer"
            else -> "stamp_humble_origin"
        }
    }

    /**
     * Resolves standout life milestones / highlights for the commemorative monument.
     */
    fun resolveMonumentHighlights(character: Character, netWorth: Int = 0): List<String> = buildList {
        if (netWorth >= 1_000_000) {
            add("monument_highlight_wealth_millionaire")
        } else if (netWorth >= 250_000) {
            add("monument_highlight_wealth_prosperous")
        }
        if (character.education.stage == SchoolStage.GRADUATED) {
            add("monument_highlight_graduated")
        }
        if (character.career.careerTrack != CareerTrack.NONE && character.career.trackLevel >= 3) {
            add("monument_highlight_career_pinnacle")
        } else if (character.career.promotionsEarned >= 2) {
            add("monument_highlight_career_promotions")
        }
        val childCount = character.family.count { it.relation == RelationType.CHILD }
        if (childCount >= 3) {
            add("monument_highlight_family_large")
        } else if (childCount >= 1) {
            add("monument_highlight_family_parent")
        }
        if (character.politics.currentOffice != null) {
            add("monument_highlight_public_servant")
        }
        if (character.stats.karma >= 80 && character.criminalRecord.timesArrested == 0) {
            add("monument_highlight_virtuous")
        }
    }

    /**
     * Applies a selected [ScenarioPreset] challenge modifier to a newly born [Character].
     */
    fun applyScenarioPreset(preset: ScenarioPreset, character: Character): Character = when (preset) {
        ScenarioPreset.CLASSIC_BALANCED -> character
        ScenarioPreset.ORPHAN_FROM_SCRATCH -> character.copy(
            family = emptyList(),
            stats = character.stats.copy(
                smarts = clampStat(character.stats.smarts + 6),
                happiness = clampStat(character.stats.happiness - 6),
                money = EconomyScaler.scaleAmount(5_000, character.countryCode)
            ),
            eventLog = character.eventLog + "Scenario active: Orphan From Scratch — build your destiny without a safety net."
        )
        ScenarioPreset.POLITICAL_DYNASTY -> character.copy(
            socialEcosystem = character.socialEcosystem.copy(
                familyHeritage = FamilyHeritageTag.PROSPEROUS_DYNASTY,
                communityStandingScore = 72
            ),
            finance = character.finance.copy(
                juniorTrustBalance = EconomyScaler.scaleAmount(45_000, character.countryCode)
            ),
            eventLog = character.eventLog + "Scenario active: Political Dynasty — born into high public expectations."
        )
        ScenarioPreset.HARDCORE_ECONOMY -> character.copy(
            economicState = EconomicState(
                climate = EconomicClimate.RECESSION,
                marketModifier = 0.88f
            ),
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness - 8)
            ),
            eventLog = character.eventLog + "Scenario active: Hardcore Economy — tough recession cycles test every shilling."
        )
        ScenarioPreset.UNDERWORLD_HUSTLE -> character.copy(
            stats = character.stats.copy(
                karma = 32,
                smarts = clampStat(character.stats.smarts + 6),
                money = EconomyScaler.scaleAmount(8_000, character.countryCode)
            ),
            eventLog = character.eventLog + "Scenario active: Underworld Hustle — risky shortcuts await around every corner."
        )
    }

    /**
     * Parses [Character.eventLog] chronological-or-reversed entries grouped under `"── Age N ──"`
     * headings into chronological `(age, entry)` pairs, filtering internal death markers.
     */
    fun parseAgedEventLogEntries(
        eventLog: List<String>,
        fallbackAge: Int
    ): List<Pair<Int, String>> {
        if (eventLog.isEmpty()) return emptyList()
        var currentAge = fallbackAge.coerceAtLeast(0)
        val parsed = mutableListOf<Pair<Int, String>>()
        for (raw in eventLog) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("::DEATH:")) continue
            if (trimmed.startsWith("── Age ") ||
                (trimmed.startsWith("Age ") && trimmed.length <= 10 && trimmed.any { it.isDigit() })
            ) {
                currentAge = trimmed.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(0) ?: currentAge
            } else {
                parsed.add(currentAge to trimmed)
            }
        }
        return parsed.sortedBy { it.first }
    }

    /**
     * Builds an ordered trajectory of [LifeCurvePoint]s over the character's lifespan from
     * persisted [Character.yearSnapshots], falling back gracefully for short or fixture-only lives.
     */
    fun buildLifeCurve(
        character: Character,
        currentNetWorth: Int = character.stats.money
    ): List<LifeCurvePoint> {
        val maxAge = character.age.coerceAtLeast(0)
        val fromSnapshots = character.yearSnapshots
            .sortedBy { it.age }
            .associateBy { it.age.coerceIn(0, maxAge) }
            .toMutableMap()

        if (fromSnapshots.isEmpty()) {
            if (maxAge == 0) {
                return listOf(
                    LifeCurvePoint(
                        age = 0,
                        health = character.stats.health,
                        happiness = character.stats.happiness,
                        netWorth = currentNetWorth,
                        smarts = character.stats.smarts
                    )
                )
            }
            val startHealth = ((character.stats.health + 80) / 2).coerceIn(55, 95)
            val startHappiness = ((character.stats.happiness + 78) / 2).coerceIn(50, 95)
            val stepCount = maxAge.coerceAtMost(6).coerceAtLeast(2)
            return (0..stepCount).map { idx ->
                val fraction = idx.toFloat() / stepCount.toFloat()
                val age = kotlin.math.round(fraction * maxAge).toInt().coerceIn(0, maxAge)
                LifeCurvePoint(
                    age = age,
                    health = kotlin.math.round(
                        startHealth + (character.stats.health - startHealth) * fraction
                    ).toInt().coerceIn(0, 100),
                    happiness = kotlin.math.round(
                        startHappiness + (character.stats.happiness - startHappiness) * fraction
                    ).toInt().coerceIn(0, 100),
                    netWorth = if (idx == stepCount) currentNetWorth else kotlin.math.round(currentNetWorth * fraction * fraction).toInt(),
                    smarts = character.stats.smarts
                )
            }.distinctBy { it.age }
        }

        if (maxAge !in fromSnapshots) {
            fromSnapshots[maxAge] = com.maisha.game.data.model.YearSnapshot(
                age = maxAge,
                netWorth = currentNetWorth,
                cash = character.stats.money,
                health = character.stats.health,
                happiness = character.stats.happiness,
                smarts = character.stats.smarts
            )
        }
        return fromSnapshots.values
            .sortedBy { it.age }
            .map { snap ->
                LifeCurvePoint(
                    age = snap.age,
                    health = snap.health.coerceIn(0, 100),
                    happiness = snap.happiness.coerceIn(0, 100),
                    netWorth = snap.netWorth,
                    smarts = snap.smarts.coerceIn(0, 100)
                )
            }
    }

    /**
     * Resolves chronological [MilestonePin] markers along the character's timeline from
     * [Character.unlockedMilestoneIds], family ages, snapshots, and journal logs.
     */
    fun extractMilestonePins(character: Character): List<MilestonePin> {
        if (character.unlockedMilestoneIds.isEmpty()) return emptyList()
        val maxAge = character.age.coerceAtLeast(0)
        val agedLogs = parseAgedEventLogEntries(character.eventLog, maxAge)
        fun findLogAge(vararg keywords: String): Int? =
            agedLogs.firstOrNull { (_, text) ->
                val lower = text.lowercase()
                keywords.any { it in lower }
            }?.first

        val wealthThreshold = EconomyScaler.scaleAmount(5_000_000, character.countryCode)
        val pins = mutableListOf<MilestonePin>()
        val seen = HashSet<String>()

        for (id in character.unlockedMilestoneIds) {
            if (!seen.add(id)) continue
            val inferredAge = when (id) {
                MilestoneEngine.ID_AGE_18 -> 18
                MilestoneEngine.ID_AGE_50 -> 50
                MilestoneEngine.ID_AGE_75 -> 75
                MilestoneEngine.ID_AGE_100 -> 100
                MilestoneEngine.ID_MARRIAGE -> {
                    val spouse = character.family.firstOrNull {
                        it.relation == RelationType.SPOUSE ||
                            it.milestones.any { m -> m.kind == MilestoneKind.MARRIED.name }
                    }
                    spouse?.milestones?.firstOrNull { it.kind == MilestoneKind.MARRIED.name }?.ageAtEvent
                        ?: spouse?.dateOfPartnership
                        ?: findLogAge("married", "wedding")
                        ?: (maxAge / 2).coerceIn(18.coerceAtMost(maxAge), maxAge)
                }
                MilestoneEngine.ID_FIRST_CHILD -> {
                    val oldestChild = character.family
                        .filter { it.relation == RelationType.CHILD }
                        .maxByOrNull { it.age }
                    if (oldestChild != null) {
                        (character.age - oldestChild.age).coerceIn(0, maxAge)
                    } else {
                        findLogAge("welcomed", "baby", "child", "adopted")
                            ?: (maxAge / 2).coerceIn(18.coerceAtMost(maxAge), maxAge)
                    }
                }
                MilestoneEngine.ID_FIRST_JOB ->
                    findLogAge("hired", "first job", "career", "started working")
                        ?: 18.coerceAtMost(maxAge)
                MilestoneEngine.ID_DRIVING ->
                    findLogAge("driving license", "driving test")
                        ?: 18.coerceAtMost(maxAge)
                MilestoneEngine.ID_GRADUATED ->
                    findLogAge("graduated", "graduation", "degree")
                        ?: 22.coerceAtMost(maxAge)
                MilestoneEngine.ID_FIRST_HOME ->
                    findLogAge("bought a home", "house", "apartment", "villa", "estate", "cottage")
                        ?: (maxAge / 2).coerceIn(22.coerceAtMost(maxAge), maxAge)
                MilestoneEngine.ID_FIRST_BUSINESS ->
                    findLogAge("business", "startup", "founded", "venture")
                        ?: (maxAge / 2).coerceIn(24.coerceAtMost(maxAge), maxAge)
                MilestoneEngine.ID_ELECTED ->
                    findLogAge("elected", "mayor", "governor", "president", "campaign")
                        ?: (maxAge / 2).coerceIn(28.coerceAtMost(maxAge), maxAge)
                MilestoneEngine.ID_VERIFIED ->
                    findLogAge("verified", "followers", "viral")
                        ?: (maxAge / 2).coerceIn(18.coerceAtMost(maxAge), maxAge)
                MilestoneEngine.ID_WEALTHY ->
                    character.yearSnapshots
                        .sortedBy { it.age }
                        .firstOrNull { it.netWorth >= wealthThreshold }?.age
                        ?: findLogAge("million", "wealth", "fortune")
                        ?: maxAge
                else -> findLogAge(id.replace('_', ' ')) ?: maxAge
            }.coerceIn(0, maxAge)

            pins.add(MilestonePin(age = inferredAge, milestoneId = id))
        }
        return pins.sortedWith(compareBy<MilestonePin> { it.age }.thenBy { it.milestoneId })
    }

    /**
     * Scores notable moments across marriages, children, careers, crimes, big money, and early
     * milestones, returning up to [maxCount] heavyweight highlights ordered chronologically.
     *
     * Picks top-scoring highlights with category diversity first so diverse lives showcase each
     * pillar (marriage, family, work, mischief, fortune), then fills remaining slots by score,
     * falling back gracefully for short infant/child lives.
     */
    fun scoreLifeHighlights(
        character: Character,
        netWorth: Int = character.stats.money,
        maxCount: Int = 5
    ): List<LifeHighlight> {
        if (maxCount <= 0) return emptyList()
        val maxAge = character.age.coerceAtLeast(0)
        val agedLogs = parseAgedEventLogEntries(character.eventLog, maxAge)
        val country = character.countryCode
        val candidates = mutableListOf<LifeHighlight>()

        fun findLogAge(vararg keywords: String): Int? =
            agedLogs.firstOrNull { (_, text) ->
                val lower = text.lowercase()
                keywords.any { it in lower }
            }?.first

        // 1. MARRIAGE
        val spouses = character.family.filter {
            it.relation == RelationType.SPOUSE ||
                it.stage == RelationshipStage.MARRIED ||
                it.isMarried ||
                it.milestones.any { m -> m.kind == MilestoneKind.MARRIED.name }
        }
        spouses.forEachIndexed { idx, spouse ->
            val weddingAge = (
                spouse.milestones.firstOrNull { it.kind == MilestoneKind.MARRIED.name }?.ageAtEvent
                    ?: spouse.dateOfPartnership
                    ?: findLogAge("married", "wedding", spouse.name.lowercase())
                    ?: (maxAge - 1).coerceAtLeast(18.coerceAtMost(maxAge))
                ).coerceIn(0, maxAge)
            val baseScore = if (idx == 0) 90 else 74
            candidates.add(
                LifeHighlight(
                    id = "marriage_${spouse.id}",
                    age = weddingAge,
                    category = HighlightCategory.MARRIAGE,
                    score = (baseScore + (spouse.relationshipLevel / 20)).coerceAtMost(98),
                    titleKey = "highlight_title_married",
                    detailArg = spouse.name
                )
            )
        }
        if (spouses.isEmpty() && MilestoneEngine.ID_MARRIAGE in character.unlockedMilestoneIds) {
            val inferredWeddingAge = (findLogAge("married", "wedding") ?: (maxAge / 2))
                .coerceIn(0, maxAge)
            candidates.add(
                LifeHighlight(
                    id = "marriage_milestone",
                    age = inferredWeddingAge,
                    category = HighlightCategory.MARRIAGE,
                    score = 86,
                    titleKey = "highlight_title_married_milestone"
                )
            )
        }

        // 2. CHILD
        val children = character.family
            .filter { it.relation == RelationType.CHILD }
            .sortedByDescending { it.age }
        val firstChild = children.firstOrNull()
        if (firstChild != null) {
            val firstBirthAge = (character.age - firstChild.age).coerceIn(0, maxAge)
            candidates.add(
                LifeHighlight(
                    id = "child_first_${firstChild.id}",
                    age = firstBirthAge,
                    category = HighlightCategory.CHILD,
                    score = if (firstChild.isAdopted) 88 else 91,
                    titleKey = "highlight_title_child_born",
                    detailArg = firstChild.name
                )
            )
            if (children.size >= 3) {
                val youngest = children.last()
                candidates.add(
                    LifeHighlight(
                        id = "child_dynasty_${children.size}",
                        age = (character.age - youngest.age).coerceIn(0, maxAge),
                        category = HighlightCategory.CHILD,
                        score = 84 + children.size.coerceAtMost(6),
                        titleKey = "highlight_title_dynasty_parent",
                        amount = children.size
                    )
                )
            }
        } else if (MilestoneEngine.ID_FIRST_CHILD in character.unlockedMilestoneIds) {
            candidates.add(
                LifeHighlight(
                    id = "child_milestone",
                    age = (findLogAge("child", "baby", "parent") ?: (maxAge / 2)).coerceIn(0, maxAge),
                    category = HighlightCategory.CHILD,
                    score = 84,
                    titleKey = "highlight_title_became_parent"
                )
            )
        }

        // 3. CAREER / PUBLIC OFFICE / BUSINESS
        character.politics.currentOffice?.let { office ->
            val electedAge = (findLogAge("elected", office.name.lowercase(), "campaign") ?: (maxAge - 4))
                .coerceIn(0, maxAge)
            val officeBoost = when (office.name) {
                "PRESIDENT" -> 96
                "GOVERNOR" -> 92
                else -> 88
            }
            candidates.add(
                LifeHighlight(
                    id = "career_politics_${office.name}",
                    age = electedAge,
                    category = HighlightCategory.CAREER,
                    score = officeBoost,
                    titleKey = "highlight_title_elected_office",
                    detailArg = office.name
                )
            )
        }
        val topJob = character.career.currentJob
        val bestHistoricalTitle = character.career.jobHistory.lastOrNull()
        if (topJob != null) {
            val jobStartAge = (maxAge - character.career.yearsAtCurrentJob).coerceIn(16.coerceAtMost(maxAge), maxAge)
            candidates.add(
                LifeHighlight(
                    id = "career_job_${topJob.id}",
                    age = findLogAge(topJob.title.lowercase(), "promoted", "hired") ?: jobStartAge,
                    category = HighlightCategory.CAREER,
                    score = (74 + topJob.level * 4 + character.career.promotionsEarned.coerceAtMost(4)).coerceAtMost(95),
                    titleKey = "highlight_title_career_peak",
                    detailArg = topJob.title,
                    secondaryArg = topJob.level.toString(),
                    amount = topJob.baseSalary
                )
            )
        } else if (bestHistoricalTitle != null) {
            candidates.add(
                LifeHighlight(
                    id = "career_former_${bestHistoricalTitle.hashCode()}",
                    age = (findLogAge(bestHistoricalTitle.lowercase(), "hired", "promoted") ?: (maxAge - 8))
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.CAREER,
                    score = (72 + character.career.promotionsEarned * 3).coerceAtMost(88),
                    titleKey = "highlight_title_former_career",
                    detailArg = bestHistoricalTitle
                )
            )
        }
        val bestBusiness = character.businesses.maxByOrNull { it.valuation }
        if (bestBusiness != null) {
            candidates.add(
                LifeHighlight(
                    id = "career_business_${bestBusiness.id}",
                    age = (findLogAge(bestBusiness.name.lowercase(), "business", "founded") ?: (maxAge / 2))
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.CAREER,
                    score = 83,
                    titleKey = "highlight_title_business_owner",
                    detailArg = bestBusiness.name,
                    amount = bestBusiness.valuation
                )
            )
        }
        if (character.education.stage == SchoolStage.GRADUATED) {
            candidates.add(
                LifeHighlight(
                    id = "career_graduated",
                    age = (findLogAge("graduated", "graduation") ?: 22.coerceAtMost(maxAge)).coerceIn(0, maxAge),
                    category = HighlightCategory.CAREER,
                    score = 70,
                    titleKey = "highlight_title_graduated"
                )
            )
        }

        // 4. CRIME & DOUBLE LIFE
        val cr = character.criminalRecord
        if (cr.timesArrested > 0 || cr.hasRecord) {
            val arrestAge = (cr.lastArrestAge ?: findLogAge("arrest", "jailed", "prison", "convict") ?: maxAge)
                .coerceIn(0, maxAge)
            candidates.add(
                LifeHighlight(
                    id = "crime_arrest_${cr.timesArrested}",
                    age = arrestAge,
                    category = HighlightCategory.CRIME,
                    score = (72 + cr.timesArrested * 5 + if (cr.totalSentenceYears >= 5) 6 else 0).coerceAtMost(95),
                    titleKey = "highlight_title_crime_arrested",
                    amount = cr.timesArrested.coerceAtLeast(1)
                )
            )
        }
        if (cr.escapeAttemptsCount > 0) {
            candidates.add(
                LifeHighlight(
                    id = "crime_escape_${cr.escapeAttemptsCount}",
                    age = (findLogAge("escaped", "escape", "prison break") ?: cr.lastArrestAge ?: maxAge)
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.CRIME,
                    score = 85,
                    titleKey = "highlight_title_crime_escape",
                    amount = cr.escapeAttemptsCount
                )
            )
        }
        val activeCodename = character.doubleLife.activeSecret?.codename
            ?: character.doubleLife.exposedHistory.lastOrNull()?.codename
        if (activeCodename != null || cr.notoriety >= 30) {
            candidates.add(
                LifeHighlight(
                    id = "crime_notoriety",
                    age = (findLogAge("secret", "codename", "heist", "syndicate", "notoriety") ?: maxAge)
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.CRIME,
                    score = (76 + cr.notoriety / 8).coerceAtMost(92),
                    titleKey = if (activeCodename != null) "highlight_title_double_life" else "highlight_title_underworld",
                    detailArg = activeCodename ?: "",
                    amount = cr.notoriety
                )
            )
        }

        // 5. BIG MONEY & ASSETS
        val highWealthBenchmark = EconomyScaler.scaleAmount(1_000_000, country)
        val mediumWealthBenchmark = EconomyScaler.scaleAmount(250_000, country)
        val peakSnapshot = character.yearSnapshots.maxByOrNull { it.netWorth }
        val peakWealth = maxOf(netWorth, peakSnapshot?.netWorth ?: 0)
        val peakWealthAge = if ((peakSnapshot?.netWorth ?: Int.MIN_VALUE) > netWorth) {
            peakSnapshot?.age ?: maxAge
        } else {
            maxAge
        }.coerceIn(0, maxAge)

        if (peakWealth >= highWealthBenchmark) {
            candidates.add(
                LifeHighlight(
                    id = "money_fortune_high",
                    age = peakWealthAge,
                    category = HighlightCategory.BIG_MONEY,
                    score = 94,
                    titleKey = "highlight_title_fortune_millionaire",
                    amount = peakWealth
                )
            )
        } else if (peakWealth >= mediumWealthBenchmark) {
            candidates.add(
                LifeHighlight(
                    id = "money_fortune_mid",
                    age = peakWealthAge,
                    category = HighlightCategory.BIG_MONEY,
                    score = 81,
                    titleKey = "highlight_title_peak_wealth",
                    amount = peakWealth
                )
            )
        }
        val prizeAsset = character.assets
            .sortedByDescending { asset ->
                val tierWeight = when (asset.type) {
                    AssetType.PRIVATE_JET -> 4_000_000
                    AssetType.BOAT -> 2_000_000
                    AssetType.HOUSE -> 1_000_000
                    AssetType.LAND -> 900_000
                    AssetType.HEIRLOOM -> 500_000
                    AssetType.CAR, AssetType.MOTORBIKE -> 0
                }
                asset.currentValue + tierWeight
            }
            .firstOrNull()
        if (prizeAsset != null) {
            val assetScore = when (prizeAsset.type) {
                AssetType.PRIVATE_JET -> 90
                AssetType.BOAT -> 86
                AssetType.HOUSE -> 82
                AssetType.LAND -> 80
                AssetType.HEIRLOOM -> 78
                AssetType.CAR, AssetType.MOTORBIKE -> 72
            }
            candidates.add(
                LifeHighlight(
                    id = "money_asset_${prizeAsset.id}",
                    age = (findLogAge(prizeAsset.name.lowercase(), "bought", "purchased") ?: (maxAge - 3))
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.BIG_MONEY,
                    score = assetScore,
                    titleKey = "highlight_title_big_purchase",
                    detailArg = prizeAsset.name,
                    amount = prizeAsset.currentValue
                )
            )
        }

        // 6. MILESTONE & GRACEFUL SHORT-LIFE FALLBACKS
        if (character.generationNumber >= 2) {
            candidates.add(
                LifeHighlight(
                    id = "milestone_dynasty_${character.generationNumber}",
                    age = 0,
                    category = HighlightCategory.MILESTONE,
                    score = 73 + character.generationNumber.coerceAtMost(10),
                    titleKey = "highlight_title_dynasty_heir",
                    amount = character.generationNumber
                )
            )
        }
        if (character.relocationCount > 0 && character.relocationHistory.isNotEmpty()) {
            candidates.add(
                LifeHighlight(
                    id = "milestone_relocated_${character.relocationHistory.last()}",
                    age = (findLogAge("relocated", "moved to", "immigrated", "citizenship") ?: (maxAge / 2))
                        .coerceIn(0, maxAge),
                    category = HighlightCategory.MILESTONE,
                    score = 71,
                    titleKey = "highlight_title_relocated",
                    detailArg = character.relocationHistory.last()
                )
            )
        }
        if (maxAge >= 100 || MilestoneEngine.ID_AGE_100 in character.unlockedMilestoneIds) {
            candidates.add(
                LifeHighlight(
                    id = "milestone_centenarian",
                    age = 100.coerceAtMost(maxAge),
                    category = HighlightCategory.MILESTONE,
                    score = 92,
                    titleKey = "highlight_title_centenarian"
                )
            )
        }

        // Log line fallbacks & childhood anchors for short lives (< 5 items so far)
        val meaningfulLogs = agedLogs
            .filter { (_, line) ->
                val lower = line.lowercase()
                !lower.startsWith("scenario active:") && line.length >= 10
            }
        meaningfulLogs.take(4).forEachIndexed { idx, (logAge, logLine) ->
            candidates.add(
                LifeHighlight(
                    id = "log_${idx}_$logAge",
                    age = logAge.coerceIn(0, maxAge),
                    category = HighlightCategory.MILESTONE,
                    score = (56 - idx * 4).coerceAtLeast(36),
                    titleKey = "highlight_title_journal_moment",
                    detailArg = logLine
                )
            )
        }

        // Guaranteed graceful fallbacks for infants / young children / minimal fixtures
        val lovingFamily = character.family
            .filter { it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER || it.relation == RelationType.SIBLING }
            .maxByOrNull { it.relationshipLevel }
        if (lovingFamily != null) {
            candidates.add(
                LifeHighlight(
                    id = "fallback_family_${lovingFamily.id}",
                    age = 0,
                    category = HighlightCategory.MILESTONE,
                    score = 48,
                    titleKey = "highlight_title_family_bond",
                    detailArg = lovingFamily.name
                )
            )
        }
        candidates.add(
            LifeHighlight(
                id = "fallback_born_${character.birthCountryCode}",
                age = 0,
                category = HighlightCategory.MILESTONE,
                score = 44,
                titleKey = "highlight_title_born",
                detailArg = character.birthCountryCode
            )
        )
        val traitSparkKey = when {
            character.stats.smarts >= character.stats.happiness && character.stats.smarts >= 60 ->
                "highlight_title_bright_spark"
            character.stats.happiness >= 60 ->
                "highlight_title_sunny_spirit"
            else ->
                "highlight_title_quiet_soul"
        }
        candidates.add(
            LifeHighlight(
                id = "fallback_spark",
                age = maxAge,
                category = HighlightCategory.MILESTONE,
                score = 40,
                titleKey = traitSparkKey,
                amount = maxOf(character.stats.smarts, character.stats.happiness)
            )
        )

        val deduped = candidates
            .distinctBy { it.id }
            .sortedWith(compareByDescending<LifeHighlight> { it.score }.thenBy { it.age }.thenBy { it.id })

        val selected = mutableListOf<LifeHighlight>()
        val selectedIds = HashSet<String>()

        // Pass 1: pick the single heaviest moment from each distinct category up to maxCount
        val bestByCategory = deduped.groupBy { it.category }
            .values
            .map { it.first() }
            .sortedWith(compareByDescending<LifeHighlight> { it.score }.thenBy { it.age })
        for (item in bestByCategory) {
            if (selected.size >= maxCount) break
            if (selectedIds.add(item.id)) {
                selected.add(item)
            }
        }

        // Pass 2: fill remaining slots with next highest-scoring candidates overall
        for (item in deduped) {
            if (selected.size >= maxCount) break
            if (selectedIds.add(item.id)) {
                selected.add(item)
            }
        }

        // Present selected heavy moments as a chronological life documentary arc
        return selected.sortedWith(compareBy<LifeHighlight> { it.age }.thenByDescending { it.score })
    }
}
