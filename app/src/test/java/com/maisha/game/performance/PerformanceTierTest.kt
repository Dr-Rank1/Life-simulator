package com.maisha.game.performance

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class PerformanceTierTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun evaluator_handlesLowRamHardwareSlowFramesAndManualOverrides() {
        val sixGib = 6L * 1024L * 1024L * 1024L
        val threeGib = 3L * 1024L * 1024L * 1024L

        assertEquals(
            PerformanceTier.HIGH,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.AUTO,
                isLowRamDevice = false,
                totalRamBytes = sixGib,
                slowFrameDetected = false
            )
        )
        assertEquals(
            PerformanceTier.LOW,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.AUTO,
                isLowRamDevice = true,
                totalRamBytes = sixGib,
                slowFrameDetected = false
            )
        )
        assertEquals(
            PerformanceTier.LOW,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.AUTO,
                isLowRamDevice = false,
                totalRamBytes = threeGib,
                slowFrameDetected = false
            )
        )
        assertEquals(
            PerformanceTier.LOW,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.AUTO,
                isLowRamDevice = false,
                totalRamBytes = PerformanceTierEvaluator.LOW_RAM_THRESHOLD_BYTES,
                slowFrameDetected = false
            )
        )
        assertEquals(
            PerformanceTier.LOW,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.AUTO,
                isLowRamDevice = false,
                totalRamBytes = sixGib,
                slowFrameDetected = true
            )
        )
        assertEquals(
            PerformanceTier.HIGH,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.HIGH,
                isLowRamDevice = true,
                totalRamBytes = threeGib,
                slowFrameDetected = true
            )
        )
        assertEquals(
            PerformanceTier.LOW,
            PerformanceTierEvaluator.evaluate(
                setting = PerformanceTierSetting.BATTERY_SAVER,
                isLowRamDevice = false,
                totalRamBytes = sixGib,
                slowFrameDetected = false
            )
        )
    }

    @Test
    fun evaluator_exceedsJankBudgetRequiresMinimumSamplesAndThresholdCount() {
        val mostlySmooth = List(20) { if (it < 4) 30.0 else 12.0 }
        assertFalse(PerformanceTierEvaluator.exceedsJankBudget(mostlySmooth))

        val tooShort = List(8) { 40.0 }
        assertFalse(PerformanceTierEvaluator.exceedsJankBudget(tooShort))

        val jankyWindow = List(16) { if (it < 6) 28.0 else 14.0 }
        assertTrue(PerformanceTierEvaluator.exceedsJankBudget(jankyWindow))
    }

    @Test
    fun monitor_recordsSlowFramesAndTransitionsTierInAutoMode() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setPerformanceTierSetting(PerformanceTierSetting.AUTO)
        val monitor = PerformanceTierMonitor(context, repo)

        // Ensure smooth frames keep or establish expected hardware baseline
        repeat(12) { monitor.recordFrameDurationMs(12.0) }
        repeat(8) { monitor.recordFrameDurationMs(32.0) }

        val expected = PerformanceTierEvaluator.evaluate(
            setting = PerformanceTierSetting.AUTO,
            isLowRamDevice = monitor.hardwareSignals.isLowRamDevice,
            totalRamBytes = monitor.hardwareSignals.totalRamBytes,
            slowFrameDetected = true
        )
        assertEquals(PerformanceTier.LOW, expected)

        repeat(40) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (monitor.resolvedTier.value == PerformanceTier.LOW) return@repeat
            delay(25)
        }
        assertEquals(PerformanceTier.LOW, monitor.resolvedTier.value)
        repo.resetToDefaults()
    }

    @Test
    fun settingsRepository_persistsPerformanceTierSetting() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.resetToDefaults()
        assertEquals(PerformanceTierSetting.AUTO, repo.performanceTierSetting.first())

        repo.setPerformanceTierSetting(PerformanceTierSetting.BATTERY_SAVER)
        assertEquals(PerformanceTierSetting.BATTERY_SAVER, repo.performanceTierSetting.first())

        repo.setPerformanceTierSetting(PerformanceTierSetting.HIGH)
        assertEquals(PerformanceTierSetting.HIGH, repo.performanceTierSetting.first())

        repo.resetToDefaults()
        assertEquals(PerformanceTierSetting.AUTO, repo.performanceTierSetting.first())
    }

    @Test
    fun settingsScreen_visualQualitySectionSwitchesModesWith48dpTargets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var selectedSetting: PerformanceTierSetting? = null

        composeRule.setContent {
            MaishaTheme(performanceTier = PerformanceTier.LOW) {
                SettingsScreen(
                    uiState = SettingsUiState(
                        performanceTierSetting = PerformanceTierSetting.AUTO,
                        resolvedPerformanceTier = PerformanceTier.LOW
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
                    onPerformanceTierSelected = { selectedSetting = it }
                )
            }
        }

        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        val visualQualityTitle = context.getString(R.string.settings_visual_quality_title)
        val autoLabel = context.getString(R.string.settings_visual_quality_auto)
        val highLabel = context.getString(R.string.settings_visual_quality_high)
        val batteryLabel = context.getString(R.string.settings_visual_quality_battery_saver)
        val activeLow = context.getString(R.string.settings_visual_quality_active_low)

        composeRule.onNodeWithText(visualQualityTitle).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(appearanceTitle).assertIsDisplayed()
        composeRule.onNodeWithText(activeLow).performScrollTo().assertIsDisplayed()

        listOf(autoLabel, highLabel, batteryLabel).forEach { label ->
            val node = composeRule.onNodeWithText(label).performScrollTo()
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(
                "Visual quality chip '$label' height ${bounds.bottom - bounds.top} must be >= 48.dp",
                (bounds.bottom - bounds.top) >= 48.dp - 1.dp
            )
        }

        composeRule.onNodeWithText(batteryLabel).performScrollTo().performClick()
        assertEquals(PerformanceTierSetting.BATTERY_SAVER, selectedSetting)
    }
}
