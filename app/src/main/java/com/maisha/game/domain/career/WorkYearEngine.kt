package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.PerformanceReview
import com.maisha.game.data.model.ProjectStatus
import com.maisha.game.data.model.StretchProject
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkGoal
import com.maisha.game.data.model.WorkGoalMetric
import com.maisha.game.data.model.YearPlan
import com.maisha.game.data.model.YearPlanPrediction
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine owning Prompt 48:
 * - 10-point [YearPlan] allocation with live predictions & Auto preset parity
 * - 2–3 role-specific annual goals
 * - 1–3 year optional [StretchProject]s shareable with coworkers
 * - Annual [PerformanceReview] with narrative lines, supervisor calibration twist & appeals
 * - Bidirectional links to PIP, burnout, and credit-stealing flows
 */
object WorkYearEngine {

    /** Live prediction shown in the Year Plan sheet as effort sliders move. */
    fun predictYearPlan(
        character: Character,
        plan: YearPlan,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): YearPlanPrediction {
        val clamped = plan.clampedWithinBudget()
        val role = character.career.roleId?.let(catalog::roleById)
        val fit = CompetencyEngine.computeRoleFit(character, role).fitScore
        val fitBias = ((fit - 55) / 14f).roundToInt()

        val expectedPerf = ((clamped.coreDuties - 3) * 2 + clamped.stretchProjects * 2 + fitBias)
            .coerceIn(-8, 16)
        val expectedXp = (clamped.learning * 14 + clamped.stretchProjects * 6 + clamped.coreDuties * 2)
            .coerceAtLeast(4)

        val employer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val workLifeMod = EmployerEngine.burnoutMultiplier(employer)
        val rawBurnout = character.career.stress +
            ((clamped.coreDuties * 3 + clamped.stretchProjects * 7) * workLifeMod) -
            (clamped.wellbeing * 6f) - 10f
        val burnoutRisk = rawBurnout.roundToInt().coerceIn(2, 98)

        val relDelta = (clamped.networking * 2 - (clamped.stretchProjects - 1).coerceAtLeast(0) * 2 -
            if (clamped.wellbeing == 0) 2 else 0).coerceIn(-8, 10)

        return YearPlanPrediction(
            expectedPerfDelta = expectedPerf,
            expectedCompetencyXp = expectedXp,
            burnoutRiskPct = burnoutRisk,
            relationshipDelta = relDelta
        )
    }

    /** Updates custom slider weights (enforcing budget <= 10) and syncs [WorkEffort]. */
    fun setYearPlan(character: Character, plan: YearPlan): Character {
        if (character.career.currentJob == null || character.career.isRetired) return character
        val normalized = plan.clampedWithinBudget()
        val mappedEffort = normalized.effectiveWorkEffort()
        return character.copy(
            career = character.career.copy(
                yearPlan = normalized,
                yearPlanCustomizedThisYear = true,
                plannedWorkEffort = mappedEffort
            )
        )
    }

    /** Applies the one-tap Auto Plan matching the legacy COAST / NORMAL / GRIND presets. */
    fun applyAutoPreset(character: Character, effort: WorkEffort): Character {
        if (character.career.currentJob == null || character.career.isRetired) return character
        val preset = YearPlan.forEffort(effort)
        return character.copy(
            career = character.career.copy(
                yearPlan = preset,
                yearPlanCustomizedThisYear = false,
                plannedWorkEffort = effort
            )
        )
    }

    /** Generates 2–3 industry/role-specific annual goals whenever a working year lacks goals. */
    fun ensureAnnualGoalsInitialized(
        character: Character,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val job = character.career.currentJob ?: return character
        if (character.career.annualGoals.isNotEmpty()) return character
        val goals = generateGoalsForJob(character, job.level, catalog)
        return character.copy(career = character.career.copy(annualGoals = goals))
    }

    fun generateGoalsForJob(
        character: Character,
        roleLevel: Int,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): List<WorkGoal> {
        val job = character.career.currentJob
        val ind = character.career.industryId
            ?: job?.let { j -> catalog.resolveLegacyPosition(j, character.countryCode)?.let { it.industry?.id ?: it.path.industryId } }
            ?: "technology"
        val yearTag = "${character.birthYear + character.age}_${job?.id ?: "role"}"
        val goals = when (ind) {
            "healthcare" -> listOf(
                WorkGoal("g1_$yearTag", WorkGoalMetric.PATIENTS_SEEN, "Patient Care Volume", "${60 + roleLevel * 25} cases"),
                WorkGoal("g2_$yearTag", WorkGoalMetric.SAFETY_RECORD, "Clinical Safety Protocol", ">=98% compliance"),
                WorkGoal("g3_$yearTag", WorkGoalMetric.DEADLINES_MET, "Chart & Handover SLA", "Zero overdue charts")
            )
            "education_research" -> listOf(
                WorkGoal("g1_$yearTag", WorkGoalMetric.PASS_RATE, "Cohort Pass Rate", "${72 + roleLevel * 3}% target"),
                WorkGoal("g2_$yearTag", WorkGoalMetric.PROJECTS_SHIPPED, "Research / Syllabus Output", "2 modules published"),
                WorkGoal("g3_$yearTag", WorkGoalMetric.DEADLINES_MET, "Grading & Grant Deadlines", "On-time delivery")
            )
            "finance", "retail_commerce" -> listOf(
                WorkGoal("g1_$yearTag", WorkGoalMetric.SALES_QUOTA, "Revenue / Client Quota", "100% portfolio target"),
                WorkGoal("g2_$yearTag", WorkGoalMetric.DEADLINES_MET, "Closing & Audit Cycles", "On-schedule signoff"),
                WorkGoal("g3_$yearTag", WorkGoalMetric.PROJECTS_SHIPPED, "Account Expansion", "${2 + roleLevel} wins")
            )
            "engineering_construction", "trades_utilities", "transport_aviation" -> listOf(
                WorkGoal("g1_$yearTag", WorkGoalMetric.SAFETY_RECORD, "Site & Fleet Safety Record", "Zero lost-time incidents"),
                WorkGoal("g2_$yearTag", WorkGoalMetric.PROJECTS_SHIPPED, "Build / Route Deliverables", "100% milestone signoff"),
                WorkGoal("g3_$yearTag", WorkGoalMetric.DEADLINES_MET, "Handover Deadlines", "Within schedule buffer")
            )
            else -> listOf(
                WorkGoal("g1_$yearTag", WorkGoalMetric.PROJECTS_SHIPPED, "Core Initiatives Shipped", "${2 + (roleLevel / 3)} releases"),
                WorkGoal("g2_$yearTag", WorkGoalMetric.DEADLINES_MET, "Delivery Deadlines Met", "95% sprint reliability"),
                WorkGoal("g3_$yearTag", WorkGoalMetric.SALES_QUOTA, "Stakeholder Impact", "Measurable adoption")
            )
        }
        return if (roleLevel <= 2) goals.take(2) else goals
    }

    /** Returns 3 optional 1–3 year stretch project templates scaled to the player's country. */
    fun availableStretchProjects(character: Character): List<StretchProject> {
        val ind = character.career.industryId ?: "technology"
        val (t1, t2, t3) = when (ind) {
            "healthcare" -> Triple("Triage Intake Redesign", "Regional Clinic Automation", "Hospital Quality Accreditation")
            "finance" -> Triple("Risk Ledger Cleanup", "Automated Reconciliation Rollout", "Cross-Border Treasury Launch")
            "engineering_construction", "trades_utilities" -> Triple("Substation Reliability Audit", "Grid Telemetry Upgrade", "Flagship Corridor Delivery")
            "education_research" -> Triple("Remedial Lab Curriculum", "Multi-Department Grant Proposal", "Accreditation Reform")
            else -> Triple("Workflow Bottleneck Sprint", "Cross-Team Architecture Shift", "Flagship Platform Transformation")
        }
        val seedTag = "${character.birthYear + character.age}"
        return listOf(
            StretchProject(
                id = "proj_1y_$seedTag",
                title = t1,
                durationYears = 1,
                riskPct = 18,
                visibilityReward = 8,
                competencyReward = 5,
                bonusCashKenya = 28_000
            ),
            StretchProject(
                id = "proj_2y_$seedTag",
                title = t2,
                durationYears = 2,
                riskPct = 28,
                visibilityReward = 14,
                competencyReward = 9,
                bonusCashKenya = 55_000
            ),
            StretchProject(
                id = "proj_3y_$seedTag",
                title = t3,
                durationYears = 3,
                riskPct = 38,
                visibilityReward = 22,
                competencyReward = 14,
                bonusCashKenya = 95_000
            )
        )
    }

    fun startStretchProject(character: Character, template: StretchProject): Character {
        if (character.career.currentJob == null || character.career.isRetired) return character
        val activeCount = character.career.activeStretchProjects.count { it.status == ProjectStatus.ACTIVE }
        if (activeCount >= 2 || character.career.activeStretchProjects.any { it.id == template.id && it.status == ProjectStatus.ACTIVE }) {
            return character
        }
        return character.copy(
            career = character.career.copy(
                activeStretchProjects = character.career.activeStretchProjects + template.copy(status = ProjectStatus.ACTIVE)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Launched stretch project: ${template.title} (${template.durationYears}-year scope)."
            )
        )
    }

    fun shareStretchProject(character: Character, projectId: String, coworkerId: String): Character {
        val projects = character.career.activeStretchProjects
        val idx = projects.indexOfFirst { it.id == projectId && it.status == ProjectStatus.ACTIVE }
        val coworker = character.career.workplaceRoster.firstOrNull { it.id == coworkerId }
        if (idx == -1 || coworker == null) return character
        val project = projects[idx]
        if (coworkerId in project.sharedWithPersonIds) return character

        val riskyCredit = coworker.relationshipLevel < 25 ||
            coworker.isRival ||
            coworker.strictness >= 70

        val updatedProject = project.copy(
            sharedWithPersonIds = project.sharedWithPersonIds + coworkerId,
            riskPct = (project.riskPct - 8).coerceAtLeast(5),
            creditAtRisk = project.creditAtRisk || riskyCredit
        )
        val updatedProjects = projects.toMutableList().apply { set(idx, updatedProject) }
        val updatedRoster = character.career.workplaceRoster.map {
            if (it.id == coworkerId) it.copy(relationshipLevel = (it.relationshipLevel + 6).coerceIn(-100, 100))
            else it
        }
        return character.copy(
            career = character.career.copy(
                activeStretchProjects = updatedProjects,
                workplaceRoster = updatedRoster
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Shared ${project.title} with ${coworker.name}."
            )
        )
    }

    /** Custom plan delta over the legacy Auto preset delta; strictly 0 when using an Auto preset. */
    fun customPlanPerformanceModifier(character: Character, effort: WorkEffort): Int {
        if (!character.career.yearPlanCustomizedThisYear) return 0
        val plan = character.career.yearPlan
        val baseline = YearPlan.forEffort(effort)
        return ((plan.coreDuties - baseline.coreDuties) * 2 +
            (plan.stretchProjects - baseline.stretchProjects) * 2).coerceIn(-6, 7)
    }

    /** Custom plan stress shift over legacy Auto preset; strictly 0f when using an Auto preset. */
    fun customPlanStressModifier(character: Character, effort: WorkEffort): Float {
        if (!character.career.yearPlanCustomizedThisYear) return 0f
        val plan = character.career.yearPlan
        val baseline = YearPlan.forEffort(effort)
        val extraLoad = (plan.stretchProjects - baseline.stretchProjects) * 3.5f +
            (plan.coreDuties - baseline.coreDuties) * 1.5f
        val relief = (plan.wellbeing - baseline.wellbeing) * 2.5f
        return (extraLoad - relief).coerceIn(-10f, 12f)
    }

    /**
     * Resolves goals, stretch projects, competency/network side effects from the [YearPlan],
     * supervisor calibration, rating (`Exceeds` / `Meets` / `Needs Improvement` / `Unacceptable`),
     * PIP linkage, and builds the human-readable [PerformanceReview].
     *
     * Note: annual base-salary paycheque was already paid inside `CareerEngine.workYear` BEFORE
     * this call, preserving exact base-paycheck compatibility with legacy tests while updating
     * next year's salary on review raise and paying stretch/review bonuses when earned.
     */
    fun finalizeWorkYearAndReview(
        character: Character,
        effort: WorkEffort,
        burnoutOccurred: Boolean,
        rng: GameRandom,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val job = character.career.currentJob ?: return character
        val withGoals = ensureAnnualGoalsInitialized(character, catalog)
        val effectivePlan = if (withGoals.career.yearPlanCustomizedThisYear) {
            withGoals.career.yearPlan
        } else {
            YearPlan.forEffort(effort)
        }

        val role = withGoals.career.roleId?.let(catalog::roleById)
        val fit = CompetencyEngine.computeRoleFit(withGoals, role).fitScore
        val employer = withGoals.career.currentEmployerId?.let { withGoals.career.employersById[it] }

        // 1. Update Goals
        val progressedGoals = withGoals.career.annualGoals.mapIndexed { idx, goal ->
            val luck = rng.nextInt(-8, 12)
            val effortDrive = effectivePlan.coreDuties * 10 + effectivePlan.stretchProjects * 6
            val fitDrive = ((fit - 50) * 0.45f).roundToInt()
            val perfDrive = ((withGoals.career.performance - 50f) * 0.5f).roundToInt()
            val rawPct = (35 + effortDrive + fitDrive + perfDrive + luck - (idx * 3)).coerceIn(18, 120)
            goal.copy(progressPct = rawPct, completed = rawPct >= 80)
        }
        val avgGoalPct = progressedGoals.map { it.progressPct }.average().roundToInt().coerceIn(0, 120)

        // 2. Advance Stretch Projects
        var stretchScoreBoost = 0
        var stretchBonusCash = 0
        var stretchVisibility = 0
        var creditStealNote: String? = null
        val updatedCompScores = withGoals.career.competencies.toMutableMap()

        val updatedProjects = withGoals.career.activeStretchProjects.map { proj ->
            if (proj.status != ProjectStatus.ACTIVE) {
                proj
            } else {
                val nextYears = proj.yearsCompleted + 1
                if (nextYears >= proj.durationYears) {
                    val mitigations = (effectivePlan.stretchProjects * 6) + ((fit - 50) / 3)
                    val successOdds = (100 - proj.riskPct + mitigations).coerceIn(25, 96)
                    val succeeded = rng.nextInt(100) < successOdds
                    if (succeeded) {
                        val stolen = proj.creditAtRisk && rng.nextFloat() < 0.35f
                        if (stolen) {
                            creditStealNote = "A coworker took spotlight credit on ${proj.title}; visibility was split."
                            stretchVisibility += proj.visibilityReward / 2
                        } else {
                            stretchVisibility += proj.visibilityReward
                        }
                        stretchScoreBoost += 10
                        stretchBonusCash += EconomyScaler.scaleAmount(proj.bonusCashKenya, withGoals.countryCode)
                        val compKey = role?.requiredCompetencies?.keys?.firstOrNull()
                            ?.let { runCatching { com.maisha.game.data.model.CompetencyType.valueOf(it.uppercase()) }.getOrNull() }
                            ?: com.maisha.game.data.model.CompetencyType.LEADERSHIP
                        updatedCompScores[compKey] = ((updatedCompScores[compKey] ?: 35) + proj.competencyReward / 2).coerceAtMost(100)
                        proj.copy(yearsCompleted = nextYears, status = ProjectStatus.COMPLETED)
                    } else {
                        stretchScoreBoost -= 6
                        proj.copy(yearsCompleted = nextYears, status = ProjectStatus.FAILED)
                    }
                } else {
                    stretchScoreBoost += (effectivePlan.stretchProjects * 2)
                    proj.copy(yearsCompleted = nextYears)
                }
            }
        }

        // 3. Apply customized YearPlan Learning + Networking benefits (keeps Auto untouched within tolerance)
        var extraPathXp = 0
        var bossDelta = stretchVisibility / 2
        if (withGoals.career.yearPlanCustomizedThisYear) {
            extraPathXp += (effectivePlan.learning - 1).coerceAtLeast(0) * 14
            if (effectivePlan.learning >= 3) {
                val primaryComp = role?.requiredCompetencies?.keys?.firstOrNull()
                    ?.let { runCatching { com.maisha.game.data.model.CompetencyType.valueOf(it.uppercase()) }.getOrNull() }
                    ?: com.maisha.game.data.model.CompetencyType.TECHNICAL
                updatedCompScores[primaryComp] = ((updatedCompScores[primaryComp] ?: 35) + 1).coerceAtMost(100)
            }
            bossDelta += when {
                effectivePlan.networking >= 3 -> 4
                effectivePlan.networking == 0 -> -2
                else -> 0
            }
        }

        // 4. Performance Review & Calibration Twist
        val boss = withGoals.career.workplaceRoster.firstOrNull { it.isSupervisor }
        val strictness = boss?.strictness ?: 52
        val bossCompetence = boss?.competence ?: 60

        val rawReviewScore = (
            withGoals.career.performance * 0.48f +
                avgGoalPct * 0.34f +
                fit * 0.12f +
                stretchScoreBoost -
                (if (burnoutOccurred) 9f else 0f) +
                ((effectivePlan.coreDuties - 3) * 2f)
            ).roundToInt().coerceIn(10, 100)

        // Calibration twist: strict/incompetent supervisor with weak rapport can shave score unfairly
        val unfairTrigger = (strictness >= 72 || bossCompetence <= 45) &&
            (boss?.relationshipLevel ?: withGoals.career.bossRelationship) < 25 &&
            rawReviewScore >= 52 &&
            rng.nextFloat() < 0.24f

        val finalScore = if (unfairTrigger) (rawReviewScore - rng.nextInt(12, 18)).coerceAtLeast(25) else rawReviewScore
        val rating = when {
            finalScore >= 82 -> PerformanceRating.EXCEEDS
            finalScore >= 56 -> PerformanceRating.MEETS
            finalScore >= 38 -> PerformanceRating.NEEDS_IMPROVEMENT
            else -> PerformanceRating.UNACCEPTABLE
        }

        val raisesFrozen = withGoals.career.annualRaiseFreezeYears > 0 || employer?.hiringFrozen == true
        val raisePct = when {
            raisesFrozen -> 0
            rating == PerformanceRating.EXCEEDS -> 6
            rating == PerformanceRating.MEETS -> 2
            else -> 0
        }

        // Only award additional Exceeds cash bonus if custom planned or Exceeds >= 82 so default baseline MEETS keeps exact pay parity
        val reviewBonus = when {
            rating == PerformanceRating.EXCEEDS -> ((job.baseSalary * 0.06f).roundToInt()).coerceAtLeast(
                EconomyScaler.scaleAmount(15_000, withGoals.countryCode)
            )
            else -> 0
        }
        val totalBonus = stretchBonusCash + reviewBonus

        val pipTriggered = (rating == PerformanceRating.UNACCEPTABLE ||
            (rating == PerformanceRating.NEEDS_IMPROVEMENT && finalScore <= 46)) &&
            !withGoals.career.onPip

        val narrative = buildList {
            val metGoals = progressedGoals.count { it.completed }
            add("Goals: Completed $metGoals of ${progressedGoals.size} role targets ($avgGoalPct% avg attainment).")
            add("Execution & Fit: Role performance ${withGoals.career.performance.roundToInt()}/100 with $fit% competency fit.")
            if (stretchBonusCash > 0) {
                add("Stretch Project: Shipped milestone earning ${formatMoney(stretchBonusCash, withGoals.countryCode)} bonus.")
            }
            if (burnoutOccurred) {
                add("Burnout Drag: High sustained stress hurt consistency during peak weeks.")
            }
            if (creditStealNote != null) {
                add("Credit Friction: $creditStealNote")
            }
            if (unfairTrigger) {
                add("Calibration Note: ${boss?.name ?: "Your supervisor"} applied an unexpectedly harsh calibration cut (appealable).")
            } else if (raisesFrozen) {
                add("Compensation: Employer pay freeze paused base salary increases this cycle.")
            }
        }

        val reviewYear = withGoals.birthYear + withGoals.age
        val review = PerformanceReview(
            year = reviewYear,
            rating = rating,
            score = finalScore,
            narrativeLines = narrative,
            raisePct = raisePct,
            bonusCash = totalBonus,
            pipTriggered = pipTriggered,
            promotionEligible = rating == PerformanceRating.EXCEEDS,
            wasUnfairlyCalibrated = unfairTrigger,
            creditStealNote = creditStealNote,
            supervisorStrictness = strictness,
            supervisorCompetence = bossCompetence
        )

        val bumpedBaseSalary = if (raisePct > 0) {
            (job.baseSalary * (1f + raisePct / 100f)).roundToInt().coerceAtLeast(job.baseSalary + 1)
        } else {
            job.baseSalary
        }
        val repShift = when (rating) {
            PerformanceRating.EXCEEDS -> 3
            PerformanceRating.MEETS -> 1
            PerformanceRating.NEEDS_IMPROVEMENT -> -2
            PerformanceRating.UNACCEPTABLE -> -5
        }

        val activePath = withGoals.career.pathId
        val nextPathXp = if (!activePath.isNullOrBlank() && extraPathXp > 0) {
            withGoals.career.pathXp + (activePath to ((withGoals.career.pathXp[activePath] ?: 0) + extraPathXp))
        } else {
            withGoals.career.pathXp
        }

        val updatedJob = job.copy(baseSalary = bumpedBaseSalary)
        val nextGoalsForUpcomingYear = generateGoalsForJob(withGoals, job.level, catalog)

        return withGoals.copy(
            stats = withGoals.stats.copy(
                money = withGoals.stats.money + totalBonus
            ),
            career = withGoals.career.copy(
                currentJob = updatedJob,
                annualGoals = nextGoalsForUpcomingYear,
                activeStretchProjects = updatedProjects.filter { it.status == ProjectStatus.ACTIVE },
                competencies = updatedCompScores,
                pathXp = nextPathXp,
                bossRelationship = (withGoals.career.bossRelationship + bossDelta +
                    if (rating == PerformanceRating.EXCEEDS) 4 else if (rating == PerformanceRating.UNACCEPTABLE) -6 else 0
                    ).coerceIn(-100, 100),
                onPip = withGoals.career.onPip || pipTriggered,
                reputation = (withGoals.career.reputation + repShift).coerceIn(0, 100),
                lastPerformanceReview = review,
                pendingReviewSummary = review
            ),
            eventLog = EventLogCap.prepend(
                withGoals.eventLog,
                "Annual Review ($reviewYear): ${ratingLabel(rating)} ($finalScore/100)" +
                    if (raisePct > 0) " · +$raisePct% raise." else "."
            )
        )
    }

    /** Appeals a harsh / unfair calibration on the active [PerformanceReview]. */
    fun appealPerformanceReview(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val review = character.career.lastPerformanceReview ?: return character
        if (review.appealAttempted) return character

        val comm = character.career.competencies[com.maisha.game.data.model.CompetencyType.COMMUNICATION] ?: 35
        val winOdds = buildFloatOdds(
            base = if (review.wasUnfairlyCalibrated) 0.72f else 0.30f,
            commScore = comm,
            hasMentor = character.career.workplaceRoster.any { it.isMentor && it.relationshipLevel >= 50 }
        )
        val won = rng.nextFloat() < winOdds

        val updatedRating = if (won) {
            when (review.rating) {
                PerformanceRating.UNACCEPTABLE -> PerformanceRating.NEEDS_IMPROVEMENT
                PerformanceRating.NEEDS_IMPROVEMENT -> PerformanceRating.MEETS
                PerformanceRating.MEETS -> PerformanceRating.EXCEEDS
                PerformanceRating.EXCEEDS -> PerformanceRating.EXCEEDS
            }
        } else {
            review.rating
        }

        val retroRaisePct = if (won && review.raisePct == 0 && updatedRating in setOf(PerformanceRating.MEETS, PerformanceRating.EXCEEDS)) {
            if (updatedRating == PerformanceRating.EXCEEDS) 5 else 2
        } else 0
        val updatedSalary = character.career.currentJob?.let { job ->
            if (retroRaisePct > 0) (job.baseSalary * (1f + retroRaisePct / 100f)).roundToInt() else job.baseSalary
        }
        val retroBonus = if (won && updatedRating == PerformanceRating.EXCEEDS && review.bonusCash == 0) {
            EconomyScaler.scaleAmount(20_000, character.countryCode)
        } else 0

        val updatedReview = review.copy(
            rating = updatedRating,
            score = if (won) (review.score + 12).coerceAtMost(98) else review.score,
            raisePct = review.raisePct + retroRaisePct,
            bonusCash = review.bonusCash + retroBonus,
            pipTriggered = if (won && updatedRating != PerformanceRating.UNACCEPTABLE) false else review.pipTriggered,
            promotionEligible = updatedRating == PerformanceRating.EXCEEDS,
            appealAttempted = true,
            appealSucceeded = won,
            narrativeLines = review.narrativeLines + if (won) {
                "Appeal Upheld: Calibration panel restored rating to ${ratingLabel(updatedRating)}."
            } else {
                "Appeal Denied: Panel upheld original rating."
            }
        )

        return character.copy(
            stats = character.stats.copy(
                money = character.stats.money + retroBonus,
                happiness = clampStat(character.stats.happiness + if (won) 6 else -3)
            ),
            career = character.career.copy(
                currentJob = updatedSalary?.let { s -> character.career.currentJob?.copy(baseSalary = s) },
                onPip = if (won && review.pipTriggered) false else character.career.onPip,
                performance = if (won) (character.career.performance + 8f).coerceIn(0f, 100f) else character.career.performance,
                lastPerformanceReview = updatedReview,
                pendingReviewSummary = updatedReview
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                if (won) "Review calibration appeal succeeded (${ratingLabel(updatedRating)})." else "Review calibration appeal was denied."
            )
        )
    }

    fun dismissReviewDay(character: Character): Character =
        character.copy(career = character.career.copy(pendingReviewSummary = null))

    private fun buildFloatOdds(base: Float, commScore: Int, hasMentor: Boolean): Float {
        val commLift = ((commScore - 40) * 0.004f)
        val mentorLift = if (hasMentor) 0.12f else 0f
        return (base + commLift + mentorLift).coerceIn(0.15f, 0.94f)
    }

    fun ratingLabel(rating: PerformanceRating): String = when (rating) {
        PerformanceRating.EXCEEDS -> "Exceeds Expectations"
        PerformanceRating.MEETS -> "Meets Expectations"
        PerformanceRating.NEEDS_IMPROVEMENT -> "Needs Improvement"
        PerformanceRating.UNACCEPTABLE -> "Unacceptable"
    }
}
