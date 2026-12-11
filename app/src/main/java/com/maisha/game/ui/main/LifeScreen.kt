// app/src/main/java/com/maisha/game/ui/main/LifeScreen.kt (modified — tab crossfade, celebrations, stat floats)
package com.maisha.game.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import com.maisha.game.ui.theme.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import com.valentinilk.shimmer.shimmer
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.maisha.game.domain.NegotiationChallenge
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.PushLuckAction
import com.maisha.game.ui.components.CharacterDossierSheet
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
import com.maisha.game.ui.components.FloatingStatChangeLayer
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import com.maisha.game.ui.components.LeftNavRail
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.TextStyle
import com.maisha.game.ui.components.ActionDockWithCenterAge
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.theme.AccentPink
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.CardAzureBg
import com.maisha.game.ui.theme.CardAzureBorder
import com.maisha.game.ui.theme.CardLavenderBg
import com.maisha.game.ui.theme.CardLavenderBorder
import com.maisha.game.ui.theme.CardMintBg
import com.maisha.game.ui.theme.CardMintBorder
import com.maisha.game.ui.theme.CrimsonDanger
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.EmeraldCashSoft
import com.maisha.game.ui.theme.HairlineBorder
import com.maisha.game.ui.theme.HeroForestEnd
import com.maisha.game.ui.theme.HeroForestStart
import com.maisha.game.ui.theme.HeroGoldBadge
import com.maisha.game.ui.theme.LifeGreenPressed
import com.maisha.game.ui.theme.ObsidianBg
import com.maisha.game.ui.theme.OffWhitePrimary
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.RoyalIndigoSoft
import com.maisha.game.ui.theme.SlateNavyCard
import com.maisha.game.ui.theme.SlateNavyElevated
import com.maisha.game.ui.theme.SlateNavyMuted
import com.maisha.game.ui.theme.StatKarma
import com.maisha.game.ui.theme.SteelSecondary
import com.maisha.game.ui.theme.SteelTertiary
import com.maisha.game.ui.theme.SurfaceMuted
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.ui.theme.BorderCardSlate
import com.maisha.game.ui.theme.CanvasBg
import com.maisha.game.ui.theme.DeepSlate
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
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.navigation.NavAnimations
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.CardHoneyBg
import com.maisha.game.ui.theme.CardRoseBg
import com.maisha.game.ui.theme.CardRoseBorder
import com.maisha.game.ui.theme.CoralNegative
import com.maisha.game.ui.theme.CreamBg
import com.maisha.game.ui.theme.CreamMuted
import com.maisha.game.ui.theme.CrimsonDangerSoft
import com.maisha.game.ui.theme.GoldAccent
import com.maisha.game.ui.theme.Hairline
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents
import com.maisha.game.ui.theme.HairlineSoft
import com.maisha.game.ui.theme.InkPrimary
import com.maisha.game.ui.theme.InkSecondary
import com.maisha.game.ui.theme.InkTertiary
import com.maisha.game.ui.theme.LifeGreen
import com.maisha.game.ui.theme.LifeGreenSoft

import com.maisha.game.ui.theme.MaishaRadius
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.maisha.game.ui.components.DockedStatStrip
import com.maisha.game.ui.theme.MaishaSpacing
import com.maisha.game.ui.theme.NavyDeep
import com.maisha.game.ui.theme.NavyElevated
import com.maisha.game.ui.theme.OutlineInk
import com.maisha.game.ui.theme.PaperWhite
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.StatHappiness
import com.maisha.game.ui.theme.StatLooks
import com.maisha.game.ui.theme.StatMoney
import com.maisha.game.ui.theme.StatSmarts
import com.maisha.game.ui.theme.SuccessGreen
import com.maisha.game.ui.theme.TealLight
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
    onJoinSchoolClique: (com.maisha.game.data.model.SchoolClique) -> Unit = {},
    onMingleWithSchoolClique: () -> Unit = {},
    onRequestCurfewExtension: () -> Unit = {},
    onStartJobInterview: (String) -> Unit = {},
    onAnswerJobInterview: (com.maisha.game.data.model.InterviewChoice) -> Unit = {},
    onDismissJobInterview: () -> Unit = {},
    onCareerMessageDismissed: () -> Unit,
    onPurchaseAsset: (String) -> Unit,
    onSellAsset: (String) -> Unit,
    onRepairAsset: (String) -> Unit,
    onRenovateAsset: (String) -> Unit,
    onRentOutProperty: (String) -> Unit,
    onEvictTenant: (String) -> Unit,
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
    onDismissCrimePushLuck: () -> Unit = {},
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
    onHandleSocialDrama: (Boolean) -> Unit = {}
) {
    if (uiState.isLoading) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator()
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
            AppLoadingIndicator()
        }
        return
    }

    uiState.currentCelebration?.let { celebration ->
        CelebrationOverlay(
            type = celebration,
            onDismiss = onCelebrationDismissed
        )
    }

    uiState.currentEvent?.let { event ->
        val queueTotal = uiState.pendingEvents.size + 1
        val queueIndex = queueTotal - uiState.pendingEvents.size
        EventDialog(
            event = event,
            character = character,
            expression = uiState.headerExpression,
            eventQueueIndex = queueIndex,
            eventQueueTotal = queueTotal,
            onChoiceSelected = onChoiceSelected
        )
    }

    if (uiState.currentEvent == null) {
        uiState.currentAchievementDialog?.let { achievement ->
            AchievementUnlockedDialog(
                achievement = achievement,
                countryCode = uiState.character?.countryCode ?: "XX",
                onDismiss = onAchievementDialogDismissed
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

    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val disabledTabs = remember(incarcerated) {
        if (incarcerated) {
            persistentSetOf(MainTab.CAREER, MainTab.ASSETS)
        } else {
            persistentSetOf()
        }
    }
    val onOpenDossierSheet = remember { { showDossierSheet = true } }
    val onDismissDossierSheet = remember { { showDossierSheet = false } }
    val onOpenFinancialSheet = remember { { showFinancialBreakdown = true } }
    val onDismissFinancialSheet = remember { { showFinancialBreakdown = false } }
    val onOpenQuestsSheet = remember { { showQuestsSheet = true } }
    val onDismissQuestsSheet = remember { { showQuestsSheet = false } }
    val onSelectTab: (MainTab) -> Unit = remember { { selectedTabOrdinal = it.ordinal } }
    val onAgeUpFromDock = remember(onAgeUp) {
        {
            selectedTabOrdinal = MainTab.LIFE.ordinal
            onAgeUp()
        }
    }

    LaunchedEffect(incarcerated, selectedTab) {
        if (selectedTab in disabledTabs) {
            selectedTabOrdinal = MainTab.LIFE.ordinal
        }
    }

    val snackbarHostState = rememberFamilySnackbarHostState()
    val prisonBackground = if (incarcerated) NavyElevated else MaterialTheme.colorScheme.background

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
        CharacterDossierSheet(
            character = character,
            netWorth = uiState.netWorth,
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
            onDismiss = onDismissCrimePushLuck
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(if (incarcerated) NavyDeep else MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 600.dp
        val pendingDeltasImm = remember(uiState.pendingStatDeltas) { uiState.pendingStatDeltas.toImmutableList() }
        val useGlassEffects = LocalPerformanceTier.current == PerformanceTier.HIGH
        val hazeState = if (useGlassEffects) remember { HazeState() } else null
        Scaffold(
            modifier = Modifier.then(
                if (eventActive && useGlassEffects) Modifier.blur(16.dp) else Modifier
            ),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = prisonBackground,
            snackbarHost = {},
            topBar = {
                CompactTopHud(
                    character = character,
                    expression = uiState.headerExpression,
                    questCount = uiState.yearQuests.size,
                    questCompleted = uiState.yearQuestProgress.count { it.completed },
                    onViewCharacterStats = onOpenDossierSheet,
                    onOpenSettings = onOpenSettings,
                    onOpenQuests = onOpenQuestsSheet,
                    onExpandFinances = onOpenFinancialSheet
                )
            },
            bottomBar = {
                if (!isWideLayout && !eventActive) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (hazeState != null) {
                                    Modifier.hazeEffect(
                                        state = hazeState,
                                        style = HazeMaterials.thin(containerColor = SlateNavyCard)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        color = SlateNavyCard.copy(alpha = if (hazeState != null) 0.88f else 0.96f),
                        border = BorderStroke(1.dp, HeroForestEnd.copy(alpha = 0.16f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DockedStatStrip(
                                happiness = character.stats.happiness,
                                health = character.stats.health,
                                smarts = character.stats.smarts,
                                looks = character.stats.looks,
                                energy = activeEnergy,
                                stress = activeStress,
                                pendingDeltas = pendingDeltasImm,
                                onDeltaFinished = onStatDeltaFinished,
                                showBorder = false,
                                containerColor = Color.Transparent
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = HairlineBorder.copy(alpha = 0.65f)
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
                                showTopBorder = false,
                                containerColor = Color.Transparent
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val tabContent = @Composable {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        NavAnimations.tabEnter togetherWith NavAnimations.tabExit
                    },
                    label = "mainTabCrossfade"
                ) { tab ->
                    when (tab) {
                    MainTab.LIFE -> LifeTabContent(
                        character = character,
                        uiState = uiState,
                        netWorth = uiState.netWorth,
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
                onSellAsset = onSellAsset,
                onRepairAsset = onRepairAsset,
                onRenovateAsset = onRenovateAsset,
                onRentOutProperty = onRentOutProperty,
                onEvictTenant = onEvictTenant,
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
                        onAgeUp = onAgeUpFromDock,
                        ageUpEnabled = character.alive &&
                            !uiState.isAgingUp &&
                            uiState.currentEvent == null &&
                            !character.criminalRecord.awaitingTrial,
                        isAgingUp = uiState.isAgingUp,
                        currentAge = character.age
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            tabContent()
                        }
                        DockedStatStrip(
                            happiness = character.stats.happiness,
                            health = character.stats.health,
                            smarts = character.stats.smarts,
                            looks = character.stats.looks,
                            energy = activeEnergy,
                            stress = activeStress,
                            pendingDeltas = pendingDeltasImm,
                            onDeltaFinished = onStatDeltaFinished
                        )
                    }
                }
            } else {
                tabContent()
            }

            GameNotificationHost(
                snackbarHostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                    .widthIn(max = 520.dp)
            )
        }

        EdgeGlowOverlay(
            isPositiveWindfall = isPositiveWindfall,
            isCriticalWarning = isCriticalHealth
        )
    }

    if (eventActive && !useGlassEffects) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A).copy(alpha = 0.60f))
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

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF0E3B2F)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isQuestOrChallenge) HeroGoldBadge.copy(alpha = 0.65f) else EmeraldCash.copy(alpha = 0.55f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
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
                            if (isQuestOrChallenge) HeroGoldBadge.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isQuestOrChallenge) AppIcons.Achievements else AppIcons.NavActions,
                        contentDescription = null,
                        tint = if (isQuestOrChallenge) HeroGoldBadge else Color(0xFF6EE7B7),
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
                            color = HeroGoldBadge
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

private val JOURNAL_DELTA_REGEX = Regex("""\(([+\-]?\d+[^)]+)\)""")

@Immutable
private data class YearBlock(
    val age: Int,
    val entries: ImmutableList<YearLogItem>
)

@Immutable
private data class YearLogItem(
    val text: String,
    val tone: EventLogTone,
    val category: EventLogCategory = EventLogCategory.GENERAL,
    val deltaBadge: String? = null
)

private fun parseYearBlocks(entries: List<String>, currentAge: Int): ImmutableList<YearBlock> {
    val blocks = ArrayList<Pair<Int, MutableList<YearLogItem>>>(16)
    var curAge = currentAge
    var curEntries = ArrayList<YearLogItem>(8)

    fun flushCurrentBlock() {
        if (curEntries.isEmpty()) return
        val last = blocks.lastOrNull()
        if (last != null && last.first == curAge) {
            last.second.addAll(curEntries)
        } else {
            blocks.add(curAge to curEntries.toMutableList())
        }
        curEntries.clear()
    }

    for (raw in entries) {
        val trimmed = raw.trim()
        if (trimmed.startsWith("── Age ") || (trimmed.startsWith("Age ") && trimmed.length <= 8 && trimmed.any { it.isDigit() })) {
            flushCurrentBlock()
            curAge = trimmed.filter { it.isDigit() }.toIntOrNull() ?: curAge
        } else if (trimmed.isNotEmpty()) {
            val tone = EventLogClassifier.classify(trimmed)
            val category = EventLogClassifier.categorize(trimmed)
            val deltaBadge = JOURNAL_DELTA_REGEX.find(trimmed)?.groups?.get(1)?.value
            val cleanText = if (deltaBadge != null) {
                trimmed.replace("($deltaBadge)", "").trim().trimEnd(',', ';')
            } else {
                trimmed
            }
            curEntries.add(
                YearLogItem(
                    text = cleanText,
                    tone = tone,
                    category = category,
                    deltaBadge = deltaBadge
                )
            )
        }
    }
    flushCurrentBlock()
    return blocks.map { (age, list) ->
        YearBlock(age = age, entries = list.toImmutableList())
    }.toImmutableList()
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun LifeTabContent(
    character: Character,
    uiState: LifeUiState,
    netWorth: Int,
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
    modifier: Modifier = Modifier
) {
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
        parseYearBlocks(visibleJournal, character.age)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val showScrollToTop by remember {
            derivedStateOf { listState.firstVisibleItemIndex >= 4 }
        }
        val isScrolled by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
            }
        }
        val onOpenActionsTab = remember(onTabSelected) { { onTabSelected(MainTab.ACTIONS) } }
        val onExpandJournal = remember { { journalExpanded = true } }
        val onCollapseJournal = remember { { journalExpanded = false } }
        val onJumpToTop: () -> Unit = remember(coroutineScope, listState) {
            {
                coroutineScope.launch { listState.animateScrollToItem(0) }
            }
        }
        val questsImm = remember(uiState.yearQuests) { uiState.yearQuests.toImmutableList() }
        val questProgressImm = remember(uiState.yearQuestProgress) { uiState.yearQuestProgress.toImmutableList() }
        val recapImm = remember(uiState.yearRecapLines) { uiState.yearRecapLines.toImmutableList() }
        val pendingDeltasImm = remember(uiState.pendingStatDeltas) { uiState.pendingStatDeltas.toImmutableList() }

        LaunchedEffect(character.age, character.eventLog.size) {
            if (character.eventLog.isNotEmpty()) {
                listState.animateScrollToItem(0)
            }
        }

        if (isScrolled) {
            HorizontalDivider(thickness = 0.5.dp, color = HairlineBorder.copy(alpha = 0.75f))
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp, start = 14.dp, end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Card-free HUD strip: Yearly Action Pips + Net Cash-Flow Forecast + Economic Climate
                item(key = "hud_pills_strip") {
                    AgeUpHudPillsRow(
                        character = character,
                        projectedNetCashFlow = uiState.projectedCashFlow.netCashFlow,
                        onExpandFinances = onExpandFinances,
                        onOpenTab = onTabSelected
                    )
                }

                // Inline card-free Year Recap callout
                if (recapImm.isNotEmpty()) {
                    item(key = "year_recap_inline") {
                        YearRecapInlineBanner(
                            lines = recapImm,
                            onDismiss = onYearRecapDismissed
                        )
                    }
                }

                // Single unified hairline-divided Agenda Strip (replaces 4 stacked cards)
                val activeGoal = character.bucketList.firstOrNull { !it.completed }
                if (uiState.weeklyChallengeProgress != null || questsImm.isNotEmpty() || activeGoal != null) {
                    item(key = "unified_agenda_strip") {
                        UnifiedYearAgendaStrip(
                            character = character,
                            quests = questsImm,
                            progress = questProgressImm,
                            weeklyProgress = uiState.weeklyChallengeProgress,
                            activeGoal = activeGoal,
                            onOpenQuests = onOpenQuests,
                            onOpenWeeklyChallenge = onOpenWeeklyChallenge,
                            onOpenBucketList = onOpenActionsTab
                        )
                    }
                }

                if (journalEntries.isEmpty()) {
                    item(key = "empty_journal") {
                        Text(
                            text = stringResource(R.string.empty_event_log_life),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                        )
                    }
                } else {
                    yearBlocks.forEachIndexed { blockIndex, block ->
                        val hasMilestone = block.entries.any {
                            it.category == EventLogCategory.MILESTONE || it.tone == EventLogTone.MILESTONE
                        }
                        item(key = "header_${blockIndex}_${block.age}") {
                            YearMilestoneHeader(
                                age = block.age,
                                hasMilestone = hasMilestone
                            )
                        }
                        itemsIndexed(
                            items = block.entries,
                            key = { idx, _ -> "entry_${blockIndex}_${block.age}_$idx" }
                        ) { idx, entry ->
                            JournalTimelineRow(
                                entry = entry,
                                showBottomDivider = idx < block.entries.lastIndex
                            )
                        }
                    }
                    if (!journalExpanded && hiddenJournalCount > 0) {
                        item(key = "journal_show_earlier") {
                            TextButton(onClick = onExpandJournal) {
                                Text(
                                    text = stringResource(
                                        R.string.btn_show_earlier_years,
                                        hiddenJournalCount
                                    )
                                )
                            }
                        }
                    } else if (journalExpanded && journalEntries.size > JOURNAL_VISIBLE_CAP) {
                        item(key = "journal_collapse_earlier") {
                            TextButton(onClick = onCollapseJournal) {
                                Text(text = stringResource(R.string.btn_collapse_earlier_years))
                            }
                        }
                    }
                }

                item(key = "journal_bottom_spacer") { Spacer(modifier = Modifier.height(6.dp)) }
            }

            if (showScrollToTop) {
                val scrollToTopDesc = stringResource(R.string.content_desc_scroll_to_top)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SlateNavyElevated.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, HeroForestEnd.copy(alpha = 0.45f)),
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
                            color = OffWhitePrimary
                        )
                    }
                }
            }

            FloatingStatChangeLayer(
                events = pendingDeltasImm,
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

private enum class StoryCategory(
    val label: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    CAREER("CAREER", AppIcons.Career, RoyalIndigo),
    RELATIONSHIP("RELATIONSHIP", AppIcons.NavFamily, AccentPink),
    EDUCATION("EDUCATION", AppIcons.Education, StatKarma),
    HEALTH("HEALTH", AppIcons.Health, CrimsonDanger),
    WEALTH("WEALTH", AppIcons.NavAssets, EmeraldCash),
    RANDOM("RANDOM", AppIcons.NavLife, AmberWarning)
}

private fun resolveStoryCategory(entry: YearLogItem): StoryCategory {
    val lower = entry.text.lowercase()
    return when {
        lower.contains("bought") || lower.contains("sold") || lower.contains("invest") ||
            lower.contains("profit") || lower.contains("dividend") || lower.contains("lottery") ||
            lower.contains("crypto") || lower.contains("wealth") || lower.contains("portfolio") ||
            lower.contains("savings") || lower.contains("salary increases") -> StoryCategory.WEALTH

        lower.contains("school") || lower.contains("university") || lower.contains("exam") ||
            lower.contains("graduat") || lower.contains("study") || lower.contains("degree") ||
            lower.contains("clique") || lower.contains("aptitude") || lower.contains("detention") -> StoryCategory.EDUCATION

        entry.category == EventLogCategory.CAREER_SCHOOL || lower.contains("hired") ||
            lower.contains("promot") || lower.contains("fired") || lower.contains("job") ||
            lower.contains("career") || lower.contains("interview") || lower.contains("work") ||
            lower.contains("business") -> StoryCategory.CAREER

        entry.category == EventLogCategory.FAMILY_ROMANCE || lower.contains("marri") ||
            lower.contains("dating") || lower.contains("broke up") || lower.contains("divorce") ||
            lower.contains("child") || lower.contains("baby") || lower.contains("spouse") ||
            lower.contains("parent") || lower.contains("friend") || lower.contains("family") -> StoryCategory.RELATIONSHIP

        entry.category == EventLogCategory.HEALTH_WELLNESS || lower.contains("doctor") ||
            lower.contains("hospital") || lower.contains("clinic") || lower.contains("sick") ||
            lower.contains("ill") || lower.contains("diet") || lower.contains("gym") ||
            lower.contains("wellness") || lower.contains("exhaustion") || lower.contains("health") -> StoryCategory.HEALTH

        else -> StoryCategory.RANDOM
    }
}

@Composable
private fun YearMilestoneHeader(
    age: Int,
    hasMilestone: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = if (hasMilestone) AmberWarning.copy(alpha = 0.35f) else HairlineBorder
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (hasMilestone) AmberWarning.copy(alpha = 0.12f) else SlateNavyMuted,
            border = BorderStroke(
                1.dp,
                if (hasMilestone) AmberWarning.copy(alpha = 0.45f) else HairlineBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasMilestone) {
                    Icon(
                        imageVector = AppIcons.Achievements,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = "Age $age",
                    style = TabularFigures,
                    fontSize = 11.sp,
                    color = if (hasMilestone) AmberWarning else SteelSecondary
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = if (hasMilestone) AmberWarning.copy(alpha = 0.35f) else HairlineBorder
        )
    }
}

@Composable
private fun JournalTimelineRow(
    entry: YearLogItem,
    showBottomDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val category = remember(entry.text, entry.category) {
        resolveStoryCategory(entry)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(category.accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.label,
                    tint = category.accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = category.accentColor,
                        letterSpacing = 0.4.sp
                    )

                    if (!entry.deltaBadge.isNullOrBlank()) {
                        val isNegative = entry.deltaBadge.startsWith("-")
                        val deltaBg = if (isNegative) CrimsonDangerSoft else EmeraldCashSoft
                        val deltaTextColor = if (isNegative) CrimsonDanger else EmeraldCash

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(deltaBg)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = entry.deltaBadge,
                                style = TabularFigures,
                                fontSize = 10.sp,
                                color = deltaTextColor
                            )
                        }
                    }
                }

                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhitePrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = HairlineBorder.copy(alpha = 0.75f),
                modifier = Modifier.padding(start = 40.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun AgeUpHudPillsRow(
    character: Character,
    projectedNetCashFlow: Int,
    onExpandFinances: () -> Unit,
    onOpenTab: (MainTab) -> Unit
) {
    val actionsAvailable = remember(character) {
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) return@remember 0
        var ready = 0
        if (!character.career.isRetired && character.career.currentJob != null && !character.career.officeWorkActionDoneThisYear) ready++
        val activeInSchool = character.education.droppedOutFrom == null &&
            !character.education.expelled &&
            (character.education.stage == SchoolStage.UNIVERSITY ||
                (character.education.stage == SchoolStage.PRIMARY && character.age <= 15) ||
                (character.education.stage == SchoolStage.SECONDARY && character.age <= 18 &&
                    !(character.education.currentGrade >= 4 && character.education.kcseGrade != null && character.age >= 18)))
        if (activeInSchool && !character.education.examPrepDoneThisYear && character.education.pendingExams.any { it.yearsUntilDue <= 0 }) ready++
        if (!character.career.isRetired && character.age >= 14 && !character.career.sideHustleDoneThisYear) ready++
        if (character.family.any { it.alive && !it.interactedThisYear }) ready++
        ready
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (character.age >= 6) {
            val isPos = projectedNetCashFlow >= 0
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isPos) CardMintBg else CardRoseBg,
                border = BorderStroke(1.dp, if (isPos) CardMintBorder else CardRoseBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onExpandFinances)
            ) {
                Text(
                    text = stringResource(
                        R.string.hud_forecast_net,
                        (if (isPos) "+" else "") + formatMoney(projectedNetCashFlow, character.countryCode)
                    ),
                    style = TabularFigures,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPos) EmeraldCash else CrimsonDanger,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (actionsAvailable > 0) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = CardAzureBg,
                border = BorderStroke(1.dp, CardAzureBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onOpenTab(MainTab.ACTIONS) }
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.actions_left_count,
                        actionsAvailable,
                        actionsAvailable
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalIndigo,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        val climateColor = when (character.economicState.climate) {
            com.maisha.game.data.model.EconomicClimate.BOOM -> EmeraldCash
            com.maisha.game.data.model.EconomicClimate.STEADY -> SteelSecondary
            com.maisha.game.data.model.EconomicClimate.INFLATION_SURGE -> AmberWarning
            com.maisha.game.data.model.EconomicClimate.RECESSION -> CrimsonDanger
        }
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = PaperWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .clickable { onOpenTab(MainTab.ASSETS) }
        ) {
            Text(
                text = character.economicState.climate.name.replace('_', ' ').lowercase()
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = climateColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun YearRecapInlineBanner(lines: ImmutableList<String>, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardHoneyBg.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(34.dp)
                .background(AmberWarning, RoundedCornerShape(2.dp))
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.section_year_recap),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSecondary
                )
            }
        }
        Text(
            text = stringResource(R.string.btn_dismiss_year_recap),
            style = MaterialTheme.typography.labelSmall,
            color = RoyalIndigo,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun UnifiedYearAgendaStrip(
    character: Character,
    quests: ImmutableList<YearQuest>,
    progress: ImmutableList<YearQuestProgress>,
    weeklyProgress: com.maisha.game.domain.WeeklyChallengeProgress?,
    activeGoal: BucketGoal?,
    onOpenQuests: () -> Unit,
    onOpenWeeklyChallenge: () -> Unit,
    onOpenBucketList: () -> Unit
) {
    val completedQuests = progress.count { it.completed }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (quests.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenQuests)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Achievements,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.feed_agenda_quests, completedQuests, quests.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }
            }

            weeklyProgress?.let { wp ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (wp.isClaimed) CardMintBg else PaperWhite,
                    border = BorderStroke(1.dp, if (wp.isClaimed) CardMintBorder else HairlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenWeeklyChallenge)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.NavLife,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.feed_agenda_weekly, wp.completedCount, wp.totalCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }
            }

            activeGoal?.let { goal ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardLavenderBg,
                    border = BorderStroke(1.dp, CardLavenderBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenBucketList)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Smarts,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = bucketSpotlightTitle(goal.kind),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun StoryEventCard(
    entry: YearLogItem,
    modifier: Modifier = Modifier
) {
    JournalTimelineRow(entry = entry, modifier = modifier)
}

private data class ThisYearFocusItem(
    val icon: ImageVector,
    val titleRes: Int,
    val descRes: Int,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun ContextualThisYearStrip(
    character: Character,
    weeklyChallengeProgress: com.maisha.game.domain.WeeklyChallengeProgress?,
    onOpenWeeklyChallenge: () -> Unit,
    onExploreChildhoodAptitude: (ChildhoodAptitude) -> Unit,
    onMingleWithSchoolClique: () -> Unit,
    onRequestCurfewExtension: () -> Unit,
    onWorkPipDeliverable: () -> Unit,
    onViewCharacterStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember(character, weeklyChallengeProgress) {
        val list = mutableListOf<ThisYearFocusItem>()
        if (character.stats.health < 40) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Health,
                    titleRes = R.string.strip_action_health_title,
                    descRes = R.string.strip_action_health_desc,
                    accent = CoralNegative,
                    onClick = onViewCharacterStats
                )
            )
        }
        if (character.stats.happiness < 30) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Happiness,
                    titleRes = R.string.strip_action_happiness_title,
                    descRes = R.string.strip_action_happiness_desc,
                    accent = CoralNegative,
                    onClick = onViewCharacterStats
                )
            )
        }
        if (character.career.onPip) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Career,
                    titleRes = R.string.strip_action_pip_title,
                    descRes = R.string.strip_action_pip_desc,
                    accent = CoralNegative,
                    onClick = onWorkPipDeliverable
                )
            )
        }
        if (character.age in 4..10 && !character.education.aptitudeExploredThisYear) {
            val aptitudeToExplore = if (character.education.childhoodAptitude != ChildhoodAptitude.NONE) {
                character.education.childhoodAptitude
            } else {
                ChildhoodAptitude.ATHLETICS
            }
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Smarts,
                    titleRes = R.string.strip_action_aptitude_title,
                    descRes = R.string.strip_action_aptitude_desc,
                    accent = TealPrimary,
                    onClick = { onExploreChildhoodAptitude(aptitudeToExplore) }
                )
            )
        }
        if (character.age in 11..14 && character.education.cliqueStanding < 60) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Family,
                    titleRes = R.string.strip_action_clique_title,
                    descRes = R.string.strip_action_clique_desc,
                    accent = TealPrimary,
                    onClick = onMingleWithSchoolClique
                )
            )
        }
        if (character.age in 15..17 && character.education.curfewHour < 24) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Longevity,
                    titleRes = R.string.strip_action_curfew_title,
                    descRes = R.string.strip_action_curfew_desc,
                    accent = TealPrimary,
                    onClick = onRequestCurfewExtension
                )
            )
        }
        if (character.age == 18) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Achievements,
                    titleRes = R.string.strip_action_adulthood_title,
                    descRes = R.string.strip_action_adulthood_desc,
                    accent = GoldAccent,
                    onClick = onViewCharacterStats
                )
            )
        }
        if (weeklyChallengeProgress != null && !weeklyChallengeProgress.isAllCompleted) {
            list.add(
                ThisYearFocusItem(
                    icon = AppIcons.Achievements,
                    titleRes = R.string.strip_action_challenge_title,
                    descRes = R.string.strip_action_challenge_desc,
                    accent = GoldAccent,
                    onClick = onOpenWeeklyChallenge
                )
            )
        }
        list.take(2)
    }

    if (items.isEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardAzureBg),
        border = BorderStroke(1.dp, CardAzureBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_nav_life",
                maxAlpha = 0.18f,
                scale = 1.12f,
                leftFadeEndFraction = 0.44f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 112.dp, height = 84.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(TealPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.NavLife,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.strip_this_year_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${items.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(thickness = 0.5.dp, color = HairlineSoft)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = item.onClick)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(item.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(item.titleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(item.descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = InkTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun CompactTopHud(
    character: Character,
    expression: Expression,
    questCount: Int,
    questCompleted: Int,
    onViewCharacterStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuests: () -> Unit,
    onExpandFinances: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedMoney by animateIntAsState(
        targetValue = character.stats.money,
        animationSpec = tween(durationMillis = 400),
        label = "hudMoney"
    )

    val occupationText = remember(
        character.criminalRecord.currentlyIncarcerated,
        character.age,
        character.education,
        character.career.currentJob,
        character.career.isRetired,
        character.businesses.size
    ) {
        val activeJob = character.career.currentJob
        val edu = character.education
        val activePrimary = !edu.expelled && edu.droppedOutFrom == null &&
            edu.stage == SchoolStage.PRIMARY && character.age <= 15
        val activeSecondary = !edu.expelled && edu.droppedOutFrom == null &&
            edu.stage == SchoolStage.SECONDARY && character.age <= 18 &&
            !(edu.currentGrade >= 4 && edu.kcseGrade != null && character.age >= 18)
        val activeUni = !edu.expelled && edu.droppedOutFrom == null &&
            edu.stage == SchoolStage.UNIVERSITY
        when {
            character.criminalRecord.currentlyIncarcerated -> "Incarcerated"
            character.age <= 2 -> if (character.age == 0) "Infant" else "Toddler"
            activePrimary -> "Primary"
            activeSecondary -> "High School"
            activeUni -> "University"
            character.career.isRetired -> "Retired"
            activeJob != null -> activeJob.title
            character.businesses.isNotEmpty() -> "Entrepreneur"
            else -> "Unemployed"
        }
    }

    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val heroStart = if (incarcerated) Color(0xFF7F1D1D) else HeroForestStart
    val heroEnd = if (incarcerated) Color(0xFF991B1B) else HeroForestEnd

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(heroStart, heroEnd)
                )
            )
    ) {
        FadingCardArtwork(
            drawableName = if (incarcerated) "img_stat_karma" else "img_onboarding_choices",
            maxAlpha = 0.20f,
            scale = 1.12f,
            leftFadeEndFraction = 0.36f,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(156.dp)
                .height(54.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Character Avatar (tap to dossier)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x330F172A))
                    .border(1.5.dp, HeroGoldBadge.copy(alpha = 0.8f), CircleShape)
                    .clickable(onClick = onViewCharacterStats),
                contentAlignment = Alignment.Center
            ) {
                PersonAvatar(
                    avatarConfig = character.avatarConfig,
                    size = 36,
                    age = character.age,
                    expression = expression,
                    forPlayerCharacter = true,
                    hideFromAccessibility = true,
                    seed = "${character.gender.name}-${character.name}"
                )
            }

            // Character Name + Flag + Age Pill & Occupation Badge
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onViewCharacterStats),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    CountryFlag(countryCode = character.countryCode, size = 12.dp)
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Age Pill (tnum)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0x330F172A),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = stringResource(R.string.format_age, character.age),
                            style = TabularFigures,
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    // Occupation / School Badge
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (incarcerated) Color(0x66DC2626) else Color(0x330F172A),
                        border = BorderStroke(
                            0.5.dp,
                            if (incarcerated) Color.White.copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = occupationText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Formatted Cash Counter (tnum) with tap-to-expand financial breakdown
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color(0x330F172A),
                border = BorderStroke(1.dp, HeroGoldBadge.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onExpandFinances)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = formatMoney(animatedMoney, character.countryCode),
                        style = TabularFigures,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HeroGoldBadge
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = stringResource(R.string.hud_financial_breakdown_title),
                        tint = HeroGoldBadge.copy(alpha = 0.85f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            // Quest counter badge (if active quests)
            if (questCount > 0) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0x330F172A),
                    border = BorderStroke(1.dp, HeroGoldBadge.copy(alpha = 0.40f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenQuests)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Achievements,
                            contentDescription = null,
                            tint = HeroGoldBadge,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "$questCompleted/$questCount",
                            style = TabularFigures,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // Settings Icon
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.content_desc_settings),
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateNavyCard,
        tonalElevation = 8.dp,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 10.dp),
                color = SlateNavyMuted,
                shape = RoundedCornerShape(2.dp)
            ) {
                Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldCashSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.NavAssets,
                            contentDescription = null,
                            tint = EmeraldCash,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.hud_financial_breakdown_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OffWhitePrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.hud_btn_close),
                        tint = SteelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Top Summary Cards: Cash on Hand & Net Worth
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = SlateNavyMuted,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldCash.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.hud_cash_on_hand),
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatMoney(character.stats.money, character.countryCode),
                            style = TabularFigures,
                            fontSize = 15.sp,
                            color = EmeraldCash
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = SlateNavyMuted,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.hud_net_worth),
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatMoney(netWorth, character.countryCode),
                            style = TabularFigures,
                            fontSize = 15.sp,
                            color = OffWhitePrimary
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)

            // Assets Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FinancialBreakdownRow(
                    label = stringResource(R.string.hud_assets_val),
                    value = formatMoney(propertyVehiclesVal, character.countryCode)
                )
                if (businessVal > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_business_val),
                        value = formatMoney(businessVal, character.countryCode)
                    )
                }
                if (character.savingsBalance > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_savings_val),
                        value = formatMoney(character.savingsBalance, character.countryCode)
                    )
                }
                if (character.investmentPortfolioValue > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_portfolio_val),
                        value = formatMoney(character.investmentPortfolioValue, character.countryCode)
                    )
                }
            }

            // Liabilities Section (if any)
            if (mortgagesVal > 0 || studentLoanVal > 0) {
                HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mortgagesVal > 0) {
                        FinancialBreakdownRow(
                            label = stringResource(R.string.hud_mortgage_val),
                            value = "-" + formatMoney(mortgagesVal, character.countryCode),
                            valueColor = CrimsonDanger
                        )
                    }
                    if (studentLoanVal > 0) {
                        FinancialBreakdownRow(
                            label = stringResource(R.string.hud_student_loan_val),
                            value = "-" + formatMoney(studentLoanVal, character.countryCode),
                            valueColor = CrimsonDanger
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)

            // Annual Cashflow Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FinancialBreakdownRow(
                    label = stringResource(R.string.hud_annual_salary),
                    value = formatMoney(annualSalary, character.countryCode),
                    valueColor = if (annualSalary > 0) EmeraldCash else SteelSecondary
                )
                if (cashFlow.totalDeductions > 0) {
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_annual_expenses),
                        value = "-" + formatMoney(cashFlow.totalDeductions, character.countryCode),
                        valueColor = CrimsonDanger
                    )
                }
                if (cashFlow.netCashFlow != 0) {
                    val isPositive = cashFlow.netCashFlow > 0
                    FinancialBreakdownRow(
                        label = stringResource(R.string.hud_net_cashflow),
                        value = (if (isPositive) "+" else "") + formatMoney(cashFlow.netCashFlow, character.countryCode),
                        valueColor = if (isPositive) EmeraldCash else CrimsonDanger
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialBreakdownRow(
    label: String,
    value: String,
    valueColor: Color = OffWhitePrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SteelSecondary
        )
        Text(
            text = value,
            style = TabularFigures,
            fontSize = 13.sp,
            color = valueColor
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PaperWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (weeklyChallenge != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (weeklyChallengeCompleted) LifeGreenSoft.copy(alpha = 0.5f) else GoldAccent.copy(alpha = 0.12f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (weeklyChallengeCompleted) LifeGreenSoft else GoldAccent.copy(alpha = 0.35f)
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
                                    tint = GoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.section_weekly_challenge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                            }
                            Text(
                                text = if (weeklyChallengeCompleted) stringResource(R.string.challenge_status_completed) else stringResource(R.string.challenge_status_in_progress),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (weeklyChallengeCompleted) LifeGreen else InkSecondary
                            )
                        }
                        Text(
                            text = resolveChallengeTitle(weeklyChallenge.titleKey),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = resolveChallengeDesc(weeklyChallenge.descriptionKey),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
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
                            color = InkPrimary
                        )
                        Text(
                            text = "${bucketList.count { it.completed }}/${bucketList.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    }
                    activeBucketGoals.forEach { goal ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CreamMuted),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Hairline)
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
                                        color = InkPrimary
                                    )
                                    if (goal.commitmentPaid > 0) {
                                        Text(
                                            text = stringResource(
                                                R.string.format_bucket_commitment,
                                                formatMoney(goal.commitmentPaid, countryCode)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(GoldAccent.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.bucket_spotlight_pending),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_year_quests),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = "${progress.count { it.completed }}/${quests.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )
            }

            if (quests.isEmpty()) {
                Text(
                    text = stringResource(R.string.tip_year_quests),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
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
                            containerColor = if (done) LifeGreenSoft.copy(alpha = 0.5f) else CreamMuted
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (done) LifeGreenSoft else Hairline)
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
                                    color = InkPrimary
                                )
                                Text(
                                    text = if (done) stringResource(R.string.year_quest_complete_badge) else stringResource(R.string.year_quest_progress, current.coerceAtMost(quest.target), quest.target),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) LifeGreen else InkSecondary
                                )
                            }
                            if (!done) {
                                LinearProgressIndicator(
                                    progress = { (current.toFloat() / quest.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = GoldAccent,
                                    trackColor = Hairline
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
                                    color = GoldAccent,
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
            .border(1.dp, Hairline, RoundedCornerShape(99.dp))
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
                tint = GoldAccent,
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
                Text(
                    text = formatMoney(netWorth, countryCode),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            .border(1.dp, com.maisha.game.ui.theme.CardTealBorder, MaishaRadius.cardShape),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = com.maisha.game.ui.theme.CardTealBg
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
                valueColor = GoldAccent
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
                color = InkTertiary,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroChip(
                    text = livingStandardLabel(character.lifestyle.livingStandard),
                    bg = LifeGreen.copy(alpha = 0.12f),
                    fg = LifeGreen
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
        EventLogTone.MILESTONE -> GoldAccent
        EventLogTone.POSITIVE -> SuccessGreen
        EventLogTone.NEGATIVE -> CoralNegative
        EventLogTone.NEUTRAL -> InkTertiary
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
                    color = InkTertiary,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(HairlineSoft)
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
                            .background(GoldAccent.copy(alpha = 0.10f))
                            .border(
                                width = 1.dp,
                                color = GoldAccent.copy(alpha = 0.40f),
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
        colors = CardDefaults.cardColors(containerColor = CardMintBg),
        border = BorderStroke(1.dp, CardMintBorder),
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
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.section_year_quests).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent,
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
                            color = if (completedCount == totalCount) LifeGreen else GoldAccent
                        )
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = InkSecondary,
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
                        .background(SlateNavyCard.copy(alpha = 0.90f))
                        .border(0.5.dp, CardMintBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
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
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (done) {
                            Box(
                                modifier = Modifier
                                    .shimmer()
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(LifeGreenSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.year_quest_complete_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LifeGreenPressed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(RoyalIndigoSoft)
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
                        color = if (done) LifeGreen else GoldAccent,
                        trackColor = HairlineBorder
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
                            color = GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = if (done) stringResource(R.string.year_quest_complete_badge)
                            else stringResource(R.string.year_quest_progress, current.coerceAtMost(quest.target), quest.target),
                            style = com.maisha.game.ui.theme.TabularFigures.copy(
                                fontSize = 10.sp,
                                color = InkSecondary,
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
        color = InkTertiary,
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
            .border(1.dp, com.maisha.game.ui.theme.CardHoneyBorder, MaishaRadius.cardShape),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = com.maisha.game.ui.theme.CardHoneyBg)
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
                    color = InkPrimary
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
                    color = InkPrimary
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
        colors = CardDefaults.cardColors(containerColor = CardLavenderBg),
        border = BorderStroke(1.dp, CardLavenderBorder),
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
                        .background(GoldAccent.copy(alpha = 0.16f))
                        .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Smarts,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.section_bucket_spotlight).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 10.sp
                    )
                    Text(
                        text = bucketSpotlightTitle(goal.kind),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    if (goal.commitmentPaid > 0) {
                        Text(
                            text = stringResource(
                                R.string.format_bucket_commitment,
                                formatMoney(goal.commitmentPaid, countryCode)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(GoldAccent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.bucket_spotlight_pending),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = GoldAccent,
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
            color = InkTertiary,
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
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = milestoneTitle(id),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary,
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

