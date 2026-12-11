package com.maisha.game.ui.main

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CatalogAsset
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.data.model.computeCharacterNetWorth
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.AllocationDonutCard
import com.maisha.game.ui.components.CashFlowWaterfallCard
import com.maisha.game.ui.components.CountryFinanceSheet
import com.maisha.game.ui.components.CreditScoreGaugeCard
import com.maisha.game.ui.components.MortgageConfiguratorSheet
import com.maisha.game.ui.components.MyPlaceDioramaCard
import com.maisha.game.ui.components.NetWorthHistoryChartCard
import com.maisha.game.ui.components.WealthShopAssetCard
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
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
class AssetsRedesignUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val financeEngine = FinanceEngine()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun testUiState(character: Character): LifeUiState = LifeUiState(
        character = character,
        netWorth = computeCharacterNetWorth(character),
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf(
            "assets_markets_tip",
            "family_dating_tip",
            "family_detail_tip",
            "leisure_tip"
        )
    )

    private fun minorFixture(): Character = TestFixtures.character(
        name = "Tunde Adebayo",
        age = 11,
        countryCode = "NG",
        stats = Stats(health = 92, happiness = 88, smarts = 74, looks = 78, money = 25_000),
        finance = PersonalFinanceState(creditScore = 650, juniorTrustBalance = 14_000)
    ).copy(
        yearSnapshots = (5..11).map { age ->
            YearSnapshot(age = age, netWorth = age * 3_500, cash = age * 2_000, health = 92, happiness = 88, smarts = 70 + age)
        }
    )

    private fun renterFixture(): Character = TestFixtures.character(
        name = "Wanjiku Njoroge",
        age = 24,
        countryCode = "KE",
        stats = Stats(health = 86, happiness = 80, smarts = 82, looks = 76, money = 85_000),
        career = CareerState(currentJob = TestFixtures.job(id = "analyst", title = "Data Analyst", baseSalary = 780_000)),
        finance = PersonalFinanceState(
            creditScore = 695,
            countryInstrumentId = "sacco_chama_ke",
            countryInstrumentBalance = 120_000
        )
    ).copy(
        savingsBalance = 140_000,
        investmentPortfolioValue = 95_000,
        yearSnapshots = (18..24).map { age ->
            YearSnapshot(age = age, netWorth = 40_000 + (age - 18) * 65_000, cash = 50_000, health = 86, happiness = 80, smarts = 82)
        }
    )

    private fun homeownerMortgageFixture(): Character = TestFixtures.character(
        name = "Jordan Carter",
        age = 35,
        countryCode = "US",
        stats = Stats(health = 84, happiness = 79, smarts = 88, looks = 75, money = 42_000),
        career = CareerState(currentJob = TestFixtures.job(id = "eng", title = "Senior Engineer", baseSalary = 165_000)),
        assets = listOf(
            Asset(
                id = "house_mortgaged",
                catalogId = "house_suburban",
                type = AssetType.HOUSE,
                name = "Suburban House — Oak St",
                purchasePrice = 360_000,
                currentValue = 410_000,
                condition = 89,
                monthlyUpkeep = 420,
                mortgageBalance = 245_000,
                annualMortgagePayment = 22_400,
                mortgageInterestRate = 0.065
            ),
            Asset(
                id = "car_commute",
                catalogId = "car_sedan_used",
                type = AssetType.CAR,
                name = "Used Sedan",
                purchasePrice = 18_000,
                currentValue = 14_500,
                condition = 82,
                monthlyUpkeep = 160
            )
        ),
        finance = PersonalFinanceState(
            creditScore = 762,
            onTimePaymentStreak = 7,
            countryInstrumentId = "retirement_401k_us",
            countryInstrumentBalance = 58_000
        )
    ).copy(
        savingsBalance = 24_000,
        investmentPortfolioValue = 78_000,
        yearSnapshots = (26..35).map { age ->
            val yr = age - 26
            YearSnapshot(
                age = age,
                netWorth = 25_000 + yr * 32_000,
                cash = 18_000 + yr * 2_400,
                health = 85,
                happiness = 79,
                smarts = 88
            )
        }
    )

    private fun wealthyYachtJetFixture(): Character = TestFixtures.character(
        name = "Olivia Bennett",
        age = 54,
        countryCode = "GB",
        stats = Stats(health = 81, happiness = 91, smarts = 93, looks = 80, money = 4_200_000),
        career = CareerState(currentJob = TestFixtures.job(id = "exec", title = "Managing Director", baseSalary = 680_000)),
        economicState = EconomicState(climate = EconomicClimate.BOOM, marketModifier = 1.12f),
        assets = listOf(
            Asset(
                id = "house_estate",
                catalogId = "house_family",
                type = AssetType.HOUSE,
                name = "Family Estate — Chelsea",
                purchasePrice = 3_300_000,
                currentValue = 4_600_000,
                condition = 96,
                renovationLevel = 3,
                monthlyUpkeep = 5_500,
                mortgageBalance = 0,
                annualMortgagePayment = 0
            ),
            Asset(
                id = "car_luxury",
                catalogId = "car_new",
                type = AssetType.CAR,
                name = "Grand Tourer",
                purchasePrice = 95_000,
                currentValue = 82_000,
                condition = 94,
                monthlyUpkeep = 900
            ),
            Asset(
                id = "boat_mega",
                catalogId = "boat_yacht",
                type = AssetType.BOAT,
                name = "Luxury Yacht",
                purchasePrice = 3_300_000,
                currentValue = 3_150_000,
                condition = 92,
                monthlyUpkeep = 22_000
            ),
            Asset(
                id = "jet_exec",
                catalogId = "jet_private",
                type = AssetType.PRIVATE_JET,
                name = "Private Jet",
                purchasePrice = 22_000_000,
                currentValue = 21_400_000,
                condition = 95,
                monthlyUpkeep = 120_000
            )
        ),
        finance = PersonalFinanceState(
            creditScore = 832,
            onTimePaymentStreak = 18,
            countryInstrumentId = "stocks_isa_gb",
            countryInstrumentBalance = 980_000
        )
    ).copy(
        savingsBalance = 2_400_000,
        investmentPortfolioValue = 14_500_000,
        yearSnapshots = (18..54).map { age ->
            val t = age - 18
            val wealth = (12_000L + t.toLong() * t * 34_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            YearSnapshot(age = age, netWorth = wealth, cash = 200_000 + t * 55_000, health = 82, happiness = 90, smarts = 92)
        }
    )

    private fun bankruptFixture(): Character = TestFixtures.character(
        name = "Marcus Cole",
        age = 40,
        countryCode = "US",
        stats = Stats(health = 62, happiness = 38, smarts = 71, looks = 65, money = 120),
        economicState = EconomicState(climate = EconomicClimate.RECESSION, marketModifier = 0.85f),
        education = EducationState(studentLoanBalance = 48_000),
        finance = PersonalFinanceState(
            creditScore = 340,
            missedPaymentsCount = 4,
            yearsSinceBankruptcy = 2,
            countryInstrumentBalance = 0
        )
    ).copy(
        yearSnapshots = (25..40).map { age ->
            val nw = if (age < 37) (age - 24) * 11_000 else 130_000 - (age - 36) * 58_000
            YearSnapshot(age = age, netWorth = nw, cash = if (age >= 38) 120 else 9_000, health = 62, happiness = 38, smarts = 71)
        }
    )

    private fun captureWindowToPng(fileName: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(250L)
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

        val dir = File("build/screenshots/assets_redesign").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    private fun renderAssetsFixture(
        character: Character,
        prefix: String,
        expectedNodeText: String
    ) {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    AssetsScreen(
                        character = character,
                        netWorth = computeCharacterNetWorth(character),
                        uiState = testUiState(character),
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
            }
        }

        composeRule.onAllNodesWithText(expectedNodeText, substring = true).onFirst().assertIsDisplayed()
        captureWindowToPng("${prefix}_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("${prefix}_dark_f13.png")
    }

    @Test
    fun minorFixture_showsJuniorTrustAndLocksAdultHoldings_lightAndDark_font13() {
        renderAssetsFixture(
            character = minorFixture(),
            prefix = "assets_minor",
            expectedNodeText = "Adult Holdings Locked (<18)"
        )
    }

    @Test
    fun renterFixture_showsEmptyDioramaAndCountryWallet_lightAndDark_font13() {
        renderAssetsFixture(
            character = renterFixture(),
            prefix = "assets_renter",
            expectedNodeText = "Rented Apartment"
        )
    }

    @Test
    fun homeownerWithMortgageFixture_lightAndDark_font13() {
        renderAssetsFixture(
            character = homeownerMortgageFixture(),
            prefix = "assets_homeowner",
            expectedNodeText = "Mortgaged"
        )
    }

    @Test
    fun wealthyYachtAndJetFixture_interactiveTapOpensAssetSheet_lightAndDark_font13() {
        val wealthy = wealthyYachtJetFixture()
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    AssetsScreen(
                        character = wealthy,
                        netWorth = computeCharacterNetWorth(wealthy),
                        uiState = testUiState(wealthy),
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
            }
        }

        composeRule.onNodeWithText("Mortgage paid", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_wealthy_yacht_jet_light_f13.png")

        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_wealthy_yacht_jet_dark_f13.png")

        // Tap the Luxury Yacht chip inside My Place -> opens SelectedAssetDetailSheet
        composeRule.runOnUiThread { darkMode = false }
        val yachtChip = composeRule.onAllNodesWithText("Luxury Yacht", substring = true).onFirst()
        val bounds = yachtChip.getUnclippedBoundsInRoot()
        assertTrue("My Place chip >= 48dp touch height", (bounds.bottom - bounds.top) >= 48.dp)
        yachtChip.performClick()

        composeRule.onNodeWithText("Yacht day", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_diorama_selected_yacht_light_f13.png")
    }

    @Test
    fun bankruptFixture_lightAndDark_font13() {
        renderAssetsFixture(
            character = bankruptFixture(),
            prefix = "assets_bankrupt",
            expectedNodeText = "Credit Recovery Active"
        )
    }

    @Test
    fun netWorthLineChart_oneTenAndNinetyYears_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        val oneYear = listOf(YearSnapshot(age = 21, netWorth = 14_500, cash = 8_000, health = 90, happiness = 82, smarts = 78))
        val tenYears = (21..30).map { age ->
            val yr = age - 20
            YearSnapshot(age = age, netWorth = 12_000 + yr * 28_000, cash = 15_000, health = 88, happiness = 80, smarts = 82)
        }
        val ninetyYears = (1..90).map { age ->
            val nw = when {
                age < 22 -> age * 2_500
                age < 65 -> 55_000 + (age - 22) * 42_000 - if (age in 44..47) 180_000 else 0
                else -> 1_860_000 - (age - 65) * 24_000
            }
            YearSnapshot(age = age, netWorth = nw, cash = 80_000, health = 80, happiness = 78, smarts = 84)
        }

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NetWorthHistoryChartCard(
                            snapshots = oneYear,
                            currentAge = 21,
                            currentNetWorth = 14_500,
                            currentCash = 8_000,
                            countryCode = "US"
                        )
                        NetWorthHistoryChartCard(
                            snapshots = tenYears,
                            currentAge = 30,
                            currentNetWorth = tenYears.last().netWorth,
                            currentCash = 15_000,
                            countryCode = "US"
                        )
                        NetWorthHistoryChartCard(
                            snapshots = ninetyYears,
                            currentAge = 90,
                            currentNetWorth = ninetyYears.last().netWorth,
                            currentCash = 80_000,
                            countryCode = "US"
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Age 21 baseline", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("10 yrs recorded", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_networth_1_10_yr_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_networth_1_10_yr_dark_f13.png")

        composeRule.runOnUiThread { darkMode = false }
        composeRule.onNodeWithText("Age 90", substring = true).performScrollTo().assertIsDisplayed()
        captureWindowToPng("assets_networth_90yr_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_networth_90yr_dark_f13.png")
    }

    @Test
    fun financialDashboards_donutWaterfallGaugeAndDiorama_lightAndDark_font13() {
        val homeowner = homeownerMortgageFixture()
        val cashFlow = financeEngine.computeAnnualCashFlow(homeowner)
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AllocationDonutCard(
                            character = homeowner,
                            netWorth = computeCharacterNetWorth(homeowner),
                            countryCode = homeowner.countryCode
                        )
                        CashFlowWaterfallCard(
                            cashFlow = cashFlow,
                            countryCode = homeowner.countryCode,
                            onOpenFullLedger = {}
                        )
                        CreditScoreGaugeCard(
                            character = homeowner,
                            financeEngine = financeEngine
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Wealth Allocation").assertIsDisplayed()
        composeRule.onNodeWithText("Cash-Flow Waterfall").assertIsDisplayed()
        captureWindowToPng("assets_donut_waterfall_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_donut_waterfall_dark_f13.png")

        composeRule.runOnUiThread { darkMode = false }
        composeRule.onNodeWithText("Missed payments", substring = true).performScrollTo().assertIsDisplayed()
        captureWindowToPng("assets_credit_gauge_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_credit_gauge_dark_f13.png")
    }

    @Test
    fun shopAffordabilityMortgageSliderAndCountryWallet_interactive_lightAndDark_font13() {
        val character = homeownerMortgageFixture().copy(stats = Stats(health = 85, happiness = 82, smarts = 88, money = 120_000))
        val catalogHouse = CatalogAsset(
            id = "house_suburban",
            type = AssetType.HOUSE,
            name = "Suburban House — Maple Drive",
            purchasePrice = 1_600_000, // scales to $400,000 in US
            monthlyUpkeep = 2_000
        )
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        var showMortgageSheet by mutableStateOf(false)
        var signedTerms: Pair<Int, Int>? = null

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Box(modifier = Modifier.fillMaxSize().background(tokens.canvas).padding(12.dp)) {
                        WealthShopAssetCard(
                            item = catalogHouse,
                            character = character,
                            financeEngine = financeEngine,
                            onBuyCash = {},
                            onConfigureMortgage = { showMortgageSheet = true }
                        )
                        if (showMortgageSheet) {
                            MortgageConfiguratorSheet(
                                item = catalogHouse,
                                character = character,
                                financeEngine = financeEngine,
                                onConfirmMortgage = { downPct, termYears ->
                                    signedTerms = downPct to termYears
                                    showMortgageSheet = false
                                },
                                onDismiss = { showMortgageSheet = false }
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("You can afford this in about", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_shop_affordability_light_f13.png")

        val mortgageBtn = composeRule.onNodeWithText("Mortgage")
        val btnBounds = mortgageBtn.getUnclippedBoundsInRoot()
        assertTrue("Mortgage button >= 48dp", (btnBounds.bottom - btnBounds.top) >= 48.dp)
        mortgageBtn.performClick()

        composeRule.onNodeWithText("Configure Mortgage").assertIsDisplayed()
        composeRule.onNodeWithText("Estimated APR:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Yearly Instalment:", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_mortgage_slider_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_mortgage_slider_dark_f13.png")

        composeRule.onNodeWithText("Sign Mortgage", substring = true).performClick()
        assertEquals(20 to 30, signedTerms)
    }

    @Test
    fun countryWalletSheet_genericStylingNoLogos_lightAndDark_font13() {
        val keChar = renterFixture()
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.canvas)) {
                        CountryFinanceSheet(
                            character = keChar,
                            onDeposit = {},
                            onWithdraw = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("SACCO / Chama", substring = true).assertIsDisplayed()
        captureWindowToPng("assets_country_wallet_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("assets_country_wallet_dark_f13.png")
    }
}
