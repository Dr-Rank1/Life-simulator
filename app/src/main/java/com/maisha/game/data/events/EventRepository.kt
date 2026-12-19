// app/src/main/java/com/maisha/game/data/events/EventRepository.kt
package com.maisha.game.data.events

import android.content.Context
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.LifeEventList
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.ContentComfortSettings
import com.maisha.game.domain.ContentSafetyCatalog
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.domain.EducationEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.RelationshipEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.PoliticsEngine
import com.maisha.game.domain.SkillEngine
import com.maisha.game.domain.SocialMediaEngine
import com.maisha.game.domain.TargetRoleResolver
import com.maisha.game.domain.hasBestFriend
import com.maisha.game.domain.hasChild
import com.maisha.game.domain.hasEnemy
import com.maisha.game.domain.hasFriend
import com.maisha.game.domain.hasMixedHeritageChild
import com.maisha.game.domain.hasMixedHeritageContext
import com.maisha.game.domain.hasPet
import com.maisha.game.domain.hasSpouse
import com.maisha.game.domain.isMarried
import com.maisha.game.util.LocaleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Serializable
data class LocalizedEventOutcomeOverlay(
    val id: String? = null,
    val resultText: String? = null
)

@Serializable
data class LocalizedEventChoiceOverlay(
    val label: String? = null,
    val resultText: String? = null,
    val outcomeResultTexts: List<String>? = null,
    val outcomes: List<LocalizedEventOutcomeOverlay>? = null
)

@Serializable
data class LocalizedEventOverlay(
    val id: String,
    val text: String? = null,
    val choices: List<LocalizedEventChoiceOverlay>? = null
)

@Serializable
data class LocalizedEventOverlayPack(
    val events: List<LocalizedEventOverlay> = emptyList()
)

@Singleton
class EventRepository private constructor(
    private val financeEngine: FinanceEngine,
    private val assetContext: Context?,
    private val testEvents: List<LifeEvent>?,
    private val testOverlaysByLang: Map<String, Map<String, LocalizedEventOverlay>> = emptyMap()
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        financeEngine: FinanceEngine
    ) : this(financeEngine, context, null, emptyMap())

    private val json = Json { ignoreUnknownKeys = true }

    private val allEvents: List<LifeEvent> by lazy {
        when {
            testEvents != null -> testEvents
            assetContext != null -> loadAllFromAssets(assetContext)
            else -> emptyList()
        }
    }

    private val eventsById: Map<String, LifeEvent> by lazy {
        allEvents.associateBy { it.id }
    }

    /** Pre-indexed by age so [getEligibleEvents] skips scanning the full pool each age-up. */
    private val eventsByAge: Array<List<LifeEvent>> by lazy {
        buildAgeIndex(allEvents)
    }

    /** Lazy cache of event translation overlays keyed by normalized UI language code. */
    private val overlaysByLang = ConcurrentHashMap<String, Map<String, LocalizedEventOverlay>>()

    fun findById(eventId: String): LifeEvent? = eventsById[eventId]

    fun findLocalizedById(
        eventId: String,
        languageCode: String = LocaleManager.currentLanguageCode(),
        character: Character? = null
    ): LifeEvent? {
        val raw = findById(eventId) ?: return null
        return resolveFlavorForCharacter(raw, character, languageCode)
    }

    fun allRawEvents(): List<LifeEvent> = allEvents

    fun overlayForLanguage(languageCode: String): Map<String, LocalizedEventOverlay> {
        val normalized = LocaleManager.normalizeLanguageCode(languageCode)
        if (normalized == LocaleManager.LANG_EN) return emptyMap()
        return overlaysByLang.getOrPut(normalized) {
            loadOverlaysForLanguage(normalized)
        }
    }

    fun localizeEventForLanguage(
        event: LifeEvent,
        languageCode: String = LocaleManager.currentLanguageCode()
    ): LifeEvent {
        val overlay = overlayForLanguage(languageCode)[event.id] ?: return event
        val translatedText = overlay.text?.takeIf { it.isNotBlank() } ?: event.text
        val overlayChoices = overlay.choices
        val mergedChoices = if (overlayChoices.isNullOrEmpty()) {
            event.choices
        } else {
            event.choices.mapIndexed { idx, baseChoice ->
                val choiceOverlay = overlayChoices.getOrNull(idx) ?: return@mapIndexed baseChoice
                val translatedOutcomes = if (baseChoice.outcomes.isEmpty()) {
                    baseChoice.outcomes
                } else {
                    baseChoice.outcomes.mapIndexed { oIdx, baseOutcome ->
                        val outcomeText = choiceOverlay.outcomeResultTexts
                            ?.getOrNull(oIdx)
                            ?.takeIf { it.isNotBlank() }
                            ?: baseOutcome.id?.let { outcomeId ->
                                choiceOverlay.outcomes?.firstOrNull { it.id == outcomeId }?.resultText
                            }?.takeIf { it.isNotBlank() }
                            ?: choiceOverlay.outcomes?.getOrNull(oIdx)?.resultText?.takeIf { it.isNotBlank() }
                        if (outcomeText != null) baseOutcome.copy(resultText = outcomeText) else baseOutcome
                    }
                }
                baseChoice.copy(
                    label = choiceOverlay.label?.takeIf { it.isNotBlank() } ?: baseChoice.label,
                    resultText = choiceOverlay.resultText?.takeIf { it.isNotBlank() } ?: baseChoice.resultText,
                    outcomes = translatedOutcomes
                )
            }
        }
        return event.copy(
            text = translatedText,
            choices = mergedChoices
        )
    }

    private fun loadOverlaysForLanguage(languageCode: String): Map<String, LocalizedEventOverlay> {
        val testMap = testOverlaysByLang[languageCode]
        if (testMap != null) return testMap
        val context = assetContext ?: return emptyMap()
        val overlayDir = "data/events_$languageCode"
        val availableFiles = runCatching { context.assets.list(overlayDir)?.toSet().orEmpty() }.getOrDefault(emptySet())
        if (availableFiles.isEmpty()) return emptyMap()
        val merged = LinkedHashMap<String, LocalizedEventOverlay>()
        for (basePath in ALL_EVENT_ASSET_PATHS) {
            val fileName = basePath.substringAfterLast('/')
            if (fileName !in availableFiles) continue
            val overlayPath = "$overlayDir/$fileName"
            val parsed = runCatching {
                context.assets.open(overlayPath).bufferedReader().use { reader ->
                    json.decodeFromString<LocalizedEventOverlayPack>(reader.readText()).events
                }
            }.getOrNull() ?: continue
            for (item in parsed) {
                if (item.id.isNotBlank()) {
                    merged[item.id] = item
                }
            }
        }
        return merged
    }

    private val loadMutex = Mutex()

    @Volatile
    private var isLoaded = false

    /**
     * Parses JSON event files and builds the age index off the main thread.
     * Safe to call multiple times; subsequent calls are no-ops.
     */
    suspend fun ensureLoaded() {
        if (isLoaded) return
        loadMutex.withLock {
            if (!isLoaded) {
                withContext(Dispatchers.Default) {
                    eventsByAge.size
                }
                isLoaded = true
            }
        }
    }

    fun isLoaded(): Boolean = isLoaded

    private fun buildAgeIndex(events: List<LifeEvent>): Array<List<LifeEvent>> {
        if (events.isEmpty()) return arrayOf(emptyList())
        val maxAge = events.maxOf { it.maxAge }.coerceAtLeast(DEFAULT_MAX_AGE)
        return Array(maxAge + 1) { age ->
            events.filter { age in it.minAge..it.maxAge }
        }
    }

    private fun loadAllFromAssets(context: Context): List<LifeEvent> =
        ALL_EVENT_ASSET_PATHS.flatMap { loadEventsFromAsset(context, it) }

    private fun loadEventsFromAsset(context: Context, path: String): List<LifeEvent> {
        val inputStream = context.assets.open(path)
        val jsonString = inputStream.bufferedReader().use { it.readText() }
        return json.decodeFromString<LifeEventList>(jsonString).events
    }

    fun getEligibleEvents(
        age: Int,
        usedIds: Set<String>,
        character: Character? = null,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        languageCode: String = LocaleManager.currentLanguageCode()
    ): List<LifeEvent> =
        getRawEligibleEvents(age, usedIds, character, contentComfort)
            .mapNotNull { event -> resolveFlavorForCharacter(event, character, languageCode) }

    /**
     * Picks up to [count] weighted random eligible events and interpolates flavor ONLY for the
     * selected events (avoiding regex interpolation across hundreds of non-selected candidates).
     */
    fun pickRandomEligibleEvents(
        age: Int,
        usedIds: Set<String>,
        character: Character? = null,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        count: Int = 1,
        random: Random = Random.Default,
        languageCode: String = LocaleManager.currentLanguageCode()
    ): List<LifeEvent> {
        if (count <= 0) return emptyList()
        val rawEligible = getRawEligibleEvents(age, usedIds, character, contentComfort)
        if (rawEligible.isEmpty()) return emptyList()
        val remaining = rawEligible.toMutableList()
        val resolved = ArrayList<LifeEvent>(count)
        while (resolved.size < count && remaining.isNotEmpty()) {
            val picked = pickRandomEvent(remaining, character, random) ?: break
            remaining.remove(picked)
            resolveFlavorForCharacter(picked, character, languageCode)?.let { resolved.add(it) }
        }
        return resolved
    }

    private fun getRawEligibleEvents(
        age: Int,
        usedIds: Set<String>,
        character: Character? = null,
        contentComfort: ContentComfortSettings = ContentComfortSettings()
    ): List<LifeEvent> {
        val ageCandidates = eventsByAge.getOrElse(age) {
            allEvents.filter { age in it.minAge..it.maxAge }
        }
        return ageCandidates.filter { event ->
            (ONE_TIME_TAG !in event.tags || event.id !in usedIds) &&
                SCHEDULED_ONLY_TAG !in event.tags &&
                ContentSafetyCatalog.isEventAllowed(event, contentComfort) &&
                passesPrerequisiteEventGate(event, usedIds, character) &&
                EducationEngine.EXAM_SYSTEM_TAG !in event.tags &&
                CareerEngine.CAREER_SYSTEM_TAG !in event.tags &&
                RelocationEngine.RELOCATION_SYSTEM_TAG !in event.tags &&
                PoliticsEngine.POLITICS_SYSTEM_TAG !in event.tags &&
                passesFinanceGate(event, character) &&
                passesRelationshipGate(event, character) &&
                passesPetGate(event, character) &&
                passesSocialMediaGate(event, character) &&
                passesSkillGate(event, character) &&
                passesBusinessGate(event, character) &&
                passesOfficeGate(event, character) &&
                passesCareerGate(event, character) &&
                passesMilitaryGate(event, character) &&
                passesVehicleGate(event, character) &&
                passesCountryGate(event, character) &&
                passesRelocationGate(event, character) &&
                passesExpatGate(event, character) &&
                passesHolidayGate(event, character) &&
                passesMixedHeritageGate(event, character) &&
                passesIncarcerationGate(event, character) &&
                passesEducationGate(event, character) &&
                passesTargetGate(event, character)
        }
    }

    /**
     * Resolves a due delayed consequence from [Character.pendingEvents] while respecting comfort
     * settings, country restriction, target availability, and one-time uniqueness.
     */
    fun resolveScheduledEvent(
        pending: PendingScheduledEvent,
        character: Character,
        usedIds: Set<String>,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        languageCode: String = LocaleManager.currentLanguageCode()
    ): LifeEvent? {
        val raw = findById(pending.eventId) ?: return null
        if (ONE_TIME_TAG in raw.tags && raw.id in usedIds) return null
        if (!ContentSafetyCatalog.isEventAllowed(raw, contentComfort)) return null
        if (!passesCountryGate(raw, character)) return null
        if (!passesTargetGate(raw, character)) return null
        return resolveFlavorForCharacter(raw, character, languageCode)
    }

    private fun passesTargetGate(event: LifeEvent, character: Character?): Boolean {
        val target = event.target ?: return true
        if (character == null) return false
        return TargetRoleResolver.hasTarget(character, target)
    }

    private fun resolveFlavorForCharacter(
        event: LifeEvent,
        character: Character?,
        languageCode: String = LocaleManager.currentLanguageCode()
    ): LifeEvent? {
        val localized = localizeEventForLanguage(event, languageCode)
        if (character == null) return localized
        if (FlavorInterpolator.HOLIDAY_TAG in localized.tags) {
            return FlavorInterpolator.resolveHolidayEvent(localized, character)
        }
        return FlavorInterpolator.resolveEvent(localized, character)
    }

    private fun passesHolidayGate(event: LifeEvent, character: Character?): Boolean {
        if (FlavorInterpolator.HOLIDAY_TAG !in event.tags) return true
        if (character == null) return false
        if (!CountryCatalog.hasHolidayEvents(character.countryCode)) return false
        val lastAge = character.lastHolidayAge ?: return true
        return character.age - lastAge >= HOLIDAY_COOLDOWN_YEARS
    }

    private fun passesMixedHeritageGate(event: LifeEvent, character: Character?): Boolean {
        val needsMixed = RelationshipEngine.REQUIRES_MIXED_HERITAGE_TAG in event.tags
        val needsMixedChild = RelationshipEngine.REQUIRES_MIXED_HERITAGE_CHILD_TAG in event.tags
        if (!needsMixed && !needsMixedChild) return true
        if (character == null) return false
        if (needsMixed && !character.hasMixedHeritageContext()) return false
        if (needsMixedChild && !character.hasMixedHeritageChild()) return false
        return true
    }

    private fun passesRelocationGate(event: LifeEvent, character: Character?): Boolean {
        if (RelocationEngine.REQUIRES_RELOCATION_TAG !in event.tags) return true
        if (character == null) return false
        return character.relocationCount > 0 || character.isLivingAbroad()
    }

    private fun passesExpatGate(event: LifeEvent, character: Character?): Boolean {
        if (RelocationEngine.REQUIRES_EXPAT_TAG !in event.tags &&
            RelocationEngine.REQUIRES_NON_CITIZEN_TAG !in event.tags
        ) {
            return true
        }
        if (character == null) return false
        return character.isLivingAbroad()
    }

    private fun passesCountryGate(event: LifeEvent, character: Character?): Boolean {
        val restriction = event.restrictedToCountry ?: return true
        if (character == null) return false
        return character.countryCode == restriction
    }

    private fun passesRelationshipGate(event: LifeEvent, character: Character?): Boolean {
        val hasRequirements = event.tags.any { it in RELATIONSHIP_REQUIREMENT_TAGS }
        if (RelationshipEngine.RELATIONSHIP_TAG !in event.tags && !hasRequirements) return true
        if (character == null) return false

        if (RelationshipEngine.REQUIRES_SPOUSE_TAG in event.tags && !character.hasSpouse()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_MARRIED_TAG in event.tags && !character.isMarried()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_CHILD_TAG in event.tags && !character.hasChild()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_PARENT_TAG in event.tags) {
            val hasParent = character.family.any {
                it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER
            }
            if (!hasParent) return false
        }
        if (RelationshipEngine.REQUIRES_CHILD_SCHOOL_AGE_TAG in event.tags) {
            val schoolAgeChild = character.family.any {
                it.relation == RelationType.CHILD && it.alive &&
                    it.age in CHILD_SCHOOL_MIN_AGE..CHILD_SCHOOL_MAX_AGE
            }
            if (!schoolAgeChild) return false
        }
        if (RelationshipEngine.REQUIRES_CHILD_TODDLER_TAG in event.tags) {
            val toddler = character.family.any {
                it.relation == RelationType.CHILD && it.alive &&
                    it.age in RelationshipEngine.CHILD_TODDLER_MIN_AGE..RelationshipEngine.CHILD_TODDLER_MAX_AGE
            }
            if (!toddler) return false
        }
        if (RelationshipEngine.REQUIRES_CHILD_PRIMARY_TAG in event.tags) {
            val primary = character.family.any {
                it.relation == RelationType.CHILD && it.alive &&
                    it.age in RelationshipEngine.CHILD_PRIMARY_MIN_AGE..RelationshipEngine.CHILD_PRIMARY_MAX_AGE
            }
            if (!primary) return false
        }
        if (RelationshipEngine.REQUIRES_CHILD_TEEN_TAG in event.tags) {
            val teen = character.family.any {
                it.relation == RelationType.CHILD && it.alive &&
                    it.age in RelationshipEngine.CHILD_TEEN_MIN_AGE..RelationshipEngine.CHILD_TEEN_MAX_AGE
            }
            if (!teen) return false
        }
        if (RelationshipEngine.REQUIRES_SINGLE_TAG in event.tags && character.hasSpouse()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_FRIEND_TAG in event.tags && !character.hasFriend()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_BEST_FRIEND_TAG in event.tags && !character.hasBestFriend()) {
            return false
        }
        if (RelationshipEngine.REQUIRES_ENEMY_TAG in event.tags && !character.hasEnemy()) {
            return false
        }
        return true
    }

    private fun passesPetGate(event: LifeEvent, character: Character?): Boolean {
        if (RelationshipEngine.REQUIRES_PET_TAG !in event.tags) return true
        if (character == null) return false
        return character.hasPet()
    }

    private fun passesSocialMediaGate(event: LifeEvent, character: Character?): Boolean {
        if (SocialMediaEngine.REQUIRES_SOCIAL_MEDIA_TAG !in event.tags) return true
        if (character == null) return false
        return character.socialMedia.hasAccount
    }

    private fun passesSkillGate(event: LifeEvent, character: Character?): Boolean {
        for (tag in event.tags) {
            val req = SkillEngine.parseSkillRequirementTag(tag) ?: continue
            if (character == null) return false
            val level = character.skills.find { it.type == req.first }?.level ?: 0
            if (level < req.second) return false
        }
        return true
    }

    private fun passesBusinessGate(event: LifeEvent, character: Character?): Boolean {
        if (BusinessEngine.REQUIRES_BUSINESS_TAG !in event.tags) return true
        if (character == null) return false
        return character.businesses.isNotEmpty()
    }

    private fun passesOfficeGate(event: LifeEvent, character: Character?): Boolean {
        if (PoliticsEngine.REQUIRES_OFFICE_TAG !in event.tags) return true
        if (character == null) return false
        return character.politics.currentOffice != null
    }

    private fun passesCareerGate(event: LifeEvent, character: Character?): Boolean {
        val career = character?.career
        val job = career?.currentJob
        if (CareerEngine.REQUIRES_JOB_TAG in event.tags && job == null) return false
        if ("requires_senior_level" in event.tags && (job?.level ?: 0) < 5) return false
        if ("requires_exec_level" in event.tags && (job?.level ?: 0) < 7) return false
        if ("requires_management" in event.tags &&
            (career == null || job == null || (career.branchId != "manager" && career.workplaceRoster.none { it.tier == com.maisha.game.data.model.TeamHierarchyTier.DIRECT_REPORT }))
        ) {
            return false
        }
        if ("requires_unemployed" in event.tags &&
            (career == null || career.isRetired || (!career.unemploymentState.isActive && career.unemploymentGapYears <= 0 && job != null))
        ) {
            return false
        }
        if ("requires_late_career" in event.tags && (character == null || character.career.isRetired || character.age < 50)) {
            return false
        }
        val emp = career?.currentEmployerId?.let { career.employersById[it] }
        if ("requires_employer_startup" in event.tags &&
            (emp == null || ((emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.MICRO && emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.SMALL) && emp.ageYears > 10 && emp.culture.growth < 65))
        ) {
            return false
        }
        if ("requires_employer_bureaucracy" in event.tags &&
            (emp == null || (emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.PUBLIC_BODY && emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.LARGE))
        ) {
            return false
        }
        if ("requires_employer_family" in event.tags &&
            (emp == null || emp.ageYears < 10 || (emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.MICRO && emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.SMALL && emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.MEDIUM))
        ) {
            return false
        }
        if ("requires_employer_multinational" in event.tags &&
            (emp == null || (emp.sizeBand != com.maisha.game.data.model.EmployerSizeBand.MULTINATIONAL && !(emp.sizeBand == com.maisha.game.data.model.EmployerSizeBand.LARGE && emp.culture.prestige >= 65)))
        ) {
            return false
        }
        for (tag in event.tags) {
            if (tag.startsWith("requires_industry_")) {
                val expected = tag.removePrefix("requires_industry_")
                if (career?.industryId?.equals(expected, ignoreCase = true) != true) return false
            } else if (tag.startsWith("requires_career_path_")) {
                val expected = tag.removePrefix("requires_career_path_")
                if (career?.pathId?.equals(expected, ignoreCase = true) != true) return false
            }
        }
        return true
    }

    private fun passesMilitaryGate(event: LifeEvent, character: Character?): Boolean {
        if (CareerEngine.REQUIRES_MILITARY_TAG !in event.tags) return true
        if (character == null) return false
        return character.career.currentJob?.isMilitary == true
    }

    private fun passesVehicleGate(event: LifeEvent, character: Character?): Boolean {
        if (CareerEngine.REQUIRES_VEHICLE_TAG !in event.tags) return true
        if (character == null) return false
        return character.assets.any {
            it.type == com.maisha.game.data.model.AssetType.CAR ||
                it.type == com.maisha.game.data.model.AssetType.MOTORBIKE
        }
    }

    private fun passesFinanceGate(event: LifeEvent, character: Character?): Boolean {
        if (FinanceEngine.FINANCE_TAG !in event.tags &&
            FinanceEngine.REQUIRES_RENTAL_TAG !in event.tags &&
            FinanceEngine.REQUIRES_PORTFOLIO_TAG !in event.tags
        ) {
            return true
        }
        if (character == null) return false
        if (FinanceEngine.REQUIRES_RENTAL_TAG in event.tags) {
            return financeEngine.ownsRentedProperty(character)
        }
        if (FinanceEngine.REQUIRES_PORTFOLIO_TAG in event.tags) {
            return financeEngine.hasPortfolio(character)
        }
        return financeEngine.meetsFinanceEventThreshold(character)
    }

    private fun passesIncarcerationGate(event: LifeEvent, character: Character?): Boolean {
        val requiresPrison = CrimeEngine.REQUIRES_INCARCERATED_TAG in event.tags
        val incarcerated = character?.criminalRecord?.currentlyIncarcerated == true
        return when {
            requiresPrison -> incarcerated
            incarcerated -> false
            else -> true
        }
    }

    private fun passesEducationGate(event: LifeEvent, character: Character?): Boolean {
        if ("education" !in event.tags) return true
        if (character == null) return false
        val stage = character.education.stage
        return stage == com.maisha.game.data.model.SchoolStage.PRIMARY ||
            stage == com.maisha.game.data.model.SchoolStage.SECONDARY ||
            stage == com.maisha.game.data.model.SchoolStage.UNIVERSITY
    }

    internal fun passesPrerequisiteEventGate(
        event: LifeEvent,
        usedIds: Set<String>,
        character: Character? = null
    ): Boolean {
        val reqEvent = event.requiresEvent
        if (!reqEvent.isNullOrBlank() && reqEvent !in usedIds) return false

        for (tag in event.tags) {
            when {
                tag.startsWith("requires_event_") -> {
                    if (tag.removePrefix("requires_event_") !in usedIds) return false
                }
                tag.startsWith("conflicts_with_event_") -> {
                    if (tag.removePrefix("conflicts_with_event_") in usedIds) return false
                }
                tag.startsWith("requires_flag_") -> {
                    val flag = tag.removePrefix("requires_flag_")
                    if (character == null || !character.hasConsequenceFlag(flag)) return false
                }
                tag.startsWith("conflicts_with_flag_") -> {
                    val flag = tag.removePrefix("conflicts_with_flag_")
                    if (character != null && character.hasConsequenceFlag(flag)) return false
                }
                tag.startsWith("requires_aptitude_") -> {
                    val apt = tag.removePrefix("requires_aptitude_")
                    if (character == null || !character.education.childhoodAptitude.name.equals(apt, ignoreCase = true)) return false
                }
                tag.startsWith("requires_passion_") -> {
                    val passion = tag.removePrefix("requires_passion_")
                    if (character == null || !character.education.childhoodAptitude.name.equals(passion, ignoreCase = true)) return false
                }
                tag.startsWith("requires_clique_") -> {
                    val clique = tag.removePrefix("requires_clique_")
                    if (character == null || !character.education.schoolClique.name.equals(clique, ignoreCase = true)) return false
                }
            }
        }
        return true
    }

    fun pickRandomEvent(
        eligible: List<LifeEvent>,
        character: Character? = null,
        random: Random = Random.Default
    ): LifeEvent? {
        if (eligible.isEmpty()) return null
        val weights = eligible.map { effectiveWeight(it, character) }
        val totalWeight = weights.sum()
        if (totalWeight <= 0) return eligible.random(random)
        var roll = random.nextInt(totalWeight)
        eligible.forEachIndexed { index, event ->
            roll -= weights[index]
            if (roll < 0) return event
        }
        return eligible.last()
    }

    /**
     * Karma biases event selection: high karma favors [POSITIVE_TAG], low karma favors [NEGATIVE_TAG].
     */
    fun effectiveWeight(event: LifeEvent, character: Character?): Int {
        val base = event.weight.coerceAtLeast(1)
        val karma = character?.stats?.karma ?: 50
        val positive = POSITIVE_TAG in event.tags
        val negative = NEGATIVE_TAG in event.tags
        val multiplier = when {
            karma > HIGH_KARMA_THRESHOLD && positive -> 1.5f
            karma > HIGH_KARMA_THRESHOLD && negative -> 0.65f
            karma < LOW_KARMA_THRESHOLD && negative -> 1.5f
            karma < LOW_KARMA_THRESHOLD && positive -> 0.65f
            else -> 1f
        }
        return (base * multiplier).toInt().coerceAtLeast(1)
    }

    companion object {
        val ALL_EVENT_ASSET_PATHS: List<String> = listOf(
            "data/events/starter_events.json",
            "data/events/education_events.json",
            "data/events/career_events.json",
            "data/events/finance_events.json",
            "data/events/relationship_events.json",
            "data/events/general_events.json",
            "data/events/midlife_events.json",
            "data/events/holiday_events.json",
            "data/events/crime_events.json",
            "data/events/wave3_events.json",
            "data/events/wave4_workplace_events.json",
            "data/events/career_modes_part1_events.json",
            "data/events/career_modes_part2_events.json",
            "data/events/career_country_events.json",
            "data/events/career_depth_events.json",
            "data/events/career_arcs_events.json",
            "data/events/wave4_hobbies_events.json",
            "data/events/wave4_side_hustle_events.json",
            "data/events/wave4_love_sex_events.json",
            "data/events/wave4_children_events.json",
            "data/events/wave4_crime_events.json",
            "data/events/school_life_events.json",
            "data/events/narrative_arcs_events.json",
            "data/events/wildcard_twists_events.json",
            "data/events/legacy_events.json",
            "data/events/wave5_consequences_events.json",
            "data/events/universal_wave5_events.json",
            "data/events/wave5_ke_events.json",
            "data/events/wave5_ng_events.json",
            "data/events/wave5_za_events.json",
            "data/events/wave5_eg_events.json",
            "data/events/wave5_in_events.json",
            "data/events/wave5_ph_events.json",
            "data/events/wave5_id_events.json",
            "data/events/wave5_br_events.json",
            "data/events/wave5_mx_events.json",
            "data/events/wave5_us_events.json",
            "data/events/wave5_ca_events.json",
            "data/events/wave5_gb_events.json",
            "data/events/wave5_fr_events.json",
            "data/events/wave5_de_events.json",
            "data/events/wave5_jp_events.json"
        )

        fun forTesting(
            financeEngine: FinanceEngine = FinanceEngine(),
            events: List<LifeEvent> = emptyList(),
            overlaysByLang: Map<String, Map<String, LocalizedEventOverlay>> = emptyMap()
        ): EventRepository = EventRepository(financeEngine, null, events, overlaysByLang)

        const val ONE_TIME_TAG = "one_time"
        const val SCHEDULED_ONLY_TAG = "scheduled_only"
        const val STUDY_EFFORT_TAG = "study_effort"
        const val WORK_EFFORT_TAG = "work_effort"
        const val POSITIVE_TAG = "positive"
        const val NEGATIVE_TAG = "negative"
        const val HIGH_KARMA_THRESHOLD = 80
        const val LOW_KARMA_THRESHOLD = 20
        private const val CHILD_SCHOOL_MIN_AGE = 5
        private const val CHILD_SCHOOL_MAX_AGE = 7
        private const val HOLIDAY_COOLDOWN_YEARS = 3
        private const val DEFAULT_MAX_AGE = 120

        private val RELATIONSHIP_REQUIREMENT_TAGS = setOf(
            RelationshipEngine.REQUIRES_SPOUSE_TAG,
            RelationshipEngine.REQUIRES_MARRIED_TAG,
            RelationshipEngine.REQUIRES_CHILD_TAG,
            RelationshipEngine.REQUIRES_PARENT_TAG,
            RelationshipEngine.REQUIRES_CHILD_SCHOOL_AGE_TAG,
            RelationshipEngine.REQUIRES_CHILD_TODDLER_TAG,
            RelationshipEngine.REQUIRES_CHILD_PRIMARY_TAG,
            RelationshipEngine.REQUIRES_CHILD_TEEN_TAG,
            RelationshipEngine.REQUIRES_SINGLE_TAG,
            RelationshipEngine.REQUIRES_FRIEND_TAG,
            RelationshipEngine.REQUIRES_BEST_FRIEND_TAG,
            RelationshipEngine.REQUIRES_ENEMY_TAG
        )
    }
}
