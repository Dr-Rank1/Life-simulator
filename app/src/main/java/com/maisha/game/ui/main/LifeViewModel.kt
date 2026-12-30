// app/src/main/java/com/maisha/game/ui/main/LifeViewModel.kt (modified — celebration + stat delta triggers)
package com.maisha.game.ui.main

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.ads.AdFrequencyController
import com.maisha.game.billing.BillingManager
import com.maisha.game.billing.BillingProducts
import com.maisha.game.billing.BillingPurchaseEvent
import com.maisha.game.data.content.CarMakeCatalog
import com.maisha.game.data.content.FallbackSpaceNewsCatalog
import com.maisha.game.data.content.SpaceNewsCatalog
import com.maisha.game.data.content.StreetCatalog
import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DAILY_SLOT_ID
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.local.SavedGame
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.PetCatalog
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LawyerTier
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationshipDecayNotice
import com.maisha.game.data.model.RelationshipTier
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.PrisonActivity
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.ClubPracticeIntensity
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.AdoptPetResult
import com.maisha.game.domain.AgeUpResult
import com.maisha.game.domain.AchievementEngine
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.domain.CareerTrackPracticeResult
import com.maisha.game.domain.EndorsementResult
import com.maisha.game.domain.PrisonActivityResult
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.TalentTrainingResult
import com.maisha.game.domain.CrimeResult
import com.maisha.game.domain.DoctorResult
import com.maisha.game.domain.DynastyScore
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestEngine
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.domain.YearRecapBuilder
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.domain.LeisureResult
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameEngine
import com.maisha.game.domain.GiftTier
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.BreakUpResult
import com.maisha.game.domain.HaveChildResult
import com.maisha.game.domain.PetCareAction
import com.maisha.game.domain.PetCareResult
import com.maisha.game.domain.ProposalResult
import com.maisha.game.domain.SeekFriendshipResult
import com.maisha.game.domain.ClubActivityResult
import com.maisha.game.domain.ChildhoodAptitudeResult
import com.maisha.game.domain.SchoolDisciplineResult
import com.maisha.game.domain.OfficeActionResult
import com.maisha.game.domain.ExamPrepResult
import com.maisha.game.domain.EducationEngine
import com.maisha.game.domain.SchoolActionResult
import com.maisha.game.domain.SchoolInteractionResult
import com.maisha.game.domain.StartDatingResult
import com.maisha.game.domain.PurchaseResult
import com.maisha.game.domain.RepairResult
import com.maisha.game.domain.RetirementResult
import com.maisha.game.domain.SideHustleFailure
import com.maisha.game.domain.SideHustleResult
import com.maisha.game.domain.BucketAdoptResult
import com.maisha.game.domain.AdoptChildResult
import com.maisha.game.domain.ExpungementResult
import com.maisha.game.domain.PartTimeJobResult
import com.maisha.game.domain.QuitPartTimeResult
import com.maisha.game.domain.StudentEnergyRestResult
import com.maisha.game.domain.RenovateResult
import com.maisha.game.domain.WeeklyChallengeEngine
import com.maisha.game.domain.WeeklyChallengeProgress
import com.maisha.game.domain.ClaimWeeklyChallengeResult
import com.maisha.game.data.model.BenefactorFavorType
import com.maisha.game.data.model.ConfrontationChoice
import com.maisha.game.data.model.FeudAction
import com.maisha.game.data.model.SecretConfrontation
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.domain.BenefactorFavorResult
import com.maisha.game.domain.DoubleLifeActionResult
import com.maisha.game.domain.FeudActionResult
import com.maisha.game.domain.RivalryResolutionResult
import com.maisha.game.domain.ConfrontationResolution
import com.maisha.game.domain.CrimePushLuckSession
import com.maisha.game.domain.ExamFocusChallenge
import com.maisha.game.domain.ExamFocusTactic
import com.maisha.game.domain.NegotiationChallenge
import com.maisha.game.domain.NegotiationParty
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.NegotiationType
import com.maisha.game.domain.PushLuckAction
import com.maisha.game.domain.PushLuckStepResult
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.PortfolioStrategy
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.BusinessFailure
import com.maisha.game.domain.BusinessResult
import com.maisha.game.domain.HeistNerveMoment
import com.maisha.game.domain.InterviewInput
import com.maisha.game.domain.MomentEngine
import com.maisha.game.domain.MomentInput
import com.maisha.game.domain.MomentKind
import com.maisha.game.domain.MomentResult
import com.maisha.game.domain.MomentTuning
import com.maisha.game.domain.NerveInput
import com.maisha.game.ui.moments.ActiveMoment
import com.maisha.game.domain.SkillFailure
import com.maisha.game.domain.SkillResult
import com.maisha.game.domain.StudySessionResult
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.domain.SocialMediaFailure
import com.maisha.game.domain.SocialMediaResult
import com.maisha.game.data.model.SkillType
import com.maisha.game.domain.TrialResult
import com.maisha.game.domain.hasSpouse
import com.maisha.game.feedback.FeedbackCue
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.ui.avatar.EventOutcome
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.celebration.CelebrationType
import com.maisha.game.ui.celebration.feedbackEventForCelebration
import com.maisha.game.ui.components.StatDeltaEvent
import com.maisha.game.ui.components.StatType
import com.maisha.game.feedback.HapticType
import com.maisha.game.feedback.SoundEffect
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LifeUiState(
    val character: Character? = null,
    val pendingEvents: List<LifeEvent> = emptyList(),
    val currentEvent: LifeEvent? = null,
    val triggeredEventIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val isAgingUp: Boolean = false,
    val selectedFamilyMember: Person? = null,
    val selectedPet: com.maisha.game.data.model.Pet? = null,
    val familyInteractionMessage: String? = null,
    val careerMessage: String? = null,
    val assetsMessage: String? = null,
    val eligibleJobs: List<Job> = emptyList(),
    val netWorth: Int = 0,
    val datingProspects: List<Person> = emptyList(),
    val showDatingProspects: Boolean = false,
    val relationshipMessage: String? = null,
    val navigateToLifeSummary: Boolean = false,
    val navigateToSlotPicker: Boolean = false,
    val showInterstitialAd: Boolean = false,
    val deferredInterstitialAd: Boolean = false,
    val actionMessage: String? = null,
    val pendingAchievementQueue: List<Achievement> = emptyList(),
    val currentAchievementDialog: Achievement? = null,
    val pendingCelebrationQueue: List<CelebrationType> = emptyList(),
    val currentCelebration: CelebrationType? = null,
    val pendingStatDeltas: List<StatDeltaEvent> = emptyList(),
    val pendingFeedbackCues: List<FeedbackCue> = emptyList(),
    val seenTipIds: Set<String> = emptySet(),
    val tipsLoaded: Boolean = false,
    val requestNotificationPermission: Boolean = false,
    val headerExpression: Expression = Expression.NEUTRAL,
    val yearQuests: List<YearQuest> = emptyList(),
    val yearQuestProgress: List<YearQuestProgress> = emptyList(),
    val weeklyChallenge: com.maisha.game.domain.WeeklyChallenge? = null,
    val weeklyChallengeCompleted: Boolean = false,
    val weeklyChallengeProgress: com.maisha.game.domain.WeeklyChallengeProgress? = null,
    val showWeeklyChallengeSheet: Boolean = false,
    val weeklyChallengeClaimed: Boolean = false,
    val weeklyChallengeClaimSuccessMessage: String? = null,
    val dynastyScore: Int = 0,
    val dynastyTitleKey: String = "dynasty_title_seedling",
    /** Ephemeral Life-tab toast (quest progress, etc.). */
    val lifePulseMessage: String? = null,
    /** Localized bullets for the post–Age Up recap strip; not persisted. */
    val yearRecapLines: List<String> = emptyList(),
    val yearRecapFacts: List<YearRecapBuilder.Fact> = emptyList(),
    val activeExamFocusChallenge: ExamFocusChallenge? = null,
    val activeCrimePushLuck: CrimePushLuckSession? = null,
    val activeNegotiation: NegotiationChallenge? = null,
    val activePrisonBreak: com.maisha.game.domain.PrisonBreakSession? = null,
    val projectedCashFlow: com.maisha.game.data.model.AnnualCashFlow = com.maisha.game.data.model.AnnualCashFlow(),
    val showDoubleLifeSheet: Boolean = false,
    val activeSecretConfrontation: SecretConfrontation? = null,
    val doubleLifeActionMessage: String? = null,
    val socialEcosystemMessage: String? = null,
    val activeRoutineDilemma: com.maisha.game.data.model.RoutineDilemma? = null,
    val routineDilemmaPrompt: String? = null,
    val activeJobInterview: com.maisha.game.data.model.JobInterviewSession? = null,
    val activeMoment: ActiveMoment? = null,
    val billingConnected: Boolean = false,
    val billingAvailable: Boolean = true,
    val billingProducts: Map<String, com.android.billingclient.api.ProductDetails> = emptyMap(),
    val isAdFree: Boolean = false,
    val isCreatorPass: Boolean = false,
    val isDailyLife: Boolean = false,
    val equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    val unlockedFrameIds: Set<String> = setOf(DailyStreakState.DEFAULT_FRAME_ID, "frame_bronze"),
    val showOutcomeRerollRewardedAd: Boolean = false,
    val outcomeRerollNonce: Int = 0,
    val hasRerolledCurrentEvent: Boolean = false,
    val outcomeRerollMessage: String? = null,
    val requestInAppReview: Boolean = false,
    val recentNegativeEventForReview: Boolean = false,
    val lastOutcomeNotice: com.maisha.game.ui.components.OutcomeNotice? = null
)

@HiltViewModel
class LifeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val characterRepository: CharacterRepository,
    private val autosaveCoordinator: SlotAutosaveCoordinator,
    private val settingsRepository: SettingsRepository,
    private val achievementRepository: AchievementRepository,
    private val gameEngine: GameEngine,
    private val achievementEngine: AchievementEngine,
    private val careerEngine: CareerEngine,
    private val financeEngine: FinanceEngine,
    private val yearQuestEngine: YearQuestEngine,
    private val weeklyChallengeEngine: WeeklyChallengeEngine,
    private val adFrequencyController: AdFrequencyController,
    private val notificationScheduler: NotificationScheduler,
    private val routineDilemmaEngine: com.maisha.game.domain.RoutineDilemmaEngine,
    val billingManager: BillingManager,
    val carMakeCatalog: CarMakeCatalog,
    val streetCatalog: StreetCatalog,
    private val spaceNewsCatalog: SpaceNewsCatalog,
    private val dailyLifeRepository: DailyLifeRepository,
    private val collectionsRepository: CollectionsRepository
) : ViewModel() {

    constructor(
        context: Context,
        savedStateHandle: SavedStateHandle,
        characterRepository: CharacterRepository,
        autosaveCoordinator: SlotAutosaveCoordinator,
        settingsRepository: SettingsRepository,
        achievementRepository: AchievementRepository,
        gameEngine: GameEngine,
        achievementEngine: AchievementEngine,
        careerEngine: CareerEngine,
        financeEngine: FinanceEngine,
        yearQuestEngine: YearQuestEngine,
        weeklyChallengeEngine: WeeklyChallengeEngine,
        adFrequencyController: AdFrequencyController,
        notificationScheduler: NotificationScheduler,
        routineDilemmaEngine: com.maisha.game.domain.RoutineDilemmaEngine,
        billingManager: BillingManager,
        carMakeCatalog: CarMakeCatalog,
        streetCatalog: StreetCatalog
    ) : this(
        context = context,
        savedStateHandle = savedStateHandle,
        characterRepository = characterRepository,
        autosaveCoordinator = autosaveCoordinator,
        settingsRepository = settingsRepository,
        achievementRepository = achievementRepository,
        gameEngine = gameEngine,
        achievementEngine = achievementEngine,
        careerEngine = careerEngine,
        financeEngine = financeEngine,
        yearQuestEngine = yearQuestEngine,
        weeklyChallengeEngine = weeklyChallengeEngine,
        adFrequencyController = adFrequencyController,
        notificationScheduler = notificationScheduler,
        routineDilemmaEngine = routineDilemmaEngine,
        billingManager = billingManager,
        carMakeCatalog = carMakeCatalog,
        streetCatalog = streetCatalog,
        spaceNewsCatalog = FallbackSpaceNewsCatalog,
        dailyLifeRepository = DailyLifeRepository(context),
        collectionsRepository = CollectionsRepository(context)
    )

    private val slotId: Int = savedStateHandle.get<Int>("slotId")
        ?.takeIf { it in 0 until MAX_SLOTS || it == DAILY_SLOT_ID }
        ?: 0

    private var triggeredEventIds: Set<String> = emptySet()

    /** App-wide claimed challenge IDs cached from SettingsRepository. */
    private var claimedChallengesSnapshot: Set<String> = emptySet()

    /** Character stats at the start of the current quest year (in-memory only). */
    private var yearStartSnapshot: Character? = null

    /** Skip mid-year quest refresh while Age Up is rewriting quests + snapshot. */
    private var suppressQuestRefresh: Boolean = false

    /** Selected shop paint swatch per catalogId chosen prior to cash/haggle or mortgage purchase. */
    private val pendingPurchasePaints = mutableMapOf<String, Int>()

    private val _uiState = MutableStateFlow(LifeUiState())
    val uiState: StateFlow<LifeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            billingManager.isConnected.collect { conn ->
                _uiState.update { it.copy(billingConnected = conn) }
            }
        }
        viewModelScope.launch {
            billingManager.isServiceAvailable.collect { avail ->
                _uiState.update { it.copy(billingAvailable = avail) }
            }
        }
        viewModelScope.launch {
            billingManager.products.collect { prods ->
                _uiState.update { it.copy(billingProducts = prods) }
            }
        }
        viewModelScope.launch {
            billingManager.isAdFree.collect { adFree ->
                _uiState.update { it.copy(isAdFree = adFree) }
            }
        }
        viewModelScope.launch {
            billingManager.isCreatorPass.collect { pass ->
                _uiState.update { it.copy(isCreatorPass = pass) }
            }
        }
        viewModelScope.launch {
            billingManager.purchaseEvents.collect { event ->
                handleBillingPurchaseEvent(event)
            }
        }
        viewModelScope.launch {
            val seenTips = settingsRepository.getSeenTipsSnapshot()
            _uiState.update { it.copy(seenTipIds = seenTips, tipsLoaded = true) }
        }
        viewModelScope.launch {
            settingsRepository.claimedChallengeIds.collect { claimedSet ->
                claimedChallengesSnapshot = claimedSet
                val current = _uiState.value.character ?: return@collect
                val challenge = _uiState.value.weeklyChallenge ?: weeklyChallengeEngine.currentChallenge()
                val isClaimed = challenge.id in claimedSet
                val progress = weeklyChallengeEngine.evaluateProgress(
                    character = current,
                    challenge = challenge,
                    isClaimed = isClaimed
                )
                _uiState.update {
                    it.copy(
                        weeklyChallenge = challenge,
                        weeklyChallengeProgress = progress,
                        weeklyChallengeClaimed = isClaimed,
                        weeklyChallengeCompleted = progress.isAllCompleted
                    )
                }
            }
        }
        viewModelScope.launch {
            collectionsRepository.equippedFrameIdFlow.collect { frameId ->
                _uiState.update {
                    it.copy(
                        isDailyLife = slotId == DAILY_SLOT_ID,
                        equippedFrameId = frameId
                    )
                }
            }
        }
        viewModelScope.launch {
            collectionsRepository.summaryFlow.collect { summary ->
                val unlocked = summary.categories
                    .firstOrNull { it.category == com.maisha.game.domain.CollectionCategory.PORTRAIT_FRAMES }
                    ?.items
                    ?.filter { it.unlocked }
                    ?.map { it.entry.id }
                    ?.toSet()
                    .orEmpty() + DailyStreakState.DEFAULT_FRAME_ID + "frame_bronze"
                _uiState.update { it.copy(unlockedFrameIds = unlocked) }
            }
        }
        viewModelScope.launch {
            val loadResult = if (slotId == DAILY_SLOT_ID) {
                val daily = dailyLifeRepository.getRunForToday()
                    ?: dailyLifeRepository.startOrResumeToday()
                SavedGameLoadResult.Success(
                    SavedGame(
                        character = daily.character,
                        triggeredEventIds = daily.triggeredEventIds,
                        lastSavedAtMillis = daily.savedAtMillis
                    )
                )
            } else {
                characterRepository.loadGame(slotId)
            }
            when (val result = loadResult) {
                is SavedGameLoadResult.Success -> {
                    val saved = result.game
                    triggeredEventIds = saved.triggeredEventIds
                    var character = saved.character
                    var introResult: AgeUpResult? = null
                    if (character.age == 0 && character.eventLog.isEmpty()) {
                        gameEngine.ensureEventsLoaded()
                        introResult = gameEngine.introEventsForNewborn(triggeredEventIds)
                    }
                    val loadedQuests = if (character.activeYearQuests.isNotEmpty()) {
                        character.activeYearQuests
                    } else {
                        yearQuestEngine.generate(character)
                    }
                    if (character.activeYearQuests.isEmpty() && loadedQuests.isNotEmpty()) {
                        character = character.copy(activeYearQuests = loadedQuests)
                        suppressQuestRefresh = true
                        persistImmediate(character)
                        suppressQuestRefresh = false
                    }
                    yearStartSnapshot = character
                    _uiState.update {
                        it.copy(
                            character = character,
                            isLoading = false,
                            triggeredEventIds = triggeredEventIds,
                            eligibleJobs = careerEngine.getEligibleJobs(character),
                            netWorth = financeEngine.calculateNetWorth(character),
                            navigateToLifeSummary = !character.alive,
                            headerExpression = ExpressionResolver.resolveExpression(character, null),
                            yearQuests = loadedQuests,
                            yearQuestProgress = emptyList(),
                            weeklyChallenge = weeklyChallengeEngine.currentChallenge(),
                            weeklyChallengeCompleted = weeklyChallengeEngine.isComplete(character, weeklyChallengeEngine.currentChallenge()),
                            activeSecretConfrontation = character.doubleLife.activeSecret?.pendingConfrontation,
                            projectedCashFlow = gameEngine.previewAnnualCashFlow(character)
                        ).withDynasty(character, financeEngine.calculateNetWorth(character))
                    }
                    refreshYearQuestProgress(character)
                    if (character.alive) {
                        introResult?.let { applyAgeUpResult(character, it, persistAge = false) }
                    }
                }
                SavedGameLoadResult.Corrupted, SavedGameLoadResult.NotFound -> {
                    _uiState.update { it.copy(isLoading = false, navigateToSlotPicker = true) }
                }
            }
        }
    }

    fun onAgeUp() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        if (character.criminalRecord.awaitingTrial) return
        if (_uiState.value.isAgingUp || _uiState.value.currentEvent != null) return

        enqueueFeedback(FeedbackManager.feedbackCueFor(GameFeedbackEvent.PRIMARY_AGE_UP))

        viewModelScope.launch {
            _uiState.update { it.copy(isAgingUp = true) }
            suppressQuestRefresh = true
            gameEngine.ensureEventsLoaded()
            val moneyBefore = character.stats.money
            val hadJob = character.career.currentJob != null
            val educationBefore = character.education.stage
            val statsBefore = character.stats
            val netWorthBefore = financeEngine.calculateNetWorth(character)
            val ageBefore = character.age
            val jobLevelBefore = character.career.currentJob?.level ?: 0
            val activeQuests = character.activeYearQuests.ifEmpty { _uiState.value.yearQuests }
            val snapshot = yearStartSnapshot ?: character
            val questProgress = yearQuestEngine.evaluate(activeQuests, snapshot, character)
            val completedQuests = questProgress.filter { it.completed }
            val progress = achievementRepository.getProgressSnapshot()
            val contentComfort = settingsRepository.getContentComfortSnapshot()
            val outcome = gameEngine.ageUp(
                character = character,
                triggeredEventIds = triggeredEventIds,
                achievementProgress = progress,
                slotId = slotId,
                contentComfort = contentComfort
            )
            var rewardedCharacter = yearQuestEngine.applyRewards(outcome.character, completedQuests)
            rewardedCharacter = yearQuestEngine.applyStreak(rewardedCharacter, activeQuests, questProgress)
            val nextQuests = yearQuestEngine.generate(rewardedCharacter)
            rewardedCharacter = rewardedCharacter.copy(activeYearQuests = nextQuests)
            rewardedCharacter = enrichCurrentWorldHeadline(rewardedCharacter)
            if (outcome.newlyUnlockedAchievements.isNotEmpty()) {
                achievementRepository.unlockAchievements(outcome.newlyUnlockedAchievements)
                enqueueAchievementDialogs(outcome.newlyUnlockedAchievements)
            }
            applyAgeUpResult(rewardedCharacter, outcome.result, persistAge = true)
            yearStartSnapshot = rewardedCharacter
            val jobLevelAfter = rewardedCharacter.career.currentJob?.level ?: 0
            val promoted = jobLevelAfter > jobLevelBefore
            val recapFacts = YearRecapBuilder.build(
                before = character,
                after = outcome.character,
                promoted = promoted,
                questsCompleted = completedQuests.size,
                questStreak = rewardedCharacter.questYearStreak
            )
            val recapLines = formatYearRecapLines(recapFacts, rewardedCharacter.countryCode)
            val statDeltas = buildStatDeltas(statsBefore, rewardedCharacter.stats) +
                buildNetWorthDelta(
                    before = netWorthBefore,
                    after = financeEngine.calculateNetWorth(rewardedCharacter),
                    countryCode = rewardedCharacter.countryCode
                )
            if (educationBefore != SchoolStage.GRADUATED &&
                rewardedCharacter.education.stage == SchoolStage.GRADUATED
            ) {
                enqueueCelebration(CelebrationType.GRADUATION)
            }
            if (promoted) {
                enqueueCelebration(CelebrationType.PROMOTION)
            }
            if (completedQuests.isNotEmpty()) {
                enqueueCelebration(CelebrationType.YEAR_QUEST)
                val pulse = context.getString(
                    R.string.msg_year_quests_complete,
                    completedQuests.sumOf { q -> q.quest.rewardKarma }
                )
                _uiState.update {
                    it.copy(
                        lifePulseMessage = pulse,
                        actionMessage = pulse
                    )
                }
            }
            if (outcome.newlyUnlockedMilestones.isNotEmpty()) {
                enqueueCelebration(CelebrationType.LIFE_MILESTONE)
            }
            if (outcome.fameTierUp) {
                enqueueCelebration(CelebrationType.FAME_TIER)
            }
            if (outcome.completedBucketGoals > 0) {
                enqueueCelebration(CelebrationType.BUCKET_LIST)
            }
            when (rewardedCharacter.age) {
                18 -> if (ageBefore < 18) enqueueCelebration(CelebrationType.AGE_MILESTONE_18)
                50 -> if (ageBefore < 50) enqueueCelebration(CelebrationType.AGE_MILESTONE_50)
                75 -> if (ageBefore < 75) enqueueCelebration(CelebrationType.AGE_MILESTONE_75)
                100 -> if (ageBefore < 100) enqueueCelebration(CelebrationType.AGE_MILESTONE_100)
            }
            if (statDeltas.isNotEmpty()) {
                appendStatDeltas(statDeltas)
            }
            val ageUpOutcome = outcomeFromAgeUpResult(outcome.result)
            flashExpression(
                character = rewardedCharacter,
                flash = ExpressionResolver.resolveExpression(rewardedCharacter, ageUpOutcome)
            )
            outcome.relationshipDecayNotices.firstOrNull()?.let { notice ->
                _uiState.update {
                    it.copy(relationshipMessage = formatDecayNotice(notice))
                }
            }
            outcome.newFriendName?.let { friendName ->
                _uiState.update {
                    it.copy(relationshipMessage = context.getString(R.string.msg_new_friend, friendName))
                }
            }
            enqueueAgeUpOutcomeFeedback(
                beforeMoney = moneyBefore,
                hadJob = hadJob,
                character = rewardedCharacter,
                result = outcome.result
            )
            val netWorthAfter = financeEngine.calculateNetWorth(rewardedCharacter)
            val willReviewThreshold = EconomyScaler.scaleAmount(
                WILL_REVIEW_NET_WORTH_KENYA,
                rewardedCharacter.countryCode
            )
            val shouldNudgeWillReview = rewardedCharacter.age >= WILL_REVIEW_MIN_AGE &&
                netWorthAfter >= willReviewThreshold &&
                rewardedCharacter.will == null &&
                gameEngine.willBeneficiaries(rewardedCharacter).isNotEmpty()
            _uiState.update { state ->
                state.copy(
                    yearQuests = nextQuests,
                    yearQuestProgress = emptyList(),
                    yearRecapLines = recapLines,
                    yearRecapFacts = recapFacts,
                    lifePulseMessage = if (shouldNudgeWillReview) {
                        context.getString(R.string.tip_review_will)
                    } else {
                        state.lifePulseMessage
                    },
                    actionMessage = if (shouldNudgeWillReview) {
                        context.getString(R.string.tip_review_will)
                    } else {
                        state.actionMessage
                    }
                ).withDynasty(rewardedCharacter, netWorthAfter)
            }
            val pendingConfrontation = rewardedCharacter.doubleLife.activeSecret?.pendingConfrontation
            if (pendingConfrontation != null) {
                _uiState.update { it.copy(activeSecretConfrontation = pendingConfrontation) }
            }
            if (_uiState.value.currentEvent == null && _uiState.value.activeSecretConfrontation == null && rewardedCharacter.age >= 4) {
                if (com.maisha.game.domain.GameRandom.forCharacter(rewardedCharacter).nextFloat() <= 0.40f) {
                    onTriggerRoutineDilemma()
                }
            }
            suppressQuestRefresh = false
            val stateAfterEvents = _uiState.value
            val isDuringEvent = stateAfterEvents.currentEvent != null ||
                stateAfterEvents.activeSecretConfrontation != null
            val earnedInterstitialSlot = rewardedCharacter.alive &&
                adFrequencyController.recordAgeUpAndShouldShowInterstitial(
                    isDuringEvent = isDuringEvent,
                    isCharacterDead = !rewardedCharacter.alive,
                    isAdFree = stateAfterEvents.isAdFree
                )
            _uiState.update { state ->
                val blockAd = hasCelebratoryOverlay(state)
                state.copy(
                    isAgingUp = false,
                    showInterstitialAd = earnedInterstitialSlot && !blockAd,
                    deferredInterstitialAd = earnedInterstitialSlot && blockAd
                )
            }
            maybePromptNotificationPermissionAfterFirstAgeUp()
        }
    }

    private fun enrichCurrentWorldHeadline(character: Character): Character {
        if (!character.worldState.enabled || character.worldState.recentHeadlines.isEmpty()) return character
        val currentYear = character.currentCalendarYear()
        val idx = character.worldState.recentHeadlines.indexOfFirst {
            it.year == currentYear && it.enrichmentLine.isNullOrBlank()
        }
        if (idx < 0) return character
        val wireLine = runCatching {
            spaceNewsCatalog.nextHeadline(
                kotlin.random.Random(character.rngSeed xor currentYear.toLong())
            ).trim()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return character
        val updated = character.worldState.recentHeadlines.toMutableList()
        updated[idx] = updated[idx].copy(enrichmentLine = wireLine)
        return character.copy(
            worldState = character.worldState.copy(recentHeadlines = updated)
        )
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(requestNotificationPermission = false) }
        viewModelScope.launch {
            if (granted) {
                notificationScheduler.scheduleDailyReminder()
            } else {
                settingsRepository.setNotificationsEnabled(false)
            }
        }
    }

    private suspend fun maybePromptNotificationPermissionAfterFirstAgeUp() {
        if (!settingsRepository.hasRecordedFirstAgeUp()) {
            settingsRepository.setFirstAgeUpRecorded()
            if (settingsRepository.isNotificationsEnabledNow()) {
                _uiState.update { it.copy(requestNotificationPermission = true) }
            }
        }
    }

    fun onFeedbackHandled() {
        _uiState.update { it.copy(pendingFeedbackCues = emptyList()) }
    }

    fun onDismissFamilyDatingTip() {
        dismissTip(OnboardingTips.FAMILY_DATING)
    }

    fun onDismissFamilyDetailTip() {
        dismissTip(OnboardingTips.FAMILY_DETAIL)
    }

    fun onDismissYearQuestsTip() {
        dismissTip(OnboardingTips.YEAR_QUESTS)
    }

    fun onDismissLeisureTip() {
        dismissTip(OnboardingTips.LEISURE)
    }

    fun onDismissAssetsMarketsTip() {
        dismissTip(OnboardingTips.ASSETS_MARKETS)
    }

    fun onDismissTourStep(tipId: String) {
        dismissTip(tipId)
    }

    fun onSkipGuidedTour() {
        viewModelScope.launch {
            settingsRepository.markAllGuidedTourTipsSeen()
            val seenTips = settingsRepository.getSeenTipsSnapshot()
            _uiState.update { it.copy(seenTipIds = seenTips) }
        }
    }

    private fun dismissTip(tipId: String) {
        viewModelScope.launch {
            settingsRepository.markTipSeen(tipId)
            val seenTips = settingsRepository.getSeenTipsSnapshot()
            _uiState.update { it.copy(seenTipIds = seenTips) }
        }
    }

    fun onInterstitialAdHandled() {
        _uiState.update { it.copy(showInterstitialAd = false) }
    }

    fun onInAppReviewHandled() {
        _uiState.update { it.copy(requestInAppReview = false) }
    }

    fun onRequestOutcomeReroll() {
        val state = _uiState.value
        if (state.currentEvent == null || state.hasRerolledCurrentEvent) return
        _uiState.update {
            it.copy(
                showOutcomeRerollRewardedAd = true,
                outcomeRerollMessage = null
            )
        }
    }

    fun onOutcomeRerollAdHandled() {
        _uiState.update { it.copy(showOutcomeRerollRewardedAd = false) }
    }

    fun onOutcomeRerollRewardEarned() {
        adFrequencyController.recordRewardedAdCompleted()
        _uiState.update {
            it.copy(
                hasRerolledCurrentEvent = true,
                outcomeRerollNonce = it.outcomeRerollNonce + 1,
                outcomeRerollMessage = context.getString(R.string.msg_outcome_rerolled)
            )
        }
    }

    fun onOutcomeRerollDismissedNoReward() {
        _uiState.update {
            it.copy(outcomeRerollMessage = context.getString(R.string.msg_rewarded_ad_unavailable))
        }
    }

    fun onSlotPickerNavigationHandled() {
        _uiState.update { it.copy(navigateToSlotPicker = false) }
    }

    fun onLifeSummaryNavigationHandled() {
        _uiState.update { it.copy(navigateToLifeSummary = false) }
    }

    fun onOutcomeNoticeDismissed(id: Long) {
        _uiState.update { state ->
            if (state.lastOutcomeNotice?.id == id) state.copy(lastOutcomeNotice = null) else state
        }
    }

    private fun buildOutcomeNotice(
        choice: EventChoice,
        character: Character,
        event: com.maisha.game.data.model.LifeEvent
    ): com.maisha.game.ui.components.OutcomeNotice? {
        if (choice.resultText.isBlank()) return null
        val flavor = com.maisha.game.data.CountryCatalog.flavorFor(character.countryCode)
        val holiday = if (com.maisha.game.data.FlavorInterpolator.HOLIDAY_TAG in event.tags.map { it.lowercase() }) {
            flavor.notableHolidays.firstOrNull()
        } else {
            null
        }
        val text = com.maisha.game.data.FlavorInterpolator.interpolate(choice.resultText, character, event, flavor, holiday)
        val label = com.maisha.game.data.FlavorInterpolator.interpolate(choice.label, character, event, flavor, holiday)
        val money = choice.statEffects["money"] ?: 0
        val happiness = choice.statEffects["happiness"] ?: 0
        val health = choice.statEffects["health"] ?: 0
        val tone = when {
            money > 0 || happiness >= 4 || health >= 4 || choice.performanceEffect >= 4 ->
                com.maisha.game.ui.theme.Tone.POSITIVE
            money < 0 || happiness <= -4 || health <= -4 || choice.triggersCrime != null || choice.triggersExpulsion ->
                com.maisha.game.ui.theme.Tone.DANGER
            else -> com.maisha.game.ui.theme.Tone.WARM
        }
        return com.maisha.game.ui.components.OutcomeNotice(
            id = System.nanoTime(),
            choiceLabel = label,
            text = text,
            moneyDelta = money,
            tone = tone,
            countryCode = character.countryCode
        )
    }

    fun onChoiceSelected(choice: EventChoice) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val currentEvent = _uiState.value.currentEvent ?: return
        val outcomeNotice = runCatching { buildOutcomeNotice(choice, character, currentEvent) }.getOrNull()

        viewModelScope.launch {
            val statsBefore = character.stats
            val updatedCharacter = gameEngine.applyChoice(character, choice, currentEvent)
            if (EventRepository.ONE_TIME_TAG in currentEvent.tags) {
                triggeredEventIds = triggeredEventIds + currentEvent.id
            }

            val nextPending = _uiState.value.pendingEvents
            val nextEvent = nextPending.firstOrNull()
            val remaining = if (nextEvent != null) nextPending.drop(1) else emptyList()

            val happinessDelta = choice.statEffects["happiness"] ?: 0
            val moneyDelta = choice.statEffects["money"] ?: 0
            val choiceOutcome = ExpressionResolver.outcomeFromChoiceEffects(happinessDelta, moneyDelta)

            persistImmediate(updatedCharacter)
            processMidLifeAchievements(updatedCharacter)
            if (!updatedCharacter.alive) {
                adFrequencyController.recordDeathWithoutAgeUp()
                if (slotId == DAILY_SLOT_ID) {
                    dailyLifeRepository.recordDailyCompletion(
                        character = updatedCharacter,
                        netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                    )
                }
            }
            if (OnboardingTips.TOUR_FIRST_EVENT !in _uiState.value.seenTipIds) {
                settingsRepository.markTipSeen(OnboardingTips.TOUR_FIRST_EVENT)
            }
            val updatedSeenTips = settingsRepository.getSeenTipsSnapshot()
            val statDeltas = buildStatDeltas(statsBefore, updatedCharacter.stats)
            val updatedTriggeredIds = triggeredEventIds
            val isNegativeOutcome = !updatedCharacter.alive ||
                updatedCharacter.criminalRecord.currentlyIncarcerated ||
                updatedCharacter.criminalRecord.awaitingTrial ||
                EventRepository.NEGATIVE_TAG in currentEvent.tags ||
                updatedCharacter.stats.happiness < statsBefore.happiness ||
                updatedCharacter.stats.health < statsBefore.health
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    triggeredEventIds = updatedTriggeredIds,
                    seenTipIds = updatedSeenTips,
                    currentEvent = if (updatedCharacter.alive) nextEvent else null,
                    pendingEvents = if (updatedCharacter.alive) remaining else emptyList(),
                    hasRerolledCurrentEvent = false,
                    outcomeRerollMessage = null,
                    lastOutcomeNotice = if (updatedCharacter.alive) outcomeNotice else null,
                    recentNegativeEventForReview = isNegativeOutcome,
                    navigateToLifeSummary = !updatedCharacter.alive || it.navigateToLifeSummary,
                    eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter),
                    headerExpression = ExpressionResolver.resolveExpression(updatedCharacter, choiceOutcome),
                    pendingStatDeltas = it.pendingStatDeltas + statDeltas
                )
            }
            flashExpression(updatedCharacter, ExpressionResolver.resolveExpression(updatedCharacter, choiceOutcome))
        }
    }

    fun onApplyForJob(jobId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val (updatedCharacter, result) = gameEngine.applyForJob(character, jobId)
            val message = when (result) {
                is CareerResult.Hired -> context.getString(R.string.msg_hired, result.job.title)
                is CareerResult.Rejected -> context.getString(R.string.msg_job_rejected)
            }
            persist(updatedCharacter)
            processMidLifeAchievements(updatedCharacter)
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    careerMessage = message,
                    eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    private fun momentSeed(character: Character, salt: String): Long =
        character.rngSeed xor (character.age.toLong() * 31L) xor salt.hashCode().toLong()

    fun onMarkMomentTutorialSeen(kind: MomentKind) {
        dismissTip(kind.tipId)
    }

    fun onSkipMoment() {
        _uiState.update { it.copy(activeMoment = null) }
    }

    fun onCompleteMoment(input: MomentInput) {
        val character = _uiState.value.character ?: return
        val active = _uiState.value.activeMoment ?: return
        val result = MomentEngine.score(character, input)
        finalizeActiveMoment(character, active, input, result)
    }

    fun onAutoResolveMoment() {
        val character = _uiState.value.character ?: return
        val active = _uiState.value.activeMoment ?: return
        val result = MomentEngine.auto(active.kind, character)
        finalizeActiveMoment(character, active, input = null, result = result)
    }

    private fun finalizeActiveMoment(
        character: Character,
        moment: ActiveMoment,
        input: MomentInput?,
        result: MomentResult
    ) {
        val statsBefore = character.stats
        viewModelScope.launch {
            when (moment) {
                is ActiveMoment.JobInterview -> {
                    val outcome = gameEngine.completeInterviewMoment(
                        character = character,
                        session = moment.session,
                        input = input as? InterviewInput,
                        result = result
                    )
                    persistImmediate(outcome.character)
                    processMidLifeAchievements(outcome.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, outcome.character.stats, character.countryCode))
                    val hired = outcome.result is CareerResult.Hired
                    enqueueFeedback(
                        FeedbackCue(
                            sound = if (hired) SoundEffect.EVENT_POSITIVE else SoundEffect.EVENT_NEGATIVE,
                            haptic = if (hired) HapticType.SUCCESS else HapticType.WARNING
                        )
                    )
                    val message = when (val r = outcome.result) {
                        is CareerResult.Hired -> context.getString(R.string.msg_hired, r.job.title)
                        is CareerResult.Rejected -> context.getString(R.string.msg_job_rejected)
                    }
                    _uiState.update {
                        it.copy(
                            character = outcome.character,
                            activeMoment = null,
                            activeJobInterview = outcome.session,
                            careerMessage = message,
                            eligibleJobs = careerEngine.getEligibleJobs(outcome.character),
                            netWorth = financeEngine.calculateNetWorth(outcome.character)
                        )
                    }
                }
                is ActiveMoment.DrivingTest -> {
                    when (val driving = gameEngine.completeDrivingMoment(character, result)) {
                        is com.maisha.game.domain.DrivingTestResult.Passed -> {
                            persistImmediate(driving.character)
                            processMidLifeAchievements(driving.character)
                            appendStatDeltas(buildStatDeltas(statsBefore, driving.character.stats, character.countryCode))
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                            _uiState.update {
                                it.copy(
                                    character = driving.character,
                                    activeMoment = null,
                                    actionMessage = context.getString(R.string.msg_driving_test_passed),
                                    eligibleJobs = careerEngine.getEligibleJobs(driving.character),
                                    netWorth = financeEngine.calculateNetWorth(driving.character)
                                )
                            }
                        }
                        is com.maisha.game.domain.DrivingTestResult.Failed -> {
                            persistImmediate(driving.character)
                            appendStatDeltas(buildStatDeltas(statsBefore, driving.character.stats, character.countryCode))
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                            _uiState.update {
                                it.copy(
                                    character = driving.character,
                                    activeMoment = null,
                                    actionMessage = context.getString(R.string.msg_driving_test_failed),
                                    netWorth = financeEngine.calculateNetWorth(driving.character)
                                )
                            }
                        }
                        else -> _uiState.update { it.copy(activeMoment = null) }
                    }
                }
                is ActiveMoment.ExamSprint -> {
                    val eval = gameEngine.completeExamSprintMoment(result)
                    val gpaDelta = (eval.scoreDelta / 100f) * 0.4f
                    val updatedEdu = character.education.copy(
                        examStress = (character.education.examStress + eval.stressDelta).coerceIn(0, 100),
                        gpa = (character.education.gpa + gpaDelta).coerceIn(0f, 4f)
                    )
                    val updated = character.copy(
                        education = updatedEdu,
                        stats = character.stats.copy(
                            happiness = clampStat(character.stats.happiness + if (eval.panicReduced) 4 else -4)
                        ),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "[${moment.challenge.examTitle}] ${eval.outcomeMessage}"
                        )
                    )
                    persistImmediate(updated)
                    processMidLifeAchievements(updated)
                    appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, character.countryCode))
                    enqueueFeedback(
                        FeedbackCue(
                            sound = if (eval.panicReduced) SoundEffect.EVENT_POSITIVE else SoundEffect.EVENT_NEGATIVE,
                            haptic = if (eval.panicReduced) HapticType.SUCCESS else HapticType.WARNING
                        )
                    )
                    _uiState.update {
                        it.copy(
                            character = updated,
                            activeMoment = null,
                            activeExamFocusChallenge = null,
                            careerMessage = eval.outcomeMessage,
                            netWorth = financeEngine.calculateNetWorth(updated)
                        )
                    }
                }
                is ActiveMoment.Haggle -> {
                    val discount = MomentEngine.haggleDiscountPercent(result)
                    val chosenPaint = pendingPurchasePaints.remove(moment.catalogId) ?: -1
                    when (
                        val purchase = gameEngine.completeHaggleMoment(
                            character = character,
                            catalogId = moment.catalogId,
                            result = result,
                            paintVariant = chosenPaint
                        )
                    ) {
                        is PurchaseResult.Success -> {
                            persistImmediate(purchase.character)
                            processMidLifeAchievements(purchase.character)
                            appendStatDeltas(buildStatDeltas(statsBefore, purchase.character.stats, character.countryCode))
                            enqueueFeedback(
                                FeedbackCue(
                                    sound = SoundEffect.PURCHASE,
                                    haptic = if (discount > 0) HapticType.SUCCESS else HapticType.LIGHT_TAP
                                )
                            )
                            val msg = if (discount > 0) {
                                context.getString(R.string.moment_msg_haggle_discount_fmt, discount)
                            } else {
                                context.getString(R.string.moment_msg_haggle_none)
                            }
                            _uiState.update {
                                it.copy(
                                    character = purchase.character,
                                    activeMoment = null,
                                    assetsMessage = msg,
                                    netWorth = financeEngine.calculateNetWorth(purchase.character)
                                )
                            }
                        }
                        is PurchaseResult.InsufficientFunds -> {
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                            _uiState.update {
                                it.copy(
                                    activeMoment = null,
                                    assetsMessage = context.getString(R.string.msg_purchase_insufficient)
                                )
                            }
                        }
                    }
                }
                is ActiveMoment.DatingBanter -> {
                    when (val dating = gameEngine.completeDatingBanterMoment(character, moment.prospect, result)) {
                        is StartDatingResult.Success -> {
                            persistImmediate(dating.character)
                            processMidLifeAchievements(dating.character)
                            appendStatDeltas(buildStatDeltas(statsBefore, dating.character.stats, character.countryCode))
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                            _uiState.update {
                                it.copy(
                                    character = dating.character,
                                    activeMoment = null,
                                    showDatingProspects = false,
                                    datingProspects = emptyList(),
                                    relationshipMessage = context.getString(
                                        R.string.msg_started_dating,
                                        moment.prospect.name
                                    ),
                                    netWorth = financeEngine.calculateNetWorth(dating.character)
                                )
                            }
                        }
                        is StartDatingResult.Rejected -> {
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                            _uiState.update {
                                it.copy(
                                    activeMoment = null,
                                    relationshipMessage = context.getString(
                                        R.string.moment_msg_banter_declined_fmt,
                                        moment.prospect.name
                                    )
                                )
                            }
                        }
                        is StartDatingResult.InsufficientFunds -> {
                            _uiState.update {
                                it.copy(
                                    activeMoment = null,
                                    relationshipMessage = context.getString(R.string.msg_date_cannot_afford)
                                )
                            }
                        }
                        is StartDatingResult.Ineligible -> {
                            _uiState.update {
                                it.copy(
                                    activeMoment = null,
                                    relationshipMessage = context.getString(R.string.msg_date_ineligible)
                                )
                            }
                        }
                    }
                }
                is ActiveMoment.BusinessPitch -> {
                    when (val pitch = gameEngine.completePitchMoment(character, moment.businessId, result)) {
                        is BusinessResult.Success -> {
                            persistImmediate(pitch.character)
                            processMidLifeAchievements(pitch.character)
                            appendStatDeltas(buildStatDeltas(statsBefore, pitch.character.stats, character.countryCode))
                            val raisedCash = pitch.cashDelta > 0
                            enqueueFeedback(
                                FeedbackCue(
                                    sound = if (raisedCash) SoundEffect.EVENT_POSITIVE else SoundEffect.EVENT_NEGATIVE,
                                    haptic = if (raisedCash) HapticType.SUCCESS else HapticType.WARNING
                                )
                            )
                            _uiState.update {
                                it.copy(
                                    character = pitch.character,
                                    activeMoment = null,
                                    careerMessage = pitch.message ?: context.getString(R.string.msg_business_capital_raised),
                                    netWorth = financeEngine.calculateNetWorth(pitch.character)
                                )
                            }
                        }
                        is BusinessResult.Failed -> {
                            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                            _uiState.update {
                                it.copy(
                                    activeMoment = null,
                                    careerMessage = context.getString(R.string.msg_business_ineligible)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun onStartJobInterview(jobId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val session = careerEngine.generateJobInterview(character, jobId)
        if (session != null) {
            _uiState.update {
                it.copy(
                    activeMoment = ActiveMoment.JobInterview(session, momentSeed(character, jobId))
                )
            }
        } else {
            onApplyForJob(jobId)
        }
    }

    fun onAnswerJobInterview(choice: com.maisha.game.data.model.InterviewChoice) {
        val character = _uiState.value.character ?: return
        val session = _uiState.value.activeJobInterview ?: return
        val updatedSession = careerEngine.advanceInterview(session, choice, character)
        if (updatedSession.isConcluded) {
            val (updatedCharacter, result) = careerEngine.hireFromInterview(character, updatedSession)
            viewModelScope.launch {
                persist(updatedCharacter)
                processMidLifeAchievements(updatedCharacter)
                val message = when (result) {
                    is CareerResult.Hired -> context.getString(R.string.msg_hired, result.job.title)
                    is CareerResult.Rejected -> context.getString(R.string.msg_job_rejected)
                }
                _uiState.update {
                    it.copy(
                        character = updatedCharacter,
                        activeJobInterview = updatedSession,
                        careerMessage = message,
                        eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                        netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                    )
                }
            }
        } else {
            _uiState.update { it.copy(activeJobInterview = updatedSession) }
        }
    }

    fun onDismissJobInterview() {
        _uiState.update { it.copy(activeJobInterview = null) }
    }

    fun onQuitJob() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val updatedCharacter = gameEngine.quitJob(character)
            persist(updatedCharacter)
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    careerMessage = context.getString(R.string.msg_quit_job),
                    eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    fun onRetire() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            when (
                val result = com.maisha.game.domain.career.LateCareerAndLegacyEngine.retireWithGoldenHandshake(
                    character = character,
                    careerEngine = careerEngine
                )
            ) {
                is RetirementResult.Success -> {
                    val updatedCharacter = result.character
                    persist(updatedCharacter)
                    enqueueFeedback(
                        FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS)
                    )
                    _uiState.update {
                        it.copy(
                            character = updatedCharacter,
                            careerMessage = context.getString(R.string.msg_retired),
                            eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                            netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                        )
                    }
                }
                RetirementResult.Ineligible -> Unit
            }
        }
    }

    /** Mid-point pension quote for the retire confirmation dialog. */
    fun retirementPensionEstimate(): Int {
        val character = _uiState.value.character ?: return 0
        return careerEngine.estimateRetirementPension(character)
    }

    fun onDropOut() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val stage = character.education.stage
        if (stage != SchoolStage.SECONDARY && stage != SchoolStage.UNIVERSITY) return

        viewModelScope.launch {
            val updatedCharacter = gameEngine.dropOut(character)
            persist(updatedCharacter)
            processMidLifeAchievements(updatedCharacter)
            enqueueFeedback(
                FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING)
            )
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    careerMessage = context.getString(R.string.msg_dropped_out),
                    eligibleJobs = careerEngine.getEligibleJobs(updatedCharacter),
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    fun businessInvestmentTiers(): List<Int> {
        val character = _uiState.value.character ?: return emptyList()
        return gameEngine.businessInvestmentTiers(character)
    }

    fun onStartBusiness(name: String, industry: BusinessIndustry, investment: Int) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.startBusiness(character, name, industry, investment)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(
                                R.string.msg_business_started,
                                result.business?.name ?: name
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    val message = when (result.reason) {
                        BusinessFailure.INSUFFICIENT_FUNDS ->
                            context.getString(R.string.msg_business_insufficient)
                        BusinessFailure.MAX_BUSINESSES ->
                            context.getString(R.string.msg_business_max)
                        else -> context.getString(R.string.msg_business_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = message) }
                }
            }
        }
    }

    fun onSellBusiness(businessId: String) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.sellBusiness(character, businessId)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(
                                R.string.msg_business_sold,
                                result.business?.name.orEmpty(),
                                formatMoney(
                                    result.business?.valuation ?: 0,
                                    result.character.countryCode
                                )
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_business_ineligible))
                    }
                }
            }
        }
    }

    fun onLaunchProductService(businessId: String) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.launchProductService(character, businessId)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_business_product_launched),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    val msg = when (result.reason) {
                        BusinessFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_business_action_done)
                        else -> context.getString(R.string.msg_business_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onScaleExpandBusiness(businessId: String) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.scaleExpandBusiness(character, businessId)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_business_scaled, result.business?.name.orEmpty()),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    val msg = when (result.reason) {
                        BusinessFailure.INSUFFICIENT_FUNDS -> context.getString(R.string.msg_business_insufficient)
                        BusinessFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_business_action_done)
                        else -> context.getString(R.string.msg_business_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onPivotBusiness(businessId: String, newIndustry: BusinessIndustry) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.pivotBusiness(character, businessId, newIndustry)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty(),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    val msg = when (result.reason) {
                        BusinessFailure.INSUFFICIENT_FUNDS -> context.getString(R.string.msg_business_insufficient)
                        BusinessFailure.CANNOT_PIVOT -> context.getString(R.string.msg_business_pivot_failed)
                        BusinessFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_business_action_done)
                        else -> context.getString(R.string.msg_business_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onRaiseCapital(businessId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val business = character.businesses.find { it.id == businessId }
        val errorMsg = when {
            business == null -> context.getString(R.string.msg_business_ineligible)
            business.actionDoneThisYear -> context.getString(R.string.msg_business_action_done)
            business.equityShare < 25 || business.stage == CompanyStage.ENTERPRISE ->
                context.getString(R.string.msg_business_capital_unavailable)
            else -> null
        }
        if (errorMsg != null) {
            _uiState.update { it.copy(careerMessage = errorMsg) }
            return
        }
        val b = business ?: return
        _uiState.update {
            it.copy(
                activeMoment = ActiveMoment.BusinessPitch(
                    businessId = b.id,
                    businessName = b.name,
                    seed = momentSeed(character, b.id)
                )
            )
        }
    }

    fun onHireFamilyIntoBusiness(businessId: String, personId: String) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.hireFamilyMemberIntoBusiness(character, businessId, personId)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_business_family_hired),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    val msg = when (result.reason) {
                        BusinessFailure.INSUFFICIENT_FUNDS -> context.getString(R.string.msg_business_insufficient)
                        BusinessFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_business_action_done)
                        else -> context.getString(R.string.msg_business_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onLiquidateBusiness(businessId: String) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.liquidateBusiness(character, businessId)) {
                is BusinessResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(
                                R.string.msg_business_liquidated,
                                result.business?.name.orEmpty(),
                                formatMoney(result.cashDelta, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BusinessResult.Failed -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_business_ineligible)) }
                }
            }
        }
    }

    fun onSelectShopAssetPaint(catalogId: String, paintVariant: Int) {
        pendingPurchasePaints[catalogId] = paintVariant
    }

    fun onSelectOutfitPreset(presetId: String?) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val nextAvatar = character.avatarConfig.copy(outfitPresetId = presetId)
        val updated = character.copy(avatarConfig = nextAvatar)
        _uiState.update { it.copy(character = updated) }
        viewModelScope.launch {
            persist(updated)
        }
    }

    fun onSelectFrameAndPlate(frameId: String, plateId: String?) {
        val character = _uiState.value.character ?: return
        val updated = character.copy(
            avatarConfig = character.avatarConfig.copy(backgroundPlateId = plateId)
        )
        _uiState.update { it.copy(character = updated, equippedFrameId = frameId) }
        viewModelScope.launch {
            collectionsRepository.equipPortraitFrame(frameId)
            persist(updated)
        }
    }

    fun onPurchaseAsset(catalogId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val catalogItem = AssetCatalog.findById(catalogId)
        if (catalogItem == null || !catalogItem.isPurchasable) {
            _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_purchase_insufficient)) }
            return
        }
        val stickerPrice = financeEngine.effectivePurchasePrice(character, catalogItem)
        if (character.stats.money < stickerPrice) {
            _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_purchase_insufficient)) }
            return
        }
        val displayName = AssetCatalog.withPropertyListings(
            character.countryCode,
            carMakeCatalog,
            streetCatalog
        ).find { it.id == catalogItem.id }?.name ?: catalogItem.name
        _uiState.update {
            it.copy(
                activeMoment = ActiveMoment.Haggle(
                    catalogId = catalogId,
                    itemName = displayName,
                    stickerPrice = stickerPrice,
                    seed = momentSeed(character, catalogId)
                )
            )
        }
    }

    fun onPurchaseWithMortgage(catalogId: String, downPaymentPercent: Int, termYears: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val chosenPaint = pendingPurchasePaints.remove(catalogId) ?: -1
            when (
                val result = gameEngine.purchaseWithMortgage(
                    character = character,
                    catalogId = catalogId,
                    downPaymentPercent = downPaymentPercent,
                    termYears = termYears,
                    paintVariant = chosenPaint
                )
            ) {
                is FinanceEngine.MortgagePurchaseResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_mortgage_approved),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.MortgagePurchaseResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_purchase_insufficient))
                    }
                }
                is FinanceEngine.MortgagePurchaseResult.RejectedCredit -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_mortgage_credit_rejected, result.creditScore))
                    }
                }
                is FinanceEngine.MortgagePurchaseResult.NotEligible -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_credit_ineligible))
                    }
                }
            }
        }
    }

    fun onSellAsset(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val updatedCharacter = gameEngine.sellAsset(character, assetId)
            persist(updatedCharacter)
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    assetsMessage = context.getString(R.string.msg_asset_sold),
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    fun onDesignateFamilyEstate(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updatedCharacter = gameEngine.designateFamilyEstate(character, assetId)
            if (updatedCharacter == character) return@launch
            persist(updatedCharacter)
            val isNowEstate = updatedCharacter.assets.find { it.id == assetId }?.isFamilyEstate == true
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    assetsMessage = updatedCharacter.eventLog.firstOrNull(),
                    lifePulseMessage = if (isNowEstate) {
                        context.getString(R.string.estate_badge_preserved)
                    } else null
                )
            }
        }
    }

    fun onPayMortgage(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val updated = gameEngine.payOffMortgage(character, assetId)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = "Mortgage paid in full!",
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
        }
    }

    fun onPrepayMortgagePrincipal(assetId: String, amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.prepayMortgagePrincipal(character, assetId, amount)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = context.getString(R.string.msg_mortgage_principal_prepaid),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
        }
    }

    fun onServiceAsset(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.serviceAsset(character, assetId)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = context.getString(R.string.msg_asset_serviced),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
        }
    }

    fun willBeneficiaries(): List<com.maisha.game.data.model.Person> {
        val character = _uiState.value.character ?: return emptyList()
        return gameEngine.willBeneficiaries(character)
    }

    fun onInvestFunds(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.investFunds(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_invest_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount,
                is FinanceEngine.InvestmentResult.BelowMinimum -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_invest_cannot_afford))
                    }
                }
            }
        }
    }

    fun onWithdrawFunds(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.withdrawFunds(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_withdraw_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount,
                is FinanceEngine.InvestmentResult.BelowMinimum -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_withdraw_insufficient))
                    }
                }
            }
        }
    }

    fun onDepositSavings(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.depositSavings(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_savings_deposit_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount,
                is FinanceEngine.InvestmentResult.BelowMinimum -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
            }
        }
    }

    fun onWithdrawSavings(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.withdrawSavings(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_savings_withdraw_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount,
                is FinanceEngine.InvestmentResult.BelowMinimum -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
            }
        }
    }

    fun onDepositJuniorTrust(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.age >= 18) return
        viewModelScope.launch {
            when (val result = gameEngine.depositJuniorTrust(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_junior_trust_deposit_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
                is FinanceEngine.InvestmentResult.BelowMinimum -> Unit
            }
        }
    }

    private fun handleBillingPurchaseEvent(event: BillingPurchaseEvent) {
        when (event) {
            is BillingPurchaseEvent.CashVoucherPurchased -> {
                val current = _uiState.value.character ?: return
                val scaledCash = EconomyScaler.scaleAmount(event.baseCashAmountKenya, current.countryCode)
                val updatedMoney = current.stats.money + scaledCash
                val voucherTitle = when (event.productId) {
                    BillingProducts.PRODUCT_CASH_STARTER -> "Starter Vault Voucher"
                    BillingProducts.PRODUCT_CASH_FORTUNE -> "Fortune Vault Voucher"
                    BillingProducts.PRODUCT_CASH_TYCOON -> "Tycoon Treasury Voucher"
                    else -> "Dynasty Cash Voucher"
                }
                val log = "Redeemed $voucherTitle for ${com.maisha.game.util.formatMoney(scaledCash, current.countryCode)} in local currency."
                val updatedCharacter = current.copy(
                    stats = current.stats.copy(money = updatedMoney),
                    eventLog = com.maisha.game.domain.EventLogCap.prepend(current.eventLog, log)
                )
                viewModelScope.launch {
                    persistImmediate(updatedCharacter)
                    _uiState.update {
                        it.copy(
                            character = updatedCharacter,
                            netWorth = financeEngine.calculateNetWorth(updatedCharacter),
                            actionMessage = log
                        )
                    }
                }
            }
            is BillingPurchaseEvent.PermanentUnlockPurchased -> {
                val message = when (event.productId) {
                    BillingProducts.PRODUCT_UNLOCK_AD_FREE -> "Ad-Free Dynasty unlocked! All ads permanently removed."
                    BillingProducts.PRODUCT_UNLOCK_CREATOR_PASS -> "Dynasty Creator Pass unlocked! Custom editor enabled."
                    else -> "Permanent unlock activated!"
                }
                _uiState.update { it.copy(actionMessage = message) }
            }
            is BillingPurchaseEvent.PurchaseFailed -> {
                _uiState.update { it.copy(actionMessage = event.message) }
            }
        }
    }

    fun onLaunchPurchaseFlow(activity: Activity, productId: String) {
        billingManager.launchPurchaseFlow(activity, productId)
    }

    fun onDepositCountryInstrument(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.depositCountryInstrument(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.character.eventLog.firstOrNull(),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.BelowMinimum -> {
                    _uiState.update {
                        it.copy(
                            assetsMessage = context.getString(
                                R.string.country_finance_min_deposit,
                                com.maisha.game.util.formatMoney(result.minAmount, character.countryCode)
                            )
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
            }
        }
    }

    fun onWithdrawCountryInstrument(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.withdrawCountryInstrument(character, amount)) {
                is FinanceEngine.InvestmentResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.character.eventLog.firstOrNull(),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.InvestmentResult.InsufficientFunds,
                is FinanceEngine.InvestmentResult.InvalidAmount -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
                else -> Unit
            }
        }
    }

    fun onSendRemittance(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.remitMoneyHome(character, amount)) {
                is FinanceEngine.RemittanceResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.character.eventLog.firstOrNull(),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.RemittanceResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_savings_cannot_afford))
                    }
                }
                is FinanceEngine.RemittanceResult.NotLivingAbroad -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.remittance_not_abroad))
                    }
                }
                is FinanceEngine.RemittanceResult.NoFamilyAtHome -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.remittance_no_family))
                    }
                }
                is FinanceEngine.RemittanceResult.InvalidAmount -> Unit
            }
        }
    }

    fun onSetLivingStandard(standard: com.maisha.game.data.model.LivingStandard) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.setLivingStandard(character, standard)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = context.getString(R.string.msg_living_standard_updated),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
        }
    }

    fun onSetWorkEffort(effort: com.maisha.game.data.model.WorkEffort) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.setPlannedWorkEffort(character, effort)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = context.getString(R.string.msg_work_effort_set)
                )
            }
        }
    }

    fun onSelectCareerBranch(branchId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.selectCareerBranch(character, branchId)
            persist(updated)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun onTrainCompetency(
        action: com.maisha.game.data.model.TrainingActionType,
        focusCompetency: com.maisha.game.data.model.CompetencyType?
    ) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val res = gameEngine.trainCompetency(character, action, focusCompetency)) {
                is com.maisha.game.domain.career.TrainingResult.Success -> {
                    persist(res.character)
                    _uiState.update {
                        it.copy(
                            character = res.character,
                            eligibleJobs = careerEngine.getEligibleJobs(res.character),
                            careerMessage = res.message
                        )
                    }
                }
                is com.maisha.game.domain.career.TrainingResult.Failed -> {
                    _uiState.update { it.copy(careerMessage = res.message) }
                }
            }
        }
    }

    fun onSetYearPlan(plan: com.maisha.game.data.model.YearPlan) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = careerEngine.setYearPlan(character, plan)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onApplyAutoYearPlan(effort: com.maisha.game.data.model.WorkEffort) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = careerEngine.setPlannedWorkEffort(character, effort)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onStartStretchProject(template: com.maisha.game.data.model.StretchProject) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = com.maisha.game.domain.career.WorkYearEngine.startStretchProject(character, template)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onShareStretchProject(projectId: String, coworkerId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = com.maisha.game.domain.career.WorkYearEngine.shareStretchProject(character, projectId, coworkerId)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onAppealPerformanceReview() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = com.maisha.game.domain.career.WorkYearEngine.appealPerformanceReview(character)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onDismissReviewDay() {
        val character = _uiState.value.character ?: return
        val updated = com.maisha.game.domain.career.WorkYearEngine.dismissReviewDay(character)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onSubmitJobApplication(jobId: String, referralContactId: String?) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, app) = com.maisha.game.domain.career.JobMarketEngine.submitApplication(
            character = character,
            jobId = jobId,
            referralContactId = referralContactId
        )
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                careerMessage = if (app != null) {
                    "Applied for ${app.jobTitle} at ${app.employer.name} (${app.stage.name.lowercase()})."
                } else {
                    "Application could not be submitted (max 5 open or cooldown active)."
                }
            )
        }
    }

    fun onNegotiateOffer(offerId: String, tactic: com.maisha.game.domain.NegotiationTactics, askPercent: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val outcome = com.maisha.game.domain.career.JobMarketEngine.negotiateJobOffer(
            character = character,
            offerId = offerId,
            tactic = tactic,
            requestedAskPercent = askPercent
        )
        viewModelScope.launch { persist(outcome.character) }
        _uiState.update { it.copy(character = outcome.character, careerMessage = outcome.message) }
    }

    fun onAcceptJobOffer(offerId: String, mode: com.maisha.game.data.model.ResignationMode) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = com.maisha.game.domain.career.JobMarketEngine.acceptOffer(character, offerId, mode)
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                eligibleJobs = careerEngine.getEligibleJobs(updated),
                careerMessage = if (updated.career.activeCounterOffer != null) {
                    "${updated.career.activeCounterOffer.employerName} sent a counter-offer!"
                } else {
                    updated.career.currentJob?.let { j -> "Joined ${updated.career.companyName} as ${j.title}!" }
                }
            )
        }
    }

    fun onResolveCounterOffer(acceptCounter: Boolean, mode: com.maisha.game.data.model.ResignationMode) {
        val character = _uiState.value.character ?: return
        val updated = com.maisha.game.domain.career.JobMarketEngine.resolveCounterOffer(character, acceptCounter, mode)
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                eligibleJobs = careerEngine.getEligibleJobs(updated),
                careerMessage = if (acceptCounter) "Accepted your current employer's counter-offer!" else "Completed move to new employer."
            )
        }
    }

    fun onResignWithNotice(mode: com.maisha.game.data.model.ResignationMode) {
        val character = _uiState.value.character ?: return
        val updated = com.maisha.game.domain.career.JobMarketEngine.resignCurrentJob(character, mode)
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                eligibleJobs = careerEngine.getEligibleJobs(updated),
                careerMessage = "Resigned from your position."
            )
        }
    }

    fun onReconnectNetworkContact(contactId: String) {
        val character = _uiState.value.character ?: return
        val updated = com.maisha.game.domain.career.JobMarketEngine.reconnectWithContact(character, contactId)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated) }
    }

    fun onLaunchPanelInterviewForApp(applicationId: String) {
        val character = _uiState.value.character ?: return
        val app = character.career.openApplications.firstOrNull { it.id == applicationId } ?: return
        val session = com.maisha.game.domain.career.JobMarketEngine.generatePanelInterview(character, app)
        // Resolve panel immediately via ActiveMoment/JobInterviewDialog if desired
        _uiState.update { it.copy(activeJobInterview = session) }
    }

    fun onCashOutEquityGrant(grantId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, payout) = com.maisha.game.domain.career.CompensationEngine.cashOutEquityGrant(character, grantId)
        if (payout <= 0) return
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                careerMessage = "Cashed out vested shares for ${com.maisha.game.util.formatMoney(payout, character.countryCode)}!"
            )
        }
    }

    fun onResolveRivalLoss(response: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val updated = com.maisha.game.domain.career.WorkplaceV2Engine.resolveRivalLossChoice(character, response)
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                careerMessage = "Resolved promotion rivalry outcome."
            )
        }
    }

    fun onAdoptProtege(personId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.WorkplaceV2Engine.adoptProtege(character, personId)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onManagerAction(personId: String?, action: com.maisha.game.data.model.ManagerReportAction) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.WorkplaceV2Engine.performManagerAction(
            character = character,
            personId = personId,
            action = action
        )
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onExecuteExecDecision(type: com.maisha.game.data.model.ExecDecisionType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.WorkplaceV2Engine.executeStrategicDecision(character, type)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onJobModeAction(actionId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val outcome = com.maisha.game.domain.career.modes.JobModeEngine.performDeskAction(character, actionId)
        viewModelScope.launch { persist(outcome.character) }
        _uiState.update { it.copy(character = outcome.character, careerMessage = outcome.message) }
    }

    fun onCountryWorkAction(actionId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = when {
            actionId == "CIVIL_EXAM" -> com.maisha.game.domain.career.CountryWorkEngine.sitCivilServiceExam(character)
            actionId == "APPRENTICESHIP" -> com.maisha.game.domain.career.CountryWorkEngine.enrollCountryApprenticeship(character)
            actionId == "NATIONAL_SERVICE" -> com.maisha.game.domain.career.CountryWorkEngine.completeNationalServiceYear(character)
            actionId == "INFORMAL_SHIFT" -> com.maisha.game.domain.career.CountryWorkEngine.workInformalRole(character)
            actionId.startsWith("OVERSEAS:") -> {
                val host = actionId.removePrefix("OVERSEAS:").takeIf { it.isNotBlank() }
                com.maisha.game.domain.career.CountryWorkEngine.startOverseasContract(character, host)
            }
            else -> character to "No country pathway action taken."
        }
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onWorkLifeAction(action: com.maisha.game.data.model.LeaveActionType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.WorkLifeEngine.takeLeaveAction(character, action)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onSelectGapExplanation(reason: com.maisha.game.data.model.GapExplanationReason) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.SeparationAndComebackEngine.selectGapExplanation(character, reason)
        viewModelScope.launch { persist(updated) }
        _uiState.update { it.copy(character = updated, careerMessage = message) }
    }

    fun onComebackAction(action: com.maisha.game.data.model.ComebackActionType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.SeparationAndComebackEngine.performComebackAction(
            character = character,
            action = action,
            businessEngine = com.maisha.game.domain.BusinessEngine(financeEngine)
        )
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                careerMessage = message,
                netWorth = financeEngine.calculateNetWorth(updated)
            )
        }
    }

    fun onEnterFreelance() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.enterFreelanceMode(character)
        applyCareer2Mutation(updated, message)
    }

    fun onWorkGigShift(gigType: com.maisha.game.data.model.GigWorkType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.workGigShift(character, gigType)
        applyCareer2Mutation(updated, message)
    }

    fun onPitchFreelanceClient() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.pitchNewClient(character)
        applyCareer2Mutation(updated, message)
    }

    fun onCollectFreelanceReceivables() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.collectReceivables(character)
        applyCareer2Mutation(updated, message)
    }

    fun onContributeVoluntaryPension(amountScaled: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.contributeVoluntaryPension(character, amountScaled)
        applyCareer2Mutation(updated, message)
    }

    fun onTakeLeapToStartup(
        name: String,
        industry: com.maisha.game.data.model.BusinessIndustry,
        investmentScaled: Int
    ) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.takeLeapToStartup(
            character = character,
            businessName = name,
            industry = industry,
            investmentScaled = investmentScaled,
            businessEngine = com.maisha.game.domain.BusinessEngine(financeEngine)
        )
        applyCareer2Mutation(updated, message)
    }

    fun onSpinOutIntrapreneur(ventureName: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.FreelanceAndLeapEngine.spinOutInternalVenture(
            character = character,
            ventureName = ventureName,
            businessEngine = com.maisha.game.domain.BusinessEngine(financeEngine)
        )
        applyCareer2Mutation(updated, message)
    }

    fun onActivatePhasedRetirement() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.LateCareerAndLegacyEngine.activatePhasedRetirement(character)
        applyCareer2Mutation(updated, message)
    }

    fun onRetireGoldenHandshake() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        when (
            val result = com.maisha.game.domain.career.LateCareerAndLegacyEngine.retireWithGoldenHandshake(
                character = character,
                careerEngine = careerEngine
            )
        ) {
            is RetirementResult.Success -> applyCareer2Mutation(
                updated = result.character,
                message = context.getString(R.string.msg_retired)
            )
            RetirementResult.Ineligible -> _uiState.update {
                it.copy(careerMessage = "Reach age ${CareerEngine.MIN_RETIREMENT_AGE} in an active role to trigger a Golden Handshake retirement.")
            }
        }
    }

    fun onDismissRetirementFarewell() {
        val character = _uiState.value.character ?: return
        val updated = com.maisha.game.domain.career.LateCareerAndLegacyEngine.dismissRetirementFarewell(character)
        applyCareer2Mutation(updated, null)
    }

    fun onPostRetirementConsult() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.LateCareerAndLegacyEngine.postRetirementConsultingShift(character)
        applyCareer2Mutation(updated, message)
    }

    fun onUnretire() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.LateCareerAndLegacyEngine.unretireIntoAdvisoryRole(character)
        applyCareer2Mutation(updated, message)
    }

    fun onContestAgeBiasRefresh() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val (updated, message) = com.maisha.game.domain.career.LateCareerAndLegacyEngine.contestAgeBiasAndRefreshSkills(character)
        applyCareer2Mutation(updated, message)
    }

    private fun applyCareer2Mutation(updated: Character, message: String?) {
        viewModelScope.launch { persist(updated) }
        _uiState.update {
            it.copy(
                character = updated,
                careerMessage = message ?: it.careerMessage,
                eligibleJobs = careerEngine.getEligibleJobs(updated),
                netWorth = financeEngine.calculateNetWorth(updated)
            )
        }
    }

    fun onOfficeAction(action: com.maisha.game.data.model.OfficeAction) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        if (action == com.maisha.game.data.model.OfficeAction.REQUEST_RAISE ||
            action == com.maisha.game.data.model.OfficeAction.ASK_PROMOTION
        ) {
            if (character.career.askPromotionDoneThisYear) {
                _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_office_already_done)) }
                return
            }
            if (character.career.currentJob == null) {
                _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_office_ineligible)) }
                return
            }
            val supervisor = character.career.workplaceRoster.find { it.isSupervisor || it.role == "Supervisor" || it.role == "Boss" }
            val party = NegotiationParty(
                name = supervisor?.name ?: "Director",
                roleTitle = supervisor?.role ?: "Supervisor",
                relationshipLevel = character.career.bossRelationship,
                resistanceLevel = supervisor?.strictness ?: 50,
                avatarSeed = supervisor?.id ?: "boss"
            )
            val challenge = NegotiationChallenge(
                type = if (action == com.maisha.game.data.model.OfficeAction.REQUEST_RAISE) NegotiationType.SALARY_RAISE else NegotiationType.PROMOTION,
                party = party,
                subjectLabel = if (action == com.maisha.game.data.model.OfficeAction.REQUEST_RAISE) "Annual Salary Raise" else "Corporate Promotion",
                baselineRewardLabel = if (action == com.maisha.game.data.model.OfficeAction.REQUEST_RAISE) "+8% Salary" else "Next Corporate Rank"
            )
            _uiState.update { it.copy(activeNegotiation = challenge) }
            return
        }

        viewModelScope.launch {
            when (val result = gameEngine.performOfficeAction(character, action)) {
                is OfficeActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                    if (_uiState.value.activeRoutineDilemma == null && (action == com.maisha.game.data.model.OfficeAction.WORK_HARDER || action == com.maisha.game.data.model.OfficeAction.SLACK_OFF) && com.maisha.game.domain.GameRandom.forCharacter(result.character).nextFloat() <= 0.35f) {
                        onTriggerRoutineDilemma(com.maisha.game.data.model.RoutineCategory.WORK_STUDY)
                    }
                }
                is OfficeActionResult.Denied -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                OfficeActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_office_already_done))
                    }
                }
                OfficeActionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_office_ineligible))
                    }
                }
            }
        }
    }

    fun onWorkplaceAction(personId: String, action: com.maisha.game.data.model.WorkplaceAction) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val (updatedCharacter, result) = gameEngine.handleWorkplaceAction(character, personId, action)
            persist(updatedCharacter)
            val msg = when (result) {
                is com.maisha.game.domain.WorkplaceActionResult.Success -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Denied -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Ineligible -> null
            }
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    careerMessage = msg,
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
            if (result is com.maisha.game.domain.WorkplaceActionResult.Success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else if (result is com.maisha.game.domain.WorkplaceActionResult.Denied) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }
        }
    }

    fun onWorkPipDeliverable() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val (updated, result) = gameEngine.workPipDeliverable(character)
            persist(updated)
            val msg = when (result) {
                is com.maisha.game.domain.WorkplaceActionResult.Success -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Denied -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Ineligible -> null
            }
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = msg,
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            if (result is com.maisha.game.domain.WorkplaceActionResult.Success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }
        }
    }

    fun onRebutPipWithHR() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val (updated, result) = gameEngine.rebutPipWithHR(character)
            persist(updated)
            val msg = when (result) {
                is com.maisha.game.domain.WorkplaceActionResult.Success -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Denied -> result.message
                is com.maisha.game.domain.WorkplaceActionResult.Ineligible -> null
            }
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = msg,
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            if (result is com.maisha.game.domain.WorkplaceActionResult.Success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }
        }
    }

    fun onSetStudyEffort(effort: StudyEffort) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.setPlannedStudyEffort(character, effort)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = context.getString(R.string.msg_study_effort_set)
                )
            }
        }
    }

    /** Ensures enrolled lives have a current exam schedule (for older saves). */
    fun onSyncExamSchedule() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.refreshExamSchedule(character)
            if (updated == character) return@launch
            persist(updated)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun onPerformStudySession() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performStudySession(character)) {
                is StudySessionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_study_session_success),
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                    if (_uiState.value.activeRoutineDilemma == null && com.maisha.game.domain.GameRandom.forCharacter(result.character).nextFloat() <= 0.35f) {
                        onTriggerRoutineDilemma(com.maisha.game.data.model.RoutineCategory.WORK_STUDY)
                    }
                }
                StudySessionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_study_session_ineligible))
                    }
                }
            }
        }
    }

    fun onJoinSchoolClub(club: SchoolClub) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.joinSchoolClub(character, club)
            if (updated.education.schoolClub == club) {
                persist(updated)
                _uiState.update {
                    it.copy(
                        character = updated,
                        careerMessage = context.getString(R.string.msg_club_joined)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(careerMessage = context.getString(R.string.msg_club_join_failed))
                }
            }
        }
    }

    fun onPerformClubActivity(intensity: ClubPracticeIntensity = ClubPracticeIntensity.NORMAL) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performClubActivity(character, intensity)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                is ClubActivityResult.Dropped -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_activity_already_done))
                    }
                }
                ClubActivityResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_activity_ineligible))
                    }
                }
            }
        }
    }

    fun onClaimClubMajorEvent() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.claimClubMajorEvent(character)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_event_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_event_ineligible))
                    }
                }
            }
        }
    }

    fun onHostClubFundraiser() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.hostClubFundraiser(character)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_fundraiser_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_fundraiser_ineligible))
                    }
                }
            }
        }
    }

    fun onChallengeRivalSchool() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.challengeRivalSchool(character)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_rivalry_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_rivalry_ineligible))
                    }
                }
            }
        }
    }

    fun onLeadClubStrategy() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.leadClubStrategy(character)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_strategy_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_strategy_ineligible))
                    }
                }
            }
        }
    }

    fun onMentorClubJunior() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.mentorClubJunior(character)) {
                is ClubActivityResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                }
                ClubActivityResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_mentoring_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_club_mentoring_ineligible))
                    }
                }
            }
        }
    }

    fun onLeaveSchoolClub() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.leaveSchoolClub(character)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = context.getString(R.string.msg_club_left)
                )
            }
        }
    }

    fun onPerformSchoolActivity(
        activity: com.maisha.game.data.model.SchoolActivity,
        targetPersonId: String? = null
    ) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        if (activity == com.maisha.game.data.model.SchoolActivity.CONFRONT_BULLY) {
            if (character.education.socialActionDoneThisYear) {
                _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_school_action_already_done)) }
                return
            }
            val bully = character.education.schoolPeople.find {
                (targetPersonId != null && it.id == targetPersonId) || it.role == com.maisha.game.data.model.SchoolRole.BULLY
            }
            if (bully == null) {
                _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_school_person_missing)) }
                return
            }
            val party = NegotiationParty(
                name = bully.name,
                roleTitle = "School Bully",
                relationshipLevel = bully.relationshipLevel,
                resistanceLevel = 60,
                avatarSeed = bully.id
            )
            val challenge = NegotiationChallenge(
                type = NegotiationType.CONFRONT_BULLY,
                party = party,
                subjectLabel = "Hallway Confrontation",
                baselineRewardLabel = "Stand your ground / Defuse bully"
            )
            _uiState.update { it.copy(activeNegotiation = challenge) }
            return
        }

        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.performSchoolActivity(character, activity, targetPersonId)) {
                is SchoolActionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_action_already_done))
                    }
                }
                SchoolActionResult.PersonNotFound -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_person_missing))
                    }
                }
                SchoolActionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_action_ineligible))
                    }
                }
            }
        }
    }

    fun onSchoolPersonInteraction(
        personId: String,
        action: com.maisha.game.data.model.SchoolPersonAction
    ) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.handleSchoolPersonInteraction(character, personId, action)) {
                is SchoolInteractionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolInteractionResult.PersonNotFound -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_person_missing))
                    }
                }
                SchoolInteractionResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_gift_broke))
                    }
                }
                SchoolInteractionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_person_action_ineligible))
                    }
                }
            }
        }
    }

    fun onResolveExpulsionHearing(choice: com.maisha.game.data.model.ExpulsionHearingChoice) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.resolveExpulsionHearing(character, choice)
            persistImmediate(updated)
            processMidLifeAchievements(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = context.getString(R.string.msg_hearing_resolved),
                    netWorth = financeEngine.calculateNetWorth(updated),
                    headerExpression = ExpressionResolver.resolveExpression(updated, null)
                )
            }
        }
    }

    fun onServeDetention() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.serveDetention(character)) {
                is SchoolDisciplineResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolDisciplineResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_serve_detention_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_serve_detention_ineligible))
                    }
                }
            }
        }
    }

    fun onApologizeToPrincipal() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.apologizeToPrincipal(character)) {
                is SchoolDisciplineResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolDisciplineResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_principal_appeal_already_done))
                    }
                }
                SchoolDisciplineResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_principal_appeal_broke))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_principal_appeal_ineligible))
                    }
                }
            }
        }
    }

    fun onExamPrepChoice(choice: com.maisha.game.data.model.ExamPrepChoice) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performExamPrepAction(character, choice)) {
                is ExamPrepResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ExamPrepResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_exam_prep_already_done))
                    }
                }
                ExamPrepResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_exam_prep_ineligible))
                    }
                }
            }
        }
    }

    fun onExploreChildhoodAptitude(aptitude: com.maisha.game.data.model.ChildhoodAptitude) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.exploreChildhoodAptitude(character, aptitude)) {
                is ChildhoodAptitudeResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ChildhoodAptitudeResult.AlreadyDoneThisYear -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_childhood_aptitude_already_done))
                    }
                }
                ChildhoodAptitudeResult.TooYoung -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_childhood_aptitude_too_young))
                    }
                }
                ChildhoodAptitudeResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_childhood_aptitude_ineligible))
                    }
                }
            }
        }
    }

    fun onPracticePassion(chosenTrack: com.maisha.game.data.model.ChildhoodAptitude? = null) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.practicePassion(character, chosenTrack)) {
                is ChildhoodAptitudeResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                ChildhoodAptitudeResult.AlreadyDoneThisYear -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_passion_already_done))
                    }
                }
                ChildhoodAptitudeResult.TooYoung,
                ChildhoodAptitudeResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_passion_ineligible))
                    }
                }
            }
        }
    }

    fun onJoinSchoolClique(clique: com.maisha.game.data.model.SchoolClique) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.joinSchoolClique(character, clique)) {
                is SchoolActionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_clique_already_member))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_action_ineligible))
                    }
                }
            }
        }
    }

    fun onMingleWithSchoolClique() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.mingleWithSchoolClique(character)) {
                is SchoolActionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                }
                SchoolActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_action_already_done))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_school_action_ineligible))
                    }
                }
            }
        }
    }

    fun onRequestCurfewExtension() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            val (updated, message) = gameEngine.requestCurfewExtension(character)
            persist(updated)
            processMidLifeAchievements(updated)
            appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, character.countryCode))
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = message,
                    netWorth = financeEngine.calculateNetWorth(updated),
                    headerExpression = ExpressionResolver.resolveExpression(updated, null)
                )
            }
        }
    }

    fun onStartCareerTrack(track: CareerTrack) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.startCareerTrack(character, track)
            if (updated.career.careerTrack == track) {
                persist(updated)
                _uiState.update {
                    it.copy(
                        character = updated,
                        careerMessage = context.getString(R.string.msg_track_started)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(careerMessage = context.getString(R.string.msg_track_start_failed))
                }
            }
        }
    }

    fun onEnrollInUniversity(
        major: com.maisha.game.data.model.UniversityMajor,
        funding: com.maisha.game.data.model.UniversityFunding
    ) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.enrollInUniversity(character, major, funding)) {
                is EducationEngine.UniversityEnrollResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(
                                R.string.msg_university_enrolled,
                                result.message
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(
                                result.character,
                                null
                            )
                        )
                    }
                }
                EducationEngine.UniversityEnrollResult.Ineligible -> {
                    _uiState.update {
                        it.copy(
                            careerMessage = context.getString(R.string.msg_university_ineligible)
                        )
                    }
                }
                EducationEngine.UniversityEnrollResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(
                            careerMessage = context.getString(
                                R.string.msg_university_insufficient_funds
                            )
                        )
                    }
                }
                EducationEngine.UniversityEnrollResult.ScholarshipDenied -> {
                    _uiState.update {
                        it.copy(
                            careerMessage = context.getString(
                                R.string.msg_university_scholarship_denied
                            )
                        )
                    }
                }
            }
        }
    }

    fun onCampusJob() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performCampusJob(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                EducationEngine.UniversityActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_campus_job_done))
                    }
                }
                EducationEngine.UniversityActionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_campus_job_ineligible))
                    }
                }
            }
        }
    }

    fun onUniversityInternship() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performInternship(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                EducationEngine.UniversityActionResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_internship_done))
                    }
                }
                EducationEngine.UniversityActionResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_internship_ineligible))
                    }
                }
            }
        }
    }

    fun onCampusMixer() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performCampusMixer(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_university_action_ineligible))
                    }
                }
            }
        }
    }

    fun onProfessorOfficeHours() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performProfessorOfficeHours(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_university_action_ineligible))
                    }
                }
            }
        }
    }

    fun onExamAllNighter() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performExamAllNighter(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_university_action_ineligible))
                    }
                }
            }
        }
    }

    fun onCampusRivalryPrank() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.performCampusRivalryPrank(character)) {
                is EducationEngine.UniversityActionResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_university_action_ineligible))
                    }
                }
            }
        }
    }

    fun onRepayStudentLoan(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.repayStudentLoan(character, amount)) {
                is FinanceEngine.StudentLoanRepayResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(
                                R.string.msg_loan_repaid,
                                formatMoney(result.paid, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                FinanceEngine.StudentLoanRepayResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_loan_repay_funds))
                    }
                }
                FinanceEngine.StudentLoanRepayResult.NoBalance -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_loan_repay_none))
                    }
                }
                FinanceEngine.StudentLoanRepayResult.InvalidAmount -> Unit
            }
        }
    }

    fun onDrawCreditLine(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.drawCreditLine(character, amount)) {
                is FinanceEngine.CreditActionResult.Success -> {
                    persist(result.character)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                FinanceEngine.CreditActionResult.LimitExceeded -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_credit_limit_exceeded)) }
                }
                FinanceEngine.CreditActionResult.Ineligible,
                FinanceEngine.CreditActionResult.InsufficientFunds,
                FinanceEngine.CreditActionResult.InvalidAmount -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_credit_ineligible)) }
                }
            }
        }
    }

    fun onRepayCreditLine(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.repayCreditLine(character, amount)) {
                is FinanceEngine.CreditActionResult.Success -> {
                    persist(result.character)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                FinanceEngine.CreditActionResult.InsufficientFunds -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_loan_repay_funds)) }
                }
                else -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_credit_ineligible)) }
                }
            }
        }
    }

    fun onDeclareBankruptcy() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.declareBankruptcy(character)) {
                is FinanceEngine.CreditActionResult.Success -> {
                    persist(result.character)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_credit_ineligible)) }
                }
            }
        }
    }

    fun onPracticeCareerTrack() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.practiceCareerTrack(character)) {
                is CareerTrackPracticeResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(R.string.msg_track_practice_success)
                        )
                    }
                }
                CareerTrackPracticeResult.MaxLevel -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_track_max_level))
                    }
                }
                CareerTrackPracticeResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_track_practice_ineligible))
                    }
                }
            }
        }
    }

    fun onTrainTalent(training: TalentTraining) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.trainTalent(character, training)) {
                is TalentTrainingResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            actionMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                TalentTrainingResult.AlreadyDone -> {
                    val message = context.getString(R.string.msg_talent_already_trained)
                    _uiState.update {
                        it.copy(careerMessage = message, actionMessage = message)
                    }
                }
                TalentTrainingResult.CannotAfford -> {
                    val message = context.getString(R.string.msg_talent_cannot_afford)
                    _uiState.update {
                        it.copy(careerMessage = message, actionMessage = message)
                    }
                }
                TalentTrainingResult.Ineligible -> Unit
            }
        }
    }

    fun onSignEndorsement() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.signEndorsementDeal(character)) {
                is EndorsementResult.Success -> {
                    persist(result.character)
                    val message = context.getString(
                        R.string.msg_endorsement_signed,
                        formatMoney(result.yearlyPayout, result.character.countryCode)
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = message,
                            actionMessage = message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                EndorsementResult.AlreadySigned -> {
                    val message = context.getString(R.string.msg_endorsement_already)
                    _uiState.update {
                        it.copy(careerMessage = message, actionMessage = message)
                    }
                }
                EndorsementResult.Ineligible -> {
                    val message = context.getString(R.string.msg_endorsement_ineligible)
                    _uiState.update {
                        it.copy(careerMessage = message, actionMessage = message)
                    }
                }
            }
        }
    }

    fun onDropEndorsement() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.dropEndorsementDeal(character)
            if (updated === character) return@launch
            persist(updated)
            val message = context.getString(R.string.msg_endorsement_dropped)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = message,
                    actionMessage = message
                )
            }
        }
    }

    fun onLeaveCareerTrack() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        if (character.career.careerTrack == CareerTrack.NONE) return
        viewModelScope.launch {
            val updated = gameEngine.leaveCareerTrack(character)
            persist(updated)
            val message = context.getString(R.string.msg_left_career_track)
            _uiState.update {
                it.copy(character = updated, careerMessage = message)
            }
        }
    }

    fun onPerformPrisonActivity(activity: PrisonActivity) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        if (activity == PrisonActivity.PRISON_ESCAPE_ATTEMPT) {
            _uiState.update {
                it.copy(activePrisonBreak = gameEngine.startPrisonBreakSession(character))
            }
            return
        }
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.performPrisonActivity(character, activity)) {
                is PrisonActivityResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_prison_activity_success)
                        )
                    }
                }
                PrisonActivityResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_prison_activity_ineligible))
                    }
                }
            }
        }
    }

    fun onSaveWill(will: Map<String, Int>?) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = runCatching { gameEngine.updateWill(character, will) }.getOrElse {
                _uiState.update {
                    it.copy(assetsMessage = context.getString(R.string.msg_will_invalid))
                }
                return@launch
            }
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = context.getString(
                        if (will == null) R.string.msg_will_cleared else R.string.msg_will_saved
                    )
                )
            }
        }
    }

    fun onRentOutProperty(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.rentOutProperty(character, assetId)) {
                is FinanceEngine.RentalResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_property_rented),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_rent_out_failed))
                    }
                }
            }
        }
    }

    fun onEvictTenant(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.evictTenant(character, assetId)) {
                is FinanceEngine.RentalResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_tenant_evicted),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.RentalResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_evict_cannot_afford))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_evict_failed))
                    }
                }
            }
        }
    }

    fun onAdoptChild() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.adoptChild(character)) {
                is AdoptChildResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    checkWeeklyChallengeRibbons(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_adopt_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                AdoptChildResult.TooYoung -> {
                    _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_adopt_too_young)) }
                }
                AdoptChildResult.InsufficientFunds -> {
                    _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_adopt_funds)) }
                }
                AdoptChildResult.Ineligible -> Unit
            }
        }
    }

    fun onWorkPartTime(job: PartTimeJob) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.workPartTime(character, job)) {
                is PartTimeJobResult.Success -> {
                    persist(result.character)
                    checkWeeklyChallengeRibbons(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    val message = context.getString(
                        R.string.msg_part_time_success,
                        formatMoney(result.payout, result.character.countryCode)
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = message,
                            careerMessage = message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                PartTimeJobResult.AlreadyWorked -> {
                    val message = context.getString(R.string.msg_part_time_already)
                    _uiState.update {
                        it.copy(actionMessage = message, careerMessage = message)
                    }
                }
                PartTimeJobResult.Ineligible -> Unit
            }
        }
    }

    fun onQuitPartTimeJob() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.quitPartTimeJob(character)) {
                is QuitPartTimeResult.Success -> {
                    persist(result.character)
                    val message = context.getString(R.string.msg_part_time_quit)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = message,
                            careerMessage = message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                QuitPartTimeResult.Ineligible -> Unit
            }
        }
    }

    fun onRestStudentEnergy() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.restToRecoverEnergy(character)) {
                is StudentEnergyRestResult.Success -> {
                    persist(result.character)
                    val message = context.getString(
                        R.string.msg_energy_rest_success,
                        result.energyGained
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = message,
                            careerMessage = message
                        )
                    }
                }
                StudentEnergyRestResult.AlreadyRested -> {
                    val message = context.getString(R.string.msg_energy_rest_already)
                    _uiState.update {
                        it.copy(actionMessage = message, careerMessage = message)
                    }
                }
                StudentEnergyRestResult.Ineligible -> Unit
            }
        }
    }

    fun onRequestExpungement() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.requestExpungement(character)) {
                is ExpungementResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    checkWeeklyChallengeRibbons(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_expunge_success)
                        )
                    }
                }
                is ExpungementResult.Denied -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_expunge_denied)
                        )
                    }
                }
                ExpungementResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_expunge_ineligible))
                    }
                }
                ExpungementResult.InsufficientFunds -> {
                    _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_purchase_insufficient)) }
                }
            }
        }
    }

    fun onRenovateAsset(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.renovateAsset(character, assetId)) {
                is RenovateResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    checkWeeklyChallengeRibbons(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_renovate_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                RenovateResult.InsufficientFunds -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_purchase_insufficient)) }
                }
                RenovateResult.NotEligible -> {
                    _uiState.update { it.copy(assetsMessage = context.getString(R.string.msg_renovate_ineligible)) }
                }
                RenovateResult.AssetNotFound -> Unit
            }
        }
    }

    fun onSetPortfolioStrategy(strategy: PortfolioStrategy) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.setPortfolioStrategy(character, strategy)
            persist(updated)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun onSetPortfolioAllocation(allocation: com.maisha.game.data.model.PortfolioAllocation) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.setPortfolioAllocation(character, allocation)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    assetsMessage = context.getString(R.string.msg_portfolio_rebalanced)
                )
            }
        }
    }

    fun onTakeLicenseExam(license: com.maisha.game.data.model.CareerLicense) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.takeLicenseExam(character, license)) {
                is com.maisha.game.domain.LicenseExamResult.Passed -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.LicenseExamResult.Failed -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message
                        )
                    }
                }
                com.maisha.game.domain.LicenseExamResult.InsufficientFunds -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_business_insufficient)) }
                }
                com.maisha.game.domain.LicenseExamResult.AlreadyLicensed -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_license_already_earned)) }
                }
                com.maisha.game.domain.LicenseExamResult.AlreadyAttempted -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_license_already_attempted)) }
                }
                com.maisha.game.domain.LicenseExamResult.Ineligible -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_license_ineligible)) }
                }
            }
        }
    }

    fun onEarnAdultSecondaryDiploma() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.earnAdultSecondaryDiploma(character)) {
                is com.maisha.game.domain.AdultEducationResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                com.maisha.game.domain.AdultEducationResult.InsufficientFunds -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_business_insufficient)) }
                }
                com.maisha.game.domain.AdultEducationResult.AlreadyAttendedThisYear -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_done_year)) }
                }
                com.maisha.game.domain.AdultEducationResult.AlreadyEarned -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_earned)) }
                }
                com.maisha.game.domain.AdultEducationResult.Ineligible -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_ineligible)) }
                }
            }
        }
    }

    fun onEarnTradeCertificate(certificate: com.maisha.game.data.model.TradeCertificate) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.earnTradeCertificate(character, certificate)) {
                is com.maisha.game.domain.AdultEducationResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                com.maisha.game.domain.AdultEducationResult.InsufficientFunds -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_business_insufficient)) }
                }
                com.maisha.game.domain.AdultEducationResult.AlreadyAttendedThisYear -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_done_year)) }
                }
                com.maisha.game.domain.AdultEducationResult.AlreadyEarned -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_earned)) }
                }
                com.maisha.game.domain.AdultEducationResult.Ineligible -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_adult_edu_ineligible)) }
                }
            }
        }
    }

    fun onRepairAsset(assetId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            when (val result = gameEngine.repairAsset(character, assetId)) {
                is RepairResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            assetsMessage = context.getString(R.string.msg_asset_repaired),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is RepairResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(assetsMessage = context.getString(R.string.msg_repair_insufficient))
                    }
                }
                is RepairResult.AssetNotFound -> Unit
            }
        }
    }

    fun onCareerMessageDismissed() {
        _uiState.update { it.copy(careerMessage = null) }
    }

    fun onAssetsMessageDismissed() {
        _uiState.update { it.copy(assetsMessage = null) }
    }

    fun onFamilyMemberSelected(person: Person) {
        _uiState.update {
            it.copy(
                selectedFamilyMember = person,
                selectedPet = null,
                familyInteractionMessage = null
            )
        }
    }

    fun onFamilyMemberDismissed() {
        _uiState.update { it.copy(selectedFamilyMember = null) }
    }

    fun onPetSelected(pet: com.maisha.game.data.model.Pet) {
        _uiState.update {
            it.copy(
                selectedPet = pet,
                selectedFamilyMember = null,
                familyInteractionMessage = null
            )
        }
    }

    fun onPetDismissed() {
        _uiState.update { it.copy(selectedPet = null) }
    }

    fun onPetCare(petId: String, action: PetCareAction) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.careForPet(character, petId, action)) {
                is PetCareResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            selectedPet = result.character.pets.find { p -> p.id == petId },
                            familyInteractionMessage = resolveDomainString(
                                result.messageKey,
                                result.messageArgs
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                PetCareResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(familyInteractionMessage = context.getString(R.string.msg_pet_cannot_afford))
                    }
                }
                PetCareResult.AlreadyDone -> {
                    _uiState.update {
                        it.copy(familyInteractionMessage = context.getString(R.string.msg_pet_already_done))
                    }
                }
                PetCareResult.NotFound, PetCareResult.Ineligible -> {
                    _uiState.update {
                        it.copy(familyInteractionMessage = context.getString(R.string.msg_pet_care_ineligible))
                    }
                }
            }
        }
    }

    fun onSeekFriendship() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.seekFriendship(character)) {
                is SeekFriendshipResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            relationshipMessage = context.getString(
                                R.string.msg_new_friend,
                                result.friendName
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SeekFriendshipResult.NoLuck -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            relationshipMessage = context.getString(R.string.msg_meet_people_no_luck),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                SeekFriendshipResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_meet_people_cannot_afford))
                    }
                }
                SeekFriendshipResult.AlreadySocialized -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_meet_people_done))
                    }
                }
                SeekFriendshipResult.FriendsFull -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_meet_people_full))
                    }
                }
                SeekFriendshipResult.Ineligible -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_meet_people_ineligible))
                    }
                }
            }
        }
    }

    fun resolveDomainString(key: String, args: List<String>): String {
        val resId = context.resources.getIdentifier(key, "string", context.packageName)
        return if (resId != 0) {
            if (args.isEmpty()) {
                context.getString(resId)
            } else {
                context.getString(resId, *args.map { it.replace("%", "%%") }.toTypedArray())
            }
        } else {
            key
        }
    }

    fun onFamilyInteraction(personId: String, type: InteractionType, giftTier: GiftTier? = null) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val statsBefore = character.stats
            val result = gameEngine.interactWithFamilyMember(character, personId, type, giftTier)
            persist(result.character)
            val statDeltas = buildStatDeltas(statsBefore, result.character.stats, character.countryCode)
            appendStatDeltas(statDeltas)
            _uiState.update {
                it.copy(
                    character = result.character,
                    familyInteractionMessage = resolveDomainString(
                        result.messageKey,
                        result.messageArgs
                    ),
                    selectedFamilyMember = result.character.family.find { person -> person.id == personId },
                    netWorth = financeEngine.calculateNetWorth(result.character),
                    headerExpression = ExpressionResolver.resolveExpression(
                        result.character,
                        ExpressionResolver.outcomeFromInteraction(type)
                    )
                )
            }
            flashExpression(
                result.character,
                ExpressionResolver.resolveExpression(
                    result.character,
                    ExpressionResolver.outcomeFromInteraction(type)
                )
            )
            if (_uiState.value.activeRoutineDilemma == null && type == com.maisha.game.domain.InteractionType.SPEND_TIME && com.maisha.game.domain.GameRandom.forCharacter(result.character).nextFloat() <= 0.35f) {
                onTriggerRoutineDilemma(com.maisha.game.data.model.RoutineCategory.FAMILY_DINNER)
            }
        }
    }

    fun onFamilyInteractionMessageDismissed() {
        _uiState.update { it.copy(familyInteractionMessage = null) }
    }

    fun onFindDate() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val prospects = gameEngine.findDatingProspects(character)
        _uiState.update {
            it.copy(
                datingProspects = prospects,
                showDatingProspects = prospects.isNotEmpty(),
                relationshipMessage = if (prospects.isEmpty()) {
                    if (character.age < 18) context.getString(R.string.msg_date_too_young)
                    else if (character.hasSpouse()) context.getString(R.string.msg_already_in_relationship)
                    else context.getString(R.string.msg_no_prospects)
                } else null
            )
        }
    }

    fun onDismissDatingProspects() {
        _uiState.update { it.copy(showDatingProspects = false, datingProspects = emptyList()) }
    }

    fun onStartDating(prospect: Person) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        when (gameEngine.datingEligibility(character)) {
            StartDatingResult.InsufficientFunds -> {
                _uiState.update {
                    it.copy(relationshipMessage = context.getString(R.string.msg_date_cannot_afford))
                }
            }
            StartDatingResult.Ineligible -> {
                _uiState.update {
                    it.copy(relationshipMessage = context.getString(R.string.msg_date_ineligible))
                }
            }
            null -> {
                _uiState.update {
                    it.copy(
                        showDatingProspects = false,
                        datingProspects = emptyList(),
                        activeMoment = ActiveMoment.DatingBanter(
                            prospect = prospect,
                            seed = momentSeed(character, prospect.id)
                        )
                    )
                }
            }
            else -> Unit
        }
    }

    fun onMakeExclusive(personId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            val (updatedCharacter, success) = gameEngine.makeRelationshipExclusive(character, personId)
            persist(updatedCharacter)
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    relationshipMessage = if (success) "You agreed to be exclusive!" else "They want to keep things casual for now.",
                    selectedFamilyMember = updatedCharacter.family.find { person -> person.id == personId }
                )
            }
        }
    }

    fun onPropose(personId: String, signPrenup: Boolean = false) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        if (signPrenup) {
            val partner = character.family.find { it.id == personId }
            if (partner != null) {
                val party = NegotiationParty(
                    name = partner.name,
                    roleTitle = context.getString(R.string.relation_partner),
                    relationshipLevel = partner.relationshipLevel,
                    resistanceLevel = partner.crazy,
                    avatarSeed = partner.id
                )
                val challenge = NegotiationChallenge(
                    type = NegotiationType.PRENUP,
                    party = party,
                    subjectLabel = context.getString(R.string.dialog_prenup_title),
                    baselineRewardLabel = context.getString(R.string.negotiation_reward_prenup)
                )
                _uiState.update { it.copy(activeNegotiation = challenge) }
                return
            }
        }

        viewModelScope.launch {
            val (updatedCharacter, result) = gameEngine.proposeMarriage(character, personId, signPrenup)
            val message = when (result) {
                is ProposalResult.Accepted -> context.getString(R.string.msg_proposal_accepted)
                ProposalResult.Rejected -> context.getString(R.string.msg_proposal_rejected)
            }
            persist(updatedCharacter)
            processMidLifeAchievements(updatedCharacter)
            if (result is ProposalResult.Accepted) {
                enqueueCelebration(CelebrationType.MARRIAGE)
            }
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    relationshipMessage = message,
                    selectedFamilyMember = updatedCharacter.family.find { person -> person.id == personId },
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    fun onBreakUp(personId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            when (val result = gameEngine.breakUpOrDivorce(character, personId)) {
                is BreakUpResult.Success -> {
                    persist(result.character)
                    val message = if (result.wasMarried) {
                        if (result.settlement > 0) {
                            context.getString(
                                R.string.msg_divorce_settlement,
                                formatMoney(result.settlement, result.character.countryCode)
                            )
                        } else {
                            context.getString(R.string.msg_divorce)
                        }
                    } else {
                        context.getString(R.string.msg_breakup)
                    }
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            selectedFamilyMember = null,
                            relationshipMessage = message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                BreakUpResult.NotPartner -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_breakup))
                    }
                }
            }
        }
    }

    fun onHaveChild() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return

        viewModelScope.launch {
            when (val result = gameEngine.haveChild(character)) {
                is HaveChildResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    enqueueCelebration(CelebrationType.CHILD_BORN)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            relationshipMessage = context.getString(R.string.msg_child_welcome),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                HaveChildResult.NeedSpouse -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_child_need_marriage))
                    }
                }
                HaveChildResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(relationshipMessage = context.getString(R.string.msg_child_cannot_afford))
                    }
                }
            }
        }
    }

    fun onRelationshipMessageDismissed() {
        _uiState.update { it.copy(relationshipMessage = null) }
    }

    fun onAttemptCrime(crimeType: CrimeType) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        val session = gameEngine.startCrimePushLuck(character, crimeType, null)
        _uiState.update { it.copy(activeCrimePushLuck = session) }
    }

    fun onAttemptTargetedCrime(target: com.maisha.game.data.model.CrimeTarget) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        val session = gameEngine.startCrimePushLuck(character, null, target)
        _uiState.update { it.copy(activeCrimePushLuck = session) }
    }

    fun onPushLuckStep(action: PushLuckAction) {
        resolvePushLuckStepInternal(action, nerveBonus = false, steadyNote = false)
    }

    fun onPushLuckWithNerve(input: NerveInput) {
        val character = _uiState.value.character ?: return
        val result = HeistNerveMoment.score(character, input)
        val steady = MomentEngine.nerveBonusActive(result)
        resolvePushLuckStepInternal(PushLuckAction.PUSH_LUCK, nerveBonus = steady, steadyNote = steady)
    }

    fun onAutoResolveCrimePushLuck() {
        val character = _uiState.value.character ?: return
        val result = MomentEngine.auto(MomentKind.HEIST_NERVE, character)
        val steady = MomentEngine.nerveBonusActive(result)
        resolvePushLuckStepInternal(PushLuckAction.PUSH_LUCK, nerveBonus = steady, steadyNote = false)
    }

    private fun resolvePushLuckStepInternal(
        action: PushLuckAction,
        nerveBonus: Boolean,
        steadyNote: Boolean
    ) {
        val character = _uiState.value.character ?: return
        val session = _uiState.value.activeCrimePushLuck ?: return
        val statsBefore = character.stats

        viewModelScope.launch {
            when (val result = gameEngine.resolvePushLuckStepWithNerve(character, session, action, nerveBonus)) {
                is PushLuckStepResult.CashedOut -> {
                    persistImmediate(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            activeCrimePushLuck = null,
                            actionMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is PushLuckStepResult.PushedSuccess -> {
                    enqueueFeedback(
                        FeedbackCue(
                            sound = if (steadyNote) SoundEffect.EVENT_POSITIVE else SoundEffect.BUTTON_TAP,
                            haptic = if (steadyNote) HapticType.SUCCESS else HapticType.LIGHT_TAP
                        )
                    )
                    val msg = if (steadyNote) {
                        "${context.getString(R.string.moment_msg_nerve_steady)} ${result.message}"
                    } else {
                        result.message
                    }
                    _uiState.update {
                        it.copy(
                            activeCrimePushLuck = result.updatedSession,
                            actionMessage = msg
                        )
                    }
                }
                is PushLuckStepResult.Busted -> {
                    persistImmediate(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.ERROR))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            activeCrimePushLuck = null,
                            actionMessage = result.message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
            }
        }
    }

    fun onDismissCrimePushLuck() {
        val session = _uiState.value.activeCrimePushLuck
        if (session != null && session.stage > 1) {
            onPushLuckStep(PushLuckAction.CASH_OUT)
        } else {
            _uiState.update { it.copy(activeCrimePushLuck = null) }
        }
    }

    fun onStepPrisonBreak(targetRow: Int, targetCol: Int) {
        val character = _uiState.value.character ?: return
        val session = _uiState.value.activePrisonBreak ?: return
        val statsBefore = character.stats

        viewModelScope.launch {
            when (val result = gameEngine.stepPrisonBreak(character, session, targetRow, targetCol)) {
                is com.maisha.game.domain.PrisonBreakStepResult.Continue -> {
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
                    _uiState.update { it.copy(activePrisonBreak = result.session) }
                }
                is com.maisha.game.domain.PrisonBreakStepResult.Escaped -> {
                    persistImmediate(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            activePrisonBreak = null,
                            actionMessage = result.message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.PrisonBreakStepResult.Caught -> {
                    persistImmediate(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.ERROR))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            activePrisonBreak = null,
                            actionMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun onDismissPrisonBreak() {
        _uiState.update { it.copy(activePrisonBreak = null) }
    }

    fun onResolveNegotiation(
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 8,
        rapportBoosted: Boolean = false
    ) {
        val character = _uiState.value.character ?: return
        val challenge = _uiState.value.activeNegotiation ?: return
        val statsBefore = character.stats

        viewModelScope.launch {
            val outcome = gameEngine.evaluateNegotiation(
                character = character,
                challenge = challenge,
                tactic = tactic,
                requestedAskPercent = requestedAskPercent,
                rapportBoosted = rapportBoosted
            )
            var updatedCharacter = outcome.character

            if (challenge.type == NegotiationType.PRENUP) {
                val partnerId = challenge.party.avatarSeed
                if (outcome.success) {
                    val (marriedChar, result) = gameEngine.proposeMarriage(updatedCharacter, partnerId, signPrenup = true)
                    updatedCharacter = marriedChar
                    if (result is ProposalResult.Accepted) {
                        enqueueCelebration(CelebrationType.MARRIAGE)
                    }
                }
            } else if (challenge.type == NegotiationType.CONFRONT_BULLY) {
                val bullyId = challenge.party.avatarSeed
                val updatedPeople = updatedCharacter.education.schoolPeople.map { p ->
                    if (p.id == bullyId) {
                        p.copy(relationshipLevel = (p.relationshipLevel + outcome.relationshipDelta).coerceIn(0, 100))
                    } else p
                }
                updatedCharacter = updatedCharacter.copy(
                    education = updatedCharacter.education.copy(
                        socialActionDoneThisYear = true,
                        schoolPeople = updatedPeople
                    )
                )
            }

            persistImmediate(updatedCharacter)
            processMidLifeAchievements(updatedCharacter)
            appendStatDeltas(buildStatDeltas(statsBefore, updatedCharacter.stats, character.countryCode))
            if (outcome.success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }

            val message = outcome.message
            _uiState.update {
                it.copy(
                    character = updatedCharacter,
                    activeNegotiation = null,
                    careerMessage = if (challenge.type == NegotiationType.SALARY_RAISE || challenge.type == NegotiationType.PROMOTION) message else it.careerMessage,
                    relationshipMessage = if (challenge.type == NegotiationType.PRENUP) message else it.relationshipMessage,
                    actionMessage = if (challenge.type == NegotiationType.CONFRONT_BULLY || challenge.type == NegotiationType.EXPULSION_APPEAL) message else it.actionMessage,
                    netWorth = financeEngine.calculateNetWorth(updatedCharacter)
                )
            }
        }
    }

    fun onDismissNegotiation() {
        _uiState.update { it.copy(activeNegotiation = null) }
    }

    fun onTriggerExamFocusCheck(examTitle: String? = null, subjectSummary: String? = null) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val examName = examTitle
            ?: character.education.pendingExams.firstOrNull()?.title
            ?: com.maisha.game.data.ExamNames.primaryExamName(character.countryCode)
        val subject = subjectSummary
            ?: character.education.pendingExams.firstOrNull()?.let { "Focus on ${it.title} curriculum and exam questions." }
            ?: "Standardized academic curriculum and high-focus exam questions."

        val gpaPreparedness = if (character.education.gpa > 0f) {
            (character.education.gpa / 4.0f * 100f).toInt().coerceIn(0, 100)
        } else {
            character.stats.smarts
        }

        val seed = momentSeed(character, examName)
        val sprintQuestions = gameEngine.pickExamSprintQuestions(
            age = character.age,
            seed = seed.toInt(),
            count = MomentTuning.EXAM_SPRINT_QUESTIONS
        )
        val challenge = ExamFocusChallenge(
            examTitle = examName,
            subjectSummary = subject,
            basePreparedness = gpaPreparedness,
            baseSmarts = character.stats.smarts,
            baseStress = character.education.examStress,
            question = sprintQuestions.firstOrNull(),
            sprintQuestions = sprintQuestions
        )
        _uiState.update {
            it.copy(activeMoment = ActiveMoment.ExamSprint(challenge, seed))
        }
    }

    fun onResolveExamFocus(
        tactic: ExamFocusTactic,
        rapidResponseBonus: Boolean,
        questionCorrect: Boolean? = null
    ) {
        val character = _uiState.value.character ?: return
        val challenge = _uiState.value.activeExamFocusChallenge ?: return
        val statsBefore = character.stats

        viewModelScope.launch {
            val result = gameEngine.evaluateExamFocus(character, tactic, rapidResponseBonus, questionCorrect)
            val gpaDelta = (result.scoreDelta / 100f) * 0.4f
            val updatedEdu = character.education.copy(
                examStress = (character.education.examStress + result.stressDelta).coerceIn(0, 100),
                gpa = (character.education.gpa + gpaDelta).coerceIn(0f, 4f)
            )
            var updated = character.copy(
                education = updatedEdu,
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness + if (result.panicReduced) 4 else -4)
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "[${challenge.examTitle}] ${result.outcomeMessage}"
                )
            )
            if (result.consequenceFlag != null) {
                updated = updated.addConsequenceFlag(result.consequenceFlag)
            }

            persistImmediate(updated)
            processMidLifeAchievements(updated)
            appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, character.countryCode))
            if (result.panicReduced) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }
            _uiState.update {
                it.copy(
                    character = updated,
                    activeExamFocusChallenge = null,
                    careerMessage = result.outcomeMessage,
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
        }
    }

    fun onDismissExamFocus() {
        _uiState.update { it.copy(activeExamFocusChallenge = null) }
    }

    fun onTriggerRoutineDilemma(category: com.maisha.game.data.model.RoutineCategory? = null) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val dilemma = routineDilemmaEngine.findEligibleDilemma(character, category) ?: return
        val prompt = routineDilemmaEngine.interpolatePrompt(dilemma.promptTemplate, character.countryCode)
        _uiState.update {
            it.copy(
                activeRoutineDilemma = dilemma,
                routineDilemmaPrompt = prompt
            )
        }
    }

    fun onResolveRoutineDilemma(choice: com.maisha.game.data.model.DilemmaChoice) {
        val character = _uiState.value.character ?: return
        val dilemma = _uiState.value.activeRoutineDilemma ?: return
        val statsBefore = character.stats
        val netWorthBefore = financeEngine.calculateNetWorth(character)
        val resolution = routineDilemmaEngine.resolveChoice(character, dilemma, choice)

        viewModelScope.launch {
            persistImmediate(resolution.character)
            processMidLifeAchievements(resolution.character)
            val statDeltas = buildStatDeltas(statsBefore, resolution.character.stats) +
                buildNetWorthDelta(
                    before = netWorthBefore,
                    after = financeEngine.calculateNetWorth(resolution.character),
                    countryCode = resolution.character.countryCode
                )
            if (statDeltas.isNotEmpty()) {
                appendStatDeltas(statDeltas)
            }
            if (resolution.success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            }
            val outcomeText = context.getString(
                com.maisha.game.ui.components.RoutineDilemmaStrings.stringResFor(resolution.outcomeMessageResKey)
            )
            val interpolatedOutcome = routineDilemmaEngine.interpolatePrompt(outcomeText, resolution.character.countryCode)
            _uiState.update {
                it.copy(
                    character = resolution.character,
                    activeRoutineDilemma = null,
                    routineDilemmaPrompt = null,
                    lifePulseMessage = interpolatedOutcome,
                    actionMessage = interpolatedOutcome,
                    netWorth = financeEngine.calculateNetWorth(resolution.character)
                )
            }
        }
    }

    fun onDismissRoutineDilemma() {
        _uiState.update { it.copy(activeRoutineDilemma = null, routineDilemmaPrompt = null) }
    }

    fun onCommuteTransit() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        onTriggerRoutineDilemma(com.maisha.game.data.model.RoutineCategory.COMMUTE)
    }

    fun onOpenDoubleLifeSheet() {
        _uiState.update { it.copy(showDoubleLifeSheet = true) }
    }

    fun onDismissDoubleLifeSheet() {
        _uiState.update { it.copy(showDoubleLifeSheet = false) }
    }

    fun onAdoptSecretIdentity(type: SecretIdentityType, codename: String, coverStory: String? = null) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            val updated = gameEngine.adoptSecret(character, type, codename, coverStory)
            persist(updated)
            processMidLifeAchievements(updated)
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            _uiState.update {
                it.copy(
                    character = updated,
                    doubleLifeActionMessage = context.getString(R.string.msg_double_life_initiated, codename)
                )
            }
        }
    }

    fun onPlantDoubleLifeAlibi() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.plantDoubleLifeAlibi(character)) {
                is DoubleLifeActionResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            doubleLifeActionMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is DoubleLifeActionResult.Failed -> {
                    _uiState.update { it.copy(doubleLifeActionMessage = result.reason) }
                }
            }
        }
    }

    fun onScrubDoubleLifeTracks() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.scrubDoubleLifeTracks(character)) {
                is DoubleLifeActionResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            doubleLifeActionMessage = result.message
                        )
                    }
                }
                is DoubleLifeActionResult.Failed -> {
                    _uiState.update { it.copy(doubleLifeActionMessage = result.reason) }
                }
            }
        }
    }

    fun onExploitDoubleLife() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.exploitDoubleLife(character)) {
                is DoubleLifeActionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            doubleLifeActionMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is DoubleLifeActionResult.Failed -> {
                    _uiState.update { it.copy(doubleLifeActionMessage = result.reason) }
                }
            }
        }
    }

    fun onComeCleanDoubleLife() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            val updated = gameEngine.comeCleanDoubleLife(character)
            persist(updated)
            processMidLifeAchievements(updated)
            appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, character.countryCode))
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
            _uiState.update {
                it.copy(
                    character = updated,
                    doubleLifeActionMessage = context.getString(R.string.msg_double_life_come_clean)
                )
            }
        }
    }

    fun onResolveSecretConfrontation(choice: ConfrontationChoice) {
        val character = _uiState.value.character ?: return
        val statsBefore = character.stats
        viewModelScope.launch {
            val resolution = gameEngine.resolveSecretConfrontation(character, choice)
            persistImmediate(resolution.character)
            processMidLifeAchievements(resolution.character)
            appendStatDeltas(buildStatDeltas(statsBefore, resolution.character.stats, character.countryCode))
            if (resolution.success) {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            } else {
                enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.ERROR))
            }
            _uiState.update {
                it.copy(
                    character = resolution.character,
                    activeSecretConfrontation = null,
                    actionMessage = resolution.narrativeOutcome,
                    doubleLifeActionMessage = resolution.narrativeOutcome,
                    eligibleJobs = careerEngine.getEligibleJobs(resolution.character),
                    netWorth = financeEngine.calculateNetWorth(resolution.character)
                )
            }
        }
    }

    fun onDismissSecretConfrontation() {
        onResolveSecretConfrontation(ConfrontationChoice.CONFESS_FALLOUT)
    }

    fun onDismissDoubleLifeMessage() {
        _uiState.update { it.copy(doubleLifeActionMessage = null) }
    }

    fun onResolveFeudAction(feudId: String, action: FeudAction) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.resolveFeudAction(character, feudId, action)) {
                is FeudActionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            familyInteractionMessage = result.message,
                            socialEcosystemMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FeudActionResult.Failed -> {
                    _uiState.update { it.copy(socialEcosystemMessage = result.reason) }
                }
            }
        }
    }

    fun onCallInBenefactorFavor(allianceId: String, favorType: BenefactorFavorType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.callInBenefactorFavor(character, allianceId, favorType)) {
                is BenefactorFavorResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            familyInteractionMessage = result.message,
                            socialEcosystemMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is BenefactorFavorResult.Failed -> {
                    _uiState.update { it.copy(socialEcosystemMessage = result.reason) }
                }
            }
        }
    }

    fun onReconcileRivalry(personId: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.reconcileRivalry(character, personId)) {
                is RivalryResolutionResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            familyInteractionMessage = result.message,
                            socialEcosystemMessage = result.message
                        )
                    }
                }
                is RivalryResolutionResult.Failed -> {
                    _uiState.update { it.copy(socialEcosystemMessage = result.reason) }
                }
            }
        }
    }

    fun onDismissSocialEcosystemMessage() {
        _uiState.update { it.copy(socialEcosystemMessage = null) }
    }

    fun onCaseCrimeTarget(target: com.maisha.game.data.model.CrimeTarget) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        viewModelScope.launch {
            val updated = gameEngine.caseCrimeTarget(character, target)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    actionMessage = context.getString(R.string.msg_crime_cased, target.category),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.LIGHT_TAP))
        }
    }

    fun onLayLowCrime() {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        viewModelScope.launch {
            val updated = gameEngine.layLowCrime(character)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    actionMessage = context.getString(R.string.msg_crime_laid_low),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
        }
    }

    fun onBribeInformantCrime() {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        viewModelScope.launch {
            val updated = gameEngine.bribeInformantCrime(character)
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    actionMessage = context.getString(R.string.msg_crime_bribed_informant),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
            enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.SUCCESS))
        }
    }

    fun onPostBail() {
        val character = _uiState.value.character ?: return
        if (!character.criminalRecord.awaitingTrial) return
        viewModelScope.launch {
            when (val result = gameEngine.postBail(character)) {
                is CrimeEngine.BailResult.Success -> {
                    persist(result.character)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = result.message,
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                CrimeEngine.BailResult.InsufficientFunds -> {
                    _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_business_insufficient)) }
                }
                CrimeEngine.BailResult.Ineligible -> Unit
            }
        }
    }

    fun onGoToTrial(
        lawyerTier: LawyerTier,
        strategy: com.maisha.game.data.model.TrialDefenseStrategy =
            com.maisha.game.data.model.TrialDefenseStrategy.PLEAD_NOT_GUILTY
    ) {
        val character = _uiState.value.character ?: return
        if (!character.criminalRecord.awaitingTrial) return

        viewModelScope.launch {
            when (val result = gameEngine.goToTrial(character, lawyerTier, strategy)) {
                is TrialResult.Acquitted -> {
                    persistImmediate(result.character)
                    enqueueFeedback(
                        FeedbackCue(sound = SoundEffect.GAVEL, haptic = HapticType.SUCCESS)
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_trial_acquitted),
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is TrialResult.Sentenced -> {
                    persistImmediate(result.character)
                    val message = if (result.sentenceYears > 0) {
                        context.resources.getQuantityString(
                            R.plurals.msg_crime_caught,
                            result.sentenceYears,
                            result.sentenceYears
                        )
                    } else {
                        context.getString(R.string.msg_trial_no_prison_time)
                    }
                    if (result.sentenceYears > 0) {
                        enqueueFeedback(
                            FeedbackCue(sound = SoundEffect.CELL_DOOR, haptic = HapticType.WARNING)
                        )
                    } else {
                        enqueueFeedback(
                            FeedbackCue(sound = SoundEffect.GAVEL, haptic = HapticType.LIGHT_TAP)
                        )
                    }
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                TrialResult.Ineligible -> Unit
            }
        }
    }

    fun lawyerFee(tier: LawyerTier): Int {
        val character = _uiState.value.character ?: return 0
        return gameEngine.lawyerFee(character, tier)
    }

    fun canAffordLawyer(tier: LawyerTier): Boolean {
        val character = _uiState.value.character ?: return false
        return gameEngine.canAffordLawyer(character, tier)
    }

    fun onVisitDoctor(conditionId: String, careType: CareType) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats

        viewModelScope.launch {
            when (val result = gameEngine.visitDoctor(character, conditionId, careType)) {
                is DoctorResult.Treated -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.HOSPITAL_BEEP, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_treatment_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is DoctorResult.Failed -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_treatment_failed),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
            }
        }
    }

    fun onActionMessageDismissed() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    fun onSetLifestyleOption(option: com.maisha.game.data.model.LifestyleOption, enabled: Boolean) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return
        val statsBefore = character.stats

        viewModelScope.launch {
            val updated = gameEngine.setLifestyleOption(character, option, enabled)
            persist(updated)
            appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, character.countryCode))
            enqueueFeedback(FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP))
            _uiState.update {
                it.copy(
                    character = updated,
                    actionMessage = context.getString(
                        if (enabled) R.string.msg_lifestyle_enabled else R.string.msg_lifestyle_disabled
                    ),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
        }
    }

    fun onExecuteSideHustle(hustleType: HustleType) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return

        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.executeSideHustle(character, hustleType)) {
                is SideHustleResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    val statDeltas = buildStatDeltas(statsBefore, result.character.stats, character.countryCode)
                    appendStatDeltas(statDeltas)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_side_hustle_success,
                                formatMoney(result.payout, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SideHustleResult.Failed -> {
                    val message = when (result.reason) {
                        SideHustleFailure.ALREADY_DONE_THIS_YEAR ->
                            context.getString(R.string.msg_side_hustle_already_done)
                        SideHustleFailure.PREREQUISITES_NOT_MET ->
                            context.getString(R.string.msg_side_hustle_prerequisites)
                        SideHustleFailure.INELIGIBLE ->
                            context.getString(R.string.msg_side_hustle_prerequisites)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onAdoptPet(species: PetSpecies) {
        val character = _uiState.value.character ?: return
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return

        viewModelScope.launch {
            val defaultName = PetCatalog.findBySpecies(species)?.defaultName ?: "Pet"
            val statsBefore = character.stats
            when (val result = gameEngine.adoptPet(character, species, defaultName)) {
                is AdoptPetResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_adopt_pet_success,
                                defaultName
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                AdoptPetResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_adopt_pet_insufficient))
                    }
                }
                AdoptPetResult.MaxPetsReached -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_adopt_pet_max))
                    }
                }
                AdoptPetResult.Ineligible -> Unit
            }
        }
    }

    fun onCreateSocialAccount() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.createSocialMediaAccount(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_social_account_created),
                            eligibleJobs = careerEngine.getEligibleJobs(result.character)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    val message = when (result.reason) {
                        SocialMediaFailure.ALREADY_HAS_ACCOUNT ->
                            context.getString(R.string.msg_social_already_has_account)
                        else -> context.getString(R.string.msg_social_ineligible)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onPostSocialContent() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val fameBefore = character.socialMedia.fameTier
            when (val result = gameEngine.postSocialMediaContent(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    if (result.followersGained != 0) {
                        val sign = if (result.followersGained > 0) "+" else ""
                        appendStatDeltas(
                            listOf(
                                StatDeltaEvent(
                                    type = StatType.FOLLOWERS,
                                    delta = result.followersGained,
                                    displayText = "$sign${result.followersGained}"
                                )
                            )
                        )
                    }
                    if (result.character.socialMedia.fameTier.ordinal > fameBefore.ordinal) {
                        enqueueCelebration(CelebrationType.FAME_TIER)
                    }
                    val message = if (result.wentViral) {
                        context.getString(R.string.msg_social_post_viral, result.followersGained)
                    } else {
                        context.getString(R.string.msg_social_post_success, result.followersGained)
                    }
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = message,
                            eligibleJobs = careerEngine.getEligibleJobs(result.character)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_social_no_account))
                    }
                }
            }
        }
    }

    fun onMonetizeSocialAccount() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.monetizeSocialMediaAccount(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_social_monetize_success,
                                formatMoney(result.payout, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    val message = when (result.reason) {
                        SocialMediaFailure.BELOW_MONETIZATION_THRESHOLD ->
                            context.getString(R.string.msg_social_monetize_threshold)
                        SocialMediaFailure.ALREADY_MONETIZED_THIS_YEAR ->
                            context.getString(R.string.msg_social_already_monetized)
                        SocialMediaFailure.NO_ACCOUNT ->
                            context.getString(R.string.msg_social_no_account)
                        else -> context.getString(R.string.msg_social_ineligible)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onAcceptBrandSponsorship() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.acceptBrandSponsorship(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_social_sponsored),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    val msg = when (result.reason) {
                        SocialMediaFailure.BELOW_SPONSORSHIP_THRESHOLD -> context.getString(R.string.msg_social_no_sponsorship)
                        SocialMediaFailure.ALREADY_SPONSORED_THIS_YEAR -> context.getString(R.string.msg_campaign_action_done)
                        else -> context.getString(R.string.msg_social_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onCollaborateWithCreator() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.collaborateWithCreator(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_social_collab)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    val msg = when (result.reason) {
                        SocialMediaFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_campaign_action_done)
                        else -> context.getString(R.string.msg_social_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
            }
        }
    }

    fun onTakeDigitalDetox() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.takeDigitalDetox(character)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_social_detox)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_campaign_action_done)) }
                }
            }
        }
    }

    fun onHandleSocialDrama(apologize: Boolean) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.handleSocialDrama(character, apologize)) {
                is SocialMediaResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_social_drama_resolved)
                        )
                    }
                }
                is SocialMediaResult.Failed -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_social_ineligible)) }
                }
            }
        }
    }

    fun onPracticeSkill(skillType: SkillType) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.practiceSkill(character, skillType)) {
                is SkillResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    val deltas = buildStatDeltas(statsBefore, result.character.stats, character.countryCode).toMutableList()
                    if (result.levelGained > 0) {
                        deltas += StatDeltaEvent(
                            type = StatType.SKILL,
                            delta = result.levelGained,
                            displayText = "+${result.levelGained}"
                        )
                    }
                    appendStatDeltas(deltas)
                    enqueueFeedback(
                        FeedbackCue(
                            sound = if (result.levelGained > 0) SoundEffect.LEVEL_UP else SoundEffect.TAP_WARM,
                            haptic = if (result.levelGained > 0) HapticType.SUCCESS else HapticType.LIGHT_TAP
                        )
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_skill_practice_success,
                                result.levelGained
                            ),
                            eligibleJobs = careerEngine.getEligibleJobs(result.character)
                        )
                    }
                }
                is SkillResult.Failed -> {
                    val message = when (result.reason) {
                        SkillFailure.ALREADY_MASTERED ->
                            context.getString(R.string.msg_skill_mastered)
                        SkillFailure.SHOWCASE_ALREADY_DONE ->
                            context.getString(R.string.msg_skill_showcase_done)
                        SkillFailure.NOT_MASTER ->
                            context.getString(R.string.msg_skill_showcase_need_master)
                        else -> context.getString(R.string.msg_skill_ineligible)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onShowcaseSkill(skillType: SkillType) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.showcaseSkill(character, skillType)) {
                is SkillResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    val payout = (-result.cost).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_skill_showcase_success,
                                formatMoney(payout, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SkillResult.Failed -> {
                    val message = when (result.reason) {
                        SkillFailure.SHOWCASE_ALREADY_DONE ->
                            context.getString(R.string.msg_skill_showcase_done)
                        SkillFailure.NOT_MASTER ->
                            context.getString(R.string.msg_skill_showcase_need_master)
                        else -> context.getString(R.string.msg_skill_ineligible)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onAdoptBucketGoal(templateId: String) {
        val character = _uiState.value.character ?: return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.adoptBucketGoal(character, templateId)) {
                is BucketAdoptResult.Success -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_bucket_adopted),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                BucketAdoptResult.Full -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_bucket_full))
                    }
                }
                BucketAdoptResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_bucket_cannot_afford))
                    }
                }
                BucketAdoptResult.AlreadyTracking -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_bucket_already))
                    }
                }
                BucketAdoptResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_bucket_ineligible))
                    }
                }
            }
        }
    }

    fun onTakeMasterclass(skillType: SkillType) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val statsBefore = character.stats
            when (val result = gameEngine.takeMasterclass(character, skillType)) {
                is SkillResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    val deltas = buildStatDeltas(statsBefore, result.character.stats, character.countryCode).toMutableList()
                    if (result.levelGained > 0) {
                        deltas += StatDeltaEvent(
                            type = StatType.SKILL,
                            delta = result.levelGained,
                            displayText = "+${result.levelGained}"
                        )
                    }
                    appendStatDeltas(deltas)
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_skill_masterclass_success,
                                result.levelGained,
                                formatMoney(result.cost, result.character.countryCode)
                            ),
                            eligibleJobs = careerEngine.getEligibleJobs(result.character),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is SkillResult.Failed -> {
                    val message = when (result.reason) {
                        SkillFailure.INSUFFICIENT_FUNDS ->
                            context.getString(R.string.msg_skill_cannot_afford)
                        SkillFailure.ALREADY_MASTERED ->
                            context.getString(R.string.msg_skill_mastered)
                        SkillFailure.SHOWCASE_ALREADY_DONE ->
                            context.getString(R.string.msg_skill_showcase_done)
                        SkillFailure.NOT_MASTER ->
                            context.getString(R.string.msg_skill_showcase_need_master)
                        else -> context.getString(R.string.msg_skill_ineligible)
                    }
                    _uiState.update { it.copy(actionMessage = message) }
                }
            }
        }
    }

    fun onLaunchCampaign(office: com.maisha.game.data.model.PoliticalOffice, investment: Int) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.launchCampaign(character, office, investment)) {
                is com.maisha.game.domain.CampaignResult.Won -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(R.string.msg_campaign_won),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Lost -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(R.string.msg_campaign_lost),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val message = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.INSUFFICIENT_FUNDS ->
                            context.getString(R.string.msg_campaign_cannot_afford)
                        com.maisha.game.domain.CampaignFailure.ALREADY_IN_OFFICE ->
                            context.getString(R.string.msg_campaign_already_in_office)
                        com.maisha.game.domain.CampaignFailure.ALREADY_CAMPAIGNED ->
                            context.getString(R.string.msg_campaign_already_this_year)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = message) }
                }
                else -> Unit
            }
        }
    }

    fun onStartCampaignRun(
        office: com.maisha.game.data.model.PoliticalOffice,
        agenda: com.maisha.game.data.model.CampaignAgenda,
        investment: Int
    ) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.startCampaignRun(character, office, agenda, investment)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_campaign_filed, office.name),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val msg = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.INSUFFICIENT_FUNDS -> context.getString(R.string.msg_campaign_cannot_afford)
                        com.maisha.game.domain.CampaignFailure.ALREADY_IN_OFFICE -> context.getString(R.string.msg_campaign_already_in_office)
                        com.maisha.game.domain.CampaignFailure.ALREADY_CAMPAIGNED -> context.getString(R.string.msg_campaign_already_this_year)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
                else -> Unit
            }
        }
    }

    fun onHoldCampaignRally() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.holdCampaignRally(character)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty()
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val msg = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_campaign_action_done)
                        com.maisha.game.domain.CampaignFailure.NO_ACTIVE_CAMPAIGN -> context.getString(R.string.msg_campaign_no_active)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
                else -> Unit
            }
        }
    }

    fun onFundraiseCampaign() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.fundraiseCampaign(character)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty()
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val msg = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_campaign_action_done)
                        com.maisha.game.domain.CampaignFailure.NO_ACTIVE_CAMPAIGN -> context.getString(R.string.msg_campaign_no_active)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
                else -> Unit
            }
        }
    }

    fun onResolveElection() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.resolveElection(character)) {
                is com.maisha.game.domain.CampaignResult.Won -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_campaign_won),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Lost -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message ?: context.getString(R.string.msg_campaign_lost),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    _uiState.update { it.copy(careerMessage = context.getString(R.string.msg_campaign_no_active)) }
                }
                else -> Unit
            }
        }
    }

    fun onDeliverStateAddress() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.deliverStateAddress(character)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty()
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val msg = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_campaign_action_done)
                        com.maisha.game.domain.CampaignFailure.NOT_IN_OFFICE -> context.getString(R.string.msg_politics_not_in_office)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
                else -> Unit
            }
        }
    }

    fun onEnactSignatureReform(agenda: com.maisha.game.data.model.CampaignAgenda) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.enactSignatureReform(character, agenda)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty()
                        )
                    }
                }
                is com.maisha.game.domain.CampaignResult.Failed -> {
                    val msg = when (result.reason) {
                        com.maisha.game.domain.CampaignFailure.ACTION_ALREADY_DONE -> context.getString(R.string.msg_campaign_action_done)
                        com.maisha.game.domain.CampaignFailure.NOT_IN_OFFICE -> context.getString(R.string.msg_politics_not_in_office)
                        else -> context.getString(R.string.msg_campaign_ineligible)
                    }
                    _uiState.update { it.copy(careerMessage = msg) }
                }
                else -> Unit
            }
        }
    }

    fun onHandlePoliticalScandal(coverUp: Boolean) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.handlePoliticalScandal(character, coverUp)) {
                is com.maisha.game.domain.CampaignResult.InProgress -> {
                    persist(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = result.message.orEmpty()
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    fun onResignPoliticalOffice() {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            val updated = gameEngine.resignFromPoliticalOffice(character, "Resigned voluntarily from public office.")
            persist(updated)
            _uiState.update {
                it.copy(
                    character = updated,
                    careerMessage = context.getString(R.string.msg_politics_resigned)
                )
            }
        }
    }

    fun onPassTaxPolicy(type: com.maisha.game.data.model.TaxPolicyType) {
        val character = _uiState.value.character ?: return
        viewModelScope.launch {
            when (val result = gameEngine.passTaxPolicy(character, type)) {
                is FinanceEngine.TaxPolicyResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            careerMessage = context.getString(R.string.msg_tax_policy_passed),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is FinanceEngine.TaxPolicyResult.AlreadyActive -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_tax_policy_already_active))
                    }
                }
                is FinanceEngine.TaxPolicyResult.Ineligible -> {
                    _uiState.update {
                        it.copy(careerMessage = context.getString(R.string.msg_tax_policy_ineligible))
                    }
                }
            }
        }
    }

    fun onRenewVisa() {
        val character = _uiState.value.character ?: return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.renewVisa(character)) {
                is com.maisha.game.domain.VisaRenewalResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.LIGHT_TAP))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_visa_renewed),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.VisaRenewalResult.CannotAfford -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_visa_cannot_afford))
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_visa_ineligible))
                    }
                }
            }
        }
    }

    fun onApplyForCitizenship() {
        val character = _uiState.value.character ?: return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.applyForCitizenship(character)) {
                is com.maisha.game.domain.CitizenshipApplicationResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_citizenship_granted),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CitizenshipApplicationResult.FailedTest -> {
                    persist(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_citizenship_failed_test),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.CitizenshipApplicationResult.CannotAfford -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_citizenship_cannot_afford))
                    }
                }
                is com.maisha.game.domain.CitizenshipApplicationResult.NotEligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_citizenship_ineligible))
                    }
                }
            }
        }
    }

    fun onRelocateToCountry(targetCountryCode: String) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        if (!gameEngine.canRelocate(character)) {
            _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_relocation_ineligible)) }
            return
        }
        if (!gameEngine.canAffordRelocation(character)) {
            _uiState.update { it.copy(actionMessage = context.getString(R.string.msg_relocation_cannot_afford)) }
            return
        }

        viewModelScope.launch {
            val statsBefore = character.stats
            val destination = com.maisha.game.data.CountryCatalog.getCountry(targetCountryCode)
            val updated = gameEngine.relocateToCountry(character, targetCountryCode)
            persistImmediate(updated)
            appendStatDeltas(buildStatDeltas(statsBefore, updated.stats, updated.countryCode))
            enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
            _uiState.update {
                it.copy(
                    character = updated,
                    actionMessage = context.getString(R.string.msg_relocation_success, destination.displayName),
                    netWorth = financeEngine.calculateNetWorth(updated)
                )
            }
        }
    }

    fun onAchievementDialogDismissed() {
        _uiState.update { state ->
            val remaining = state.pendingAchievementQueue.drop(1)
            val nextDialog = remaining.firstOrNull()
            val canPromptReview = nextDialog == null &&
                state.currentCelebration == null &&
                !state.deferredInterstitialAd &&
                !state.showInterstitialAd &&
                state.character?.alive == true &&
                !state.character.criminalRecord.currentlyIncarcerated &&
                !state.character.criminalRecord.awaitingTrial &&
                !state.recentNegativeEventForReview
            state.copy(
                pendingAchievementQueue = remaining,
                currentAchievementDialog = nextDialog,
                requestInAppReview = state.requestInAppReview || canPromptReview
            )
        }
        maybeReleaseDeferredInterstitial()
    }

    fun onCelebrationDismissed() {
        _uiState.update { state ->
            val remaining = state.pendingCelebrationQueue.drop(1)
            val nextCelebration = remaining.firstOrNull()
            val canPromptReview = nextCelebration == null &&
                state.currentAchievementDialog == null &&
                !state.deferredInterstitialAd &&
                !state.showInterstitialAd &&
                state.character?.alive == true &&
                !state.character.criminalRecord.currentlyIncarcerated &&
                !state.character.criminalRecord.awaitingTrial &&
                !state.recentNegativeEventForReview
            state.copy(
                pendingCelebrationQueue = remaining,
                currentCelebration = nextCelebration,
                requestInAppReview = state.requestInAppReview || canPromptReview
            )
        }
        maybeReleaseDeferredInterstitial()
    }

    private fun hasCelebratoryOverlay(state: LifeUiState): Boolean =
        state.currentCelebration != null ||
            state.pendingCelebrationQueue.isNotEmpty() ||
            state.currentAchievementDialog != null ||
            state.pendingAchievementQueue.isNotEmpty()

    private fun maybeReleaseDeferredInterstitial() {
        val current = _uiState.value
        if (!current.deferredInterstitialAd ||
            hasCelebratoryOverlay(current) ||
            current.currentEvent != null ||
            current.activeSecretConfrontation != null ||
            current.character?.alive != true ||
            current.isAdFree
        ) {
            return
        }
        viewModelScope.launch {
            val allowed = adFrequencyController.canReleaseDeferredInterstitial(
                isDuringEvent = _uiState.value.currentEvent != null ||
                    _uiState.value.activeSecretConfrontation != null,
                isCharacterDead = _uiState.value.character?.alive != true,
                isAdFree = _uiState.value.isAdFree
            ).shouldShow
            _uiState.update { state ->
                if (!state.deferredInterstitialAd) {
                    state
                } else if (allowed && !hasCelebratoryOverlay(state) && state.currentEvent == null && state.character?.alive == true && !state.isAdFree) {
                    state.copy(showInterstitialAd = true, deferredInterstitialAd = false)
                } else {
                    state.copy(deferredInterstitialAd = false)
                }
            }
        }
    }

    fun onStatDeltaFinished(id: Long) {
        _uiState.update { state ->
            state.copy(pendingStatDeltas = state.pendingStatDeltas.filter { it.id != id })
        }
    }

    private suspend fun processMidLifeAchievements(character: Character) {
        val progress = achievementRepository.getProgressSnapshot()
        val newlyUnlocked = achievementEngine.checkAchievements(character, progress)
        if (newlyUnlocked.isEmpty()) return
        achievementRepository.unlockAchievements(newlyUnlocked)
        enqueueAchievementDialogs(newlyUnlocked)
    }

    private fun enqueueAchievementDialogs(achievements: List<Achievement>) {
        _uiState.update { state ->
            val queue = state.pendingAchievementQueue + achievements
            state.copy(
                pendingAchievementQueue = queue,
                currentAchievementDialog = state.currentAchievementDialog ?: queue.firstOrNull()
            )
        }
        enqueueCelebration(CelebrationType.ACHIEVEMENT)
    }

    private fun enqueueCelebration(type: CelebrationType) {
        enqueueFeedback(FeedbackManager.feedbackCueFor(feedbackEventForCelebration(type)))
        _uiState.update { state ->
            val queue = state.pendingCelebrationQueue + type
            state.copy(
                pendingCelebrationQueue = queue,
                currentCelebration = state.currentCelebration ?: queue.firstOrNull()
            )
        }
    }

    private fun appendStatDeltas(deltas: List<StatDeltaEvent>) {
        if (deltas.isEmpty()) return
        _uiState.update { state ->
            val existing = state.pendingStatDeltas
            val merged = (existing + deltas)
                .groupBy { it.type }
                .mapNotNull { (type, events) ->
                    val totalDelta = events.sumOf { it.delta }
                    if (totalDelta != 0) {
                        val lastEvent = events.last()
                        StatDeltaEvent(
                            type = type,
                            delta = totalDelta,
                            id = lastEvent.id,
                            displayText = if (events.size == 1) lastEvent.displayText else null
                        )
                    } else null
                }
            state.copy(pendingStatDeltas = merged)
        }
    }

    private fun buildStatDeltas(before: Stats, after: Stats, countryCode: String? = null): List<StatDeltaEvent> {
        fun delta(type: StatType, b: Int, a: Int): StatDeltaEvent? {
            val change = a - b
            if (change == 0) return null
            val displayText = if (type == StatType.MONEY && countryCode != null) {
                val sign = if (change > 0) "+" else "-"
                "$sign${formatMoney(kotlin.math.abs(change), countryCode)}"
            } else null
            return StatDeltaEvent(type, change, displayText = displayText)
        }
        return listOfNotNull(
            delta(StatType.HEALTH, before.health, after.health),
            delta(StatType.HAPPINESS, before.happiness, after.happiness),
            delta(StatType.SMARTS, before.smarts, after.smarts),
            delta(StatType.LOOKS, before.looks, after.looks),
            delta(StatType.MONEY, before.money, after.money)
        )
    }

    private fun buildNetWorthDelta(before: Int, after: Int, countryCode: String): List<StatDeltaEvent> {
        val change = after - before
        if (change == 0) return emptyList()
        val sign = if (change > 0) "+" else "-"
        return listOf(
            StatDeltaEvent(
                type = StatType.NET_WORTH,
                delta = change,
                displayText = "$sign${formatMoney(kotlin.math.abs(change), countryCode)}"
            )
        )
    }

    private fun enqueueFeedback(vararg cues: FeedbackCue) {
        if (cues.isEmpty()) return
        _uiState.update { it.copy(pendingFeedbackCues = it.pendingFeedbackCues + cues) }
    }

    private fun enqueueAgeUpOutcomeFeedback(
        beforeMoney: Int,
        hadJob: Boolean,
        character: Character,
        result: AgeUpResult
    ) {
        val cues = mutableListOf<FeedbackCue>()
        if (!character.alive) {
            cues += FeedbackCue(sound = SoundEffect.DEATH)
        } else {
            eventOutcomeSound(result)?.let { cues += FeedbackCue(sound = it) }
            if (shouldPlayMoneyGain(beforeMoney, hadJob, character, result)) {
                cues += FeedbackCue(sound = SoundEffect.MONEY_GAIN)
            }
        }
        enqueueFeedback(*cues.toTypedArray())
    }

    private fun eventsFromResult(result: AgeUpResult): List<LifeEvent> = when (result) {
        is AgeUpResult.SingleEvent -> listOf(result.event)
        is AgeUpResult.MultipleEvents -> result.events
        AgeUpResult.NoEvent -> emptyList()
    }

    private fun eventOutcomeSound(result: AgeUpResult): SoundEffect? {
        val netEffect = eventsFromResult(result)
            .flatMap { event -> event.choices }
            .flatMap { choice -> choice.statEffects.values }
            .sum()
        return when {
            netEffect > 0 -> SoundEffect.EVENT_POSITIVE
            netEffect < 0 -> SoundEffect.EVENT_NEGATIVE
            else -> null
        }
    }

    private fun shouldPlayMoneyGain(
        beforeMoney: Int,
        hadJob: Boolean,
        character: Character,
        result: AgeUpResult
    ): Boolean {
        val promotionEvent = eventsFromResult(result)
            .any { event -> event.id == CareerEngine.PROMOTION_EVENT_ID }
        if (promotionEvent) return true
        return hadJob && character.stats.money > beforeMoney
    }

    private suspend fun applyAgeUpResult(
        character: Character,
        result: AgeUpResult,
        persistAge: Boolean
    ) {
        if (persistAge) {
            // Consume one-time event ids when an age-up offers them, before persisting the
            // advanced character — prevents process-death from re-eligible duplicate events
            // (and duplicate stat effects on a later age-up) after age was already saved.
            val consumedOneTimeIds = eventsFromResult(result)
                .filter { EventRepository.ONE_TIME_TAG in it.tags }
                .map { it.id }
            if (consumedOneTimeIds.isNotEmpty()) {
                triggeredEventIds = triggeredEventIds + consumedOneTimeIds
            }
            persistImmediate(character, captureBackupFromPreviousAge = true)
        }
        val isDead = !character.alive
        if (isDead && slotId == DAILY_SLOT_ID) {
            dailyLifeRepository.recordDailyCompletion(
                character = character,
                netWorth = financeEngine.calculateNetWorth(character)
            )
        }
        _uiState.update {
            it.copy(
                character = character,
                triggeredEventIds = triggeredEventIds,
                eligibleJobs = careerEngine.getEligibleJobs(character),
                netWorth = financeEngine.calculateNetWorth(character),
                navigateToLifeSummary = isDead,
                currentEvent = if (isDead) null else it.currentEvent,
                pendingEvents = if (isDead) emptyList() else it.pendingEvents,
                hasRerolledCurrentEvent = false,
                outcomeRerollMessage = null
            )
        }
        if (isDead) return
        when (result) {
            is AgeUpResult.NoEvent -> Unit
            is AgeUpResult.SingleEvent -> {
                _uiState.update {
                    it.copy(pendingEvents = emptyList(), currentEvent = result.event)
                }
            }
            is AgeUpResult.MultipleEvents -> {
                _uiState.update {
                    it.copy(
                        pendingEvents = result.events.drop(1),
                        currentEvent = result.events.firstOrNull()
                    )
                }
            }
        }
    }

    private suspend fun persist(character: Character) {
        if (slotId == DAILY_SLOT_ID) {
            dailyLifeRepository.saveDailyProgress(character, triggeredEventIds)
        } else {
            autosaveCoordinator.scheduleActionSave(slotId, character, triggeredEventIds)
        }
        afterStateMutated(character)
    }

    private suspend fun persistImmediate(
        character: Character,
        captureBackupFromPreviousAge: Boolean = false
    ) {
        if (slotId == DAILY_SLOT_ID) {
            dailyLifeRepository.saveDailyProgress(character, triggeredEventIds)
        } else {
            autosaveCoordinator.saveImmediately(
                slotId = slotId,
                character = character,
                triggeredEventIds = triggeredEventIds,
                captureBackupFromPreviousAge = captureBackupFromPreviousAge
            )
        }
        afterStateMutated(character)
    }

    private suspend fun afterStateMutated(character: Character) {
        _uiState.update { it.copy(projectedCashFlow = gameEngine.previewAnnualCashFlow(character)) }
        if (!suppressQuestRefresh) {
            refreshYearQuestProgress(character)
        }
        checkWeeklyChallengeRibbons(character)
        val deathCause = if (!character.alive) gameEngine.parseDeathCause(character) else null
        collectionsRepository.recordFromCharacter(
            character = character,
            netWorth = financeEngine.calculateNetWorth(character),
            deathCause = deathCause
        )
    }

    override fun onCleared() {
        if (slotId != DAILY_SLOT_ID) {
            autosaveCoordinator.flushPendingAsync(slotId)
        }
        super.onCleared()
    }

    private suspend fun checkWeeklyChallengeRibbons(character: Character) {
        if (!character.alive) return
        val challenge = weeklyChallengeEngine.currentChallenge()
        if (!weeklyChallengeEngine.isComplete(character, challenge)) return
        val earned = settingsRepository.getEarnedRibbonsSnapshot()
        if (challenge.ribbonKey in earned) return
        settingsRepository.awardRibbon(challenge.ribbonKey)
        val ribbonLabel = context.getString(
            when (challenge.ribbonKey) {
                "ribbon_healer" -> R.string.ribbon_healer
                "ribbon_counsel" -> R.string.ribbon_counsel
                "ribbon_guardian" -> R.string.ribbon_guardian
                "ribbon_architect" -> R.string.ribbon_architect
                "ribbon_redemption" -> R.string.ribbon_redemption
                "ribbon_valedictorian" -> R.string.ribbon_valedictorian
                "ribbon_hustler" -> R.string.ribbon_hustler
                else -> R.string.ribbon_investor
            }
        )
        _uiState.update {
            it.copy(
                lifePulseMessage = context.getString(
                    R.string.msg_weekly_challenge_complete,
                    ribbonLabel
                )
            )
        }
    }

    /** Mid-year quest progress vs [yearStartSnapshot]; may set [LifeUiState.lifePulseMessage]. */
    fun refreshYearQuestProgress(character: Character? = _uiState.value.character) {
        val current = character ?: return
        val quests = current.activeYearQuests.ifEmpty { _uiState.value.yearQuests }
        if (quests.isEmpty()) {
            _uiState.update {
                it.copy(yearQuests = emptyList(), yearQuestProgress = emptyList())
            }
            return
        }
        val snapshot = yearStartSnapshot ?: current.also { yearStartSnapshot = it }
        val previousDone = _uiState.value.yearQuestProgress
            .filter { it.completed }
            .map { it.quest.kind }
            .toSet()
        val progress = yearQuestEngine.evaluate(quests, snapshot, current)
        val newlyDone = progress.filter { it.completed && it.quest.kind !in previousDone }
        _uiState.update { state ->
            val challenge = weeklyChallengeEngine.currentChallenge()
            val isClaimed = challenge.id in claimedChallengesSnapshot
            val challengeProgress = weeklyChallengeEngine.evaluateProgress(
                character = current,
                challenge = challenge,
                isClaimed = isClaimed
            )
            state.copy(
                yearQuests = quests,
                yearQuestProgress = progress,
                weeklyChallenge = challenge,
                weeklyChallengeCompleted = challengeProgress.isAllCompleted,
                weeklyChallengeProgress = challengeProgress,
                weeklyChallengeClaimed = isClaimed,
                lifePulseMessage = when {
                    newlyDone.isEmpty() || state.isAgingUp -> state.lifePulseMessage
                    else -> context.getString(
                        R.string.msg_year_quest_midyear_complete,
                        newlyDone.size
                    )
                }
            )
        }
    }

    fun onOpenWeeklyChallenge() {
        val character = _uiState.value.character ?: return
        val challenge = weeklyChallengeEngine.currentChallenge()
        val isClaimed = challenge.id in claimedChallengesSnapshot
        val progress = weeklyChallengeEngine.evaluateProgress(
            character = character,
            challenge = challenge,
            isClaimed = isClaimed
        )
        _uiState.update {
            it.copy(
                weeklyChallenge = challenge,
                weeklyChallengeProgress = progress,
                weeklyChallengeClaimed = isClaimed,
                weeklyChallengeCompleted = progress.isAllCompleted,
                showWeeklyChallengeSheet = true
            )
        }
    }

    fun onDismissWeeklyChallenge() {
        _uiState.update { it.copy(showWeeklyChallengeSheet = false) }
    }

    fun onWeeklyChallengeClaimSuccessDismissed() {
        _uiState.update { it.copy(weeklyChallengeClaimSuccessMessage = null) }
    }

    fun onClaimWeeklyChallenge() {
        val character = _uiState.value.character ?: return
        val challenge = _uiState.value.weeklyChallenge ?: weeklyChallengeEngine.currentChallenge()
        val isClaimed = challenge.id in claimedChallengesSnapshot
        when (val result = weeklyChallengeEngine.claimReward(character, challenge, isClaimed)) {
            is ClaimWeeklyChallengeResult.Success -> {
                viewModelScope.launch {
                    settingsRepository.recordChallengeClaimed(challenge.id)
                    settingsRepository.awardRibbon(result.ribbonKey)
                    persist(result.character)
                    val updatedProgress = weeklyChallengeEngine.evaluateProgress(
                        character = result.character,
                        challenge = challenge,
                        isClaimed = true
                    )
                    val rewardMsg = context.getString(
                        R.string.msg_weekly_challenge_claimed,
                        formatMoney(result.scaledCashAwarded, result.character.countryCode)
                    )
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            weeklyChallengeProgress = updatedProgress,
                            weeklyChallengeClaimed = true,
                            weeklyChallengeCompleted = true,
                            weeklyChallengeClaimSuccessMessage = rewardMsg,
                            pendingCelebrationQueue = it.pendingCelebrationQueue + CelebrationType.ACHIEVEMENT,
                            pendingFeedbackCues = it.pendingFeedbackCues +
                                FeedbackManager.feedbackCueFor(feedbackEventForCelebration(CelebrationType.ACHIEVEMENT))
                        )
                    }
                }
            }
            ClaimWeeklyChallengeResult.AlreadyClaimed,
            ClaimWeeklyChallengeResult.Ineligible -> Unit
        }
    }

    fun onLifePulseMessageDismissed() {
        _uiState.update { it.copy(lifePulseMessage = null) }
    }

    fun onYearRecapDismissed() {
        _uiState.update { it.copy(yearRecapLines = emptyList(), yearRecapFacts = emptyList()) }
    }

    private fun formatYearRecapLines(
        facts: List<YearRecapBuilder.Fact>,
        countryCode: String
    ): List<String> = facts.map { fact ->
        when (fact.type) {
            YearRecapBuilder.FactType.CASH_UP -> context.getString(
                R.string.year_recap_cash_up,
                formatMoney(fact.value, countryCode)
            )
            YearRecapBuilder.FactType.CASH_DOWN -> context.getString(
                R.string.year_recap_cash_down,
                formatMoney(fact.value, countryCode)
            )
            YearRecapBuilder.FactType.SAVINGS_INTEREST -> context.getString(
                R.string.year_recap_savings_interest,
                formatMoney(fact.value, countryCode)
            )
            YearRecapBuilder.FactType.PORTFOLIO_UP -> context.getString(
                R.string.year_recap_portfolio_up,
                formatMoney(fact.value, countryCode)
            )
            YearRecapBuilder.FactType.PORTFOLIO_DOWN -> context.getString(
                R.string.year_recap_portfolio_down,
                formatMoney(fact.value, countryCode)
            )
            YearRecapBuilder.FactType.VISA_TICK -> context.resources.getQuantityString(
                R.plurals.year_recap_visa_tick,
                fact.value,
                fact.value
            )
            YearRecapBuilder.FactType.CULTURE_SHOCK ->
                context.getString(R.string.year_recap_culture_shock)
            YearRecapBuilder.FactType.ILLNESS ->
                context.getString(R.string.year_recap_illness)
            YearRecapBuilder.FactType.PROMOTION ->
                context.getString(R.string.year_recap_promotion)
            YearRecapBuilder.FactType.QUEST_STREAK -> context.resources.getQuantityString(
                R.plurals.year_recap_quest_streak,
                fact.value,
                fact.value
            )
            YearRecapBuilder.FactType.QUESTS_DONE -> context.resources.getQuantityString(
                R.plurals.year_recap_quests_done,
                fact.value,
                fact.value
            )
        }
    }

    private fun crimeTypeLabel(crimeType: CrimeType): String = when (crimeType) {
        CrimeType.PICKPOCKET -> context.getString(R.string.crime_type_pickpocket)
        CrimeType.SHOPLIFT -> context.getString(R.string.crime_type_shoplift)
        CrimeType.FRAUD -> context.getString(R.string.crime_type_fraud)
    }

    fun donationTiers(): List<Int> {
        val character = _uiState.value.character ?: return emptyList()
        return gameEngine.donationTiers(character.countryCode)
    }

    fun onVolunteer() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.volunteer(character)) {
                is GameEngine.VolunteerResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(R.string.msg_volunteer_success),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is GameEngine.VolunteerResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_philanthropy_ineligible))
                    }
                }
            }
        }
    }

    fun onPerformLeisure(activity: LeisureActivity) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.performLeisure(character, activity)) {
                is LeisureResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.LIGHT_TAP))
                    val actionMessage = when (result.activity) {
                        LeisureActivity.LIBRARY_VISIT ->
                            context.getString(
                                R.string.msg_leisure_library,
                                (result.flavor ?: "").replace("%", "%%")
                            )
                        LeisureActivity.MEDITATION ->
                            context.getString(
                                R.string.msg_leisure_meditation,
                                (result.flavor ?: "").replace("%", "%%")
                            )
                        LeisureActivity.VISIT_MUSEUM ->
                            context.getString(
                                R.string.msg_leisure_museum,
                                (result.flavor ?: "").replace("%", "%%")
                            )
                        else -> context.getString(leisureMessageRes(result.activity))
                    }
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = actionMessage,
                            netWorth = financeEngine.calculateNetWorth(result.character),
                            headerExpression = ExpressionResolver.resolveExpression(result.character, null)
                        )
                    }
                    if (_uiState.value.activeRoutineDilemma == null && com.maisha.game.domain.GameRandom.forCharacter(result.character).nextFloat() <= 0.35f) {
                        onTriggerRoutineDilemma(com.maisha.game.data.model.RoutineCategory.WEEKEND_SPLURGE)
                    }
                }
                LeisureResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_leisure_cannot_afford))
                    }
                }
                LeisureResult.Ineligible -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_leisure_ineligible))
                    }
                }
            }
        }
    }

    fun onDonateToCharity(amount: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        val statsBefore = character.stats
        viewModelScope.launch {
            when (val result = gameEngine.donateToCharity(character, amount)) {
                is GameEngine.DonationResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    appendStatDeltas(buildStatDeltas(statsBefore, result.character.stats, character.countryCode))
                    enqueueFeedback(FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.SUCCESS))
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            actionMessage = context.getString(
                                R.string.msg_donate_success,
                                formatMoney(amount, result.character.countryCode)
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is GameEngine.DonationResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_donate_cannot_afford))
                    }
                }
                is GameEngine.DonationResult.InvalidAmount -> {
                    _uiState.update {
                        it.copy(actionMessage = context.getString(R.string.msg_donate_cannot_afford))
                    }
                }
            }
        }
    }

    fun onTakeDrivingTest() {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        when (gameEngine.drivingTestEligibility(character)) {
            is com.maisha.game.domain.DrivingTestResult.InsufficientFunds -> {
                _uiState.update {
                    it.copy(actionMessage = context.getString(R.string.msg_driving_test_cannot_afford))
                }
            }
            is com.maisha.game.domain.DrivingTestResult.TooYoung -> {
                _uiState.update {
                    it.copy(actionMessage = context.getString(R.string.msg_driving_test_too_young))
                }
            }
            is com.maisha.game.domain.DrivingTestResult.AlreadyLicensed -> {
                _uiState.update {
                    it.copy(actionMessage = context.getString(R.string.msg_driving_test_already_licensed))
                }
            }
            null -> {
                _uiState.update {
                    it.copy(activeMoment = ActiveMoment.DrivingTest(momentSeed(character, "driving")))
                }
            }
            else -> Unit
        }
    }

    fun onThrowParty(budget: Int) {
        val character = _uiState.value.character ?: return
        if (!character.alive) return
        viewModelScope.launch {
            when (val result = gameEngine.throwParty(character, budget)) {
                is com.maisha.game.domain.PartyResult.Success -> {
                    persist(result.character)
                    processMidLifeAchievements(result.character)
                    _uiState.update {
                        it.copy(
                            character = result.character,
                            familyInteractionMessage = context.getString(
                                R.string.msg_party_success,
                                result.boost
                            ),
                            netWorth = financeEngine.calculateNetWorth(result.character)
                        )
                    }
                }
                is com.maisha.game.domain.PartyResult.InsufficientFunds -> {
                    _uiState.update {
                        it.copy(
                            familyInteractionMessage = context.getString(R.string.msg_party_cannot_afford)
                        )
                    }
                }
                is com.maisha.game.domain.PartyResult.NoGuests -> {
                    _uiState.update {
                        it.copy(
                            familyInteractionMessage = context.getString(R.string.msg_party_no_guests)
                        )
                    }
                }
                is com.maisha.game.domain.PartyResult.InvalidBudget -> {
                    _uiState.update {
                        it.copy(
                            familyInteractionMessage = context.getString(R.string.msg_party_no_guests)
                        )
                    }
                }
            }
        }
    }

    private fun flashExpression(character: Character, flash: Expression) {
        _uiState.update { it.copy(headerExpression = flash) }
        viewModelScope.launch {
            delay(EXPRESSION_FLASH_MS)
            _uiState.update { state ->
                val current = state.character ?: character
                state.copy(
                    headerExpression = ExpressionResolver.resolveExpression(current, null)
                )
            }
        }
    }

    private fun formatDecayNotice(notice: RelationshipDecayNotice): String =
        context.getString(
            R.string.msg_relationship_decay,
            notice.personName,
            tierLabel(notice.newTier)
        )

    private fun tierLabel(tier: RelationshipTier): String = when (tier) {
        RelationshipTier.ESTRANGED -> context.getString(R.string.tier_estranged)
        RelationshipTier.DISTANT -> context.getString(R.string.tier_distant)
        RelationshipTier.COOL -> context.getString(R.string.tier_cool)
        RelationshipTier.FRIENDLY -> context.getString(R.string.tier_friendly)
        RelationshipTier.CLOSE -> context.getString(R.string.tier_close)
        RelationshipTier.INSEPARABLE -> context.getString(R.string.tier_inseparable)
    }

    private fun outcomeFromAgeUpResult(result: AgeUpResult): EventOutcome {
        val events = eventsFromResult(result)
        if (events.isEmpty()) return EventOutcome.Neutral
        val happinessDeltas = events.flatMap { event -> event.choices }
            .mapNotNull { choice -> choice.statEffects["happiness"] }
        val maxDelta = happinessDeltas.maxOrNull() ?: 0
        val minDelta = happinessDeltas.minOrNull() ?: 0
        return when {
            maxDelta >= 5 -> EventOutcome.Positive(if (maxDelta >= 8) 2 else 1)
            minDelta <= -5 -> EventOutcome.Negative(severity = if (minDelta <= -8) 2 else 1)
            else -> EventOutcome.Neutral
        }
    }

    companion object {
        private const val EXPRESSION_FLASH_MS = 1_500L
        private const val WILL_REVIEW_MIN_AGE = 60
        private const val WILL_REVIEW_NET_WORTH_KENYA = 500_000
    }
}

private fun LifeUiState.withDynasty(character: Character, netWorth: Int): LifeUiState {
    val breakdown = DynastyScore.calculate(character, netWorth)
    return copy(
        dynastyScore = breakdown.total,
        dynastyTitleKey = breakdown.titleKey
    )
}
