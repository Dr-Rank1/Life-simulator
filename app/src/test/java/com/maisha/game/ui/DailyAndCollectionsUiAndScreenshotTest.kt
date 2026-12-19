package com.maisha.game.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.EventOutcome
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.AchievementProgressUnit
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.CollectionsSnapshot
import com.maisha.game.domain.DailyLifeScoreResult
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.achievements.AchievementListItem
import com.maisha.game.ui.achievements.AchievementsScreen
import com.maisha.game.ui.achievements.AchievementsUiState
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.collections.CollectionsScreen
import com.maisha.game.ui.collections.CollectionsUiState
import com.maisha.game.ui.components.StoryScene
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.share.ShareAchievementBadge
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.slots.DailyLifeTileUiState
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.summary.LifeSummaryNumbers
import com.maisha.game.ui.summary.LifeSummaryScreen
import com.maisha.game.ui.summary.LifeSummaryUiState
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class DailyAndCollectionsUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureWindowToPng(fileName: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val windows: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WindowInspector.getGlobalWindowViews().ifEmpty { listOf(decor) }
            } else {
                listOf(decor)
            }
            val width = windows.maxOfOrNull { it.width }?.coerceAtLeast(decor.width)?.coerceAtLeast(720) ?: 720
            val height = windows.maxOfOrNull { it.height }?.coerceAtLeast(decor.height)?.coerceAtLeast(1560) ?: 1560
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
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

        val dir = File("build/screenshots/daily_collections").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue("PNG compress failed for $fileName", bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    @Test
    fun slotPickerWithDailyCard_rendersLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)
        var dailyClicked = false
        var collectionsClicked = false

        val uiState = SlotPickerUiState(
            isLoading = false,
            equippedFrameId = "frame_kente_gold",
            collectionsPercent = 42,
            dailyTile = DailyLifeTileUiState(
                dayNumber = 345,
                utcDateIso = "2026-12-18",
                countryCode = "JP",
                characterName = "Haruto Sato",
                avatarConfig = AvatarConfig.DEFAULT,
                activeAge = 27,
                completedToday = false,
                currentStreak = 7,
                bestStreak = 12,
                bestScore = 8_420,
                bestScoreDayNumber = 312,
                freezeAvailableThisWeek = true,
                countdownText = "11h 40m"
            ),
            slots = listOf(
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
                    jobTitle = "Software Engineer",
                    isRetired = false,
                    lastSavedAtMillis = 1_700_000_000_000L
                )
            )
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    SlotPickerScreen(
                        uiState = uiState,
                        onContinue = {},
                        onViewSummary = {},
                        onStartNewLife = {},
                        onConfirmOverwrite = {},
                        onDismissOverwrite = {},
                        onClearCorruptedSlot = {},
                        onConfirmClearCorrupted = {},
                        onDismissClearCorrupted = {},
                        onOpenSettings = {},
                        onPlayDailyLife = { dailyClicked = true },
                        onOpenCollections = { collectionsClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("daily_life_slot_card").assertIsDisplayed()
        composeRule.onNodeWithText("Day #345").assertIsDisplayed()
        composeRule.onNodeWithText("7-day streak").assertIsDisplayed()
        composeRule.onNodeWithText("Weekly freeze ready").assertIsDisplayed()

        captureWindowToPng("slot_picker_daily_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("slot_picker_daily_dark.png")

        composeRule.onNodeWithTag("daily_life_cta_btn").performClick()
        composeRule.onNodeWithTag("slot_picker_collections_btn").performClick()
        assertTrue(dailyClicked)
        assertTrue(collectionsClicked)
    }

    @Test
    fun collectionsScreen_supportsEquipAndRendersFramesLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)
        var equippedId by mutableStateOf(DailyStreakState.DEFAULT_FRAME_ID)

        val snapshot = CollectionsSnapshot(
            unlockedRibbonIds = setOf("LOADED", "ribbon_healer", "ribbon_daily_contender"),
            unlockedTitleKeys = setOf("archetype_scholar", "archetype_healer"),
            unlockedFrameIds = setOf(
                DailyStreakState.DEFAULT_FRAME_ID,
                "frame_sunrise_brass",
                "frame_kente_gold"
            ),
            equippedFrameId = equippedId,
            discoveredHeirloomIds = setOf("heirloom_pocket_watch"),
            livedCountryCodes = setOf("KE", "JP", "CA"),
            heldCareerIds = setOf("teacher", "software_developer", "track_SOFTWARE"),
            unlockedDeathCauses = setOf("OLD_AGE")
        )

        composeRule.setContent {
            val currentSummary = CollectionsCatalog.summarize(snapshot.copy(equippedFrameId = equippedId))
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    CollectionsScreen(
                        uiState = CollectionsUiState(
                            isLoading = false,
                            totalUnlocked = currentSummary.totalUnlocked,
                            totalPossible = currentSummary.totalPossible,
                            overallPercent = currentSummary.overallPercent,
                            equippedFrameId = equippedId,
                            categories = currentSummary.categories
                        ),
                        onBack = {},
                        onEquipFrame = { equippedId = it }
                    )
                }
            }
        }

        // Switch to Portrait Frames tab and equip Sunrise Brass
        composeRule.onNodeWithText("Portrait Frames (", substring = true).performClick()
        composeRule.onNodeWithTag("equip_frame_frame_sunrise_brass").performClick()
        assertEquals("frame_sunrise_brass", equippedId)

        captureWindowToPng("collections_frames_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("collections_frames_dark.png")
    }

    @Test
    fun upgradedAchievementsScreen_rendersRarityAndProgressLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)

        val careerItems = AchievementCatalog.all
            .filter { it.category == AchievementCategory.CAREER }
            .take(6)
            .mapIndexed { idx, achievement ->
                AchievementListItem(
                    achievement = achievement,
                    progress = AchievementProgress(
                        achievementId = achievement.id,
                        unlocked = idx == 0,
                        unlockedAt = if (idx == 0) 1_700_000_000_000L else null
                    ),
                    progressFraction = if (idx in 1..3) 0.4f else null,
                    progressCurrent = if (idx in 1..3) 2 else null,
                    progressTarget = if (idx in 1..3) 5 else null,
                    progressUnit = AchievementProgressUnit.COUNT
                )
            }

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    AchievementsScreen(
                        uiState = AchievementsUiState(
                            isLoading = false,
                            items = careerItems,
                            displayCountryCode = "US"
                        ),
                        onBack = {},
                        onOpenCollections = {},
                        formatUnlockDate = { "Dec 18, 2026" }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("achievements_open_collections_btn").assertIsDisplayed()
        captureWindowToPng("achievements_upgraded_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("achievements_upgraded_dark.png")
    }

    @Test
    fun dailyLifeSummary_rendersScoreShareAndDoubleRewardLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)
        var doubled by mutableStateOf(false)
        val char = TestFixtures.character(
            name = "Nadia Mensah",
            age = 71,
            alive = false,
            countryCode = "GH",
            stats = Stats(happiness = 82)
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    LifeSummaryScreen(
                        uiState = LifeSummaryUiState(
                            isLoading = false,
                            slotId = 3,
                            character = char,
                            deathCauseLabel = "Peaceful Old Age",
                            epitaphText = "Built something lasting.",
                            legacyStamp = "Daily Challenge",
                            netWorth = 940_000,
                            summaryNumbers = LifeSummaryNumbers(yearsLived = 71, peakNetWorth = 940_000),
                            ribbon = LifeRibbon.SAINT,
                            isDailyLife = true,
                            dailyDayNumber = 345,
                            dailyScoreResult = DailyLifeScoreResult(
                                totalScore = 8_420,
                                yearsScore = 3_195,
                                wealthScore = 2_310,
                                happinessScore = 1_640,
                                legacyScore = 1_275
                            ),
                            dailyPersonalBest = 8_420,
                            dailyPersonalBestDay = 345,
                            dailyIsNewPersonalBest = true,
                            dailyStreakCount = 3,
                            dailyUsedWeeklyFreeze = true,
                            dailyBaseLegacyPoints = 30,
                            legacyPointsEarned = if (doubled) 60 else 30,
                            dailyDoubleRewardClaimed = doubled,
                            dailyUnlockedCosmeticIds = listOf("frame_sunrise_brass"),
                            dailyShareText = "Maisha Daily #345 - Age 71 - Score 8,420",
                            shareCardData = ShareCardData(
                                characterName = char.name,
                                avatarConfig = char.avatarConfig,
                                birthYear = 1955,
                                deathYear = 2026,
                                ageAtDeath = 71,
                                countryCode = "KE",
                                deathCauseLabel = "Peaceful Old Age",
                                topStatLabel = "Happiness",
                                topStatValue = 82,
                                netWorthFormatted = "940K",
                                careerHeadline = "Physician",
                                familySummary = "2 children",
                                legacySentence = "Maisha Daily #345 - Age 71 - Score 8,420",
                                achievementBadges = listOf(
                                    ShareAchievementBadge(R.string.app_name, "", AchievementCategory.CAREER)
                                )
                            )
                        ),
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
                        onDismissShareError = {},
                        onWatchDoubleDailyReward = { doubled = true },
                        initialBeat = 6
                    )
                }
            }
        }

        composeRule.onNodeWithTag("daily_life_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("daily_share_text_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("daily_double_reward_btn").performScrollTo().assertIsDisplayed()

        captureWindowToPng("daily_summary_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("daily_summary_dark.png")

        composeRule.onNodeWithTag("daily_double_reward_btn").performScrollTo().performClick()
        assertTrue(doubled)
    }

    @Test
    fun storyScene_supportsRewardedOutcomeRerollOnceLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)
        var rerollNonce by mutableIntStateOf(0)
        var hasRerolled by mutableStateOf(false)
        val char = TestFixtures.character(age = 26, countryCode = "KE")
        val event = LifeEvent(
            id = "test_reroll_event",
            minAge = 18,
            maxAge = 60,
            text = "A street venture asks you to co-invest on the spot.",
            choices = listOf(
                EventChoice(
                    label = "Commit modest stake",
                    resultText = "It broke even.",
                    outcomes = listOf(
                        EventOutcome(
                            weight = 50,
                            resultText = "The booth boomed! Steady extra profit.",
                            statEffects = mapOf("money" to 15_000, "happiness" to 5)
                        ),
                        EventOutcome(
                            weight = 50,
                            resultText = "Rain cleared the market early; small loss.",
                            statEffects = mapOf("money" to -5_000, "happiness" to -3)
                        )
                    ),
                    visibleOdds = true
                )
            )
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    StoryScene(
                        event = event,
                        character = char,
                        playerAvatarConfig = char.avatarConfig,
                        playerAge = char.age,
                        outcomeRerollNonce = rerollNonce,
                        canRerollOutcome = !hasRerolled,
                        onRequestOutcomeReroll = {
                            hasRerolled = true
                            rerollNonce += 1
                        },
                        outcomeRerollMessage = if (hasRerolled) "Outcome rerolled!" else null,
                        playerFrameId = "frame_sunrise_brass",
                        onChoiceSelected = {}
                    )
                }
            }
        }

        // Complete typewriter and select the choice to enter Result card
        composeRule.onNodeWithText("Commit modest stake").performClick()
        composeRule.onNodeWithTag("story_reroll_outcome_btn").assertIsDisplayed()

        captureWindowToPng("story_reroll_result_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("story_reroll_result_dark.png")

        composeRule.onNodeWithTag("story_reroll_outcome_btn").performClick()
        assertEquals(1, rerollNonce)
        assertTrue(hasRerolled)
    }

    @Test
    fun portraitFramesShowcase_rendersAllUnlockedFramesLightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaishaKitTheme.tokens.canvas)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CollectionsCatalog.PORTRAIT_FRAMES.forEach { spec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarImage(
                                    config = AvatarConfig.DEFAULT,
                                    size = 56.dp,
                                    age = 24,
                                    expression = Expression.HAPPY,
                                    frameId = spec.id,
                                    useCachedBitmap = true
                                )
                                Text(text = spec.id, color = MaishaKitTheme.tokens.inkPrimary)
                            }
                        }
                    }
                }
            }
        }

        captureWindowToPng("portrait_frames_showcase_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("portrait_frames_showcase_dark.png")
    }
}
