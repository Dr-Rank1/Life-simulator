package com.maisha.game.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.events.EventRepository
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.ui.main.EventDialog
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaFontFamily
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.util.LocaleManager
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import org.junit.After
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
class MultilingualScriptScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val originalLocale: Locale = Locale.getDefault()

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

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

    private fun renderSettingsForLocale(
        languageTag: String,
        expectedTitle: String,
        expectedDirection: LayoutDirection,
        expectedFontFamily: FontFamily,
        screenshotName: String
    ) {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val targetLocale = Locale.forLanguageTag(languageTag)
        Locale.setDefault(targetLocale)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
        val localizedContext = baseContext.createConfigurationContext(config)
        var capturedDirection: LayoutDirection? = null
        var capturedFontFamily: FontFamily? = null

        composeRule.setContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides composeRule.activity,
                LocalContext provides localizedContext,
                LocalConfiguration provides config
            ) {
                MaishaTheme {
                    capturedDirection = LocalLayoutDirection.current
                    capturedFontFamily = LocalMaishaFontFamily.current
                    SettingsScreen(
                        uiState = SettingsUiState(language = LocaleManager.normalizeLanguageCode(languageTag)),
                        onBack = {},
                        onSoundChanged = {},
                        onHapticsChanged = {},
                        onNotificationsChanged = {},
                        onLanguageSelected = {},
                        onResetAllDataRequested = {},
                        onConfirmResetAllData = {},
                        onDismissResetConfirm = {},
                        onFlagFallbackChanged = {},
                        onPerformanceTierSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals("Unexpected layout direction for $languageTag", expectedDirection, capturedDirection)
        assertEquals("Unexpected script font family for $languageTag", expectedFontFamily, capturedFontFamily)
        assertEquals(expectedTitle, localizedContext.getString(R.string.settings_screen_title))
        composeRule.onNodeWithText(expectedTitle).assertIsDisplayed()
        captureAllWindowsToPng(screenshotName)
    }

    @Test
    fun arabicRtl_usesRtlDirectionAndSystemSansSerif() {
        renderSettingsForLocale(
            languageTag = "ar",
            expectedTitle = "الإعدادات",
            expectedDirection = LayoutDirection.Rtl,
            expectedFontFamily = FontFamily.SansSerif,
            screenshotName = "multilingual_arabic_rtl_settings_360dp.png"
        )
    }

    @Test
    fun devanagariHindi_usesSansSerifFallbackAndRendersCleanly() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val hiLocale = Locale.forLanguageTag("hi")
        val hiConfig = Configuration(baseContext.resources.configuration).apply { setLocale(hiLocale) }
        val expectedTitle = baseContext.createConfigurationContext(hiConfig).getString(R.string.settings_screen_title)
        renderSettingsForLocale(
            languageTag = "hi",
            expectedTitle = expectedTitle,
            expectedDirection = LayoutDirection.Ltr,
            expectedFontFamily = FontFamily.SansSerif,
            screenshotName = "multilingual_devanagari_hi_settings_360dp.png"
        )
    }

    @Test
    fun japanese_usesSansSerifFallbackAndRendersCleanly() {
        renderSettingsForLocale(
            languageTag = "ja",
            expectedTitle = "設定",
            expectedDirection = LayoutDirection.Ltr,
            expectedFontFamily = FontFamily.SansSerif,
            screenshotName = "multilingual_japanese_ja_settings_360dp.png"
        )
    }

    @Test
    fun germanLatin_usesFredokaAndLtr() {
        renderSettingsForLocale(
            languageTag = "de",
            expectedTitle = "Einstellungen",
            expectedDirection = LayoutDirection.Ltr,
            expectedFontFamily = MaishaFontFamily,
            screenshotName = "multilingual_german_latin_settings_360dp.png"
        )
    }

    @Test
    fun indonesianAndFilipino_resolveStarterResourcesCleanly() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val idConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("id"))
        }
        val idTitle = baseContext.createConfigurationContext(idConfig).getString(R.string.settings_screen_title)
        assertEquals("Pengaturan", idTitle)

        renderSettingsForLocale(
            languageTag = "fil",
            expectedTitle = "Mga Setting",
            expectedDirection = LayoutDirection.Ltr,
            expectedFontFamily = MaishaFontFamily,
            screenshotName = "multilingual_filipino_latin_settings_360dp.png"
        )
    }

    @Test
    fun swahiliEventDialog_rendersLocalizedOverlayCard() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val swLocale = Locale.forLanguageTag("sw")
        Locale.setDefault(swLocale)
        val config = Configuration(baseContext.resources.configuration).apply { setLocale(swLocale) }
        val localizedContext = baseContext.createConfigurationContext(config)
        val repo = EventRepository(baseContext, FinanceEngine())
        val kenyanChild = TestFixtures.character(age = 4, countryCode = "KE")
        val localizedEvent = repo.findLocalizedById("starting_school", LocaleManager.LANG_SW, kenyanChild)!!

        composeRule.setContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides composeRule.activity,
                LocalContext provides localizedContext,
                LocalConfiguration provides config
            ) {
                MaishaTheme {
                    EventDialog(
                        event = localizedEvent,
                        character = kenyanChild,
                        onChoiceSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Punga mkono kwa ujasiri").assertIsDisplayed()
        captureAllWindowsToPng("multilingual_sw_story_card_360dp.png")
    }
}
