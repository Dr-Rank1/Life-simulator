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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.DeathCause
import com.maisha.game.domain.FamilyCrestResolver
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.share.ShareCardComposable
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.share.ShareCardTemplate
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.summary.LifeSummaryNumbers
import com.maisha.game.ui.summary.LifeSummaryScreen
import com.maisha.game.ui.summary.LifeSummaryUiState
import com.maisha.game.ui.theme.DarkMaishaKitTokens
import com.maisha.game.ui.theme.LightMaishaKitTokens
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.MemorialAndCreationPalettes
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.flowOf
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
class DetailPassVisualsV2Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05f) / (dark + 0.05f)
    }

    private fun captureWindowBitmap(advanceMs: Long = 0L): Bitmap {
        if (advanceMs > 0L) {
            composeRule.mainClock.advanceTimeBy(advanceMs)
        }
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val windows: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("NewApi")
                WindowInspector.getGlobalWindowViews().filter { it.visibility == View.VISIBLE && it.width > 0 && it.height > 0 }
            } else {
                listOf(decor)
            }
            val w = decor.width.coerceAtLeast(1)
            val h = decor.height.coerceAtLeast(1)
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            windows.forEach { win ->
                val loc = IntArray(2)
                win.getLocationOnScreen(loc)
                canvas.save()
                canvas.translate(loc[0].toFloat(), loc[1].toFloat())
                win.draw(canvas)
                canvas.restore()
            }
        }
        return bitmap
    }

    private fun captureToPng(fileName: String, advanceMs: Long = 220L) {
        val dir = File("build/screenshots/detail_pass_v2")
        if (!dir.exists()) dir.mkdirs()
        val bmp = captureWindowBitmap(advanceMs)
        FileOutputStream(File(dir, fileName)).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
    }

    @Test
    fun texturedSurfaceAndStampContrast_meetsWcagAaThreshold() {
        // Verify Stone surface ink contrast (Light & Dark), Wristband ink contrast, and Birth Stamp ink contrast
        val lightStoneRatio = contrastRatio(LightMaishaKitTokens.inkPrimary, MemorialAndCreationPalettes.StoneSurfaceLight)
        val darkStoneRatio = contrastRatio(DarkMaishaKitTokens.inkPrimary, MemorialAndCreationPalettes.StoneSurfaceDark)
        val wristbandRatio = contrastRatio(MemorialAndCreationPalettes.WristbandInk, MemorialAndCreationPalettes.WristbandTeal)
        val birthStampRatio = contrastRatio(MemorialAndCreationPalettes.BirthStampInk, LightMaishaKitTokens.surface)

        assertTrue("Light stone engraved text contrast=$lightStoneRatio < 4.5", lightStoneRatio >= 4.5f)
        assertTrue("Dark stone engraved text contrast=$darkStoneRatio < 4.5", darkStoneRatio >= 4.5f)
        assertTrue("Hospital wristband contrast=$wristbandRatio < 4.5", wristbandRatio >= 4.5f)
        assertTrue("Birth stamp ink contrast=$birthStampRatio < 4.5", birthStampRatio >= 4.5f)
    }

    @Test
    fun tombstoneVariants_causeAndAgeMossAndShareCards_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var causeMode by mutableIntStateOf(0) // 0=OLD_AGE fresh, 1=ACCIDENT young+4yr moss, 2=ILLNESS 24yr moss, 3=HEALTH_FAILURE 12yr moss, 4=Share TOMBSTONE, 5=Share DYNASTY
        var darkMode by mutableStateOf(false)

        val baseChar = TestFixtures.character(
            name = "Wanjiku Njoroge",
            age = 86,
            alive = false,
            countryCode = "KE",
            birthYear = 1940,
            generationNumber = 3,
            stats = Stats(health = 74, happiness = 88, smarts = 82, looks = 70, money = 340_000)
        )
        val shareData = ShareCardData(
            characterName = "Wanjiku Njoroge",
            avatarConfig = AvatarConfig.DEFAULT,
            birthYear = 1940,
            deathYear = 2026,
            ageAtDeath = 86,
            countryCode = "KE",
            deathCauseLabel = "Peaceful Passing",
            topStatLabel = "Happiness",
            topStatValue = 88,
            netWorthFormatted = "KES 340,000",
            careerHeadline = "Principal Architect (Lv. 5)",
            familySummary = "Married, 3 Children",
            achievementBadges = emptyList(),
            ribbon = LifeRibbon.SAINT,
            epitaph = "Walked in kindness, remembered in light.",
            legacyStamp = "GEN 3 MATRIARCH",
            generationNumber = 3,
            ancestryHistory = listOf(
                AncestryEntry(1, "Karanja Sr.", "KE", ageAtDeath = 80),
                AncestryEntry(2, "Nyambura K.", "KE", ageAtDeath = 77)
            ),
            crestSpec = FamilyCrestResolver.resolveForCharacter(baseChar),
            deathCause = DeathCause.OLD_AGE,
            yearsSinceDeath = 18
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    when (causeMode) {
                        in 0..3 -> {
                            val (cause, age, mossYears, label) = when (causeMode) {
                                0 -> listOf(DeathCause.OLD_AGE, 86, 0, "Peaceful Old Age")
                                1 -> listOf(DeathCause.ACCIDENT, 24, 4, "Sudden Accident")
                                2 -> listOf(DeathCause.ILLNESS, 58, 24, "Long Illness")
                                else -> listOf(DeathCause.HEALTH_FAILURE, 68, 12, "Heart Failure")
                            }
                            LifeSummaryScreen(
                                uiState = LifeSummaryUiState(
                                    isLoading = false,
                                    character = baseChar.copy(age = age as Int),
                                    deathCauseLabel = label as String,
                                    deathFlavorText = "Surrounded by memories of home.",
                                    epitaphText = "A flame that warmed every hearth.",
                                    legacyStamp = "GEN 3 · KE",
                                    netWorth = 340_000,
                                    careerRecap = "Principal Architect",
                                    childrenCount = 3,
                                    ribbon = LifeRibbon.SAINT,
                                    summaryNumbers = LifeSummaryNumbers(yearsLived = age, peakNetWorth = 380_000, jobsHeld = 2, childrenCount = 3, milestonesCount = 5, achievementsUnlocked = 4),
                                    deathCause = cause as DeathCause,
                                    yearsSinceDeath = mossYears as Int,
                                    isAdFree = true,
                                    shareCardData = shareData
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
                                onDismissShareError = {}
                            )
                        }
                        4 -> Box(modifier = Modifier.fillMaxSize().background(tokens.canvas).padding(16.dp)) {
                            ShareCardComposable(
                                data = shareData,
                                template = ShareCardTemplate.TOMBSTONE,
                                darkTheme = darkMode,
                                modifier = Modifier.width(340.dp)
                            )
                        }
                        else -> Box(modifier = Modifier.fillMaxSize().background(tokens.canvas).padding(16.dp)) {
                            ShareCardComposable(
                                data = shareData,
                                template = ShareCardTemplate.DYNASTY_TREE,
                                darkTheme = darkMode,
                                modifier = Modifier.width(340.dp)
                            )
                        }
                    }
                }
            }
        }

        // Capture all 4 cause-of-death + moss states across light/dark + share tombstones
        captureToPng("tombstone_old_age_fresh_light.png", advanceMs = 300L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("tombstone_old_age_fresh_dark.png", advanceMs = 150L)

        composeRule.runOnUiThread { causeMode = 1; darkMode = false }
        captureToPng("tombstone_young_accident_4yr_light.png", advanceMs = 150L)

        composeRule.runOnUiThread { causeMode = 2; darkMode = false }
        captureToPng("tombstone_illness_24yr_moss_light.png", advanceMs = 150L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("tombstone_illness_24yr_moss_dark.png", advanceMs = 150L)

        composeRule.runOnUiThread { causeMode = 3; darkMode = false }
        captureToPng("tombstone_health_failure_12yr_light.png", advanceMs = 150L)

        composeRule.runOnUiThread { causeMode = 4; darkMode = false }
        captureToPng("share_tombstone_light.png", advanceMs = 150L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("share_tombstone_dark.png", advanceMs = 150L)

        composeRule.runOnUiThread { causeMode = 5; darkMode = true }
        captureToPng("share_dynasty_crest_dark.png", advanceMs = 150L)
    }

    @Test
    fun slotCardsAndBirthCreation_polaroidCrestBandStampAndTraitFlip_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var showCreation by mutableStateOf(false)
        var darkMode by mutableStateOf(false)

        val slotsState = SlotPickerUiState(
            isLoading = false,
            slots = listOf(
                SlotSummary(
                    slotId = 0,
                    name = "Tariq Njoroge",
                    age = 29,
                    alive = true,
                    isEmpty = false,
                    countryCode = "KE",
                    avatarConfig = AvatarConfig.DEFAULT,
                    generationNumber = 3,
                    netWorth = 185_000,
                    jobTitle = "Civil Engineer",
                    isRetired = false,
                    lastSavedAtMillis = 1_700_000_000_000L
                ),
                SlotSummary(
                    slotId = 1,
                    name = "Amina Okello",
                    age = 81,
                    alive = false,
                    isEmpty = false,
                    countryCode = "GH",
                    avatarConfig = AvatarConfig.DEFAULT,
                    generationNumber = 2,
                    netWorth = 720_000,
                    jobTitle = "High Court Judge",
                    isRetired = true,
                    lastSavedAtMillis = 1_699_000_000_000L
                ),
                SlotSummary(
                    slotId = 2,
                    name = null,
                    age = null,
                    alive = null,
                    isEmpty = true
                ),
                SlotSummary(
                    slotId = 3,
                    name = null,
                    age = null,
                    alive = null,
                    isEmpty = false,
                    isCorrupted = true,
                    hasBackup = true,
                    backupName = "Recovered Hero",
                    backupAge = 44
                )
            )
        )

        val creationUi = CharacterCreationUiState(
            name = "Zuri Amani",
            selectedGender = Gender.FEMALE,
            selectedCountryCode = "KE",
            startingTraits = listOf("QUICK_LEARNER", "LUCKY"),
            traitRerollsRemaining = 1
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkMode) {
                    if (!showCreation) {
                        SlotPickerScreen(
                            uiState = slotsState,
                            onContinue = {},
                            onViewSummary = {},
                            onStartNewLife = {},
                            onConfirmOverwrite = {},
                            onDismissOverwrite = {},
                            onClearCorruptedSlot = {},
                            onConfirmClearCorrupted = {},
                            onDismissClearCorrupted = {},
                            onOpenSettings = {}
                        )
                    } else {
                        CharacterCreationScreen(
                            uiState = creationUi,
                            filteredCountries = CountryCatalog.all(),
                            onNameChange = {},
                            onGenderSelected = {},
                            onCountrySelected = {},
                            onCountrySearchChange = {},
                            onRandomName = {}
                        )
                    }
                }
            }
        }

        captureToPng("slots_polaroid_3states_light.png", advanceMs = 200L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("slots_polaroid_3states_dark.png", advanceMs = 150L)

        composeRule.runOnUiThread {
            showCreation = true
            darkMode = false
        }
        composeRule.onNodeWithText("BORN IN", substring = true).assertIsDisplayed()
        captureToPng("creation_birth_annc_light.png", advanceMs = 200L)

        // Tap trait card to flip and reveal description
        val quickName = context.getString(R.string.trait_quick_learner_name)
        composeRule.onNodeWithText(quickName).performScrollTo().performClick()
        composeRule.onNodeWithText(context.getString(R.string.creation_trait_tap_back)).assertIsDisplayed()
        captureToPng("creation_trait_flipped_light.png", advanceMs = 450L)

        composeRule.runOnUiThread { darkMode = true }
        captureToPng("creation_birth_annc_dark.png", advanceMs = 150L)
    }
}
