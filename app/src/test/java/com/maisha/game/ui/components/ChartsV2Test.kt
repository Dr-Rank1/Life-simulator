package com.maisha.game.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.TypicalCountryCurveCatalog
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.PortfolioAllocation
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.domain.MilestonePin
import com.maisha.game.domain.TestFixtures
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.kit.MaishaSparkline
import com.maisha.game.ui.summary.LifeCurveBeat
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
import kotlinx.collections.immutable.persistentListOf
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
@Config(sdk = [33], qualifiers = "w411dp-h915dp-xhdpi")
class ChartsV2Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureWindowBitmap(advanceMs: Long = 750L): Bitmap {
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
        val dir = File("build/screenshots/charts_v2").apply { mkdirs() }
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }

    private fun sampleSnapshots(years: Int): List<YearSnapshot> = (0 until years).map { age ->
        val nw = when {
            age < 18 -> age * 40
            age < 30 -> 800 + (age - 18) * 3_500
            age < 60 -> 42_800 + (age - 30) * 18_500
            else -> 597_800 + (age - 60) * 4_200
        }
        YearSnapshot(
            age = age,
            netWorth = nw,
            cash = (nw * 0.28f).toInt(),
            health = (95 - age / 3).coerceIn(30, 100),
            happiness = (78 - (age % 12)).coerceIn(40, 95),
            smarts = (65 + (age / 4)).coerceIn(40, 95)
        )
    }

    @Test
    fun typicalCountryCurveCatalog_loadsAndInterpolatesAll15Countries() {
        val context = appContext()
        val countries = listOf(
            "BR", "CA", "DE", "EG", "FR", "GB", "ID", "IN",
            "JP", "KE", "MX", "NG", "PH", "US", "ZA"
        )
        countries.forEach { code ->
            val curve = TypicalCountryCurveCatalog.curveForCountry(code, context)
            assertTrue("Expected checkpoints for $code", curve.size >= 6)
            assertEquals("Expected start at age 0 for $code", 0, curve.first().first)
            val midAge = TypicalCountryCurveCatalog.interpolateTypicalNetWorth(code, 35, context)
            assertTrue("Expected positive mid-life net worth for $code, was $midAge", midAge > 0)
            val interp = TypicalCountryCurveCatalog.interpolateTypicalNetWorth(code, 22, context)
            assertTrue("Interpolated value should stay non-negative for $code", interp >= 0)
            val series = TypicalCountryCurveCatalog.seriesForAges(code, listOf(0, 18, 35, 65), context)
            assertEquals(4, series.size)
        }
    }

    @Test
    fun netWorthHistoryChart_1_10_90_years_lightAndDark_plusScrubberAndTable() {
        val oneYear = sampleSnapshots(1)
        val tenYears = sampleSnapshots(10)
        val ninetyYears = sampleSnapshots(90)
        val pins = listOf(
            MilestonePin(age = 22, milestoneId = MilestoneEngine.ID_GRADUATED),
            MilestonePin(age = 35, milestoneId = MilestoneEngine.ID_FIRST_HOME),
            MilestonePin(age = 62, milestoneId = MilestoneEngine.ID_WEALTHY)
        )
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            MaishaTheme(
                darkTheme = darkTheme,
                reducedMotion = false,
                performanceTier = PerformanceTier.HIGH
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.testTag("nw_card_1yr")) {
                        NetWorthHistoryChartCard(
                            snapshots = oneYear,
                            currentAge = 0,
                            currentNetWorth = 0,
                            currentCash = 0,
                            countryCode = "US"
                        )
                    }
                    Box(modifier = Modifier.testTag("nw_card_10yr")) {
                        NetWorthHistoryChartCard(
                            snapshots = tenYears,
                            currentAge = 9,
                            currentNetWorth = tenYears.last().netWorth,
                            currentCash = tenYears.last().cash,
                            countryCode = "US"
                        )
                    }
                    Box(modifier = Modifier.testTag("nw_card_90yr")) {
                        NetWorthHistoryChartCard(
                            snapshots = ninetyYears,
                            currentAge = 89,
                            currentNetWorth = ninetyYears.last().netWorth,
                            currentCash = ninetyYears.last().cash,
                            countryCode = "US",
                            milestonePins = pins,
                            initialShowComparison = true
                        )
                    }
                }
            }
        }

        // Light mode capture showing 1 / 10 / 90 yr charts
        savePng(captureWindowBitmap(), "charts_nw_1_10_90_light.png")

        // Verify 1-sentence TalkBack summary on 90yr chart & toggle Typical comparison
        composeRule.onAllNodesWithContentDescription("Net worth grew", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Tap Typical comparison toggle inside 90yr card
        composeRule.onNode(
            hasTestTag("chart_compare_typical_toggle") and hasAnyAncestor(hasTestTag("nw_card_90yr"))
        ).performScrollTo().performClick()
        composeRule.onNode(
            hasTestTag("chart_compare_typical_toggle") and hasAnyAncestor(hasTestTag("nw_card_90yr"))
        ).performClick()

        // Verify Milestone pin detail card appears when pin selected
        composeRule.onAllNodesWithText("Age 35", substring = true).onFirst().performScrollTo().performClick()
        composeRule.onNode(
            hasTestTag("milestone_pin_card") and hasAnyAncestor(hasTestTag("nw_card_90yr")),
            useUnmergedTree = true
        ).performScrollTo().assertIsDisplayed()

        // Switch to Dark theme and capture
        darkTheme = true
        savePng(captureWindowBitmap(), "charts_nw_1_10_90_dark.png")

        // Toggle 90yr chart to accessible data table mode
        composeRule.onNode(
            hasTestTag("chart_table_toggle_net_worth") and hasAnyAncestor(hasTestTag("nw_card_90yr"))
        ).performScrollTo().performClick()
        composeRule.onNode(
            hasTestTag("chart_table_net_worth") and hasAnyAncestor(hasTestTag("nw_card_90yr"))
        ).assertIsDisplayed()
        savePng(captureWindowBitmap(), "charts_nw_90yr_table_dark.png")
    }

    @Test
    fun allocationDonutAndCashFlowWaterfall_lightAndDark_andTableToggles() {
        val context = appContext()
        val character = TestFixtures.character(
            name = "Amina",
            age = 38,
            countryCode = "KE",
            stats = Stats(money = 240_000, health = 85, happiness = 80, smarts = 78),
            assets = listOf(
                Asset(
                    id = "home_1",
                    catalogId = "villa",
                    type = AssetType.HOUSE,
                    name = "Kilimani House",
                    purchasePrice = 450_000,
                    currentValue = 520_000,
                    monthlyUpkeep = 1_000
                ),
                Asset(
                    id = "car_1",
                    catalogId = "suv",
                    type = AssetType.CAR,
                    name = "Family SUV",
                    purchasePrice = 95_000,
                    currentValue = 72_000,
                    monthlyUpkeep = 350
                )
            ),
            finance = com.maisha.game.data.model.PersonalFinanceState(
                portfolioAllocation = PortfolioAllocation(
                    indexEtfPercent = 50,
                    equitiesPercent = 25,
                    bondsPercent = 20,
                    venturePercent = 5
                )
            )
        ).copy(
            investmentPortfolioValue = 180_000,
            savingsBalance = 65_000
        )
        val netWorth = 1_077_000
        val cashFlow = AnnualCashFlow(
            salaryIncome = 320_000,
            rentalIncome = 60_000,
            investmentDividends = 24_000,
            grossIncome = 404_000,
            incomeTax = 88_000,
            livingCost = 110_000,
            mortgagePayments = 42_000,
            assetUpkeep = 16_000,
            totalDeductions = 256_000,
            netCashFlow = 148_000
        )
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            MaishaTheme(
                darkTheme = darkTheme,
                reducedMotion = false,
                performanceTier = PerformanceTier.HIGH
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AllocationDonutCard(
                        character = character,
                        netWorth = netWorth,
                        countryCode = character.countryCode
                    )
                    CashFlowWaterfallCard(
                        cashFlow = cashFlow,
                        countryCode = character.countryCode,
                        onOpenFullLedger = {}
                    )
                }
            }
        }

        savePng(captureWindowBitmap(), "charts_donut_waterfall_light.png")

        darkTheme = true
        savePng(captureWindowBitmap(), "charts_donut_waterfall_dark.png")

        // Verify TalkBack summary & table toggles on both charts
        darkTheme = false
        composeRule.onNodeWithTag("chart_table_toggle_donut").performClick()
        composeRule.onNodeWithTag("chart_table_donut").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_table_toggle_waterfall").performScrollTo().performClick()
        composeRule.onNodeWithTag("chart_table_waterfall").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText(context.getString(R.string.chart_table_col_category)) and hasAnyAncestor(hasTestTag("chart_table_waterfall"))
        ).assertIsDisplayed()
        savePng(captureWindowBitmap(), "charts_donut_waterfall_tables_light.png")
    }

    @Test
    fun lifeCurveBeat_scrubber_milestoneCard_tableToggle_andTalkBack() {
        val context = appContext()
        val curvePoints = (0..78 step 2).map { age ->
            LifeCurvePoint(
                age = age,
                health = (96 - age / 2).coerceIn(20, 100),
                happiness = (60 + ((age * 7) % 32)).coerceIn(30, 96),
                netWorth = if (age < 18) age * 120 else 2_500 + (age - 18) * 16_000,
                smarts = (60 + age / 5).coerceIn(40, 95)
            )
        }
        val pins = listOf(
            MilestonePin(age = 22, milestoneId = MilestoneEngine.ID_GRADUATED),
            MilestonePin(age = 40, milestoneId = MilestoneEngine.ID_FIRST_HOME),
            MilestonePin(age = 64, milestoneId = MilestoneEngine.ID_WEALTHY)
        )
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            MaishaTheme(
                darkTheme = darkTheme,
                reducedMotion = false,
                performanceTier = PerformanceTier.HIGH
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    LifeCurveBeat(
                        curvePoints = curvePoints,
                        milestonePins = pins,
                        countryCode = "KE",
                        hasRecordedSnapshots = true
                    )
                }
            }
        }

        // Assert 1-sentence TalkBack summary on Life Curve canvas
        composeRule.onNodeWithContentDescription("From age 0 to 78", substring = true)
            .assertIsDisplayed()

        // Swipe horizontally across LifeCurveCanvas to activate scrubber
        composeRule.onNodeWithTag("life_curve_canvas").performTouchInput {
            swipeRight()
        }
        composeRule.waitForIdle()
        val hintText = context.getString(R.string.chart_scrub_hint)
        val readoutNode = composeRule.onNodeWithTag("life_curve_scrub_readout")
        readoutNode.assertIsDisplayed()
        composeRule.onAllNodesWithText(hintText).let { nodes ->
            assertEquals(0, nodes.fetchSemanticsNodes().size)
        }

        // Select second milestone pin chip & check detail card
        composeRule.onAllNodesWithText("Age 40", substring = true).onFirst().performClick()
        composeRule.onNodeWithTag("life_curve_milestone_pin_card", useUnmergedTree = true).assertIsDisplayed()
        savePng(captureWindowBitmap(), "charts_life_curve_scrubbed_light.png")

        // Dark mode + View as table toggle
        darkTheme = true
        composeRule.onNodeWithTag("chart_table_toggle_life_curve").performClick()
        composeRule.onNodeWithTag("chart_table_life_curve").assertIsDisplayed()
        savePng(captureWindowBitmap(), "charts_life_curve_table_dark.png")
    }

    @Test
    fun maishaSparkline_lowTierAndReducedMotion_rendersWithoutAnimationLoop() {
        val values = persistentListOf(12f, 18f, 15f, 29f, 44f, 41f, 68f, 92f)
        composeRule.setContent {
            MaishaTheme(
                darkTheme = false,
                reducedMotion = true,
                performanceTier = PerformanceTier.LOW
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MaishaSparkline(
                        values = values,
                        tone = Tone.POSITIVE,
                        modifier = Modifier.fillMaxWidth(),
                        height = 28.dp,
                        contentDescriptionText = "Cash sparkline steady growth"
                    )
                    MaishaSparkline(
                        values = persistentListOf(90f, 80f, 65f, 52f, 40f),
                        tone = Tone.DANGER,
                        modifier = Modifier.fillMaxWidth(),
                        height = 28.dp,
                        contentDescriptionText = "Debt sparkline"
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Cash sparkline steady growth").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Debt sparkline").assertIsDisplayed()
        savePng(captureWindowBitmap(advanceMs = 0L), "charts_sparkline_low_tier.png")
    }
}
