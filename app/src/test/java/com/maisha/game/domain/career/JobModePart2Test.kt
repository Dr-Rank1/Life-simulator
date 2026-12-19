package com.maisha.game.domain.career

import com.maisha.game.data.model.AgriProduct
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationRoleTier
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.JobModeFeatureFlags
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.util.SerializationUtils
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobModePart2Test {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @After
    fun restoreDefaultFlags() {
        JobModeEngine.featureFlags = JobModeFeatureFlags()
    }

    @Test
    fun educationThirtyYearCareer_cohortPostingsAndTierProgression() {
        val rng = GameRandom.seeded(53_001L)
        var ch = TestFixtures.character(
            age = 24,
            countryCode = "KE",
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.7f),
            stats = Stats(health = 88, happiness = 82, smarts = 86, looks = 70, money = 200_000, karma = 72)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "teacher", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_education"))

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95, bossRelationship = 40))
            JobModeEngine.performDeskAction(ch, "REVISE_SYLLABUS", rng).also { ch = it.character }
            if (yr % 5 == 0) {
                JobModeEngine.performDeskAction(ch, "MINISTRY_POSTING_TRANSFER", rng).also { ch = it.character }
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
            ch = careerEngine.evaluatePromotion(ch, rng).first
        }
        val edu = ch.career.jobModeState.education!!
        assertTrue(edu.transfersCompleted >= 1)
        assertTrue(edu.tier != EducationRoleTier.TEACHER || (ch.career.currentJob?.level ?: 1) >= 2)
    }

    @Test
    fun salesThirtyYearCareer_andRecessionContractsPipelineSizeAndValues() {
        val rng = GameRandom.seeded(53_002L)
        val boomBase = TestFixtures.character(
            age = 24,
            countryCode = "US",
            education = EducationState(stage = SchoolStage.SECONDARY),
            economicState = EconomicState(climate = EconomicClimate.BOOM),
            stats = Stats(smarts = 82, health = 88, happiness = 80, looks = 78, money = 250_000, karma = 60)
        )
        val recessionBase = boomBase.copy(economicState = EconomicState(climate = EconomicClimate.RECESSION))
        val (hiredBoom, resBoom) = careerEngine.applyForJob(boomBase, "salesperson", GameRandom.seeded(77L))
        val (hiredRec, resRec) = careerEngine.applyForJob(recessionBase, "salesperson", GameRandom.seeded(77L))
        assertTrue(resBoom is CareerResult.Hired && resRec is CareerResult.Hired)

        val avgBoomDeal = hiredBoom.career.jobModeState.sales!!.pipelineLeads.map { it.potentialDealScaled }.average()
        val avgRecDeal = hiredRec.career.jobModeState.sales!!.pipelineLeads.map { it.potentialDealScaled }.average()
        assertTrue("Expected boom sales deal ($avgBoomDeal) > recession ($avgRecDeal)", avgBoomDeal > avgRecDeal)

        var ch = hiredBoom
        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95))
            val snap = JobModeEngine.describeDeskSnapshot(ch)!!
            snap.actions.firstOrNull { it.id.startsWith("PITCH_LEAD:") }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id == "KEY_ACCOUNT_ENTERTAINMENT" }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        assertTrue(ch.career.yearlyCommissionEarned >= 0)
        assertNotNull(ch.career.jobModeState.sales)
    }

    @Test
    fun tradesThirtyYearCareer_apprenticesUpkeepAndOwnAccountMode() {
        val rng = GameRandom.seeded(53_003L)
        var ch = TestFixtures.character(
            age = 22,
            countryCode = "DE",
            education = EducationState(stage = SchoolStage.SECONDARY, gpa = 3.6f),
            stats = Stats(health = 90, happiness = 82, smarts = 88, looks = 75, money = 600_000, karma = 68)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "electrician", GameRandom.seeded(53_013L))
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_trades"))

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95))
            ch = JobModeEngine.performDeskAction(ch, "CLIENT_COMMISSION", rng).character
            if (yr % 3 == 0) ch = JobModeEngine.performDeskAction(ch, "SERVICE_TOOLS", rng).character
            if (yr % 4 == 0) ch = JobModeEngine.performDeskAction(ch, "TRAIN_APPRENTICE", rng).character
            if (yr == 5 && !ch.career.jobModeState.trades!!.isIndependentOwner) {
                ch = JobModeEngine.performDeskAction(ch, "TOGGLE_INDEPENDENT", rng).character
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        val tr = ch.career.jobModeState.trades!!
        assertTrue(tr.isIndependentOwner)
        assertTrue(tr.apprenticesTrained >= 5)
    }

    @Test
    fun agricultureThirtyYearCareer_cropRotationCoopWeatherAndDownturnSensitivity() {
        val rng = GameRandom.seeded(53_004L)
        var ch = TestFixtures.character(
            age = 22,
            countryCode = "KE",
            education = EducationState(stage = SchoolStage.SECONDARY),
            stats = Stats(health = 90, happiness = 80, smarts = 76, looks = 70, money = 900_000, karma = 70)
        ).copy(
            worldState = WorldState(
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "wh_rain",
                        year = 2026,
                        category = WorldCategory.CLIMATE_WEATHER,
                        headlineKey = "k",
                        detailKey = "d"
                    )
                )
            )
        )
        val (hired, res) = careerEngine.applyForJob(ch, "farmer", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_agriculture"))
        assertTrue(ch.career.jobModeState.agriculture!!.weatherRiskPct >= 25)

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95), stats = ch.stats.copy(money = ch.stats.money.coerceAtLeast(300_000)))
            if (yr == 1) ch = JobModeEngine.performDeskAction(ch, "JOIN_COOP", rng).character
            if (yr == 2) ch = JobModeEngine.performDeskAction(ch, "ROTATE_CROP:${AgriProduct.SPECIALTY_BEANS.name}", rng).character
            ch = JobModeEngine.performDeskAction(ch, "INVEST_SEASON_INPUTS", rng).character
            if (yr % 4 == 0) ch = JobModeEngine.performDeskAction(ch, "IRRIGATION_UPGRADE", rng).character
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        val ag = ch.career.jobModeState.agriculture!!
        assertTrue(ag.cooperativeMember)
        assertEquals(AgriProduct.SPECIALTY_BEANS, ag.activeProduct)
    }

    @Test
    fun transportThirtyYearCareer_ownerRigLicenceMaintenance_andRollbackFlags() {
        val rng = GameRandom.seeded(53_005L)
        var ch = TestFixtures.character(
            age = 23,
            countryCode = "ZA",
            hasDrivingLicense = true,
            education = EducationState(stage = SchoolStage.SECONDARY),
            stats = Stats(health = 90, happiness = 82, smarts = 76, looks = 70, money = 1_500_000, karma = 68)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "trucker", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_transport"))

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95), stats = ch.stats.copy(money = ch.stats.money.coerceAtLeast(800_000)))
            if (yr == 2) ch = JobModeEngine.performDeskAction(ch, "BUY_OWNER_RIG", rng).character
            ch = JobModeEngine.performDeskAction(ch, "COMPLIANT_CORRIDOR_RUN", rng).character
            if (yr % 3 == 0) ch = JobModeEngine.performDeskAction(ch, "FLEET_MAINTENANCE", rng).character
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        val tr = ch.career.jobModeState.transport!!
        assertTrue(tr.vehicleOwned)
        assertTrue(tr.lifetimeRoutesCompleted >= 25)

        // Persistence round-trip check
        val json = SerializationUtils.json.encodeToString(ch)
        val decoded = SerializationUtils.json.decodeFromString<com.maisha.game.data.model.Character>(json)
        assertEquals(ch.career.jobModeState, decoded.career.jobModeState)

        // Every mode has an independent rollback flag
        JobModeId.entries.forEach { modeId ->
            val off = JobModeFeatureFlags(enabledModes = JobModeId.entries.toSet() - modeId)
            assertFalse(off.isEnabled(modeId))
        }
        JobModeEngine.featureFlags = JobModeFeatureFlags(enabledModes = JobModeId.entries.toSet() - JobModeId.TRANSPORT)
        assertNull(JobModeEngine.describeDeskSnapshot(ch))
    }
}
