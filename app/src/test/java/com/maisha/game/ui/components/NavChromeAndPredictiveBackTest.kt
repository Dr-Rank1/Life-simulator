package com.maisha.game.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestKind
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.main.LifeTopBar
import com.maisha.game.ui.onboarding.OnboardingScreen
import com.maisha.game.ui.onboarding.OnboardingUiState
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class NavChromeAndPredictiveBackTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun capturePng(fileName: String) {
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(360)
            val height = decor.height.coerceAtLeast(640)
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
        val dir = File("build/screenshots/nav_chrome_v2").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { stream ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        assertTrue("Screenshot $fileName empty", outFile.length() > 3000L)
    }

    @Test
    fun yearRingProgress_tracksRealQuestsInteractionsAndActions() {
        val quests = listOf(
            YearQuest(YearQuestKind.RAISE_HAPPINESS, 5, "year_quest_raise_happiness"),
            YearQuest(YearQuestKind.BOND_FAMILY, 2, "year_quest_bond_family")
        )
        val baseChar = TestFixtures.character(
            age = 24,
            family = listOf(
                TestFixtures.person(id = "mom", name = "Amina", interactedTypesThisYear = emptyList()),
                TestFixtures.person(id = "bro", name = "Kofi", interactedTypesThisYear = emptyList())
            ),
            career = CareerState(currentJob = TestFixtures.job()),
            education = EducationState(),
            lifestyle = LifestyleState()
        ).copy(activeYearQuests = quests)

        val zeroProgress = computeYearRingProgress(
            character = baseChar,
            yearQuests = quests,
            yearQuestProgress = listOf(
                YearQuestProgress(quests[0], 0, completed = false),
                YearQuestProgress(quests[1], 0, completed = false)
            )
        )
        // 2 quests + 3 interaction slots + 2 action slots = 7 segments
        assertEquals(7, zeroProgress.totalSegments)
        assertEquals(0, zeroProgress.completedSegments)

        val partialChar = baseChar.copy(
            family = listOf(
                baseChar.family[0].copy(interactedTypesThisYear = listOf("CHAT", "COMPLIMENT")),
                baseChar.family[1]
            ),
            career = baseChar.career.copy(officeWorkActionDoneThisYear = true)
        )
        val partialProgress = computeYearRingProgress(
            character = partialChar,
            yearQuests = quests,
            yearQuestProgress = listOf(
                YearQuestProgress(quests[0], 6, completed = true),
                YearQuestProgress(quests[1], 1, completed = false)
            )
        )
        // 1 quest + 2 distinct interactedTypesThisYear + 1 career action = 4/7
        assertEquals(7, partialProgress.totalSegments)
        assertEquals(4, partialProgress.completedSegments)
        assertEquals(1, partialProgress.questsCompleted)
        assertEquals(2, partialProgress.interactionsCompleted)
        assertEquals(1, partialProgress.yearlyActionsCompleted)

        val fullChar = partialChar.copy(
            family = listOf(
                partialChar.family[0].copy(interactedTypesThisYear = listOf("CHAT", "COMPLIMENT", "SPEND_TIME")),
                partialChar.family[1]
            ),
            lifestyle = partialChar.lifestyle.copy(socializedThisYear = true)
        )
        val fullProgress = computeYearRingProgress(
            character = fullChar,
            yearQuests = quests,
            yearQuestProgress = listOf(
                YearQuestProgress(quests[0], 6, completed = true),
                YearQuestProgress(quests[1], 2, completed = true)
            )
        )
        assertEquals(7, fullProgress.completedSegments)
        assertEquals(1f, fullProgress.fraction, 0.001f)
    }

    @Test
    fun dockAndTopBar_tabSwitchSparkleAndYearRing_capturesAllModes() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var selectedTab by mutableStateOf(MainTab.LIFE)
        var completedSegments by mutableIntStateOf(4)
        var totalSegments by mutableIntStateOf(7)
        var darkTheme by mutableStateOf(false)
        var reducedMotion by mutableStateOf(false)
        var tier by mutableStateOf(PerformanceTier.HIGH)
        var scrollOffset by mutableFloatStateOf(0f)
        var cashAmount by mutableIntStateOf(14_250)
        var deltas by mutableStateOf(persistentListOf<StatDeltaEvent>())

        val character = TestFixtures.character(
            name = "Zuri Kamau",
            age = 24,
            countryCode = "KE",
            stats = Stats(money = 14_250, happiness = 82, health = 86, smarts = 79, looks = 74)
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalPerformanceTier provides tier
            ) {
                MaishaTheme(darkTheme = darkTheme, reducedMotion = reducedMotion) {
                    val liveChar = character.copy(stats = character.stats.copy(money = cashAmount))
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaishaKitTheme.tokens.canvas)
                    ) {
                        LifeTopBar(
                            character = liveChar,
                            expression = Expression.HAPPY,
                            showMiniOrbs = selectedTab != MainTab.LIFE,
                            activeEnergy = 85,
                            activeStress = 18,
                            pendingDeltas = deltas,
                            onDeltaFinished = {},
                            onViewCharacterStats = {},
                            onExpandFinances = {},
                            onOpenSettings = {},
                            simuBadgeCount = 2,
                            onOpenSimu = {},
                            scrollOffsetPx = scrollOffset
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ActionDockWithCenterAge(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onAgeUp = {},
                            ageUpEnabled = true,
                            isAgingUp = false,
                            currentAge = liveChar.age,
                            tabBadges = persistentMapOf(
                                MainTab.CAREER to 3,
                                MainTab.ASSETS to 1,
                                MainTab.FAMILY to 2,
                                MainTab.ACTIONS to 4
                            ),
                            yearCompletedSegments = completedSegments,
                            yearTotalSegments = totalSegments
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        val expectedState = context.getString(R.string.life_dock_year_ring_state_fmt, 4, 7)
        composeRule.onNodeWithContentDescription(context.getString(R.string.life_dock_age_cd_fmt, 25))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, expectedState))
        capturePng("dock_and_topbar_light_life_ring_partial.png")

        // Tab switch mid-spring frame + full gold Year Ring
        selectedTab = MainTab.CAREER
        completedSegments = 7
        composeRule.mainClock.advanceTimeBy(110L)
        composeRule.waitForIdle()
        capturePng("dock_tab_career_mid_slide.png")

        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.waitForIdle()
        capturePng("dock_tab_career_settled_ring_full.png")

        // Dark mode scrolled glass topbar + coin sparkle flash
        darkTheme = true
        selectedTab = MainTab.FAMILY
        scrollOffset = 120f
        cashAmount = 19_500
        deltas = persistentListOf(StatDeltaEvent(type = StatType.MONEY, delta = 5_250, id = 88L))
        composeRule.mainClock.advanceTimeBy(220L)
        composeRule.waitForIdle()
        capturePng("dock_tab_family_dark_scrolled_sparkle.png")

        // Low tier + Reduce Motion solid material & instant switch
        darkTheme = false
        reducedMotion = true
        tier = PerformanceTier.LOW
        selectedTab = MainTab.ACTIONS
        completedSegments = 2
        composeRule.mainClock.advanceTimeBy(50L)
        composeRule.waitForIdle()
        capturePng("dock_low_tier_reduce_motion_solid.png")
    }

    @Test
    fun leftNavRail_rendersMorphingIconsAndYearRing() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.canvas)) {
                        LeftNavRail(
                            selectedTab = MainTab.CAREER,
                            onTabSelected = {},
                            tabBadges = persistentMapOf(MainTab.FAMILY to 5, MainTab.CAREER to 2),
                            onAgeUp = {},
                            ageUpEnabled = true,
                            currentAge = 28,
                            yearCompletedSegments = 5,
                            yearTotalSegments = 8
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.nav_career)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.life_dock_age_cd_fmt, 29))
            .assertIsDisplayed()
        capturePng("left_nav_rail_wide_ring.png")
    }

    @Test
    fun predictiveBack_sheetAndOnboarding_previewCancelAndDismiss() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var dismissCount by mutableIntStateOf(0)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = false) {
                    SheetScaffoldContent(
                        title = "Dynasty Vault & Perks",
                        subtitle = "Predictive back gesture & header parallax check",
                        context = MaishaContext.FINANCE,
                        scrollOffsetOverridePx = 72f,
                        onDismiss = { dismissCount++ }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Parallax banner & predictive back sheet preview")
                            Spacer(modifier = Modifier.height(120.dp))
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Start gesture -> move to 0.55f -> capture preview -> cancel -> should not dismiss
        composeRule.runOnUiThread {
            val dispatcher = composeRule.activity.onBackPressedDispatcher
            dispatcher.dispatchOnBackStarted(BackEventCompat(24f, 320f, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(140f, 320f, 0.55f, BackEventCompat.EDGE_LEFT))
        }
        composeRule.waitForIdle()
        capturePng("predictive_back_sheet_mid_swipe.png")

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.dispatchOnBackCancelled()
        }
        composeRule.waitForIdle()
        assertEquals(0, dismissCount)

        // Start again and commit back press -> must dismiss sheet
        composeRule.runOnUiThread {
            val dispatcher = composeRule.activity.onBackPressedDispatcher
            dispatcher.dispatchOnBackStarted(BackEventCompat(24f, 320f, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(180f, 320f, 0.72f, BackEventCompat.EDGE_LEFT))
            dispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertEquals(1, dismissCount)
    }

    @Test
    fun onboardingPredictiveBack_stepsBackWhenOnStepOne() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var step by mutableIntStateOf(1)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = false) {
                    OnboardingScreen(
                        uiState = OnboardingUiState(currentStep = step, stepHydrated = true),
                        onCountrySelected = {},
                        onSampleChoiceSelected = {},
                        onDynastyIndexSelected = {},
                        onNext = {},
                        onBack = { step = (step - 1).coerceAtLeast(0) },
                        onSkip = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            val dispatcher = composeRule.activity.onBackPressedDispatcher
            dispatcher.dispatchOnBackStarted(BackEventCompat(16f, 240f, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(120f, 240f, 0.45f, BackEventCompat.EDGE_LEFT))
            dispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertEquals(0, step)
    }
}
