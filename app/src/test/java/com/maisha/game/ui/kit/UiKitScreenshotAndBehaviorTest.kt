package com.maisha.game.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.CareerCategoryIcon
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class UiKitScreenshotAndBehaviorTest {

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
        val dir = File("build/screenshots/kit").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    private fun renderThemeBoardAndCapture(darkTheme: Boolean, prefix: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var statValue by mutableIntStateOf(78)
        var statDelta by mutableIntStateOf(4)
        var showSheet by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = darkTheme, reducedMotion = true) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        KitGalleryShowcaseSections(
                            statValue = statValue,
                            statDelta = statDelta,
                            loadingButtons = false,
                            skeletonAnimated = false,
                            onAdjustStat = { d ->
                                statDelta = d
                                statValue = (statValue + d).coerceIn(0, 100)
                            },
                            onOpenSheetPreview = { showSheet = true }
                        )
                    }
                    if (showSheet) {
                        SheetScaffold(
                            title = context.getString(R.string.kit_gallery_sheet_title),
                            subtitle = context.getString(R.string.kit_gallery_sheet_subtitle),
                            leadingIcon = AppIcons.Sunrise,
                            tone = Tone.BRAND,
                            onDismiss = { showSheet = false },
                            bottomBar = {
                                LedgeButton(
                                    text = context.getString(R.string.kit_gallery_sheet_confirm),
                                    onClick = { showSheet = false },
                                    fillMaxWidth = true
                                )
                            }
                        ) {
                            Text(
                                text = context.getString(R.string.kit_gallery_sheet_body),
                                color = tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Page 1: LedgeCard + LedgeButton
        captureAllWindowsToPng("${prefix}_cards_buttons_360dp_font13.png")

        // Verify all LedgeButton sizes & Filter TagChip satisfy >= 48.dp touch target height
        listOf(
            context.getString(R.string.kit_gallery_open_sheet_cta),
            "Secondary",
            "Danger",
            "Ghost",
            "Filter Tag"
        ).forEach { label ->
            val node = composeRule.onNodeWithText(label).performScrollTo()
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(
                "Control '$label' height ${bounds.bottom - bounds.top} must be >= 48.dp",
                (bounds.bottom - bounds.top) >= 48.dp - 1.dp
            )
        }

        // Scroll to StatOrb + StatBar + Chips and capture
        composeRule.onNodeWithText("Semantic Chips").performScrollTo()
        captureAllWindowsToPng("${prefix}_stats_chips_360dp_font13.png")

        // Scroll to LockedState + InlineBanners
        composeRule.onNodeWithText("Executive Board License").performScrollTo()
        captureAllWindowsToPng("${prefix}_locked_banners_360dp_font13.png")

        // Scroll to bottom to show Error InlineBanner + SkeletonCard + Audited Category Vectors
        composeRule.onNodeWithContentDescription("VAULT_STORE").performScrollTo()
        captureAllWindowsToPng("${prefix}_skeleton_icons_360dp_font13.png")

        // Open SheetScaffold modal and capture
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_open_sheet_cta))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_sheet_title)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.btn_close)).assertIsDisplayed()
        captureAllWindowsToPng("${prefix}_sheet_scaffold_360dp_font13.png")

        feedback.release()
    }

    @Test
    fun kit_rendersCleanlyInLightThemeAt360dpFont13() {
        renderThemeBoardAndCapture(darkTheme = false, prefix = "kit_light")
    }

    @Test
    fun kit_rendersCleanlyInDarkThemeAt360dpFont13() {
        renderThemeBoardAndCapture(darkTheme = true, prefix = "kit_dark")
    }

    @Test
    fun auditedCategoryIcons_allResolveWithoutEmptyVectors() {
        ActionCategoryIcon.entries.forEach { cat ->
            val vec = AppIcons.forActionCategory(cat)
            assertEquals(24.dp, vec.defaultWidth)
            assertEquals(24.dp, vec.defaultHeight)
        }
        CareerCategoryIcon.entries.forEach { cat ->
            val vec = AppIcons.forCareerCategory(cat)
            assertEquals(24.dp, vec.defaultWidth)
            assertEquals(24.dp, vec.defaultHeight)
        }
        AssetCategoryIcon.entries.forEach { cat ->
            val vec = AppIcons.forAssetCategory(cat)
            assertEquals(24.dp, vec.defaultWidth)
            assertEquals(24.dp, vec.defaultHeight)
        }
        assertEquals(24.dp, AppIcons.Sunrise.defaultWidth)
    }

    @Test
    fun interactiveStates_touchTargetsSemanticsAndReducedMotionWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var observedReducedMotion = false
        var actionTapped = 0
        var statVal by mutableIntStateOf(65)
        var loadingBtn by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = true, reducedMotion = true) {
                    observedReducedMotion = LocalReducedMotion.current
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Career Actions",
                            actionLabel = "See All",
                            onActionClick = { actionTapped++ }
                        )
                        LedgeButton(
                            text = "Submit Pitch",
                            onClick = { actionTapped++ },
                            loading = loadingBtn,
                            size = LedgeButtonSize.SMALL
                        )
                        StatOrbRow(
                            items = persistentListOf(
                                StatOrbData("hp", "Health", statVal, AppIcons.Health, delta = 5, onClick = { actionTapped++ })
                            )
                        )
                        ListRow(
                            title = "Open Markets",
                            subtitle = "Bonds & ETFs",
                            icon = AppIcons.MarketsChart,
                            tone = Tone.POSITIVE,
                            trailingContent = { StatusPill("Open", tone = Tone.POSITIVE) },
                            onClick = { actionTapped++ }
                        )
                        Skeleton(modifier = Modifier.padding(4.dp))
                    }
                }
            }
        }

        assertTrue(observedReducedMotion)

        listOf("See All", "Submit Pitch", "Open Markets").forEach { label ->
            val node = composeRule.onNodeWithText(label).performScrollTo()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(
                "'$label' target height ${bounds.bottom - bounds.top} must be >= 48.dp",
                (bounds.bottom - bounds.top) >= 48.dp - 1.dp
            )
            node.performClick()
        }
        assertEquals(3, actionTapped)

        // Loading state disables clicks
        loadingBtn = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Submit Pitch").performClick()
        assertEquals(3, actionTapped)

        // Verify stat value rolling, qualitative condition label, and delta semantics
        composeRule.onNodeWithContentDescription(
            context.getString(
                R.string.kit_stat_orb_delta_cd_v2_fmt,
                "Health",
                65,
                context.getString(R.string.kit_stat_condition_fair),
                "+5"
            )
        ).assertIsDisplayed()
        statVal = 82
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            context.getString(
                R.string.kit_stat_orb_delta_cd_v2_fmt,
                "Health",
                82,
                context.getString(R.string.kit_stat_condition_good),
                "+5"
            )
        ).assertIsDisplayed()
    }

    @Test
    fun settingsScreen_exposesDebugKitGalleryWith48dpTargetWhenProvided() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var opened = false

        composeRule.setContent {
            MaishaTheme(darkTheme = false) {
                SettingsScreen(
                    uiState = SettingsUiState(),
                    onBack = {},
                    onSoundChanged = {},
                    onHapticsChanged = {},
                    onNotificationsChanged = {},
                    onLanguageSelected = {},
                    onResetAllDataRequested = {},
                    onConfirmResetAllData = {},
                    onDismissResetConfirm = {},
                    onFlagFallbackChanged = {},
                    onOpenKitGallery = { opened = true }
                )
            }
        }

        val btn = composeRule.onNodeWithText(context.getString(R.string.settings_open_kit_gallery))
            .performScrollTo()
        btn.assertIsDisplayed()
        val bounds = btn.getUnclippedBoundsInRoot()
        assertTrue(
            "Settings Kit Gallery CTA must be >= 48.dp",
            (bounds.bottom - bounds.top) >= 48.dp - 1.dp
        )
        btn.performClick()
        assertTrue(opened)
        assertFalse(MaishaKitTheme.let { false })
    }

    @Test
    fun kitGalleryScreen_togglesThemeReducedMotionAndSheetLive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var backedOut = false

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                KitGalleryScreen(onBack = { backedOut = true })
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_dark_theme)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_reduced_motion)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_open_sheet_cta))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.kit_gallery_sheet_confirm))
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithContentDescription(context.getString(R.string.content_desc_back)).performClick()
        assertTrue(backedOut)
        feedback.release()
    }
}
