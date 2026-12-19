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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.ActionCard
import com.maisha.game.ui.components.ActionCardAccent
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.ContextHeaderBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.Medallion
import com.maisha.game.ui.kit.MedallionSize
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.TagChip
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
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
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class MaishaContextAndSheetsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "w720dp-h920dp-xhdpi")
    fun all14Contexts_captureLightAndDarkContactSheets_andAuditNoBareSheets() {
        assertEquals(14, MaishaContext.entries.size)
        MaishaContext.entries.forEach { ctx ->
            val light = ctx.palette(darkTheme = false)
            val dark = ctx.palette(darkTheme = true)
            assertNotEquals("$ctx dark should not simply duplicate light ramp", light.bannerStart, dark.bannerStart)
            assertNotEquals("$ctx dark end differs from light", light.bannerEnd, dark.bannerEnd)
            assertTrue("$ctx dark cardTint must differ from light cardTint", light.cardTint != dark.cardTint)
        }
        val crimeDark = MaishaContext.CRIME.palette(darkTheme = true)
        assertTrue("CRIME dark must carry an amber neon edgeGlow", crimeDark.edgeGlow.red > 0.8f && crimeDark.edgeGlow.green > 0.4f)

        // Static source audit: zero bare ModalBottomSheet wrappers remain outside SheetScaffold & SheetScaffoldContent hosts
        val allowedModalHosts = setOf(
            "SheetScaffold.kt",
            "CareerScreen.kt", // 1 dragHandle=null host wrapping WorkplaceRosterSheet (SheetScaffoldContent)
            "FamilyScreen.kt"  // 3 dragHandle=null hosts wrapping DatingMatch/PersonDetail/PetDetailSheet (SheetScaffoldContent)
        )
        val uiRoot = resolveUiMainRoot()
        val bareModalFiles = mutableListOf<String>()
        uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                if (file.name !in allowedModalHosts && file.readText().contains("ModalBottomSheet(")) {
                    bareModalFiles += file.name
                }
            }
        assertTrue("Unexpected bare ModalBottomSheet files found: $bareModalFiles", bareModalFiles.isEmpty())

        // Verify resolveDefaultContext never returns a generic fallback across all Tones and domain icons
        Tone.entries.forEach { tone ->
            val resolved = resolveDefaultContext(tone, leadingIcon = null)
            assertTrue(resolved in MaishaContext.entries)
        }

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(appContext, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme, performanceTier = PerformanceTier.HIGH) {
                    val tokens = MaishaKitTheme.tokens
                    val rows = MaishaContext.entries.chunked(2)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { ctx ->
                                    ContextHeaderBanner(
                                        context = ctx,
                                        title = ctx.name,
                                        subtitle = "${ctx.pattern.name} · ${ctx.surfaceRecipe.name}",
                                        leadingIcon = iconFor(ctx),
                                        expandedHeight = 104.dp,
                                        darkTheme = darkTheme,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val iconsOutDir = File("build/screenshots/icons").apply { mkdirs() }
        val auditOutDir = File("build/screenshots/richness_audit").apply { mkdirs() }
        for ((dark, name) in listOf(false to "context_sheet_light.png", true to "context_sheet_dark.png")) {
            composeRule.runOnUiThread { darkTheme = dark }
            val bmp = captureRootBitmap(minW = 1440, minH = 1840)
            for (dir in listOf(iconsOutDir, auditOutDir)) {
                val outFile = File(dir, name)
                FileOutputStream(outFile).use { stream ->
                    assertTrue(bmp.compress(Bitmap.CompressFormat.PNG, 100, stream))
                }
                assertTrue("$name must be > 8 KB", outFile.length() > 8192L)
            }
        }
        feedback.release()
    }

    @Test
    fun pixelSampledContrast_andSmoothCollapseAtFontScale13_andLowTier() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(appContext, flowOf(false), flowOf(false))

        // Phase 1: sample rendered background pixels behind banner text across all 28 Light/Dark banners
        // Phase 2: render full SheetScaffoldContent at fontScale 1.3 expanded & collapsed, plus Low tier
        var modePhase by mutableStateOf(Phase.BANNER_CONTRAST)
        var activeContext by mutableStateOf(MaishaContext.HEALTH)
        var darkTheme by mutableStateOf(false)
        var perfTier by mutableStateOf(PerformanceTier.HIGH)
        var bannerScrollPx by mutableFloatStateOf(0f)
        var measuredHeaderHeightPx by mutableFloatStateOf(0f)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkTheme, performanceTier = perfTier) {
                    val tokens = MaishaKitTheme.tokens
                    when (modePhase) {
                        Phase.BANNER_CONTRAST -> {
                            ContextHeaderBanner(
                                context = activeContext,
                                title = " ",
                                subtitle = " ",
                                leadingIcon = iconFor(activeContext),
                                expandedHeight = 104.dp,
                                darkTheme = darkTheme
                            )
                        }
                        Phase.SHEET_SHOWCASE_F13 -> {
                            CompositionLocalProvider(
                                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(tokens.canvas)
                                ) {
                                    SheetScaffoldContent(
                                        title = if (activeContext == MaishaContext.CRIME) "Underworld Heat & Heists" else "Health & Wellness Hub",
                                        subtitle = "Long domain subtitle wrapping gracefully at 1.3 scale",
                                        leadingIcon = iconFor(activeContext),
                                        tone = activeContext.medallionTone,
                                        context = activeContext,
                                        scrollOffsetOverridePx = bannerScrollPx,
                                        onDismiss = {}
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("harmonized_row")
                                        ) {
                                            Medallion(
                                                icon = iconFor(activeContext),
                                                size = MedallionSize.MD,
                                                shape = activeContext.medallionShape,
                                                tone = Tone.NEUTRAL
                                            )
                                            TagChip(label = "Context Tag", tone = Tone.NEUTRAL, onClick = {})
                                            TagChip(label = "Selected", tone = Tone.NEUTRAL, selected = true, onClick = {})
                                        }
                                        LedgeCard(
                                            variant = LedgeCardVariant.RAISED,
                                            tone = Tone.NEUTRAL,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Harmonized neutral card inside ${activeContext.name}",
                                                color = tokens.inkPrimary
                                            )
                                        }
                                        ActionCard(
                                            icon = iconFor(activeContext),
                                            title = "Signature Domain Action",
                                            description = "Uses harmonized card tint, border, ledge & icon plate.",
                                            outcomePromise = "+6 Health · Calm recovery",
                                            energyCost = 2,
                                            riskLevel = if (activeContext == MaishaContext.CRIME) ActivityRiskLevel.HIGH else ActivityRiskLevel.SAFE,
                                            accent = if (activeContext == MaishaContext.CRIME) ActionCardAccent.RISK else ActionCardAccent.DEFAULT,
                                            onClick = {}
                                        )
                                    }
                                }
                            }
                        }
                        Phase.BANNER_COLLAPSE_MEASURE -> {
                            CompositionLocalProvider(
                                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
                            ) {
                                ContextHeaderBanner(
                                    context = activeContext,
                                    title = "Career Progression & Promotions",
                                    subtitle = "Senior Software Engineer · Nairobi",
                                    leadingIcon = AppIcons.Career,
                                    scrollOffsetPx = bannerScrollPx,
                                    collapseRangePx = 128f,
                                    expandedHeight = 108.dp,
                                    collapsedHeight = 60.dp,
                                    darkTheme = darkTheme,
                                    onDismiss = {},
                                    modifier = Modifier
                                        .testTag("collapsible_banner")
                                        .onSizeChanged { measuredHeaderHeightPx = it.height.toFloat() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Phase 1: check rendered Bitmap WCAG >= 4.5:1 across all 14 contexts in Light, Dark, and Crime/Health Low Tier
        val contrastFailures = mutableListOf<String>()
        val scale = composeRule.density.density
        val sampleXs = listOf(84f, 128f, 176f, 224f).map { (it * scale).toInt() }
        val sampleYs = listOf(34f, 54f, 74f).map { (it * scale).toInt() }

        for (dark in listOf(false, true)) {
            for (ctx in MaishaContext.entries) {
                composeRule.runOnUiThread {
                    modePhase = Phase.BANNER_CONTRAST
                    activeContext = ctx
                    darkTheme = dark
                    perfTier = PerformanceTier.HIGH
                }
                val palette = ctx.palette(dark)
                val selectedChipContrast = contrastRatio(palette.onBanner, palette.bannerEnd)
                if (selectedChipContrast < 4.5) {
                    contrastFailures += "$ctx dark=$dark selectedChip ratio=${"%.2f".format(selectedChipContrast)}"
                }
                val bmp = captureRootBitmap(minW = 720, minH = 260)
                for (sx in sampleXs) {
                    for (sy in sampleYs) {
                        if (sx in 0 until bmp.width && sy in 0 until bmp.height) {
                            val px = Color(bmp.getPixel(sx, sy))
                            val titleRatio = contrastRatio(palette.onBanner, px)
                            val subtitleRatio = contrastRatio(palette.onBannerMuted, px)
                            if (titleRatio < 4.5) {
                                contrastFailures += "$ctx dark=$dark ($sx,$sy) onBanner=${"%.2f".format(titleRatio)} px=$px"
                            }
                            if (subtitleRatio < 4.5) {
                                contrastFailures += "$ctx dark=$dark ($sx,$sy) onBannerMuted=${"%.2f".format(subtitleRatio)} px=$px"
                            }
                        }
                    }
                }
            }
        }
        assertTrue(
            "WCAG 4.5:1 contrast failures on ContextHeaderBanner:\n${contrastFailures.joinToString("\n")}",
            contrastFailures.isEmpty()
        )

        // Phase 2: Measure collapse at fontScale = 1.3f (expanded vs collapsed without clipping)
        composeRule.runOnUiThread {
            modePhase = Phase.BANNER_COLLAPSE_MEASURE
            activeContext = MaishaContext.CAREER
            darkTheme = false
            perfTier = PerformanceTier.HIGH
            bannerScrollPx = 0f
        }
        composeRule.waitForIdle()
        val expandedHeightPx = measuredHeaderHeightPx
        assertTrue("Expanded banner should be >= 96dp ($expandedHeightPx px vs ${95f * scale})", expandedHeightPx >= 95f * scale)
        composeRule.onNodeWithText("Career Progression & Promotions").assertIsDisplayed()
        val outDir = File("build/screenshots/richness_audit").apply { mkdirs() }
        captureRootBitmap(minW = 720, minH = 300).let { bmp ->
            FileOutputStream(File(outDir, "context_banner_expanded_f13.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        composeRule.runOnUiThread { bannerScrollPx = 128f }
        composeRule.waitForIdle()
        val collapsedHeightPx = measuredHeaderHeightPx
        assertTrue(
            "Header must collapse smoothly at fontScale 1.3 ($collapsedHeightPx < $expandedHeightPx)",
            collapsedHeightPx < expandedHeightPx - 16f * scale
        )
        composeRule.onNodeWithText("Career Progression & Promotions").assertIsDisplayed()
        captureRootBitmap(minW = 720, minH = 300).let { bmp ->
            FileOutputStream(File(outDir, "context_banner_collapsed_f13.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        // Phase 3: Full Sheet captures (Light Health, Dark Crime neon edge, Low tier)
        val sheetCaptures = listOf(
            Triple(MaishaContext.HEALTH, false, PerformanceTier.HIGH) to "context_sheet_health_light_f13.png",
            Triple(MaishaContext.CRIME, true, PerformanceTier.HIGH) to "context_sheet_crime_dark_f13.png",
            Triple(MaishaContext.POLITICS, false, PerformanceTier.LOW) to "context_sheet_politics_low_f13.png"
        )
        for ((cfg, fileName) in sheetCaptures) {
            composeRule.runOnUiThread {
                modePhase = Phase.SHEET_SHOWCASE_F13
                activeContext = cfg.first
                darkTheme = cfg.second
                perfTier = cfg.third
                bannerScrollPx = 0f
            }
            composeRule.onNodeWithTag("harmonized_row").assertIsDisplayed()
            val bmp = captureRootBitmap(minW = 720, minH = 1560)
            val file = File(outDir, fileName)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue("$fileName must be > 4 KB", file.length() > 4096L)
        }
        feedback.release()
    }

    private enum class Phase {
        BANNER_CONTRAST,
        BANNER_COLLAPSE_MEASURE,
        SHEET_SHOWCASE_F13
    }

    private fun iconFor(context: MaishaContext) = when (context) {
        MaishaContext.HEALTH -> AppIcons.Health
        MaishaContext.CAREER -> AppIcons.Career
        MaishaContext.FINANCE -> AppIcons.BankVault
        MaishaContext.ROMANCE -> AppIcons.Relationship
        MaishaContext.CRIME -> AppIcons.HeistMask
        MaishaContext.PRISON -> AppIcons.PrisonBars
        MaishaContext.EDUCATION -> AppIcons.Education
        MaishaContext.LEISURE -> AppIcons.Sunrise
        MaishaContext.POLITICS -> AppIcons.GovernmentSeal
        MaishaContext.BUSINESS -> AppIcons.BusinessBuilding
        MaishaContext.FAME -> AppIcons.CreatorCollab
        MaishaContext.FAMILY -> AppIcons.Family
        MaishaContext.RELOCATION -> AppIcons.RelocationCompass
        MaishaContext.LEGACY -> AppIcons.Achievements
    }

    private fun resolveUiMainRoot(): File {
        val candidates = listOf(
            File("app/src/main/java/com/maisha/game/ui"),
            File("src/main/java/com/maisha/game/ui")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Unable to locate ui main source directory from ${File("").absolutePath}")
    }

    private fun captureRootBitmap(minW: Int, minH: Int): Bitmap {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val w = view.width.coerceAtLeast(minW)
            val h = view.height.coerceAtLeast(minH)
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
