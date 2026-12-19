package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldScope
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.GiftTier
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.RelationshipEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.SocialMediaEngine
import com.maisha.game.domain.hasSpouse
import com.maisha.game.domain.spouse
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.DatingMatchSheet
import com.maisha.game.ui.components.EmptyStateCard
import com.maisha.game.ui.components.FameSocialMediaBoard
import com.maisha.game.ui.components.JobInterviewDialog
import com.maisha.game.ui.components.JobOpportunityCard
import com.maisha.game.ui.components.PersonAvatar
import com.maisha.game.ui.components.WorldHeadlineDetailSheet
import com.maisha.game.ui.components.WorldUiHelper
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.statThresholdTone
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Campaign
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.PhoneAndroid
import com.maisha.game.ui.theme.icons.rounded.Public
import com.maisha.game.ui.theme.icons.rounded.Work
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney

enum class SimuPhoneEra {
    FEATURE_PHONE,
    SMARTPHONE
}

enum class SimuApp {
    BANK,
    FEED,
    MATCH,
    JOBS,
    NEWS,
    CONTACTS
}

data class SimuBadges(
    val bank: Int = 0,
    val feed: Int = 0,
    val match: Int = 0,
    val jobs: Int = 0,
    val news: Int = 0,
    val contacts: Int = 0
) {
    val total: Int get() = bank + feed + match + jobs + news + contacts

    fun forApp(app: SimuApp): Int = when (app) {
        SimuApp.BANK -> bank
        SimuApp.FEED -> feed
        SimuApp.MATCH -> match
        SimuApp.JOBS -> jobs
        SimuApp.NEWS -> news
        SimuApp.CONTACTS -> contacts
    }
}

object SimuHubHelper {
    const val MIN_SIMU_AGE = 12
    const val FEATURE_PHONE_CUTOFF_YEAR = 2008

    fun isSimuAvailable(character: Character): Boolean =
        character.alive &&
            character.age >= MIN_SIMU_AGE &&
            !character.criminalRecord.currentlyIncarcerated

    fun resolvePhoneEra(character: Character): SimuPhoneEra =
        if (character.worldState.activeEraTitleKey == "world_era_feature_phones" ||
            character.currentCalendarYear() < FEATURE_PHONE_CUTOFF_YEAR
        ) {
            SimuPhoneEra.FEATURE_PHONE
        } else {
            SimuPhoneEra.SMARTPHONE
        }

    fun computeSimuBadges(character: Character, uiState: LifeUiState): SimuBadges {
        if (!isSimuAvailable(character)) return SimuBadges()
        val calendarYear = character.currentCalendarYear()

        val bankAlert = (if (character.finance.mobileOverdraftUsed > 0) 1 else 0) +
            (if (character.age >= 18 && uiState.projectedCashFlow.netCashFlow < 0) 1 else 0)
        val feedAlert = if (
            character.age >= SocialMediaEngine.MIN_ACCOUNT_AGE &&
            (character.socialMedia.dramaActive || !character.socialMedia.hasAccount)
        ) {
            1
        } else {
            0
        }
        val matchAlert = if (
            character.age >= 18 &&
            !character.hasSpouse() &&
            uiState.datingProspects.isNotEmpty()
        ) {
            uiState.datingProspects.size.coerceAtMost(99)
        } else {
            0
        }
        val jobsAlert = if (
            character.age >= 18 &&
            !character.career.isRetired &&
            character.career.currentJob == null
        ) {
            uiState.eligibleJobs.size.coerceAtMost(99)
        } else {
            0
        }
        val newsAlert = character.worldState.recentHeadlines.count { it.year == calendarYear }
            .coerceAtMost(99)
        val contactsAlert = character.family.count {
            it.alive && !it.interactedThisYear && it.relationshipLevel < 40
        }.coerceAtMost(99)

        return SimuBadges(
            bank = bankAlert,
            feed = feedAlert,
            match = matchAlert,
            jobs = jobsAlert,
            news = newsAlert,
            contacts = contactsAlert
        )
    }
}

@Composable
fun SimuSheet(
    uiState: LifeUiState,
    onDismiss: () -> Unit,
    onDepositCountryInstrument: (Int) -> Unit = {},
    onWithdrawCountryInstrument: (Int) -> Unit = {},
    onRepayCreditLine: (Int) -> Unit = {},
    onRepayStudentLoan: (Int) -> Unit = {},
    onSendRemittance: (Int) -> Unit = {},
    onCreateSocialAccount: () -> Unit = {},
    onPostSocialContent: () -> Unit = {},
    onBrandSponsorship: () -> Unit = {},
    onCreatorCollab: () -> Unit = {},
    onDigitalDetox: () -> Unit = {},
    onMonetizeSocialAds: () -> Unit = {},
    onHandleSocialDrama: (Boolean) -> Unit = {},
    onTrainTalent: (TalentTraining) -> Unit = {},
    onSignEndorsement: () -> Unit = {},
    onDropEndorsement: () -> Unit = {},
    onLeaveCareerTrack: () -> Unit = {},
    onStartCareerTrack: (CareerTrack) -> Unit = {},
    onPracticeCareerTrack: () -> Unit = {},
    onFindDate: () -> Unit = {},
    onStartDating: (Person) -> Unit = {},
    onApplyForJob: (String) -> Unit = {},
    onStartJobInterview: (String) -> Unit = {},
    onAnswerJobInterview: (InterviewChoice) -> Unit = {},
    onDismissJobInterview: () -> Unit = {},
    onWorkPartTime: (PartTimeJob) -> Unit = {},
    onExecuteSideHustle: (HustleType) -> Unit = {},
    onQuitPartTimeJob: () -> Unit = {},
    onRestStudentEnergy: () -> Unit = {},
    onSelectWorldHeadline: (WorldHeadline) -> Unit = {},
    onFamilyMemberSelected: (Person) -> Unit = {},
    onFamilyInteraction: (String, InteractionType, GiftTier?) -> Unit = { _, _, _ -> },
    initialApp: SimuApp? = null
) {
    val character = uiState.character ?: return
    val tokens = MaishaKitTheme.tokens
    val era = remember(character) { SimuHubHelper.resolvePhoneEra(character) }
    val badges = remember(character, uiState.projectedCashFlow, uiState.datingProspects, uiState.eligibleJobs) {
        SimuHubHelper.computeSimuBadges(character, uiState)
    }
    var activeAppName by rememberSaveable { mutableStateOf(initialApp?.name) }
    val activeApp = activeAppName?.let { name -> SimuApp.entries.firstOrNull { it.name == name } }
    var inlineHeadline by remember { mutableStateOf<WorldHeadline?>(null) }
    val careerEngine = remember { CareerEngine(HealthEngine(), RelocationEngine()) }

    inlineHeadline?.let { headline ->
        WorldHeadlineDetailSheet(
            headline = headline,
            onDismiss = { inlineHeadline = null }
        )
    }

    uiState.activeJobInterview?.let { session ->
        JobInterviewDialog(
            session = session,
            onAnswerSelected = onAnswerJobInterview,
            onDismiss = onDismissJobInterview
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.scrim)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val isFeaturePhone = era == SimuPhoneEra.FEATURE_PHONE
            val chassisShape = RoundedCornerShape(if (isFeaturePhone) 18.dp else 32.dp)
            val chassisBg = if (isFeaturePhone) tokens.surfaceSunken else tokens.surfaceElevated
            val bezelBorder = if (isFeaturePhone) tokens.inkSecondary else tokens.brand.border

            Surface(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .testTag("simu_phone_chassis"),
                shape = chassisShape,
                color = chassisBg,
                border = BorderStroke(2.dp, bezelBorder),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    SimuDeviceTopBezel(
                        character = character,
                        era = era,
                        activeApp = activeApp,
                        onBackHome = { activeAppName = null },
                        onClose = onDismiss
                    )

                    // Inner display surface
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = if (isFeaturePhone) 10.dp else 8.dp),
                        shape = RoundedCornerShape(if (isFeaturePhone) 12.dp else 20.dp),
                        color = tokens.canvas,
                        border = BorderStroke(1.dp, tokens.hairline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SimuInlineFeedbackBanner(uiState = uiState)

                            when (activeApp) {
                                null -> SimuHomeGrid(
                                    character = character,
                                    badges = badges,
                                    era = era,
                                    onSelectApp = { app -> activeAppName = app.name }
                                )
                                SimuApp.BANK -> SimuBankApp(
                                    character = character,
                                    cashFlow = uiState.projectedCashFlow,
                                    onDepositCountryInstrument = onDepositCountryInstrument,
                                    onWithdrawCountryInstrument = onWithdrawCountryInstrument,
                                    onRepayCreditLine = onRepayCreditLine,
                                    onRepayStudentLoan = onRepayStudentLoan,
                                    onSendRemittance = onSendRemittance
                                )
                                SimuApp.FEED -> SimuFeedApp(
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
                                SimuApp.MATCH -> SimuMatchApp(
                                    character = character,
                                    prospects = uiState.datingProspects,
                                    onFindDate = onFindDate,
                                    onStartDating = onStartDating
                                )
                                SimuApp.JOBS -> SimuJobsApp(
                                    character = character,
                                    eligibleJobs = uiState.eligibleJobs,
                                    careerEngine = careerEngine,
                                    onApplyJob = { job ->
                                        if (uiState.eligibleJobs.any { it.id == job.id }) {
                                            onStartJobInterview(job.id)
                                        } else {
                                            onApplyForJob(job.id)
                                        }
                                    },
                                    onWorkPartTime = onWorkPartTime,
                                    onExecuteSideHustle = onExecuteSideHustle,
                                    onQuitPartTimeJob = onQuitPartTimeJob,
                                    onRestStudentEnergy = onRestStudentEnergy
                                )
                                SimuApp.NEWS -> SimuNewsApp(
                                    character = character,
                                    onSelectHeadline = { headline ->
                                        inlineHeadline = headline
                                        onSelectWorldHeadline(headline)
                                    }
                                )
                                SimuApp.CONTACTS -> SimuContactsApp(
                                    character = character,
                                    onMemberSelected = onFamilyMemberSelected,
                                    onInteraction = onFamilyInteraction
                                )
                            }
                        }
                    }

                    SimuDeviceBottomBar(
                        era = era,
                        hasActiveApp = activeApp != null,
                        onHome = { activeAppName = null },
                        onClose = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun SimuDeviceTopBezel(
    character: Character,
    era: SimuPhoneEra,
    activeApp: SimuApp?,
    onBackHome: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val year = character.currentCalendarYear()
    val subtitleText = if (era == SimuPhoneEra.FEATURE_PHONE) {
        stringResource(R.string.simu_subtitle_feature, year)
    } else {
        stringResource(R.string.simu_subtitle_smart, year)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (era == SimuPhoneEra.FEATURE_PHONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(52.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tokens.hairline)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(72.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(tokens.inkPrimary.copy(alpha = 0.85f))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (activeApp != null) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("simu_back_home_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.simu_back_home),
                        tint = tokens.inkPrimary
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tokens.brand.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = tokens.brand.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeApp?.let { simuAppTitle(it) } ?: stringResource(R.string.simu_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Black,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            StatusPill(
                label = stringResource(
                    if (era == SimuPhoneEra.FEATURE_PHONE) {
                        R.string.simu_era_feature_badge
                    } else {
                        R.string.simu_era_smart_badge
                    }
                ),
                tone = if (era == SimuPhoneEra.FEATURE_PHONE) Tone.WARM else Tone.INFO
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("simu_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.simu_close_cd),
                    tint = tokens.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun SimuDeviceBottomBar(
    era: SimuPhoneEra,
    hasActiveApp: Boolean,
    onHome: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    if (era == SimuPhoneEra.FEATURE_PHONE) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = hasActiveApp, onClick = onHome)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = stringResource(R.string.simu_back_home),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasActiveApp) tokens.inkPrimary else tokens.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = tokens.brand.container,
                border = BorderStroke(1.5.dp, tokens.brand.accent),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = if (hasActiveApp) onHome else onClose)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = stringResource(R.string.simu_back_home),
                        tint = tokens.brand.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = stringResource(R.string.btn_close),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = if (hasActiveApp) onHome else onClose)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tokens.inkSecondary.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun SimuHomeGrid(
    character: Character,
    badges: SimuBadges,
    era: SimuPhoneEra,
    onSelectApp: (SimuApp) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val flavor = remember(character.countryCode) { CountryCatalog.flavorFor(character.countryCode) }
    val walletLabel = flavor.popularMoneyAppOrBank
        ?: CountryCatalog.financeProfileFor(character.countryCode).primaryInstrument.localName

    // Compact carrier/status strip inside phone home screen
    LedgeCard(
        variant = LedgeCardVariant.SUNKEN,
        tone = Tone.NEUTRAL,
        hasLedge = false,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CountryFlag(countryCode = character.countryCode, size = 24.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = walletLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatMoney(character.stats.money, character.countryCode),
                    style = TabularFigures.copy(fontSize = 14.sp),
                    color = tokens.positive.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                label = if (era == SimuPhoneEra.FEATURE_PHONE) "2G" else "5G",
                tone = Tone.POSITIVE
            )
        }
    }

    val appRows = listOf(
        listOf(SimuApp.BANK, SimuApp.FEED, SimuApp.MATCH),
        listOf(SimuApp.JOBS, SimuApp.NEWS, SimuApp.CONTACTS)
    )

    appRows.forEach { rowApps ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rowApps.forEach { app ->
                SimuAppTile(
                    app = app,
                    badgeCount = badges.forApp(app),
                    onClick = { onSelectApp(app) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SimuAppTile(
    app: SimuApp,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val title = simuAppTitle(app)
    val (icon, tone) = simuAppIconAndTone(app)
    val toneColors = tokens.resolve(tone)
    val a11yLabel = if (badgeCount > 0) {
        stringResource(R.string.simu_app_badge_cd, title, badgeCount)
    } else {
        title
    }

    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("simu_app_tile_${app.name.lowercase()}")
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = a11yLabel
            },
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.hairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (badgeCount > 0) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd),
                    shape = CircleShape,
                    color = tokens.danger.accent
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = tokens.danger.onAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(toneColors.container)
                        .border(1.dp, toneColors.border, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun simuAppTitle(app: SimuApp): String = when (app) {
    SimuApp.BANK -> stringResource(R.string.simu_app_bank)
    SimuApp.FEED -> stringResource(R.string.simu_app_feed)
    SimuApp.MATCH -> stringResource(R.string.simu_app_match)
    SimuApp.JOBS -> stringResource(R.string.simu_app_jobs)
    SimuApp.NEWS -> stringResource(R.string.simu_app_news)
    SimuApp.CONTACTS -> stringResource(R.string.simu_app_contacts)
}

private fun simuAppIconAndTone(app: SimuApp): Pair<ImageVector, Tone> = when (app) {
    SimuApp.BANK -> Icons.Rounded.AccountBalanceWallet to Tone.POSITIVE
    SimuApp.FEED -> Icons.Rounded.Campaign to Tone.BRAND
    SimuApp.MATCH -> Icons.Rounded.Favorite to Tone.WARM
    SimuApp.JOBS -> Icons.Rounded.Work to Tone.INFO
    SimuApp.NEWS -> Icons.Rounded.Public to Tone.INFO
    SimuApp.CONTACTS -> Icons.Rounded.Groups to Tone.NEUTRAL
}

@Composable
private fun SimuInlineFeedbackBanner(uiState: LifeUiState) {
    val msg = uiState.careerMessage
        ?: uiState.assetsMessage
        ?: uiState.relationshipMessage
        ?: uiState.familyInteractionMessage
        ?: return
    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaishaKitTheme.tokens.inkPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimuBankApp(
    character: Character,
    cashFlow: AnnualCashFlow,
    onDepositCountryInstrument: (Int) -> Unit,
    onWithdrawCountryInstrument: (Int) -> Unit,
    onRepayCreditLine: (Int) -> Unit,
    onRepayStudentLoan: (Int) -> Unit,
    onSendRemittance: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val flavor = remember(character.countryCode) { CountryCatalog.flavorFor(character.countryCode) }
    val profile = remember(character.countryCode) { CountryCatalog.financeProfileFor(character.countryCode) }
    val moneyApp = flavor.popularMoneyAppOrBank ?: profile.primaryInstrument.localName
    val instrument = profile.primaryInstrument
    val minDeposit = EconomyScaler.scaleAmount(instrument.minimumDepositKenya, character.countryCode)

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        hasLedge = false
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryFlag(countryCode = character.countryCode, size = 20.dp)
                Text(
                    text = stringResource(R.string.simu_bank_wallet_fmt, moneyApp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = tokens.positive.onContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = formatMoney(character.stats.money, character.countryCode),
                style = MaterialTheme.typography.headlineSmall.merge(TabularFigures),
                color = tokens.positive.accent
            )
            Text(
                text = stringResource(
                    R.string.simu_bank_net_flow_fmt,
                    formatCompactMoney(cashFlow.netCashFlow, character.countryCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (cashFlow.netCashFlow >= 0) tokens.positive.onContainer else tokens.danger.accent
            )
        }
    }

    // Local financial instrument quick deposit / withdraw
    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.INFO,
        hasLedge = false
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${instrument.localName} · ${instrument.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Text(
                text = formatMoney(character.finance.countryInstrumentBalance, character.countryCode),
                style = TabularFigures.copy(fontSize = 16.sp),
                color = tokens.info.accent
            )
            Text(
                text = instrument.description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.country_finance_withdraw),
                    onClick = { onWithdrawCountryInstrument(minDeposit) },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = character.finance.countryInstrumentBalance >= minDeposit,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.country_finance_deposit),
                    onClick = { onDepositCountryInstrument(minDeposit) },
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = character.stats.money >= minDeposit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Loans & Credit quick repayment
    val totalDebt = character.finance.creditLineBalance +
        character.education.studentLoanBalance +
        character.finance.mobileOverdraftUsed
    if (totalDebt > 0 || character.finance.creditScore > 0) {
        LedgeCard(
            variant = LedgeCardVariant.FLAT,
            tone = Tone.NEUTRAL,
            hasLedge = false
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.simu_bank_debt_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = formatMoney(totalDebt, character.countryCode),
                    style = TabularFigures.copy(fontSize = 15.sp),
                    color = if (totalDebt > 0) tokens.danger.accent else tokens.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (character.finance.creditLineBalance > 0) {
                        val step = character.finance.creditLineBalance.coerceAtMost(minDeposit)
                        LedgeButton(
                            text = stringResource(
                                R.string.simu_bank_repay_debt_btn,
                                formatCompactMoney(step, character.countryCode)
                            ),
                            onClick = { onRepayCreditLine(step) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            enabled = character.stats.money >= step
                        )
                    }
                    if (character.education.studentLoanBalance > 0) {
                        val step = character.education.studentLoanBalance.coerceAtMost(minDeposit)
                        LedgeButton(
                            text = stringResource(
                                R.string.simu_bank_repay_debt_btn,
                                formatCompactMoney(step, character.countryCode)
                            ),
                            onClick = { onRepayStudentLoan(step) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            enabled = character.stats.money >= step
                        )
                    }
                }
            }
        }
    }

    // Foreign remittance action when living abroad
    if (character.isLivingAbroad()) {
        val remitStep = EconomyScaler.scaleAmount(15_000, character.countryCode)
        LedgeButton(
            text = stringResource(
                R.string.simu_bank_remittance_btn,
                formatCompactMoney(remitStep, character.countryCode)
            ),
            onClick = { onSendRemittance(remitStep) },
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.WARM,
            enabled = character.stats.money >= remitStep,
            fillMaxWidth = true
        )
    }
}

@Composable
private fun SimuFeedApp(
    character: Character,
    careerEngine: CareerEngine,
    onCreateAccount: () -> Unit,
    onPostContent: () -> Unit,
    onBrandSponsorship: () -> Unit,
    onCreatorCollab: () -> Unit,
    onDigitalDetox: () -> Unit,
    onMonetizeAds: () -> Unit,
    onHandleDrama: (Boolean) -> Unit,
    onTrainTalent: (TalentTraining) -> Unit,
    onSignEndorsement: () -> Unit,
    onDropEndorsement: () -> Unit,
    onLeaveCareerTrack: () -> Unit,
    onStartCareerTrack: (CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit
) {
    if (character.age < SocialMediaEngine.MIN_ACCOUNT_AGE) {
        EmptyStateCard(
            illustration = EmptyStateIllustration.ACTIONS,
            title = stringResource(R.string.simu_app_feed),
            message = stringResource(R.string.simu_feed_locked)
        )
        return
    }
    FameSocialMediaBoard(
        character = character,
        careerEngine = careerEngine,
        onCreateAccount = onCreateAccount,
        onPostContent = onPostContent,
        onBrandSponsorship = onBrandSponsorship,
        onCreatorCollab = onCreatorCollab,
        onDigitalDetox = onDigitalDetox,
        onMonetizeAds = onMonetizeAds,
        onHandleDrama = onHandleDrama,
        onTrainTalent = onTrainTalent,
        onSignEndorsement = onSignEndorsement,
        onDropEndorsement = onDropEndorsement,
        onLeaveCareerTrack = onLeaveCareerTrack,
        onStartCareerTrack = onStartCareerTrack,
        onPracticeCareerTrack = onPracticeCareerTrack
    )
}

@Composable
private fun SimuMatchApp(
    character: Character,
    prospects: List<Person>,
    onFindDate: () -> Unit,
    onStartDating: (Person) -> Unit
) {
    if (character.age < 18) {
        EmptyStateCard(
            illustration = EmptyStateIllustration.FAMILY,
            title = stringResource(R.string.simu_app_match),
            message = stringResource(R.string.simu_match_locked)
        )
        return
    }

    val tokens = MaishaKitTheme.tokens
    val dateFee = EconomyScaler.scaleAmount(RelationshipEngine.DATE_NIGHT_COST_KENYA, character.countryCode)
    val dateFeeFormatted = formatMoney(dateFee, character.countryCode)

    character.spouse()?.let { partner ->
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.WARM,
            hasLedge = false
        ) {
            Text(
                text = stringResource(
                    R.string.simu_match_partner_fmt,
                    partner.name,
                    partner.relationshipLevel
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.warm.onContainer
            )
        }
    }

    if (prospects.isNotEmpty()) {
        DatingMatchSheet(
            prospects = prospects,
            playerCountryCode = character.countryCode,
            dateFeeLabel = dateFeeFormatted,
            onStartDating = onStartDating,
            onDismiss = {},
            playerSmarts = character.stats.smarts,
            playerLooks = character.stats.looks
        )
    } else {
        LedgeButton(
            text = stringResource(R.string.simu_match_browse_btn, dateFeeFormatted),
            onClick = onFindDate,
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.BRAND,
            leadingIcon = Icons.Rounded.Favorite,
            enabled = character.stats.money >= dateFee && !character.hasSpouse(),
            fillMaxWidth = true
        )
    }
}

@Composable
private fun SimuJobsApp(
    character: Character,
    eligibleJobs: List<Job>,
    careerEngine: CareerEngine,
    onApplyJob: (Job) -> Unit,
    onWorkPartTime: (PartTimeJob) -> Unit,
    onExecuteSideHustle: (HustleType) -> Unit,
    onQuitPartTimeJob: () -> Unit,
    onRestStudentEnergy: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    character.career.currentJob?.let { job ->
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.INFO,
            hasLedge = false
        ) {
            Text(
                text = stringResource(R.string.simu_jobs_current_fmt, job.title, job.level),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.info.onContainer
            )
        }
    }

    JobsAndSideHustlesCard(
        character = character,
        careerEngine = careerEngine,
        onWorkPartTime = onWorkPartTime,
        onExecuteSideHustle = onExecuteSideHustle,
        onQuitPartTimeJob = onQuitPartTimeJob,
        onRestStudentEnergy = onRestStudentEnergy
    )

    if (character.age < 18) {
        EmptyStateCard(
            illustration = EmptyStateIllustration.ACTIONS,
            title = stringResource(R.string.simu_app_jobs),
            message = stringResource(R.string.simu_jobs_locked)
        )
        return
    }

    val countryJobs = remember(character.countryCode) { JobPool.getJobsForCountry(character.countryCode) }
    val eligibleIds = remember(eligibleJobs) { eligibleJobs.map { it.id }.toSet() }
    val visibleJobs = countryJobs.filter { it.id in eligibleIds }.ifEmpty { countryJobs.take(4) }

    visibleJobs.forEach { job ->
        JobOpportunityCard(
            character = character,
            job = job,
            countryCode = character.countryCode,
            isEligible = job.id in eligibleIds,
            ineligibilityReason = null,
            onApply = { onApplyJob(job) }
        )
    }
}

@Composable
private fun SimuNewsApp(
    character: Character,
    onSelectHeadline: (WorldHeadline) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val eraTitle = WorldUiHelper.eraLabel(character.worldState.activeEraTitleKey)
    if (eraTitle != null) {
        StatusPill(label = eraTitle, tone = Tone.INFO)
    }
    val headlines = character.worldState.recentHeadlines
    if (headlines.isEmpty()) {
        EmptyStateCard(
            illustration = EmptyStateIllustration.ACTIONS,
            title = stringResource(R.string.simu_app_news),
            message = stringResource(R.string.simu_news_empty, character.currentCalendarYear())
        )
        return
    }
    headlines.forEach { headline ->
        val tone = WorldUiHelper.categoryTone(headline.category)
        val title = WorldUiHelper.headlineTitle(headline)
        val scope = if (headline.scope == WorldScope.COUNTRY && !headline.countryCode.isNullOrBlank()) {
            CountryCatalog.getCountry(headline.countryCode).displayName
        } else {
            stringResource(R.string.world_headline_scope_global)
        }
        LedgeCard(
            variant = LedgeCardVariant.FLAT,
            tone = tone,
            hasLedge = false,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = { onSelectHeadline(headline) },
            contentDescription = "$title, $scope"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$scope · ${headline.year}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.resolve(tone).accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                val detail = WorldUiHelper.headlineDetail(headline)
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SimuContactsApp(
    character: Character,
    onMemberSelected: (Person) -> Unit,
    onInteraction: (String, InteractionType, GiftTier?) -> Unit
) {
    val livingContacts = remember(character.family) {
        character.family.filter { it.alive }.sortedBy { it.relationshipLevel }
    }
    if (livingContacts.isEmpty()) {
        EmptyStateCard(
            illustration = EmptyStateIllustration.FAMILY,
            title = stringResource(R.string.simu_app_contacts),
            message = stringResource(R.string.simu_contacts_empty)
        )
        return
    }
    livingContacts.forEach { person ->
        val tokens = MaishaKitTheme.tokens
        LedgeCard(
            variant = LedgeCardVariant.FLAT,
            tone = Tone.NEUTRAL,
            hasLedge = false,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = { onMemberSelected(person) }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PersonAvatar(
                        avatarConfig = person.avatarConfig,
                        size = 40,
                        age = person.age,
                        expression = ExpressionResolver.resolvePersonExpression(person),
                        hideFromAccessibility = true,
                        seed = person.id,
                        useCachedBitmap = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = person.relation.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary
                        )
                    }
                    StatusPill(
                        label = "${person.relationshipLevel}%",
                        tone = statThresholdTone(person.relationshipLevel)
                    )
                }
                HorizontalDivider(color = tokens.hairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LedgeButton(
                        text = stringResource(R.string.simu_contacts_meet),
                        onClick = { onInteraction(person.id, InteractionType.SPEND_TIME, null) },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                    LedgeButton(
                        text = stringResource(R.string.simu_contacts_praise),
                        onClick = { onInteraction(person.id, InteractionType.COMPLIMENT, null) },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                    LedgeButton(
                        text = stringResource(R.string.simu_contacts_gift),
                        onClick = { onInteraction(person.id, InteractionType.GIFT, GiftTier.SMALL) },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
