package com.maisha.game.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.CountryCatalog
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.KitGalleryShowcaseSections
import com.maisha.game.ui.kit.PatternLibraryShowcaseSection
import com.maisha.game.ui.kit.SurfaceRecipesShowcaseSection
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class MaishaSurfaceAndPatternTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun grainPatternsAndOklabMath_coverAll12MotifsAnd15Countries() {
        val grain = SurfaceAssetCache.grainImageBitmap()
        assertEquals(64, grain.width)
        assertEquals(64, grain.height)
        assertNotNull(SurfaceAssetCache.grainShaderBrush())

        assertEquals(12, MaishaPatternType.entries.size)
        MaishaPatternType.entries.forEach { pattern ->
            val brush = SurfaceAssetCache.patternShaderBrush(pattern, Color.Black, density = 2f)
            assertNotNull("Expected cached shader brush for $pattern", brush)
        }

        val all15Countries = CountryCatalog.all().map { it.code }
        assertEquals(15, all15Countries.size)
        all15Countries.forEach { code ->
            val motif = MaishaPatterns.patternForCountry(code)
            assertTrue("Country $code should map cleanly", motif in MaishaPatternType.entries)
        }
        assertEquals(MaishaPatternType.WAVES, MaishaPatterns.patternForCountry("JP"))
        assertEquals(MaishaPatternType.BUNTING, MaishaPatterns.patternForCountry("MX"))
        assertEquals(MaishaPatternType.LATTICE, MaishaPatterns.patternForCountry("IN"))
        assertEquals(MaishaPatternType.WEAVE, MaishaPatterns.patternForCountry("KE"))

        val base = Color(0xFFF4EFE6)
        val lighter = base.shiftOklabLightness(+0.06f)
        val darker = base.shiftOklabLightness(-0.06f)
        assertTrue(relativeLuminance(lighter) > relativeLuminance(base))
        assertTrue(relativeLuminance(darker) < relativeLuminance(base))
    }

    @Test
    fun gallerySurfacesAndPatterns_captureLightDarkAndLowTier_360dp_font13() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)
        var tier by mutableStateOf(PerformanceTier.HIGH)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkTheme, performanceTier = tier) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SurfaceRecipesShowcaseSection()
                        PatternLibraryShowcaseSection()
                        KitGalleryShowcaseSections(statValue = 78, statDelta = 4)
                    }
                }
            }
        }

        val outDir = File("build/screenshots/kit").apply { mkdirs() }
        val scenarios = listOf(
            Triple(false, PerformanceTier.HIGH, "kit_gallery_surfaces_patterns_light.png"),
            Triple(true, PerformanceTier.HIGH, "kit_gallery_surfaces_patterns_dark.png"),
            Triple(false, PerformanceTier.LOW, "kit_gallery_surfaces_patterns_low.png")
        )
        for ((dark, perf, fileName) in scenarios) {
            composeRule.runOnUiThread {
                darkTheme = dark
                tier = perf
            }
            val bmp = captureRootBitmap()
            val outFile = File(outDir, fileName)
            FileOutputStream(outFile).use { stream ->
                assertTrue(bmp.compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
            assertTrue("$fileName must be > 4 KB", outFile.length() > 4096L)
        }
    }

    @Test
    fun pixelSampledContrast_passesWcagAAOnEverySurfaceRecipeInLightDarkAndLowTier() {
        var activeRecipe by mutableStateOf(MaishaSurface.PAPER)
        var activeDark by mutableStateOf(false)
        var activeTier by mutableStateOf(PerformanceTier.HIGH)

        // Render a solid card sample per recipe (top/mid/bottom pixels sampled directly from Bitmap)
        composeRule.setContent {
            MaishaTheme(darkTheme = activeDark, performanceTier = activeTier) {
                val tokens = MaishaKitTheme.tokens
                val pattern = if (activeRecipe == MaishaSurface.PAPER || activeRecipe == MaishaSurface.STONE) {
                    MaishaPatternType.LATTICE
                } else {
                    null
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.canvas)
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .surface(
                                recipe = activeRecipe,
                                tone = Tone.NEUTRAL,
                                cornerRadius = 16.dp,
                                pattern = pattern,
                                patternAlpha = 0.08f
                            )
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${activeRecipe.name} sample",
                                color = tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        val failures = mutableListOf<String>()
        val modes = listOf(
            Triple(false, PerformanceTier.HIGH, LightMaishaKitTokens),
            Triple(true, PerformanceTier.HIGH, DarkMaishaKitTokens),
            Triple(false, PerformanceTier.LOW, LightMaishaKitTokens)
        )
        for ((isDark, perfTier, tokens) in modes) {
            for (recipe in MaishaSurface.entries) {
                composeRule.runOnUiThread {
                    activeDark = isDark
                    activeTier = perfTier
                    activeRecipe = recipe
                }
                val bmp = captureRootBitmap()
                // Sample rendered composited background pixels across upper-mid, center, and lower bands of the 140dp card.
                val scale = composeRule.density.density
                val centerX = bmp.width / 2
                val sampleYs = listOf(
                    (52f * scale).toInt(),
                    (92f * scale).toInt(),
                    (132f * scale).toInt()
                )
                for (sy in sampleYs) {
                    if (sy in 0 until bmp.height) {
                        val px = Color(bmp.getPixel(centerX, sy))
                        val primaryRatio = contrastRatio(tokens.inkPrimary, px)
                        val secondaryRatio = contrastRatio(tokens.inkSecondary, px)
                        if (primaryRatio < 4.5) {
                            failures += "dark=$isDark tier=$perfTier recipe=$recipe y=$sy inkPrimary ratio=${"%.2f".format(primaryRatio)} bg=$px"
                        }
                        if (secondaryRatio < 4.5) {
                            failures += "dark=$isDark tier=$perfTier recipe=$recipe y=$sy inkSecondary ratio=${"%.2f".format(secondaryRatio)} bg=$px"
                        }
                    }
                }
            }
        }

        assertTrue(
            "Pixel-sampled contrast failures across rendered MaishaSurface bitmaps:\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    private fun captureRootBitmap(): Bitmap {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val w = view.width.coerceAtLeast(720)
            val h = view.height.coerceAtLeast(1560)
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            if (view.visibility == View.VISIBLE) {
                view.draw(canvas)
            }
        }
        return bitmap
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    private fun relativeLuminance(c: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }
}
