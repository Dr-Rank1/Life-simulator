package com.maisha.game.ui

import android.content.Context
import android.os.Trace
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.HeirCandidatePreview
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.CharacterDossierSheet
import com.maisha.game.ui.components.CountryFinanceSheet
import com.maisha.game.ui.components.DoubleLifeSheet
import com.maisha.game.ui.components.PersonCard
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.summary.HeirSelectionDialog
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.system.measureNanoTime

/**
 * Automated Robolectric + Compose UI benchmarks covering:
 * - Cold start critical path (EventRepository + SlotPicker first frame)
 * - Life tab render + 200-entry journal expand and scroll
 * - Opening/composing/dismissing three heavy bottom sheets
 * - List portrait rendering (PersonCard, HeirDossierCard, SlotCard)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp")
class UiPerformanceBenchmarkTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun richCharacterWithJournal(entryCount: Int): Character {
        val log = buildList {
            for (i in 0 until entryCount) {
                if (i % 5 == 0) {
                    val age = (45 - i / 5).coerceAtLeast(0)
                    add("── Age $age ──")
                } else {
                    add("Completed annual milestone #$i (+2 Health, +\$250 Cash)")
                }
            }
        }
        val family = (1..24).map { idx ->
            TestFixtures.person(
                id = "person_$idx",
                name = "Relative $idx",
                relation = if (idx <= 4) RelationType.CHILD else RelationType.FRIEND,
                age = 18 + idx,
                relationshipLevel = (30 + idx * 3).coerceAtMost(100)
            ).copy(
                avatarConfig = AvatarConfig(
                    skinTone = idx % AvatarConfig.SKIN_TONE_COUNT,
                    hairStyle = idx % AvatarConfig.HAIR_STYLE_COUNT,
                    hairColor = idx % AvatarConfig.HAIR_COLOR_COUNT,
                    outfitColor = idx % AvatarConfig.OUTFIT_COLOR_COUNT,
                    accessoryId = if (idx % 2 == 0) idx % AvatarConfig.ACCESSORY_COUNT else null
                )
            )
        }
        return TestFixtures.character(
            age = 45,
            countryCode = "KE",
            stats = Stats(money = 120_000, happiness = 78, health = 82, smarts = 74, looks = 68),
            family = family
        ).copy(eventLog = log)
    }

    @Test
    fun coldStart_eventRepositoryAndFirstFrame_underBudget() {
        val context = appContext()
        val repo = EventRepository(context, FinanceEngine())
        val eventLoadNs = measureNanoTime {
            runBlocking { repo.ensureLoaded() }
        }
        val firstFrameNs = measureNanoTime {
            Trace.beginSection("BenchColdStartFirstFrame")
            composeRule.setContent {
                MaishaTheme {
                    SlotPickerScreen(
                        uiState = SlotPickerUiState(
                            isLoading = false,
                            slots = listOf(
                                SlotSummary(
                                    slotId = 0,
                                    name = "Amani",
                                    age = 29,
                                    alive = true,
                                    isEmpty = false,
                                    netWorth = 45_000,
                                    countryCode = "KE",
                                    avatarConfig = AvatarConfig.DEFAULT
                                ),
                                SlotSummary(slotId = 1, name = null, age = null, alive = null, isEmpty = true),
                                SlotSummary(slotId = 2, name = null, age = null, alive = null, isEmpty = true)
                            )
                        ),
                        onContinue = {},
                        onViewSummary = {},
                        onStartNewLife = {},
                        onConfirmOverwrite = {},
                        onDismissOverwrite = {},
                        onClearCorruptedSlot = {},
                        onConfirmClearCorrupted = {},
                        onDismissClearCorrupted = {},
                        onOpenSettings = {}
                    )
                }
            }
            composeRule.waitForIdle()
            Trace.endSection()
        }
        val eventLoadMs = eventLoadNs / 1_000_000.0
        val firstFrameMs = firstFrameNs / 1_000_000.0
        println("[PERF] coldStart eventRepoLoad=${"%.1f".format(eventLoadMs)}ms slotPickerFirstFrame=${"%.1f".format(firstFrameMs)}ms combined=${"%.1f".format(eventLoadMs + firstFrameMs)}ms")
        assertTrue("First frame render should complete under 4000ms on Robolectric", firstFrameMs < 4000.0)
    }

    @Test
    fun lifeTab_200JournalEntries_expandAndScrollLatency() {
        val context = appContext()
        val character = richCharacterWithJournal(200)
        val uiState = LifeUiState(
            character = character,
            isLoading = false,
            netWorth = 120_000,
            tipsLoaded = true
        )
        val testFeedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))

        val initialComposeNs = measureNanoTime {
            composeRule.setContent {
                CompositionLocalProvider(LocalFeedbackManager provides testFeedback) {
                    MaishaTheme {
                        Box(modifier = Modifier.fillMaxSize()) {
                            TestLifeScreenHost(uiState = uiState)
                        }
                    }
                }
            }
            composeRule.waitForIdle()
        }

        val hiddenCount = character.eventLog.size - 30
        val expandLabel = context.resources.getQuantityString(R.plurals.btn_show_earlier_years, hiddenCount, hiddenCount)
        val expandNs = measureNanoTime {
            val listNode = composeRule.onAllNodes(hasScrollAction()).onFirst()
            // Ensure the footer toggle inside the LazyColumn is composed before clicking.
            listNode.performScrollToIndex(32)
            composeRule.waitForIdle()
            composeRule.onNodeWithText(expandLabel).performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        val scrollNs = measureNanoTime {
            val listNode = composeRule.onAllNodes(hasScrollAction()).onFirst()
            listNode.performScrollToIndex(60)
            composeRule.waitForIdle()
            listNode.performScrollToIndex(150)
            composeRule.waitForIdle()
            listNode.performScrollToIndex(0)
            composeRule.waitForIdle()
        }

        testFeedback.release()
        val initialMs = initialComposeNs / 1_000_000.0
        val expandMs = expandNs / 1_000_000.0
        val scrollMs = scrollNs / 1_000_000.0
        println("[PERF] lifeTab_200Journal initial=${"%.1f".format(initialMs)}ms expand=${"%.1f".format(expandMs)}ms scroll=${"%.1f".format(scrollMs)}ms")
        assertTrue("200-entry journal scroll should finish under 10000ms", scrollMs < 10000.0)
    }

    @Test
    fun threeHeavySheets_openAndDismissLatency() {
        val character = richCharacterWithJournal(40)
        var activeSheet by mutableIntStateOf(0)

        composeRule.setContent {
            MaishaTheme {
                when (activeSheet) {
                    1 -> CharacterDossierSheet(
                        character = character,
                        netWorth = 120_000,
                        onDismiss = { activeSheet = 0 }
                    )
                    2 -> CountryFinanceSheet(
                        character = character,
                        onDeposit = {},
                        onWithdraw = {},
                        onDismiss = { activeSheet = 0 }
                    )
                    3 -> DoubleLifeSheet(
                        character = character,
                        onAdoptSecret = { _, _, _ -> },
                        onPlantAlibi = {},
                        onScrubTracks = {},
                        onExploitSecret = {},
                        onComeClean = {},
                        onDismiss = { activeSheet = 0 }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val timings = DoubleArray(3)
        for (sheetIdx in 1..3) {
            timings[sheetIdx - 1] = measureNanoTime {
                composeRule.runOnUiThread { activeSheet = sheetIdx }
                composeRule.waitForIdle()
                composeRule.runOnUiThread { activeSheet = 0 }
                composeRule.waitForIdle()
            } / 1_000_000.0
        }
        val totalMs = timings.sum()
        println(
            "[PERF] heavySheets dossier=${"%.1f".format(timings[0])}ms " +
                "countryFinance=${"%.1f".format(timings[1])}ms doubleLife=${"%.1f".format(timings[2])}ms total=${"%.1f".format(totalMs)}ms"
        )
        assertTrue("Opening 3 heavy sheets should complete under 5000ms", totalMs < 5000.0)
    }

    @Test
    fun avatarLists_personCardsHeirCardsAndSlots_renderLatency() {
        val character = richCharacterWithJournal(10)
        val heirs = character.family.take(6)
        val heirPreviews = heirs.mapIndexed { i, p ->
            HeirCandidatePreview(
                heir = p,
                inheritanceCash = 20_000,
                estateSharePercent = if (i == 0) 50 else 10,
                relationshipLevel = p.relationshipLevel,
                isPrimaryBeneficiary = i == 0
            )
        }
        var showHeirs by mutableStateOf(false)
        var bumpTick by mutableIntStateOf(0)

        val personListNs = measureNanoTime {
            composeRule.setContent {
                MaishaTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            itemsIndexed(character.family, key = { idx, p -> "${p.id}_$idx" }) { _, person ->
                                PersonCard(
                                    person = person,
                                    relationLabel = "Friend",
                                    onClick = { bumpTick++ }
                                )
                            }
                        }
                        if (showHeirs) {
                            HeirSelectionDialog(
                                heirs = heirs,
                                slotNumber = 1,
                                selectedHeir = heirs.first(),
                                showConfirmation = false,
                                heirPreviews = heirPreviews,
                                onHeirSelected = {},
                                onConfirmContinue = {},
                                onDismissConfirmation = {},
                                onDismiss = { showHeirs = false }
                            )
                        }
                    }
                }
            }
            composeRule.waitForIdle()
        }

        val heirsNs = measureNanoTime {
            composeRule.runOnUiThread { showHeirs = true }
            composeRule.waitForIdle()
            composeRule.runOnUiThread { showHeirs = false }
            composeRule.waitForIdle()
        }

        val personListMs = personListNs / 1_000_000.0
        val heirsMs = heirsNs / 1_000_000.0
        println("[PERF] avatarLists personCards24=${"%.1f".format(personListMs)}ms heirSelection6=${"%.1f".format(heirsMs)}ms")
        assertTrue("Avatar list render should stay under 4000ms", personListMs + heirsMs < 4000.0)
    }
}

@Composable
private fun TestLifeScreenHost(uiState: LifeUiState) {
    LifeScreen(
        uiState = uiState,
        onAgeUp = {},
        onChoiceSelected = {},
        onFamilyMemberSelected = {},
        onFamilyMemberDismissed = {},
        onPetSelected = {},
        onPetDismissed = {},
        onPetCare = { _, _ -> },
        onFamilyInteraction = { _, _, _ -> },
        onFamilyInteractionMessageDismissed = {},
        onFindDate = {},
        onSeekFriendship = {},
        onDismissDatingProspects = {},
        onStartDating = {},
        onPropose = {},
        onBreakUp = {},
        onHaveChild = {},
        onRelationshipMessageDismissed = {},
        onApplyForJob = {},
        onQuitJob = {},
        onRetire = {},
        retirementPensionEstimate = 0,
        onDropOut = {},
        onStartBusiness = { _, _, _ -> },
        onLaunchCampaign = { _, _ -> },
        onPassTaxPolicy = {},
        onSellBusiness = {},
        businessInvestmentTiers = emptyList(),
        onSetWorkEffort = {},
        onSetStudyEffort = {},
        onSyncExamSchedule = {},
        onJoinSchoolClub = {},
        onPerformClubActivity = {},
        onClaimClubMajorEvent = {},
        onHostClubFundraiser = {},
        onChallengeRivalSchool = {},
        onLeaveSchoolClub = {},
        onPerformSchoolActivity = { _, _ -> },
        onSchoolPersonInteraction = { _, _ -> },
        onResolveExpulsionHearing = {},
        onServeDetention = {},
        onApologizeToPrincipal = {},
        onExamPrepChoice = {},
        onStartCareerTrack = {},
        onPracticeCareerTrack = {},
        onCareerMessageDismissed = {},
        onPurchaseAsset = {},
        onSellAsset = {},
        onRepairAsset = {},
        onRenovateAsset = {},
        onRentOutProperty = {},
        onEvictTenant = {},
        onSaveWill = {},
        willBeneficiaries = emptyList(),
        onInvestFunds = {},
        onWithdrawFunds = {},
        onDepositSavings = {},
        onWithdrawSavings = {},
        onSetLivingStandard = {},
        onSetPortfolioStrategy = {},
        onAssetsMessageDismissed = {},
        onAttemptCrime = {},
        onGoToTrial = {},
        lawyerPublicAffordable = true,
        lawyerAverageFee = 1000,
        lawyerAverageAffordable = true,
        lawyerExpensiveFee = 5000,
        lawyerExpensiveAffordable = false,
        onVisitDoctor = { _, _ -> },
        onSetLifestyleOption = { _, _ -> },
        onExecuteSideHustle = {},
        onAdoptPet = {},
        onCreateSocialAccount = {},
        onPostSocialContent = {},
        onMonetizeSocialAccount = {},
        onPracticeSkill = {},
        onTakeMasterclass = {},
        onShowcaseSkill = {},
        onAdoptBucketGoal = {},
        onRenewVisa = {},
        onApplyForCitizenship = {},
        onTakeDrivingTest = {},
        onVolunteer = {},
        onDonateToCharity = {},
        donationTiers = listOf(100, 500),
        onPerformLeisure = {},
        onActionMessageDismissed = {},
        onLifePulseMessageDismissed = {},
        onYearRecapDismissed = {},
        onViewCharacterStats = {},
        onOpenSettings = {},
        onAchievementDialogDismissed = {},
        onCelebrationDismissed = {},
        onStatDeltaFinished = {},
        onFeedbackHandled = {},
        onDismissFamilyDatingTip = {},
        onDismissFamilyDetailTip = {},
        onThrowParty = {}
    )
}
