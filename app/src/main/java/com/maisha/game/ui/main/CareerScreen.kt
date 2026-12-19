// app/src/main/java/com/maisha/game/ui/main/CareerScreen.kt
package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import com.maisha.game.ui.theme.icons.rounded.AutoAwesome
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Schedule
import com.maisha.game.ui.theme.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import com.maisha.game.ui.theme.icons.rounded.Storefront
import com.maisha.game.ui.theme.icons.rounded.Stroller
import com.maisha.game.ui.theme.icons.rounded.Work
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.IllustrationCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.PassionTier
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.StudentFinance
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.data.model.GraduationHonors
import com.maisha.game.data.model.UniversityFunding
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.ClubPracticeIntensity
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.ExamPrepChoice
import com.maisha.game.data.model.SchoolActivity
import com.maisha.game.data.model.SchoolClique
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolPersonAction
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.OfficeAction
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.EducationEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.PoliticsEngine
import com.maisha.game.domain.PromotionAdvisorAction
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.CampaignAgenda
import com.maisha.game.ui.components.AcademicDossierCard
import com.maisha.game.ui.components.BusinessProgressionCard
import com.maisha.game.ui.components.CareerAdvisorPanel
import com.maisha.game.ui.components.CareerHeroCard
import com.maisha.game.ui.components.CareerSectionMedallion
import com.maisha.game.ui.components.CareerTimelineSection
import com.maisha.game.ui.components.FreelanceHubHeroCard
import com.maisha.game.ui.components.JobSeekerOrApprenticeHeroCard
import com.maisha.game.ui.kit.SkeletonCard
import com.maisha.game.ui.components.CategoryFilterChipRow
import com.maisha.game.ui.components.ClubProgressAndRivalPanel
import com.maisha.game.ui.components.ClubShieldBadge
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.ConfirmableActionHost
import com.maisha.game.ui.components.DrillDownRow
import com.maisha.game.ui.components.EmptyStateCard
import com.maisha.game.ui.components.FameSocialMediaBoard
import com.maisha.game.ui.components.TraitUiHelper
import com.maisha.game.ui.components.IllustrationImage
import com.maisha.game.ui.components.InsetCardContainer
import com.maisha.game.ui.components.InsetDivider
import com.maisha.game.ui.components.JobInterviewDialog
import com.maisha.game.ui.components.JobOpportunityCard
import com.maisha.game.ui.components.PoliticalCampaignBoard
import com.maisha.game.ui.components.RecordBadge
import com.maisha.game.ui.components.RetiredPensionDashboardCard
import com.maisha.game.ui.components.StatBar
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.TabPageHero
import com.maisha.game.ui.components.UniversityProgressOverview
import com.maisha.game.ui.components.WorkplaceRosterSheet
import com.maisha.game.ui.components.LocalCareer2Actions
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.domain.career.WorkLifeEngine
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.ui.components.CompetenciesAndTrainingSheet
import com.maisha.game.ui.components.CompensationBreakdownSheet
import com.maisha.game.ui.components.EmployerProfileCard
import com.maisha.game.ui.components.JobLossRecoverySheet
import com.maisha.game.ui.components.JobMarketBoardSheet
import com.maisha.game.ui.components.JobModeWorkDeskSheet
import com.maisha.game.ui.components.FreelanceAndLeapSheet
import com.maisha.game.ui.components.GoldenHandshakeFarewellModal
import com.maisha.game.ui.components.RetirementPlannerSheet
import com.maisha.game.ui.components.CareerTimelineSheet
import com.maisha.game.ui.components.ReviewDaySceneModal
import com.maisha.game.ui.components.WorkCultureCard
import com.maisha.game.ui.components.WorkLifeBalanceSheet
import com.maisha.game.ui.components.YearPlanSheet
import com.maisha.game.ui.components.ratingString
import com.maisha.game.ui.components.rememberConfirmableAction
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.illustrations.EmptyStateIllustrationView
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.ContextHeaderBanner
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.rememberContextBannerCollapseState
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaSpacing
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

private const val MIN_RETIREMENT_AGE = 60

private val schoolUiEngine by lazy { EducationEngine(RelocationEngine()) }

private enum class CareerCategory { ALL, WORK, SCHOOL, BUSINESS, POLITICS }

private enum class CareerSheet { NONE, CLASSMATES, CLUBS, UNIVERSITY, FAME, JOBS, JOB_LISTINGS, LICENSES, TRADE_SCHOOL, COMPETENCIES, YEAR_PLAN, JOB_MARKET, COMPENSATION, WORK_DESK, WORK_LIFE, JOB_LOSS, FREELANCE_LEAP, RETIREMENT_PLANNER, CAREER_TIMELINE }

private enum class CareerListContentType {
    Banner,
    Badge,
    Education,
    Politics,
    WorkState,
    JobHeader,
    JobListing,
    JobHistory,
    BusinessHeader,
    BusinessCard,
    StartBusiness
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareerScreen(
    character: Character,
    eligibleJobs: List<Job>,
    uiState: LifeUiState,
    snackbarHostState: SnackbarHostState,
    onApplyForJob: (String) -> Unit,
    onQuitJob: () -> Unit,
    onRetire: () -> Unit,
    retirementPensionEstimate: Int,
    onDropOut: () -> Unit,
    onStartBusiness: (String, BusinessIndustry, Int) -> Unit,
    onSellBusiness: (String) -> Unit,
    investmentTiers: List<Int>,
    onLaunchCampaign: (PoliticalOffice, Int) -> Unit,
    onPassTaxPolicy: (TaxPolicyType) -> Unit,
    onSetWorkEffort: (com.maisha.game.data.model.WorkEffort) -> Unit,
    onOfficeAction: (OfficeAction) -> Unit = {},
    onSetStudyEffort: (StudyEffort) -> Unit,
    onSyncExamSchedule: () -> Unit = {},
    onJoinSchoolClub: (SchoolClub) -> Unit,
    onPerformClubActivity: (ClubPracticeIntensity) -> Unit = {},
    onClaimClubMajorEvent: () -> Unit = {},
    onHostClubFundraiser: () -> Unit = {},
    onChallengeRivalSchool: () -> Unit = {},
    onLeaveSchoolClub: () -> Unit = {},
    onPerformSchoolActivity: (SchoolActivity, String?) -> Unit = { _, _ -> },
    onSchoolPersonInteraction: (String, SchoolPersonAction) -> Unit = { _, _ -> },
    onResolveExpulsionHearing: (com.maisha.game.data.model.ExpulsionHearingChoice) -> Unit = {},
    onServeDetention: () -> Unit = {},
    onApologizeToPrincipal: () -> Unit = {},
    onExamPrepChoice: (ExamPrepChoice) -> Unit = {},
    onEnrollInUniversity: (UniversityMajor, UniversityFunding) -> Unit = { _, _ -> },
    onCampusJob: () -> Unit = {},
    onInternship: () -> Unit = {},
    onRepayStudentLoan: (Int) -> Unit = {},
    onCampusMixer: () -> Unit = {},
    onProfessorOfficeHours: () -> Unit = {},
    onExamAllNighter: () -> Unit = {},
    onCampusRivalryPrank: () -> Unit = {},
    onStartCareerTrack: (CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit,
    onTrainTalent: (TalentTraining) -> Unit = {},
    onSignEndorsement: () -> Unit = {},
    onDropEndorsement: () -> Unit = {},
    onLeaveCareerTrack: () -> Unit = {},
    onWorkPartTime: (PartTimeJob) -> Unit = {},
    onExecuteSideHustle: (HustleType) -> Unit = {},
    onQuitPartTimeJob: () -> Unit = {},
    onRestStudentEnergy: () -> Unit = {},
    onWorkplaceAction: (String, WorkplaceAction) -> Unit = { _, _ -> },
    onWorkPipDeliverable: () -> Unit = {},
    onRebutPipWithHR: () -> Unit = {},
    onLeadClubStrategy: () -> Unit = {},
    onMentorClubJunior: () -> Unit = {},
    onExploreChildhoodAptitude: (ChildhoodAptitude) -> Unit = {},
    onPracticePassion: (ChildhoodAptitude?) -> Unit = {},
    onJoinSchoolClique: (SchoolClique) -> Unit = {},
    onMingleWithSchoolClique: () -> Unit = {},
    onRequestCurfewExtension: () -> Unit = {},
    onTriggerExamFocusCheck: (String?, String?) -> Unit = { _, _ -> },
    onStartJobInterview: (String) -> Unit = {},
    onAnswerJobInterview: (InterviewChoice) -> Unit = {},
    onDismissJobInterview: () -> Unit = {},
    onLaunchProductService: (String) -> Unit = {},
    onScaleExpandBusiness: (String) -> Unit = {},
    onPivotBusiness: (String, BusinessIndustry) -> Unit = { _, _ -> },
    onRaiseCapital: (String) -> Unit = {},
    onLiquidateBusiness: (String) -> Unit = {},
    onHireFamilyIntoBusiness: (String, String) -> Unit = { _, _ -> },
    onTakeLicenseExam: (CareerLicense) -> Unit = {},
    onEarnAdultSecondaryDiploma: () -> Unit = {},
    onEarnTradeCertificate: (TradeCertificate) -> Unit = {},
    onStartCampaignRun: (PoliticalOffice, CampaignAgenda, Int) -> Unit = { _, _, _ -> },
    onHoldCampaignRally: () -> Unit = {},
    onFundraiseCampaign: () -> Unit = {},
    onResolveElection: () -> Unit = {},
    onDeliverStateAddress: () -> Unit = {},
    onEnactSignatureReform: (CampaignAgenda) -> Unit = {},
    onHandlePoliticalScandal: (Boolean) -> Unit = {},
    onResignPoliticalOffice: () -> Unit = {},
    onCreateSocialAccount: () -> Unit = {},
    onPostSocialContent: () -> Unit = {},
    onBrandSponsorship: () -> Unit = {},
    onCreatorCollab: () -> Unit = {},
    onDigitalDetox: () -> Unit = {},
    onMonetizeSocialAds: () -> Unit = {},
    onHandleSocialDrama: (Boolean) -> Unit = {},
    onCareerMessageDismissed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dropOutConfirm = rememberConfirmableAction<Unit>()
    val retireConfirm = rememberConfirmableAction<Unit>()
    val startBusinessConfirm = rememberConfirmableAction<Unit>()
    val sellBusinessConfirm = rememberConfirmableAction<Business>()
    val scaleBusinessConfirm = rememberConfirmableAction<Business>()
    val liquidateBusinessConfirm = rememberConfirmableAction<Business>()
    var activePivotBusiness by remember { mutableStateOf<Business?>(null) }
    var activeHireFamilyBusiness by remember { mutableStateOf<Business?>(null) }
    val campaignConfirm = rememberConfirmableAction<PoliticalOffice>()
    val taxPolicyConfirm = rememberConfirmableAction<TaxPolicyType>()
    var selectedOffice by remember { mutableStateOf(PoliticalOffice.MAYOR) }

    val tiers = investmentTiers.ifEmpty {
        listOf(
            BusinessEngine.INVESTMENT_SMALL_KENYA,
            BusinessEngine.INVESTMENT_MEDIUM_KENYA,
            BusinessEngine.INVESTMENT_LARGE_KENYA
        )
    }
    var businessName by remember { mutableStateOf("") }
    var businessIndustry by remember { mutableStateOf(BusinessIndustry.TECH) }
    var businessInvestment by remember { mutableIntStateOf(tiers.first()) }

    ConfirmableActionHost(
        state = dropOutConfirm,
        onConfirmed = { onDropOut() }
    ) { _, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_drop_out_title),
            description = stringResource(R.string.dialog_drop_out_description),
            confirmLabel = stringResource(R.string.btn_drop_out),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = retireConfirm,
        onConfirmed = { onRetire() }
    ) { _, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_retire_title),
            description = stringResource(
                R.string.dialog_retire_description,
                formatMoney(retirementPensionEstimate, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_retire),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = startBusinessConfirm,
        onConfirmed = {
            onStartBusiness(businessName, businessIndustry, businessInvestment)
        }
    ) { _, onConfirm, onDismiss ->
        StartBusinessDialog(
            name = businessName,
            onNameChange = { businessName = it },
            industry = businessIndustry,
            onIndustryChange = { businessIndustry = it },
            investment = businessInvestment,
            onInvestmentChange = { businessInvestment = it },
            investmentTiers = tiers,
            countryCode = character.countryCode,
            playerMoney = character.stats.money,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = sellBusinessConfirm,
        onConfirmed = { business -> onSellBusiness(business.id) }
    ) { business, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_sell_business_title),
            description = stringResource(
                R.string.dialog_sell_business_description,
                business.name,
                formatMoney(business.valuation, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_sell_business),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = scaleBusinessConfirm,
        onConfirmed = { business -> onScaleExpandBusiness(business.id) }
    ) { business, onConfirm, onDismiss ->
        val cost = EconomyScaler.scaleAmount(25_000, character.countryCode) * (business.stage.ordinal + 1)
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_scale_title),
            description = stringResource(R.string.dialog_scale_desc, formatMoney(cost, character.countryCode)),
            confirmLabel = stringResource(R.string.btn_scale_expand),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = liquidateBusinessConfirm,
        onConfirmed = { business -> onLiquidateBusiness(business.id) }
    ) { business, onConfirm, onDismiss ->
        val estPayout = ((business.valuation * 0.20f) * (business.equityShare / 100f)).toInt()
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_liquidate_title),
            description = stringResource(
                R.string.dialog_liquidate_desc,
                business.name,
                formatMoney(estPayout, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_liquidate_business),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    activePivotBusiness?.let { biz ->
        var selectedIndustry by remember { mutableStateOf(BusinessIndustry.entries.first { it != biz.industry }) }
        val cost = EconomyScaler.scaleAmount(15_000, character.countryCode)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { activePivotBusiness = null },
            title = { Text(stringResource(R.string.dialog_pivot_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.dialog_pivot_desc, formatMoney(cost, character.countryCode)))
                    BusinessIndustry.entries.filter { it != biz.industry }.forEach { industry ->
                        FilterChip(
                            selected = selectedIndustry == industry,
                            onClick = { selectedIndustry = industry },
                            label = { Text(businessIndustryLabel(industry)) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPivotBusiness(biz.id, selectedIndustry)
                        activePivotBusiness = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text(stringResource(R.string.btn_pivot_business))
                }
            },
            dismissButton = {
                TextButton(onClick = { activePivotBusiness = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    activeHireFamilyBusiness?.let { biz ->
        val eligibleAllies = character.family.filter {
            it.alive && it.age >= BusinessEngine.MIN_BUSINESS_AGE && it.id !in biz.familyEmployeeIds
        }
        val hireCost = EconomyScaler.scaleAmount(BusinessEngine.HIRE_FAMILY_BONUS_KENYA, character.countryCode)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { activeHireFamilyBusiness = null },
            title = { Text(stringResource(R.string.dialog_hire_family_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(
                            R.string.dialog_hire_family_desc,
                            formatMoney(hireCost, character.countryCode)
                        )
                    )
                    eligibleAllies.forEach { person ->
                        OutlinedButton(
                            onClick = {
                                onHireFamilyIntoBusiness(biz.id, person.id)
                                activeHireFamilyBusiness = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${person.name} (${person.age}) · Bond ${person.relationshipLevel}%")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeHireFamilyBusiness = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    val campaignInvestment = EconomyScaler.scaleAmount(
        when (selectedOffice) {
            PoliticalOffice.MAYOR -> 50_000
            PoliticalOffice.GOVERNOR -> 200_000
            PoliticalOffice.PRESIDENT -> 500_000
        },
        character.countryCode
    )

    ConfirmableActionHost(
        state = campaignConfirm,
        onConfirmed = { office -> onLaunchCampaign(office, campaignInvestment) }
    ) { office, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_launch_campaign_title),
            description = stringResource(
                R.string.dialog_launch_campaign_body,
                officeLabel(office),
                formatMoney(campaignInvestment, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_launch_campaign),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = taxPolicyConfirm,
        onConfirmed = { policy -> onPassTaxPolicy(policy) }
    ) { policy, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_tax_policy_title),
            description = when (policy) {
                TaxPolicyType.TAX_CUTS -> stringResource(R.string.dialog_tax_cuts_body)
                TaxPolicyType.WEALTH_TAX -> stringResource(R.string.dialog_wealth_tax_body)
            },
            confirmLabel = stringResource(R.string.btn_pass_policy),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    LaunchedEffect(uiState.careerMessage) {
        uiState.careerMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onCareerMessageDismissed()
        }
    }

    uiState.activeJobInterview?.let { session ->
        JobInterviewDialog(
            session = session,
            onAnswerSelected = onAnswerJobInterview,
            onDismiss = onDismissJobInterview
        )
    }

    val currentJob = character.career.currentJob
    val isRetired = character.career.isRetired
    val isIncarcerated = character.criminalRecord.currentlyIncarcerated
    val isMilitaryCareer = currentJob?.isMilitary == true
    val showDeploymentBanner = character.career.pendingDeployment || character.career.isDeployed
    val militaryAccent = com.maisha.game.ui.theme.MonumentPalettes.MilitaryOlive // olive drab
    val eligibleIds = eligibleJobs.map { it.id }.toSet()
    val canStartBusiness = character.alive &&
        character.age >= BusinessEngine.MIN_BUSINESS_AGE &&
        !isIncarcerated &&
        !character.criminalRecord.awaitingTrial &&
        character.businesses.size < BusinessEngine.MAX_BUSINESSES
    val politicsEligible = character.alive &&
        character.age >= PoliticsEngine.MIN_OFFICE_AGE &&
        !isIncarcerated &&
        !character.criminalRecord.awaitingTrial
    val resources = LocalContext.current.resources
    val careerEngine = remember { CareerEngine(HealthEngine(), RelocationEngine()) }
    val politicsEngine = remember { PoliticsEngine(FinanceEngine()) }
    val isActivelyEnrolled = remember(character) {
        schoolUiEngine.isEnrolled(character) && !isIncarcerated
    }
    val canJoinOrManageClubs = remember(character) {
        schoolUiEngine.isSchoolClubEligible(character)
    }
    val canEnrollUni = remember(character.education, character.age, character.stats, character.alive) {
        schoolUiEngine.canEnrollInUniversity(character)
    }
    val showLoan = character.education.studentLoanBalance > 0
    val showHonors = character.education.stage == SchoolStage.GRADUATED &&
        character.education.graduationHonors != GraduationHonors.NONE &&
        character.education.graduationHonors != GraduationHonors.PASS
    val showGradOffer = character.education.pendingCareerTrackOffer &&
        character.education.stage == SchoolStage.GRADUATED &&
        character.career.careerTrack == CareerTrack.NONE &&
        character.education.universityMajor != null
    val showUniversityRow = !isIncarcerated && (
        canEnrollUni ||
            character.education.stage == SchoolStage.UNIVERSITY ||
            showLoan ||
            showHonors ||
            showGradOffer
        )
    val hasAnySchoolContent = isActivelyEnrolled || canJoinOrManageClubs || showUniversityRow
    val hireChance = if (!isRetired && !isIncarcerated && currentJob == null && character.alive) {
        (careerEngine.hireSuccessChance(character) * 100f).toInt()
    } else {
        null
    }

    val visibleCategories = remember(character.age, hasAnySchoolContent, isIncarcerated, politicsEligible, character.businesses.size) {
        if (isIncarcerated) {
            emptyList()
        } else {
            buildList {
                add(CareerCategory.ALL)
                add(CareerCategory.WORK)
                if (hasAnySchoolContent) add(CareerCategory.SCHOOL)
                if (character.age >= BusinessEngine.MIN_BUSINESS_AGE || character.businesses.isNotEmpty()) {
                    add(CareerCategory.BUSINESS)
                }
                if (politicsEligible ||
                    character.politics.campaignActiveFor != null ||
                    character.politics.currentOffice != null ||
                    character.politics.termsServed > 0
                ) {
                    add(CareerCategory.POLITICS)
                }
            }
        }
    }
    var selectedCategoryName by rememberSaveable { mutableStateOf(CareerCategory.ALL.name) }
    val category = visibleCategories.find { it.name == selectedCategoryName } ?: CareerCategory.ALL
    fun show(cat: CareerCategory): Boolean =
        category == CareerCategory.ALL || category == cat

    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var activeCareerSheet by rememberSaveable { mutableStateOf(CareerSheet.NONE) }

    LaunchedEffect(isIncarcerated, isActivelyEnrolled, canJoinOrManageClubs, showUniversityRow, isRetired) {
        val valid = when (activeCareerSheet) {
            CareerSheet.NONE -> true
            CareerSheet.CLASSMATES -> isActivelyEnrolled
            CareerSheet.CLUBS -> canJoinOrManageClubs
            CareerSheet.UNIVERSITY -> showUniversityRow
            CareerSheet.FAME -> !isIncarcerated && character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE
            CareerSheet.JOBS -> !isIncarcerated && !isRetired && character.age >= 16
            CareerSheet.JOB_LISTINGS -> !isIncarcerated && !isRetired && character.age >= 18
            CareerSheet.LICENSES -> !isIncarcerated && character.age >= CareerEngine.MIN_LICENSE_AGE
            CareerSheet.TRADE_SCHOOL -> !isIncarcerated && character.age >= EducationEngine.TRADE_ACADEMY_MIN_AGE
            CareerSheet.COMPETENCIES -> !isIncarcerated && !isRetired && character.age >= CompetencyEngine.MIN_TRAINING_AGE
            CareerSheet.YEAR_PLAN -> !isIncarcerated && !isRetired && character.career.currentJob != null
            CareerSheet.JOB_MARKET -> !isIncarcerated && !isRetired && character.age >= CareerEngine.MIN_JOB_AGE
            CareerSheet.COMPENSATION -> !isIncarcerated && !isRetired && character.career.currentJob != null
            CareerSheet.WORK_DESK -> !isIncarcerated && !isRetired && JobModeEngine.isModeActiveAndEnabled(character)
            CareerSheet.WORK_LIFE -> !isIncarcerated && !isRetired && character.career.currentJob != null
            CareerSheet.JOB_LOSS -> !isIncarcerated && !isRetired && character.age >= CareerEngine.MIN_JOB_AGE
            CareerSheet.FREELANCE_LEAP -> !isIncarcerated && !isRetired && character.age >= CareerEngine.MIN_JOB_AGE
            CareerSheet.RETIREMENT_PLANNER -> !isIncarcerated && character.age >= CareerEngine.MIN_JOB_AGE
            CareerSheet.CAREER_TIMELINE -> !isIncarcerated && character.age >= CareerEngine.MIN_JOB_AGE
        }
        if (!valid) activeCareerSheet = CareerSheet.NONE
    }

    val categoryLabels = visibleCategories.map { cat ->
        when (cat) {
            CareerCategory.ALL -> stringResource(R.string.chip_career_all)
            CareerCategory.WORK -> stringResource(R.string.chip_career_work)
            CareerCategory.SCHOOL -> stringResource(R.string.chip_career_school)
            CareerCategory.BUSINESS -> stringResource(R.string.chip_career_business)
            CareerCategory.POLITICS -> stringResource(R.string.chip_career_politics)
        }
    }

    val careerListState = rememberLazyListState()
    val bannerState = rememberContextBannerCollapseState()
    val careerContext = when {
        isIncarcerated -> MaishaContext.PRISON
        category == CareerCategory.BUSINESS -> MaishaContext.BUSINESS
        category == CareerCategory.POLITICS -> MaishaContext.POLITICS
        category == CareerCategory.SCHOOL ||
            (category == CareerCategory.ALL && isActivelyEnrolled && character.career.currentJob == null) -> MaishaContext.EDUCATION
        else -> MaishaContext.CAREER
    }
    val careerHeroIcon = when (careerContext) {
        MaishaContext.PRISON -> AppIcons.PrisonBars
        MaishaContext.BUSINESS -> AppIcons.BusinessBuilding
        MaishaContext.POLITICS -> AppIcons.GovernmentSeal
        MaishaContext.EDUCATION -> AppIcons.Education
        else -> AppIcons.Career
    }
    val careerHeroSubtitle = character.career.currentJob?.title
        ?: if (isRetired) {
            stringResource(R.string.career_subtitle_retired)
        } else if (isActivelyEnrolled) {
            stringResource(R.string.section_school_life)
        } else {
            character.countryCode
        }

    CompositionLocalProvider(LocalMaishaContext provides careerContext) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaishaKitTheme.tokens.canvas)
                .nestedScroll(
                    bannerState.createNestedScroll {
                        careerListState.firstVisibleItemIndex == 0 && careerListState.firstVisibleItemScrollOffset == 0
                    }
                )
                .semantics { isTraversalGroup = true }
        ) {
            ContextHeaderBanner(
                context = careerContext,
                title = stringResource(R.string.screen_career),
                subtitle = careerHeroSubtitle,
                leadingIcon = careerHeroIcon,
                scrollOffsetPx = bannerState.scrollOffsetPx,
                collapseRangePx = bannerState.collapseRangePx,
                expandedHeight = 96.dp,
                collapsedHeight = 56.dp
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (character.age >= 6 && visibleCategories.size > 1) {
                    CategoryFilterChipRow(
                        labels = categoryLabels,
                        selectedIndex = visibleCategories.indexOf(category).coerceAtLeast(0),
                        onSelected = { idx ->
                            visibleCategories.getOrNull(idx)?.let { selectedCategoryName = it.name }
                        },
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .semantics { traversalIndex = 0f }
                    )
                }
                LazyColumn(
                    state = careerListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics {
                            isTraversalGroup = true
                            traversalIndex = 1f
                        },
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
            if (uiState.isLoading) {
                items(3) {
                    SkeletonCard(modifier = Modifier.fillMaxWidth())
                }
            }
            if (showDeploymentBanner) {
                item(
                    key = "deployment_banner",
                    contentType = CareerListContentType.Banner
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaishaRadius.cardShape,
                        colors = CardDefaults.cardColors(containerColor = militaryAccent)
                    ) {
                        Text(
                            text = stringResource(R.string.banner_active_deployment),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (character.criminalRecord.hasRecord && show(CareerCategory.WORK)) {
                item(
                    key = "record_badge",
                    contentType = CareerListContentType.Badge
                ) {
                    RecordBadge(timesArrested = character.criminalRecord.timesArrested)
                }
            }

            if (character.age < 6) {
                item(key = "early_childhood") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = MaishaRadius.cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stroller,
                                    contentDescription = null,
                                    tint = MaishaKitTheme.tokens.positive.accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.early_childhood_career_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.early_childhood_career_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaishaKitTheme.tokens.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (character.age in 4..5) {
                    item(key = "early_aptitude") {
                        ChildhoodAptitudeCard(
                            character = character,
                            onExploreAptitude = onExploreChildhoodAptitude
                        )
                    }
                }
            } else if (isIncarcerated) {
                item(key = "prison_career_notice") {
                    EmptyState(
                        title = stringResource(R.string.career_prison_suspended_title),
                        body = stringResource(R.string.career_prison_suspended_desc),
                        icon = AppIcons.PrisonBars,
                        tone = Tone.DANGER,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                if (show(CareerCategory.SCHOOL) && hasAnySchoolContent) {
                    if (isActivelyEnrolled) {
                        if (character.age in 6..10) {
                            item(key = "childhood_aptitude") {
                                ChildhoodAptitudeCard(
                                    character = character,
                                    onExploreAptitude = onExploreChildhoodAptitude
                                )
                            }
                        } else if (character.age in 11..14) {
                            item(key = "school_clique") {
                                SchoolSocialStandingCard(
                                    character = character,
                                    onMingleWithClique = onMingleWithSchoolClique
                                )
                            }
                        } else if (character.age in 15..17) {
                            item(key = "parental_trust") {
                                ParentalTrustCurfewCard(
                                    character = character,
                                    onRequestCurfew = onRequestCurfewExtension
                                )
                            }
                        }

                        if (character.age >= 11) {
                            item(key = "passion_mastery_school") {
                                PassionMasteryCard(
                                    character = character,
                                    onPracticePassion = onPracticePassion
                                )
                            }
                        }

                        item(
                            key = "education",
                            contentType = CareerListContentType.Education
                        ) {
                            EducationSectionCard(
                                education = character.education,
                                countryCode = character.countryCode,
                                character = character,
                                onDropOut = { dropOutConfirm.request(Unit) },
                                onSetStudyEffort = onSetStudyEffort,
                                onExamPrepChoice = onExamPrepChoice,
                                onSyncExamSchedule = onSyncExamSchedule,
                                onTriggerExamFocusCheck = onTriggerExamFocusCheck
                            )
                        }
                    } else if (category == CareerCategory.SCHOOL) {
                        item(
                            key = "education_credential",
                            contentType = CareerListContentType.Education
                        ) {
                            EducationSectionCard(
                                education = character.education,
                                countryCode = character.countryCode,
                                character = character,
                                onDropOut = { dropOutConfirm.request(Unit) },
                                onSetStudyEffort = onSetStudyEffort,
                                onExamPrepChoice = onExamPrepChoice,
                                onSyncExamSchedule = onSyncExamSchedule,
                                onTriggerExamFocusCheck = onTriggerExamFocusCheck
                            )
                        }
                    }

                    item(key = "drill_school_group") {
                        InsetCardContainer(title = stringResource(R.string.section_school_life)) {
                            var hasAbove = false
                            if (isActivelyEnrolled) {
                                DrillDownRow(
                                    title = stringResource(R.string.section_school_life),
                                    subtitle = "Classmates, Teachers, Bully & Crush",
                                    icon = Icons.Rounded.Groups,
                                    iconTint = TealPrimary,
                                    trailingBadge = if (character.education.schoolPeople.isNotEmpty()) "${character.education.schoolPeople.size}" else null,
                                    insideContainer = true,
                                    onClick = { activeCareerSheet = CareerSheet.CLASSMATES }
                                )
                                hasAbove = true
                            }

                            if (canJoinOrManageClubs) {
                                if (hasAbove) InsetDivider()
                                DrillDownRow(
                                    title = stringResource(R.string.section_school_clubs),
                                    subtitle = character.education.schoolClub?.name ?: "Join a club or sports team",
                                    icon = Icons.Rounded.EmojiEvents,
                                    iconTint = MaishaKitTheme.tokens.warning.accent,
                                    trailingBadge = if (character.education.schoolClub != null) "Member" else null,
                                    insideContainer = true,
                                    onClick = { activeCareerSheet = CareerSheet.CLUBS }
                                )
                                hasAbove = true
                            }

                            if (showUniversityRow) {
                                if (hasAbove) InsetDivider()
                                DrillDownRow(
                                    title = stringResource(R.string.section_university_dashboard),
                                    subtitle = character.education.universityMajor?.courseLabel ?: "Degrees, Tuition & Loans",
                                    icon = Icons.Rounded.School,
                                    iconTint = MaishaKitTheme.tokens.positive.accent,
                                    insideContainer = true,
                                    onClick = { activeCareerSheet = CareerSheet.UNIVERSITY }
                                )
                            }
                        }
                    }
                }

                if (show(CareerCategory.WORK)) {
                    when {
                        isRetired -> {
                            item(
                                key = "retired",
                                contentType = CareerListContentType.WorkState
                            ) {
                                RetiredStateCard(
                                    pensionAmount = character.career.pensionAmount,
                                    countryCode = character.countryCode,
                                    age = character.age,
                                    jobHistoryCount = character.career.jobHistory.size
                                )
                            }
                        }
                        currentJob != null -> {
                            item(
                                key = "current_job",
                                contentType = CareerListContentType.WorkState
                            ) {
                                val selectBranch = LocalCareer2Actions.current.onSelectCareerBranch
                                CurrentJobCard(
                                    character = character,
                                    canRetire = character.age >= MIN_RETIREMENT_AGE,
                                    retirementPensionEstimate = retirementPensionEstimate,
                                    onQuitJob = onQuitJob,
                                    onRetire = { retireConfirm.request(Unit) },
                                    onSetWorkEffort = onSetWorkEffort,
                                    onSelectCareerBranch = selectBranch,
                                    onOfficeAction = onOfficeAction,
                                    onWorkplaceAction = onWorkplaceAction,
                                    onWorkPipDeliverable = onWorkPipDeliverable,
                                    onRebutPipWithHR = onRebutPipWithHR,
                                    onOpenYearPlan = { activeCareerSheet = CareerSheet.YEAR_PLAN }
                                )
                            }
                        }
                        !isActivelyEnrolled && character.age >= CareerEngine.MIN_JOB_AGE -> {
                            item(
                                key = "non_employed_hero",
                                contentType = CareerListContentType.WorkState
                            ) {
                                val actions2 = LocalCareer2Actions.current
                                if (character.career.freelanceState.isFreelancing) {
                                    FreelanceHubHeroCard(
                                        character = character,
                                        onOpenFreelanceHub = { activeCareerSheet = CareerSheet.FREELANCE_LEAP }
                                    )
                                } else {
                                    JobSeekerOrApprenticeHeroCard(
                                        character = character,
                                        hireChancePct = hireChance,
                                        onOpenJobMarket = { activeCareerSheet = CareerSheet.JOB_MARKET },
                                        onOpenRecovery = { activeCareerSheet = CareerSheet.JOB_LOSS }
                                    )
                                }
                            }
                        }
                    }
                }

                if (show(CareerCategory.POLITICS) &&
                    (category == CareerCategory.POLITICS ||
                        politicsEligible ||
                        character.politics.campaignActiveFor != null ||
                        character.politics.currentOffice != null ||
                        character.politics.termsServed > 0)
                ) {
                    item(
                        key = "politics",
                        contentType = CareerListContentType.Politics
                    ) {
                        PoliticalCampaignBoard(
                            character = character,
                            politicsEngine = politicsEngine,
                            onStartCampaign = onStartCampaignRun,
                            onHoldRally = onHoldCampaignRally,
                            onFundraise = onFundraiseCampaign,
                            onCastBallots = onResolveElection,
                            onStateAddress = onDeliverStateAddress,
                            onSignatureReform = onEnactSignatureReform,
                            onHandleScandal = onHandlePoliticalScandal,
                            onResignOffice = onResignPoliticalOffice,
                            onPassTaxPolicy = { taxPolicyConfirm.request(it) }
                        )
                    }
                }

                if (show(CareerCategory.WORK)) {
                    val showWorkGroupRows = !isRetired ||
                        character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE ||
                        character.career.acquiredLicenses.isNotEmpty()
                    if (showWorkGroupRows) {
                        item(key = "drill_work_group") {
                            val canWorkFullTime = character.age >= 18 && !isRetired
                            val canWorkPartTime = character.age >= 16 && !isRetired
                            val showLicenseRow = character.age >= CareerEngine.MIN_LICENSE_AGE &&
                                (!isRetired || character.career.acquiredLicenses.isNotEmpty())
                            InsetCardContainer(title = "Opportunities & Career") {
                                var hasWorkRowAbove = false
                                if (!isRetired) {
                                    DrillDownRow(
                                        title = stringResource(R.string.section_job_listings),
                                        subtitle = if (!canWorkFullTime) {
                                            stringResource(R.string.full_time_locked_age)
                                        } else if (currentJob != null) {
                                            "Search for new career openings"
                                        } else {
                                            "Browse positions in ${character.countryCode}"
                                        },
                                        icon = Icons.Rounded.Work,
                                        iconTint = MaishaKitTheme.tokens.positive.accent,
                                        enabled = canWorkFullTime,
                                        trailingBadge = if (canWorkFullTime && eligibleJobs.isNotEmpty()) {
                                            pluralStringResource(R.plurals.eligible_jobs_count, eligibleJobs.size, eligibleJobs.size)
                                        } else null,
                                        insideContainer = true,
                                        onClick = { if (canWorkFullTime) activeCareerSheet = CareerSheet.JOB_LISTINGS }
                                    )

                                    InsetDivider()

                                    DrillDownRow(
                                        title = stringResource(R.string.section_part_time_marketplace),
                                        subtitle = if (!canWorkPartTime) {
                                            stringResource(R.string.part_time_locked_age)
                                        } else {
                                            character.career.activePartTimeJob?.name ?: "Part-time work & freelance side hustles"
                                        },
                                        icon = Icons.Rounded.Storefront,
                                        iconTint = TealPrimary,
                                        enabled = canWorkPartTime,
                                        insideContainer = true,
                                        onClick = { if (canWorkPartTime) activeCareerSheet = CareerSheet.JOBS }
                                    )
                                    hasWorkRowAbove = true
                                }

                                if (character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE) {
                                    if (hasWorkRowAbove) InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_fame_talent_hub),
                                        subtitle = "Training, gigs & endorsements",
                                        icon = Icons.Rounded.Star,
                                        iconTint = MaishaKitTheme.tokens.warning.accent,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.FAME }
                                    )
                                    hasWorkRowAbove = true
                                }

                                if (showLicenseRow) {
                                    if (hasWorkRowAbove) InsetDivider()
                                    val earnedCount = character.career.acquiredLicenses.size
                                    DrillDownRow(
                                        title = stringResource(R.string.section_professional_licenses),
                                        subtitle = stringResource(R.string.desc_professional_licenses),
                                        icon = AppIcons.Achievements,
                                        iconTint = RoyalIndigo,
                                        trailingBadge = if (earnedCount > 0) "$earnedCount/5" else null,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.LICENSES }
                                    )
                                    hasWorkRowAbove = true
                                }

                                if (!isRetired && character.age >= EducationEngine.TRADE_ACADEMY_MIN_AGE) {
                                    if (hasWorkRowAbove) InsetDivider()
                                    val tradeCount = character.education.tradeCertificates.size
                                    val gedReady = schoolUiEngine.canEarnAdultSecondaryDiploma(character)
                                    DrillDownRow(
                                        title = stringResource(R.string.section_trade_academy),
                                        subtitle = stringResource(R.string.desc_trade_academy),
                                        icon = AppIcons.Education,
                                        iconTint = TealPrimary,
                                        trailingBadge = when {
                                            gedReady -> stringResource(R.string.badge_ged_available)
                                            tradeCount > 0 -> "$tradeCount/${TradeCertificate.entries.size}"
                                            else -> null
                                        },
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.TRADE_SCHOOL }
                                    )
                                    hasWorkRowAbove = true
                                }

                                if (!isRetired && character.age >= CareerEngine.MIN_JOB_AGE) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_job_market),
                                        subtitle = stringResource(R.string.desc_job_market),
                                        icon = AppIcons.Career,
                                        iconTint = MaishaKitTheme.tokens.positive.accent,
                                        trailingBadge = character.career.pendingOffers.takeIf { it.isNotEmpty() }?.size?.let { "$it offers" },
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.JOB_MARKET }
                                    )
                                }

                                if (currentJob != null && !isRetired) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_compensation),
                                        subtitle = stringResource(R.string.desc_compensation),
                                        icon = AppIcons.Wealth,
                                        iconTint = MaishaKitTheme.tokens.positive.accent,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.COMPENSATION }
                                    )
                                    InsetDivider()
                                    val (satNow, wlNow) = WorkLifeEngine.evaluateWorkLifeSnapshot(character)
                                    DrillDownRow(
                                        title = stringResource(R.string.section_work_life),
                                        subtitle = stringResource(R.string.desc_work_life_fmt, wlNow.weeklyHoursWorked, wlNow.commuteHoursPerWeek),
                                        icon = AppIcons.Health,
                                        iconTint = MaishaKitTheme.tokens.brand.accent,
                                        trailingBadge = "$satNow%",
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.WORK_LIFE }
                                    )
                                }

                                val deskSnapshot = if (currentJob != null && !isRetired) {
                                    JobModeEngine.describeDeskSnapshot(character)
                                } else {
                                    null
                                }
                                if (deskSnapshot != null) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_work_desk),
                                        subtitle = deskSnapshot.stageSubtitle,
                                        icon = AppIcons.Career,
                                        iconTint = MaishaKitTheme.tokens.brand.accent,
                                        trailingBadge = "${deskSnapshot.actionsRemaining}/${deskSnapshot.maxActionsPerYear}",
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.WORK_DESK }
                                    )
                                }

                                if (!isRetired && character.age >= CompetencyEngine.MIN_TRAINING_AGE) {
                                    if (hasWorkRowAbove) InsetDivider()
                                    val fitReport = careerEngine.roleFitReport(character)
                                    DrillDownRow(
                                        title = stringResource(R.string.section_competencies_training),
                                        subtitle = stringResource(R.string.desc_competencies_training),
                                        icon = AppIcons.Performance,
                                        iconTint = MaishaKitTheme.tokens.brand.accent,
                                        trailingBadge = if (currentJob != null) "${fitReport.fitScore}%" else null,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.COMPETENCIES }
                                    )
                                }

                                if (!isRetired && character.age >= CareerEngine.MIN_JOB_AGE &&
                                    (currentJob == null || character.career.unemploymentState.isActive || character.career.unemploymentGapYears > 0)
                                ) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_jobloss_recovery),
                                        subtitle = stringResource(R.string.desc_jobloss_recovery_fmt, character.career.unemploymentState.savingsRunwayMonths),
                                        icon = AppIcons.Career,
                                        iconTint = MaishaKitTheme.tokens.warning.accent,
                                        trailingBadge = if (character.career.unemploymentState.isActive) "${character.career.unemploymentState.savingsRunwayMonths}m" else null,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.JOB_LOSS }
                                    )
                                }

                                if (!isRetired && character.age >= CareerEngine.MIN_JOB_AGE) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_freelance_leap),
                                        subtitle = stringResource(R.string.desc_freelance_leap),
                                        leadingContent = {
                                            CareerSectionMedallion(icon = AppIcons.Wealth, tone = Tone.POSITIVE)
                                        },
                                        trailingBadge = if (character.career.freelanceState.isFreelancing) "ACTIVE" else null,
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.FREELANCE_LEAP }
                                    )
                                }

                                if (character.age >= CareerEngine.MIN_JOB_AGE) {
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_retire_planner),
                                        subtitle = stringResource(R.string.desc_retire_planner),
                                        leadingContent = {
                                            CareerSectionMedallion(icon = AppIcons.Career, tone = Tone.BRAND)
                                        },
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.RETIREMENT_PLANNER }
                                    )
                                    InsetDivider()
                                    DrillDownRow(
                                        title = stringResource(R.string.section_career_timeline),
                                        subtitle = stringResource(R.string.desc_career_timeline),
                                        leadingContent = {
                                            CareerSectionMedallion(icon = AppIcons.Performance, tone = Tone.INFO)
                                        },
                                        insideContainer = true,
                                        onClick = { activeCareerSheet = CareerSheet.CAREER_TIMELINE }
                                    )
                                }

                                if (character.age >= CareerEngine.MIN_JOB_AGE) {
                                    InsetDivider()
                                    val actions2 = LocalCareer2Actions.current
                                    WorkCultureCard(
                                        character = character,
                                        onCountryWorkAction = actions2.onCountryWorkAction
                                    )
                                }
                            }
                        }
                    }

                    if (!isActivelyEnrolled && character.age >= 11) {
                        item(key = "passion_mastery_adult") {
                            PassionMasteryCard(
                                character = character,
                                onPracticePassion = onPracticePassion
                            )
                        }
                    }

                    if (character.career.jobHistory.isNotEmpty()) {
                        item(
                            key = "job_history",
                            contentType = CareerListContentType.JobHistory
                        ) {
                            Column {
                                TextButton(onClick = { historyExpanded = !historyExpanded }) {
                                    Text(
                                        text = if (historyExpanded) {
                                            stringResource(R.string.btn_collapse_job_history)
                                        } else {
                                            stringResource(R.string.btn_expand_job_history)
                                        }
                                    )
                                }
                                if (historyExpanded) {
                                    Text(
                                        text = stringResource(
                                            R.string.format_job_history,
                                            character.career.jobHistory.joinToString(", ")
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (show(CareerCategory.BUSINESS)) {
                    item(
                        key = "business_header",
                        contentType = CareerListContentType.BusinessHeader
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.section_my_businesses),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary
                            )
                            if (character.businesses.isEmpty()) {
                                Spacer(modifier = Modifier.height(MaishaSpacing.sm))
                                Text(
                                    text = if (character.age < BusinessEngine.MIN_BUSINESS_AGE) {
                                        stringResource(R.string.full_time_locked_age)
                                    } else {
                                        stringResource(R.string.empty_businesses)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (character.businesses.isNotEmpty()) {
                        items(
                            items = character.businesses,
                            key = { it.id },
                            contentType = { CareerListContentType.BusinessCard }
                        ) { business ->
                            val hasHirableAllies = character.family.any {
                                it.alive &&
                                    it.age >= BusinessEngine.MIN_BUSINESS_AGE &&
                                    it.id !in business.familyEmployeeIds
                            }
                            BusinessProgressionCard(
                                business = business,
                                countryCode = character.countryCode,
                                onLaunchProduct = { onLaunchProductService(it) },
                                onScaleTeam = { scaleBusinessConfirm.request(business) },
                                onPivot = { activePivotBusiness = business },
                                onRaiseCapital = { onRaiseCapital(business.id) },
                                onSellBusiness = { sellBusinessConfirm.request(business) },
                                onLiquidateBusiness = { liquidateBusinessConfirm.request(business) },
                                canHireFamily = hasHirableAllies,
                                onHireFamily = { activeHireFamilyBusiness = it }
                            )
                        }
                    }

                    if (canStartBusiness) {
                        item(
                            key = "start_business",
                            contentType = CareerListContentType.StartBusiness
                        ) {
                            Button(
                                onClick = {
                                    businessName = ""
                                    businessIndustry = BusinessIndustry.TECH
                                    businessInvestment = tiers.first()
                                    startBusinessConfirm.request(Unit)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_start_business),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

        when (activeCareerSheet) {
            CareerSheet.CLASSMATES -> {
                SheetScaffold(
                    title = stringResource(R.string.section_school_life),
                    leadingIcon = AppIcons.Education,
                    tone = Tone.BRAND,
                    context = MaishaContext.EDUCATION,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    SchoolLifeSectionCard(
                        character = character,
                        onPerformSchoolActivity = onPerformSchoolActivity,
                        onSchoolPersonInteraction = onSchoolPersonInteraction,
                        onResolveExpulsionHearing = onResolveExpulsionHearing,
                        onServeDetention = onServeDetention,
                        onApologizeToPrincipal = onApologizeToPrincipal
                    )
                }
            }
            CareerSheet.CLUBS -> {
                SheetScaffold(
                    title = stringResource(R.string.section_school_clubs),
                    leadingIcon = AppIcons.SchoolClub,
                    tone = Tone.WARM,
                    context = MaishaContext.EDUCATION,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    SchoolClubSectionCard(
                        character = character,
                        onJoinSchoolClub = onJoinSchoolClub,
                        onPerformClubActivity = onPerformClubActivity,
                        onClaimClubMajorEvent = onClaimClubMajorEvent,
                        onHostClubFundraiser = onHostClubFundraiser,
                        onChallengeRivalSchool = onChallengeRivalSchool,
                        onLeadClubStrategy = onLeadClubStrategy,
                        onMentorClubJunior = onMentorClubJunior,
                        onLeaveSchoolClub = onLeaveSchoolClub
                    )
                }
            }
            CareerSheet.UNIVERSITY -> {
                SheetScaffold(
                    title = stringResource(R.string.section_university_dashboard),
                    leadingIcon = AppIcons.Education,
                    tone = Tone.POSITIVE,
                    context = MaishaContext.EDUCATION,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    UniversityDashboardCard(
                        character = character,
                        onEnrollInUniversity = onEnrollInUniversity,
                        onCampusJob = onCampusJob,
                        onInternship = onInternship,
                        onRepayStudentLoan = onRepayStudentLoan,
                        onStartCareerTrack = onStartCareerTrack,
                        onCampusMixer = onCampusMixer,
                        onProfessorOfficeHours = onProfessorOfficeHours,
                        onExamAllNighter = onExamAllNighter,
                        onCampusRivalryPrank = onCampusRivalryPrank,
                        onTriggerExamFocusCheck = onTriggerExamFocusCheck
                    )
                }
            }
            CareerSheet.FAME -> {
                SheetScaffold(
                    title = stringResource(R.string.section_fame_talent_hub),
                    leadingIcon = AppIcons.CreatorCollab,
                    tone = Tone.WARM,
                    context = MaishaContext.FAME,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    FameSocialMediaBoard(
                        character = character,
                        careerEngine = careerEngine,
                        onCreateAccount = onCreateSocialAccount,
                        onPostContent = onPostSocialContent,
                        onBrandSponsorship = onBrandSponsorship,
                        onCreatorCollab = onCreatorCollab,
                        onDigitalDetox = onDigitalDetox,
                        onMonetizeAds = onMonetizeSocialAds,
                        onHandleDrama = onHandleSocialDrama,
                        onTrainTalent = onTrainTalent,
                        onSignEndorsement = onSignEndorsement,
                        onDropEndorsement = onDropEndorsement,
                        onLeaveCareerTrack = onLeaveCareerTrack,
                        onStartCareerTrack = onStartCareerTrack,
                        onPracticeCareerTrack = onPracticeCareerTrack
                    )
                }
            }
            CareerSheet.JOBS -> {
                SheetScaffold(
                    title = stringResource(R.string.section_part_time_marketplace),
                    leadingIcon = AppIcons.SideHustle,
                    tone = Tone.INFO,
                    context = MaishaContext.CAREER,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    JobsAndSideHustlesCard(
                        character = character,
                        careerEngine = careerEngine,
                        onWorkPartTime = onWorkPartTime,
                        onExecuteSideHustle = onExecuteSideHustle,
                        onQuitPartTimeJob = onQuitPartTimeJob,
                        onRestStudentEnergy = onRestStudentEnergy
                    )
                }
            }
            CareerSheet.JOB_LISTINGS -> {
                SheetScaffold(
                    title = stringResource(R.string.section_job_listings),
                    subtitle = hireChance?.let { stringResource(R.string.format_hire_outlook, it) },
                    leadingIcon = AppIcons.Career,
                    tone = Tone.INFO,
                    context = MaishaContext.CAREER,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    if (eligibleJobs.isEmpty()) {
                        EmptyStateCard(
                            illustration = EmptyStateIllustration.ACTIONS,
                            title = stringResource(R.string.screen_career),
                            message = stringResource(R.string.empty_career_no_eligible)
                        )
                    } else {
                        val countryJobs = JobPool.getJobsForCountry(character.countryCode)
                        countryJobs.forEach { job ->
                            val isEligible = job.id in eligibleIds
                            val reason = jobIneligibilityReason(character, job)
                            JobOpportunityCard(
                                character = character,
                                job = job,
                                countryCode = character.countryCode,
                                isEligible = isEligible,
                                ineligibilityReason = reason,
                                onApply = {
                                    activeCareerSheet = CareerSheet.NONE
                                    onStartJobInterview(job.id)
                                }
                            )
                        }
                    }
                }
            }
            CareerSheet.LICENSES -> {
                SheetScaffold(
                    title = stringResource(R.string.section_professional_licenses),
                    subtitle = stringResource(R.string.desc_professional_licenses),
                    leadingIcon = AppIcons.LicenseBadge,
                    tone = Tone.BRAND,
                    context = MaishaContext.CAREER,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    CareerLicense.entries.forEach { license ->
                        val earned = license in character.career.acquiredLicenses
                        val eligible = careerEngine.canSitLicenseExam(character, license)
                        val fee = careerEngine.licenseExamFee(character, license)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (earned) MaishaKitTheme.tokens.pastels.mint.container else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (earned) MaishaKitTheme.tokens.pastels.mint.border else MaishaKitTheme.tokens.hairline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = careerEngine.licenseLabel(license),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.inkPrimary
                                    )
                                    Text(
                                        text = when (license) {
                                            CareerLicense.MEDICAL_BOARD -> "Unlocks Chief Surgeon · Req: Medicine/Nursing or Smarts 72+"
                                            CareerLicense.BAR_EXAM -> "Unlocks Senior Trial Partner · Req: Law or Smarts 70+"
                                            CareerLicense.ENGINEERING_CHARTER -> "Unlocks Principal Chartered Engineer · Req: Engineering/CS or Smarts 68+"
                                            CareerLicense.FLIGHT_COMMERCIAL -> "Unlocks Airline Captain · Req: Driver License, Health 65+, Smarts 60+"
                                            CareerLicense.EXECUTIVE_MBA -> "Unlocks Managing Director · Req: Business, Promotion or Smarts 65+"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaishaKitTheme.tokens.inkSecondary
                                    )
                                }
                                if (earned) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.badge_license_earned),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaishaKitTheme.tokens.positive.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                } else if (!character.career.isRetired) {
                                    Button(
                                        onClick = { onTakeLicenseExam(license) },
                                        enabled = eligible && character.stats.money >= fee,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.btn_sit_license_exam)} (${formatMoney(fee, character.countryCode)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            CareerSheet.TRADE_SCHOOL -> {
                SheetScaffold(
                    title = stringResource(R.string.section_trade_academy),
                    subtitle = stringResource(R.string.desc_trade_academy),
                    leadingIcon = AppIcons.TradeSkill,
                    tone = Tone.INFO,
                    context = MaishaContext.EDUCATION,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                ) {
                    if (character.education.nightSchoolAttendedThisYear) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaishaKitTheme.tokens.pastels.honey.container,
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.msg_adult_edu_done_year),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaishaKitTheme.tokens.warning.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (schoolUiEngine.canEarnAdultSecondaryDiploma(character) ||
                        (character.age >= 19 && character.education.stage != SchoolStage.GRADUATED &&
                            !(character.education.stage == SchoolStage.SECONDARY && character.education.kcseGrade != null))
                    ) {
                        val gedCost = schoolUiEngine.adultNightSchoolCost(character.countryCode)
                        val canEnrollGed = schoolUiEngine.canEarnAdultSecondaryDiploma(character)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaishaKitTheme.tokens.pastels.azure.container,
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.adult_ged_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalIndigo
                                )
                                Text(
                                    text = stringResource(R.string.adult_ged_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaishaKitTheme.tokens.inkSecondary
                                )
                                Button(
                                    onClick = onEarnAdultSecondaryDiploma,
                                    enabled = canEnrollGed && character.stats.money >= gedCost,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.btn_enroll_ged,
                                            formatMoney(gedCost, character.countryCode)
                                        ),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    TradeCertificate.entries.forEach { cert ->
                        val earned = cert in character.education.tradeCertificates
                        val eligible = schoolUiEngine.canEarnTradeCertificate(character, cert)
                        val fee = schoolUiEngine.tradeCertificateCost(character, cert)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (earned) MaishaKitTheme.tokens.pastels.mint.container else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (earned) MaishaKitTheme.tokens.pastels.mint.border else MaishaKitTheme.tokens.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cert.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.inkPrimary
                                    )
                                    Text(
                                        text = "${cert.unlockedJobTitle} · ${cert.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaishaKitTheme.tokens.inkSecondary
                                    )
                                }
                                if (earned) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.badge_certified),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaishaKitTheme.tokens.positive.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { onEarnTradeCertificate(cert) },
                                        enabled = eligible && character.stats.money >= fee,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.btn_certify_trade,
                                                formatMoney(fee, character.countryCode)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            CareerSheet.COMPETENCIES -> {
                val trainAction = LocalCareer2Actions.current.onTrainCompetency
                CompetenciesAndTrainingSheet(
                    character = character,
                    onTrainCompetency = trainAction,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.YEAR_PLAN -> {
                val actions2 = LocalCareer2Actions.current
                YearPlanSheet(
                    character = character,
                    onSetYearPlan = actions2.onSetYearPlan,
                    onApplyAutoPreset = actions2.onApplyAutoYearPlan,
                    onStartStretchProject = actions2.onStartStretchProject,
                    onShareStretchProject = actions2.onShareStretchProject,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.JOB_MARKET -> {
                val actions2 = LocalCareer2Actions.current
                JobMarketBoardSheet(
                    character = character,
                    onSubmitApplication = actions2.onSubmitJobApplication,
                    onNegotiateOffer = actions2.onNegotiateOffer,
                    onAcceptOffer = actions2.onAcceptJobOffer,
                    onResolveCounterOffer = actions2.onResolveCounterOffer,
                    onResignWithNotice = actions2.onResignWithNotice,
                    onReconnectContact = actions2.onReconnectNetworkContact,
                    onLaunchPanelInterview = actions2.onLaunchPanelInterviewForApp,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.COMPENSATION -> {
                val actions2 = LocalCareer2Actions.current
                CompensationBreakdownSheet(
                    character = character,
                    onCashOutEquityGrant = actions2.onCashOutEquityGrant,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.WORK_DESK -> {
                val actions2 = LocalCareer2Actions.current
                JobModeWorkDeskSheet(
                    character = character,
                    onPerformAction = actions2.onJobModeAction,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.WORK_LIFE -> {
                val actions2 = LocalCareer2Actions.current
                WorkLifeBalanceSheet(
                    character = character,
                    onLeaveAction = actions2.onWorkLifeAction,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.JOB_LOSS -> {
                val actions2 = LocalCareer2Actions.current
                JobLossRecoverySheet(
                    character = character,
                    onSelectGapExplanation = actions2.onSelectGapExplanation,
                    onComebackAction = actions2.onComebackAction,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.FREELANCE_LEAP -> {
                val actions2 = LocalCareer2Actions.current
                FreelanceAndLeapSheet(
                    character = character,
                    onEnterFreelance = actions2.onEnterFreelance,
                    onWorkGigShift = actions2.onWorkGigShift,
                    onPitchClient = actions2.onPitchFreelanceClient,
                    onCollectReceivables = actions2.onCollectFreelanceReceivables,
                    onContributeVoluntaryPension = actions2.onContributeVoluntaryPension,
                    onTakeLeapToStartup = actions2.onTakeLeapToStartup,
                    onSpinOutIntrapreneur = actions2.onSpinOutIntrapreneur,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.RETIREMENT_PLANNER -> {
                val actions2 = LocalCareer2Actions.current
                RetirementPlannerSheet(
                    character = character,
                    onActivatePhasedRetirement = actions2.onActivatePhasedRetirement,
                    onRetireGoldenHandshake = actions2.onRetireGoldenHandshake,
                    onPostRetirementConsult = actions2.onPostRetirementConsult,
                    onUnretire = actions2.onUnretire,
                    onContestAgeBiasRefresh = actions2.onContestAgeBiasRefresh,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.CAREER_TIMELINE -> {
                CareerTimelineSheet(
                    character = character,
                    onDismiss = { activeCareerSheet = CareerSheet.NONE }
                )
            }
            CareerSheet.NONE -> Unit
        }
        val reviewActions = LocalCareer2Actions.current
        character.career.pendingReviewSummary?.let { pendingReview ->
            ReviewDaySceneModal(
                character = character,
                review = pendingReview,
                onAppeal = reviewActions.onAppealPerformanceReview,
                onDismiss = reviewActions.onDismissReviewDay
            )
        }
        if (character.career.careerLegacy.pendingRetirementFarewell) {
            GoldenHandshakeFarewellModal(
                character = character,
                onDismiss = reviewActions.onDismissRetirementFarewell
            )
        }
    }
}

@Composable
private fun BusinessCard(
    business: Business,
    countryCode: String,
    onSell: () -> Unit
) {
    val profitColor = when {
        business.lastYearProfit > 0 -> MaishaKitTheme.tokens.positive.accent
        business.lastYearProfit < 0 -> MaishaKitTheme.tokens.danger.accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val profitLabel = when {
        business.lastYearProfit > 0 -> stringResource(
            R.string.format_business_profit,
            formatMoney(business.lastYearProfit, countryCode)
        )
        business.lastYearProfit < 0 -> stringResource(
            R.string.format_business_loss,
            formatMoney(-business.lastYearProfit, countryCode)
        )
        else -> stringResource(R.string.label_business_no_profit_yet)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaishaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = business.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = businessIndustryLabel(business.industry),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.format_business_valuation,
                    formatMoney(business.valuation, countryCode)
                ),
                style = MaterialTheme.typography.labelLarge,
                color = TealPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = profitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = profitColor
            )
            Text(
                text = stringResource(
                    R.string.format_business_employees,
                    business.employeeCount
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onSell,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.btn_sell_business))
            }
        }
    }
}

@Composable
private fun StartBusinessDialog(
    name: String,
    onNameChange: (String) -> Unit,
    industry: BusinessIndustry,
    onIndustryChange: (BusinessIndustry) -> Unit,
    investment: Int,
    onInvestmentChange: (Int) -> Unit,
    investmentTiers: List<Int>,
    countryCode: String,
    playerMoney: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val canAfford = playerMoney >= investment && name.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_start_business_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_start_business_description),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.label_business_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.label_business_industry),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BusinessIndustry.entries.take(3).forEach { option ->
                        FilterChip(
                            selected = industry == option,
                            onClick = { onIndustryChange(option) },
                            label = {
                                Text(
                                    text = businessIndustryLabel(option),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BusinessIndustry.entries.drop(3).forEach { option ->
                        FilterChip(
                            selected = industry == option,
                            onClick = { onIndustryChange(option) },
                            label = {
                                Text(
                                    text = businessIndustryLabel(option),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.label_initial_investment),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                investmentTiers.forEach { tier ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = investment == tier,
                                onClick = { onInvestmentChange(tier) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = investment == tier,
                            onClick = { onInvestmentChange(tier) }
                        )
                        Text(
                            text = formatMoney(tier, countryCode),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text(stringResource(R.string.btn_start_business))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun businessIndustryLabel(industry: BusinessIndustry): String = when (industry) {
    BusinessIndustry.TECH -> stringResource(R.string.industry_tech)
    BusinessIndustry.RETAIL -> stringResource(R.string.industry_retail)
    BusinessIndustry.FOOD -> stringResource(R.string.industry_food)
    BusinessIndustry.REAL_ESTATE -> stringResource(R.string.industry_real_estate)
    BusinessIndustry.ENTERTAINMENT -> stringResource(R.string.industry_entertainment)
}

@Composable
private fun RetiredStateCard(
    pensionAmount: Int,
    countryCode: String,
    age: Int = 65,
    jobHistoryCount: Int = 0
) {
    RetiredPensionDashboardCard(
        pensionAmount = pensionAmount,
        countryCode = countryCode,
        age = age,
        jobHistoryCount = jobHistoryCount
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversityDashboardCard(
    character: Character,
    onEnrollInUniversity: (UniversityMajor, UniversityFunding) -> Unit,
    onCampusJob: () -> Unit,
    onInternship: () -> Unit,
    onRepayStudentLoan: (Int) -> Unit,
    onStartCareerTrack: (CareerTrack) -> Unit,
    onCampusMixer: () -> Unit = {},
    onProfessorOfficeHours: () -> Unit = {},
    onExamAllNighter: () -> Unit = {},
    onCampusRivalryPrank: () -> Unit = {},
    onTriggerExamFocusCheck: (String?, String?) -> Unit = { _, _ -> }
) {
    val education = character.education
    val canEnroll = remember(character.education, character.age, character.stats, character.alive) {
        schoolUiEngine.canEnrollInUniversity(character)
    }
    val inUniversity = education.stage == SchoolStage.UNIVERSITY
    val showLoan = education.studentLoanBalance > 0
    val showHonors = education.stage == SchoolStage.GRADUATED &&
        education.graduationHonors != GraduationHonors.NONE &&
        education.graduationHonors != GraduationHonors.PASS
    val showGradOffer = education.pendingCareerTrackOffer &&
        education.stage == SchoolStage.GRADUATED &&
        character.career.careerTrack == CareerTrack.NONE &&
        education.universityMajor != null
    if (!canEnroll && !inUniversity && !showLoan && !showHonors && !showGradOffer) return

    var fundingMajor by remember { mutableStateOf<UniversityMajor?>(null) }
    val programYears = if (inUniversity) {
        schoolUiEngine.universityProgramYears(character)
    } else {
        0
    }
    val progressPercent = if (inUniversity) {
        schoolUiEngine.universityProgressPercent(character)
    } else {
        0
    }
    val campusPay = remember(character.countryCode) {
        schoolUiEngine.campusJobPay(character.countryCode)
    }
    val internStipend = remember(character.countryCode) {
        schoolUiEngine.internshipStipend(character.countryCode)
    }
    val repayQuarter = (education.studentLoanBalance / 4).coerceAtLeast(0)
        .coerceAtMost(character.stats.money)
    val repayHalf = (education.studentLoanBalance / 2).coerceAtLeast(0)
        .coerceAtMost(character.stats.money)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.section_university_dashboard),
                style = MaterialTheme.typography.labelMedium,
                color = MaishaKitTheme.tokens.warning.accent
            )

            if (inUniversity) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = education.universityMajor?.courseLabel
                        ?: education.courseOfStudy
                        ?: stringResource(R.string.edu_general_studies),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.university_year_progress,
                        education.currentGrade,
                        programYears
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                UniversityProgressOverview(
                    character = character,
                    progressPercent = progressPercent,
                    programYears = programYears
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (education.internshipYearsCompleted > 0) {
                    Text(
                        text = stringResource(
                            R.string.university_internships_done,
                            education.internshipYearsCompleted
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                education.universityFunding?.let { funding ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (funding) {
                            UniversityFunding.CASH ->
                                stringResource(R.string.university_funding_status_cash)
                            UniversityFunding.LOAN ->
                                stringResource(R.string.university_funding_status_loan)
                            UniversityFunding.SCHOLARSHIP ->
                                stringResource(R.string.university_funding_status_scholarship)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (education.tuitionPerYear > 0) {
                    Text(
                        text = stringResource(
                            R.string.university_tuition_label,
                            formatMoney(education.tuitionPerYear, character.countryCode)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.university_actions_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onCampusJob,
                        enabled = !education.campusJobDoneThisYear,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (education.campusJobDoneThisYear) {
                                stringResource(R.string.university_campus_job_done)
                            } else {
                                stringResource(
                                    R.string.university_campus_job,
                                    formatMoney(campusPay, character.countryCode)
                                )
                            },
                            maxLines = 2,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(
                        onClick = onInternship,
                        enabled = !education.internshipDoneThisYear &&
                            education.currentGrade >= 2,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = when {
                                education.currentGrade < 2 ->
                                    stringResource(R.string.university_internship_locked)
                                education.internshipDoneThisYear ->
                                    stringResource(R.string.university_internship_done)
                                else -> stringResource(
                                    R.string.university_internship,
                                    formatMoney(internStipend, character.countryCode)
                                )
                            },
                            maxLines = 2,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.university_social_life_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrillDownRow(
                        title = stringResource(R.string.university_action_mixer_title),
                        subtitle = stringResource(R.string.university_action_mixer_desc),
                        icon = AppIcons.Relationship,
                        iconTint = TealPrimary,
                        onClick = onCampusMixer
                    )
                    DrillDownRow(
                        title = stringResource(R.string.university_action_office_hours_title),
                        subtitle = stringResource(R.string.university_action_office_hours_desc),
                        icon = AppIcons.Education,
                        iconTint = MaishaKitTheme.tokens.positive.accent,
                        onClick = onProfessorOfficeHours
                    )
                    DrillDownRow(
                        title = stringResource(R.string.university_action_all_nighter_title),
                        subtitle = stringResource(R.string.university_action_all_nighter_desc),
                        icon = AppIcons.Performance,
                        iconTint = MaishaKitTheme.tokens.warning.accent,
                        onClick = onExamAllNighter
                    )
                    DrillDownRow(
                        title = stringResource(R.string.btn_exam_focus_check),
                        subtitle = stringResource(R.string.btn_exam_focus_check_desc),
                        icon = AppIcons.Performance,
                        iconTint = TealPrimary,
                        onClick = { onTriggerExamFocusCheck(null, null) }
                    )
                    DrillDownRow(
                        title = stringResource(R.string.university_action_prank_title),
                        subtitle = stringResource(R.string.university_action_prank_desc),
                        icon = AppIcons.Mischief,
                        iconTint = MaishaKitTheme.tokens.danger.accent,
                        onClick = onCampusRivalryPrank
                    )
                }
            }

            if (showGradOffer) {
                education.universityMajor?.let { gradMajor ->
                    val track = gradMajor.careerTrack
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.university_grad_offer_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.university_grad_offer_body,
                            gradMajor.courseLabel,
                            careerTrackLabel(track)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onStartCareerTrack(track) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text(
                            stringResource(
                                R.string.btn_start_grad_track,
                                careerTrackLabel(track)
                            )
                        )
                    }
                }
            }

            if (canEnroll) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.university_enroll_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.university_enroll_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.university_pick_major),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UniversityMajor.entries.chunked(2).forEach { rowMajors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMajors.forEach { major ->
                                val eligible = schoolUiEngine.isMajorEligible(character, major)
                                MajorSelectionCard(
                                    major = major,
                                    eligible = eligible,
                                    prerequisiteBadge = schoolUiEngine.majorPrerequisiteBadge(major),
                                    unlockPreview = schoolUiEngine.majorCareerUnlockRoles(major),
                                    lockHint = if (!eligible) {
                                        schoolUiEngine.majorEligibilityHint(character, major)
                                    } else {
                                        null
                                    },
                                    onClick = { fundingMajor = major },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowMajors.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            fundingMajor?.let { major ->
                UniversityFundingSheet(
                    character = character,
                    major = major,
                    onConfirm = { funding ->
                        onEnrollInUniversity(major, funding)
                        fundingMajor = null
                    },
                    onDismiss = { fundingMajor = null }
                )
            }

            if (showLoan) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.university_loan_balance,
                        formatMoney(education.studentLoanBalance, character.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.danger.accent
                )
                if (character.stats.money > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (repayQuarter > 0) {
                            OutlinedButton(
                                onClick = { onRepayStudentLoan(repayQuarter) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    stringResource(
                                        R.string.btn_repay_loan,
                                        formatMoney(repayQuarter, character.countryCode)
                                    ),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (repayHalf > repayQuarter) {
                            OutlinedButton(
                                onClick = { onRepayStudentLoan(repayHalf) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    stringResource(
                                        R.string.btn_repay_loan,
                                        formatMoney(repayHalf, character.countryCode)
                                    ),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
            if (showHonors) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.university_honors,
                        graduationHonorsLabel(education.graduationHonors)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.warning.accent
                )
            }
        }
    }
}

@Composable
private fun MajorSelectionCard(
    major: UniversityMajor,
    eligible: Boolean,
    prerequisiteBadge: String,
    unlockPreview: String,
    lockHint: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .heightIn(min = 148.dp)
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (eligible) TealPrimary.copy(alpha = 0.35f) else MaishaKitTheme.tokens.canvas,
                shape = shape
            )
            .background(if (eligible) Color.White else MaishaKitTheme.tokens.canvas)
            .alpha(if (eligible) 1f else 0.72f)
            .clickable(enabled = eligible, onClick = onClick)
            .padding(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = universityMajorIcon(major),
                contentDescription = null,
                tint = if (eligible) TealPrimary else MaishaKitTheme.tokens.inkTertiary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = universityMajorTitle(major),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!eligible) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.university_major_locked),
                    tint = MaishaKitTheme.tokens.inkTertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaishaKitTheme.tokens.canvas)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (eligible) {
                    prerequisiteBadge
                } else {
                    lockHint?.takeIf { it.isNotBlank() } ?: prerequisiteBadge
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (eligible) TealPrimary else MaishaKitTheme.tokens.danger.accent,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.university_major_years, major.programYears),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.university_major_unlocks, unlockPreview),
            style = MaterialTheme.typography.labelSmall,
            color = MaishaKitTheme.tokens.inkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversityFundingSheet(
    character: Character,
    major: UniversityMajor,
    onConfirm: (UniversityFunding) -> Unit,
    onDismiss: () -> Unit
) {
    val tuition = remember(major, character.countryCode) {
        schoolUiEngine.tuitionForMajor(major, character.countryCode)
    }
    val totalLiability = tuition * major.programYears
    val canPayCash = character.stats.money >= tuition && tuition > 0
    val scholarshipChance = remember(character.education, character.stats) {
        (schoolUiEngine.scholarshipSuccessChance(character) * 100).toInt()
    }
    var selectedFunding by remember { mutableStateOf(UniversityFunding.LOAN) }

    SheetScaffold(
        title = stringResource(
            R.string.university_funding_sheet_title,
            universityMajorTitle(major)
        ),
        subtitle = stringResource(
            R.string.university_tuition_label,
            formatMoney(tuition, character.countryCode)
        ) + " · " + stringResource(R.string.university_major_years, major.programYears),
        leadingIcon = AppIcons.Education,
        tone = Tone.BRAND,
        context = MaishaContext.EDUCATION,
        onDismiss = onDismiss,
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { onConfirm(selectedFunding) },
                    enabled = selectedFunding != UniversityFunding.CASH || canPayCash,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text(stringResource(R.string.university_confirm_enroll))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        }
    ) {
        Text(
            text = stringResource(
                R.string.university_major_unlocks,
                schoolUiEngine.majorCareerUnlockRoles(major)
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TealPrimary
        )
        Text(
            text = stringResource(R.string.university_pick_funding),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )

        FundingOptionRow(
            selected = selectedFunding == UniversityFunding.CASH,
            enabled = canPayCash,
            label = stringResource(R.string.university_funding_cash),
            supporting = if (canPayCash) {
                stringResource(
                    R.string.university_funding_cash_detail,
                    formatMoney(character.stats.money, character.countryCode),
                    formatMoney(tuition, character.countryCode)
                )
            } else {
                stringResource(R.string.university_funding_cash_short) + " · " +
                    stringResource(
                        R.string.university_funding_cash_detail,
                        formatMoney(character.stats.money, character.countryCode),
                        formatMoney(tuition, character.countryCode)
                    )
            },
            onClick = { selectedFunding = UniversityFunding.CASH }
        )
        FundingOptionRow(
            selected = selectedFunding == UniversityFunding.LOAN,
            enabled = true,
            label = stringResource(R.string.university_funding_loan),
            supporting = stringResource(
                R.string.university_funding_loan_detail,
                formatMoney(totalLiability, character.countryCode),
                major.programYears,
                StudentFinance.LOAN_INTEREST_PERCENT_MIN,
                StudentFinance.LOAN_INTEREST_PERCENT_MAX
            ),
            onClick = { selectedFunding = UniversityFunding.LOAN }
        )
        FundingOptionRow(
            selected = selectedFunding == UniversityFunding.SCHOLARSHIP,
            enabled = true,
            label = stringResource(R.string.university_funding_scholarship),
            supporting = stringResource(
                R.string.university_funding_scholarship_chance,
                scholarshipChance
            ) + " — " + stringResource(R.string.university_funding_scholarship_detail),
            onClick = { selectedFunding = UniversityFunding.SCHOLARSHIP }
        )
    }
}

@Composable
private fun FundingOptionRow(
    selected: Boolean,
    enabled: Boolean,
    label: String,
    supporting: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = when {
                    !enabled -> MaishaKitTheme.tokens.canvas
                    selected -> TealPrimary
                    else -> MaishaKitTheme.tokens.canvas
                },
                shape = RoundedCornerShape(12.dp)
            )
            .background(if (selected && enabled) TealPrimary.copy(alpha = 0.06f) else Color.White)
            .alpha(if (enabled) 1f else 0.5f)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick.takeIf { enabled },
            enabled = enabled
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun universityMajorTitle(major: UniversityMajor): String = when (major) {
    UniversityMajor.COMPUTER_SCIENCE -> stringResource(R.string.major_computer_science)
    UniversityMajor.LAW -> stringResource(R.string.major_law)
    UniversityMajor.MEDICINE -> stringResource(R.string.major_medicine)
    UniversityMajor.BUSINESS -> stringResource(R.string.major_business)
    UniversityMajor.COMMUNICATIONS -> stringResource(R.string.major_arts)
    UniversityMajor.ENGINEERING -> stringResource(R.string.major_engineering)
    UniversityMajor.NURSING -> stringResource(R.string.major_nursing)
}

private fun universityMajorIcon(major: UniversityMajor): ImageVector = when (major) {
    UniversityMajor.COMPUTER_SCIENCE, UniversityMajor.ENGINEERING -> AppIcons.Smarts
    UniversityMajor.LAW -> AppIcons.Career
    UniversityMajor.MEDICINE, UniversityMajor.NURSING -> AppIcons.Health
    UniversityMajor.BUSINESS -> AppIcons.Money
    UniversityMajor.COMMUNICATIONS -> AppIcons.Looks
}

@Composable
private fun graduationHonorsLabel(honors: GraduationHonors): String = when (honors) {
    GraduationHonors.NONE -> ""
    GraduationHonors.PASS -> stringResource(R.string.honors_pass)
    GraduationHonors.CUM_LAUDE -> stringResource(R.string.honors_cum_laude)
    GraduationHonors.MAGNA_CUM_LAUDE -> stringResource(R.string.honors_magna_cum_laude)
    GraduationHonors.SUMMA_CUM_LAUDE -> stringResource(R.string.honors_summa_cum_laude)
    GraduationHonors.FIRST_CLASS -> stringResource(R.string.honors_first_class)
}

@Composable
private fun EducationSectionCard(
    education: EducationState,
    countryCode: String,
    character: Character,
    onDropOut: () -> Unit,
    onSetStudyEffort: (StudyEffort) -> Unit,
    onExamPrepChoice: (ExamPrepChoice) -> Unit,
    onSyncExamSchedule: () -> Unit,
    onTriggerExamFocusCheck: (String?, String?) -> Unit = { _, _ -> }
) {
    val resources = LocalContext.current.resources
    val studyEffortEnabled = schoolUiEngine.isEnrolled(character) &&
        !character.criminalRecord.currentlyIncarcerated
    val canDropOut = schoolUiEngine.canVoluntarilyDropOut(character)
    val effortOutlook = when (education.plannedStudyEffort) {
        StudyEffort.SLACK -> stringResource(R.string.study_effort_outlook_slack)
        StudyEffort.NORMAL -> stringResource(R.string.study_effort_outlook_normal)
        StudyEffort.HARD -> stringResource(R.string.study_effort_outlook_hard)
    }

    LaunchedEffect(education.stage, education.currentGrade, education.pendingExams.size) {
        if (studyEffortEnabled && education.pendingExams.isEmpty()) {
            onSyncExamSchedule()
        }
    }

    val imminentExams = education.pendingExams.filter { it.yearsUntilDue <= 0 }
    val upcomingExams = education.pendingExams.filter { it.yearsUntilDue == 1 }
    val showExamBanner = studyEffortEnabled &&
        (imminentExams.isNotEmpty() || upcomingExams.isNotEmpty() || education.examStress >= 35)
    val preparedness = remember(character.education, character.stats) {
        schoolUiEngine.examPreparednessPercent(character)
    }
    val passChance = remember(character.education, character.stats) {
        (schoolUiEngine.calculateExamPassChance(character) * 100).toInt()
    }
    val outlook = remember(preparedness, education.examStress, education.plannedCheatOnExam) {
        schoolUiEngine.examOutlookTip(
            preparedness,
            education.examStress,
            education.plannedCheatOnExam
        )
    }
    val bannerColor = when {
        education.plannedCheatOnExam || education.examStress >= 70 || preparedness < 40 ->
            MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.14f)
        preparedness >= 70 -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.14f)
        else -> MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.14f)
    }

    if (studyEffortEnabled) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AcademicDossierCard(
                character = character,
                education = education,
                countryCode = countryCode,
                onSetStudyEffort = onSetStudyEffort
            )

            val hasWarningsOrExams = schoolUiEngine.hasDisciplineWarning(character) ||
                showExamBanner ||
                education.lastExamSummary != null ||
                canDropOut

            if (hasWarningsOrExams) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaishaRadius.cardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (schoolUiEngine.hasDisciplineWarning(character)) {
                            DisciplineStatusBanner(character = character)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        education.lastExamSummary?.let { summary ->
                            Text(
                                text = stringResource(R.string.format_last_exam, summary),
                                style = MaterialTheme.typography.labelSmall,
                                color = TealPrimary
                            )
                        }

                        if (showExamBanner) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = bannerColor)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.exam_alert_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            preparedness < 40 || education.examStress >= 70 -> MaishaKitTheme.tokens.danger.accent
                                            preparedness >= 70 -> MaishaKitTheme.tokens.positive.accent
                                            else -> MaishaKitTheme.tokens.warning.accent
                                        }
                                    )
                                    Text(
                                        text = when {
                                            imminentExams.isNotEmpty() -> stringResource(
                                                R.string.exam_alert_imminent,
                                                imminentExams.joinToString { it.title }
                                            )
                                            upcomingExams.isNotEmpty() -> stringResource(
                                                R.string.exam_alert_upcoming,
                                                upcomingExams.joinToString { it.title }
                                            )
                                            else -> stringResource(R.string.exam_alert_stress_only)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    Text(
                                        text = outlook,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    StatBar(
                                        type = StatType.SMARTS,
                                        value = preparedness,
                                        label = stringResource(R.string.label_exam_preparedness)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StatBar(
                                        type = StatType.STRESS,
                                        value = education.examStress,
                                        label = stringResource(R.string.label_exam_stress)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.format_exam_pass_chance, passChance),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (education.plannedCheatOnExam) {
                                        Text(
                                            text = stringResource(R.string.exam_cheat_plan_active),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaishaKitTheme.tokens.danger.accent,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                    if (!education.examPrepDoneThisYear && imminentExams.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = stringResource(R.string.section_exam_prep),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onExamPrepChoice(ExamPrepChoice.STUDY_HARD) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.exam_prep_study_hard),
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onExamPrepChoice(ExamPrepChoice.STUDY_NORMAL) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.exam_prep_study_normal),
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onExamPrepChoice(ExamPrepChoice.CRAM) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.exam_prep_cram),
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onExamPrepChoice(ExamPrepChoice.CHEAT) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.exam_prep_cheat),
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    } else if (education.examPrepDoneThisYear) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.exam_prep_used),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (imminentExams.isNotEmpty() || upcomingExams.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                val topExam = imminentExams.firstOrNull() ?: upcomingExams.firstOrNull()
                                                onTriggerExamFocusCheck(topExam?.title, null)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Performance,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = Color.White
                                                )
                                                Text(
                                                    text = stringResource(R.string.btn_exam_focus_check),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (canDropOut) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onDropOut,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.btn_drop_out))
                            }
                        }
                    }
                }
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaishaRadius.cardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.label_education),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaishaKitTheme.tokens.warning.accent
                )
                if (schoolUiEngine.hasDisciplineWarning(character)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    DisciplineStatusBanner(character = character)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = EducationFormatter.formatStatus(education, resources, countryCode, character.age),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (studyEffortEnabled && education.gpa > 0f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.format_gpa, education.gpa),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                education.lastExamSummary?.let { summary ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.format_last_exam, summary),
                        style = MaterialTheme.typography.labelSmall,
                        color = TealPrimary
                    )
                }
                if (canDropOut) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onDropOut,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_drop_out))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolLifeSectionCard(
    character: Character,
    onPerformSchoolActivity: (SchoolActivity, String?) -> Unit,
    onSchoolPersonInteraction: (String, SchoolPersonAction) -> Unit,
    onResolveExpulsionHearing: (com.maisha.game.data.model.ExpulsionHearingChoice) -> Unit,
    onServeDetention: () -> Unit,
    onApologizeToPrincipal: () -> Unit
) {
    val enrolled = schoolUiEngine.isEnrolled(character) && !character.criminalRecord.currentlyIncarcerated
    if (!enrolled) return

    val available = remember(
        character.education,
        character.age,
        character.alive,
        character.criminalRecord.currentlyIncarcerated
    ) {
        schoolUiEngine.availableSchoolActivities(character)
    }
    var pendingActivity by remember { mutableStateOf<SchoolActivity?>(null) }
    var selectedPersonId by remember { mutableStateOf<String?>(null) }
    val people = character.education.schoolPeople
    val selectedPerson = people.find { it.id == selectedPersonId }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.section_school_life),
                style = MaterialTheme.typography.labelMedium,
                color = MaishaKitTheme.tokens.warning.accent
            )
            if (schoolUiEngine.hasDisciplineWarning(character)) {
                Spacer(modifier = Modifier.height(6.dp))
                DisciplineStatusBanner(character = character)
            }
            if (character.education.pendingExpulsionHearing) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.expulsion_hearing_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            onResolveExpulsionHearing(
                                com.maisha.game.data.model.ExpulsionHearingChoice.MERCY
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text(stringResource(R.string.btn_hearing_mercy))
                    }
                    OutlinedButton(
                        onClick = {
                            onResolveExpulsionHearing(
                                com.maisha.game.data.model.ExpulsionHearingChoice.TRANSFER
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_hearing_transfer))
                    }
                    OutlinedButton(
                        onClick = {
                            onResolveExpulsionHearing(
                                com.maisha.game.data.model.ExpulsionHearingChoice.DEFIANT
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_hearing_defiant))
                    }
                }
            } else if (
                character.education.detentionCountThisYear > 0 ||
                character.education.onProbation
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onServeDetention,
                        enabled = !character.education.detentionServedThisYear &&
                            character.education.detentionCountThisYear > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (character.education.detentionServedThisYear) {
                                stringResource(R.string.btn_serve_detention_done)
                            } else {
                                stringResource(R.string.btn_serve_detention)
                            },
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onApologizeToPrincipal,
                        enabled = !character.education.principalAppealDoneThisYear,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (character.education.principalAppealDoneThisYear) {
                                stringResource(R.string.btn_principal_appeal_done)
                            } else {
                                stringResource(
                                    R.string.btn_principal_appeal,
                                    formatMoney(
                                        EducationEngine.principalAppealCost(character.countryCode),
                                        character.countryCode
                                    )
                                )
                            },
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.format_school_reputation,
                    character.education.schoolReputation
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(
                type = StatType.HAPPINESS,
                value = character.education.schoolReputation,
                label = stringResource(R.string.label_school_reputation)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    character.education.academicActionDoneThisYear &&
                        character.education.socialActionDoneThisYear ->
                        stringResource(R.string.school_actions_both_done)
                    character.education.academicActionDoneThisYear ->
                        stringResource(R.string.school_actions_academic_done)
                    character.education.socialActionDoneThisYear ->
                        stringResource(R.string.school_actions_social_done)
                    else -> stringResource(R.string.school_actions_available)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.section_classmates),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.school_tap_person_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
            if (people.isEmpty()) {
                Text(
                    text = stringResource(R.string.school_empty_people),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    people.forEach { person ->
                        SchoolPersonCard(
                            person = person,
                            onAction = { action -> onSchoolPersonInteraction(person.id, action) },
                            onClick = { selectedPersonId = person.id }
                        )
                    }
                }
            }

            if (available.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.section_school_activities),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    available.forEach { activity ->
                        val blocked = schoolActivityBlocked(character, activity)
                        OutlinedButton(
                            onClick = {
                                if (schoolActivityNeedsPersonPick(activity)) {
                                    pendingActivity = activity
                                } else {
                                    onPerformSchoolActivity(activity, null)
                                }
                            },
                            enabled = !blocked,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(schoolActivityLabel(activity))
                        }
                    }
                }
            }
        }
    }

    pendingActivity?.let { activity ->
        val candidates = peopleForActivity(character, activity)
        AlertDialog(
            onDismissRequest = { pendingActivity = null },
            title = { Text(schoolActivityLabel(activity)) },
            text = {
                if (candidates.isEmpty()) {
                    Text(stringResource(R.string.msg_school_person_missing))
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        candidates.forEach { person ->
                            TextButton(
                                onClick = {
                                    onPerformSchoolActivity(activity, person.id)
                                    pendingActivity = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.school_pick_person,
                                        person.name
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingActivity = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    selectedPerson?.let { person ->
        SchoolPersonActionSheet(
            character = character,
            person = person,
            onAction = { action ->
                onSchoolPersonInteraction(person.id, action)
                selectedPersonId = null
            },
            onDismiss = { selectedPersonId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolPersonActionSheet(
    character: Character,
    person: SchoolPerson,
    onAction: (SchoolPersonAction) -> Unit,
    onDismiss: () -> Unit
) {
    val actions = remember(character, person.id, person.role, person.age) {
        schoolUiEngine.availableSchoolPersonActions(character, person.id)
    }
    val giftCost = remember(character.countryCode, character.age) {
        schoolUiEngine.schoolGiftCost(character)
    }
    val expression = remember(person.relationshipLevel) {
        when {
            person.relationshipLevel >= 65 -> com.maisha.game.data.model.Expression.HAPPY
            person.relationshipLevel <= 35 -> com.maisha.game.data.model.Expression.SAD
            else -> com.maisha.game.data.model.Expression.NEUTRAL
        }
    }

    SheetScaffold(
        title = person.name,
        subtitle = buildString {
            append(schoolRoleLabel(person.role))
            person.subject?.let { append(" · ").append(it) }
        },
        leadingIcon = AppIcons.Education,
        tone = Tone.BRAND,
        context = MaishaContext.EDUCATION,
        onDismiss = onDismiss
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarImage(
                config = person.avatarConfig,
                size = 72.dp,
                age = person.age,
                expression = expression,
                seed = person.id
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.format_age, person.age),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildString {
                        append(schoolRoleLabel(person.role))
                        person.subject?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TealPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        StatBar(
            type = StatType.HAPPINESS,
            value = person.relationshipLevel,
            label = stringResource(R.string.label_school_bond)
        )

        if (person.traits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.label_school_traits),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = person.traits.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        person.status?.let { status ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.label_school_status),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.label_school_secret),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = when {
                person.secretRevealed && !person.secret.isNullOrBlank() -> person.secret
                person.secret.isNullOrBlank() -> stringResource(R.string.school_secret_none)
                else -> stringResource(R.string.school_secret_locked)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (person.secretRevealed) MaishaKitTheme.tokens.danger.accent else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.section_school_person_actions),
            style = MaterialTheme.typography.labelMedium,
            color = MaishaKitTheme.tokens.warning.accent
        )
        Spacer(modifier = Modifier.height(8.dp))

        val rows = actions.chunked(2)
        rows.forEach { rowActions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowActions.forEach { action ->
                    val label = when (action) {
                        SchoolPersonAction.CHAT -> stringResource(R.string.school_action_chat)
                        SchoolPersonAction.COMPLIMENT -> stringResource(R.string.school_action_compliment)
                        SchoolPersonAction.INSULT -> stringResource(R.string.school_action_insult)
                        SchoolPersonAction.ASK_OUT -> stringResource(R.string.school_action_ask_out)
                        SchoolPersonAction.SPREAD_RUMOR -> stringResource(R.string.school_action_spread_rumor)
                        SchoolPersonAction.PASS_NOTE -> stringResource(R.string.school_action_pass_note)
                        SchoolPersonAction.BEFRIEND_BULLY -> stringResource(R.string.school_action_befriend_bully)
                        SchoolPersonAction.JOIN_CLIQUE -> stringResource(R.string.school_action_join_clique)
                        SchoolPersonAction.BRIBE_GIFT -> stringResource(
                            R.string.school_action_gift_cost,
                            formatMoney(giftCost, character.countryCode)
                        )
                    }
                    OutlinedButton(
                        onClick = { onAction(action) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        enabled = action != SchoolPersonAction.BRIBE_GIFT ||
                            character.stats.money >= giftCost
                    ) {
                        Text(text = label, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
                if (rowActions.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.btn_cancel))
        }
    }
}

@Composable
private fun SchoolPersonCard(
    person: SchoolPerson,
    onAction: (SchoolPersonAction) -> Unit,
    onClick: () -> Unit
) {
    val (roleLabelRes, roleBg, roleTextColor) = when (person.role) {
        SchoolRole.BULLY -> Triple(R.string.school_role_bully, MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.15f), MaishaKitTheme.tokens.danger.accent)
        SchoolRole.CRUSH -> Triple(
            R.string.school_role_crush,
            MaishaKitTheme.tokens.pastels.rose.container,
            MaishaKitTheme.tokens.accentPink
        )
        SchoolRole.TEACHER -> Triple(R.string.school_role_teacher, TealPrimary.copy(alpha = 0.15f), TealPrimary)
        SchoolRole.BEST_CLASSMATE -> Triple(R.string.school_role_best, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.2f), MaishaKitTheme.tokens.warning.accent)
        SchoolRole.CLASSMATE -> Triple(R.string.school_role_classmate, MaishaKitTheme.tokens.surfaceSunken, MaishaKitTheme.tokens.inkSecondary)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surface),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val initials = person.name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
                    .let { if (it.isEmpty()) "?" else if (it.size == 1) it[0].take(2).uppercase() else "${it[0].first()}${it[1].first()}".uppercase() }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(roleTextColor.copy(alpha = 0.16f))
                        .border(1.dp, roleTextColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = com.maisha.game.ui.theme.TabularFigures.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = roleTextColor
                        )
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = roleTextColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, roleTextColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = stringResource(roleLabelRes).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roleTextColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                fontSize = 9.sp
                            )
                        }
                        if (person.clique != SchoolClique.UNAFFILIATED) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaishaKitTheme.tokens.surfaceSunken,
                                border = BorderStroke(0.5.dp, MaishaKitTheme.tokens.hairline)
                            ) {
                                Text(
                                    text = person.clique.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            person.subject?.let { append(it) }
                            if (person.traits.isNotEmpty()) {
                                if (person.subject != null) append(" · ")
                                append(person.traits.first())
                            }
                        }.ifEmpty { stringResource(R.string.school_role_classmate) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }

                val bond = person.relationshipLevel.coerceIn(0, 100)
                val bondColor = when {
                    bond > 60 -> com.maisha.game.ui.theme.EmeraldCash
                    bond >= 30 -> com.maisha.game.ui.theme.AmberWarning
                    else -> com.maisha.game.ui.theme.CrimsonDanger
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.width(52.dp)
                ) {
                    Text(
                        text = "$bond%",
                        style = com.maisha.game.ui.theme.TabularFigures.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = bondColor
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaishaKitTheme.tokens.surfaceSunken)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(bond / 100f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(bondColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (person.relationshipLevel / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = when {
                    person.relationshipLevel >= 70 -> MaishaKitTheme.tokens.positive.accent
                    person.relationshipLevel >= 40 -> TealPrimary
                    else -> MaishaKitTheme.tokens.danger.accent
                },
                trackColor = MaishaKitTheme.tokens.surfaceSunken
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (person.role) {
                    SchoolRole.BULLY -> {
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_stand_up),
                            color = MaishaKitTheme.tokens.danger.accent,
                            onClick = { onAction(SchoolPersonAction.INSULT) },
                            modifier = Modifier.weight(1f)
                        )
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_befriend),
                            color = TealPrimary,
                            onClick = { onAction(SchoolPersonAction.BEFRIEND_BULLY) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SchoolRole.CRUSH -> {
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_flirt),
                            color = MaishaKitTheme.tokens.accentPink,
                            onClick = { onAction(SchoolPersonAction.COMPLIMENT) },
                            modifier = Modifier.weight(1f)
                        )
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_ask_out),
                            color = MaishaKitTheme.tokens.warning.accent,
                            onClick = { onAction(SchoolPersonAction.ASK_OUT) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SchoolRole.TEACHER -> {
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_consult),
                            color = TealPrimary,
                            onClick = { onAction(SchoolPersonAction.CHAT) },
                            modifier = Modifier.weight(1f)
                        )
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_ask_help),
                            color = MaishaKitTheme.tokens.warning.accent,
                            onClick = { onAction(SchoolPersonAction.COMPLIMENT) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_chat),
                            color = TealPrimary,
                            onClick = { onAction(SchoolPersonAction.CHAT) },
                            modifier = Modifier.weight(1f)
                        )
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_compliment),
                            color = MaishaKitTheme.tokens.warning.accent,
                            onClick = { onAction(SchoolPersonAction.COMPLIMENT) },
                            modifier = Modifier.weight(1f)
                        )
                        SchoolActionChip(
                            label = stringResource(R.string.school_chip_hangout),
                            color = MaishaKitTheme.tokens.inkSecondary,
                            onClick = { onAction(SchoolPersonAction.PASS_NOTE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolActionChip(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.35f)),
        modifier = modifier.height(30.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun schoolRoleLabel(role: SchoolRole): String = when (role) {
    SchoolRole.CLASSMATE -> stringResource(R.string.school_role_classmate)
    SchoolRole.BEST_CLASSMATE -> stringResource(R.string.school_role_best)
    SchoolRole.BULLY -> stringResource(R.string.school_role_bully)
    SchoolRole.TEACHER -> stringResource(R.string.school_role_teacher)
    SchoolRole.CRUSH -> stringResource(R.string.school_role_crush)
}

@Composable
private fun DisciplineStatusBanner(character: Character) {
    val standing = schoolUiEngine.disciplineStandingLabel(character)
    val severe = character.education.pendingExpulsionHearing ||
        character.education.detentionCountThisYear >= 2 ||
        character.education.schoolReputation < 30
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (severe) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            } else {
                MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.14f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.label_discipline_status),
                style = MaterialTheme.typography.labelSmall,
                color = if (severe) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaishaKitTheme.tokens.warning.accent
                },
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    R.string.format_discipline_status,
                    standing,
                    character.education.detentionCountThisYear,
                    schoolUiEngine.detentionHearingThreshold(character)
                ) + if (character.education.detentionYears > 0) {
                    " · lifetime ${character.education.detentionYears}"
                } else {
                    ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun schoolActivityLabel(activity: SchoolActivity): String = when (activity) {
    SchoolActivity.STUDY_GROUP -> stringResource(R.string.school_activity_study_group)
    SchoolActivity.LIBRARY_STUDY -> stringResource(R.string.school_activity_library)
    SchoolActivity.ASK_TEACHER_HELP -> stringResource(R.string.school_activity_teacher_help)
    SchoolActivity.HANG_OUT -> stringResource(R.string.school_activity_hang_out)
    SchoolActivity.CONFRONT_BULLY -> stringResource(R.string.school_activity_confront_bully)
    SchoolActivity.START_FIGHT -> stringResource(R.string.school_activity_start_fight)
    SchoolActivity.SKIP_CLASS -> stringResource(R.string.school_activity_skip_class)
    SchoolActivity.PULL_PRANK -> stringResource(R.string.school_activity_pull_prank)
    SchoolActivity.TALK_BACK -> stringResource(R.string.school_activity_talk_back)
    SchoolActivity.SCHOOL_DANCE -> stringResource(R.string.school_activity_dance)
    SchoolActivity.CLUB_PRACTICE -> stringResource(R.string.school_activity_club_practice)
    SchoolActivity.GROUP_PROJECT -> stringResource(R.string.school_activity_group_project)
    SchoolActivity.PLAYGROUND_HUSTLE -> stringResource(R.string.school_activity_playground_hustle)
}

private fun schoolActivityNeedsPersonPick(activity: SchoolActivity): Boolean =
    activity == SchoolActivity.STUDY_GROUP ||
        activity == SchoolActivity.GROUP_PROJECT ||
        activity == SchoolActivity.ASK_TEACHER_HELP ||
        activity == SchoolActivity.HANG_OUT ||
        activity == SchoolActivity.CONFRONT_BULLY ||
        activity == SchoolActivity.START_FIGHT ||
        activity == SchoolActivity.TALK_BACK ||
        activity == SchoolActivity.SCHOOL_DANCE

private fun schoolActivityBlocked(character: Character, activity: SchoolActivity): Boolean {
    val social = activity == SchoolActivity.HANG_OUT ||
        activity == SchoolActivity.CONFRONT_BULLY ||
        activity == SchoolActivity.START_FIGHT ||
        activity == SchoolActivity.SKIP_CLASS ||
        activity == SchoolActivity.PULL_PRANK ||
        activity == SchoolActivity.TALK_BACK ||
        activity == SchoolActivity.SCHOOL_DANCE ||
        activity == SchoolActivity.PLAYGROUND_HUSTLE
    return if (social) {
        character.education.socialActionDoneThisYear
    } else {
        character.education.academicActionDoneThisYear
    }
}

private fun peopleForActivity(character: Character, activity: SchoolActivity): List<SchoolPerson> {
    val people = character.education.schoolPeople
    return when (activity) {
        SchoolActivity.ASK_TEACHER_HELP, SchoolActivity.TALK_BACK ->
            people.filter { it.role == SchoolRole.TEACHER }
        SchoolActivity.CONFRONT_BULLY, SchoolActivity.START_FIGHT ->
            people.filter { it.role == SchoolRole.BULLY }
        SchoolActivity.SCHOOL_DANCE -> {
            val crush = people.filter { it.role == SchoolRole.CRUSH }
            if (crush.isNotEmpty()) crush
            else people.filter {
                it.role == SchoolRole.CLASSMATE ||
                    it.role == SchoolRole.BEST_CLASSMATE
            }
        }
        else -> people.filter {
            it.role == SchoolRole.CLASSMATE ||
                it.role == SchoolRole.BEST_CLASSMATE ||
                it.role == SchoolRole.CRUSH ||
                it.role == SchoolRole.BULLY
        }
    }
}

@Composable
private fun ChildhoodAptitudeCard(
    character: Character,
    onExploreAptitude: (ChildhoodAptitude) -> Unit
) {
    val aptitude = character.education.childhoodAptitude
    val score = character.education.aptitudeScore
    val alreadyExplored = character.education.aptitudeExploredThisYear

    val aptitudeLabel = when (aptitude) {
        ChildhoodAptitude.NONE -> stringResource(R.string.aptitude_none)
        ChildhoodAptitude.ATHLETICS -> stringResource(R.string.aptitude_athletics)
        ChildhoodAptitude.ARTS_MUSIC -> stringResource(R.string.aptitude_arts_music)
        ChildhoodAptitude.TECH_TINKERING -> stringResource(R.string.aptitude_tech_tinkering)
        ChildhoodAptitude.ACADEMICS -> stringResource(R.string.aptitude_academics)
        ChildhoodAptitude.STREET_HUSTLE -> stringResource(R.string.aptitude_street_hustle)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.resolve(Tone.WARM).container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.resolve(Tone.WARM).border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaishaKitTheme.tokens.warning.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.card_childhood_aptitude_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.card_childhood_aptitude_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaishaKitTheme.tokens.inkSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = aptitudeLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(
                type = StatType.SMARTS,
                value = score,
                label = stringResource(R.string.label_aptitude_score, score)
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (aptitude == ChildhoodAptitude.NONE) {
                Text(
                    text = "Pick an Interest to Explore:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                val options = listOf(
                    ChildhoodAptitude.ATHLETICS to R.string.aptitude_athletics,
                    ChildhoodAptitude.ARTS_MUSIC to R.string.aptitude_arts_music,
                    ChildhoodAptitude.TECH_TINKERING to R.string.aptitude_tech_tinkering,
                    ChildhoodAptitude.ACADEMICS to R.string.aptitude_academics,
                    ChildhoodAptitude.STREET_HUSTLE to R.string.aptitude_street_hustle
                )
                options.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { (optApt, strRes) ->
                            OutlinedButton(
                                onClick = { onExploreAptitude(optApt) },
                                modifier = Modifier.weight(1f),
                                enabled = !alreadyExplored,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = stringResource(strRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            } else {
                OutlinedButton(
                    onClick = { onExploreAptitude(aptitude) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !alreadyExplored,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (alreadyExplored) "Practiced This Year" else stringResource(R.string.btn_explore_aptitude),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PassionMasteryCard(
    character: Character,
    onPracticePassion: (ChildhoodAptitude?) -> Unit
) {
    val passion = character.education.passion()
    val trackLabel = stringResource(TraitUiHelper.passionTrackRes(passion.track))
    val tierLabel = stringResource(TraitUiHelper.passionTierRes(passion.tier))
    val nextTier = PassionTier.entries.firstOrNull { it.rank == passion.tier.rank + 1 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.resolve(Tone.WARM).container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.resolve(Tone.WARM).border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.SkillCraft,
                        contentDescription = null,
                        tint = MaishaKitTheme.tokens.warning.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.card_passion_mastery_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                }
                StatusPill(
                    label = tierLabel,
                    tone = TraitUiHelper.passionTierTone(passion.tier)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.card_passion_mastery_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaishaKitTheme.tokens.inkSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = trackLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(
                type = StatType.SMARTS,
                value = passion.score,
                label = if (nextTier != null) {
                    stringResource(
                        R.string.label_passion_next_tier,
                        stringResource(TraitUiHelper.passionTierRes(nextTier)),
                        nextTier.minScore
                    )
                } else {
                    stringResource(R.string.label_passion_maxed)
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (passion.track == ChildhoodAptitude.NONE) {
                Text(
                    text = stringResource(R.string.label_pick_passion_track),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                val tracks = listOf(
                    ChildhoodAptitude.ATHLETICS,
                    ChildhoodAptitude.ARTS_MUSIC,
                    ChildhoodAptitude.TECH_TINKERING,
                    ChildhoodAptitude.ACADEMICS,
                    ChildhoodAptitude.STREET_HUSTLE
                )
                tracks.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { track ->
                            OutlinedButton(
                                onClick = { onPracticePassion(track) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                enabled = !passion.practicedThisYear,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = stringResource(TraitUiHelper.passionTrackRes(track)),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            } else {
                OutlinedButton(
                    onClick = { onPracticePassion(passion.track) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    enabled = !passion.practicedThisYear,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (passion.practicedThisYear) {
                            stringResource(R.string.btn_passion_practiced)
                        } else {
                            stringResource(R.string.btn_practice_passion)
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolSocialStandingCard(
    character: Character,
    onMingleWithClique: () -> Unit
) {
    val clique = character.education.schoolClique
    val standing = character.education.cliqueStanding
    val alreadySocialized = character.education.socialActionDoneThisYear

    val cliqueLabel = when (clique) {
        SchoolClique.UNAFFILIATED -> stringResource(R.string.clique_unaffiliated)
        SchoolClique.NERDS -> stringResource(R.string.clique_nerds)
        SchoolClique.JOCKS -> stringResource(R.string.clique_jocks)
        SchoolClique.REBELS -> stringResource(R.string.clique_rebels)
        SchoolClique.POPULARS -> stringResource(R.string.clique_populars)
        SchoolClique.OUTCASTS -> stringResource(R.string.clique_outcasts)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.resolve(Tone.WARM).container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.resolve(Tone.WARM).border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.card_school_clique_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Clique: $cliqueLabel",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(
                type = StatType.HAPPINESS,
                value = standing,
                label = stringResource(R.string.label_clique_standing, standing)
            )
            if (clique != SchoolClique.UNAFFILIATED) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onMingleWithClique,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !alreadySocialized,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (alreadySocialized) "Socialized This Year" else stringResource(R.string.btn_mingle_clique),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Interact with classmates in School Life to join their clique.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun ParentalTrustCurfewCard(
    character: Character,
    onRequestCurfew: () -> Unit
) {
    val trust = character.education.parentalTrust
    val curfewHour = character.education.curfewHour
    val canRequest = curfewHour < 23 && character.age in 14..17

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.resolve(Tone.WARM).container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.resolve(Tone.WARM).border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaishaKitTheme.tokens.warning.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.card_curfew_trust_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (curfewHour >= 24) {
                    stringResource(R.string.label_curfew_lifted)
                } else {
                    stringResource(R.string.label_curfew_time, curfewHour - 12)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaishaKitTheme.tokens.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(
                type = StatType.HEALTH,
                value = trust,
                label = stringResource(R.string.label_parental_trust, trust)
            )
            if (canRequest) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestCurfew,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_request_curfew),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolClubSectionCard(
    character: Character,
    onJoinSchoolClub: (SchoolClub) -> Unit,
    onPerformClubActivity: (ClubPracticeIntensity) -> Unit,
    onClaimClubMajorEvent: () -> Unit,
    onHostClubFundraiser: () -> Unit,
    onChallengeRivalSchool: () -> Unit,
    onLeadClubStrategy: () -> Unit = {},
    onMentorClubJunior: () -> Unit = {},
    onLeaveSchoolClub: () -> Unit
) {
    val eligible = character.age in EducationEngine.SCHOOL_CLUB_MIN_AGE..EducationEngine.SCHOOL_CLUB_MAX_AGE &&
        !character.education.expelled &&
        character.education.droppedOutFrom == null &&
        (character.education.stage == SchoolStage.SECONDARY ||
            (character.education.stage == SchoolStage.PRIMARY && character.education.currentGrade >= 6))
    if (!eligible) return

    val activeClub = character.education.schoolClub
    val rankTitle = activeClub?.let {
        schoolUiEngine.clubRankTitle(it, character.education.clubRank)
    }
    var intensity by remember { mutableStateOf(ClubPracticeIntensity.NORMAL) }
    val scholarshipHint = schoolUiEngine.clubScholarshipEstimate(character)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.section_school_clubs),
                style = MaterialTheme.typography.labelMedium,
                color = MaishaKitTheme.tokens.warning.accent
            )
            Text(
                text = stringResource(R.string.club_manage_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )

            if (activeClub != null && rankTitle != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surfaceElevated),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClubShieldBadge(
                                    clubName = schoolClubLabel(activeClub),
                                    tone = Tone.WARNING,
                                    categorySeed = activeClub.ordinal,
                                    size = 30.dp
                                )
                                Text(
                                    text = schoolClubLabel(activeClub),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.inkPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = rankTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.warning.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Rank Insignia Stepper (Member -> Officer -> Captain)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val ranks = listOf(
                                Triple(ClubRank.MEMBER, stringResource(R.string.club_insignia_member), Icons.Rounded.Groups),
                                Triple(ClubRank.OFFICER, stringResource(R.string.club_insignia_officer), Icons.Rounded.Star),
                                Triple(ClubRank.CAPTAIN, stringResource(R.string.club_insignia_captain), Icons.Rounded.EmojiEvents)
                            )
                            val currentOrdinal = character.education.clubRank.ordinal
                            ranks.forEachIndexed { index, (rank, title, icon) ->
                                val isCurrent = character.education.clubRank == rank
                                val isPast = currentOrdinal > index
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isCurrent -> TealPrimary
                                        isPast -> TealPrimary.copy(alpha = 0.15f)
                                        else -> MaishaKitTheme.tokens.surfaceSunken
                                    },
                                    border = if (isCurrent) null else BorderStroke(0.5.dp, MaishaKitTheme.tokens.hairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = when {
                                                isCurrent -> Color.White
                                                isPast -> TealPrimary
                                                else -> MaishaKitTheme.tokens.inkTertiary
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isCurrent -> Color.White
                                                isPast -> TealPrimary
                                                else -> MaishaKitTheme.tokens.inkTertiary
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        ClubProgressAndRivalPanel(
                            rank = character.education.clubRank,
                            skill = character.education.clubSkill,
                            hasLetterJacket = character.education.clubLetterJacket,
                            rivalryDoneThisYear = character.education.clubRivalryDoneThisYear,
                            rivalMatchTitle = schoolUiEngine.clubRivalryTitle(activeClub),
                            onChallengeRival = onChallengeRivalSchool
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Progress Badges
                        val badges = buildList {
                            if (character.education.clubAwardsWon > 0) {
                                add(stringResource(R.string.club_trophies_label, character.education.clubAwardsWon) to MaishaKitTheme.tokens.warning.accent)
                            }
                            if (scholarshipHint > 0) {
                                add(stringResource(R.string.club_scholarship_status) to MaishaKitTheme.tokens.positive.accent)
                            }
                            if (character.education.clubMajorEventReady) {
                                add(stringResource(R.string.club_major_event_ready) to TealPrimary)
                            }
                            if (character.education.clubLetterJacket) {
                                add(stringResource(R.string.label_club_letter_jacket) to MaishaKitTheme.tokens.inkSecondary)
                            }
                        }

                        if (badges.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                badges.take(2).forEach { (label, tint) ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = tint.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tint,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Team Chemistry & Rivalry Meters
                        val teamChemistry = ((character.education.clubPrestige + character.education.clubSkill) / 2).coerceIn(0, 100)
                        val rivalryIntensity = (character.education.clubPrestige * 0.8f + (if (character.education.clubMajorEventReady) 20 else 0)).toInt().coerceIn(0, 100)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.club_chemistry_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$teamChemistry%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { teamChemistry / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = TealPrimary,
                                    trackColor = MaishaKitTheme.tokens.surfaceSunken
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.club_rivalry_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$rivalryIntensity%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.danger.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { rivalryIntensity / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaishaKitTheme.tokens.danger.accent,
                                    trackColor = MaishaKitTheme.tokens.surfaceSunken
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        StatBar(
                            type = StatType.SMARTS,
                            value = character.education.clubSkill,
                            label = stringResource(R.string.label_club_skill)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatBar(
                            type = StatType.HAPPINESS,
                            value = character.education.clubPrestige,
                            label = stringResource(R.string.label_club_prestige)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatBar(
                            type = StatType.LOOKS,
                            value = character.education.clubFame,
                            label = stringResource(R.string.label_club_fame)
                        )
                        if (character.education.clubRank == ClubRank.CAPTAIN) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.format_club_major_event,
                                    schoolUiEngine.clubMajorEventTitle(activeClub)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.warning.accent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.label_club_intensity),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClubPracticeIntensity.entries.forEach { option ->
                                FilterChip(
                                    selected = intensity == option,
                                    onClick = { intensity = option },
                                    enabled = !character.education.clubActivityDoneThisYear,
                                    label = {
                                        Text(
                                            when (option) {
                                                ClubPracticeIntensity.LIGHT ->
                                                    stringResource(R.string.club_intensity_light)
                                                ClubPracticeIntensity.NORMAL ->
                                                    stringResource(R.string.club_intensity_normal)
                                                ClubPracticeIntensity.INTENSE ->
                                                    stringResource(R.string.club_intensity_intense)
                                            },
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onPerformClubActivity(intensity) },
                            enabled = !character.education.clubActivityDoneThisYear,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                        ) {
                            Text(
                                if (character.education.clubActivityDoneThisYear) {
                                    stringResource(R.string.btn_club_practiced)
                                } else {
                                    stringResource(R.string.btn_club_practice)
                                }
                            )
                        }
                        if (character.education.clubSkill >= 25) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onChallengeRivalSchool,
                                enabled = !character.education.clubRivalryDoneThisYear,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (character.education.clubRivalryDoneThisYear) {
                                        stringResource(R.string.btn_club_rivalry_done)
                                    } else {
                                        stringResource(
                                            R.string.btn_club_rivalry,
                                            schoolUiEngine.clubRivalryTitle(activeClub)
                                        )
                                    }
                                )
                            }
                        }
                        if (character.education.clubRank.ordinal >= ClubRank.OFFICER.ordinal) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onHostClubFundraiser,
                                enabled = !character.education.clubFundraiserDoneThisYear,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (character.education.clubFundraiserDoneThisYear) {
                                        stringResource(R.string.btn_club_fundraiser_done)
                                    } else {
                                        stringResource(R.string.btn_club_fundraiser)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onLeadClubStrategy,
                                enabled = !character.education.clubStrategyDoneThisYear,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (character.education.clubStrategyDoneThisYear) {
                                        stringResource(R.string.msg_club_strategy_already_done)
                                    } else {
                                        stringResource(R.string.btn_club_strategy)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onMentorClubJunior,
                                enabled = !character.education.clubMentoringDoneThisYear,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (character.education.clubMentoringDoneThisYear) {
                                        stringResource(R.string.msg_club_mentoring_already_done)
                                    } else {
                                        stringResource(R.string.btn_club_mentoring)
                                    }
                                )
                            }
                        }
                        if (character.education.clubMajorEventReady &&
                            character.education.clubRank == ClubRank.CAPTAIN
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onClaimClubMajorEvent,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaishaKitTheme.tokens.warning.accent)
                            ) {
                                Text(stringResource(R.string.btn_club_major_event))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onLeaveSchoolClub,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.btn_club_leave))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.club_switch_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(SchoolClub.DEBATE, SchoolClub.FOOTBALL, SchoolClub.DRAMA).forEach { club ->
                        FilterChip(
                            selected = character.education.schoolClub == club,
                            onClick = { onJoinSchoolClub(club) },
                            label = { Text(schoolClubLabel(club), maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(SchoolClub.CODING, SchoolClub.MUSIC).forEach { club ->
                        FilterChip(
                            selected = character.education.schoolClub == club,
                            onClick = { onJoinSchoolClub(club) },
                            label = { Text(schoolClubLabel(club), maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun schoolClubLabel(club: SchoolClub): String = when (club) {
    SchoolClub.DEBATE -> stringResource(R.string.club_debate)
    SchoolClub.FOOTBALL -> stringResource(R.string.club_football)
    SchoolClub.DRAMA -> stringResource(R.string.club_drama)
    SchoolClub.CODING -> stringResource(R.string.club_coding)
    SchoolClub.MUSIC -> stringResource(R.string.club_music)
}

@Composable
internal fun JobsAndSideHustlesCard(
    character: Character,
    careerEngine: CareerEngine,
    onWorkPartTime: (PartTimeJob) -> Unit,
    onExecuteSideHustle: (HustleType) -> Unit,
    onQuitPartTimeJob: () -> Unit,
    onRestStudentEnergy: () -> Unit
) {
    val showPartTime = careerEngine.canWorkPartTime(character)
    val showHustles = character.alive &&
        character.age >= CareerEngine.MIN_PART_TIME_AGE &&
        !character.criminalRecord.currentlyIncarcerated &&
        !character.career.isRetired
    if (!showPartTime && !showHustles) return

    val youthHustles = listOf(
        HustleType.HANDMADE_CRAFTS,
        HustleType.STREAMING,
        HustleType.SCRIPT_CODING,
        HustleType.FOOD_DELIVERY
    )
    val canRest = showPartTime &&
        !character.career.energyRestedThisYear &&
        character.career.energyLevel < 95

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PartTimeEnergyHeader(
            character = character,
            showStudentHints = showPartTime,
            canRest = canRest,
            onRestStudentEnergy = onRestStudentEnergy
        )
        if (character.career.activePartTimeJob != null) {
            ActivePartTimeManagementCard(
                character = character,
                careerEngine = careerEngine,
                onQuitPartTimeJob = onQuitPartTimeJob
            )
        }
        if (showPartTime) {
            Text(
                text = stringResource(R.string.section_part_time_marketplace),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaishaKitTheme.tokens.inkPrimary
            )
            PartTimeJob.entries.forEach { job ->
                PartTimeJobMarketCard(
                    character = character,
                    careerEngine = careerEngine,
                    job = job,
                    onApply = { onWorkPartTime(job) }
                )
            }
        }
        if (showHustles) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaishaRadius.cardShape,
                colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.teal.container),
                border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.teal.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_side_hustles),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                    youthHustles.forEach { type ->
                        val available = careerEngine.isSideHustleAvailable(character, type)
                        OutlinedButton(
                            onClick = { onExecuteSideHustle(type) },
                            enabled = available,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = type.name.replace('_', ' ').lowercase()
                                    .replaceFirstChar { it.titlecase() },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FameAndTalentHubCard(
    character: Character,
    careerEngine: CareerEngine,
    onTrainTalent: (TalentTraining) -> Unit,
    onSignEndorsement: () -> Unit,
    onDropEndorsement: () -> Unit,
    onLeaveCareerTrack: () -> Unit = {},
    onStartCareerTrack: (CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit
) {
    if (character.age < 12) return
    val track = character.career.careerTrack
    val roadmap = careerEngine.pathwayRoadmap(track)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.section_fame_talent_hub),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaishaKitTheme.tokens.warning.accent
            )
            Text(
                text = stringResource(R.string.fame_hub_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaishaKitTheme.tokens.inkTertiary
            )
            Text(
                text = stringResource(
                    R.string.fame_band_label,
                    careerEngine.fameBandLabel(character.career.fame)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaishaKitTheme.tokens.positive.accent
            )
            Text(
                text = stringResource(R.string.fame_rating_label, character.career.fame),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
            StatBar(
                type = StatType.LOOKS,
                value = character.career.fame,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.talent_athleticism, character.career.athleticism),
                style = MaterialTheme.typography.bodySmall
            )
            StatBar(
                type = StatType.HEALTH,
                value = character.career.athleticism,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.talent_musical, character.career.musicalTalent),
                style = MaterialTheme.typography.bodySmall
            )
            StatBar(
                type = StatType.SMARTS,
                value = character.career.musicalTalent,
                modifier = Modifier.fillMaxWidth()
            )
            if (track == CareerTrack.PRO_SPORTS || track == CareerTrack.ENTERTAINMENT) {
                Text(
                    text = stringResource(
                        R.string.track_stage_label,
                        careerEngine.trackStageLabel(track, character.career.trackLevel)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaishaKitTheme.tokens.positive.accent
                )
                if (roadmap.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.pathway_roadmap,
                            roadmap.joinToString(" → ")
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary
                    )
                }
            }
            if (character.career.endorsementActive) {
                Text(
                    text = stringResource(
                        R.string.endorsement_active,
                        formatMoney(character.career.endorsementPayoutPerYear, character.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.warning.accent
                )
                OutlinedButton(
                    onClick = onDropEndorsement,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_drop_endorsement))
                }
            } else {
                Text(
                    text = stringResource(R.string.endorsement_none),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkTertiary
                )
                OutlinedButton(
                    onClick = onSignEndorsement,
                    enabled = careerEngine.canSignEndorsement(character),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_sign_endorsement))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.GYM_SESSION) },
                    enabled = !character.career.gymTrainedThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_gym_session), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.SPORTS_DRILL) },
                    enabled = !character.career.gymTrainedThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_sports_drill), maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.MUSIC_LESSON) },
                    enabled = !character.career.musicTrainedThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_music_lesson), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.STAGE_PRACTICE) },
                    enabled = !character.career.musicTrainedThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_stage_practice), maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.STREET_BUSK) },
                    enabled = !character.career.talentGigDoneThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_street_busk), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onTrainTalent(TalentTraining.EXHIBITION_MATCH) },
                    enabled = !character.career.talentGigDoneThisYear,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_exhibition_match), maxLines = 1)
                }
            }
            if (track == CareerTrack.NONE &&
                character.age >= CareerEngine.MIN_TRACK_AGE
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.PRO_SPORTS) }) {
                        Text(stringResource(R.string.track_pro_sports))
                    }
                    OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.ENTERTAINMENT) }) {
                        Text(stringResource(R.string.track_entertainment))
                    }
                }
            } else if (track == CareerTrack.PRO_SPORTS || track == CareerTrack.ENTERTAINMENT) {
                Button(
                    onClick = onPracticeCareerTrack,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.btn_practice_track))
                }
                OutlinedButton(
                    onClick = onLeaveCareerTrack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_leave_career_track))
                }
            }
        }
    }
}

@Composable
private fun CareerTrackSectionCard(
    character: Character,
    onStartCareerTrack: (CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit
) {
    if (character.age < CareerEngine.MIN_TRACK_AGE) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.section_career_tracks),
                style = MaterialTheme.typography.labelMedium,
                color = MaishaKitTheme.tokens.warning.accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            when (character.career.careerTrack) {
                CareerTrack.NONE -> {
                    Text(
                        text = stringResource(R.string.career_track_pick_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.ENTERTAINMENT) }) {
                                Text(stringResource(R.string.track_entertainment))
                            }
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.PRO_SPORTS) }) {
                                Text(stringResource(R.string.track_pro_sports))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.MEDICAL) }) {
                                Text(stringResource(R.string.track_medical))
                            }
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.LEGAL) }) {
                                Text(stringResource(R.string.track_legal))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.SOFTWARE) }) {
                                Text(stringResource(R.string.track_software))
                            }
                            OutlinedButton(onClick = { onStartCareerTrack(CareerTrack.CORPORATE) }) {
                                Text(stringResource(R.string.track_corporate))
                            }
                        }
                    }
                }
                else -> {
                    Text(
                        text = stringResource(
                            R.string.format_track_progress,
                            careerTrackLabel(character.career.careerTrack),
                            character.career.trackLevel,
                            character.career.trackProgress
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onPracticeCareerTrack,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_practice_track))
                    }
                }
            }
        }
    }
}

@Composable
private fun careerTrackLabel(track: CareerTrack): String = when (track) {
    CareerTrack.ENTERTAINMENT -> stringResource(R.string.track_entertainment)
    CareerTrack.PRO_SPORTS -> stringResource(R.string.track_pro_sports)
    CareerTrack.MEDICAL -> stringResource(R.string.track_medical)
    CareerTrack.LEGAL -> stringResource(R.string.track_legal)
    CareerTrack.SOFTWARE -> stringResource(R.string.track_software)
    CareerTrack.CORPORATE -> stringResource(R.string.track_corporate)
    CareerTrack.NONE -> ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrentJobCard(
    character: Character,
    canRetire: Boolean,
    retirementPensionEstimate: Int,
    onQuitJob: () -> Unit,
    onRetire: () -> Unit,
    onSetWorkEffort: (com.maisha.game.data.model.WorkEffort) -> Unit,
    onSelectCareerBranch: (String) -> Unit = {},
    onOfficeAction: (OfficeAction) -> Unit,
    onWorkplaceAction: (String, WorkplaceAction) -> Unit = { _, _ -> },
    onWorkPipDeliverable: () -> Unit = {},
    onRebutPipWithHR: () -> Unit = {},
    onOpenYearPlan: () -> Unit = {}
) {
    val job = character.career.currentJob ?: return
    val resources = LocalContext.current.resources
    val careerEngine = remember { CareerEngine(HealthEngine(), RelocationEngine()) }
    val militaryAccent = com.maisha.game.ui.theme.MonumentPalettes.MilitaryOlive
    val cardColor = if (job.isMilitary) {
        militaryAccent.copy(alpha = 0.22f)
    } else {
        MaishaKitTheme.tokens.surface
    }
    val effortOutlook = when (character.career.plannedWorkEffort) {
        WorkEffort.COAST -> stringResource(R.string.work_effort_outlook_coast)
        WorkEffort.NORMAL -> stringResource(R.string.work_effort_outlook_normal)
        WorkEffort.GRIND -> stringResource(R.string.work_effort_outlook_grind)
    }
    val performanceValue = character.career.performance.roundToInt().coerceIn(0, 100)
        .let { if (it == 50 && job.performanceScore != 50) job.performanceScore else it }
    val stressValue = character.career.stress.roundToInt().coerceIn(0, 100)
    val company = character.career.companyName
        ?: stringResource(R.string.career_company_unknown)
    val annualSalaryLabel = CareerFormatter.formatSalary(job, resources, character.countryCode)
    val promoReady = careerEngine.canAskForPromotion(character)
    val promotionProjection = remember(
        character.career,
        character.education.stage,
        character.stats.smarts
    ) {
        careerEngine.projectPromotionOdds(character)
    }
    var showRosterSheet by remember { mutableStateOf(false) }
    val activeRoster = if (character.career.workplaceRoster.isNotEmpty()) {
        character.career.workplaceRoster
    } else {
        remember(character.career.currentJob) {
            careerEngine.ensureWorkplaceRoster(character).career.workplaceRoster
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CareerHeroCard(
            character = character,
            job = job,
            promoReady = promoReady,
            projection = promotionProjection,
            onSelectBranch = onSelectCareerBranch
        )

        val activeEmployer = character.career.currentEmployerId?.let { character.career.employersById[it] }
            ?: EmployerEngine.ensureEmployerInitialized(character).let { ensured ->
                ensured.career.currentEmployerId?.let { ensured.career.employersById[it] }
            }
        if (activeEmployer != null) {
            EmployerProfileCard(
                employer = activeEmployer,
                countryCode = character.countryCode,
                compact = false
            )
        }

        CareerAdvisorPanel(
            projection = promotionProjection,
            onAdvisorAction = { action ->
                when (action) {
                    PromotionAdvisorAction.ASK_PROMOTION_NOW -> {
                        val boss = activeRoster.firstOrNull { it.isSupervisor }
                        if (boss != null && !boss.interactedThisYear) {
                            onWorkplaceAction(boss.id, WorkplaceAction.ASK_PROMOTION)
                        } else {
                            showRosterSheet = true
                        }
                    }
                    PromotionAdvisorAction.WORK_HARDER -> onOfficeAction(OfficeAction.WORK_HARDER)
                    PromotionAdvisorAction.KISS_UP_BOSS -> onOfficeAction(OfficeAction.KISS_UP)
                    PromotionAdvisorAction.SET_EFFORT_GRIND -> onSetWorkEffort(WorkEffort.GRIND)
                    PromotionAdvisorAction.SEEK_MENTOR_ADVOCACY -> showRosterSheet = true
                }
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (character.career.onPip) {
                    PipAlertCard(
                        character = character,
                        onWorkDeliverable = onWorkPipDeliverable,
                        onRebutPip = onRebutPipWithHR
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

            DrillDownRow(
                title = stringResource(R.string.workplace_roster_title),
                subtitle = stringResource(R.string.workplace_roster_subtitle, activeRoster.size),
                icon = AppIcons.Family,
                iconTint = TealPrimary,
                onClick = { showRosterSheet = true }
            )

            if (showRosterSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val modalTokens = MaishaKitTheme.tokens
                ModalBottomSheet(
                    onDismissRequest = { showRosterSheet = false },
                    sheetState = sheetState,
                    containerColor = modalTokens.surface,
                    contentColor = modalTokens.inkPrimary,
                    scrimColor = modalTokens.scrim,
                    dragHandle = null
                ) {
                    WorkplaceRosterSheet(
                        character = character,
                        roster = activeRoster,
                        onWorkplaceAction = onWorkplaceAction,
                        onDismiss = { showRosterSheet = false }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            WorkplaceRelationshipsCard(character = character)

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.section_career_action_board),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            OfficeActionGrid(
                character = character,
                promoReady = promoReady,
                onOfficeAction = onOfficeAction,
                onResign = onQuitJob
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.label_work_effort),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = effortOutlook,
                style = MaterialTheme.typography.bodySmall,
                color = TealPrimary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = stringResource(R.string.work_effort_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorkEffort.entries.forEach { effort ->
                    FilterChip(
                        selected = character.career.plannedWorkEffort == effort,
                        onClick = { onSetWorkEffort(effort) },
                        enabled = character.alive,
                        label = {
                            Text(
                                text = when (effort) {
                                    WorkEffort.COAST ->
                                        stringResource(R.string.work_effort_coast)
                                    WorkEffort.NORMAL ->
                                        stringResource(R.string.work_effort_normal)
                                    WorkEffort.GRIND ->
                                        stringResource(R.string.work_effort_grind)
                                },
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenYearPlan,
                enabled = character.alive,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.year_plan_customize_cta),
                    maxLines = 1
                )
            }
            character.career.lastPerformanceReview?.let { rev ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.review_last_pill_fmt, "${ratingString(rev.rating)} (${rev.score}/100)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkSecondary
                )
            }

            if (canRetire) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.format_pension_estimate,
                        formatMoney(retirementPensionEstimate, character.countryCode)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaishaKitTheme.tokens.warning.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onRetire,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaishaKitTheme.tokens.warning.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.btn_retire))
                }
            }
        }
    }
}
}

@Composable
private fun OfficeMeterColumn(
    label: String,
    value: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = barColor,
            trackColor = MaishaKitTheme.tokens.canvas
        )
    }
}

@Composable
private fun performanceMeterColor(value: Int): Color = when {
    value >= 80 -> MaishaKitTheme.tokens.positive.accent
    value >= 50 -> MaishaKitTheme.tokens.info.accent
    value >= 30 -> MaishaKitTheme.tokens.warning.accent
    else -> MaishaKitTheme.tokens.danger.accent
}

@Composable
private fun stressMeterColor(value: Int): Color = when {
    value >= 80 -> MaishaKitTheme.tokens.danger.accent
    value >= 55 -> MaishaKitTheme.tokens.warning.accent
    else -> MaishaKitTheme.tokens.positive.accent
}

@Composable
private fun WorkplaceRelationshipsCard(character: Character) {
    val bossScore = character.career.bossRelationship.coerceIn(-100, 100)
    val bossNorm = ((bossScore + 100) / 2).coerceIn(0, 100)
    val colleagues = character.career.colleagueRelationships.entries
        .sortedByDescending { it.value }
        .take(4)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.canvas)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.section_workplace_relationships),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            WorkplacePersonRow(
                name = stringResource(R.string.label_direct_manager),
                score = bossScore,
                meter = bossNorm,
                accent = relationshipStandingColor(bossScore)
            )
            if (colleagues.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.label_key_coworkers),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                colleagues.forEach { (name, score) ->
                    val clamped = score.coerceIn(-100, 100)
                    WorkplacePersonRow(
                        name = name,
                        score = clamped,
                        meter = ((clamped + 100) / 2).coerceIn(0, 100),
                        accent = relationshipStandingColor(clamped)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkplacePersonRow(
    name: String,
    score: Int,
    meter: Int,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = relationshipStandingLabel(score),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(
                progress = { meter / 100f },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                text = stringResource(R.string.format_relationship_score, score),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun relationshipStandingLabel(score: Int): String = when {
    score >= 50 -> stringResource(R.string.relationship_standing_ally)
    score >= 20 -> stringResource(R.string.relationship_standing_warm)
    score >= -10 -> stringResource(R.string.relationship_standing_neutral)
    score >= -40 -> stringResource(R.string.relationship_standing_cool)
    else -> stringResource(R.string.relationship_standing_hostile)
}

@Composable
private fun relationshipStandingColor(score: Int): Color = when {
    score >= 50 -> MaishaKitTheme.tokens.positive.accent
    score >= 20 -> TealPrimary
    score >= -10 -> MaishaKitTheme.tokens.inkTertiary
    score >= -40 -> MaishaKitTheme.tokens.warning.accent
    else -> MaishaKitTheme.tokens.danger.accent
}

@Composable
private fun OfficeActionGrid(
    character: Character,
    promoReady: Boolean,
    onOfficeAction: (OfficeAction) -> Unit,
    onResign: () -> Unit
) {
    val alive = character.alive
    val workDone = character.career.officeWorkActionDoneThisYear
    val kissDone = character.career.kissUpDoneThisYear
    val askDone = character.career.askPromotionDoneThisYear
    val networkDone = character.career.networkColleagueDoneThisYear
    val hasColleagues = character.career.colleagueRelationships.isNotEmpty()
    val raiseOrPromoAction =
        if (promoReady) OfficeAction.ASK_PROMOTION else OfficeAction.REQUEST_RAISE

    data class BoardAction(
        val label: String,
        val enabled: Boolean,
        val onClick: () -> Unit
    )

    val actions = listOf(
        BoardAction(
            label = stringResource(R.string.office_action_work_hard),
            enabled = alive && !workDone,
            onClick = { onOfficeAction(OfficeAction.WORK_HARDER) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_slack_off),
            enabled = alive && !workDone,
            onClick = { onOfficeAction(OfficeAction.SLACK_OFF) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_kiss_up),
            enabled = alive && !kissDone,
            onClick = { onOfficeAction(OfficeAction.KISS_UP) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_raise_or_promo),
            enabled = alive && !askDone,
            onClick = { onOfficeAction(raiseOrPromoAction) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_network),
            enabled = alive && !networkDone && hasColleagues,
            onClick = { onOfficeAction(OfficeAction.NETWORK_COLLEAGUE) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_search_jobs),
            enabled = alive,
            onClick = { onOfficeAction(OfficeAction.SEARCH_JOBS) }
        ),
        BoardAction(
            label = stringResource(R.string.office_action_resign),
            enabled = alive,
            onClick = onResign
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        actions.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { action ->
                    OutlinedButton(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = action.label,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun JobListingCard(
    job: Job,
    countryCode: String,
    isEligible: Boolean,
    ineligibilityReason: String?,
    onApply: () -> Unit
) {
    val alpha = if (isEligible) 1f else 0.65f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IllustrationImage(
                ref = IllustrationCatalog.getIllustrationForJob(job.id),
                size = 48.dp,
                contentDescription = job.title
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.format_job_salary_from,
                        formatMoney(job.baseSalary, countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isEligible && ineligibilityReason != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.content_desc_locked),
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ineligibilityReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Button(
                onClick = onApply,
                enabled = isEligible,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = MaishaRadius.buttonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    if (isEligible) {
                        stringResource(R.string.btn_apply)
                    } else {
                        stringResource(R.string.btn_locked)
                    }
                )
            }
        }
    }
}

@Composable
private fun PoliticsSection(
    character: Character,
    selectedOffice: PoliticalOffice,
    onOfficeSelected: (PoliticalOffice) -> Unit,
    campaignInvestment: Int,
    onLaunchCampaign: () -> Unit,
    onPassTaxPolicy: (TaxPolicyType) -> Unit
) {
    val office = character.politics.currentOffice
    Text(
        text = stringResource(R.string.section_politics),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = TealPrimary
    )
    Spacer(modifier = Modifier.height(MaishaSpacing.sm))

    if (office != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaishaRadius.cardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.format_current_office,
                        officeLabel(office)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                StatBar(
                    type = StatType.PERFORMANCE,
                    value = character.politics.approvalRating,
                    maxValue = 100,
                    label = stringResource(R.string.label_approval_rating),
                    showIcon = false
                )
                character.politics.activeTaxPolicy?.let { policy ->
                    Text(
                        text = stringResource(
                            R.string.format_active_tax_policy,
                            taxPolicyLabel(policy)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (office == PoliticalOffice.GOVERNOR || office == PoliticalOffice.PRESIDENT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onPassTaxPolicy(TaxPolicyType.TAX_CUTS) },
                            modifier = Modifier.weight(1f),
                            shape = MaishaRadius.buttonShape
                        ) {
                            Text(
                                stringResource(R.string.btn_tax_cuts),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onPassTaxPolicy(TaxPolicyType.WEALTH_TAX) },
                            modifier = Modifier.weight(1f),
                            shape = MaishaRadius.buttonShape
                        ) {
                            Text(
                                stringResource(R.string.btn_wealth_tax),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    } else if (
        character.alive &&
        character.age >= PoliticsEngine.MIN_OFFICE_AGE &&
        !character.criminalRecord.hasRecord &&
        !character.criminalRecord.currentlyIncarcerated
    ) {
        Text(
            text = stringResource(R.string.section_run_for_office),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PoliticalOffice.entries.forEach { option ->
                FilterChip(
                    selected = selectedOffice == option,
                    onClick = { onOfficeSelected(option) },
                    label = {
                        Text(
                            officeLabel(option),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onLaunchCampaign,
            modifier = Modifier.fillMaxWidth(),
            shape = MaishaRadius.buttonShape,
            colors = ButtonDefaults.buttonColors(containerColor = MaishaKitTheme.tokens.warning.accent, contentColor = MaishaKitTheme.tokens.inkPrimary)
        ) {
            Text(
                stringResource(
                    R.string.btn_run_for_office_cost,
                    officeLabel(selectedOffice),
                    formatMoney(campaignInvestment, character.countryCode)
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Text(
            text = stringResource(R.string.politics_locked_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun officeLabel(office: PoliticalOffice): String = when (office) {
    PoliticalOffice.MAYOR -> stringResource(R.string.office_mayor)
    PoliticalOffice.GOVERNOR -> stringResource(R.string.office_governor)
    PoliticalOffice.PRESIDENT -> stringResource(R.string.office_president)
}

@Composable
private fun taxPolicyLabel(policy: TaxPolicyType): String = when (policy) {
    TaxPolicyType.TAX_CUTS -> stringResource(R.string.policy_tax_cuts)
    TaxPolicyType.WEALTH_TAX -> stringResource(R.string.policy_wealth_tax)
}

@Composable
private fun jobIneligibilityReason(character: Character, job: Job): String? {
    if (character.career.isRetired) {
        return stringResource(R.string.label_retired)
    }
    if (character.career.currentJob != null) {
        return stringResource(R.string.job_ineligible_employed)
    }
    if (character.age < 18) {
        return stringResource(R.string.job_ineligible_age)
    }
    if (character.education.expelled) {
        return stringResource(R.string.job_ineligible_expelled)
    }
    val education = character.education
    if (job.minEducation == SchoolStage.GRADUATED &&
        education.droppedOutFrom == SchoolStage.UNIVERSITY
    ) {
        return stringResource(R.string.job_ineligible_dropout)
    }
    if (job.minEducation == SchoolStage.SECONDARY &&
        education.droppedOutFrom == SchoolStage.SECONDARY &&
        education.kcseGrade == null
    ) {
        return stringResource(R.string.job_ineligible_dropout)
    }
    val stageOrder = listOf(
        SchoolStage.NONE,
        SchoolStage.PRIMARY,
        SchoolStage.SECONDARY,
        SchoolStage.UNIVERSITY,
        SchoolStage.GRADUATED
    )
    val currentIndex = stageOrder.indexOf(character.education.stage)
    val requiredIndex = stageOrder.indexOf(job.minEducation)
    if (currentIndex < requiredIndex) {
        return stringResource(
            R.string.job_ineligible_education,
            formatEducationRequirement(job.minEducation)
        )
    }
    if (job.requiredTrade != null && job.requiredTrade !in character.education.tradeCertificates) {
        return stringResource(R.string.job_ineligible_trade, job.requiredTrade.title)
    }
    if (job.requiredLicense != null && job.requiredLicense !in character.career.acquiredLicenses) {
        return stringResource(R.string.msg_license_ineligible)
    }
    return null
}

@Composable
private fun formatEducationRequirement(stage: SchoolStage): String = when (stage) {
    SchoolStage.PRIMARY -> stringResource(R.string.edu_req_primary)
    SchoolStage.SECONDARY -> stringResource(R.string.edu_req_secondary)
    SchoolStage.UNIVERSITY -> stringResource(R.string.edu_req_university)
    SchoolStage.GRADUATED -> stringResource(R.string.edu_req_degree)
    SchoolStage.NONE -> stringResource(R.string.edu_req_none)
}

@Composable
private fun PipAlertCard(
    character: Character,
    onWorkDeliverable: () -> Unit,
    onRebutPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.08f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaishaKitTheme.tokens.danger.accent
                ) {
                    Text(
                        text = stringResource(R.string.pip_active_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.pip_alert_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.danger.accent
                )
            }
            Text(
                text = stringResource(R.string.pip_alert_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onWorkDeliverable,
                    enabled = !character.career.pipDeliverableCompletedThisYear,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaishaKitTheme.tokens.danger.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (character.career.pipDeliverableCompletedThisYear) {
                            stringResource(R.string.pip_deliverable_completed_badge)
                        } else {
                            stringResource(R.string.btn_work_pip_deliverable)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRebutPip,
                    enabled = !character.career.pipAppealedThisYear,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.btn_rebut_pip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
