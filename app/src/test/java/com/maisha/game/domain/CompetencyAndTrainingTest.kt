package com.maisha.game.domain

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.TrainingActionType
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.TrainingFailure
import com.maisha.game.domain.career.TrainingResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CompetencyAndTrainingTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @Test
    fun seedingFromEducationAptitudesTraitsSkills_producesSensibleDistinctProfiles() {
        val coder = TestFixtures.character(
            age = 24,
            stats = Stats(smarts = 86, health = 72),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                gpa = 3.8f,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE,
                childhoodAptitude = ChildhoodAptitude.TECH_TINKERING,
                aptitudeScore = 70
            ),
            skills = listOf(SkillProgress(SkillType.PROGRAMMING, 80))
        ).copy(traits = listOf("QUICK_LEARNER", "PERFECTIONIST"))
        val empathicSales = TestFixtures.character(
            age = 24,
            stats = Stats(smarts = 74, health = 78, looks = 85),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                gpa = 3.4f,
                universityMajor = UniversityMajor.BUSINESS,
                childhoodAptitude = ChildhoodAptitude.STREET_HUSTLE,
                aptitudeScore = 70
            )
        ).copy(traits = listOf("SMOOTH_TALKER", "CHARISMATIC"))

        val coderComps = CompetencyEngine.seedCompetencies(coder)
        val salesComps = CompetencyEngine.seedCompetencies(empathicSales)

        assertTrue(coderComps.getValue(CompetencyType.TECHNICAL) > salesComps.getValue(CompetencyType.TECHNICAL) + 15)
        assertTrue(salesComps.getValue(CompetencyType.SALES) > coderComps.getValue(CompetencyType.SALES) + 15)
        assertTrue(salesComps.getValue(CompetencyType.FINANCE) > coderComps.getValue(CompetencyType.FINANCE))
    }

    @Test
    fun differentCompetencies_causeDifferentPerformanceAndHiringInSameRole() {
        val role = DefaultCareerGraphCatalog.roleById("tech_software_l2")!!
        val strongFitChar = TestFixtures.character(
            age = 25,
            countryCode = "US",
            stats = Stats(smarts = 75, happiness = 75, health = 75),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.5f),
            career = CareerState(
                roleId = role.id,
                pathId = role.pathId,
                industryId = "technology",
                currentJob = TestFixtures.job(id = "software_developer", level = 2, baseSalary = 250_000, performanceScore = 60),
                performance = 60f,
                competencies = CompetencyType.entries.associateWith {
                    if (it == CompetencyType.TECHNICAL || it == CompetencyType.ANALYTICAL) 92 else 68
                },
                competenciesSeeded = true
            )
        )
        val weakFitChar = strongFitChar.copy(
            career = strongFitChar.career.copy(
                competencies = CompetencyType.entries.associateWith {
                    if (it == CompetencyType.TECHNICAL || it == CompetencyType.ANALYTICAL) 18 else 30
                },
                competenciesSeeded = true
            )
        )

        val strongFit = CompetencyEngine.computeRoleFit(strongFitChar, role)
        val weakFit = CompetencyEngine.computeRoleFit(weakFitChar, role)
        assertTrue("Strong fit ${strongFit.fitScore} should exceed weak ${weakFit.fitScore}", strongFit.fitScore > weakFit.fitScore + 25)
        assertTrue("Weak fit should expose missing gaps", weakFit.gaps.isNotEmpty())

        val rngStrong = GameRandom.seeded(100L)
        val rngWeak = GameRandom.seeded(100L)
        val afterStrong = careerEngine.workYear(strongFitChar, WorkEffort.NORMAL, rngStrong)
        val afterWeak = careerEngine.workYear(weakFitChar, WorkEffort.NORMAL, rngWeak)

        assertTrue(
            "Strong fit performance (${afterStrong.career.performance}) should exceed weak (${afterWeak.career.performance})",
            afterStrong.career.performance > afterWeak.career.performance
        )
    }

    @Test
    fun trainingVisiblyChangesPromotionReadiness_respectsDiminishingReturnsAndCaps() {
        val role = DefaultCareerGraphCatalog.roleById("tech_software_l3")!!
        var candidate = TestFixtures.character(
            age = 27,
            countryCode = "US",
            stats = Stats(smarts = 75, happiness = 72, health = 80, money = 200_000),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.5f),
            career = CareerState(
                roleId = role.id,
                pathId = role.pathId,
                industryId = "technology",
                currentJob = TestFixtures.job(id = "software_developer", level = 3, baseSalary = 250_000, performanceScore = 76),
                performance = 76f,
                bossRelationship = 30,
                yearsAtCurrentJob = 1,
                competencies = CompetencyType.entries.associateWith { 30 },
                competenciesSeeded = true
            )
        )

        val beforeProj = careerEngine.projectPromotionOdds(candidate)
        // Perform 3 trainings up to annual cap
        for (i in 1..3) {
            val res = careerEngine.trainCompetency(
                character = candidate,
                action = TrainingActionType.COURSE,
                focusCompetency = CompetencyType.TECHNICAL,
                rng = GameRandom.seeded(200L + i)
            )
            assertTrue("Expected success on attempt $i", res is TrainingResult.Success)
            candidate = (res as TrainingResult.Success).character
        }

        // 4th training in same year must be blocked by anti-farming cap
        val capped = careerEngine.trainCompetency(candidate, TrainingActionType.SELF_STUDY, CompetencyType.TECHNICAL)
        assertTrue(capped is TrainingResult.Failed && capped.reason == TrainingFailure.MAX_TRAININGS_REACHED)

        // Reset energy/count to check diminishing returns above 70
        val highBase = candidate.copy(
            career = candidate.career.copy(
                trainingActionsUsedThisYear = 0,
                energyLevel = 100,
                competencies = candidate.career.competencies + (CompetencyType.TECHNICAL to 88)
            )
        )
        val highTrain = careerEngine.trainCompetency(highBase, TrainingActionType.COURSE, CompetencyType.TECHNICAL, GameRandom.seeded(300L)) as TrainingResult.Success
        val lowBase = highBase.copy(
            career = highBase.career.copy(competencies = highBase.career.competencies + (CompetencyType.TECHNICAL to 30))
        )
        val lowTrain = careerEngine.trainCompetency(lowBase, TrainingActionType.COURSE, CompetencyType.TECHNICAL, GameRandom.seeded(300L)) as TrainingResult.Success
        assertTrue(
            "Gain at 30 (${lowTrain.gainedCompetencies[CompetencyType.TECHNICAL]}) should exceed gain at 88 (${highTrain.gainedCompetencies[CompetencyType.TECHNICAL]})",
            (lowTrain.gainedCompetencies[CompetencyType.TECHNICAL] ?: 0) > (highTrain.gainedCompetencies[CompetencyType.TECHNICAL] ?: 0)
        )

        // Boost core competencies & check promotion readiness threshold drops vs untrained low-fit character
        val sharpCandidate = candidate.copy(
            career = candidate.career.copy(
                competencies = CompetencyType.entries.associateWith { 92 }
            )
        )
        val afterProj = careerEngine.projectPromotionOdds(sharpCandidate)
        assertTrue(
            "Training/high fit should raise readiness (${afterProj.oddsPercent} vs ${beforeProj.oddsPercent}) and lower threshold (${afterProj.effectivePerformanceThreshold} vs ${beforeProj.effectivePerformanceThreshold})",
            afterProj.oddsPercent > beforeProj.oddsPercent ||
                afterProj.effectivePerformanceThreshold < beforeProj.effectivePerformanceThreshold
        )
    }

    @Test
    fun transferablePathXpAndDormantDecayAndObsolescenceHook_behavePredictably() {
        val career = CareerState(
            pathXp = mapOf("tech_software" to 200, "finance_accounting" to 100)
        )
        // Same industry (tech_software -> tech_cloud_infra) transfers 50% (100); cross-industry transfers 20% (20)
        assertEquals(120, CompetencyEngine.effectivePathXp(career, "tech_cloud_infra"))

        var agingChar = TestFixtures.character(
            age = 35,
            career = CareerState(
                industryId = "technology",
                pathId = "tech_software",
                roleId = "tech_software_l1",
                currentJob = TestFixtures.job(id = "software_developer"),
                competencies = CompetencyType.entries.associateWith { 60 },
                competenciesSeeded = true,
                competencyIdleYears = mapOf(CompetencyType.MANUAL_TRADE to 2, CompetencyType.SALES to 2),
                trainingActionsUsedThisYear = 0
            )
        ).copy(
            worldState = WorldState(
                enabled = true,
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "wh_tech_wave",
                        year = 2030,
                        category = WorldCategory.TECH_ERA,
                        headlineKey = "h",
                        detailKey = "d"
                    )
                )
            )
        )

        agingChar = CompetencyEngine.tickCompetenciesYear(agingChar)
        assertTrue("Unused competency with 2 idle yrs should decay below 60", agingChar.career.competencies.getValue(CompetencyType.MANUAL_TRADE) < 60)
        assertTrue("Aging tech competency without training under TECH_ERA wave should face obsolescence pressure", agingChar.career.competencies.getValue(CompetencyType.TECHNICAL) < 60)
    }

    @Test
    fun prePrompt45SaveFixture_getsSeededCompetenciesOnDecodeWithoutErrors() {
        val candidates = listOf(
            File("src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json"),
            File("app/src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json")
        )
        val raw = candidates.first { it.isFile }.readText()
        val decoded = MaishaSaveCodec.decode(raw) as MaishaSaveDecodeResult.Success
        val char = decoded.document.character
        assertTrue(char.career.competenciesSeeded)
        assertEquals(CompetencyType.entries.size, char.career.competencies.size)
        assertTrue(char.career.competencies.getValue(CompetencyType.CARE_EMPATHY) > 25)
    }
}
