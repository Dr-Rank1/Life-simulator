// app/src/main/java/com/maisha/game/data/model/Career.kt
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Employment snapshot. [performanceScore] (0–100) mirrors [CareerState.performance] for legacy callers.
 */
@Immutable
@Serializable
data class Job(
    val id: String,
    val title: String,
    val minEducation: SchoolStage,
    val baseSalary: Int,
    val level: Int = 1,
    val performanceScore: Int = 50,
    /** Minimum [SocialMediaState.followers] required to apply; 0 means no social gate. */
    val minFollowers: Int = 0,
    /** Optional skill that can substitute for [minEducation] when [minSkillLevel] is met. */
    val skillBypass: SkillType? = null,
    val minSkillLevel: Int = 0,
    /** Military track: education gates are bypassed; enables deployments and combat risk. */
    val isMilitary: Boolean = false,
    /** Requires [Character.hasDrivingLicense] to apply. */
    val requiresDrivingLicense: Boolean = false,
    /** Optional specialized professional certification required to apply. */
    val requiredLicense: CareerLicense? = null,
    /** Optional accredited adult vocational trade certificate required to apply. */
    val requiredTrade: TradeCertificate? = null
)

@Serializable
enum class CareerLicense {
    MEDICAL_BOARD,
    BAR_EXAM,
    ENGINEERING_CHARTER,
    FLIGHT_COMMERCIAL,
    EXECUTIVE_MBA
}

/**
 * Career history for a [Character]: current job, past titles, tenure, and office politics.
 *
 * [performance] / [stress] are 0–100 floats. [bossRelationship] is −100…100.
 * [colleagueRelationships] maps coworker display names → standing (−100…100).
 */
@Immutable
@Serializable
data class CareerState(
    val currentJob: Job? = null,
    val jobHistory: List<String> = emptyList(),
    val yearsAtCurrentJob: Int = 0,
    val isRetired: Boolean = false,
    val pensionAmount: Int = 0,
    val sideHustleDoneThisYear: Boolean = false,
    val workEffortThisYear: WorkEffort? = null,
    /**
     * Effort chosen for the next Age Up paycheque (Coast / Normal / Grind).
     * Cleared into [workEffortThisYear] when [com.maisha.game.domain.CareerEngine.workYear] runs.
     */
    val plannedWorkEffort: WorkEffort = WorkEffort.NORMAL,
    /** True during a year the character is on active deployment (hazard pay + combat risk). */
    val isDeployed: Boolean = false,
    /** If true, the next [com.maisha.game.domain.CareerEngine.workYear] will be a deployment. */
    val pendingDeployment: Boolean = false,
    val careerTrack: CareerTrack = CareerTrack.NONE,
    /** 0 = entry, 3 = top tier within the track. */
    val trackLevel: Int = 0,
    /** Practice progress toward the next [trackLevel]; resets on level-up. */
    val trackProgress: Int = 0,
    /** Teen part-time job payout claimed this in-game year. */
    val partTimeWorkedThisYear: Boolean = false,
    /** Active student part-time role for study/work balance (cleared on Age Up after school tick). */
    val activePartTimeJob: PartTimeJob? = null,
    /** Cash collected from the active part-time role this year (hire shift + year-end). */
    val partTimeEarningsCollected: Int = 0,
    /** Estimated hours committed on the active part-time role this year. */
    val partTimeHoursWorked: Int = 0,
    /** Student energy pool (0–100); drained by shifts and hustles, recovers yearly. */
    val energyLevel: Int = 100,
    /** Mid-year rest used to recover student energy (once per year). */
    val energyRestedThisYear: Boolean = false,
    /** Employer display name while employed. */
    val companyName: String? = null,
    /** Fine-grained job performance (0–100); kept in sync with [Job.performanceScore]. */
    val performance: Float = 50f,
    /** Workplace stress (0–100). */
    val stress: Float = 25f,
    /** Standing with your manager (−100…100). */
    val bossRelationship: Int = 10,
    /** Named coworker standings (−100…100). */
    val colleagueRelationships: Map<String, Int> = emptyMap(),
    /** Active roster of workplace colleagues and manager. */
    val workplaceRoster: List<WorkplacePerson> = emptyList(),
    /** Work Harder / Slack Off used this year. */
    val officeWorkActionDoneThisYear: Boolean = false,
    /** Kiss-up / network action used this year. */
    val kissUpDoneThisYear: Boolean = false,
    /** Ask for promotion / raise used this year. */
    val askPromotionDoneThisYear: Boolean = false,
    /** Network / coffee with a coworker used this year. */
    val networkColleagueDoneThisYear: Boolean = false,
    /** Lifetime promotions earned (ladder climbs). */
    val promotionsEarned: Int = 0,
    /** Physical talent (0–100); built via gym, sports club, and drills. */
    val athleticism: Int = 25,
    /** Musical / performance talent (0–100); built via lessons and music/drama club. */
    val musicalTalent: Int = 25,
    /** Global popularity (0–100); drives paparazzi, endorsements, follower spikes. */
    val fame: Int = 0,
    /** Active brand endorsement while on sports/entertainment tracks. */
    val endorsementActive: Boolean = false,
    /** Scaled yearly endorsement paycheck while [endorsementActive]. */
    val endorsementPayoutPerYear: Int = 0,
    /** Gym / sports drill used this year. */
    val gymTrainedThisYear: Boolean = false,
    /** Music lesson / stage practice used this year. */
    val musicTrainedThisYear: Boolean = false,
    /** Street busk / exhibition match used this year. */
    val talentGigDoneThisYear: Boolean = false,
    /** Years since last fame-boosting action (training, gig, track practice). */
    val fameIdleYears: Int = 0,
    /** Active Performance Improvement Plan (PIP) at work. */
    val onPip: Boolean = false,
    /** Completed critical PIP work milestone this year. */
    val pipDeliverableCompletedThisYear: Boolean = false,
    /** Rebutted or appealed PIP to HR this year. */
    val pipAppealedThisYear: Boolean = false,
    /** Earned specialized professional certifications unlocking premier careers. */
    val acquiredLicenses: Set<CareerLicense> = emptySet(),
    /** Whether a professional licensing exam was already attempted this year. */
    val licenseExamAttemptedThisYear: Boolean = false,
    /** Backfill version for Career 2.0 role-graph migration (0 = legacy v34 save). */
    val careerMigrationVersion: Int = 0,
    /** Active Career 2.0 [Industry.id] while employed. */
    val industryId: String? = null,
    /** Active Career 2.0 [CareerPath.id] while employed. */
    val pathId: String? = null,
    /** Active Career 2.0 [Role.id] while employed. */
    val roleId: String? = null,
    /** Active branch ID inside [pathId] (e.g. `core`, `specialist`, `manager`, `surgeon_specialist`). */
    val branchId: String? = null,
    /** Preferred branch ID selected ahead of a role-graph fork. */
    val preferredBranchId: String? = null,
    /** Branches visited across the current employment path. */
    val unlockedBranchIds: List<String> = emptyList(),
    /** 12 core workplace competencies (`0..100`), seeded from education/traits/hobbies/skills. */
    val competencies: Map<CompetencyType, Int> = emptyMap(),
    /** True once [competencies] has been backfilled on creation or save migration. */
    val competenciesSeeded: Boolean = false,
    /** Cumulative career experience per [CareerPath.id]. */
    val pathXp: Map<String, Int> = emptyMap(),
    /** Years worked per [Industry.id]. */
    val industryYears: Map<String, Int> = emptyMap(),
    /** Experience gained in the current role; boosts promotion readiness & transitions. */
    val roleXp: Int = 0,
    /** Number of training actions completed this in-game year (anti-farming cap). */
    val trainingActionsUsedThisYear: Int = 0,
    /** Whether a competency certification exam was already sat this year. */
    val certificationExamDoneThisYear: Boolean = false,
    /** Consecutive inactive years without training/active role use per competency. */
    val competencyIdleYears: Map<CompetencyType, Int> = emptyMap(),
    /** Persistent employer profiles encountered across this life (shared pool + generated). */
    val employersById: Map<String, EmployerProfile> = emptyMap(),
    /** Active employer ID matching [employersById]. */
    val currentEmployerId: String? = null,
    /** Accrued equity units at the current employer (pays out on IPO or Acquisition). */
    val employerEquityUnits: Int = 0,
    /** Remaining years where base pay raises/promotions are frozen due to downturn/restructuring. */
    val annualRaiseFreezeYears: Int = 0,
    /** Cumulative cash realised from employer equity events (IPO / acquisition). */
    val employerEquityCashoutTotal: Int = 0,
    /** Latest corporate headline affecting the current employer. */
    val lastCorporateEventNote: String? = null,
    /** Prompt 48: 10-point yearly effort distribution plan. */
    val yearPlan: YearPlan = YearPlan(),
    /** Whether the player customised slider weights directly rather than relying purely on an Auto preset. */
    val yearPlanCustomizedThisYear: Boolean = false,
    /** Employer-set role-specific goals for the current working year. */
    val annualGoals: List<WorkGoal> = emptyList(),
    /** Multi-year stretch projects currently underway or recently resolved. */
    val activeStretchProjects: List<StretchProject> = emptyList(),
    /** Most recent performance review summary. */
    val lastPerformanceReview: PerformanceReview? = null,
    /** Review summary awaiting acknowledgment/appeal in Review Day Story Scene. */
    val pendingReviewSummary: PerformanceReview? = null,
    /** Career-wide professional reputation (0..100). */
    val reputation: Int = 50,
    /** Prompt 49: Labor market state by industry. */
    val marketState: MarketState = MarketState(),
    /** Active or recently resolved applications (max 5 open at once). */
    val openApplications: List<JobApplication> = emptyList(),
    /** Pending formal offers awaiting accept / negotiate / decline. */
    val pendingOffers: List<JobOffer> = emptyList(),
    /** Retention counter-offer presented when resigning for another offer. */
    val activeCounterOffer: CounterOffer? = null,
    /** Professional network contacts built from colleagues and mentors. */
    val networkContacts: List<NetworkContact> = emptyList(),
    /** Professional reference strength (0..100) hurt by poor exits, boosted by amicable notices. */
    val referenceStrength: Int = 65,
    /** Job-hopping reliability score (0..100) falling on repeated <2-year stays. */
    val reliabilityScore: Int = 80,
    /** Anti-exploit cooldown in years before next rapid job hop penalty clears / switching opens. */
    val jobHopCooldownYears: Int = 0,
    /** Year current job started (for tenure and CV tracking). */
    val currentJobStartYear: Int? = null,
    /** Former employer IDs eligible for boomerang hiring after amicable exits. */
    val boomerangEmployerIds: List<String> = emptyList(),
    /** Former employer IDs burned after hostile/walkout departures. */
    val burnedBridgeEmployerIds: List<String> = emptyList(),
    /** Cumulative years unemployed while adult (affects screening odds). */
    val unemploymentGapYears: Int = 0,
    /** Structured CV timeline covering employers, titles, years, and exit reasons. */
    val cvTimeline: List<CareerHistoryEntry> = emptyList(),
    /** Prompt 50: Detailed annualized total compensation snapshot. */
    val lastCompensation: TotalCompensationBreakdown? = null,
    /** Active and historical equity/share-option grants with cliff & vesting schedules. */
    val equityGrants: List<EquityGrant> = emptyList(),
    /** Variable overtime earned in current year. */
    val yearlyOvertimeEarned: Int = 0,
    /** Variable sales/deal commission earned in current year. */
    val yearlyCommissionEarned: Int = 0,
    /** Accumulated employer + employee funded pension balance feeding retirement security. */
    val accumulatedPensionPool: Int = 0,
    /** Prompt 51: Management & Executive layer state + mentor/rival tracking. */
    val managementState: ManagementState = ManagementState(),
    val activeRivalContention: RivalContention? = null,
    val mentorPersonId: String? = null,
    /** Prompt 52/53: Signature profession JobMode persisted state. */
    val jobModeState: JobModeState = JobModeState(),
    /** Prompt 54: Country-specific career pathways and status. */
    val civilExamPassed: Boolean = false,
    val nationalServiceCompleted: Boolean = false,
    val apprenticeshipCompleted: Boolean = false,
    val activeApprenticeshipYearsRemaining: Int = 0,
    val activeApprenticeshipTrade: TradeCertificate? = null,
    val isInformalWork: Boolean = false,
    val isOverseasContractActive: Boolean = false,
    val overseasHostCountryCode: String? = null,
    /** Prompt 55: Job satisfaction (separate from performance) & Work-Life balance state. */
    val jobSatisfaction: Int = 65,
    val workLifeState: WorkLifeState = WorkLifeState(),
    /** Prompt 56: Job separation, statutory UI benefits & comeback state. */
    val unemploymentState: UnemploymentState = UnemploymentState(),
    val lastSeveranceReceivedThisYear: Int = 0,
    val lastUnemploymentBenefitReceivedThisYear: Int = 0,
    /** Prompt 57: Intrapreneurship pitch flag & Freelance/Gig career state. */
    val internalVentureSeeded: Boolean = false,
    val freelanceState: FreelanceState = FreelanceState(),
    /** Prompt 58: Late career phased/post-retirement & career legacy awards. */
    val careerLegacy: CareerLegacyState = CareerLegacyState()
)

@Immutable
@Serializable
data class WorkplacePerson(
    val id: String,
    val name: String,
    val role: String,
    val relationshipLevel: Int = 50,
    val competence: Int = 50,
    val strictness: Int = 50,
    val isSupervisor: Boolean = false,
    val avatarConfig: AvatarConfig = AvatarConfig.DEFAULT,
    val interactedThisYear: Boolean = false,
    val isRival: Boolean = false,
    val isMentor: Boolean = false,
    val tier: TeamHierarchyTier = TeamHierarchyTier.PEER,
    val ambition: Int = 50,
    val loyalty: Int = 55,
    val personalityTags: List<String> = emptyList(),
    val keyCompetency: CompetencyType = CompetencyType.COMMUNICATION,
    val employerId: String? = null,
    val protegeProgress: Int = 0,
    val isProtege: Boolean = false,
    val reportPerformance: Int = 62,
    val disciplinaryWarnings: Int = 0,
    val workloadDelegated: Boolean = false
)

@Serializable
enum class WorkplaceAction {
    SCHMOOZE,
    ASK_RAISE,
    ASK_PROMOTION,
    COLLABORATE,
    PRANK,
    REPORT_HR,
    OFFICE_ROMANCE,
    MENTOR_REQUEST,
    PITCH_PROJECT
}

@Serializable
enum class WorkEffort {
    COAST,
    NORMAL,
    GRIND
}

/** Mid-year office action from the Career dashboard. */
@Serializable
enum class OfficeAction {
    WORK_HARDER,
    SLACK_OFF,
    KISS_UP,
    ASK_PROMOTION,
    REQUEST_RAISE,
    SEARCH_JOBS,
    /** Coffee / lunch with a coworker to raise standing. */
    NETWORK_COLLEAGUE
}

/** Resolution for office-politics Age Up / choice dialogs. */
@Serializable
enum class OfficePoliticsAction {
    CONFRONT_BOSS,
    ACCEPT_PASS_OVER,
    LOOK_FOR_JOB,
    ENGAGE_ROMANCE,
    DECLINE_ROMANCE,
    EMBEZZLE,
    WHISTLEBLOW,
    STAY_SILENT,
    /** Performance-improvement plan: grind harder. */
    ACCEPT_PIP,
    /** Quit rather than stay on a PIP. */
    QUIT_OVER_PIP,
    /** Defend yourself when a coworker takes credit. */
    DEFEND_CREDIT,
    /** Let the credit theft slide. */
    LET_CREDIT_GO
}

/** Long-form career ladder parallel to regular jobs. */
@Serializable
enum class CareerTrack {
    NONE,
    ENTERTAINMENT,
    PRO_SPORTS,
    MEDICAL,
    LEGAL,
    SOFTWARE,
    CORPORATE
}

/** Mid-year talent training from the Fame & Talent Hub / Actions. */
@Serializable
enum class TalentTraining {
    /** Gym session — raises athleticism. */
    GYM_SESSION,
    /** Sports drills — athleticism + track progress for athletes. */
    SPORTS_DRILL,
    /** Music lesson — raises musical talent. */
    MUSIC_LESSON,
    /** Stage / busking practice — musical talent + entertainment progress. */
    STAGE_PRACTICE,
    /** Paid street busking / open mic (entertainment cash + fame). */
    STREET_BUSK,
    /** Exhibition / amateur match (sports cash + fame). */
    EXHIBITION_MATCH
}

/** Age-up paparazzi / fame dilemma resolutions. */
@Serializable
enum class FameEventAction {
    POSE_FOR_CAMERAS,
    HIDE_FROM_PAPARAZZI,
    LEAN_INTO_SCANDAL,
    ACCEPT_ENDORSEMENT_OFFER,
    DECLINE_ENDORSEMENT_OFFER
}

/**
 * Student / teen part-time roles (secondary + university).
 * [demand] drives study-balance stress when paired with hard studying.
 */
@Serializable
enum class PartTimeJob(
    val displayLabel: String,
    val demand: PartTimeDemand
) {
    FAST_FOOD("Fast Food Crew", PartTimeDemand.HIGH),
    BARISTA("Barista", PartTimeDemand.MEDIUM),
    RETAIL("Retail Associate", PartTimeDemand.MEDIUM),
    BABYSITTING("Babysitter", PartTimeDemand.MEDIUM),
    TUTORING("Tutor", PartTimeDemand.LOW),
    FREELANCE_CODER("Freelance Coder", PartTimeDemand.HIGH)
}

/** How draining a [PartTimeJob] is alongside school. */
@Serializable
enum class PartTimeDemand {
    LOW,
    MEDIUM,
    HIGH
}

@Serializable
enum class HustleType {
    RIDE_SHARE,
    FREELANCE_CODING,
    TUTORING,
    FOOD_DELIVERY,
    RESELLING,
    /** Student-friendly: sell handmade crafts. */
    HANDMADE_CRAFTS,
    /** Student-friendly: stream games / content. */
    STREAMING,
    /** Student-friendly: small paid scripts / freelance micro-gigs. */
    SCRIPT_CODING
}

/**
 * Hierarchical titles per job family. Level 1 = entry; higher levels climb the ladder.
 */
object JobLadder {
    private val SOFTWARE = listOf(
        "Junior Developer",
        "Mid-Level Developer",
        "Senior Developer",
        "Lead Architect",
        "CTO"
    )
    private val MEDICAL = listOf(
        "Junior Clinician",
        "Resident",
        "Attending Physician",
        "Department Head",
        "Chief Medical Officer"
    )
    private val LEGAL = listOf(
        "Junior Associate",
        "Associate",
        "Senior Associate",
        "Partner",
        "Managing Partner"
    )
    private val CORPORATE = listOf(
        "Analyst",
        "Associate",
        "Manager",
        "Director",
        "VP / Executive"
    )
    private val EDUCATION = listOf(
        "Assistant Teacher",
        "Teacher",
        "Senior Teacher",
        "Head of Department",
        "Principal"
    )
    private val MEDIA = listOf(
        "Junior Reporter",
        "Reporter",
        "Senior Correspondent",
        "Editor",
        "Editor-in-Chief"
    )
    private val SERVICE = listOf(
        "Trainee",
        "Staff",
        "Senior Staff",
        "Supervisor",
        "Manager"
    )
    private val MILITARY = listOf(
        "Private",
        "Corporal",
        "Sergeant",
        "Lieutenant",
        "Captain"
    )
    private val GENERAL = listOf(
        "Junior",
        "Associate",
        "Senior",
        "Lead",
        "Head"
    )

    private val COMPANIES = listOf(
        "Horizon Labs",
        "Nexus Group",
        "Summit Holdings",
        "Amani Works",
        "BrightPath Co.",
        "Cedar & Stone",
        "Pulse Media",
        "Atlas Health",
        "Legacy Bank",
        "Cityline Services",
        "Northwind Soft",
        "Sunrise Retail"
    )

    fun ladderForJobId(jobId: String): List<String> {
        val id = jobId.substringBefore('@').lowercase()
        return when {
            id.contains("software") || id.contains("developer") || id.contains("engineer") -> SOFTWARE
            id.contains("doctor") || id.contains("nurse") || id.contains("surgeon") -> MEDICAL
            id.contains("lawyer") || id.contains("attorney") || id.contains("legal") -> LEGAL
            id.contains("accountant") || id.contains("bank") || id.contains("finance") ||
                id.contains("manager") || id.contains("executive") -> CORPORATE
            id.contains("teacher") || id.contains("professor") -> EDUCATION
            id.contains("journalist") || id.contains("reporter") || id.contains("editor") -> MEDIA
            id.contains("soldier") || id.contains("military") || id.contains("army") -> MILITARY
            id.contains("shop") || id.contains("guard") || id.contains("driver") ||
                id.contains("chef") || id.contains("delivery") || id.contains("trucker") ||
                id.contains("waiter") || id.contains("bartender") || id.contains("mechanic") ||
                id.contains("farmer") || id.contains("police") || id.contains("fire") ||
                id.contains("warehouse") || id.contains("plumber") || id.contains("electric") ||
                id.contains("cleaner") || id.contains("construction") || id.contains("cashier") -> SERVICE
            else -> GENERAL
        }
    }

    fun titleFor(jobId: String, level: Int, fallbackTitle: String): String {
        val ladder = ladderForJobId(jobId)
        val index = (level - 1).coerceIn(0, ladder.lastIndex)
        val rung = ladder[index]
        // Keep recognizable base role in the title for non-generic ladders.
        return if (ladder === GENERAL || ladder === SERVICE) {
            "$rung $fallbackTitle".replace(Regex("\\s+"), " ").trim()
        } else {
            rung
        }
    }

    fun maxLevel(jobId: String): Int = ladderForJobId(jobId).size

    fun randomCompanyName(seed: Int): String =
        COMPANIES[seed.mod(COMPANIES.size)]

    fun defaultColleagues(seed: Int): Map<String, Int> {
        val names = listOf(
            "Alex", "Jordan", "Sam", "Riley", "Casey", "Morgan", "Taylor", "Quinn"
        )
        val start = seed.mod(names.size)
        return listOf(
            names[start] to 35,
            names[(start + 2) % names.size] to 40,
            names[(start + 4) % names.size] to 30
        ).toMap()
    }
}
