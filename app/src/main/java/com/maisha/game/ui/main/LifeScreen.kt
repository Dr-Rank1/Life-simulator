// app/src/main/java/com/maisha/game/ui/main/LifeScreen.kt (modified — tab crossfade, celebrations, stat floats)
package com.maisha.game.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import com.maisha.game.ui.theme.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import com.maisha.game.ui.components.computeTabActionCounts
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.MaishaSparkline
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.Tone
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valentinilk.shimmer.shimmer
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.model.BenefactorFavorType
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.ConfrontationChoice
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.FeudAction
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LivingStandard
import com.maisha.game.data.model.Person
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.domain.EventLogCategory
import com.maisha.game.domain.EventLogClassifier
import com.maisha.game.domain.EventLogTone
import com.maisha.game.domain.GiftTier
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestKind
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.ui.celebration.CelebrationOverlay
import com.maisha.game.ui.components.AchievementUnlockedDialog
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import com.maisha.game.domain.CrimePushLuckSession
import com.maisha.game.domain.ExamFocusChallenge
import com.maisha.game.domain.ExamFocusTactic
import com.maisha.game.domain.MomentInput
import com.maisha.game.domain.MomentKind
import com.maisha.game.domain.NegotiationChallenge
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.NerveInput
import com.maisha.game.domain.PushLuckAction
import com.maisha.game.ui.moments.MomentHost
import com.maisha.game.ui.components.CharacterDossierSheet
import com.maisha.game.ui.components.LocalLifeWardrobeActions
import com.maisha.game.ui.components.CrimePushLuckSheet
import com.maisha.game.ui.components.DoubleLifeSheet
import com.maisha.game.ui.components.EdgeGlowOverlay
import com.maisha.game.ui.components.ExamFocusDialog
import com.maisha.game.ui.components.LifeArchetypeStrings
import com.maisha.game.ui.components.NegotiationDialog
import com.maisha.game.ui.components.RoutineDilemmaDialog
import com.maisha.game.ui.components.SecretConfrontationDialog
import com.maisha.game.ui.components.StatGaugeCluster
import com.maisha.game.ui.components.resolveStageBackdrop
import com.maisha.game.ui.components.AgeUpButton
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.DismissibleTipCard
import com.maisha.game.ui.components.EmptyStateCard
import com.maisha.game.ui.components.WeeklyChallengeCard
import com.maisha.game.ui.components.WeeklyChallengeSheet
import com.maisha.game.ui.components.WorldHeadlineDetailSheet
import com.maisha.game.ui.components.WorldHeadlinesStrip
import com.maisha.game.ui.components.FloatingStatChangeLayer
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import com.maisha.game.ui.components.GuidedTourCoachCard
import com.maisha.game.ui.components.GuidedTourStep
import com.maisha.game.ui.components.LeftNavRail
import com.maisha.game.ui.components.resolveLifeTabTourStep
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.TextStyle
import com.maisha.game.ui.components.ActionDockWithCenterAge
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.components.computeYearRingProgress
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.CrimsonDanger
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.StatKarma
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.MaishaBottomNav
import com.maisha.game.ui.components.MaishaIcon
import com.maisha.game.ui.components.MaishaStatIcon
import com.maisha.game.ui.components.MoneyStatRow
import com.maisha.game.ui.components.PersonAvatar
import com.maisha.game.ui.components.RecordBadge
import com.maisha.game.ui.components.StatBar
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.color
import com.maisha.game.ui.feedback.FeedbackEffect
import com.maisha.game.ui.feedback.LocalAudioDirector
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.navigation.NavAnimations
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents

import com.maisha.game.ui.theme.MaishaRadius
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.rememberModalBottomSheetState
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.components.DockedStatStrip
import com.maisha.game.ui.components.StatHistorySheet
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.theme.MaishaSpacing
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.StatHappiness
import com.maisha.game.ui.theme.StatLooks
import com.maisha.game.ui.theme.StatMoney
import com.maisha.game.ui.theme.StatSmarts
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun LifeScreen(
    uiState: LifeUiState,
    onAgeUp: () -> Unit,
    onChoiceSelected: (EventChoice) -> Unit,
    onFamilyMemberSelected: (Person) -> Unit,
    onFamilyMemberDismissed: () -> Unit,
    onPetSelected: (com.maisha.game.data.model.Pet) -> Unit,
    onPetDismissed: () -> Unit,
    onPetCare: (String, com.maisha.game.domain.PetCareAction) -> Unit,
    onFamilyInteraction: (String, InteractionType, GiftTier?) -> Unit,
    onFamilyInteractionMessageDismissed: () -> Unit,
    onFindDate: () -> Unit,
    onSeekFriendship: () -> Unit,
    onDismissDatingProspects: () -> Unit,
    onStartDating: (Person) -> Unit,
    onMakeExclusive: (String) -> Unit = {},
    onPropose: (String) -> Unit,
    onProposeWithPrenup: (String) -> Unit = { id -> onPropose(id) },
    onBreakUp: (String) -> Unit,
    onHaveChild: () -> Unit,
    onRelationshipMessageDismissed: () -> Unit,
    onApplyForJob: (String) -> Unit,
    onQuitJob: () -> Unit,
    onRetire: () -> Unit,
    retirementPensionEstimate: Int,
    onDropOut: () -> Unit,
    onStartBusiness: (String, com.maisha.game.data.model.BusinessIndustry, Int) -> Unit,
    onLaunchCampaign: (com.maisha.game.data.model.PoliticalOffice, Int) -> Unit,
    onPassTaxPolicy: (com.maisha.game.data.model.TaxPolicyType) -> Unit,
    onSellBusiness: (String) -> Unit,
    businessInvestmentTiers: List<Int>,
    onSetWorkEffort: (com.maisha.game.data.model.WorkEffort) -> Unit,
    onOfficeAction: (com.maisha.game.data.model.OfficeAction) -> Unit = {},
    onSetStudyEffort: (com.maisha.game.data.model.StudyEffort) -> Unit,
    onSyncExamSchedule: () -> Unit,
    onJoinSchoolClub: (com.maisha.game.data.model.SchoolClub) -> Unit,
    onPerformClubActivity: (com.maisha.game.data.model.ClubPracticeIntensity) -> Unit,
    onClaimClubMajorEvent: () -> Unit,
    onHostClubFundraiser: () -> Unit,
    onChallengeRivalSchool: () -> Unit,
    onLeaveSchoolClub: () -> Unit,
    onPerformSchoolActivity: (com.maisha.game.data.model.SchoolActivity, String?) -> Unit,
    onSchoolPersonInteraction: (String, com.maisha.game.data.model.SchoolPersonAction) -> Unit,
    onWorkplaceAction: (String, com.maisha.game.data.model.WorkplaceAction) -> Unit = { _, _ -> },
    onResolveExpulsionHearing: (com.maisha.game.data.model.ExpulsionHearingChoice) -> Unit,
    onServeDetention: () -> Unit,
    onApologizeToPrincipal: () -> Unit,
    onExamPrepChoice: (com.maisha.game.data.model.ExamPrepChoice) -> Unit,
    onEnrollInUniversity: (
        com.maisha.game.data.model.UniversityMajor,
        com.maisha.game.data.model.UniversityFunding
    ) -> Unit = { _, _ -> },
    onCampusJob: () -> Unit = {},
    onUniversityInternship: () -> Unit = {},
    onRepayStudentLoan: (Int) -> Unit = {},
    onStartCareerTrack: (com.maisha.game.data.model.CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit,
    onTrainTalent: (com.maisha.game.data.model.TalentTraining) -> Unit = {},
    onSignEndorsement: () -> Unit = {},
    onDropEndorsement: () -> Unit = {},
    onLeaveCareerTrack: () -> Unit = {},
    onExploreChildhoodAptitude: (com.maisha.game.data.model.ChildhoodAptitude) -> Unit = {},
    onPracticePassion: (com.maisha.game.data.model.ChildhoodAptitude?) -> Unit = {},
    onJoinSchoolClique: (com.maisha.game.data.model.SchoolClique) -> Unit = {},
    onMingleWithSchoolClique: () -> Unit = {},
    onRequestCurfewExtension: () -> Unit = {},
    onStartJobInterview: (String) -> Unit = {},
    onAnswerJobInterview: (com.maisha.game.data.model.InterviewChoice) -> Unit = {},
    onDismissJobInterview: () -> Unit = {},
    onCareerMessageDismissed: () -> Unit,
    onPurchaseAsset: (String) -> Unit,
    onSelectShopAssetPaint: (String, Int) -> Unit = { _, _ -> },
    onPurchaseWithMortgage: (String, Int, Int) -> Unit = { _, _, _ -> },
    onSellAsset: (String) -> Unit,
    onRepairAsset: (String) -> Unit,
    onRenovateAsset: (String) -> Unit,
    onRentOutProperty: (String) -> Unit,
    onEvictTenant: (String) -> Unit,
    onDesignateFamilyEstate: (String) -> Unit = {},
    onOpenAncestry: (() -> Unit)? = null,
    onSaveWill: (Map<String, Int>?) -> Unit,
    willBeneficiaries: List<com.maisha.game.data.model.Person>,
    onInvestFunds: (Int) -> Unit,
    onWithdrawFunds: (Int) -> Unit,
    onDepositSavings: (Int) -> Unit,
    onWithdrawSavings: (Int) -> Unit,
    onDepositJuniorTrust: (Int) -> Unit = {},
    onPurchaseProduct: (String) -> Unit = {},
    onDepositCountryInstrument: (Int) -> Unit = {},
    onWithdrawCountryInstrument: (Int) -> Unit = {},
    onSendRemittance: (Int) -> Unit = {},
    onDrawCreditLine: (Int) -> Unit = {},
    onRepayCreditLine: (Int) -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    onSetLivingStandard: (com.maisha.game.data.model.LivingStandard) -> Unit,
    onSetPortfolioStrategy: (com.maisha.game.data.model.PortfolioStrategy) -> Unit,
    onSetPortfolioAllocation: (com.maisha.game.data.model.PortfolioAllocation) -> Unit = {},
    onTakeLicenseExam: (com.maisha.game.data.model.CareerLicense) -> Unit = {},
    onEarnAdultSecondaryDiploma: () -> Unit = {},
    onEarnTradeCertificate: (com.maisha.game.data.model.TradeCertificate) -> Unit = {},
    onAssetsMessageDismissed: () -> Unit,
    onAttemptCrime: (CrimeType) -> Unit,
    onAttemptTargetedCrime: (com.maisha.game.data.model.CrimeTarget) -> Unit = {},
    onGoToTrial: (com.maisha.game.data.model.LawyerTier) -> Unit,
    onGoToTrialWithStrategy: (com.maisha.game.data.model.LawyerTier, com.maisha.game.data.model.TrialDefenseStrategy) -> Unit = { tier, _ -> onGoToTrial(tier) },
    onPostBail: () -> Unit = {},
    lawyerPublicAffordable: Boolean,
    lawyerAverageFee: Int,
    lawyerAverageAffordable: Boolean,
    lawyerExpensiveFee: Int,
    lawyerExpensiveAffordable: Boolean,
    onVisitDoctor: (String, CareType) -> Unit,
    onSetLifestyleOption: (com.maisha.game.data.model.LifestyleOption, Boolean) -> Unit,
    onExecuteSideHustle: (com.maisha.game.data.model.HustleType) -> Unit,
    onAdoptPet: (com.maisha.game.data.model.PetSpecies) -> Unit,
    onCreateSocialAccount: () -> Unit,
    onPostSocialContent: () -> Unit,
    onMonetizeSocialAccount: () -> Unit,
    onPracticeSkill: (com.maisha.game.data.model.SkillType) -> Unit,
    onTakeMasterclass: (com.maisha.game.data.model.SkillType) -> Unit,
    onShowcaseSkill: (com.maisha.game.data.model.SkillType) -> Unit,
    onAdoptBucketGoal: (String) -> Unit,
    onRenewVisa: () -> Unit,
    onApplyForCitizenship: () -> Unit,
    onTakeDrivingTest: () -> Unit,
    onRelocateToCountry: (String) -> Unit = {},
    onVolunteer: () -> Unit,
    onDonateToCharity: (Int) -> Unit,
    donationTiers: List<Int>,
    onPerformLeisure: (com.maisha.game.domain.LeisureActivity) -> Unit,
    onPerformStudySession: () -> Unit = {},
    onPerformPrisonActivity: (com.maisha.game.data.model.PrisonActivity) -> Unit = {},
    onAdoptChild: () -> Unit = {},
    onRequestExpungement: () -> Unit = {},
    onWorkPartTime: (com.maisha.game.data.model.PartTimeJob) -> Unit = {},
    onQuitPartTimeJob: () -> Unit = {},
    onRestStudentEnergy: () -> Unit = {},
    onActionMessageDismissed: () -> Unit,
    onLifePulseMessageDismissed: () -> Unit,
    onYearRecapDismissed: () -> Unit,
    onViewCharacterStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onAchievementDialogDismissed: () -> Unit,
    onCelebrationDismissed: () -> Unit,
    onStatDeltaFinished: (Long) -> Unit,
    onFeedbackHandled: () -> Unit,
    onDismissFamilyDatingTip: () -> Unit,
    onDismissFamilyDetailTip: () -> Unit,
    onDismissYearQuestsTip: () -> Unit = {},
    onDismissLeisureTip: () -> Unit = {},
    onDismissAssetsMarketsTip: () -> Unit = {},
    carMakeCatalog: com.maisha.game.data.content.CarMakeCatalog =
        com.maisha.game.data.content.FallbackCarMakeCatalog,
    streetCatalog: com.maisha.game.data.content.StreetCatalog =
        com.maisha.game.data.content.FallbackStreetCatalog,
    onThrowParty: (Int) -> Unit,
    onCampusMixer: () -> Unit = {},
    onProfessorOfficeHours: () -> Unit = {},
    onExamAllNighter: () -> Unit = {},
    onCampusRivalryPrank: () -> Unit = {},
    onPayMortgage: (String) -> Unit = {},
    onOpenWeeklyChallenge: () -> Unit = {},
    onDismissWeeklyChallenge: () -> Unit = {},
    onClaimWeeklyChallenge: () -> Unit = {},
    onWeeklyChallengeClaimSuccessDismissed: () -> Unit = {},
    onWorkPipDeliverable: () -> Unit = {},
    onRebutPipWithHR: () -> Unit = {},
    onLeadClubStrategy: () -> Unit = {},
    onMentorClubJunior: () -> Unit = {},
    onPrepayMortgagePrincipal: (String, Int) -> Unit = { _, _ -> },
    onServiceAsset: (String) -> Unit = {},
    onCaseCrimeTarget: (com.maisha.game.data.model.CrimeTarget) -> Unit = {},
    onLayLowCrime: () -> Unit = {},
    onBribeInformantCrime: () -> Unit = {},
    onPushLuckStep: (PushLuckAction) -> Unit = {},
    onPushLuckWithNerve: (NerveInput) -> Unit = {},
    onAutoResolveCrimePushLuck: () -> Unit = {},
    onDismissCrimePushLuck: () -> Unit = {},
    onCompleteMoment: (MomentInput) -> Unit = {},
    onAutoResolveMoment: () -> Unit = {},
    onSkipMoment: () -> Unit = {},
    onMarkMomentTutorialSeen: (MomentKind) -> Unit = {},
    onResolveNegotiation: (NegotiationTactics, Int, Boolean) -> Unit = { _, _, _ -> },
    onDismissNegotiation: () -> Unit = {},
    onTriggerExamFocusCheck: (String?, String?) -> Unit = { _, _ -> },
    onResolveExamFocus: (ExamFocusTactic, Boolean, Boolean?) -> Unit = { _, _, _ -> },
    onDismissExamFocus: () -> Unit = {},
    onStepPrisonBreak: (Int, Int) -> Unit = { _, _ -> },
    onDismissPrisonBreak: () -> Unit = {},
    onOpenDoubleLifeSheet: () -> Unit = {},
    onDismissDoubleLifeSheet: () -> Unit = {},
    onAdoptSecretIdentity: (SecretIdentityType, String, String?) -> Unit = { _, _, _ -> },
    onPlantDoubleLifeAlibi: () -> Unit = {},
    onScrubDoubleLifeTracks: () -> Unit = {},
    onExploitDoubleLife: () -> Unit = {},
    onComeCleanDoubleLife: () -> Unit = {},
    onResolveSecretConfrontation: (ConfrontationChoice) -> Unit = {},
    onDismissSecretConfrontation: () -> Unit = {},
    onDismissDoubleLifeMessage: () -> Unit = {},
    onResolveFeudAction: (String, FeudAction) -> Unit = { _, _ -> },
    onCallInBenefactorFavor: (String, BenefactorFavorType) -> Unit = { _, _ -> },
    onReconcileRivalry: (String) -> Unit = {},
    onDismissSocialEcosystemMessage: () -> Unit = {},
    onResolveRoutineDilemma: (com.maisha.game.data.model.DilemmaChoice) -> Unit = {},
    onDismissRoutineDilemma: () -> Unit = {},
    onCommuteTransit: () -> Unit = {},
    onLaunchProductService: (String) -> Unit = {},
    onScaleExpandBusiness: (String) -> Unit = {},
    onPivotBusiness: (String, com.maisha.game.data.model.BusinessIndustry) -> Unit = { _, _ -> },
    onRaiseCapital: (String) -> Unit = {},
    onLiquidateBusiness: (String) -> Unit = {},
    onHireFamilyIntoBusiness: (String, String) -> Unit = { _, _ -> },
    onStartCampaignRun: (com.maisha.game.data.model.PoliticalOffice, com.maisha.game.data.model.CampaignAgenda, Int) -> Unit = { _, _, _ -> },
    onHoldCampaignRally: () -> Unit = {},
    onFundraiseCampaign: () -> Unit = {},
    onResolveElection: () -> Unit = {},
    onDeliverStateAddress: () -> Unit = {},
    onEnactSignatureReform: (com.maisha.game.data.model.CampaignAgenda) -> Unit = {},
    onHandlePoliticalScandal: (Boolean) -> Unit = {},
    onResignPoliticalOffice: () -> Unit = {},
    onBrandSponsorship: () -> Unit = {},
    onCreatorCollab: () -> Unit = {},
    onDigitalDetox: () -> Unit = {},
    onHandleSocialDrama: (Boolean) -> Unit = {},
    onDismissTourStep: (String) -> Unit = {},
    onSkipGuidedTour: () -> Unit = {},
    onRequestOutcomeReroll: () -> Unit = {},
    onOutcomeNoticeDismissed: (Long) -> Unit = {}
) {
    if (uiState.isLoading) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator(includeSkeletonList = true)
        }
        return
    }

    val character = uiState.character
    if (character == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(MaishaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            EmptyStateCard(
                illustration = EmptyStateIllustration.FAMILY,
                title = stringResource(R.string.play_store_app_name),
                message = stringResource(R.string.empty_no_character)
            )
        }
        return
    }

    val pendingCues = remember(uiState.pendingFeedbackCues) {
        uiState.pendingFeedbackCues.toImmutableList()
    }
    FeedbackEffect(
        cues = pendingCues,
        onHandled = onFeedbackHandled
    )

    if (!character.alive || uiState.navigateToLifeSummary) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator(showMascot = false)
        }
        return
    }

    uiState.currentCelebration?.let { celebration ->
        CelebrationOverlay(
            type = celebration,
            onDismiss = onCelebrationDismissed
        )
    }

    val audioDirector = LocalAudioDirector.current
    LaunchedEffect(
        character.age,
        character.alive,
        character.stats.health,
        character.stats.happiness,
        character.criminalRecord.currentlyIncarcerated,
        character.education.stage,
        character.career.currentJob?.id
    ) {
        audioDirector?.updateForCharacter(character)
    }
    LaunchedEffect(
        uiState.currentEvent != null,
        uiState.currentCelebration != null,
        uiState.currentAchievementDialog != null,
        character.criminalRecord.awaitingTrial
    ) {
        val dialogVisible = uiState.currentEvent != null ||
            uiState.currentCelebration != null ||
            uiState.currentAchievementDialog != null ||
            character.criminalRecord.awaitingTrial
        audioDirector?.setDialogDucked(dialogVisible)
    }

    uiState.currentEvent?.let { event ->
        BackHandler(enabled = true) {}
        val queueTotal = uiState.pendingEvents.size + 1
        val queueIndex = queueTotal - uiState.pendingEvents.size
        EventDialog(
            event = event,
            character = character,
            expression = uiState.headerExpression,
            eventQueueIndex = queueIndex,
            eventQueueTotal = queueTotal,
            triggeredEventIds = uiState.triggeredEventIds,
            showFirstEventCoachMark = uiState.tipsLoaded && OnboardingTips.TOUR_FIRST_EVENT !in uiState.seenTipIds,
            onDismissFirstEventCoachMark = { onDismissTourStep(OnboardingTips.TOUR_FIRST_EVENT) },
            onSkipGuidedTour = onSkipGuidedTour,
            outcomeRerollNonce = uiState.outcomeRerollNonce,
            canRerollOutcome = !uiState.hasRerolledCurrentEvent,
            onRequestOutcomeReroll = onRequestOutcomeReroll,
            outcomeRerollMessage = uiState.outcomeRerollMessage,
            playerFrameId = uiState.equippedFrameId,
            instantResolve = true,
            previousOutcome = uiState.lastOutcomeNotice,
            onPreviousOutcomeDismissed = onOutcomeNoticeDismissed,
            onChoiceSelected = onChoiceSelected
        )
    }

    if (uiState.currentEvent == null) {
        uiState.currentAchievementDialog?.let { achievement ->
            AchievementUnlockedDialog(
                achievement = achievement,
                countryCode = uiState.character?.countryCode ?: "XX",
                onDismiss = onAchievementDialogDismissed,
                characterName = character.name,
                queueRemaining = (uiState.pendingAchievementQueue.size - 1).coerceAtLeast(0)
            )
        }
    }

    if (character.criminalRecord.awaitingTrial) {
        ArrestTrialDialog(
            character = character,
            publicDefenderAffordable = lawyerPublicAffordable,
            averageFee = lawyerAverageFee,
            averageAffordable = lawyerAverageAffordable,
            expensiveFee = lawyerExpensiveFee,
            expensiveAffordable = lawyerExpensiveAffordable,
            onSelectLawyer = onGoToTrial,
            onSelectDefense = onGoToTrialWithStrategy,
            onPostBail = onPostBail
        )
    }

    var selectedTabOrdinal by rememberSaveable { mutableIntStateOf(MainTab.LIFE.ordinal) }
    val selectedTab = MainTab.entries[selectedTabOrdinal.coerceIn(MainTab.entries.indices)]
    var showQuestsSheet by rememberSaveable { mutableStateOf(false) }
    var showDossierSheet by rememberSaveable { mutableStateOf(false) }
    var showFinancialBreakdown by rememberSaveable { mutableStateOf(false) }
    var showSimuSheet by rememberSaveable { mutableStateOf(false) }
    var inspectedStat by rememberSaveable { mutableStateOf<StatType?>(null) }
    var selectedWorldHeadline by remember { mutableStateOf<WorldHeadline?>(null) }

    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val disabledTabs = remember(incarcerated) {
        if (incarcerated) {
            persistentSetOf(MainTab.CAREER, MainTab.ASSETS)
        } else {
            persistentSetOf()
        }
    }
    val activeTourStep = if (uiState.currentEvent == null) {
        resolveLifeTabTourStep(
            seenTipIds = uiState.seenTipIds,
            tipsLoaded = uiState.tipsLoaded,
            isAlive = character.alive,
            awaitingTrial = character.criminalRecord.awaitingTrial
        )
    } else null

    val onOpenDossierSheet = remember(activeTourStep, onDismissTourStep) {
        {
            if (activeTourStep == GuidedTourStep.STAT_ORBS) {
                onDismissTourStep(OnboardingTips.TOUR_STAT_ORBS)
            }
            showDossierSheet = true
        }
    }
    val onDismissDossierSheet = remember { { showDossierSheet = false } }
    val onOpenFinancialSheet = remember { { showFinancialBreakdown = true } }
    val onDismissFinancialSheet = remember { { showFinancialBreakdown = false } }
    val onOpenQuestsSheet = remember { { showQuestsSheet = true } }
    val onDismissQuestsSheet = remember { { showQuestsSheet = false } }
    val onOpenSimuSheet = remember { { showSimuSheet = true } }
    val onDismissSimuSheet = remember { { showSimuSheet = false } }
    val onSelectTab: (MainTab) -> Unit = remember(activeTourStep, onDismissTourStep) {
        { tab ->
            if (tab == MainTab.ACTIONS && activeTourStep == GuidedTourStep.ACTIONS_TAB) {
                onDismissTourStep(OnboardingTips.TOUR_ACTIONS_TAB)
            }
            selectedTabOrdinal = tab.ordinal
        }
    }
    val onAgeUpFromDock = remember(onAgeUp, activeTourStep, onDismissTourStep) {
        {
            if (activeTourStep == GuidedTourStep.AGE_UP) {
                onDismissTourStep(OnboardingTips.TOUR_AGE_UP)
            }
            selectedTabOrdinal = MainTab.LIFE.ordinal
            onAgeUp()
        }
    }

    LaunchedEffect(incarcerated, selectedTab) {
        if (selectedTab in disabledTabs) {
            selectedTabOrdinal = MainTab.LIFE.ordinal
        }
        if (incarcerated && showSimuSheet) {
            showSimuSheet = false
        }
    }

    val snackbarHostState = rememberFamilySnackbarHostState()
    val prisonBackground = if (incarcerated) MaishaKitTheme.tokens.surfaceElevated else MaterialTheme.colorScheme.background

    LaunchedEffect(uiState.lifePulseMessage) {
        uiState.lifePulseMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onLifePulseMessageDismissed()
        }
    }

    LaunchedEffect(uiState.weeklyChallengeClaimSuccessMessage) {
        uiState.weeklyChallengeClaimSuccessMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onWeeklyChallengeClaimSuccessDismissed()
        }
    }

    LaunchedEffect(uiState.doubleLifeActionMessage) {
        uiState.doubleLifeActionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onDismissDoubleLifeMessage()
        }
    }

    LaunchedEffect(uiState.socialEcosystemMessage) {
        uiState.socialEcosystemMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onDismissSocialEcosystemMessage()
        }
    }

    if (showDossierSheet) {
        val wardrobeActions = LocalLifeWardrobeActions.current
        CharacterDossierSheet(
            character = character,
            netWorth = uiState.netWorth,
            equippedFrameId = uiState.equippedFrameId,
            unlockedFrameIds = uiState.unlockedFrameIds,
            onSelectOutfitPreset = wardrobeActions.onSelectOutfitPreset,
            onSelectFrameAndPlate = wardrobeActions.onSelectFrameAndPlate,
            onDismiss = onDismissDossierSheet
        )
    }

    if (showFinancialBreakdown) {
        FinancialBreakdownSheet(
            character = character,
            netWorth = uiState.netWorth,
            projectedCashFlow = uiState.projectedCashFlow,
            onDismiss = onDismissFinancialSheet
        )
    }

    selectedWorldHeadline?.let { headline ->
        WorldHeadlineDetailSheet(
            headline = headline,
            onDismiss = { selectedWorldHeadline = null }
        )
    }

    if (showSimuSheet && SimuHubHelper.isSimuAvailable(character)) {
        SimuSheet(
            uiState = uiState,
            onDismiss = onDismissSimuSheet,
            onDepositCountryInstrument = onDepositCountryInstrument,
            onWithdrawCountryInstrument = onWithdrawCountryInstrument,
            onRepayCreditLine = onRepayCreditLine,
            onRepayStudentLoan = onRepayStudentLoan,
            onSendRemittance = onSendRemittance,
            onCreateSocialAccount = onCreateSocialAccount,
            onPostSocialContent = onPostSocialContent,
            onBrandSponsorship = onBrandSponsorship,
            onCreatorCollab = onCreatorCollab,
            onDigitalDetox = onDigitalDetox,
            onMonetizeSocialAds = onMonetizeSocialAccount,
            onHandleSocialDrama = onHandleSocialDrama,
            onTrainTalent = onTrainTalent,
            onSignEndorsement = onSignEndorsement,
            onDropEndorsement = onDropEndorsement,
            onLeaveCareerTrack = onLeaveCareerTrack,
            onStartCareerTrack = onStartCareerTrack,
            onPracticeCareerTrack = onPracticeCareerTrack,
            onFindDate = onFindDate,
            onStartDating = onStartDating,
            onApplyForJob = onApplyForJob,
            onStartJobInterview = onStartJobInterview,
            onAnswerJobInterview = onAnswerJobInterview,
            onDismissJobInterview = onDismissJobInterview,
            onWorkPartTime = onWorkPartTime,
            onExecuteSideHustle = onExecuteSideHustle,
            onQuitPartTimeJob = onQuitPartTimeJob,
            onRestStudentEnergy = onRestStudentEnergy,
            onSelectWorldHeadline = { selectedWorldHeadline = it },
            onFamilyMemberSelected = { person ->
                showSimuSheet = false
                selectedTabOrdinal = MainTab.FAMILY.ordinal
                onFamilyMemberSelected(person)
            },
            onFamilyInteraction = onFamilyInteraction
        )
    }

    if (showQuestsSheet) {
        val questsImm = remember(uiState.yearQuests) { uiState.yearQuests.toImmutableList() }
        val questProgressImm = remember(uiState.yearQuestProgress) { uiState.yearQuestProgress.toImmutableList() }
        val bucketImm = remember(character.bucketList) { character.bucketList.toImmutableList() }
        YearQuestsSheet(
            quests = questsImm,
            progress = questProgressImm,
            weeklyChallenge = uiState.weeklyChallenge,
            weeklyChallengeCompleted = uiState.weeklyChallengeCompleted,
            countryCode = character.countryCode,
            bucketList = bucketImm,
            onDismiss = onDismissQuestsSheet
        )
    }

    if (uiState.showWeeklyChallengeSheet) {
        uiState.weeklyChallengeProgress?.let { progress ->
            WeeklyChallengeSheet(
                progress = progress,
                countryCode = character.countryCode,
                onClaim = onClaimWeeklyChallenge,
                onDismiss = onDismissWeeklyChallenge
            )
        }
    }

    uiState.activeExamFocusChallenge?.let { challenge ->
        ExamFocusDialog(
            challenge = challenge,
            onResolve = onResolveExamFocus,
            onDismiss = onDismissExamFocus
        )
    }

    uiState.activeCrimePushLuck?.let { session ->
        CrimePushLuckSheet(
            session = session,
            countryCode = character.countryCode,
            onAction = onPushLuckStep,
            onDismiss = onDismissCrimePushLuck,
            showTutorial = uiState.tipsLoaded && MomentKind.HEIST_NERVE.tipId !in uiState.seenTipIds,
            onTutorialSeen = { onMarkMomentTutorialSeen(MomentKind.HEIST_NERVE) },
            onPushWithNerve = onPushLuckWithNerve,
            onAutoResolve = onAutoResolveCrimePushLuck
        )
    }

    uiState.activeMoment?.let { moment ->
        MomentHost(
            moment = moment,
            showTutorial = uiState.tipsLoaded && moment.kind.tipId !in uiState.seenTipIds,
            countryCode = character.countryCode,
            onComplete = onCompleteMoment,
            onAutoResolve = onAutoResolveMoment,
            onSkip = onSkipMoment,
            onTutorialSeen = { onMarkMomentTutorialSeen(moment.kind) }
        )
    }

    uiState.activeNegotiation?.let { challenge ->
        NegotiationDialog(
            challenge = challenge,
            onResolve = onResolveNegotiation,
            onDismiss = onDismissNegotiation
        )
    }

    uiState.activePrisonBreak?.let { session ->
        com.maisha.game.ui.components.PrisonBreakGridDialog(
            session = session,
            onStep = onStepPrisonBreak,
            onDismiss = onDismissPrisonBreak
        )
    }

    if (uiState.showDoubleLifeSheet) {
        DoubleLifeSheet(
            character = character,
            onAdoptSecret = onAdoptSecretIdentity,
            onPlantAlibi = onPlantDoubleLifeAlibi,
            onScrubTracks = onScrubDoubleLifeTracks,
            onExploitSecret = onExploitDoubleLife,
            onComeClean = onComeCleanDoubleLife,
            onDismiss = onDismissDoubleLifeSheet
        )
    }

    uiState.activeSecretConfrontation?.let { confrontation ->
        SecretConfrontationDialog(
            confrontation = confrontation,
            countryCode = character.countryCode,
            onChoice = onResolveSecretConfrontation,
            onDismiss = onDismissSecretConfrontation
        )
    }

    uiState.activeRoutineDilemma?.let { dilemma ->
        RoutineDilemmaDialog(
            dilemma = dilemma,
            interpolatedPrompt = uiState.routineDilemmaPrompt ?: dilemma.promptTemplate,
            onChoiceSelected = onResolveRoutineDilemma,
            onDismiss = onDismissRoutineDilemma
        )
    }

    val eventActive = uiState.currentEvent != null
    val isCriticalHealth = character.stats.health < 25 || incarcerated
    val isPositiveWindfall = uiState.currentCelebration != null || uiState.currentAchievementDialog != null

    val isStudentOrHustling = character.career.activePartTimeJob != null ||
        character.career.energyLevel < 100 ||
        character.education.stage == SchoolStage.UNIVERSITY

    val activeEnergy = if (isStudentOrHustling) character.career.energyLevel else null
    val activeStress = if (activeEnergy == null && character.career.currentJob != null) {
        kotlin.math.round(character.career.stress).toInt()
    } else null

    inspectedStat?.let { stat ->
        StatHistorySheet(
            character = character,
            statType = stat,
            activeEnergy = activeEnergy,
            activeStress = activeStress,
            onOpenDossier = {
                inspectedStat = null
                onOpenDossierSheet()
            },
            onDismiss = { inspectedStat = null }
        )
    }

    val kitTokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    var settledAge by rememberSaveable { mutableIntStateOf(character.age) }
    var ageUpSequenceActive by remember { mutableStateOf(false) }
    var ageUpSkipped by remember { mutableStateOf(false) }
    val isAwaitingRecapDelay = !reducedMotion && !ageUpSkipped && character.age == settledAge + 1
    val ageUpRecapVisible = !isAwaitingRecapDelay

    LaunchedEffect(character.age, reducedMotion) {
        val steppedUp = character.age == settledAge + 1
        if (!steppedUp || reducedMotion) {
            settledAge = character.age
            ageUpSequenceActive = false
            ageUpSkipped = false
        } else {
            ageUpSkipped = false
            ageUpSequenceActive = true
            delay(300L)
            settledAge = character.age
            delay(MaishaMotion.AGE_UP_MAX_DURATION_MS - 300L)
            ageUpSequenceActive = false
        }
    }
    val screenBackground = if (incarcerated) {
        lerp(kitTokens.canvas, kitTokens.danger.container, 0.35f)
    } else {
        kitTokens.canvas
    }
    val density = LocalDensity.current
    val compactHeroMaxHeight = compactHeroMaxHeightForFontScale(density.fontScale)
    val heroMaxHeightPx = with(density) { compactHeroMaxHeight.toPx() }
    var heroOffsetPx by rememberSaveable(character.age) { mutableFloatStateOf(0f) }
    val collapseFraction by remember(heroMaxHeightPx) {
        derivedStateOf {
            if (heroMaxHeightPx <= 0f) 0f
            else (-heroOffsetPx / heroMaxHeightPx).coerceIn(0f, 1f)
        }
    }
    val heroCurrentHeightDp = with(density) {
        (heroMaxHeightPx + heroOffsetPx).coerceIn(0f, heroMaxHeightPx).toDp()
    }
    val expandScope = rememberCoroutineScope()
    val onExpandHero: () -> Unit = remember(heroMaxHeightPx, reducedMotion) {
        {
            if (reducedMotion) {
                heroOffsetPx = 0f
            } else {
                expandScope.launch {
                    animate(heroOffsetPx, 0f) { v, _ -> heroOffsetPx = v }
                }
            }
        }
    }
    val onCollapseHero: () -> Unit = remember(heroMaxHeightPx) {
        { heroOffsetPx = -heroMaxHeightPx }
    }
    val heroNestedScrollConnection = remember(heroMaxHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f) {
                    val prev = heroOffsetPx
                    val next = (prev + delta).coerceIn(-heroMaxHeightPx, 0f)
                    val consumed = next - prev
                    heroOffsetPx = next
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                if (delta > 0f) {
                    val prev = heroOffsetPx
                    val next = (prev + delta).coerceIn(-heroMaxHeightPx, 0f)
                    val nowConsumed = next - prev
                    heroOffsetPx = next
                    return Offset(0f, nowConsumed)
                }
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(screenBackground)
            .pointerInput(ageUpSequenceActive) {
                if (!ageUpSequenceActive) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    ageUpSkipped = true
                    settledAge = character.age
                    ageUpSequenceActive = false
                }
            }
    ) {
        val isWideLayout = maxWidth >= 600.dp
        val pendingDeltasImm = remember(uiState.pendingStatDeltas) { uiState.pendingStatDeltas.toImmutableList() }
        val tabBadges = remember(character, uiState.projectedCashFlow.netCashFlow) {
            computeTabActionCounts(character, uiState.projectedCashFlow.netCashFlow)
        }
        val yearRing = remember(character, uiState.yearQuests, uiState.yearQuestProgress) {
            computeYearRingProgress(
                character = character,
                yearQuests = uiState.yearQuests,
                yearQuestProgress = uiState.yearQuestProgress
            )
        }
        var feedScrollPx by remember(selectedTab, character.age) { mutableFloatStateOf(0f) }
        val topBarElevationScrollConnection = remember(selectedTab, character.age) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    feedScrollPx = (feedScrollPx - consumed.y).coerceAtLeast(0f)
                    return Offset.Zero
                }
            }
        }
        val simuBadges = remember(
            character,
            uiState.projectedCashFlow,
            uiState.datingProspects,
            uiState.eligibleJobs
        ) {
            SimuHubHelper.computeSimuBadges(character, uiState)
        }
        val showMiniOrbsInTopBar by remember(selectedTab, isWideLayout) {
            derivedStateOf {
                if (isWideLayout) {
                    selectedTab != MainTab.LIFE
                } else {
                    selectedTab != MainTab.LIFE || collapseFraction >= 0.5f
                }
            }
        }
        val useGlassEffects = LocalPerformanceTier.current == PerformanceTier.HIGH
        val hazeState = if (useGlassEffects) remember { HazeState() } else null
        Scaffold(
            modifier = Modifier.semantics { isTraversalGroup = true },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = screenBackground,
            snackbarHost = {},
            topBar = {
                LifeTopBar(
                    character = character,
                    expression = uiState.headerExpression,
                    showMiniOrbs = showMiniOrbsInTopBar,
                    activeEnergy = activeEnergy,
                    activeStress = activeStress,
                    pendingDeltas = pendingDeltasImm,
                    onDeltaFinished = onStatDeltaFinished,
                    onViewCharacterStats = onOpenDossierSheet,
                    onExpandFinances = onOpenFinancialSheet,
                    onOpenSettings = onOpenSettings,
                    onExpandHero = if (!isWideLayout && selectedTab == MainTab.LIFE) onExpandHero else null,
                    simuBadgeCount = simuBadges.total,
                    onOpenSimu = onOpenSimuSheet,
                    frameId = uiState.equippedFrameId,
                    scrollOffsetPx = if (selectedTab == MainTab.LIFE) {
                        maxOf(feedScrollPx, -heroOffsetPx)
                    } else {
                        feedScrollPx
                    },
                    hazeState = hazeState,
                    modifier = Modifier.semantics { traversalIndex = 0f }
                )
            },
            bottomBar = {
                if (!isWideLayout && !eventActive) {
                    val dockModifier = Modifier
                        .fillMaxWidth()
                        .semantics { traversalIndex = 3f }
                        .then(
                            if (hazeState != null) {
                                Modifier.hazeEffect(
                                    state = hazeState,
                                    style = HazeMaterials.thin(containerColor = kitTokens.surface)
                                )
                            } else {
                                Modifier
                            }
                        )
                    ActionDockWithCenterAge(
                        selectedTab = selectedTab,
                        onTabSelected = onSelectTab,
                        onAgeUp = onAgeUpFromDock,
                        ageUpEnabled = character.alive &&
                            !uiState.isAgingUp &&
                            !character.criminalRecord.awaitingTrial,
                        isAgingUp = uiState.isAgingUp,
                        currentAge = character.age,
                        disabledTabs = disabledTabs,
                        tabBadges = tabBadges,
                        showTopBorder = true,
                        containerColor = kitTokens.surface.copy(alpha = if (hazeState != null) 0.90f else 0.98f),
                        yearCompletedSegments = yearRing.completedSegments,
                        yearTotalSegments = yearRing.totalSegments,
                        modifier = dockModifier
                    )
                }
            }
        ) { innerPadding ->
            val tabContent = @Composable {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        NavAnimations.sharedAxisTabTransition(
                            direction = targetState.ordinal - initialState.ordinal,
                            reducedMotion = reducedMotion
                        )
                    },
                    label = "mainTabSharedAxis"
                ) { tab ->
                    when (tab) {
                    MainTab.LIFE -> LifeTabContent(
                        character = character,
                        uiState = uiState,
                        netWorth = uiState.netWorth,
                        activeEnergy = activeEnergy,
                        activeStress = activeStress,
                        isWideLayout = isWideLayout,
                        heroHeightDp = heroCurrentHeightDp,
                        collapseFraction = collapseFraction,
                        heroNestedScrollConnection = heroNestedScrollConnection,
                        onExpandHero = onExpandHero,
                        onCollapseHero = onCollapseHero,
                        onAgeUp = onAgeUp,
                        onViewCharacterStats = onOpenDossierSheet,
                        onOpenSettings = onOpenSettings,
                        onOpenWeeklyChallenge = onOpenWeeklyChallenge,
                        onExploreChildhoodAptitude = onExploreChildhoodAptitude,
                        onMingleWithSchoolClique = onMingleWithSchoolClique,
                        onRequestCurfewExtension = onRequestCurfewExtension,
                        onWorkPipDeliverable = onWorkPipDeliverable,
                        onStatDeltaFinished = onStatDeltaFinished,
                        onYearRecapDismissed = onYearRecapDismissed,
                        onDismissYearQuestsTip = onDismissYearQuestsTip,
                        onTabSelected = onSelectTab,
                        onOpenQuests = onOpenQuestsSheet,
                        onExpandFinances = onOpenFinancialSheet,
                        onInspectStat = { inspectedStat = it },
                        onSelectWorldHeadline = { selectedWorldHeadline = it },
                        showStatOrbsCoachMark = activeTourStep == GuidedTourStep.STAT_ORBS,
                        onDismissStatOrbsCoachMark = { onDismissTourStep(OnboardingTips.TOUR_STAT_ORBS) },
                        onSkipGuidedTour = onSkipGuidedTour,
                        ageUpRecapVisible = ageUpRecapVisible,
                        skipAgeUpAnimation = ageUpSkipped,
                        onFeedAtTop = { feedScrollPx = 0f },
                        modifier = Modifier.fillMaxSize()
                    )
            MainTab.FAMILY -> FamilyScreen(
                character = character,
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onMemberClick = onFamilyMemberSelected,
                onMemberDismiss = onFamilyMemberDismissed,
                onPetClick = onPetSelected,
                onPetDismiss = onPetDismissed,
                onPetCare = onPetCare,
                onInteraction = onFamilyInteraction,
                onMessageDismissed = onFamilyInteractionMessageDismissed,
                onFindDate = onFindDate,
                onSeekFriendship = onSeekFriendship,
                onDismissDatingProspects = onDismissDatingProspects,
                onStartDating = onStartDating,
                onMakeExclusive = onMakeExclusive,
                onPropose = onPropose,
                onProposeWithPrenup = onProposeWithPrenup,
                onBreakUp = onBreakUp,
                onHaveChild = onHaveChild,
                onRelationshipMessageDismissed = onRelationshipMessageDismissed,
                onDismissFamilyDatingTip = onDismissFamilyDatingTip,
                onDismissFamilyDetailTip = onDismissFamilyDetailTip,
                onThrowParty = onThrowParty,
                onResolveFeudAction = onResolveFeudAction,
                onCallInBenefactorFavor = onCallInBenefactorFavor,
                onReconcileRivalry = onReconcileRivalry,
                onOpenAncestry = onOpenAncestry,
                modifier = Modifier.fillMaxSize()
            )
            MainTab.CAREER -> CareerScreen(
                character = character,
                eligibleJobs = uiState.eligibleJobs,
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onApplyForJob = onApplyForJob,
                onQuitJob = onQuitJob,
                onRetire = onRetire,
                retirementPensionEstimate = retirementPensionEstimate,
                onDropOut = onDropOut,
                onStartBusiness = onStartBusiness,
                onSellBusiness = onSellBusiness,
                investmentTiers = businessInvestmentTiers,
                onLaunchCampaign = onLaunchCampaign,
                onPassTaxPolicy = onPassTaxPolicy,
                onSetWorkEffort = onSetWorkEffort,
                onOfficeAction = onOfficeAction,
                onSetStudyEffort = onSetStudyEffort,
                onSyncExamSchedule = onSyncExamSchedule,
                onJoinSchoolClub = onJoinSchoolClub,
                onPerformClubActivity = onPerformClubActivity,
                onClaimClubMajorEvent = onClaimClubMajorEvent,
                onHostClubFundraiser = onHostClubFundraiser,
                onChallengeRivalSchool = onChallengeRivalSchool,
                onLeaveSchoolClub = onLeaveSchoolClub,
                onPerformSchoolActivity = onPerformSchoolActivity,
                onSchoolPersonInteraction = onSchoolPersonInteraction,
                onWorkplaceAction = onWorkplaceAction,
                onResolveExpulsionHearing = onResolveExpulsionHearing,
                onServeDetention = onServeDetention,
                onApologizeToPrincipal = onApologizeToPrincipal,
                onExamPrepChoice = onExamPrepChoice,
                onEnrollInUniversity = onEnrollInUniversity,
                onCampusJob = onCampusJob,
                onInternship = onUniversityInternship,
                onRepayStudentLoan = onRepayStudentLoan,
                onCampusMixer = onCampusMixer,
                onProfessorOfficeHours = onProfessorOfficeHours,
                onExamAllNighter = onExamAllNighter,
                onCampusRivalryPrank = onCampusRivalryPrank,
                onStartCareerTrack = onStartCareerTrack,
                onPracticeCareerTrack = onPracticeCareerTrack,
                onTrainTalent = onTrainTalent,
                onSignEndorsement = onSignEndorsement,
                onDropEndorsement = onDropEndorsement,
                onLeaveCareerTrack = onLeaveCareerTrack,
                onWorkPartTime = onWorkPartTime,
                onExecuteSideHustle = onExecuteSideHustle,
                onQuitPartTimeJob = onQuitPartTimeJob,
                onRestStudentEnergy = onRestStudentEnergy,
                onWorkPipDeliverable = onWorkPipDeliverable,
                onRebutPipWithHR = onRebutPipWithHR,
                onLeadClubStrategy = onLeadClubStrategy,
                onMentorClubJunior = onMentorClubJunior,
                onExploreChildhoodAptitude = onExploreChildhoodAptitude,
                onPracticePassion = onPracticePassion,
                onJoinSchoolClique = onJoinSchoolClique,
                onMingleWithSchoolClique = onMingleWithSchoolClique,
                onRequestCurfewExtension = onRequestCurfewExtension,
                onTriggerExamFocusCheck = onTriggerExamFocusCheck,
                onStartJobInterview = onStartJobInterview,
                onAnswerJobInterview = onAnswerJobInterview,
                onDismissJobInterview = onDismissJobInterview,
                onLaunchProductService = onLaunchProductService,
                onScaleExpandBusiness = onScaleExpandBusiness,
                onPivotBusiness = onPivotBusiness,
                onRaiseCapital = onRaiseCapital,
                onLiquidateBusiness = onLiquidateBusiness,
                onHireFamilyIntoBusiness = onHireFamilyIntoBusiness,
                onTakeLicenseExam = onTakeLicenseExam,
                onEarnAdultSecondaryDiploma = onEarnAdultSecondaryDiploma,
                onEarnTradeCertificate = onEarnTradeCertificate,
                onStartCampaignRun = onStartCampaignRun,
                onHoldCampaignRally = onHoldCampaignRally,
                onFundraiseCampaign = onFundraiseCampaign,
                onResolveElection = onResolveElection,
                onDeliverStateAddress = onDeliverStateAddress,
                onEnactSignatureReform = onEnactSignatureReform,
                onHandlePoliticalScandal = onHandlePoliticalScandal,
                onResignPoliticalOffice = onResignPoliticalOffice,
                onCreateSocialAccount = onCreateSocialAccount,
                onPostSocialContent = onPostSocialContent,
                onBrandSponsorship = onBrandSponsorship,
                onCreatorCollab = onCreatorCollab,
                onDigitalDetox = onDigitalDetox,
                onMonetizeSocialAds = onMonetizeSocialAccount,
                onHandleSocialDrama = onHandleSocialDrama,
                onCareerMessageDismissed = onCareerMessageDismissed,
                modifier = Modifier.fillMaxSize()
            )
            MainTab.ASSETS -> AssetsScreen(
                character = character,
                netWorth = uiState.netWorth,
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onPurchaseAsset = onPurchaseAsset,
                onSelectShopAssetPaint = onSelectShopAssetPaint,
                onPurchaseWithMortgage = onPurchaseWithMortgage,
                onSellAsset = onSellAsset,
                onRepairAsset = onRepairAsset,
                onRenovateAsset = onRenovateAsset,
                onRentOutProperty = onRentOutProperty,
                onEvictTenant = onEvictTenant,
                onDesignateFamilyEstate = onDesignateFamilyEstate,
                onSaveWill = onSaveWill,
                willBeneficiaries = willBeneficiaries,
                onInvestFunds = onInvestFunds,
                onWithdrawFunds = onWithdrawFunds,
                onDepositSavings = onDepositSavings,
                onWithdrawSavings = onWithdrawSavings,
                onSetLivingStandard = onSetLivingStandard,
                onSetPortfolioStrategy = onSetPortfolioStrategy,
                onSetPortfolioAllocation = onSetPortfolioAllocation,
                onAssetsMessageDismissed = onAssetsMessageDismissed,
                onDismissAssetsMarketsTip = onDismissAssetsMarketsTip,
                onPerformLeisure = onPerformLeisure,
                onPayMortgage = onPayMortgage,
                onPrepayMortgagePrincipal = onPrepayMortgagePrincipal,
                onRepayStudentLoan = onRepayStudentLoan,
                onDrawCreditLine = onDrawCreditLine,
                onRepayCreditLine = onRepayCreditLine,
                onDeclareBankruptcy = onDeclareBankruptcy,
                onDepositJuniorTrust = onDepositJuniorTrust,
                onServiceAsset = onServiceAsset,
                billingProducts = uiState.billingProducts,
                isBillingConnected = uiState.billingConnected,
                isBillingAvailable = uiState.billingAvailable,
                isAdFree = uiState.isAdFree,
                isCreatorPass = uiState.isCreatorPass,
                onPurchaseProduct = onPurchaseProduct,
                onDepositCountryInstrument = onDepositCountryInstrument,
                onWithdrawCountryInstrument = onWithdrawCountryInstrument,
                onSendRemittance = onSendRemittance,
                carMakeCatalog = carMakeCatalog,
                streetCatalog = streetCatalog,
                modifier = Modifier.fillMaxSize()
            )
            MainTab.ACTIONS -> ActionsScreen(
                character = character,
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onAttemptCrime = onAttemptCrime,
                onAttemptTargetedCrime = onAttemptTargetedCrime,
                onCaseCrimeTarget = onCaseCrimeTarget,
                onLayLowCrime = onLayLowCrime,
                onBribeInformantCrime = onBribeInformantCrime,
                onVisitDoctor = onVisitDoctor,
                onSetLifestyleOption = onSetLifestyleOption,
                onExecuteSideHustle = onExecuteSideHustle,
                onAdoptPet = onAdoptPet,
                onCreateSocialAccount = onCreateSocialAccount,
                onPostSocialContent = onPostSocialContent,
                onMonetizeSocialAccount = onMonetizeSocialAccount,
                onPracticeSkill = onPracticeSkill,
                onShowcaseSkill = onShowcaseSkill,
                onAdoptBucketGoal = onAdoptBucketGoal,
                onTakeMasterclass = onTakeMasterclass,
                onRenewVisa = onRenewVisa,
                onApplyForCitizenship = onApplyForCitizenship,
                onTakeDrivingTest = onTakeDrivingTest,
                onRelocateToCountry = onRelocateToCountry,
                onVolunteer = onVolunteer,
                onDonateToCharity = onDonateToCharity,
                donationTiers = donationTiers,
                onPerformLeisure = onPerformLeisure,
                onPerformStudySession = onPerformStudySession,
                onPerformPrisonActivity = onPerformPrisonActivity,
                onAdoptChild = onAdoptChild,
                onRequestExpungement = onRequestExpungement,
                onWorkPartTime = onWorkPartTime,
                onQuitPartTimeJob = onQuitPartTimeJob,
                onRestStudentEnergy = onRestStudentEnergy,
                onTrainTalent = onTrainTalent,
                onSignEndorsement = onSignEndorsement,
                onDropEndorsement = onDropEndorsement,
                onOpenDoubleLife = onOpenDoubleLifeSheet,
                onCommuteTransit = onCommuteTransit,
                onActionMessageDismissed = onActionMessageDismissed,
                onDismissLeisureTip = onDismissLeisureTip,
                modifier = Modifier.fillMaxSize()
            )
            }
        }
    }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(topBarElevationScrollConnection)
                .then(if (hazeState != null) Modifier.hazeSource(state = hazeState) else Modifier)
        ) {
            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LeftNavRail(
                        selectedTab = selectedTab,
                        onTabSelected = onSelectTab,
                        disabledTabs = disabledTabs,
                        tabBadges = tabBadges,
                        onAgeUp = onAgeUpFromDock,
                        ageUpEnabled = character.alive &&
                            !uiState.isAgingUp &&
                            uiState.currentEvent == null &&
                            !character.criminalRecord.awaitingTrial,
                        isAgingUp = uiState.isAgingUp,
                        currentAge = character.age,
                        yearCompletedSegments = yearRing.completedSegments,
                        yearTotalSegments = yearRing.totalSegments,
                        modifier = Modifier.semantics { traversalIndex = 3f }
                    )

                    if (selectedTab == MainTab.LIFE) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            WideLifeHeroPane(
                                character = character,
                                netWorth = uiState.netWorth,
                                expression = uiState.headerExpression,
                                activeEnergy = activeEnergy,
                                activeStress = activeStress,
                                pendingDeltas = pendingDeltasImm,
                                onDeltaFinished = onStatDeltaFinished,
                                onOpenDossier = onOpenDossierSheet,
                                onExpandFinances = onOpenFinancialSheet,
                                onInspectStat = { inspectedStat = it },
                                skipAgeUpAnimation = ageUpSkipped,
                                frameId = uiState.equippedFrameId,
                                modifier = Modifier
                                    .weight(0.42f)
                                    .widthIn(min = 240.dp, max = 320.dp)
                                    .fillMaxHeight()
                                    .semantics { traversalIndex = 1f }
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                                    .semantics { traversalIndex = 2f }
                            ) {
                                tabContent()
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics { traversalIndex = 2f }
                        ) {
                            tabContent()
                        }
                    }
                }
            } else {
                tabContent()
            }

            GameNotificationHost(
                snackbarHostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (uiState.lastOutcomeNotice != null && uiState.currentEvent == null) 120.dp else 14.dp,
                        start = 14.dp,
                        end = 14.dp
                    )
                    .widthIn(max = 520.dp)
            )

            val outcomeNotice = uiState.lastOutcomeNotice
            if (outcomeNotice != null && uiState.currentEvent == null) {
                com.maisha.game.ui.components.OutcomeBanner(
                    notice = outcomeNotice,
                    onDismiss = { onOutcomeNoticeDismissed(outcomeNotice.id) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp, start = 14.dp, end = 14.dp)
                        .widthIn(max = 520.dp)
                )
            }

            if (activeTourStep == GuidedTourStep.AGE_UP || activeTourStep == GuidedTourStep.ACTIONS_TAB) {
                GuidedTourCoachCard(
                    step = activeTourStep,
                    onAdvance = { onDismissTourStep(activeTourStep.tipId) },
                    onSkipTour = onSkipGuidedTour,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .widthIn(max = 460.dp)
                )
            }
        }

        EdgeGlowOverlay(
            isPositiveWindfall = isPositiveWindfall,
            isCriticalWarning = isCriticalHealth
        )

        com.maisha.game.ui.theme.AgeUpKonfettiOverlay(
            currentAge = character.age,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (eventActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(kitTokens.scrim)
        )
    }
}
}

@Composable
private fun GameNotificationHost(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = modifier
    ) { data ->
        val isQuestOrChallenge = remember(data.visuals.message) {
            data.visuals.message.contains("quest", ignoreCase = true) ||
                data.visuals.message.contains("challenge", ignoreCase = true)
        }

        val tokens = MaishaKitTheme.tokens
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (tokens.isDark) tokens.surfaceElevated else com.maisha.game.ui.theme.MonumentPalettes.QuestBannerBg
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isQuestOrChallenge) tokens.heroGoldBadge.copy(alpha = 0.55f) else tokens.positive.accent.copy(alpha = 0.45f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { data.dismiss() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isQuestOrChallenge) MaishaKitTheme.tokens.heroGoldBadge.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isQuestOrChallenge) AppIcons.Achievements else AppIcons.NavActions,
                        contentDescription = null,
                        tint = if (isQuestOrChallenge) MaishaKitTheme.tokens.heroGoldBadge else com.maisha.game.ui.theme.MonumentPalettes.QuestBannerIcon,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val actionLabel = data.visuals.actionLabel
                if (actionLabel != null) {
                    TextButton(
                        onClick = { data.performAction() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.heroGoldBadge
                        )
                    }
                } else {
                    IconButton(
                        onClick = { data.dismiss() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.content_desc_dismiss_notification),
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
@Suppress("UNUSED_PARAMETER")
private fun LifeTabContent(
    character: Character,
    uiState: LifeUiState,
    netWorth: Int,
    activeEnergy: Int?,
    activeStress: Int?,
    isWideLayout: Boolean,
    heroHeightDp: Dp,
    collapseFraction: Float,
    heroNestedScrollConnection: NestedScrollConnection,
    onExpandHero: () -> Unit,
    onCollapseHero: () -> Unit,
    onAgeUp: () -> Unit,
    onViewCharacterStats: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenWeeklyChallenge: () -> Unit = {},
    onExploreChildhoodAptitude: (ChildhoodAptitude) -> Unit = {},
    onMingleWithSchoolClique: () -> Unit = {},
    onRequestCurfewExtension: () -> Unit = {},
    onWorkPipDeliverable: () -> Unit = {},
    onStatDeltaFinished: (Long) -> Unit,
    onYearRecapDismissed: () -> Unit,
    onDismissYearQuestsTip: () -> Unit = {},
    onTabSelected: (MainTab) -> Unit = {},
    onOpenQuests: () -> Unit = {},
    onExpandFinances: () -> Unit = {},
    onInspectStat: ((StatType) -> Unit)? = null,
    onSelectWorldHeadline: (WorldHeadline) -> Unit = {},
    showStatOrbsCoachMark: Boolean = false,
    onDismissStatOrbsCoachMark: () -> Unit = {},
    onSkipGuidedTour: () -> Unit = {},
    ageUpRecapVisible: Boolean = true,
    skipAgeUpAnimation: Boolean = false,
    onFeedAtTop: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val journalEntries = remember(character.eventLog) {
        character.eventLog.filterNot { it.startsWith("::DEATH:") }
    }
    var journalExpanded by rememberSaveable { mutableStateOf(false) }
    val visibleJournal = if (journalExpanded || journalEntries.size <= JOURNAL_VISIBLE_CAP) {
        journalEntries
    } else {
        journalEntries.take(JOURNAL_VISIBLE_CAP)
    }
    val hiddenJournalCount = (journalEntries.size - JOURNAL_VISIBLE_CAP).coerceAtLeast(0)

    val yearBlocks = remember(visibleJournal, character.age) {
        parseLifeYearBlocks(visibleJournal, character.age)
    }
    val allYearBlocks = remember(journalEntries, character.age) {
        parseLifeYearBlocks(journalEntries, character.age)
    }
    val jumpAges = remember(character.age, allYearBlocks) {
        if (character.age > 40 && allYearBlocks.size > 1) {
            computeJumpToAges(allYearBlocks)
        } else {
            persistentListOf()
        }
    }

    val listState = rememberLazyListState()
    val feedAtTop by remember(collapseFraction) {
        derivedStateOf {
            collapseFraction <= 0.01f &&
                listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0
        }
    }
    LaunchedEffect(feedAtTop) {
        if (feedAtTop) onFeedAtTop()
    }
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }
    val programmaticCollapse by remember(isWideLayout) {
        derivedStateOf { !isWideLayout && listState.firstVisibleItemIndex >= 2 }
    }
    LaunchedEffect(programmaticCollapse) {
        if (programmaticCollapse && collapseFraction < 1f) {
            onCollapseHero()
        }
    }

    val questsImm = remember(uiState.yearQuests) { uiState.yearQuests.toImmutableList() }
    val questProgressImm = remember(uiState.yearQuestProgress) { uiState.yearQuestProgress.toImmutableList() }
    val recapImm = remember(uiState.yearRecapLines) { uiState.yearRecapLines.toImmutableList() }
    val recapFactsImm = remember(uiState.yearRecapFacts) { uiState.yearRecapFacts.toImmutableList() }
    val pendingDeltasImm = remember(uiState.pendingStatDeltas) { uiState.pendingStatDeltas.toImmutableList() }
    val nonOrbDeltasImm = remember(uiState.pendingStatDeltas) {
        uiState.pendingStatDeltas.filter { it.type !in HERO_ORB_STAT_TYPES }.toImmutableList()
    }
    val activeGoal = remember(character.bucketList) {
        character.bucketList.firstOrNull { !it.completed }
    }
    val completedBucketCount = remember(character.bucketList) {
        character.bucketList.count { it.completed }
    }
    val totalBucketCount = character.bucketList.size

    var selectedJumpAge by remember { mutableStateOf<Int?>(null) }
    var pendingJumpAge by remember { mutableStateOf<Int?>(null) }

    val ageToHeaderIndex = remember(
        showStatOrbsCoachMark,
        recapImm,
        recapFactsImm,
        uiState.weeklyChallengeProgress,
        questsImm,
        activeGoal,
        totalBucketCount,
        character,
        uiState.projectedCashFlow.netCashFlow,
        jumpAges,
        yearBlocks
    ) {
        var idx = 1 // account for pinned top feed_top_anchor
        if (showStatOrbsCoachMark) idx++
        if (recapImm.isNotEmpty() || recapFactsImm.isNotEmpty()) idx++
        if (uiState.weeklyChallengeProgress != null || questsImm.isNotEmpty() || activeGoal != null || totalBucketCount > 0) idx++
        if (character.worldState.enabled && character.worldState.recentHeadlines.isNotEmpty()) idx++
        idx++ // this_year_priorities slot (keep conservative or mirror exact condition below)
        idx++ // story_feed_section_header
        if (jumpAges.isNotEmpty()) idx++
        val map = LinkedHashMap<Int, Int>(yearBlocks.size)
        for (b in yearBlocks) {
            map[b.age] = idx
            idx += 1 + b.entries.size
        }
        map
    }

    LaunchedEffect(character.age, recapImm.size, recapFactsImm.size, reducedMotion, skipAgeUpAnimation) {
        if (character.age > 0 || recapImm.isNotEmpty() || recapFactsImm.isNotEmpty() || character.eventLog.isNotEmpty()) {
            if (reducedMotion || skipAgeUpAnimation) {
                listState.scrollToItem(0)
            } else {
                listState.animateScrollToItem(0)
            }
        }
    }

    LaunchedEffect(pendingJumpAge, yearBlocks, journalExpanded) {
        val target = pendingJumpAge ?: return@LaunchedEffect
        val targetIndex = ageToHeaderIndex[target] ?: return@LaunchedEffect
        pendingJumpAge = null
        if (!isWideLayout) onCollapseHero()
        listState.animateScrollToItem(targetIndex)
    }

    val onOpenActionsTab = remember(onTabSelected) { { onTabSelected(MainTab.ACTIONS) } }
    val onExpandJournal = remember { { journalExpanded = true } }
    val onCollapseJournal = remember { { journalExpanded = false } }
    val onJumpToTop: () -> Unit = remember(coroutineScope, listState, onExpandHero, isWideLayout) {
        {
            selectedJumpAge = null
            if (!isWideLayout) onExpandHero()
            coroutineScope.launch { listState.animateScrollToItem(0) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .then(
                if (!isWideLayout) Modifier.nestedScroll(heroNestedScrollConnection)
                else Modifier
            )
    ) {
        if (!isWideLayout) {
            CompactLifeHeroScene(
                character = character,
                netWorth = netWorth,
                expression = uiState.headerExpression,
                activeEnergy = activeEnergy,
                activeStress = activeStress,
                pendingDeltas = pendingDeltasImm,
                onDeltaFinished = onStatDeltaFinished,
                heroHeightDp = heroHeightDp,
                collapseFraction = collapseFraction,
                onOpenDossier = onViewCharacterStats,
                onExpandFinances = onExpandFinances,
                onInspectStat = onInspectStat,
                skipAgeUpAnimation = skipAgeUpAnimation,
                frameId = uiState.equippedFrameId,
                modifier = Modifier.semantics { traversalIndex = 1f }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { traversalIndex = 2f }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp, start = 14.dp, end = 14.dp)
            ) {
                item(key = "feed_top_anchor") {
                    Spacer(modifier = Modifier.height(0.dp))
                }

                if (showStatOrbsCoachMark) {
                    item(key = "tour_stat_orbs_coach") {
                        GuidedTourCoachCard(
                            step = GuidedTourStep.STAT_ORBS,
                            onAdvance = onDismissStatOrbsCoachMark,
                            onSkipTour = onSkipGuidedTour,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                if (recapImm.isNotEmpty() || recapFactsImm.isNotEmpty()) {
                    item(key = "year_recap_top_card") {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = ageUpRecapVisible,
                            enter = if (reducedMotion || skipAgeUpAnimation) {
                                EnterTransition.None
                            } else {
                                slideInVertically(
                                    animationSpec = tween(
                                        durationMillis = MaishaMotion.DURATION_EMPHASIS_MS,
                                        easing = MaishaMotion.EasingEmphasized
                                    ),
                                    initialOffsetY = { -it / 3 }
                                ) + fadeIn(
                                    tween(
                                        durationMillis = MaishaMotion.DURATION_STANDARD_MS,
                                        easing = MaishaMotion.EasingStandard
                                    )
                                )
                            },
                            exit = ExitTransition.None
                        ) {
                            YearRecapFeedCard(
                                age = character.age,
                                countryCode = character.countryCode,
                                facts = recapFactsImm,
                                lines = recapImm,
                                onDismiss = onYearRecapDismissed,
                                skipAnimation = skipAgeUpAnimation,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }
                }

                if (uiState.weeklyChallengeProgress != null ||
                    questsImm.isNotEmpty() ||
                    activeGoal != null ||
                    totalBucketCount > 0
                ) {
                    item(key = "goals_rings_row") {
                        GoalsRingRow(
                            quests = questsImm,
                            progress = questProgressImm,
                            weeklyProgress = uiState.weeklyChallengeProgress,
                            activeGoal = activeGoal,
                            completedBucketCount = completedBucketCount,
                            totalBucketCount = totalBucketCount,
                            onOpenWeeklyChallenge = onOpenWeeklyChallenge,
                            onOpenQuests = onOpenQuests,
                            onOpenBucketList = onOpenActionsTab,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                if (character.worldState.enabled && character.worldState.recentHeadlines.isNotEmpty()) {
                    item(key = "world_headlines_row") {
                        WorldHeadlinesStrip(
                            headlines = character.worldState.recentHeadlines,
                            currentYear = character.currentCalendarYear(),
                            onSelectHeadline = onSelectWorldHeadline,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                item(key = "this_year_priorities") {
                    ThisYearPrioritySection(
                        character = character,
                        projectedNetCashFlow = uiState.projectedCashFlow.netCashFlow,
                        weeklyChallengeProgress = uiState.weeklyChallengeProgress,
                        onOpenWeeklyChallenge = onOpenWeeklyChallenge,
                        onExploreChildhoodAptitude = onExploreChildhoodAptitude,
                        onMingleWithSchoolClique = onMingleWithSchoolClique,
                        onRequestCurfewExtension = onRequestCurfewExtension,
                        onWorkPipDeliverable = onWorkPipDeliverable,
                        onViewCharacterStats = onViewCharacterStats,
                        onOpenTab = onTabSelected,
                        onExpandFinances = onExpandFinances,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                item(key = "story_feed_section_header") {
                    SectionHeader(
                        title = stringResource(R.string.life_story_feed_title),
                        icon = AppIcons.Sunrise,
                        tone = Tone.WARM,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                if (jumpAges.isNotEmpty()) {
                    item(key = "jump_to_age_row") {
                        JumpToAgeChipRow(
                            jumpAges = jumpAges,
                            selectedAge = selectedJumpAge,
                            onSelectAge = { ageTarget ->
                                selectedJumpAge = ageTarget
                                val alreadyVisible = yearBlocks.any { it.age == ageTarget }
                                if (!alreadyVisible && !journalExpanded) {
                                    pendingJumpAge = ageTarget
                                    journalExpanded = true
                                } else {
                                    val directIdx = ageToHeaderIndex[ageTarget]
                                    if (directIdx != null) {
                                        if (!isWideLayout) onCollapseHero()
                                        coroutineScope.launch { listState.animateScrollToItem(directIdx) }
                                    } else {
                                        pendingJumpAge = ageTarget
                                        journalExpanded = true
                                    }
                                }
                            },
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                if (journalEntries.isEmpty()) {
                    item(key = "empty_journal") {
                        com.maisha.game.ui.kit.EmptyState(
                            title = stringResource(R.string.life_story_feed_title),
                            body = stringResource(R.string.empty_event_log_life),
                            icon = AppIcons.Sunrise,
                            tone = Tone.WARM
                        )
                    }
                } else {
                    yearBlocks.forEachIndexed { blockIndex, block ->
                        val hasMilestone = block.entries.any {
                            it.category == EventLogCategory.MILESTONE || it.tone == EventLogTone.MILESTONE
                        }
                        stickyHeader(key = "header_${blockIndex}_${block.age}") {
                            YearChapterHeader(
                                age = block.age,
                                entryCount = block.entries.size,
                                hasMilestone = hasMilestone
                            )
                        }
                        itemsIndexed(
                            items = block.entries,
                            key = { idx, _ -> "entry_${blockIndex}_${block.age}_$idx" }
                        ) { idx, entry ->
                            YearStoryBubbleRow(
                                entry = entry,
                                yearHasMilestone = hasMilestone,
                                isLastInYear = idx == block.entries.lastIndex,
                                age = block.age
                            )
                        }
                    }

                    if (!journalExpanded && hiddenJournalCount > 0) {
                        item(key = "journal_show_earlier") {
                            LedgeButton(
                                text = pluralStringResource(R.plurals.btn_show_earlier_years, hiddenJournalCount, hiddenJournalCount),
                                onClick = onExpandJournal,
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.SMALL,
                                fillMaxWidth = true,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    } else if (journalExpanded && journalEntries.size > JOURNAL_VISIBLE_CAP) {
                        item(key = "journal_collapse_earlier") {
                            LedgeButton(
                                text = stringResource(R.string.btn_collapse_earlier_years),
                                onClick = onCollapseJournal,
                                variant = LedgeButtonVariant.GHOST,
                                size = LedgeButtonSize.SMALL,
                                fillMaxWidth = true,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                item(key = "journal_bottom_spacer") { Spacer(modifier = Modifier.height(6.dp)) }
            }

            if (showScrollToTop) {
                val scrollToTopDesc = stringResource(R.string.content_desc_scroll_to_top)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = tokens.surfaceElevated.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, tokens.brand.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .semantics { contentDescription = scrollToTopDesc }
                        .clickable(onClick = onJumpToTop)
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_back_to_top),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                    }
                }
            }

            FloatingStatChangeLayer(
                events = nonOrbDeltasImm,
                onEventFinished = onStatDeltaFinished,
                statLabel = { type ->
                    when (type) {
                        StatType.HEALTH -> stringResource(R.string.stat_health)
                        StatType.HAPPINESS -> stringResource(R.string.stat_happiness)
                        StatType.SMARTS -> stringResource(R.string.stat_smarts)
                        StatType.LOOKS -> stringResource(R.string.stat_looks)
                        StatType.MONEY -> stringResource(R.string.stat_money)
                        StatType.NET_WORTH -> stringResource(R.string.label_net_worth)
                        StatType.FOLLOWERS -> stringResource(R.string.stat_followers)
                        StatType.SKILL -> stringResource(R.string.stat_skill)
                        StatType.KARMA -> stringResource(R.string.stat_karma)
                        StatType.ENERGY -> stringResource(R.string.stat_energy)
                        StatType.STRESS -> stringResource(R.string.stat_stress)
                        else -> ""
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = MaishaSpacing.sm, end = MaishaSpacing.sm)
            )
        }
    }
}

private const val JOURNAL_VISIBLE_CAP = 30

private fun buildFinancialSparklineSeries(history: List<Int>, current: Int): ImmutableList<Float> {
    val series = history.map { it.toFloat() }.toMutableList()
    val currentF = current.toFloat()
    if (series.isEmpty() || series.last() != currentF) {
        series.add(currentF)
    }
    if (series.size == 1) {
        series.add(series.first())
    }
    return series.toImmutableList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinancialBreakdownSheet(
    character: Character,
    netWorth: Int,
    projectedCashFlow: com.maisha.game.data.model.AnnualCashFlow = character.finance.lastCashFlow,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val propertyVehiclesVal = remember(character.assets) {
        character.assets.sumOf { it.currentValue }
    }
    val businessVal = remember(character.businesses) {
        character.businesses.sumOf { it.valuation }
    }
    val mortgagesVal = remember(character.assets) {
        character.assets.sumOf { it.mortgageBalance }
    }
    val studentLoanVal = character.education.studentLoanBalance
    val annualSalary = character.career.currentJob?.baseSalary ?: 0
    val cashFlow = projectedCashFlow

    SheetScaffold(
        title = stringResource(R.string.hud_financial_breakdown_title),
        leadingIcon = AppIcons.NavAssets,
        tone = Tone.POSITIVE,
        context = MaishaContext.FINANCE,
        sheetState = sheetState,
        onDismiss = onDismiss
    ) {
            // Top Summary Cards: Cash on Hand & Net Worth
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaishaKitTheme.tokens.surfaceSunken,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldCash.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.hud_cash_on_hand),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        MoneyText(
                            amount = character.stats.money,
                            countryCode = character.countryCode,
                            style = TabularFigures.copy(fontSize = 15.sp),
                            usePositiveColor = character.stats.money >= 0
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val cashSeries = remember(character.yearSnapshots, character.stats.money) {
                            buildFinancialSparklineSeries(
                                history = character.yearSnapshots.map { it.cash },
                                current = character.stats.money
                            )
                        }
                        MaishaSparkline(
                            values = cashSeries,
                            tone = if (character.stats.money >= 0) Tone.POSITIVE else Tone.DANGER,
                            modifier = Modifier.fillMaxWidth(),
                            height = 24.dp,
                            contentDescriptionText = null
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaishaKitTheme.tokens.surfaceSunken,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.hud_net_worth),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        MoneyText(
                            amount = netWorth,
                            countryCode = character.countryCode,
                            style = TabularFigures.copy(fontSize = 15.sp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val netWorthSeries = remember(character.yearSnapshots, netWorth) {
                            buildFinancialSparklineSeries(
                                history = character.yearSnapshots.map { it.netWorth },
                                current = netWorth
                            )
                        }
                        MaishaSparkline(
                            values = netWorthSeries,
                            tone = if (netWorth >= 0) Tone.BRAND else Tone.DANGER,
                            modifier = Modifier.fillMaxWidth(),
                            height = 24.dp,
                            contentDescriptionText = null
                        )
                    }
                }
            }

            HorizontalDivider(color = MaishaKitTheme.tokens.hairline, thickness = 1.dp)

            // Assets Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FinancialBreakdownRow(
                    label = stringResource(R.string.hud_assets_val),
                    amount = propertyVehiclesVal,
                    countryCode = character.countryCode
                )
                if (businessVal > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_business_val),
                        amount = businessVal,
                        countryCode = character.countryCode
                    )
                }
                if (character.savingsBalance > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_savings_val),
                        amount = character.savingsBalance,
                        countryCode = character.countryCode
                    )
                }
                if (character.investmentPortfolioValue > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_portfolio_val),
                        amount = character.investmentPortfolioValue,
                        countryCode = character.countryCode
                    )
                }
            }

            // Liabilities Section (if any)
            if (mortgagesVal > 0 || studentLoanVal > 0) {
                HorizontalDivider(color = MaishaKitTheme.tokens.hairline, thickness = 1.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mortgagesVal > 0) {
                        FinancialBreakdownRow(
                            label = stringResource(R.string.hud_mortgage_val),
                            amount = -mortgagesVal,
                            countryCode = character.countryCode
                        )
                    }
                    if (studentLoanVal > 0) {
                        FinancialBreakdownRow(
                            label = stringResource(R.string.hud_student_loan_val),
                            amount = -studentLoanVal,
                            countryCode = character.countryCode
                        )
                    }
                }
            }

            HorizontalDivider(color = MaishaKitTheme.tokens.hairline, thickness = 1.dp)

            // Annual Cashflow Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FinancialBreakdownRow(
                    label = stringResource(R.string.hud_annual_salary),
                    amount = annualSalary,
                    countryCode = character.countryCode,
                    usePositiveColor = annualSalary > 0
                )
                if (cashFlow.totalDeductions > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_annual_expenses),
                        amount = -cashFlow.totalDeductions,
                        countryCode = character.countryCode
                    )
                }
                if (cashFlow.netCashFlow != 0) {
                    val isPositive = cashFlow.netCashFlow > 0
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_net_cashflow),
                        amount = cashFlow.netCashFlow,
                        countryCode = character.countryCode,
                        showPositiveSign = true,
                        usePositiveColor = isPositive
                    )
                }
            }
        }
}

@Composable
private fun FinancialBreakdownRow(
    label: String,
    amount: Int,
    countryCode: String,
    showPositiveSign: Boolean = false,
    usePositiveColor: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaishaKitTheme.tokens.inkSecondary
        )
        MoneyText(
            amount = amount,
            countryCode = countryCode,
            style = TabularFigures.copy(fontSize = 13.sp),
            showPositiveSign = showPositiveSign,
            usePositiveColor = usePositiveColor,
            enableSparkle = false
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearQuestsSheet(
    quests: ImmutableList<YearQuest>,
    progress: ImmutableList<YearQuestProgress>,
    countryCode: String,
    bucketList: ImmutableList<BucketGoal> = persistentListOf(),
    weeklyChallenge: com.maisha.game.domain.WeeklyChallenge? = null,
    weeklyChallengeCompleted: Boolean = false,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SheetScaffold(
        title = stringResource(R.string.section_year_quests),
        subtitle = "${progress.count { it.completed }}/${quests.size}",
        leadingIcon = AppIcons.Achievements,
        tone = Tone.WARM,
        context = MaishaContext.LEGACY,
        sheetState = sheetState,
        onDismiss = onDismiss
    ) {
            if (weeklyChallenge != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (weeklyChallengeCompleted) MaishaKitTheme.tokens.positive.container.copy(alpha = 0.5f) else MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.12f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (weeklyChallengeCompleted) MaishaKitTheme.tokens.positive.container else MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaishaKitTheme.tokens.warning.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.section_weekly_challenge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.warning.accent
                                )
                            }
                            Text(
                                text = if (weeklyChallengeCompleted) stringResource(R.string.challenge_status_completed) else stringResource(R.string.challenge_status_in_progress),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (weeklyChallengeCompleted) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.inkSecondary
                            )
                        }
                        Text(
                            text = resolveChallengeTitle(weeklyChallenge.titleKey),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = resolveChallengeDesc(weeklyChallenge.descriptionKey),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaishaKitTheme.tokens.inkSecondary
                        )
                    }
                }
            }

            val activeBucketGoals = bucketList.filter { !it.completed }
            if (activeBucketGoals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_bucket_list),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = "${bucketList.count { it.completed }}/${bucketList.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.warning.accent
                        )
                    }
                    activeBucketGoals.forEach { goal ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surfaceSunken),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = bucketSpotlightTitle(goal.kind),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.inkPrimary
                                    )
                                    if (goal.commitmentPaid > 0) {
                                        Text(
                                            text = stringResource(
                                                R.string.format_bucket_commitment,
                                                formatMoney(goal.commitmentPaid, countryCode)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaishaKitTheme.tokens.inkSecondary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.bucket_spotlight_pending),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.warning.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (quests.isEmpty()) {
                Text(
                    text = stringResource(R.string.tip_year_quests),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaishaKitTheme.tokens.inkSecondary
                )
            } else {
                quests.forEach { quest ->
                    val match = progress.firstOrNull { it.quest.kind == quest.kind }
                    val current = match?.current ?: 0
                    val done = match?.completed == true
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (done) MaishaKitTheme.tokens.positive.container.copy(alpha = 0.5f) else MaishaKitTheme.tokens.surfaceSunken
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (done) MaishaKitTheme.tokens.positive.container else MaishaKitTheme.tokens.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = yearQuestTitle(quest, countryCode),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaishaKitTheme.tokens.inkPrimary
                                )
                                Text(
                                    text = if (done) stringResource(R.string.year_quest_complete_badge) else stringResource(R.string.year_quest_progress, current.coerceAtMost(quest.target), quest.target),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.inkSecondary
                                )
                            }
                            if (!done) {
                                LinearProgressIndicator(
                                    progress = { (current.toFloat() / quest.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaishaKitTheme.tokens.warning.accent,
                                    trackColor = MaishaKitTheme.tokens.hairline
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rewardText = buildString {
                                    append("+${quest.rewardKarma} Karma")
                                    if (quest.rewardHappiness > 0) append(" · +${quest.rewardHappiness} Happiness")
                                    if (quest.rewardCashKenya > 0) {
                                        val scaled = EconomyScaler.scaleAmount(quest.rewardCashKenya, countryCode)
                                        append(" · +${formatMoney(scaled, countryCode)}")
                                    }
                                }
                                Text(
                                    text = rewardText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaishaKitTheme.tokens.warning.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val tabHintRes = when (quest.kind) {
                                    YearQuestKind.RAISE_HAPPINESS,
                                    YearQuestKind.RAISE_HEALTH,
                                    YearQuestKind.STAY_OUT_OF_TROUBLE -> R.string.nav_actions
                                    YearQuestKind.BOND_FAMILY -> R.string.nav_family
                                    YearQuestKind.STUDY_SMARTS,
                                    YearQuestKind.HOLD_JOB,
                                    YearQuestKind.RAISE_SKILL -> R.string.nav_career
                                    YearQuestKind.EARN_MONEY,
                                    YearQuestKind.GROW_SAVINGS,
                                    YearQuestKind.GROW_FOLLOWERS -> R.string.nav_assets
                                }
                                Text(
                                    text = stringResource(tabHintRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun HeroChip(text: String, bg: Color, fg: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .border(1.dp, MaishaKitTheme.tokens.hairline, RoundedCornerShape(99.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun dynastyTitleLabel(titleKey: String): String {

    val resId = when (titleKey) {
        "dynasty_title_seedling" -> R.string.dynasty_title_seedling
        "dynasty_title_rooted" -> R.string.dynasty_title_rooted
        "dynasty_title_rising" -> R.string.dynasty_title_rising
        "dynasty_title_powerhouse" -> R.string.dynasty_title_powerhouse
        "dynasty_title_legend" -> R.string.dynasty_title_legend
        else -> R.string.dynasty_title_seedling
    }
    return stringResource(resId)
}

@Composable
private fun CharacterHeader(
    character: Character,
    expression: Expression,
    onViewCharacterStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val genderLabel = when (character.gender) {
        Gender.MALE -> stringResource(R.string.gender_male)
        Gender.FEMALE -> stringResource(R.string.gender_female)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PersonAvatar(
            avatarConfig = character.avatarConfig,
            size = 52,
            age = character.age,
            expression = expression,
            forPlayerCharacter = true,
            // Include gender in the dice seed so the face changes when gender changes.
            seed = "${character.gender.name}-${character.name}"
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CountryFlag(countryCode = character.countryCode, size = 18.dp)
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(
                    R.string.format_character_birth_info,
                    genderLabel,
                    character.birthYear
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onViewCharacterStats,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = stringResource(R.string.content_desc_view_full_life),
                tint = MaishaKitTheme.tokens.warning.accent,
                modifier = Modifier.size(28.dp)
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.content_desc_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        Card(
            shape = MaishaRadius.buttonShape,
            colors = CardDefaults.cardColors(containerColor = TealPrimary)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = MaishaSpacing.md + 2.dp, vertical = MaishaSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = character.age.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = stringResource(R.string.label_years),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun StatsCard(stats: Stats, netWorth: Int, countryCode: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(MaishaSpacing.md + 2.dp),
            verticalArrangement = Arrangement.spacedBy(MaishaSpacing.sm + 2.dp)
        ) {
            StatBar(type = StatType.HEALTH, value = stats.health)
            StatBar(type = StatType.HAPPINESS, value = stats.happiness)
            StatBar(type = StatType.SMARTS, value = stats.smarts)
            StatBar(type = StatType.LOOKS, value = stats.looks)
            StatBar(type = StatType.KARMA, value = stats.karma)
            MoneyStatRow(amount = stats.money, countryCode = countryCode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_net_worth),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MoneyText(
                    amount = netWorth,
                    countryCode = countryCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaishaKitTheme.tokens.warning.accent
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusInfoCard(
    character: Character,
    education: EducationState,
    career: CareerState,
    netWorth: Int,
    countryCode: String,
    hasCriminalRecord: Boolean,
    timesArrested: Int
) {
    val resources = LocalContext.current.resources
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaishaKitTheme.tokens.pastels.teal.border, MaishaRadius.cardShape),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaishaKitTheme.tokens.pastels.teal.container
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {

        Column(
            modifier = Modifier.padding(MaishaSpacing.md + 2.dp),
            verticalArrangement = Arrangement.spacedBy(MaishaSpacing.sm)
        ) {
            StatusInfoRow(
                icon = { MaishaIcon(AppIcons.Wealth, contentDescription = null, size = 22.dp) },
                label = stringResource(R.string.label_cash),
                value = formatMoney(character.stats.money, countryCode),
                valueColor = MaishaKitTheme.tokens.warning.accent
            )
            StatusInfoRow(
                icon = { MaishaIcon(AppIcons.Wealth, contentDescription = null, size = 22.dp) },
                label = stringResource(R.string.label_net_worth),
                value = formatMoney(netWorth, countryCode)
            )
            StatusInfoRow(
                icon = { MaishaIcon(AppIcons.Education, contentDescription = null, size = 22.dp) },
                label = stringResource(R.string.label_education),
                value = EducationFormatter.formatStatus(education, resources, countryCode, character.age)
            )
            if (education.gpa > 0f &&
                !education.expelled &&
                education.droppedOutFrom == null &&
                (education.stage == SchoolStage.UNIVERSITY ||
                    (education.stage == SchoolStage.PRIMARY && character.age <= 15) ||
                    (education.stage == SchoolStage.SECONDARY && character.age <= 18 &&
                        !(education.currentGrade >= 4 && education.kcseGrade != null && character.age >= 18)))
            ) {
                Text(
                    text = stringResource(R.string.format_gpa, education.gpa),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp)
                )
            }
            StatusInfoRow(
                icon = { MaishaIcon(AppIcons.Career, contentDescription = null, size = 22.dp) },
                label = stringResource(R.string.label_career),
                value = CareerFormatter.formatStatus(career, resources)
            )
            if (hasCriminalRecord) {
                RecordBadge(timesArrested = timesArrested)
            }
            Text(
                text = stringResource(R.string.section_lifestyle_pulse),
                style = MaterialTheme.typography.labelSmall,
                color = MaishaKitTheme.tokens.inkTertiary,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroChip(
                    text = livingStandardLabel(character.lifestyle.livingStandard),
                    bg = MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f),
                    fg = MaishaKitTheme.tokens.positive.accent
                )
                if (character.lifestyle.hasHealthInsurance) {
                    HeroChip(
                        text = stringResource(R.string.chip_lifestyle_insurance),
                        bg = TealPrimary.copy(alpha = 0.12f),
                        fg = TealPrimary
                    )
                }
                if (character.lifestyle.hasGymMembership) {
                    HeroChip(
                        text = stringResource(R.string.chip_lifestyle_gym),
                        bg = TealPrimary.copy(alpha = 0.12f),
                        fg = TealPrimary
                    )
                }
                if (character.lifestyle.hasTherapist) {
                    HeroChip(
                        text = stringResource(R.string.chip_lifestyle_therapist),
                        bg = TealPrimary.copy(alpha = 0.12f),
                        fg = TealPrimary
                    )
                }
                if (character.isLivingAbroad()) {
                    HeroChip(
                        text = if (character.currentVisa != null) {
                            stringResource(
                                R.string.format_visa_chip,
                                character.visaYearsRemaining
                            )
                        } else {
                            stringResource(R.string.chip_abroad_citizen_flavor)
                        },
                        bg = TealPrimary.copy(alpha = 0.18f),
                        fg = TealPrimary
                    )
                    if (character.yearsInCurrentCountry > 0) {
                        HeroChip(
                            text = stringResource(
                                R.string.format_years_in_country,
                                character.yearsInCurrentCountry
                            ),
                            bg = TealPrimary.copy(alpha = 0.1f),
                            fg = TealPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun livingStandardLabel(standard: LivingStandard): String = when (standard) {
    LivingStandard.FRUGAL -> stringResource(R.string.living_standard_frugal)
    LivingStandard.MODEST -> stringResource(R.string.living_standard_modest)
    LivingStandard.COMFORTABLE -> stringResource(R.string.living_standard_comfortable)
    LivingStandard.LUXURY -> stringResource(R.string.living_standard_luxury)
}

@Composable
private fun StatusInfoRow(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = valueColor,
                fontWeight = if (valueColor != Color.Unspecified) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EventLogStrip(entry: String, ageTag: Int) {
    val tone = remember(entry) { EventLogClassifier.classify(entry) }
    val dot = when (tone) {
        EventLogTone.MILESTONE -> MaishaKitTheme.tokens.warning.accent
        EventLogTone.POSITIVE -> MaishaKitTheme.tokens.positive.accent
        EventLogTone.NEGATIVE -> MaishaKitTheme.tokens.danger.accent
        EventLogTone.NEUTRAL -> MaishaKitTheme.tokens.inkTertiary
    }
    val isMilestone = tone == EventLogTone.MILESTONE

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        if (ageTag >= 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.format_age, ageTag).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkTertiary,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaishaKitTheme.tokens.surfaceSunken)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isMilestone) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.10f))
                            .border(
                                width = 1.dp,
                                color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.40f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    } else {
                        Modifier.padding(vertical = 4.dp)
                    }
                ),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (isMilestone) 9.dp else 7.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(dot)
            )
            Text(
                text = entry,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isMilestone) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isMilestone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun YearQuestsCard(
    quests: List<YearQuest>,
    progress: List<YearQuestProgress>,
    countryCode: String,
    onOpenQuests: () -> Unit = {},
    onNavigateToTab: (MainTab) -> Unit = {}
) {
    val completedCount = progress.count { it.completed }
    val totalCount = quests.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenQuests),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.mint.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.mint.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_empty_achievements",
                maxAlpha = 0.20f,
                scale = 1.12f,
                leftFadeEndFraction = 0.44f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 128.dp, height = 98.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Achievements,
                        contentDescription = null,
                        tint = MaishaKitTheme.tokens.warning.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.section_year_quests).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.warning.accent,
                        letterSpacing = 0.6.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$completedCount/$totalCount",
                        style = com.maisha.game.ui.theme.TabularFigures.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (completedCount == totalCount) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.warning.accent
                        )
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaishaKitTheme.tokens.inkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            quests.forEach { quest ->
                val match = progress.firstOrNull { it.quest.kind == quest.kind }
                val current = match?.current ?: 0
                val done = match?.completed == true
                val questFraction = (current.toFloat() / quest.target.coerceAtLeast(1)).coerceIn(0f, 1f)

                val targetTab = when (quest.kind) {
                    YearQuestKind.RAISE_HAPPINESS,
                    YearQuestKind.RAISE_HEALTH,
                    YearQuestKind.STAY_OUT_OF_TROUBLE -> MainTab.ACTIONS
                    YearQuestKind.BOND_FAMILY -> MainTab.FAMILY
                    YearQuestKind.STUDY_SMARTS,
                    YearQuestKind.HOLD_JOB,
                    YearQuestKind.RAISE_SKILL -> MainTab.CAREER
                    YearQuestKind.EARN_MONEY,
                    YearQuestKind.GROW_SAVINGS,
                    YearQuestKind.GROW_FOLLOWERS -> MainTab.ASSETS
                }

                val actionLabelRes = when (quest.kind) {
                    YearQuestKind.RAISE_HAPPINESS,
                    YearQuestKind.RAISE_HEALTH,
                    YearQuestKind.STAY_OUT_OF_TROUBLE -> R.string.nav_actions
                    YearQuestKind.BOND_FAMILY -> R.string.nav_family
                    YearQuestKind.STUDY_SMARTS,
                    YearQuestKind.HOLD_JOB,
                    YearQuestKind.RAISE_SKILL -> R.string.nav_career
                    YearQuestKind.EARN_MONEY,
                    YearQuestKind.GROW_SAVINGS,
                    YearQuestKind.GROW_FOLLOWERS -> R.string.nav_assets
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaishaKitTheme.tokens.surface.copy(alpha = 0.90f))
                        .border(0.5.dp, MaishaKitTheme.tokens.pastels.mint.border.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = yearQuestTitle(quest, countryCode),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (done) {
                            Box(
                                modifier = Modifier
                                    .shimmer()
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaishaKitTheme.tokens.positive.container)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.year_quest_complete_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaishaKitTheme.tokens.positive.pressed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaishaKitTheme.tokens.brand.container)
                                    .clickable { onNavigateToTab(targetTab) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(actionLabelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalIndigo,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = RoyalIndigo,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { if (done) 1f else questFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (done) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.warning.accent,
                        trackColor = MaishaKitTheme.tokens.hairline
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rewardString = buildString {
                            append("+${quest.rewardKarma} Karma")
                            if (quest.rewardHappiness > 0) append(" · +${quest.rewardHappiness} Joy")
                            if (quest.rewardCashKenya > 0) {
                                val scaled = EconomyScaler.scaleAmount(quest.rewardCashKenya, countryCode)
                                append(" · +${formatMoney(scaled, countryCode)}")
                            }
                        }
                        Text(
                            text = rewardString,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.warning.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = if (done) stringResource(R.string.year_quest_complete_badge)
                            else stringResource(R.string.year_quest_progress, current.coerceAtMost(quest.target), quest.target),
                            style = com.maisha.game.ui.theme.TabularFigures.copy(
                                fontSize = 10.sp,
                                color = MaishaKitTheme.tokens.inkSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun yearQuestTitle(quest: YearQuest, countryCode: String): String = when (quest.kind) {
    YearQuestKind.RAISE_HAPPINESS ->
        stringResource(R.string.year_quest_raise_happiness, quest.target)
    YearQuestKind.RAISE_HEALTH ->
        stringResource(R.string.year_quest_raise_health, quest.target)
    YearQuestKind.EARN_MONEY ->
        stringResource(R.string.year_quest_earn_money, formatMoney(quest.target, countryCode))
    YearQuestKind.STUDY_SMARTS ->
        stringResource(R.string.year_quest_study_smarts, quest.target)
    YearQuestKind.BOND_FAMILY ->
        stringResource(R.string.year_quest_bond_family)
    YearQuestKind.STAY_OUT_OF_TROUBLE ->
        stringResource(R.string.year_quest_stay_clean)
    YearQuestKind.GROW_FOLLOWERS ->
        stringResource(R.string.year_quest_grow_followers, quest.target)
    YearQuestKind.RAISE_SKILL ->
        stringResource(R.string.year_quest_raise_skill, quest.target)
    YearQuestKind.HOLD_JOB ->
        stringResource(R.string.year_quest_hold_job)
    YearQuestKind.GROW_SAVINGS ->
        stringResource(
            R.string.year_quest_grow_savings,
            formatMoney(quest.target, countryCode)
        )
}

@Composable
private fun resolveChallengeTitle(key: String): String = when (key) {
    "challenge_medical_title" -> stringResource(R.string.challenge_medical_title)
    "challenge_legal_title" -> stringResource(R.string.challenge_legal_title)
    "challenge_adopt_title" -> stringResource(R.string.challenge_adopt_title)
    "challenge_renovate_title" -> stringResource(R.string.challenge_renovate_title)
    "challenge_expunge_title" -> stringResource(R.string.challenge_expunge_title)
    "challenge_scholar_title" -> stringResource(R.string.challenge_scholar_title)
    "challenge_teen_job_title" -> stringResource(R.string.challenge_teen_job_title)
    "challenge_portfolio_title" -> stringResource(R.string.challenge_portfolio_title)
    else -> key
}

@Composable
private fun resolveChallengeDesc(key: String): String = when (key) {
    "challenge_medical_desc" -> stringResource(R.string.challenge_medical_desc)
    "challenge_legal_desc" -> stringResource(R.string.challenge_legal_desc)
    "challenge_adopt_desc" -> stringResource(R.string.challenge_adopt_desc)
    "challenge_renovate_desc" -> stringResource(R.string.challenge_renovate_desc)
    "challenge_expunge_desc" -> stringResource(R.string.challenge_expunge_desc)
    "challenge_scholar_desc" -> stringResource(R.string.challenge_scholar_desc)
    "challenge_teen_job_desc" -> stringResource(R.string.challenge_teen_job_desc)
    "challenge_portfolio_desc" -> stringResource(R.string.challenge_portfolio_desc)
    else -> key
}

@Composable
private fun YearFocusStrip(
    quests: List<YearQuest>,
    progress: List<YearQuestProgress>
) {
    val incomplete = quests.filter { quest ->
        progress.none { it.quest.kind == quest.kind && it.quest.target == quest.target && it.completed }
    }
    val focusQuest = incomplete.firstOrNull() ?: return
    val hintRes = when (focusQuest.kind) {
        YearQuestKind.RAISE_HAPPINESS,
        YearQuestKind.RAISE_HEALTH,
        YearQuestKind.STAY_OUT_OF_TROUBLE -> R.string.year_focus_actions
        YearQuestKind.BOND_FAMILY -> R.string.year_focus_family
        YearQuestKind.STUDY_SMARTS,
        YearQuestKind.HOLD_JOB,
        YearQuestKind.RAISE_SKILL -> R.string.year_focus_career
        YearQuestKind.EARN_MONEY,
        YearQuestKind.GROW_SAVINGS,
        YearQuestKind.GROW_FOLLOWERS -> R.string.year_focus_assets
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.section_year_focus),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaishaKitTheme.tokens.inkTertiary,
        letterSpacing = 0.8.sp
    )
    Text(
        text = stringResource(hintRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
    )
}

@Composable
private fun YearRecapCard(lines: List<String>, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaishaKitTheme.tokens.pastels.honey.border, MaishaRadius.cardShape),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_year_recap),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.btn_dismiss_year_recap),
                    style = MaterialTheme.typography.labelSmall,
                    color = TealPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
            }
        }
    }
}

@Composable
private fun BucketSpotlightRow(
    goal: BucketGoal,
    countryCode: String,
    onOpenBucketList: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenBucketList),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.lavender.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.lavender.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_asset_heirloom_watch",
                maxAlpha = 0.24f,
                scale = 1.12f,
                leftFadeEndFraction = 0.44f,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 110.dp, height = 74.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.16f))
                        .border(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Smarts,
                        contentDescription = null,
                        tint = MaishaKitTheme.tokens.warning.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.section_bucket_spotlight).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.warning.accent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 10.sp
                    )
                    Text(
                        text = bucketSpotlightTitle(goal.kind),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                    if (goal.commitmentPaid > 0) {
                        Text(
                            text = stringResource(
                                R.string.format_bucket_commitment,
                                formatMoney(goal.commitmentPaid, countryCode)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.bucket_spotlight_pending),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.warning.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaishaKitTheme.tokens.warning.accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun bucketSpotlightTitle(kind: BucketGoalKind): String = when (kind) {
    BucketGoalKind.OWN_HOME -> stringResource(R.string.bucket_own_home_title)
    BucketGoalKind.REACH_FAME -> stringResource(R.string.bucket_reach_fame_title)
    BucketGoalKind.START_BUSINESS -> stringResource(R.string.bucket_start_business_title)
    BucketGoalKind.WIN_OFFICE -> stringResource(R.string.bucket_win_office_title)
    BucketGoalKind.RAISE_CHILD -> stringResource(R.string.bucket_raise_child_title)
    BucketGoalKind.HIT_WEALTH -> stringResource(R.string.bucket_hit_wealth_title)
    BucketGoalKind.MASTER_SKILL -> stringResource(R.string.bucket_master_skill_title)
}

@Composable
private fun RecentMilestonesRow(milestoneIds: List<String>) {
    val recent = milestoneIds.takeLast(4).reversed()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.section_recent_milestones),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaishaKitTheme.tokens.inkTertiary,
            letterSpacing = 0.8.sp
        )
        recent.forEach { id ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaishaKitTheme.tokens.warning.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = milestoneTitle(id),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaishaKitTheme.tokens.inkPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun milestoneTitle(id: String): String = when (id) {
    com.maisha.game.domain.MilestoneEngine.ID_AGE_18 -> stringResource(R.string.milestone_age_18)
    com.maisha.game.domain.MilestoneEngine.ID_AGE_50 -> stringResource(R.string.milestone_age_50)
    com.maisha.game.domain.MilestoneEngine.ID_AGE_75 -> stringResource(R.string.milestone_age_75)
    com.maisha.game.domain.MilestoneEngine.ID_AGE_100 -> stringResource(R.string.milestone_age_100)
    com.maisha.game.domain.MilestoneEngine.ID_FIRST_JOB -> stringResource(R.string.milestone_first_job)
    com.maisha.game.domain.MilestoneEngine.ID_DRIVING -> stringResource(R.string.milestone_driving_license)
    com.maisha.game.domain.MilestoneEngine.ID_MARRIAGE -> stringResource(R.string.milestone_marriage)
    com.maisha.game.domain.MilestoneEngine.ID_FIRST_CHILD -> stringResource(R.string.milestone_first_child)
    com.maisha.game.domain.MilestoneEngine.ID_FIRST_HOME -> stringResource(R.string.milestone_first_home)
    com.maisha.game.domain.MilestoneEngine.ID_FIRST_BUSINESS -> stringResource(R.string.milestone_first_business)
    com.maisha.game.domain.MilestoneEngine.ID_ELECTED -> stringResource(R.string.milestone_elected)
    com.maisha.game.domain.MilestoneEngine.ID_VERIFIED -> stringResource(R.string.milestone_verified)
    com.maisha.game.domain.MilestoneEngine.ID_GRADUATED -> stringResource(R.string.milestone_graduated)
    com.maisha.game.domain.MilestoneEngine.ID_WEALTHY -> stringResource(R.string.milestone_wealthy)
    else -> stringResource(R.string.life_milestone_unknown)
}

@Composable
private fun fameTierShortLabel(tier: com.maisha.game.data.model.FameTier): String = when (tier) {
    com.maisha.game.data.model.FameTier.LOCAL -> stringResource(R.string.fame_tier_local)
    com.maisha.game.data.model.FameTier.REGIONAL -> stringResource(R.string.fame_tier_regional)
    com.maisha.game.data.model.FameTier.NATIONAL -> stringResource(R.string.fame_tier_national)
    com.maisha.game.data.model.FameTier.GLOBAL -> stringResource(R.string.fame_tier_global)
    com.maisha.game.data.model.FameTier.UNKNOWN -> stringResource(R.string.fame_tier_unknown)
}

