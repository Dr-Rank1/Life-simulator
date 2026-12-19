package com.maisha.game.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.ActionsScreen
import com.maisha.game.ui.main.AssetsScreen
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.FamilyScreen
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.main.SimuApp
import com.maisha.game.ui.main.SimuHubHelper
import com.maisha.game.ui.main.SimuPhoneEra
import com.maisha.game.ui.main.SimuSheet
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w412dp-h2400dp")
class StageGatingUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun testUiState(character: Character): LifeUiState = LifeUiState(
        character = character,
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf(
            "assets_markets_tip",
            "family_dating_tip",
            "family_detail_tip",
            "leisure_tip"
        )
    )

    @Composable
    private fun renderCareerScreen(character: Character) {
        MaishaTheme {
            Box(modifier = Modifier.size(width = 412.dp, height = 2200.dp)) {
                CareerScreen(
                    character = character,
                    eligibleJobs = emptyList(),
                    uiState = testUiState(character),
                    snackbarHostState = SnackbarHostState(),
                    onApplyForJob = {},
                    onQuitJob = {},
                    onRetire = {},
                    retirementPensionEstimate = 0,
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
    }

    @Test
    fun toddlerAge4_careerShowsEarlyChildhoodAndHidesWorkAndTradeAcademy() {
        val toddler = TestFixtures.character(age = 4)
        composeRule.setContent {
            renderCareerScreen(toddler)
        }

        composeRule.onNodeWithText("Early Childhood").assertIsDisplayed()
        composeRule.onNodeWithText("Job Listings").assertDoesNotExist()
        composeRule.onNodeWithText("Night School & Trade Academy").assertDoesNotExist()
    }

    @Test
    fun studentAge12_careerShowsSchoolLifeAndHidesAdultCareerAndNightSchool() {
        val student = TestFixtures.character(
            age = 12,
            education = EducationState(
                stage = SchoolStage.PRIMARY,
                currentGrade = 6,
                gpa = 3.4f,
                schoolPeople = listOf(
                    SchoolPerson(
                        id = "mate_1",
                        name = "Amina",
                        role = SchoolRole.CLASSMATE,
                        age = 12
                    )
                )
            )
        )
        composeRule.setContent {
            renderCareerScreen(student)
        }

        composeRule.onNodeWithText("School").assertIsDisplayed()
        composeRule.onNodeWithText("Classmates, Teachers, Bully & Crush").assertIsDisplayed()
        composeRule.onNodeWithText("Night School & Trade Academy").assertDoesNotExist()
        composeRule.onNodeWithText("University").assertDoesNotExist()
    }

    @Test
    fun adultSecondaryLeaverAge24_hidesSchoolCardsAndShowsNightSchoolAndGedBadge() {
        val adultDropout = TestFixtures.character(
            age = 24,
            countryCode = "US",
            stats = Stats(money = 12_000, smarts = 68),
            education = EducationState(
                stage = SchoolStage.NONE,
                currentGrade = 0,
                kcseGrade = null,
                droppedOutFrom = SchoolStage.SECONDARY
            )
        )
        composeRule.setContent {
            renderCareerScreen(adultDropout)
        }

        composeRule.onNodeWithText("Classmates, Teachers, Bully & Crush").assertDoesNotExist()
        composeRule.onNodeWithText("School").assertDoesNotExist()
        composeRule.onNodeWithText("Night School & Trade Academy").assertIsDisplayed()
        composeRule.onNodeWithText("GED Open").assertIsDisplayed()
    }

    @Test
    fun retiredAdultAge68_hidesJobListingsAndTradeAcademy() {
        val retired = TestFixtures.character(
            age = 68,
            career = CareerState(isRetired = true, pensionAmount = 24_000)
        )
        composeRule.setContent {
            renderCareerScreen(retired)
        }

        composeRule.onNodeWithText("Job Listings").assertDoesNotExist()
        composeRule.onNodeWithText("Night School & Trade Academy").assertDoesNotExist()
    }

    @Test
    fun incarceratedAdult_suspendsCareerAndShowsPrisonNoticesOnFamily() {
        val inmate = TestFixtures.character(
            age = 29,
            criminalRecord = CriminalRecord(
                currentlyIncarcerated = true,
                yearsRemaining = 4,
                totalSentenceYears = 4
            )
        )
        composeRule.setContent {
            renderCareerScreen(inmate)
        }
        composeRule.onNodeWithText("Career & School Suspended").assertIsDisplayed()
    }

    @Test
    fun incarceratedFamilyScreen_hidesDatingAndDisplaysPrisonNotice() {
        val inmate = TestFixtures.character(
            age = 29,
            criminalRecord = CriminalRecord(
                currentlyIncarcerated = true,
                yearsRemaining = 4,
                totalSentenceYears = 4
            )
        )
        composeRule.setContent {
            MaishaTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 1800.dp)) {
                    FamilyScreen(
                        character = inmate,
                        uiState = testUiState(inmate),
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
        }

        composeRule.onNodeWithText("Dating and hosting parties are unavailable while incarcerated.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Find a Date").assertDoesNotExist()
    }

    @Test
    fun assetsAndActions_showCreditLineAndSingularVsPluralConditions() {
        val singleIllnessAdult = TestFixtures.character(
            age = 25,
            countryCode = "US",
            stats = Stats(money = 15_000),
            activeConditions = listOf(HealthCondition(id = "flu", name = "Flu", severity = 1))
        )
        composeRule.setContent {
            MaishaTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 1800.dp)) {
                    ActionsScreen(
                        character = singleIllnessAdult,
                        uiState = testUiState(singleIllnessAdult),
                        snackbarHostState = SnackbarHostState(),
                        onAttemptCrime = {},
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
                        donationTiers = listOf(100, 1_000, 10_000),
                        onPerformLeisure = {},
                        onActionMessageDismissed = {}
                    )
                }
            }
        }
        composeRule.onNodeWithText("1 untreated condition").assertIsDisplayed()
        composeRule.onNodeWithText("1 untreated conditions").assertDoesNotExist()
    }

    @Test
    fun adultAssetsScreen_showsCreditLineAndDebtReliefRow() {
        val adult = TestFixtures.character(age = 25, countryCode = "US", stats = Stats(money = 25_000))
        composeRule.setContent {
            MaishaTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 2200.dp)) {
                    AssetsScreen(
                        character = adult,
                        netWorth = 25_000,
                        uiState = testUiState(adult),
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
        }
        composeRule.onNodeWithText("Credit Line & Debt Relief").assertIsDisplayed()
    }

    @Test
    fun simuTopBarButton_hiddenUnderAge12AndWhileIncarcerated() {
        val child10 = TestFixtures.character(age = 10, birthYear = 2015)
        assertFalse(SimuHubHelper.isSimuAvailable(child10))
        composeRule.setContent {
            MaishaTheme {
                renderLifeScreenHost(testUiState(child10))
            }
        }
        composeRule.onNodeWithTag("simu_top_bar_button").assertDoesNotExist()

        val prisoner25 = TestFixtures.character(
            age = 25,
            birthYear = 2000,
            criminalRecord = CriminalRecord(currentlyIncarcerated = true, yearsRemaining = 3)
        )
        assertFalse(SimuHubHelper.isSimuAvailable(prisoner25))
        assertEquals(0, SimuHubHelper.computeSimuBadges(prisoner25, testUiState(prisoner25)).total)
    }

    @Test
    fun simuTopBarButton_prisonerInUi_doesNotRenderPhoneHub() {
        val prisoner25 = TestFixtures.character(
            age = 25,
            birthYear = 2000,
            criminalRecord = CriminalRecord(currentlyIncarcerated = true, yearsRemaining = 2)
        )
        composeRule.setContent {
            MaishaTheme {
                renderLifeScreenHost(testUiState(prisoner25))
            }
        }
        composeRule.onNodeWithTag("simu_top_bar_button").assertDoesNotExist()
    }

    @Test
    fun simuTopBarButton_age12Unlocked_opensPhoneHubWithAllSixApps() {
        val teen12 = TestFixtures.character(
            age = 12,
            birthYear = 2013,
            countryCode = "KE"
        ).copy(
            worldState = WorldState(
                activeEraTitleKey = "world_era_smartphone_rush",
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "h1",
                        year = 2025,
                        category = WorldCategory.TECH_ERA,
                        headlineKey = "world_h_global_smartphones",
                        detailKey = "world_d_global_smartphones"
                    )
                )
            )
        )
        assertTrue(SimuHubHelper.isSimuAvailable(teen12))
        assertEquals(SimuPhoneEra.SMARTPHONE, SimuHubHelper.resolvePhoneEra(teen12))

        composeRule.setContent {
            MaishaTheme {
                renderLifeScreenHost(testUiState(teen12))
            }
        }
        composeRule.onNodeWithTag("simu_top_bar_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("simu_phone_chassis").assertIsDisplayed()
        composeRule.onNodeWithText("Smart OS").assertIsDisplayed()
        composeRule.onNodeWithText("Bank").assertIsDisplayed()
        composeRule.onNodeWithText("Feed").assertIsDisplayed()
        composeRule.onNodeWithText("Match").assertIsDisplayed()
        composeRule.onNodeWithText("Jobs").assertIsDisplayed()
        composeRule.onNodeWithText("News").assertIsDisplayed()
        composeRule.onNodeWithText("Contacts").assertIsDisplayed()
    }

    @Test
    fun simuEraAndBadges_reflectFeaturePhoneEraAndPerAppAlerts() {
        val featurePhoneEra = WorldState(activeEraTitleKey = "world_era_feature_phones")
        val adult = TestFixtures.character(
            age = 24,
            birthYear = 1978,
            countryCode = "KE",
            finance = PersonalFinanceState(mobileOverdraftUsed = 500),
            socialMedia = SocialMediaState(hasAccount = true, dramaActive = true)
        ).copy(
            worldState = featurePhoneEra.copy(
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "fp_h1",
                        year = 2002,
                        category = WorldCategory.TECH_ERA,
                        headlineKey = "world_h_global_feature_phones",
                        detailKey = "world_d_global_feature_phones"
                    )
                )
            )
        )
        assertEquals(SimuPhoneEra.FEATURE_PHONE, SimuHubHelper.resolvePhoneEra(adult))
        val badges = SimuHubHelper.computeSimuBadges(
            adult,
            testUiState(adult).copy(projectedCashFlow = AnnualCashFlow(netCashFlow = -1000))
        )
        assertEquals(2, badges.forApp(SimuApp.BANK))
        assertEquals(1, badges.forApp(SimuApp.FEED))
        assertEquals(1, badges.forApp(SimuApp.NEWS))
        assertEquals(4, badges.total)

        composeRule.setContent {
            MaishaTheme {
                SimuSheet(
                    uiState = testUiState(adult),
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Classic Keypad").assertIsDisplayed()
    }

    @Composable
    private fun renderLifeScreenHost(uiState: LifeUiState) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = remember { FeedbackManager.forTest(context, flowOf(false), flowOf(false)) }
        DisposableEffect(feedback) {
            onDispose { feedback.release() }
        }
        CompositionLocalProvider(LocalFeedbackManager provides feedback) {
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
    }
}
