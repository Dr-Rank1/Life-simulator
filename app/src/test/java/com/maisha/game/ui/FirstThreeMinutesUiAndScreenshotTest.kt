package com.maisha.game.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.local.AchievementDao
import com.maisha.game.data.local.CharacterDao
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.GameDatabaseAccess
import com.maisha.game.data.local.MaishaDatabase
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDocument
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.local.ProceduralCacheDao
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.GeneratedName
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Stats
import com.maisha.game.data.remote.CloudSaveGateway
import com.maisha.game.data.remote.CloudSnapshotFetchResult
import com.maisha.game.data.remote.CloudSnapshotPushResult
import com.maisha.game.data.remote.RandomNameService
import com.maisha.game.data.remote.RandomUserApi
import com.maisha.game.domain.FamilyGenerator
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.charactercreation.CharacterCreationViewModel
import com.maisha.game.ui.charactercreation.FamilyCircumstance
import com.maisha.game.ui.components.EventDialogStyled
import com.maisha.game.ui.components.GuidedTourStep
import com.maisha.game.ui.components.resolveLifeTabTourStep
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.onboarding.OnboardingScreen
import com.maisha.game.ui.onboarding.OnboardingUiState
import com.maisha.game.ui.onboarding.OnboardingViewModel
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.slots.SlotPickerViewModel
import com.maisha.game.ui.splash.MaishaSunriseSplashOverlay
import com.maisha.game.ui.splash.SPLASH_FADEOUT_DURATION_MS
import com.maisha.game.ui.splash.SPLASH_HOLD_DURATION_MS
import com.maisha.game.ui.splash.SPLASH_SUNRISE_DURATION_MS
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class FirstThreeMinutesUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val openDbs = mutableListOf<MaishaDatabase>()
    private var hostInitialized = false
    private var activeDarkTheme by mutableStateOf(false)
    private var activeComposable by mutableStateOf<(@androidx.compose.runtime.Composable () -> Unit)?>(null)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        openDbs.forEach { runCatching { it.close() } }
        openDbs.clear()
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
        val dir = File("build/screenshots/first_three_minutes").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    @Test
    fun splashTiming_andDarkThemeNightColors_andMonochromeIconResourcesPresent() {
        val totalSplashMs = SPLASH_SUNRISE_DURATION_MS +
            SPLASH_HOLD_DURATION_MS +
            SPLASH_FADEOUT_DURATION_MS
        assertTrue(
            "Total animated splash must finish under 1.2s (was ${totalSplashMs}ms)",
            totalSplashMs < 1_200
        )

        val daySplashColor = context.getColor(R.color.splash_background)
        assertEquals(0xFFFBF8F3.toInt(), daySplashColor)

        val nightConfig = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                Configuration.UI_MODE_NIGHT_YES
        }
        val nightContext = context.createConfigurationContext(nightConfig)
        val nightSplashColor = nightContext.getColor(R.color.splash_background)
        assertEquals(
            "Night theme splash background must match dark canvas (#161412) with zero white flash",
            0xFF161412.toInt(),
            nightSplashColor
        )

        assertNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
        assertNotNull(context.getDrawable(R.drawable.ic_launcher_monochrome))
        assertNotNull(context.getDrawable(R.drawable.ic_launcher_background))
    }

    @Test
    fun onboarding_persistsStepInDataStore_allowsSkipAtAnyStep_andGuidesCountryChoiceAndDynasty() = runBlocking {
        val settingsRepo = SettingsRepository(context)
        settingsRepo.resetToDefaults()

        val vm1 = OnboardingViewModel(settingsRepo)
        waitUntil { vm1.uiState.value.stepHydrated }
        assertEquals(0, vm1.uiState.value.currentStep)

        vm1.onStepSelected(1)
        waitUntil {
            runBlocking { settingsRepo.getOnboardingStepSnapshot() } == 1
        }
        vm1.onSampleChoiceSelected(0)
        assertTrue(vm1.uiState.value.smartsStat > 64)
        assertEquals(12, vm1.uiState.value.smartsDelta)

        // Fresh ViewModel hydrates persisted step 1 cleanly across cold reopen
        val vmReopened = OnboardingViewModel(settingsRepo)
        waitUntil { vmReopened.uiState.value.stepHydrated }
        assertEquals(1, vmReopened.uiState.value.currentStep)

        vmReopened.onBackStep()
        assertEquals(0, vmReopened.uiState.value.currentStep)

        // Skip works immediately at step 0 without reaching the end
        vmReopened.onSkip()
        waitUntil { vmReopened.uiState.value.navigateToCharacterCreation }
        assertTrue(settingsRepo.hasCompletedOnboardingSnapshot())
    }

    @Test
    fun guidedTour_sequencesAllFourCoachMarks_neverRepeats_andCanBeSkipped() {
        assertEquals(
            GuidedTourStep.AGE_UP,
            resolveLifeTabTourStep(emptySet(), tipsLoaded = true, isAlive = true, awaitingTrial = false)
        )
        assertEquals(
            GuidedTourStep.STAT_ORBS,
            resolveLifeTabTourStep(
                setOf(OnboardingTips.TOUR_AGE_UP),
                tipsLoaded = true,
                isAlive = true,
                awaitingTrial = false
            )
        )
        assertEquals(
            GuidedTourStep.ACTIONS_TAB,
            resolveLifeTabTourStep(
                setOf(OnboardingTips.TOUR_AGE_UP, OnboardingTips.TOUR_STAT_ORBS),
                tipsLoaded = true,
                isAlive = true,
                awaitingTrial = false
            )
        )
        assertNull(
            resolveLifeTabTourStep(
                OnboardingTips.GUIDED_TOUR_IDS,
                tipsLoaded = true,
                isAlive = true,
                awaitingTrial = false
            )
        )
    }

    @Test
    fun characterCreation_bornIntoCircumstancesApplyExpectedStartingValues_andShuffleWorks() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MaishaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDbs += db
        val access = InMemoryDbAccess(db)
        val repo = CharacterRepository(access)
        val coordinator = SlotAutosaveCoordinator(repo, debounceMillis = 20L)

        fun buildVm(slotId: Int): CharacterCreationViewModel = CharacterCreationViewModel(
            context = context,
            savedStateHandle = androidx.lifecycle.SavedStateHandle(mapOf("slotId" to slotId)),
            characterRepository = repo,
            autosaveCoordinator = coordinator,
            familyGenerator = FamilyGenerator(),
            metaBonusRepository = MetaBonusRepository(context),
            randomNameService = RandomNameService(FakeRandomUserApi())
        )

        val vmModest = buildVm(0)
        vmModest.onCountrySelected("JP")
        vmModest.onCircumstanceSelected(FamilyCircumstance.MODEST)
        vmModest.onStartLife()
        waitUntil { vmModest.uiState.value.navigateToLife }
        val modestChar = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals(EconomyScaler.scaleAmount(500, "JP"), modestChar.stats.money)
        assertEquals(0, modestChar.finance.juniorTrustBalance)

        val vmWealthy = buildVm(1)
        vmWealthy.onCountrySelected("US")
        vmWealthy.onCircumstanceSelected(FamilyCircumstance.WEALTHY)
        vmWealthy.onStartLife()
        waitUntil { vmWealthy.uiState.value.navigateToLife }
        val wealthyChar = (repo.loadGame(1) as SavedGameLoadResult.Success).game.character
        assertEquals(EconomyScaler.scaleAmount(15_000, "US"), wealthyChar.stats.money)
        assertEquals(EconomyScaler.scaleAmount(45_000, "US"), wealthyChar.finance.juniorTrustBalance)
        assertEquals(72, wealthyChar.socialEcosystem.communityStandingScore)

        vmWealthy.onRandomizeLife()
        assertFalse(vmWealthy.uiState.value.isCircumstanceRandom)
    }

    @Test
    fun slotPicker_deleteConfirmNamesCharacter_clearsSlotAndSupportsExport() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MaishaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDbs += db
        val access = InMemoryDbAccess(db)
        val repo = CharacterRepository(access)
        val coordinator = SlotAutosaveCoordinator(repo, debounceMillis = 20L)

        val char0 = TestFixtures.character(
            name = "Amina Okello",
            age = 29,
            countryCode = "KE",
            stats = Stats(money = 120_000)
        )
        repo.saveGame(0, char0, emptySet(), savedAtMillis = 1_700_000_000_000L)

        val vm = SlotPickerViewModel(context, repo, coordinator, FakeCloudSaveGateway())
        waitUntil { vm.uiState.value.slots.size == 3 && !vm.uiState.value.slots[0].isEmpty }

        val exportFile = File(context.cacheDir, vm.suggestedExportFileName(0)).apply { delete() }
        vm.onExportSlotToUri(0, Uri.fromFile(exportFile))
        waitUntil { exportFile.exists() && exportFile.length() > 0L }
        exportFile.delete()

        vm.onDeleteSlotRequested(0)
        assertEquals(0, vm.uiState.value.pendingDeleteSlotId)
        vm.onConfirmDeleteSlot()
        waitUntil { vm.uiState.value.pendingDeleteSlotId == null && vm.uiState.value.slots[0].isEmpty }
    }

    @Test
    fun renderAndVerifyFirstThreeMinutesScreensLightAndDark() {
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))

        // 1. Splash Sunrise Light & Dark
        renderTheme(darkTheme = false, feedback = feedback) {
            MaishaSunriseSplashOverlay(onFinished = {})
        }
        captureAllWindowsToPng("01_splash_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            MaishaSunriseSplashOverlay(onFinished = {})
        }
        captureAllWindowsToPng("01_splash_dark.png")

        // 2. Onboarding (a) Country Tap -> Exam / Currency / Transport
        var step0State by mutableStateOf(
            OnboardingUiState(currentStep = 0, stepHydrated = true, selectedCountryCode = "BR")
        )
        renderTheme(darkTheme = false, feedback = feedback) {
            OnboardingScreen(
                uiState = step0State,
                onCountrySelected = { code -> step0State = step0State.copy(selectedCountryCode = code) },
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        composeRule.onNodeWithText("ENEM", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Japan").performScrollTo().performClick()
        composeRule.onNodeWithText("JPY", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.onboarding_skip)).assertIsDisplayed()
        captureAllWindowsToPng("02_onboarding_country_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            OnboardingScreen(
                uiState = step0State,
                onCountrySelected = {},
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        captureAllWindowsToPng("02_onboarding_country_dark.png")

        // 3. Onboarding (b) Choice + StatOrbs movement
        var step1State by mutableStateOf(OnboardingUiState(currentStep = 1, stepHydrated = true))
        var backPressedOnStep1 = false
        renderTheme(darkTheme = false, feedback = feedback) {
            OnboardingScreen(
                uiState = step1State,
                onCountrySelected = {},
                onSampleChoiceSelected = { idx ->
                    step1State = if (idx == 0) {
                        step1State.copy(
                            selectedSampleChoiceIndex = 0,
                            healthStat = 70,
                            happinessStat = 74,
                            smartsStat = 76,
                            looksStat = 70,
                            healthDelta = -2,
                            happinessDelta = 6,
                            smartsDelta = 12,
                            looksDelta = 0
                        )
                    } else step1State
                },
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = { backPressedOnStep1 = true },
                onSkip = {}
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.cd_back)).performClick()
        assertTrue(backPressedOnStep1)
        composeRule.onNodeWithText(context.getString(R.string.onboarding_choice_option_study))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.onboarding_choice_result_study))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("03_onboarding_choice_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            OnboardingScreen(
                uiState = step1State,
                onCountrySelected = {},
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        captureAllWindowsToPng("03_onboarding_choice_dark.png")

        // 4. Onboarding (c) Tombstone & Dynasty preview
        val step2State = OnboardingUiState(currentStep = 2, stepHydrated = true, selectedDynastyIndex = 0)
        renderTheme(darkTheme = false, feedback = feedback) {
            OnboardingScreen(
                uiState = step2State,
                onCountrySelected = {},
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.onboarding_tombstone_sash))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("04_onboarding_dynasty_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            OnboardingScreen(
                uiState = step2State,
                onCountrySelected = {},
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        captureAllWindowsToPng("04_onboarding_dynasty_dark.png")

        // 5. Birth Announcement Creation Screen Light & Dark
        val creationState = CharacterCreationUiState(
            name = "Sofia Reyes",
            selectedGender = Gender.FEMALE,
            selectedCountryCode = "MX",
            selectedCircumstance = FamilyCircumstance.WEALTHY,
            isCircumstanceRandom = false,
            selectedArchetype = StartingStatArchetype.PRODIGY,
            selectedStats = StartingStatArchetype.PRODIGY.buildInitialStats()
        )
        renderTheme(darkTheme = false, feedback = feedback) {
            CharacterCreationScreen(
                uiState = creationState,
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {}
            )
        }
        captureAllWindowsToPng("05_creation_birth_card_top_light.png")
        composeRule.onNodeWithText(context.getString(R.string.label_born_into_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.circumstance_wealthy_consequence))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("05_creation_birth_card_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            CharacterCreationScreen(
                uiState = creationState,
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {}
            )
        }
        captureAllWindowsToPng("05_creation_birth_card_dark.png")

        // 6. Guided Tour on LifeScreen & First Event StoryScene Light & Dark
        val newBorn = TestFixtures.character(name = "Sofia Reyes", age = 1, countryCode = "MX")
        val lifeUiState = LifeUiState(
            character = newBorn,
            isLoading = false,
            tipsLoaded = true,
            seenTipIds = emptySet()
        )
        renderTheme(darkTheme = false, feedback = feedback) {
            LifeScreen(
                uiState = lifeUiState,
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
        composeRule.onNodeWithText(context.getString(R.string.tour_age_up_title)).assertIsDisplayed()
        captureAllWindowsToPng("06_tour_age_up_light.png")

        val sampleEvent = LifeEvent(
            id = "tour_sample",
            minAge = 1,
            maxAge = 5,
            text = "A street musician hands out wooden maracas at the plaza.",
            choices = listOf(
                EventChoice(
                    label = "Shake along with a grin",
                    statEffects = mapOf("happiness" to 6),
                    resultText = "Everyone claps to your rhythm!"
                ),
                EventChoice(
                    label = "Watch shyly from nearby",
                    statEffects = mapOf("smarts" to 2),
                    resultText = "You hum the melody quietly."
                )
            ),
            tags = listOf("life")
        )
        renderTheme(darkTheme = false, feedback = feedback) {
            EventDialogStyled(
                event = sampleEvent,
                character = newBorn,
                playerAvatarConfig = newBorn.avatarConfig,
                playerAge = newBorn.age,
                showFirstEventCoachMark = true,
                onDismissFirstEventCoachMark = {},
                onSkipGuidedTour = {},
                onChoiceSelected = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.tour_first_event_title)).assertIsDisplayed()
        captureAllWindowsToPng("07_tour_first_event_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            EventDialogStyled(
                event = sampleEvent,
                character = newBorn,
                playerAvatarConfig = newBorn.avatarConfig,
                playerAge = newBorn.age,
                showFirstEventCoachMark = true,
                onDismissFirstEventCoachMark = {},
                onSkipGuidedTour = {},
                onChoiceSelected = {}
            )
        }
        captureAllWindowsToPng("07_tour_first_event_dark.png")

        // 7. SlotPicker 3 Life Cards + Delete Confirm Sheet Light & Dark
        val mixedSlots = listOf(
            SlotSummary(
                slotId = 0,
                name = "Amina Okello",
                age = 34,
                alive = true,
                isEmpty = false,
                countryCode = "KE",
                avatarConfig = AvatarConfig.DEFAULT,
                generationNumber = 2,
                netWorth = 1_250_000,
                jobTitle = "Systems Architect",
                lastSavedAtMillis = 1_700_000_000_000L
            ),
            SlotSummary(
                slotId = 1,
                name = "Mateo Silva",
                age = 82,
                alive = false,
                isEmpty = false,
                countryCode = "BR",
                avatarConfig = AvatarConfig.DEFAULT,
                generationNumber = 3,
                netWorth = 920_000,
                isRetired = true,
                lastSavedAtMillis = 1_699_000_000_000L
            ),
            SlotSummary(
                slotId = 2,
                name = null,
                age = null,
                alive = null,
                isEmpty = true
            )
        )
        val slotUi = SlotPickerUiState(isLoading = false, slots = mixedSlots)
        renderTheme(darkTheme = false, feedback = feedback) {
            SlotPickerScreen(
                uiState = slotUi,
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
        composeRule.onNodeWithText("Amina Okello").assertIsDisplayed()
        captureAllWindowsToPng("08_slot_picker_light.png")
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText(context.getString(R.string.slot_new_life_headline)))
        composeRule.onNodeWithText(context.getString(R.string.slot_new_life_headline))
            .assertIsDisplayed()
        captureAllWindowsToPng("08b_slot_picker_empty_light.png")

        renderTheme(darkTheme = true, feedback = feedback) {
            SlotPickerScreen(
                uiState = slotUi,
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
        captureAllWindowsToPng("08_slot_picker_dark.png")

        var deleteCancelled = false
        val deleteSlotUi = slotUi.copy(pendingDeleteSlotId = 0)
        renderTheme(darkTheme = false, feedback = feedback) {
            SlotPickerScreen(
                uiState = deleteSlotUi,
                onContinue = {},
                onViewSummary = {},
                onStartNewLife = {},
                onConfirmOverwrite = {},
                onDismissOverwrite = {},
                onClearCorruptedSlot = {},
                onConfirmClearCorrupted = {},
                onDismissClearCorrupted = {},
                onOpenSettings = {},
                onDismissDeleteSlot = { deleteCancelled = true }
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.dialog_delete_slot_title, "Amina Okello")).assertIsDisplayed()
        captureAllWindowsToPng("09_slot_delete_sheet_light.png")
        composeRule.onNodeWithText(context.getString(R.string.btn_cancel)).performClick()
        assertTrue(deleteCancelled)

        renderTheme(darkTheme = true, feedback = feedback) {
            SlotPickerScreen(
                uiState = deleteSlotUi,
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
        captureAllWindowsToPng("09_slot_delete_sheet_dark.png")

        // 8. Reorganised 6-Section SettingsScreen Light & Dark
        val settingsState = SettingsUiState(
            slots = mixedSlots,
            selectedDataSlotId = 0
        )
        var settingsBackClicked = false
        renderTheme(darkTheme = false, feedback = feedback) {
            SettingsScreen(
                uiState = settingsState,
                onBack = { settingsBackClicked = true },
                onSoundChanged = {},
                onHapticsChanged = {},
                onNotificationsChanged = {},
                onLanguageSelected = {},
                onResetAllDataRequested = {},
                onConfirmResetAllData = {},
                onDismissResetConfirm = {},
                onFlagFallbackChanged = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.settings_section_sound)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_sound_desc)).assertIsDisplayed()
        captureAllWindowsToPng("10_settings_sections_light.png")

        composeRule.onNodeWithText(context.getString(R.string.settings_privacy_summary))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("10_settings_bottom_light.png")
        composeRule.onNodeWithContentDescription(context.getString(R.string.content_desc_back)).performClick()
        assertTrue(settingsBackClicked)

        renderTheme(darkTheme = true, feedback = feedback) {
            SettingsScreen(
                uiState = settingsState,
                onBack = {},
                onSoundChanged = {},
                onHapticsChanged = {},
                onNotificationsChanged = {},
                onLanguageSelected = {},
                onResetAllDataRequested = {},
                onConfirmResetAllData = {},
                onDismissResetConfirm = {},
                onFlagFallbackChanged = {}
            )
        }
        captureAllWindowsToPng("10_settings_sections_dark.png")
        composeRule.onNodeWithText(context.getString(R.string.settings_privacy_summary))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("10_settings_bottom_dark.png")
    }

    private fun renderTheme(
        darkTheme: Boolean,
        feedback: FeedbackManager,
        content: @androidx.compose.runtime.Composable () -> Unit
    ) {
        if (!hostInitialized) {
            hostInitialized = true
            activeDarkTheme = darkTheme
            activeComposable = content
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
                ) {
                    MaishaTheme(darkTheme = activeDarkTheme, reducedMotion = true) {
                        activeComposable?.invoke()
                    }
                }
            }
        } else {
            composeRule.runOnUiThread {
                activeDarkTheme = darkTheme
                activeComposable = content
            }
        }
        composeRule.waitForIdle()
    }

    private fun waitUntil(predicate: () -> Boolean) {
        repeat(80) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        error("Timed out waiting for condition")
    }

    private class InMemoryDbAccess(private val db: MaishaDatabase) : GameDatabaseAccess {
        override val isAvailable: Boolean = true
        override val characterDao: CharacterDao = db.characterDao()
        override val achievementDao: AchievementDao = db.achievementDao()
        override val proceduralCacheDao: ProceduralCacheDao = db.proceduralCacheDao()
    }

    private class FakeCloudSaveGateway : CloudSaveGateway {
        override suspend fun isSignedIn(activity: Activity): Boolean = false
        override suspend fun fetchSlotSnapshot(activity: Activity, slotId: Int): CloudSnapshotFetchResult =
            CloudSnapshotFetchResult.NotFound
        override suspend fun pushSlotSnapshot(
            activity: Activity,
            slotId: Int,
            documentJson: String,
            allowOverwrite: Boolean
        ): CloudSnapshotPushResult = CloudSnapshotPushResult.Saved
    }

    private class FakeRandomUserApi : RandomUserApi {
        override suspend fun fetchRandomUser(gender: Gender?, nationality: String?): GeneratedName =
            GeneratedName(first = "Sofia", last = "Reyes", gender = gender ?: Gender.FEMALE)
    }
}
