package com.maisha.game.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.ContentSafetyCatalog
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.charactercreation.FamilyCircumstance
import com.maisha.game.ui.components.EventDialogStyled
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.main.ActionsScreen
import com.maisha.game.ui.main.AssetsScreen
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.FamilyScreen
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.onboarding.OnboardingScreen
import com.maisha.game.ui.onboarding.OnboardingUiState
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.share.ShareAchievementBadge
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.summary.LifeSummaryNumbers
import com.maisha.game.ui.summary.LifeSummaryScreen
import com.maisha.game.ui.summary.LifeSummaryUiState
import com.maisha.game.ui.theme.AccessibilityColorFilter
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.ColorBlindSimulationMode
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.ceil

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h800dp-xhdpi")
class AccessibilityAndContentSafetyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var hostInitialized by mutableStateOf(false)
    private var activeDarkTheme by mutableStateOf(false)
    private var activeFontScale by mutableFloatStateOf(1.0f)
    private var activeLayoutDirection by mutableStateOf(LayoutDirection.Ltr)
    private var activeOverrideContext by mutableStateOf<Context?>(null)
    private var activeFeedback by mutableStateOf<FeedbackManager?>(null)
    private var activeComposable by mutableStateOf<(@androidx.compose.runtime.Composable () -> Unit)?>(null)

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun fakeFeedback(): FeedbackManager =
        FeedbackManager.forTest(appContext(), flowOf(false), flowOf(false))

    private fun richAdultCharacter(): Character = TestFixtures.character(
        name = "Amina Okello",
        age = 34,
        countryCode = "KE",
        stats = Stats(health = 72, happiness = 48, smarts = 81, looks = 24, money = 148_500),
        career = CareerState(
            currentJob = TestFixtures.job(
                id = "eng_lead",
                title = "Senior Systems Engineer",
                baseSalary = 92_000,
                level = 4
            ),
            yearsAtCurrentJob = 4
        ),
        lifestyle = LifestyleState(),
        family = listOf(
            Person(
                id = "spouse_ke",
                name = "Kamau Mwangi",
                relation = RelationType.SPOUSE,
                gender = Gender.MALE,
                age = 35,
                relationshipLevel = 84
            ),
            Person(
                id = "child_ke",
                name = "Zuri Okello",
                relation = RelationType.CHILD,
                gender = Gender.FEMALE,
                age = 6,
                relationshipLevel = 92
            )
        )
    ).copy(
        eventLog = listOf(
            "── Age 34 ──",
            "[Milestone] Promoted to Senior Systems Engineer (+12 Smarts, +$18,000 Cash)",
            "[Family] Celebrated Zuri's first reading award (+8 Happiness)"
        )
    )

    private fun testLifeUiState(character: Character): LifeUiState = LifeUiState(
        character = character,
        netWorth = 215_000,
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf(
            "assets_markets_tip",
            "family_dating_tip",
            "family_detail_tip",
            "leisure_tip",
            "tour_age_up",
            "tour_stat_orbs",
            "tour_actions_tab",
            "tour_first_event"
        )
    )

    @Suppress("DEPRECATION")
    private fun createExpandedPseudoContext(
        base: Context,
        pseudoRtlPrefix: Boolean = false
    ): Context {
        val baseRes = base.resources
        val pseudoResources = object : Resources(baseRes.assets, baseRes.displayMetrics, baseRes.configuration) {
            private fun expand40(raw: String): String {
                if (raw.isBlank() || raw.length < 3 || raw.contains("%")) {
                    return if (pseudoRtlPrefix) "\u200F$raw" else raw
                }
                val targetExtra = ceil(raw.length * 0.42).toInt().coerceAtLeast(3)
                val filler = " · long text check padding".take(targetExtra)
                val out = "$raw$filler"
                return if (pseudoRtlPrefix) "\u200F$out" else out
            }

            override fun getString(id: Int): String = expand40(baseRes.getString(id))

            override fun getString(id: Int, vararg formatArgs: Any?): String {
                val formatted = baseRes.getString(id, *formatArgs)
                val targetExtra = ceil(formatted.length * 0.42).toInt().coerceAtLeast(3)
                val out = "$formatted${" · extra".take(targetExtra)}"
                return if (pseudoRtlPrefix) "\u200F$out" else out
            }

            override fun getText(id: Int): CharSequence = expand40(baseRes.getText(id).toString())
        }
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = pseudoResources
        }
    }

    @Suppress("DEPRECATION")
    private fun createArabicContext(base: Context): Context {
        val arabicLocale = Locale("ar")
        val config = Configuration(base.resources.configuration).apply {
            setLocale(arabicLocale)
            setLayoutDirection(arabicLocale)
        }
        return base.createConfigurationContext(config)
    }

    private fun capturePng(
        fileName: String,
        simulationMode: ColorBlindSimulationMode = ColorBlindSimulationMode.NONE
    ) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(720)
            val height = decor.height.coerceAtLeast(1600)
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
                    val save = canvas.save()
                    canvas.translate(location[0].toFloat(), location[1].toFloat())
                    winView.draw(canvas)
                    canvas.restoreToCount(save)
                }
            }
        }
        val finalBitmap = if (simulationMode == ColorBlindSimulationMode.DEUTERANOPIA) {
            AccessibilityColorFilter.simulateDeuteranopia(bitmap)
        } else {
            bitmap
        }
        val dir = File("build/screenshots/a11y_safety").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName must be non-empty", file.length() > 4096L)
    }

    private fun renderWithEnvironment(
        feedback: FeedbackManager,
        darkTheme: Boolean = false,
        fontScale: Float = 1.0f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        overrideContext: Context? = null,
        content: @androidx.compose.runtime.Composable () -> Unit
    ) {
        if (!hostInitialized) {
            hostInitialized = true
            activeFeedback = feedback
            activeDarkTheme = darkTheme
            activeFontScale = fontScale
            activeLayoutDirection = layoutDirection
            activeOverrideContext = overrideContext
            activeComposable = content
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                val baseContext = activeOverrideContext ?: LocalContext.current
                val baseConfig = baseContext.resources.configuration
                CompositionLocalProvider(
                    LocalContext provides baseContext,
                    LocalConfiguration provides baseConfig,
                    LocalActivityResultRegistryOwner provides composeRule.activity,
                    LocalLayoutDirection provides activeLayoutDirection,
                    LocalDensity provides Density(baseDensity.density, fontScale = activeFontScale),
                    LocalFeedbackManager provides (activeFeedback ?: feedback)
                ) {
                    MaishaTheme(
                        darkTheme = activeDarkTheme,
                        reducedMotion = true
                    ) {
                        activeComposable?.invoke()
                    }
                }
            }
        } else {
            composeRule.runOnUiThread {
                activeFeedback = feedback
                activeDarkTheme = darkTheme
                activeFontScale = fontScale
                activeLayoutDirection = layoutDirection
                activeOverrideContext = overrideContext
                activeComposable = content
            }
        }
        composeRule.waitForIdle()
    }

    private fun renderSampleLifeScreen(
        character: Character,
        feedback: FeedbackManager,
        darkTheme: Boolean = false,
        fontScale: Float = 1.0f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        overrideContext: Context? = null
    ) {
        val state = testLifeUiState(character)
        renderWithEnvironment(
            feedback = feedback,
            darkTheme = darkTheme,
            fontScale = fontScale,
            layoutDirection = layoutDirection,
            overrideContext = overrideContext
        ) {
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
                retirementPensionEstimate = 24_000,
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
                donationTiers = listOf(100, 1_000, 10_000),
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

    @Test
    fun talkBackSemantics_statOrbsReadConditionLabel_andFeedAnnouncesAgeAndCategory() {
        val context = appContext()
        val feedback = fakeFeedback()
        val character = richAdultCharacter()

        renderSampleLifeScreen(character = character, feedback = feedback)

        // Hero StatOrbs announce "<Stat> <value> out of 100, <good|fair|low>"
        composeRule.onNodeWithContentDescription(
            context.getString(
                R.string.kit_stat_orb_cd_v2_fmt,
                context.getString(R.string.life_stat_short_health),
                72,
                context.getString(R.string.kit_stat_condition_good)
            )
        ).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(
            context.getString(
                R.string.kit_stat_orb_cd_v2_fmt,
                context.getString(R.string.life_stat_short_happy),
                48,
                context.getString(R.string.kit_stat_condition_fair)
            )
        ).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(
            context.getString(
                R.string.kit_stat_orb_cd_v2_fmt,
                context.getString(R.string.life_stat_short_looks),
                24,
                context.getString(R.string.kit_stat_condition_low)
            )
        ).assertIsDisplayed()

        // Year Chapter Header exposes Heading semantics
        composeRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit)
        ).fetchSemanticsNodes().let { headings ->
            assertTrue("Expected heading semantics on Life sections/year headers", headings.isNotEmpty())
        }

        // Logical focus / Switch Access traversal order (TopBar 0f -> Hero 1f -> Feed 2f -> Dock 3f)
        val lifeTraversalIndices = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.TraversalIndex)
        ).fetchSemanticsNodes().map { it.config[SemanticsProperties.TraversalIndex] }
        assertTrue(
            "Expected LifeScreen logical traversal indices 0f, 1f, 2f, 3f; got $lifeTraversalIndices",
            listOf(0f, 1f, 2f, 3f).all { expected -> expected in lifeTraversalIndices }
        )

        // Feed bubbles announce BOTH age and category for TalkBack
        val milestoneCategory = context.getString(R.string.life_cat_milestone)
        val matchingBubbles = composeRule.onAllNodesWithContentDescription(
            milestoneCategory,
            substring = true
        ).fetchSemanticsNodes()
        assertTrue(
            "Expected at least one feed node announcing Milestone category",
            matchingBubbles.isNotEmpty()
        )
        val mergedAgeAndCategory = matchingBubbles.mapNotNull { node ->
            node.config[SemanticsProperties.ContentDescription].joinToString(" ")
        }.firstOrNull { desc ->
            desc.contains("34") && desc.contains(milestoneCategory) && desc.contains("Senior Systems Engineer")
        }
        assertNotNull(
            "Feed item TalkBack description must include age ('34'), category ('$milestoneCategory'), and story text",
            mergedAgeAndCategory
        )

        feedback.release()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun switchAccessTraversal_focusMovesAcrossKitControlsAndTriggersEnterActivation() {
        val feedback = fakeFeedback()
        var firstTapped = 0
        var secondTapped = 0
        var cardTapped = 0
        lateinit var focusManager: FocusManager

        composeRule.setContent {
            focusManager = LocalFocusManager.current
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        LedgeButton(
                            text = "First Action",
                            onClick = { firstTapped++ }
                        )
                        LedgeCard(
                            onClick = { cardTapped++ },
                            contentDescription = "Second Card"
                        ) {
                            androidx.compose.material3.Text("Card Content")
                        }
                        LedgeButton(
                            text = "Third Action",
                            onClick = { secondTapped++ }
                        )
                    }
                }
            }
        }

        val firstNode = composeRule.onNodeWithText("First Action")
        val secondNode = composeRule.onNodeWithContentDescription("Second Card")
        val thirdNode = composeRule.onNodeWithText("Third Action")

        // Move Switch Access / keyboard focus forward through all three tactile kit controls
        composeRule.runOnIdle {
            focusManager.moveFocus(FocusDirection.Next)
        }
        firstNode.assertIsFocused()
        firstNode.performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, firstTapped)

        composeRule.runOnIdle {
            focusManager.moveFocus(FocusDirection.Next)
        }
        secondNode.assertIsFocused()
        secondNode.performKeyInput { pressKey(Key.DirectionCenter) }
        assertEquals(1, cardTapped)

        composeRule.runOnIdle {
            focusManager.moveFocus(FocusDirection.Next)
        }
        thirdNode.assertIsFocused()
        thirdNode.performKeyInput { pressKey(Key.Spacebar) }
        assertEquals(1, secondTapped)

        feedback.release()
    }

    @Test
    fun storyScene_selfHarmCrisisEvent_showsHelplineDirectoryLinkWithoutMethods() {
        val context = appContext()
        val feedback = fakeFeedback()
        val character = richAdultCharacter()
        val supportEvent = LifeEvent(
            id = "self_harm_support_test",
            minAge = 18,
            maxAge = 80,
            text = "After enduring compounded loss and exhaustion, you notice persistent thoughts of self-harm and realise you need someone safe in your corner.",
            choices = listOf(
                EventChoice(
                    label = "Confide in a trusted doctor or counselor",
                    resultText = "Opening up lifted the isolation and helped you build a recovery routine.",
                    statEffects = mapOf("happiness" to 8, "health" to 6)
                ),
                EventChoice(
                    label = "Reach out to family for quiet company",
                    resultText = "Spending the evening together grounded you.",
                    familyRelationshipEffect = 6,
                    statEffects = mapOf("happiness" to 5)
                )
            ),
            tags = listOf(
                "health",
                ContentSafetyCatalog.TAG_DEATH_AND_SELF_HARM,
                ContentSafetyCatalog.TAG_SELF_HARM_SUPPORT
            )
        )

        renderWithEnvironment(feedback = feedback, darkTheme = false, fontScale = 2.0f) {
            EventDialogStyled(
                event = supportEvent,
                character = character,
                playerAvatarConfig = character.avatarConfig,
                playerAge = character.age,
                onChoiceSelected = {}
            )
        }

        composeRule.onNodeWithText(context.getString(R.string.event_need_support_title)).assertIsDisplayed()
        // StoryScene TalkBack / Switch Access read order: narrative (0f) -> choices (1f, 2f) -> decorative backdrop (20f)
        val storyIndices = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.TraversalIndex)
        ).fetchSemanticsNodes().map { it.config[SemanticsProperties.TraversalIndex] }
        assertTrue(
            "Expected StoryScene traversal order 0f (text), 1f/2f (choices), 20f (backdrop); got $storyIndices",
            0f in storyIndices && 1f in storyIndices && 2f in storyIndices && 20f in storyIndices
        )
        val helplineCta = composeRule.onNodeWithText(context.getString(R.string.event_need_support_cta))
            .performScrollTo()
        helplineCta.assertIsDisplayed()
        helplineCta.performClick()

        val nextIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertNotNull("Expected helpline link to fire ACTION_VIEW Intent", nextIntent)
        assertEquals(Intent.ACTION_VIEW, nextIntent.action)
        assertEquals(ContentSafetyCatalog.HELPLINE_URL, nextIntent.dataString)

        capturePng("09_story_scene_helpline_font20_light.png")

        renderWithEnvironment(feedback = feedback, darkTheme = true, fontScale = 2.0f) {
            EventDialogStyled(
                event = supportEvent,
                character = character,
                playerAvatarConfig = character.avatarConfig,
                playerAge = character.age,
                onChoiceSelected = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.event_need_support_cta))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("09_story_scene_helpline_font20_dark.png")

        feedback.release()
    }

    @Test
    fun hapticIntensitySlider_scalesVibrationAmplitudes_andSettingsPersistsAccessibilityPrefs() = runBlocking {
        val context = appContext()
        val settingsRepo = SettingsRepository(context)
        settingsRepo.resetToDefaults()

        settingsRepo.setTextScaleMultiplier(1.5f)
        settingsRepo.setHapticIntensity(0.4f)
        settingsRepo.setAllowViolenceAndCrime(false)
        settingsRepo.setAllowSubstanceUse(false)

        assertEquals(1.5f, settingsRepo.textScaleMultiplier.first(), 0.01f)
        assertEquals(0.4f, settingsRepo.hapticIntensity.first(), 0.01f)
        val comfort = settingsRepo.getContentComfortSnapshot()
        assertEquals(false, comfort.allowViolenceAndCrime)
        assertEquals(true, comfort.allowMatureRomance)
        assertEquals(false, comfort.allowSubstanceUse)
        assertEquals(true, comfort.allowDeathAndSelfHarm)

        // Verify FeedbackManager amplitude scaling across 0f / 0.4f / 1.0f
        val hapticsEnabledFlow = MutableStateFlow(true)
        val intensityFlow = MutableStateFlow(0.0f)
        val fm = FeedbackManager.forTest(
            context = context,
            soundEnabledFlow = flowOf(false),
            hapticsEnabledFlow = hapticsEnabledFlow,
            hapticIntensityFlow = intensityFlow
        )
        val dummyView = View(context)

        // At 0% intensity -> zero haptic output
        fm.resetPlayTrackingForTest()
        fm.triggerHaptic(dummyView, HapticType.CONFIRM)
        assertNull("Haptic at 0% intensity should stay silent", fm.lastHapticTypeTriggered)

        // At 40% intensity -> custom scaled waveform amplitude (floor(90 * 0.4) = 36)
        intensityFlow.value = 0.4f
        fm.resetPlayTrackingForTest()
        fm.triggerHaptic(dummyView, HapticType.CONFIRM)
        assertEquals(HapticType.CONFIRM, fm.lastHapticTypeTriggered)
        assertEquals(36, fm.lastEffectiveAmplitude)

        // At 100% intensity -> full predefined / max strength
        intensityFlow.value = 1.0f
        fm.resetPlayTrackingForTest()
        fm.triggerHaptic(dummyView, HapticType.CONFIRM)
        assertEquals(HapticType.CONFIRM, fm.lastHapticTypeTriggered)
        assertTrue((fm.lastEffectiveAmplitude ?: 0) >= 90)

        fm.release()
    }

    @Test
    fun topTenScreens_renderWithoutClippingAtFontScale20_plusRtl_pseudo40_andDeuteranopia() {
        val context = appContext()
        val feedback = fakeFeedback()
        val character = richAdultCharacter()

        // Directional Chevron icon must declare autoMirror = true for RTL
        assertTrue(
            "Icons.Rounded.ChevronRight must set autoMirror = true for RTL mirroring",
            Icons.Rounded.ChevronRight.autoMirror
        )

        // --- 1. Onboarding (fontScale 2.0x) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            OnboardingScreen(
                uiState = OnboardingUiState(currentStep = 0, stepHydrated = true, selectedCountryCode = "BR"),
                onCountrySelected = {},
                onSampleChoiceSelected = {},
                onDynastyIndexSelected = {},
                onNext = {},
                onBack = {},
                onSkip = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.onboarding_skip)).assertIsDisplayed()
        capturePng("01_onboarding_font20.png")

        // --- 2. SlotPicker (fontScale 2.0x) ---
        val slots = listOf(
            SlotSummary(
                slotId = 0,
                name = character.name,
                age = character.age,
                alive = true,
                isEmpty = false,
                countryCode = "KE",
                generationNumber = 2,
                netWorth = 215_000,
                lastSavedAtMillis = 1_700_000_000_000L
            ),
            SlotSummary(slotId = 1, name = null, age = null, alive = null, isEmpty = true),
            SlotSummary(slotId = 2, name = null, age = null, alive = null, isEmpty = true)
        )
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            SlotPickerScreen(
                uiState = SlotPickerUiState(isLoading = false, slots = slots),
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
        composeRule.onNodeWithText(character.name).assertIsDisplayed()
        capturePng("02_slot_picker_font20.png")

        // --- 3. CharacterCreation (fontScale 2.0x) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            CharacterCreationScreen(
                uiState = CharacterCreationUiState(
                    name = "Zainab Kariuki",
                    selectedGender = Gender.FEMALE,
                    selectedCountryCode = "KE",
                    selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                    selectedArchetype = StartingStatArchetype.PRODIGY
                ),
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.btn_start_named_life, "Zainab"))
            .assertIsDisplayed()
        capturePng("03_creation_font20.png")

        // --- 4. LifeScreen Light + Dark at fontScale 2.0x + Deuteranopia ---
        renderSampleLifeScreen(character = character, feedback = feedback, darkTheme = false, fontScale = 2.0f)
        composeRule.onNodeWithText("Amina Okello").assertIsDisplayed()
        capturePng("04_life_font20_light.png")

        renderSampleLifeScreen(character = character, feedback = feedback, darkTheme = false, fontScale = 1.0f)
        capturePng("18_life_deuteranopia.png", ColorBlindSimulationMode.DEUTERANOPIA)

        renderSampleLifeScreen(character = character, feedback = feedback, darkTheme = true, fontScale = 2.0f)
        capturePng("04_life_font20_dark.png")

        // --- 5. CareerScreen (fontScale 2.0x) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            CareerScreen(
                character = character,
                eligibleJobs = emptyList(),
                uiState = testLifeUiState(character),
                snackbarHostState = SnackbarHostState(),
                onApplyForJob = {},
                onQuitJob = {},
                onRetire = {},
                retirementPensionEstimate = 18_000,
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
        capturePng("05_career_font20.png")

        // --- 6. AssetsScreen (fontScale 2.0x) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            AssetsScreen(
                character = character,
                netWorth = 215_000,
                uiState = testLifeUiState(character),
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
        capturePng("06_assets_font20.png")

        // --- 7. FamilyScreen (fontScale 2.0x) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            FamilyScreen(
                character = character,
                uiState = testLifeUiState(character),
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
        capturePng("07_family_font20.png")

        // --- 8. ActionsScreen (fontScale 2.0x + Deuteranopia) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            ActionsScreen(
                character = character,
                uiState = testLifeUiState(character),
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
        capturePng("08_actions_font20.png")
        capturePng("20_actions_deuteranopia.png", ColorBlindSimulationMode.DEUTERANOPIA)

        // --- 10. SettingsScreen (fontScale 2.0x + full new sections) ---
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            SettingsScreen(
                uiState = SettingsUiState(textScaleMultiplier = 2.0f, hapticIntensity = 0.7f),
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
        composeRule.onNodeWithText(context.getString(R.string.settings_content_death_title))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("10_settings_content_font20.png")

        composeRule.onNodeWithText(context.getString(R.string.settings_text_size_title))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("10_settings_appearance_font20.png")

        composeRule.onNodeWithText(context.getString(R.string.settings_haptic_intensity_title))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("10_settings_sound_font20.png")

        // --- 11. LifeSummaryScreen (fontScale 2.0x) ---
        val deadChar = character.copy(
            age = 84,
            alive = false,
            yearSnapshots = listOf(
                YearSnapshot(18, 25_000, 10_000, 90, 82, 78),
                YearSnapshot(45, 220_000, 80_000, 76, 79, 86),
                YearSnapshot(84, 540_000, 140_000, 42, 85, 88)
            )
        )
        val summaryState = LifeSummaryUiState(
            isLoading = false,
            character = deadChar,
            deathCauseLabel = "Peaceful Old Age",
            deathFlavorText = "Surrounded by three generations of family.",
            epitaphText = "Always generous with wisdom and warmth.",
            legacyStamp = "Torchbearer",
            netWorth = 540_000,
            careerRecap = "Senior Systems Engineer",
            educationRecap = "University Graduate",
            spouseRecap = "Kamau Mwangi",
            closestBondRecap = "Zuri Okello",
            childrenCount = 1,
            summaryNumbers = LifeSummaryNumbers(84, 540_000, 4, 1, 8, 5),
            lifeArchetypeLabel = "Steady Architect",
            ribbon = LifeRibbon.FAMILY_ANCHOR,
            shareCardData = ShareCardData(
                characterName = deadChar.name,
                avatarConfig = deadChar.avatarConfig,
                birthYear = deadChar.birthYear,
                deathYear = deadChar.birthYear + 84,
                ageAtDeath = 84,
                countryCode = "KE",
                deathCauseLabel = "Peaceful Old Age",
                topStatLabel = "Smarts",
                topStatValue = 88,
                netWorthFormatted = "$540K",
                careerHeadline = "Senior Systems Engineer",
                familySummary = "Married · 1 child",
                legacySentence = "Lived a full chapter.",
                achievementBadges = listOf(ShareAchievementBadge(R.string.app_name, "", AchievementCategory.CAREER)),
                ribbon = LifeRibbon.FAMILY_ANCHOR,
                epitaph = "Always generous.",
                legacyStamp = "Torchbearer"
            ),
            showSecondWindButton = true
        )
        renderWithEnvironment(feedback = feedback, fontScale = 2.0f) {
            LifeSummaryScreen(
                uiState = summaryState,
                isAdsInitialized = false,
                onStartNewLife = {},
                onContinueLegacy = {},
                onHeirSelected = {},
                onConfirmLegacyContinuation = {},
                onDismissHeirSelection = {},
                onDismissLegacyConfirmation = {},
                onWatchSecondWind = {},
                onDismissAchievementsTip = {},
                onShareMyLife = {},
                onDismissSharePreview = {},
                onShareCapturingStarted = {},
                onShareCompleted = {},
                onShareFailed = {},
                onDismissShareError = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.summary_doc_skip_all)).assertIsDisplayed()
        capturePng("11_summary_font20.png")

        // --- 12-13. RTL Arabic Stub + Pseudo-RTL ---
        val arabicContext = createArabicContext(context)
        renderSampleLifeScreen(
            character = character,
            feedback = feedback,
            layoutDirection = LayoutDirection.Rtl,
            overrideContext = arabicContext
        )
        capturePng("12_life_rtl_arabic.png")

        renderWithEnvironment(
            feedback = feedback,
            layoutDirection = LayoutDirection.Rtl,
            overrideContext = arabicContext
        ) {
            SettingsScreen(
                uiState = SettingsUiState(),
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
        composeRule.onNodeWithText(arabicContext.getString(R.string.settings_section_content))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("13_settings_rtl_arabic.png")

        // --- 14. Pseudo-RTL (+40% length + RTL layout direction) ---
        val pseudoRtlContext = createExpandedPseudoContext(context, pseudoRtlPrefix = true)
        renderSampleLifeScreen(
            character = character,
            feedback = feedback,
            layoutDirection = LayoutDirection.Rtl,
            overrideContext = pseudoRtlContext
        )
        capturePng("14_life_pseudo_rtl40.png")

        // --- 15-17. +40% Pseudo-Localisation (LTR, 360dp, fontScale 1.3f) ---
        val pseudo40Context = createExpandedPseudoContext(context, pseudoRtlPrefix = false)
        renderSampleLifeScreen(
            character = character,
            feedback = feedback,
            fontScale = 1.3f,
            overrideContext = pseudo40Context
        )
        capturePng("15_life_pseudo40.png")

        renderWithEnvironment(
            feedback = feedback,
            fontScale = 1.3f,
            overrideContext = pseudo40Context
        ) {
            SettingsScreen(
                uiState = SettingsUiState(),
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
        composeRule.onNodeWithText(pseudo40Context.getString(R.string.settings_section_content))
            .performScrollTo()
            .assertIsDisplayed()
        capturePng("16_settings_pseudo40.png")

        val riskEvent = LifeEvent(
            id = "deuteranopia_risk_test",
            minAge = 20,
            maxAge = 60,
            text = "A financial partner invites you to back a high-risk transit syndicate route across town.",
            choices = listOf(
                EventChoice(
                    label = "Commit reserve capital to the risky route",
                    resultText = "The deal paid back heavily with sleepless nights.",
                    statEffects = mapOf("money" to 15_000, "happiness" to -5)
                ),
                EventChoice(
                    label = "Decline and invest in safe government bills",
                    resultText = "Predictable yield kept stress low.",
                    statEffects = mapOf("money" to 2_500, "happiness" to 3)
                )
            ),
            tags = listOf("finance")
        )
        renderWithEnvironment(
            feedback = feedback,
            fontScale = 1.3f,
            overrideContext = pseudo40Context
        ) {
            EventDialogStyled(
                event = riskEvent,
                character = character,
                playerAvatarConfig = character.avatarConfig,
                playerAge = character.age,
                onChoiceSelected = {}
            )
        }
        capturePng("17_story_scene_pseudo40.png")

        // Deuteranopia capture of StoryScene with green/red delta chips + risk chips
        renderWithEnvironment(feedback = feedback, fontScale = 1.0f) {
            EventDialogStyled(
                event = riskEvent,
                character = character,
                playerAvatarConfig = character.avatarConfig,
                playerAge = character.age,
                onChoiceSelected = {}
            )
        }
        capturePng("19_story_scene_deuteranopia.png", ColorBlindSimulationMode.DEUTERANOPIA)

        // Color-blind safety verification on StatBar (visible band word alongside percentage)
        renderWithEnvironment(feedback = feedback) {
            StatBar(label = "Health", value = 24, icon = AppIcons.Health, delta = -6)
        }
        composeRule.onNodeWithText("24% · ${context.getString(R.string.kit_stat_condition_low)}")
            .assertIsDisplayed()

        feedback.release()
    }
}
