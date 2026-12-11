package com.maisha.game.ui.charactercreation

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.NamePool
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.remote.RandomNameService
import com.maisha.game.domain.FamilyGenerator
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.ScenarioPreset
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.domain.TraitEngine
import com.maisha.game.domain.WorldEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

enum class FamilyCircumstance(
    val titleRes: Int,
    val consequenceRes: Int
) {
    MODEST(
        titleRes = R.string.circumstance_modest_title,
        consequenceRes = R.string.circumstance_modest_consequence
    ),
    COMFORTABLE(
        titleRes = R.string.circumstance_comfortable_title,
        consequenceRes = R.string.circumstance_comfortable_consequence
    ),
    WEALTHY(
        titleRes = R.string.circumstance_wealthy_title,
        consequenceRes = R.string.circumstance_wealthy_consequence
    )
}

@Immutable
data class CharacterCreationUiState(
    val name: String = "",
    val hasUserEditedName: Boolean = false,
    val selectedGender: Gender = Gender.MALE,
    val selectedCountryCode: String = "US",
    val countrySearchQuery: String = "",
    val avatarConfig: AvatarConfig = AvatarConfig.DEFAULT.copy(facialHair = null, eyewear = null),
    val selectedArchetype: StartingStatArchetype? = StartingStatArchetype.BALANCED,
    val selectedScenario: ScenarioPreset = ScenarioPreset.CLASSIC_BALANCED,
    val selectedCircumstance: FamilyCircumstance = FamilyCircumstance.COMFORTABLE,
    val isCircumstanceRandom: Boolean = false,
    val selectedStats: Stats = StartingStatArchetype.BALANCED.buildInitialStats(),
    val selectedEraPreset: WorldEraPreset = WorldEraPreset.TODAY,
    val birthYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val creationRngSeed: Long = 0L,
    val creationRngDrawCount: Long = 0L,
    val startingTraits: List<String> = emptyList(),
    val traitRerollsRemaining: Int = 1,
    val nameError: String? = null,
    val isSaving: Boolean = false,
    val navigateToAvatarPicker: Boolean = false,
    val navigateToStatsPicker: Boolean = false,
    val navigateToLife: Boolean = false,
    val secondWindBonusLabel: String? = null,
    val legacyPerksSnapshot: LegacyPerksSnapshot = LegacyPerksSnapshot()
)

@HiltViewModel
class CharacterCreationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val characterRepository: CharacterRepository,
    private val autosaveCoordinator: SlotAutosaveCoordinator,
    private val familyGenerator: FamilyGenerator,
    private val metaBonusRepository: MetaBonusRepository,
    private val randomNameService: RandomNameService,
    private val worldEngine: WorldEngine
) : ViewModel() {

    constructor(
        context: Context,
        savedStateHandle: SavedStateHandle,
        characterRepository: CharacterRepository,
        autosaveCoordinator: SlotAutosaveCoordinator,
        familyGenerator: FamilyGenerator,
        metaBonusRepository: MetaBonusRepository,
        randomNameService: RandomNameService
    ) : this(
        context = context,
        savedStateHandle = savedStateHandle,
        characterRepository = characterRepository,
        autosaveCoordinator = autosaveCoordinator,
        familyGenerator = familyGenerator,
        metaBonusRepository = metaBonusRepository,
        randomNameService = randomNameService,
        worldEngine = WorldEngine()
    )

    private val slotId: Int = savedStateHandle.get<Int>("slotId")
        ?.takeIf { it in 0 until MAX_SLOTS }
        ?: 0

    private val _uiState = MutableStateFlow(
        run {
            val seed = GameRandom.randomNonZeroSeed()
            val rng = GameRandom.seeded(seed)
            val kRand = rng.asKotlinRandom()
            val defaultCountry = resolveDefaultCountryCode(rng)
            val defaultGender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
            val defaultName = NamePool.randomFullName(defaultGender, defaultCountry, kRand)
            val defaultAvatar = AvatarConfig.random(kRand).copy(facialHair = null, eyewear = null)
            val defaultArchetype = StartingStatArchetype.BALANCED
            val defaultStats = defaultArchetype.buildInitialStats()
            val defaultTraits = TraitEngine.rollStartingTraits(rng)
            CharacterCreationUiState(
                name = defaultName,
                hasUserEditedName = false,
                selectedGender = defaultGender,
                selectedCountryCode = defaultCountry,
                avatarConfig = defaultAvatar,
                selectedArchetype = defaultArchetype,
                selectedStats = defaultStats,
                creationRngSeed = seed,
                creationRngDrawCount = rng.drawCount,
                startingTraits = defaultTraits,
                traitRerollsRemaining = 1
            )
        }
    )
    val uiState: StateFlow<CharacterCreationUiState> = _uiState.asStateFlow()

    private var randomNameGeneration = 0

    init {
        viewModelScope.launch {
            metaBonusRepository.legacyPerksFlow.collect { perks ->
                _uiState.update { it.copy(legacyPerksSnapshot = perks) }
            }
        }
        viewModelScope.launch {
            val pendingBonus = metaBonusRepository.peekSecondWindBonus()
            if (pendingBonus != null) {
                _uiState.update {
                    it.copy(secondWindBonusLabel = secondWindBonusLabel(pendingBonus))
                }
            }
        }
    }

    fun onUnlockFamilyPerk(perkId: String) {
        viewModelScope.launch {
            metaBonusRepository.unlockPerk(perkId)
        }
    }

    fun onToggleFamilyPerk(perkId: String) {
        viewModelScope.launch {
            metaBonusRepository.toggleActivePerk(perkId)
        }
    }

    /**
     * Prefer the device locale country when it is in the 15-country roster;
     * otherwise pick a random roster country so Kenya is not always the default.
     */
    private fun resolveDefaultCountryCode(rng: GameRandom): String {
        val rosterCodes = CountryCatalog.all().map { it.code }
        val deviceCountry = Locale.getDefault().country.uppercase(Locale.US)
        if (deviceCountry in rosterCodes) return deviceCountry
        return rosterCodes[rng.nextInt(rosterCodes.size)]
    }

    fun filteredCountries() = CountryCatalog.search(_uiState.value.countrySearchQuery)

    fun onNameChange(name: String) {
        val trimmed = name.take(MAX_NAME_LENGTH)
        _uiState.update { it.copy(name = trimmed, hasUserEditedName = true, nameError = null) }
    }

    fun onGenderSelected(gender: Gender) {
        _uiState.update { state ->
            val rng = activeCreationRng(state)
            val newName = if (!state.hasUserEditedName) {
                NamePool.randomFullName(gender, state.selectedCountryCode, rng.asKotlinRandom())
            } else {
                state.name
            }
            state.copy(
                selectedGender = gender,
                name = newName,
                creationRngSeed = rng.seed,
                creationRngDrawCount = rng.drawCount
            )
        }
    }

    fun onCountrySelected(countryCode: String) {
        _uiState.update { state ->
            val rng = activeCreationRng(state)
            val newName = if (!state.hasUserEditedName) {
                NamePool.randomFullName(state.selectedGender, countryCode, rng.asKotlinRandom())
            } else {
                state.name
            }
            state.copy(
                selectedCountryCode = countryCode,
                name = newName,
                countrySearchQuery = "",
                creationRngSeed = rng.seed,
                creationRngDrawCount = rng.drawCount
            )
        }
    }

    fun onCountrySearchChange(query: String) {
        _uiState.update { it.copy(countrySearchQuery = query) }
    }

    fun onAvatarChange(config: AvatarConfig) {
        _uiState.update { it.copy(avatarConfig = config.copy(facialHair = null, eyewear = null)) }
    }

    fun onCycleAvatar() {
        _uiState.update { state ->
            val cur = state.avatarConfig
            val nextSkin = (cur.skinTone + 1) % AvatarConfig.SKIN_TONE_COUNT
            val nextHair = (cur.hairStyle + 1) % AvatarConfig.HAIR_STYLE_COUNT
            val nextColor = (cur.hairColor + 1) % AvatarConfig.HAIR_COLOR_COUNT
            state.copy(
                avatarConfig = cur.copy(
                    skinTone = nextSkin,
                    hairStyle = nextHair,
                    hairColor = nextColor,
                    facialHair = null,
                    eyewear = null
                )
            )
        }
    }

    fun onRandomName() {
        val state = _uiState.value
        val rng = activeCreationRng(state)
        val fallbackName = NamePool.randomFullName(state.selectedGender, state.selectedCountryCode, rng.asKotlinRandom())
        _uiState.update {
            it.copy(
                name = fallbackName,
                hasUserEditedName = false,
                nameError = null,
                creationRngSeed = rng.seed,
                creationRngDrawCount = rng.drawCount
            )
        }

        val requestId = ++randomNameGeneration
        viewModelScope.launch {
            val generated = randomNameService.fetchName(
                gender = state.selectedGender,
                countryCode = state.selectedCountryCode
            )
            if (requestId != randomNameGeneration) return@launch
            _uiState.update {
                it.copy(
                    name = generated.fullName.take(MAX_NAME_LENGTH),
                    hasUserEditedName = false,
                    nameError = null
                )
            }
        }
    }

    fun onRandomizeLife() {
        val seed = GameRandom.randomNonZeroSeed()
        val rng = GameRandom.seeded(seed)
        val kRand = rng.asKotlinRandom()
        val countries = CountryCatalog.all()
        val country = countries[rng.nextInt(countries.size)].code
        val gender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val name = NamePool.randomFullName(gender, country, kRand)
        val avatar = AvatarConfig.random(kRand).copy(facialHair = null, eyewear = null)
        val archetypes = StartingStatArchetype.entries
        val archetype = archetypes[rng.nextInt(archetypes.size)]
        val circumstances = FamilyCircumstance.entries
        val circumstance = circumstances[rng.nextInt(circumstances.size)]
        val stats = archetype.buildInitialStats()
        val rolledTraits = TraitEngine.rollStartingTraits(rng)
        _uiState.update {
            it.copy(
                selectedCountryCode = country,
                selectedGender = gender,
                name = name,
                hasUserEditedName = false,
                avatarConfig = avatar,
                selectedArchetype = archetype,
                selectedCircumstance = circumstance,
                isCircumstanceRandom = false,
                selectedStats = stats,
                creationRngSeed = seed,
                creationRngDrawCount = rng.drawCount,
                startingTraits = rolledTraits,
                traitRerollsRemaining = 1,
                countrySearchQuery = "",
                nameError = null
            )
        }
    }

    /** Consumes the single free starting-trait reroll when available. */
    fun onRerollTraits() {
        _uiState.update { state ->
            if (state.traitRerollsRemaining <= 0) return@update state
            val rng = activeCreationRng(state)
            val rerolled = TraitEngine.rollStartingTraits(
                rng = rng,
                excluded = state.startingTraits.toSet()
            )
            state.copy(
                startingTraits = rerolled,
                traitRerollsRemaining = (state.traitRerollsRemaining - 1).coerceAtLeast(0),
                creationRngSeed = rng.seed,
                creationRngDrawCount = rng.drawCount
            )
        }
    }

    fun onCircumstanceSelected(circumstance: FamilyCircumstance) {
        _uiState.update {
            it.copy(
                selectedCircumstance = circumstance,
                isCircumstanceRandom = false
            )
        }
    }

    fun onCircumstanceRandomSelected() {
        _uiState.update { state ->
            val rng = activeCreationRng(state)
            val entries = FamilyCircumstance.entries
            state.copy(
                selectedCircumstance = entries[rng.nextInt(entries.size)],
                isCircumstanceRandom = true,
                creationRngSeed = rng.seed,
                creationRngDrawCount = rng.drawCount
            )
        }
    }

    private fun activeCreationRng(state: CharacterCreationUiState): GameRandom {
        val seed = if (state.creationRngSeed != 0L) state.creationRngSeed else GameRandom.randomNonZeroSeed()
        return GameRandom.seeded(seed, state.creationRngDrawCount)
    }

    fun onArchetypeSelected(archetype: StartingStatArchetype) {
        _uiState.update {
            it.copy(
                selectedArchetype = archetype,
                selectedStats = archetype.buildInitialStats()
            )
        }
    }

    fun onContinueToAvatarPicker() {
        val trimmedName = _uiState.value.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = context.getString(R.string.error_name_required)) }
            return
        }
        _uiState.update { it.copy(navigateToAvatarPicker = true) }
    }

    fun onAvatarPickerNavigationHandled() {
        _uiState.update { it.copy(navigateToAvatarPicker = false) }
    }

    fun onContinueToStatsPicker() {
        _uiState.update { it.copy(navigateToStatsPicker = true) }
    }

    fun onStatsPickerNavigationHandled() {
        _uiState.update { it.copy(navigateToStatsPicker = false) }
    }

    fun onStatsChange(stats: Stats) {
        _uiState.update {
            it.copy(
                selectedArchetype = null,
                selectedStats = stats.copy(
                    // Keep these fixed for new life creation.
                    money = 0,
                    karma = 50
                )
            )
        }
    }

    fun onScenarioSelected(scenario: ScenarioPreset) {
        _uiState.update { it.copy(selectedScenario = scenario) }
    }

    fun onEraPresetSelected(preset: WorldEraPreset) {
        val baseYear = Calendar.getInstance().get(Calendar.YEAR)
        _uiState.update {
            it.copy(
                selectedEraPreset = preset,
                birthYear = preset.resolveBirthYear(baseYear)
            )
        }
    }

    fun onStartLife() {
        val state = _uiState.value
        val trimmedName = state.name.trim().ifEmpty {
            NamePool.randomFullName(state.selectedGender, state.selectedCountryCode)
        }
        if (slotId !in 0 until MAX_SLOTS) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val bonusStat = metaBonusRepository.consumeSecondWindBonus()
            val baseStats = state.selectedStats
            val stats = applySecondWindBonus(baseStats, bonusStat)
            val countryName = CountryCatalog.getCountry(state.selectedCountryCode).displayName
            val birthLog = context.getString(R.string.log_character_born, countryName)
            val birthRng = activeCreationRng(state)
            val initialTraits = state.startingTraits.ifEmpty {
                TraitEngine.rollStartingTraits(birthRng)
            }
            val resolvedCircumstance = if (state.isCircumstanceRandom) {
                val entries = FamilyCircumstance.entries
                entries[birthRng.nextInt(entries.size)]
            } else {
                state.selectedCircumstance
            }
            val initialWorld = worldEngine.initialWorldState(
                birthYear = state.birthYear,
                countryCode = state.selectedCountryCode,
                eraPreset = state.selectedEraPreset,
                rng = birthRng
            )
            val rawCharacter = Character(
                name = trimmedName,
                age = 0,
                gender = state.selectedGender,
                stats = stats,
                birthYear = state.birthYear,
                alive = true,
                countryCode = state.selectedCountryCode,
                birthCountryCode = state.selectedCountryCode,
                citizenships = listOf(state.selectedCountryCode),
                avatarConfig = state.avatarConfig,
                eventLog = listOf("── Age 0 ──", birthLog),
                family = familyGenerator.generateFamily(
                    characterAge = 0,
                    countryCode = state.selectedCountryCode,
                    rng = birthRng
                ),
                traits = initialTraits,
                rngSeed = birthRng.seed,
                rngDrawCount = birthRng.drawCount,
                worldState = initialWorld
            )
            val withCircumstance = applyFamilyCircumstance(resolvedCircumstance, rawCharacter)
            val withScenario = LifeArchetypeEngine.applyScenarioPreset(state.selectedScenario, withCircumstance)
            val character = FamilyPerkCatalog.applyStartingPerks(
                character = withScenario,
                perkIds = _uiState.value.legacyPerksSnapshot.activePerkIds,
                isNewFounderLife = true
            )
            autosaveCoordinator.saveImmediately(
                slotId = slotId,
                character = character,
                triggeredEventIds = emptySet(),
                captureBackupFromPreviousAge = false,
                clearExistingBackup = true
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    navigateToLife = true,
                    secondWindBonusLabel = null
                )
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(navigateToLife = false) }
    }

    private fun applyFamilyCircumstance(
        circumstance: FamilyCircumstance,
        character: Character
    ): Character = when (circumstance) {
        FamilyCircumstance.MODEST -> character.copy(
            stats = character.stats.copy(
                money = EconomyScaler.scaleAmount(500, character.countryCode),
                happiness = (character.stats.happiness - 2).coerceIn(0, 100)
            ),
            socialEcosystem = character.socialEcosystem.copy(
                familyHeritage = FamilyHeritageTag.HUMBLE_ROOTS
            ),
            eventLog = character.eventLog + context.getString(R.string.log_circumstance_modest)
        )
        FamilyCircumstance.COMFORTABLE -> character.copy(
            stats = character.stats.copy(
                money = EconomyScaler.scaleAmount(3_500, character.countryCode)
            ),
            finance = character.finance.copy(
                juniorTrustBalance = EconomyScaler.scaleAmount(8_000, character.countryCode)
            ),
            socialEcosystem = character.socialEcosystem.copy(
                familyHeritage = FamilyHeritageTag.HUMBLE_ROOTS,
                communityStandingScore = 54
            ),
            eventLog = character.eventLog + context.getString(R.string.log_circumstance_comfortable)
        )
        FamilyCircumstance.WEALTHY -> character.copy(
            stats = character.stats.copy(
                money = EconomyScaler.scaleAmount(15_000, character.countryCode),
                happiness = (character.stats.happiness + 4).coerceIn(0, 100)
            ),
            finance = character.finance.copy(
                juniorTrustBalance = EconomyScaler.scaleAmount(45_000, character.countryCode)
            ),
            socialEcosystem = character.socialEcosystem.copy(
                familyHeritage = FamilyHeritageTag.PROSPEROUS_DYNASTY,
                communityStandingScore = 72
            ),
            eventLog = character.eventLog + context.getString(R.string.log_circumstance_wealthy)
        )
    }

    private fun applySecondWindBonus(stats: Stats, bonusStat: String?): Stats {
        if (bonusStat == null) return stats
        val amount = MetaBonusRepository.SECOND_WIND_BONUS_AMOUNT
        return when (bonusStat) {
            MetaBonusRepository.STAT_HEALTH -> stats.copy(health = (stats.health + amount).coerceAtMost(100))
            MetaBonusRepository.STAT_HAPPINESS -> stats.copy(happiness = (stats.happiness + amount).coerceAtMost(100))
            MetaBonusRepository.STAT_SMARTS -> stats.copy(smarts = (stats.smarts + amount).coerceAtMost(100))
            MetaBonusRepository.STAT_LOOKS -> stats.copy(looks = (stats.looks + amount).coerceAtMost(100))
            else -> stats
        }
    }

    private fun secondWindBonusLabel(statKey: String): String = when (statKey) {
        MetaBonusRepository.STAT_HEALTH -> context.getString(R.string.second_wind_bonus_health)
        MetaBonusRepository.STAT_HAPPINESS -> context.getString(R.string.second_wind_bonus_happiness)
        MetaBonusRepository.STAT_SMARTS -> context.getString(R.string.second_wind_bonus_smarts)
        MetaBonusRepository.STAT_LOOKS -> context.getString(R.string.second_wind_bonus_looks)
        else -> context.getString(R.string.second_wind_bonus_random)
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}
