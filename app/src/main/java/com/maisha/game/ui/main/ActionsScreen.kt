package com.maisha.game.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.ui.kit.rememberContextBannerCollapseState
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.LifestyleOption
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.PrisonActivity
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.domain.CrimeStatusKind
import com.maisha.game.domain.CrimeStatusMapper
import com.maisha.game.domain.EducationEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.domain.LeisureEngine
import com.maisha.game.domain.RelationshipEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.SkillEngine
import com.maisha.game.domain.SocialMediaEngine
import com.maisha.game.ui.components.ActionCard
import com.maisha.game.ui.components.ActionCardAccent
import com.maisha.game.ui.components.ActionConfirmSheet
import com.maisha.game.ui.components.ActionConfirmSpec
import com.maisha.game.ui.components.ActionOddsTier
import com.maisha.game.ui.components.ActionZoneType
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.components.CrimeHeistBoardSheet
import com.maisha.game.ui.components.HealthWellnessHubSheet
import com.maisha.game.ui.components.LeisureLifestyleBoardSheet
import com.maisha.game.ui.components.PrisonYardBoard
import com.maisha.game.ui.components.PrisonYardBoardSheet
import com.maisha.game.ui.components.RelocationBoardSheet
import com.maisha.game.ui.components.JuaMascot
import com.maisha.game.ui.components.JuaPose
import com.maisha.game.ui.components.ZoneHeaderTile
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.LockedState
import com.maisha.game.ui.kit.RiskChip
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.pressBounce
import com.maisha.game.ui.theme.staggeredEntrance
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.util.formatMoney

private const val CRIME_UI_MIN_AGE = 16
private const val SIDE_HUSTLE_UI_MIN_AGE = 14

private enum class ActionSheet {
    NONE,
    CHILDHOOD,
    MIND_BODY,
    DOCTOR_HEALTH,
    SKILLS_MASTERY,
    LOVE_FAMILY,
    SIDE_HUSTLES,
    LICENSES_RELOCATION,
    PHILANTHROPY_GOALS,
    CRIME,
    PRISON
}

private sealed class PendingAction {
    data class Crime(val type: CrimeType) : PendingAction()
    data class TargetedCrime(val target: CrimeTarget) : PendingAction()
    data object RequestExpungement : PendingAction()
    data class AdoptPet(val species: PetSpecies) : PendingAction()
    data object AdoptChild : PendingAction()
    data class Leisure(val activity: LeisureActivity) : PendingAction()
    data object PrisonGang : PendingAction()
    data object PrisonEscape : PendingAction()
}

private data class SuggestedActionItem(
    val key: String,
    val title: String,
    val reasonTag: String,
    val promise: String,
    val icon: ImageVector,
    val tone: Tone,
    val onClick: () -> Unit
)

@Composable
fun ActionsScreen(
    character: Character,
    uiState: LifeUiState,
    snackbarHostState: SnackbarHostState,
    onAttemptCrime: (CrimeType) -> Unit,
    onAttemptTargetedCrime: (CrimeTarget) -> Unit = {},
    onCaseCrimeTarget: (CrimeTarget) -> Unit = {},
    onLayLowCrime: () -> Unit = {},
    onBribeInformantCrime: () -> Unit = {},
    onVisitDoctor: (String, CareType) -> Unit,
    onSetLifestyleOption: (LifestyleOption, Boolean) -> Unit,
    onExecuteSideHustle: (HustleType) -> Unit,
    onAdoptPet: (PetSpecies) -> Unit,
    onCreateSocialAccount: () -> Unit,
    onPostSocialContent: () -> Unit,
    onMonetizeSocialAccount: () -> Unit,
    onPracticeSkill: (SkillType) -> Unit,
    onTakeMasterclass: (SkillType) -> Unit,
    onShowcaseSkill: (SkillType) -> Unit,
    onAdoptBucketGoal: (String) -> Unit,
    onRenewVisa: () -> Unit,
    onApplyForCitizenship: () -> Unit,
    onTakeDrivingTest: () -> Unit,
    onRelocateToCountry: (String) -> Unit = {},
    onVolunteer: () -> Unit,
    onDonateToCharity: (Int) -> Unit,
    donationTiers: List<Int>,
    onPerformLeisure: (LeisureActivity) -> Unit,
    onPerformStudySession: () -> Unit = {},
    onPerformPrisonActivity: (PrisonActivity) -> Unit = {},
    onAdoptChild: () -> Unit = {},
    onRequestExpungement: () -> Unit = {},
    onWorkPartTime: (PartTimeJob) -> Unit = {},
    onQuitPartTimeJob: () -> Unit = {},
    onRestStudentEnergy: () -> Unit = {},
    onTrainTalent: (TalentTraining) -> Unit = {},
    onSignEndorsement: () -> Unit = {},
    onDropEndorsement: () -> Unit = {},
    onOpenDoubleLife: () -> Unit = {},
    onCommuteTransit: () -> Unit = {},
    onActionMessageDismissed: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDismissLeisureTip: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val yearQuests = uiState.yearQuests
    val untreated = character.activeConditions.filter { !it.treated }
    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val awaitingTrial = character.criminalRecord.awaitingTrial
    val leisureEngine = remember { LeisureEngine() }
    val crimeEngine = remember { CrimeEngine() }
    val careerEngine = remember { CareerEngine(HealthEngine(), RelocationEngine()) }
    val educationEngine = remember { EducationEngine(RelocationEngine()) }

    val leisureActivities = remember(character.age, character.criminalRecord) {
        leisureEngine.activitiesFor(character)
    }

    val showCrimeActions = character.age >= CRIME_UI_MIN_AGE &&
        !incarcerated && !awaitingTrial && character.alive
    val showLifestyleActions = character.alive && !incarcerated && !awaitingTrial
    val showLeisureActions = showLifestyleActions && leisureActivities.isNotEmpty()
    val showSideHustleActions = character.alive &&
        character.age >= SIDE_HUSTLE_UI_MIN_AGE &&
        !incarcerated &&
        !awaitingTrial &&
        !character.career.isRetired
    val showAdoptPetActions = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        character.pets.size < RelationshipEngine.MAX_PETS
    val showSocialMediaActions = character.alive &&
        character.age >= SocialMediaEngine.MIN_ACCOUNT_AGE &&
        !incarcerated &&
        !awaitingTrial
    val showSkillActions = character.alive &&
        character.age >= SkillEngine.MIN_SKILL_AGE &&
        !incarcerated &&
        !awaitingTrial
    val showBucketList = character.alive &&
        character.age >= 14 &&
        !incarcerated &&
        !awaitingTrial
    val relocationEngine = remember { RelocationEngine() }
    val showImmigrationOffice = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        (character.isLivingAbroad() || relocationEngine.canRelocate(character))
    val showDrivingTest = character.alive &&
        !character.hasDrivingLicense &&
        character.age >= EducationEngine.MIN_DRIVING_AGE &&
        !incarcerated &&
        !awaitingTrial
    val showPhilanthropy = character.alive &&
        character.age >= 12 &&
        !incarcerated &&
        !awaitingTrial
    val showStudentPartTime = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        careerEngine.canWorkPartTime(character)
    val showAdoptChild = character.alive &&
        character.age >= RelationshipEngine.MIN_ADOPT_AGE &&
        !incarcerated &&
        !awaitingTrial
    val showExpungement = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        crimeEngine.canRequestExpungement(character)
    val showStudySession = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        educationEngine.isEnrolled(character)

    val donationAmounts = donationTiers.ifEmpty {
        listOf(100, 1_000, 10_000).map {
            EconomyScaler.scaleAmount(it, character.countryCode)
        }
    }

    val crimeStatus = CrimeStatusMapper.map(character.criminalRecord)
    val showPrisonActions = incarcerated && character.alive
    val showJobsAndHustles = character.alive &&
        !incarcerated &&
        !awaitingTrial &&
        (showStudentPartTime || showSideHustleActions)
    val showDoubleLife = character.alive && character.age >= 14 && !incarcerated

    val showCareZone = character.alive && !incarcerated &&
        (character.age < 16 || showLifestyleActions || showLeisureActions || untreated.isNotEmpty())
    val showEarnZone = character.alive && !incarcerated &&
        (showJobsAndHustles || showSocialMediaActions || (character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE && !awaitingTrial))
    val showGrowZone = character.alive && !incarcerated &&
        (showSkillActions || showBucketList)
    val showLiveZone = character.alive && !incarcerated &&
        (showAdoptPetActions || showAdoptChild || showDrivingTest || showImmigrationOffice || showPhilanthropy || (character.age >= 14 && !awaitingTrial))
    val showRiskZone = !incarcerated && (showCrimeActions || showExpungement || showDoubleLife || awaitingTrial)

    val hasAnyContent = showPrisonActions || showCareZone || showEarnZone || showGrowZone || showLiveZone || showRiskZone

    var activeActionSheet by rememberSaveable { mutableStateOf(ActionSheet.NONE) }
    var riskDrawerExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<PendingAction?>(null) }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onActionMessageDismissed()
        }
    }

    val suggestions = buildList {
        if (!incarcerated && character.alive && !awaitingTrial) {
            if (untreated.isNotEmpty()) {
                val firstCondition = untreated.first()
                add(
                    SuggestedActionItem(
                        key = "suggest_doctor",
                        title = stringResource(R.string.act_cat_doctor_health_title),
                        reasonTag = stringResource(R.string.action_suggested_reason_illness),
                        promise = untreated.joinToString(", ") { it.name },
                        icon = AppIcons.forActionCategory(ActionCategoryIcon.DOCTOR_HEALTH),
                        tone = Tone.DANGER,
                        onClick = { onVisitDoctor(firstCondition.id, CareType.PUBLIC_CLINIC) }
                    )
                )
            } else if (character.stats.health < 60 && showLeisureActions) {
                val quickLeisure = leisureActivities.firstOrNull()
                add(
                    SuggestedActionItem(
                        key = "suggest_health_care",
                        title = stringResource(R.string.act_cat_mind_body_title),
                        reasonTag = stringResource(R.string.action_suggested_reason_health),
                        promise = stringResource(R.string.action_promise_mind_body),
                        icon = AppIcons.forActionCategory(ActionCategoryIcon.MIND_BODY),
                        tone = Tone.POSITIVE,
                        onClick = {
                            if (quickLeisure != null) onPerformLeisure(quickLeisure)
                            else activeActionSheet = ActionSheet.MIND_BODY
                        }
                    )
                )
            }

            if (showSideHustleActions && !character.career.sideHustleDoneThisYear) {
                val quickHustle = if (character.age < 18) HustleType.HANDMADE_CRAFTS else HustleType.TUTORING
                add(
                    SuggestedActionItem(
                        key = "suggest_side_hustle",
                        title = stringResource(R.string.section_jobs_side_hustles),
                        reasonTag = stringResource(R.string.action_suggested_reason_hustle),
                        promise = stringResource(R.string.action_promise_earn_hustle),
                        icon = AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES),
                        tone = Tone.BRAND,
                        onClick = { onExecuteSideHustle(quickHustle) }
                    )
                )
            }

            if (showSkillActions) {
                val weakestSkill = SkillType.entries.minByOrNull { skillType ->
                    character.skills.find { it.type == skillType }?.level ?: 0
                }
                if (weakestSkill != null) {
                    val lvl = character.skills.find { it.type == weakestSkill }?.level ?: 0
                    if (lvl < SkillEngine.MAX_SKILL_LEVEL) {
                        add(
                            SuggestedActionItem(
                                key = "suggest_skill",
                                title = skillTypeLabel(weakestSkill),
                                reasonTag = stringResource(R.string.action_suggested_reason_skill),
                                promise = stringResource(R.string.action_promise_skills),
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.SKILLS_MASTERY),
                                tone = Tone.WARM,
                                onClick = { onPracticeSkill(weakestSkill) }
                            )
                        )
                    }
                }
            }

            if (showLeisureActions && !character.lifestyle.socializedThisYear) {
                val quickLeisure = leisureActivities.firstOrNull()
                add(
                    SuggestedActionItem(
                        key = "suggest_leisure",
                        title = if (character.age < 16) stringResource(R.string.act_cat_childhood_title) else stringResource(R.string.act_cat_mind_body_title),
                        reasonTag = stringResource(R.string.action_suggested_reason_leisure),
                        promise = stringResource(R.string.action_promise_mind_body),
                        icon = AppIcons.Happiness,
                        tone = Tone.POSITIVE,
                        onClick = {
                            if (quickLeisure != null) onPerformLeisure(quickLeisure)
                            else activeActionSheet = if (character.age < 16) ActionSheet.CHILDHOOD else ActionSheet.MIND_BODY
                        }
                    )
                )
            }

            if (showPhilanthropy && size < 3) {
                add(
                    SuggestedActionItem(
                        key = "suggest_volunteer",
                        title = stringResource(R.string.btn_volunteer),
                        reasonTag = stringResource(R.string.action_suggested_reason_volunteer),
                        promise = stringResource(R.string.action_promise_philanthropy),
                        icon = AppIcons.forActionCategory(ActionCategoryIcon.PHILANTHROPY),
                        tone = Tone.INFO,
                        onClick = { onVolunteer() }
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .semantics { isTraversalGroup = true }
    ) {
        if (!hasAnyContent) {
            val isToddler = character.age <= 4
            EmptyState(
                title = stringResource(
                    if (isToddler) R.string.empty_actions_toddler_title else R.string.empty_actions_title
                ),
                body = stringResource(
                    if (isToddler) R.string.empty_actions_toddler_body else R.string.empty_actions_body
                ),
                icon = AppIcons.NavActions,
                tone = Tone.WARM,
                vectorIllustration = { JuaMascot(pose = if (isToddler) JuaPose.WAVE else JuaPose.IDLE, size = 56.dp) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
            )
        } else if (showPrisonActions || incarcerated) {
            val prisonListState = rememberLazyListState()
            val prisonBannerState = rememberContextBannerCollapseState()
            CompositionLocalProvider(LocalMaishaContext provides com.maisha.game.ui.theme.MaishaContext.PRISON) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(
                            prisonBannerState.createNestedScroll {
                                prisonListState.firstVisibleItemIndex == 0 && prisonListState.firstVisibleItemScrollOffset == 0
                            }
                        )
                ) {
                    com.maisha.game.ui.kit.ContextHeaderBanner(
                        context = com.maisha.game.ui.theme.MaishaContext.PRISON,
                        title = stringResource(R.string.nav_actions),
                        subtitle = stringResource(R.string.action_zone_prison_subtitle),
                        leadingIcon = AppIcons.PrisonBars,
                        scrollOffsetPx = prisonBannerState.scrollOffsetPx,
                        collapseRangePx = prisonBannerState.collapseRangePx,
                        expandedHeight = 70.dp,
                        collapsedHeight = 48.dp
                    )
                    LazyColumn(
                        state = prisonListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("actions_prison_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (crimeStatus.kind != CrimeStatusKind.CLEAR) {
                            item(key = "prison_crime_status") {
                                CrimeStatusBannerCard(
                                    statusKind = crimeStatus.kind,
                                    yearsRemaining = crimeStatus.yearsRemaining
                                )
                            }
                        }

                        item(key = "prison_primary_zone_header") {
                            ZoneHeaderTile(
                                zone = ActionZoneType.RISK,
                                optionCount = PrisonActivity.entries.size,
                                customTitle = stringResource(R.string.action_zone_prison_primary),
                                customSubtitle = stringResource(R.string.action_zone_prison_subtitle),
                                highlightBadge = stringResource(R.string.action_badge_inmate),
                                isPrisonPrimary = true
                            )
                        }

                        item(key = "prison_yard_primary_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.PRISON),
                                title = stringResource(R.string.act_cat_prison_title),
                                description = stringResource(R.string.act_cat_prison_desc),
                                outcomePromise = stringResource(R.string.action_promise_prison),
                                energyCost = 2,
                                riskLevel = ActivityRiskLevel.UNDERWORLD,
                                trailingBadge = stringResource(R.string.action_badge_inmate),
                                accent = ActionCardAccent.RISK,
                                onClick = { activeActionSheet = ActionSheet.PRISON }
                            )
                        }

                        item(key = "prison_yard_primary_board") {
                            PrisonYardBoard(
                                character = character,
                                crimeEngine = crimeEngine,
                                onPerformActivity = { activity ->
                                    when (activity) {
                                        PrisonActivity.PRISON_ESCAPE_ATTEMPT -> pendingConfirm = PendingAction.PrisonEscape
                                        PrisonActivity.PRISON_YARD_GANG -> pendingConfirm = PendingAction.PrisonGang
                                        else -> onPerformPrisonActivity(activity)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        } else {
            val careCount = (if (character.age < 16) 1 else 0) +
                (if (showLeisureActions) 1 else 0) + 1
            val earnCount = (if (showJobsAndHustles || showSocialMediaActions || character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE) 1 else 0) +
                (if (showSocialMediaActions) 1 else 0)
            val growCount = (if (showSkillActions) 1 else 0) + (if (showBucketList) 1 else 0)
            val liveCount = (if (showAdoptPetActions || showAdoptChild) 1 else 0) +
                (if (showDrivingTest || showImmigrationOffice) 1 else 0) +
                (if (showPhilanthropy) 1 else 0) +
                (if (character.age >= 14 && !awaitingTrial) 1 else 0)
            val riskCount = (if (showCrimeActions || showExpungement) 1 else 0) +
                (if (showDoubleLife) 1 else 0)

            val feedListState = remember(character.name, character.birthYear, character.generationNumber) { LazyListState() }
            val feedBannerState = rememberContextBannerCollapseState()
            val actionsContext = if (crimeStatus.kind != CrimeStatusKind.CLEAR) {
                com.maisha.game.ui.theme.MaishaContext.CRIME
            } else {
                com.maisha.game.ui.theme.MaishaContext.LEISURE
            }
            CompositionLocalProvider(LocalMaishaContext provides actionsContext) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(
                            feedBannerState.createNestedScroll {
                                feedListState.firstVisibleItemIndex == 0 && feedListState.firstVisibleItemScrollOffset == 0
                            }
                        )
                ) {
                    com.maisha.game.ui.kit.ContextHeaderBanner(
                        context = actionsContext,
                        title = stringResource(R.string.nav_actions),
                        subtitle = stringResource(R.string.action_suggested_subtitle),
                        leadingIcon = AppIcons.NavActions,
                        scrollOffsetPx = feedBannerState.scrollOffsetPx,
                        collapseRangePx = feedBannerState.collapseRangePx,
                        expandedHeight = 70.dp,
                        collapsedHeight = 48.dp
                    )
                    LazyColumn(
                        state = feedListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("actions_feed_list"),
                        contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                if (crimeStatus.kind != CrimeStatusKind.CLEAR) {
                    item(key = "civilian_crime_status") {
                        CrimeStatusBannerCard(
                            statusKind = crimeStatus.kind,
                            yearsRemaining = crimeStatus.yearsRemaining
                        )
                    }
                }

                if (suggestions.isNotEmpty()) {
                    item(key = "suggested_header") {
                        SectionHeader(
                            title = stringResource(R.string.action_suggested_title),
                            subtitle = stringResource(R.string.action_suggested_subtitle),
                            icon = AppIcons.Sunrise,
                            tone = Tone.WARM
                        )
                    }

                    item(key = "suggested_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(suggestions, key = { it.key }) { item ->
                                val cardWidth = if (LocalDensity.current.fontScale >= 1.45f) 264.dp else 208.dp
                                SuggestedActionCard(
                                    item = item,
                                    modifier = Modifier.width(cardWidth)
                                )
                            }
                        }
                    }
                }

                // ZONE 1: CARE
                if (showCareZone) {
                    item(key = "zone_care_header") {
                        ZoneHeaderTile(
                            zone = ActionZoneType.CARE,
                            optionCount = careCount
                        )
                    }

                    if (character.age < 16) {
                        item(key = "care_childhood_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.CHILDHOOD),
                                title = stringResource(R.string.act_cat_childhood_title),
                                description = if (character.age <= 2) {
                                    stringResource(R.string.action_subtitle_childhood_infancy)
                                } else {
                                    stringResource(R.string.act_cat_childhood_desc)
                                },
                                outcomePromise = stringResource(R.string.action_promise_childhood),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                accent = ActionCardAccent.CARE,
                                onClick = { activeActionSheet = ActionSheet.CHILDHOOD }
                            )
                        }
                    }

                    if (showLeisureActions) {
                        item(key = "care_mind_body_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.MIND_BODY),
                                title = stringResource(R.string.act_cat_mind_body_title),
                                description = stringResource(R.string.act_cat_mind_body_desc),
                                outcomePromise = stringResource(R.string.action_promise_mind_body),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                usedThisYear = character.lifestyle.socializedThisYear,
                                accent = ActionCardAccent.CARE,
                                onClick = { activeActionSheet = ActionSheet.MIND_BODY }
                            )
                        }
                    }

                    item(key = "care_doctor_health_card") {
                        ActionCard(
                            icon = AppIcons.forActionCategory(ActionCategoryIcon.DOCTOR_HEALTH),
                            title = stringResource(R.string.act_cat_doctor_health_title),
                            description = if (untreated.isNotEmpty()) {
                                pluralStringResource(R.plurals.untreated_conditions_count, untreated.size, untreated.size)
                            } else {
                                stringResource(R.string.act_cat_doctor_health_desc)
                            },
                            outcomePromise = if (untreated.isNotEmpty()) {
                                pluralStringResource(R.plurals.untreated_conditions_count, untreated.size, untreated.size)
                            } else {
                                stringResource(R.string.action_promise_doctor)
                            },
                            energyCost = 1,
                            riskLevel = if (untreated.isNotEmpty()) ActivityRiskLevel.MODERATE else ActivityRiskLevel.SAFE,
                            trailingBadge = if (untreated.isNotEmpty()) "! ${untreated.size}" else null,
                            accent = if (untreated.isNotEmpty()) ActionCardAccent.RISK else ActionCardAccent.CARE,
                            onClick = { activeActionSheet = ActionSheet.DOCTOR_HEALTH }
                        )
                    }
                }

                // ZONE 2: EARN
                if (showEarnZone) {
                    item(key = "zone_earn_header") {
                        ZoneHeaderTile(
                            zone = ActionZoneType.EARN,
                            optionCount = earnCount
                        )
                    }

                    item(key = "earn_side_hustles_card") {
                        val allHustlesUsed = character.career.sideHustleDoneThisYear &&
                            character.career.gymTrainedThisYear &&
                            character.career.musicTrainedThisYear &&
                            character.career.talentGigDoneThisYear &&
                            !showStudentPartTime
                        ActionCard(
                            icon = AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES),
                            title = stringResource(R.string.section_jobs_side_hustles),
                            description = if (character.socialMedia.hasAccount) {
                                stringResource(R.string.action_subtitle_followers_fmt, character.socialMedia.followers)
                            } else {
                                stringResource(R.string.action_subtitle_gigs_jobs)
                            },
                            outcomePromise = stringResource(R.string.action_promise_earn_hustle),
                            energyCost = 2,
                            riskLevel = ActivityRiskLevel.LOW,
                            usedThisYear = allHustlesUsed,
                            accent = ActionCardAccent.GOLD,
                            onClick = { activeActionSheet = ActionSheet.SIDE_HUSTLES }
                        )
                    }
                } else if (character.alive && character.age in 8 until SIDE_HUSTLE_UI_MIN_AGE) {
                    item(key = "earn_locked_age") {
                        LockedState(
                            title = stringResource(R.string.action_zone_earn_title),
                            unlockRequirement = stringResource(R.string.action_lock_reason_age_fmt, SIDE_HUSTLE_UI_MIN_AGE),
                            progress = character.age.toFloat() / SIDE_HUSTLE_UI_MIN_AGE.toFloat(),
                            tone = Tone.BRAND
                        )
                    }
                }

                // ZONE 3: GROW
                if (showGrowZone) {
                    item(key = "zone_grow_header") {
                        ZoneHeaderTile(
                            zone = ActionZoneType.GROW,
                            optionCount = growCount
                        )
                    }

                    if (showSkillActions) {
                        item(key = "grow_skills_mastery_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.SKILLS_MASTERY),
                                title = stringResource(R.string.act_cat_side_hustles_title),
                                description = stringResource(R.string.action_subtitle_practice_masterclasses),
                                outcomePromise = stringResource(R.string.action_promise_skills),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                usedThisYear = character.skillShowcaseDoneThisYear,
                                accent = ActionCardAccent.GOLD,
                                onClick = { activeActionSheet = ActionSheet.SKILLS_MASTERY }
                            )
                        }
                    }

                    if (showBucketList) {
                        item(key = "grow_bucket_goals_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.BUCKET_GOALS),
                                title = stringResource(R.string.section_bucket_list),
                                description = stringResource(R.string.act_cat_philanthropy_desc),
                                outcomePromise = stringResource(R.string.action_promise_skills),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                accent = ActionCardAccent.GOLD,
                                onClick = { activeActionSheet = ActionSheet.PHILANTHROPY_GOALS }
                            )
                        }
                    }
                }

                // ZONE 4: LIVE
                if (showLiveZone) {
                    item(key = "zone_live_header") {
                        ZoneHeaderTile(
                            zone = ActionZoneType.LIVE,
                            optionCount = liveCount
                        )
                    }

                    if (showAdoptPetActions || showAdoptChild) {
                        item(key = "live_adoption_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.LOVE_FAMILY),
                                title = stringResource(R.string.act_cat_adoption_title),
                                description = stringResource(R.string.act_cat_adoption_desc),
                                outcomePromise = stringResource(R.string.action_promise_adoption),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                onClick = { activeActionSheet = ActionSheet.LOVE_FAMILY }
                            )
                        }
                    }

                    if (showDrivingTest || showImmigrationOffice) {
                        item(key = "live_relocation_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.RELOCATION),
                                title = stringResource(R.string.act_cat_relocate_title),
                                description = stringResource(R.string.act_cat_relocate_desc),
                                outcomePromise = stringResource(R.string.action_promise_relocation),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.LOW,
                                onClick = { activeActionSheet = ActionSheet.LICENSES_RELOCATION }
                            )
                        }
                    }

                    if (showPhilanthropy) {
                        item(key = "live_philanthropy_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.PHILANTHROPY),
                                title = stringResource(R.string.act_cat_philanthropy_title),
                                description = stringResource(R.string.act_cat_philanthropy_desc),
                                outcomePromise = stringResource(R.string.action_promise_philanthropy),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.SAFE,
                                accent = ActionCardAccent.GOLD,
                                onClick = { activeActionSheet = ActionSheet.PHILANTHROPY_GOALS }
                            )
                        }
                    }

                    if (character.age >= 14 && character.alive && !awaitingTrial) {
                        item(key = "live_commute_transit_card") {
                            ActionCard(
                                icon = AppIcons.forActionCategory(ActionCategoryIcon.COMMUTE),
                                title = stringResource(R.string.routine_category_commute),
                                description = stringResource(R.string.btn_transit_commute_desc),
                                outcomePromise = stringResource(R.string.action_promise_commute),
                                energyCost = 1,
                                riskLevel = ActivityRiskLevel.LOW,
                                onClick = onCommuteTransit
                            )
                        }
                    }
                }

                // ZONE 5: RISK (behind its own dedicated header tile)
                if (showRiskZone) {
                    item(key = "zone_risk_gate_tile") {
                        RiskZoneGateTile(
                            optionCount = riskCount,
                            heatLevel = character.criminalRecord.heatLevel,
                            expanded = riskDrawerExpanded,
                            onToggle = { riskDrawerExpanded = !riskDrawerExpanded }
                        )
                    }

                    item(key = "zone_risk_drawer") {
                        AnimatedVisibility(
                            visible = riskDrawerExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (awaitingTrial) {
                                    InlineBanner(
                                        message = stringResource(R.string.action_lock_reason_trial),
                                        severity = BannerSeverity.WARNING
                                    )
                                }
                                if (showCrimeActions || showExpungement) {
                                    ActionCard(
                                        icon = AppIcons.forActionCategory(ActionCategoryIcon.CRIME),
                                        title = stringResource(R.string.act_cat_crime_title),
                                        description = if (character.criminalRecord.hasRecord) {
                                            stringResource(R.string.action_subtitle_heat_fmt, character.criminalRecord.heatLevel)
                                        } else {
                                            stringResource(R.string.act_cat_crime_desc)
                                        },
                                        outcomePromise = stringResource(R.string.action_promise_crime),
                                        energyCost = 2,
                                        riskLevel = ActivityRiskLevel.HIGH,
                                        trailingBadge = if (character.criminalRecord.heatLevel > 40) {
                                            stringResource(R.string.action_badge_heat_alert)
                                        } else null,
                                        accent = ActionCardAccent.RISK,
                                        onClick = { activeActionSheet = ActionSheet.CRIME }
                                    )
                                }
                                if (showDoubleLife) {
                                    val activeSecret = character.doubleLife.activeSecret
                                    ActionCard(
                                        icon = AppIcons.forActionCategory(ActionCategoryIcon.DOUBLE_LIFE),
                                        title = stringResource(R.string.title_double_life),
                                        description = if (activeSecret != null) {
                                            stringResource(
                                                R.string.action_subtitle_double_life_active_fmt,
                                                activeSecret.codename,
                                                activeSecret.exposureRisk
                                            )
                                        } else {
                                            stringResource(R.string.desc_double_life_none)
                                        },
                                        outcomePromise = stringResource(R.string.action_promise_double_life),
                                        energyCost = 2,
                                        riskLevel = ActivityRiskLevel.UNDERWORLD,
                                        usedThisYear = activeSecret?.actionDoneThisYear == true,
                                        accent = ActionCardAccent.RISK,
                                        onClick = onOpenDoubleLife
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
            }
        }
    }

    // Level-1 SheetScaffold Hosts (Column + verticalScroll, max 2 drill-down levels)
    when (activeActionSheet) {
        ActionSheet.CHILDHOOD -> {
            ChildhoodActionsSheet(
                character = character,
                leisureEngine = leisureEngine,
                leisureActivities = leisureActivities,
                showStudySession = showStudySession,
                yearQuests = yearQuests,
                onPerformStudySession = {
                    activeActionSheet = ActionSheet.NONE
                    onPerformStudySession()
                },
                onSelectLeisure = { activity ->
                    activeActionSheet = ActionSheet.NONE
                    if (activity == LeisureActivity.SNEAK_OUT) {
                        pendingConfirm = PendingAction.Leisure(activity)
                    } else {
                        onPerformLeisure(activity)
                    }
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.MIND_BODY -> {
            LeisureLifestyleBoardSheet(
                character = character,
                onPerformLeisure = { activity ->
                    activeActionSheet = ActionSheet.NONE
                    onPerformLeisure(activity)
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.DOCTOR_HEALTH -> {
            HealthWellnessHubSheet(
                character = character,
                onVisitDoctor = { conditionId, tier ->
                    activeActionSheet = ActionSheet.NONE
                    onVisitDoctor(conditionId, tier)
                },
                onSetLifestyleOption = { option, enable ->
                    activeActionSheet = ActionSheet.NONE
                    onSetLifestyleOption(option, enable)
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.SKILLS_MASTERY -> {
            SkillsMasterySheet(
                character = character,
                yearQuests = yearQuests,
                onPracticeSkill = { skillType ->
                    activeActionSheet = ActionSheet.NONE
                    onPracticeSkill(skillType)
                },
                onTakeMasterclass = { skillType ->
                    activeActionSheet = ActionSheet.NONE
                    onTakeMasterclass(skillType)
                },
                onShowcaseSkill = { skillType ->
                    activeActionSheet = ActionSheet.NONE
                    onShowcaseSkill(skillType)
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.LOVE_FAMILY -> {
            LoveFamilyAdoptionSheet(
                character = character,
                showAdoptPetActions = showAdoptPetActions,
                showAdoptChild = showAdoptChild,
                onSelectPet = { species ->
                    activeActionSheet = ActionSheet.NONE
                    pendingConfirm = PendingAction.AdoptPet(species)
                },
                onSelectAdoptChild = {
                    activeActionSheet = ActionSheet.NONE
                    pendingConfirm = PendingAction.AdoptChild
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.SIDE_HUSTLES -> {
            SideHustlesSheet(
                character = character,
                careerEngine = careerEngine,
                yearQuests = yearQuests,
                showSocialMediaActions = showSocialMediaActions,
                showJobsAndHustles = showJobsAndHustles,
                showStudentPartTime = showStudentPartTime,
                showSideHustleActions = showSideHustleActions,
                onCreateSocialAccount = {
                    activeActionSheet = ActionSheet.NONE
                    onCreateSocialAccount()
                },
                onPostSocialContent = {
                    activeActionSheet = ActionSheet.NONE
                    onPostSocialContent()
                },
                onMonetizeSocialAccount = {
                    activeActionSheet = ActionSheet.NONE
                    onMonetizeSocialAccount()
                },
                onRestStudentEnergy = {
                    activeActionSheet = ActionSheet.NONE
                    onRestStudentEnergy()
                },
                onWorkPartTime = { job ->
                    activeActionSheet = ActionSheet.NONE
                    onWorkPartTime(job)
                },
                onQuitPartTimeJob = {
                    activeActionSheet = ActionSheet.NONE
                    onQuitPartTimeJob()
                },
                onExecuteSideHustle = { hustleType ->
                    activeActionSheet = ActionSheet.NONE
                    onExecuteSideHustle(hustleType)
                },
                onTrainTalent = { training ->
                    activeActionSheet = ActionSheet.NONE
                    onTrainTalent(training)
                },
                onSignEndorsement = {
                    activeActionSheet = ActionSheet.NONE
                    onSignEndorsement()
                },
                onDropEndorsement = {
                    activeActionSheet = ActionSheet.NONE
                    onDropEndorsement()
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.LICENSES_RELOCATION -> {
            RelocationBoardSheet(
                character = character,
                onRenewVisa = {
                    activeActionSheet = ActionSheet.NONE
                    onRenewVisa()
                },
                onApplyForCitizenship = {
                    activeActionSheet = ActionSheet.NONE
                    onApplyForCitizenship()
                },
                onTakeDrivingTest = {
                    activeActionSheet = ActionSheet.NONE
                    onTakeDrivingTest()
                },
                onRelocate = { targetCountryCode ->
                    activeActionSheet = ActionSheet.NONE
                    onRelocateToCountry(targetCountryCode)
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.PHILANTHROPY_GOALS -> {
            PhilanthropyGoalsSheet(
                character = character,
                showPhilanthropy = showPhilanthropy,
                showBucketList = showBucketList,
                donationAmounts = donationAmounts,
                yearQuests = yearQuests,
                onVolunteer = {
                    activeActionSheet = ActionSheet.NONE
                    onVolunteer()
                },
                onDonate = { amount ->
                    activeActionSheet = ActionSheet.NONE
                    onDonateToCharity(amount)
                },
                onAdoptBucketGoal = { templateId ->
                    activeActionSheet = ActionSheet.NONE
                    onAdoptBucketGoal(templateId)
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.CRIME -> {
            CrimeHeistBoardSheet(
                character = character,
                crimeEngine = crimeEngine,
                onAttemptStreetCrime = { type ->
                    activeActionSheet = ActionSheet.NONE
                    pendingConfirm = PendingAction.Crime(type)
                },
                onAttemptTargetedCrime = { target ->
                    activeActionSheet = ActionSheet.NONE
                    pendingConfirm = PendingAction.TargetedCrime(target)
                },
                onCaseTarget = { target ->
                    activeActionSheet = ActionSheet.NONE
                    onCaseCrimeTarget(target)
                },
                onLayLow = {
                    activeActionSheet = ActionSheet.NONE
                    onLayLowCrime()
                },
                onBribeInformant = {
                    activeActionSheet = ActionSheet.NONE
                    onBribeInformantCrime()
                },
                onRequestExpungement = {
                    activeActionSheet = ActionSheet.NONE
                    pendingConfirm = PendingAction.RequestExpungement
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.PRISON -> {
            PrisonYardBoardSheet(
                character = character,
                crimeEngine = crimeEngine,
                onPerformActivity = { activity ->
                    activeActionSheet = ActionSheet.NONE
                    when (activity) {
                        PrisonActivity.PRISON_ESCAPE_ATTEMPT -> pendingConfirm = PendingAction.PrisonEscape
                        PrisonActivity.PRISON_YARD_GANG -> pendingConfirm = PendingAction.PrisonGang
                        else -> onPerformPrisonActivity(activity)
                    }
                },
                onDismiss = { activeActionSheet = ActionSheet.NONE }
            )
        }

        ActionSheet.NONE -> Unit
    }

    // Odds-in-words SheetScaffold confirmation for risky or destructive actions
    pendingConfirm?.let { action ->
        val spec = buildConfirmSpec(character = character, action = action, crimeEngine = crimeEngine)
        ActionConfirmSheet(
            spec = spec,
            onConfirm = {
                pendingConfirm = null
                when (action) {
                    is PendingAction.Crime -> onAttemptCrime(action.type)
                    is PendingAction.TargetedCrime -> onAttemptTargetedCrime(action.target)
                    PendingAction.RequestExpungement -> onRequestExpungement()
                    is PendingAction.AdoptPet -> onAdoptPet(action.species)
                    PendingAction.AdoptChild -> onAdoptChild()
                    is PendingAction.Leisure -> onPerformLeisure(action.activity)
                    PendingAction.PrisonGang -> onPerformPrisonActivity(PrisonActivity.PRISON_YARD_GANG)
                    PendingAction.PrisonEscape -> onPerformPrisonActivity(PrisonActivity.PRISON_ESCAPE_ATTEMPT)
                }
            },
            onDismiss = { pendingConfirm = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestedActionCard(
    item: SuggestedActionItem,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(item.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .staggeredEntrance(index = (item.key.hashCode() and 3), triggerKey = item.key)
            .pressBounce(pressed = isPressed, pressedScale = 0.94f)
            .clip(RoundedCornerShape(14.dp))
            .background(toneColors.container.copy(alpha = if (tokens.isDark) 0.55f else 0.72f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = item.onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(toneColors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.reasonTag,
                style = MaterialTheme.typography.labelSmall,
                color = toneColors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RiskZoneGateTile(
    optionCount: Int,
    heatLevel: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onToggle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZoneHeaderTile(
                    zone = ActionZoneType.RISK,
                    optionCount = optionCount,
                    highlightBadge = if (heatLevel > 0) stringResource(R.string.action_subtitle_heat_fmt, heatLevel) else null,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = tokens.danger.accent,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = if (expanded) 90f else 0f }
                )
            }
        }
        if (!expanded && heatLevel > 40) {
            RiskChip(riskLevel = ActivityRiskLevel.HIGH)
        }
    }
}

@Composable
private fun CrimeStatusBannerCard(statusKind: CrimeStatusKind, yearsRemaining: Int) {
    val message = when (statusKind) {
        CrimeStatusKind.AWAITING_TRIAL -> stringResource(R.string.crime_status_awaiting_trial)
        CrimeStatusKind.INCARCERATED -> "${pluralStringResource(R.plurals.msg_in_prison, yearsRemaining, yearsRemaining)} · ${stringResource(R.string.crime_status_parole_hint)}"
        CrimeStatusKind.CLEAR -> return
    }
    InlineBanner(
        title = stringResource(R.string.section_street_risks),
        message = message,
        severity = BannerSeverity.ERROR
    )
}

@Composable
private fun buildConfirmSpec(
    character: Character,
    action: PendingAction,
    crimeEngine: CrimeEngine
): ActionConfirmSpec = when (action) {
    is PendingAction.Crime -> {
        val odds = (crimeEngine.successChance(character, action.type) * 100).toInt()
        val (title, description) = when (action.type) {
            CrimeType.PICKPOCKET -> stringResource(R.string.dialog_crime_pickpocket_title) to
                stringResource(R.string.dialog_crime_pickpocket_desc)
            CrimeType.SHOPLIFT -> stringResource(R.string.dialog_crime_shoplift_title) to
                stringResource(R.string.dialog_crime_shoplift_desc)
            CrimeType.FRAUD -> stringResource(R.string.dialog_crime_fraud_title) to
                stringResource(R.string.dialog_crime_fraud_desc)
        }
        ActionConfirmSpec(
            title = title,
            subtitle = stringResource(R.string.action_confirm_risk_header),
            description = description,
            confirmLabel = stringResource(R.string.btn_attempt),
            oddsTier = ActionOddsTier.fromSuccessPercent(odds),
            riskLevel = if (action.type == CrimeType.FRAUD) ActivityRiskLevel.HIGH else ActivityRiskLevel.MODERATE,
            isDestructive = true,
            leadingIcon = AppIcons.forCrime(action.type)
        )
    }

    is PendingAction.TargetedCrime -> {
        val odds = (crimeEngine.calculateTargetCrimeSuccessChance(character, action.target) * 100).toInt()
        val rewardLabel = formatMoney(
            EconomyScaler.scaleAmount(action.target.baseReward, character.countryCode),
            character.countryCode
        )
        val cleanName = action.target.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
        ActionConfirmSpec(
            title = stringResource(R.string.action_crime_targeted_title_fmt, action.target.category, cleanName),
            subtitle = stringResource(R.string.action_confirm_risk_header),
            description = stringResource(R.string.action_crime_targeted_desc_fmt, rewardLabel, action.target.notorietyGain),
            confirmLabel = stringResource(R.string.btn_attempt),
            oddsTier = ActionOddsTier.fromSuccessPercent(odds),
            riskLevel = ActivityRiskLevel.UNDERWORLD,
            isDestructive = true,
            leadingIcon = AppIcons.HeistMask
        )
    }

    PendingAction.RequestExpungement -> {
        ActionConfirmSpec(
            title = stringResource(R.string.dialog_expunge_title),
            subtitle = stringResource(R.string.action_confirm_destructive_header),
            description = stringResource(
                R.string.dialog_expunge_body,
                formatMoney(crimeEngine.expungementFee(character), character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_request_expungement),
            oddsTier = ActionOddsTier.COIN_FLIP,
            riskLevel = ActivityRiskLevel.MODERATE,
            isDestructive = true,
            leadingIcon = AppIcons.CourtGavel
        )
    }

    is PendingAction.AdoptPet -> {
        val entry = com.maisha.game.data.PetCatalog.findBySpecies(action.species)
        val adoptionCost = entry?.let {
            formatMoney(EconomyScaler.scaleAmount(it.adoptionFee, character.countryCode), character.countryCode)
        } ?: ""
        ActionConfirmSpec(
            title = stringResource(R.string.dialog_adopt_pet_title),
            subtitle = stringResource(R.string.action_confirm_destructive_header),
            description = stringResource(
                R.string.dialog_adopt_pet_description,
                adoptPetTitle(action.species),
                adoptionCost
            ),
            confirmLabel = stringResource(R.string.btn_adopt_pet),
            oddsTier = ActionOddsTier.LIKELY,
            riskLevel = ActivityRiskLevel.SAFE,
            isDestructive = false,
            leadingIcon = AppIcons.Family
        )
    }

    PendingAction.AdoptChild -> {
        ActionConfirmSpec(
            title = stringResource(R.string.dialog_adopt_child_title),
            subtitle = stringResource(R.string.action_confirm_destructive_header),
            description = stringResource(R.string.dialog_adopt_child_body),
            confirmLabel = stringResource(R.string.btn_adopt_child),
            oddsTier = ActionOddsTier.LIKELY,
            riskLevel = ActivityRiskLevel.LOW,
            isDestructive = false,
            leadingIcon = AppIcons.Family
        )
    }

    is PendingAction.Leisure -> {
        val cost = LeisureEngine().cost(action.activity, character.countryCode)
        ActionConfirmSpec(
            title = leisureTitle(action.activity),
            subtitle = stringResource(R.string.action_confirm_risk_header),
            description = stringResource(
                R.string.dialog_leisure_body,
                leisureDescription(action.activity),
                formatMoney(cost, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_leisure_go),
            oddsTier = ActionOddsTier.COIN_FLIP,
            riskLevel = ActivityRiskLevel.MODERATE,
            isDestructive = false,
            leadingIcon = AppIcons.Mischief
        )
    }

    PendingAction.PrisonGang -> {
        ActionConfirmSpec(
            title = stringResource(R.string.prison_gang_title),
            subtitle = stringResource(R.string.action_confirm_risk_header),
            description = stringResource(R.string.prison_gang_desc),
            confirmLabel = stringResource(R.string.btn_align_yard_crew),
            oddsTier = ActionOddsTier.COIN_FLIP,
            riskLevel = ActivityRiskLevel.HIGH,
            isDestructive = true,
            leadingIcon = AppIcons.PrisonBars
        )
    }

    PendingAction.PrisonEscape -> {
        val escapeOdds = (crimeEngine.calculateEscapeChance(character) * 100).toInt()
        ActionConfirmSpec(
            title = stringResource(R.string.prison_escape_title),
            subtitle = stringResource(R.string.action_confirm_risk_header),
            description = stringResource(R.string.desc_breakout_danger),
            confirmLabel = stringResource(R.string.btn_escape_breakout),
            oddsTier = ActionOddsTier.fromSuccessPercent(escapeOdds),
            riskLevel = ActivityRiskLevel.UNDERWORLD,
            isDestructive = true,
            leadingIcon = AppIcons.PrisonEscape
        )
    }
}
