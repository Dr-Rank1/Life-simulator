package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.ApplicationStage
import com.maisha.game.data.model.CareerHistoryEntry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.CounterOffer
import com.maisha.game.data.model.DefaultWorldModifierProvider
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.IndustryMarketHeat
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.InterviewQuestion
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobApplication
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobOffer
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.domain.career.modes.JobModeRegistry
import com.maisha.game.data.model.ManagementState
import com.maisha.game.data.model.MarketState
import com.maisha.game.data.model.NetworkContact
import com.maisha.game.data.model.ResignationMode
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.StretchProject
import com.maisha.game.data.model.WorldModifierProvider
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.MiniChallengeEngine
import com.maisha.game.domain.NegotiationChallenge
import com.maisha.game.domain.NegotiationOutcome
import com.maisha.game.domain.NegotiationParty
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.NegotiationType
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine owning Prompt 49:
 * - Per-country & per-industry [MarketState] (hiring heat, wage index, competition)
 * - Multi-stage [JobApplication] pipeline (max 5 open, 0..1 year resolution)
 * - Decaying [NetworkContact] graph with referrals & unprompted headhunters / boomerang offers
 * - [JobOffer] comparison, [MiniChallengeEngine]-powered negotiation & current-employer counter-offers
 * - Country notice periods, exit etiquette, references, reliability anti-exploit, and CV timeline
 */
object JobMarketEngine {

    const val MAX_OPEN_APPLICATIONS = 5

    /** Refreshes industry hiring heat, wage index, and competition for [character.countryCode]. */
    fun refreshMarketState(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        worldModifierProvider: WorldModifierProvider = DefaultWorldModifierProvider
    ): Character {
        val year = character.birthYear + character.age
        val climateBias = when (character.economicState.climate) {
            EconomicClimate.BOOM -> 18
            EconomicClimate.STEADY -> 2
            EconomicClimate.INFLATION_SURGE -> -6
            EconomicClimate.RECESSION -> -24
        }
        val modifiers = worldModifierProvider.modifiersFor(character)
        val byIndustry = catalog.allIndustries().associate { industry ->
            val sectorBias = modifiers.sectorBias(industry.worldSector)
            val wave = rng.nextInt(-6, 7)
            val heat = (54 + climateBias + (sectorBias * 40f).roundToInt() + wave).coerceIn(12, 98)
            val wageIndex = (1.0f + ((heat - 54) * 0.0045f) + (sectorBias * 0.25f)).coerceIn(0.75f, 1.38f)
            val competition = (102 - heat + rng.nextInt(-6, 7)).coerceIn(15, 95)
            industry.id to IndustryMarketHeat(
                industryId = industry.id,
                hiringHeat = heat,
                wageIndex = wageIndex,
                competition = competition
            )
        }
        return character.copy(
            career = character.career.copy(
                marketState = MarketState(
                    countryCode = character.countryCode,
                    lastUpdatedYear = year,
                    byIndustry = byIndustry
                )
            )
        )
    }

    fun marketHeatForIndustry(
        character: Character,
        industryId: String
    ): IndustryMarketHeat {
        val ensured = if (character.career.marketState.byIndustry.isEmpty()) {
            refreshMarketState(character)
        } else {
            character
        }
        return ensured.career.marketState.byIndustry[industryId]
            ?: IndustryMarketHeat(industryId = industryId)
    }

    /** Statutory notice period in weeks by country and seniority level. */
    fun noticeWeeksForCountry(countryCode: String, roleLevel: Int): Int {
        val base = when (countryCode.uppercase()) {
            "DE", "FR" -> 8
            "GB", "CA", "ZA", "JP", "KE", "NG", "IN", "BR", "MX" -> 4
            "US", "PH", "ID", "EG" -> 2
            else -> 4
        }
        val seniorBump = when {
            roleLevel >= 8 -> 4
            roleLevel >= 5 -> 2
            else -> 0
        }
        return base + seniorBump
    }

    /**
     * Submits a structured [JobApplication] into the market pipeline (max 5 open).
     * Automatically screens strong-fit/high-heat candidates cleanly into [ApplicationStage.INTERVIEW].
     */
    fun submitApplication(
        character: Character,
        jobId: String,
        referralContactId: String? = null,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Pair<Character, JobApplication?> {
        if (!character.alive ||
            character.criminalRecord.currentlyIncarcerated ||
            character.criminalRecord.awaitingTrial ||
            character.career.isRetired ||
            character.age < CareerEngine.MIN_JOB_AGE
        ) {
            return character to null
        }
        if (character.career.jobHopCooldownYears > 0) {
            return character to null
        }
        val openCount = character.career.openApplications.count {
            it.stage in setOf(ApplicationStage.APPLIED, ApplicationStage.SCREENED, ApplicationStage.INTERVIEW)
        }
        if (openCount >= MAX_OPEN_APPLICATIONS) {
            return character to null
        }

        val job = JobPool.findById(jobId) ?: return character to null
        var working = if (character.career.marketState.byIndustry.isEmpty()) {
            refreshMarketState(character, rng, catalog)
        } else {
            character
        }

        val resolved = catalog.resolveLegacyPosition(job, working.countryCode)
        val industryId = resolved?.let { it.industry?.id ?: it.path.industryId } ?: "technology"
        val (withEmpMap, employer) = EmployerEngine.pickOrGenerateEmployerForJob(working, job, rng, catalog)
        working = withEmpMap

        if (employer.id in working.career.burnedBridgeEmployerIds || employer.isBankrupt || employer.hiringFrozen) {
            return working to null
        }

        val referral = referralContactId?.let { id ->
            working.career.networkContacts.firstOrNull { it.id == id && it.strength >= 40 }
        }
        val heat = marketHeatForIndustry(working, industryId)
        val role = resolved?.role
        val fit = CompetencyEngine.computeRoleFit(working, role).fitScore

        val baseTargetLevel = role?.level ?: job.level
        val currentJob = working.career.currentJob
        val canTransferSeniority = currentJob != null && !job.isMilitary &&
            (industryId == working.career.industryId || baseTargetLevel >= currentJob.level - 1 ||
                job.baseSalary >= (currentJob.baseSalary / 3))
        val effectiveRoleLevel = if (canTransferSeniority) {
            maxOf(baseTargetLevel, currentJob.level)
        } else {
            baseTargetLevel
        }

        val baseSalary = calibrateExternalOfferSalary(
            character = working,
            job = job,
            employer = employer,
            roleLevel = effectiveRoleLevel,
            heat = heat,
            rng = rng,
            catalog = catalog
        )
        val screenOdds = computeAdvanceOdds(working, industryId, employer, fit, referral != null, heat)
        val immediateScreen = rng.nextFloat() < screenOdds * 0.85f
        val stage = if (immediateScreen) ApplicationStage.INTERVIEW else ApplicationStage.APPLIED

        val year = working.birthYear + working.age
        val app = JobApplication(
            id = "app_${job.id}_${year}_${abs(employer.id.hashCode() xor rng.nextInt(10_000))}",
            jobId = job.id,
            jobTitle = job.title,
            industryId = industryId,
            employer = employer,
            roleLevel = effectiveRoleLevel,
            appliedYear = year,
            stage = stage,
            isReferral = referral != null,
            offeredBaseSalary = baseSalary,
            offeredBonusPct = when {
                employer.culture.pay >= 75 -> 12
                employer.culture.pay >= 55 -> 7
                else -> 4
            },
            employerFlexibility = ((employer.culture.pay + employer.culture.growth) / 10).coerceIn(6, 22)
        )

        val updatedContacts = if (referral != null) {
            working.career.networkContacts.map {
                if (it.id == referral.id) it.copy(strength = (it.strength - 6).coerceAtLeast(15), lastContactYear = year)
                else it
            }
        } else {
            working.career.networkContacts
        }

        val updatedChar = working.copy(
            career = working.career.copy(
                openApplications = working.career.openApplications + app,
                networkContacts = updatedContacts
            ),
            eventLog = EventLogCap.prepend(
                working.eventLog,
                "Applied for ${app.jobTitle} at ${employer.name}" +
                    if (referral != null) " (referred by ${referral.name})." else "."
            )
        )
        return updatedChar to app
    }

    /** Syncs workplace colleagues/mentors into [NetworkContact]s and decays neglected contacts. */
    fun tickNetworkAndMarketYear(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        worldModifierProvider: WorldModifierProvider = DefaultWorldModifierProvider
    ): Character {
        var working = refreshMarketState(character, rng, catalog, worldModifierProvider)
        working = ensureCvTimelineSynced(working)
        val year = working.birthYear + working.age

        // 1. Decay existing network contacts slightly & merge strong active workplace peers
        val map = working.career.networkContacts.associateBy { it.name.lowercase() }.toMutableMap()
        map.keys.toList().forEach { key ->
            val existing = map.getValue(key)
            val yearsIdle = (year - existing.lastContactYear).coerceAtLeast(1)
            val decayed = existing.strength - if (yearsIdle > 1) 5 else 2
            if (decayed < 12 && !existing.isMentor) {
                map.remove(key)
            } else {
                map[key] = existing.copy(strength = decayed.coerceIn(10, 100))
            }
        }

        val activeEmployerName = working.career.companyName ?: "Current Employer"
        val activeIndustry = working.career.industryId ?: "technology"
        working.career.workplaceRoster.forEach { person ->
            if (person.relationshipLevel >= 35 || person.isMentor) {
                val key = person.name.lowercase()
                val existing = map[key]
                val blendedStrength = ((person.relationshipLevel + 100) / 2).coerceIn(25, 95)
                if (existing == null || blendedStrength > existing.strength) {
                    map[key] = NetworkContact(
                        id = existing?.id ?: "net_${person.id}",
                        name = person.name,
                        roleTitle = person.role,
                        employerName = activeEmployerName,
                        industryId = activeIndustry,
                        employerId = working.career.currentEmployerId,
                        strength = maxOf(existing?.strength ?: 0, blendedStrength),
                        isMentor = person.isMentor || (existing?.isMentor == true),
                        lastContactYear = year
                    )
                }
            }
        }

        // 2. Progress open applications (0..1 yr resolution) -> Offer or Rejected
        val nextOffers = working.career.pendingOffers.filter { it.expiresInYears > 1 }
            .map { it.copy(expiresInYears = it.expiresInYears - 1) }
            .toMutableList()
        val updatedApps = mutableListOf<JobApplication>()

        working.career.openApplications.forEach { app ->
            when (app.stage) {
                ApplicationStage.APPLIED, ApplicationStage.SCREENED -> {
                    val role = JobPool.findById(app.jobId)?.let { catalog.resolveLegacyPosition(it, working.countryCode)?.role }
                    val fit = CompetencyEngine.computeRoleFit(working, role).fitScore
                    val heat = working.career.marketState.byIndustry[app.industryId]
                        ?: IndustryMarketHeat(app.industryId)
                    val odds = computeAdvanceOdds(working, app.industryId, app.employer, fit, app.isReferral, heat)
                    if (rng.nextFloat() < odds) {
                        if (rng.nextFloat() < 0.65f) {
                            val offer = createOfferFromApplication(app, working.countryCode)
                            nextOffers.add(offer)
                            updatedApps.add(app.copy(stage = ApplicationStage.OFFER))
                        } else {
                            updatedApps.add(app.copy(stage = ApplicationStage.INTERVIEW))
                        }
                    } else {
                        updatedApps.add(
                            app.copy(
                                stage = ApplicationStage.REJECTED,
                                failureReason = if (fit < 50) "Competency gap" else "Competitive market (${heat.competition}% competition)"
                            )
                        )
                    }
                }
                else -> updatedApps.add(app)
            }
        }

        // Keep history concise: up to 5 open + last 5 closed
        val openList = updatedApps.filter { it.stage in setOf(ApplicationStage.APPLIED, ApplicationStage.SCREENED, ApplicationStage.INTERVIEW) }
        val closedList = updatedApps.filter { it !in openList }.takeLast(5)

        // 3. Unprompted Headhunter / Boomerang Offers for reputable or well-networked talent
        val contactBonus = (map.size * 0.03f).coerceAtMost(0.18f)
        val repScore = (working.career.reputation - 50) * 0.004f
        val headhunterChance = (0.04f + contactBonus + repScore).coerceIn(0.02f, 0.34f)
        var headhunterNote: String? = null
        if (working.age in CareerEngine.MIN_JOB_AGE..CareerEngine.MIN_RETIREMENT_AGE &&
            !working.career.isRetired &&
            !working.criminalRecord.currentlyIncarcerated &&
            working.career.jobHopCooldownYears == 0 &&
            nextOffers.size < 4 &&
            rng.nextFloat() < headhunterChance
        ) {
            val hhOffer = generateHeadhunterOrBoomerangOffer(working, rng, catalog)
            if (hhOffer != null) {
                nextOffers.add(hhOffer)
                headhunterNote = if (hhOffer.isBoomerang) {
                    "Boomerang offer! Former employer ${hhOffer.employer.name} invited you back as ${hhOffer.jobTitle}."
                } else {
                    "Headhunter outreach: ${hhOffer.employer.name} extended a ${formatMoney(hhOffer.baseSalary, working.countryCode)}/yr offer for ${hhOffer.jobTitle}."
                }
            }
        }

        // 4. Cooldown / Reliability recovery / Gap tracking
        val nextCooldown = (working.career.jobHopCooldownYears - 1).coerceAtLeast(0)
        val nextGap = if (working.career.currentJob == null &&
            working.age in CareerEngine.MIN_JOB_AGE..CareerEngine.MIN_RETIREMENT_AGE &&
            !working.career.isRetired &&
            working.education.stage != SchoolStage.UNIVERSITY
        ) {
            working.career.unemploymentGapYears + 1
        } else if (working.career.currentJob != null) {
            0
        } else {
            working.career.unemploymentGapYears
        }
        val reliabilityRecover = if (working.career.yearsAtCurrentJob >= 3 && working.career.reliabilityScore < 100) 4 else 0

        val nextCareer = working.career.copy(
            networkContacts = map.values.sortedByDescending { it.strength }.take(18),
            openApplications = openList + closedList,
            pendingOffers = nextOffers,
            jobHopCooldownYears = nextCooldown,
            unemploymentGapYears = nextGap,
            reliabilityScore = (working.career.reliabilityScore + reliabilityRecover).coerceIn(0, 100)
        )
        val nextLog = if (headhunterNote != null) EventLogCap.prepend(working.eventLog, headhunterNote) else working.eventLog
        return working.copy(career = nextCareer, eventLog = nextLog)
    }

    /** Reconnects with a [NetworkContact], boosting their strength and preventing decay. */
    fun reconnectWithContact(character: Character, contactId: String): Character {
        val year = character.birthYear + character.age
        val contacts = character.career.networkContacts.map {
            if (it.id == contactId) it.copy(strength = (it.strength + 18).coerceAtMost(100), lastContactYear = year)
            else it
        }
        return character.copy(
            career = character.career.copy(networkContacts = contacts)
        )
    }

    /**
     * Generates a role-seniority-aware [JobInterviewSession]:
     * senior roles (level >= 5) face a longer 3–4 question panel; junior/mid face 2–3 questions.
     */
    fun generatePanelInterview(
        character: Character,
        application: JobApplication
    ): JobInterviewSession {
        val panelCount = if (application.roleLevel >= 5) 4 else 2
        val baseQuestions = listOf(
            InterviewQuestion(
                id = "q_case",
                promptResKey = "interview_prompt_tech",
                choices = listOf(
                    InterviewChoice("c1", "interview_choice_strong", 25, "interview_fb_strong"),
                    InterviewChoice("c2", "interview_choice_safe", 12, "interview_fb_ok"),
                    InterviewChoice("c3", "interview_choice_weak", -8, "interview_fb_weak")
                )
            ),
            InterviewQuestion(
                id = "q_culture",
                promptResKey = "interview_prompt_culture",
                choices = listOf(
                    InterviewChoice("c1", "interview_choice_collab", 22, "interview_fb_strong"),
                    InterviewChoice("c2", "interview_choice_solo", 10, "interview_fb_ok"),
                    InterviewChoice("c3", "interview_choice_evasive", -10, "interview_fb_weak")
                )
            ),
            InterviewQuestion(
                id = "q_exec_strategy",
                promptResKey = "interview_prompt_ethics",
                choices = listOf(
                    InterviewChoice("c1", "interview_choice_strong", 24, "interview_fb_strong"),
                    InterviewChoice("c2", "interview_choice_safe", 10, "interview_fb_ok"),
                    InterviewChoice("c3", "interview_choice_weak", -10, "interview_fb_weak")
                )
            ),
            InterviewQuestion(
                id = "q_exec_stakeholder",
                promptResKey = "interview_prompt_deadline",
                choices = listOf(
                    InterviewChoice("c1", "interview_choice_strong", 24, "interview_fb_strong"),
                    InterviewChoice("c2", "interview_choice_safe", 10, "interview_fb_ok"),
                    InterviewChoice("c3", "interview_choice_weak", -10, "interview_fb_weak")
                )
            )
        )
        return JobInterviewSession(
            jobId = application.jobId,
            jobTitle = application.jobTitle,
            companyName = application.employer.name,
            countryCode = character.countryCode,
            questions = baseQuestions.take(panelCount),
            employerId = application.employer.id,
            employerProfile = application.employer
        )
    }

    /** Records interview completion on [applicationId]; high score produces a formal [JobOffer]. */
    fun concludeApplicationInterview(
        character: Character,
        applicationId: String,
        score: Int,
        passed: Boolean
    ): Character {
        val app = character.career.openApplications.firstOrNull { it.id == applicationId } ?: return character
        val nextApps = character.career.openApplications.map {
            if (it.id != app.id) it
            else if (passed) it.copy(stage = ApplicationStage.OFFER, interviewScore = score)
            else it.copy(stage = ApplicationStage.REJECTED, interviewScore = score, failureReason = "Did not pass interview panel")
        }
        val nextOffers = if (passed) {
            val offer = createOfferFromApplication(app, character.countryCode).copy(
                baseSalary = if (score >= 45) (app.offeredBaseSalary * 1.06f).roundToInt() else app.offeredBaseSalary
            )
            character.career.pendingOffers.filterNot { it.id == offer.id } + offer
        } else {
            character.career.pendingOffers
        }
        return character.copy(
            career = character.career.copy(openApplications = nextApps, pendingOffers = nextOffers)
        )
    }

    /** Evaluates offer negotiation via [MiniChallengeEngine.evaluateNegotiation] (reusing core mechanics). */
    fun negotiateJobOffer(
        character: Character,
        offerId: String,
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 10,
        miniChallengeEngine: MiniChallengeEngine = MiniChallengeEngine(),
        rng: GameRandom = GameRandom.forCharacter(character)
    ): NegotiationOutcome {
        val offer = character.career.pendingOffers.firstOrNull { it.id == offerId }
            ?: return NegotiationOutcome(success = false, character = character, message = "Offer no longer active.")
        if (offer.negotiated) {
            return NegotiationOutcome(success = false, character = character, message = "Offer terms already finalized.")
        }
        val challenge = NegotiationChallenge(
            type = NegotiationType.JOB_OFFER,
            party = NegotiationParty(
                name = "${offer.employer.name} Recruiter",
                roleTitle = "Talent Lead",
                relationshipLevel = character.career.referenceStrength,
                resistanceLevel = (88 - offer.employerFlexibility * 3).coerceIn(15, 78),
                avatarSeed = offer.id
            ),
            subjectLabel = "${offer.jobTitle} at ${offer.employer.name}",
            baselineRewardLabel = formatMoney(offer.baseSalary, character.countryCode)
        )
        return miniChallengeEngine.evaluateNegotiation(
            character = character,
            challenge = challenge,
            tactic = tactic,
            requestedAskPercent = requestedAskPercent,
            rng = rng
        )
    }

    /**
     * Accepts [offerId], applying exit notice etiquette, reference changes, reliability anti-exploit
     * for short stays (<2 yrs), CV timeline logging, and potentially triggering a retention [CounterOffer]
     * from the current employer!
     */
    fun acceptOffer(
        character: Character,
        offerId: String,
        resignationMode: ResignationMode = ResignationMode.AMICABLE_NOTICE,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val offer = character.career.pendingOffers.firstOrNull { it.id == offerId } ?: return character
        val currentJob = character.career.currentJob
        val activeEmp = character.career.currentEmployerId?.let { character.career.employersById[it] }

        // If employed with strong performance and not yet counter-offered for this move, current boss may counter
        if (currentJob != null &&
            character.career.activeCounterOffer?.offerIdTarget != offer.id &&
            character.career.performance >= 66f &&
            character.career.bossRelationship >= 5 &&
            activeEmp != null &&
            !activeEmp.isBankrupt &&
            rng.nextFloat() < 0.65f
        ) {
            val counterSalary = maxOf(
                (currentJob.baseSalary * 1.12f).roundToInt(),
                (offer.baseSalary * 1.03f).roundToInt()
            )
            val counter = CounterOffer(
                offerIdTarget = offer.id,
                employerName = activeEmp.name,
                matchingSalary = counterSalary,
                matchingBonusPct = 10,
                titleBump = if (currentJob.level < 8) "Senior ${currentJob.title}" else null
            )
            return character.copy(
                career = character.career.copy(activeCounterOffer = counter),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "${activeEmp.name} countered to keep you at ${formatMoney(counterSalary, character.countryCode)}/yr!"
                )
            )
        }

        return completeSwitchToOffer(character, offer, resignationMode, rng, catalog)
    }

    /** Responds to an active current-employer [CounterOffer]: true stays with raise; false completes external switch. */
    fun resolveCounterOffer(
        character: Character,
        acceptCounter: Boolean,
        resignationMode: ResignationMode = ResignationMode.AMICABLE_NOTICE,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val counter = character.career.activeCounterOffer ?: return character
        val currentJob = character.career.currentJob
        return if (acceptCounter && currentJob != null) {
            val bumpedJob = currentJob.copy(
                baseSalary = maxOf(currentJob.baseSalary, counter.matchingSalary),
                title = counter.titleBump ?: currentJob.title
            )
            character.copy(
                career = character.career.copy(
                    currentJob = bumpedJob,
                    activeCounterOffer = null,
                    pendingOffers = character.career.pendingOffers.filterNot { it.id == counter.offerIdTarget },
                    bossRelationship = (character.career.bossRelationship + 4).coerceIn(-100, 100)
                ),
                stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 5)),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Accepted counter-offer at ${counter.employerName} for ${formatMoney(bumpedJob.baseSalary, character.countryCode)}/yr."
                )
            )
        } else {
            val offer = character.career.pendingOffers.firstOrNull { it.id == counter.offerIdTarget }
                ?: return character.copy(career = character.career.copy(activeCounterOffer = null))
            completeSwitchToOffer(
                character.copy(career = character.career.copy(activeCounterOffer = null)),
                offer,
                resignationMode,
                rng,
                catalog
            )
        }
    }

    /** Voluntary resignation when not accepting an offer (applies notice rules & references). */
    fun resignCurrentJob(
        character: Character,
        mode: ResignationMode = ResignationMode.AMICABLE_NOTICE,
        reason: String? = null
    ): Character {
        val job = character.career.currentJob ?: return character
        val currentYear = character.birthYear + character.age
        val prevEmployerId = character.career.currentEmployerId
        val tenure = character.career.yearsAtCurrentJob
        val isSoftware = JobModeEngine.resolveModeId(character) == JobModeId.SOFTWARE
        val hopPenalty = when {
            isSoftware && tenure >= 1 -> 0
            isSoftware -> -5
            tenure < 2 -> -12
            else -> 0
        }
        val cooldown = if ((isSoftware && tenure >= 1) || tenure >= 2) 0 else 1
        val refDelta = if (mode == ResignationMode.AMICABLE_NOTICE) 8 else -18
        val exitLabel = reason ?: if (mode == ResignationMode.AMICABLE_NOTICE) "Resigned (served notice)" else "Walked out without notice"

        val closedCv = closeActiveCvEntry(character.career.cvTimeline, currentYear, exitLabel)
        val nextBoomerangs = if (mode == ResignationMode.AMICABLE_NOTICE && prevEmployerId != null) {
            (character.career.boomerangEmployerIds + prevEmployerId).distinct()
        } else {
            character.career.boomerangEmployerIds
        }
        val nextBurned = if (mode == ResignationMode.IMMEDIATE_WALKOUT && prevEmployerId != null) {
            (character.career.burnedBridgeEmployerIds + prevEmployerId).distinct()
        } else {
            character.career.burnedBridgeEmployerIds
        }

        return JobModeEngine.clearModeOnSeparation(
            character.copy(
                career = character.career.copy(
                    currentJob = null,
                    yearsAtCurrentJob = 0,
                    jobHistory = character.career.jobHistory + job.title,
                    companyName = null,
                    currentEmployerId = null,
                    employerEquityUnits = 0,
                    annualRaiseFreezeYears = 0,
                    annualGoals = emptyList(),
                    activeStretchProjects = emptyList(),
                    pendingReviewSummary = null,
                    yearPlan = YearPlan(),
                    yearPlanCustomizedThisYear = false,
                    activeCounterOffer = null,
                    referenceStrength = (character.career.referenceStrength + refDelta).coerceIn(0, 100),
                    reliabilityScore = (character.career.reliabilityScore + hopPenalty).coerceIn(0, 100),
                    jobHopCooldownYears = maxOf(character.career.jobHopCooldownYears, cooldown),
                    boomerangEmployerIds = nextBoomerangs,
                    burnedBridgeEmployerIds = nextBurned,
                    cvTimeline = closedCv,
                    workplaceRoster = emptyList(),
                    activeRivalContention = null,
                    mentorPersonId = null,
                    managementState = ManagementState(
                        protegeGraduations = character.career.managementState.protegeGraduations,
                        legacyMentorshipPoints = character.career.managementState.legacyMentorshipPoints
                    ),
                    equityGrants = CompensationEngine.freezeUnvestedEquityOnSeparation(character, prevEmployerId).career.equityGrants
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "$exitLabel from ${job.title}."
                )
            )
        )
    }

    /** Ensures employed saves backfill an open CV timeline entry cleanly on decode/migration. */
    fun ensureCvTimelineSynced(character: Character): Character {
        val job = character.career.currentJob ?: return character
        if (character.career.cvTimeline.any { it.endYear == null }) return character
        val currentYear = character.birthYear + character.age
        val startYear = character.career.currentJobStartYear ?: (currentYear - character.career.yearsAtCurrentJob)
        val entry = CareerHistoryEntry(
            employerId = character.career.currentEmployerId,
            employerName = character.career.companyName ?: "Current Employer",
            jobTitle = job.title,
            industryId = character.career.industryId,
            roleLevel = job.level,
            startYear = startYear,
            endYear = null,
            separationReason = "Active"
        )
        return character.copy(
            career = character.career.copy(
                currentJobStartYear = startYear,
                cvTimeline = character.career.cvTimeline + entry
            )
        )
    }

    private fun completeSwitchToOffer(
        character: Character,
        offer: JobOffer,
        resignationMode: ResignationMode,
        rng: GameRandom,
        catalog: CareerGraphCatalog
    ): Character {
        var working = character
        val currentYear = working.birthYear + working.age

        if (working.career.currentJob != null) {
            working = resignCurrentJob(
                working,
                resignationMode,
                reason = if (resignationMode == ResignationMode.AMICABLE_NOTICE) {
                    "Moved to ${offer.employer.name} (${offer.noticeWeeksRequired}w notice)"
                } else {
                    "Left abruptly for ${offer.employer.name}"
                }
            )
        }

        val jobTemplate = JobPool.findById(offer.jobId) ?: Job(
            id = offer.jobId,
            title = offer.jobTitle,
            minEducation = SchoolStage.NONE,
            baseSalary = offer.baseSalary,
            level = offer.roleLevel
        )
        val (graphCareer, baseHiredJob) = CareerGraphService.applyGraphOnHire(
            career = working.career,
            jobTemplate = jobTemplate.copy(level = offer.roleLevel),
            workCountry = working.countryCode,
            scaledBaseSalary = offer.baseSalary,
            catalog = catalog,
            preserveLevel = true
        )
        val hiredJob = baseHiredJob.copy(
            baseSalary = offer.baseSalary,
            performanceScore = 55
        )
        val cvEntry = CareerHistoryEntry(
            employerId = offer.employer.id,
            employerName = offer.employer.name,
            jobTitle = hiredJob.title,
            industryId = offer.industryId,
            roleLevel = hiredJob.level,
            startYear = currentYear,
            endYear = null,
            separationReason = "Active"
        )

        val updated = working.copy(
            career = graphCareer.copy(
                currentJob = hiredJob,
                yearsAtCurrentJob = 0,
                currentJobStartYear = currentYear,
                companyName = offer.employer.name,
                currentEmployerId = offer.employer.id,
                employersById = working.career.employersById + (offer.employer.id to offer.employer),
                employerEquityUnits = 0,
                annualRaiseFreezeYears = 0,
                pendingOffers = working.career.pendingOffers.filterNot { it.id == offer.id },
                openApplications = working.career.openApplications.filterNot { it.employer.id == offer.employer.id && it.jobId == offer.jobId },
                activeCounterOffer = null,
                unemploymentGapYears = 0,
                cvTimeline = working.career.cvTimeline + cvEntry,
                workplaceRoster = WorkplaceV2Engine.generateTeamRoster(
                    countryCode = working.countryCode,
                    roleLevel = hiredJob.level,
                    employerId = offer.employer.id,
                    rng = rng
                ),
                activeRivalContention = null,
                mentorPersonId = null,
                managementState = ManagementState(
                    protegeGraduations = working.career.managementState.protegeGraduations,
                    legacyMentorshipPoints = working.career.managementState.legacyMentorshipPoints
                ),
                performance = 55f,
                stress = 24f
            ),
            stats = working.stats.copy(happiness = clampStat(working.stats.happiness + 6)),
            eventLog = EventLogCap.prepend(
                working.eventLog,
                "Accepted offer as ${hiredJob.title} at ${offer.employer.name} (${formatMoney(offer.baseSalary, working.countryCode)}/yr)."
            )
        )
        return JobModeEngine.syncModeOnHireOrPromotion(
            character = CompensationEngine.maybeIssueGrantOnHireOrPromotion(
                character = WorkYearEngine.ensureAnnualGoalsInitialized(updated, catalog),
                employer = offer.employer,
                roleLevel = hiredJob.level,
                catalog = catalog
            ),
            rng = rng,
            catalog = catalog
        )
    }

    private fun closeActiveCvEntry(
        entries: List<CareerHistoryEntry>,
        endYear: Int,
        reason: String
    ): List<CareerHistoryEntry> {
        val lastActiveIdx = entries.indexOfLast { it.endYear == null }
        if (lastActiveIdx == -1) return entries
        return entries.toMutableList().apply {
            set(lastActiveIdx, entries[lastActiveIdx].copy(endYear = endYear, separationReason = reason))
        }
    }

    private fun createOfferFromApplication(app: JobApplication, countryCode: String): JobOffer {
        val emp = app.employer
        val rawAllowances = emp.benefits.housingAllowanceKenya + emp.benefits.transportAllowanceKenya + emp.benefits.mealAllowanceKenya
        val scaledBenefits = EconomyScaler.scaleAmount(rawAllowances, countryCode)
        val isSoftwareOffer = JobModeRegistry.modeIdForPath(null, app.jobId) == JobModeId.SOFTWARE
        val hopSalary = if (isSoftwareOffer && JobModeEngine.featureFlags.isEnabled(JobModeId.SOFTWARE)) {
            (app.offeredBaseSalary * 1.12f).roundToInt()
        } else {
            app.offeredBaseSalary
        }
        return JobOffer(
            id = "offer_${app.id}",
            jobId = app.jobId,
            jobTitle = app.jobTitle,
            roleLevel = app.roleLevel,
            industryId = app.industryId,
            employer = emp,
            baseSalary = hopSalary,
            bonusPct = app.offeredBonusPct,
            estimatedBenefitsCash = scaledBenefits,
            remotePolicy = emp.benefits.remotePolicy,
            commuteSummary = when (emp.benefits.remotePolicy) {
                com.maisha.game.data.model.RemotePolicy.REMOTE -> "Full Remote · 0m commute"
                com.maisha.game.data.model.RemotePolicy.HYBRID -> "Hybrid in ${emp.city}"
                com.maisha.game.data.model.RemotePolicy.ON_SITE -> "On-site in ${emp.city}"
            },
            employerFlexibility = app.employerFlexibility,
            fromHeadhunter = app.isHeadhunter,
            noticeWeeksRequired = noticeWeeksForCountry(countryCode, app.roleLevel),
            expiresInYears = 1
        )
    }

    private fun generateHeadhunterOrBoomerangOffer(
        character: Character,
        rng: GameRandom,
        catalog: CareerGraphCatalog
    ): JobOffer? {
        val jobs = JobPool.getJobsForCountry(character.countryCode)
            .filter { !it.isMilitary && it.level <= ((character.career.currentJob?.level ?: 1) + 2) }
        if (jobs.isEmpty()) return null
        val job = jobs[rng.nextInt(jobs.size)]
        val resolved = catalog.resolveLegacyPosition(job, character.countryCode)
        val industryId = resolved?.let { it.industry?.id ?: it.path.industryId } ?: "technology"

        val boomerangEmp = character.career.boomerangEmployerIds
            .mapNotNull { character.career.employersById[it] }
            .firstOrNull { !it.isBankrupt && !it.hiringFrozen }
        val employer = if (boomerangEmp != null && rng.nextFloat() < 0.35f) {
            boomerangEmp
        } else {
            EmployerEngine.pickOrGenerateEmployerForJob(character, job, rng, catalog).second
        }
        val heat = marketHeatForIndustry(character, industryId)
        val targetLevel = maxOf(job.level, (character.career.currentJob?.level ?: 1))
        val band = CompensationEngine.computeSalaryBand(job.copy(level = targetLevel), character, catalog)
        val calibrated = calibrateExternalOfferSalary(
            character = character,
            job = job,
            employer = employer,
            roleLevel = targetLevel,
            heat = heat,
            rng = rng,
            catalog = catalog
        )
        val capCeiling = if (targetLevel >= 5) {
            (band.midSalary * 1.28f).roundToInt()
        } else {
            (band.maxSalary * 1.15f).roundToInt()
        }
        val salary = (calibrated * 1.06f).roundToInt().coerceAtMost(maxOf(calibrated, capCeiling))
        val year = character.birthYear + character.age
        val scaledBenefits = EconomyScaler.scaleAmount(
            employer.benefits.housingAllowanceKenya + employer.benefits.transportAllowanceKenya + employer.benefits.mealAllowanceKenya,
            character.countryCode
        )

        return JobOffer(
            id = "hh_${year}_${abs(job.id.hashCode() xor rng.nextInt(9999))}",
            jobId = job.id,
            jobTitle = job.title,
            roleLevel = maxOf(job.level, (character.career.currentJob?.level ?: 1)),
            industryId = industryId,
            employer = employer,
            baseSalary = salary,
            bonusPct = 10,
            estimatedBenefitsCash = scaledBenefits,
            remotePolicy = employer.benefits.remotePolicy,
            commuteSummary = when (employer.benefits.remotePolicy) {
                com.maisha.game.data.model.RemotePolicy.REMOTE -> "Full Remote"
                com.maisha.game.data.model.RemotePolicy.HYBRID -> "Hybrid in ${employer.city}"
                com.maisha.game.data.model.RemotePolicy.ON_SITE -> "On-site in ${employer.city}"
            },
            employerFlexibility = 18,
            fromHeadhunter = boomerangEmp?.id != employer.id,
            isBoomerang = boomerangEmp?.id == employer.id,
            noticeWeeksRequired = noticeWeeksForCountry(character.countryCode, job.level),
            expiresInYears = 1
        )
    }

    private fun calibrateExternalOfferSalary(
        character: Character,
        job: Job,
        employer: EmployerProfile,
        roleLevel: Int,
        heat: IndustryMarketHeat,
        rng: GameRandom,
        catalog: CareerGraphCatalog
    ): Int {
        val poolSalary = computeOfferSalary(job, employer, heat, character.countryCode, rng)
        val band = CompensationEngine.computeSalaryBand(job.copy(level = roleLevel), character, catalog)
        val currentSalary = character.career.currentJob?.baseSalary ?: 0
        val steppedCurrent = if (currentSalary > 0) (currentSalary * 1.04f).roundToInt() else 0
        val rawMarket = maxOf(poolSalary, band.midSalary, steppedCurrent)
        // Enforce <= +28% cumulative hop premium above loyal L5+ median progression
        val loyalCap = if (roleLevel >= 5) {
            (band.midSalary * 1.28f).roundToInt()
        } else {
            (band.maxSalary * 1.15f).roundToInt()
        }
        return rawMarket.coerceAtMost(maxOf(poolSalary, loyalCap)).coerceAtLeast(100)
    }

    private fun computeOfferSalary(
        job: Job,
        employer: EmployerProfile,
        heat: IndustryMarketHeat,
        countryCode: String,
        rng: GameRandom
    ): Int {
        val base = EconomyScaler.scaleAmount(job.baseSalary, countryCode)
        val empMult = EmployerEngine.salaryMultiplier(employer)
        val jitter = 0.96f + rng.nextFloat() * 0.08f
        return (base * empMult * heat.wageIndex * jitter).roundToInt().coerceAtLeast(100)
    }

    private fun computeAdvanceOdds(
        character: Character,
        industryId: String,
        employer: EmployerProfile,
        fitScore: Int,
        isReferral: Boolean,
        heat: IndustryMarketHeat
    ): Float {
        val base = 0.42f
        val fitLift = (fitScore - 55) * 0.005f
        val refLift = (character.career.referenceStrength - 60) * 0.003f
        val reliabilityShift = (character.career.reliabilityScore - 75) * 0.003f
        val gapPenalty = (character.career.unemploymentGapYears * 0.04f).coerceAtMost(0.24f)
        val prestigeGate = (employer.culture.prestige - 60) * 0.002f
        val marketBoost = (heat.hiringHeat - 55) * 0.004f
        val referralBonus = if (isReferral) 0.18f else 0f
        return (base + fitLift + refLift + reliabilityShift - gapPenalty - prestigeGate + marketBoost + referralBonus)
            .coerceIn(0.12f, 0.94f)
    }
}
