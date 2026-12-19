package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.CrestCharge
import com.maisha.game.data.model.CrestDivision
import com.maisha.game.data.model.CrestShieldShape
import com.maisha.game.data.model.FamilyCrestSpec
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.FamilyPerk
import com.maisha.game.data.model.RelationType
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Pure-Kotlin catalog and rules for Legacy Perks (max 3 active per life),
 * deterministic Canvas [FamilyCrestSpec], country-specific estate taxes,
 * and Hall of Generations dynasty records.
 */
object FamilyPerkCatalog {
    const val MAX_ACTIVE_PERKS = 3
    const val ID_OLD_MONEY = "perk_old_money"
    const val ID_SCHOLARLY_LINEAGE = "perk_scholarly_lineage"
    const val ID_VITAL_CONSTITUTION = "perk_vital_constitution"
    const val ID_CHARMING_HOUSE = "perk_charming_house"
    const val ID_ESTATE_STEWARDS = "perk_estate_stewards"
    const val ID_ARTISAN_PATRONAGE = "perk_artisan_patronage"
    const val ID_CIVIC_NAME = "perk_civic_name"
    const val ID_MODEST_SCHOLARSHIP = "perk_modest_scholarship"

    val ALL: List<FamilyPerk> = listOf(
        FamilyPerk(
            id = ID_OLD_MONEY,
            costPoints = 110,
            nameKey = "perk_old_money_name",
            descKey = "perk_old_money_desc",
            summaryKey = "perk_old_money_summary",
            starterMoneyKenya = 18_000,
            starterTrustKenya = 55_000,
            standingBonus = 8
        ),
        FamilyPerk(
            id = ID_SCHOLARLY_LINEAGE,
            costPoints = 55,
            nameKey = "perk_scholarly_name",
            descKey = "perk_scholarly_desc",
            summaryKey = "perk_scholarly_summary",
            smartsBonus = 5,
            gpaBonus = 0.04f
        ),
        FamilyPerk(
            id = ID_VITAL_CONSTITUTION,
            costPoints = 60,
            nameKey = "perk_vital_name",
            descKey = "perk_vital_desc",
            summaryKey = "perk_vital_summary",
            healthBonus = 6,
            healthRiskDelta = -0.05f
        ),
        FamilyPerk(
            id = ID_CHARMING_HOUSE,
            costPoints = 50,
            nameKey = "perk_charming_name",
            descKey = "perk_charming_desc",
            summaryKey = "perk_charming_summary",
            happinessBonus = 5,
            looksBonus = 5,
            relationshipDecayDelta = -1
        ),
        FamilyPerk(
            id = ID_ESTATE_STEWARDS,
            costPoints = 85,
            nameKey = "perk_estate_stewards_name",
            descKey = "perk_estate_stewards_desc",
            summaryKey = "perk_estate_stewards_summary",
            assetUpkeepMultiplierDelta = -0.15f,
            estateTaxReliefPercent = 2
        ),
        FamilyPerk(
            id = ID_ARTISAN_PATRONAGE,
            costPoints = 75,
            nameKey = "perk_artisan_patronage_name",
            descKey = "perk_artisan_patronage_desc",
            summaryKey = "perk_artisan_patronage_summary",
            heirloomAppreciationBonus = 0.015f
        ),
        FamilyPerk(
            id = ID_CIVIC_NAME,
            costPoints = 70,
            nameKey = "perk_civic_name_name",
            descKey = "perk_civic_name_desc",
            summaryKey = "perk_civic_name_summary",
            standingBonus = 6,
            careerBonus = 0.04f
        ),
        FamilyPerk(
            id = ID_MODEST_SCHOLARSHIP,
            costPoints = 65,
            nameKey = "perk_scholarship_name",
            descKey = "perk_scholarship_desc",
            summaryKey = "perk_scholarship_summary",
            tuitionDiscountFraction = 0.20f,
            gpaBonus = 0.02f
        )
    )

    private val byId = ALL.associateBy { it.id }

    fun find(perkId: String): FamilyPerk? = byId[perkId]

    /** Sanitizes and caps equipped perk IDs to [MAX_ACTIVE_PERKS] valid distinct entries. */
    fun sanitizeActive(perkIds: Collection<String>): List<String> =
        perkIds.distinct()
            .filter { it in byId }
            .take(MAX_ACTIVE_PERKS)

    data class PerkModifiers(
        val smartsBonus: Int = 0,
        val healthBonus: Int = 0,
        val happinessBonus: Int = 0,
        val looksBonus: Int = 0,
        val starterMoneyKenya: Int = 0,
        val starterTrustKenya: Int = 0,
        val standingBonus: Int = 0,
        val gpaBonus: Float = 0f,
        val careerBonus: Float = 0f,
        val relationshipDecayDelta: Int = 0,
        val healthRiskDelta: Float = 0f,
        val assetUpkeepMultiplier: Float = 1.0f,
        val estateTaxReliefPercent: Int = 0,
        val tuitionMultiplier: Float = 1.0f,
        val heirloomAppreciationBonus: Float = 0f
    )

    fun modifiersFor(perkIds: Collection<String>): PerkModifiers {
        val active = sanitizeActive(perkIds).mapNotNull { byId[it] }
        if (active.isEmpty()) return PerkModifiers()
        var smarts = 0
        var health = 0
        var happiness = 0
        var looks = 0
        var starterCash = 0
        var starterTrust = 0
        var standing = 0
        var gpa = 0f
        var career = 0f
        var relDecay = 0
        var healthRisk = 0f
        var upkeepDelta = 0f
        var taxRelief = 0
        var tuitionDisc = 0f
        var heirloomApprec = 0f

        active.forEach { perk ->
            smarts += perk.smartsBonus
            health += perk.healthBonus
            happiness += perk.happinessBonus
            looks += perk.looksBonus
            starterCash += perk.starterMoneyKenya
            starterTrust += perk.starterTrustKenya
            standing += perk.standingBonus
            gpa += perk.gpaBonus
            career += perk.careerBonus
            relDecay += perk.relationshipDecayDelta
            healthRisk += perk.healthRiskDelta
            upkeepDelta += perk.assetUpkeepMultiplierDelta
            taxRelief += perk.estateTaxReliefPercent
            tuitionDisc += perk.tuitionDiscountFraction
            heirloomApprec += perk.heirloomAppreciationBonus
        }

        return PerkModifiers(
            smartsBonus = smarts.coerceIn(0, 12),
            healthBonus = health.coerceIn(0, 12),
            happinessBonus = happiness.coerceIn(0, 12),
            looksBonus = looks.coerceIn(0, 12),
            starterMoneyKenya = starterCash.coerceAtLeast(0),
            starterTrustKenya = starterTrust.coerceAtLeast(0),
            standingBonus = standing.coerceIn(0, 15),
            gpaBonus = gpa.coerceIn(0f, 0.10f),
            careerBonus = career.coerceIn(0f, 0.08f),
            relationshipDecayDelta = relDecay.coerceIn(-2, 0),
            healthRiskDelta = healthRisk.coerceIn(-0.08f, 0f),
            assetUpkeepMultiplier = (1f + upkeepDelta).coerceIn(0.75f, 1.0f),
            estateTaxReliefPercent = taxRelief.coerceIn(0, 5),
            tuitionMultiplier = (1f - tuitionDisc).coerceIn(0.70f, 1.0f),
            heirloomAppreciationBonus = heirloomApprec.coerceIn(0f, 0.03f)
        )
    }

    fun modifiersFor(character: Character): PerkModifiers = modifiersFor(character.activeFamilyPerkIds)

    /** Applies equipped perk starting cash, Junior Trust, stat nudges, standing & heritage on birth or heir entry. */
    fun applyStartingPerks(
        character: Character,
        perkIds: Collection<String>,
        isNewFounderLife: Boolean
    ): Character {
        val cleanIds = sanitizeActive(perkIds)
        if (cleanIds.isEmpty()) return character.copy(activeFamilyPerkIds = emptyList())
        val mods = modifiersFor(cleanIds)
        val scaledCash = if (isNewFounderLife && mods.starterMoneyKenya > 0) {
            EconomyScaler.scaleAmount(mods.starterMoneyKenya, character.countryCode)
        } else {
            0
        }
        val scaledTrust = if (isNewFounderLife && mods.starterTrustKenya > 0) {
            EconomyScaler.scaleAmount(mods.starterTrustKenya, character.countryCode)
        } else {
            0
        }
        val statScale = if (isNewFounderLife) 1f else 0.5f
        val nextStats = character.stats.copy(
            health = (character.stats.health + (mods.healthBonus * statScale).roundToInt()).coerceIn(0, 100),
            happiness = (character.stats.happiness + (mods.happinessBonus * statScale).roundToInt()).coerceIn(0, 100),
            smarts = (character.stats.smarts + (mods.smartsBonus * statScale).roundToInt()).coerceIn(0, 100),
            looks = (character.stats.looks + (mods.looksBonus * statScale).roundToInt()).coerceIn(0, 100),
            money = character.stats.money + scaledCash
        )
        val nextHeritage = if (ID_OLD_MONEY in cleanIds &&
            character.socialEcosystem.familyHeritage == FamilyHeritageTag.HUMBLE_ROOTS
        ) {
            FamilyHeritageTag.PROSPEROUS_DYNASTY
        } else {
            character.socialEcosystem.familyHeritage
        }
        val nextStanding = (character.socialEcosystem.communityStandingScore + mods.standingBonus).coerceIn(0, 100)
        return character.copy(
            stats = nextStats,
            finance = character.finance.copy(
                juniorTrustBalance = character.finance.juniorTrustBalance + scaledTrust
            ),
            socialEcosystem = character.socialEcosystem.copy(
                communityStandingScore = nextStanding,
                familyHeritage = nextHeritage
            ),
            activeFamilyPerkIds = cleanIds
        )
    }

    /** Balanced Legacy Points earned after death (capped 5..90 LP so progression cannot trivialize balance). */
    fun calculateLegacyPointsEarned(character: Character, netWorth: Int): Int {
        val agePoints = when {
            character.age < 12 -> 5
            character.age < 25 -> 12
            else -> 15 + ((character.age - 25) / 10).coerceIn(0, 8)
        }
        val wealthPoints = if (netWorth <= 0) {
            0
        } else {
            (ln(netWorth.toDouble() / 15_000.0 + 1.0) * 4.5).roundToInt().coerceIn(0, 24)
        }
        val childCount = character.family.count { it.relation == RelationType.CHILD }
        val dynastyPoints = (childCount * 3).coerceAtMost(12) +
            ((character.generationNumber - 1).coerceAtLeast(0) * 4).coerceAtMost(24)
        val milestonePoints = (character.unlockedMilestoneIds.size * 2).coerceAtMost(14)
        val heirloomPoints = (character.assets.count { it.isHeirloom || it.isFamilyEstate } * 2).coerceAtMost(8)
        val careerLegacyPoints = (
            (character.career.careerLegacy.awardsWon.size * 2) +
                (character.career.managementState.protegeGraduations * 2) +
                if (character.career.careerLegacy.publicationsOrPatents > 0) 2 else 0
            ).coerceAtMost(8)
        return (agePoints + wealthPoints + dynastyPoints + milestonePoints + heirloomPoints + careerLegacyPoints).coerceIn(5, 90)
    }
}

/** Country-specific simplified estate tax policy scaled via [EconomyScaler]. */
data class EstateTaxPolicy(
    val countryCode: String,
    val exemptThresholdKenya: Int,
    val marginalRatePercent: Int
)

object EstateTaxCatalog {
    private val byCountry: Map<String, EstateTaxPolicy> = mapOf(
        "JP" to EstateTaxPolicy("JP", exemptThresholdKenya = 900_000, marginalRatePercent = 18),
        "FR" to EstateTaxPolicy("FR", exemptThresholdKenya = 850_000, marginalRatePercent = 16),
        "GB" to EstateTaxPolicy("GB", exemptThresholdKenya = 1_000_000, marginalRatePercent = 15),
        "DE" to EstateTaxPolicy("DE", exemptThresholdKenya = 1_100_000, marginalRatePercent = 14),
        "US" to EstateTaxPolicy("US", exemptThresholdKenya = 1_500_000, marginalRatePercent = 12),
        "CA" to EstateTaxPolicy("CA", exemptThresholdKenya = 1_200_000, marginalRatePercent = 10),
        "ZA" to EstateTaxPolicy("ZA", exemptThresholdKenya = 950_000, marginalRatePercent = 10),
        "BR" to EstateTaxPolicy("BR", exemptThresholdKenya = 800_000, marginalRatePercent = 8),
        "EG" to EstateTaxPolicy("EG", exemptThresholdKenya = 900_000, marginalRatePercent = 7),
        "PH" to EstateTaxPolicy("PH", exemptThresholdKenya = 950_000, marginalRatePercent = 6),
        "KE" to EstateTaxPolicy("KE", exemptThresholdKenya = 1_200_000, marginalRatePercent = 5),
        "NG" to EstateTaxPolicy("NG", exemptThresholdKenya = 1_200_000, marginalRatePercent = 5),
        "ID" to EstateTaxPolicy("ID", exemptThresholdKenya = 1_100_000, marginalRatePercent = 5),
        "MX" to EstateTaxPolicy("MX", exemptThresholdKenya = 1_300_000, marginalRatePercent = 4),
        "IN" to EstateTaxPolicy("IN", exemptThresholdKenya = 1_600_000, marginalRatePercent = 2)
    )
    private val defaultPolicy = EstateTaxPolicy("XX", exemptThresholdKenya = 1_000_000, marginalRatePercent = 8)

    fun policyFor(countryCode: String): EstateTaxPolicy =
        byCountry[countryCode.uppercase()] ?: defaultPolicy

    fun scaledExemption(countryCode: String): Int =
        EconomyScaler.scaleAmount(policyFor(countryCode).exemptThresholdKenya, countryCode)

    fun effectiveRatePercent(countryCode: String, activePerks: Collection<String>): Int {
        val base = policyFor(countryCode).marginalRatePercent
        val relief = FamilyPerkCatalog.modifiersFor(activePerks).estateTaxReliefPercent
        return (base - relief).coerceAtLeast(0)
    }

    fun calculateTax(
        taxableAfterCharity: Int,
        countryCode: String,
        activePerks: Collection<String>
    ): Int {
        if (taxableAfterCharity <= 0) return 0
        val exemption = scaledExemption(countryCode)
        val taxableAboveExemption = (taxableAfterCharity - exemption).coerceAtLeast(0)
        if (taxableAboveExemption == 0) return 0
        val rate = effectiveRatePercent(countryCode, activePerks)
        if (rate <= 0) return 0
        return ((taxableAboveExemption.toLong() * rate) / 100L).toInt().coerceAtLeast(0)
    }
}

/** Deterministic pure-Kotlin resolver building evolving [FamilyCrestSpec] heraldry. */
object FamilyCrestResolver {

    // Rich jewel-toned enamel pairs legible in Light and Dark themes
    private val palettePairs: List<Pair<Long, Long>> = listOf(
        0xFF1E3A8AL to 0xFFD97706L, // Royal Cobalt & Amber Gold
        0xFF0F766EL to 0xFFF59E0BL, // Deep Emerald Teal & Sun Gold
        0xFF991B1BL to 0xFFE2E8F0L, // Heraldic Crimson & Silver
        0xFF4C1D95L to 0xFFFBBF24L, // Imperial Indigo & Burnished Gold
        0xFF14532DL to 0xFFD97706L, // Forest Pine & Amber
        0xFF7C2D12L to 0xFFFCD34DL  // Terracotta Rust & Dawn Gold
    )

    fun surnameFrom(fullName: String): String {
        val trimmed = fullName.trim()
        if (trimmed.isEmpty()) return "Maisha"
        val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        return parts.lastOrNull() ?: trimmed
    }

    fun resolveForCharacter(character: Character): FamilyCrestSpec {
        val dominantTraits = if (character.traits.isNotEmpty()) {
            character.traits
        } else {
            character.ancestryHistory.lastOrNull()?.dominantTraits.orEmpty()
        }
        val generation = character.generationNumber.coerceAtLeast(1)
        val fallbackCharge = when (character.education.childhoodAptitude) {
            ChildhoodAptitude.ACADEMICS, ChildhoodAptitude.TECH_TINKERING -> CrestCharge.STAR_BOOK
            ChildhoodAptitude.ARTS_MUSIC -> CrestCharge.OLIVE_BRANCH
            ChildhoodAptitude.ATHLETICS -> CrestCharge.CROWN_LION
            ChildhoodAptitude.STREET_HUSTLE -> CrestCharge.COMPASS
            ChildhoodAptitude.NONE -> CrestCharge.NORTH_STAR
        }
        return resolve(
            fullName = character.name,
            dominantTraits = dominantTraits,
            generationCount = generation,
            fallbackCharge = fallbackCharge
        )
    }

    fun resolve(
        fullName: String,
        dominantTraits: List<String>,
        generationCount: Int,
        fallbackCharge: CrestCharge = CrestCharge.NORTH_STAR
    ): FamilyCrestSpec {
        val surname = surnameFrom(fullName)
        val seedHash = abs(surname.lowercase().hashCode())
        val gen = generationCount.coerceAtLeast(1)
        val shapes = CrestShieldShape.entries
        val divisions = CrestDivision.entries
        val (primaryColor, goldAccent) = palettePairs[seedHash % palettePairs.size]
        val secondaryIdx = (seedHash / palettePairs.size + 2) % palettePairs.size
        val secondaryColor = palettePairs[secondaryIdx].first

        val charges = dominantTraits.mapNotNull { traitToCharge(it) }.distinct()
        val primaryCharge = charges.firstOrNull() ?: fallbackCharge
        val secondaryCharge = charges.getOrNull(1)?.takeIf { gen >= 2 && it != primaryCharge }

        val evolutionTier = when {
            gen >= 6 -> 5
            gen >= 4 -> 4
            gen == 3 -> 3
            gen == 2 -> 2
            else -> 1
        }
        return FamilyCrestSpec(
            surname = surname,
            generationCount = gen,
            shieldShape = shapes[seedHash % shapes.size],
            division = divisions[(seedHash / 3) % divisions.size],
            primaryCharge = primaryCharge,
            secondaryCharge = secondaryCharge,
            primaryColorArgb = primaryColor,
            secondaryColorArgb = secondaryColor,
            accentGoldArgb = goldAccent,
            evolutionTier = evolutionTier,
            tierKey = "crest_tier_$evolutionTier"
        )
    }

    private fun traitToCharge(traitId: String): CrestCharge? = when (traitId.uppercase()) {
        "QUICK_LEARNER", "BOOKWORM", "PERFECTIONIST", "CRAFTY" -> CrestCharge.STAR_BOOK
        "LUCKY", "HUSTLER", "AMBITIOUS", "RISK_TAKER", "WANDERER" -> CrestCharge.COMPASS
        "PEACEMAKER", "EMPATHETIC", "LOYAL", "GENEROUS", "FAMILY_FIRST" -> CrestCharge.OLIVE_BRANCH
        "HARDENED", "RESILIENT", "FEARLESS", "DISCIPLINED", "STOIC" -> CrestCharge.CROWN_LION
        "FRUGAL", "RESOURCEFUL", "PATIENT", "PRAGMATIC" -> CrestCharge.WHEAT_SHEAF
        else -> CrestCharge.NORTH_STAR
    }
}

/** Computed Hall of Generations records across prior ancestors and the active life. */
data class DynastyRecordLeader(
    val name: String,
    val generation: Int,
    val countryCode: String,
    val metricValue: Int
)

data class FamilyRecordsSummary(
    val totalGenerationsRecorded: Int,
    val richestAncestor: DynastyRecordLeader?,
    val longestLived: DynastyRecordLeader?,
    val mostChildren: DynastyRecordLeader?,
    val totalHeirloomsCount: Int,
    val totalEstateAssetsCount: Int
)

object DynastyHallAnalyzer {

    fun summarizeRecords(character: Character, currentNetWorth: Int): FamilyRecordsSummary {
        val ancestorEntries = character.ancestryHistory
        val allWealth = ancestorEntries.map { entry ->
            DynastyRecordLeader(
                name = entry.characterName,
                generation = entry.generationNumber,
                countryCode = entry.countryCode,
                metricValue = maxOf(entry.peakNetWorth, entry.finalNetWorth)
            )
        } + DynastyRecordLeader(
            name = character.name,
            generation = character.generationNumber,
            countryCode = character.countryCode,
            metricValue = maxOf(
                currentNetWorth,
                character.yearSnapshots.maxOfOrNull { it.netWorth } ?: currentNetWorth
            )
        )

        val allLongevity = ancestorEntries.mapNotNull { entry ->
            entry.ageAtDeath?.let { age ->
                DynastyRecordLeader(
                    name = entry.characterName,
                    generation = entry.generationNumber,
                    countryCode = entry.countryCode,
                    metricValue = age
                )
            }
        } + DynastyRecordLeader(
            name = character.name,
            generation = character.generationNumber,
            countryCode = character.countryCode,
            metricValue = character.age
        )

        val liveChildrenCount = character.family.count { it.relation == RelationType.CHILD }
        val allChildren = ancestorEntries.map { entry ->
            DynastyRecordLeader(
                name = entry.characterName,
                generation = entry.generationNumber,
                countryCode = entry.countryCode,
                metricValue = entry.childrenCount
            )
        } + DynastyRecordLeader(
            name = character.name,
            generation = character.generationNumber,
            countryCode = character.countryCode,
            metricValue = liveChildrenCount
        )

        val heirlooms = character.assets.count { it.isHeirloom || it.type == AssetType.HEIRLOOM }
        val estates = character.assets.count { it.isFamilyEstate && !it.isHeirloom }

        return FamilyRecordsSummary(
            totalGenerationsRecorded = maxOf(character.generationNumber, ancestorEntries.size),
            richestAncestor = allWealth.maxByOrNull { it.metricValue },
            longestLived = allLongevity.maxByOrNull { it.metricValue },
            mostChildren = allChildren.maxByOrNull { it.metricValue },
            totalHeirloomsCount = heirlooms,
            totalEstateAssetsCount = estates
        )
    }

    /** Convenience check of active heirloom buff totals for display & debugging. */
    fun activeHeirloomBuff(character: Character) = HeirloomLoreCatalog.modifiersFor(character)
}
