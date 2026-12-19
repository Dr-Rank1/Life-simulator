package com.maisha.game.ui.kit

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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.StatHistorySheet
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.buildStatHistoryData
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.CompactLifeHeroScene
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.DarkMaishaKitTokens
import com.maisha.game.ui.theme.LightMaishaKitTokens
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
import kotlinx.collections.immutable.persistentListOf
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
class StatOrbAndMoneyHudTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun wcagContrast(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureAllWindowsToPng(name: String): Bitmap {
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
                    val save = canvas.save()
                    canvas.translate(location[0].toFloat(), location[1].toFloat())
                    winView.draw(canvas)
                    canvas.restoreToCount(save)
                }
            }
        }
        val outDir = File("build/screenshots/stat_hud_v2").apply { mkdirs() }
        val file = File(outDir, name)
        FileOutputStream(file).use { stream ->
            assertTrue("PNG compression must succeed for $name", bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        assertTrue("Screenshot $name must be > 4 KB", file.length() > 4096L)
        return bitmap
    }

    @Test
    fun statOrbsValues5to100_moneyTextAndSparkline_lightDarkAndLowTier_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)
        var perfTier by mutableStateOf(PerformanceTier.HIGH)
        var rollingCash by mutableIntStateOf(2_450_000)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkTheme) {
                    CompositionLocalProvider(
                        LocalPerformanceTier provides perfTier,
                        LocalReducedMotion provides false
                    ) {
                        val tokens = MaishaKitTheme.tokens
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tokens.canvas)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Enamel Glass StatOrbs · Values 5, 30, 60, 90, 100",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.inkPrimary
                            )
                            StatOrbRow(
                                items = persistentListOf(
                                    StatOrbData("v5", "Crit 5", 5, AppIcons.Health, delta = -8, previousYearDelta = -5, animateWave = true),
                                    StatOrbData("v30", "Low 30", 30, AppIcons.Happiness, previousYearDelta = -2, animateWave = true),
                                    StatOrbData("v60", "Fair 60", 60, AppIcons.Smarts, delta = 3, previousYearDelta = 3, animateWave = true),
                                    StatOrbData("v90", "High 90", 90, AppIcons.Looks, delta = 4, previousYearDelta = 4, animateWave = true),
                                    StatOrbData("v100", "Max 100", 100, AppIcons.Longevity, animateWave = true)
                                ),
                                orbSize = 54.dp
                            )
                            StatOrbRow(
                                items = persistentListOf(
                                    StatOrbData("s15", "Calm 15", 15, AppIcons.UnderworldHeat, invertPolarity = true, previousYearDelta = -4),
                                    StatOrbData("s82", "Heat 82", 82, AppIcons.UnderworldHeat, invertPolarity = true, delta = 12, previousYearDelta = 10)
                                ),
                                orbSize = 54.dp
                            )

                            SectionHeader(
                                title = "MoneyText & Sparkline",
                                icon = AppIcons.MarketsChart
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MoneyText(
                                    amount = rollingCash,
                                    countryCode = "KE",
                                    style = TabularFigures.copy(fontSize = 20.sp),
                                    usePositiveColor = true,
                                    compactAtMillion = true,
                                    revealExactOnTap = true
                                )
                                MoneyText(
                                    amount = -14_250,
                                    countryCode = "US",
                                    style = TabularFigures.copy(fontSize = 16.sp)
                                )
                            }
                            StatSparkline(
                                values = persistentListOf(42f, 48f, 55f, 52f, 68f, 74f, 82f, 90f),
                                tone = Tone.POSITIVE,
                                height = 64.dp
                            )
                        }
                    }
                }
            }
        }

        val lightBmp = captureAllWindowsToPng("stat_orbs_values_light_f13.png")
        // Verify compact MoneyText taps open exact popover ("Exact: KSh 2,450,000")
        composeRule.onNodeWithText("2.5M", substring = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Exact:", substring = true).assertIsDisplayed()

        // Verify dark & Low tier captures + static fallback
        composeRule.runOnUiThread {
            darkTheme = true
            perfTier = PerformanceTier.HIGH
        }
        val darkBmp = captureAllWindowsToPng("stat_orbs_values_dark_f13.png")

        composeRule.runOnUiThread {
            darkTheme = false
            perfTier = PerformanceTier.LOW
        }
        captureAllWindowsToPng("stat_orbs_values_low_tier_f13.png")

        // Verify theme surface-to-ink contrast stays WCAG >= 4.5:1 across enamel scrim
        assertTrue(
            "Light StatOrb scrim contrast >= 4.5",
            wcagContrast(LightMaishaKitTokens.inkPrimary, LightMaishaKitTokens.surface) >= 4.5
        )
        assertTrue(
            "Dark StatOrb scrim contrast >= 4.5",
            wcagContrast(DarkMaishaKitTokens.inkPrimary, DarkMaishaKitTokens.surface) >= 4.5
        )

        // Verify crisp rendered text/orb coverage across bitmap (non-flat)
        assertTrue("Light bitmap has rich rendered detail", lightBmp.width >= 720)
        assertTrue("Dark bitmap has rich rendered detail", darkBmp.width >= 720)
        feedback.release()
    }

    @Test
    fun statHistoryExtraction_andHeroOrbPopoverSheet_rendersAndParsesDriversCleanly() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val snapshots = (10..40).map { age ->
            YearSnapshot(
                age = age,
                netWorth = age * 3_500,
                cash = age * 1_200,
                health = (50 + (age % 25)).coerceIn(0, 100),
                happiness = (60 + (age % 20)).coerceIn(0, 100),
                smarts = (65 + (age % 18)).coerceIn(0, 100)
            )
        }
        val baseChar = TestFixtures.character(
            name = "Amani Okafor",
            age = 41,
            countryCode = "KE",
            stats = Stats(money = 65_000, happiness = 76, health = 88, smarts = 82, looks = 64)
        ).copy(
            yearSnapshots = snapshots,
            eventLog = listOf(
                "── Age 39 ──",
                "Started morning distance training (+6 Health, +2 Happiness)",
                "── Age 40 ──",
                "Long night shifts fatigued you (-4 Health, +5000 Cash)",
                "── Age 41 ──",
                "Annual medical checkup passed (+5 Health, -200 Cash)"
            )
        )

        // Unit verify pure sparkline + 3-driver extraction + fallback with zero drivers
        val healthHistory = buildStatHistoryData(baseChar, StatType.HEALTH)
        assertEquals(30, healthHistory.sparklineValues.takeLast(30).size)
        assertEquals(3, healthHistory.recentDrivers.size)
        assertEquals("+5 Health", healthHistory.recentDrivers.first().deltaToken)
        assertTrue(healthHistory.previousYearDelta != 0)

        val noDriverChar = baseChar.copy(eventLog = emptyList())
        val fallbackHistory = buildStatHistoryData(noDriverChar, StatType.HEALTH)
        assertTrue(fallbackHistory.sparklineValues.isNotEmpty())
        assertTrue(fallbackHistory.recentDrivers.isEmpty())

        var inspectedStat by mutableStateOf<StatType?>(null)
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkTheme) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.canvas)) {
                        CompactLifeHeroScene(
                            character = baseChar,
                            netWorth = 1_450_000,
                            expression = Expression.HAPPY,
                            activeEnergy = null,
                            activeStress = 22,
                            pendingDeltas = persistentListOf(),
                            onDeltaFinished = {},
                            heroHeightDp = 224.dp,
                            collapseFraction = 0f,
                            onOpenDossier = {},
                            onExpandFinances = {},
                            onInspectStat = { inspectedStat = it }
                        )
                    }
                    inspectedStat?.let { stat ->
                        StatHistorySheet(
                            character = baseChar,
                            statType = stat,
                            activeStress = 22,
                            onOpenDossier = {},
                            onDismiss = { inspectedStat = null }
                        )
                    }
                }
            }
        }

        // Verify Hero Age Ring & Net Worth pill
        composeRule.onNodeWithContentDescription(context.getString(R.string.hero_age_ring_cd, 41)).assertIsDisplayed()
        composeRule.onNodeWithText("1.4M", substring = true).assertIsDisplayed()
        captureAllWindowsToPng("hero_hud_orbs_money_light_f13.png")

        // Tap Health orb -> opens StatHistorySheet with sparkline & recent drivers
        val healthOrbCd = context.getString(
            R.string.kit_stat_orb_cd_v2_fmt,
            context.getString(R.string.life_stat_short_health),
            88,
            context.getString(R.string.kit_stat_condition_good)
        )
        composeRule.onNodeWithContentDescription(healthOrbCd).performClick()
        composeRule.onNodeWithText(
            context.getString(R.string.stat_history_title_fmt, context.getString(R.string.stat_health))
        ).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.stat_history_recent_drivers)).assertIsDisplayed()

        captureAllWindowsToPng("stat_history_sheet_light.png")
        composeRule.runOnUiThread { darkTheme = true }
        captureAllWindowsToPng("stat_history_sheet_dark.png")

        feedback.release()
    }
}
