package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.model.CareerPath
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Industry
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.Role
import com.maisha.game.data.model.RoleBranch
import com.maisha.game.domain.GameRandom
import kotlin.math.roundToInt

/**
 * UI & simulation snapshot of the character's current position in the Career 2.0 graph
 * (`Industry -> CareerPath -> Role -> next Roles/Branches`).
 */
data class CareerProgressionSnapshot(
    val industry: Industry?,
    val path: CareerPath?,
    val currentRole: Role?,
    val currentBranch: RoleBranch?,
    val currentLevel: Int,
    val maxLevel: Int,
    val nextRoles: List<Role>,
    val lateralRoles: List<Role>,
    val preferredBranchId: String?
)

/**
 * Pure-Kotlin helper managing the Career 2.0 graph: legacy save migration, hire role assignment,
 * branched promotions (`L4` domain specialisations + `L5` Specialist IC vs Manager forks),
 * lateral moves, and UI progression snapshots.
 */
object CareerGraphService {

    /**
     * Losslessly upgrades legacy Career 1.0 state (`careerMigrationVersion < 1`) onto the
     * Career 2.0 graph while keeping saved `baseSalary` and `title` intact.
     */
    fun migrateCareerState(
        career: CareerState,
        countryCode: String,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): CareerState {
        val job = career.currentJob
        if (job == null) {
            return if (career.careerMigrationVersion >= 1) career else career.copy(careerMigrationVersion = 1)
        }
        val existingRoleOk = career.careerMigrationVersion >= 1 &&
            career.roleId != null &&
            catalog.roleById(career.roleId) != null
        if (existingRoleOk) return career

        val resolved = catalog.resolveLegacyPosition(job, countryCode)
            ?: return career.copy(careerMigrationVersion = 1)

        val migratedJob = if (job.level != resolved.role.level) {
            job.copy(level = resolved.role.level)
        } else {
            job
        }
        val visitedBranches = (career.unlockedBranchIds + resolved.role.branchId).distinct()
        val seededXp = if (career.pathXp.isEmpty() && (career.careerTrack.name != "NONE" || career.promotionsEarned > 0)) {
            mapOf(resolved.path.id to (career.trackLevel * 220 + career.promotionsEarned * 90 + career.trackProgress))
        } else {
            career.pathXp
        }
        return career.copy(
            currentJob = migratedJob,
            careerMigrationVersion = 1,
            industryId = resolved.industry?.id ?: resolved.path.industryId,
            pathId = resolved.path.id,
            roleId = resolved.role.id,
            branchId = resolved.role.branchId,
            unlockedBranchIds = visitedBranches,
            pathXp = seededXp
        )
    }

    /** Returns `path.maxLevel` (`8..10`) for graph-backed jobs, or legacy `JobLadder.maxLevel` for unmigrated stubs. */
    fun maxLevelForCareer(
        career: CareerState,
        job: Job,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Int {
        val pathId = career.pathId
        if (!pathId.isNullOrBlank()) {
            catalog.pathById(pathId)?.let { return it.maxLevel.coerceAtLeast(1) }
        }
        if (career.roleId != null) {
            catalog.roleById(career.roleId)?.let { role ->
                catalog.pathById(role.pathId)?.let { return it.maxLevel.coerceAtLeast(1) }
            }
        }
        return JobLadder.maxLevel(job.id)
    }

    fun snapshot(
        career: CareerState,
        job: Job,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): CareerProgressionSnapshot {
        val currentRole = career.roleId?.let(catalog::roleById)
        val path = career.pathId?.let(catalog::pathById)
            ?: currentRole?.let { catalog.pathById(it.pathId) }
        val industry = (career.industryId ?: path?.industryId)?.let(catalog::industryById)
        val currentBranch = path?.branchById(career.branchId ?: currentRole?.branchId.orEmpty())
        val maxLevel = path?.maxLevel ?: JobLadder.maxLevel(job.id)
        val level = (currentRole?.level ?: job.level).coerceIn(1, maxLevel.coerceAtLeast(1))
        val nextRoles = currentRole?.let { catalog.nextRolesFrom(it.id) }.orEmpty()
        val lateralRoles = currentRole?.let { catalog.lateralRolesFrom(it.id) }.orEmpty()
        return CareerProgressionSnapshot(
            industry = industry,
            path = path,
            currentRole = currentRole,
            currentBranch = currentBranch,
            currentLevel = level,
            maxLevel = maxLevel,
            nextRoles = nextRoles,
            lateralRoles = lateralRoles,
            preferredBranchId = career.preferredBranchId
        )
    }

    fun applyGraphOnHire(
        career: CareerState,
        jobTemplate: Job,
        workCountry: String,
        scaledBaseSalary: Int,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        preserveLevel: Boolean = false
    ): Pair<CareerState, Job> {
        val targetLevel = if (preserveLevel) jobTemplate.level.coerceAtLeast(1) else 1
        val resolved = catalog.resolveLegacyPosition(
            jobTemplate.copy(level = targetLevel, baseSalary = scaledBaseSalary),
            workCountry
        ) ?: return career.copy(careerMigrationVersion = 1) to jobTemplate.copy(
            level = targetLevel,
            baseSalary = scaledBaseSalary
        )

        val role = if (preserveLevel) {
            val branchPref = career.preferredBranchId
            val levelRoles = resolved.path.rolesAtLevel(targetLevel)
            levelRoles.firstOrNull { it.branchId == branchPref }
                ?: levelRoles.firstOrNull()
                ?: resolved.path.roles.minByOrNull { kotlin.math.abs(it.level - targetLevel) }
                ?: resolved.role
        } else {
            resolved.role
        }
        val initialTitle = if (role.level == 1 && !role.isMilitary) {
            role.defaultTitle
        } else {
            role.defaultTitle
        }
        val hiredJob = jobTemplate.copy(
            title = initialTitle,
            level = role.level,
            baseSalary = scaledBaseSalary
        )
        val updatedCareer = career.copy(
            careerMigrationVersion = 1,
            industryId = resolved.industry?.id ?: resolved.path.industryId,
            pathId = resolved.path.id,
            roleId = role.id,
            branchId = role.branchId,
            preferredBranchId = role.branchId.takeIf { it != "core" },
            unlockedBranchIds = listOf(role.branchId)
        )
        return updatedCareer to hiredJob
    }

    /**
     * Picks the next role along the graph when promoting, honoring explicit [preferredBranchId] or
     * [CareerState.preferredBranchId], else resolving across available branches deterministically.
     */
    fun selectNextRoleForPromotion(
        career: CareerState,
        preferredBranchOverride: String? = null,
        rng: GameRandom = GameRandom.unseeded(),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Role? {
        val roleId = career.roleId ?: return null
        val nextRoles = catalog.nextRolesFrom(roleId)
        if (nextRoles.isEmpty()) return null
        if (nextRoles.size == 1) return nextRoles.first()

        val desired = preferredBranchOverride ?: career.preferredBranchId
        if (!desired.isNullOrBlank()) {
            nextRoles.firstOrNull { it.branchId == desired }?.let { return it }
            nextRoles.firstOrNull {
                it.branchId.endsWith("_$desired") ||
                    it.branchId.startsWith(desired) ||
                    it.branchId.contains(desired, ignoreCase = true)
            }?.let { return it }
        }
        // Smart default: if player chose corporate track or high leadership preference later, allow deterministic pick
        val idx = rng.nextInt(0, nextRoles.size)
        return nextRoles[idx]
    }

    fun resolvePromotedPay(
        currentSalary: Int,
        nextRole: Role,
        countryCode: String,
        salaryBumpMultiplier: Double,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Int {
        val catalogPay = catalog.resolveRoleSalary(nextRole, countryCode)
        val steppedPay = (currentSalary * salaryBumpMultiplier).roundToInt()
        // Never lose pay on a promotion; align upward cleanly toward the new band.
        return maxOf(steppedPay, catalogPay).coerceAtLeast(1)
    }

    fun selectCareerBranch(
        character: Character,
        branchId: String,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val career = character.career
        val path = career.pathId?.let(catalog::pathById) ?: return character
        val valid = path.branches.any { it.id == branchId || it.id.endsWith("_$branchId") || it.id.startsWith(branchId) }
        if (!valid) return character
        return character.copy(
            career = career.copy(preferredBranchId = branchId)
        )
    }
}
