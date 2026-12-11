// app/src/main/java/com/maisha/game/domain/LegacyEngine.kt
package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.ProvenanceCap
import com.maisha.game.data.model.ProvenanceEntry
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.util.clampRelationshipLevel
import javax.inject.Inject
import javax.inject.Singleton

data class EstateSettlement(
    val distributableCash: Int,
    val totalDeductions: Int,
    val logLines: List<String>,
    val charityAmount: Int = 0,
    val estateTaxAmount: Int = 0,
    val preservedEstateValue: Int = 0
)

data class WillValidationResult(
    val isValid: Boolean,
    val totalPercent: Int,
    val errorMessage: String? = null
)

data class HeirCandidatePreview(
    val heir: Person,
    val inheritanceCash: Int,
    val estateSharePercent: Int,
    val relationshipLevel: Int,
    val isEldest: Boolean = false,
    val isPrimaryBeneficiary: Boolean = false,
    val dominantTraitKey: String? = null,
    val inheritedBusinessesCount: Int = 0,
    val preservedHeirloomsCount: Int = 0,
    val preservedEstateAssetsCount: Int = 0
)

@Singleton
class LegacyEngine @Inject constructor(
    private val mortalityEngine: MortalityEngine,
    private val financeEngine: FinanceEngine,
    private val socialEcosystemEngine: SocialEcosystemEngine,
    private val worldEngine: WorldEngine
) {

    constructor(mortalityEngine: MortalityEngine, financeEngine: FinanceEngine) :
        this(mortalityEngine, financeEngine, SocialEcosystemEngine(financeEngine), WorldEngine())

    constructor(
        mortalityEngine: MortalityEngine,
        financeEngine: FinanceEngine,
        socialEcosystemEngine: SocialEcosystemEngine
    ) : this(mortalityEngine, financeEngine, socialEcosystemEngine, WorldEngine())

    /**
     * Living children aged [MIN_HEIR_AGE]+, sorted oldest first — candidates for legacy continuation.
     */
    fun eligibleHeirs(deceased: Character): List<Person> =
        deceased.family
            .filter { person ->
                person.relation == RelationType.CHILD && person.alive && person.age >= MIN_HEIR_AGE
            }
            .sortedByDescending { it.age }

    /**
     * Calculates rich preview metadata for each eligible heir, including their inheritance cash,
     * estate percentage share, eldest status, primary beneficiary status, and dominant traits.
     */
    fun previewHeirCandidates(deceased: Character): List<HeirCandidatePreview> {
        val eligible = eligibleHeirs(deceased)
        if (eligible.isEmpty()) return emptyList()
        val settlement = calculateEstateSettlement(deceased)
        val distributable = settlement.distributableCash
        val oldestAge = eligible.maxOfOrNull { it.age } ?: 0
        val will = deceased.will?.takeIf { isValidWill(deceased, it) }
        val maxWillShareId = will
            ?.filterKeys { it != WILL_CHARITY_KEY }
            ?.maxByOrNull { it.value }
            ?.key
        val heirloomsCount = deceased.assets.count { it.isHeirloom || it.type == AssetType.HEIRLOOM }
        val estateAssetsCount = deceased.assets.count { it.isFamilyEstate && !it.isHeirloom }

        return eligible.map { heir ->
            val cash = calculateMoneyInheritance(deceased, distributable, heir)
            val percent = if (distributable > 0) {
                ((cash.toLong() * 100L) / distributable).toInt().coerceIn(0, 100)
            } else {
                0
            }
            val isEldest = heir.age == oldestAge
            val isPrimaryBeneficiary = (will != null && heir.id == maxWillShareId && (will[heir.id] ?: 0) > 0)
            val trait = resolveHeirTraitKey(heir, isEldest)
            val getsBusinesses = deceased.businesses.isNotEmpty() &&
                (isPrimaryBeneficiary || (will == null && isEldest))
            val getsPreserved = isPrimaryBeneficiary || (will == null && isEldest) || heir == eligible.first()
            HeirCandidatePreview(
                heir = heir,
                inheritanceCash = cash,
                estateSharePercent = percent,
                relationshipLevel = heir.relationshipLevel,
                isEldest = isEldest,
                isPrimaryBeneficiary = isPrimaryBeneficiary,
                dominantTraitKey = trait,
                inheritedBusinessesCount = if (getsBusinesses) deceased.businesses.size else 0,
                preservedHeirloomsCount = if (getsPreserved) heirloomsCount else 0,
                preservedEstateAssetsCount = if (getsPreserved) estateAssetsCount else 0
            )
        }
    }

    /**
     * Resolves an evocative trait tag summarizing the heir's standout quality for dynasty continuation.
     */
    fun resolveHeirTraitKey(heir: Person, isEldest: Boolean = false): String = when {
        heir.stats.smarts >= 85 -> "heir_trait_scholar"
        heir.stats.looks >= 85 -> "heir_trait_charismatic"
        heir.stats.health >= 85 -> "heir_trait_athletic"
        heir.stats.happiness >= 85 -> "heir_trait_optimist"
        heir.stats.money >= 50_000 -> "heir_trait_prosperous"
        isEldest -> "heir_trait_eldest"
        else -> "heir_trait_balanced"
    }

    /** Spouse and living children who may appear in a custom will. */
    fun willBeneficiaries(character: Character): List<Person> =
        character.family.filter { person ->
            person.alive && (
                person.relation == RelationType.SPOUSE ||
                    person.relation == RelationType.CHILD
                )
        }

    /**
     * Validates a will map: percentages 0–100, total exactly 100, only known beneficiary ids
     * plus optional [WILL_CHARITY_KEY] civic philanthropy allocation.
     */
    fun validateWill(character: Character, will: Map<String, Int>): WillValidationResult {
        val beneficiaries = willBeneficiaries(character).map { it.id }.toSet()
        if (beneficiaries.isEmpty()) {
            return WillValidationResult(false, 0, "No living spouse or children to inherit.")
        }
        val allowedKeys = beneficiaries + WILL_CHARITY_KEY
        if (will.keys.any { it !in allowedKeys }) {
            return WillValidationResult(false, will.values.sum(), "Will includes unknown beneficiaries.")
        }
        if (will.values.any { it < 0 || it > 100 }) {
            return WillValidationResult(false, will.values.sum(), "Shares must be between 0 and 100.")
        }
        val total = will.values.sum()
        if (total != 100) {
            return WillValidationResult(false, total, "Shares must total exactly 100%.")
        }
        return WillValidationResult(true, total)
    }

    fun isValidWill(character: Character, will: Map<String, Int>): Boolean =
        validateWill(character, will).isValid

    /**
     * Builds the next playable [Character] from a chosen heir: settles the estate, applies will or
     * even split, remaps family (with [MilestoneKind.GRUDGE] for excluded children), and increments generation.
     */
    fun createLegacyCharacter(
        deceased: Character,
        heir: Person,
        rng: GameRandom = GameRandom.forCharacter(deceased)
    ): Character {
        require(heir.relation == RelationType.CHILD && heir.alive) {
            "Legacy heir must be a living child of the deceased character."
        }

        val currentYear = deceased.currentCalendarYear().coerceAtLeast(1900)
        val nextGeneration = deceased.generationNumber + 1
        val settlement = calculateEstateSettlement(deceased)
        val inheritedMoney = calculateMoneyInheritance(deceased, settlement.distributableCash, heir)
        val preservedAssets = deceased.assets
            .filter { it.isPreservedAcrossGenerations() }
            .map { asset -> transferPreservedAsset(asset, deceased, heir, nextGeneration, currentYear) }
        val heirlooms = preservedAssets.filter { it.isHeirloom }
        val ancestralEstates = preservedAssets.filter { it.isFamilyEstate && !it.isHeirloom }
        val survivingParent = mapSurvivingParent(deceased.gender, deceased.family)
        val customWill = deceased.will?.takeIf { isValidWill(deceased, it) }
        val siblings = deceased.family
            .filter { person ->
                person.relation == RelationType.CHILD && person.alive && person.id != heir.id
            }
            .map { sibling ->
                mapSiblingAfterInheritance(sibling, deceased, customWill)
            }
        val friends = deceased.family.filter { person ->
            (person.relation == RelationType.FRIEND || person.relation == RelationType.BEST_FRIEND) &&
                person.alive
        }

        val newFamily = buildList {
            survivingParent?.let { add(it) }
            addAll(siblings)
            addAll(friends)
        }

        val deceasedEntry = buildAncestryEntry(deceased)
        val carriedHistory = AncestryHistoryCap.trim(deceased.ancestryHistory + deceasedEntry)

        val settlementLog = settlement.logLines.map { line ->
            "Estate settlement: $line"
        }
        val willLog = if (customWill != null) {
            listOf("The estate was distributed according to the last will and testament.")
        } else {
            emptyList()
        }
        val grudgeLog = siblings
            .filter { sibling -> sibling.milestones.any { it.kind == MilestoneKind.GRUDGE.name } }
            .map { sibling ->
                "${sibling.name} was left out of the will and holds a grudge."
            }
        val inheritedSocial = socialEcosystemEngine.calculateLegacyHeritage(deceased)
        val heritageLog = buildList {
            add("Inherited the ${inheritedSocial.familyHeritage.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }} legacy.")
            inheritedSocial.activeFeuds.forEach { feud ->
                add("The ancestral feud with the ${feud.rivalFamilyName} family remains unresolved.")
            }
            inheritedSocial.activeAlliances.forEach { ally ->
                add("The ${ally.allyFamilyName} family affirmed their ancestral bond of solidarity.")
            }
        }
        val inheritedBusinesses = deceased.businesses.map { business ->
            val founderName = business.founderName.ifBlank { deceased.name }
            val founderGen = if (business.founderName.isBlank()) deceased.generationNumber else business.founderGeneration
            val nextLineage = (business.lineageHistory +
                "${heir.name} (Gen $nextGeneration) assumed stewardship")
                .takeLast(10)
            business.copy(
                actionDoneThisYear = false,
                founderName = founderName,
                founderGeneration = founderGen,
                lineageHistory = nextLineage
            )
        }
        val inheritedCreditScore = maxOf(620, (deceased.finance.creditScore * 0.90f).toInt().coerceIn(580, 780))
        val heirTraits = TraitEngine.inheritHeirTraits(
            parentTraits = deceased.traits,
            rng = rng,
            heirExistingTraits = heir.traits
        )
        val carriedTrait = heirTraits.firstOrNull { it in deceased.traits }
        val childSeed = rng.nextLong().takeIf { it != 0L } ?: 1L
        val contestedWillEvents = buildContestedWillSchedule(
            deceased = deceased,
            heir = heir,
            siblings = siblings,
            customWill = customWill,
            settlement = settlement
        )
        val legacyLog = buildList {
            addAll(settlementLog)
            addAll(willLog)
            addAll(grudgeLog)
            addAll(heritageLog)
            if (carriedTrait != null) {
                add("Inherited a defining trait from ${deceased.name}: ${TraitCatalog.displayFallback(carriedTrait)}.")
            }
            if (heirlooms.isNotEmpty()) {
                add("Family heirlooms passed down: ${heirlooms.joinToString { it.name }}.")
            }
            if (ancestralEstates.isNotEmpty()) {
                add("Family estate holdings preserved: ${ancestralEstates.joinToString { it.name }}.")
            }
            if (inheritedBusinesses.isNotEmpty()) {
                add("Assumed leadership of family businesses: ${inheritedBusinesses.joinToString { it.name }}.")
            }
            add("Continued the family legacy as ${deceased.name}'s heir at age ${heir.age}.")
        }

        val inheritedWorldState = worldEngine.initialWorldState(
            birthYear = (currentYear - heir.age).coerceAtLeast(1900),
            countryCode = heir.countryCode,
            eraPreset = deceased.worldState.eraPreset,
            rng = GameRandom.seeded(childSeed),
            enabledOverride = deceased.worldState.enabled
        )

        val cleanPerks = FamilyPerkCatalog.sanitizeActive(deceased.activeFamilyPerkIds)
        val baseHeir = Character(
            name = heir.name,
            age = heir.age,
            gender = heir.gender,
            stats = heir.stats.copy(money = heir.stats.money + inheritedMoney),
            birthYear = currentYear - heir.age,
            alive = true,
            countryCode = heir.countryCode,
            birthCountryCode = heir.countryCode,
            citizenships = listOf(heir.countryCode),
            avatarConfig = heir.avatarConfig,
            generationNumber = nextGeneration,
            ancestryHistory = carriedHistory,
            family = newFamily,
            education = educationForAge(heir.age),
            career = CareerState(),
            assets = preservedAssets,
            businesses = inheritedBusinesses,
            finance = deceased.finance.copy(
                creditScore = inheritedCreditScore,
                juniorTrustBalance = 0,
                countryInstrumentBalance = 0,
                countryInstrumentId = null,
                mobileOverdraftUsed = 0,
                lifetimeRemittancesSent = 0
            ),
            criminalRecord = CriminalRecord(),
            activeConditions = emptyList(),
            eventLog = legacyLog,
            will = null,
            socialEcosystem = inheritedSocial,
            traits = heirTraits,
            rngSeed = childSeed,
            rngDrawCount = 0L,
            worldState = inheritedWorldState,
            pendingEvents = contestedWillEvents,
            activeFamilyPerkIds = cleanPerks
        )
        return FamilyPerkCatalog.applyStartingPerks(
            character = baseHeir,
            perkIds = cleanPerks,
            isNewFounderLife = false
        )
    }

    /**
     * Deducts final expenses (medical bills, legal fees, outstanding debts), optional charitable
     * bequest, and country-specific progressive estate tax before heirs receive their share.
     * Assets marked [Asset.isPreservedAcrossGenerations] bypass liquidation and pass directly to the heir.
     */
    fun calculateEstateSettlement(deceased: Character): EstateSettlement {
        val liquidatedAssetValue = deceased.assets
            .filter { !it.isPreservedAcrossGenerations() }
            .sumOf { it.currentValue }
        val preservedEstateValue = deceased.assets
            .filter { it.isFamilyEstate && !it.isHeirloom }
            .sumOf { it.currentValue }
        val portfolioValue = deceased.investmentPortfolioValue.coerceAtLeast(0)
        val savingsValue = deceased.savingsBalance.coerceAtLeast(0)
        val grossCash = deceased.stats.money.coerceAtLeast(0) +
            liquidatedAssetValue + portfolioValue + savingsValue
        var deductions = 0
        val logLines = mutableListOf<String>()

        if (liquidatedAssetValue > 0) {
            logLines += "Standard assets were sold to settle the estate."
        }
        if (preservedEstateValue > 0) {
            logLines += "Ancestral estate properties passed directly into family stewardship."
        }

        val untreated = deceased.activeConditions.filter { !it.treated }
        if (untreated.isNotEmpty()) {
            val medicalBills = untreated.sumOf { condition ->
                ESTATE_MEDICAL_BASE + condition.severity * ESTATE_MEDICAL_PER_SEVERITY
            }
            deductions += medicalBills
            logLines += "Unsettled medical care was paid from the estate."
        }

        if (deceased.criminalRecord.hasRecord) {
            val legalFees = ESTATE_LEGAL_BASE +
                deceased.criminalRecord.timesArrested * ESTATE_LEGAL_PER_ARREST
            deductions += legalFees
            logLines += "Outstanding legal fees were settled before inheritance."
        }

        val netWorth = financeEngine.calculateNetWorth(deceased)
        if (netWorth < grossCash) {
            val liabilityGap = grossCash - netWorth
            if (liabilityGap > 0) {
                deductions += liabilityGap
                logLines += "Final debts were cleared from what remained."
            }
        }

        val preTaxPool = (grossCash - deductions).coerceAtLeast(0)
        val customWill = deceased.will?.takeIf { isValidWill(deceased, it) }
        val charityPct = (customWill?.get(WILL_CHARITY_KEY) ?: 0).coerceIn(0, 100)
        val charityAmount = ((preTaxPool.toLong() * charityPct) / 100L).toInt().coerceIn(0, preTaxPool)
        if (charityAmount > 0) {
            logLines += "A charitable bequest ($charityPct%) honored your civic pledge."
        }

        val taxableBase = (preTaxPool - charityAmount).coerceAtLeast(0)
        val estateTaxAmount = EstateTaxCatalog.calculateTax(
            taxableAfterCharity = taxableBase,
            countryCode = deceased.countryCode,
            activePerks = deceased.activeFamilyPerkIds
        )
        if (estateTaxAmount > 0) {
            val effectiveRate = EstateTaxCatalog.effectiveRatePercent(
                countryCode = deceased.countryCode,
                activePerks = deceased.activeFamilyPerkIds
            )
            logLines += "National estate duty ($effectiveRate% above exemption) was settled."
        }

        val distributable = (taxableBase - estateTaxAmount).coerceAtLeast(0)
        val totalDeductions = deductions + estateTaxAmount
        if (totalDeductions > 0 && distributable == 0 && charityAmount == 0) {
            logLines += "The estate covered its obligations; little was left to pass on."
        }

        return EstateSettlement(
            distributableCash = distributable,
            totalDeductions = totalDeductions,
            logLines = logLines,
            charityAmount = charityAmount,
            estateTaxAmount = estateTaxAmount,
            preservedEstateValue = preservedEstateValue
        )
    }

    /** Snapshot of a finished life for [Character.ancestryHistory], using [MortalityEngine] for cause text. */
    fun buildAncestryEntry(deceased: Character): AncestryEntry {
        val cause = mortalityEngine.parseDeathCause(deceased) ?: DeathCause.OLD_AGE
        val finalNetWorth = financeEngine.calculateNetWorth(deceased)
        val peakNetWorth = maxOf(
            finalNetWorth,
            deceased.yearSnapshots.maxOfOrNull { it.netWorth } ?: finalNetWorth
        )
        val ribbonName = runCatching {
            LifeArchetypeEngine.evaluateRibbon(deceased, finalNetWorth).name
        }.getOrNull()
        val occupation = deceased.career.currentJob?.title
            ?: if (deceased.career.isRetired) "Retired" else null
        return AncestryEntry(
            generationNumber = deceased.generationNumber,
            characterName = deceased.name,
            countryCode = deceased.birthCountryCode,
            relocatedTo = deceased.relocationHistory,
            ageAtDeath = deceased.age,
            cause = mortalityEngine.gentleCauseLabel(cause),
            birthYear = deceased.birthYear,
            deathYear = deceased.currentCalendarYear(),
            peakNetWorth = peakNetWorth,
            finalNetWorth = finalNetWorth,
            childrenCount = deceased.family.count { it.relation == RelationType.CHILD },
            headlineOccupation = occupation,
            dominantTraits = deceased.traits.take(3),
            ribbonName = ribbonName,
            heirloomsHeldCount = deceased.assets.count { it.isHeirloom || it.type == AssetType.HEIRLOOM },
            estateAssetsHeldCount = deceased.assets.count { it.isFamilyEstate && !it.isHeirloom }
        )
    }

    /** Authoritative Generations Sustained leaderboard score for Play Games / profile display. */
    fun generationsSustainedScore(character: Character): Int = maxOf(
        character.generationNumber,
        character.ancestryHistory.maxOfOrNull { it.generationNumber } ?: 0,
        character.ancestryHistory.size
    ).coerceAtLeast(1)

    private fun transferPreservedAsset(
        asset: Asset,
        deceased: Character,
        heir: Person,
        nextGeneration: Int,
        currentYear: Int
    ): Asset {
        val seededOrigin = if (asset.provenance.isEmpty()) {
            listOf(
                HeirloomLoreCatalog.fallbackOriginEntry(asset).let { entry ->
                    if (entry.ownerName.isBlank()) entry.copy(ownerName = deceased.name) else entry
                }
            )
        } else {
            asset.provenance
        }
        val transferEntry = ProvenanceEntry(
            generation = nextGeneration,
            ownerName = heir.name,
            year = currentYear,
            countryCode = heir.countryCode,
            note = if (asset.isHeirloom) "Inherited family heirloom" else "Stewarded family estate"
        )
        return asset.copy(
            provenance = ProvenanceCap.append(seededOrigin, transferEntry),
            servicedThisYear = false
        )
    }

    private fun buildContestedWillSchedule(
        deceased: Character,
        heir: Person,
        siblings: List<Person>,
        customWill: Map<String, Int>?,
        settlement: EstateSettlement
    ): List<PendingScheduledEvent> {
        if (customWill == null) return emptyList()
        val threshold = EconomyScaler.scaleAmount(CONTESTED_WILL_MIN_ESTATE_KENYA, deceased.countryCode)
        if (settlement.distributableCash < threshold) return emptyList()
        val heirShare = customWill[heir.id] ?: 0
        val hasDispute = siblings.any { sibling ->
            sibling.alive && sibling.age >= 18 && (
                (customWill[sibling.id] ?: 0) == 0 ||
                    (heirShare - (customWill[sibling.id] ?: 0)) >= 40
                )
        }
        if (!hasDispute) return emptyList()
        return listOf(
            PendingScheduledEvent(
                eventId = CONTESTED_WILL_START_EVENT_ID,
                triggerAge = (heir.age + 1).coerceAtLeast(18),
                sourceEventId = "legacy_will_dispute",
                probability = 1.0f,
                hint = "An aggrieved relative may formally contest your parent's will."
            )
        )
    }

    /**
     * Asymmetric parent mapping: if the deceased was the father, the surviving spouse
     * becomes MOTHER; if the deceased was the mother, the surviving spouse becomes FATHER.
     */
    fun mapSurvivingParent(deceasedGender: Gender, family: List<Person>): Person? {
        val spouse = family.firstOrNull { it.relation == RelationType.SPOUSE && it.alive } ?: return null
        val parentType = when (deceasedGender) {
            Gender.MALE -> RelationType.MOTHER
            Gender.FEMALE -> RelationType.FATHER
        }
        return spouse.copy(
            relation = parentType,
            isMarried = false,
            dateOfPartnership = null
        )
    }

    /**
     * Heir's cash share: custom will percentage when valid, otherwise even split among living children.
     */
    fun calculateMoneyInheritance(
        deceased: Character,
        distributableCash: Int,
        heir: Person
    ): Int {
        val will = deceased.will?.takeIf { isValidWill(deceased, it) }
        if (will != null) {
            val familyTotal = will.filterKeys { it != WILL_CHARITY_KEY }.values.sum()
            if (familyTotal <= 0) return 0
            val percent = (will[heir.id] ?: 0).coerceAtLeast(0)
            return ((distributableCash.toLong() * percent) / familyTotal.toLong()).toInt().coerceAtLeast(0)
        }
        val livingChildren = deceased.family.count { person ->
            person.relation == RelationType.CHILD && person.alive
        }
        if (livingChildren <= 0) return 0
        return (distributableCash / livingChildren).coerceAtLeast(0)
    }

    private fun mapSiblingAfterInheritance(
        sibling: Person,
        deceased: Character,
        customWill: Map<String, Int>?
    ): Person {
        val asSibling = sibling.copy(relation = RelationType.SIBLING)
        if (customWill == null) return asSibling
        val share = customWill[sibling.id] ?: 0
        if (share > 0) return asSibling
        val grudgeMilestone = RelationshipMilestone.fromKind(
            age = sibling.age,
            kind = MilestoneKind.GRUDGE,
            subjectName = deceased.name
        )
        return asSibling.copy(
            relationshipLevel = clampRelationshipLevel(
                sibling.relationshipLevel - GRUDGE_RELATIONSHIP_PENALTY
            ),
            milestones = RelationshipMilestoneCap.trim(
                sibling.milestones + grudgeMilestone
            )
        )
    }

    private fun educationForAge(age: Int): EducationState = when {
        age < 6 -> EducationState(stage = SchoolStage.NONE)
        age < 14 -> EducationState(
            stage = SchoolStage.PRIMARY,
            currentGrade = (age - 5).coerceAtLeast(1)
        )
        age < 18 -> EducationState(
            stage = SchoolStage.SECONDARY,
            currentGrade = (age - 13).coerceAtLeast(1)
        )
        age < 22 -> EducationState(stage = SchoolStage.UNIVERSITY)
        else -> EducationState(stage = SchoolStage.GRADUATED)
    }

    companion object {
        const val MIN_HEIR_AGE = 16
        const val GRUDGE_RELATIONSHIP_PENALTY = 35
        const val WILL_CHARITY_KEY = "__CHARITY__"
        const val CONTESTED_WILL_START_EVENT_ID = "legacy_contested_will_1_summons"
        private const val CONTESTED_WILL_MIN_ESTATE_KENYA = 250_000
        private const val ESTATE_MEDICAL_BASE = 15_000
        private const val ESTATE_MEDICAL_PER_SEVERITY = 8_000
        private const val ESTATE_LEGAL_BASE = 20_000
        private const val ESTATE_LEGAL_PER_ARREST = 12_000
    }
}
