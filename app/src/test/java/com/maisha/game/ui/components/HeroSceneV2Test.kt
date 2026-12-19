package com.maisha.game.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Expression
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.HeroSeason
import com.maisha.game.ui.theme.HeroTimeOfDay
import com.maisha.game.ui.theme.HeroWeather
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.VegetationStyle
import java.io.File
import java.io.FileOutputStream
import kotlin.system.measureNanoTime
import kotlinx.coroutines.flow.flowOf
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
@Config(sdk = [33], qualifiers = "w720dp-h920dp-xhdpi")
class HeroSceneV2Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun climateVegetationAndWeather_deterministicAcrossAll15Countries() {
        val countries = CountryCatalog.all().map { it.code }
        assertEquals(15, countries.size)
        countries.forEach { code ->
            val veg = HeroScenePalettes.vegetationFor(code)
            val skyline = HeroScenePalettes.skylineFor(code)
            assertTrue("$code veg", veg in VegetationStyle.entries)
            assertNotNullOrBlank(skyline.name)
        }

        // Equatorial countries strictly alternate between DRY and WET
        val keSeasons = (0..5).map { age -> HeroScenePalettes.seasonFor("KE", age) }.toSet()
        assertEquals(setOf(HeroSeason.DRY, HeroSeason.WET), keSeasons)
        val brSeasons = (0..5).map { age -> HeroScenePalettes.seasonFor("BR", age) }.toSet()
        assertEquals(setOf(HeroSeason.DRY, HeroSeason.WET), brSeasons)

        // Non-equatorial temperate countries cycle through all 4 seasons
        val jpSeasons = (0..7).map { age -> HeroScenePalettes.seasonFor("JP", age) }.toSet()
        assertEquals(setOf(HeroSeason.SPRING, HeroSeason.SUMMER, HeroSeason.AUTUMN, HeroSeason.WINTER), jpSeasons)

        // Weather overlays include Rain, Snow, Dust Haze, Heat Shimmer, Clear
        assertEquals(HeroWeather.RAIN, HeroScenePalettes.weatherFor("KE", HeroSeason.WET, 22, false))
        assertEquals(HeroWeather.DUST_HAZE, HeroScenePalettes.weatherFor("KE", HeroSeason.DRY, 22, false))
        assertEquals(HeroWeather.SNOW, HeroScenePalettes.weatherFor("JP", HeroSeason.WINTER, 22, false))
        assertEquals(HeroWeather.CLEAR, HeroScenePalettes.weatherFor("JP", HeroSeason.SPRING, 22, true))

        // Low health introduces soft radial vignette & desaturation, plus portrait ambient tint shift
        val healthyPalette = HeroScenePalettes.resolve(
            timeOfDay = HeroTimeOfDay.NOON,
            season = HeroSeason.SUMMER,
            darkTheme = false,
            vegetation = VegetationStyle.ACACIA_SAVANNA,
            health = 95
        )
        val lowHealthPalette = HeroScenePalettes.resolve(
            timeOfDay = HeroTimeOfDay.NOON,
            season = HeroSeason.SUMMER,
            darkTheme = false,
            vegetation = VegetationStyle.ACACIA_SAVANNA,
            health = 15
        )
        assertEquals(0f, healthyPalette.lowHealthVignette.alpha, 0.001f)
        assertTrue(lowHealthPalette.lowHealthVignette.alpha > 0.15f)
        assertNotEquals(healthyPalette.ambientPortraitTint, lowHealthPalette.ambientPortraitTint)
    }

    @Test
    fun allStagesTwoCountriesFourSeasonsDayNightLightDarkLowTier_andFrameBudget() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(appContext, flowOf(false), flowOf(false))
        var mode by mutableStateOf(SheetMode.STAGES_TWO_COUNTRIES)
        var darkTheme by mutableStateOf(false)
        var perfTier by mutableStateOf(PerformanceTier.HIGH)
        var scrollCollapse by mutableFloatStateOf(0f)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme, performanceTier = perfTier) {
                    val tokens = MaishaKitTheme.tokens
                    when (mode) {
                        SheetMode.STAGES_TWO_COUNTRIES -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.canvas)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StageBackdropType.entries.forEach { stage ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("KE", "JP").forEach { cc ->
                                            HeroStageTile(
                                                stageType = stage,
                                                countryCode = cc,
                                                label = "$stage · $cc",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(136.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SheetMode.SEASONS_WEATHER_AND_STATES -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.canvas)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStageTile(
                                        stageType = StageBackdropType.CAREER_SKYLINE,
                                        countryCode = "JP",
                                        label = "JP · SPRING · RAIN",
                                        seasonOverride = HeroSeason.SPRING,
                                        weatherOverride = HeroWeather.RAIN,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                    HeroStageTile(
                                        stageType = StageBackdropType.CAREER_SKYLINE,
                                        countryCode = "US",
                                        label = "US · SUMMER · SHIMMER",
                                        seasonOverride = HeroSeason.SUMMER,
                                        weatherOverride = HeroWeather.HEAT_SHIMMER,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStageTile(
                                        stageType = StageBackdropType.ELDERHOOD,
                                        countryCode = "GB",
                                        label = "GB · AUTUMN · GOLDEN",
                                        seasonOverride = HeroSeason.AUTUMN,
                                        timeOfDayOverride = HeroTimeOfDay.GOLDEN_HOUR,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                    HeroStageTile(
                                        stageType = StageBackdropType.SCHOOL_CAMPUS,
                                        countryCode = "CA",
                                        label = "CA · WINTER · SNOW",
                                        seasonOverride = HeroSeason.WINTER,
                                        weatherOverride = HeroWeather.SNOW,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStageTile(
                                        stageType = StageBackdropType.CAREER_SKYLINE,
                                        countryCode = "KE",
                                        label = "KE · DAYLIGHT NOON",
                                        seasonOverride = HeroSeason.DRY,
                                        timeOfDayOverride = HeroTimeOfDay.NOON,
                                        weatherOverride = HeroWeather.DUST_HAZE,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                    HeroStageTile(
                                        stageType = StageBackdropType.CAREER_SKYLINE,
                                        countryCode = "KE",
                                        label = "KE · NIGHT SKY",
                                        seasonOverride = HeroSeason.WET,
                                        timeOfDayOverride = HeroTimeOfDay.NIGHT,
                                        weatherOverride = HeroWeather.RAIN,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStageTile(
                                        stageType = StageBackdropType.INFANCY_CHILDHOOD,
                                        countryCode = "EG",
                                        label = "EG · LOW HEALTH VIGNETTE",
                                        health = 16,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                    HeroStageTile(
                                        stageType = StageBackdropType.CAREER_SKYLINE,
                                        countryCode = "BR",
                                        label = "BR · SCROLL COLLAPSE 60%",
                                        scrollCollapseFraction = scrollCollapse,
                                        modifier = Modifier.weight(1f).height(148.dp)
                                    )
                                }
                            }
                        }
                        SheetMode.SINGLE_BENCHMARK_SCENE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            ) {
                                StageBackdropCanvas(
                                    stageType = StageBackdropType.CAREER_SKYLINE,
                                    countryCode = "KE",
                                    age = 30,
                                    health = 90,
                                    scrollCollapseFraction = scrollCollapse,
                                    darkTheme = darkTheme,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        val outDir = File("build/screenshots/hero_scenes").apply { mkdirs() }

        // 1. All 6 stages x 2 countries (KE & JP) in Light & Dark + LOW tier
        for ((dark, tier, fileName) in listOf(
            Triple(false, PerformanceTier.HIGH, "hero_stages_ke_jp_light.png"),
            Triple(true, PerformanceTier.HIGH, "hero_stages_ke_jp_dark.png"),
            Triple(false, PerformanceTier.LOW, "hero_stages_ke_jp_low_tier.png")
        )) {
            composeRule.runOnUiThread {
                mode = SheetMode.STAGES_TWO_COUNTRIES
                darkTheme = dark
                perfTier = tier
            }
            val bmp = captureRootBitmap(minW = 1440, minH = 1840)
            val file = File(outDir, fileName)
            FileOutputStream(file).use { assertTrue(bmp.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            assertTrue("$fileName must be > 8 KB", file.length() > 8192L)
        }

        // 2. Seasons, Weather, Day vs Night, Low Health Vignette & Scroll Collapse
        composeRule.runOnUiThread {
            mode = SheetMode.SEASONS_WEATHER_AND_STATES
            darkTheme = false
            perfTier = PerformanceTier.HIGH
            scrollCollapse = 0.6f
        }
        val seasonsBmp = captureRootBitmap(minW = 1440, minH = 1840)
        FileOutputStream(File(outDir, "hero_seasons_weather_states.png")).use {
            assertTrue(seasonsBmp.compress(Bitmap.CompressFormat.PNG, 100, it))
        }

        // 3. Cached-layer frame draw latency benchmark (< 1.5ms GPU / fast cached bitmap composite)
        // Plus verify zero cache rebuilds across Compose scroll collapse updates.
        HeroBackdropBitmapCache.clear()
        composeRule.runOnUiThread {
            mode = SheetMode.SINGLE_BENCHMARK_SCENE
            darkTheme = false
            perfTier = PerformanceTier.HIGH
            scrollCollapse = 0f
        }
        composeRule.waitForIdle()
        val cacheCountAfterFirstRender = HeroBackdropBitmapCache.size()
        assertEquals("Single benchmark scene should populate exactly 1 cached layer entry", 1, cacheCountAfterFirstRender)

        repeat(20) { idx ->
            composeRule.runOnUiThread { scrollCollapse = (idx % 10) / 10f }
            composeRule.waitForIdle()
        }
        assertEquals(
            "Scroll collapse updates must hit cached layers with zero rebuilds",
            cacheCountAfterFirstRender,
            HeroBackdropBitmapCache.size()
        )

        HeroBackdropBitmapCache.clear()
        val benchKey = HeroSceneBitmapKey(
            stageType = StageBackdropType.CAREER_SKYLINE,
            countryCode = "KE",
            season = HeroSeason.DRY,
            timeOfDay = HeroTimeOfDay.NOON,
            weather = HeroWeather.DUST_HAZE,
            darkTheme = false,
            lowHealthBucket = 10,
            staticTier = false,
            widthPx = 720,
            heightPx = 380
        )
        val coldNs = measureNanoTime {
            HeroBackdropBitmapCache.getOrCreate(benchKey, density = 2f, layoutDirection = LayoutDirection.Ltr)
        }
        val cachedLayers = HeroBackdropBitmapCache.getOrCreate(benchKey, density = 2f, layoutDirection = LayoutDirection.Ltr)
        val benchTarget = Bitmap.createBitmap(720, 380, Bitmap.Config.ARGB_8888).asImageBitmap()
        // Warm pass before timing
        compositeCachedHeroLayers(cachedLayers, benchTarget, 720, 380, density = 2f, layoutDirection = LayoutDirection.Ltr)

        val warmDrawTimesMs = mutableListOf<Double>()
        repeat(25) {
            val ns = measureNanoTime {
                compositeCachedHeroLayers(cachedLayers, benchTarget, 720, 380, density = 2f, layoutDirection = LayoutDirection.Ltr)
            }
            warmDrawTimesMs += ns / 1_000_000.0
        }
        val sorted = warmDrawTimesMs.sorted()
        val medianMs = sorted[sorted.size / 2]
        val p95Ms = sorted[(sorted.size * 0.95).toInt().coerceAtMost(sorted.lastIndex)]
        val coldMs = coldNs / 1_000_000.0
        println("HERO_SCENE_V2_BENCH coldMs=${"%.3f".format(coldMs)} warmMedianMs=${"%.3f".format(medianMs)} warmP95Ms=${"%.3f".format(p95Ms)}")
        assertTrue(
            "Expected cached HeroScene redraw median <= 3.0ms on Robolectric SW canvas (< 1.5ms GPU target), got $medianMs ms",
            medianMs <= 3.0
        )
        assertTrue("Cached redraw should be faster than cold layer build ($coldMs ms vs $medianMs ms)", medianMs < coldMs)

        feedback.release()
    }

    @androidx.compose.runtime.Composable
    private fun HeroStageTile(
        stageType: StageBackdropType,
        countryCode: String,
        label: String,
        modifier: Modifier = Modifier,
        health: Int = 92,
        scrollCollapseFraction: Float = 0f,
        seasonOverride: HeroSeason? = null,
        timeOfDayOverride: HeroTimeOfDay? = null,
        weatherOverride: HeroWeather? = null
    ) {
        val tokens = MaishaKitTheme.tokens
        val ambientTint = heroAmbientPortraitTint(
            stageType = stageType,
            countryCode = countryCode,
            age = 24,
            health = health,
            darkTheme = tokens.isDark,
            timeOfDayOverride = timeOfDayOverride,
            seasonOverride = seasonOverride
        )
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, tokens.hairline, RoundedCornerShape(14.dp))
        ) {
            StageBackdropCanvas(
                stageType = stageType,
                countryCode = countryCode,
                age = 24,
                health = health,
                scrollCollapseFraction = scrollCollapseFraction,
                seasonOverride = seasonOverride,
                timeOfDayOverride = timeOfDayOverride,
                weatherOverride = weatherOverride,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp)
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surface.copy(alpha = 0.85f))
                    .border(1.5.dp, tokens.brand.accent, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                PersonAvatar(
                    avatarConfig = AvatarConfig.DEFAULT,
                    size = 44,
                    age = 24,
                    expression = Expression.HAPPY,
                    forPlayerCharacter = true,
                    hideFromAccessibility = true,
                    ambientTint = ambientTint
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.surface.copy(alpha = 0.86f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
            }
        }
    }

    private enum class SheetMode {
        STAGES_TWO_COUNTRIES,
        SEASONS_WEATHER_AND_STATES,
        SINGLE_BENCHMARK_SCENE
    }

    private fun assertNotNullOrBlank(value: String?) {
        assertTrue(!value.isNullOrBlank())
    }

    private fun captureRootBitmap(minW: Int, minH: Int): Bitmap {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val w = view.width.coerceAtLeast(minW)
            val h = view.height.coerceAtLeast(minH)
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            if (view.visibility == View.VISIBLE) {
                view.draw(canvas)
            }
        }
        return bitmap
    }
}
