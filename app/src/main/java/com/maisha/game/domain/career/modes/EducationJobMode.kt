package com.maisha.game.domain.career.modes

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EducationModeState
import com.maisha.game.data.model.EducationRoleTier
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat

/**
 * Education signature JobMode:
 * - Class cohort pass rate, discipline, parent relations
 * - Ministry posting / transfer rules based on country conventions
 * - Pathway across Teacher -> Head of Dept -> Principal -> School Inspector
 */
object EducationJobMode : JobMode {
    override val id: JobModeId = JobModeId.EDUCATION
    override val displayTitle: String = "Faculty & Cohort Desk"
    override val consequenceFlag: String = "jobmode_education"
    override val maxActionsPerYear: Int = 3

    private val ministryPostingCountries = setOf("KE", "NG", "EG", "IN", "FR", "JP", "ID", "PH")

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.education
        val tier = resolveTier(character)
        val flavor = CountryCatalog.flavorFor(character.countryCode)
        val base = current ?: EducationModeState(
            tier = tier,
            postedCity = flavor.majorCity
        )
        val nextState = base.copy(
            tier = tier,
            cohortSize = rng.nextInt(26, 44)
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    education = nextState
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val edu = character.career.jobModeState.education ?: EducationModeState()
        val label = when (edu.tier) {
            EducationRoleTier.TEACHER -> "Classroom Faculty"
            EducationRoleTier.HEAD_OF_DEPT -> "Head of Department"
            EducationRoleTier.PRINCIPAL -> "School Principal"
            EducationRoleTier.INSPECTOR -> "District Schools Inspector"
        }
        return "$label · Cohort ${edu.cohortSize} · ${edu.postedCity}"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val edu = character.career.jobModeState.education ?: EducationModeState()
        return listOf(
            JobModeMeter("edu_pass", "Exam Cohort Pass Rate", edu.classPassRate),
            JobModeMeter("edu_disc", "Classroom Culture", edu.classroomDiscipline),
            JobModeMeter("edu_parent", "Parent & Board Trust", edu.parentRelations)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val supportsTransfers = character.countryCode in ministryPostingCountries ||
            (character.career.currentJob?.level ?: 1) >= 4
        return buildList {
            add(
                JobModeDeskAction(
                    id = "REVISE_SYLLABUS",
                    label = "Hold Extra Exam Revision Labs",
                    subtitle = "+8% Cohort Pass Rate · +3 Performance",
                    energyCost = 12,
                    timeHours = 10,
                    tag = "COHORT",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "PARENT_FORUM",
                    label = "Host Parent & PTA Open Day",
                    subtitle = "+10 Parent Relations & +3 Reputation",
                    energyCost = 10,
                    timeHours = 6,
                    tag = "TRUST",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "CLASS_CULTURE_RESET",
                    label = "Lead Peer Mentoring & Study Circles",
                    subtitle = "+9 Classroom Discipline & +3 Karma",
                    energyCost = 10,
                    timeHours = 8,
                    tag = "CULTURE",
                    enabled = hasBudget
                )
            )
            if (supportsTransfers) {
                add(
                    JobModeDeskAction(
                        id = "MINISTRY_POSTING_TRANSFER",
                        label = "Accept Regional Posting Transfer",
                        subtitle = "+6 Boss Standing & accelerated promotion path",
                        energyCost = 15,
                        timeHours = 12,
                        tag = "POSTING",
                        enabled = hasBudget
                    )
                )
            }
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val edu = character.career.jobModeState.education ?: EducationModeState()
        val commBonus = ((character.career.competencies[CompetencyType.COMMUNICATION] ?: 40) / 16)
        return when (actionId) {
            "REVISE_SYLLABUS" -> {
                val nextEdu = edu.copy(classPassRate = (edu.classPassRate + 8 + commBonus).coerceIn(20, 100))
                val msg = "Extra revision sessions lifted cohort pass readiness to ${nextEdu.classPassRate}%."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 4f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(education = nextEdu)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            "PARENT_FORUM" -> {
                val nextEdu = edu.copy(parentRelations = (edu.parentRelations + 10).coerceIn(10, 100))
                val msg = "Productive PTA forum raised parent & board trust (+10)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 3).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(education = nextEdu)
                        ),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 3))
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            "CLASS_CULTURE_RESET" -> {
                val nextEdu = edu.copy(classroomDiscipline = (edu.classroomDiscipline + 9).coerceIn(10, 100))
                val msg = "Study circles steadied classroom conduct (+9 discipline, +3 karma)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 2f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(education = nextEdu)
                        ),
                        stats = character.stats.copy(karma = clampStat(character.stats.karma + 3))
                    ),
                    message = msg
                )
            }

            else -> {
                val cities = listOf("Regional Hub", "Highland District", "Coastal Precinct", "Central Academy")
                val nextCity = cities[rng.nextInt(cities.size)]
                val nextEdu = edu.copy(
                    postedCity = nextCity,
                    transfersCompleted = edu.transfersCompleted + 1
                )
                val msg = "Accepted ministry posting transfer to $nextCity (+6 Supervisor standing)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            bossRelationship = (character.career.bossRelationship + 6).coerceIn(-100, 100),
                            reputation = (character.career.reputation + 4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(education = nextEdu)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val edu = character.career.jobModeState.education ?: return character
        val downturnBudgetHit = if (character.economicState.climate == EconomicClimate.RECESSION) -4 else 0
        val examOutcomeGood = (edu.classPassRate + edu.classroomDiscipline) / 2 >= 72
        val perfDelta = if (examOutcomeGood) 4f else -3f
        val nextPass = (edu.classPassRate + downturnBudgetHit + rng.nextInt(-3, 4)).coerceIn(25, 100)
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + perfDelta).coerceIn(0f, 100f),
                reputation = (character.career.reputation + if (examOutcomeGood) 2 else -1).coerceIn(0, 100),
                jobModeState = character.career.jobModeState.copy(
                    education = edu.copy(
                        tier = resolveTier(character),
                        classPassRate = nextPass,
                        classroomDiscipline = (edu.classroomDiscipline + rng.nextInt(-3, 3)).coerceIn(20, 100)
                    )
                )
            )
        )
    }

    private fun resolveTier(character: Character): EducationRoleTier {
        val branch = character.career.branchId?.lowercase().orEmpty()
        val level = character.career.currentJob?.level ?: 1
        return when {
            branch.contains("inspector") || level >= 8 -> EducationRoleTier.INSPECTOR
            branch.contains("principal") || level in 6..7 -> EducationRoleTier.PRINCIPAL
            branch.contains("hod") || level in 4..5 -> EducationRoleTier.HEAD_OF_DEPT
            else -> EducationRoleTier.TEACHER
        }
    }
}
