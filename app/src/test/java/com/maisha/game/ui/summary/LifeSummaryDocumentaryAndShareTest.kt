package com.maisha.game.ui.summary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.HeirCandidatePreview
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.share.ShareAchievementBadge
import com.maisha.game.ui.share.ShareCardComposable
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.share.ShareCardDimensions
import com.maisha.game.ui.share.ShareCardTemplate
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.util.ComposableToImage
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
class LifeSummaryDocumentaryAndShareTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun fakeFeedback(): FeedbackManager =
        FeedbackManager.forTest(appContext(), flowOf(false), flowOf(false))

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(450L)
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

    private fun saveBitmapPng(bitmap: Bitmap, name: String) {
        val dir = File("build/screenshots").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Bitmap $name should be non-empty", file.length() > 4096L)
    }

    private fun buildUiStateForCharacter(
        character: Character,
        netWorth: Int,
        deathCause: String,
        ribbon: LifeRibbon,
        epitaph: String,
        legacyStamp: String,
        careerRecap: String,
        heirs: List<Person> = emptyList(),
        heirPreviews: List<HeirCandidatePreview> = emptyList(),
        showSharePreview: Boolean = false,
        selectedTemplate: ShareCardTemplate = ShareCardTemplate.TOMBSTONE,
        shareDarkTheme: Boolean = false
    ): LifeSummaryUiState {
        val curve = LifeArchetypeEngine.buildLifeCurve(character, netWorth)
        val pins = LifeArchetypeEngine.extractMilestonePins(character)
        val highlights = LifeArchetypeEngine.scoreLifeHighlights(character, netWorth, 5)
        val badges = listOf(
            ShareAchievementBadge(R.string.app_name, "", AchievementCategory.FAMILY),
            ShareAchievementBadge(R.string.monument_highlight_wealth_prosperous, "", AchievementCategory.WEALTH)
        )
        val shareData = ShareCardData(
            characterName = character.name,
            avatarConfig = character.avatarConfig,
            birthYear = character.birthYear,
            deathYear = character.birthYear + character.age,
            ageAtDeath = character.age,
            countryCode = character.countryCode,
            deathCauseLabel = deathCause,
            topStatLabel = "Happiness",
            topStatValue = character.stats.happiness,
            netWorthFormatted = com.maisha.game.util.formatCompactMoney(netWorth, character.countryCode),
            careerHeadline = careerRecap,
            familySummary = if (character.family.isEmpty()) "Walked solo" else "${character.family.size} close bonds",
            legacySentence = "${character.name} lived ${character.age} years with a legacy in progress.",
            achievementBadges = badges,
            ribbon = ribbon,
            epitaph = epitaph,
            legacyStamp = legacyStamp,
            generationNumber = character.generationNumber.coerceAtLeast(1),
            curvePoints = curve,
            milestonePins = pins,
            highlights = highlights,
            ancestryHistory = character.ancestryHistory,
            keyFamilyMembers = character.family.take(6)
        )
        return LifeSummaryUiState(
            isLoading = false,
            character = character,
            deathCauseLabel = deathCause,
            deathFlavorText = "Surrounded by memories at the close of an era.",
            epitaphText = epitaph,
            legacyStamp = legacyStamp,
            netWorth = netWorth,
            careerRecap = careerRecap,
            educationRecap = "University graduate",
            spouseRecap = character.family.firstOrNull { it.relation == RelationType.SPOUSE }?.name ?: "Unmarried",
            closestBondRecap = character.family.maxByOrNull { it.relationshipLevel }?.name ?: "None",
            childrenCount = character.family.count { it.relation == RelationType.CHILD },
            eventHighlights = character.eventLog.filterNot { it.startsWith("── Age ") }.take(4),
            highlights = highlights,
            milestonePins = pins,
            lifeCurve = curve,
            summaryNumbers = LifeSummaryNumbers(
                yearsLived = character.age,
                peakNetWorth = curve.maxOfOrNull { it.netWorth } ?: netWorth,
                jobsHeld = (character.career.jobHistory + listOfNotNull(character.career.currentJob?.title)).distinct().size,
                childrenCount = character.family.count { it.relation == RelationType.CHILD },
                milestonesCount = character.unlockedMilestoneIds.size,
                achievementsUnlocked = badges.size
            ),
            showSecondWindButton = true,
            lifeArchetypeLabel = "Legacy Builder",
            ribbon = ribbon,
            shareCardData = shareData,
            selectedShareTemplate = selectedTemplate,
            shareDarkTheme = shareDarkTheme,
            showSharePreview = showSharePreview,
            eligibleHeirs = heirs,
            heirPreviews = heirPreviews,
            isAdFree = false
        )
    }

    private fun fixture4YearToddler(): Character = TestFixtures.character(
        name = "Ren Watanabe",
        age = 4,
        alive = false,
        countryCode = "JP",
        stats = Stats(health = 35, happiness = 82, smarts = 74, looks = 72, money = 0),
        family = listOf(
            Person(
                id = "mom_jp",
                name = "Hana Watanabe",
                relation = RelationType.MOTHER,
                gender = Gender.FEMALE,
                age = 31,
                relationshipLevel = 94,
                countryCode = "JP"
            )
        )
    ).copy(
        birthCountryCode = "JP",
        eventLog = listOf(
            "── Age 4 ──",
            "Painted a bright sun at preschool.",
            "── Age 2 ──",
            "Took brave first steps."
        )
    )

    private fun fixture45YearAdult(): Character = TestFixtures.character(
        name = "Rafael Morales",
        age = 45,
        alive = false,
        countryCode = "US",
        stats = Stats(health = 40, happiness = 76, smarts = 88, looks = 65, money = 620_000),
        education = EducationState(stage = SchoolStage.GRADUATED),
        career = CareerState(
            currentJob = TestFixtures.job(id = "eng_lead", title = "Chief Systems Architect", level = 5),
            jobHistory = listOf("Junior Dev", "Lead Engineer"),
            yearsAtCurrentJob = 9,
            promotionsEarned = 3
        ),
        family = listOf(
            Person(
                id = "sp_us",
                name = "Elena Morales",
                relation = RelationType.SPOUSE,
                gender = Gender.FEMALE,
                age = 43,
                relationshipLevel = 91,
                isMarried = true,
                stage = RelationshipStage.MARRIED,
                countryCode = "US",
                milestones = listOf(RelationshipMilestone.fromKind(27, MilestoneKind.MARRIED, "Elena Morales"))
            ),
            Person(
                id = "ch_us",
                name = "Mateo Morales",
                relation = RelationType.CHILD,
                age = 17,
                relationshipLevel = 87,
                countryCode = "US",
                occupation = "High School Student"
            )
        ),
        assets = listOf(
            Asset(
                id = "home_us",
                type = AssetType.HOUSE,
                name = "Cedar Hill House",
                purchasePrice = 340_000,
                currentValue = 510_000,
                monthlyUpkeep = 900
            )
        ),
        criminalRecord = CriminalRecord(hasRecord = true, timesArrested = 1, lastArrestAge = 33, notoriety = 35),
        doubleLife = DoubleLifeState(
            activeSecret = SecretIdentity(
                type = SecretIdentityType.SHADOW_OPERATOR,
                codename = "Owl",
                coverStory = "Night Audit"
            )
        )
    ).copy(
        birthCountryCode = "US",
        unlockedMilestoneIds = listOf(
            MilestoneEngine.ID_AGE_18,
            MilestoneEngine.ID_GRADUATED,
            MilestoneEngine.ID_FIRST_JOB,
            MilestoneEngine.ID_MARRIAGE,
            MilestoneEngine.ID_FIRST_CHILD,
            MilestoneEngine.ID_FIRST_HOME
        ),
        yearSnapshots = listOf(
            YearSnapshot(5, 0, 0, 92, 84, 66),
            YearSnapshot(18, 2_000, 2_000, 90, 78, 82),
            YearSnapshot(27, 85_000, 40_000, 86, 89, 86),
            YearSnapshot(34, 420_000, 120_000, 72, 62, 88),
            YearSnapshot(45, 1_130_000, 620_000, 40, 76, 88)
        )
    )

    private fun fixture98YearDynasty(): Pair<Character, List<HeirCandidatePreview>> {
        val heir1 = Person(
            id = "heir_1",
            name = "Zuri Kariuki",
            relation = RelationType.CHILD,
            gender = Gender.FEMALE,
            age = 54,
            relationshipLevel = 92,
            countryCode = "KE",
            occupation = "Supreme Judge",
            stats = Stats(health = 78, happiness = 82, smarts = 91, looks = 74, money = 180_000)
        )
        val heir2 = Person(
            id = "heir_2",
            name = "Kofi Kariuki",
            relation = RelationType.CHILD,
            gender = Gender.MALE,
            age = 48,
            relationshipLevel = 80,
            countryCode = "KE",
            occupation = "Venture Director",
            stats = Stats(health = 81, happiness = 76, smarts = 84, looks = 79, money = 95_000)
        )
        val spouse = Person(
            id = "sp_ke",
            name = "Jabari Kariuki",
            relation = RelationType.SPOUSE,
            gender = Gender.MALE,
            age = 94,
            alive = false,
            relationshipLevel = 96,
            isMarried = true,
            stage = RelationshipStage.MARRIED,
            dateOfPartnership = 28,
            countryCode = "KE"
        )
        val character = TestFixtures.character(
            name = "Wanjiku Kariuki",
            age = 98,
            alive = false,
            countryCode = "KE",
            stats = Stats(health = 15, happiness = 84, smarts = 90, looks = 62, money = 3_200_000),
            education = EducationState(stage = SchoolStage.GRADUATED),
            career = CareerState(
                currentJob = TestFixtures.job(id = "gov", title = "Regional Governor", level = 6),
                jobHistory = listOf("Analyst", "Mayor", "Regional Governor"),
                yearsAtCurrentJob = 16,
                promotionsEarned = 5
            ),
            family = listOf(spouse, heir1, heir2),
            assets = listOf(
                Asset(
                    id = "villa",
                    type = AssetType.HOUSE,
                    name = "Hilltop Estate",
                    purchasePrice = 2_000_000,
                    currentValue = 4_500_000,
                    monthlyUpkeep = 5_000
                ),
                Asset(
                    id = "jet",
                    type = AssetType.PRIVATE_JET,
                    name = "Savanna Jet",
                    purchasePrice = 1_500_000,
                    currentValue = 1_800_000,
                    monthlyUpkeep = 8_000
                )
            ),
            politics = PoliticalState(currentOffice = PoliticalOffice.GOVERNOR),
            generationNumber = 3
        ).copy(
            birthCountryCode = "KE",
            ancestryHistory = listOf(
                AncestryEntry(1, "Kamau Kariuki", "KE", ageAtDeath = 79, cause = "Old Age"),
                AncestryEntry(2, "Nyambura Kariuki", "KE", ageAtDeath = 84, cause = "Natural Causes")
            ),
            unlockedMilestoneIds = listOf(
                MilestoneEngine.ID_AGE_18,
                MilestoneEngine.ID_GRADUATED,
                MilestoneEngine.ID_MARRIAGE,
                MilestoneEngine.ID_FIRST_CHILD,
                MilestoneEngine.ID_AGE_50,
                MilestoneEngine.ID_ELECTED,
                MilestoneEngine.ID_AGE_75,
                MilestoneEngine.ID_WEALTHY
            ),
            yearSnapshots = listOf(
                YearSnapshot(18, 12_000, 12_000, 95, 82, 78),
                YearSnapshot(30, 350_000, 180_000, 88, 90, 85),
                YearSnapshot(50, 2_800_000, 800_000, 76, 86, 89),
                YearSnapshot(75, 6_400_000, 2_100_000, 58, 82, 91),
                YearSnapshot(98, 9_500_000, 3_200_000, 15, 84, 90)
            )
        )
        val previews = listOf(
            HeirCandidatePreview(heir1, 5_700_000, 60, 92, isEldest = true, isPrimaryBeneficiary = true, dominantTraitKey = "heir_trait_scholar", inheritedBusinessesCount = 1),
            HeirCandidatePreview(heir2, 3_800_000, 40, 80, isEldest = false, isPrimaryBeneficiary = false, dominantTraitKey = "heir_trait_prosperous")
        )
        return character to previews
    }

    @Test
    fun documentaryFlow_policyCompliance_reducedMotion_andSkipAll() {
        val (dynastyChar, previews) = fixture98YearDynasty()
        val uiState = buildUiStateForCharacter(
            character = dynastyChar,
            netWorth = 9_500_000,
            deathCause = "Peaceful Old Age",
            ribbon = LifeRibbon.LOADED,
            epitaph = "Built an enduring dynasty with grace and vision.",
            legacyStamp = "GEN 3 DYNASTY FOUNDER",
            careerRecap = "Regional Governor · Level 6",
            heirs = previews.map { it.heir },
            heirPreviews = previews
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 2f, fontScale = 1.3f),
                LocalFeedbackManager provides fakeFeedback()
            ) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    LifeSummaryScreen(
                        uiState = uiState,
                        isAdsInitialized = false,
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
            }
        }

        // Beat 1: Second Wind IS visible ONLY on Tombstone beat + Skip all is visible
        composeRule.onNodeWithTag("doc_skip_all_button").assertIsDisplayed()
        composeRule.onNodeWithTag("second_wind_tombstone_btn").performScrollTo().assertIsDisplayed()

        // Step through Beats 2..7: Second Wind MUST NOT exist on Beats 2..7, Skip all remains visible
        for (expectedBeat in 2..7) {
            composeRule.onNodeWithTag("doc_next_button").performClick()
            composeRule.waitForIdle()
            assertEquals(
                "Second Wind must not appear on beat $expectedBeat",
                0,
                composeRule.onAllNodesWithText(appContext().getString(R.string.btn_watch_second_wind)).fetchSemanticsNodes().size
            )
            composeRule.onNodeWithTag("doc_skip_all_button").assertIsDisplayed()
        }

        // Skip all transitions to full dossier with Heir selection accessible & zero Second Wind overlay
        composeRule.onNodeWithTag("doc_skip_all_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Continue as Zuri").performScrollTo().assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText(appContext().getString(R.string.btn_watch_second_wind)).fetchSemanticsNodes().size
        )
    }

    @Test
    fun renderAllLifeFixturesAndLowTierScreenshots_360dpFont13() {
        val toddler = fixture4YearToddler()
        val adult = fixture45YearAdult()
        val (dynasty, previews) = fixture98YearDynasty()

        val toddlerState = buildUiStateForCharacter(
            toddler, 0, "Tragic Childhood Illness", LifeRibbon.SAINT,
            "Short candles burn with the purest warmth.", "GENTLE ORIGIN", "Nursery"
        )
        val adultState = buildUiStateForCharacter(
            adult, 1_130_000, "Unexpected Stroke", LifeRibbon.CUNNING,
            "Master of two worlds beneath a calm exterior.", "DOUBLE AGENT", "Chief Systems Architect · Level 5"
        )
        val dynastyState = buildUiStateForCharacter(
            dynasty, 9_500_000, "Passed Away Peacefully", LifeRibbon.LOADED,
            "Three generations anchored in courage.", "GEN 3 FOUNDER", "Regional Governor · Level 6",
            heirs = previews.map { it.heir },
            heirPreviews = previews
        )

        var activeState by mutableStateOf(toddlerState)
        var isDark by mutableStateOf(false)
        var tier by mutableStateOf(PerformanceTier.HIGH)
        var beatIndex by mutableStateOf(0)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 2f, fontScale = 1.3f),
                LocalFeedbackManager provides fakeFeedback()
            ) {
                MaishaTheme(darkTheme = isDark, performanceTier = tier, reducedMotion = true) {
                    androidx.compose.runtime.key(activeState.character?.name, beatIndex) {
                        LifeSummaryScreen(
                            uiState = activeState,
                            isAdsInitialized = false,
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
                            onDismissShareError = {},
                            initialBeat = beatIndex
                        )
                    }
                }
            }
        }

        // 4-year short life: Tombstone (Light), Life Curve (Dark), Highlights (Light)
        captureAllWindowsToPng("prompt14_4yr_beat1_tombstone_light.png")
        isDark = true
        beatIndex = 2
        captureAllWindowsToPng("prompt14_4yr_beat3_curve_dark.png")
        isDark = false
        beatIndex = 3
        captureAllWindowsToPng("prompt14_4yr_beat4_highlights_light.png")

        // 45-year adult life: Numbers (Light), Family Montage (Dark), Legacy & Epitaph (Light)
        activeState = adultState
        beatIndex = 1
        captureAllWindowsToPng("prompt14_45yr_beat2_numbers_light.png")
        isDark = true
        beatIndex = 4
        captureAllWindowsToPng("prompt14_45yr_beat5_family_dark.png")
        isDark = false
        beatIndex = 5
        captureAllWindowsToPng("prompt14_45yr_beat6_legacy_light.png")

        // 98-year dynasty: Tombstone Low Tier Dark, Life Curve Light, Heir Selection Light
        activeState = dynastyState
        isDark = true
        tier = PerformanceTier.LOW
        beatIndex = 0
        captureAllWindowsToPng("prompt14_98yr_beat1_tombstone_dark_low.png")
        isDark = false
        tier = PerformanceTier.HIGH
        beatIndex = 2
        captureAllWindowsToPng("prompt14_98yr_beat3_curve_light.png")
        beatIndex = 6
        captureAllWindowsToPng("prompt14_98yr_beat7_heir_light.png")

        // Share picker dialog captures (Light + Dark)
        activeState = dynastyState.copy(
            showSharePreview = true,
            selectedShareTemplate = ShareCardTemplate.HIGHLIGHTS,
            shareDarkTheme = false
        )
        beatIndex = 5
        captureAllWindowsToPng("prompt14_share_picker_highlights_light.png")

        activeState = dynastyState.copy(
            showSharePreview = true,
            selectedShareTemplate = ShareCardTemplate.DYNASTY_TREE,
            shareDarkTheme = true
        )
        captureAllWindowsToPng("prompt14_share_picker_dynasty_dark.png")
    }

    @Test
    fun renderAllFourShareTemplates_1080x1920_lightAndDark_footerMadeWithMaisha() {
        val (dynasty, previews) = fixture98YearDynasty()
        val dynastyState = buildUiStateForCharacter(
            dynasty, 9_500_000, "Passed Away Peacefully", LifeRibbon.LOADED,
            "Three generations anchored in courage.", "GEN 3 FOUNDER", "Regional Governor · Level 6",
            heirs = previews.map { it.heir },
            heirPreviews = previews
        )
        val shareData = requireNotNull(dynastyState.shareCardData)

        // Verify footer wording semantically across a composed template
        composeRule.setContent {
            MaishaTheme(darkTheme = false, reducedMotion = true) {
                ShareCardComposable(
                    data = shareData,
                    template = ShareCardTemplate.HIGHLIGHTS,
                    darkTheme = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Made with Maisha").assertIsDisplayed()

        // Capture full 1080x1920 offscreen PNG bitmaps for every template in Light & Dark
        for (template in ShareCardTemplate.entries) {
            for (dark in listOf(false, true)) {
                val suffix = if (dark) "dark" else "light"
                lateinit var bmp: Bitmap
                composeRule.runOnUiThread {
                    bmp = ComposableToImage.captureComposableAsBitmap(
                        context = composeRule.activity,
                        widthPx = ShareCardDimensions.WIDTH_PX,
                        heightPx = ShareCardDimensions.HEIGHT_PX
                    ) {
                        MaishaTheme(darkTheme = dark, reducedMotion = true) {
                            ShareCardComposable(
                                data = shareData,
                                template = template,
                                darkTheme = dark,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                assertEquals(1080, bmp.width)
                assertEquals(1920, bmp.height)
                saveBitmapPng(bmp, "prompt14_export_${template.name.lowercase()}_$suffix.png")
            }
        }
    }
}
