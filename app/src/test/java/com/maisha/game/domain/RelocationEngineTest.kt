package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.VisaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelocationEngineTest {

    private val engine = RelocationEngine()

    @Test
    fun `relocate switches country and clears current job`() {
        val character = Character(
            name = "Test",
            age = 25,
            gender = Gender.MALE,
            stats = Stats(health = 80, happiness = 70, smarts = 60, looks = 50, money = 10_000),
            birthYear = 2000,
            countryCode = "KE",
            birthCountryCode = "KE",
            career = CareerState(
                currentJob = Job(
                    id = "matatu_conductor",
                    title = "Matatu Conductor",
                    minEducation = SchoolStage.SECONDARY,
                    baseSalary = 180_000
                ),
                yearsAtCurrentJob = 2
            )
        )

        val canada = CountryCatalog.getCountry("CA")
        val relocated = engine.relocate(character, canada)

        assertEquals("CA", relocated.countryCode)
        assertEquals("KE", relocated.birthCountryCode)
        assertEquals(1, relocated.relocationCount)
        assertEquals(listOf("CA"), relocated.relocationHistory)
        assertEquals(25, relocated.lastRelocationAge)
        assertNull(relocated.career.currentJob)
        assertTrue(relocated.career.jobHistory.contains("Matatu Conductor"))
        assertTrue(relocated.stats.happiness < character.stats.happiness)
    }

    @Test
    fun `hasRelocated is false when birth and current country match`() {
        val character = baseCharacter()
        assertFalse(engine.hasRelocated(character))
    }

    @Test
    fun `getRelocationOpportunities excludes current country`() {
        val character = baseCharacter().copy(countryCode = "KE", birthCountryCode = "KE")
        val opportunities = engine.getRelocationOpportunities(character)
        assertTrue(opportunities.isNotEmpty())
        assertTrue(opportunities.none { it.code == "KE" })
    }

    @Test
    fun `shouldOfferRelocation false when under minimum age`() {
        val character = baseCharacter().copy(age = 17)
        assertFalse(engine.shouldOfferRelocation(character, emptySet()))
    }

    @Test
    fun `shouldOfferRelocation false when incarcerated`() {
        val character = baseCharacter().copy(
            age = 30,
            criminalRecord = com.maisha.game.data.model.CriminalRecord(
                currentlyIncarcerated = true,
                yearsRemaining = 2
            )
        )
        assertFalse(engine.shouldOfferRelocation(character, emptySet()))
    }

    @Test
    fun `shouldOfferRelocation false when opportunity event already triggered`() {
        val character = baseCharacter().copy(age = 30)
        val eventId = engine.relocationOpportunityEventId(character.relocationCount)
        assertFalse(engine.shouldOfferRelocation(character, setOf(eventId)))
    }

    @Test
    fun `shouldOfferRelocation false when moved too recently`() {
        val character = baseCharacter().copy(
            age = 30,
            relocationCount = 1,
            lastRelocationAge = 28
        )
        assertFalse(engine.shouldOfferRelocation(character, emptySet()))
    }

    @Test
    fun relocate_resetsYearsInCurrentCountryToZero() {
        val character = baseCharacter().copy(
            age = 30,
            yearsInCurrentCountry = 8,
            countryCode = "KE",
            birthCountryCode = "KE"
        )
        val canada = CountryCatalog.getCountry("CA")
        val relocated = engine.relocate(character, canada)
        assertEquals(0, relocated.yearsInCurrentCountry)
    }

    @Test
    fun relocate_requiresVisaIfNoCitizenshipHeld() {
        val character = baseCharacter().copy(
            countryCode = "KE",
            birthCountryCode = "KE",
            citizenships = listOf("KE")
        )
        val canada = CountryCatalog.getCountry("CA")
        val relocated = engine.relocate(character, canada)

        assertEquals("CA", relocated.countryCode)
        assertEquals(VisaType.TOURIST, relocated.currentVisa)
        assertTrue(relocated.visaYearsRemaining > 0)
        assertFalse(relocated.holdsCitizenship("CA"))
    }

    @Test
    fun relocate_noVisaWhenCitizenOfDestination() {
        val character = baseCharacter().copy(
            countryCode = "KE",
            birthCountryCode = "KE",
            citizenships = listOf("KE", "CA")
        )
        val canada = CountryCatalog.getCountry("CA")
        val relocated = engine.relocate(character, canada)

        assertEquals("CA", relocated.countryCode)
        assertNull(relocated.currentVisa)
        assertEquals(0, relocated.visaYearsRemaining)
    }

    @Test
    fun tick_triggersDeportationWhenVisaExpires() {
        val character = baseCharacter().copy(
            age = 30,
            countryCode = "CA",
            birthCountryCode = "KE",
            citizenships = listOf("KE"),
            currentVisa = VisaType.TOURIST,
            visaYearsRemaining = 1,
            yearsInCurrentCountry = 2
        )
        val result = engine.tickImmigrationYear(character)

        assertTrue(result.deported)
        assertEquals("KE", result.character.countryCode)
        assertNull(result.character.currentVisa)
        assertEquals(0, result.character.visaYearsRemaining)
        assertTrue(result.deportationMessage!!.contains("deported", ignoreCase = true))
    }

    @Test
    fun careerEngine_appliesCultureShockPenaltyToExpatJobSeekers() {
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
        val base = TestFixtures.character(
            age = 28,
            countryCode = "KE",
            stats = Stats(smarts = 70, happiness = 70, health = 80, looks = 60, money = 50_000),
            education = com.maisha.game.data.model.EducationState(
                stage = SchoolStage.GRADUATED,
                gpa = 3.2f
            )
        )
        val native = base.copy(
            birthCountryCode = "KE",
            yearsInCurrentCountry = 1
        )
        val expat = base.copy(
            countryCode = "CA",
            birthCountryCode = "KE",
            yearsInCurrentCountry = 1
        )
        assertTrue(careerEngine.isCultureShockActive(expat))
        assertFalse(careerEngine.isCultureShockActive(native))
        assertTrue(
            careerEngine.hireSuccessChance(expat) <=
                careerEngine.hireSuccessChance(native) - 0.09f
        )
    }

    @Test
    fun `canRelocate checks age and incarceration constraints`() {
        val child = baseCharacter().copy(age = 15)
        assertFalse(engine.canRelocate(child))

        val prisoner = baseCharacter().copy(
            age = 24,
            criminalRecord = com.maisha.game.data.model.CriminalRecord(currentlyIncarcerated = true)
        )
        assertFalse(engine.canRelocate(prisoner))

        val freeAdult = baseCharacter().copy(age = 24)
        assertTrue(engine.canRelocate(freeAdult))
    }

    @Test
    fun `relocate with chargeFee deducts flight logistics fee`() {
        val character = baseCharacter().copy(
            age = 26,
            stats = Stats(money = 500_000, happiness = 80, health = 80, smarts = 70, looks = 60),
            countryCode = "KE"
        )
        val fee = engine.relocationFee(character)
        assertTrue("Relocation flight fee should be greater than zero", fee > 0)
        assertTrue("Character should afford relocation", engine.canAffordRelocation(character))

        val target = CountryCatalog.getCountry("US")
        val moved = engine.relocate(character, target, chargeFee = true)

        assertEquals("US", moved.countryCode)
        assertEquals(600, moved.finance.creditScore)
        assertTrue(moved.eventLog.first().contains("flight and relocation logistics"))
    }

    @Test
    fun `naturalizationProgress and yearsUntilNaturalization compute accurate milestones`() {
        val expatEarly = baseCharacter().copy(
            countryCode = "GB",
            birthCountryCode = "KE",
            yearsInCurrentCountry = 2
        )
        val (servedEarly, needed) = engine.naturalizationProgress(expatEarly)
        assertEquals(2, servedEarly)
        assertEquals(5, needed)
        assertEquals(3, engine.yearsUntilNaturalization(expatEarly))

        val expatMature = expatEarly.copy(yearsInCurrentCountry = 6)
        val (servedMature, _) = engine.naturalizationProgress(expatMature)
        assertEquals(5, servedMature)
        assertEquals(0, engine.yearsUntilNaturalization(expatMature))
    }

    @Test
    fun `pppRateComparison formats valid exchange description`() {
        val rateDesc = engine.pppRateComparison("KE", "US")
        assertTrue(rateDesc.contains("KES"))
        assertTrue(rateDesc.contains("USD"))
    }

    private fun baseCharacter() = TestFixtures.character(age = 22, countryCode = "KE")
}
