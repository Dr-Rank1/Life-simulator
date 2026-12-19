package com.maisha.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class RoleBranchKind {
    CORE,
    SPECIALISATION,
    SPECIALIST_IC,
    MANAGEMENT,
    EXECUTIVE
}

@Serializable
data class Industry(
    val id: String,
    val titleKey: String,
    val defaultTitle: String,
    val worldSector: WorldJobSector,
    val baseSalaryKenya: Int,
    val agingCompetencyTags: List<String> = emptyList()
)

@Serializable
data class RoleBranch(
    val id: String,
    val titleKey: String,
    val defaultTitle: String,
    val parentBranchId: String? = null,
    val forkAtLevel: Int = 5,
    val kind: RoleBranchKind = RoleBranchKind.CORE
)

@Serializable
data class Role(
    val id: String,
    val pathId: String,
    val titleKey: String,
    val defaultTitle: String,
    val level: Int,
    val branchId: String = "core",
    val salaryMultiplier: Double,
    val requiredEducation: SchoolStage = SchoolStage.SECONDARY,
    val requiredMajors: List<UniversityMajor> = emptyList(),
    val requiredLicense: CareerLicense? = null,
    val requiredTrade: TradeCertificate? = null,
    val skillBypass: SkillType? = null,
    val minSkillLevel: Int = 0,
    val minFollowers: Int = 0,
    val requiresDrivingLicense: Boolean = false,
    val isMilitary: Boolean = false,
    val requiredCompetencies: Map<String, Int> = emptyMap(),
    val minExperienceYears: Int = 0,
    val allowedCountries: List<String> = emptyList(),
    val allowedLateralRoleIds: List<String> = emptyList(),
    val nextRoleIds: List<String> = emptyList()
)

@Serializable
data class CareerPath(
    val id: String,
    val industryId: String,
    val titleKey: String,
    val defaultTitle: String,
    val jobLadderFamily: String,
    val baseSalaryKenya: Int,
    val maxLevel: Int = 9,
    val allowedCountries: List<String> = emptyList(),
    val legacyJobIds: List<String> = emptyList(),
    val jobModeId: JobModeId? = null,
    val branches: List<RoleBranch> = emptyList(),
    val roles: List<Role> = emptyList()
) {
    fun rolesAtLevel(level: Int): List<Role> = roles.filter { it.level == level }
    fun roleById(roleId: String): Role? = roles.firstOrNull { it.id == roleId }
    fun branchById(branchId: String): RoleBranch? = branches.firstOrNull { it.id == branchId }
}

@Serializable
data class LegacyJobMapping(
    val jobId: String,
    val pathId: String,
    val entryRoleLevel: Int = 1,
    val preferredBranchId: String = "core"
)

@Serializable
data class IndustryCatalogFile(
    val industries: List<Industry> = emptyList()
)

@Serializable
data class CareerPathListFile(
    val paths: List<CareerPath> = emptyList()
)

@Serializable
data class LegacyMappingListFile(
    val mappings: List<LegacyJobMapping> = emptyList()
)

@Serializable
data class CareerGraphData(
    val industries: List<Industry> = emptyList(),
    val paths: List<CareerPath> = emptyList(),
    val legacyMappings: List<LegacyJobMapping> = emptyList()
)
