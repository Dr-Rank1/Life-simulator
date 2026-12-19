package com.maisha.game.ui.illustrations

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.ChoiceTypeIconKind
import com.maisha.game.ui.components.EventDialogStyled
import com.maisha.game.ui.components.StoryEventCategory
import com.maisha.game.ui.components.resolveChoiceTypeIconKind
import com.maisha.game.ui.components.resolveStoryEventCategory
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w860dp-h1400dp-xhdpi")
class StorySceneComposerTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureAllWindowsToPng(name: String, advanceMs: Long = 300L) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(advanceMs)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val windows: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WindowInspector.getGlobalWindowViews().ifEmpty { listOf(decor) }
            } else {
                listOf(decor)
            }
            val w = windows.maxOfOrNull { it.width }?.coerceAtLeast(decor.width)?.coerceAtLeast(860) ?: 860
            val h = windows.maxOfOrNull { it.height }?.coerceAtLeast(decor.height)?.coerceAtLeast(1400) ?: 1400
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
        val outDir = File("build/screenshots/story_scenes_v2").apply { mkdirs() }
        FileOutputStream(File(outDir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }

    @Test
    fun contactSheet_40RealEvents_andAll30SettingsCachedDistinctly_lightAndDark() {
        val context = appContext()
        val repo = EventRepository(context, FinanceEngine())
        runBlocking { repo.ensureLoaded() }
        val rawEvents = repo.allRawEvents()
        assertTrue("Expected real events loaded cleanly", rawEvents.size >= 40)

        // Pick 40 real events spread smoothly across categories/indices
        val countries = CountryCatalog.all().map { it.code }
        val selectedEvents = (0 until 40).map { idx ->
            val realIdx = (idx * rawEvents.size) / 40
            rawEvents[realIdx]
        }
        val composedSpecs = selectedEvents.mapIndexed { idx, event ->
            val cat = resolveStoryEventCategory(event)
            val cc = countries[idx % countries.size]
            val age = (6 + idx * 2).coerceAtMost(82)
            composeSceneSpec(
                event = event,
                category = cat,
                countryCode = cc,
                age = age,
                hasNpc = !event.target.isNullOrBlank() || idx % 3 == 0,
                lifeSeed = 1000L + idx * 7919L
            ) to event.id
        }

        // Verify all 30 settings render cleanly and hit StorySceneBitmapCache
        StorySceneBitmapCache.clear()
        val renderedBySetting = StorySceneSetting.entries.mapIndexed { idx, setting ->
            val spec = SceneSpec(
                setting = setting,
                timeOfDay = SceneTimeOfDay.entries[idx % SceneTimeOfDay.entries.size],
                season = composedSpecs.first().first.season,
                weather = composedSpecs.first().first.weather,
                props = listOf(SceneProp.LOCAL_TRANSPORT, SceneProp.MONEY_APP_PHONE),
                npcSlots = listOf(NpcSlotPlacement(side = -1, scale = 1f, variant = idx % 3)),
                mood = SceneMood.entries[idx % SceneMood.entries.size],
                countryCode = countries[idx % countries.size],
                category = StoryEventCategory.entries[idx % StoryEventCategory.entries.size],
                moneyAppLabel = CountryCatalog.flavorFor(countries[idx % countries.size]).popularMoneyAppOrBank ?: "mobile banking",
                variantSeed = idx
            )
            StorySceneBitmapCache.getOrCreate(
                spec = spec,
                darkTheme = false,
                widthPx = 300,
                heightPx = 180,
                density = 2f,
                layoutDirection = LayoutDirection.Ltr
            )
        }
        assertEquals(30, renderedBySetting.size)
        assertTrue(StorySceneBitmapCache.size() >= 30)

        var darkTheme by mutableStateOf(false)
        composeRule.setContent {
            MaishaTheme(darkTheme = darkTheme, reducedMotion = true) {
                val tokens = MaishaKitTheme.tokens
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.canvas)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Story Scenes v2 · 40 Real Events Contact Sheet",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkPrimary
                    )
                    composedSpecs.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { (spec, eventId) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                    ) {
                                        StorySceneComposedCanvas(
                                            spec = spec,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        text = "${spec.setting.name.lowercase()} · ${spec.countryCode} · $eventId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        captureAllWindowsToPng("story_scenes_40_real_events_light.png")
        composeRule.runOnUiThread { darkTheme = true }
        captureAllWindowsToPng("story_scenes_40_real_events_dark.png")
    }

    @Test
    fun sameEventAcrossThreeLifeSeeds_looksDistinct_andMoodColorMatrixDiffers() {
        val sameEvent = LifeEvent(
            id = "annual_family_finances_check",
            minAge = 18,
            maxAge = 75,
            tags = listOf("finance", "general"),
            text = "A neighborhood crossroads brings an unexpected money and career conversation.",
            choices = listOf(
                EventChoice("Invest carefully", statEffects = mapOf("money" to -2000), resultText = "Invested carefully."),
                EventChoice("Take a bold gamble", statEffects = mapOf("happiness" to -5), resultText = "Gambled boldly.")
            )
        )
        val spec1 = composeSceneSpec(sameEvent, StoryEventCategory.LIFE, "KE", age = 26, hasNpc = true, lifeSeed = 111L)
        val spec2 = composeSceneSpec(sameEvent, StoryEventCategory.LIFE, "KE", age = 26, hasNpc = true, lifeSeed = 2048L)
        val spec3 = composeSceneSpec(sameEvent, StoryEventCategory.LIFE, "KE", age = 26, hasNpc = true, lifeSeed = 99871L)

        // Different life seeds must produce at least two genuinely different settings for the same event
        assertTrue(
            "Same event across 3 seeds should diverge in setting cleanly: $spec1 / $spec2 / $spec3",
            setOf(spec1.setting, spec2.setting, spec3.setting).size >= 2
        )

        val bmp1 = StorySceneBitmapCache.getOrCreate(spec1, darkTheme = false, widthPx = 320, heightPx = 190).asAndroidBitmap()
        val bmp2 = StorySceneBitmapCache.getOrCreate(spec2, darkTheme = false, widthPx = 320, heightPx = 190).asAndroidBitmap()
        val bmp3 = StorySceneBitmapCache.getOrCreate(spec3, darkTheme = false, widthPx = 320, heightPx = 190).asAndroidBitmap()
        val diff12 = countDifferingPixels(bmp1, bmp2)
        val diff23 = countDifferingPixels(bmp2, bmp3)
        assertTrue("Rendered bitmaps for seed 1 vs seed 2 must differ noticeably ($diff12)", diff12 > 500)
        assertTrue("Rendered bitmaps for seed 2 vs seed 3 must differ noticeably ($diff23)", diff23 > 500)

        // Also check ColorMatrix mood filter modifies output pixels reliably
        val warmSpec = spec1.copy(mood = SceneMood.WARM_JOY)
        val fearSpec = spec1.copy(mood = SceneMood.COOL_FEAR)
        val warmBmp = StorySceneBitmapCache.getOrCreate(warmSpec, darkTheme = false, widthPx = 280, heightPx = 160).asAndroidBitmap()
        val fearBmp = StorySceneBitmapCache.getOrCreate(fearSpec, darkTheme = false, widthPx = 280, heightPx = 160).asAndroidBitmap()
        assertTrue("ColorMatrix mood grading must alter scene pixels", countDifferingPixels(warmBmp, fearBmp) > 800)

        composeRule.setContent {
            MaishaTheme(reducedMotion = true) {
                val tokens = MaishaKitTheme.tokens
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.canvas)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Same Event Under 3 Life Seeds (${sameEvent.id})",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkPrimary
                    )
                    listOf(
                        "Seed 111L · ${spec1.setting.name} · ${spec1.mood.name}" to spec1,
                        "Seed 2048L · ${spec2.setting.name} · ${spec2.mood.name}" to spec2,
                        "Seed 99871L · ${spec3.setting.name} · ${spec3.mood.name}" to spec3
                    ).forEach { (label, spec) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.inkSecondary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                            ) {
                                StorySceneComposedCanvas(spec = spec, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
        captureAllWindowsToPng("story_scenes_3_seeds_same_event.png")
    }

    @Test
    fun choiceTypeIcons_andResultCardZoomAndExpression_andLowTierStatic() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))

        // Unit verify all 6 ChoiceTypeIconKind mappings
        assertEquals(ChoiceTypeIconKind.MONEY, resolveChoiceTypeIconKind(EventChoice("Save cash", statEffects = mapOf("money" to 500), resultText = "Saved."), emptyList(), StoryEventCategory.LIFE))
        assertEquals(ChoiceTypeIconKind.RISK, resolveChoiceTypeIconKind(EventChoice("Gamble high stakes", resultText = "Risked.", triggersCrime = "theft"), emptyList(), StoryEventCategory.LIFE))
        assertEquals(ChoiceTypeIconKind.LOVE, resolveChoiceTypeIconKind(EventChoice("Ask partner on a date", resultText = "Loved.", spouseRelationshipEffect = 8), listOf("romance"), StoryEventCategory.RELATIONSHIP))
        assertEquals(ChoiceTypeIconKind.STUDY, resolveChoiceTypeIconKind(EventChoice("Hit the books", resultText = "Studied.", gpaEffect = 0.2f), listOf("education"), StoryEventCategory.EDUCATION))
        assertEquals(ChoiceTypeIconKind.WORK, resolveChoiceTypeIconKind(EventChoice("Lead project review", resultText = "Worked.", performanceEffect = 8), listOf("career"), StoryEventCategory.CAREER))
        assertEquals(ChoiceTypeIconKind.PEOPLE, resolveChoiceTypeIconKind(EventChoice("Catch up with friend", resultText = "Chatted.", relationshipEffect = 6), listOf("family"), StoryEventCategory.RELATIONSHIP))

        val event = LifeEvent(
            id = "office_choice_types_showcase",
            minAge = 20,
            maxAge = 65,
            tags = listOf("career"),
            text = "Quarterly review day arrives with four contrasting paths forward.",
            choices = listOf(
                EventChoice("Invest bonus savings", statEffects = mapOf("money" to 12_000, "happiness" to 8), resultText = "Savings bloom cleanly!"),
                EventChoice("Pull a late study & certification sprint", statEffects = mapOf("smarts" to 4), resultText = "Certified.", gpaEffect = 0.2f),
                EventChoice("Call partner to celebrate dinner", resultText = "Celebrated.", spouseRelationshipEffect = 10),
                EventChoice("Take risky shortcut", resultText = "Caught.", triggersCrime = "fraud")
            )
        )
        val character = TestFixtures.character(name = "Kato", age = 29, countryCode = "KE").copy(rngSeed = 42L)
        var tier by mutableStateOf(PerformanceTier.HIGH)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(performanceTier = tier, reducedMotion = false) {
                    EventDialogStyled(
                        event = event,
                        character = character,
                        playerAvatarConfig = character.avatarConfig,
                        playerAge = character.age,
                        onChoiceSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("choice_type_icon_0_money", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("choice_type_icon_1_study", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("choice_type_icon_2_love", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("choice_type_icon_3_risk", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithText("Invest bonus savings", substring = true).performClick()
        captureAllWindowsToPng("story_scenes_result_zoom_high_tier.png", advanceMs = 650L)

        composeRule.runOnUiThread { tier = PerformanceTier.LOW }
        captureAllWindowsToPng("story_scenes_result_low_tier_static.png", advanceMs = 200L)
        feedback.release()
    }

    private fun countDifferingPixels(a: Bitmap, b: Bitmap): Int {
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        var diffs = 0
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) diffs++
            }
        }
        return diffs
    }
}
