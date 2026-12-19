package com.maisha.game.domain

import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.RarityTier
import com.maisha.game.data.model.RelationType
import kotlinx.serialization.Serializable

@Serializable
enum class CollectionCategory {
    RIBBONS,
    TITLES,
    PORTRAIT_FRAMES,
    HEIRLOOMS,
    COUNTRIES,
    CAREERS,
    ENDINGS
}

data class PortraitFrameSpec(
    val id: String,
    val titleKey: String,
    val unlockHintKey: String,
    val rarity: RarityTier,
    val primaryColorHex: Long,
    val accentColorHex: Long
)

data class CollectionCatalogEntry(
    val id: String,
    val category: CollectionCategory,
    val labelKey: String = "",
    val fallbackLabel: String,
    val rarity: RarityTier = RarityTier.COMMON,
    val countryCode: String? = null
)

@Serializable
data class CollectionsSnapshot(
    val unlockedRibbonIds: Set<String> = emptySet(),
    val unlockedTitleKeys: Set<String> = emptySet(),
    val unlockedFrameIds: Set<String> = setOf(DailyStreakState.DEFAULT_FRAME_ID),
    val equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    val discoveredHeirloomIds: Set<String> = emptySet(),
    val livedCountryCodes: Set<String> = emptySet(),
    val heldCareerIds: Set<String> = emptySet(),
    val unlockedDeathCauses: Set<String> = emptySet()
)

data class CollectionEntryStatus(
    val entry: CollectionCatalogEntry,
    val unlocked: Boolean
)

data class CollectionCategorySummary(
    val category: CollectionCategory,
    val unlockedCount: Int,
    val totalCount: Int,
    val completionPercent: Int,
    val items: List<CollectionEntryStatus>
)

data class CollectionsSummary(
    val totalUnlocked: Int,
    val totalPossible: Int,
    val overallPercent: Int,
    val equippedFrameId: String,
    val categories: List<CollectionCategorySummary>
)

/**
 * Pure-Kotlin global progression catalog aggregating all 7 player-wide collection tracks:
 * ribbons, life archetype titles, cosmetic portrait frames, heirlooms, countries lived in,
 * careers held, and endings by cause of death.
 */
object CollectionsCatalog {

    val PORTRAIT_FRAMES: List<PortraitFrameSpec> = listOf(
        PortraitFrameSpec(
            id = DailyStreakState.DEFAULT_FRAME_ID,
            titleKey = "frame_classic",
            unlockHintKey = "frame_hint_starter",
            rarity = RarityTier.COMMON,
            primaryColorHex = 0xFFCBD5E1,
            accentColorHex = 0xFF64748B
        ),
        PortraitFrameSpec(
            id = "frame_sunrise_brass",
            titleKey = "frame_sunrise_brass",
            unlockHintKey = "frame_hint_streak_3",
            rarity = RarityTier.UNCOMMON,
            primaryColorHex = 0xFFF59E0B,
            accentColorHex = 0xFFEA580C
        ),
        PortraitFrameSpec(
            id = "frame_kente_gold",
            titleKey = "frame_kente_gold",
            unlockHintKey = "frame_hint_streak_7",
            rarity = RarityTier.RARE,
            primaryColorHex = 0xFFD97706,
            accentColorHex = 0xFF047857
        ),
        PortraitFrameSpec(
            id = "frame_cobalt_star",
            titleKey = "frame_cobalt_star",
            unlockHintKey = "frame_hint_streak_14",
            rarity = RarityTier.EPIC,
            primaryColorHex = 0xFF2563EB,
            accentColorHex = 0xFF38BDF8
        ),
        PortraitFrameSpec(
            id = "frame_jade_dynasty",
            titleKey = "frame_jade_dynasty",
            unlockHintKey = "frame_hint_dynasty_3",
            rarity = RarityTier.EPIC,
            primaryColorHex = 0xFF059669,
            accentColorHex = 0xFFFBBF24
        ),
        PortraitFrameSpec(
            id = "frame_eternal_flame",
            titleKey = "frame_eternal_flame",
            unlockHintKey = "frame_hint_streak_30",
            rarity = RarityTier.LEGENDARY,
            primaryColorHex = 0xFFE11D48,
            accentColorHex = 0xFFF59E0B
        ),
        PortraitFrameSpec(
            id = "frame_bronze",
            titleKey = "frame_bronze",
            unlockHintKey = "frame_hint_bronze",
            rarity = RarityTier.COMMON,
            primaryColorHex = 0xFFB45309,
            accentColorHex = 0xFFFDBA74
        ),
        PortraitFrameSpec(
            id = "frame_silver",
            titleKey = "frame_silver",
            unlockHintKey = "frame_hint_silver",
            rarity = RarityTier.UNCOMMON,
            primaryColorHex = 0xFF94A3B8,
            accentColorHex = 0xFFE2E8F0
        ),
        PortraitFrameSpec(
            id = "frame_gold",
            titleKey = "frame_gold",
            unlockHintKey = "frame_hint_gold",
            rarity = RarityTier.RARE,
            primaryColorHex = 0xFFF59E0B,
            accentColorHex = 0xFFFEF08A
        ),
        PortraitFrameSpec(
            id = "frame_laurel",
            titleKey = "frame_laurel",
            unlockHintKey = "frame_hint_laurel",
            rarity = RarityTier.EPIC,
            primaryColorHex = 0xFF15803D,
            accentColorHex = 0xFFFBBF24
        ),
        PortraitFrameSpec(
            id = "frame_family_crest",
            titleKey = "frame_family_crest",
            unlockHintKey = "frame_hint_family_crest",
            rarity = RarityTier.LEGENDARY,
            primaryColorHex = 0xFF7C3AED,
            accentColorHex = 0xFFFBBF24
        )
    )

    val TITLE_KEYS: List<String> = listOf(
        "archetype_scholar",
        "archetype_builder",
        "archetype_public_servant",
        "archetype_globetrotter",
        "archetype_patriarch",
        "archetype_artist",
        "archetype_athlete",
        "archetype_reformed",
        "archetype_model_citizen",
        "archetype_elder",
        "archetype_everyday",
        "archetype_healer",
        "archetype_counsel"
    )

    val WEEKLY_RIBBON_KEYS: List<String> = listOf(
        "ribbon_healer",
        "ribbon_counsel",
        "ribbon_guardian",
        "ribbon_architect",
        "ribbon_redemption",
        "ribbon_valedictorian",
        "ribbon_hustler",
        "ribbon_investor"
    )

    val DAILY_RIBBON_KEYS: List<String> = listOf(
        "ribbon_daily_contender",
        "ribbon_daily_devotee",
        "ribbon_daily_legend"
    )

    fun entriesFor(category: CollectionCategory): List<CollectionCatalogEntry> = when (category) {
        CollectionCategory.RIBBONS -> {
            val lifeRibbons = LifeRibbon.entries.map { ribbon ->
                CollectionCatalogEntry(
                    id = ribbon.name,
                    category = CollectionCategory.RIBBONS,
                    labelKey = ribbon.titleKey,
                    fallbackLabel = ribbon.name.lowercase().replace('_', ' '),
                    rarity = when (ribbon) {
                        LifeRibbon.LOADED, LifeRibbon.FAME_ICON, LifeRibbon.SAINT -> RarityTier.RARE
                        LifeRibbon.MEDIOCRE -> RarityTier.COMMON
                        else -> RarityTier.UNCOMMON
                    }
                )
            }
            val weeklyRibbons = WEEKLY_RIBBON_KEYS.map { key ->
                CollectionCatalogEntry(
                    id = key,
                    category = CollectionCategory.RIBBONS,
                    labelKey = key,
                    fallbackLabel = key.removePrefix("ribbon_"),
                    rarity = RarityTier.RARE
                )
            }
            val dailyRibbons = DAILY_RIBBON_KEYS.mapIndexed { idx, key ->
                CollectionCatalogEntry(
                    id = key,
                    category = CollectionCategory.RIBBONS,
                    labelKey = key,
                    fallbackLabel = key.removePrefix("ribbon_"),
                    rarity = when (idx) {
                        0 -> RarityTier.UNCOMMON
                        1 -> RarityTier.RARE
                        else -> RarityTier.LEGENDARY
                    }
                )
            }
            lifeRibbons + weeklyRibbons + dailyRibbons
        }

        CollectionCategory.TITLES -> TITLE_KEYS.map { key ->
            CollectionCatalogEntry(
                id = key,
                category = CollectionCategory.TITLES,
                labelKey = key,
                fallbackLabel = key.removePrefix("archetype_").replace('_', ' '),
                rarity = when (key) {
                    "archetype_everyday", "archetype_elder" -> RarityTier.COMMON
                    "archetype_public_servant", "archetype_healer", "archetype_counsel" -> RarityTier.RARE
                    else -> RarityTier.UNCOMMON
                }
            )
        }

        CollectionCategory.PORTRAIT_FRAMES -> PORTRAIT_FRAMES.map { frame ->
            CollectionCatalogEntry(
                id = frame.id,
                category = CollectionCategory.PORTRAIT_FRAMES,
                labelKey = frame.titleKey,
                fallbackLabel = frame.id.removePrefix("frame_").replace('_', ' '),
                rarity = frame.rarity
            )
        }

        CollectionCategory.HEIRLOOMS -> {
            val namesById = AssetCatalog.getHeirloomAssets().associate { it.id to it.name }
            HeirloomLoreCatalog.SPECS.map { spec ->
                CollectionCatalogEntry(
                    id = spec.catalogId,
                    category = CollectionCategory.HEIRLOOMS,
                    labelKey = spec.catalogId,
                    fallbackLabel = namesById[spec.catalogId]
                        ?: spec.catalogId.removePrefix("heirloom_").replace('_', ' '),
                    rarity = RarityTier.RARE
                )
            }
        }

        CollectionCategory.COUNTRIES -> CountryCatalog.all().map { country ->
            CollectionCatalogEntry(
                id = country.code,
                category = CollectionCategory.COUNTRIES,
                labelKey = "",
                fallbackLabel = country.displayName,
                rarity = RarityTier.COMMON,
                countryCode = country.code
            )
        }

        CollectionCategory.CAREERS -> {
            val tracks = CareerTrack.entries
                .filter { it != CareerTrack.NONE }
                .map { track ->
                    CollectionCatalogEntry(
                        id = "track_${track.name}",
                        category = CollectionCategory.CAREERS,
                        labelKey = "collection_track_${track.name.lowercase()}",
                        fallbackLabel = track.name.lowercase().replace('_', ' '),
                        rarity = RarityTier.RARE
                    )
                }
            val jobs = JobPool.universalJobsList.map { job ->
                CollectionCatalogEntry(
                    id = job.id,
                    category = CollectionCategory.CAREERS,
                    labelKey = "",
                    fallbackLabel = job.title,
                    rarity = when {
                        job.requiredLicense != null || job.baseSalary >= 1_500_000 -> RarityTier.EPIC
                        job.requiredTrade != null || job.baseSalary >= 700_000 -> RarityTier.RARE
                        job.isMilitary || job.baseSalary >= 350_000 -> RarityTier.UNCOMMON
                        else -> RarityTier.COMMON
                    }
                )
            }
            tracks + jobs
        }

        CollectionCategory.ENDINGS -> DeathCause.entries.map { cause ->
            CollectionCatalogEntry(
                id = cause.name,
                category = CollectionCategory.ENDINGS,
                labelKey = "collection_ending_${cause.name.lowercase()}",
                fallbackLabel = cause.name.lowercase().replace('_', ' '),
                rarity = when (cause) {
                    DeathCause.OLD_AGE -> RarityTier.COMMON
                    DeathCause.ILLNESS -> RarityTier.UNCOMMON
                    DeathCause.ACCIDENT -> RarityTier.RARE
                    DeathCause.HEALTH_FAILURE -> RarityTier.UNCOMMON
                }
            )
        }
    }

    fun frameSpecOrDefault(frameId: String?): PortraitFrameSpec =
        PORTRAIT_FRAMES.find { it.id == frameId } ?: PORTRAIT_FRAMES.first()

    /**
     * Merges discoveries observed from [character] into [existing] without losing
     * any prior global unlocks.
     */
    fun captureFromCharacter(
        existing: CollectionsSnapshot,
        character: Character,
        netWorth: Int,
        deathCause: DeathCause? = null,
        earnedRibbonIds: Set<String> = emptySet(),
        dailyCosmeticIds: Set<String> = emptySet()
    ): CollectionsSnapshot {
        val nextCountries = buildSet {
            addAll(existing.livedCountryCodes)
            if (character.countryCode != "XX") add(character.countryCode)
            if (character.birthCountryCode != "XX") add(character.birthCountryCode)
            addAll(character.relocationHistory.filter { it != "XX" })
        }

        val nextCareers = buildSet {
            addAll(existing.heldCareerIds)
            character.career.currentJob?.id?.substringBefore('@')?.let { add(it) }
            character.career.jobHistory.forEach { title ->
                JobPool.jobs.find { it.title.equals(title, ignoreCase = true) }?.id?.let { add(it) }
            }
            if (character.career.careerTrack != CareerTrack.NONE) {
                add("track_${character.career.careerTrack.name}")
            }
        }

        val nextHeirlooms = buildSet {
            addAll(existing.discoveredHeirloomIds)
            character.assets
                .filter { it.isHeirloom || it.type == AssetType.HEIRLOOM }
                .mapNotNull { HeirloomLoreCatalog.specForAsset(it)?.catalogId }
                .forEach { add(it) }
        }

        val nextRibbons = buildSet {
            addAll(existing.unlockedRibbonIds)
            addAll(earnedRibbonIds)
            addAll(dailyCosmeticIds.filter { it.startsWith("ribbon_") })
            if (!character.alive) {
                add(LifeArchetypeEngine.evaluateRibbon(character, netWorth).name)
            }
        }

        val nextTitles = buildSet {
            addAll(existing.unlockedTitleKeys)
            if (!character.alive || character.age >= 18) {
                add(LifeArchetypeEngine.resolveTitleKey(character, netWorth))
            }
        }

        val nextFrames = buildSet {
            addAll(existing.unlockedFrameIds)
            add(DailyStreakState.DEFAULT_FRAME_ID)
            add("frame_bronze")
            addAll(dailyCosmeticIds.filter { it.startsWith("frame_") })
            if (netWorth >= 100_000 || nextCareers.size >= 2 || nextCountries.size >= 2) {
                add("frame_silver")
            }
            if (netWorth >= 500_000 || nextRibbons.size >= 3) {
                add("frame_gold")
            }
            if (character.age >= 65 || nextCareers.size >= 4) {
                add("frame_laurel")
            }
            if (character.generationNumber >= 2) {
                add("frame_family_crest")
            }
            if (character.generationNumber >= 3 || nextHeirlooms.size >= 5) {
                add("frame_jade_dynasty")
            }
        }

        val nextEndings = buildSet {
            addAll(existing.unlockedDeathCauses)
            if (!character.alive && deathCause != null) {
                add(deathCause.name)
            }
        }

        return existing.copy(
            unlockedRibbonIds = nextRibbons,
            unlockedTitleKeys = nextTitles,
            unlockedFrameIds = nextFrames,
            discoveredHeirloomIds = nextHeirlooms,
            livedCountryCodes = nextCountries,
            heldCareerIds = nextCareers,
            unlockedDeathCauses = nextEndings
        )
    }

    fun summarize(snapshot: CollectionsSnapshot): CollectionsSummary {
        val categorySummaries = CollectionCategory.entries.map { category ->
            val unlockedSet = when (category) {
                CollectionCategory.RIBBONS -> snapshot.unlockedRibbonIds
                CollectionCategory.TITLES -> snapshot.unlockedTitleKeys
                CollectionCategory.PORTRAIT_FRAMES -> snapshot.unlockedFrameIds + DailyStreakState.DEFAULT_FRAME_ID
                CollectionCategory.HEIRLOOMS -> snapshot.discoveredHeirloomIds
                CollectionCategory.COUNTRIES -> snapshot.livedCountryCodes
                CollectionCategory.CAREERS -> snapshot.heldCareerIds
                CollectionCategory.ENDINGS -> snapshot.unlockedDeathCauses
            }
            val entries = entriesFor(category)
            val statuses = entries.map { entry ->
                CollectionEntryStatus(entry = entry, unlocked = entry.id in unlockedSet)
            }
            val unlockedCount = statuses.count { it.unlocked }
            val totalCount = statuses.size
            val percent = if (totalCount == 0) 0 else ((unlockedCount * 100f) / totalCount).toInt().coerceIn(0, 100)
            CollectionCategorySummary(
                category = category,
                unlockedCount = unlockedCount,
                totalCount = totalCount,
                completionPercent = percent,
                items = statuses
            )
        }
        val totalUnlocked = categorySummaries.sumOf { it.unlockedCount }
        val totalPossible = categorySummaries.sumOf { it.totalCount }
        val overallPercent = if (totalPossible == 0) 0 else ((totalUnlocked * 100f) / totalPossible).toInt().coerceIn(0, 100)
        return CollectionsSummary(
            totalUnlocked = totalUnlocked,
            totalPossible = totalPossible,
            overallPercent = overallPercent,
            equippedFrameId = snapshot.equippedFrameId,
            categories = categorySummaries
        )
    }
}
