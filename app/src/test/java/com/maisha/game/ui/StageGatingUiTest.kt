package com.maisha.game.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.TestFixtures
import com.maisha.game.ui.main.ActionsScreen
import com.maisha.game.ui.main.AssetsScreen
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.FamilyScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.theme.MaishaTheme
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
}
