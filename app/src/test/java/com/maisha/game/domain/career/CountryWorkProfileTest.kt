package com.maisha.game.domain.career

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.CountryWorkProfileCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.ApprenticeshipSystem
import com.maisha.game.data.model.CountryWorkProfileListFile
import com.maisha.game.data.model.LifeEventList
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PublicSectorEntryRoute
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.EducationState
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.util.SerializationUtils
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CountryWorkProfileTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    private fun assetFile(rel: String): File = File("src/main/assets/$rel").let {
        if (it.exists()) it else File("app/src/main/assets/$rel")
    }

    @Test
    fun all15CountriesAndNeutralXX_haveCompleteWorkProfiles_andEveryCountryHas8RolesAnd10Events() {
        val profiles = CountryCatalog.allWorkProfiles()
        assertEquals(15, profiles.size)
        val xx = CountryCatalog.workProfileFor("ZZ")
        assertEquals("XX", xx.countryCode)
        assertNotEquals("KE", xx.countryCode)

        // Verify JSON asset parity with Kotlin catalog
        val jsonProfiles = json.decodeFromString<CountryWorkProfileListFile>(
            assetFile("data/careers/country_work_profiles.json").readText(Charsets.UTF_8)
        )
        assertEquals(16, jsonProfiles.profiles.size)
        assertEquals(CountryWorkProfileCatalog.allWithFallback().toSet(), jsonProfiles.profiles.toSet())

        // Load all events from EventRepository list and count local career events per country
        val allEvents = EventRepository.ALL_EVENT_ASSET_PATHS.flatMap { relPath ->
            json.decodeFromString<LifeEventList>(assetFile(relPath).readText(Charsets.UTF_8)).events
        }
        val universalIds = JobPool.universalJobsList.map { it.id }.toSet()

        CountryCatalog.all().forEach { country ->
            val localRoles = JobPool.getJobsForCountry(country.code).filter { it.id !in universalIds }
            assertTrue(
                "${country.code} expected >= 8 local distinctive roles, had ${localRoles.size}",
                localRoles.size >= 8
            )
            val localCareerEvents = allEvents.count { ev ->
                ev.restrictedToCountry == country.code &&
                    ("career" in ev.tags || "job" in ev.tags || "gig" in ev.tags)
            }
            assertTrue(
                "${country.code} expected >= 10 local career events, had $localCareerEvents",
                localCareerEvents >= 10
            )
        }
    }

    @Test
    fun kenyanAndGermanCharacters_experienceDistinctEntryRoutesApprenticeshipsAndCivilExams() {
        val rng = GameRandom.seeded(54_001L)
        val keProfile = CountryCatalog.workProfileFor("KE")
        val deProfile = CountryCatalog.workProfileFor("DE")

        assertEquals(PublicSectorEntryRoute.EXAM, keProfile.publicSectorEntryRoute)
        assertTrue(keProfile.informalEconomySharePct >= 60)
        assertEquals(ApprenticeshipSystem.DUAL_TRAINING, deProfile.apprenticeshipSystem)
        assertEquals(PublicSectorEntryRoute.INTERVIEW, deProfile.publicSectorEntryRoute)
        assertTrue(deProfile.noticeWeeks > keProfile.noticeWeeks)

        // Kenyan player: sits Public Service Board civil exam + tries informal M-Pesa shift
        val kenyan = TestFixtures.character(
            age = 22,
            countryCode = "KE",
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.9f),
            stats = Stats(smarts = 95, health = 85, happiness = 80, looks = 72, money = 200_000, karma = 70)
        )
        val (keAfterExam, _) = CountryWorkEngine.sitCivilServiceExam(kenyan, GameRandom.seeded(7L))
        assertTrue(keAfterExam.career.civilExamPassed)
        assertTrue(keAfterExam.hasConsequenceFlag("civil_service_passed"))

        val (keInformal, _) = CountryWorkEngine.workInformalRole(keAfterExam, rng = rng)
        assertTrue(keInformal.career.isInformalWork)
        assertTrue(keInformal.stats.money > keAfterExam.stats.money)

        // German player: enrolls in Dual Training (Ausbildung), finishes 2y -> earns trade certificate cleanly
        val german = TestFixtures.character(
            age = 19,
            countryCode = "DE",
            education = EducationState(stage = SchoolStage.SECONDARY, gpa = 3.4f),
            stats = Stats(smarts = 82, health = 88, happiness = 82, looks = 70, money = 120_000, karma = 72)
        )
        val (deEnrolled, _) = CountryWorkEngine.enrollCountryApprenticeship(german, TradeCertificate.ELECTRICAL_SYSTEMS)
        assertEquals(2, deEnrolled.career.activeApprenticeshipYearsRemaining)
        var deProgressed = CountryWorkEngine.tickCountryCareerSystemsYear(deEnrolled)
        assertEquals(1, deProgressed.career.activeApprenticeshipYearsRemaining)
        deProgressed = CountryWorkEngine.tickCountryCareerSystemsYear(deProgressed)
        assertTrue(deProgressed.career.apprenticeshipCompleted)
        assertTrue(TradeCertificate.ELECTRICAL_SYSTEMS in deProgressed.education.tradeCertificates)
    }

    @Test
    fun nigeriaNationalService_andOverseasContractRemittanceIntegrationWork() {
        val rng = GameRandom.seeded(54_002L)
        val homeMom = Person(
            id = "fam_mom",
            name = "Ngozi",
            relation = RelationType.MOTHER,
            age = 52,
            alive = true,
            relationshipLevel = 70
        )
        val nigerian = TestFixtures.character(
            age = 23,
            countryCode = "NG",
            family = listOf(homeMom),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.6f),
            stats = Stats(smarts = 86, health = 88, happiness = 80, looks = 72, money = 500_000, karma = 68)
        )
        val (afterNysc, nyscMsg) = CountryWorkEngine.completeNationalServiceYear(nigerian)
        assertTrue(nyscMsg.contains("NYSC"))
        assertTrue(afterNysc.career.nationalServiceCompleted)

        val (abroad, contractMsg) = CountryWorkEngine.startOverseasContract(afterNysc, hostCountryCode = "GB", rng = rng)
        assertTrue(contractMsg.contains("United Kingdom"))
        assertTrue(abroad.career.isOverseasContractActive)
        assertEquals("GB", abroad.countryCode)

        val remitRes = CountryWorkEngine.sendContractRemittance(abroad, amountInHostCurrency = 50_000, financeEngine = FinanceEngine())
        assertTrue(remitRes is FinanceEngine.RemittanceResult.Success)
        val postRemit = (remitRes as FinanceEngine.RemittanceResult.Success).character
        assertTrue(postRemit.finance.lifetimeRemittancesSent >= 50_000)

        // Notes doc exists cleanly for native review
        val notesFile = File("docs/CAREER_COUNTRY_NOTES.md").let {
            if (it.exists()) it else File("../docs/CAREER_COUNTRY_NOTES.md")
        }
        assertTrue(notesFile.isFile)
    }
}
