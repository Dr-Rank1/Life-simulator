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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.DesignedEmptyState
import com.maisha.game.ui.kit.DesignedStateScene
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalLayoutApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h915dp-xhdpi")
class JuaMascotAndStatesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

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

    private fun captureToPng(fileName: String, advanceMs: Long = 200L) {
        val dir = File("build/screenshots/jua_and_states")
        if (!dir.exists()) dir.mkdirs()
        val bmp = captureWindowBitmap(advanceMs)
        FileOutputStream(File(dir, fileName)).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
    }

    @Test
    fun noBareCircularProgressIndicatorsRemainInUiSource() {
        val uiRoot = File("src/main/java/com/maisha/game/ui").takeIf { it.exists() }
            ?: File("app/src/main/java/com/maisha/game/ui")
        assertTrue("Expected ui source root at ${uiRoot.absolutePath}", uiRoot.exists())
        val offenders = uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("CircularProgressIndicator") }
            .map { it.name }
            .toList()
        assertTrue("Found bare CircularProgressIndicator in: $offenders", offenders.isEmpty())
    }

    @Test
    fun juaPosesCoachMarkAdFreeOfflineAndLoadingSkeleton_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        var perfTier by mutableStateOf(PerformanceTier.HIGH)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalPerformanceTier provides perfTier
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            JuaPose.entries.forEach { pose ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    JuaMascot(pose = pose, size = 56.dp)
                                    Text(text = pose.name, color = tokens.inkSecondary)
                                }
                            }
                        }
                        GuidedTourCoachCard(
                            step = GuidedTourStep.STAT_ORBS,
                            onAdvance = {},
                            onSkipTour = {}
                        )
                        AdFreeThankYouBanner()
                        InlineOfflineFlavorNotice(actionLabel = "Retry", onActionClick = {})
                        AppLoadingIndicator(showMascot = true, includeSkeletonList = true)
                    }
                }
            }
        }

        JuaPose.entries.forEach { pose ->
            composeRule.onAllNodesWithContentDescription(
                context.getString(R.string.jua_mascot_cd_fmt, pose.name.lowercase())
            ).onFirst().assertIsDisplayed()
        }
        captureToPng("jua_6poses_coach_light.png", advanceMs = 200L)
        composeRule.onNodeWithText(context.getString(R.string.jua_ad_free_thank_you_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.jua_offline_flavor_title))
            .performScrollTo()
            .assertIsDisplayed()
        captureToPng("jua_poses_and_banners_light.png", advanceMs = 200L)

        composeRule.runOnUiThread {
            darkMode = true
            perfTier = PerformanceTier.LOW
        }
        captureToPng("jua_poses_and_banners_low_dark.png", advanceMs = 150L)
    }

    @Test
    fun all20DesignedEmptyAndErrorStatesGallery_lightAndDark() {
        val context = appContext()
        val scenes = DesignedStateScene.entries
        assertEquals(20, scenes.size)
        assertNull("Prison restraint state must not display cheerful mascot Jua", DesignedStateScene.INCARCERATED_LOCKED.juaPose)

        var page by mutableIntStateOf(0) // 4 pages x 5 cards cleanly fits all 20 gallery states
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            MaishaTheme(darkTheme = darkMode) {
                val tokens = MaishaKitTheme.tokens
                val slice = scenes.chunked(4)[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.canvas)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    slice.forEach { scene ->
                        DesignedEmptyState(scene = scene)
                    }
                }
            }
        }

        for (p in 0 until 5) {
            composeRule.runOnUiThread {
                page = p
                darkMode = false
            }
            val firstTitle = context.getString(scenes.chunked(4)[p].first().titleRes)
            composeRule.onAllNodesWithText(firstTitle).onFirst().assertIsDisplayed()
            captureToPng("states_gallery_p${p + 1}_light.png", advanceMs = 150L)
        }
        composeRule.runOnUiThread {
            page = 0
            darkMode = true
        }
        captureToPng("states_gallery_p1_dark.png", advanceMs = 150L)
        composeRule.runOnUiThread {
            page = 3
            darkMode = true
        }
        captureToPng("states_gallery_p4_prison_dark.png", advanceMs = 150L)
    }

    @Test
    fun dramaticOrSadEvent_omitsJuaCoachMarkWhileCheerfulEventShowsIt() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val hero = TestFixtures.character(name = "Amani", age = 19, countryCode = "KE")
        val sadHealthEvent = LifeEvent(
            id = "ev_sad_injury",
            minAge = 18,
            maxAge = 80,
            text = "A sudden illness hits hard.",
            tags = listOf("health", "illness"),
            choices = listOf(EventChoice(label = "Rest", resultText = "You recover slowly."))
        )
        val cheerfulEvent = LifeEvent(
            id = "ev_cheer_hobby",
            minAge = 18,
            maxAge = 80,
            text = "A sunny weekend awaits.",
            tags = listOf("life"),
            choices = listOf(EventChoice(label = "Explore", resultText = "Great memory."))
        )

        var currentEvent by mutableStateOf(sadHealthEvent)
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        EventDialogStyled(
                            event = currentEvent,
                            character = hero,
                            playerAvatarConfig = AvatarConfig.DEFAULT,
                            playerAge = 19,
                            showFirstEventCoachMark = true,
                            onChoiceSelected = {}
                        )
                    }
                }
            }
        }

        // Dramatic health event hides Jua & first-event coach mark
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.jua_mascot_cd_fmt, JuaPose.THINK.name.lowercase())
        ).assertDoesNotExist()

        // Cheerful neutral event displays Jua coach mark cleanly
        composeRule.runOnUiThread { currentEvent = cheerfulEvent }
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.jua_mascot_cd_fmt, JuaPose.THINK.name.lowercase())
        ).assertIsDisplayed()
    }
}
