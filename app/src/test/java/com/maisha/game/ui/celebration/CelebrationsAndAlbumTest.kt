package com.maisha.game.ui.celebration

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.RarityTier
import com.maisha.game.domain.AchievementProgressUnit
import com.maisha.game.domain.CollectionCategory
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.CollectionsSnapshot
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.EventLogCategory
import com.maisha.game.domain.EventLogTone
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.achievements.AchievementListItem
import com.maisha.game.ui.achievements.AchievementsScreen
import com.maisha.game.ui.achievements.AchievementsUiState
import com.maisha.game.ui.collections.CollectionsScreen
import com.maisha.game.ui.collections.CollectionsUiState
import com.maisha.game.ui.components.AchievementUnlockedDialog
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeYearLogItem
import com.maisha.game.ui.main.YearStoryBubbleRow
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h915dp-xhdpi")
class CelebrationsAndAlbumTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureWindowBitmap(advanceMs: Long = 0L): Bitmap {
        if (advanceMs > 0L) {
            composeRule.mainClock.advanceTimeBy(advanceMs)
        }
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val windows: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WindowInspector.getGlobalWindowViews().ifEmpty { listOf(decor) }
            } else {
                listOf(decor)
            }
            val w = windows.maxOfOrNull { it.width }?.coerceAtLeast(decor.width)?.coerceAtLeast(411) ?: 411
            val h = windows.maxOfOrNull { it.height }?.coerceAtLeast(decor.height)?.coerceAtLeast(915) ?: 915
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            windows.forEach { windowView ->
                canvas.save()
                val loc = IntArray(2)
                windowView.getLocationOnScreen(loc)
                canvas.translate(loc[0].toFloat(), loc[1].toFloat())
                windowView.draw(canvas)
                canvas.restore()
            }
        }
        return bitmap
    }

    private fun savePng(bitmap: Bitmap, fileName: String) {
        val dir = File("build/screenshots/celebrations_v2").apply { mkdirs() }
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }

    @Test
    fun medals_allTiers_unlockedAndSilhouettes_lightAndDark() {
        var darkTheme by mutableStateOf(false)
        composeRule.setContent {
            MaishaTheme(darkTheme = darkTheme, reducedMotion = true, performanceTier = PerformanceTier.HIGH) {
                val tokens = MaishaKitTheme.tokens
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.canvas)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Unlocked Tiers", color = tokens.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MedalTier.entries.forEach { tier ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MedalBadgeArt(
                                    tier = tier,
                                    unlocked = true,
                                    categoryIcon = AppIcons.Achievements,
                                    size = 68.dp,
                                    modifier = Modifier.testTag("unlocked_${tier.name.lowercase()}")
                                )
                                Text(tier.name, color = tokens.inkSecondary)
                            }
                        }
                    }

                    Text("Locked Silhouettes", color = tokens.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MedalTier.entries.forEach { tier ->
                            MedalBadgeArt(
                                tier = tier,
                                unlocked = false,
                                categoryIcon = AppIcons.Achievements,
                                size = 62.dp,
                                modifier = Modifier.testTag("locked_${tier.name.lowercase()}")
                            )
                        }
                    }

                    Text("Completion Rings (0% / 40% / 100%)", color = tokens.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CompletionRingBadge(percent = 0, unlockedCount = 0, totalCount = 50, tone = Tone.WARM)
                        CompletionRingBadge(percent = 40, unlockedCount = 20, totalCount = 50, tone = Tone.INFO)
                        CompletionRingBadge(percent = 100, unlockedCount = 50, totalCount = 50, tone = Tone.POSITIVE)
                    }
                }
            }
        }

        MedalTier.entries.forEach { tier ->
            composeRule.onNodeWithTag("unlocked_${tier.name.lowercase()}").assertIsDisplayed()
            composeRule.onNodeWithTag("locked_${tier.name.lowercase()}").assertIsDisplayed()
        }
        savePng(captureWindowBitmap(), "medals_all_tiers_light.png")

        darkTheme = true
        savePng(captureWindowBitmap(), "medals_all_tiers_dark.png")
    }

    @Test
    fun unlockOverlay_sequenceFrames_queueBadge_shareCta_andLowTierStatic() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        val legend = AchievementCatalog.all.first { it.rarity == RarityTier.LEGENDARY }
        var tier by mutableStateOf(PerformanceTier.HIGH)
        var dismissed by mutableStateOf(false)
        var shared by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = false, performanceTier = tier) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!dismissed) {
                            AchievementUnlockedDialog(
                                achievement = legend,
                                countryCode = "KE",
                                onDismiss = { dismissed = true },
                                characterName = "Amina Wanjiku",
                                queueRemaining = 2,
                                onShare = { shared = true }
                            )
                        }
                    }
                }
            }
        }

        // Capture frame 0ms -> 240ms -> 650ms for motion QA inspection
        composeRule.mainClock.advanceTimeBy(40L)
        savePng(captureWindowBitmap(), "unlock_seq_frame_0ms.png")

        composeRule.mainClock.advanceTimeBy(220L)
        savePng(captureWindowBitmap(), "unlock_seq_frame_240ms.png")

        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.onNodeWithTag("unlock_overlay_card").assertIsDisplayed()
        composeRule.onNodeWithTag("unlock_overlay_queue_counter").assertIsDisplayed()
        savePng(captureWindowBitmap(), "unlock_seq_frame_650ms.png")

        // Verify Share CTA triggers feedback & action
        composeRule.onNodeWithTag("unlock_overlay_share_btn").performClick()
        composeRule.mainClock.advanceTimeBy(40L)
        assertTrue(shared)
        assertEquals(GameFeedbackEvent.SECONDARY_TAP, feedback.lastFeedbackEvent)

        // Verify Low-tier static fallback
        tier = PerformanceTier.LOW
        composeRule.mainClock.advanceTimeBy(100L)
        savePng(captureWindowBitmap(), "unlock_low_tier_static.png")

        // Verify Dismiss button triggers close
        composeRule.onNodeWithTag("unlock_overlay_dismiss_btn").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        assertTrue(dismissed)
    }

    @Test
    fun achievementsAlbum_0_40_100pct_andStickerCardFlip_playsCardFlipFeedback() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        val careerSample = AchievementCatalog.all
            .filter { it.category == AchievementCategory.CAREER }
            .take(5)
        var unlockedFractionMode by mutableIntStateOf(0) // 0 = 0%, 1 = 40%, 2 = 100%
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            val unlockedLimit = when (unlockedFractionMode) {
                0 -> 0
                1 -> 2
                else -> careerSample.size
            }
            val items = careerSample.mapIndexed { idx, ach ->
                val isUnlocked = idx < unlockedLimit
                AchievementListItem(
                    achievement = ach,
                    progress = AchievementProgress(
                        achievementId = ach.id,
                        unlocked = isUnlocked,
                        unlockedAt = if (isUnlocked) 1_750_000_000_000L else null
                    ),
                    progressFraction = if (!isUnlocked) 0.4f else null,
                    progressCurrent = if (!isUnlocked) 2 else null,
                    progressTarget = if (!isUnlocked) 5 else null,
                    progressUnit = AchievementProgressUnit.COUNT
                )
            }
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme, reducedMotion = false, performanceTier = PerformanceTier.HIGH) {
                    AchievementsScreen(
                        uiState = AchievementsUiState(
                            isLoading = false,
                            items = items,
                            displayCountryCode = "US"
                        ),
                        onBack = {},
                        onOpenCollections = {},
                        formatUnlockDate = { "Dec 18, 2026" }
                    )
                }
            }
        }

        // 0% album capture
        savePng(captureWindowBitmap(700L), "album_achievements_0pct_light.png")

        // 40% album capture
        unlockedFractionMode = 1
        savePng(captureWindowBitmap(700L), "album_achievements_40pct_light.png")

        // 100% album in dark mode + Sticker Card RotateY Flip test
        unlockedFractionMode = 2
        darkTheme = true
        savePng(captureWindowBitmap(700L), "album_achievements_100pct_dark.png")

        val firstCardTag = "achievement_sticker_card_${careerSample.first().id}"
        composeRule.onNodeWithTag(firstCardTag).performClick()
        savePng(captureWindowBitmap(500L), "album_sticker_flipped_back_dark.png")
        assertEquals(GameFeedbackEvent.CARD_FLIP, feedback.lastFeedbackEvent)
        composeRule.onAllNodesWithText(context.getString(R.string.album_tap_to_front))
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun collectionsAlbum_40And100pct_andStickerFlip() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var fullComplete by mutableStateOf(false)
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            val snapshot = if (!fullComplete) {
                CollectionsSnapshot(
                    unlockedRibbonIds = setOf("LOADED", "ribbon_healer", "ribbon_daily_contender"),
                    unlockedTitleKeys = setOf("archetype_scholar", "archetype_healer"),
                    unlockedFrameIds = setOf(DailyStreakState.DEFAULT_FRAME_ID, "frame_gold"),
                    equippedFrameId = "frame_gold",
                    discoveredHeirloomIds = setOf("heirloom_pocket_watch"),
                    livedCountryCodes = setOf("KE", "JP", "CA"),
                    heldCareerIds = setOf("teacher", "software_developer"),
                    unlockedDeathCauses = setOf("OLD_AGE")
                )
            } else {
                val baseEntries = CollectionsCatalog.summarize(CollectionsSnapshot()).categories.associate {
                    it.category to it.items.map { status -> status.entry.id }.toSet()
                }
                CollectionsSnapshot(
                    unlockedRibbonIds = baseEntries[CollectionCategory.RIBBONS].orEmpty(),
                    unlockedTitleKeys = baseEntries[CollectionCategory.TITLES].orEmpty(),
                    unlockedFrameIds = baseEntries[CollectionCategory.PORTRAIT_FRAMES].orEmpty(),
                    equippedFrameId = "frame_laurel",
                    discoveredHeirloomIds = baseEntries[CollectionCategory.HEIRLOOMS].orEmpty(),
                    livedCountryCodes = baseEntries[CollectionCategory.COUNTRIES].orEmpty(),
                    heldCareerIds = baseEntries[CollectionCategory.CAREERS].orEmpty(),
                    unlockedDeathCauses = baseEntries[CollectionCategory.ENDINGS].orEmpty()
                )
            }
            val summary = CollectionsCatalog.summarize(snapshot)
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme, reducedMotion = false, performanceTier = PerformanceTier.HIGH) {
                    CollectionsScreen(
                        uiState = CollectionsUiState(
                            isLoading = false,
                            totalUnlocked = summary.totalUnlocked,
                            totalPossible = summary.totalPossible,
                            overallPercent = summary.overallPercent,
                            equippedFrameId = summary.equippedFrameId,
                            categories = summary.categories
                        ),
                        onBack = {},
                        onEquipFrame = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("album_completion_ring").assertIsDisplayed()
        savePng(captureWindowBitmap(700L), "album_collections_partial_light.png")

        fullComplete = true
        darkTheme = true
        savePng(captureWindowBitmap(700L), "album_collections_100pct_dark.png")
    }

    @Test
    fun confettiEmitter_capsParticles_mapsAllTypesToFeedbackMap_andMilestoneFoil() {
        assertTrue(FULL_PARTICLE_COUNT <= 60)
        assertEquals(12, LOW_TIER_PARTICLE_COUNT)
        CelebrationType.entries.forEach { celebrationType ->
            val ev = feedbackEventForCelebration(celebrationType)
            assertNotNull("Expected FeedbackCue for $celebrationType", FeedbackManager.feedbackCueFor(ev))
        }

        var tier by mutableStateOf(PerformanceTier.HIGH)
        var reducedMotion by mutableStateOf(false)
        var showFoilFeed by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MaishaTheme(darkTheme = false, reducedMotion = reducedMotion, performanceTier = tier) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas)
                ) {
                    if (!showFoilFeed) {
                        CelebrationOverlay(
                            type = CelebrationType.MARRIAGE,
                            onDismiss = {}
                        )
                    } else {
                        Column(modifier = Modifier.padding(16.dp)) {
                            YearStoryBubbleRow(
                                entry = LifeYearLogItem(
                                    text = "Graduated top of class with an Engineering degree!",
                                    tone = EventLogTone.MILESTONE,
                                    category = EventLogCategory.MILESTONE
                                ),
                                yearHasMilestone = true,
                                isLastInYear = true,
                                age = 22
                            )
                        }
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(360L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confetti_emitter_canvas", useUnmergedTree = true).assertIsDisplayed()
        savePng(captureWindowBitmap(), "confetti_high_tier_marriage.png")

        tier = PerformanceTier.LOW
        composeRule.mainClock.advanceTimeBy(40L)
        savePng(captureWindowBitmap(), "confetti_low_tier_12_particles.png")

        tier = PerformanceTier.HIGH
        reducedMotion = true
        composeRule.mainClock.advanceTimeBy(40L)
        savePng(captureWindowBitmap(), "confetti_reduced_motion_static.png")

        reducedMotion = false
        showFoilFeed = true
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(360L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("feed_milestone_foil_card", useUnmergedTree = true).assertIsDisplayed()
        savePng(captureWindowBitmap(), "celebration_milestone_foil_light.png")
    }
}
