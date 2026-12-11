package com.maisha.game.ui.main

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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.ActionConfirmSheetContent
import com.maisha.game.ui.components.ActionConfirmSpec
import com.maisha.game.ui.components.ActionOddsTier
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.components.CrimeHeistBoard
import com.maisha.game.ui.components.DoubleLifeBoard
import com.maisha.game.ui.components.HealthWellnessHub
import com.maisha.game.ui.components.LeisureLifestyleBoard
import com.maisha.game.ui.components.PrisonYardBoard
import com.maisha.game.ui.components.RelocationBoard
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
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
class ActionsRedesignUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun uiStateFor(character: Character): LifeUiState = LifeUiState(
        character = character,
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf("leisure_tip")
    )

    private fun toddlerFixture(): Character = TestFixtures.character(
        name = "Baby Kofi",
        age = 2,
        countryCode = "GH",
        stats = Stats(health = 88, happiness = 82, smarts = 62, looks = 75, money = 0)
    )

    private fun adultFixture(): Character = TestFixtures.character(
        name = "Amani Kato",
        age = 29,
        countryCode = "US",
        stats = Stats(health = 64, happiness = 72, smarts = 78, looks = 74, money = 24_500),
        activeConditions = listOf(
            HealthCondition(id = "cond_flu", name = "Seasonal Flu", severity = 2, treated = false, yearsUntreated = 1)
        ),
        career = CareerState(
            currentJob = TestFixtures.job(),
            energyLevel = 82,
            sideHustleDoneThisYear = false
        ),
        lifestyle = LifestyleState(socializedThisYear = true)
    ).copy(
        skills = listOf(
            SkillProgress(SkillType.GUITAR, level = 35),
            SkillProgress(SkillType.PROGRAMMING, level = 65)
        ),
        socialMedia = SocialMediaState(hasAccount = true, followers = 4_200),
        criminalRecord = CriminalRecord(heatLevel = 22, notoriety = 18),
        doubleLife = DoubleLifeState(
            activeSecret = SecretIdentity(
                type = SecretIdentityType.SHADOW_OPERATOR,
                codename = "Nightfox",
                coverStory = "Freelance IT Auditor",
                exposureRisk = 32,
                suspicionLevel = 20,
                alibiStrength = 76
            )
        )
    )

    private fun inmateFixture(): Character = TestFixtures.character(
        name = "Marcus Vega",
        age = 31,
        countryCode = "BR",
        stats = Stats(health = 68, happiness = 42, smarts = 66, looks = 60, money = 1_800),
        criminalRecord = CriminalRecord(
            currentlyIncarcerated = true,
            yearsRemaining = 4,
            totalSentenceYears = 7,
            yearsServed = 3,
            cellblockStanding = 62,
            inmateRivalryHeat = 55,
            paroleBonus = 6,
            prisonJobDoneThisYear = true
        )
    )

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

        val dir = File("build/screenshots/actions_redesign").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    @Test
    fun actionsTab_fixturesAndZones_renderCleanly_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var activeChar by mutableStateOf(adultFixture())
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    ActionsScreen(
                        character = activeChar,
                        uiState = uiStateFor(activeChar),
                        snackbarHostState = SnackbarHostState(),
                        onAttemptCrime = {},
                        onVisitDoctor = { _, _ -> },
                        onSetLifestyleOption = { _, _ -> },
                        onExecuteSideHustle = {},
                        onAdoptPet = {},
                        onCreateSocialAccount = {},
                        onPostSocialContent = {},
                        onMonetizeSocialAccount = {},
                        onPracticeSkill = {},
                        onTakeMasterclass = {},
                        onShowcaseSkill = {},
                        onAdoptBucketGoal = {},
                        onRenewVisa = {},
                        onApplyForCitizenship = {},
                        onTakeDrivingTest = {},
                        onVolunteer = {},
                        onDonateToCharity = {},
                        donationTiers = listOf(100, 1_000, 10_000),
                        onPerformLeisure = {},
                        onActionMessageDismissed = {}
                    )
                }
            }
        }

        // 1. Adult: verify Suggested for you + Care Zone + Used this year + capture Light & Dark
        composeRule.onNodeWithText(context.getString(R.string.action_suggested_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_zone_care_title)).assertIsDisplayed()
        composeRule.onNodeWithText("1 untreated condition").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_used_this_year)).assertIsDisplayed()

        val doctorBounds = composeRule.onAllNodesWithText(context.getString(R.string.act_cat_doctor_health_title))
            .onFirst()
            .getUnclippedBoundsInRoot()
        assertTrue("Doctor card touch height >= 48dp", (doctorBounds.bottom - doctorBounds.top) >= 48.dp)
        assertTrue("Doctor card fits 360dp width", doctorBounds.right <= 360.dp)

        captureWindowToPng("actions_tab_adult_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("actions_tab_adult_dark_f13.png")

        // Verify Risk zone starts behind its own tile and expands on tap
        val riskTitle = context.getString(R.string.action_zone_risk_title)
        composeRule.onNodeWithTag("actions_feed_list").performScrollToNode(hasText(riskTitle))
        composeRule.onNodeWithText(riskTitle).performClick()
        composeRule.waitForIdle()
        val crimeTitle = context.getString(R.string.act_cat_crime_title)
        val doubleLifeTitle = context.getString(R.string.title_double_life)
        composeRule.onNodeWithTag("actions_feed_list").performScrollToNode(hasText(crimeTitle))
        composeRule.onNodeWithText(crimeTitle).assertIsDisplayed()
        composeRule.onNodeWithTag("actions_feed_list").performScrollToNode(hasText(doubleLifeTitle))
        composeRule.onNodeWithText(doubleLifeTitle).assertIsDisplayed()

        // 2. Toddler fixture: Care/Childhood shown cleanly
        composeRule.runOnUiThread {
            darkMode = false
            activeChar = toddlerFixture()
        }
        composeRule.onAllNodesWithText(context.getString(R.string.act_cat_childhood_title))
            .onFirst()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.act_cat_relocate_title)).assertDoesNotExist()
        captureWindowToPng("actions_tab_toddler_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("actions_tab_toddler_dark_f13.png")

        // 3. Inmate fixture: PrisonYardBoard as primary zone, unavailable zones hidden
        composeRule.runOnUiThread {
            darkMode = false
            activeChar = inmateFixture()
        }
        composeRule.onNodeWithText(context.getString(R.string.action_zone_prison_primary)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_zone_care_title)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.action_zone_earn_title)).assertDoesNotExist()
        captureWindowToPng("actions_tab_inmate_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("actions_tab_inmate_dark_f13.png")

        // Tapping escape breakout triggers odds-in-words SheetScaffold confirmation
        val escapeBtn = context.getString(R.string.btn_escape_breakout)
        composeRule.onNodeWithTag("actions_prison_list").performScrollToNode(hasText(escapeBtn))
        composeRule.onNodeWithText(escapeBtn).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.action_odds_label)).assertIsDisplayed()
    }

    @Test
    fun migratedSheets_renderInLightAndDark_360dp_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val adult = adultFixture()
        val inmate = inmateFixture()
        val crimeEngine = CrimeEngine()
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

        var activeSheet by mutableStateOf("health")
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.surface)
                    ) {
                        when (activeSheet) {
                            "health" -> SheetScaffoldContent(
                                title = context.getString(R.string.act_cat_doctor_health_title),
                                subtitle = "1 untreated condition",
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.DOCTOR_HEALTH),
                                tone = Tone.DANGER,
                                onDismiss = {}
                            ) {
                                HealthWellnessHub(
                                    character = adult,
                                    onVisitDoctor = { _, _ -> },
                                    onSetLifestyleOption = { _, _ -> },
                                    onDismiss = {}
                                )
                            }

                            "leisure" -> SheetScaffoldContent(
                                title = context.getString(R.string.act_cat_mind_body_title),
                                subtitle = context.getString(R.string.act_cat_mind_body_desc),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.MIND_BODY),
                                tone = Tone.POSITIVE,
                                onDismiss = {}
                            ) {
                                LeisureLifestyleBoard(
                                    character = adult,
                                    onPerformLeisure = {},
                                    onDismiss = {}
                                )
                            }

                            "skills" -> SheetScaffoldContent(
                                title = context.getString(R.string.action_zone_grow_title),
                                subtitle = context.getString(R.string.action_subtitle_practice_masterclasses),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.SKILLS_MASTERY),
                                tone = Tone.WARM,
                                onDismiss = {}
                            ) {
                                SkillsMasteryBoard(
                                    character = adult,
                                    yearQuests = emptyList(),
                                    onPracticeSkill = {},
                                    onTakeMasterclass = {},
                                    onShowcaseSkill = {}
                                )
                            }

                            "hustles" -> SheetScaffoldContent(
                                title = context.getString(R.string.section_jobs_side_hustles),
                                subtitle = context.getString(R.string.action_subtitle_gigs_jobs),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES),
                                tone = Tone.BRAND,
                                onDismiss = {}
                            ) {
                                SideHustlesBoard(
                                    character = adult,
                                    careerEngine = careerEngine,
                                    yearQuests = emptyList(),
                                    showSocialMediaActions = true,
                                    showJobsAndHustles = true,
                                    showStudentPartTime = true,
                                    showSideHustleActions = true,
                                    onCreateSocialAccount = {},
                                    onPostSocialContent = {},
                                    onMonetizeSocialAccount = {},
                                    onRestStudentEnergy = {},
                                    onWorkPartTime = {},
                                    onQuitPartTimeJob = {},
                                    onExecuteSideHustle = {},
                                    onTrainTalent = {},
                                    onSignEndorsement = {},
                                    onDropEndorsement = {}
                                )
                            }

                            "crime" -> SheetScaffoldContent(
                                title = context.getString(R.string.act_cat_crime_title),
                                subtitle = context.getString(R.string.act_cat_crime_desc),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.CRIME),
                                tone = Tone.DANGER,
                                onDismiss = {}
                            ) {
                                CrimeHeistBoard(
                                    character = adult,
                                    crimeEngine = crimeEngine,
                                    onAttemptStreetCrime = {},
                                    onAttemptTargetedCrime = {},
                                    onCaseTarget = {},
                                    onLayLow = {},
                                    onBribeInformant = {},
                                    onRequestExpungement = {}
                                )
                            }

                            "prison" -> SheetScaffoldContent(
                                title = context.getString(R.string.act_cat_prison_title),
                                subtitle = context.getString(R.string.action_zone_prison_subtitle),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.PRISON),
                                tone = Tone.DANGER,
                                onDismiss = {}
                            ) {
                                PrisonYardBoard(
                                    character = inmate,
                                    crimeEngine = crimeEngine,
                                    onPerformActivity = {}
                                )
                            }

                            "relocation" -> SheetScaffoldContent(
                                title = context.getString(R.string.act_cat_relocate_title),
                                subtitle = context.getString(R.string.act_cat_relocate_desc),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.RELOCATION),
                                tone = Tone.INFO,
                                onDismiss = {}
                            ) {
                                RelocationBoard(
                                    character = adult,
                                    onRenewVisa = {},
                                    onApplyForCitizenship = {},
                                    onTakeDrivingTest = {},
                                    onRelocate = {},
                                    onDismiss = {}
                                )
                            }

                            "double_life" -> SheetScaffoldContent(
                                title = context.getString(R.string.sheet_double_life_title),
                                subtitle = context.getString(R.string.sheet_double_life_subtitle),
                                leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.DOUBLE_LIFE),
                                tone = Tone.WARM,
                                onDismiss = {}
                            ) {
                                DoubleLifeBoard(
                                    character = adult,
                                    onAdoptSecret = { _, _, _ -> },
                                    onPlantAlibi = {},
                                    onScrubTracks = {},
                                    onExploitSecret = {},
                                    onComeClean = {}
                                )
                            }

                            else -> ActionConfirmSheetContent(
                                spec = ActionConfirmSpec(
                                    title = context.getString(R.string.prison_escape_title),
                                    subtitle = context.getString(R.string.action_confirm_risk_header),
                                    description = context.getString(R.string.desc_breakout_danger),
                                    confirmLabel = context.getString(R.string.btn_escape_breakout),
                                    oddsTier = ActionOddsTier.LONG_SHOT,
                                    riskLevel = ActivityRiskLevel.UNDERWORLD,
                                    isDestructive = true,
                                    leadingIcon = AppIcons.PrisonEscape
                                ),
                                onConfirm = {},
                                onDismiss = {}
                            )
                        }
                    }
                }
            }
        }

        val sheets = listOf(
            "health" to "sheet_health_hub",
            "leisure" to "sheet_leisure",
            "skills" to "sheet_skills",
            "hustles" to "sheet_side_hustles",
            "crime" to "sheet_crime_heists",
            "prison" to "sheet_prison_yard",
            "relocation" to "sheet_relocation",
            "double_life" to "sheet_double_life",
            "confirm" to "sheet_confirm_odds"
        )

        for ((key, filePrefix) in sheets) {
            composeRule.runOnUiThread {
                activeSheet = key
                darkMode = false
            }
            captureWindowToPng("${filePrefix}_light_f13.png")

            composeRule.runOnUiThread { darkMode = true }
            captureWindowToPng("${filePrefix}_dark_f13.png")
        }
    }
}
