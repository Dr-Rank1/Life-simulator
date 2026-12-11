package com.maisha.game.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.YearRecapBuilder
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.celebration.CelebrationOverlay
import com.maisha.game.ui.celebration.CelebrationScale
import com.maisha.game.ui.celebration.CelebrationType
import com.maisha.game.ui.celebration.celebrationScale
import com.maisha.game.ui.components.StatDeltaEvent
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeScreenTestHost
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.navigation.NavAnimations
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.theme.IdleAnimationRegistry
import com.maisha.game.ui.theme.LocalIdleAnimationRegistry
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.isSystemReducedMotionEnabled
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class MotionAndAgeUpSequenceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun initialAge25State(): LifeUiState {
        val character = TestFixtures.character(
            name = "Nadia Osei",
            age = 25,
            countryCode = "GH",
            stats = Stats(money = 12_500, happiness = 72, health = 80, smarts = 74, looks = 69),
            career = CareerState(currentJob = TestFixtures.job(), yearsAtCurrentJob = 2, stress = 22f)
        ).copy(
            eventLog = listOf(
                "── Age 25 ──",
                "Wrapped a strong sprint with the engineering crew (+4 Smarts)"
            )
        )
        return LifeUiState(
            character = character,
            isLoading = false,
            netWorth = 12_500,
            tipsLoaded = true,
            seenTipIds = setOf(
                OnboardingTips.TOUR_AGE_UP,
                OnboardingTips.TOUR_STAT_ORBS,
                OnboardingTips.TOUR_ACTIONS_TAB,
                OnboardingTips.TOUR_FIRST_EVENT
            ),
            projectedCashFlow = AnnualCashFlow(grossIncome = 24_000, netCashFlow = 5_700)
        )
    }

    private fun aged26State(): LifeUiState {
        val aged = TestFixtures.character(
            name = "Nadia Osei",
            age = 26,
            countryCode = "GH",
            stats = Stats(money = 18_200, happiness = 78, health = 84, smarts = 77, looks = 71),
            career = CareerState(currentJob = TestFixtures.job(), yearsAtCurrentJob = 3, stress = 20f)
        ).copy(
            eventLog = listOf(
                "── Age 26 ──",
                "Earned an annual raise and bonus payout (+6 Happiness, +4 Health)",
                "── Age 25 ──",
                "Wrapped a strong sprint with the engineering crew (+4 Smarts)"
            )
        )
        return LifeUiState(
            character = aged,
            isLoading = false,
            netWorth = 18_200,
            tipsLoaded = true,
            seenTipIds = setOf(
                OnboardingTips.TOUR_AGE_UP,
                OnboardingTips.TOUR_STAT_ORBS,
                OnboardingTips.TOUR_ACTIONS_TAB,
                OnboardingTips.TOUR_FIRST_EVENT
            ),
            pendingStatDeltas = listOf(
                StatDeltaEvent(type = StatType.HEALTH, delta = 4, id = 101L),
                StatDeltaEvent(type = StatType.HAPPINESS, delta = 6, id = 102L),
                StatDeltaEvent(type = StatType.SMARTS, delta = 3, id = 103L),
                StatDeltaEvent(type = StatType.LOOKS, delta = 2, id = 104L),
                StatDeltaEvent(type = StatType.MONEY, delta = 5_700, id = 105L)
            ),
            yearRecapLines = listOf("Cash +5,700", "1 quests completed"),
            yearRecapFacts = listOf(
                YearRecapBuilder.Fact(YearRecapBuilder.FactType.CASH_UP, 5_700),
                YearRecapBuilder.Fact(YearRecapBuilder.FactType.PROMOTION, 1),
                YearRecapBuilder.Fact(YearRecapBuilder.FactType.QUESTS_DONE, 1)
            ),
            projectedCashFlow = AnnualCashFlow(grossIncome = 28_000, netCashFlow = 7_400)
        )
    }

    private fun captureFramePng(fileName: String) {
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
                    val saveCount = canvas.save()
                    canvas.translate(location[0].toFloat(), location[1].toFloat())
                    winView.draw(canvas)
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        val dir = File("build/screenshots/motion_prompt15").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Frame $fileName must be non-empty", file.length() > 4096L)
    }

    @Test
    fun ageUpSequence_fourTimestamps_capturesWithin900ms() {
        assertTrue(MaishaMotion.AGE_UP_MAX_DURATION_MS <= 900L)
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var currentState by mutableStateOf(initialAge25State())
        var ageUpClicks = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = false, reducedMotion = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LifeScreenTestHost(
                            uiState = currentState,
                            onAgeUp = {
                                ageUpClicks++
                                currentState = aged26State()
                            }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()

        // Frame 1 (~40ms): Tactile 3D button press down -> release -> ageUp commit
        val ageCd = context.getString(R.string.life_dock_age_cd_fmt, 26)
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(40L)
        captureFramePng("prompt15_age_up_t1_press.png")
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(16L)
        composeRule.waitForIdle()
        assertEquals(1, ageUpClicks)

        // Recap card stays gated until ~300ms so flip & orb deltas read cleanly first
        val recapTitle = context.getString(R.string.life_year_recap_title, 26)
        assertTrue(composeRule.onAllNodesWithText(recapTitle).fetchSemanticsNodes().isEmpty())

        // Frame 2 (220ms): Age number flipped + staggered orb delta cascade
        composeRule.mainClock.advanceTimeBy(164L)
        composeRule.onAllNodesWithText(context.getString(R.string.format_age, 26)).onFirst().assertIsDisplayed()
        captureFramePng("prompt15_age_up_t2_flip_and_orbs.png")

        // Frame 3 (480ms): Year recap slides into top of feed with count-up active
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.onNodeWithText(recapTitle).assertIsDisplayed()
        captureFramePng("prompt15_age_up_t3_recap_slide.png")

        // Frame 4 (900ms): Full sequence settled cleanly within 900ms budget
        composeRule.mainClock.advanceTimeBy(420L)
        composeRule.onNodeWithText(recapTitle).assertIsDisplayed()
        captureFramePng("prompt15_age_up_t4_settled.png")

        feedback.release()
    }

    @Test
    fun ageUpSequence_tapToSkip_completesImmediately() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var currentState by mutableStateOf(initialAge25State())

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = false) {
                    Box(modifier = Modifier.fillMaxSize().testTag("life_motion_root")) {
                        LifeScreenTestHost(
                            uiState = currentState,
                            onAgeUp = { currentState = aged26State() }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()

        val ageCd = context.getString(R.string.life_dock_age_cd_fmt, 26)
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(24L)
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { up() }
        // Advance only 120ms: sequence is active (Age 26 priority visible), recap still gated until 300ms
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.life_this_year_subtitle, 26)).assertIsDisplayed()
        val recapTitle = context.getString(R.string.life_year_recap_title, 26)
        assertTrue(composeRule.onAllNodesWithText(recapTitle).fetchSemanticsNodes().isEmpty())

        // Tap anywhere to skip remaining beat immediately
        composeRule.onNodeWithTag("life_motion_root").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(48L)
        composeRule.waitForIdle()

        val nodesAfterSkip = composeRule.onAllNodesWithText(recapTitle).fetchSemanticsNodes()
        assertTrue(
            "Expected recap '$recapTitle' after tap-to-skip; tree:\n" +
                composeRule.onAllNodes(androidx.compose.ui.test.isRoot()).onFirst().printToString(),
            nodesAfterSkip.isNotEmpty()
        )
        composeRule.onNodeWithText(recapTitle).assertIsDisplayed()
        feedback.release()
    }

    @Test
    fun reducedMotion_settingsToggleSystemScaleZeroAndInstantSnap() {
        val context = appContext()
        val prevScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        try {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            assertTrue(isSystemReducedMotionEnabled(context))
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            assertFalse(isSystemReducedMotionEnabled(context))
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, prevScale)
        }

        // Instant snap under reducedMotion = true (0ms reveal)
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var lifeState by mutableStateOf(initialAge25State())
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LifeScreenTestHost(
                            uiState = lifeState,
                            onAgeUp = { lifeState = aged26State() }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(64L)
        composeRule.waitForIdle()
        val ageCd = context.getString(R.string.life_dock_age_cd_fmt, 26)
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(40L)
        composeRule.onNodeWithContentDescription(ageCd).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(32L)
        composeRule.waitForIdle()
        val recapTitle = context.getString(R.string.life_year_recap_title, 26)
        val recapNodes = composeRule.onAllNodesWithText(recapTitle).fetchSemanticsNodes()
        assertTrue(
            "Expected immediate recap '$recapTitle' under reduced motion; tree:\n" +
                composeRule.onAllNodes(androidx.compose.ui.test.isRoot()).onFirst().printToString(),
            recapNodes.isNotEmpty()
        )
        composeRule.onNodeWithText(recapTitle).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.year_recap_promotion)).assertIsDisplayed()
        feedback.release()
    }

    @Test
    fun settings_reduceMotionToggle_rendersAt360dpFont13() {
        val context = appContext()
        var toggledTo: Boolean? = null

        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    SettingsScreen(
                        uiState = SettingsUiState(
                            reduceMotion = true,
                            systemAnimatorScaleZero = false,
                            performanceTierSetting = PerformanceTierSetting.AUTO,
                            resolvedPerformanceTier = PerformanceTier.HIGH
                        ),
                        onBack = {},
                        onSoundChanged = {},
                        onHapticsChanged = {},
                        onNotificationsChanged = {},
                        onLanguageSelected = {},
                        onResetAllDataRequested = {},
                        onConfirmResetAllData = {},
                        onDismissResetConfirm = {},
                        onFlagFallbackChanged = {},
                        onReduceMotionChanged = { toggledTo = it }
                    )
                }
            }
        }

        val toggleTitle = context.getString(R.string.settings_reduce_motion_title)
        composeRule.onNodeWithText(toggleTitle).performScrollTo().assertIsDisplayed()
        captureFramePng("prompt15_settings_reduce_motion.png")

        composeRule.onNodeWithText(toggleTitle).performClick()
        assertEquals(false, toggledTo)
    }

    @Test
    fun celebrations_scaleByImportance_sparkleVsConfetti() {
        assertEquals(CelebrationScale.SMALL_SPARKLE, CelebrationType.STAT_MILESTONE.celebrationScale())
        assertEquals(CelebrationScale.SMALL_SPARKLE, CelebrationType.PROMOTION.celebrationScale())
        assertEquals(CelebrationScale.SMALL_SPARKLE, CelebrationType.YEAR_QUEST.celebrationScale())
        assertEquals(CelebrationScale.SMALL_SPARKLE, CelebrationType.BUCKET_LIST.celebrationScale())
        assertEquals(CelebrationScale.SMALL_SPARKLE, CelebrationType.FAME_TIER.celebrationScale())

        assertEquals(CelebrationScale.FULL_CONFETTI, CelebrationType.LIFE_MILESTONE.celebrationScale())
        assertEquals(CelebrationScale.FULL_CONFETTI, CelebrationType.ACHIEVEMENT.celebrationScale())
        assertEquals(CelebrationScale.FULL_CONFETTI, CelebrationType.MARRIAGE.celebrationScale())
        assertEquals(CelebrationScale.FULL_CONFETTI, CelebrationType.GRADUATION.celebrationScale())

        var showType by mutableStateOf(CelebrationType.STAT_MILESTONE)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MaishaTheme(darkTheme = false, reducedMotion = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CelebrationOverlay(type = showType, onDismiss = {})
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("celebration_small_sparkle").assertIsDisplayed()
        captureFramePng("prompt15_celebration_sparkle.png")

        composeRule.runOnUiThread { showType = CelebrationType.LIFE_MILESTONE }
        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.onNodeWithTag("celebration_full_confetti").assertIsDisplayed()
        captureFramePng("prompt15_celebration_confetti.png")
    }

    @Test
    fun idleAnimations_stopWhenBackgrounded_andCapAtTwoLayersOnLowTier() {
        val lifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val lifecycle: Lifecycle get() = registry
        }
        val registry = IdleAnimationRegistry(maxConcurrentLowTier = MaishaMotion.MAX_CONCURRENT_IDLE_LAYERS_LOW_TIER)
        var tier by mutableStateOf(PerformanceTier.LOW)
        var r1 = false
        var r2 = false
        var r3 = false

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwner
            ) {
                MaishaTheme(
                    performanceTier = tier,
                    reducedMotion = false,
                    idleAnimationRegistry = registry
                ) {
                    r1 = rememberShouldRunIdleAnimation("layer_1", isScreenVisible = true)
                    r2 = rememberShouldRunIdleAnimation("layer_2", isScreenVisible = true)
                    r3 = rememberShouldRunIdleAnimation("layer_3", isScreenVisible = true)
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(3, registry.activeCount())
        assertTrue(r1)
        assertTrue(r2)
        assertFalse("LOW tier must allow at most 2 concurrent idle layers", r3)

        // App moves to background (onStop -> CREATED)
        composeRule.runOnUiThread {
            lifecycleOwner.registry.currentState = Lifecycle.State.CREATED
        }
        composeRule.waitForIdle()
        assertFalse(r1)
        assertFalse(r2)
        assertFalse(r3)
        assertEquals(0, registry.activeCount())

        // Resume on HIGH tier allows all 3 layers again
        composeRule.runOnUiThread {
            tier = PerformanceTier.HIGH
            lifecycleOwner.registry.currentState = Lifecycle.State.RESUMED
        }
        composeRule.waitForIdle()
        assertTrue(r1)
        assertTrue(r2)
        assertTrue(r3)
    }

    @Test
    fun navAnimations_andMotionTokens_compileAndRespectReducedMotion() {
        assertTrue(MaishaMotion.AGE_UP_MAX_DURATION_MS <= 900L)
        assertEquals(2, MaishaMotion.MAX_CONCURRENT_IDLE_LAYERS_LOW_TIER)

        // Exercise both animated and snap transition builders without throwing
        NavAnimations.fadeThroughEnter(reducedMotion = false)
        NavAnimations.fadeThroughEnter(reducedMotion = true)
        NavAnimations.fadeThroughExit(reducedMotion = false)
        NavAnimations.fadeThroughExit(reducedMotion = true)
        NavAnimations.sharedAxisTabTransition(direction = 1, reducedMotion = false)
        NavAnimations.sharedAxisTabTransition(direction = -1, reducedMotion = true)
        MaishaMotion.ageFlipTransition(reducedMotion = false)
        MaishaMotion.ageFlipTransition(reducedMotion = true)
    }
}
