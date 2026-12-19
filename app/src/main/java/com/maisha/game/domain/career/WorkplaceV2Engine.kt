package com.maisha.game.domain.career

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.NamePool
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.ExecStrategicDecision
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.ManagementState
import com.maisha.game.data.model.ManagerReportAction
import com.maisha.game.data.model.NetworkContact
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.RivalContention
import com.maisha.game.data.model.TeamHierarchyTier
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine owning Prompt 51:
 * - Living 5–10 person teams with personalities, competencies, ambition, loyalty & turnover
 * - Named promotion Rivals & post-loss responses (Stay / Leave / Sabotage)
 * - Mentor -> Protege tree feeding reputation and legacy points
 * - Management track (L5+): hire, coach, promote, discipline, fire, delegate, resolve conflict
 * - Executive layer (Director / L7+): board rapport & multi-year strategic decisions aligned with BusinessEngine
 * - Strict anti-farming per-person & per-year cooldown guards
 */
object WorkplaceV2Engine {

    const val MANAGEMENT_MIN_LEVEL = 5
    const val EXEC_MIN_LEVEL = 7
    private const val MIN_TEAM_SIZE = 5
    private const val MAX_TEAM_SIZE = 10

    private val personalityPools = listOf(
        listOf("Collaborative", "Steady"),
        listOf("Ambitious", "Political"),
        listOf("Meticulous", "Analytical"),
        listOf("Warm", "Supportive"),
        listOf("Driven", "Perfectionist"),
        listOf("Pragmatic", "Independent")
    )

    fun generateTeamRoster(
        countryCode: String,
        roleLevel: Int = 1,
        employerId: String? = null,
        rng: GameRandom = GameRandom.unseeded()
    ): List<WorkplacePerson> {
        val kotlinRandom = rng.asKotlinRandom()
        val comps = CompetencyType.entries

        val skipLevel = WorkplacePerson(
            id = "team_skip_${rng.nextUuid()}",
            name = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, countryCode, kotlinRandom),
            role = "VP / Department Head",
            relationshipLevel = rng.nextInt(32, 60),
            competence = rng.nextInt(65, 95),
            strictness = rng.nextInt(40, 82),
            isSupervisor = false,
            avatarConfig = AvatarConfig.random(kotlinRandom),
            tier = TeamHierarchyTier.SKIP_LEVEL,
            ambition = rng.nextInt(60, 92),
            loyalty = rng.nextInt(45, 85),
            personalityTags = listOf("Strategic", "Executive"),
            keyCompetency = CompetencyType.LEADERSHIP,
            employerId = employerId
        )

        val supervisor = WorkplacePerson(
            id = "team_sup_${rng.nextUuid()}",
            name = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, countryCode, kotlinRandom),
            role = "Supervisor / Manager",
            relationshipLevel = rng.nextInt(38, 66),
            competence = rng.nextInt(48, 86),
            strictness = rng.nextInt(30, 80),
            isSupervisor = true,
            avatarConfig = AvatarConfig.random(kotlinRandom),
            tier = TeamHierarchyTier.SUPERVISOR,
            ambition = rng.nextInt(52, 86),
            loyalty = rng.nextInt(40, 80),
            personalityTags = personalityPools[rng.nextInt(personalityPools.size)],
            keyCompetency = CompetencyType.ORGANISATION,
            employerId = employerId
        )

        val peers = listOf("Senior Associate", "Colleague", "Operations Specialist").mapIndexed { idx, title ->
            val isRival = idx == 0
            val isMentor = idx == 1
            WorkplacePerson(
                id = "team_peer_${idx}_${rng.nextUuid()}",
                name = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, countryCode, kotlinRandom),
                role = title,
                relationshipLevel = if (isRival) rng.nextInt(24, 46) else rng.nextInt(44, 72),
                competence = if (isMentor) rng.nextInt(76, 95) else rng.nextInt(45, 84),
                strictness = rng.nextInt(22, 65),
                isSupervisor = false,
                avatarConfig = AvatarConfig.random(kotlinRandom),
                isRival = isRival,
                isMentor = isMentor,
                tier = TeamHierarchyTier.PEER,
                ambition = if (isRival) rng.nextInt(76, 96) else rng.nextInt(35, 78),
                loyalty = if (isRival) rng.nextInt(22, 48) else rng.nextInt(50, 88),
                personalityTags = if (isRival) listOf("Ambitious", "Competitive") else personalityPools[rng.nextInt(personalityPools.size)],
                keyCompetency = comps[(idx + 2) % comps.size],
                employerId = employerId
            )
        }

        val juniorTitles = if (roleLevel >= MANAGEMENT_MIN_LEVEL) {
            listOf("Junior Associate (Report)", "Specialist (Report)", "Coordinator (Report)")
        } else {
            listOf("Junior Associate", "Team Trainee")
        }
        val juniors = juniorTitles.mapIndexed { idx, title ->
            WorkplacePerson(
                id = "team_jr_${idx}_${rng.nextUuid()}",
                name = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, countryCode, kotlinRandom),
                role = title,
                relationshipLevel = rng.nextInt(45, 75),
                competence = rng.nextInt(36, 74),
                strictness = rng.nextInt(20, 55),
                isSupervisor = false,
                avatarConfig = AvatarConfig.random(kotlinRandom),
                tier = if (roleLevel >= MANAGEMENT_MIN_LEVEL) TeamHierarchyTier.DIRECT_REPORT else TeamHierarchyTier.PEER,
                ambition = rng.nextInt(38, 82),
                loyalty = rng.nextInt(48, 88),
                personalityTags = personalityPools[rng.nextInt(personalityPools.size)],
                keyCompetency = comps[(idx + 5) % comps.size],
                employerId = employerId,
                reportPerformance = rng.nextInt(48, 80)
            )
        }

        return (listOf(skipLevel, supervisor) + peers + juniors).take(MAX_TEAM_SIZE)
    }

    /** Yearly team evolution: churn, peer promotion, protege progress, delegation mistakes, exec payoffs & cooldown reset. */
    fun tickTeamAndManagementYear(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val job = character.career.currentJob ?: return character
        val roster = character.career.workplaceRoster
        if (roster.isEmpty()) return character

        val kotlinRandom = rng.asKotlinRandom()
        var working = character
        var mgmt = working.career.managementState
        val mutable = roster.toMutableList()
        val year = working.birthYear + working.age

        // 1. Dynamic turnover: ambitious low-loyalty non-supervisors occasionally leave for another company
        val departCandidate = mutable.firstOrNull {
            !it.isSupervisor &&
                it.tier != TeamHierarchyTier.SKIP_LEVEL &&
                it.ambition >= 70 &&
                it.loyalty <= 45 &&
                rng.nextFloat() < 0.14f
        }
        if (departCandidate != null && mutable.size > MIN_TEAM_SIZE) {
            mutable.remove(departCandidate)
            val newContact = NetworkContact(
                id = "net_churn_${departCandidate.id}",
                name = departCandidate.name,
                roleTitle = departCandidate.role,
                employerName = "Competitor Firm",
                industryId = working.career.industryId ?: "technology",
                strength = ((departCandidate.relationshipLevel + 70) / 2).coerceIn(25, 85),
                isMentor = departCandidate.isMentor,
                lastContactYear = year
            )
            working = working.copy(
                career = working.career.copy(
                    networkContacts = (working.career.networkContacts.filterNot { it.id == newContact.id } + newContact).take(18)
                ),
                eventLog = EventLogCap.prepend(
                    working.eventLog,
                    "${departCandidate.name} (${departCandidate.role}) left ${working.career.companyName ?: "your team"} for another employer."
                )
            )
        }

        // Backfill if below minimum team count (5..10 invariant)
        while (mutable.size < MIN_TEAM_SIZE) {
            mutable.add(
                createFreshTeamMember(
                    countryCode = working.countryCode,
                    tier = if (job.level >= MANAGEMENT_MIN_LEVEL) TeamHierarchyTier.DIRECT_REPORT else TeamHierarchyTier.PEER,
                    employerId = working.career.currentEmployerId,
                    rng = rng,
                    kotlinRandom = kotlinRandom
                )
            )
        }

        // 2. Delegation downside check: delegating lowers stress, but weak reports expose you to mistakes
        var perfShift = 0f
        var stressRelieve = if (mgmt.delegatedWorkloadActive) -5f else 0f
        if (mgmt.delegatedWorkloadActive) {
            val weakReport = mutable.firstOrNull {
                it.tier == TeamHierarchyTier.DIRECT_REPORT && (it.reportPerformance < 55 || it.competence < 50)
            }
            if (weakReport != null && rng.nextFloat() < 0.40f) {
                perfShift -= 5f
                mgmt = mgmt.copy(teamDelivery = (mgmt.teamDelivery - 6).coerceIn(10, 100))
                working = working.copy(
                    eventLog = EventLogCap.prepend(
                        working.eventLog,
                        "Delegated deliverable by ${weakReport.name} slipped, costing team delivery score."
                    )
                )
            }
        }

        // 3. Protege passive advancement & graduation rewards
        var graduations = mgmt.protegeGraduations
        var legacyPts = mgmt.legacyMentorshipPoints
        var repDelta = 0
        val evolvedRoster = mutable.map { person ->
            val updatedProtege = if (person.isProtege) {
                val nextProg = person.protegeProgress + 25
                if (nextProg >= 100) {
                    graduations++
                    legacyPts += 15
                    repDelta += 5
                    person.copy(
                        isProtege = false,
                        protegeProgress = 100,
                        competence = (person.competence + 10).coerceAtMost(98),
                        role = "Promoted ${person.role}",
                        tier = TeamHierarchyTier.PEER,
                        interactedThisYear = false,
                        workloadDelegated = false
                    )
                } else {
                    person.copy(protegeProgress = nextProg, interactedThisYear = false, workloadDelegated = false)
                }
            } else {
                person.copy(interactedThisYear = false, workloadDelegated = false)
            }
            updatedProtege
        }

        // 4. Multi-year Executive Strategic Decisions payoff tick
        val resolvedDecisions = mutableListOf<ExecStrategicDecision>()
        var boardDelta = 0
        var healthDelta = 0
        mgmt.activeExecDecisions.forEach { dec ->
            if (dec.completed || dec.yearsRemaining <= 0) {
                resolvedDecisions.add(dec)
            } else {
                val rem = dec.yearsRemaining - 1
                if (rem <= 0) {
                    val climateEdge = when (working.economicState.climate) {
                        EconomicClimate.BOOM -> 0.18f
                        EconomicClimate.RECESSION -> -0.18f
                        else -> 0f
                    }
                    val won = rng.nextFloat() < (0.72f + climateEdge)
                    boardDelta += if (won) 10 else -6
                    healthDelta += if (won) dec.expectedUpsidePct / 2 else -8
                    repDelta += if (won) 4 else -2
                    val msg = if (won) {
                        "${dec.title} paid off! Employer strength +${dec.expectedUpsidePct / 2} and board backing rose."
                    } else {
                        "${dec.title} underperformed market expectations; the board questioned execution."
                    }
                    working = working.copy(eventLog = EventLogCap.prepend(working.eventLog, msg))
                    resolvedDecisions.add(dec.copy(yearsRemaining = 0, completed = true, outcomeSummary = msg))
                } else {
                    resolvedDecisions.add(dec.copy(yearsRemaining = rem))
                }
            }
        }

        // Sync employer financialHealth if executive decision landed
        val activeEmpId = working.career.currentEmployerId
        val nextEmployers = if (activeEmpId != null && healthDelta != 0 && working.career.employersById.containsKey(activeEmpId)) {
            val emp = working.career.employersById.getValue(activeEmpId)
            working.career.employersById + (activeEmpId to emp.copy(financialHealth = (emp.financialHealth + healthDelta).coerceIn(5, 100)))
        } else {
            working.career.employersById
        }

        val nextMgmt = mgmt.copy(
            protegeGraduations = graduations,
            legacyMentorshipPoints = legacyPts,
            boardRapport = (mgmt.boardRapport + boardDelta).coerceIn(0, 100),
            activeExecDecisions = resolvedDecisions.filter { !it.completed }.takeLast(3),
            managementActionsDoneThisYear = emptySet(),
            execActionsDoneThisYear = 0,
            delegatedWorkloadActive = false
        )

        return working.copy(
            career = working.career.copy(
                workplaceRoster = evolvedRoster,
                employersById = nextEmployers,
                managementState = nextMgmt,
                performance = (working.career.performance + perfShift).coerceIn(0f, 100f),
                stress = (working.career.stress + stressRelieve).coerceIn(0f, 100f),
                reputation = (working.career.reputation + repDelta).coerceIn(0, 100),
                activeRivalContention = if (working.career.activeRivalContention?.resolvedResponse != null) null else working.career.activeRivalContention
            )
        )
    }

    /** Evaluates promotion competition against a named rival in [workplaceRoster]. */
    fun evaluatePromotionRivalContention(
        character: Character,
        targetLevel: Int,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): RivalContention? {
        val rival = character.career.workplaceRoster.firstOrNull { it.isRival } ?: return null
        val supervisor = character.career.workplaceRoster.firstOrNull { it.isSupervisor }
        val skipLevel = character.career.workplaceRoster.firstOrNull { it.tier == TeamHierarchyTier.SKIP_LEVEL }
        val mentorBonus = if (character.career.workplaceRoster.any { it.isMentor && it.relationshipLevel >= 55 } ||
            character.career.mentorPersonId != null
        ) 8 else 0
        val reviewBonus = when (character.career.lastPerformanceReview?.rating) {
            PerformanceRating.EXCEEDS -> 12
            PerformanceRating.MEETS -> 4
            PerformanceRating.NEEDS_IMPROVEMENT -> -8
            PerformanceRating.UNACCEPTABLE -> -18
            null -> 4
        }
        val decisionMakerRapport = (((supervisor?.relationshipLevel ?: 50) + (skipLevel?.relationshipLevel ?: 50)) / 10f).roundToInt()

        val playerScore = (character.career.performance * 0.7f).roundToInt() +
            reviewBonus +
            mentorBonus +
            decisionMakerRapport +
            (character.career.bossRelationship / 5)

        val rivalScore = (rival.competence * 0.65f).roundToInt() +
            (rival.ambition / 4) +
            rng.nextInt(-4, 6)

        return RivalContention(
            rivalPersonId = rival.id,
            rivalName = rival.name,
            rivalRoleTitle = rival.role,
            targetLevel = targetLevel,
            playerScore = playerScore,
            rivalScore = rivalScore,
            playerWon = playerScore >= rivalScore
        )
    }

    /** Resolves a lost promotion battle against a rival (`"STAY"`, `"LEAVE"`, `"SABOTAGE"`). */
    fun resolveRivalLossChoice(
        character: Character,
        response: String,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val contention = character.career.activeRivalContention ?: return character
        val normalized = response.uppercase()
        return when (normalized) {
            "LEAVE" -> {
                character.copy(
                    career = character.career.copy(
                        activeRivalContention = contention.copy(resolvedResponse = "LEAVE"),
                        jobHopCooldownYears = 0,
                        reputation = (character.career.reputation + 2).coerceIn(0, 100)
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "After ${contention.rivalName} edged ahead for promotion, you opened active outside searches."
                    )
                )
            }
            "SABOTAGE" -> {
                val caught = rng.nextFloat() < 0.45f
                if (caught) {
                    character.copy(
                        stats = character.stats.copy(karma = clampStat(character.stats.karma - 12)),
                        career = character.career.copy(
                            activeRivalContention = contention.copy(resolvedResponse = "SABOTAGE"),
                            bossRelationship = (character.career.bossRelationship - 15).coerceIn(-100, 100),
                            reputation = (character.career.reputation - 10).coerceIn(0, 100)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Attempt to undermine ${contention.rivalName} backfired during review!"
                        )
                    )
                } else {
                    val updatedRoster = character.career.workplaceRoster.map {
                        if (it.id == contention.rivalPersonId) it.copy(competence = (it.competence - 12).coerceAtLeast(20)) else it
                    }
                    character.copy(
                        stats = character.stats.copy(karma = clampStat(character.stats.karma - 6)),
                        career = character.career.copy(
                            workplaceRoster = updatedRoster,
                            activeRivalContention = contention.copy(resolvedResponse = "SABOTAGE")
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "You quietly redirected ${contention.rivalName}'s flagship project risk."
                        )
                    )
                }
            }
            else -> {
                val comps = character.career.competencies.toMutableMap()
                comps[CompetencyType.RESILIENCE] = ((comps[CompetencyType.RESILIENCE] ?: 35) + 3).coerceAtMost(100)
                character.copy(
                    career = character.career.copy(
                        activeRivalContention = contention.copy(resolvedResponse = "STAY"),
                        competencies = comps
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "Stayed committed after missing promotion to ${contention.rivalName}; focused on growth."
                    )
                )
            }
        }
    }

    /** Adopts a junior colleague / direct report as your protege (Level 4+). */
    fun adoptProtege(character: Character, personId: String): Pair<Character, String> {
        val level = character.career.currentJob?.level ?: 1
        if (level < 4) return character to "Requires Senior Role (Level 4+) to formally mentor juniors."
        val target = character.career.workplaceRoster.firstOrNull { it.id == personId && !it.isSupervisor && !it.isRival }
            ?: return character to "Select an eligible peer or direct report to mentor."
        if (target.isProtege) return character to "${target.name} is already your active protege."
        if (target.interactedThisYear) return character to "Already interacted with ${target.name} this year."

        val nextRoster = character.career.workplaceRoster.map {
            if (it.id == target.id) it.copy(isProtege = true, protegeProgress = 25, interactedThisYear = true) else it
        }
        return character.copy(
            career = character.career.copy(workplaceRoster = nextRoster),
            eventLog = EventLogCap.prepend(character.eventLog, "Started mentoring junior teammate ${target.name}.")
        ) to "${target.name} is now your protege!"
    }

    /** Executes a Management Track (Level 5+) direct-report action with strict anti-farming guards. */
    fun performManagerAction(
        character: Character,
        personId: String?,
        action: ManagerReportAction,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val job = character.career.currentJob ?: return character to "Requires active employment."
        if (job.level < MANAGEMENT_MIN_LEVEL) {
            return character to "Management Desk unlocks at Level $MANAGEMENT_MIN_LEVEL+."
        }
        val mgmt = character.career.managementState
        val actionKey = "${action.name}:${personId ?: "TEAM"}"
        if (actionKey in mgmt.managementActionsDoneThisYear) {
            return character to "Already used ${action.name.lowercase().replace('_', ' ')} here this year."
        }

        val roster = character.career.workplaceRoster.toMutableList()
        val kotlinRandom = rng.asKotlinRandom()

        return when (action) {
            ManagerReportAction.HIRE_REPORT -> {
                if (roster.size >= MAX_TEAM_SIZE) {
                    return character to "Team is already at max headcount ($MAX_TEAM_SIZE)."
                }
                val newHire = createFreshTeamMember(
                    countryCode = character.countryCode,
                    tier = TeamHierarchyTier.DIRECT_REPORT,
                    employerId = character.career.currentEmployerId,
                    rng = rng,
                    kotlinRandom = kotlinRandom
                )
                roster.add(newHire)
                val updated = character.copy(
                    career = character.career.copy(
                        workplaceRoster = roster,
                        managementState = mgmt.copy(
                            teamMorale = (mgmt.teamMorale + 4).coerceIn(0, 100),
                            totalHiresMade = mgmt.totalHiresMade + 1,
                            managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                        )
                    ),
                    eventLog = EventLogCap.prepend(character.eventLog, "Hired ${newHire.name} as ${newHire.role}.")
                )
                updated to "Hired ${newHire.name} onto your team."
            }

            ManagerReportAction.COACH,
            ManagerReportAction.PROMOTE_REPORT,
            ManagerReportAction.DISCIPLINE,
            ManagerReportAction.FIRE_REPORT,
            ManagerReportAction.DELEGATE -> {
                val idx = roster.indexOfFirst { it.id == personId }
                if (idx == -1) return character to "Report not found."
                val target = roster[idx]
                if (target.isSupervisor || target.tier == TeamHierarchyTier.SKIP_LEVEL) {
                    return character to "Cannot manage your own supervisor or executive leadership."
                }
                if (target.interactedThisYear) {
                    return character to "Already worked closely with ${target.name} this year."
                }

                when (action) {
                    ManagerReportAction.COACH -> {
                        val nextTarget = target.copy(
                            reportPerformance = (target.reportPerformance + 10).coerceAtMost(100),
                            loyalty = (target.loyalty + 6).coerceAtMost(100),
                            relationshipLevel = (target.relationshipLevel + 8).coerceAtMost(100),
                            protegeProgress = if (target.isProtege) (target.protegeProgress + 25).coerceAtMost(100) else target.protegeProgress,
                            interactedThisYear = true
                        )
                        roster[idx] = nextTarget
                        val updated = character.copy(
                            career = character.career.copy(
                                workplaceRoster = roster,
                                managementState = mgmt.copy(
                                    teamDelivery = (mgmt.teamDelivery + 4).coerceIn(0, 100),
                                    teamMorale = (mgmt.teamMorale + 3).coerceIn(0, 100),
                                    managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                                )
                            )
                        )
                        updated to "Coached ${target.name} (+10 delivery performance)."
                    }

                    ManagerReportAction.PROMOTE_REPORT -> {
                        if (target.reportPerformance < 68) {
                            return character to "${target.name} needs >=68% delivery before promotion."
                        }
                        roster[idx] = target.copy(
                            role = "Senior Specialist",
                            tier = TeamHierarchyTier.PEER,
                            reportPerformance = 75,
                            loyalty = (target.loyalty + 10).coerceAtMost(100),
                            interactedThisYear = true
                        )
                        val updated = character.copy(
                            career = character.career.copy(
                                workplaceRoster = roster,
                                reputation = (character.career.reputation + 3).coerceIn(0, 100),
                                managementState = mgmt.copy(
                                    teamMorale = (mgmt.teamMorale + 6).coerceIn(0, 100),
                                    legacyMentorshipPoints = mgmt.legacyMentorshipPoints + 6,
                                    totalReportPromotions = mgmt.totalReportPromotions + 1,
                                    managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                                )
                            ),
                            eventLog = EventLogCap.prepend(character.eventLog, "Promoted direct report ${target.name}!")
                        )
                        updated to "Promoted ${target.name} (+6 morale, +6 legacy pts)."
                    }

                    ManagerReportAction.DISCIPLINE -> {
                        roster[idx] = target.copy(
                            disciplinaryWarnings = target.disciplinaryWarnings + 1,
                            relationshipLevel = (target.relationshipLevel - 10).coerceIn(0, 100),
                            reportPerformance = (target.reportPerformance + 4).coerceAtMost(100),
                            interactedThisYear = true
                        )
                        val updated = character.copy(
                            career = character.career.copy(
                                workplaceRoster = roster,
                                managementState = mgmt.copy(
                                    teamMorale = (mgmt.teamMorale - 3).coerceIn(0, 100),
                                    managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                                )
                            )
                        )
                        updated to "Issued formal coaching/discipline warning to ${target.name}."
                    }

                    ManagerReportAction.FIRE_REPORT -> {
                        roster.removeAt(idx)
                        val moraleShift = if (target.reportPerformance < 50 || target.disciplinaryWarnings > 0) 2 else -6
                        val updated = character.copy(
                            career = character.career.copy(
                                workplaceRoster = roster,
                                managementState = mgmt.copy(
                                    teamMorale = (mgmt.teamMorale + moraleShift).coerceIn(0, 100),
                                    totalFiringsMade = mgmt.totalFiringsMade + 1,
                                    managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                                )
                            ),
                            eventLog = EventLogCap.prepend(character.eventLog, "Let go of underperforming report ${target.name}.")
                        )
                        updated to "Terminated ${target.name} from the team."
                    }

                    ManagerReportAction.DELEGATE -> {
                        roster[idx] = target.copy(
                            workloadDelegated = true,
                            interactedThisYear = true
                        )
                        val updated = character.copy(
                            career = character.career.copy(
                                workplaceRoster = roster,
                                stress = (character.career.stress - 8f).coerceIn(0f, 100f),
                                managementState = mgmt.copy(
                                    delegatedWorkloadActive = true,
                                    managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                                )
                            )
                        )
                        updated to "Delegated core deliverables to ${target.name} (-8 stress)."
                    }

                    else -> character to "Completed action."
                }
            }

            ManagerReportAction.RESOLVE_CONFLICT -> {
                val updated = character.copy(
                    career = character.career.copy(
                        managementState = mgmt.copy(
                            teamMorale = (mgmt.teamMorale + 8).coerceIn(0, 100),
                            teamDelivery = (mgmt.teamDelivery + 3).coerceIn(0, 100),
                            managementActionsDoneThisYear = mgmt.managementActionsDoneThisYear + actionKey
                        )
                    )
                )
                updated to "Mediated team conflict (+8 morale)."
            }
        }
    }

    /** Executive Layer (Director / Level 7+): launches multi-year strategic initiatives aligned with BusinessEngine scaling. */
    fun executeStrategicDecision(
        character: Character,
        type: ExecDecisionType,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val job = character.career.currentJob ?: return character to "Requires active employment."
        if (job.level < EXEC_MIN_LEVEL) {
            return character to "Executive Decisions unlock at Director+ (Level $EXEC_MIN_LEVEL+)."
        }
        val mgmt = character.career.managementState
        if (mgmt.execActionsDoneThisYear >= 1) {
            return character to "Already initiated a strategic executive move this year."
        }
        val year = character.birthYear + character.age
        val baseCostKenya = when (type) {
            ExecDecisionType.EXPAND_DIVISION -> 180_000
            ExecDecisionType.COST_RESTRUCTURE -> 40_000
            ExecDecisionType.ACQUIRE_COMPETITOR -> 420_000
            ExecDecisionType.STRATEGIC_PIVOT -> 220_000
        }
        val scaledCost = EconomyScaler.scaleAmount(baseCostKenya, character.countryCode)
        val decision = ExecStrategicDecision(
            id = "exec_${type.name.lowercase()}_$year",
            type = type,
            title = when (type) {
                ExecDecisionType.EXPAND_DIVISION -> "Regional Division Expansion"
                ExecDecisionType.COST_RESTRUCTURE -> "Operating Margin Optimization"
                ExecDecisionType.ACQUIRE_COMPETITOR -> "Bolt-On Competitor Acquisition"
                ExecDecisionType.STRATEGIC_PIVOT -> "Multi-Year Product Line Pivot"
            },
            costScaled = scaledCost,
            durationYears = if (type == ExecDecisionType.COST_RESTRUCTURE) 1 else 2,
            yearsRemaining = if (type == ExecDecisionType.COST_RESTRUCTURE) 1 else 2,
            expectedUpsidePct = when (type) {
                ExecDecisionType.ACQUIRE_COMPETITOR -> 26
                ExecDecisionType.EXPAND_DIVISION -> 18
                ExecDecisionType.STRATEGIC_PIVOT -> 22
                ExecDecisionType.COST_RESTRUCTURE -> 12
            }
        )
        val updated = character.copy(
            career = character.career.copy(
                managementState = mgmt.copy(
                    activeExecDecisions = mgmt.activeExecDecisions + decision,
                    execActionsDoneThisYear = mgmt.execActionsDoneThisYear + 1,
                    boardRapport = (mgmt.boardRapport + 3).coerceIn(0, 100)
                )
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Executive Board endorsed ${decision.title} (${formatMoney(scaledCost, character.countryCode)} budget)."
            )
        )
        return updated to "Launched ${decision.title} (${decision.durationYears}y horizon)."
    }

    /** Ensures Level 5+ managers have at least 2 direct reports on their roster. */
    fun ensureManagementDirectReports(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val level = character.career.currentJob?.level ?: return character
        if (level < MANAGEMENT_MIN_LEVEL) return character
        val roster = character.career.workplaceRoster
        if (roster.count { it.tier == TeamHierarchyTier.DIRECT_REPORT } >= 2) return character
        val kotlinRandom = rng.asKotlinRandom()
        var converted = 0
        val nextRoster = roster.map { person ->
            if (converted < 2 &&
                person.tier == TeamHierarchyTier.PEER &&
                !person.isRival &&
                !person.isMentor &&
                !person.isSupervisor
            ) {
                converted++
                person.copy(tier = TeamHierarchyTier.DIRECT_REPORT, role = "${person.role} (Report)")
            } else {
                person
            }
        }.toMutableList()
        while (nextRoster.count { it.tier == TeamHierarchyTier.DIRECT_REPORT } < 2 && nextRoster.size < MAX_TEAM_SIZE) {
            nextRoster.add(
                createFreshTeamMember(
                    countryCode = character.countryCode,
                    tier = TeamHierarchyTier.DIRECT_REPORT,
                    employerId = character.career.currentEmployerId,
                    rng = rng,
                    kotlinRandom = kotlinRandom
                )
            )
        }
        return character.copy(career = character.career.copy(workplaceRoster = nextRoster))
    }

    private fun createFreshTeamMember(
        countryCode: String,
        tier: TeamHierarchyTier,
        employerId: String?,
        rng: GameRandom,
        kotlinRandom: kotlin.random.Random
    ): WorkplacePerson {
        val comps = CompetencyType.entries
        val title = when (tier) {
            TeamHierarchyTier.DIRECT_REPORT -> "Junior Report"
            TeamHierarchyTier.PEER -> "Team Specialist"
            TeamHierarchyTier.SUPERVISOR -> "Manager"
            TeamHierarchyTier.SKIP_LEVEL -> "VP"
        }
        return WorkplacePerson(
            id = "team_${rng.nextUuid()}",
            name = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, countryCode, kotlinRandom),
            role = title,
            relationshipLevel = rng.nextInt(42, 68),
            competence = rng.nextInt(42, 82),
            strictness = rng.nextInt(25, 65),
            isSupervisor = false,
            avatarConfig = AvatarConfig.random(kotlinRandom),
            tier = tier,
            ambition = rng.nextInt(38, 82),
            loyalty = rng.nextInt(48, 86),
            personalityTags = personalityPools[rng.nextInt(personalityPools.size)],
            keyCompetency = comps[rng.nextInt(comps.size)],
            employerId = employerId,
            reportPerformance = rng.nextInt(52, 82)
        )
    }
}
