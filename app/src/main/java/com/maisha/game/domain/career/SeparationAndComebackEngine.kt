package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerHistoryEntry
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ComebackActionType
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.GapExplanationReason
import com.maisha.game.data.model.ManagementState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SeparationType
import com.maisha.game.data.model.UnemploymentState
import com.maisha.game.data.model.UnemploymentSupportLevel
import com.maisha.game.data.model.UnionStrength
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.BusinessResult
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Separation, Unemployment, Career Gap & Comeback engine (Prompt 56).
 * Covers all 6 [SeparationType]s with country-driven severance/notice/UI rules,
 * cash runway calculation, gap explanations, returnships, boomerangs, pivots,
 * legal wrongful-dismissal/whistleblower claims, and BusinessEngine startup integration.
 */
object SeparationAndComebackEngine {

    /** Separates an employed character cleanly according to [type] and [CountryWorkProfile] law. */
    fun separateFromJob(
        character: Character,
        type: SeparationType,
        reasonNote: String? = null,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val job = character.career.currentJob ?: return character
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        val tenure = character.career.yearsAtCurrentJob.coerceAtLeast(1)
        val salary = job.baseSalary
        val currentYear = character.birthYear + character.age
        val employerId = character.career.currentEmployerId
        val employerName = character.career.companyName ?: "Former Employer"

        val severance = when (type) {
            SeparationType.LAYOFF, SeparationType.COMPANY_CLOSURE -> {
                val weeks = (profile.severanceWeeksPerYear * tenure).coerceIn(profile.severanceWeeksPerYear, profile.severanceWeeksPerYear * 12)
                ((salary / 52.0) * weeks).roundToInt()
            }
            SeparationType.CONTRACT_END -> (salary * 0.12).roundToInt()
            SeparationType.RESIGNATION, SeparationType.FIRED_FOR_CAUSE, SeparationType.RETIREMENT -> 0
        }

        val uiEligible = type in setOf(SeparationType.LAYOFF, SeparationType.COMPANY_CLOSURE, SeparationType.CONTRACT_END) &&
            profile.unemploymentSupportLevel != UnemploymentSupportLevel.NONE
        val annualUiBenefit = if (uiEligible) {
            ((salary * profile.unemploymentReplacementPct) / 100.0).roundToInt()
        } else 0
        val benefitYears = if (uiEligible) profile.unemploymentMaxYears else 0

        val (refDelta, stigma, benefitsMonths, hapDelta) = when (type) {
            SeparationType.LAYOFF -> arrayOf(4, 0, 4, -8)
            SeparationType.COMPANY_CLOSURE -> arrayOf(4, 0, 3, -7)
            SeparationType.CONTRACT_END -> arrayOf(8, 0, 2, -2)
            SeparationType.RESIGNATION -> arrayOf(6, 5, 0, -2)
            SeparationType.FIRED_FOR_CAUSE -> arrayOf(-24, 42, 0, -14)
            SeparationType.RETIREMENT -> arrayOf(10, 0, 0, 10)
        }

        val totalCashAfter = character.stats.money + severance
        val monthlyBurn = estimateMonthlyBurn(character).coerceAtLeast(1)
        val runwayMonths = ((totalCashAfter + (annualUiBenefit * benefitYears / 2)) / monthlyBurn).coerceIn(0, 60)

        val exitLabel = reasonNote ?: when (type) {
            SeparationType.LAYOFF -> "Laid off (restructuring)"
            SeparationType.COMPANY_CLOSURE -> "Employer ceased operations"
            SeparationType.CONTRACT_END -> "Fixed-term contract completed"
            SeparationType.RESIGNATION -> "Voluntary resignation"
            SeparationType.FIRED_FOR_CAUSE -> "Terminated for cause"
            SeparationType.RETIREMENT -> "Retired"
        }

        val closedCv = character.career.cvTimeline.map {
            if (it.endYear == null) it.copy(endYear = currentYear, separationReason = exitLabel) else it
        }
        val nextBoomerangs = if (type in setOf(SeparationType.LAYOFF, SeparationType.CONTRACT_END, SeparationType.RESIGNATION) && employerId != null) {
            (character.career.boomerangEmployerIds + employerId).distinct()
        } else character.career.boomerangEmployerIds
        val nextBurned = if (type == SeparationType.FIRED_FOR_CAUSE && employerId != null) {
            (character.career.burnedBridgeEmployerIds + employerId).distinct()
        } else character.career.burnedBridgeEmployerIds

        val frozen = CompensationEngine.freezeUnvestedEquityOnSeparation(character, employerId)
        val unempState = if (type == SeparationType.RETIREMENT) {
            UnemploymentState()
        } else {
            UnemploymentState(
                isActive = true,
                lastSeparationType = type,
                lastEmployerId = employerId,
                lastEmployerName = employerName,
                lastRoleTitle = job.title,
                lastRoleLevel = job.level,
                lastPathId = character.career.pathId,
                lastRoleXp = character.career.roleXp,
                severancePaidScaled = severance,
                annualUnemploymentBenefitScaled = annualUiBenefit,
                benefitsYearsRemaining = benefitYears,
                benefitsContinuationMonths = benefitsMonths,
                savingsRunwayMonths = runwayMonths,
                stigmaLevel = stigma
            )
        }

        val msg = if (severance > 0) {
            "$exitLabel from $employerName; received ${formatMoney(severance, character.countryCode)} severance."
        } else {
            "$exitLabel from $employerName."
        }

        val cleaned = JobModeEngine.clearModeOnSeparation(frozen).copy(
            career = frozen.career.copy(
                currentJob = null,
                yearsAtCurrentJob = 0,
                jobHistory = character.career.jobHistory + job.title,
                isDeployed = false,
                pendingDeployment = false,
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
                industryId = null,
                pathId = null,
                roleId = null,
                branchId = null,
                roleXp = 0,
                performance = 50f,
                stress = 22f,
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
                ),
                referenceStrength = (character.career.referenceStrength + refDelta).coerceIn(0, 100),
                boomerangEmployerIds = nextBoomerangs,
                burnedBridgeEmployerIds = nextBurned,
                cvTimeline = closedCv,
                unemploymentState = unempState,
                lastSeveranceReceivedThisYear = severance
            ),
            stats = character.stats.copy(
                money = totalCashAfter,
                happiness = clampStat(character.stats.happiness + hapDelta)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return cleaned
    }

    /** Advances one unemployed adult year: pays statutory UI benefits, tracks gap pressure & runway. */
    fun tickUnemployedYear(character: Character): Character {
        if (character.career.currentJob != null || character.career.isRetired || !character.alive) return character
        val unemp = character.career.unemploymentState
        if (!unemp.isActive && unemp.benefitsYearsRemaining <= 0 && character.career.lastUnemploymentBenefitReceivedThisYear == 0) {
            return character
        }
        val uiPayout = if (unemp.isActive && unemp.benefitsYearsRemaining > 0) {
            unemp.annualUnemploymentBenefitScaled
        } else 0
        val nextBenefitYears = if (unemp.benefitsYearsRemaining > 0) unemp.benefitsYearsRemaining - 1 else 0

        val monthlyBurn = estimateMonthlyBurn(character).coerceAtLeast(1)
        val cashAfter = character.stats.money + uiPayout
        val nextRunway = (cashAfter / monthlyBurn).coerceIn(0, 60)
        val gapYears = character.career.unemploymentGapYears + if (unemp.isActive) 1 else 0

        // Multi-year unemployment gently presses mood & family strain when runway tightens
        val strainHit = if (unemp.isActive && gapYears >= 2 && nextRunway < 6) -3 else 0
        val nextFamily = if (strainHit < 0) {
            character.family.map {
                if (it.alive && it.relation == RelationType.SPOUSE) {
                    it.copy(relationshipLevel = (it.relationshipLevel - 2).coerceAtLeast(10))
                } else it
            }
        } else character.family

        val logLine = when {
            uiPayout > 0 -> "Received ${formatMoney(uiPayout, character.countryCode)} in statutory unemployment support."
            unemp.isActive && nextRunway < 4 -> "Tight savings runway ($nextRunway mo left) — bridge gigs or retraining can stabilize income."
            else -> null
        }

        val updated = character.copy(
            family = nextFamily,
            career = character.career.copy(
                unemploymentGapYears = gapYears,
                lastUnemploymentBenefitReceivedThisYear = uiPayout,
                unemploymentState = unemp.copy(
                    benefitsYearsRemaining = nextBenefitYears,
                    savingsRunwayMonths = nextRunway
                )
            ),
            stats = character.stats.copy(
                money = cashAfter,
                happiness = clampStat(character.stats.happiness + strainHit)
            )
        )
        return if (logLine != null) {
            updated.copy(eventLog = EventLogCap.prepend(updated.eventLog, logLine))
        } else updated
    }

    /** Evaluates realistic recession layoff probability for employed roles in weak companies/downturns. */
    fun maybeTriggerRecessionLayoff(
        character: Character,
        rng: GameRandom
    ): Pair<Character, Boolean> {
        if (character.career.currentJob == null || character.career.isRetired) return character to false
        val emp = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val climate = character.economicState.climate
        if (climate != EconomicClimate.RECESSION && (emp?.financialHealth ?: 65) > 25) return character to false

        val profile = CountryCatalog.workProfileFor(character.countryCode)
        val unionShield = when (profile.unionStrength) {
            UnionStrength.STRONG -> 0.55f
            UnionStrength.MODERATE -> 0.80f
            UnionStrength.LOW -> 1.0f
        }
        val perfShield = if (character.career.performance >= 75f) 0.50f else 1.0f
        val odds = ((if (climate == EconomicClimate.RECESSION) 0.14f else 0.06f) * unionShield * perfShield).coerceIn(0.02f, 0.25f)
        if (rng.nextFloat() < odds) {
            return separateFromJob(character, SeparationType.LAYOFF, rng = rng) to true
        }
        return character to false
    }

    fun selectGapExplanation(
        character: Character,
        reason: GapExplanationReason
    ): Pair<Character, String> {
        val unemp = character.career.unemploymentState
        val halvedStigma = (unemp.stigmaLevel / 2).coerceAtLeast(0)
        val next = character.copy(
            career = character.career.copy(
                unemploymentState = unemp.copy(
                    gapExplanationReason = reason,
                    stigmaLevel = halvedStigma
                )
            )
        )
        val label = reason.name.lowercase().replace('_', ' ')
        return next to "Prepared interview gap framing ($label); screening stigma eased."
    }

    /** Executes comeback actions guaranteeing zero career dead-ends after job loss. */
    fun performComebackAction(
        character: Character,
        action: ComebackActionType,
        careerEngine: com.maisha.game.domain.CareerEngine? = null,
        businessEngine: BusinessEngine = BusinessEngine(com.maisha.game.domain.FinanceEngine()),
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Pair<Character, String> {
        val unemp = character.career.unemploymentState
        val profile = CountryCatalog.workProfileFor(character.countryCode)

        return when (action) {
            ComebackActionType.RETRAIN_SUBSIDIZED -> {
                if (unemp.retrainedThisGap) return character to "Already completed retraining grant in this gap."
                val subsidyDiscount = when (profile.unemploymentSupportLevel) {
                    UnemploymentSupportLevel.GENEROUS -> 0.15f
                    UnemploymentSupportLevel.LIMITED -> 0.45f
                    UnemploymentSupportLevel.NONE -> 0.75f
                }
                val courseCost = EconomyScaler.scaleAmount((60_000 * subsidyDiscount).roundToInt(), character.countryCode)
                if (character.stats.money < courseCost) {
                    return character to "Need ${formatMoney(courseCost, character.countryCode)} co-pay for retraining."
                }
                val comps = character.career.competencies.toMutableMap()
                comps[CompetencyType.ANALYTICAL] = ((comps[CompetencyType.ANALYTICAL] ?: 35) + 8).coerceAtMost(100)
                comps[CompetencyType.TECHNICAL] = ((comps[CompetencyType.TECHNICAL] ?: 35) + 8).coerceAtMost(100)
                val log = "Completed subsidized reskilling course (+8 Technical/Analytical, halved gap stigma)."
                val updated = character.copy(
                    career = character.career.copy(
                        competencies = comps,
                        unemploymentState = unemp.copy(
                            stigmaLevel = (unemp.stigmaLevel / 2),
                            retrainedThisGap = true
                        )
                    ),
                    stats = character.stats.copy(
                        money = character.stats.money - courseCost,
                        smarts = clampStat(character.stats.smarts + 2),
                        happiness = clampStat(character.stats.happiness + 4)
                    ),
                    eventLog = EventLogCap.prepend(character.eventLog, log)
                )
                updated to log
            }

            ComebackActionType.BRIDGE_GIG -> {
                val (afterGig, msg) = CountryWorkEngine.workInformalRole(character, roleTitle = "Contract Bridge Gig", rng = rng)
                afterGig.copy(
                    career = afterGig.career.copy(
                        unemploymentState = unemp.copy(
                            savingsRunwayMonths = ((afterGig.stats.money) / estimateMonthlyBurn(afterGig).coerceAtLeast(1)).coerceIn(0, 60)
                        )
                    )
                ) to msg
            }

            ComebackActionType.RETURNSHIP -> {
                val candidateJob = JobPool.getJobsForCountry(character.countryCode).firstOrNull { !it.isMilitary }
                    ?: JobPool.findById("project_manager")
                    ?: return character to "No returnship openings found."
                val returnLevel = (unemp.lastRoleLevel - 1).coerceIn(1, 5)
                val baseSalary = EconomyScaler.scaleAmount((candidateJob.baseSalary * (1.0 + (returnLevel - 1) * 0.22)).roundToInt(), character.countryCode)
                val reenteredJob = candidateJob.copy(level = returnLevel, title = "${candidateJob.title} (Returnship)", baseSalary = baseSalary)
                val employer = EmployerEngine.generateEmployer(character.countryCode, "general_operations", rng = rng)
                val updated = clearUnemploymentAndResumeCareer(character, reenteredJob, employer.id, employer.name, transferXp = unemp.lastRoleXp / 2, rng = rng, catalog = catalog)
                updated to "Entered structured Returnship at ${employer.name} (${formatMoney(baseSalary, character.countryCode)}/yr)!"
            }

            ComebackActionType.BOOMERANG_OFFER -> {
                val pastId = character.career.boomerangEmployerIds.firstOrNull { it !in character.career.burnedBridgeEmployerIds }
                    ?: return character to "No eligible boomerang former employers available."
                val pastEmp = character.career.employersById[pastId]
                val candidateJob = JobPool.getJobsForCountry(character.countryCode).firstOrNull { !it.isMilitary }
                    ?: JobPool.findById("project_manager")!!
                val level = unemp.lastRoleLevel.coerceIn(1, 7)
                val salary = EconomyScaler.scaleAmount((candidateJob.baseSalary * (1.0 + (level - 1) * 0.25)).roundToInt(), character.countryCode)
                val rejoinedJob = candidateJob.copy(level = level, title = unemp.lastRoleTitle ?: candidateJob.title, baseSalary = salary)
                val empName = pastEmp?.name ?: (unemp.lastEmployerName ?: "Former Employer")
                val updated = clearUnemploymentAndResumeCareer(character, rejoinedJob, pastId, empName, transferXp = (unemp.lastRoleXp * 0.7f).roundToInt(), rng = rng, catalog = catalog)
                updated to "Accepted Boomerang Offer back at $empName (${formatMoney(salary, character.countryCode)}/yr)!"
            }

            ComebackActionType.PIVOT_NEW_PATH -> {
                val targetPath = catalog.allPaths().firstOrNull { it.id != unemp.lastPathId }
                    ?: catalog.allPaths().first()
                val transferXp = unemp.lastRoleXp / 2 // Prompt 56: partial transferable XP
                val role = targetPath.roles.firstOrNull { it.level == 2 && transferXp >= 40 } ?: targetPath.roles.first()
                val salary = catalog.resolveRoleSalary(targetPath, role, character.countryCode)
                val pivotJob = com.maisha.game.data.model.Job(
                    id = role.id,
                    title = role.defaultTitle,
                    minEducation = role.requiredEducation,
                    baseSalary = salary,
                    level = role.level,
                    performanceScore = 58
                )
                val employer = EmployerEngine.generateEmployer(character.countryCode, targetPath.industryId, rng = rng)
                val updated = clearUnemploymentAndResumeCareer(character, pivotJob, employer.id, employer.name, transferXp = transferXp, pathId = targetPath.id, industryId = targetPath.industryId, branchId = role.branchId, roleId = role.id, rng = rng, catalog = catalog)
                updated to "Pivoted to ${targetPath.defaultTitle} carrying $transferXp transferable XP!"
            }

            ComebackActionType.LAUNCH_BUSINESS_FROM_SEVERANCE -> {
                val minCapital = businessEngine.minInvestment(character)
                val capital = unemp.severancePaidScaled.coerceAtLeast(minCapital).coerceAtMost(character.stats.money)
                val name = "${character.name.substringBefore(' ')} Ventures"
                return when (val result = businessEngine.startBusiness(character, name, BusinessIndustry.TECH, capital)) {
                    is BusinessResult.Success -> {
                        val updated = result.character.copy(
                            career = result.character.career.copy(
                                unemploymentState = UnemploymentState()
                            )
                        )
                        updated to "Launched $name using severance capital (${formatMoney(capital, character.countryCode)})!"
                    }
                    is BusinessResult.Failed -> {
                        character to "Unable to start venture (${result.reason.name.lowercase().replace('_', ' ')})."
                    }
                }
            }

            ComebackActionType.FILE_WRONGFUL_DISMISSAL,
            ComebackActionType.FILE_WHISTLEBLOWER_CLAIM -> {
                val isWhistleblower = action == ComebackActionType.FILE_WHISTLEBLOWER_CLAIM
                if ((isWhistleblower && unemp.whistleblowerClaimFiled) || (!isWhistleblower && unemp.wrongfulDismissalClaimFiled)) {
                    return character to "Claim already adjudicated."
                }
                val legalFee = EconomyScaler.scaleAmount(35_000, character.countryCode)
                if (character.stats.money < legalFee) return character to "Need ${formatMoney(legalFee, character.countryCode)} legal filing retainer."
                val unionEdge = when (profile.unionStrength) {
                    UnionStrength.STRONG -> 0.22f
                    UnionStrength.MODERATE -> 0.12f
                    UnionStrength.LOW -> 0.0f
                }
                val ruleEdge = if (profile.noticeWeeks >= 6) 0.10f else 0.0f
                val repEdge = (character.career.reputation / 400f)
                val winOdds = (0.38f + unionEdge + ruleEdge + repEdge).coerceIn(0.30f, 0.85f)
                val won = rng.nextFloat() < winOdds
                val settlement = if (won) EconomyScaler.scaleAmount(280_000, character.countryCode) else 0
                val claimLabel = if (isWhistleblower) "Whistleblower retaliation claim" else "Wrongful dismissal claim"
                val msg = if (won) {
                    "Won $claimLabel (+${formatMoney(settlement, character.countryCode)} settlement; stigma cleared)."
                } else {
                    "$claimLabel dismissed (-${formatMoney(legalFee, character.countryCode)} fees)."
                }
                val updated = character.copy(
                    career = character.career.copy(
                        referenceStrength = if (won) (character.career.referenceStrength + 20).coerceIn(0, 100) else character.career.referenceStrength,
                        unemploymentState = unemp.copy(
                            stigmaLevel = if (won) 0 else unemp.stigmaLevel,
                            wrongfulDismissalClaimFiled = if (!isWhistleblower) true else unemp.wrongfulDismissalClaimFiled,
                            whistleblowerClaimFiled = if (isWhistleblower) true else unemp.whistleblowerClaimFiled
                        )
                    ),
                    stats = character.stats.copy(
                        money = (character.stats.money - legalFee + settlement).coerceAtLeast(0),
                        happiness = clampStat(character.stats.happiness + if (won) 9 else -5)
                    ),
                    eventLog = EventLogCap.prepend(character.eventLog, msg)
                )
                updated to msg
            }
        }
    }

    private fun clearUnemploymentAndResumeCareer(
        character: Character,
        newJob: com.maisha.game.data.model.Job,
        employerId: String,
        employerName: String,
        transferXp: Int,
        pathId: String? = character.career.unemploymentState.lastPathId,
        industryId: String? = null,
        branchId: String? = null,
        roleId: String? = null,
        rng: GameRandom,
        catalog: CareerGraphCatalog
    ): Character {
        val employer = character.career.employersById[employerId]
            ?: EmployerEngine.generateEmployer(character.countryCode, industryId ?: "general_operations", rng = rng).copy(id = employerId, name = employerName)
        val currentYear = character.birthYear + character.age
        val cvEntry = CareerHistoryEntry(
            employerId = employer.id,
            employerName = employer.name,
            jobTitle = newJob.title,
            industryId = industryId,
            roleLevel = newJob.level,
            startYear = currentYear,
            endYear = null,
            separationReason = "Active"
        )
        val baseChar = character.copy(
            career = character.career.copy(
                currentJob = newJob,
                yearsAtCurrentJob = 0,
                currentJobStartYear = currentYear,
                companyName = employer.name,
                currentEmployerId = employer.id,
                employersById = character.career.employersById + (employer.id to employer),
                industryId = industryId,
                pathId = pathId,
                branchId = branchId,
                roleId = roleId,
                roleXp = transferXp,
                performance = 58f,
                stress = 22f,
                workplaceRoster = WorkplaceV2Engine.generateTeamRoster(character.countryCode, newJob.level, employer.id, rng),
                cvTimeline = character.career.cvTimeline + cvEntry,
                unemploymentGapYears = 0,
                unemploymentState = UnemploymentState()
            ),
            stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 8)),
            eventLog = EventLogCap.prepend(character.eventLog, "Resumed career as ${newJob.title} at ${employer.name}.")
        )
        return JobModeEngine.syncModeOnHireOrPromotion(
            character = WorkYearEngine.ensureAnnualGoalsInitialized(baseChar, catalog),
            rng = rng,
            catalog = catalog
        )
    }

    private fun estimateMonthlyBurn(character: Character): Int =
        EconomyScaler.scaleAmount(22_000, character.countryCode)
}
