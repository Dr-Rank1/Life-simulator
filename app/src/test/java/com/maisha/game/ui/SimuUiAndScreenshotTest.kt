package com.maisha.game.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.TestFixtures
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.main.SimuApp
import com.maisha.game.ui.main.SimuSheet
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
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
class SimuUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(400L)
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
                    val saveCount = canvas.save()
                    canvas.translate(location[0].toFloat(), location[1].toFloat())
                    winView.draw(canvas)
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    private fun sampleAdultUiState(year: Int, eraKey: String): LifeUiState {
        val character = TestFixtures.character(
            name = "Zuri Ochieng",
            age = 27,
            birthYear = year - 27,
            countryCode = "KE",
            stats = Stats(health = 82, happiness = 76, smarts = 80, looks = 72, money = 145_000),
            career = CareerState(),
            finance = PersonalFinanceState(countryInstrumentBalance = 60_000, mobileOverdraftUsed = 2_000),
            socialMedia = SocialMediaState(hasAccount = true, followers = 3_400, dramaActive = true)
        ).copy(
            worldState = WorldState(
                activeEraTitleKey = eraKey,
                recentHeadlines = listOf(
                    WorldHeadline(
                        id = "simu_h1",
                        year = year,
                        category = WorldCategory.TECH_ERA,
                        headlineKey = if (year < 2008) "world_h_global_feature_phones" else "world_h_global_smartphones",
                        detailKey = if (year < 2008) "world_d_global_feature_phones" else "world_d_global_smartphones"
                    )
                )
            )
        )
        return LifeUiState(
            character = character,
            isLoading = false,
            tipsLoaded = true,
            projectedCashFlow = AnnualCashFlow(grossIncome = 420_000, livingCost = 180_000, netCashFlow = 240_000)
        )
    }

    @Test
    fun simuSmartphoneHome_lightMode_font13_360dp() {
        val uiState = sampleAdultUiState(year = 2025, eraKey = "world_era_smartphone_rush")
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = false) {
                    SimuSheet(uiState = uiState, onDismiss = {})
                }
            }
        }
        composeRule.onNodeWithText("Smart OS").assertIsDisplayed()
        composeRule.onNodeWithText("M-Pesa").assertIsDisplayed()
        captureAllWindowsToPng("simu_home_smartphone_light_font13_360dp.png")
    }

    @Test
    fun simuFeaturePhoneHome_darkMode_font13_360dp() {
        val uiState = sampleAdultUiState(year = 2002, eraKey = "world_era_feature_phones")
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = true) {
                    SimuSheet(uiState = uiState, onDismiss = {})
                }
            }
        }
        composeRule.onNodeWithText("Classic Keypad").assertIsDisplayed()
        captureAllWindowsToPng("simu_home_featurephone_dark_font13_360dp.png")
    }

    @Test
    fun simuBankApp_lightMode_font13_360dp() {
        val uiState = sampleAdultUiState(year = 2025, eraKey = "world_era_smartphone_rush")
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = false) {
                    SimuSheet(
                        uiState = uiState,
                        onDismiss = {},
                        initialApp = SimuApp.BANK
                    )
                }
            }
        }
        composeRule.onNodeWithText("M-Pesa Wallet").assertIsDisplayed()
        captureAllWindowsToPng("simu_bank_app_light_font13_360dp.png")
    }
}
