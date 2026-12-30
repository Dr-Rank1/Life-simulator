// app/src/main/java/com/maisha/game/ui/summary/LifeSummaryViewModel.kt (modified — share card data)
package com.maisha.game.ui.summary

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.ads.AdFrequencyController
import com.maisha.game.ads.SessionAdTracker
import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DAILY_SLOT_ID
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.SavedGame
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.relationshipTierFor
import com.maisha.game.data.model.RelationshipTier
import com.maisha.game.data.remote.LeaderboardIds
import com.maisha.game.data.remote.PlayGamesService
import com.maisha.game.domain.AchievementEngine
import com.maisha.game.domain.DailyLifeEngine
import com.maisha.game.domain.DailyLifeScoreResult
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.DeathCause
import com.maisha.game.domain.FamilyCrestResolver
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameEngine
import com.maisha.game.domain.LegacyEngine
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.MilestonePin
import com.maisha.game.domain.MortalityEngine
import com.maisha.game.ui.components.LifeArchetypeStrings
import com.maisha.game.ui.main.EducationFormatter
import com.maisha.game.ui.avatar.resolveCharacterOutfitStyle
import com.maisha.game.ui.share.ShareAchievementBadge
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.share.ShareCardTemplate
import com.maisha.game.ui.share.achievementEmoji
import com.maisha.game.util.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.pickRandom

@Immutable
data class LifeSummaryNumbers(
    val yearsLived: Int = 0,
    val peakNetWorth: Int = 0,
    val jobsHeld: Int = 0,
    val childrenCount: Int = 0,
    val milestonesCount: Int = 0,
    val achievementsUnlocked: Int = 0
)

@Immutable
data class LifeSummaryUiState(
    val isLoading: Boolean = true,
    val character: Character? = null,
    val deathCauseLabel: String = "",
    val deathFlavorText: String = "",
    val epitaphText: String = "",
    val legacyStamp: String = "",
    val chapterTitle: String = "",
    val netWorth: Int = 0,
    val careerRecap: String = "",
    val educationRecap: String = "",
    val spouseRecap: String = "",
    val closestBondRecap: String = "",
    val childrenCount: Int = 0,
    val eventHighlights: List<String> = emptyList(),
    val highlights: List<LifeHighlight> = emptyList(),
    val milestonePins: List<MilestonePin> = emptyList(),
    val lifeCurve: List<LifeCurvePoint> = emptyList(),
    val summaryNumbers: LifeSummaryNumbers = LifeSummaryNumbers(),
    val showSecondWindButton: Boolean = false,
    val secondWindMessage: String? = null,
    val lifeArchetypeLabel: String = "",
    val ribbon: com.maisha.game.domain.LifeRibbon = com.maisha.game.domain.LifeRibbon.MEDIOCRE,
    val navigateToSlotPicker: Boolean = false,
    val showRewardedAd: Boolean = false,
    val showAchievementsCarryOverTip: Boolean = false,
    val shareCardData: ShareCardData? = null,
    val selectedShareTemplate: ShareCardTemplate = ShareCardTemplate.TOMBSTONE,
    val shareDarkTheme: Boolean = true,
    val showSharePreview: Boolean = false,
    val isShareCapturing: Boolean = false,
    val shareErrorMessage: String? = null,
    val eligibleHeirs: List<com.maisha.game.data.model.Person> = emptyList(),
    val heirPreviews: List<com.maisha.game.domain.HeirCandidatePreview> = emptyList(),
    val showHeirSelection: Boolean = false,
    val selectedHeir: com.maisha.game.data.model.Person? = null,
    val showLegacyConfirmation: Boolean = false,
    val navigateToLife: Boolean = false,
    val slotId: Int = 0,
    val isAdFree: Boolean = false,
    val legacyPointsEarned: Int = 0,
    val legacyPerksSnapshot: LegacyPerksSnapshot = LegacyPerksSnapshot(),
    val isDailyLife: Boolean = false,
    val dailyDayNumber: Int = 0,
    val dailyScoreResult: DailyLifeScoreResult? = null,
    val dailyPersonalBest: Int = 0,
    val dailyPersonalBestDay: Int = 0,
    val dailyIsNewPersonalBest: Boolean = false,
    val dailyStreakCount: Int = 0,
    val dailyUsedWeeklyFreeze: Boolean = false,
    val dailyBaseLegacyPoints: Int = 0,
    val dailyDoubleRewardClaimed: Boolean = false,
    val dailyUnlockedCosmeticIds: List<String> = emptyList(),
    val dailyShareText: String? = null,
    val dailyLeaderboardSubmitted: Boolean = false,
    val dailyRewardMessage: String? = null,
    val rewardAdPurpose: SummaryRewardAdPurpose = SummaryRewardAdPurpose.SECOND_WIND,
    val equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    val deathCause: DeathCause = DeathCause.OLD_AGE,
    val yearsSinceDeath: Int = 0,
    /** True while the install is in its welcome window; banners stay hidden until it ends. */
    val adsGraceActive: Boolean = true
)

enum class SummaryRewardAdPurpose {
    SECOND_WIND,
    DOUBLE_DAILY
}

@HiltViewModel
class LifeSummaryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val characterRepository: CharacterRepository,
    private val autosaveCoordinator: SlotAutosaveCoordinator,
    private val financeEngine: FinanceEngine,
    private val mortalityEngine: MortalityEngine,
    private val sessionAdTracker: SessionAdTracker,
    private val metaBonusRepository: MetaBonusRepository,
    private val settingsRepository: SettingsRepository,
    private val achievementRepository: AchievementRepository,
    private val legacyEngine: LegacyEngine,
    private val achievementEngine: AchievementEngine,
    private val gameEngine: GameEngine,
    private val playGamesService: PlayGamesService,
    private val adFrequencyController: AdFrequencyController,
    private val dailyLifeRepository: DailyLifeRepository,
    private val collectionsRepository: CollectionsRepository
) : ViewModel() {

    constructor(
        context: Context,
        savedStateHandle: SavedStateHandle,
        characterRepository: CharacterRepository,
        autosaveCoordinator: SlotAutosaveCoordinator,
        financeEngine: FinanceEngine,
        mortalityEngine: MortalityEngine,
        sessionAdTracker: SessionAdTracker,
        metaBonusRepository: MetaBonusRepository,
        settingsRepository: SettingsRepository,
        achievementRepository: AchievementRepository,
        legacyEngine: LegacyEngine,
        achievementEngine: AchievementEngine,
        gameEngine: GameEngine
    ) : this(
        context = context,
        savedStateHandle = savedStateHandle,
        characterRepository = characterRepository,
        autosaveCoordinator = autosaveCoordinator,
        financeEngine = financeEngine,
        mortalityEngine = mortalityEngine,
        sessionAdTracker = sessionAdTracker,
        metaBonusRepository = metaBonusRepository,
        settingsRepository = settingsRepository,
        achievementRepository = achievementRepository,
        legacyEngine = legacyEngine,
        achievementEngine = achievementEngine,
        gameEngine = gameEngine,
        playGamesService = PlayGamesService(),
        adFrequencyController = AdFrequencyController(metaBonusRepository),
        dailyLifeRepository = DailyLifeRepository(context),
        collectionsRepository = CollectionsRepository(context)
    )

    private val slotId: Int = savedStateHandle.get<Int>("slotId")
        ?.takeIf { it in 0 until MAX_SLOTS || it == DAILY_SLOT_ID }
        ?: 0

    private val _uiState = MutableStateFlow(LifeSummaryUiState())
    val uiState: StateFlow<LifeSummaryUiState> = _uiState.asStateFlow()
    private var submittedLeaderboardForLife = false

    init {
        viewModelScope.launch {
            val grace = runCatching { adFrequencyController.isNewPlayerGraceActive() }.getOrDefault(true)
            _uiState.update { it.copy(adsGraceActive = grace) }
        }
        viewModelScope.launch {
            settingsRepository.isAdFree.collect { adFree ->
                _uiState.update { it.copy(isAdFree = adFree) }
            }
        }
        viewModelScope.launch {
            metaBonusRepository.legacyPerksFlow.collect { perks ->
                _uiState.update { it.copy(legacyPerksSnapshot = perks) }
            }
        }
        viewModelScope.launch {
            val isDaily = slotId == DAILY_SLOT_ID
            val loadResult = if (isDaily) {
                val daily = dailyLifeRepository.getRunForToday()
                if (daily != null) {
                    SavedGameLoadResult.Success(
                        SavedGame(
                            character = daily.character,
                            triggeredEventIds = daily.triggeredEventIds,
                            lastSavedAtMillis = daily.savedAtMillis
                        )
                    )
                } else {
                    SavedGameLoadResult.NotFound
                }
            } else {
                characterRepository.loadGame(slotId)
            }
            when (val result = loadResult) {
                is SavedGameLoadResult.Success -> {
                    val character = result.game.character
                    if (character.alive) {
                        _uiState.update {
                            it.copy(isLoading = false, navigateToSlotPicker = true)
                        }
                        return@launch
                    }

                    val cause = mortalityEngine.parseDeathCause(character) ?: DeathCause.OLD_AGE
                    val calendarYearsElapsed = (
                        java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) -
                            (character.birthYear + character.age)
                        ).coerceAtLeast(0)
                    val realHoursElapsed = if (result.game.lastSavedAtMillis > 0L) {
                        ((System.currentTimeMillis() - result.game.lastSavedAtMillis) / 3_600_000L)
                            .toInt()
                            .coerceAtLeast(0)
                    } else {
                        0
                    }
                    val yearsSinceDeath = (calendarYearsElapsed + realHoursElapsed).coerceIn(0, 30)
                    val highlights = character.eventLog
                        .filter { !it.startsWith("::DEATH:") }
                        .take(5)
                    val seenTips = settingsRepository.getSeenTipsSnapshot()
                    val showAchievementsTip =
                        OnboardingTips.FIRST_DEATH_ACHIEVEMENTS !in seenTips
                    val netWorth = financeEngine.calculateNetWorth(character)
                    val deathLabel = mortalityEngine.gentleCauseLabel(cause)
                    val achievementProgress = achievementRepository.getProgressSnapshot()
                    val epitaphKey = LifeArchetypeEngine.resolveEpitaphKey(character, netWorth)
                    val legacyStampKey = LifeArchetypeEngine.resolveLegacyStampKey(character, netWorth)
                    val chapterKey = LifeArchetypeEngine.resolveChapterKey(character, netWorth)
                    val epitaphText = context.getString(LifeArchetypeStrings.epitaphStringRes(epitaphKey))
                    val legacyStamp = context.getString(
                        LifeArchetypeStrings.legacyStampStringRes(legacyStampKey),
                        character.generationNumber.coerceAtLeast(1)
                    )
                    val chapterTitle = context.getString(LifeArchetypeStrings.chapterStringRes(chapterKey))
                    val ribbon = LifeArchetypeEngine.evaluateRibbon(character, netWorth)
                    val lifeCurve = LifeArchetypeEngine.buildLifeCurve(character, netWorth)
                    val milestonePins = LifeArchetypeEngine.extractMilestonePins(character)
                    val scoredHighlights = LifeArchetypeEngine.scoreLifeHighlights(
                        character = character,
                        netWorth = netWorth,
                        maxCount = 5
                    )
                    val unlockedIds = achievementProgress
                        .filter { progress -> progress.unlocked }
                        .map { progress -> progress.achievementId }
                    val peakNetWorth = maxOf(
                        netWorth,
                        character.yearSnapshots.maxOfOrNull { it.netWorth } ?: netWorth
                    )
                    val distinctCareers = (
                        character.career.jobHistory + listOfNotNull(character.career.currentJob?.title)
                        ).distinct().size + character.businesses.size
                    val childCount = character.family.count { person ->
                        person.relation == RelationType.CHILD
                    }
                    val summaryNumbers = LifeSummaryNumbers(
                        yearsLived = character.age,
                        peakNetWorth = peakNetWorth,
                        jobsHeld = distinctCareers,
                        childrenCount = childCount,
                        milestonesCount = character.unlockedMilestoneIds.size,
                        achievementsUnlocked = unlockedIds.size
                    )
                    val isDaily = slotId == DAILY_SLOT_ID
                    collectionsRepository.recordFromCharacter(
                        character = character,
                        netWorth = netWorth,
                        deathCause = cause
                    )
                    val equippedFrameId = collectionsRepository.equippedFrameIdFlow.first()
                    var dailyOutcomeScore: DailyLifeScoreResult? = null
                    var dailyDayNum = 0
                    var dailyBest = 0
                    var dailyBestDay = 0
                    var dailyNewBest = false
                    var dailyStreakCount = 0
                    var dailyFreezeUsed = false
                    var dailyBaseLp = 0
                    var dailyDoubleClaimed = false
                    var dailyCosmetics: List<String> = emptyList()
                    var dailyShare: String? = null
                    if (isDaily) {
                        val outcome = dailyLifeRepository.recordDailyCompletion(character, netWorth)
                        val latestRun = dailyLifeRepository.getRunForToday()
                        val latestStreak = dailyLifeRepository.getStreakSnapshot()
                        dailyDayNum = outcome.dayNumber
                        dailyOutcomeScore = latestRun?.lifeScore ?: outcome.score
                        dailyBest = latestStreak.bestScore
                        dailyBestDay = latestStreak.bestScoreDayNumber
                        dailyNewBest = latestRun?.isNewPersonalBest ?: outcome.isNewPersonalBest
                        dailyStreakCount = latestStreak.currentStreak
                        dailyFreezeUsed = latestRun?.usedWeeklyFreeze ?: outcome.usedWeeklyFreeze
                        dailyBaseLp = latestRun?.legacyPointsAwarded ?: outcome.legacyPointsAwarded
                        dailyDoubleClaimed = latestRun?.doubleRewardClaimed == true
                        dailyCosmetics = latestRun?.unlockedCosmeticIdsThisRun
                            ?.ifEmpty { outcome.newlyUnlockedCosmetics.map { it.id } }
                            ?: emptyList()
                        dailyShare = DailyLifeEngine.buildDailyShareText(
                            dayNumber = dailyDayNum,
                            age = character.age,
                            score = dailyOutcomeScore.totalScore
                        )
                    } else {
                        val earnedLpStandard = FamilyPerkCatalog.calculateLegacyPointsEarned(character, netWorth)
                        val deathSignature = "${character.name}:${character.birthYear}:${character.generationNumber}:${character.age}"
                        metaBonusRepository.recordDeathLegacyProgress(
                            deathAwardKey = deathSignature,
                            pointsEarned = earnedLpStandard,
                            generationsSustained = legacyEngine.generationsSustainedScore(character)
                        )
                    }
                    val earnedLp = if (isDaily) {
                        dailyBaseLp
                    } else {
                        FamilyPerkCatalog.calculateLegacyPointsEarned(character, netWorth)
                    }
                    val updatedPerks = metaBonusRepository.getLegacyPerksSnapshot()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            slotId = slotId,
                            character = character,
                            legacyPointsEarned = earnedLp,
                            legacyPerksSnapshot = updatedPerks,
                            deathCauseLabel = deathLabel,
                            deathFlavorText = mortalityEngine.deathFlavorText(character),
                            epitaphText = epitaphText,
                            legacyStamp = legacyStamp,
                            chapterTitle = chapterTitle,
                            netWorth = netWorth,
                            careerRecap = buildCareerRecap(character),
                            educationRecap = EducationFormatter.formatHighestEducation(
                                character.education,
                                context.resources
                            ),
                            spouseRecap = buildSpouseRecap(character),
                            closestBondRecap = buildClosestBondRecap(character),
                            childrenCount = childCount,
                            eventHighlights = highlights,
                            highlights = scoredHighlights,
                            milestonePins = milestonePins,
                            lifeCurve = lifeCurve,
                            summaryNumbers = summaryNumbers,
                            lifeArchetypeLabel = context.getString(
                                stringResForArchetype(
                                    LifeArchetypeEngine.resolveTitleKey(character, netWorth)
                                )
                            ),
                            ribbon = ribbon,
                            showSecondWindButton = if (isDaily) false else sessionAdTracker.canShowSecondWindOffer(),
                            showAchievementsCarryOverTip = showAchievementsTip,
                            shareCardData = buildShareCardData(
                                character = character,
                                deathCauseLabel = deathLabel,
                                deathCause = cause,
                                yearsSinceDeath = yearsSinceDeath,
                                netWorth = netWorth,
                                unlockedAchievementIds = unlockedIds,
                                ribbon = ribbon,
                                epitaph = epitaphText,
                                legacyStamp = legacyStamp,
                                curvePoints = lifeCurve,
                                milestonePins = milestonePins,
                                highlights = scoredHighlights,
                                equippedFrameId = equippedFrameId
                            ),
                            deathCause = cause,
                            yearsSinceDeath = yearsSinceDeath,
                            equippedFrameId = equippedFrameId,
                            eligibleHeirs = if (isDaily) emptyList() else legacyEngine.eligibleHeirs(character),
                            heirPreviews = if (isDaily) emptyList() else legacyEngine.previewHeirCandidates(character),
                            isDailyLife = isDaily,
                            dailyDayNumber = dailyDayNum,
                            dailyScoreResult = dailyOutcomeScore,
                            dailyPersonalBest = dailyBest,
                            dailyPersonalBestDay = dailyBestDay,
                            dailyIsNewPersonalBest = dailyNewBest,
                            dailyStreakCount = dailyStreakCount,
                            dailyUsedWeeklyFreeze = dailyFreezeUsed,
                            dailyBaseLegacyPoints = dailyBaseLp,
                            dailyDoubleRewardClaimed = dailyDoubleClaimed,
                            dailyUnlockedCosmeticIds = dailyCosmetics,
                            dailyShareText = dailyShare
                        )
                    }
                }
                SavedGameLoadResult.Corrupted, SavedGameLoadResult.NotFound -> {
                    _uiState.update {
                        it.copy(isLoading = false, navigateToSlotPicker = true)
                    }
                }
            }
        }
    }

    fun onShareMyLifeClicked() {
        _uiState.update {
            it.copy(showSharePreview = true, shareErrorMessage = null)
        }
    }

    fun onSelectShareTemplate(template: ShareCardTemplate) {
        _uiState.update {
            it.copy(selectedShareTemplate = template)
        }
    }

    fun onToggleShareDarkTheme(darkTheme: Boolean) {
        _uiState.update {
            it.copy(shareDarkTheme = darkTheme)
        }
    }

    fun onDismissSharePreview() {
        if (_uiState.value.isShareCapturing) return
        _uiState.update { it.copy(showSharePreview = false) }
    }

    fun onShareCapturingStarted() {
        _uiState.update { it.copy(isShareCapturing = true, shareErrorMessage = null) }
    }

    fun onShareCompleted() {
        _uiState.update {
            it.copy(isShareCapturing = false, showSharePreview = false)
        }
    }

    fun onShareFailed(message: String) {
        _uiState.update {
            it.copy(isShareCapturing = false, shareErrorMessage = message)
        }
    }

    fun onDismissShareError() {
        _uiState.update { it.copy(shareErrorMessage = null) }
    }

    fun onWatchSecondWind() {
        if (!sessionAdTracker.canShowSecondWindOffer()) return
        _uiState.update {
            it.copy(
                showRewardedAd = true,
                rewardAdPurpose = SummaryRewardAdPurpose.SECOND_WIND
            )
        }
    }

    fun onWatchDoubleDailyReward() {
        val state = _uiState.value
        if (!state.isDailyLife || state.dailyDoubleRewardClaimed || state.dailyBaseLegacyPoints <= 0) return
        _uiState.update {
            it.copy(
                showRewardedAd = true,
                rewardAdPurpose = SummaryRewardAdPurpose.DOUBLE_DAILY,
                dailyRewardMessage = null
            )
        }
    }

    fun onRewardedAdEarned() {
        when (_uiState.value.rewardAdPurpose) {
            SummaryRewardAdPurpose.SECOND_WIND -> onSecondWindRewardEarned()
            SummaryRewardAdPurpose.DOUBLE_DAILY -> onDoubleDailyRewardEarned()
        }
    }

    fun onRewardedAdDismissedNoReward() {
        when (_uiState.value.rewardAdPurpose) {
            SummaryRewardAdPurpose.SECOND_WIND -> onSecondWindDismissedNoReward()
            SummaryRewardAdPurpose.DOUBLE_DAILY -> _uiState.update {
                it.copy(dailyRewardMessage = context.getString(R.string.msg_rewarded_ad_unavailable))
            }
        }
    }

    fun onDoubleDailyRewardEarned() {
        adFrequencyController.recordRewardedAdCompleted()
        viewModelScope.launch {
            val extra = dailyLifeRepository.claimDoubleDailyReward()
            val updatedPerks = metaBonusRepository.getLegacyPerksSnapshot()
            _uiState.update {
                it.copy(
                    dailyDoubleRewardClaimed = it.dailyDoubleRewardClaimed || extra > 0,
                    legacyPerksSnapshot = updatedPerks,
                    legacyPointsEarned = it.legacyPointsEarned + extra,
                    dailyRewardMessage = if (extra > 0) {
                        context.getString(R.string.msg_daily_reward_doubled_fmt, extra)
                    } else {
                        it.dailyRewardMessage
                    }
                )
            }
        }
    }

    fun onDismissAchievementsTip() {
        viewModelScope.launch {
            settingsRepository.markTipSeen(OnboardingTips.FIRST_DEATH_ACHIEVEMENTS)
            _uiState.update { it.copy(showAchievementsCarryOverTip = false) }
        }
    }

    fun onRewardedAdHandled() {
        _uiState.update { it.copy(showRewardedAd = false) }
    }

    fun onSecondWindRewardEarned() {
        adFrequencyController.recordRewardedAdCompleted()
        viewModelScope.launch {
            val statKey = randomSecondWindStat()
            metaBonusRepository.setSecondWindBonus(statKey)
            sessionAdTracker.markSecondWindOfferUsed()
            val label = secondWindBonusLabel(statKey)
            _uiState.update {
                it.copy(
                    showSecondWindButton = false,
                    secondWindMessage = context.getString(R.string.msg_second_wind_earned, label)
                )
            }
        }
    }

    fun onSecondWindDismissedNoReward() {
        _uiState.update {
            it.copy(secondWindMessage = context.getString(R.string.msg_second_wind_no_bonus))
        }
    }

    fun onStartNewLife() {
        _uiState.update { it.copy(navigateToSlotPicker = true) }
    }

    fun onContinueLegacyClicked() {
        if (_uiState.value.eligibleHeirs.isEmpty()) return
        _uiState.update { it.copy(showHeirSelection = true) }
    }

    fun onHeirSelected(heir: com.maisha.game.data.model.Person) {
        _uiState.update {
            it.copy(selectedHeir = heir, showLegacyConfirmation = true)
        }
    }

    fun onDismissLegacyConfirmation() {
        _uiState.update {
            it.copy(showLegacyConfirmation = false, selectedHeir = null)
        }
    }

    fun onDismissHeirSelection() {
        _uiState.update {
            it.copy(
                showHeirSelection = false,
                showLegacyConfirmation = false,
                selectedHeir = null
            )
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

    fun submitGenerationsLeaderboardScore(activity: Activity) {
        if (submittedLeaderboardForLife) return
        val state = _uiState.value
        val character = state.character ?: return
        submittedLeaderboardForLife = true
        if (state.isDailyLife) {
            val dailyScore = state.dailyScoreResult?.totalScore?.toLong() ?: 0L
            val submitted = playGamesService.submitScore(activity, LeaderboardIds.DAILY_LIFE, dailyScore)
            _uiState.update { it.copy(dailyLeaderboardSubmitted = submitted) }
        } else {
            val score = legacyEngine.generationsSustainedScore(character).toLong()
            playGamesService.submitScore(activity, LeaderboardIds.GENERATIONS, score)
        }
    }

    fun onConfirmLegacyContinuation() {
        val deceased = _uiState.value.character ?: return
        val heir = _uiState.value.selectedHeir ?: return
        viewModelScope.launch {
            val activePerks = _uiState.value.legacyPerksSnapshot.activePerkIds
            val deceasedWithPerks = deceased.copy(activeFamilyPerkIds = activePerks)
            var legacyCharacter = legacyEngine.createLegacyCharacter(deceasedWithPerks, heir)
            legacyCharacter = gameEngine.applyLegacyFamilyMilestones(legacyCharacter)
            val progress = achievementRepository.getProgressSnapshot()
            val newlyUnlocked = achievementEngine.checkAchievements(legacyCharacter, progress)
            if (newlyUnlocked.isNotEmpty()) {
                achievementRepository.unlockAchievements(newlyUnlocked)
            }
            autosaveCoordinator.saveImmediately(
                slotId = slotId,
                character = legacyCharacter,
                triggeredEventIds = emptySet(),
                captureBackupFromPreviousAge = false,
                clearExistingBackup = true
            )
            _uiState.update {
                it.copy(
                    showHeirSelection = false,
                    showLegacyConfirmation = false,
                    selectedHeir = null,
                    navigateToLife = true
                )
            }
        }
    }

    fun onLifeNavigationHandled() {
        _uiState.update { it.copy(navigateToLife = false) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(navigateToSlotPicker = false) }
    }

    private fun buildShareCardData(
        character: Character,
        deathCauseLabel: String,
        deathCause: DeathCause = DeathCause.OLD_AGE,
        yearsSinceDeath: Int = 0,
        netWorth: Int,
        unlockedAchievementIds: List<String>,
        ribbon: com.maisha.game.domain.LifeRibbon,
        epitaph: String,
        legacyStamp: String,
        curvePoints: List<LifeCurvePoint>,
        milestonePins: List<MilestonePin>,
        highlights: List<LifeHighlight>,
        equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID
    ): ShareCardData {
        val (topStatLabel, topStatValue) = topStatForShare(character)
        val badges = unlockedAchievementIds
            .mapNotNull { id -> AchievementCatalog.byId(id) }
            .take(6)
            .map { achievement ->
                ShareAchievementBadge(
                    titleRes = achievement.titleRes,
                    emoji = achievementEmoji(achievement.iconName),
                    category = achievement.category
                )
            }
        val careerJobId = resolveCareerJobId(character)
        val topAsset = character.assets.maxByOrNull { it.currentValue }
        val topAssetType = topAsset?.type
        val topAssetSummary = topAsset?.name
        val careerHeadline = buildShareCareerHeadline(character)
        val keyFamily = selectKeyFamilyForMontage(character)
        return ShareCardData(
            characterName = character.name,
            avatarConfig = character.avatarConfig,
            birthYear = character.birthYear,
            deathYear = character.birthYear + character.age,
            ageAtDeath = character.age,
            countryCode = character.countryCode,
            deathCauseLabel = deathCauseLabel,
            topStatLabel = topStatLabel,
            topStatValue = topStatValue,
            netWorthFormatted = formatMoney(netWorth, character.countryCode),
            careerHeadline = careerHeadline,
            careerJobId = careerJobId,
            topAssetType = topAssetType,
            topAssetSummary = topAssetSummary,
            familySummary = buildShareFamilySummary(character),
            closestBondSummary = buildClosestBondRecap(character),
            legacySentence = buildLegacySentence(
                character = character,
                netWorthFormatted = formatMoney(netWorth, character.countryCode),
                careerHeadline = careerHeadline
            ),
            achievementBadges = badges,
            ribbon = ribbon,
            epitaph = epitaph,
            legacyStamp = legacyStamp,
            generationNumber = character.generationNumber.coerceAtLeast(1),
            curvePoints = curvePoints,
            milestonePins = milestonePins,
            highlights = highlights,
            ancestryHistory = character.ancestryHistory,
            keyFamilyMembers = keyFamily,
            crestSpec = FamilyCrestResolver.resolveForCharacter(character),
            frameId = equippedFrameId,
            backgroundPlateId = character.avatarConfig.backgroundPlateId ?: equippedFrameId,
            outfitStyle = resolveCharacterOutfitStyle(character),
            deathCause = deathCause,
            yearsSinceDeath = yearsSinceDeath
        )
    }

    private fun selectKeyFamilyForMontage(character: Character): List<com.maisha.game.data.model.Person> {
        val priority = listOf(
            RelationType.SPOUSE,
            RelationType.CHILD,
            RelationType.GRANDCHILD,
            RelationType.MOTHER,
            RelationType.FATHER,
            RelationType.SIBLING,
            RelationType.BEST_FRIEND,
            RelationType.FRIEND
        )
        return character.family
            .filter { it.relation != RelationType.ENEMY }
            .sortedWith(
                compareBy<com.maisha.game.data.model.Person> { person ->
                    val idx = priority.indexOf(person.relation)
                    if (idx >= 0) idx else priority.size
                }.thenByDescending { it.relationshipLevel }
            )
            .take(8)
    }

    private fun buildLegacySentence(
        character: Character,
        netWorthFormatted: String,
        careerHeadline: String
    ): String {
        val children = character.family.count { it.relation == RelationType.CHILD }
        return context.getString(
            R.string.share_card_legacy_sentence,
            character.name,
            character.age,
            careerHeadline,
            netWorthFormatted,
            children
        )
    }

    private fun resolveCareerJobId(character: Character): String? {
        character.career.currentJob?.id?.let { return it }
        val lastTitle = character.career.jobHistory.lastOrNull() ?: return null
        return JobPool.jobs.find { it.title == lastTitle }?.id
    }

    private fun topStatForShare(character: Character): Pair<String, Int> {
        val stats = listOf(
            context.getString(R.string.stat_health) to character.stats.health,
            context.getString(R.string.stat_happiness) to character.stats.happiness,
            context.getString(R.string.stat_smarts) to character.stats.smarts,
            context.getString(R.string.stat_looks) to character.stats.looks
        )
        return stats.maxByOrNull { it.second } ?: (context.getString(R.string.stat_health) to 0)
    }

    private fun buildShareCareerHeadline(character: Character): String {
        val job = character.career.currentJob
        return when {
            job != null -> context.getString(
                R.string.share_career_job_level,
                job.title,
                job.level
            )
            character.career.jobHistory.isNotEmpty() -> context.getString(
                R.string.share_career_former,
                character.career.jobHistory.last()
            )
            else -> context.getString(R.string.share_career_freespirit)
        }
    }

    private fun buildShareFamilySummary(character: Character): String {
        val spouse = character.family.firstOrNull { it.relation == RelationType.SPOUSE }
        val kids = character.family.count { it.relation == RelationType.CHILD }
        return when {
            spouse != null && kids > 0 -> context.resources.getQuantityString(
                R.plurals.share_family_married_kids,
                kids,
                spouse.name,
                kids
            )
            spouse != null -> context.getString(R.string.share_family_married, spouse.name)
            kids > 0 -> context.resources.getQuantityString(
                R.plurals.share_family_kids_only,
                kids,
                kids
            )
            else -> context.getString(R.string.share_family_never_settled)
        }
    }

    private fun randomSecondWindStat(): String {
        val stats = listOf(
            MetaBonusRepository.STAT_HEALTH,
            MetaBonusRepository.STAT_HAPPINESS,
            MetaBonusRepository.STAT_SMARTS,
            MetaBonusRepository.STAT_LOOKS
        )
        return stats.pickRandom(GameRandom.unseeded())
    }

    private fun buildCareerRecap(character: Character): String {
        val job = character.career.currentJob
        return if (job != null) {
            context.getString(R.string.career_job_level, job.title, job.level)
        } else if (character.career.jobHistory.isNotEmpty()) {
            context.getString(R.string.format_career_formerly, character.career.jobHistory.last())
        } else {
            context.getString(R.string.career_never_held_job)
        }
    }

    private fun buildSpouseRecap(character: Character): String {
        val spouse = character.family.firstOrNull { it.relation == RelationType.SPOUSE }
        return spouse?.let { partner ->
            if (partner.isMarried) {
                context.getString(R.string.format_married_to, partner.name)
            } else {
                context.getString(R.string.format_partner_name, partner.name)
            }
        } ?: context.getString(R.string.family_no_spouse)
    }

    private fun buildClosestBondRecap(character: Character): String {
        val closest = character.family.maxByOrNull { it.relationshipLevel }
            ?: return context.getString(R.string.recap_no_close_bond)
        val tierName = when (relationshipTierFor(closest.relationshipLevel)) {
            RelationshipTier.ESTRANGED -> context.getString(R.string.tier_estranged)
            RelationshipTier.DISTANT -> context.getString(R.string.tier_distant)
            RelationshipTier.COOL -> context.getString(R.string.tier_cool)
            RelationshipTier.FRIENDLY -> context.getString(R.string.tier_friendly)
            RelationshipTier.CLOSE -> context.getString(R.string.tier_close)
            RelationshipTier.INSEPARABLE -> context.getString(R.string.tier_inseparable)
        }
        return context.getString(R.string.recap_closest_bond, closest.name, tierName)
    }

    private fun secondWindBonusLabel(statKey: String): String = when (statKey) {
        MetaBonusRepository.STAT_HEALTH -> context.getString(R.string.second_wind_bonus_health)
        MetaBonusRepository.STAT_HAPPINESS -> context.getString(R.string.second_wind_bonus_happiness)
        MetaBonusRepository.STAT_SMARTS -> context.getString(R.string.second_wind_bonus_smarts)
        MetaBonusRepository.STAT_LOOKS -> context.getString(R.string.second_wind_bonus_looks)
        else -> context.getString(R.string.second_wind_bonus_random)
    }

    private fun stringResForArchetype(key: String): Int = when (key) {
        "archetype_scholar" -> R.string.archetype_scholar
        "archetype_builder" -> R.string.archetype_builder
        "archetype_public_servant" -> R.string.archetype_public_servant
        "archetype_globetrotter" -> R.string.archetype_globetrotter
        "archetype_patriarch" -> R.string.archetype_patriarch
        "archetype_artist" -> R.string.archetype_artist
        "archetype_athlete" -> R.string.archetype_athlete
        "archetype_reformed" -> R.string.archetype_reformed
        "archetype_model_citizen" -> R.string.archetype_model_citizen
        "archetype_elder" -> R.string.archetype_elder
        "archetype_healer" -> R.string.archetype_healer
        "archetype_counsel" -> R.string.archetype_counsel
        else -> R.string.archetype_everyday
    }
}
