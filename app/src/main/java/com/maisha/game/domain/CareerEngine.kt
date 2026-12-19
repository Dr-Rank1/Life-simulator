// app/src/main/java/com/maisha/game/domain/CareerEngine.kt
package com.maisha.game.domain

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.NamePool
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.domain.career.CareerProgressionSnapshot
import com.maisha.game.data.model.ApprenticeshipSystem
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.PublicSectorEntryRoute
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.FameEventAction
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.InterviewQuestion
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.OfficeAction
import com.maisha.game.data.model.OfficePoliticsAction
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.PartTimeDemand
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.RoleFitReport
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.data.model.TrainingActionType
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.VisaType
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.data.model.DefaultWorldModifierProvider
import com.maisha.game.data.model.WorldModifierProvider
import com.maisha.game.data.model.CareerHistoryEntry
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.JobModeState
import com.maisha.game.data.model.ManagementState
import com.maisha.game.data.model.ManagerReportAction
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.SeparationType
import com.maisha.game.data.model.StretchProject
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.CompensationEngine
import com.maisha.game.domain.career.CountryWorkEngine
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.domain.career.JobMarketEngine
import com.maisha.game.domain.career.SeparationAndComebackEngine
import com.maisha.game.domain.career.TrainingResult
import com.maisha.game.domain.career.FreelanceAndLeapEngine
import com.maisha.game.domain.career.LateCareerAndLegacyEngine
import com.maisha.game.domain.career.WorkLifeEngine
import com.maisha.game.domain.career.WorkYearEngine
import com.maisha.game.domain.career.WorkplaceV2Engine
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.util.clampPerformanceScore
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

sealed class CareerResult {
    data class Hired(val job: Job) : CareerResult()
    data object Rejected : CareerResult()
}

sealed class RetirementResult {
    data class Success(val character: Character) : RetirementResult()
    data object Ineligible : RetirementResult()
}

enum class PromotionAdvisorAction {
    ASK_PROMOTION_NOW,
    WORK_HARDER,
    KISS_UP_BOSS,
    SET_EFFORT_GRIND,
    SEEK_MENTOR_ADVOCACY
}

data class PromotionAdvisorChip(
    val action: PromotionAdvisorAction,
    val currentOddsPercent: Int,
    val projectedOddsPercent: Int,
    val deltaOddsPercent: Int,
    val availableThisYear: Boolean
)

data class PromotionOddsProjection(
    val oddsPercent: Int,
    val isAtTopRank: Boolean,
    val effectivePerformanceThreshold: Int,
    val currentPerformance: Int,
    val bossRelationship: Int,
    val yearsAtCurrentJob: Int,
    val performanceMet: Boolean,
    val bossStandingMet: Boolean,
    val tenureMet: Boolean,
    val hasMentorAdvocate: Boolean,
    val isIntervalReviewNextYear: Boolean,
    val advisorOptions: List<PromotionAdvisorChip>
)

sealed class SideHustleResult {
    data class Success(val character: Character, val payout: Int) : SideHustleResult()
    data class Failed(val reason: SideHustleFailure) : SideHustleResult()
}

enum class SideHustleFailure {
    PREREQUISITES_NOT_MET,
    ALREADY_DONE_THIS_YEAR,
    INELIGIBLE
}

sealed class CareerTrackPracticeResult {
    data class Success(val character: Character) : CareerTrackPracticeResult()
    data object Ineligible : CareerTrackPracticeResult()
    data object MaxLevel : CareerTrackPracticeResult()
}

sealed class PartTimeJobResult {
    data class Success(val character: Character, val payout: Int) : PartTimeJobResult()
    data object Ineligible : PartTimeJobResult()
    data object AlreadyWorked : PartTimeJobResult()
}

sealed class LicenseExamResult {
    data class Passed(val character: Character, val license: CareerLicense, val message: String) : LicenseExamResult()
    data class Failed(val character: Character, val license: CareerLicense, val message: String) : LicenseExamResult()
    data object InsufficientFunds : LicenseExamResult()
    data object AlreadyLicensed : LicenseExamResult()
    data object AlreadyAttempted : LicenseExamResult()
    data object Ineligible : LicenseExamResult()
}

sealed class StudentEnergyRestResult {
    data class Success(val character: Character, val energyGained: Int) : StudentEnergyRestResult()
    data object Ineligible : StudentEnergyRestResult()
    data object AlreadyRested : StudentEnergyRestResult()
}

sealed class QuitPartTimeResult {
    data class Success(val character: Character) : QuitPartTimeResult()
    data object Ineligible : QuitPartTimeResult()
}

sealed class TalentTrainingResult {
    data class Success(val character: Character, val message: String) : TalentTrainingResult()
    data object Ineligible : TalentTrainingResult()
    data object AlreadyDone : TalentTrainingResult()
    data object CannotAfford : TalentTrainingResult()
}

sealed class EndorsementResult {
    data class Success(val character: Character, val yearlyPayout: Int) : EndorsementResult()
    data object Ineligible : EndorsementResult()
    data object AlreadySigned : EndorsementResult()
}

sealed class OfficeActionResult {
    data class Success(val character: Character, val message: String) : OfficeActionResult()
    data object Ineligible : OfficeActionResult()
    data object AlreadyDone : OfficeActionResult()
    data class Denied(val character: Character, val message: String) : OfficeActionResult()
}

sealed class WorkplaceActionResult {
    data class Success(val character: Character, val message: String) : WorkplaceActionResult()
    data class Denied(val character: Character, val message: String) : WorkplaceActionResult()
    data object Ineligible : WorkplaceActionResult()
}

@Singleton
class CareerEngine @Inject constructor(
    private val healthEngine: HealthEngine,
    private val relocationEngine: RelocationEngine,
    private val insultCatalog: com.maisha.game.data.content.InsultCatalog,
    private val wantedCatalog: com.maisha.game.data.content.WantedCatalog,
    private val spaceNewsCatalog: com.maisha.game.data.content.SpaceNewsCatalog,
    private val worldModifierProvider: WorldModifierProvider,
    private val careerGraphCatalog: CareerGraphCatalog = DefaultCareerGraphCatalog
) {
    constructor(
        healthEngine: HealthEngine,
        relocationEngine: RelocationEngine
    ) : this(
        healthEngine,
        relocationEngine,
        com.maisha.game.data.content.FallbackInsultCatalog,
        com.maisha.game.data.content.FallbackWantedCatalog,
        com.maisha.game.data.content.FallbackSpaceNewsCatalog,
        DefaultWorldModifierProvider,
        DefaultCareerGraphCatalog
    )

    constructor(
        healthEngine: HealthEngine,
        relocationEngine: RelocationEngine,
        insultCatalog: com.maisha.game.data.content.InsultCatalog
    ) : this(
        healthEngine,
        relocationEngine,
        insultCatalog,
        com.maisha.game.data.content.FallbackWantedCatalog,
        com.maisha.game.data.content.FallbackSpaceNewsCatalog,
        DefaultWorldModifierProvider,
        DefaultCareerGraphCatalog
    )

    constructor(
        healthEngine: HealthEngine,
        relocationEngine: RelocationEngine,
        insultCatalog: com.maisha.game.data.content.InsultCatalog,
        wantedCatalog: com.maisha.game.data.content.WantedCatalog,
        spaceNewsCatalog: com.maisha.game.data.content.SpaceNewsCatalog
    ) : this(
        healthEngine,
        relocationEngine,
        insultCatalog,
        wantedCatalog,
        spaceNewsCatalog,
        DefaultWorldModifierProvider,
        DefaultCareerGraphCatalog
    )

    /** Minimum age and completed-or-enrolled secondary+ education; rejects expelled and incomplete dropouts. */
    fun isJobEligible(character: Character): Boolean {
        if (character.age < MIN_JOB_AGE) return false
        if (character.education.expelled) return false
        return meetsEducationRequirement(character, SchoolStage.SECONDARY)
    }

    /**
     * Per-job eligibility: education (or skill bypass), plus optional [Job.minFollowers] social gate.
     * Military jobs ([Job.isMilitary]) bypass education and only require age.
     * Degree-tier jobs ([offersWorkVisaSponsorship]) are eligible for international sponsorship applications.
     */
    fun isJobEligible(character: Character, job: Job): Boolean {
        if (character.age < MIN_JOB_AGE) return false
        if (character.criminalRecord.currentlyIncarcerated) return false
        if (job.isMilitary) {
            return character.age >= MIN_MILITARY_AGE && !character.education.expelled
        }
        if (!isJobEligible(character)) return false
        if (job.requiresDrivingLicense && !character.hasDrivingLicense) return false
        if (job.requiredLicense != null && job.requiredLicense !in character.career.acquiredLicenses) return false
        if (job.requiredTrade != null && job.requiredTrade !in character.education.tradeCertificates) return false
        if (job.minFollowers > 0) {
            if (!character.socialMedia.hasAccount ||
                character.socialMedia.followers < job.minFollowers
            ) {
                return false
            }
        }
        if (meetsEducationRequirement(character, job.minEducation)) return true
        return meetsSkillBypass(character, job)
    }

    /** Degree-tier roles that can sponsor a [VisaType.WORK] visa from abroad. */
    fun offersWorkVisaSponsorship(job: Job): Boolean =
        job.minEducation == SchoolStage.GRADUATED || job.minEducation == SchoolStage.UNIVERSITY

    private fun meetsSkillBypass(character: Character, job: Job): Boolean {
        val skill = job.skillBypass ?: return false
        if (job.minSkillLevel <= 0) return false
        val level = character.skills.find { it.type == skill }?.level ?: 0
        return level >= job.minSkillLevel
    }

    /**
     * Local jobs plus sponsored degree-tier roles abroad (id suffix `@CC` for destination country).
     * Empty if already employed, retired, or ineligible.
     */
    fun getEligibleJobs(character: Character): List<Job> {
        if (character.career.isRetired) return emptyList()
        if (character.career.currentJob != null) return emptyList()
        if (character.age < MIN_JOB_AGE) return emptyList()

        val local = JobPool.getJobsForCountry(character.countryCode).filter { job ->
            isJobEligible(character, job)
        }
        val sponsoredAbroad = CountryCatalog.all()
            .asSequence()
            .filter { it.code != character.countryCode }
            .flatMap { country ->
                JobPool.getJobsForCountry(country.code)
                    .asSequence()
                    .filter { offersWorkVisaSponsorship(it) && isJobEligible(character, it) }
                    .map { job ->
                        job.copy(
                            id = sponsoredJobId(job.id, country.code),
                            title = "${job.title} (${country.displayName} — Work Visa)"
                        )
                    }
            }
            .distinctBy { it.id }
            .toList()
        return local + sponsoredAbroad
    }

    /**
     * Hire roll using smarts, GPA, and criminal-record penalty (reduced after clean years since last arrest).
     * Sponsored foreign listings (`jobId@CC`) relocate with a [VisaType.WORK] visa on success.
     *
     * @return [CareerResult.Hired] with salary scaled to country, or [CareerResult.Rejected].
     */
    fun applyForJob(
        character: Character,
        jobId: String,
        rng: GameRandom? = null
    ): Pair<Character, CareerResult> {
        if (character.criminalRecord.awaitingTrial ||
            character.career.isRetired ||
            character.career.currentJob != null
        ) {
            return character to CareerResult.Rejected
        }

        val (baseJobId, sponsorCountry) = parseSponsoredJobId(jobId)
        val jobTemplate = JobPool.findById(baseJobId) ?: return character to CareerResult.Rejected
        if (!isJobEligible(character, jobTemplate)) {
            return character to CareerResult.Rejected
        }
        if (sponsorCountry != null) {
            if (!offersWorkVisaSponsorship(jobTemplate)) {
                return character to CareerResult.Rejected
            }
            if (sponsorCountry == character.countryCode) {
                return character to CareerResult.Rejected
            }
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val successChance = calculateHireChance(character, baseJobId)
        if (activeRng.nextFloat() > successChance) {
            return (if (rng == null) GameRandom.stamp(character, activeRng) else character) to CareerResult.Rejected
        }

        var hiredCharacter = character
        val workCountry = sponsorCountry ?: character.countryCode
        if (sponsorCountry != null) {
            hiredCharacter = relocationEngine.relocate(
                hiredCharacter,
                CountryCatalog.getCountry(sponsorCountry),
                VisaType.WORK
            )
        } else if (
            hiredCharacter.isLivingAbroad() &&
            offersWorkVisaSponsorship(jobTemplate) &&
            hiredCharacter.currentVisa != VisaType.WORK
        ) {
            hiredCharacter = hiredCharacter.copy(
                currentVisa = VisaType.WORK,
                visaYearsRemaining = relocationEngine.defaultVisaYears(VisaType.WORK)
            )
        }

        val seededChar = CompetencyEngine.ensureCompetenciesInitialized(hiredCharacter)
        val (employerChar, employer) = EmployerEngine.pickOrGenerateEmployerForJob(
            character = seededChar,
            job = jobTemplate,
            rng = activeRng,
            catalog = careerGraphCatalog
        )
        val scaledSalary = (EconomyScaler.scaleAmount(jobTemplate.baseSalary, workCountry) *
            EmployerEngine.salaryMultiplier(employer)).roundToInt().coerceAtLeast(1)
        val (graphCareer, hiredJobBase) = CareerGraphService.applyGraphOnHire(
            career = employerChar.career,
            jobTemplate = jobTemplate,
            workCountry = workCountry,
            scaledBaseSalary = scaledSalary,
            catalog = careerGraphCatalog
        )
        val hiredJob = hiredJobBase.copy(
            performanceScore = 50,
            isMilitary = jobTemplate.isMilitary,
            requiresDrivingLicense = jobTemplate.requiresDrivingLicense
        )
        val pendingDeployment = hiredJob.isMilitary && activeRng.nextFloat() < DEPLOYMENT_CHANCE
        val seed = seededChar.name.hashCode() xor hiredJob.id.hashCode()
        val roster = WorkplaceV2Engine.generateTeamRoster(workCountry, hiredJob.level, employer.id, activeRng)
        val updatedCareer = graphCareer.copy(
            currentJob = hiredJob,
            yearsAtCurrentJob = 0,
            roleXp = 0,
            isDeployed = false,
            pendingDeployment = pendingDeployment,
            companyName = employer.name,
            currentEmployerId = employer.id,
            employersById = employerChar.career.employersById,
            employerEquityUnits = 0,
            annualRaiseFreezeYears = 0,
            lastCorporateEventNote = null,
            activeRivalContention = null,
            mentorPersonId = null,
            managementState = graphCareer.managementState.copy(
                teamMorale = 68,
                teamDelivery = 66,
                activeExecDecisions = emptyList(),
                managementActionsDoneThisYear = emptySet(),
                execActionsDoneThisYear = 0,
                delegatedWorkloadActive = false
            ),
            performance = 50f,
            stress = 28f,
            bossRelationship = activeRng.nextInt(0, 25),
            colleagueRelationships = JobLadder.defaultColleagues(seed),
            workplaceRoster = roster,
            officeWorkActionDoneThisYear = false,
            kissUpDoneThisYear = false,
            askPromotionDoneThisYear = false
        )
        val updatedChar = hiredCharacter.copy(career = updatedCareer).let { ch ->
            JobModeEngine.syncModeOnHireOrPromotion(
                character = CompensationEngine.maybeIssueGrantOnHireOrPromotion(
                    character = JobMarketEngine.ensureCvTimelineSynced(
                        WorkYearEngine.ensureAnnualGoalsInitialized(ch, careerGraphCatalog)
                    ),
                    employer = employer,
                    roleLevel = hiredJob.level,
                    catalog = careerGraphCatalog
                ),
                rng = activeRng,
                catalog = careerGraphCatalog
            )
        }
        return (if (rng == null) GameRandom.stamp(updatedChar, activeRng) else updatedChar) to CareerResult.Hired(hiredJob)
    }

    /**
     * Generates a 2-question interactive interview check for an eligible job.
     */
    fun generateJobInterview(character: Character, jobId: String): JobInterviewSession? {
        if (character.criminalRecord.awaitingTrial ||
            character.career.isRetired ||
            character.career.currentJob != null
        ) {
            return null
        }
        val (baseJobId, sponsorCountry) = parseSponsoredJobId(jobId)
        val jobTemplate = JobPool.findById(baseJobId) ?: return null
        if (!isJobEligible(character, jobTemplate)) {
            return null
        }
        val workCountry = sponsorCountry ?: character.countryCode
        val (_, employer) = EmployerEngine.pickOrGenerateEmployerForJob(
            character = character,
            job = jobTemplate,
            rng = GameRandom.forCharacter(character),
            catalog = careerGraphCatalog
        )
        val company = employer.name

        val q1 = when {
            jobTemplate.id.contains("developer", ignoreCase = true) || jobTemplate.id.contains("engineer", ignoreCase = true) || jobTemplate.id.contains("tech", ignoreCase = true) ->
                INTERVIEW_TECH_QUESTION
            jobTemplate.id.contains("doctor", ignoreCase = true) || jobTemplate.id.contains("nurse", ignoreCase = true) || jobTemplate.id.contains("medical", ignoreCase = true) ->
                INTERVIEW_MEDICAL_QUESTION
            jobTemplate.id.contains("lawyer", ignoreCase = true) || jobTemplate.id.contains("accountant", ignoreCase = true) || jobTemplate.id.contains("finance", ignoreCase = true) || jobTemplate.id.contains("manager", ignoreCase = true) ->
                INTERVIEW_ETHICS_QUESTION
            jobTemplate.id.contains("waiter", ignoreCase = true) || jobTemplate.id.contains("barista", ignoreCase = true) || jobTemplate.id.contains("service", ignoreCase = true) || jobTemplate.id.contains("clerk", ignoreCase = true) ->
                INTERVIEW_SERVICE_QUESTION
            else -> INTERVIEW_DEADLINE_QUESTION
        }
        val q2 = INTERVIEW_CULTURE_QUESTION

        return JobInterviewSession(
            jobId = jobId,
            jobTitle = jobTemplate.title,
            companyName = company,
            countryCode = workCountry,
            questions = listOf(q1, q2),
            employerId = employer.id,
            employerProfile = employer
        )
    }

    /**
     * Evaluates a candidate's answer and either progresses to Question 2 or concludes the interview.
     */
    fun advanceInterview(session: JobInterviewSession, choice: InterviewChoice, character: Character): JobInterviewSession {
        val newAccumulated = session.accumulatedScore + choice.scoreDelta
        val nextIndex = session.currentQuestionIndex + 1

        return if (nextIndex < session.questions.size) {
            session.copy(
                currentQuestionIndex = nextIndex,
                accumulatedScore = newAccumulated,
                previousFeedbackKey = choice.feedbackResKey
            )
        } else {
            val candidateBonus = (character.stats.smarts / 4) +
                (if (character.stats.happiness >= 60) 10 else 0) -
                (if (character.criminalRecord.hasRecord) 15 else 0)
            val totalScore = newAccumulated + candidateBonus
            val passed = totalScore >= 35

            session.copy(
                currentQuestionIndex = nextIndex,
                accumulatedScore = newAccumulated,
                previousFeedbackKey = choice.feedbackResKey,
                isConcluded = true,
                isHired = passed,
                finalFeedbackKey = if (passed) "interview_hired_body" else "interview_rejected_body"
            )
        }
    }

    /**
     * Concludes the interview and hires the candidate if successful.
     */
    fun hireFromInterview(
        character: Character,
        session: JobInterviewSession,
        rng: GameRandom? = null,
        startingPerformanceBonus: Int = 0
    ): Pair<Character, CareerResult> {
        if (!session.isHired) {
            return character to CareerResult.Rejected
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val (baseJobId, sponsorCountry) = parseSponsoredJobId(session.jobId)
        val jobTemplate = JobPool.findById(baseJobId) ?: return character to CareerResult.Rejected

        var hiredCharacter = character
        val workCountry = sponsorCountry ?: character.countryCode
        if (sponsorCountry != null) {
            hiredCharacter = relocationEngine.relocate(
                hiredCharacter,
                CountryCatalog.getCountry(sponsorCountry),
                VisaType.WORK
            )
        }

        val seededChar = CompetencyEngine.ensureCompetenciesInitialized(hiredCharacter)
        val employer = session.employerProfile
            ?: EmployerEngine.pickOrGenerateEmployerForJob(
                character = seededChar,
                job = jobTemplate,
                rng = activeRng,
                catalog = careerGraphCatalog
            ).second
        val scaledSalary = (EconomyScaler.scaleAmount(jobTemplate.baseSalary, workCountry) *
            EmployerEngine.salaryMultiplier(employer)).roundToInt().coerceAtLeast(1)
        val (graphCareer, hiredJobBase) = CareerGraphService.applyGraphOnHire(
            career = seededChar.career,
            jobTemplate = jobTemplate,
            workCountry = workCountry,
            scaledBaseSalary = scaledSalary,
            catalog = careerGraphCatalog
        )
        val hiredJob = hiredJobBase.copy(
            performanceScore = 55,
            isMilitary = jobTemplate.isMilitary,
            requiresDrivingLicense = jobTemplate.requiresDrivingLicense
        )
        val pendingDeployment = hiredJob.isMilitary && activeRng.nextFloat() < DEPLOYMENT_CHANCE
        val seed = seededChar.name.hashCode() xor hiredJob.id.hashCode()
        val roster = WorkplaceV2Engine.generateTeamRoster(workCountry, hiredJob.level, employer.id, activeRng)
        val updatedCareer = graphCareer.copy(
            currentJob = hiredJob,
            yearsAtCurrentJob = 0,
            roleXp = 0,
            isDeployed = false,
            pendingDeployment = pendingDeployment,
            companyName = employer.name,
            currentEmployerId = employer.id,
            employersById = graphCareer.employersById + (employer.id to employer),
            employerEquityUnits = 0,
            annualRaiseFreezeYears = 0,
            lastCorporateEventNote = null,
            activeRivalContention = null,
            mentorPersonId = null,
            managementState = graphCareer.managementState.copy(
                teamMorale = 68,
                teamDelivery = 66,
                activeExecDecisions = emptyList(),
                managementActionsDoneThisYear = emptySet(),
                execActionsDoneThisYear = 0,
                delegatedWorkloadActive = false
            ),
            performance = (55f + startingPerformanceBonus).coerceIn(0f, 100f),
            stress = 25f,
            bossRelationship = activeRng.nextInt(5, 30),
            colleagueRelationships = JobLadder.defaultColleagues(seed),
            workplaceRoster = roster,
            officeWorkActionDoneThisYear = false,
            kissUpDoneThisYear = false,
            askPromotionDoneThisYear = false
        )
        val updatedChar = hiredCharacter.copy(career = updatedCareer).let { ch ->
            JobModeEngine.syncModeOnHireOrPromotion(
                character = CompensationEngine.maybeIssueGrantOnHireOrPromotion(
                    character = JobMarketEngine.ensureCvTimelineSynced(
                        WorkYearEngine.ensureAnnualGoalsInitialized(ch, careerGraphCatalog)
                    ),
                    employer = employer,
                    roleLevel = hiredJob.level,
                    catalog = careerGraphCatalog
                ),
                rng = activeRng,
                catalog = careerGraphCatalog
            )
        }
        return (if (rng == null) GameRandom.stamp(updatedChar, activeRng) else updatedChar) to CareerResult.Hired(hiredJob)
    }

    fun sponsoredJobId(jobId: String, countryCode: String): String = "$jobId@$countryCode"

    fun parseSponsoredJobId(jobId: String): Pair<String, String?> {
        val separator = jobId.lastIndexOf('@')
        if (separator <= 0 || separator == jobId.lastIndex) return jobId to null
        val country = jobId.substring(separator + 1)
        if (country.length != 2) return jobId to null
        return jobId.substring(0, separator) to country
    }

    /**
     * Annual work simulation: pays [calculateAnnualSalary], adjusts performance/happiness/health by [effort],
     * increments [CareerState.yearsAtCurrentJob].
     * Military jobs may deploy ([DEPLOYMENT_CHANCE]): double hazard pay and set [CareerState.isDeployed].
     * [CareerState.pendingDeployment] schedules the next year's deployment for UI warning before Age Up.
     */
    fun workYear(
        character: Character,
        effort: WorkEffort,
        rng: GameRandom? = null
    ): Character {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        var working = ensureWorkplaceInitialized(character)
        val job = working.career.currentJob ?: run {
            var idle = CountryWorkEngine.tickCountryCareerSystemsYear(working)
            idle = SeparationAndComebackEngine.tickUnemployedYear(idle)
            idle = FreelanceAndLeapEngine.tickFreelanceYear(idle, activeRng)
            return if (rng == null) GameRandom.stamp(idle, activeRng) else idle
        }

        val performanceDelta = EffortResolver.workYearPerformanceDelta(effort, activeRng) +
            workPerformanceModifier(working) +
            WorkYearEngine.customPlanPerformanceModifier(working, effort)
        val happinessDelta = EffortResolver.workYearHappinessDelta(effort, activeRng)

        val deployed = job.isMilitary && working.career.pendingDeployment
        val annualPay = calculateAnnualSalary(job)
        val effortGross = (annualPay * effortPayMultiplier(effort)).toInt().coerceAtLeast(0)
        val payThisYear = if (deployed) {
            (effortGross * HAZARD_PAY_MULTIPLIER).toInt()
        } else {
            effortGross
        }
        val tax = FinanceEngine.calculateIncomeTax(payThisYear, working.countryCode)
        val netPay = (payThisYear - tax).coerceAtLeast(0)
        val newPerformance = clampPerformance(
            working.career.performance + performanceDelta
        )
        val rawStressDelta = when (effort) {
            WorkEffort.COAST -> -7f
            WorkEffort.NORMAL -> 0.5f
            WorkEffort.GRIND -> 8.0f
        } + WorkYearEngine.customPlanStressModifier(working, effort)
        val activeEmployer = working.career.currentEmployerId?.let { working.career.employersById[it] }
        val employerBurnoutMult = EmployerEngine.burnoutMultiplier(activeEmployer)
        val stressDelta = if (rawStressDelta > 0f) rawStressDelta * employerBurnoutMult else rawStressDelta
        val updatedJob = job.copy(performanceScore = newPerformance.roundToInt())
        val pendingNext = job.isMilitary && activeRng.nextFloat() < DEPLOYMENT_CHANCE
        var happinessDeltaTotal = happinessDelta
        val transitStress = needsPublicTransitCommute(working, job)
        if (transitStress) {
            happinessDeltaTotal -= PUBLIC_TRANSIT_STRESS
        }
        val burnout = working.career.stress >= BURNOUT_STRESS_THRESHOLD
        if (burnout) {
            happinessDeltaTotal -= BURNOUT_HAPPINESS_HIT
        }
        val updatedStats = working.stats.copy(
            money = working.stats.money + netPay,
            happiness = clampStat(working.stats.happiness + happinessDeltaTotal),
            health = if (burnout) {
                clampStat(working.stats.health - BURNOUT_HEALTH_HIT)
            } else {
                working.stats.health
            }
        )

        var updated = applyWorkStress(
            working.copy(
                stats = updatedStats,
                career = working.career.copy(
                    currentJob = updatedJob,
                    yearsAtCurrentJob = working.career.yearsAtCurrentJob + 1,
                    workEffortThisYear = effort,
                    plannedWorkEffort = effort,
                    isDeployed = deployed,
                    pendingDeployment = pendingNext,
                    performance = newPerformance,
                    // Burnout triggers an acute health/mood penalty followed by forced cooldown recovery
                    stress = clampStress(
                        working.career.stress + stressDelta - if (burnout) 22f else 0f
                    ),
                    bossRelationship = clampBoss(
                        working.career.bossRelationship + when (effort) {
                            WorkEffort.GRIND -> 2
                            WorkEffort.COAST -> -3
                            WorkEffort.NORMAL -> 0
                        }
                    ),
                    officeWorkActionDoneThisYear = false,
                    kissUpDoneThisYear = false,
                    askPromotionDoneThisYear = false,
                    networkColleagueDoneThisYear = false,
                    workplaceRoster = working.career.workplaceRoster.map { it.copy(interactedThisYear = false) },
                    pipDeliverableCompletedThisYear = false,
                    pipAppealedThisYear = false
                )
            ),
            effort
        )
        if (working.career.onPip) {
            val pipSaved = newPerformance >= 65f || working.career.pipDeliverableCompletedThisYear
            if (pipSaved) {
                updated = updated.copy(
                    career = updated.career.copy(onPip = false),
                    eventLog = EventLogCap.prepend(
                        updated.eventLog,
                        "You met your performance expectations and were successfully removed from the PIP!"
                    )
                )
            } else if (newPerformance < 45f || effort == WorkEffort.COAST) {
                updated = clearEmployment(updated, updatedJob.title, happinessDelta = -12).copy(
                    career = updated.career.copy(onPip = false, currentJob = null),
                    eventLog = EventLogCap.prepend(
                        updated.eventLog,
                        "Failed your Performance Improvement Plan. Your employment was terminated."
                    )
                )
            }
        }
        val payLog = buildString {
            append("Paycheque: ${formatMoney(netPay, working.countryCode)} net")
            if (tax > 0) append(" after ${formatMoney(tax, working.countryCode)} tax")
            append(" (${effort.name.lowercase()} effort")
            if (deployed) append(", hazard pay")
            append(").")
        }
        updated = updated.copy(eventLog = EventLogCap.prepend(updated.eventLog, payLog))
        if (deployed) {
            updated = updated.copy(
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Deployed on active duty. Hazard pay applied; combat risk is elevated."
                )
            )
        }
        if (transitStress) {
            updated = updated.copy(
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Commuting without a vehicle wore you down (public transit stress)."
                )
            )
        }
        if (burnout) {
            updated = updated.copy(
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Workplace burnout hit hard — health and mood took a hit."
                )
            )
        }
        val (afterEmployers, _) = EmployerEngine.tickEmployersYear(
            character = updated,
            rng = activeRng,
            catalog = careerGraphCatalog,
            triggerCorporateEvents = false
        )
        updated = afterEmployers
        if (updated.career.currentJob != null) {
            updated = WorkYearEngine.finalizeWorkYearAndReview(
                character = updated,
                effort = effort,
                burnoutOccurred = burnout,
                rng = activeRng,
                catalog = careerGraphCatalog
            )
            updated = JobMarketEngine.tickNetworkAndMarketYear(updated, activeRng, careerGraphCatalog)
            updated = CompensationEngine.tickCompensationAndEquityYear(updated, careerGraphCatalog)
            updated = WorkplaceV2Engine.tickTeamAndManagementYear(updated, activeRng)
            updated = JobModeEngine.settleYearMode(updated, activeRng, catalog = careerGraphCatalog)
            updated = JobModeEngine.prepareYearDesk(updated, activeRng, catalog = careerGraphCatalog)
            updated = WorkLifeEngine.tickWorkLifeYear(updated, effort, careerGraphCatalog)
            updated = LateCareerAndLegacyEngine.tickCareerLegacyYear(updated, activeRng)
        }
        updated = CountryWorkEngine.tickCountryCareerSystemsYear(updated)
        updated = FreelanceAndLeapEngine.tickFreelanceYear(updated, activeRng)
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    fun setYearPlan(character: Character, plan: YearPlan): Character =
        WorkYearEngine.setYearPlan(character, plan)

    fun setPlannedWorkEffort(character: Character, effort: WorkEffort): Character {
        if (character.career.currentJob == null || character.career.isRetired) return character
        val applied = WorkYearEngine.applyAutoPreset(character, effort)
        if (character.career.plannedWorkEffort == effort && !character.career.yearPlanCustomizedThisYear) return applied
        return applied.copy(
            eventLog = EventLogCap.prepend(
                applied.eventLog,
                "You plan to ${effort.name.lowercase()} at work this year."
            )
        )
    }

    private fun effortPayMultiplier(effort: WorkEffort): Double = when (effort) {
        WorkEffort.COAST -> COAST_PAY_MULTIPLIER
        WorkEffort.NORMAL -> 1.0
        WorkEffort.GRIND -> GRIND_PAY_MULTIPLIER
    }

    /** High-tier roles without a personal vehicle incur yearly commute stress. */
    fun needsPublicTransitCommute(character: Character, job: Job? = null): Boolean {
        val activeJob = job ?: character.career.currentJob ?: return false
        if (!isHighTierJob(activeJob)) return false
        return !ownsVehicle(character)
    }

    fun isHighTierJob(job: Job): Boolean =
        job.minEducation == SchoolStage.GRADUATED ||
            job.minEducation == SchoolStage.UNIVERSITY ||
            job.level >= HIGH_TIER_JOB_LEVEL

    fun ownsVehicle(character: Character): Boolean =
        character.assets.any {
            it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE
        }

    /**
     * Earns extra cash from a side gig; applies happiness/health burnout.
     * One hustle per in-game year; blocked when incarcerated, retired, or awaiting trial.
     */
    fun executeSideHustle(
        character: Character,
        hustleType: HustleType,
        rng: GameRandom? = null
    ): SideHustleResult {
        if (!canAttemptSideHustle(character)) {
            return SideHustleResult.Failed(SideHustleFailure.INELIGIBLE)
        }
        if (character.career.sideHustleDoneThisYear) {
            return SideHustleResult.Failed(SideHustleFailure.ALREADY_DONE_THIS_YEAR)
        }
        if (!JobPool.meetsSideHustlePrerequisites(character, hustleType)) {
            return SideHustleResult.Failed(SideHustleFailure.PREREQUISITES_NOT_MET)
        }

        val spec = JobPool.getSideHustleSpec(hustleType) ?: return SideHustleResult.Failed(
            SideHustleFailure.PREREQUISITES_NOT_MET
        )
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val payout = calculateSideHustlePayout(character, spec, activeRng)
        val (happinessPenalty, healthPenalty) = calculateSideHustleBurnout(character, activeRng)
        val energyCost = sideHustleEnergyCost(hustleType)
        val newEnergy = (character.career.energyLevel - energyCost).coerceIn(0, 100)
        val lowEnergyExtra = if (newEnergy < 40) 2 else 0

        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money + payout,
                happiness = clampStat(character.stats.happiness - happinessPenalty - lowEnergyExtra),
                health = clampStat(character.stats.health - healthPenalty - lowEnergyExtra / 2)
            ),
            career = character.career.copy(
                sideHustleDoneThisYear = true,
                energyLevel = newEnergy
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Side hustle (${hustleLabel(hustleType)}): earned ${formatMoney(payout, character.countryCode)}."
            )
        )
        return SideHustleResult.Success(
            if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            payout
        )
    }

    fun canAttemptSideHustle(character: Character): Boolean =
        character.alive &&
            character.age >= MIN_SIDE_HUSTLE_AGE &&
            !character.criminalRecord.currentlyIncarcerated &&
            !character.criminalRecord.awaitingTrial &&
            !character.career.isRetired

    fun isSideHustleAvailable(character: Character, hustleType: HustleType): Boolean =
        canAttemptSideHustle(character) &&
            !character.career.sideHustleDoneThisYear &&
            JobPool.meetsSideHustlePrerequisites(character, hustleType)

    /** Event-choice variant of work effort — performance/happiness only, no salary or tenure tick. */
    fun applyWorkEffort(
        character: Character,
        effort: WorkEffort,
        rng: GameRandom? = null
    ): Character {
        val job = character.career.currentJob ?: return character
        val activeRng = rng ?: GameRandom.forCharacter(character)

        val performanceDelta = EffortResolver.workEventPerformanceDelta(effort, activeRng) + workPerformanceModifier(character)
        val happinessDelta = EffortResolver.workEventHappinessDelta(effort, activeRng)
        val withPerf = withPerformance(character, character.career.performance + performanceDelta)
        val updatedStats = withPerf.stats.copy(
            happiness = clampStat(withPerf.stats.happiness + happinessDelta)
        )

        val updated = applyWorkStress(
            withPerf.copy(
                stats = updatedStats,
                career = withPerf.career.copy(workEffortThisYear = effort)
            ),
            effort
        )
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    /**
     * Promotion when performance ≥ 90 and boss standing is positive (or legacy interval path).
     * Bumps ladder title, level, and salary.
     */
    fun evaluatePromotion(
        character: Character,
        rng: GameRandom? = null
    ): Pair<Character, Boolean> {
        val job = character.career.currentJob ?: return character to false
        val maxLevel = maxCareerLevel(character.career, job)
        if (job.level >= maxLevel) return character to false

        val perf = maxOf(character.career.performance, job.performanceScore.toFloat())
        val hasMentorAdvocate = character.career.workplaceRoster.any { it.isMentor && it.relationshipLevel >= 60 }
        val effectivePromoThreshold = effectivePromotionThreshold(character, hasMentorAdvocate)
        val strongCase = perf >= effectivePromoThreshold &&
            character.career.bossRelationship > 0 &&
            character.career.yearsAtCurrentJob >= 1
        val legacyInterval = character.career.yearsAtCurrentJob > 0 &&
            character.career.yearsAtCurrentJob % PROMOTION_INTERVAL_YEARS == 0 &&
            perf >= PROMOTION_THRESHOLD.toFloat()
        if (!strongCase && !legacyInterval) return character to false

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val targetLevel = (job.level + 1).coerceAtMost(maxLevel)
        val priorContention = character.career.activeRivalContention
        val contention = WorkplaceV2Engine.evaluatePromotionRivalContention(character, targetLevel, activeRng)
        if (contention != null &&
            !contention.playerWon &&
            character.career.performance < 95f &&
            priorContention?.resolvedResponse != "STAY"
        ) {
            val lost = character.copy(
                career = character.career.copy(activeRivalContention = contention),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Promotion rival ${contention.rivalName} edged past you for Level $targetLevel (${contention.playerScore} vs ${contention.rivalScore})."
                )
            )
            return (if (rng == null) GameRandom.stamp(lost, activeRng) else lost) to false
        }
        val promoted = promoteJob(character, resetPerformance = strongCase, rng = activeRng)
        return (if (rng == null) GameRandom.stamp(promoted, activeRng) else promoted) to true
    }

    private fun effectivePromotionThreshold(
        character: Character,
        hasMentorAdvocate: Boolean
    ): Float {
        val base = if (hasMentorAdvocate) 80f else PROMOTION_OPPORTUNITY_PERFORMANCE
        val traitShiftPts = TraitEngine.modifiersFor(character).promotionOddsDelta * 100f
        val heirloomShiftPts = HeirloomLoreCatalog.modifiersFor(character).careerBonus * 50f
        val perkShiftPts = FamilyPerkCatalog.modifiersFor(character).careerBonus * 50f
        val activeRole = character.career.roleId?.let(careerGraphCatalog::roleById)
        val fitShiftPts = CompetencyEngine.promotionThresholdFitShift(character, activeRole)
        val reviewShiftPts = when (character.career.lastPerformanceReview?.rating) {
            PerformanceRating.EXCEEDS -> 3f
            PerformanceRating.UNACCEPTABLE -> -6f
            else -> 0f
        }
        return (base - traitShiftPts - heirloomShiftPts - perkShiftPts - fitShiftPts - reviewShiftPts).coerceIn(65f, 95f)
    }

    /**
     * Read-only promotion likelihood and counterfactual `"What should I do this year?"` advisor
     * derived directly from [evaluatePromotion], [workYear], and [EffortResolver] rules.
     */
    fun projectPromotionOdds(character: Character): PromotionOddsProjection {
        val job = character.career.currentJob
        if (job == null || !character.alive || character.career.isRetired) {
            return PromotionOddsProjection(
                oddsPercent = 0,
                isAtTopRank = false,
                effectivePerformanceThreshold = PROMOTION_OPPORTUNITY_PERFORMANCE.toInt(),
                currentPerformance = 0,
                bossRelationship = character.career.bossRelationship,
                yearsAtCurrentJob = character.career.yearsAtCurrentJob,
                performanceMet = false,
                bossStandingMet = false,
                tenureMet = false,
                hasMentorAdvocate = false,
                isIntervalReviewNextYear = false,
                advisorOptions = emptyList()
            )
        }
        val maxLevel = maxCareerLevel(character.career, job)
        val isAtTop = job.level >= maxLevel
        val hasMentor = character.career.workplaceRoster.any { it.isMentor && it.relationshipLevel >= 60 }
        val threshold = effectivePromotionThreshold(character, hasMentor).roundToInt()
        val perfNow = maxOf(character.career.performance, job.performanceScore.toFloat()).roundToInt().coerceIn(0, 100)
        val bossNow = character.career.bossRelationship
        val yearsNow = character.career.yearsAtCurrentJob
        val nextYears = yearsNow + 1
        val isIntervalNext = nextYears > 0 && nextYears % PROMOTION_INTERVAL_YEARS == 0

        if (isAtTop) {
            return PromotionOddsProjection(
                oddsPercent = 0,
                isAtTopRank = true,
                effectivePerformanceThreshold = threshold,
                currentPerformance = perfNow,
                bossRelationship = bossNow,
                yearsAtCurrentJob = yearsNow,
                performanceMet = true,
                bossStandingMet = bossNow > 0,
                tenureMet = true,
                hasMentorAdvocate = hasMentor,
                isIntervalReviewNextYear = false,
                advisorOptions = emptyList()
            )
        }

        val currentScore = computePromotionOddsPercent(character)
        val options = buildList {
            if (canAskForPromotion(character) && isPromotionReady(character)) {
                add(
                    PromotionAdvisorChip(
                        action = PromotionAdvisorAction.ASK_PROMOTION_NOW,
                        currentOddsPercent = currentScore,
                        projectedOddsPercent = 100,
                        deltaOddsPercent = (100 - currentScore).coerceAtLeast(1),
                        availableThisYear = true
                    )
                )
            }
            if (!character.career.officeWorkActionDoneThisYear) {
                val hardSim = withPerformance(character, perfNow + 12f).let {
                    it.copy(
                        career = it.career.copy(
                            bossRelationship = clampBoss(bossNow + 3),
                            plannedWorkEffort = WorkEffort.GRIND
                        )
                    )
                }
                val hardOdds = computePromotionOddsPercent(hardSim)
                val hardDelta = (hardOdds - currentScore).coerceAtLeast(0)
                if (hardDelta > 0 || currentScore < 100) {
                    add(
                        PromotionAdvisorChip(
                            action = PromotionAdvisorAction.WORK_HARDER,
                            currentOddsPercent = currentScore,
                            projectedOddsPercent = hardOdds,
                            deltaOddsPercent = hardDelta,
                            availableThisYear = true
                        )
                    )
                }
            }
            if (character.career.plannedWorkEffort != WorkEffort.GRIND) {
                val grindSim = character.copy(
                    career = character.career.copy(plannedWorkEffort = WorkEffort.GRIND)
                )
                val grindOdds = computePromotionOddsPercent(grindSim)
                val grindDelta = (grindOdds - currentScore).coerceAtLeast(0)
                if (grindDelta > 0) {
                    add(
                        PromotionAdvisorChip(
                            action = PromotionAdvisorAction.SET_EFFORT_GRIND,
                            currentOddsPercent = currentScore,
                            projectedOddsPercent = grindOdds,
                            deltaOddsPercent = grindDelta,
                            availableThisYear = true
                        )
                    )
                }
            }
            if (!character.career.kissUpDoneThisYear) {
                val kissSim = character.copy(
                    career = character.career.copy(bossRelationship = clampBoss(bossNow + 12))
                )
                val kissOdds = computePromotionOddsPercent(kissSim)
                val kissDelta = (kissOdds - currentScore).coerceAtLeast(0)
                if (kissDelta > 0 || bossNow <= 0) {
                    add(
                        PromotionAdvisorChip(
                            action = PromotionAdvisorAction.KISS_UP_BOSS,
                            currentOddsPercent = currentScore,
                            projectedOddsPercent = kissOdds,
                            deltaOddsPercent = kissDelta,
                            availableThisYear = true
                        )
                    )
                }
            }
            val mentorCandidate = character.career.workplaceRoster.firstOrNull {
                !it.isMentor && (it.isSupervisor || it.competence >= 60) && !it.interactedThisYear
            }
            if (!hasMentor && mentorCandidate != null) {
                val updatedRoster = character.career.workplaceRoster.map {
                    if (it.id == mentorCandidate.id) it.copy(isMentor = true, relationshipLevel = maxOf(it.relationshipLevel, 75)) else it
                }
                val mentorSim = character.copy(
                    career = character.career.copy(workplaceRoster = updatedRoster)
                )
                val mentorOdds = computePromotionOddsPercent(mentorSim)
                val mentorDelta = (mentorOdds - currentScore).coerceAtLeast(0)
                if (mentorDelta > 0) {
                    add(
                        PromotionAdvisorChip(
                            action = PromotionAdvisorAction.SEEK_MENTOR_ADVOCACY,
                            currentOddsPercent = currentScore,
                            projectedOddsPercent = mentorOdds,
                            deltaOddsPercent = mentorDelta,
                            availableThisYear = true
                        )
                    )
                }
            }
        }
            .sortedWith(
                compareByDescending<PromotionAdvisorChip> { it.action == PromotionAdvisorAction.ASK_PROMOTION_NOW }
                    .thenByDescending { it.deltaOddsPercent }
            )
            .take(3)

        return PromotionOddsProjection(
            oddsPercent = currentScore,
            isAtTopRank = false,
            effectivePerformanceThreshold = threshold,
            currentPerformance = perfNow,
            bossRelationship = bossNow,
            yearsAtCurrentJob = yearsNow,
            performanceMet = perfNow >= threshold,
            bossStandingMet = bossNow > 0,
            tenureMet = yearsNow >= 1,
            hasMentorAdvocate = hasMentor,
            isIntervalReviewNextYear = isIntervalNext,
            advisorOptions = options
        )
    }

    private fun computePromotionOddsPercent(candidate: Character): Int {
        val job = candidate.career.currentJob ?: return 0
        if (!candidate.alive || candidate.career.isRetired || job.level >= maxCareerLevel(candidate.career, job)) return 0

        val perfNow = maxOf(candidate.career.performance, job.performanceScore.toFloat())
        val perfMod = workPerformanceModifier(candidate)
        val effort = candidate.career.plannedWorkEffort
        val deltaRange = when (effort) {
            WorkEffort.COAST -> -15..-5
            WorkEffort.NORMAL -> -2..5
            WorkEffort.GRIND -> 5..15
        }
        val bossDelta = when (effort) {
            WorkEffort.GRIND -> 2
            WorkEffort.COAST -> -3
            WorkEffort.NORMAL -> 0
        }
        val nextBoss = clampBoss(candidate.career.bossRelationship + bossDelta)
        val nextYears = candidate.career.yearsAtCurrentJob + 1
        val hasMentor = candidate.career.workplaceRoster.any { it.isMentor && it.relationshipLevel >= 60 }
        val promoThreshold = effectivePromotionThreshold(candidate, hasMentor)

        val rollCount = deltaRange.count().coerceAtLeast(1)
        val wins = deltaRange.count { d ->
            val afterPerf = clampPerformance(perfNow + d + perfMod)
            val strongCase = afterPerf >= promoThreshold && nextBoss > 0 && nextYears >= 1
            val legacyInterval = nextYears > 0 &&
                nextYears % PROMOTION_INTERVAL_YEARS == 0 &&
                afterPerf >= PROMOTION_THRESHOLD.toFloat()
            strongCase || legacyInterval
        }
        val exactWinPct = ((wins * 100f) / rollCount).roundToInt()

        val meanDelta = (deltaRange.first + deltaRange.last) / 2f
        val expectedPerf = clampPerformance(perfNow + meanDelta + perfMod)
        val perfFraction = (expectedPerf / promoThreshold).coerceIn(0f, 1f)
        val bossFactor = if (nextBoss > 0) 1f else ((nextBoss + 35f) / 40f).coerceIn(0.10f, 0.72f)
        val cycleProgress = when {
            nextYears % PROMOTION_INTERVAL_YEARS == 0 -> 9
            nextYears % PROMOTION_INTERVAL_YEARS == 2 -> 5
            else -> 2
        }
        val readiness = (perfFraction * 66f * bossFactor + cycleProgress + if (hasMentor) 6 else 0)
            .roundToInt()
            .coerceIn(2, 82)

        return when {
            exactWinPct >= 100 -> 100
            exactWinPct > 0 -> maxOf(exactWinPct, readiness).coerceIn(0, 99)
            else -> readiness
        }
    }

    /** Fires employee when performance falls below threshold; title moves to [CareerState.jobHistory]. */
    fun evaluateFiring(character: Character): Pair<Character, Boolean> {
        val job = character.career.currentJob ?: return character to false
        val perf = minOf(character.career.performance, job.performanceScore.toFloat())
        if (perf >= FIRING_THRESHOLD.toFloat()) {
            return character to false
        }

        return SeparationAndComebackEngine.separateFromJob(character, SeparationType.FIRED_FOR_CAUSE) to true
    }

    /** Voluntary resignation; clears [CareerState.currentJob] and appends title to history. */
    fun quitJob(character: Character): Character {
        if (character.career.currentJob == null) return character
        return SeparationAndComebackEngine.separateFromJob(character, SeparationType.RESIGNATION)
    }

    fun canRetire(character: Character): Boolean =
        character.age >= MIN_RETIREMENT_AGE &&
            character.career.currentJob != null &&
            !character.career.isRetired

    /** Mid-point pension quote for confirmation UI (actual rate is rolled at retirement). */
    fun estimateRetirementPension(character: Character): Int {
        val job = character.career.currentJob ?: return 0
        return calculatePensionAmount(
            annualSalary = calculateAnnualSalary(job),
            pensionRate = PENSION_RATE_MIDPOINT
        )
    }

    /**
     * Retires a character age 60+ with an active job: clears employment and sets yearly pension
     * to 40–60% of final salary (economy-scaled at retirement).
     */
    fun retire(
        character: Character,
        rng: GameRandom? = null
    ): RetirementResult {
        if (!canRetire(character)) return RetirementResult.Ineligible

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val job = character.career.currentJob!!
        val pensionRate = activeRng.nextDouble(PENSION_RATE_MIN, PENSION_RATE_MAX)
        val pension = calculatePensionAmount(
            annualSalary = calculateAnnualSalary(job),
            pensionRate = pensionRate
        )

        val retired = character.copy(
            career = character.career.copy(
                isRetired = true,
                pensionAmount = pension,
                currentJob = null,
                yearsAtCurrentJob = 0,
                jobHistory = character.career.jobHistory + job.title,
                isDeployed = false,
                pendingDeployment = false,
                companyName = null,
                currentEmployerId = null,
                employerEquityUnits = 0,
                annualRaiseFreezeYears = 0,
                yearPlan = YearPlan(),
                yearPlanCustomizedThisYear = false,
                annualGoals = emptyList(),
                activeStretchProjects = emptyList(),
                pendingReviewSummary = null,
                activeCounterOffer = null,
                cvTimeline = character.career.cvTimeline.map {
                    if (it.endYear == null) it.copy(endYear = character.birthYear + character.age, separationReason = "Retired") else it
                },
                performance = 50f,
                stress = 15f,
                bossRelationship = 0,
                colleagueRelationships = emptyMap(),
                officeWorkActionDoneThisYear = false,
                kissUpDoneThisYear = false,
                askPromotionDoneThisYear = false,
                networkColleagueDoneThisYear = false,
                activeRivalContention = null,
                mentorPersonId = null,
                managementState = ManagementState(
                    protegeGraduations = character.career.managementState.protegeGraduations,
                    legacyMentorshipPoints = character.career.managementState.legacyMentorshipPoints
                )
            ),
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness + RETIREMENT_HAPPINESS_BONUS)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Retired from ${job.title} with a pension of ${formatMoney(pension, character.countryCode)} per year."
            )
        )
        val retiredClean = JobModeEngine.clearModeOnSeparation(retired)
        return RetirementResult.Success(
            if (rng == null) GameRandom.stamp(retiredClean, activeRng) else retiredClean
        )
    }

    /** Event-driven delta to job performance, clamped 0–100. */
    fun applyPerformanceEffect(character: Character, delta: Int): Character {
        if (character.career.currentJob == null) return character
        return withPerformance(character, character.career.performance + delta)
    }

    /** One-time system event after [evaluatePromotion] succeeds. Assumes [character.career.currentJob] is set. */
    fun buildPromotionEvent(character: Character): LifeEvent {
        val job = character.career.currentJob!!
        return LifeEvent(
            id = PROMOTION_EVENT_ID,
            minAge = character.age,
            maxAge = character.age,
            text = "Your manager calls you in. After a strong review, you have been promoted to " +
                "${job.title} — Level ${job.level}. Your salary increases to " +
                "${formatMoney(job.baseSalary, character.countryCode)} per year.",
            choices = listOf(
                EventChoice(
                    label = "Celebrate with colleagues",
                    statEffects = mapOf("happiness" to 8),
                    resultText = "You bought sodas for the team. Morale is high."
                ),
                EventChoice(
                    label = "Stay humble and keep grinding",
                    statEffects = mapOf("smarts" to 2),
                    performanceEffect = 5,
                    resultText = "You thanked your boss and doubled down on your goals."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG)
        )
    }

    /** One-time system event after [evaluateFiring]. */
    fun buildFiringEvent(
        character: Character,
        formerTitle: String,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent {
        return LifeEvent(
            id = FIRING_EVENT_ID,
            minAge = character.age,
            maxAge = character.age,
            text = "Your employer lets you go from your role as $formerTitle due to poor performance. " +
                "On the way out they muttered: \"${insultCatalog.nextInsult(rng.asKotlinRandom())}\" " +
                "It is a tough day, but you can look for something new.",
            choices = listOf(
                EventChoice(
                    label = "Take it on the chin",
                    statEffects = mapOf("happiness" to -8),
                    resultText = "You cleared your desk and headed home quietly."
                ),
                EventChoice(
                    label = "Promise yourself a comeback",
                    statEffects = mapOf("happiness" to -3, "smarts" to 2),
                    resultText = "You updated your CV that same evening."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG)
        )
    }

    /**
     * Police bulletin or STEM briefing while employed. Independent of office politics.
     */
    fun buildJobFlavorEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent? {
        val jobId = character.career.currentJob?.id ?: return null
        if (character.career.isRetired) return null
        return when {
            isPoliceJob(jobId) && rng.nextFloat() < POLICE_FLAVOR_CHANCE ->
                buildPoliceBulletinEvent(character, rng)
            isStemJob(jobId) && rng.nextFloat() < STEM_FLAVOR_CHANCE ->
                buildStemBriefingEvent(character, rng)
            else -> null
        }
    }

    fun buildPoliceBulletinEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent {
        val bulletin = wantedCatalog.nextBulletin(rng.asKotlinRandom())
        return LifeEvent(
            id = "police_bulletin_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "A bulletin lands on your desk: $bulletin.",
            choices = listOf(
                EventChoice(
                    label = "Take the lead",
                    statEffects = mapOf("smarts" to 2),
                    performanceEffect = 4,
                    resultText = "You worked the case and logged every lead."
                ),
                EventChoice(
                    label = "Pass it to another unit",
                    statEffects = mapOf("happiness" to 1),
                    resultText = "You handed it off and stayed on your usual patrol."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG, ContentSafetyCatalog.TAG_VIOLENCE_AND_CRIME),
            weight = 8
        )
    }

    fun buildStemBriefingEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent {
        val headline = spaceNewsCatalog.nextHeadline(rng.asKotlinRandom())
        return LifeEvent(
            id = "stem_briefing_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "The lab channel is buzzing: $headline",
            choices = listOf(
                EventChoice(
                    label = "Read the paper",
                    statEffects = mapOf("smarts" to 3),
                    resultText = "You took notes and argued about the methodology at lunch."
                ),
                EventChoice(
                    label = "Keep your head down",
                    resultText = "You stayed on your own experiment."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG, ContentSafetyCatalog.TAG_VIOLENCE_AND_CRIME),
            weight = 8
        )
    }

    fun buildNewsEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent? {
        if (character.age < NEWS_MIN_AGE) return null
        if (isPoliceJob(character.career.currentJob?.id)) return null
        if (rng.nextFloat() > NEWS_CHANCE) return null
        val bulletin = wantedCatalog.nextBulletin(rng.asKotlinRandom())
        return LifeEvent(
            id = "wanted_news_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "Local news: authorities are seeking $bulletin.",
            choices = listOf(
                EventChoice(
                    label = "Follow the story",
                    statEffects = mapOf("smarts" to 1),
                    resultText = "You read the coverage and argued about it with friends."
                ),
                EventChoice(
                    label = "Change the channel",
                    resultText = "You let it fade into the rest of the day's noise."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG),
            weight = 4
        )
    }

    private fun isPoliceJob(jobId: String?): Boolean = jobId == POLICE_JOB_ID

    private fun isStemJob(jobId: String?): Boolean = jobId in STEM_JOB_IDS

    /** One-time layoff event (random downsizing, not performance-based). */
    fun buildDownsizingEvent(character: Character, formerTitle: String): LifeEvent {
        return LifeEvent(
            id = DOWNSIZING_EVENT_ID,
            minAge = character.age,
            maxAge = character.age,
            text = "The company announces layoffs. Despite your efforts as $formerTitle, your position " +
                "is cut in a restructuring.",
            choices = listOf(
                EventChoice(
                    label = "Accept the severance",
                    statEffects = mapOf("money" to 50_000, "happiness" to -5),
                    resultText = "You received a modest package and moved on."
                ),
                EventChoice(
                    label = "Appeal the decision",
                    statEffects = mapOf("happiness" to -8),
                    resultText = "HR said the decision was final. At least you tried."
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, ONE_TIME_TAG)
        )
    }

    /** Random layoff roll while employed and past minimum job age, scaled by macroeconomic climate. */
    fun shouldTriggerDownsizing(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): Boolean {
        if (character.career.currentJob == null) return false
        val climateMultiplier = when (character.economicState.climate) {
            com.maisha.game.data.model.EconomicClimate.BOOM -> 0.4f
            com.maisha.game.data.model.EconomicClimate.STEADY -> 1.0f
            com.maisha.game.data.model.EconomicClimate.INFLATION_SURGE -> 1.5f
            com.maisha.game.data.model.EconomicClimate.RECESSION -> 2.5f
        }
        val activeEmployer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val employerLayoffMult = EmployerEngine.layoffRiskMultiplier(activeEmployer)
        return character.age >= MIN_JOB_AGE && rng.nextFloat() < (DOWNSIZING_CHANCE * climateMultiplier * employerLayoffMult)
    }

    /** Clears job without performance check; applies happiness penalty and logs layoff. */
    fun applyDownsizing(character: Character): Pair<Character, String> {
        val job = character.career.currentJob ?: return character to ""
        val title = job.title
        val updated = clearEmployment(character, title, happinessDelta = -DOWNSIZING_HAPPINESS_PENALTY)
        return updated.copy(
            eventLog = EventLogCap.prepend(
                updated.eventLog,
                "Laid off from $title during company downsizing."
            )
        ) to title
    }

    fun workHarder(character: Character): OfficeActionResult =
        performOfficeAction(character, OfficeAction.WORK_HARDER)

    fun slackOff(character: Character): OfficeActionResult =
        performOfficeAction(character, OfficeAction.SLACK_OFF)

    fun kissUpToBoss(character: Character): OfficeActionResult =
        performOfficeAction(character, OfficeAction.KISS_UP)

    fun askForPromotion(character: Character): OfficeActionResult =
        performOfficeAction(character, OfficeAction.ASK_PROMOTION)

    fun requestRaise(character: Character): OfficeActionResult =
        performOfficeAction(character, OfficeAction.REQUEST_RAISE)

    fun performOfficeAction(
        character: Character,
        action: OfficeAction,
        rng: GameRandom? = null
    ): OfficeActionResult {
        if (!character.alive || character.career.currentJob == null || character.career.isRetired) {
            return OfficeActionResult.Ineligible
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        return when (action) {
            OfficeAction.WORK_HARDER, OfficeAction.SLACK_OFF -> {
                if (character.career.officeWorkActionDoneThisYear) {
                    return OfficeActionResult.AlreadyDone
                }
                when (action) {
                    OfficeAction.WORK_HARDER -> {
                        val updated = withPerformance(character, character.career.performance + 12f)
                            .let {
                                it.copy(
                                    stats = it.stats.copy(
                                        happiness = clampStat(it.stats.happiness - 3),
                                        health = clampStat(it.stats.health - 2)
                                    ),
                                    career = it.career.copy(
                                        stress = clampStress(it.career.stress + 14f),
                                        bossRelationship = clampBoss(it.career.bossRelationship + 3),
                                        officeWorkActionDoneThisYear = true,
                                        plannedWorkEffort = WorkEffort.GRIND
                                    )
                                )
                            }
                        val message = "You put in extra hours. Performance up, stress up."
                        OfficeActionResult.Success(
                            updated.copy(eventLog = EventLogCap.prepend(updated.eventLog, message)),
                            message
                        )
                    }
                    else -> {
                        val updated = withPerformance(character, character.career.performance - 10f)
                            .let {
                                it.copy(
                                    stats = it.stats.copy(
                                        happiness = clampStat(it.stats.happiness + 4)
                                    ),
                                    career = it.career.copy(
                                        stress = clampStress(it.career.stress - 12f),
                                        bossRelationship = clampBoss(it.career.bossRelationship - 5),
                                        officeWorkActionDoneThisYear = true,
                                        plannedWorkEffort = WorkEffort.COAST
                                    )
                                )
                            }
                        val message = "You coasted through the week. Less stress, weaker reviews."
                        OfficeActionResult.Success(
                            updated.copy(eventLog = EventLogCap.prepend(updated.eventLog, message)),
                            message
                        )
                    }
                }
            }
            OfficeAction.KISS_UP -> {
                if (character.career.kissUpDoneThisYear) return OfficeActionResult.AlreadyDone
                val colleagueHit = character.career.colleagueRelationships.mapValues {
                    (it.value - 4).coerceIn(-100, 100)
                }
                val updated = character.copy(
                    career = character.career.copy(
                        bossRelationship = clampBoss(character.career.bossRelationship + 12),
                        colleagueRelationships = colleagueHit,
                        stress = clampStress(character.career.stress + 3f),
                        kissUpDoneThisYear = true
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness + 1)
                    )
                )
                val message = "You flattered the boss. Standing improved — coworkers noticed."
                OfficeActionResult.Success(
                    updated.copy(eventLog = EventLogCap.prepend(updated.eventLog, message)),
                    message
                )
            }
            OfficeAction.ASK_PROMOTION -> {
                if (character.career.askPromotionDoneThisYear) return OfficeActionResult.AlreadyDone
                val job = character.career.currentJob!!
                if (job.level >= maxCareerLevel(character.career, job)) {
                    return OfficeActionResult.Denied(
                        character.copy(
                            career = character.career.copy(askPromotionDoneThisYear = true)
                        ),
                        "You're already at the top of this ladder."
                    )
                }
                val eligible = character.career.performance >= PROMOTION_OPPORTUNITY_PERFORMANCE &&
                    character.career.bossRelationship > 0
                return if (eligible) {
                    val once = promoteJob(
                        character.copy(
                            career = character.career.copy(askPromotionDoneThisYear = true)
                        ),
                        resetPerformance = true,
                        rng = activeRng
                    )
                    val stamped = if (rng == null) GameRandom.stamp(once, activeRng) else once
                    val message =
                        "Promotion approved — you're now ${stamped.career.currentJob?.title}."
                    OfficeActionResult.Success(
                        stamped.copy(eventLog = EventLogCap.prepend(stamped.eventLog, message)),
                        message
                    )
                } else {
                    val denied = character.copy(
                        career = character.career.copy(
                            askPromotionDoneThisYear = true,
                            bossRelationship = clampBoss(character.career.bossRelationship - 4),
                            stress = clampStress(character.career.stress + 6f)
                        ),
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness - 5)
                        )
                    )
                    val message =
                        "Promotion denied. Raise your performance above 90 and stay in the boss's good books."
                    OfficeActionResult.Denied(
                        denied.copy(eventLog = EventLogCap.prepend(denied.eventLog, message)),
                        message
                    )
                }
            }
            OfficeAction.REQUEST_RAISE -> {
                if (character.career.askPromotionDoneThisYear) return OfficeActionResult.AlreadyDone
                val job = character.career.currentJob!!
                val ok = character.career.performance >= 75f &&
                    character.career.bossRelationship >= 15
                return if (ok) {
                    val bump = (job.baseSalary * (0.06 + activeRng.nextDouble(0.0, 0.04)))
                        .roundToInt()
                    val updatedJob = job.copy(baseSalary = job.baseSalary + bump)
                    val updated = character.copy(
                        career = character.career.copy(
                            currentJob = updatedJob,
                            askPromotionDoneThisYear = true,
                            bossRelationship = clampBoss(character.career.bossRelationship + 2)
                        ),
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness + 6)
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    val message =
                        "Raise approved — +${formatMoney(bump, character.countryCode)} / year."
                    OfficeActionResult.Success(
                        stamped.copy(eventLog = EventLogCap.prepend(stamped.eventLog, message)),
                        message
                    )
                } else {
                    val denied = character.copy(
                        career = character.career.copy(
                            askPromotionDoneThisYear = true,
                            stress = clampStress(character.career.stress + 5f)
                        ),
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness - 3)
                        )
                    )
                    val message = "Raise denied. Build performance and boss trust first."
                    OfficeActionResult.Denied(
                        denied.copy(eventLog = EventLogCap.prepend(denied.eventLog, message)),
                        message
                    )
                }
            }
            OfficeAction.SEARCH_JOBS -> {
                val message = "You browsed openings after hours — check Job Listings below."
                OfficeActionResult.Success(
                    character.copy(
                        eventLog = EventLogCap.prepend(character.eventLog, message)
                    ),
                    message
                )
            }
            OfficeAction.NETWORK_COLLEAGUE -> {
                if (character.career.networkColleagueDoneThisYear) {
                    return OfficeActionResult.AlreadyDone
                }
                val colleagues = character.career.colleagueRelationships
                if (colleagues.isEmpty()) return OfficeActionResult.Ineligible
                val target = colleagues.minByOrNull { it.value }?.key
                    ?: colleagues.keys.toList().pickRandom(activeRng)
                val updatedMap = colleagues.toMutableMap()
                updatedMap[target] = ((updatedMap[target] ?: 30) + 14).coerceIn(-100, 100)
                val updated = character.copy(
                    career = character.career.copy(
                        colleagueRelationships = updatedMap,
                        stress = clampStress(character.career.stress - 4f),
                        networkColleagueDoneThisYear = true,
                        bossRelationship = clampBoss(character.career.bossRelationship + 1)
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness + 3)
                    )
                )
                val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                val message = "Coffee with $target — your standing with them improved."
                OfficeActionResult.Success(
                    stamped.copy(eventLog = EventLogCap.prepend(stamped.eventLog, message)),
                    message
                )
            }
        }
    }

    fun generateWorkplaceRoster(
        countryCode: String,
        seed: Int = 0,
        rng: GameRandom = GameRandom.unseeded()
    ): List<WorkplacePerson> = WorkplaceV2Engine.generateTeamRoster(
        countryCode = countryCode,
        roleLevel = 1,
        rng = rng
    )

    fun ensureWorkplaceRoster(
        character: Character,
        rng: GameRandom? = null
    ): Character {
        if (character.career.currentJob == null) return character
        if (character.career.workplaceRoster.isNotEmpty()) return character
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val roster = WorkplaceV2Engine.generateTeamRoster(
            countryCode = character.countryCode,
            roleLevel = character.career.currentJob?.level ?: 1,
            employerId = character.career.currentEmployerId,
            rng = activeRng
        )
        val updated = character.copy(
            career = character.career.copy(workplaceRoster = roster)
        )
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    fun handleWorkplaceAction(
        character: Character,
        personId: String,
        action: WorkplaceAction,
        rng: GameRandom? = null
    ): Pair<Character, WorkplaceActionResult> {
        val roster = character.career.workplaceRoster
        val personIndex = roster.indexOfFirst { it.id == personId }
        if (personIndex == -1 || character.career.currentJob == null) {
            return character to WorkplaceActionResult.Ineligible
        }
        val target = roster[personIndex]
        if (target.interactedThisYear) {
            return character to WorkplaceActionResult.Denied(character, "You already interacted with ${target.name} this year.")
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        return when (action) {
            WorkplaceAction.SCHMOOZE -> {
                val praiseBonus = activeRng.nextInt(8, 16)
                val backfire = target.strictness > 75 && activeRng.nextFloat() < 0.25f
                if (backfire) {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 5).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(workplaceRoster = updatedRoster),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} saw through your flattery and seemed annoyed."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Denied(stamped, "${target.name} rolled their eyes at your flattery.")
                } else {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel + praiseBonus).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            bossRelationship = if (target.isSupervisor) (character.career.bossRelationship + 10).coerceIn(-100, 100) else character.career.bossRelationship
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Complimented ${target.name}'s work and earned their appreciation."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Success(stamped, "You schmoozed with ${target.name} (+${praiseBonus}% bond).")
                }
            }

            WorkplaceAction.ASK_RAISE -> {
                if (!target.isSupervisor) {
                    return character to WorkplaceActionResult.Ineligible
                }
                val updatedTarget = target.copy(interactedThisYear = true)
                val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                val chance = ((character.career.performance - 40) / 100f * 0.6f + target.relationshipLevel / 100f * 0.4f).coerceIn(0.1f, 0.85f)
                if (activeRng.nextFloat() < chance) {
                    val raisePct = activeRng.nextInt(8, 16)
                    val oldJob = character.career.currentJob!!
                    val newSalary = (oldJob.baseSalary * (1f + raisePct / 100f)).roundToInt()
                    val updatedJob = oldJob.copy(baseSalary = newSalary)
                    val updated = character.copy(
                        career = character.career.copy(currentJob = updatedJob, workplaceRoster = updatedRoster),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 10)),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} approved a $raisePct% salary raise to ${formatMoney(newSalary, character.countryCode)}!"
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Success(stamped, "Raise approved! Salary is now ${formatMoney(newSalary, character.countryCode)}.")
                } else {
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            stress = (character.career.stress + 6f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} denied your request for a raise, citing company budget."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Denied(stamped, "${target.name} denied your raise request.")
                }
            }

            WorkplaceAction.ASK_PROMOTION -> {
                if (!target.isSupervisor) {
                    return character to WorkplaceActionResult.Ineligible
                }
                val updatedTarget = target.copy(interactedThisYear = true)
                val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                if (character.career.performance < 65f || target.relationshipLevel < 40) {
                    val updated = character.copy(
                        career = character.career.copy(workplaceRoster = updatedRoster),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} told you to focus on your performance before asking for a promotion."
                        )
                    )
                    return updated to WorkplaceActionResult.Denied(updated, "${target.name} said your performance isn't ready.")
                }
                val currentJob = character.career.currentJob!!
                val maxLevel = maxCareerLevel(character.career, currentJob)
                if (currentJob.level >= maxLevel) {
                    val updated = character.copy(career = character.career.copy(workplaceRoster = updatedRoster))
                    return updated to WorkplaceActionResult.Denied(updated, "You are already at the top rung of this track.")
                }
                val promoted = promoteJob(
                    character = character.copy(
                        career = character.career.copy(workplaceRoster = updatedRoster)
                    ),
                    resetPerformance = false,
                    rng = activeRng
                )
                val newTitle = promoted.career.currentJob?.title ?: currentJob.title
                val finalChar = promoted.copy(
                    career = promoted.career.copy(performance = 55f),
                    stats = promoted.stats.copy(happiness = clampStat(character.stats.happiness + 18)),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "Promoted to $newTitle by ${target.name}!"
                    )
                )
                finalChar to WorkplaceActionResult.Success(finalChar, "Congratulations! You have been promoted to $newTitle!")
            }

            WorkplaceAction.COLLABORATE -> {
                val relBonus = activeRng.nextInt(10, 18)
                val perfBonus = activeRng.nextInt(6, 12).toFloat()
                val updatedTarget = target.copy(
                    relationshipLevel = (target.relationshipLevel + relBonus).coerceIn(0, 100),
                    interactedThisYear = true
                )
                val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                val updated = character.copy(
                    career = character.career.copy(
                        workplaceRoster = updatedRoster,
                        performance = (character.career.performance + perfBonus).coerceIn(0f, 100f),
                        stress = (character.career.stress - 5f).coerceIn(0f, 100f)
                    ),
                    stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 4)),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "Collaborated on a project with ${target.name} with great teamwork."
                    )
                )
                val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                stamped to WorkplaceActionResult.Success(stamped, "Great collaboration with ${target.name} (+Performance, +Bond).")
            }

            WorkplaceAction.PRANK -> {
                val prankSucceeded = target.strictness < 60 && activeRng.nextFloat() < 0.70f
                if (prankSucceeded) {
                    val updatedTarget = target.copy(interactedThisYear = true)
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(workplaceRoster = updatedRoster),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 10)),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Pulled a hilarious office prank on ${target.name} and the whole team cracked up."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Success(stamped, "The prank on ${target.name} was a hilarious hit!")
                } else {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 20).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            performance = (character.career.performance - 6f).coerceIn(0f, 100f),
                            stress = (character.career.stress + 10f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} was deeply offended by your prank and filed a complaint!"
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Denied(stamped, "${target.name} took offense and reported you.")
                }
            }

            WorkplaceAction.REPORT_HR -> {
                val justified = target.relationshipLevel < 35 || target.competence < 40
                if (justified) {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 15).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            stress = (character.career.stress - 8f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Reported ${target.name}'s misconduct to HR. Management issued a warning."
                        )
                    )
                    updated to WorkplaceActionResult.Success(updated, "HR investigated and reprimanded ${target.name}.")
                } else {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 25).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            performance = (character.career.performance - 5f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "HR dismissed your complaint against ${target.name} as unsubstantiated."
                        )
                    )
                    updated to WorkplaceActionResult.Denied(updated, "HR found no wrongdoing by ${target.name}.")
                }
            }

            WorkplaceAction.OFFICE_ROMANCE -> {
                if (target.isSupervisor) {
                    return character to WorkplaceActionResult.Denied(character, "Dating your direct supervisor violates company ethics policy.")
                }
                if (character.hasSpouse()) {
                    return character to WorkplaceActionResult.Denied(character, "You are already in a relationship!")
                }
                val accepted = target.relationshipLevel >= 50 && character.stats.looks >= 35 && activeRng.nextFloat() < 0.75f
                val updatedTarget = target.copy(
                    relationshipLevel = if (accepted) (target.relationshipLevel + 15).coerceIn(0, 100) else (target.relationshipLevel - 10).coerceIn(0, 100),
                    interactedThisYear = true
                )
                val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                if (accepted) {
                    val partner = Person(
                        id = activeRng.nextUuid(),
                        name = target.name,
                        relation = RelationType.SPOUSE,
                        gender = if (activeRng.nextBoolean()) Gender.MALE else Gender.FEMALE,
                        age = (character.age + activeRng.nextInt(-3, 4)).coerceAtLeast(18),
                        relationshipLevel = updatedTarget.relationshipLevel,
                        occupation = target.role,
                        avatarConfig = target.avatarConfig,
                        countryCode = character.countryCode,
                        isMarried = false,
                        stage = RelationshipStage.CASUAL,
                        traits = TraitEngine.rollNpcTraits(activeRng)
                    )
                    val updated = character.copy(
                        family = character.family + partner,
                        career = character.career.copy(workplaceRoster = updatedRoster),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 20)),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Sparked an office romance with coworker ${target.name}!"
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Success(stamped, "${target.name} said YES! You are now dating.")
                } else {
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            stress = (character.career.stress + 5f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} gently declined your advances to keep things professional."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Denied(stamped, "${target.name} prefers to stay professional.")
                }
            }

            WorkplaceAction.MENTOR_REQUEST -> {
                val eligibleMentor = target.isSupervisor || target.competence >= 60
                if (!eligibleMentor) {
                    val updatedTarget = target.copy(interactedThisYear = true)
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(career = character.career.copy(workplaceRoster = updatedRoster))
                    return updated to WorkplaceActionResult.Denied(updated, "${target.name} doesn't have the senior experience to mentor you.")
                }
                val willing = target.relationshipLevel >= 35 && target.strictness <= 80
                if (willing) {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel + 12).coerceIn(0, 100),
                        isMentor = true,
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            mentorPersonId = updatedTarget.id,
                            performance = (character.career.performance + 10f).coerceIn(0f, 100f),
                            bossRelationship = if (target.isSupervisor) (character.career.bossRelationship + 8).coerceIn(-100, 100) else character.career.bossRelationship
                        ),
                        stats = character.stats.copy(
                            smarts = clampStat(character.stats.smarts + 2),
                            happiness = clampStat(character.stats.happiness + 5)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} agreed to mentor you, sharing industry wisdom and sharpening your workflow."
                        )
                    )
                    updated to WorkplaceActionResult.Success(updated, "${target.name} accepted your mentorship request (+Performance, +Smarts).")
                } else {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 4).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            stress = (character.career.stress + 5f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} declined to mentor you, citing a packed schedule."
                        )
                    )
                    updated to WorkplaceActionResult.Denied(updated, "${target.name} is too busy to take on a mentee.")
                }
            }

            WorkplaceAction.PITCH_PROJECT -> {
                val pitchChance = ((character.stats.smarts * 0.4f + character.career.performance * 0.4f + target.relationshipLevel * 0.2f) / 100f).coerceIn(0.15f, 0.85f)
                val pitchSucceeded = activeRng.nextFloat() < pitchChance
                if (pitchSucceeded) {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel + 15).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            performance = (character.career.performance + 15f).coerceIn(0f, 100f),
                            bossRelationship = if (target.isSupervisor) (character.career.bossRelationship + 12).coerceIn(-100, 100) else character.career.bossRelationship,
                            internalVentureSeeded = true
                        ),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 8)),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Your project pitch to ${target.name} was approved! Leadership took notice of your initiative."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Success(stamped, "Project pitch greenlit by ${target.name}! (+Performance, +Standing).")
                } else {
                    val updatedTarget = target.copy(
                        relationshipLevel = (target.relationshipLevel - 5).coerceIn(0, 100),
                        interactedThisYear = true
                    )
                    val updatedRoster = roster.toMutableList().apply { set(personIndex, updatedTarget) }
                    val updated = character.copy(
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            stress = (character.career.stress + 8f).coerceIn(0f, 100f)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "${target.name} critiqued your project proposal and turned it down."
                        )
                    )
                    val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
                    stamped to WorkplaceActionResult.Denied(stamped, "${target.name} rejected your project pitch.")
                }
            }
        }
    }

    /** Completes a critical work milestone to help lift a Performance Improvement Plan (PIP). */
    fun workPipDeliverable(
        character: Character,
        rng: GameRandom? = null
    ): Pair<Character, WorkplaceActionResult> {
        val job = character.career.currentJob ?: return character to WorkplaceActionResult.Ineligible
        if (!character.career.onPip) return character to WorkplaceActionResult.Ineligible
        if (character.career.pipDeliverableCompletedThisYear) {
            return character to WorkplaceActionResult.Denied(character, "You already submitted your PIP milestone this year.")
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val perfGain = activeRng.nextInt(14, 20).toFloat()
        val stressGain = 12f
        val updated = character.copy(
            career = character.career.copy(
                performance = (character.career.performance + perfGain).coerceIn(0f, 100f),
                stress = (character.career.stress + stressGain).coerceIn(0f, 100f),
                pipDeliverableCompletedThisYear = true
            ),
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness - 4)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Worked late nights to finish your critical PIP deliverable on time (+${perfGain.roundToInt()}% performance)."
            )
        )
        val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
        return stamped to WorkplaceActionResult.Success(stamped, "PIP milestone submitted! Your job is much safer.")
    }

    /** Appeals an unfair PIP evaluation to Human Resources. */
    fun rebutPipWithHR(
        character: Character,
        rng: GameRandom? = null
    ): Pair<Character, WorkplaceActionResult> {
        val job = character.career.currentJob ?: return character to WorkplaceActionResult.Ineligible
        if (!character.career.onPip) return character to WorkplaceActionResult.Ineligible
        if (character.career.pipAppealedThisYear) {
            return character to WorkplaceActionResult.Denied(character, "You have already appealed to HR this year.")
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val appealChance = ((character.stats.smarts * 0.6f + (character.career.bossRelationship + 100) * 0.2f) / 100f).coerceIn(0.15f, 0.75f)
        val appealWon = activeRng.nextFloat() < appealChance
        return if (appealWon) {
            val updated = character.copy(
                career = character.career.copy(
                    onPip = false,
                    pipAppealedThisYear = true,
                    stress = (character.career.stress - 15f).coerceIn(0f, 100f)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness + 15)
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "HR reviewed your evidence, found the evaluation unwarranted, and cancelled your PIP!"
                )
            )
            val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
            stamped to WorkplaceActionResult.Success(stamped, "HR appeal upheld! Your PIP was overturned.")
        } else {
            val updated = character.copy(
                career = character.career.copy(
                    pipAppealedThisYear = true,
                    bossRelationship = clampBoss(character.career.bossRelationship - 15),
                    stress = (character.career.stress + 10f).coerceIn(0f, 100f)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 8)
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "HR backed your manager's assessment. Your appeal was dismissed."
                )
            )
            val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
            stamped to WorkplaceActionResult.Denied(stamped, "HR dismissed your appeal. Tension with management worsened.")
        }
    }

    /** True when performance ≥ 90 and boss standing is positive — ready to ask. */
    fun isPromotionReady(character: Character): Boolean {
        val job = character.career.currentJob ?: return false
        if (job.level >= maxCareerLevel(character.career, job)) return false
        val perf = maxOf(character.career.performance, job.performanceScore.toFloat())
        return perf >= PROMOTION_OPPORTUNITY_PERFORMANCE && character.career.bossRelationship > 0
    }

    fun isBurnoutRisk(character: Character): Boolean =
        character.career.currentJob != null &&
            character.career.stress >= BURNOUT_STRESS_THRESHOLD

    fun canAskForPromotion(character: Character): Boolean =
        character.career.currentJob != null &&
            !character.career.askPromotionDoneThisYear &&
            (character.career.currentJob?.level ?: 99) <
            maxCareerLevel(character.career, character.career.currentJob!!)

    /**
     * Random office-politics dilemma while employed (~18% / year after firing/promotion checks).
     */
    fun buildOfficePoliticsEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent? {
        if (character.career.currentJob == null || character.career.isRetired) return null
        val perf = maxOf(
            character.career.performance,
            character.career.currentJob!!.performanceScore.toFloat()
        )
        // Low performance + cold boss → PIP is more likely than random drama.
        if (perf < 45f && character.career.bossRelationship < 5 && rng.nextFloat() < 0.55f) {
            return buildPipEvent(character)
        }
        if (rng.nextFloat() > OFFICE_POLITICS_CHANCE) return null
        val roll = rng.nextFloat()
        return when {
            roll < 0.25f -> buildPassedOverEvent(character)
            roll < 0.50f -> buildOfficeRomanceEvent(character, rng)
            roll < 0.72f -> buildCorporateCrimeEvent(character)
            roll < 0.88f -> buildCreditStealEvent(character, rng)
            else -> buildPipEvent(character)
        }
    }

    fun applyOfficePoliticsAction(
        character: Character,
        action: OfficePoliticsAction
    ): Character {
        val job = character.career.currentJob
        return when (action) {
            OfficePoliticsAction.CONFRONT_BOSS -> character.copy(
                career = character.career.copy(
                    bossRelationship = clampBoss(character.career.bossRelationship - 15),
                    stress = clampStress(character.career.stress + 10f),
                    performance = clampPerformance(character.career.performance + 2f)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 4)
                )
            ).let { withPerformance(it, it.career.performance) }
            OfficePoliticsAction.ACCEPT_PASS_OVER -> character.copy(
                career = character.career.copy(
                    stress = clampStress(character.career.stress + 4f),
                    bossRelationship = clampBoss(character.career.bossRelationship - 2)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 6)
                )
            )
            OfficePoliticsAction.LOOK_FOR_JOB -> {
                if (job == null) character
                else clearEmployment(character, job.title, happinessDelta = -1).copy(
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You walked out to hunt for a better role."
                    )
                )
            }
            OfficePoliticsAction.ENGAGE_ROMANCE -> {
                val name = character.career.colleagueRelationships.keys.firstOrNull() ?: "a coworker"
                val updatedColleagues = character.career.colleagueRelationships.toMutableMap()
                updatedColleagues[name] =
                    ((updatedColleagues[name] ?: 40) + 20).coerceIn(-100, 100)
                character.copy(
                    career = character.career.copy(
                        colleagueRelationships = updatedColleagues,
                        stress = clampStress(character.career.stress + 8f),
                        bossRelationship = clampBoss(character.career.bossRelationship - 3)
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness + 8)
                    )
                )
            }
            OfficePoliticsAction.DECLINE_ROMANCE -> character.copy(
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 1)
                ),
                career = character.career.copy(
                    stress = clampStress(character.career.stress - 2f)
                )
            )
            OfficePoliticsAction.EMBEZZLE -> character // GameEngine routes to CrimeEngine
            OfficePoliticsAction.WHISTLEBLOW -> character.copy(
                career = character.career.copy(
                    bossRelationship = clampBoss(character.career.bossRelationship - 25),
                    stress = clampStress(character.career.stress + 15f),
                    performance = clampPerformance(character.career.performance + 5f)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 2),
                    karma = clampStat(character.stats.karma + 12)
                )
            ).let { withPerformance(it, it.career.performance) }
            OfficePoliticsAction.STAY_SILENT -> character.copy(
                career = character.career.copy(
                    stress = clampStress(character.career.stress + 6f)
                ),
                stats = character.stats.copy(
                    karma = clampStat(character.stats.karma - 4),
                    happiness = clampStat(character.stats.happiness - 3)
                )
            )
            OfficePoliticsAction.ACCEPT_PIP -> withPerformance(
                character.copy(
                    career = character.career.copy(
                        stress = clampStress(character.career.stress + 12f),
                        bossRelationship = clampBoss(character.career.bossRelationship + 4),
                        plannedWorkEffort = WorkEffort.GRIND
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness - 5),
                        health = clampStat(character.stats.health - 3)
                    )
                ),
                character.career.performance + 8f
            )
            OfficePoliticsAction.QUIT_OVER_PIP -> {
                if (job == null) character
                else clearEmployment(character, job.title, happinessDelta = 2).copy(
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You resigned rather than stay on a performance plan."
                    )
                )
            }
            OfficePoliticsAction.DEFEND_CREDIT -> {
                val rival = character.career.colleagueRelationships.minByOrNull { it.value }?.key
                val map = character.career.colleagueRelationships.toMutableMap()
                if (rival != null) {
                    map[rival] = ((map[rival] ?: 0) - 12).coerceIn(-100, 100)
                }
                withPerformance(
                    character.copy(
                        career = character.career.copy(
                            colleagueRelationships = map,
                            bossRelationship = clampBoss(character.career.bossRelationship + 6),
                            stress = clampStress(character.career.stress + 5f)
                        ),
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness + 2)
                        )
                    ),
                    character.career.performance + 4f
                )
            }
            OfficePoliticsAction.LET_CREDIT_GO -> character.copy(
                career = character.career.copy(
                    stress = clampStress(character.career.stress + 8f),
                    bossRelationship = clampBoss(character.career.bossRelationship - 3),
                    activeStretchProjects = character.career.activeStretchProjects.map { it.copy(creditAtRisk = true) }
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 6)
                )
            ).let { withPerformance(it, it.career.performance - 3f) }
        }
    }

    private fun buildPassedOverEvent(character: Character): LifeEvent {
        val rival = character.career.colleagueRelationships.maxByOrNull { it.value }?.key
            ?: "a coworker"
        return LifeEvent(
            id = "office_passed_over_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "The boss promotes $rival instead of you — even though your numbers looked stronger.",
            choices = listOf(
                EventChoice(
                    label = "Confront the boss",
                    resultText = "You spoke up. It got tense.",
                    officePoliticsAction = OfficePoliticsAction.CONFRONT_BOSS.name,
                    statEffects = mapOf("happiness" to -2)
                ),
                EventChoice(
                    label = "Accept it quietly",
                    resultText = "You swallowed it and kept working.",
                    officePoliticsAction = OfficePoliticsAction.ACCEPT_PASS_OVER.name
                ),
                EventChoice(
                    label = "Start looking for another job",
                    resultText = "You cleared your desk and walked.",
                    officePoliticsAction = OfficePoliticsAction.LOOK_FOR_JOB.name
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, OFFICE_POLITICS_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG),
            weight = 9
        )
    }

    private fun buildOfficeRomanceEvent(
        character: Character,
        rng: GameRandom
    ): LifeEvent {
        val crush = character.career.colleagueRelationships.keys.pickRandomOrNull(rng) ?: "a coworker"
        return LifeEvent(
            id = "office_romance_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "$crush has been lingering by your desk. Office romance could mean drama — or HR.",
            choices = listOf(
                EventChoice(
                    label = "Engage — carefully",
                    resultText = "Sparks fly. Rumors will too.",
                    officePoliticsAction = OfficePoliticsAction.ENGAGE_ROMANCE.name,
                    statEffects = mapOf("happiness" to 5)
                ),
                EventChoice(
                    label = "Keep it professional",
                    resultText = "You drew a clear line.",
                    officePoliticsAction = OfficePoliticsAction.DECLINE_ROMANCE.name
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, OFFICE_POLITICS_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG, ContentSafetyCatalog.TAG_MATURE_ROMANCE),
            weight = 8
        )
    }

    private fun buildCorporateCrimeEvent(character: Character): LifeEvent {
        return LifeEvent(
            id = "office_corporate_crime_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "You find evidence of cooked books — and a loose path to siphon funds yourself.",
            choices = listOf(
                EventChoice(
                    label = "Steal company funds",
                    resultText = "You try to skim from the accounts.",
                    officePoliticsAction = OfficePoliticsAction.EMBEZZLE.name,
                    triggersCrime = "FRAUD",
                    statEffects = mapOf("karma" to -10)
                ),
                EventChoice(
                    label = "Report it (whistleblow)",
                    resultText = "You escalate to compliance. Careers may burn.",
                    officePoliticsAction = OfficePoliticsAction.WHISTLEBLOW.name,
                    statEffects = mapOf("karma" to 8)
                ),
                EventChoice(
                    label = "Stay silent",
                    resultText = "You pretend you saw nothing.",
                    officePoliticsAction = OfficePoliticsAction.STAY_SILENT.name
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, OFFICE_POLITICS_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG, ContentSafetyCatalog.TAG_VIOLENCE_AND_CRIME),
            weight = 7
        )
    }

    private fun buildPipEvent(character: Character): LifeEvent {
        return LifeEvent(
            id = "office_pip_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "HR puts you on a performance improvement plan. Sixty days to turn it around — or else.",
            choices = listOf(
                EventChoice(
                    label = "Accept the PIP and grind",
                    resultText = "You signed the plan and buried yourself in work.",
                    officePoliticsAction = OfficePoliticsAction.ACCEPT_PIP.name,
                    performanceEffect = 5
                ),
                EventChoice(
                    label = "Quit on the spot",
                    resultText = "You walked. Dignity intact, paycheck gone.",
                    officePoliticsAction = OfficePoliticsAction.QUIT_OVER_PIP.name
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, OFFICE_POLITICS_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG),
            weight = 10
        )
    }

    private fun buildCreditStealEvent(
        character: Character,
        rng: GameRandom
    ): LifeEvent {
        val rival = character.career.colleagueRelationships
            .minByOrNull { it.value }?.key
            ?: character.career.colleagueRelationships.keys.pickRandomOrNull(rng)
            ?: "a coworker"
        return LifeEvent(
            id = "office_credit_steal_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "$rival presents your work in the all-hands as their own. The room applauds.",
            choices = listOf(
                EventChoice(
                    label = "Call it out calmly",
                    resultText = "You set the record straight — awkwardly, but clearly.",
                    officePoliticsAction = OfficePoliticsAction.DEFEND_CREDIT.name,
                    performanceEffect = 3
                ),
                EventChoice(
                    label = "Let it slide",
                    resultText = "You stayed quiet. It still stings.",
                    officePoliticsAction = OfficePoliticsAction.LET_CREDIT_GO.name,
                    statEffects = mapOf("happiness" to -4)
                )
            ),
            tags = listOf(CAREER_SYSTEM_TAG, OFFICE_POLITICS_TAG, ONE_TIME_TAG, REQUIRES_JOB_TAG, ContentSafetyCatalog.TAG_MATURE_ROMANCE),
            weight = 8
        )
    }

    private fun promoteJob(
        character: Character,
        resetPerformance: Boolean,
        rng: GameRandom = GameRandom.unseeded(),
        preferredBranchOverride: String? = null
    ): Character {
        val job = character.career.currentJob ?: return character
        val nextRole = CareerGraphService.selectNextRoleForPromotion(
            career = character.career,
            preferredBranchOverride = preferredBranchOverride,
            rng = rng,
            catalog = careerGraphCatalog
        )
        val activeEmployer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val salaryBump = if (character.career.annualRaiseFreezeYears > 0) {
            1.0
        } else {
            (1.15 + rng.nextDouble(0.0, 0.08)) * EmployerEngine.salaryMultiplier(activeEmployer).coerceIn(0.92f, 1.12f)
        }
        val perf = if (resetPerformance) 58f else character.career.performance
        if (nextRole != null) {
            val newPay = CareerGraphService.resolvePromotedPay(
                currentSalary = job.baseSalary,
                nextRole = nextRole,
                countryCode = character.countryCode,
                salaryBumpMultiplier = salaryBump,
                catalog = careerGraphCatalog
            )
            val promotedJob = job.copy(
                level = nextRole.level,
                title = nextRole.defaultTitle,
                baseSalary = newPay,
                performanceScore = perf.roundToInt()
            )
            return JobModeEngine.syncModeOnHireOrPromotion(
                WorkplaceV2Engine.ensureManagementDirectReports(
                    character.copy(
                        career = character.career.copy(
                            currentJob = promotedJob,
                            roleId = nextRole.id,
                            branchId = nextRole.branchId,
                            unlockedBranchIds = (character.career.unlockedBranchIds + nextRole.branchId).distinct(),
                            performance = perf,
                            stress = clampStress(character.career.stress - 5f),
                            bossRelationship = clampBoss(character.career.bossRelationship + 5),
                            yearsAtCurrentJob = 0,
                            roleXp = 0,
                            promotionsEarned = character.career.promotionsEarned + 1,
                            activeRivalContention = null
                        ),
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness + 8)
                        )
                    ),
                    rng = rng
                ),
                rng = rng,
                catalog = careerGraphCatalog
            )
        }
        val newLevel = (job.level + 1).coerceAtMost(maxCareerLevel(character.career, job))
        val newTitle = JobLadder.titleFor(job.id, newLevel, job.title)
        val promotedJob = job.copy(
            level = newLevel,
            title = newTitle,
            baseSalary = (job.baseSalary * salaryBump).roundToInt(),
            performanceScore = perf.roundToInt()
        )
        return JobModeEngine.syncModeOnHireOrPromotion(
            WorkplaceV2Engine.ensureManagementDirectReports(
                character.copy(
                    career = character.career.copy(
                        currentJob = promotedJob,
                        performance = perf,
                        stress = clampStress(character.career.stress - 5f),
                        bossRelationship = clampBoss(character.career.bossRelationship + 5),
                        yearsAtCurrentJob = 0,
                        promotionsEarned = character.career.promotionsEarned + 1,
                        activeRivalContention = null
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness + 8)
                    )
                ),
                rng = rng
            ),
            rng = rng,
            catalog = careerGraphCatalog
        )
    }

    fun maxCareerLevel(career: CareerState, job: Job): Int =
        CareerGraphService.maxLevelForCareer(career, job, careerGraphCatalog)

    fun progressionSnapshot(character: Character): CareerProgressionSnapshot? {
        val job = character.career.currentJob ?: return null
        return CareerGraphService.snapshot(character.career, job, careerGraphCatalog)
    }

    fun selectCareerBranch(character: Character, branchId: String): Character =
        CareerGraphService.selectCareerBranch(character, branchId, careerGraphCatalog)

    fun performLateralMove(character: Character, targetRoleId: String): Pair<Character, CareerResult> {
        val job = character.career.currentJob ?: return character to CareerResult.Rejected
        val currentRoleId = character.career.roleId ?: return character to CareerResult.Rejected
        val allowed = careerGraphCatalog.lateralRolesFrom(currentRoleId)
        val target = allowed.firstOrNull { it.id == targetRoleId } ?: return character to CareerResult.Rejected
        val newSalary = maxOf(
            job.baseSalary,
            careerGraphCatalog.resolveRoleSalary(target, character.countryCode)
        )
        val movedJob = job.copy(
            title = target.defaultTitle,
            level = target.level,
            baseSalary = newSalary
        )
        val updated = character.copy(
            career = character.career.copy(
                currentJob = movedJob,
                industryId = careerGraphCatalog.pathById(target.pathId)?.industryId ?: character.career.industryId,
                pathId = target.pathId,
                roleId = target.id,
                branchId = target.branchId,
                preferredBranchId = target.branchId,
                unlockedBranchIds = (character.career.unlockedBranchIds + target.branchId).distinct(),
                yearsAtCurrentJob = 0,
                roleXp = 0
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Moved laterally into ${target.defaultTitle} (L${target.level})."
            )
        )
        return updated to CareerResult.Hired(movedJob)
    }

    /** Backfill company, colleagues, and synced performance for older saves. */
    fun ensureWorkplaceInitialized(character: Character): Character {
        val withComp = CompetencyEngine.ensureCompetenciesInitialized(character)
        val job = withComp.career.currentJob ?: return withComp
        var career = CareerGraphService.migrateCareerState(
            career = withComp.career,
            countryCode = withComp.countryCode,
            catalog = careerGraphCatalog
        )
        var changed = (withComp != character) || (career != withComp.career)
        val activeJob = career.currentJob ?: job
        val seed = character.name.hashCode() xor activeJob.id.hashCode()
        if (career.companyName.isNullOrBlank()) {
            career = career.copy(companyName = JobLadder.randomCompanyName(seed))
            changed = true
        }
        if (career.colleagueRelationships.isEmpty()) {
            career = career.copy(colleagueRelationships = JobLadder.defaultColleagues(seed))
            changed = true
        }
        if (career.performance == 50f && activeJob.performanceScore != 50) {
            career = career.copy(performance = activeJob.performanceScore.toFloat())
            changed = true
        } else if (activeJob.performanceScore != career.performance.roundToInt()) {
            career = career.copy(
                currentJob = activeJob.copy(performanceScore = career.performance.roundToInt())
            )
            changed = true
        }
        val baseCompAndGraph = if (!changed) character else character.copy(career = career)
        return EmployerEngine.ensureEmployerInitialized(
            character = baseCompAndGraph,
            rng = GameRandom.forCharacter(baseCompAndGraph),
            catalog = careerGraphCatalog
        ).let { WorkYearEngine.ensureAnnualGoalsInitialized(it, careerGraphCatalog) }
            .let { JobMarketEngine.ensureCvTimelineSynced(it) }
            .let {
                if (it.career.lastCompensation == null && it.career.currentJob != null) {
                    it.copy(career = it.career.copy(lastCompensation = CompensationEngine.computeTotalCompensation(it, careerGraphCatalog)))
                } else it
            }
    }

    private fun clearEmployment(
        character: Character,
        title: String,
        happinessDelta: Int
    ): Character = JobModeEngine.clearModeOnSeparation(
        character.copy(
        career = character.career.copy(
            currentJob = null,
            yearsAtCurrentJob = 0,
            jobHistory = character.career.jobHistory + title,
            isDeployed = false,
            pendingDeployment = false,
            companyName = null,
            currentEmployerId = null,
            employerEquityUnits = 0,
            annualRaiseFreezeYears = 0,
            yearPlan = YearPlan(),
            yearPlanCustomizedThisYear = false,
            annualGoals = emptyList(),
            activeStretchProjects = emptyList(),
            pendingReviewSummary = null,
            activeCounterOffer = null,
            cvTimeline = character.career.cvTimeline.map {
                if (it.endYear == null) it.copy(endYear = character.birthYear + character.age, separationReason = "Separated") else it
            },
            equityGrants = CompensationEngine.freezeUnvestedEquityOnSeparation(character, character.career.currentEmployerId).career.equityGrants,
            industryId = null,
            pathId = null,
            roleId = null,
            branchId = null,
            preferredBranchId = null,
            unlockedBranchIds = emptyList(),
            roleXp = 0,
            performance = 50f,
            stress = 20f,
            bossRelationship = 0,
            colleagueRelationships = emptyMap(),
            workplaceRoster = emptyList(),
            officeWorkActionDoneThisYear = false,
            kissUpDoneThisYear = false,
            askPromotionDoneThisYear = false,
            networkColleagueDoneThisYear = false,
            activeRivalContention = null,
            mentorPersonId = null,
            managementState = ManagementState(
                protegeGraduations = character.career.managementState.protegeGraduations,
                legacyMentorshipPoints = character.career.managementState.legacyMentorshipPoints
            )
        ),
        stats = character.stats.copy(
            happiness = clampStat(character.stats.happiness + happinessDelta)
        )
    )
    )

    private fun withPerformance(character: Character, value: Float): Character {
        val job = character.career.currentJob ?: return character
        val clamped = clampPerformance(value)
        return character.copy(
            career = character.career.copy(
                performance = clamped,
                currentJob = job.copy(performanceScore = clamped.roundToInt())
            )
        )
    }

    private fun clampPerformance(value: Float): Float = value.coerceIn(0f, 100f)

    private fun clampStress(value: Float): Float = value.coerceIn(0f, 100f)

    private fun clampBoss(value: Int): Int = value.coerceIn(-100, 100)

    /** UI helper: job title and level, or "Unemployed". */
    fun formatCareerStatus(career: CareerState): String {
        val job = career.currentJob ?: return "Unemployed"
        return "${job.title} — Level ${job.level}"
    }

    /** Whether the character is still in the culture-shock window after moving abroad. */
    fun isCultureShockActive(character: Character): Boolean =
        character.isLivingAbroad() &&
            character.yearsInCurrentCountry < CULTURE_SHOCK_YEARS

    /** Exposed for tests and UI hire previews. */
    fun hireSuccessChance(character: Character, jobId: String? = null): Float =
        calculateHireChance(character, jobId)

    /** Annual gross pay equals [Job.baseSalary] (already economy-scaled at hire). */
    fun calculateAnnualSalary(job: Job): Int = job.baseSalary

    private fun calculatePensionAmount(
        annualSalary: Int,
        pensionRate: Double
    ): Int = (annualSalary * pensionRate).roundToInt()

    private fun calculateHireChance(character: Character, jobId: String? = null): Float {
        val smartsFactor = character.stats.smarts / 100f * 0.35f
        val gpaFactor = (character.education.gpa / 4f).coerceIn(0f, 1f) * 0.25f
        val looksFactor = character.stats.looks / 100f * LOOKS_HIRE_WEIGHT
        val healthFactor = character.stats.health / 100f * HEALTH_HIRE_WEIGHT
        val recordPenalty = criminalRecordHirePenalty(character)
        val cultureShockPenalty = if (isCultureShockActive(character)) {
            CULTURE_SHOCK_HIRE_PENALTY
        } else {
            0f
        }
        val standingModifier = when (character.socialEcosystem.currentStandingTier) {
            com.maisha.game.data.model.CommunityStandingTier.PILLAR_OF_SOCIETY -> 0.12f
            com.maisha.game.data.model.CommunityStandingTier.WELL_RESPECTED -> 0.06f
            com.maisha.game.data.model.CommunityStandingTier.DISTRUSTED -> -0.08f
            com.maisha.game.data.model.CommunityStandingTier.NOTORIOUS_PARIAH -> -0.15f
            com.maisha.game.data.model.CommunityStandingTier.RESPECTABLE -> 0f
        }
        val traitHireDelta = TraitEngine.modifiersFor(character).hireChanceDelta
        val heirloomCareerBonus = HeirloomLoreCatalog.modifiersFor(character).careerBonus
        val perkCareerBonus = FamilyPerkCatalog.modifiersFor(character).careerBonus
        val passionHireBonus = character.education.passion().careerHireBonus()
        val worldSectorBias = jobId?.let { id ->
            worldModifierProvider.modifiersFor(character).sectorBias(WorldSectorCatalog.sectorFor(id))
        } ?: 0f
        val targetRole = jobId?.let { careerGraphCatalog.resolveLegacyPosition(JobPool.findById(it.substringBefore('@')) ?: return@let null, character.countryCode)?.role }
        val competencyFitDelta = CompetencyEngine.hireChanceFitDelta(character, targetRole)
        val countryWorkDelta = countryWorkHireDelta(character, jobId)
        val base = 0.35f
        return (base + smartsFactor + gpaFactor + looksFactor + healthFactor - recordPenalty - cultureShockPenalty + standingModifier + traitHireDelta + heirloomCareerBonus + perkCareerBonus + passionHireBonus + worldSectorBias + competencyFitDelta + countryWorkDelta)
            .coerceIn(0.1f, 0.95f)
    }

    private fun countryWorkHireDelta(character: Character, jobId: String?): Float {
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        val cleanId = jobId?.substringBefore('@').orEmpty()
        var delta = 0f
        if (profile.publicSectorEntryRoute == PublicSectorEntryRoute.EXAM &&
            cleanId in setOf("civil_servant", "diplomat", "county_extension_ke", "abuja_civil_liaison", "teacher")
        ) {
            delta += if (character.career.civilExamPassed) 0.18f else -0.18f
        }
        if (profile.apprenticeshipSystem == ApprenticeshipSystem.DUAL_TRAINING &&
            cleanId in setOf("autoworker", "mechatroniker_de", "optics_tech_de", "ruhr_grid_tech_de", "electrician", "mechanic", "plumber", "boulanger", "baker_de")
        ) {
            delta += if (character.career.apprenticeshipCompleted || character.education.tradeCertificates.isNotEmpty()) 0.22f else -0.12f
        }
        if (profile.nationalServiceRequired && character.career.nationalServiceCompleted) {
            delta += 0.08f
        }
        return delta
    }

    private fun criminalRecordHirePenalty(character: Character): Float {
        if (character.criminalRecord.recordExpunged) return 0f
        if (!character.criminalRecord.hasRecord) return 0f
        val cleanYears = character.criminalRecord.lastArrestAge?.let { character.age - it } ?: 0
        val multiplier = when {
            cleanYears >= 15 -> 0.25f
            cleanYears >= 10 -> 0.50f
            cleanYears >= 5 -> 0.75f
            else -> 1.0f
        }
        return CRIMINAL_RECORD_HIRE_PENALTY * multiplier
    }

    private fun meetsEducationRequirement(
        character: Character,
        required: SchoolStage
    ): Boolean {
        val education = character.education
        if (education.expelled) return false

        return when (required) {
            SchoolStage.SECONDARY -> {
                if (education.droppedOutFrom == SchoolStage.SECONDARY && education.kcseGrade == null) {
                    return false
                }
                when (education.stage) {
                    SchoolStage.SECONDARY,
                    SchoolStage.UNIVERSITY,
                    SchoolStage.GRADUATED -> true
                    SchoolStage.NONE -> education.kcseGrade != null
                    else -> false
                }
            }
            SchoolStage.GRADUATED -> {
                if (education.droppedOutFrom == SchoolStage.UNIVERSITY) return false
                education.stage == SchoolStage.GRADUATED
            }
            else -> false
        }
    }

    private fun formatSalary(amount: Int): String =
        "%,d".format(amount)

    private fun applyWorkStress(character: Character, effort: WorkEffort): Character {
        val activeEmployer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val employerMult = EmployerEngine.burnoutMultiplier(activeEmployer)
        val burnoutMultiplier = (if (
            character.career.sideHustleDoneThisYear && effort == WorkEffort.GRIND
        ) {
            SIDE_HUSTLE_BURNOUT_MULTIPLIER
        } else {
            1f
        }) * employerMult
        return healthEngine.applyWorkEffortStress(character, effort, burnoutMultiplier)
    }

    private fun workPerformanceModifier(character: Character): Int {
        var modifier = 0
        if (character.stats.smarts >= 75) modifier += 3
        if (character.stats.happiness >= 70) modifier += 2
        if (character.stats.health >= 70) modifier += 2
        if (character.stats.happiness < 35) modifier -= 4
        if (character.stats.health < 35) modifier -= 4
        if (character.stats.smarts < 35) modifier -= 3
        val activeRole = character.career.roleId?.let(careerGraphCatalog::roleById)
        modifier += CompetencyEngine.performanceFitModifier(character, activeRole)
        return modifier
    }

    private fun calculateSideHustlePayout(
        character: Character,
        spec: JobPool.SideHustleSpec,
        rng: GameRandom
    ): Int {
        val smartsFactor = 0.75f + (character.stats.smarts / 100f) * 0.5f
        val raw = rng.nextInt(spec.basePayoutMin, spec.basePayoutMax + 1)
        return EconomyScaler.scaleAmount((raw * smartsFactor).roundToInt(), character.countryCode)
    }

    private fun calculateSideHustleBurnout(character: Character, rng: GameRandom): Pair<Int, Int> {
        var happinessPenalty = rng.nextInt(SIDE_HUSTLE_HAPPINESS_MIN, SIDE_HUSTLE_HAPPINESS_MAX + 1)
        var healthPenalty = rng.nextInt(SIDE_HUSTLE_HEALTH_MIN, SIDE_HUSTLE_HEALTH_MAX + 1)
        if (character.career.workEffortThisYear == WorkEffort.GRIND) {
            happinessPenalty = (happinessPenalty * SIDE_HUSTLE_BURNOUT_MULTIPLIER).roundToInt()
            healthPenalty = (healthPenalty * SIDE_HUSTLE_BURNOUT_MULTIPLIER).roundToInt()
        }
        return happinessPenalty to healthPenalty
    }

    private fun hustleLabel(type: HustleType): String = when (type) {
        HustleType.RIDE_SHARE -> "ride-share"
        HustleType.FREELANCE_CODING -> "freelance coding"
        HustleType.TUTORING -> "tutoring"
        HustleType.FOOD_DELIVERY -> "food delivery"
        HustleType.RESELLING -> "reselling"
        HustleType.HANDMADE_CRAFTS -> "handmade crafts"
        HustleType.STREAMING -> "streaming"
        HustleType.SCRIPT_CODING -> "script coding"
    }

    private fun sideHustleEnergyCost(type: HustleType): Int = when (type) {
        HustleType.HANDMADE_CRAFTS -> 12
        HustleType.STREAMING -> 18
        HustleType.SCRIPT_CODING -> 22
        HustleType.FOOD_DELIVERY, HustleType.RESELLING -> 20
        HustleType.TUTORING -> 16
        HustleType.RIDE_SHARE, HustleType.FREELANCE_CODING -> 25
    }

    fun canStartCareerTrack(character: Character, track: CareerTrack): Boolean {
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return false
        if (character.career.careerTrack != CareerTrack.NONE) return false
        if (character.age < MIN_TRACK_AGE) return false
        return when (track) {
            CareerTrack.ENTERTAINMENT ->
                character.career.musicalTalent >= ENTERTAINMENT_MIN_TALENT ||
                    character.education.schoolClub == SchoolClub.MUSIC ||
                    character.education.schoolClub == SchoolClub.DRAMA ||
                    character.education.clubResumeClub == SchoolClub.MUSIC ||
                    character.education.clubResumeClub == SchoolClub.DRAMA ||
                    character.stats.looks >= 50
            CareerTrack.PRO_SPORTS ->
                character.career.athleticism >= PRO_SPORTS_MIN_ATHLETICISM ||
                    character.education.schoolClub == SchoolClub.FOOTBALL ||
                    character.education.clubResumeClub == SchoolClub.FOOTBALL ||
                    character.education.clubRank == ClubRank.CAPTAIN ||
                    character.stats.health >= PRO_SPORTS_MIN_HEALTH
            CareerTrack.MEDICAL -> character.education.universityMajor == UniversityMajor.MEDICINE ||
                character.education.universityMajor == UniversityMajor.NURSING ||
                character.education.courseOfStudy == "Medicine" ||
                character.stats.smarts >= MEDICAL_MIN_SMARTS
            CareerTrack.LEGAL -> character.education.universityMajor == UniversityMajor.LAW ||
                character.education.courseOfStudy == "Law" ||
                character.stats.smarts >= LEGAL_MIN_SMARTS
            CareerTrack.SOFTWARE ->
                character.education.universityMajor == UniversityMajor.COMPUTER_SCIENCE ||
                    character.education.universityMajor == UniversityMajor.ENGINEERING ||
                    character.education.courseOfStudy == "Computer Science" ||
                    character.stats.smarts >= SOFTWARE_MIN_SMARTS
            CareerTrack.CORPORATE ->
                character.education.universityMajor == UniversityMajor.BUSINESS ||
                    character.education.courseOfStudy == "Business" ||
                    character.stats.smarts >= CORPORATE_MIN_SMARTS
            CareerTrack.NONE -> false
        }
    }

    fun startCareerTrack(character: Character, track: CareerTrack): Character {
        if (!canStartCareerTrack(character, track)) return character
        val label = when (track) {
            CareerTrack.ENTERTAINMENT -> "entertainment"
            CareerTrack.PRO_SPORTS -> "pro sports"
            CareerTrack.MEDICAL -> "medical"
            CareerTrack.LEGAL -> "legal"
            CareerTrack.SOFTWARE -> "software engineering"
            CareerTrack.CORPORATE -> "corporate / banking"
            CareerTrack.NONE -> return character
        }
        val captainBoost = character.education.clubRank == ClubRank.CAPTAIN && (
            (track == CareerTrack.PRO_SPORTS && character.education.schoolClub == SchoolClub.FOOTBALL) ||
                (track == CareerTrack.ENTERTAINMENT &&
                    (character.education.schoolClub == SchoolClub.MUSIC ||
                        character.education.schoolClub == SchoolClub.DRAMA))
            )
        val startFame = when (track) {
            CareerTrack.ENTERTAINMENT, CareerTrack.PRO_SPORTS -> 8 + if (captainBoost) 6 else 0
            else -> 0
        }
        val stageNote = when (track) {
            CareerTrack.PRO_SPORTS -> if (captainBoost) {
                "You leveraged your high-school captaincy onto the pro pathway."
            } else {
                "You started pursuing a pro sports career."
            }
            CareerTrack.ENTERTAINMENT -> "You started on the street-busking / open-mic circuit."
            else -> "You started pursuing a $label career."
        }
        return character.copy(
            career = character.career.copy(
                careerTrack = track,
                trackLevel = 0,
                trackProgress = if (captainBoost) 35 else 0,
                fame = (character.career.fame + startFame).coerceIn(0, 100)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, stageNote)
        )
    }

    fun practiceCareerTrack(
        character: Character,
        rng: GameRandom? = null
    ): CareerTrackPracticeResult {
        val track = character.career.careerTrack
        if (track == CareerTrack.NONE || !character.alive) {
            return CareerTrackPracticeResult.Ineligible
        }
        if (character.career.trackLevel >= MAX_TRACK_LEVEL) {
            return CareerTrackPracticeResult.MaxLevel
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val talentBoost = when (track) {
            CareerTrack.PRO_SPORTS -> character.career.athleticism / 18
            CareerTrack.ENTERTAINMENT -> character.career.musicalTalent / 18
            else -> 0
        }
        val progressGain = TRACK_PRACTICE_GAIN + talentBoost + activeRng.nextInt(0, 6)
        val happinessDelta = when (track) {
            CareerTrack.PRO_SPORTS -> -2
            CareerTrack.MEDICAL, CareerTrack.LEGAL, CareerTrack.SOFTWARE -> -2
            else -> -1
        }
        var updated = character.copy(
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness + happinessDelta),
                smarts = when (track) {
                    CareerTrack.ENTERTAINMENT, CareerTrack.MEDICAL, CareerTrack.LEGAL,
                    CareerTrack.SOFTWARE, CareerTrack.CORPORATE ->
                        clampStat(character.stats.smarts + 1)
                    else -> character.stats.smarts
                },
                health = when (track) {
                    CareerTrack.PRO_SPORTS, CareerTrack.MEDICAL ->
                        clampStat(character.stats.health + 1)
                    else -> character.stats.health
                }
            ),
            career = character.career.copy(
                athleticism = when (track) {
                    CareerTrack.PRO_SPORTS ->
                        (character.career.athleticism + 2).coerceIn(0, 100)
                    else -> character.career.athleticism
                },
                musicalTalent = when (track) {
                    CareerTrack.ENTERTAINMENT ->
                        (character.career.musicalTalent + 2).coerceIn(0, 100)
                    else -> character.career.musicalTalent
                }
            )
        )
        var newProgress = updated.career.trackProgress + progressGain
        var newLevel = updated.career.trackLevel
        if (newProgress >= TRACK_LEVEL_THRESHOLD) {
            newProgress = 0
            newLevel = (newLevel + 1).coerceAtMost(MAX_TRACK_LEVEL)
            updated = applyTrackLevelUp(updated, track, newLevel)
        }
        updated = updated.copy(
            career = updated.career.copy(
                trackProgress = newProgress,
                trackLevel = newLevel,
                fameIdleYears = 0
            )
        )
        return CareerTrackPracticeResult.Success(
            if (rng == null) GameRandom.stamp(updated, activeRng) else updated
        )
    }

    fun tickCareerTrackYear(character: Character): Character {
        val withCompTick = CompetencyEngine.tickCompetenciesYear(
            character = character,
            catalog = careerGraphCatalog,
            worldModifierProvider = worldModifierProvider
        )
        val clearedAttempt = withCompTick.copy(
            career = withCompTick.career.copy(licenseExamAttemptedThisYear = false)
        )
        val track = clearedAttempt.career.careerTrack
        if (track == CareerTrack.NONE || clearedAttempt.career.trackLevel >= MAX_TRACK_LEVEL) {
            return clearedAttempt
        }
        var newProgress = clearedAttempt.career.trackProgress + TRACK_PASSIVE_GAIN
        var newLevel = clearedAttempt.career.trackLevel
        var updated = clearedAttempt
        if (newProgress >= TRACK_LEVEL_THRESHOLD) {
            newProgress = 0
            newLevel = (newLevel + 1).coerceAtMost(MAX_TRACK_LEVEL)
            updated = applyTrackLevelUp(updated, track, newLevel)
        }
        return updated.copy(
            career = updated.career.copy(
                trackProgress = newProgress,
                trackLevel = newLevel,
                licenseExamAttemptedThisYear = false
            )
        )
    }

    fun roleFitReport(character: Character): RoleFitReport {
        val seeded = CompetencyEngine.ensureCompetenciesInitialized(character)
        val role = seeded.career.roleId?.let(careerGraphCatalog::roleById)
        return CompetencyEngine.computeRoleFit(seeded, role)
    }

    fun trainCompetency(
        character: Character,
        action: TrainingActionType,
        focusCompetency: CompetencyType? = null,
        rng: GameRandom? = null
    ): TrainingResult = CompetencyEngine.performTraining(
        character = character,
        action = action,
        focusCompetency = focusCompetency,
        rng = rng,
        catalog = careerGraphCatalog,
        worldModifierProvider = worldModifierProvider
    )

    fun licenseExamFee(character: Character, license: CareerLicense): Int {
        val base = when (license) {
            CareerLicense.MEDICAL_BOARD -> 24_000
            CareerLicense.BAR_EXAM -> 20_000
            CareerLicense.ENGINEERING_CHARTER -> 18_000
            CareerLicense.FLIGHT_COMMERCIAL -> 22_000
            CareerLicense.EXECUTIVE_MBA -> 25_000
        }
        return EconomyScaler.scaleAmount(base, character.countryCode)
    }

    fun canSitLicenseExam(character: Character, license: CareerLicense): Boolean {
        if (!character.alive ||
            character.age < MIN_LICENSE_AGE ||
            character.criminalRecord.currentlyIncarcerated ||
            character.criminalRecord.awaitingTrial ||
            character.career.isRetired
        ) {
            return false
        }
        if (license in character.career.acquiredLicenses) return false
        if (character.career.licenseExamAttemptedThisYear) return false
        return when (license) {
            CareerLicense.MEDICAL_BOARD ->
                character.education.universityMajor == UniversityMajor.MEDICINE ||
                    character.education.universityMajor == UniversityMajor.NURSING ||
                    character.stats.smarts >= 72
            CareerLicense.BAR_EXAM ->
                character.education.universityMajor == UniversityMajor.LAW ||
                    character.stats.smarts >= 70
            CareerLicense.ENGINEERING_CHARTER ->
                character.education.universityMajor == UniversityMajor.ENGINEERING ||
                    character.education.universityMajor == UniversityMajor.COMPUTER_SCIENCE ||
                    character.stats.smarts >= 68
            CareerLicense.FLIGHT_COMMERCIAL ->
                character.hasDrivingLicense && character.stats.health >= 65 && character.stats.smarts >= 60
            CareerLicense.EXECUTIVE_MBA ->
                character.education.universityMajor == UniversityMajor.BUSINESS ||
                    character.career.promotionsEarned >= 1 ||
                    character.stats.smarts >= 65
        }
    }

    fun takeLicenseExam(
        character: Character,
        license: CareerLicense,
        rng: GameRandom? = null
    ): LicenseExamResult {
        if (license in character.career.acquiredLicenses) return LicenseExamResult.AlreadyLicensed
        if (character.career.licenseExamAttemptedThisYear) return LicenseExamResult.AlreadyAttempted
        if (!canSitLicenseExam(character, license)) return LicenseExamResult.Ineligible

        val fee = licenseExamFee(character, license)
        if (character.stats.money < fee) return LicenseExamResult.InsufficientFunds

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val title = licenseLabel(license)
        val passOdds = (0.40f + (character.stats.smarts / 100f) * 0.45f + (character.career.performance / 100f) * 0.10f)
            .coerceIn(0.35f, 0.94f)
        val passed = activeRng.nextFloat() < passOdds

        return if (passed) {
            val newLicenses = character.career.acquiredLicenses + license
            val salaryBump = character.career.currentJob?.let { job ->
                if (job.requiredLicense == null) job.copy(baseSalary = (job.baseSalary * 1.10).roundToInt()) else job
            }
            val msg = "Passed the $title certification exam! Premier specialist career paths are now open."
            val updated = character.copy(
                stats = character.stats.copy(
                    money = character.stats.money - fee,
                    happiness = clampStat(character.stats.happiness + 10),
                    smarts = clampStat(character.stats.smarts + 3)
                ),
                career = character.career.copy(
                    currentJob = salaryBump,
                    acquiredLicenses = newLicenses,
                    licenseExamAttemptedThisYear = true,
                    trackProgress = (character.career.trackProgress + 20).coerceAtMost(99)
                ),
                eventLog = EventLogCap.prepend(character.eventLog, msg)
            )
            LicenseExamResult.Passed(
                if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                license,
                msg
            )
        } else {
            val msg = "Did not pass the $title board this attempt. Review materials and re-sit next year."
            val updated = character.copy(
                stats = character.stats.copy(
                    money = character.stats.money - fee,
                    happiness = clampStat(character.stats.happiness - 5)
                ),
                career = character.career.copy(
                    licenseExamAttemptedThisYear = true,
                    stress = clampStress(character.career.stress + 8f)
                ),
                eventLog = EventLogCap.prepend(character.eventLog, msg)
            )
            LicenseExamResult.Failed(
                if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                license,
                msg
            )
        }
    }

    fun licenseLabel(license: CareerLicense): String = when (license) {
        CareerLicense.MEDICAL_BOARD -> "Medical Board"
        CareerLicense.BAR_EXAM -> "Bar Admission"
        CareerLicense.ENGINEERING_CHARTER -> "Chartered Engineering"
        CareerLicense.FLIGHT_COMMERCIAL -> "Commercial Flight"
        CareerLicense.EXECUTIVE_MBA -> "Executive MBA"
    }

    /** Yearly fame income, passive talent from lifestyle/clubs, idle decay, and social spikes. */
    fun tickFameAndTalentYear(
        character: Character,
        rng: GameRandom? = null
    ): Character {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        var updated = character
        var athleticism = updated.career.athleticism
        var musical = updated.career.musicalTalent
        var fame = updated.career.fame
        var idleYears = updated.career.fameIdleYears
        var log = updated.eventLog

        val hadActivity = updated.career.gymTrainedThisYear ||
            updated.career.musicTrainedThisYear ||
            updated.career.talentGigDoneThisYear

        if (updated.lifestyle.hasGymMembership) {
            athleticism = (athleticism + 3).coerceIn(0, 100)
        }
        when (updated.education.schoolClub) {
            SchoolClub.FOOTBALL -> {
                athleticism = (athleticism + 2).coerceIn(0, 100)
                if (updated.education.clubRank == ClubRank.CAPTAIN) {
                    fame = (fame + 2).coerceIn(0, 100)
                }
            }
            SchoolClub.MUSIC, SchoolClub.DRAMA -> {
                musical = (musical + 2).coerceIn(0, 100)
                if (updated.education.clubRank == ClubRank.CAPTAIN) {
                    fame = (fame + 2).coerceIn(0, 100)
                }
            }
            else -> Unit
        }
        when (updated.career.careerTrack) {
            CareerTrack.PRO_SPORTS -> fame = (fame + 1 + updated.career.trackLevel).coerceIn(0, 100)
            CareerTrack.ENTERTAINMENT -> fame = (fame + 1 + updated.career.trackLevel).coerceIn(0, 100)
            else -> Unit
        }

        if (hadActivity ||
            updated.career.careerTrack == CareerTrack.PRO_SPORTS ||
            updated.career.careerTrack == CareerTrack.ENTERTAINMENT
        ) {
            idleYears = 0
        } else {
            idleYears += 1
            if (fame >= 20 && idleYears >= 2) {
                val decay = (2 + idleYears).coerceAtMost(8)
                fame = (fame - decay).coerceIn(0, 100)
                log = EventLogCap.prepend(
                    log,
                    "Without the spotlight, your fame faded a little this year."
                )
            }
        }

        var money = updated.stats.money
        var endorsementPayout = updated.career.endorsementPayoutPerYear
        if (updated.career.endorsementActive) {
            // Scale deal with current fame so rising stars earn more over time.
            val refreshed = EconomyScaler.scaleAmount(
                15_000 + fame * 900 + updated.career.trackLevel * 12_000,
                updated.countryCode
            )
            endorsementPayout = maxOf(endorsementPayout, refreshed)
            money += endorsementPayout
            log = EventLogCap.prepend(
                log,
                "Endorsement payday: ${formatMoney(endorsementPayout, updated.countryCode)}."
            )
        }

        val followerSpike = if (fame >= 40 && updated.socialMedia.hasAccount) {
            (fame * 40 + activeRng.nextInt(0, 800)).coerceAtLeast(100)
        } else {
            0
        }
        val social = if (followerSpike > 0) {
            updated.socialMedia.copy(
                followers = updated.socialMedia.followers + followerSpike
            )
        } else {
            updated.socialMedia
        }
        if (followerSpike > 0) {
            log = EventLogCap.prepend(log, "Fame buzz added $followerSpike social followers.")
        }

        val resultChar = updated.copy(
            stats = updated.stats.copy(money = money),
            career = updated.career.copy(
                athleticism = athleticism,
                musicalTalent = musical,
                fame = fame,
                fameIdleYears = idleYears,
                endorsementPayoutPerYear = endorsementPayout,
                gymTrainedThisYear = false,
                musicTrainedThisYear = false,
                talentGigDoneThisYear = false
            ),
            socialMedia = social,
            eventLog = log
        )
        return if (rng == null) GameRandom.stamp(resultChar, activeRng) else resultChar
    }

    fun trainTalent(
        character: Character,
        training: TalentTraining,
        rng: GameRandom? = null
    ): TalentTrainingResult {
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) {
            return TalentTrainingResult.Ineligible
        }
        if (character.age < MIN_TALENT_TRAINING_AGE) return TalentTrainingResult.Ineligible
        val activeRng = rng ?: GameRandom.forCharacter(character)
        return when (training) {
            TalentTraining.GYM_SESSION, TalentTraining.SPORTS_DRILL -> {
                if (character.career.gymTrainedThisYear) return TalentTrainingResult.AlreadyDone
                val athGain = if (training == TalentTraining.SPORTS_DRILL) 10 else 8
                val progressGain = if (
                    training == TalentTraining.SPORTS_DRILL &&
                    character.career.careerTrack == CareerTrack.PRO_SPORTS
                ) {
                    12
                } else {
                    0
                }
                val injury = training == TalentTraining.SPORTS_DRILL &&
                    (character.stats.health < 40 || activeRng.nextFloat() < 0.12f)
                val healthDelta = when {
                    injury -> -6
                    training == TalentTraining.SPORTS_DRILL -> 1
                    else -> 2
                }
                val updated = character.copy(
                    stats = character.stats.copy(
                        health = clampStat(character.stats.health + healthDelta),
                        happiness = clampStat(
                            character.stats.happiness + if (injury) -4 else -1
                        )
                    ),
                    career = character.career.copy(
                        athleticism = (character.career.athleticism +
                            if (injury) athGain / 2 else athGain).coerceIn(0, 100),
                        trackProgress = (character.career.trackProgress + progressGain)
                            .coerceAtMost(TRACK_LEVEL_THRESHOLD - 1),
                        gymTrainedThisYear = true,
                        fameIdleYears = 0,
                        fame = (character.career.fame + if (athGain >= 10 && !injury) 1 else 0)
                            .coerceIn(0, 100)
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        when {
                            injury -> "Sports drills left you injured — progress slowed."
                            training == TalentTraining.SPORTS_DRILL ->
                                "Sports drills raised your athleticism."
                            else -> "Gym session raised your athleticism."
                        }
                    )
                )
                TalentTrainingResult.Success(
                    if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                    when {
                        injury -> "Injured during drills — take care of your health."
                        training == TalentTraining.SPORTS_DRILL -> "Athleticism up from drills."
                        else -> "Athleticism up from the gym."
                    }
                )
            }
            TalentTraining.MUSIC_LESSON, TalentTraining.STAGE_PRACTICE -> {
                if (character.career.musicTrainedThisYear) return TalentTrainingResult.AlreadyDone
                val lessonFee = EconomyScaler.scaleAmount(MUSIC_LESSON_FEE_KENYA, character.countryCode)
                if (training == TalentTraining.MUSIC_LESSON && character.stats.money < lessonFee) {
                    return TalentTrainingResult.CannotAfford
                }
                val talentGain = if (training == TalentTraining.STAGE_PRACTICE) 10 else 8
                val progressGain = if (
                    training == TalentTraining.STAGE_PRACTICE &&
                    character.career.careerTrack == CareerTrack.ENTERTAINMENT
                ) {
                    12
                } else {
                    0
                }
                val cost = if (training == TalentTraining.MUSIC_LESSON) lessonFee else 0
                val updated = character.copy(
                    stats = character.stats.copy(
                        money = character.stats.money - cost,
                        happiness = clampStat(character.stats.happiness + 2),
                        looks = clampStat(character.stats.looks + 1)
                    ),
                    career = character.career.copy(
                        musicalTalent = (character.career.musicalTalent + talentGain).coerceIn(0, 100),
                        trackProgress = (character.career.trackProgress + progressGain)
                            .coerceAtMost(TRACK_LEVEL_THRESHOLD - 1),
                        musicTrainedThisYear = true,
                        fameIdleYears = 0,
                        fame = (character.career.fame + if (talentGain >= 10) 2 else 1).coerceIn(0, 100)
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        if (training == TalentTraining.STAGE_PRACTICE) {
                            "Stage practice sharpened your act."
                        } else {
                            "Music lesson improved your talent."
                        }
                    )
                )
                TalentTrainingResult.Success(
                    updated,
                    if (training == TalentTraining.STAGE_PRACTICE) "Musical talent up from stage practice."
                    else "Musical talent up from lessons."
                )
            }
            TalentTraining.STREET_BUSK -> performStreetBusk(character, activeRng, stamp = rng == null)
            TalentTraining.EXHIBITION_MATCH -> performExhibitionMatch(character, activeRng, stamp = rng == null)
        }
    }

    private fun performStreetBusk(
        character: Character,
        rng: GameRandom,
        stamp: Boolean
    ): TalentTrainingResult {
        if (character.career.talentGigDoneThisYear) return TalentTrainingResult.AlreadyDone
        if (character.career.musicalTalent < 25 &&
            character.career.careerTrack != CareerTrack.ENTERTAINMENT
        ) {
            return TalentTrainingResult.Ineligible
        }
        val tip = EconomyScaler.scaleAmount(
            rng.nextInt(800, 2_500 + character.career.musicalTalent * 40),
            character.countryCode
        )
        val fameGain = 2 + character.career.musicalTalent / 25
        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money + tip,
                happiness = clampStat(character.stats.happiness + 3)
            ),
            career = character.career.copy(
                musicalTalent = (character.career.musicalTalent + 3).coerceIn(0, 100),
                fame = (character.career.fame + fameGain).coerceIn(0, 100),
                talentGigDoneThisYear = true,
                fameIdleYears = 0,
                trackProgress = if (character.career.careerTrack == CareerTrack.ENTERTAINMENT) {
                    (character.career.trackProgress + 8).coerceAtMost(TRACK_LEVEL_THRESHOLD - 1)
                } else {
                    character.career.trackProgress
                }
            ),
            socialMedia = if (character.socialMedia.hasAccount) {
                character.socialMedia.copy(
                    followers = character.socialMedia.followers + 80 + fameGain * 20
                )
            } else {
                character.socialMedia
            },
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Street busking earned ${formatMoney(tip, character.countryCode)} and a little buzz."
            )
        )
        return TalentTrainingResult.Success(
            if (stamp) GameRandom.stamp(updated, rng) else updated,
            "Busked for ${formatMoney(tip, character.countryCode)}."
        )
    }

    private fun performExhibitionMatch(
        character: Character,
        rng: GameRandom,
        stamp: Boolean
    ): TalentTrainingResult {
        if (character.career.talentGigDoneThisYear) return TalentTrainingResult.AlreadyDone
        if (character.career.athleticism < 30 &&
            character.career.careerTrack != CareerTrack.PRO_SPORTS
        ) {
            return TalentTrainingResult.Ineligible
        }
        val purse = EconomyScaler.scaleAmount(
            rng.nextInt(1_200, 3_500 + character.career.athleticism * 45),
            character.countryCode
        )
        val won = rng.nextFloat() < (0.45f + character.career.athleticism / 200f)
        val fameGain = if (won) 4 + character.career.athleticism / 20 else 1
        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money + purse,
                health = clampStat(character.stats.health + if (won) 0 else -3),
                happiness = clampStat(character.stats.happiness + if (won) 4 else -2)
            ),
            career = character.career.copy(
                athleticism = (character.career.athleticism + if (won) 4 else 2).coerceIn(0, 100),
                fame = (character.career.fame + fameGain).coerceIn(0, 100),
                talentGigDoneThisYear = true,
                fameIdleYears = 0,
                trackProgress = if (character.career.careerTrack == CareerTrack.PRO_SPORTS) {
                    (character.career.trackProgress + if (won) 10 else 4)
                        .coerceAtMost(TRACK_LEVEL_THRESHOLD - 1)
                } else {
                    character.career.trackProgress
                }
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                if (won) {
                    "You won an exhibition match and pocketed ${formatMoney(purse, character.countryCode)}."
                } else {
                    "Tough exhibition match — still earned ${formatMoney(purse, character.countryCode)}."
                }
            )
        )
        return TalentTrainingResult.Success(
            if (stamp) GameRandom.stamp(updated, rng) else updated,
            if (won) "Won the exhibition for ${formatMoney(purse, character.countryCode)}."
            else "Exhibition purse: ${formatMoney(purse, character.countryCode)}."
        )
    }

    /** Leave sports/entertainment (or other) track mid-career. */
    fun leaveCareerTrack(character: Character): Character {
        if (character.career.careerTrack == CareerTrack.NONE) return character
        val label = trackStageLabel(character.career.careerTrack, character.career.trackLevel)
        return character.copy(
            career = character.career.copy(
                careerTrack = CareerTrack.NONE,
                trackLevel = 0,
                trackProgress = 0
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You stepped away from the $label pathway."
            )
        )
    }

    fun fameBandLabel(fame: Int): String = when {
        fame >= 80 -> "Global icon"
        fame >= 60 -> "National star"
        fame >= 40 -> "Rising name"
        fame >= 20 -> "Local buzz"
        fame > 0 -> "Unknown hopeful"
        else -> "Nobody yet"
    }

    fun pathwayRoadmap(track: CareerTrack): List<String> = when (track) {
        CareerTrack.PRO_SPORTS -> listOf(
            "High school / prospect",
            "Drafted pro",
            "Team star",
            "Retired legend"
        )
        CareerTrack.ENTERTAINMENT -> listOf(
            "Street busking",
            "Local gig circuit",
            "Record deal",
            "World tour"
        )
        else -> emptyList()
    }

    fun canSignEndorsement(character: Character): Boolean {
        if (!character.alive || character.career.endorsementActive) return false
        if (character.career.fame < MIN_ENDORSEMENT_FAME) return false
        val track = character.career.careerTrack
        return (track == CareerTrack.PRO_SPORTS || track == CareerTrack.ENTERTAINMENT) &&
            character.career.trackLevel >= 1
    }

    fun signEndorsementDeal(character: Character): EndorsementResult {
        if (character.career.endorsementActive) return EndorsementResult.AlreadySigned
        if (!canSignEndorsement(character)) return EndorsementResult.Ineligible
        val base = 15_000 + character.career.fame * 900 + character.career.trackLevel * 12_000
        val payout = EconomyScaler.scaleAmount(base, character.countryCode)
        val updated = character.copy(
            career = character.career.copy(
                endorsementActive = true,
                endorsementPayoutPerYear = payout,
                fame = (character.career.fame + 5).coerceIn(0, 100)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You signed a brand endorsement worth ${formatMoney(payout, character.countryCode)}/year."
            )
        )
        return EndorsementResult.Success(updated, payout)
    }

    fun dropEndorsementDeal(character: Character): Character {
        if (!character.career.endorsementActive) return character
        return character.copy(
            career = character.career.copy(
                endorsementActive = false,
                endorsementPayoutPerYear = 0
            ),
            eventLog = EventLogCap.prepend(character.eventLog, "Your endorsement deal ended.")
        )
    }

    fun buildFameEvent(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): LifeEvent? {
        if (character.career.fame < MIN_PAPARAZZI_FAME) return null
        if (rng.nextFloat() > FAME_EVENT_CHANCE) return null
        val canOfferEndorsement = canSignEndorsement(character)
        val choices = mutableListOf(
            EventChoice(
                label = "Pose for the cameras",
                resultText = "You leaned into the spotlight.",
                fameEventAction = FameEventAction.POSE_FOR_CAMERAS.name,
                followerEffect = 800,
                statEffects = mapOf("happiness" to 2, "looks" to 1)
            ),
            EventChoice(
                label = "Duck the paparazzi",
                resultText = "You slipped out a side door.",
                fameEventAction = FameEventAction.HIDE_FROM_PAPARAZZI.name,
                statEffects = mapOf("happiness" to 1)
            ),
            EventChoice(
                label = "Feed the scandal",
                resultText = "The headlines went wild.",
                fameEventAction = FameEventAction.LEAN_INTO_SCANDAL.name,
                followerEffect = 2_500,
                statEffects = mapOf("happiness" to -4, "karma" to -3)
            )
        )
        if (canOfferEndorsement) {
            choices.add(
                EventChoice(
                    label = "Take the brand deal",
                    resultText = "A sponsor slid a contract across the table.",
                    fameEventAction = FameEventAction.ACCEPT_ENDORSEMENT_OFFER.name
                )
            )
            choices.add(
                EventChoice(
                    label = "Decline the deal",
                    resultText = "You kept your image independent.",
                    fameEventAction = FameEventAction.DECLINE_ENDORSEMENT_OFFER.name,
                    statEffects = mapOf("karma" to 2)
                )
            )
        }
        return LifeEvent(
            id = "fame_paparazzi_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = "Paparazzi crowd the sidewalk — your fame rating is drawing cameras and agents.",
            choices = choices,
            tags = listOf(CAREER_SYSTEM_TAG, FAME_SYSTEM_TAG, ONE_TIME_TAG),
            weight = 1
        )
    }

    fun applyFameEventAction(character: Character, action: FameEventAction): Character =
        when (action) {
            FameEventAction.POSE_FOR_CAMERAS -> character.copy(
                career = character.career.copy(
                    fame = (character.career.fame + 6).coerceIn(0, 100)
                )
            )
            FameEventAction.HIDE_FROM_PAPARAZZI -> character.copy(
                career = character.career.copy(
                    fame = (character.career.fame - 2).coerceIn(0, 100),
                    stress = (character.career.stress - 4f).coerceIn(0f, 100f)
                )
            )
            FameEventAction.LEAN_INTO_SCANDAL -> character.copy(
                career = character.career.copy(
                    fame = (character.career.fame + 12).coerceIn(0, 100),
                    stress = (character.career.stress + 10f).coerceIn(0f, 100f)
                ),
                socialMedia = if (character.socialMedia.hasAccount) {
                    character.socialMedia.copy(
                        followers = character.socialMedia.followers + 2_000
                    )
                } else {
                    character.socialMedia
                }
            )
            FameEventAction.ACCEPT_ENDORSEMENT_OFFER -> {
                when (val result = signEndorsementDeal(character)) {
                    is EndorsementResult.Success -> result.character
                    else -> character
                }
            }
            FameEventAction.DECLINE_ENDORSEMENT_OFFER -> character.copy(
                career = character.career.copy(
                    fame = (character.career.fame + 1).coerceIn(0, 100)
                )
            )
        }

    fun trackStageLabel(track: CareerTrack, level: Int): String = when (track) {
        CareerTrack.PRO_SPORTS -> when (level) {
            0 -> "High school / prospect"
            1 -> "Drafted pro"
            2 -> "Team star"
            else -> "Retired legend"
        }
        CareerTrack.ENTERTAINMENT -> when (level) {
            0 -> "Street busking"
            1 -> "Local gig circuit"
            2 -> "Record deal"
            else -> "World tour"
        }
        CareerTrack.MEDICAL -> when (level) {
            0 -> "Student doctor"
            1 -> "Clinical rotations"
            2 -> "Licensed physician"
            else -> "Specialist"
        }
        CareerTrack.LEGAL -> when (level) {
            0 -> "Law clerk"
            1 -> "Bar-admitted"
            2 -> "Partner track"
            else -> "Star litigator"
        }
        CareerTrack.SOFTWARE -> when (level) {
            0 -> "Junior engineer"
            1 -> "Shipped engineer"
            2 -> "Senior engineer"
            else -> "Principal"
        }
        CareerTrack.CORPORATE -> when (level) {
            0 -> "Analyst"
            1 -> "Deal closer"
            2 -> "Manager"
            else -> "Director"
        }
        CareerTrack.NONE -> ""
    }

    private fun applyTrackLevelUp(character: Character, track: CareerTrack, level: Int): Character {
        val fameGain = when (track) {
            CareerTrack.PRO_SPORTS, CareerTrack.ENTERTAINMENT -> when (level) {
                1 -> 14
                2 -> 20
                3 -> 28
                else -> 8
            }
            else -> 0
        }
        var updated = character.copy(
            career = character.career.copy(
                fame = (character.career.fame + fameGain).coerceIn(0, 100)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                trackLevelUpMessage(track, level)
            )
        )
        if (track == CareerTrack.ENTERTAINMENT && level >= 1 && !updated.socialMedia.hasAccount) {
            updated = updated.copy(
                socialMedia = updated.socialMedia.copy(hasAccount = true, followers = 500)
            )
        }
        if ((track == CareerTrack.ENTERTAINMENT || track == CareerTrack.PRO_SPORTS) &&
            updated.socialMedia.hasAccount
        ) {
            val spike = 1_000 * level + fameGain * 80
            updated = updated.copy(
                socialMedia = updated.socialMedia.copy(
                    followers = updated.socialMedia.followers + spike
                )
            )
        }
        if (track == CareerTrack.PRO_SPORTS && level >= 3) {
            val pension = EconomyScaler.scaleAmount(80_000, updated.countryCode)
            updated = updated.copy(
                stats = updated.stats.copy(money = updated.stats.money + pension),
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Retirement from pro sports brought a ${formatMoney(pension, updated.countryCode)} send-off."
                )
            )
        }
        return updated
    }

    private fun trackLevelUpMessage(track: CareerTrack, level: Int): String = when (track) {
        CareerTrack.ENTERTAINMENT -> when (level) {
            1 -> "You left street busking behind — local gigs are booking you."
            2 -> "A label offered a record deal."
            3 -> "You're on a world tour — arenas know your name."
            else -> "Your entertainment career advanced."
        }
        CareerTrack.PRO_SPORTS -> when (level) {
            1 -> "You were drafted into a professional league."
            2 -> "You're a team star with highlight-reel buzz."
            3 -> "You retired as a sports legend."
            else -> "Your sports career advanced."
        }
        CareerTrack.MEDICAL -> when (level) {
            1 -> "You completed clinical rotations."
            2 -> "You earned your medical license."
            3 -> "You're a respected specialist in your field."
            else -> "Your medical career advanced."
        }
        CareerTrack.LEGAL -> when (level) {
            1 -> "You passed the bar exam."
            2 -> "You made partner at a regional firm."
            3 -> "You're a sought-after litigator."
            else -> "Your legal career advanced."
        }
        CareerTrack.SOFTWARE -> when (level) {
            1 -> "You shipped your first production feature."
            2 -> "You were promoted to senior engineer."
            3 -> "You're a principal engineer with equity upside."
            else -> "Your software career advanced."
        }
        CareerTrack.CORPORATE -> when (level) {
            1 -> "You closed your first major client deal."
            2 -> "You moved into management."
            3 -> "You're a director with banking connections."
            else -> "Your corporate career advanced."
        }
        CareerTrack.NONE -> "Your career track advanced."
    }

    /**
     * Student / teen part-time role (once per year while in secondary or university, age 16+).
     * Sets [CareerState.activePartTimeJob] for study/work balance on Age Up.
     */
    fun workPartTime(
        character: Character,
        job: PartTimeJob,
        rng: GameRandom? = null
    ): PartTimeJobResult {
        if (!canWorkPartTime(character)) return PartTimeJobResult.Ineligible
        if (character.career.partTimeWorkedThisYear) return PartTimeJobResult.AlreadyWorked
        if (job == PartTimeJob.FREELANCE_CODER && character.stats.smarts < FREELANCE_CODER_MIN_SMARTS) {
            return PartTimeJobResult.Ineligible
        }
        if (character.career.energyLevel < MIN_ENERGY_TO_WORK) return PartTimeJobResult.Ineligible

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val spec = partTimeSpec(job)
        val smartsBonus = when (job) {
            PartTimeJob.TUTORING, PartTimeJob.FREELANCE_CODER ->
                0.85f + character.stats.smarts / 100f * 0.3f
            else -> 1f
        }
        val payout = EconomyScaler.scaleAmount(
            (activeRng.nextInt(spec.minPayout, spec.maxPayout + 1) * smartsBonus).roundToInt(),
            character.countryCode
        )
        val happinessDelta = when (job) {
            PartTimeJob.TUTORING -> 2
            PartTimeJob.BABYSITTING -> 1
            PartTimeJob.BARISTA -> 1
            PartTimeJob.FAST_FOOD -> -1
            PartTimeJob.FREELANCE_CODER -> 0
            PartTimeJob.RETAIL -> 0
        }
        val newEnergy = (character.career.energyLevel - spec.energyCost).coerceIn(0, 100)
        val stressBump = when (job.demand) {
            PartTimeDemand.HIGH -> 8f
            PartTimeDemand.MEDIUM -> 4f
            PartTimeDemand.LOW -> 2f
        }
        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money + payout,
                happiness = clampStat(character.stats.happiness + happinessDelta),
                health = clampStat(
                    character.stats.health - if (newEnergy < 40) 2 else 0
                ),
                smarts = if (job == PartTimeJob.TUTORING || job == PartTimeJob.FREELANCE_CODER) {
                    clampStat(character.stats.smarts + 1)
                } else {
                    character.stats.smarts
                }
            ),
            career = character.career.copy(
                partTimeWorkedThisYear = true,
                activePartTimeJob = job,
                partTimeEarningsCollected = payout,
                partTimeHoursWorked = partTimeHoursEstimate(job),
                energyLevel = newEnergy,
                stress = (character.career.stress + stressBump).coerceIn(0f, 100f)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You took a ${job.displayLabel} role and earned ${formatMoney(payout, character.countryCode)}."
            )
        )
        return PartTimeJobResult.Success(
            if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            payout
        )
    }

    /** Secondary / university students aged 16+ without a full-time job. */
    fun canWorkPartTime(character: Character): Boolean {
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return false
        if (character.criminalRecord.awaitingTrial) return false
        if (character.age < MIN_PART_TIME_AGE) return false
        if (character.career.isRetired || character.career.currentJob != null) return false
        val stage = character.education.stage
        return stage == SchoolStage.SECONDARY || stage == SchoolStage.UNIVERSITY
    }

    fun isPartTimeListingAvailable(character: Character, job: PartTimeJob): Boolean {
        if (!canWorkPartTime(character)) return false
        if (character.career.partTimeWorkedThisYear) return false
        if (character.career.energyLevel < MIN_ENERGY_TO_WORK) return false
        if (job == PartTimeJob.FREELANCE_CODER && character.stats.smarts < FREELANCE_CODER_MIN_SMARTS) {
            return false
        }
        return true
    }

    /** Scaled min/max hire payout for UI hints. */
    fun partTimePayoutRange(job: PartTimeJob, countryCode: String): Pair<Int, Int> {
        val spec = partTimeSpec(job)
        return EconomyScaler.scaleAmount(spec.minPayout, countryCode) to
            EconomyScaler.scaleAmount(spec.maxPayout, countryCode)
    }

    /** Drop the active student role mid-year (stops Age Up balance penalty; no second hire this year). */
    fun quitPartTimeJob(character: Character): QuitPartTimeResult {
        if (character.career.activePartTimeJob == null) return QuitPartTimeResult.Ineligible
        if (!character.alive) return QuitPartTimeResult.Ineligible
        val label = character.career.activePartTimeJob!!.displayLabel
        return QuitPartTimeResult.Success(
            character.copy(
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness + 2)
                ),
                career = character.career.copy(
                    activePartTimeJob = null,
                    partTimeEarningsCollected = 0,
                    partTimeHoursWorked = 0,
                    stress = (character.career.stress - 4f).coerceIn(0f, 100f)
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "You quit your $label job to focus on school."
                )
            )
        )
    }

    /** Mid-year rest to recover energy before Age Up (once per year while a student). */
    fun restToRecoverEnergy(character: Character): StudentEnergyRestResult {
        if (!character.alive) return StudentEnergyRestResult.Ineligible
        if (character.career.energyRestedThisYear) return StudentEnergyRestResult.AlreadyRested
        val stage = character.education.stage
        if (stage != SchoolStage.SECONDARY && stage != SchoolStage.UNIVERSITY) {
            return StudentEnergyRestResult.Ineligible
        }
        if (character.career.energyLevel >= 95) return StudentEnergyRestResult.Ineligible
        val gain = REST_ENERGY_GAIN.coerceAtMost(100 - character.career.energyLevel)
        val updated = character.copy(
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness - 1),
                health = clampStat(character.stats.health + 1)
            ),
            career = character.career.copy(
                energyLevel = character.career.energyLevel + gain,
                energyRestedThisYear = true,
                stress = (character.career.stress - 3f).coerceIn(0f, 100f)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You rested and recovered energy for school and work."
            )
        )
        return StudentEnergyRestResult.Success(updated, gain)
    }

    /**
     * Year-end residual paycheck for an active student job, then clear the role and recover energy.
     */
    fun finishStudentWorkYear(
        character: Character,
        rng: GameRandom? = null
    ): Character {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        var updated = character
        val job = character.career.activePartTimeJob
        if (job != null) {
            val spec = partTimeSpec(job)
            val lo = (spec.minPayout * 0.45f).roundToInt().coerceAtLeast(1)
            val hi = (spec.maxPayout * 0.55f).roundToInt().coerceAtLeast(lo)
            val residual = EconomyScaler.scaleAmount(
                activeRng.nextInt(lo, hi + 1),
                character.countryCode
            )
            updated = updated.copy(
                stats = updated.stats.copy(money = updated.stats.money + residual),
                career = updated.career.copy(
                    partTimeEarningsCollected = updated.career.partTimeEarningsCollected + residual
                ),
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Year-end ${job.displayLabel} paycheck: ${formatMoney(residual, character.countryCode)}."
                )
            )
        }
        val recovered = (updated.career.energyLevel + YEARLY_ENERGY_RECOVERY).coerceIn(0, 100)
        if (job == null && updated.career.energyLevel == recovered) {
            return updated
        }
        val result = updated.copy(
            career = updated.career.copy(
                activePartTimeJob = null,
                partTimeEarningsCollected = 0,
                partTimeHoursWorked = 0,
                energyLevel = recovered
            )
        )
        return if (rng == null) GameRandom.stamp(result, activeRng) else result
    }

    /** Energy drained when accepting [job] (for marketplace badges). */
    fun partTimeEnergyCost(job: PartTimeJob): Int = partTimeSpec(job).energyCost

    /** Rough weekly hours implied by the role's energy demand. */
    fun partTimeHoursEstimate(job: PartTimeJob): Int =
        (partTimeSpec(job).energyCost * 0.5f).roundToInt().coerceIn(6, 24)

    /** Short requirement line for locked / gated listings. */
    fun partTimeRequirementHint(character: Character, job: PartTimeJob): String {
        if (character.age < MIN_PART_TIME_AGE) {
            return "Requires age $MIN_PART_TIME_AGE+"
        }
        if (job == PartTimeJob.FREELANCE_CODER && character.stats.smarts < FREELANCE_CODER_MIN_SMARTS) {
            return "Requires Smarts ≥$FREELANCE_CODER_MIN_SMARTS"
        }
        if (character.career.energyLevel < MIN_ENERGY_TO_WORK) {
            return "Needs energy ≥$MIN_ENERGY_TO_WORK"
        }
        return "Age $MIN_PART_TIME_AGE+"
    }

    private data class PartTimeSpec(
        val minPayout: Int,
        val maxPayout: Int,
        val energyCost: Int
    )

    private fun partTimeSpec(job: PartTimeJob): PartTimeSpec = when (job) {
        PartTimeJob.RETAIL -> PartTimeSpec(800, 2_200, 25)
        PartTimeJob.FAST_FOOD -> PartTimeSpec(700, 1_800, 40)
        PartTimeJob.BARISTA -> PartTimeSpec(900, 2_400, 28)
        PartTimeJob.BABYSITTING -> PartTimeSpec(1_000, 2_800, 22)
        PartTimeJob.TUTORING -> PartTimeSpec(1_500, 4_000, 18)
        PartTimeJob.FREELANCE_CODER -> PartTimeSpec(2_000, 5_500, 35)
    }

    companion object {
        val INTERVIEW_DEADLINE_QUESTION = InterviewQuestion(
            id = "q_deadline",
            promptResKey = "interview_q_deadline_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_deadline_c1", 25, "interview_q_deadline_c1_fb"),
                InterviewChoice("c2", "interview_q_deadline_c2", 10, "interview_q_deadline_c2_fb"),
                InterviewChoice("c3", "interview_q_deadline_c3", -15, "interview_q_deadline_c3_fb")
            )
        )

        val INTERVIEW_CULTURE_QUESTION = InterviewQuestion(
            id = "q_culture",
            promptResKey = "interview_q_culture_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_culture_c1", 25, "interview_q_culture_c1_fb"),
                InterviewChoice("c2", "interview_q_culture_c2", 10, "interview_q_culture_c2_fb"),
                InterviewChoice("c3", "interview_q_culture_c3", -20, "interview_q_culture_c3_fb")
            )
        )

        val INTERVIEW_TECH_QUESTION = InterviewQuestion(
            id = "q_tech",
            promptResKey = "interview_q_tech_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_tech_c1", 25, "interview_q_tech_c1_fb"),
                InterviewChoice("c2", "interview_q_tech_c2", 10, "interview_q_tech_c2_fb"),
                InterviewChoice("c3", "interview_q_tech_c3", -25, "interview_q_tech_c3_fb")
            )
        )

        val INTERVIEW_ETHICS_QUESTION = InterviewQuestion(
            id = "q_ethics",
            promptResKey = "interview_q_ethics_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_ethics_c1", 25, "interview_q_ethics_c1_fb"),
                InterviewChoice("c2", "interview_q_ethics_c2", 10, "interview_q_ethics_c2_fb"),
                InterviewChoice("c3", "interview_q_ethics_c3", -25, "interview_q_ethics_c3_fb")
            )
        )

        val INTERVIEW_MEDICAL_QUESTION = InterviewQuestion(
            id = "q_medical",
            promptResKey = "interview_q_medical_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_medical_c1", 25, "interview_q_medical_c1_fb"),
                InterviewChoice("c2", "interview_q_medical_c2", 10, "interview_q_medical_c2_fb"),
                InterviewChoice("c3", "interview_q_medical_c3", -20, "interview_q_medical_c3_fb")
            )
        )

        val INTERVIEW_SERVICE_QUESTION = InterviewQuestion(
            id = "q_service",
            promptResKey = "interview_q_service_prompt",
            choices = listOf(
                InterviewChoice("c1", "interview_q_service_c1", 25, "interview_q_service_c1_fb"),
                InterviewChoice("c2", "interview_q_service_c2", 10, "interview_q_service_c2_fb"),
                InterviewChoice("c3", "interview_q_service_c3", -20, "interview_q_service_c3_fb")
            )
        )

        const val CAREER_SYSTEM_TAG = "career_system"
        /** Event gate: only eligible when the character has a current job. */
        const val REQUIRES_JOB_TAG = "requires_job"
        const val PROMOTION_EVENT_ID = "career_promotion_system"
        const val FIRING_EVENT_ID = "career_firing_system"
        const val DOWNSIZING_EVENT_ID = "career_downsizing_system"
        private const val ONE_TIME_TAG = "one_time"

        const val MIN_JOB_AGE = 18
        const val MIN_MILITARY_AGE = 18
        const val DEPLOYMENT_CHANCE = 0.20f
        const val HAZARD_PAY_MULTIPLIER = 2
        const val REQUIRES_MILITARY_TAG = "requires_military"
        const val REQUIRES_VEHICLE_TAG = "requires_vehicle"
        private const val PUBLIC_TRANSIT_STRESS = 4
        private const val HIGH_TIER_JOB_LEVEL = 3
        private const val COAST_PAY_MULTIPLIER = 0.72
        private const val GRIND_PAY_MULTIPLIER = 1.38
        const val MIN_RETIREMENT_AGE = 60
        private const val PENSION_RATE_MIN = 0.40
        private const val PENSION_RATE_MAX = 0.60
        private const val PENSION_RATE_MIDPOINT = 0.50
        private const val RETIREMENT_HAPPINESS_BONUS = 8
        private const val PROMOTION_THRESHOLD = 65
        private const val PROMOTION_OPPORTUNITY_PERFORMANCE = 90f
        private const val FIRING_THRESHOLD = 20
        private const val PROMOTION_INTERVAL_YEARS = 3
        private const val DOWNSIZING_CHANCE = 0.04f
        private const val OFFICE_POLITICS_CHANCE = 0.18f
        private const val POLICE_FLAVOR_CHANCE = 0.28f
        private const val STEM_FLAVOR_CHANCE = 0.28f
        private const val NEWS_CHANCE = 0.10f
        private const val NEWS_MIN_AGE = 16
        const val POLICE_JOB_ID = "police_officer"
        val STEM_JOB_IDS: Set<String> = setOf(
            "scientist",
            "engineer",
            "software_developer",
            "professor",
            "architect"
        )
        const val OFFICE_POLITICS_TAG = "office_politics"
        private const val BURNOUT_STRESS_THRESHOLD = 80f
        private const val BURNOUT_HAPPINESS_HIT = 8
        private const val BURNOUT_HEALTH_HIT = 5
        private const val DOWNSIZING_HAPPINESS_PENALTY = 15
        private const val CRIMINAL_RECORD_HIRE_PENALTY = 0.15f
        private const val LOOKS_HIRE_WEIGHT = 0.08f
        private const val HEALTH_HIRE_WEIGHT = 0.07f
        const val CULTURE_SHOCK_YEARS = 3
        const val CULTURE_SHOCK_HIRE_PENALTY = 0.10f
        private const val MIN_SIDE_HUSTLE_AGE = 14
        private const val SIDE_HUSTLE_HAPPINESS_MIN = 2
        private const val SIDE_HUSTLE_HAPPINESS_MAX = 5
        private const val SIDE_HUSTLE_HEALTH_MIN = 1
        private const val SIDE_HUSTLE_HEALTH_MAX = 3
        const val SIDE_HUSTLE_BURNOUT_MULTIPLIER = 2f
        const val MIN_TRACK_AGE = 16
        const val MIN_LICENSE_AGE = 21
        private const val PRO_SPORTS_MIN_HEALTH = 55
        private const val PRO_SPORTS_MIN_ATHLETICISM = 40
        private const val ENTERTAINMENT_MIN_TALENT = 35
        const val MIN_TALENT_TRAINING_AGE = 12
        const val MUSIC_LESSON_FEE_KENYA = 3_500
        private const val MIN_ENDORSEMENT_FAME = 35
        private const val MIN_PAPARAZZI_FAME = 45
        private const val FAME_EVENT_CHANCE = 0.22f
        const val FAME_SYSTEM_TAG = "fame_system"
        private const val TRACK_PRACTICE_GAIN = 18
        private const val TRACK_PASSIVE_GAIN = 8
        private const val TRACK_LEVEL_THRESHOLD = 100
        private const val MAX_TRACK_LEVEL = 3
        private const val MEDICAL_MIN_SMARTS = 65
        private const val LEGAL_MIN_SMARTS = 62
        private const val SOFTWARE_MIN_SMARTS = 60
        private const val CORPORATE_MIN_SMARTS = 55
        /** Minimum age for student part-time listings. */
        const val MIN_PART_TIME_AGE = 16
        /** @deprecated Prefer [canWorkPartTime]; kept for UI that still references the old teen window. */
        const val MAX_PART_TIME_AGE = 30
        private const val FREELANCE_CODER_MIN_SMARTS = 55
        private const val MIN_ENERGY_TO_WORK = 20
        private const val YEARLY_ENERGY_RECOVERY = 40
        private const val REST_ENERGY_GAIN = 28
        /** Energy at/above this softens Hard-study + job penalties. */
        const val MANAGED_ENERGY_THRESHOLD = 65
    }
}
