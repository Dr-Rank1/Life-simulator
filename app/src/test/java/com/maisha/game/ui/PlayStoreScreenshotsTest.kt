package com.maisha.game.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.AssetsScreen
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.EventDialog
import com.maisha.game.ui.main.FamilyScreen
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.main.SimuSheet
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Generates exact 1080x1920 Google Play Store phone screenshots (`360dp x 640dp` @ `xxhdpi`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-xxhdpi")
class PlayStoreScreenshotsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureStoreScreenshot(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(1080)
            val height = decor.height.coerceAtLeast(1920)
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val windows: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WindowInspector.getGlobalWindowViews().ifEmpty { listOf(decor) }
            } else {
                listOf(decor)
            }
            val location = IntArray(2)
            for (winView in windows) {
                if (winView.visibility == View.VISIBLE && winView.width > 0 && winView.height > 0) {
                    winView.getLocationOnScreen(location)
                    val saveCount = canvas.save()
                    canvas.translate(location[0].toFloat(), location[1].toFloat())
                    winView.draw(canvas)
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        assertEquals("Expected exact 1080px width", 1080, bitmap.width)
        assertEquals("Expected exact 1920px height", 1920, bitmap.height)

        val dir = File("build/screenshots/store").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Store screenshot $name should be non-empty", file.length() > 10_000L)
    }

    private fun richAdultUiState(): LifeUiState {
        val job = Job(
            id = "software_eng",
            title = "Senior Engineer",
            minEducation = SchoolStage.UNIVERSITY,
            baseSalary = 1_200_000,
            level = 3,
            performanceScore = 82
        )
        val character = TestFixtures.character(
            name = "Amani Kamau",
            age = 29,
            birthYear = 1996,
            countryCode = "KE",
            stats = Stats(health = 86, happiness = 82, smarts = 89, looks = 78, money = 385_000),
            career = CareerState(currentJob = job, yearsAtCurrentJob = 4, companyName = "Horizon Labs"),
            finance = PersonalFinanceState(countryInstrumentBalance = 180_000, creditScore = 760),
            socialMedia = SocialMediaState(hasAccount = true, followers = 14_500, reputation = 84),
            family = listOf(
                Person(id = "mom", name = "Wanjiku Kamau", age = 56, relation = RelationType.MOTHER, relationshipLevel = 88, countryCode = "KE"),
                Person(id = "spouse", name = "Zuri Mwangi", age = 28, relation = RelationType.SPOUSE, relationshipLevel = 92, isMarried = true, countryCode = "KE"),
                Person(id = "child", name = "Baraka Kamau", age = 2, relation = RelationType.CHILD, relationshipLevel = 96, countryCode = "KE")
            )
        ).copy(
            worldState = WorldState(
                activeEraTitleKey = "world_era_smartphone_rush",
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "store_h1",
                        year = 2025,
                        category = WorldCategory.TECH_ERA,
                        headlineKey = "world_h_global_smartphones",
                        detailKey = "world_d_global_smartphones"
                    )
                )
            ),
            eventLog = listOf(
                "Age 29: Promoted to Senior Engineer at Horizon Labs!",
                "Age 28: Baraka Kamau took their first steps.",
                "Age 27: Celebrated your wedding in Nairobi."
            )
        )
        return LifeUiState(
            character = character,
            isLoading = false,
            netWorth = 565_000,
            tipsLoaded = true,
            projectedCashFlow = AnnualCashFlow(salaryIncome = 1_200_000, livingCost = 340_000, netCashFlow = 860_000),
            seenTipIds = setOf("assets_markets_tip", "family_dating_tip", "family_detail_tip", "leisure_tip", "year_quests_tip")
        )
    }

    @Composable
    private fun StoreScreenWrapper(darkTheme: Boolean = false, content: @Composable () -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = remember { FeedbackManager.forTest(context, flowOf(false), flowOf(false)) }
        CompositionLocalProvider(LocalFeedbackManager provides feedback) {
            MaishaTheme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }

    @Test
    fun store01_lifeHub_1080x1920() {
        val uiState = richAdultUiState()
        composeRule.setContent {
            StoreScreenWrapper {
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
                    lawyerExpensiveAffordable = true,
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
        }
        captureStoreScreenshot("store_01_life_hub_1080x1920.png")
    }

    @Test
    fun store02_simuPhone_1080x1920() {
        val uiState = richAdultUiState()
        composeRule.setContent {
            StoreScreenWrapper {
                SimuSheet(uiState = uiState, onDismiss = {})
            }
        }
        captureStoreScreenshot("store_02_simu_phone_1080x1920.png")
    }

    @Test
    fun store03_storyScene_1080x1920() {
        val uiState = richAdultUiState()
        val character = uiState.character!!
        val storyEvent = LifeEvent(
            id = "store_showcase_event",
            minAge = 18,
            maxAge = 60,
            text = "Your engineering lead invites you to pitch an East Africa fintech prototype at a Nairobi innovation summit.",
            tags = listOf("career", "choice"),
            choices = listOf(
                EventChoice(
                    label = "Present live demo on stage",
                    statEffects = mapOf("smarts" to 4, "money" to 50000),
                    resultText = "The crowd loved the prototype."
                ),
                EventChoice(
                    label = "Co-present with your teammate",
                    statEffects = mapOf("happiness" to 5, "smarts" to 2),
                    resultText = "Shared credit built lasting trust."
                )
            )
        )
        composeRule.setContent {
            StoreScreenWrapper {
                EventDialog(event = storyEvent, character = character, onChoiceSelected = {})
            }
        }
        captureStoreScreenshot("store_03_story_scene_1080x1920.png")
    }

    @Test
    fun store04_careerHub_1080x1920() {
        val uiState = richAdultUiState()
        val character = uiState.character!!
        composeRule.setContent {
            StoreScreenWrapper {
                CareerScreen(
                    character = character,
                    eligibleJobs = emptyList(),
                    uiState = uiState,
                    snackbarHostState = SnackbarHostState(),
                    onApplyForJob = {},
                    onQuitJob = {},
                    onRetire = {},
                    retirementPensionEstimate = 120_000,
                    onDropOut = {},
                    onStartBusiness = { _, _, _ -> },
                    onSellBusiness = {},
                    investmentTiers = emptyList(),
                    onLaunchCampaign = { _, _ -> },
                    onPassTaxPolicy = {},
                    onSetWorkEffort = {},
                    onSetStudyEffort = {},
                    onJoinSchoolClub = {},
                    onStartCareerTrack = {},
                    onPracticeCareerTrack = {},
                    onCareerMessageDismissed = {}
                )
            }
        }
        captureStoreScreenshot("store_04_career_hub_1080x1920.png")
    }

    @Test
    fun store05_assetsHub_1080x1920() {
        val uiState = richAdultUiState()
        val character = uiState.character!!
        composeRule.setContent {
            StoreScreenWrapper {
                AssetsScreen(
                    character = character,
                    netWorth = uiState.netWorth,
                    uiState = uiState,
                    snackbarHostState = SnackbarHostState(),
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
                    onAssetsMessageDismissed = {}
                )
            }
        }
        captureStoreScreenshot("store_05_assets_hub_1080x1920.png")
    }

    @Test
    fun store06_familyLegacy_1080x1920() {
        val uiState = richAdultUiState()
        val character = uiState.character!!
        composeRule.setContent {
            StoreScreenWrapper {
                FamilyScreen(
                    character = character,
                    uiState = uiState,
                    snackbarHostState = SnackbarHostState(),
                    onMemberClick = {},
                    onMemberDismiss = {},
                    onPetClick = {},
                    onPetDismiss = {},
                    onPetCare = { _, _ -> },
                    onInteraction = { _, _, _ -> },
                    onMessageDismissed = {},
                    onFindDate = {},
                    onSeekFriendship = {},
                    onDismissDatingProspects = {},
                    onStartDating = {},
                    onPropose = {},
                    onBreakUp = {},
                    onHaveChild = {},
                    onRelationshipMessageDismissed = {},
                    onDismissFamilyDatingTip = {},
                    onDismissFamilyDetailTip = {},
                    onThrowParty = {}
                )
            }
        }
        captureStoreScreenshot("store_06_family_legacy_1080x1920.png")
    }
}
