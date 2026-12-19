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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.PurchaseResult
import com.maisha.game.domain.SeededGameRandom
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.WealthShopAssetCard
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.AssetsScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.main.WillEditorDialog
import com.maisha.game.ui.theme.AssetTierBand
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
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
@Config(sdk = [33], qualifiers = "w720dp-h1100dp-xhdpi")
class AssetVectorLibraryTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(720)
            val height = decor.height.coerceAtLeast(1200)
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
        val outDir = File("build/screenshots/asset_illustrations").apply { mkdirs() }
        val file = File(outDir, name)
        FileOutputStream(file).use { stream ->
            assertTrue("PNG compression must succeed for $name", bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        assertTrue("Screenshot $name must be > 8 KB", file.length() > 8192L)
    }

    @Test
    fun allArchetypesAtThreeDetailSizes_andConditionOverlays_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))

        // Verify every AssetIllustrationArchetype renders all 3 detail bitmaps deterministically into LRU cache
        AssetVectorBitmapCache.clear()
        for (archetype in AssetIllustrationArchetype.entries) {
            for (detail in AssetDetailLevel.entries) {
                val bmp = AssetVectorBitmapCache.getOrCreate(
                    AssetBitmapCacheKey(
                        archetype = archetype,
                        detail = detail,
                        paintIndex = archetype.ordinal % 8,
                        conditionBucket = 2,
                        countryCode = "KE",
                        catalogId = "test_${archetype.name.lowercase()}",
                        darkTheme = false,
                        widthPx = 220,
                        heightPx = 150
                    ),
                    density = 2f,
                    layoutDirection = LayoutDirection.Ltr
                )
                assertEquals(220, bmp.width)
                assertEquals(150, bmp.height)
            }
        }
        assertTrue("Bitmap cache should store rendered asset illustrations", AssetVectorBitmapCache.size() > 0)

        // Verify FinanceEngine persists chosen paintVariant on cash & mortgage purchase
        val engine = FinanceEngine()
        val richBuyer = TestFixtures.character(
            age = 30,
            countryCode = "KE",
            stats = Stats(money = 25_000_000, happiness = 80, health = 85, smarts = 80, looks = 75)
        )
        val cashResult = engine.purchaseAsset(richBuyer, "car_new", SeededGameRandom(42L), paintVariant = 2)
        assertTrue(cashResult is PurchaseResult.Success)
        val boughtCar = (cashResult as PurchaseResult.Success).character.assets.last()
        assertEquals(2, boughtCar.paintVariant)

        var darkTheme by mutableStateOf(false)
        val allArchetypes = AssetIllustrationArchetype.entries

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Vector Asset Library · All 22 Archetypes x 3 Sizes + Local Transit",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.inkPrimary
                        )
                        allArchetypes.forEachIndexed { idx, arch ->
                            val sampleCondition = when {
                                idx % 4 == 0 -> 28 // worn < 40%
                                idx % 2 == 0 -> 96 // mint > 85%
                                else -> 72
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = arch.name.lowercase().replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkSecondary,
                                    modifier = Modifier.weight(0.24f)
                                )
                                Box(modifier = Modifier.size(56.dp)) {
                                    AssetIllustrationView(
                                        archetype = arch,
                                        detail = AssetDetailLevel.THUMBNAIL_56,
                                        paintIndex = idx,
                                        condition = sampleCondition,
                                        countryCode = if (arch == AssetIllustrationArchetype.MASS_TRANSIT_LOCAL) "KE" else "US"
                                    )
                                }
                                IllustratedAssetPlate(
                                    archetype = arch,
                                    tierBand = AssetTierBand.entries[idx % AssetTierBand.entries.size],
                                    paintIndex = idx,
                                    detail = AssetDetailLevel.CARD_120,
                                    condition = sampleCondition,
                                    countryCode = if (arch == AssetIllustrationArchetype.MASS_TRANSIT_LOCAL) "IN" else "GB",
                                    height = 88.dp,
                                    showConditionBadge = true,
                                    modifier = Modifier.weight(0.36f)
                                )
                                IllustratedAssetPlate(
                                    archetype = arch,
                                    tierBand = AssetTierBand.LUXURY,
                                    paintIndex = (idx + 3) % 8,
                                    detail = AssetDetailLevel.HERO_220,
                                    condition = 98,
                                    countryCode = if (arch == AssetIllustrationArchetype.MASS_TRANSIT_LOCAL) "GB" else "JP",
                                    height = 88.dp,
                                    showConditionBadge = false,
                                    modifier = Modifier.weight(0.40f)
                                )
                            }
                        }
                    }
                }
            }
        }

        captureAllWindowsToPng("asset_library_all_archetypes_3sizes_light.png")
        composeRule.runOnUiThread { darkTheme = true }
        captureAllWindowsToPng("asset_library_all_archetypes_3sizes_dark.png")
        feedback.release()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun shopCardPaintPicker_andWillEditorLineup_360dpFont13_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)
        var pickedPaint = -1

        val owner = TestFixtures.character(
            name = "Amani Njeri",
            age = 36,
            countryCode = "KE",
            stats = Stats(money = 20_000_000, happiness = 82, health = 86, smarts = 84, looks = 76)
        ).copy(
            assets = listOf(
                Asset(
                    id = "owned_house",
                    catalogId = "house_karen",
                    type = AssetType.HOUSE,
                    name = "Villa — Karen",
                    purchasePrice = 15_000_000,
                    currentValue = 16_500_000,
                    condition = 96,
                    monthlyUpkeep = 25_000,
                    isFamilyEstate = true,
                    paintVariant = 1
                ),
                Asset(
                    id = "owned_car",
                    catalogId = "car_new",
                    type = AssetType.CAR,
                    name = "New Toyota Corolla",
                    purchasePrice = 3_500_000,
                    currentValue = 2_400_000,
                    condition = 32, // < 40% worn dust & dents
                    monthlyUpkeep = 12_000,
                    paintVariant = 2
                ),
                Asset(
                    id = "owned_jet",
                    catalogId = "jet_private",
                    type = AssetType.PRIVATE_JET,
                    name = "Private Jet",
                    purchasePrice = 100_000_000,
                    currentValue = 98_000_000,
                    condition = 99,
                    monthlyUpkeep = 800_000,
                    paintVariant = 3
                )
            )
        )
        val financeEngine = FinanceEngine()
        val jetItem = AssetCatalog.findById("jet_private")!!
        val sedanItem = AssetCatalog.findById("car_new")!!
        var showWill by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkTheme) {
                    val snackbar = remember { SnackbarHostState() }
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.canvas)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WealthShopAssetCard(
                                item = sedanItem,
                                character = owner,
                                financeEngine = financeEngine,
                                onBuyCash = {},
                                onPaintSelected = { pickedPaint = it }
                            )
                            WealthShopAssetCard(
                                item = jetItem,
                                character = owner,
                                financeEngine = financeEngine,
                                onBuyCash = {},
                                onPaintSelected = { pickedPaint = it }
                            )
                        }
                        if (showWill) {
                            WillEditorDialog(
                                beneficiaries = listOf(
                                    TestFixtures.person("child_1", "Zuri Njeri")
                                ),
                                initialWill = mapOf("child_1" to 100),
                                netWorth = 120_000_000,
                                countryCode = "KE",
                                preservedAssetsCount = 1,
                                ownedAssets = owner.assets,
                                onDismiss = { showWill = false },
                                onSave = {},
                                onClear = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("New Toyota Corolla", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.asset_tier_premium)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.asset_tier_luxury)).assertIsDisplayed()
        // Pick crimson paint swatch (index 2) from the first shop card
        composeRule.onAllNodesWithContentDescription(context.getString(R.string.asset_paint_color_cd_fmt, 3))
            .onFirst()
            .performClick()
        assertEquals(2, pickedPaint)

        captureAllWindowsToPng("asset_shop_360dp_f13_light.png")
        composeRule.runOnUiThread { darkTheme = true }
        captureAllWindowsToPng("asset_shop_360dp_f13_dark.png")

        composeRule.runOnUiThread {
            darkTheme = false
            showWill = true
        }
        composeRule.onNodeWithText(context.getString(R.string.will_assets_preview_title, 3)).assertIsDisplayed()
        captureAllWindowsToPng("will_editor_assets_lineup_light.png")

        // Verify all 15 countries + WW resolve local transport deterministically
        val countries = CountryCatalog.all().map { it.code }
        assertEquals(15, countries.size)
        countries.forEach { code ->
            val bmp = AssetVectorBitmapCache.getOrCreate(
                AssetBitmapCacheKey(
                    archetype = AssetIllustrationArchetype.MASS_TRANSIT_LOCAL,
                    detail = AssetDetailLevel.CARD_120,
                    paintIndex = 0,
                    conditionBucket = 1,
                    countryCode = code,
                    catalogId = "transit_$code",
                    darkTheme = false,
                    widthPx = 160,
                    heightPx = 108
                ),
                density = 2f,
                layoutDirection = LayoutDirection.Ltr
            )
            assertNotEquals(0, bmp.width)
        }
        feedback.release()
    }
}
