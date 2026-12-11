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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifiers
import com.maisha.game.data.model.WorldScope
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.WorldCatalog
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.charactercreation.FamilyCircumstance
import com.maisha.game.ui.components.WorldHeadlineDetailSheet
import com.maisha.game.ui.components.WorldUiHelper
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class WorldEngineUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private var hostInitialized = false
    private var activeDarkTheme by mutableStateOf(false)
    private var activeComposable by mutableStateOf<(@Composable () -> Unit)?>(null)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun renderTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
        activeDarkTheme = darkTheme
        activeComposable = content
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        if (!hostInitialized) {
            hostInitialized = true
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                    LocalFeedbackManager provides feedback
                ) {
                    MaishaTheme(darkTheme = activeDarkTheme) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            activeComposable?.invoke()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(720)
            val height = decor.height.coerceAtLeast(1560)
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
        val dir = File("build/screenshots/world_engine").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    @Test
    fun allWorldCatalogStringKeysResolveNonBlank_andNoRealPoliticiansOrTragedies() {
        val bannedPatterns = listOf(
            "trump", "biden", "obama", "ruto", "kenyatta", "odinga", "modi",
            "macron", "putin", "xi jinping", "starmer", "sunak", "lula", "bolsonaro",
            "democrat", "republican", "tory", "labour party", "covid", "coronavirus",
            "9/11", "tsunami disaster", "plane crash"
        )
        for (event in WorldCatalog.ALL_EVENTS) {
            val titleRes = WorldUiHelper.headlineTitleRes(event.headlineKey)
            val detailRes = WorldUiHelper.headlineDetailRes(event.detailKey)
            assertNotNull("Missing headlineTitleRes for ${event.headlineKey}", titleRes)
            assertNotNull("Missing headlineDetailRes for ${event.detailKey}", detailRes)
            val titleText = context.getString(titleRes!!).lowercase()
            val detailText = context.getString(detailRes!!).lowercase()
            assertTrue(titleText.isNotBlank())
            assertTrue(detailText.isNotBlank())
            for (banned in bannedPatterns) {
                val wordRegex = Regex("\\b${Regex.escape(banned)}\\b")
                assertFalse("Banned term '$banned' in ${event.headlineKey}", wordRegex.containsMatchIn(titleText))
                assertFalse("Banned term '$banned' in ${event.detailKey}", wordRegex.containsMatchIn(detailText))
            }
            if (event.eraTitleKey != null) {
                val eraRes = WorldUiHelper.eraTitleRes(event.eraTitleKey)
                assertNotNull("Missing eraTitleRes for ${event.eraTitleKey}", eraRes)
                assertTrue(context.getString(eraRes!!).isNotBlank())
            }
        }
    }

    @Test
    fun captureCreationEraPresets_lifeHubEraAndHeadlines_andDetailSheet() {
        var preset by mutableStateOf(WorldEraPreset.BORN_1990)

        // 1. Creation screen with Era presets (Light + Dark, 360dp, fontScale 1.3)
        renderTheme(darkTheme = false) {
            CharacterCreationScreen(
                uiState = CharacterCreationUiState(
                    name = "Wanjiku Mwangi",
                    selectedGender = Gender.FEMALE,
                    selectedCountryCode = "KE",
                    selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                    selectedArchetype = StartingStatArchetype.BALANCED,
                    selectedEraPreset = preset,
                    birthYear = preset.resolveBirthYear(2026)
                ),
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {},
                onEraPresetSelected = { preset = it }
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.label_world_era_preset))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.era_preset_born_1990))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.era_preset_today))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.era_preset_near_future))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("01_creation_era_presets_light_360dp_130.png")

        composeRule.onNodeWithText(context.getString(R.string.era_preset_near_future)).performClick()
        renderTheme(darkTheme = true) {
            CharacterCreationScreen(
                uiState = CharacterCreationUiState(
                    name = "Wanjiku Mwangi",
                    selectedGender = Gender.FEMALE,
                    selectedCountryCode = "KE",
                    selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                    selectedArchetype = StartingStatArchetype.BALANCED,
                    selectedEraPreset = preset,
                    birthYear = preset.resolveBirthYear(2026)
                ),
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {},
                onEraPresetSelected = { preset = it }
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.era_preset_desc_future))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("02_creation_era_future_dark_360dp_130.png")

        // 2. LifeScreen with Era title in Hero chapter & WorldHeadlinesStrip (Light + Dark)
        val headlines = listOf(
            WorldHeadline(
                id = "ce_mobile_money_boom",
                year = 2012,
                countryCode = "KE",
                scope = WorldScope.COUNTRY,
                category = WorldCategory.TECH_ERA,
                headlineKey = "world_h_ce_mobile_money_boom",
                detailKey = "world_d_ce_mobile_money_boom",
                eraTitleKey = "world_era_mobile_money_boom",
                enrichmentLine = "Solar orbital relay tests clear regional telemetry checks — Daily Wire",
                inflationIndex = 1.03f,
                propertyPriceMultiplier = 1.05f,
                vehiclePriceMultiplier = 1.0f,
                healthRiskMultiplier = 1.0f,
                moodDelta = 2,
                sectorJobBias = mapOf(
                    WorldJobSector.FINANCE to 0.16f,
                    WorldJobSector.TECH to 0.12f
                )
            ),
            WorldHeadline(
                id = "global_smartphones",
                year = 2012,
                countryCode = null,
                scope = WorldScope.GLOBAL,
                category = WorldCategory.TECH_ERA,
                headlineKey = "world_h_global_smartphones",
                detailKey = "world_d_global_smartphones",
                eraTitleKey = "world_era_smartphone_rush",
                inflationIndex = 1.01f,
                propertyPriceMultiplier = 1.0f,
                vehiclePriceMultiplier = 0.96f,
                healthRiskMultiplier = 1.0f,
                moodDelta = 1,
                sectorJobBias = mapOf(
                    WorldJobSector.TECH to 0.12f,
                    WorldJobSector.MEDIA_CREATOR to 0.10f
                )
            )
        )
        val lifeChar = TestFixtures.character(
            name = "Achieng Ochieng",
            age = 22,
            birthYear = 1990,
            countryCode = "KE",
            stats = Stats(health = 84, happiness = 78, smarts = 82, looks = 74, money = 240_000),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", title = "Junior Developer", baseSalary = 1_200_000)
            )
        ).copy(
            worldState = WorldState(
                enabled = true,
                eraPreset = WorldEraPreset.BORN_1990,
                activeEraTitleKey = "world_era_mobile_money_boom",
                activeEventIds = listOf("ce_mobile_money_boom", "global_smartphones"),
                modifiers = WorldModifiers(
                    inflationIndex = 1.04f,
                    sectorJobBias = mapOf(WorldJobSector.TECH to 0.24f, WorldJobSector.FINANCE to 0.16f),
                    propertyPriceMultiplier = 1.05f,
                    moodDelta = 3
                ),
                recentHeadlines = headlines
            )
        )

        renderSampleLife(lifeChar, darkTheme = false)
        composeRule.onNodeWithText(
            context.getString(R.string.world_era_mobile_money_boom),
            substring = true
        ).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.world_headlines_section_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.world_h_ce_mobile_money_boom))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("03_life_era_and_headlines_light_360dp_130.png")

        renderSampleLife(lifeChar, darkTheme = true)
        composeRule.onNodeWithText(context.getString(R.string.world_h_ce_mobile_money_boom))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("04_life_era_and_headlines_dark_360dp_130.png")

        // Verify tapping the headline inside LifeScreen opens WorldHeadlineDetailSheet end-to-end
        composeRule.onNodeWithText(context.getString(R.string.world_h_ce_mobile_money_boom)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.world_headline_impact_title))
            .performScrollTo()
            .assertIsDisplayed()

        // 3. Tappable WorldHeadlineDetailSheet in Light & Dark
        renderTheme(darkTheme = false) {
            WorldHeadlineDetailSheet(
                headline = headlines.first(),
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.world_h_ce_mobile_money_boom))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.world_headline_impact_title))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("05_headline_detail_sheet_light_360dp_130.png")

        renderTheme(darkTheme = true) {
            WorldHeadlineDetailSheet(
                headline = headlines.first(),
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.world_h_ce_mobile_money_boom))
            .assertIsDisplayed()
        captureAllWindowsToPng("06_headline_detail_sheet_dark_360dp_130.png")
    }

    private fun renderSampleLife(
        character: com.maisha.game.data.model.Character,
        darkTheme: Boolean
    ) {
        val state = LifeUiState(
            character = character,
            netWorth = character.stats.money,
            isLoading = false,
            tipsLoaded = true,
            seenTipIds = setOf(
                OnboardingTips.TOUR_AGE_UP,
                OnboardingTips.TOUR_STAT_ORBS,
                OnboardingTips.TOUR_ACTIONS_TAB,
                OnboardingTips.TOUR_FIRST_EVENT,
                OnboardingTips.YEAR_QUESTS
            )
        )
        renderTheme(darkTheme = darkTheme) {
            LifeScreen(
                uiState = state,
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
                onMakeExclusive = {},
                onPropose = {},
                onBreakUp = {},
                onHaveChild = {},
                onRelationshipMessageDismissed = {},
                onApplyForJob = {},
                onStartJobInterview = {},
                onAnswerJobInterview = {},
                onDismissJobInterview = {},
                onQuitJob = {},
                onRetire = {},
                retirementPensionEstimate = 0,
                onDropOut = {},
                onStartBusiness = { _, _, _ -> },
                onSellBusiness = {},
                businessInvestmentTiers = emptyList(),
                onLaunchCampaign = { _, _ -> },
                onPassTaxPolicy = {},
                onCareerMessageDismissed = {},
                onSetWorkEffort = {},
                onOfficeAction = {},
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
                onWorkplaceAction = { _, _ -> },
                onResolveExpulsionHearing = {},
                onServeDetention = {},
                onApologizeToPrincipal = {},
                onExamPrepChoice = {},
                onEnrollInUniversity = { _, _ -> },
                onCampusJob = {},
                onUniversityInternship = {},
                onRepayStudentLoan = {},
                onStartCareerTrack = {},
                onPracticeCareerTrack = {},
                onLeaveCareerTrack = {},
                onPurchaseAsset = {},
                onPurchaseWithMortgage = { _, _, _ -> },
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
                lawyerAverageFee = 0,
                lawyerAverageAffordable = false,
                lawyerExpensiveFee = 0,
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
                donationTiers = emptyList(),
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
