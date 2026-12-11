package com.maisha.game.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.ProvenanceEntry
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.UniversityMajor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LegacyDeepeningTest {

    private val financeEngine = FinanceEngine()
    private val mortalityEngine = MortalityEngine()
    private val socialEcosystemEngine = SocialEcosystemEngine(financeEngine)
    private val legacyEngine = LegacyEngine(mortalityEngine, financeEngine, socialEcosystemEngine, WorldEngine())
    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
    private val educationEngine = EducationEngine(RelocationEngine())
    private val relationshipEngine = RelationshipEngine(financeEngine)
    private val businessEngine = BusinessEngine(financeEngine)

    @Test
    fun fourGenerationDynasty_preservesEstateHeirloomsPerksCharityTaxAndContestedWill() {
        val equippedPerks = listOf(
            FamilyPerkCatalog.ID_OLD_MONEY,
            FamilyPerkCatalog.ID_ESTATE_STEWARDS,
            FamilyPerkCatalog.ID_ARTISAN_PATRONAGE,
            FamilyPerkCatalog.ID_SCHOLARLY_LINEAGE // 4th perk must be capped at 3
        )
        val initialFounder = FamilyPerkCatalog.applyStartingPerks(
            character = Character(
                name = "Haruto Tanaka",
                age = 34,
                gender = Gender.MALE,
                stats = Stats(health = 85, happiness = 80, smarts = 82, looks = 72, money = 35_000_000),
                birthYear = 1950,
                alive = true,
                countryCode = "JP",
                birthCountryCode = "JP",
                generationNumber = 1,
                traits = listOf("PERFECTIONIST", "FRUGAL")
            ),
            perkIds = equippedPerks,
            isNewFounderLife = true
        )
        assertEquals(3, initialFounder.activeFamilyPerkIds.size)

        // Acquire heirloom, purchasable land, home, and disposable vehicle
        var gen1 = financeEngine.grantHeirloom(initialFounder, "heirloom_pocket_watch", GameRandom.seeded(11L))
        val landBuy = financeEngine.purchaseAsset(gen1, "land_heritage_farm", GameRandom.seeded(12L))
        assertTrue(landBuy is PurchaseResult.Success)
        gen1 = (landBuy as PurchaseResult.Success).character

        val homeBuy = financeEngine.purchaseAsset(gen1, "house_suburban", GameRandom.seeded(13L))
        assertTrue(homeBuy is PurchaseResult.Success)
        gen1 = (homeBuy as PurchaseResult.Success).character

        val carBuy = financeEngine.purchaseAsset(gen1, "car_sedan_used", GameRandom.seeded(14L))
        assertTrue(carBuy is PurchaseResult.Success)
        gen1 = (carBuy as PurchaseResult.Success).character

        val farmId = gen1.assets.first { it.type == AssetType.LAND }.id
        val manorId = gen1.assets.first { it.type == AssetType.HOUSE }.id
        gen1 = financeEngine.designateFamilyEstate(gen1, farmId)
        gen1 = financeEngine.designateFamilyEstate(gen1, manorId)

        // Start a family business in Gen 1
        val bizRes = businessEngine.startBusiness(
            character = gen1,
            name = "Tanaka Precision Works",
            industry = BusinessIndustry.TECH,
            initialInvestment = financeEngine.effectivePurchasePrice(
                gen1,
                AssetCatalog.findById("house_suburban")!!
            ).coerceAtLeast(businessEngine.minInvestment(gen1)),
            rng = GameRandom.seeded(15L)
        )
        assertTrue(bizRes is BusinessResult.Success)
        gen1 = (bizRes as BusinessResult.Success).character

        // Add primary heir + disinherited adult sibling -> triggers custom will + charity + estate tax + contested will
        val gen2Heir = Person(
            id = "g2_heir",
            name = "Kenji Tanaka",
            relation = RelationType.CHILD,
            gender = Gender.MALE,
            age = 24,
            alive = true,
            relationshipLevel = 88,
            countryCode = "JP"
        )
        val gen2Disinherited = Person(
            id = "g2_sib",
            name = "Mika Tanaka",
            relation = RelationType.CHILD,
            gender = Gender.FEMALE,
            age = 22,
            alive = true,
            relationshipLevel = 76,
            countryCode = "JP"
        )
        gen1 = gen1.copy(
            age = 76,
            alive = false,
            eventLog = listOf("::DEATH:OLD_AGE::Passed away peacefully."),
            family = listOf(gen2Heir, gen2Disinherited),
            will = mapOf(
                gen2Heir.id to 80,
                gen2Disinherited.id to 0,
                LegacyEngine.WILL_CHARITY_KEY to 20
            )
        )

        assertTrue(legacyEngine.isValidWill(gen1, gen1.will!!))
        val settlementWithCharity = legacyEngine.calculateEstateSettlement(gen1)
        assertTrue("Charity share should be deducted tax-free", settlementWithCharity.charityAmount > 0)
        assertTrue("Japan estate above exemption should pay estate duty", settlementWithCharity.estateTaxAmount > 0)
        assertTrue("Preserved estate holdings reported", settlementWithCharity.preservedEstateValue > 0)

        // Verify charity reduces estate tax burden compared to 0% charity
        val noCharityTax = legacyEngine.calculateEstateSettlement(
            gen1.copy(will = mapOf(gen2Heir.id to 100, gen2Disinherited.id to 0))
        ).estateTaxAmount
        assertTrue("Charitable bequest should lower taxable estate duty", settlementWithCharity.estateTaxAmount < noCharityTax)

        // Transition Gen 1 -> Gen 2
        var gen2 = legacyEngine.createLegacyCharacter(gen1, gen2Heir, GameRandom.seeded(21L))
        assertEquals(2, gen2.generationNumber)
        assertEquals(1, gen2.ancestryHistory.size)
        assertTrue("Watch heirloom preserved", gen2.assets.any { it.catalogId == "heirloom_pocket_watch" })
        assertTrue("Designated LAND preserved", gen2.assets.any { it.type == AssetType.LAND && it.isFamilyEstate })
        assertTrue("Designated HOUSE preserved", gen2.assets.any { it.type == AssetType.HOUSE && it.isFamilyEstate })
        assertFalse("Undesignated CAR must be liquidated", gen2.assets.any { it.type == AssetType.CAR })
        assertTrue(
            "Disinherited sibling holds GRUDGE",
            gen2.family.first { it.id == gen2Disinherited.id }.milestones.any { it.kind == MilestoneKind.GRUDGE.name }
        )
        assertTrue(
            "Contested will event scheduled",
            gen2.pendingEvents.any { it.eventId == LegacyEngine.CONTESTED_WILL_START_EVENT_ID }
        )
        assertEquals("Haruto Tanaka", gen2.businesses.single().founderName)
        assertEquals(1, gen2.businesses.single().founderGeneration)
        assertTrue(gen2.businesses.single().lineageHistory.size >= 2)
        assertEquals(gen1.activeFamilyPerkIds, gen2.activeFamilyPerkIds)

        // Transition Gen 2 -> Gen 3 -> Gen 4
        val gen3Heir = Person(
            id = "g3_heir",
            name = "Sora Tanaka",
            relation = RelationType.CHILD,
            gender = Gender.FEMALE,
            age = 26,
            alive = true,
            relationshipLevel = 84,
            countryCode = "JP"
        )
        gen2 = gen2.copy(
            age = 81,
            alive = false,
            eventLog = listOf("::DEATH:OLD_AGE::Passed away peacefully."),
            family = gen2.family + gen3Heir
        )
        var gen3 = legacyEngine.createLegacyCharacter(gen2, gen3Heir, GameRandom.seeded(31L))
        assertEquals(3, gen3.generationNumber)

        val gen4Heir = Person(
            id = "g4_heir",
            name = "Ren Tanaka",
            relation = RelationType.CHILD,
            gender = Gender.MALE,
            age = 21,
            alive = true,
            relationshipLevel = 90,
            countryCode = "JP"
        )
        gen3 = gen3.copy(
            age = 79,
            alive = false,
            eventLog = listOf("::DEATH:OLD_AGE::Passed away peacefully."),
            family = gen3.family + gen4Heir
        )
        val gen4 = legacyEngine.createLegacyCharacter(gen3, gen4Heir, GameRandom.seeded(41L))

        assertEquals(4, gen4.generationNumber)
        assertEquals(4, legacyEngine.generationsSustainedScore(gen4))
        assertEquals(3, gen4.ancestryHistory.size)
        val heirloomGen4 = gen4.assets.first { it.catalogId == "heirloom_pocket_watch" }
        assertEquals(4, heirloomGen4.provenance.size)
        assertEquals(1, heirloomGen4.provenance.first().generation)
        assertEquals(4, heirloomGen4.provenance.last().generation)
        assertEquals("Ren Tanaka", heirloomGen4.provenance.last().ownerName)
        assertEquals(4, gen4.businesses.single().lineageHistory.size)

        val records = DynastyHallAnalyzer.summarizeRecords(gen4, financeEngine.calculateNetWorth(gen4))
        assertEquals(4, records.totalGenerationsRecorded)
        assertNotNull(records.richestAncestor)
        assertEquals(81, records.longestLived?.metricValue)
        assertEquals(2, records.mostChildren?.metricValue)
    }

    @Test
    fun countrySpecificEstateTax_variesAcrossCountries_andPerksGrantRelief() {
        val perksNone = emptyList<String>()
        val perksStewards = listOf(FamilyPerkCatalog.ID_ESTATE_STEWARDS)
        val estate = 15_000_000
        val jpTax = EstateTaxCatalog.calculateTax(estate, "JP", perksNone)
        val keTax = EstateTaxCatalog.calculateTax(estate, "KE", perksNone)
        val inTax = EstateTaxCatalog.calculateTax(estate, "IN", perksNone)
        val jpWithStewards = EstateTaxCatalog.calculateTax(estate, "JP", perksStewards)

        assertTrue("Japan top rate exceeds Kenya ($jpTax vs $keTax)", jpTax > keTax)
        assertTrue("Kenya exceeds India exemption-adjusted duty ($keTax vs $inTax)", keTax > inTax)
        assertTrue("Estate Stewards perk reduces estate tax", jpWithStewards < jpTax)
    }

    @Test
    fun sixteenHeirloomsAndPerks_applyBoundedSinglePassMechanics() {
        val catalogHeirlooms = AssetCatalog.getHeirloomAssets()
        assertTrue("Expect 12..20 heirlooms (actual=${catalogHeirlooms.size})", catalogHeirlooms.size in 12..20)
        assertEquals(catalogHeirlooms.size, HeirloomLoreCatalog.SPECS.size)
        catalogHeirlooms.forEach { item ->
            assertNotNull("Missing LoreSpec for ${item.id}", HeirloomLoreCatalog.specFor(item.id))
        }

        val stackedCharacter = Character(
            name = "Amina Mwangi",
            age = 21,
            gender = Gender.FEMALE,
            stats = Stats(health = 80, happiness = 75, smarts = 70, looks = 70, money = 2_000_000),
            birthYear = 2005,
            countryCode = "KE",
            education = EducationState(stage = SchoolStage.UNIVERSITY, gpa = 3.2f),
            activeFamilyPerkIds = listOf(
                FamilyPerkCatalog.ID_SCHOLARLY_LINEAGE,
                FamilyPerkCatalog.ID_ESTATE_STEWARDS,
                FamilyPerkCatalog.ID_MODEST_SCHOLARSHIP
            ),
            assets = catalogHeirlooms.mapIndexed { idx, cat ->
                com.maisha.game.domain.TestFixtures.asset(
                    id = "h_$idx",
                    catalogId = cat.id,
                    type = AssetType.HEIRLOOM,
                    isHeirloom = true,
                    currentValue = cat.purchasePrice
                )
            }
        )

        val aggBuff = HeirloomLoreCatalog.modifiersFor(stackedCharacter)
        assertEquals(HeirloomLoreCatalog.MAX_LUCK_NUDGE, aggBuff.luckNudge, 0.001f)
        assertEquals(HeirloomLoreCatalog.MAX_CAREER_BONUS, aggBuff.careerBonus, 0.001f)
        assertEquals(HeirloomLoreCatalog.MAX_STUDY_SMARTS, aggBuff.studySmartsBonus)
        assertTrue(aggBuff.relationshipDecayDelta >= HeirloomLoreCatalog.MAX_REL_DECAY_RELIEF)

        val baseline = stackedCharacter.copy(assets = emptyList(), activeFamilyPerkIds = emptyList())
        val buffedHire = careerEngine.hireSuccessChance(stackedCharacter, jobId = "teacher")
        val baseHire = careerEngine.hireSuccessChance(baseline, jobId = "teacher")
        assertTrue("Heirloom + perk career boost increases hire chance", buffedHire > baseHire)

        val studied = educationEngine.applyStudyEffort(stackedCharacter.copy(age = 15, education = EducationState(stage = SchoolStage.SECONDARY, currentGrade = 1, gpa = 3.0f)), StudyEffort.HARD, rng = GameRandom.seeded(9L))
        val studiedBase = educationEngine.applyStudyEffort(baseline.copy(age = 15, education = EducationState(stage = SchoolStage.SECONDARY, currentGrade = 1, gpa = 3.0f)), StudyEffort.HARD, rng = GameRandom.seeded(9L))
        assertTrue("Scholarly heirloom/perk improves GPA", studied.education.gpa > studiedBase.education.gpa)

        // Purchase newly added purchasable antique heirloom & LAND plot cleanly
        val rich = Character(
            name = "Bram Vermeer",
            age = 30,
            gender = Gender.MALE,
            stats = Stats(money = 10_000_000),
            birthYear = 1996,
            countryCode = "NL",
            generationNumber = 2
        )
        val boughtCompass = financeEngine.purchaseAsset(rich, "heirloom_bronze_compass", GameRandom.seeded(5L))
        assertTrue(boughtCompass is PurchaseResult.Success)
        val compassChar = (boughtCompass as PurchaseResult.Success).character
        assertTrue(compassChar.assets.single().isHeirloom)
        assertEquals(2, compassChar.assets.single().generationAcquired)

        val tuitionDiscount = (educationEngine.tuitionForMajor(UniversityMajor.BUSINESS, "KE") *
            FamilyPerkCatalog.modifiersFor(stackedCharacter).tuitionMultiplier).toInt()
        assertTrue(tuitionDiscount < educationEngine.tuitionForMajor(UniversityMajor.BUSINESS, "KE"))
    }

    @Test
    fun familyCrestResolver_deterministicallyEvolvesFromGeneration1To6() {
        val gen1 = FamilyCrestResolver.resolve(
            fullName = "Zuri Adebayo",
            dominantTraits = listOf("QUICK_LEARNER", "LUCKY"),
            generationCount = 1
        )
        val gen1Copy = FamilyCrestResolver.resolve(
            fullName = "Zuri Adebayo",
            dominantTraits = listOf("QUICK_LEARNER", "LUCKY"),
            generationCount = 1
        )
        val gen6 = FamilyCrestResolver.resolve(
            fullName = "Amara Adebayo",
            dominantTraits = listOf("QUICK_LEARNER", "LUCKY"),
            generationCount = 6
        )

        assertEquals(gen1, gen1Copy)
        assertEquals("Adebayo", gen1.surname)
        assertEquals(gen1.shieldShape, gen6.shieldShape)
        assertEquals(gen1.division, gen6.division)
        assertEquals(1, gen1.evolutionTier)
        assertEquals(null, gen1.secondaryCharge)
        assertEquals(5, gen6.evolutionTier)
        assertNotNull(gen6.secondaryCharge)
    }

    @Test
    fun metaBonusRepository_awardsLegacyPointsIdempotently_andEnforcesMax3ActivePerks() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = MetaBonusRepository(context)
        repo.grantLegacyPointsForTesting(0) // initializes file if needed

        val earnedFirst = repo.recordDeathLegacyProgress("death_gen1_1", pointsEarned = 140, generationsSustained = 1)
        assertEquals(140, earnedFirst)
        val dupCall = repo.recordDeathLegacyProgress("death_gen1_1", pointsEarned = 140, generationsSustained = 1)
        assertEquals(0, dupCall)

        val earnedSecond = repo.recordDeathLegacyProgress("death_gen2_1", pointsEarned = 180, generationsSustained = 2)
        assertEquals(180, earnedSecond)

        assertTrue(repo.unlockPerk(FamilyPerkCatalog.ID_OLD_MONEY))
        assertTrue(repo.unlockPerk(FamilyPerkCatalog.ID_SCHOLARLY_LINEAGE))
        assertTrue(repo.unlockPerk(FamilyPerkCatalog.ID_VITAL_CONSTITUTION))
        assertTrue(repo.unlockPerk(FamilyPerkCatalog.ID_CHARMING_HOUSE))

        val snap = repo.getLegacyPerksSnapshot()
        assertEquals(3, snap.activePerkIds.size)
        assertEquals(2, snap.maxGenerationsSustained)

        // Attempting to equip 4th perk while 3 are active must be rejected
        assertFalse(repo.toggleActivePerk(FamilyPerkCatalog.ID_CHARMING_HOUSE))

        // Unequip one, then equip Charming House
        assertTrue(repo.toggleActivePerk(FamilyPerkCatalog.ID_SCHOLARLY_LINEAGE))
        assertTrue(repo.toggleActivePerk(FamilyPerkCatalog.ID_CHARMING_HOUSE))
        val updated = repo.getLegacyPerksSnapshot()
        assertEquals(3, updated.activePerkIds.size)
        assertTrue(FamilyPerkCatalog.ID_CHARMING_HOUSE in updated.activePerkIds)
    }
}
