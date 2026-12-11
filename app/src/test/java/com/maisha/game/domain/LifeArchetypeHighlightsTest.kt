package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeArchetypeHighlightsTest {

    @Test
    fun scoreLifeHighlights_shortFourYearLife_fallsBackGracefully() {
        val toddler = TestFixtures.character(
            name = "Leo",
            age = 4,
            alive = false,
            countryCode = "JP",
            stats = Stats(health = 45, happiness = 82, smarts = 76, looks = 70, money = 0),
            family = listOf(
                Person(
                    id = "mom",
                    name = "Hana",
                    relation = RelationType.MOTHER,
                    age = 30,
                    relationshipLevel = 92
                )
            )
        ).copy(
            birthCountryCode = "JP",
            eventLog = listOf(
                "── Age 4 ──",
                "Started finger painting at nursery.",
                "── Age 2 ──",
                "Said first word clearly."
            )
        )

        val highlights = LifeArchetypeEngine.scoreLifeHighlights(toddler, netWorth = 0)
        assertTrue("Short life should still surface meaningful highlights", highlights.size in 2..5)
        assertTrue(highlights.any { it.titleKey == "highlight_title_family_bond" && it.detailArg == "Hana" })
        assertTrue(highlights.any { it.titleKey == "highlight_title_journal_moment" })
        // Ordered chronologically by age
        assertEquals(highlights.sortedBy { it.age }.map { it.age }, highlights.map { it.age })
    }

    @Test
    fun scoreLifeHighlights_fullFiveCategories_capturesEveryPillarAndCapsAtFive() {
        val spouse = Person(
            id = "sp1",
            name = "Elena",
            relation = RelationType.SPOUSE,
            age = 43,
            relationshipLevel = 90,
            isMarried = true,
            stage = RelationshipStage.MARRIED,
            milestones = listOf(
                RelationshipMilestone.fromKind(26, MilestoneKind.MARRIED, "Elena")
            )
        )
        val child = Person(
            id = "ch1",
            name = "Mateo",
            relation = RelationType.CHILD,
            age = 16,
            relationshipLevel = 88
        )
        val adult = TestFixtures.character(
            name = "Rafael",
            age = 45,
            alive = false,
            countryCode = "US",
            stats = Stats(health = 35, happiness = 72, smarts = 86, looks = 68, money = 450_000),
            education = EducationState(stage = SchoolStage.GRADUATED),
            career = CareerState(
                currentJob = TestFixtures.job(id = "eng_lead", title = "Senior Engineer", level = 5),
                yearsAtCurrentJob = 9,
                promotionsEarned = 3
            ),
            family = listOf(spouse, child),
            assets = listOf(
                Asset(
                    id = "home1",
                    type = AssetType.HOUSE,
                    name = "Lakeview Residence",
                    purchasePrice = 320_000,
                    currentValue = 500_000,
                    monthlyUpkeep = 800
                )
            ),
            criminalRecord = CriminalRecord(
                hasRecord = true,
                timesArrested = 1,
                lastArrestAge = 34,
                notoriety = 38
            ),
            doubleLife = DoubleLifeState(
                activeSecret = SecretIdentity(
                    type = SecretIdentityType.SHADOW_OPERATOR,
                    codename = "Nightjar",
                    coverStory = "Overtime Archive Auditing"
                )
            )
        ).copy(
            birthCountryCode = "US",
            unlockedMilestoneIds = listOf(
                MilestoneEngine.ID_AGE_18,
                MilestoneEngine.ID_GRADUATED,
                MilestoneEngine.ID_MARRIAGE,
                MilestoneEngine.ID_FIRST_CHILD,
                MilestoneEngine.ID_FIRST_HOME
            )
        )

        val highlights = LifeArchetypeEngine.scoreLifeHighlights(
            character = adult,
            netWorth = EconomyScaler.scaleAmount(2_000_000, "US"),
            maxCount = 5
        )
        assertEquals(5, highlights.size)
        val categories = highlights.map { it.category }.toSet()
        assertTrue(HighlightCategory.MARRIAGE in categories)
        assertTrue(HighlightCategory.CHILD in categories)
        assertTrue(HighlightCategory.CAREER in categories)
        assertTrue(HighlightCategory.CRIME in categories)
        assertTrue(HighlightCategory.BIG_MONEY in categories)
        // Sorted ascending by chronological age
        assertTrue(highlights.zipWithNext().all { (a, b) -> a.age <= b.age })
    }

    @Test
    fun scoreLifeHighlights_respectsZeroMaxCountAndExtractsMilestonePins() {
        val elder = TestFixtures.character(
            name = "Amara",
            age = 98,
            alive = false,
            countryCode = "KE",
            family = listOf(
                Person(
                    id = "sp",
                    name = "Juma",
                    relation = RelationType.SPOUSE,
                    age = 95,
                    isMarried = true,
                    stage = RelationshipStage.MARRIED,
                    dateOfPartnership = 28
                ),
                Person(
                    id = "kid1",
                    name = "Nia",
                    relation = RelationType.CHILD,
                    age = 68
                )
            ),
            politics = PoliticalState(currentOffice = PoliticalOffice.GOVERNOR),
            generationNumber = 3
        ).copy(
            birthCountryCode = "KE",
            unlockedMilestoneIds = listOf(
                MilestoneEngine.ID_AGE_18,
                MilestoneEngine.ID_MARRIAGE,
                MilestoneEngine.ID_FIRST_CHILD,
                MilestoneEngine.ID_AGE_50,
                MilestoneEngine.ID_AGE_75,
                MilestoneEngine.ID_WEALTHY
            ),
            yearSnapshots = listOf(
                YearSnapshot(age = 20, netWorth = 20_000, cash = 15_000, health = 92, happiness = 80, smarts = 74),
                YearSnapshot(age = 55, netWorth = 5_400_000, cash = 900_000, health = 74, happiness = 86, smarts = 88),
                YearSnapshot(age = 98, netWorth = 7_500_000, cash = 1_500_000, health = 22, happiness = 79, smarts = 82)
            )
        )

        assertTrue(LifeArchetypeEngine.scoreLifeHighlights(elder, maxCount = 0).isEmpty())

        val pins = LifeArchetypeEngine.extractMilestonePins(elder)
        assertEquals(6, pins.size)
        assertEquals(18, pins.first { it.milestoneId == MilestoneEngine.ID_AGE_18 }.age)
        assertEquals(28, pins.first { it.milestoneId == MilestoneEngine.ID_MARRIAGE }.age)
        assertEquals(30, pins.first { it.milestoneId == MilestoneEngine.ID_FIRST_CHILD }.age)
        assertEquals(50, pins.first { it.milestoneId == MilestoneEngine.ID_AGE_50 }.age)
        assertEquals(55, pins.first { it.milestoneId == MilestoneEngine.ID_WEALTHY }.age)
        assertEquals(75, pins.first { it.milestoneId == MilestoneEngine.ID_AGE_75 }.age)

        val curve = LifeArchetypeEngine.buildLifeCurve(elder, currentNetWorth = 7_500_000)
        assertEquals(3, curve.size)
        assertEquals(listOf(20, 55, 98), curve.map { it.age })
    }

    @Test
    fun buildLifeCurve_emptySnapshots_synthesizesGracefulShortCurve() {
        val toddler = TestFixtures.character(
            age = 4,
            alive = false,
            stats = Stats(health = 40, happiness = 60, smarts = 75, looks = 70, money = 500)
        )
        val curve = LifeArchetypeEngine.buildLifeCurve(toddler, currentNetWorth = 500)
        assertTrue(curve.size >= 3)
        assertEquals(0, curve.first().age)
        assertEquals(4, curve.last().age)
        assertEquals(40, curve.last().health)
        assertEquals(60, curve.last().happiness)
        assertEquals(500, curve.last().netWorth)
    }
}
