package com.maisha.game.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SkillType
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.Medallion
import com.maisha.game.ui.kit.MedallionShape
import com.maisha.game.ui.kit.MedallionSize
import com.maisha.game.ui.kit.MedallionState
import com.maisha.game.ui.kit.SectionHeader
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.flowOf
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
class IconCatalogAndMedallionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun catalog_coversAtLeast90Distinct24dpVectorsAndAllDomainEnums() {
        val entries = AppIcons.catalog
        assertTrue(
            "Expected >= 90 vectors in AppIcons.catalog, found ${entries.size}",
            entries.size >= 90
        )

        val uniqueIds = entries.map { it.id }.toSet()
        assertEquals("Duplicate IDs found in AppIcons.catalog", entries.size, uniqueIds.size)

        entries.forEach { spec ->
            assertEquals("${spec.id} defaultWidth must be 24.dp", 24.dp, spec.vector.defaultWidth)
            assertEquals("${spec.id} defaultHeight must be 24.dp", 24.dp, spec.vector.defaultHeight)
            assertEquals("${spec.id} viewportWidth must be 24f", 24f, spec.vector.viewportWidth, 0.01f)
            assertEquals("${spec.id} viewportHeight must be 24f", 24f, spec.vector.viewportHeight, 0.01f)
        }

        // Every Skill, SchoolClub, AssetType, CareerTrack, Action/Career/Asset category resolves cleanly
        val skillIcons = SkillType.entries.map { AppIcons.forSkill(it) }.toSet()
        assertEquals("Each SkillType must have a unique icon", SkillType.entries.size, skillIcons.size)

        val clubIcons = SchoolClub.entries.map { AppIcons.forSchoolClub(it) }.toSet()
        assertEquals("Each SchoolClub must have a unique icon", SchoolClub.entries.size, clubIcons.size)

        val assetIcons = AssetType.entries.map { AppIcons.forAssetType(it) }.toSet()
        assertEquals("Each AssetType must have a unique icon", AssetType.entries.size, assetIcons.size)

        assertEquals(CareerTrack.entries.size, CareerTrack.entries.map { AppIcons.forCareerTrack(it) }.size)
        assertEquals(ActionCategoryIcon.entries.size, ActionCategoryIcon.entries.map { AppIcons.forActionCategory(it) }.toSet().size)
        assertEquals(CareerCategoryIcon.entries.size, CareerCategoryIcon.entries.map { AppIcons.forCareerCategory(it) }.toSet().size)
        assertEquals(AssetCategoryIcon.entries.size, AssetCategoryIcon.entries.map { AppIcons.forAssetCategory(it) }.toSet().size)
        assertEquals(MainTab.entries.size, MainTab.entries.map { AppIcons.forMainTab(it) }.toSet().size)
        assertEquals(CrimeType.entries.size, CrimeType.entries.map { AppIcons.forCrime(it) }.toSet().size)
        AchievementCategory.entries.forEach { AppIcons.forAchievementCategory(it) }
        RelationType.entries.forEach { AppIcons.forRelation(it) }
        StatType.entries.forEach { AppIcons.forStat(it) }
    }

    @Test
    fun uiSources_containZeroRawEmojiAndZeroMissingAppIconRefs() {
        val mainJavaDir = locateUiSourceDir()
        assertTrue("Expected ui source directory at $mainJavaDir", mainJavaDir.exists())

        val declaredVectors = AppIcons::class.java.declaredMethods
            .filter { m -> m.name.startsWith("get") && m.parameterCount == 0 && ImageVector::class.java.isAssignableFrom(m.returnType) }
            .map { m -> m.name.removePrefix("get") }
            .toSet()

        // Ensure every declared ImageVector (except alias NavCareer -> Career if aliased) is accounted for
        val catalogIds = AppIcons.catalog.map { it.id }.toSet()
        val unregistered = declaredVectors.filter { it !in catalogIds }
        assertTrue(
            "Undeclared/unregistered AppIcons ImageVector properties: $unregistered",
            unregistered.isEmpty()
        )

        val emojiRegex = Regex("[\\x{1F300}-\\x{1FAFF}]")
        val refRegex = Regex("AppIcons\\.([A-Z][A-Za-z0-9_]*)")
        val emojiViolations = mutableListOf<String>()
        val missingIconRefs = mutableListOf<String>()

        mainJavaDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                if (emojiRegex.containsMatchIn(text)) {
                    emojiViolations += "${file.name}: ${emojiRegex.findAll(text).map { it.value }.toList()}"
                }
                refRegex.findAll(text).forEach { match ->
                    val symbol = match.groupValues[1]
                    if (symbol !in declaredVectors) {
                        missingIconRefs += "${file.name} -> AppIcons.$symbol"
                    }
                }
            }

        assertTrue("Raw emoji found in UI files:\n${emojiViolations.joinToString("\n")}", emojiViolations.isEmpty())
        assertTrue("Missing AppIcons references:\n${missingIconRefs.joinToString("\n")}", missingIconRefs.isEmpty())
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun iconSheetAndMedallionStates_captureLightAndDark_360dp_font13() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkTheme) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Medallion Sizes & States",
                            subtitle = "32 / 40 / 56 / 72dp · Normal, Locked, New, Selected",
                            icon = AppIcons.Achievements,
                            tone = Tone.BRAND
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Medallion(
                                icon = AppIcons.SkillGuitar,
                                size = MedallionSize.SM,
                                shape = MedallionShape.CIRCLE,
                                tone = Tone.BRAND,
                                state = MedallionState.NORMAL,
                                contentDescription = "med_sm_normal"
                            )
                            Medallion(
                                icon = AppIcons.ClubFootball,
                                size = MedallionSize.MD,
                                shape = MedallionShape.ROUNDED_SQUARE,
                                tone = Tone.POSITIVE,
                                state = MedallionState.NEW,
                                contentDescription = "med_md_new",
                                onClick = {}
                            )
                            Medallion(
                                icon = AppIcons.HeirloomGem,
                                size = MedallionSize.LG,
                                shape = MedallionShape.CIRCLE,
                                tone = Tone.WARM,
                                state = MedallionState.SELECTED,
                                contentDescription = "med_lg_selected"
                            )
                            Medallion(
                                icon = AppIcons.PrivateJet,
                                size = MedallionSize.XL,
                                shape = MedallionShape.ROUNDED_SQUARE,
                                tone = Tone.INFO,
                                state = MedallionState.LOCKED,
                                contentDescription = "med_xl_locked"
                            )
                        }

                        SectionHeader(
                            title = "Full Duotone Icon Sheet (${AppIcons.catalog.size} icons)",
                            subtitle = "24dp grid · 1.9dp stroke · fill wash + highlight dot",
                            icon = AppIcons.Smarts,
                            tone = Tone.INFO
                        )
                        val tones = listOf(Tone.BRAND, Tone.POSITIVE, Tone.INFO, Tone.WARM, Tone.DANGER)
                        val states = MedallionState.entries
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppIcons.catalog.forEachIndexed { idx, spec ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Medallion(
                                        icon = spec.vector,
                                        size = MedallionSize.MD,
                                        shape = if (idx % 2 == 0) MedallionShape.CIRCLE else MedallionShape.ROUNDED_SQUARE,
                                        tone = tones[idx % tones.size],
                                        state = states[idx % states.size]
                                    )
                                    Text(
                                        text = spec.id.take(9),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Verify clickable Medallion enforces >= 48dp minimum touch target
        val clickableBounds = composeRule.onNodeWithContentDescription("med_md_new").getUnclippedBoundsInRoot()
        assertTrue(
            "Clickable Medallion must meet 48.dp touch target",
            (clickableBounds.bottom - clickableBounds.top) >= 47.dp
        )

        val outDir = File("build/screenshots/icons").apply { mkdirs() }
        for ((dark, name) in listOf(false to "icon_medallion_sheet_light.png", true to "icon_medallion_sheet_dark.png")) {
            composeRule.runOnUiThread { darkTheme = dark }
            val bmp = captureBitmap()
            val outFile = File(outDir, name)
            FileOutputStream(outFile).use { out ->
                assertTrue(bmp.compress(Bitmap.CompressFormat.PNG, 100, out))
            }
            assertTrue("$name should be non-empty", outFile.length() > 4096L)
        }
    }

    private fun locateUiSourceDir(): File {
        val direct = File("src/main/java/com/maisha/game/ui")
        if (direct.exists()) return direct
        return File("app/src/main/java/com/maisha/game/ui")
    }

    private fun captureBitmap(): Bitmap {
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
}
