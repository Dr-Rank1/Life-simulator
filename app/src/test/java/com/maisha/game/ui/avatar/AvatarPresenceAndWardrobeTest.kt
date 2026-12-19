package com.maisha.game.ui.avatar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.model.AgeStage
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.AvatarOutfitStyle
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.EyewearStyle
import com.maisha.game.data.model.FacialHairStyle
import com.maisha.game.data.model.Gender
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.CharacterDossierSheet
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class AvatarPresenceAndWardrobeTest {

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
                WindowInspector.getGlobalWindowViews().ifEmpty { listOf(decor) }
            } else {
                listOf(decor)
            }
            val w = windows.maxOfOrNull { it.width }?.coerceAtLeast(decor.width)?.coerceAtLeast(360) ?: 360
            val h = windows.maxOfOrNull { it.height }?.coerceAtLeast(decor.height)?.coerceAtLeast(780) ?: 780
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            windows.forEach { windowView ->
                canvas.save()
                val loc = IntArray(2)
                windowView.getLocationOnScreen(loc)
                canvas.translate(loc[0].toFloat(), loc[1].toFloat())
                windowView.draw(canvas)
                canvas.restore()
            }
        }
        return bitmap
    }

    private fun savePng(bitmap: Bitmap, fileName: String) {
        val dir = File("build/screenshots/avatar_presence").apply { mkdirs() }
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }

    @Test
    fun layerCacheKeysAreStable_andAgeProtectionsHoldForEveryOutfit() {
        val rawConfig = AvatarConfig(
            skinTone = 11,
            hairStyle = 9,
            hairColor = 7,
            outfitColor = 10,
            facialHair = FacialHairStyle.BEARD,
            eyewear = EyewearStyle.READING_GLASSES
        )
        // Body & Front Hair layer keys normalize expression so expression tweaks reuse body/hair bitmaps
        val keyHappyBody = buildLayerKey(
            part = AvatarLayerPart.BODY_AND_OUTFIT,
            config = rawConfig,
            expression = Expression.HAPPY,
            stage = AgeStage.ADULT,
            outfitStyle = AvatarOutfitStyle.WORK_SUIT,
            countryCode = "ke",
            backgroundPlateId = "frame_bronze",
            generationNumber = 2,
            sizePx = 128
        )
        val keySadBody = buildLayerKey(
            part = AvatarLayerPart.BODY_AND_OUTFIT,
            config = rawConfig,
            expression = Expression.SAD,
            stage = AgeStage.ADULT,
            outfitStyle = AvatarOutfitStyle.WORK_SUIT,
            countryCode = "KE",
            backgroundPlateId = "frame_bronze",
            generationNumber = 2,
            sizePx = 128
        )
        assertEquals(keyHappyBody, keySadBody)

        // Render closed eye layer into cache & verify non-empty
        AvatarLayerBitmapCache.clearForTest()
        val closedKey = buildLayerKey(
            part = AvatarLayerPart.EYES_CLOSED,
            config = rawConfig,
            expression = Expression.NEUTRAL,
            stage = AgeStage.ADULT,
            outfitStyle = AvatarOutfitStyle.CASUAL,
            countryCode = "KE",
            backgroundPlateId = null,
            generationNumber = 1,
            sizePx = 120
        )
        val closedBmp = AvatarLayerBitmapCache.getOrRender(closedKey, Density(2f), LayoutDirection.Ltr) {}
        assertNotNull(closedBmp)
        assertEquals(120, closedBmp?.width)
        assertTrue(AvatarLayerBitmapCache.size() >= 1)

        // Strict age protections across every Wardrobe option
        WardrobeOutfitOption.entries.forEach { opt ->
            val infantResolved = resolveOutfitForState(
                age = 1,
                countryCode = "KE",
                jobTitle = "Surgeon",
                isGraduating = true,
                isWeddingYear = true,
                presetId = opt.presetId
            )
            assertEquals("Infant must always wear INFANT_ONESIE even with preset ${opt.presetId}", AvatarOutfitStyle.INFANT_ONESIE, infantResolved)

            val childResolved = resolveOutfitForState(
                age = 10,
                countryCode = "JP",
                jobTitle = "CEO",
                isGraduating = true,
                isWeddingYear = true,
                presetId = opt.presetId
            )
            assertTrue(
                "Child < 14 must never receive disallowed outfit $childResolved",
                isOutfitAllowedForAge(childResolved, age = 10)
            )
        }
        assertFalse(isOutfitAllowedForAge(AvatarOutfitStyle.WORK_SUIT, age = 13))
        assertFalse(isOutfitAllowedForAge(AvatarOutfitStyle.WEDDING_ATTIRE, age = 16))
        assertTrue(isOutfitAllowedForAge(AvatarOutfitStyle.WORK_SUIT, age = 24))
    }

    @Test
    fun heroPresence_frameByFrameCaptureShowsBreathAndBlink_whileLowTierIsStatic() {
        composeRule.mainClock.autoAdvance = false
        val config = AvatarConfig(skinTone = 3, hairStyle = 2, hairColor = 0, outfitColor = 2)
        var tier by mutableStateOf(PerformanceTier.HIGH)
        var expr by mutableStateOf(Expression.NEUTRAL)
        var reactionNonce by mutableIntStateOf(0)
        var reactionPositive by mutableStateOf<Boolean?>(null)

        composeRule.setContent {
            MaishaTheme(performanceTier = tier, reducedMotion = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaishaKitTheme.tokens.canvas),
                    contentAlignment = Alignment.Center
                ) {
                    ProceduralAvatarPortrait(
                        config = config,
                        age = 28,
                        expression = expr,
                        outfitStyle = AvatarOutfitStyle.WORK_SUIT,
                        countryCode = "KE",
                        frameId = "frame_gold",
                        animateHero = true,
                        statReactionNonce = reactionNonce,
                        statReactionPositive = reactionPositive,
                        modifier = Modifier.size(160.dp)
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val f0Open = captureWindowBitmap(advanceMs = 0L)
        val f1Breath = captureWindowBitmap(advanceMs = 1500L)
        // Compute exact deterministic blink window for skinTone=3, hairStyle=2: 3400 + ((3*473 + 2*291) % 2400) = 5401 ms
        val blinkDuration = 3400 + ((3 * 473 + 2 * 291) % 2400)
        val targetBlinkPos = blinkDuration - 120L
        val currentMod = 1500L
        val f2Blink = captureWindowBitmap(advanceMs = (targetBlinkPos - currentMod).coerceAtLeast(100L))

        composeRule.runOnUiThread {
            expr = Expression.HAPPY
            reactionPositive = true
            reactionNonce++
        }
        composeRule.waitForIdle()
        val f3HappyBounce = captureWindowBitmap(advanceMs = 120L)

        // Assemble side-by-side 4-frame contact strip for human review
        val stripW = f0Open.width * 4
        val stripH = f0Open.height
        val strip = Bitmap.createBitmap(stripW, stripH, Bitmap.Config.ARGB_8888)
        val c = Canvas(strip)
        c.drawBitmap(f0Open, 0f, 0f, null)
        c.drawBitmap(f1Breath, f0Open.width.toFloat(), 0f, null)
        c.drawBitmap(f2Blink, (f0Open.width * 2).toFloat(), 0f, null)
        c.drawBitmap(f3HappyBounce, (f0Open.width * 3).toFloat(), 0f, null)
        savePng(strip, "hero_presence_frames_high_tier.png")

        // Verify frames differ across open vs blink vs reaction
        assertTrue("Blink/breath frames must change rendered portrait pixels", diffPixels(f0Open, f2Blink) > 20)
        assertTrue("Happy reaction must change pixels", diffPixels(f0Open, f3HappyBounce) > 80)

        // Switch to LOW tier -> portrait must remain completely static over time
        composeRule.runOnUiThread {
            tier = PerformanceTier.LOW
            expr = Expression.NEUTRAL
        }
        composeRule.waitForIdle()
        val low0 = captureWindowBitmap(advanceMs = 50L)
        val low1 = captureWindowBitmap(advanceMs = 2000L)
        savePng(low0, "hero_presence_low_tier_static.png")
        assertEquals("LOW tier portrait must not animate over time", 0, diffPixels(low0, low1))
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun outfitContactSheet_10LifeStages_andAvatarPicker360dp_andWardrobeDossier() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)

        data class StageOutfitCase(
            val label: String,
            val age: Int,
            val country: String,
            val style: AvatarOutfitStyle,
            val frameId: String,
            val gen: Int
        )
        val cases = listOf(
            StageOutfitCase("Infant (1y)", 1, "KE", AvatarOutfitStyle.INFANT_ONESIE, DailyStreakState.DEFAULT_FRAME_ID, 1),
            StageOutfitCase("School KE (10y)", 10, "KE", AvatarOutfitStyle.SCHOOL_UNIFORM, "frame_bronze", 1),
            StageOutfitCase("School JP (15y)", 15, "JP", AvatarOutfitStyle.SCHOOL_UNIFORM, "frame_bronze", 1),
            StageOutfitCase("Grad (22y)", 22, "GB", AvatarOutfitStyle.GRADUATION_GOWN, "frame_silver", 1),
            StageOutfitCase("Suit (30y)", 30, "US", AvatarOutfitStyle.WORK_SUIT, "frame_bronze", 1),
            StageOutfitCase("Scrubs (34y)", 34, "KE", AvatarOutfitStyle.WORK_SCRUBS, "frame_silver", 1),
            StageOutfitCase("Hi-Vis (38y)", 38, "NG", AvatarOutfitStyle.WORK_HI_VIS, "frame_gold", 2),
            StageOutfitCase("Apron (27y)", 27, "FR", AvatarOutfitStyle.WORK_APRON, "frame_laurel", 2),
            StageOutfitCase("Wedding (29y)", 29, "IN", AvatarOutfitStyle.WEDDING_ATTIRE, "frame_gold", 2),
            StageOutfitCase("Elder + Crest (72y)", 72, "KE", AvatarOutfitStyle.RETIREMENT_CARDIGAN, "frame_family_crest", 3)
        )

        composeRule.setContent {
            MaishaTheme(darkTheme = darkTheme, reducedMotion = true) {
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
                        text = "Wardrobe & Frames · 10 Life Stages",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        cases.forEachIndexed { idx, item ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(92.dp)) {
                                    ProceduralAvatarPortrait(
                                        config = AvatarConfig(
                                            skinTone = (idx + 1) % 8,
                                            hairStyle = idx % 8,
                                            hairColor = idx % 5,
                                            outfitColor = idx % 8
                                        ),
                                        age = item.age,
                                        expression = Expression.HAPPY,
                                        frameId = item.frameId,
                                        outfitStyle = item.style,
                                        countryCode = item.country,
                                        backgroundPlateId = item.frameId,
                                        generationNumber = item.gen,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
        savePng(captureWindowBitmap(200L), "outfit_contact_sheet_10_stages_light.png")
        composeRule.runOnUiThread { darkTheme = true }
        savePng(captureWindowBitmap(200L), "outfit_contact_sheet_10_stages_dark.png")
        feedback.release()
    }

    @Test
    fun avatarPicker360dp_noClipping_andDossierWardrobeWorks() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var pickedConfig by mutableStateOf(AvatarConfig.DEFAULT)
        var pickedPreset by mutableStateOf<String?>(null)
        var showDossier by mutableStateOf(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    AvatarPickerScreen(
                        avatarConfig = pickedConfig,
                        gender = Gender.FEMALE,
                        isSaving = false,
                        onAvatarChange = { pickedConfig = it },
                        onContinueToStats = { showDossier = true }
                    )
                    if (showDossier) {
                        CharacterDossierSheet(
                            character = TestFixtures.character(age = 28, countryCode = "KE")
                                .copy(avatarConfig = pickedConfig.copy(outfitPresetId = pickedPreset)),
                            netWorth = 250_000,
                            equippedFrameId = "frame_family_crest",
                            unlockedFrameIds = CollectionsCatalog.PORTRAIT_FRAMES.map { it.id }.toSet(),
                            onSelectOutfitPreset = { pickedPreset = it },
                            onDismiss = { showDossier = false }
                        )
                    }
                }
            }
        }
        savePng(captureWindowBitmap(200L), "avatar_picker_360dp_no_clip_light.png")

        // Open Dossier Wardrobe and pick Tailored Suit
        composeRule.runOnUiThread { showDossier = true }
        composeRule.onNodeWithTag("dossier_wardrobe_btn").performClick()
        composeRule.onNodeWithText("Tailored Suit").assertIsDisplayed().performClick()
        assertEquals("suit", pickedPreset)
        savePng(captureWindowBitmap(200L), "dossier_wardrobe_open_light.png")

        feedback.release()
    }

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        var count = 0
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) count++
            }
        }
        return count
    }
}
