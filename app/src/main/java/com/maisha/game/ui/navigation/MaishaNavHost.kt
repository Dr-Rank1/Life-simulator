// app/src/main/java/com/maisha/game/ui/navigation/MaishaNavHost.kt (modified — NavAnimations transitions)
package com.maisha.game.ui.navigation

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.maisha.game.BuildConfig
import com.maisha.game.ads.AdManager
import com.maisha.game.ui.avatar.AvatarPickerScreen
import com.maisha.game.ui.components.Career2Actions
import com.maisha.game.ui.components.LifeWardrobeActions
import com.maisha.game.ui.components.LocalCareer2Actions
import com.maisha.game.ui.components.LocalLifeWardrobeActions
import com.maisha.game.ui.kit.KitGalleryScreen
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationViewModel
import com.maisha.game.ui.charactercreation.StatsCustomizationScreen
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeViewModel
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerViewModel
import com.maisha.game.ui.achievements.AchievementsScreen
import com.maisha.game.ui.achievements.AchievementsViewModel
import com.maisha.game.ui.collections.CollectionsScreen
import com.maisha.game.ui.collections.CollectionsViewModel
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsViewModel
import com.maisha.game.ui.onboarding.OnboardingScreen
import com.maisha.game.ui.onboarding.OnboardingViewModel
import com.maisha.game.ui.notifications.NotificationPermissionEffect
import com.maisha.game.ui.legacy.AncestryScreen
import com.maisha.game.ui.summary.CharacterStatsScreen
import com.maisha.game.ui.summary.LifeSummaryScreen
import com.maisha.game.ui.summary.LifeSummaryViewModel
import com.maisha.game.ui.theme.LocalReducedMotion

object Routes {
    const val ONBOARDING = "onboarding"
    const val SLOT_PICKER = "slot_picker"
    const val CHARACTER_CREATION = "character_creation/{slotId}"
    const val AVATAR_PICKER = "avatar_picker/{slotId}"
    const val STATS_PICKER = "stats_picker/{slotId}"
    const val LIFE = "life/{slotId}"
    const val LIFE_SUMMARY = "life_summary/{slotId}"
    const val CHARACTER_STATS = "character_stats/{slotId}"
    const val ANCESTRY = "ancestry/{slotId}"
    const val ACHIEVEMENTS = "achievements"
    const val COLLECTIONS = "collections"
    const val SETTINGS = "settings"
    const val KIT_GALLERY = "kit_gallery"

    fun characterCreation(slotId: Int) = "character_creation/$slotId"
    fun avatarPicker(slotId: Int) = "avatar_picker/$slotId"
    fun statsPicker(slotId: Int) = "stats_picker/$slotId"
    fun life(slotId: Int) = "life/$slotId"
    fun lifeSummary(slotId: Int) = "life_summary/$slotId"
    fun characterStats(slotId: Int) = "character_stats/$slotId"
    fun ancestry(slotId: Int) = "ancestry/$slotId"
}

private val slotIdArgument = navArgument("slotId") { type = NavType.IntType }

@Composable
fun MaishaNavHost(
    navController: NavHostController,
    startDestination: String,
    adManager: AdManager,
    playReviewManager: com.maisha.game.feedback.PlayReviewManager? = null,
    deepLinkSlotId: Int? = null
) {
    val activity = LocalContext.current as? Activity
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(deepLinkSlotId) {
        deepLinkSlotId?.let { slotId ->
            navController.navigate(Routes.life(slotId)) {
                popUpTo(Routes.SLOT_PICKER) { inclusive = false }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { NavAnimations.enterForward(reducedMotion) },
        exitTransition = { NavAnimations.exitForward(reducedMotion) },
        popEnterTransition = { NavAnimations.predictivePopEnter(reducedMotion) },
        popExitTransition = { NavAnimations.predictivePopExit(reducedMotion) }
    ) {
        composable(
            route = Routes.ONBOARDING,
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) }
        ) {
            val viewModel: OnboardingViewModel = hiltViewModel()
            val onboardingState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(onboardingState.navigateToCharacterCreation) {
                if (onboardingState.navigateToCharacterCreation) {
                    navController.navigate(Routes.characterCreation(0)) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                    viewModel.onNavigationHandled()
                }
            }

            OnboardingScreen(
                uiState = onboardingState,
                onCountrySelected = viewModel::onCountrySelected,
                onSampleChoiceSelected = viewModel::onSampleChoiceSelected,
                onDynastyIndexSelected = viewModel::onDynastyIndexSelected,
                onNext = viewModel::onNextStep,
                onBack = viewModel::onBackStep,
                onSkip = viewModel::onSkip
            )
        }

        composable(
            route = Routes.SLOT_PICKER,
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val viewModel: SlotPickerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(activity) {
                activity?.let { viewModel.checkCloudSyncOnLaunch(it) }
            }

            LaunchedEffect(uiState.navigateToLife) {
                uiState.navigateToLife?.let { slotId ->
                    navController.navigate(Routes.life(slotId))
                    viewModel.onNavigationHandled()
                }
            }

            LaunchedEffect(uiState.navigateToCreation) {
                uiState.navigateToCreation?.let { slotId ->
                    navController.navigate(Routes.characterCreation(slotId))
                    viewModel.onNavigationHandled()
                }
            }

            LaunchedEffect(uiState.navigateToSummary) {
                uiState.navigateToSummary?.let { slotId ->
                    navController.navigate(Routes.lifeSummary(slotId))
                    viewModel.onNavigationHandled()
                }
            }

            SlotPickerScreen(
                uiState = uiState,
                onContinue = viewModel::onContinue,
                onViewSummary = viewModel::onViewSummary,
                onStartNewLife = viewModel::onStartNewLife,
                onConfirmOverwrite = viewModel::onConfirmOverwrite,
                onDismissOverwrite = viewModel::onDismissOverwrite,
                onClearCorruptedSlot = viewModel::onClearCorruptedSlot,
                onConfirmClearCorrupted = viewModel::onConfirmClearCorrupted,
                onDismissClearCorrupted = viewModel::onDismissClearCorrupted,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onRestoreBackup = viewModel::onRestoreBackup,
                onSyncCloud = { activity?.let { viewModel.onSyncCloud(it) } },
                onKeepDeviceSaveConflict = { viewModel.onResolveCloudConflictKeepDevice(activity) },
                onUseCloudSaveConflict = viewModel::onResolveCloudConflictUseCloud,
                onDismissCloudConflict = viewModel::onDismissCloudConflict,
                onStatusMessageDismissed = viewModel::onStatusMessageDismissed,
                onDeleteSlot = viewModel::onDeleteSlotRequested,
                onConfirmDeleteSlot = viewModel::onConfirmDeleteSlot,
                onDismissDeleteSlot = viewModel::onDismissDeleteSlot,
                suggestedExportFileName = viewModel::suggestedExportFileName,
                onExportSlotToUri = viewModel::onExportSlotToUri,
                legacyPerksSnapshot = uiState.legacyPerksSnapshot,
                onUnlockFamilyPerk = viewModel::onUnlockFamilyPerk,
                onToggleFamilyPerk = viewModel::onToggleFamilyPerk,
                onPlayDailyLife = viewModel::onPlayDailyLife,
                onOpenCollections = { navController.navigate(Routes.COLLECTIONS) }
            )
        }

        composable(
            route = Routes.CHARACTER_CREATION,
            arguments = listOf(slotIdArgument)
        ) {
            val viewModel: CharacterCreationViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val slotId = it.arguments?.getInt("slotId") ?: 0

            LaunchedEffect(uiState.navigateToAvatarPicker) {
                if (uiState.navigateToAvatarPicker) {
                    navController.navigate(Routes.avatarPicker(slotId))
                    viewModel.onAvatarPickerNavigationHandled()
                }
            }

            LaunchedEffect(uiState.navigateToLife) {
                if (uiState.navigateToLife) {
                    navController.navigate(Routes.life(slotId)) {
                        popUpTo(Routes.characterCreation(slotId)) { inclusive = true }
                    }
                    viewModel.onNavigationHandled()
                }
            }

            val canGoBack = navController.previousBackStackEntry != null
            CharacterCreationScreen(
                uiState = uiState,
                filteredCountries = viewModel.filteredCountries(),
                onNameChange = viewModel::onNameChange,
                onGenderSelected = viewModel::onGenderSelected,
                onCountrySelected = viewModel::onCountrySelected,
                onCountrySearchChange = viewModel::onCountrySearchChange,
                onRandomName = viewModel::onRandomName,
                onCycleAvatar = viewModel::onCycleAvatar,
                onRandomizeLife = viewModel::onRandomizeLife,
                onRerollTraits = viewModel::onRerollTraits,
                onEraPresetSelected = viewModel::onEraPresetSelected,
                onArchetypeSelected = viewModel::onArchetypeSelected,
                onScenarioSelected = viewModel::onScenarioSelected,
                onCircumstanceSelected = viewModel::onCircumstanceSelected,
                onCircumstanceRandomSelected = viewModel::onCircumstanceRandomSelected,
                onStatsChange = viewModel::onStatsChange,
                legacyPerksSnapshot = uiState.legacyPerksSnapshot,
                onUnlockFamilyPerk = viewModel::onUnlockFamilyPerk,
                onToggleFamilyPerk = viewModel::onToggleFamilyPerk,
                onStartLife = viewModel::onStartLife,
                onContinueToAvatar = viewModel::onContinueToAvatarPicker,
                onBack = if (canGoBack) ({ navController.popBackStack() }) else null
            )
        }

        composable(
            route = Routes.AVATAR_PICKER,
            arguments = listOf(slotIdArgument)
        ) {
            val slotId = it.arguments?.getInt("slotId") ?: 0
            val parentEntry = remember(it) {
                navController.getBackStackEntry(Routes.characterCreation(slotId))
            }
            val viewModel: CharacterCreationViewModel = hiltViewModel(parentEntry)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.navigateToStatsPicker) {
                if (uiState.navigateToStatsPicker) {
                    navController.navigate(Routes.statsPicker(slotId))
                    viewModel.onStatsPickerNavigationHandled()
                }
            }

            AvatarPickerScreen(
                avatarConfig = uiState.avatarConfig,
                gender = uiState.selectedGender,
                isSaving = uiState.isSaving,
                onAvatarChange = viewModel::onAvatarChange,
                onContinueToStats = viewModel::onContinueToStatsPicker
            )
        }

        composable(
            route = Routes.STATS_PICKER,
            arguments = listOf(slotIdArgument)
        ) {
            val slotId = it.arguments?.getInt("slotId") ?: 0
            val parentEntry = remember(it) {
                navController.getBackStackEntry(Routes.characterCreation(slotId))
            }
            val viewModel: CharacterCreationViewModel = hiltViewModel(parentEntry)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.navigateToLife) {
                if (uiState.navigateToLife) {
                    navController.navigate(Routes.life(slotId)) {
                        popUpTo(Routes.characterCreation(slotId)) { inclusive = true }
                    }
                    viewModel.onNavigationHandled()
                }
            }

            StatsCustomizationScreen(
                uiState = uiState,
                onStatsChange = viewModel::onStatsChange,
                onStartLife = viewModel::onStartLife
            )
        }

        composable(
            route = Routes.LIFE,
            arguments = listOf(slotIdArgument),
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val slotId = it.arguments?.getInt("slotId") ?: 0
            val viewModel: LifeViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.navigateToLifeSummary) {
                if (uiState.navigateToLifeSummary) {
                    navController.navigate(Routes.lifeSummary(slotId)) {
                        popUpTo(Routes.life(slotId)) { inclusive = true }
                    }
                    viewModel.onLifeSummaryNavigationHandled()
                }
            }

            LaunchedEffect(uiState.navigateToSlotPicker) {
                if (uiState.navigateToSlotPicker) {
                    navController.navigate(Routes.SLOT_PICKER) {
                        popUpTo(Routes.life(slotId)) { inclusive = true }
                    }
                    viewModel.onSlotPickerNavigationHandled()
                }
            }

            LaunchedEffect(Unit) {
                adManager.preloadRewarded()
            }

            LaunchedEffect(uiState.showInterstitialAd, activity) {
                if (uiState.showInterstitialAd && activity != null) {
                    adManager.showInterstitialIfReady(activity) {
                        viewModel.onInterstitialAdHandled()
                    }
                }
            }

            LaunchedEffect(uiState.requestInAppReview, activity) {
                if (uiState.requestInAppReview) {
                    if (activity != null && playReviewManager != null) {
                        playReviewManager.requestReviewIfEligible(
                            activity = activity,
                            characterAlive = uiState.character?.alive == true,
                            recentNegativeEvent = uiState.recentNegativeEventForReview
                        )
                    }
                    viewModel.onInAppReviewHandled()
                }
            }

            LaunchedEffect(uiState.showOutcomeRerollRewardedAd, activity) {
                if (uiState.showOutcomeRerollRewardedAd && activity != null) {
                    adManager.showRewardedIfReady(
                        activity = activity,
                        onReward = {
                            viewModel.onOutcomeRerollRewardEarned()
                            viewModel.onOutcomeRerollAdHandled()
                        },
                        onDismissedNoReward = {
                            viewModel.onOutcomeRerollDismissedNoReward()
                            viewModel.onOutcomeRerollAdHandled()
                        }
                    )
                }
            }

            val wardrobeActions = remember(viewModel) {
                LifeWardrobeActions(
                    onSelectOutfitPreset = viewModel::onSelectOutfitPreset,
                    onSelectFrameAndPlate = viewModel::onSelectFrameAndPlate
                )
            }
            val career2Actions = remember(viewModel) {
                Career2Actions(
                    onSelectCareerBranch = viewModel::onSelectCareerBranch,
                    onTrainCompetency = viewModel::onTrainCompetency,
                    onSetYearPlan = viewModel::onSetYearPlan,
                    onApplyAutoYearPlan = viewModel::onApplyAutoYearPlan,
                    onStartStretchProject = viewModel::onStartStretchProject,
                    onShareStretchProject = viewModel::onShareStretchProject,
                    onAppealPerformanceReview = viewModel::onAppealPerformanceReview,
                    onDismissReviewDay = viewModel::onDismissReviewDay,
                    onSubmitJobApplication = viewModel::onSubmitJobApplication,
                    onNegotiateOffer = viewModel::onNegotiateOffer,
                    onAcceptJobOffer = viewModel::onAcceptJobOffer,
                    onResolveCounterOffer = viewModel::onResolveCounterOffer,
                    onResignWithNotice = viewModel::onResignWithNotice,
                    onReconnectNetworkContact = viewModel::onReconnectNetworkContact,
                    onLaunchPanelInterviewForApp = viewModel::onLaunchPanelInterviewForApp,
                    onCashOutEquityGrant = viewModel::onCashOutEquityGrant,
                    onResolveRivalLoss = viewModel::onResolveRivalLoss,
                    onAdoptProtege = viewModel::onAdoptProtege,
                    onManagerAction = viewModel::onManagerAction,
                    onExecuteExecDecision = viewModel::onExecuteExecDecision,
                    onJobModeAction = viewModel::onJobModeAction,
                    onCountryWorkAction = viewModel::onCountryWorkAction,
                    onWorkLifeAction = viewModel::onWorkLifeAction,
                    onSelectGapExplanation = viewModel::onSelectGapExplanation,
                    onComebackAction = viewModel::onComebackAction,
                    onEnterFreelance = viewModel::onEnterFreelance,
                    onWorkGigShift = viewModel::onWorkGigShift,
                    onPitchFreelanceClient = viewModel::onPitchFreelanceClient,
                    onCollectFreelanceReceivables = viewModel::onCollectFreelanceReceivables,
                    onContributeVoluntaryPension = viewModel::onContributeVoluntaryPension,
                    onTakeLeapToStartup = viewModel::onTakeLeapToStartup,
                    onSpinOutIntrapreneur = viewModel::onSpinOutIntrapreneur,
                    onActivatePhasedRetirement = viewModel::onActivatePhasedRetirement,
                    onRetireGoldenHandshake = viewModel::onRetireGoldenHandshake,
                    onDismissRetirementFarewell = viewModel::onDismissRetirementFarewell,
                    onPostRetirementConsult = viewModel::onPostRetirementConsult,
                    onUnretire = viewModel::onUnretire,
                    onContestAgeBiasRefresh = viewModel::onContestAgeBiasRefresh
                )
            }
            CompositionLocalProvider(
                LocalLifeWardrobeActions provides wardrobeActions,
                LocalCareer2Actions provides career2Actions
            ) {
            LifeScreen(
                uiState = uiState,
                onAgeUp = viewModel::onAgeUp,
                onChoiceSelected = viewModel::onChoiceSelected,
                onFamilyMemberSelected = viewModel::onFamilyMemberSelected,
                onFamilyMemberDismissed = viewModel::onFamilyMemberDismissed,
                onPetSelected = viewModel::onPetSelected,
                onPetDismissed = viewModel::onPetDismissed,
                onPetCare = viewModel::onPetCare,
                onFamilyInteraction = viewModel::onFamilyInteraction,
                onFamilyInteractionMessageDismissed = viewModel::onFamilyInteractionMessageDismissed,
                onFindDate = viewModel::onFindDate,
                onSeekFriendship = viewModel::onSeekFriendship,
                onDismissDatingProspects = viewModel::onDismissDatingProspects,
                onStartDating = viewModel::onStartDating,
                onMakeExclusive = viewModel::onMakeExclusive,
                onPropose = viewModel::onPropose,
                onProposeWithPrenup = { id -> viewModel.onPropose(id, signPrenup = true) },
                onBreakUp = viewModel::onBreakUp,
                onHaveChild = viewModel::onHaveChild,
                onRelationshipMessageDismissed = viewModel::onRelationshipMessageDismissed,
                onApplyForJob = viewModel::onApplyForJob,
                onStartJobInterview = viewModel::onStartJobInterview,
                onAnswerJobInterview = viewModel::onAnswerJobInterview,
                onDismissJobInterview = viewModel::onDismissJobInterview,
                onQuitJob = viewModel::onQuitJob,
                onRetire = viewModel::onRetire,
                retirementPensionEstimate = viewModel.retirementPensionEstimate(),
                onDropOut = viewModel::onDropOut,
                onStartBusiness = viewModel::onStartBusiness,
                onSellBusiness = viewModel::onSellBusiness,
                businessInvestmentTiers = viewModel.businessInvestmentTiers(),
                onLaunchCampaign = viewModel::onLaunchCampaign,
                onPassTaxPolicy = viewModel::onPassTaxPolicy,
                onCareerMessageDismissed = viewModel::onCareerMessageDismissed,
                onSetWorkEffort = viewModel::onSetWorkEffort,
                onOfficeAction = viewModel::onOfficeAction,
                onSetStudyEffort = viewModel::onSetStudyEffort,
                onSyncExamSchedule = viewModel::onSyncExamSchedule,
                onJoinSchoolClub = viewModel::onJoinSchoolClub,
                onPerformClubActivity = viewModel::onPerformClubActivity,
                onClaimClubMajorEvent = viewModel::onClaimClubMajorEvent,
                onHostClubFundraiser = viewModel::onHostClubFundraiser,
                onChallengeRivalSchool = viewModel::onChallengeRivalSchool,
                onLeaveSchoolClub = viewModel::onLeaveSchoolClub,
                onPerformSchoolActivity = viewModel::onPerformSchoolActivity,
                onSchoolPersonInteraction = viewModel::onSchoolPersonInteraction,
                onWorkplaceAction = viewModel::onWorkplaceAction,
                onResolveExpulsionHearing = viewModel::onResolveExpulsionHearing,
                onServeDetention = viewModel::onServeDetention,
                onApologizeToPrincipal = viewModel::onApologizeToPrincipal,
                onExamPrepChoice = viewModel::onExamPrepChoice,
                onEnrollInUniversity = viewModel::onEnrollInUniversity,
                onCampusJob = viewModel::onCampusJob,
                onUniversityInternship = viewModel::onUniversityInternship,
                onRepayStudentLoan = viewModel::onRepayStudentLoan,
                onCampusMixer = viewModel::onCampusMixer,
                onProfessorOfficeHours = viewModel::onProfessorOfficeHours,
                onExamAllNighter = viewModel::onExamAllNighter,
                onCampusRivalryPrank = viewModel::onCampusRivalryPrank,
                onStartCareerTrack = viewModel::onStartCareerTrack,
                onPracticeCareerTrack = viewModel::onPracticeCareerTrack,
                onTrainTalent = viewModel::onTrainTalent,
                onSignEndorsement = viewModel::onSignEndorsement,
                onDropEndorsement = viewModel::onDropEndorsement,
                onLeaveCareerTrack = viewModel::onLeaveCareerTrack,
                onExploreChildhoodAptitude = viewModel::onExploreChildhoodAptitude,
                onPracticePassion = viewModel::onPracticePassion,
                onJoinSchoolClique = viewModel::onJoinSchoolClique,
                onMingleWithSchoolClique = viewModel::onMingleWithSchoolClique,
                onRequestCurfewExtension = viewModel::onRequestCurfewExtension,
                onPurchaseAsset = viewModel::onPurchaseAsset,
                onSelectShopAssetPaint = viewModel::onSelectShopAssetPaint,
                onPurchaseWithMortgage = viewModel::onPurchaseWithMortgage,
                onSellAsset = viewModel::onSellAsset,
                onRepairAsset = viewModel::onRepairAsset,
                onRenovateAsset = viewModel::onRenovateAsset,
                onRentOutProperty = viewModel::onRentOutProperty,
                onEvictTenant = viewModel::onEvictTenant,
                onDesignateFamilyEstate = viewModel::onDesignateFamilyEstate,
                onOpenAncestry = { navController.navigate(Routes.ancestry(slotId)) },
                onSaveWill = viewModel::onSaveWill,
                willBeneficiaries = viewModel.willBeneficiaries(),
                onInvestFunds = viewModel::onInvestFunds,
                onWithdrawFunds = viewModel::onWithdrawFunds,
                onDepositSavings = viewModel::onDepositSavings,
                onWithdrawSavings = viewModel::onWithdrawSavings,
                onDepositJuniorTrust = viewModel::onDepositJuniorTrust,
                onPurchaseProduct = { productId ->
                    activity?.let { act -> viewModel.onLaunchPurchaseFlow(act, productId) }
                },
                onDepositCountryInstrument = viewModel::onDepositCountryInstrument,
                onWithdrawCountryInstrument = viewModel::onWithdrawCountryInstrument,
                onSendRemittance = viewModel::onSendRemittance,
                onSetLivingStandard = viewModel::onSetLivingStandard,
                onSetPortfolioStrategy = viewModel::onSetPortfolioStrategy,
                onSetPortfolioAllocation = viewModel::onSetPortfolioAllocation,
                onTakeLicenseExam = viewModel::onTakeLicenseExam,
                onEarnAdultSecondaryDiploma = viewModel::onEarnAdultSecondaryDiploma,
                onEarnTradeCertificate = viewModel::onEarnTradeCertificate,
                onAssetsMessageDismissed = viewModel::onAssetsMessageDismissed,
                onPayMortgage = viewModel::onPayMortgage,
                onPrepayMortgagePrincipal = viewModel::onPrepayMortgagePrincipal,
                onDrawCreditLine = viewModel::onDrawCreditLine,
                onRepayCreditLine = viewModel::onRepayCreditLine,
                onDeclareBankruptcy = viewModel::onDeclareBankruptcy,
                onAttemptCrime = viewModel::onAttemptCrime,
                onAttemptTargetedCrime = viewModel::onAttemptTargetedCrime,
                onGoToTrial = { tier -> viewModel.onGoToTrial(tier) },
                onGoToTrialWithStrategy = { tier, strategy -> viewModel.onGoToTrial(tier, strategy) },
                onPostBail = viewModel::onPostBail,
                lawyerPublicAffordable = viewModel.canAffordLawyer(com.maisha.game.data.model.LawyerTier.PUBLIC_DEFENDER),
                lawyerAverageFee = viewModel.lawyerFee(com.maisha.game.data.model.LawyerTier.AVERAGE),
                lawyerAverageAffordable = viewModel.canAffordLawyer(com.maisha.game.data.model.LawyerTier.AVERAGE),
                lawyerExpensiveFee = viewModel.lawyerFee(com.maisha.game.data.model.LawyerTier.EXPENSIVE),
                lawyerExpensiveAffordable = viewModel.canAffordLawyer(com.maisha.game.data.model.LawyerTier.EXPENSIVE),
                onVisitDoctor = viewModel::onVisitDoctor,
                onSetLifestyleOption = viewModel::onSetLifestyleOption,
                onExecuteSideHustle = viewModel::onExecuteSideHustle,
                onAdoptPet = viewModel::onAdoptPet,
                onCreateSocialAccount = viewModel::onCreateSocialAccount,
                onPostSocialContent = viewModel::onPostSocialContent,
                onMonetizeSocialAccount = viewModel::onMonetizeSocialAccount,
                onPracticeSkill = viewModel::onPracticeSkill,
                onTakeMasterclass = viewModel::onTakeMasterclass,
                onShowcaseSkill = viewModel::onShowcaseSkill,
                onAdoptBucketGoal = viewModel::onAdoptBucketGoal,
                onRenewVisa = viewModel::onRenewVisa,
                onApplyForCitizenship = viewModel::onApplyForCitizenship,
                onTakeDrivingTest = viewModel::onTakeDrivingTest,
                onRelocateToCountry = viewModel::onRelocateToCountry,
                onVolunteer = viewModel::onVolunteer,
                onDonateToCharity = viewModel::onDonateToCharity,
                donationTiers = viewModel.donationTiers(),
                onPerformLeisure = viewModel::onPerformLeisure,
                onPerformStudySession = viewModel::onPerformStudySession,
                onPerformPrisonActivity = viewModel::onPerformPrisonActivity,
                onAdoptChild = viewModel::onAdoptChild,
                onRequestExpungement = viewModel::onRequestExpungement,
                onWorkPartTime = viewModel::onWorkPartTime,
                onQuitPartTimeJob = viewModel::onQuitPartTimeJob,
                onRestStudentEnergy = viewModel::onRestStudentEnergy,
                onActionMessageDismissed = viewModel::onActionMessageDismissed,
                onLifePulseMessageDismissed = viewModel::onLifePulseMessageDismissed,
                onYearRecapDismissed = viewModel::onYearRecapDismissed,
                onViewCharacterStats = {
                    navController.navigate(Routes.characterStats(slotId))
                },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onAchievementDialogDismissed = viewModel::onAchievementDialogDismissed,
                onCelebrationDismissed = viewModel::onCelebrationDismissed,
                onStatDeltaFinished = viewModel::onStatDeltaFinished,
                onFeedbackHandled = viewModel::onFeedbackHandled,
                onDismissFamilyDatingTip = viewModel::onDismissFamilyDatingTip,
                onDismissFamilyDetailTip = viewModel::onDismissFamilyDetailTip,
                onDismissYearQuestsTip = viewModel::onDismissYearQuestsTip,
                onDismissLeisureTip = viewModel::onDismissLeisureTip,
                onDismissAssetsMarketsTip = viewModel::onDismissAssetsMarketsTip,
                onDismissTourStep = viewModel::onDismissTourStep,
                onSkipGuidedTour = viewModel::onSkipGuidedTour,
                carMakeCatalog = viewModel.carMakeCatalog,
                streetCatalog = viewModel.streetCatalog,
                onThrowParty = viewModel::onThrowParty,
                onOpenWeeklyChallenge = viewModel::onOpenWeeklyChallenge,
                onDismissWeeklyChallenge = viewModel::onDismissWeeklyChallenge,
                onClaimWeeklyChallenge = viewModel::onClaimWeeklyChallenge,
                onWeeklyChallengeClaimSuccessDismissed = viewModel::onWeeklyChallengeClaimSuccessDismissed,
                onWorkPipDeliverable = viewModel::onWorkPipDeliverable,
                onRebutPipWithHR = viewModel::onRebutPipWithHR,
                onLeadClubStrategy = viewModel::onLeadClubStrategy,
                onMentorClubJunior = viewModel::onMentorClubJunior,
                onServiceAsset = viewModel::onServiceAsset,
                onCaseCrimeTarget = viewModel::onCaseCrimeTarget,
                onLayLowCrime = viewModel::onLayLowCrime,
                onBribeInformantCrime = viewModel::onBribeInformantCrime,
                onPushLuckStep = viewModel::onPushLuckStep,
                onPushLuckWithNerve = viewModel::onPushLuckWithNerve,
                onAutoResolveCrimePushLuck = viewModel::onAutoResolveCrimePushLuck,
                onDismissCrimePushLuck = viewModel::onDismissCrimePushLuck,
                onCompleteMoment = viewModel::onCompleteMoment,
                onAutoResolveMoment = viewModel::onAutoResolveMoment,
                onSkipMoment = viewModel::onSkipMoment,
                onMarkMomentTutorialSeen = viewModel::onMarkMomentTutorialSeen,
                onResolveNegotiation = viewModel::onResolveNegotiation,
                onDismissNegotiation = viewModel::onDismissNegotiation,
                onTriggerExamFocusCheck = viewModel::onTriggerExamFocusCheck,
                onResolveExamFocus = viewModel::onResolveExamFocus,
                onDismissExamFocus = viewModel::onDismissExamFocus,
                onStepPrisonBreak = viewModel::onStepPrisonBreak,
                onDismissPrisonBreak = viewModel::onDismissPrisonBreak,
                onOpenDoubleLifeSheet = viewModel::onOpenDoubleLifeSheet,
                onDismissDoubleLifeSheet = viewModel::onDismissDoubleLifeSheet,
                onAdoptSecretIdentity = viewModel::onAdoptSecretIdentity,
                onPlantDoubleLifeAlibi = viewModel::onPlantDoubleLifeAlibi,
                onScrubDoubleLifeTracks = viewModel::onScrubDoubleLifeTracks,
                onExploitDoubleLife = viewModel::onExploitDoubleLife,
                onComeCleanDoubleLife = viewModel::onComeCleanDoubleLife,
                onResolveSecretConfrontation = viewModel::onResolveSecretConfrontation,
                onDismissSecretConfrontation = viewModel::onDismissSecretConfrontation,
                onDismissDoubleLifeMessage = viewModel::onDismissDoubleLifeMessage,
                onResolveFeudAction = viewModel::onResolveFeudAction,
                onCallInBenefactorFavor = viewModel::onCallInBenefactorFavor,
                onReconcileRivalry = viewModel::onReconcileRivalry,
                onDismissSocialEcosystemMessage = viewModel::onDismissSocialEcosystemMessage,
                onResolveRoutineDilemma = viewModel::onResolveRoutineDilemma,
                onDismissRoutineDilemma = viewModel::onDismissRoutineDilemma,
                onCommuteTransit = viewModel::onCommuteTransit,
                onLaunchProductService = viewModel::onLaunchProductService,
                onScaleExpandBusiness = viewModel::onScaleExpandBusiness,
                onPivotBusiness = viewModel::onPivotBusiness,
                onRaiseCapital = viewModel::onRaiseCapital,
                onLiquidateBusiness = viewModel::onLiquidateBusiness,
                onHireFamilyIntoBusiness = viewModel::onHireFamilyIntoBusiness,
                onStartCampaignRun = viewModel::onStartCampaignRun,
                onHoldCampaignRally = viewModel::onHoldCampaignRally,
                onFundraiseCampaign = viewModel::onFundraiseCampaign,
                onResolveElection = viewModel::onResolveElection,
                onDeliverStateAddress = viewModel::onDeliverStateAddress,
                onEnactSignatureReform = viewModel::onEnactSignatureReform,
                onHandlePoliticalScandal = viewModel::onHandlePoliticalScandal,
                onResignPoliticalOffice = viewModel::onResignPoliticalOffice,
                onBrandSponsorship = viewModel::onAcceptBrandSponsorship,
                onCreatorCollab = viewModel::onCollaborateWithCreator,
                onDigitalDetox = viewModel::onTakeDigitalDetox,
                onHandleSocialDrama = viewModel::onHandleSocialDrama,
                onRequestOutcomeReroll = viewModel::onRequestOutcomeReroll,
                onOutcomeNoticeDismissed = viewModel::onOutcomeNoticeDismissed
            )
            }

            NotificationPermissionEffect(
                requestPermission = uiState.requestNotificationPermission,
                onHandled = viewModel::onNotificationPermissionResult
            )
        }

        composable(
            route = Routes.SETTINGS,
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val viewModel: SettingsViewModel = hiltViewModel()
            val settingsState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.refreshSystemNotificationState()
            }

            NotificationPermissionEffect(
                requestPermission = settingsState.requestNotificationPermission,
                onHandled = viewModel::onNotificationPermissionResult
            )

            LaunchedEffect(settingsState.resetComplete) {
                if (settingsState.resetComplete) {
                    navController.navigate(Routes.SLOT_PICKER) {
                        popUpTo(Routes.SLOT_PICKER) { inclusive = true }
                    }
                    viewModel.onResetCompleteHandled()
                }
            }

            SettingsScreen(
                uiState = settingsState,
                onBack = { navController.popBackStack() },
                onSoundChanged = viewModel::onSoundChanged,
                onHapticsChanged = viewModel::onHapticsChanged,
                onNotificationsChanged = viewModel::onNotificationsChanged,
                onLanguageSelected = viewModel::onLanguageSelected,
                onResetAllDataRequested = viewModel::onResetAllDataRequested,
                onConfirmResetAllData = viewModel::onConfirmResetAllData,
                onDismissResetConfirm = viewModel::onDismissResetConfirm,
                onFlagFallbackChanged = viewModel::onFlagFallbackChanged,
                preferIsoFlagFallback = settingsState.preferIsoFlagFallback,
                onSelectDataSlot = viewModel::onSelectDataSlot,
                suggestedExportFileName = viewModel::suggestedExportFileName,
                onExportSlotToUri = viewModel::onExportSlotToUri,
                onImportSlotFromUri = viewModel::onImportSlotFromUri,
                onConfirmImport = viewModel::onConfirmImport,
                onDismissImportConfirm = viewModel::onDismissImportConfirm,
                onDataTransferStatusDismissed = viewModel::onDataTransferStatusDismissed,
                onPerformanceTierSelected = viewModel::onPerformanceTierSettingSelected,
                onReduceMotionChanged = viewModel::onReduceMotionChanged,
                onGyroParallaxChanged = viewModel::onGyroParallaxChanged,
                onTextScaleSelected = viewModel::onTextScaleSelected,
                onHapticIntensityChanged = viewModel::onHapticIntensityChanged,
                onMusicChanged = viewModel::onMusicChanged,
                onMusicVolumeChanged = viewModel::onMusicVolumeChanged,
                onSfxVolumeChanged = viewModel::onSfxVolumeChanged,
                onAllowViolenceAndCrimeChanged = viewModel::onAllowViolenceAndCrimeChanged,
                onAllowMatureRomanceChanged = viewModel::onAllowMatureRomanceChanged,
                onAllowSubstanceUseChanged = viewModel::onAllowSubstanceUseChanged,
                onAllowDeathAndSelfHarmChanged = viewModel::onAllowDeathAndSelfHarmChanged,
                onAdPersonalizationConsentChanged = viewModel::onAdPersonalizationConsentChanged,
                onUnderAgeAdRestrictedChanged = viewModel::onUnderAgeAdRestrictedChanged,
                onReplayGuidedTour = viewModel::onReplayGuidedTour,
                onOpenKitGallery = if (BuildConfig.DEBUG) {
                    { navController.navigate(Routes.KIT_GALLERY) }
                } else {
                    null
                }
            )
        }

        if (BuildConfig.DEBUG) {
            composable(Routes.KIT_GALLERY) {
                KitGalleryScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = Routes.CHARACTER_STATS,
            arguments = listOf(slotIdArgument)
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getInt("slotId") ?: 0
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.life(slotId))
            }
            val viewModel: LifeViewModel = hiltViewModel(parentEntry)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val character = uiState.character

            if (character != null && character.alive) {
                CharacterStatsScreen(
                    character = character,
                    netWorth = uiState.netWorth,
                    onBack = { navController.popBackStack() },
                    onViewAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                    onViewFamilyHeritage = { navController.navigate(Routes.ancestry(slotId)) }
                )
            }
        }

        composable(
            route = Routes.ANCESTRY,
            arguments = listOf(slotIdArgument)
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getInt("slotId") ?: 0
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.life(slotId))
            }
            val viewModel: LifeViewModel = hiltViewModel(parentEntry)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val character = uiState.character

            if (character != null && character.alive) {
                AncestryScreen(
                    character = character,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = Routes.ACHIEVEMENTS,
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val viewModel: AchievementsViewModel = hiltViewModel()
            val achievementsState by viewModel.uiState.collectAsStateWithLifecycle()

            AchievementsScreen(
                uiState = achievementsState,
                onBack = { navController.popBackStack() },
                onOpenCollections = { navController.navigate(Routes.COLLECTIONS) },
                formatUnlockDate = viewModel::formatUnlockDate
            )
        }

        composable(
            route = Routes.COLLECTIONS,
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val viewModel: CollectionsViewModel = hiltViewModel()
            val collectionsState by viewModel.uiState.collectAsStateWithLifecycle()

            CollectionsScreen(
                uiState = collectionsState,
                onBack = { navController.popBackStack() },
                onEquipFrame = viewModel::onEquipFrame,
                onDismissStatus = viewModel::onDismissStatus
            )
        }

        composable(
            route = Routes.LIFE_SUMMARY,
            arguments = listOf(slotIdArgument),
            enterTransition = { NavAnimations.fadeThroughEnter(reducedMotion) },
            exitTransition = { NavAnimations.fadeThroughExit(reducedMotion) },
            popEnterTransition = { NavAnimations.fadeThroughPopEnter(reducedMotion) },
            popExitTransition = { NavAnimations.fadeThroughPopExit(reducedMotion) }
        ) {
            val viewModel: LifeSummaryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isAdsInitialized by adManager.isInitializedFlow.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                adManager.preloadRewarded()
            }

            LaunchedEffect(uiState.character, activity) {
                if (uiState.character != null && activity != null) {
                    viewModel.submitGenerationsLeaderboardScore(activity)
                }
            }

            LaunchedEffect(uiState.navigateToSlotPicker) {
                if (uiState.navigateToSlotPicker) {
                    navController.navigate(Routes.SLOT_PICKER) {
                        popUpTo(Routes.SLOT_PICKER) { inclusive = true }
                    }
                    viewModel.onNavigationHandled()
                }
            }

            LaunchedEffect(uiState.navigateToLife) {
                if (uiState.navigateToLife) {
                    val slotId = uiState.slotId
                    navController.navigate(Routes.life(slotId)) {
                        popUpTo(Routes.SLOT_PICKER) { inclusive = false }
                    }
                    viewModel.onLifeNavigationHandled()
                }
            }

            LaunchedEffect(uiState.showRewardedAd, activity) {
                if (uiState.showRewardedAd && activity != null) {
                    adManager.showRewardedIfReady(
                        activity = activity,
                        onReward = {
                            viewModel.onRewardedAdEarned()
                            viewModel.onRewardedAdHandled()
                        },
                        onDismissedNoReward = {
                            viewModel.onRewardedAdDismissedNoReward()
                            viewModel.onRewardedAdHandled()
                        }
                    )
                }
            }

            LifeSummaryScreen(
                uiState = uiState,
                isAdsInitialized = isAdsInitialized,
                onStartNewLife = viewModel::onStartNewLife,
                onContinueLegacy = viewModel::onContinueLegacyClicked,
                onHeirSelected = viewModel::onHeirSelected,
                onConfirmLegacyContinuation = viewModel::onConfirmLegacyContinuation,
                onDismissHeirSelection = viewModel::onDismissHeirSelection,
                onDismissLegacyConfirmation = viewModel::onDismissLegacyConfirmation,
                onWatchSecondWind = viewModel::onWatchSecondWind,
                onDismissAchievementsTip = viewModel::onDismissAchievementsTip,
                onShareMyLife = viewModel::onShareMyLifeClicked,
                onDismissSharePreview = viewModel::onDismissSharePreview,
                onShareCapturingStarted = viewModel::onShareCapturingStarted,
                onShareCompleted = viewModel::onShareCompleted,
                onShareFailed = viewModel::onShareFailed,
                onDismissShareError = viewModel::onDismissShareError,
                onSelectShareTemplate = viewModel::onSelectShareTemplate,
                onToggleShareDarkTheme = viewModel::onToggleShareDarkTheme,
                onUnlockFamilyPerk = viewModel::onUnlockFamilyPerk,
                onToggleFamilyPerk = viewModel::onToggleFamilyPerk,
                onWatchDoubleDailyReward = viewModel::onWatchDoubleDailyReward
            )
        }
    }
}
