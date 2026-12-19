package com.maisha.game.data

import android.content.Context
import com.maisha.game.data.model.CareerGraphData
import com.maisha.game.data.model.CareerPath
import com.maisha.game.data.model.CareerPathListFile
import com.maisha.game.data.model.Industry
import com.maisha.game.data.model.IndustryCatalogFile
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LegacyJobMapping
import com.maisha.game.data.model.LegacyMappingListFile
import com.maisha.game.data.model.Role
import com.maisha.game.data.model.RoleBranch
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

data class ResolvedLegacyRole(
    val industry: Industry?,
    val path: CareerPath,
    val role: Role,
    val branch: RoleBranch?,
    val isFallbackMapping: Boolean
)

interface CareerGraphCatalog {
    fun allIndustries(): List<Industry>
    fun allPaths(): List<CareerPath>
    fun allLegacyMappings(): List<LegacyJobMapping>

    fun industryById(id: String): Industry? = allIndustries().firstOrNull { it.id == id }
    fun pathById(id: String): CareerPath? = allPaths().firstOrNull { it.id == id }

    fun roleById(roleId: String): Role? {
        for (path in allPaths()) {
            path.roleById(roleId)?.let { return it }
        }
        return null
    }

    fun rolesForPath(pathId: String): List<Role> = pathById(pathId)?.roles.orEmpty()

    fun branchesForPath(pathId: String): List<RoleBranch> = pathById(pathId)?.branches.orEmpty()

    fun mappingForJobId(jobId: String): LegacyJobMapping? {
        val cleanId = jobId.substringBefore('@')
        return allLegacyMappings().firstOrNull { it.jobId == cleanId }
    }

    fun pathsForCountry(countryCode: String): List<CareerPath> =
        allPaths().filter { it.allowedCountries.isEmpty() || countryCode in it.allowedCountries }

    fun nextRolesFrom(roleId: String): List<Role> {
        val current = roleById(roleId) ?: return emptyList()
        val path = pathById(current.pathId) ?: return emptyList()
        return current.nextRoleIds.mapNotNull { path.roleById(it) }
    }

    fun lateralRolesFrom(roleId: String): List<Role> {
        val current = roleById(roleId) ?: return emptyList()
        val path = pathById(current.pathId) ?: return emptyList()
        return current.allowedLateralRoleIds.mapNotNull { path.roleById(it) ?: roleById(it) }
    }

    fun resolveRoleSalary(path: CareerPath, role: Role, countryCode: String): Int =
        EconomyScaler.scaleAmount((path.baseSalaryKenya * role.salaryMultiplier).roundToInt(), countryCode)

    fun resolveRoleSalary(role: Role, countryCode: String): Int {
        val path = pathById(role.pathId) ?: return 0
        return resolveRoleSalary(path, role, countryCode)
    }

    /**
     * Maps any legacy [Job] (including unmapped custom IDs via equal-pay fallback in `general_operations`)
     * onto the Career 2.0 graph deterministically and losslessly.
     */
    fun resolveLegacyPosition(job: Job, countryCode: String): ResolvedLegacyRole? {
        val cleanId = job.id.substringBefore('@')
        val mapping = mappingForJobId(cleanId)
        if (mapping != null) {
            val path = pathById(mapping.pathId)
            if (path != null) {
                val targetLevel = mapLegacyRungToGraphLevel(
                    legacyLevel = job.level,
                    entryLevel = mapping.entryRoleLevel,
                    maxGraphLevel = path.maxLevel
                )
                val role = selectRoleAtLevel(path, targetLevel, mapping.preferredBranchId)
                if (role != null) {
                    val industry = industryById(path.industryId)
                    val branch = path.branchById(role.branchId)
                    return ResolvedLegacyRole(
                        industry = industry,
                        path = path,
                        role = role,
                        branch = branch,
                        isFallbackMapping = false
                    )
                }
            }
        }
        val fallbackPath = pathById(FALLBACK_PATH_ID) ?: allPaths().firstOrNull() ?: return null
        val fallbackRole = fallbackPath.roles.minByOrNull { role ->
            abs(resolveRoleSalary(fallbackPath, role, countryCode) - job.baseSalary)
        } ?: return null
        return ResolvedLegacyRole(
            industry = industryById(fallbackPath.industryId),
            path = fallbackPath,
            role = fallbackRole,
            branch = fallbackPath.branchById(fallbackRole.branchId),
            isFallbackMapping = true
        )
    }

    companion object {
        const val FALLBACK_PATH_ID = "general_operations"

        fun mapLegacyRungToGraphLevel(
            legacyLevel: Int,
            entryLevel: Int,
            maxGraphLevel: Int
        ): Int {
            val clampedRung = legacyLevel.coerceIn(1, 5)
            val clampedEntry = entryLevel.coerceIn(1, maxGraphLevel)
            if (clampedRung == 1) return clampedEntry
            if (clampedRung >= 5) return maxGraphLevel
            val span = (maxGraphLevel - clampedEntry).coerceAtLeast(0)
            val mapped = clampedEntry + ((clampedRung - 1) * span / 4.0).roundToInt()
            return mapped.coerceIn(clampedEntry, maxGraphLevel)
        }

        private fun selectRoleAtLevel(
            path: CareerPath,
            level: Int,
            preferredBranchId: String
        ): Role? {
            val atLevel = path.rolesAtLevel(level)
            if (atLevel.isEmpty()) return path.roles.minByOrNull { abs(it.level - level) }
            return atLevel.firstOrNull { it.branchId == preferredBranchId }
                ?: atLevel.firstOrNull { it.branchId.startsWith(preferredBranchId.substringBefore('_')) }
                ?: atLevel.firstOrNull { it.branchId == "specialist" }
                ?: atLevel.firstOrNull()
        }
    }
}

internal object CareerGraphJsonLoader {
    val json: Json = Json { ignoreUnknownKeys = true }

    val ASSET_FILES = listOf(
        "industries.json",
        "career_paths_part1.json",
        "career_paths_part2.json",
        "legacy_job_mapping.json"
    )

    fun decodeFromReaders(readText: (String) -> String?): CareerGraphData {
        val industries = readText("data/careers/industries.json")
            ?.let { json.decodeFromString<IndustryCatalogFile>(it).industries }
            .orEmpty()
        val pathsPart1 = readText("data/careers/career_paths_part1.json")
            ?.let { json.decodeFromString<CareerPathListFile>(it).paths }
            .orEmpty()
        val pathsPart2 = readText("data/careers/career_paths_part2.json")
            ?.let { json.decodeFromString<CareerPathListFile>(it).paths }
            .orEmpty()
        val legacyMappings = readText("data/careers/legacy_job_mapping.json")
            ?.let { json.decodeFromString<LegacyMappingListFile>(it).mappings }
            .orEmpty()
        return CareerGraphData(
            industries = industries,
            paths = pathsPart1 + pathsPart2,
            legacyMappings = legacyMappings
        )
    }
}

class InMemoryCareerGraphCatalog(private val data: CareerGraphData) : CareerGraphCatalog {
    private val industriesById = data.industries.associateBy { it.id }
    private val pathsById = data.paths.associateBy { it.id }
    private val rolesById = data.paths.flatMap { it.roles }.associateBy { it.id }
    private val mappingsByJobId = data.legacyMappings.associateBy { it.jobId }

    override fun allIndustries(): List<Industry> = data.industries
    override fun allPaths(): List<CareerPath> = data.paths
    override fun allLegacyMappings(): List<LegacyJobMapping> = data.legacyMappings
    override fun industryById(id: String): Industry? = industriesById[id]
    override fun pathById(id: String): CareerPath? = pathsById[id]
    override fun roleById(roleId: String): Role? = rolesById[roleId]
    override fun mappingForJobId(jobId: String): LegacyJobMapping? =
        mappingsByJobId[jobId.substringBefore('@')]
}

/**
 * Pure-Kotlin / JVM fallback catalog loading from disk (`src/main/assets/` or `app/src/main/assets/`)
 * or classpath resources so unit tests and headless simulations run without Android Context.
 */
object DefaultCareerGraphCatalog : CareerGraphCatalog {
    private val delegate: CareerGraphCatalog by lazy {
        val data = CareerGraphJsonLoader.decodeFromReaders { relativePath ->
            readAssetFromDiskOrClasspath(relativePath)
        }
        InMemoryCareerGraphCatalog(data)
    }

    override fun allIndustries(): List<Industry> = delegate.allIndustries()
    override fun allPaths(): List<CareerPath> = delegate.allPaths()
    override fun allLegacyMappings(): List<LegacyJobMapping> = delegate.allLegacyMappings()
    override fun industryById(id: String): Industry? = delegate.industryById(id)
    override fun pathById(id: String): CareerPath? = delegate.pathById(id)
    override fun roleById(roleId: String): Role? = delegate.roleById(roleId)
    override fun mappingForJobId(jobId: String): LegacyJobMapping? = delegate.mappingForJobId(jobId)

    private fun readAssetFromDiskOrClasspath(relativePath: String): String? {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath"),
            File("../app/src/main/assets/$relativePath")
        )
        for (file in candidates) {
            if (file.isFile) {
                return file.readText()
            }
        }
        return DefaultCareerGraphCatalog::class.java.classLoader
            ?.getResourceAsStream(relativePath)
            ?.bufferedReader()
            ?.use { it.readText() }
    }
}

@Singleton
class AssetCareerGraphRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : CareerGraphCatalog {
    private val delegate: CareerGraphCatalog by lazy {
        val data = CareerGraphJsonLoader.decodeFromReaders { relativePath ->
            runCatching {
                context.assets.open(relativePath).bufferedReader().use { it.readText() }
            }.getOrNull()
        }
        val resolved = if (data.paths.isEmpty()) {
            CareerGraphData(
                industries = DefaultCareerGraphCatalog.allIndustries(),
                paths = DefaultCareerGraphCatalog.allPaths(),
                legacyMappings = DefaultCareerGraphCatalog.allLegacyMappings()
            )
        } else {
            data
        }
        InMemoryCareerGraphCatalog(resolved)
    }

    override fun allIndustries(): List<Industry> = delegate.allIndustries()
    override fun allPaths(): List<CareerPath> = delegate.allPaths()
    override fun allLegacyMappings(): List<LegacyJobMapping> = delegate.allLegacyMappings()
    override fun industryById(id: String): Industry? = delegate.industryById(id)
    override fun pathById(id: String): CareerPath? = delegate.pathById(id)
    override fun roleById(roleId: String): Role? = delegate.roleById(roleId)
    override fun mappingForJobId(jobId: String): LegacyJobMapping? = delegate.mappingForJobId(jobId)
}
