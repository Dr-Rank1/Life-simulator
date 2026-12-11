package com.maisha.game.ui.legacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.ProvenanceEntry
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.FamilyCrestResolver
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.FamilyPerksSheet
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.SelectedAssetDetailSheet
import com.maisha.game.ui.main.WillEditorDialog
import com.maisha.game.ui.share.ShareCardComposable
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.share.ShareCardTemplate
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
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
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class LegacyUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun founderFixture(): Character = TestFixtures.character(
        name = "Amina Kariuki",
        age = 27,
        countryCode = "KE",
        stats = Stats(health = 90, happiness = 82, smarts = 84, looks = 78, money = 240_000)
    ).copy(
        birthYear = 1999,
        generationNumber = 1,
        traits = listOf("QUICK_LEARNER", "PEACEMAKER")
    )

    private fun sixGenDynastyFixture(): Character {
        val ancestors = listOf(
            AncestryEntry(1, "Bram Van Dijk", "GB", listOf("CA"), 78, "Peaceful sleep", 1880, 1958, 1_450_000, 1_100_000, 4, "Harbor Engineer", listOf("FRUGAL", "RESILIENT"), "BUILDER", 1, 1),
            AncestryEntry(2, "Clara Van Dijk", "CA", emptyList(), 84, "Old age", 1906, 1990, 2_900_000, 2_250_000, 3, "Surgeon", listOf("PERFECTIONIST", "QUICK_LEARNER"), "ACADEMIC", 2, 1),
            AncestryEntry(3, "Lucas Van Dijk", "CA", listOf("US"), 93, "Calm rest", 1932, 2025, 4_200_000, 3_600_000, 6, "Architect", listOf("AMBITIOUS", "LOYAL"), "FAMILY_ANCHOR", 2, 2),
            AncestryEntry(4, "Maya Van Dijk", "US", emptyList(), 79, "Heart rest", 1958, 2037, 8_800_000, 7_400_000, 2, "Foundry Director", listOf("SMOOTH_TALKER", "LUCKY"), "LOADED", 3, 2),
            AncestryEntry(5, "Noah Van Dijk", "US", emptyList(), 86, "Peaceful old age", 1982, 2068, 6_400_000, 5_900_000, 3, "University Dean", listOf("BOOKWORM", "PEACEMAKER"), "SAINT", 3, 2)
        )
        return TestFixtures.character(
            name = "Zuri Van Dijk",
            age = 38,
            countryCode = "US",
            stats = Stats(health = 88, happiness = 86, smarts = 91, looks = 80, money = 1_850_000),
            assets = listOf(
                Asset(
                    id = "astrolabe",
                    catalogId = "heirloom_astronomer_astrolabe",
                    type = AssetType.HEIRLOOM,
                    name = "Brass Sundial Astrolabe",
                    purchasePrice = 95_000,
                    currentValue = 320_000,
                    condition = 100,
                    monthlyUpkeep = 0,
                    isHeirloom = true,
                    generationAcquired = 1,
                    provenance = listOf(
                        ProvenanceEntry(1, "Bram Van Dijk", 1904, "GB", "Acquired in harbor estate"),
                        ProvenanceEntry(4, "Maya Van Dijk", 2002, "US", "Inherited family heirloom"),
                        ProvenanceEntry(6, "Zuri Van Dijk", 2068, "US", "Preserved in House Vault")
                    )
                ),
                Asset(
                    id = "estate_farm",
                    catalogId = "land_heritage_farm",
                    type = AssetType.LAND,
                    name = "Heritage Family Homestead",
                    purchasePrice = 600_000,
                    currentValue = 1_450_000,
                    condition = 96,
                    monthlyUpkeep = 800,
                    generationAcquired = 2,
                    isFamilyEstate = true,
                    familyHistoryNote = "Cleared by Gen 2 and deeded permanently to heirs.",
                    provenance = listOf(
                        ProvenanceEntry(2, "Clara Van Dijk", 1941, "CA", "Designated as family estate"),
                        ProvenanceEntry(6, "Zuri Van Dijk", 2068, "US", "Stewarded family estate")
                    )
                )
            )
        ).copy(
            birthYear = 2030,
            generationNumber = 6,
            ancestryHistory = ancestors,
            traits = listOf("QUICK_LEARNER", "LUCKY")
        )
    }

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

        val dir = File("build/screenshots/legacy_deepening").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName must be non-empty", file.length() > 4096L)
    }

    @Test
    fun hallOfGenerations_1GenAnd6Gen_lightAndDark_fontScale13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var activeChar by mutableStateOf(founderFixture())
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    AncestryScreen(
                        character = activeChar,
                        onBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("House Kariuki").assertIsDisplayed()
        captureWindowToPng("hall_1_gen_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("hall_1_gen_dark_f13.png")

        composeRule.runOnUiThread {
            activeChar = sixGenDynastyFixture()
            darkMode = false
        }
        composeRule.onNodeWithText("House Dijk", substring = true).assertIsDisplayed()
        captureWindowToPng("hall_6_gen_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("hall_6_gen_dark_f13.png")
    }

    @Test
    fun familyCrestTombstoneAndDynastyShareCards_lightAndDark() {
        val dynastyChar = sixGenDynastyFixture()
        val crest = FamilyCrestResolver.resolveForCharacter(dynastyChar)
        val data = ShareCardData(
            characterName = dynastyChar.name,
            avatarConfig = AvatarConfig.DEFAULT,
            birthYear = 2030,
            deathYear = 2112,
            ageAtDeath = 82,
            countryCode = "US",
            deathCauseLabel = "Passed away peacefully in old age",
            topStatLabel = "Smarts",
            topStatValue = 91,
            netWorthFormatted = "$ 3.6M",
            careerHeadline = "Architect · Level 6",
            familySummary = "3 children across 6 generations",
            achievementBadges = emptyList(),
            ribbon = LifeRibbon.LOADED,
            epitaph = "Built a house whose foundations outlasted storms.",
            legacyStamp = "DYNASTY TORCHBEARER",
            generationNumber = 6,
            ancestryHistory = dynastyChar.ancestryHistory,
            crestSpec = crest
        )
        var template by mutableStateOf(ShareCardTemplate.TOMBSTONE)
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            MaishaTheme(darkTheme = darkMode) {
                ShareCardComposable(
                    data = data,
                    template = template,
                    darkTheme = darkMode,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        composeRule.onNodeWithText(dynastyChar.name).assertIsDisplayed()
        captureWindowToPng("share_tombstone_crest_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("share_tombstone_crest_dark.png")

        composeRule.runOnUiThread {
            template = ShareCardTemplate.DYNASTY_TREE
            darkMode = false
        }
        composeRule.onNodeWithText(dynastyChar.name).assertIsDisplayed()
        captureWindowToPng("share_dynasty_crest_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("share_dynasty_crest_dark.png")
    }

    @Test
    fun willEditorAndFamilyPerksSheetAndHeirloomSheet_lightAndDark_fontScale13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val dynastyChar = sixGenDynastyFixture()
        val heirs = listOf(
            Person("c1", "Kofi Dijk", RelationType.CHILD, Gender.MALE, 26, true),
            Person("c2", "Amara Dijk", RelationType.CHILD, Gender.FEMALE, 23, true)
        )
        val snapshot = LegacyPerksSnapshot(
            legacyPoints = 220,
            lifetimePointsEarned = 380,
            unlockedPerkIds = setOf(FamilyPerkCatalog.ID_OLD_MONEY, FamilyPerkCatalog.ID_ESTATE_STEWARDS),
            activePerkIds = listOf(FamilyPerkCatalog.ID_OLD_MONEY, FamilyPerkCatalog.ID_ESTATE_STEWARDS),
            maxGenerationsSustained = 6
        )

        var mode by mutableStateOf("WILL")
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaishaKitTheme.tokens.canvas)
                            .padding(12.dp)
                    ) {
                        when (mode) {
                            "WILL" -> WillEditorDialog(
                                beneficiaries = heirs,
                                initialWill = mapOf("c1" to 80, "c2" to 0, "__CHARITY__" to 20),
                                netWorth = 4_800_000,
                                countryCode = "US",
                                activePerkIds = dynastyChar.activeFamilyPerkIds,
                                preservedAssetsCount = 2,
                                onDismiss = {},
                                onSave = {},
                                onClear = {}
                            )
                            "PERKS" -> FamilyPerksSheet(
                                snapshot = snapshot,
                                onUnlockPerk = {},
                                onToggleActivePerk = {},
                                onDismiss = {}
                            )
                            else -> SelectedAssetDetailSheet(
                                asset = dynastyChar.assets.first(),
                                character = dynastyChar,
                                financeEngine = FinanceEngine(),
                                onPayMortgage = {},
                                onPrepayMortgagePrincipal = { _, _ -> },
                                onServiceAsset = {},
                                onRequestRenovate = {},
                                onRequestEvict = {},
                                onRequestRentOut = {},
                                onRequestRepair = {},
                                onPerformLeisure = {},
                                onSellAsset = {},
                                onDesignateFamilyEstate = {},
                                onDismiss = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("Civic Charity Bequest", substring = true).assertIsDisplayed()
        captureWindowToPng("will_editor_charity_tax_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("will_editor_charity_tax_dark_f13.png")

        composeRule.runOnUiThread {
            mode = "PERKS"
            darkMode = false
        }
        composeRule.onNodeWithText("Old Money Cushion").assertIsDisplayed()
        captureWindowToPng("family_perks_sheet_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("family_perks_sheet_dark_f13.png")

        composeRule.runOnUiThread {
            mode = "HEIRLOOM"
            darkMode = false
        }
        composeRule.onNodeWithText("Generational Provenance").assertIsDisplayed()
        captureWindowToPng("heirloom_detail_provenance_light_f13.png")
    }
}
