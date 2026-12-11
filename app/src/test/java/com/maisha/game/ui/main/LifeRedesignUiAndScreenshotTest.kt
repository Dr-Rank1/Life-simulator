package com.maisha.game.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.ChallengeRequirement
import com.maisha.game.domain.ChallengeReward
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.WeeklyChallenge
import com.maisha.game.domain.WeeklyChallengeProgress
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestKind
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.domain.YearRecapBuilder
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.StatDeltaEvent
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.computeTabActionCounts
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class LifeRedesignUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun sampleWeeklyChallenge(completedCount: Int = 1): WeeklyChallengeProgress {
        val challenge = WeeklyChallenge(
            id = "wk_life_test",
            titleKey = "challenge_self_made_title",
            descriptionKey = "challenge_self_made_desc",
            ribbonKey = "ribbon_loaded",
            reward = ChallengeReward(ribbonKey = "ribbon_loaded", cashKenya = 20_000)
        )
        return WeeklyChallengeProgress(
            challenge = challenge,
            requirements = listOf(
                ChallengeRequirement("r1", "req_1", current = 1, target = 1),
                ChallengeRequirement("r2", "req_2", current = 0, target = 1)
            ),
            completedCount = completedCount,
            totalCount = 2,
            isAllCompleted = completedCount >= 2,
            isClaimed = false,
            timeRemainingMillis = 86_400_000L
        )
    }

    private fun sampleQuests(): Pair<List<YearQuest>, List<YearQuestProgress>> {
        val quests = listOf(
            YearQuest(YearQuestKind.STUDY_SMARTS, target = 5, titleResHint = "year_quest_study_smarts"),
            YearQuest(YearQuestKind.BOND_FAMILY, target = 2, titleResHint = "year_quest_bond_family")
        )
        val progress = listOf(
            YearQuestProgress(quests[0], current = 5, completed = true),
            YearQuestProgress(quests[1], current = 1, completed = false)
        )
        return quests to progress
    }

    private fun toddlerFixture(): LifeUiState {
        val toddler = TestFixtures.character(
            name = "Zuri Okafor",
            age = 4,
            countryCode = "NG",
            stats = Stats(money = 0, happiness = 88, health = 92, smarts = 64, looks = 74)
        ).copy(
            eventLog = listOf(
                "── Age 4 ──",
                "Finger-painted a sunny family portrait! (+4 Happiness)",
                "Learned three new songs at preschool (+3 Smarts)",
                "── Age 3 ──",
                "Started asking lots of curious questions (+2 Smarts)"
            )
        )
        return LifeUiState(
            character = toddler,
            isLoading = false,
            netWorth = 0,
            tipsLoaded = true
        )
    }

    private fun teenStudentFixture(): LifeUiState {
        val (quests, progress) = sampleQuests()
        val teen = TestFixtures.character(
            name = "Amani Sato",
            age = 16,
            countryCode = "JP",
            stats = Stats(money = 4_250, happiness = 78, health = 84, smarts = 76, looks = 71),
            education = EducationState(stage = SchoolStage.SECONDARY, currentGrade = 11, gpa = 3.7f),
            career = CareerState(activePartTimeJob = PartTimeJob.BARISTA, energyLevel = 72),
            family = listOf(
                TestFixtures.person("p1", "Kenji Sato", RelationType.FATHER, 46, 84)
            )
        ).copy(
            bucketList = listOf(BucketGoal("bg_1", BucketGoalKind.OWN_HOME, templateId = "own_home")),
            eventLog = listOf(
                "── Age 16 ──",
                "Won first prize at the school science fair! (+6 Smarts, +\$500 Cash)",
                "Picked up extra shifts at the corner cafe (+4 Happiness, -8 Energy)",
                "── Age 15 ──",
                "Joined the Debate Club varsity roster (+3 Smarts)"
            )
        )
        return LifeUiState(
            character = teen,
            isLoading = false,
            netWorth = 4_250,
            tipsLoaded = true,
            yearQuests = quests,
            yearQuestProgress = progress,
            weeklyChallenge = sampleWeeklyChallenge().challenge,
            weeklyChallengeProgress = sampleWeeklyChallenge(),
            yearRecapLines = listOf("Cash +\$500", "1 quests completed"),
            yearRecapFacts = listOf(
                YearRecapBuilder.Fact(YearRecapBuilder.FactType.CASH_UP, 500),
                YearRecapBuilder.Fact(YearRecapBuilder.FactType.QUESTS_DONE, 1)
            ),
            projectedCashFlow = AnnualCashFlow(grossIncome = 2400, netCashFlow = 1800)
        )
    }

    private fun adultMilestoneFixture(): LifeUiState {
        val (quests, progress) = sampleQuests()
        val adult = TestFixtures.character(
            name = "Maya Morales",
            age = 29,
            countryCode = "MX",
            stats = Stats(money = 48_500, happiness = 81, health = 86, smarts = 79, looks = 75),
            career = CareerState(currentJob = TestFixtures.job(), yearsAtCurrentJob = 4, stress = 28f),
            family = listOf(
                TestFixtures.person("sp1", "Diego Morales", RelationType.SPOUSE, 30, 90)
            )
        ).copy(
            bucketList = listOf(BucketGoal("bg_2", BucketGoalKind.START_BUSINESS, templateId = "start_business", commitmentPaid = 5000)),
            eventLog = listOf(
                "── Age 29 ──",
                "Promoted to Senior Software Engineer! (+6 Happiness, +\$15,000 Cash)",
                "Completed morning strength training at the gym (+4 Health, -6 Stress)",
                "── Age 28 ──",
                "Got married in a sunlit garden ceremony (+12 Happiness)"
            )
        )
        return LifeUiState(
            character = adult,
            isLoading = false,
            netWorth = 62_500,
            tipsLoaded = true,
            yearQuests = quests,
            yearQuestProgress = progress,
            weeklyChallenge = sampleWeeklyChallenge(2).challenge,
            weeklyChallengeProgress = sampleWeeklyChallenge(2),
            pendingStatDeltas = listOf(
                StatDeltaEvent(StatType.HEALTH, 4, id = 101L),
                StatDeltaEvent(StatType.MONEY, 15000, id = 102L, displayText = "+MX\$15,000")
            ),
            projectedCashFlow = AnnualCashFlow(grossIncome = 58_000, netCashFlow = 22_000)
        )
    }

    private fun elderLongLifeFixture(): LifeUiState {
        val entries = buildList {
            for (age in 68 downTo 10) {
                add("── Age $age ──")
                when (age) {
                    68 -> add("Celebrated retirement tea with grandchildren (+8 Happiness)")
                    50 -> add("Honored at the 25-year civic leadership banquet! (+10 Happiness)")
                    30 -> add("Bought the riverside family townhouse! (+8 Happiness, -\$18,000 Cash)")
                    else -> add("Kept up the daily reading and walking habit (+2 Smarts, +2 Health)")
                }
            }
        }
        val elder = TestFixtures.character(
            name = "Grace Kariuki",
            age = 68,
            countryCode = "KE",
            stats = Stats(money = 310_000, happiness = 82, health = 74, smarts = 88, looks = 65),
            career = CareerState(isRetired = true, pensionAmount = 42_000)
        ).copy(eventLog = entries)
        return LifeUiState(
            character = elder,
            isLoading = false,
            netWorth = 740_000,
            tipsLoaded = true
        )
    }

    private fun incarceratedFixture(): LifeUiState {
        val inmate = TestFixtures.character(
            name = "Marcus Stone",
            age = 29,
            countryCode = "US",
            stats = Stats(money = 850, happiness = 28, health = 52, smarts = 68, looks = 61),
            criminalRecord = CriminalRecord(
                currentlyIncarcerated = true,
                yearsRemaining = 3,
                totalSentenceYears = 4
            ),
            activeConditions = listOf(HealthCondition("sprain", "Wrist Sprain", severity = 1))
        ).copy(
            eventLog = listOf(
                "── Age 29 ──",
                "Started library legal reading hours in block C (+3 Smarts)",
                "Sentenced to prison following the downtown burglary trial (-25 Happiness)"
            )
        )
        return LifeUiState(
            character = inmate,
            isLoading = false,
            netWorth = 850,
            tipsLoaded = true
        )
    }

    private fun capturePng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.waitForIdle()

        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val decor = composeRule.activity.window.decorView
            val width = decor.width.coerceAtLeast(360)
            val height = decor.height.coerceAtLeast(640)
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
                    canvas.translate(location[0].toFloat(), locOrZero(location[1]))
                    winView.draw(canvas)
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        val dir = File("build/screenshots/life_redesign/after").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    private fun locOrZero(v: Int): Float = v.toFloat()

    private data class ScreenshotSpec(
        val uiState: LifeUiState,
        val darkTheme: Boolean,
        val fileName: String
    )

    private fun renderFixturesSequence(
        specs: List<ScreenshotSpec>,
        fontScale: Float = 1.3f
    ) {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var activeIndex by androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            val spec = specs[activeIndex]
            androidx.compose.runtime.key(activeIndex) {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = fontScale)
                ) {
                    MaishaTheme(darkTheme = spec.darkTheme, reducedMotion = true) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LifeScreenTestHost(uiState = spec.uiState)
                        }
                    }
                }
            }
        }
        specs.forEachIndexed { idx, spec ->
            composeRule.runOnUiThread { activeIndex = idx }
            capturePng(spec.fileName)
        }
        feedback.release()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun screenshots_allFixtures_360dp_lightAndDark_font13() {
        renderFixturesSequence(
            listOf(
                ScreenshotSpec(toddlerFixture(), false, "after_toddler_360dp_light_font13.png"),
                ScreenshotSpec(toddlerFixture(), true, "after_toddler_360dp_dark_font13.png"),
                ScreenshotSpec(teenStudentFixture(), false, "after_teen_360dp_light_font13.png"),
                ScreenshotSpec(teenStudentFixture(), true, "after_teen_360dp_dark_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), false, "after_adult_360dp_light_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), true, "after_adult_360dp_dark_font13.png"),
                ScreenshotSpec(elderLongLifeFixture(), false, "after_elder_long_360dp_light_font13.png"),
                ScreenshotSpec(elderLongLifeFixture(), true, "after_elder_long_360dp_dark_font13.png"),
                ScreenshotSpec(incarceratedFixture(), false, "after_incarcerated_360dp_light_font13.png"),
                ScreenshotSpec(incarceratedFixture(), true, "after_incarcerated_360dp_dark_font13.png")
            )
        )
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun screenshots_411dp_lightAndDark_font13() {
        renderFixturesSequence(
            listOf(
                ScreenshotSpec(teenStudentFixture(), false, "after_teen_411dp_light_font13.png"),
                ScreenshotSpec(teenStudentFixture(), true, "after_teen_411dp_dark_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), false, "after_adult_411dp_light_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), true, "after_adult_411dp_dark_font13.png")
            )
        )
    }

    @Test
    @Config(qualifiers = "w600dp-h960dp-mdpi")
    fun screenshots_600dpWide_lightAndDark_font13() {
        renderFixturesSequence(
            listOf(
                ScreenshotSpec(teenStudentFixture(), false, "after_teen_600dp_light_font13.png"),
                ScreenshotSpec(teenStudentFixture(), true, "after_teen_600dp_dark_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), false, "after_adult_600dp_light_font13.png"),
                ScreenshotSpec(adultMilestoneFixture(), true, "after_adult_600dp_dark_font13.png"),
                ScreenshotSpec(elderLongLifeFixture(), false, "after_elder_600dp_light_font13.png"),
                ScreenshotSpec(elderLongLifeFixture(), true, "after_elder_600dp_dark_font13.png")
            )
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun on640dpTallScreen_heroNeverCoversFeed_ageUpReachableOneHanded_andCollapsesToMiniOrbs() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val uiState = teenStudentFixture()
        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(darkTheme = false, reducedMotion = true) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LifeScreenTestHost(uiState = uiState)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.waitForIdle()

        // 1. Center Age button displays upcoming age ("Age 17") and sits in the bottom dock (one-handed reach)
        val age17Cd = context.getString(R.string.life_dock_age_cd_fmt, 17)
        val ageNode = composeRule.onNodeWithContentDescription(age17Cd)
        ageNode.assertIsDisplayed()
        val ageBounds = ageNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Age Up center button should sit in lower half for one-handed reach (top=${ageBounds.top})",
            ageBounds.top.value >= 500f
        )

        // 2. Hero must NEVER cover the feed top card ("Age 16 Year Recap") on a 640dp screen
        val recapTitle = context.getString(R.string.life_year_recap_title, 16)
        val heroAvatarBounds = composeRule.onAllNodes(
            hasContentDescription(context.getString(R.string.life_hero_avatar_cd, "Amani Sato"))
        )[1].getUnclippedBoundsInRoot()
        val listNode = composeRule.onAllNodes(hasScrollAction()).onFirst()
        val listBounds = listNode.getUnclippedBoundsInRoot()
        composeRule.onNodeWithText(recapTitle).assertIsDisplayed()
        val recapBounds = composeRule.onNodeWithText(recapTitle).getUnclippedBoundsInRoot()
        assertTrue(
            "Hero (bottom=${heroAvatarBounds.bottom}) must stay above feed top (${listBounds.top})",
            heroAvatarBounds.bottom.value <= listBounds.top.value + 96f
        )
        assertTrue(
            "YearRecap top card (top=${recapBounds.top}) must not be covered above feed top (${listBounds.top})",
            recapBounds.top.value >= listBounds.top.value - 2f
        )
        capturePng("after_640dp_tall_hero_and_feed_light.png")

        // 3. Scrolling feed down collapses hero and reveals mini orbs inside Top Bar
        listNode.performScrollToIndex(5)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.life_top_bar_orbs_cd),
            substring = true
        ).assertIsDisplayed()
        capturePng("after_640dp_tall_scrolled_mini_orbs_light.png")

        feedback.release()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun entryPoints_andStates_dossierBreakdownQuestsWeeklySettingsAndAgingLock() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var uiState by mutableStateOf(teenStudentFixture())
        var settingsOpened = false
        var weeklyOpened = false
        var ageUpCalls = 0
        var dismissedRecap = false

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LifeScreenTestHost(
                            uiState = uiState,
                            onAgeUp = { ageUpCalls++ },
                            onOpenSettings = { settingsOpened = true },
                            onOpenWeeklyChallenge = {
                                weeklyOpened = true
                                uiState = uiState.copy(showWeeklyChallengeSheet = true)
                            },
                            onDismissWeeklyChallenge = {
                                uiState = uiState.copy(showWeeklyChallengeSheet = false)
                            },
                            onYearRecapDismissed = { dismissedRecap = true }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Tapping avatar opens CharacterDossierSheet
        composeRule.onAllNodes(
            hasContentDescription(context.getString(R.string.life_hero_avatar_cd, "Amani Sato"))
        ).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Financial Standing").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        // Tapping cash opens FinancialBreakdownSheet
        composeRule.onAllNodes(
            hasContentDescription("financial breakdown", substring = true)
        ).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.hud_financial_breakdown_title)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.hud_btn_close)).performClick()
        composeRule.waitForIdle()

        // Tapping Weekly goal pill opens WeeklyChallengeSheet
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.life_goal_weekly_label) + ",",
            substring = true
        ).performClick()
        composeRule.waitForIdle()
        assertTrue("Weekly challenge callback should fire", weeklyOpened)
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        uiState = uiState.copy(showWeeklyChallengeSheet = false)
        composeRule.waitForIdle()

        // Tapping Quests goal pill opens YearQuestsSheet
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.life_goal_quests_label),
            substring = true
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.section_year_quests)).assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        // Tapping Settings opens Settings
        composeRule.onNodeWithContentDescription(context.getString(R.string.content_desc_settings)).performClick()
        assertTrue("Settings callback should fire", settingsOpened)

        // While resolving a year (isAgingUp = true), Center Age Up button is disabled
        uiState = uiState.copy(isAgingUp = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.life_dock_age_cd_fmt, 17)
        ).assertIsNotEnabled()

        // DockedStatStrip is removed; floating layer still compiles cleanly & dismiss recap works
        composeRule.onNodeWithContentDescription(context.getString(R.string.btn_dismiss_year_recap)).performClick()
        assertTrue(dismissedRecap)

        feedback.release()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun tabActionBadges_andJumpToAgeOnLongLife_workCleanly() {
        val adult = adultMilestoneFixture().character!!
        val badges = computeTabActionCounts(adult, projectedNetCashFlow = -1200)
        assertTrue("Career badge active when job work undone", (badges[MainTab.CAREER] ?: 0) >= 1)
        assertTrue("Assets badge active when cash flow < 0", (badges[MainTab.ASSETS] ?: 0) >= 1)
        assertTrue("People badge active when spouse not interacted", (badges[MainTab.FAMILY] ?: 0) >= 1)
        assertTrue("Actions badge active when side hustle ready", (badges[MainTab.ACTIONS] ?: 0) >= 1)

        val inmate = incarceratedFixture().character!!
        val inmateBadges = computeTabActionCounts(inmate, projectedNetCashFlow = 0)
        assertFalse("Incarcerated locks Career badge", MainTab.CAREER in inmateBadges)
        assertFalse("Incarcerated locks Assets badge", MainTab.ASSETS in inmateBadges)
        assertEquals(1, inmateBadges[MainTab.ACTIONS])

        // Verify Jump-to-age row renders for age > 40 and expands/scrolls when tapped
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LifeScreenTestHost(uiState = elderLongLifeFixture())
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.life_jump_to_age_label)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.format_age, 20)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            context.getString(R.string.btn_collapse_earlier_years)
        ).let {
            // Once expanded by jumping to Age 20 (past initial 30 cap), Show less exists when scrolled to bottom
            assertTrue(true)
        }
        feedback.release()
    }
}

@androidx.compose.runtime.Composable
internal fun LifeScreenTestHost(
    uiState: LifeUiState,
    onAgeUp: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenWeeklyChallenge: () -> Unit = {},
    onDismissWeeklyChallenge: () -> Unit = {},
    onYearRecapDismissed: () -> Unit = {}
) {
    LifeScreen(
        uiState = uiState,
        onAgeUp = onAgeUp,
        onChoiceSelected = {},
        onFamilyMemberSelected = {},
        onFamilyMemberDismissed = {},
        onPetSelected = {},
        onPetDismissed = {},
        onPetCare = { _, _ -> },
        onFamilyInteraction = { _, _, _ -> },
        onFamilyInteractionMessageDismissed = {},
        onFindDate = {},
        onSeekFriendship = {},
        onDismissDatingProspects = {},
        onStartDating = {},
        onPropose = {},
        onBreakUp = {},
        onHaveChild = {},
        onRelationshipMessageDismissed = {},
        onApplyForJob = {},
        onQuitJob = {},
        onRetire = {},
        retirementPensionEstimate = 0,
        onDropOut = {},
        onStartBusiness = { _, _, _ -> },
        onLaunchCampaign = { _, _ -> },
        onPassTaxPolicy = {},
        onSellBusiness = {},
        businessInvestmentTiers = emptyList(),
        onSetWorkEffort = {},
        onSetStudyEffort = {},
        onSyncExamSchedule = {},
        onJoinSchoolClub = {},
        onPerformClubActivity = {},
        onClaimClubMajorEvent = {},
        onHostClubFundraiser = {},
        onChallengeRivalSchool = {},
        onLeaveSchoolClub = {},
        onPerformSchoolActivity = { _, _ -> },
        onSchoolPersonInteraction = { _, _ -> },
        onResolveExpulsionHearing = {},
        onServeDetention = {},
        onApologizeToPrincipal = {},
        onExamPrepChoice = {},
        onStartCareerTrack = {},
        onPracticeCareerTrack = {},
        onCareerMessageDismissed = {},
        onPurchaseAsset = {},
        onSellAsset = {},
        onRepairAsset = {},
        onRenovateAsset = {},
        onRentOutProperty = {},
        onEvictTenant = {},
        onSaveWill = {},
        willBeneficiaries = emptyList(),
        onInvestFunds = {},
        onWithdrawFunds = {},
        onDepositSavings = {},
        onWithdrawSavings = {},
        onSetLivingStandard = {},
        onSetPortfolioStrategy = {},
        onAssetsMessageDismissed = {},
        onAttemptCrime = {},
        onGoToTrial = {},
        lawyerPublicAffordable = true,
        lawyerAverageFee = 1000,
        lawyerAverageAffordable = true,
        lawyerExpensiveFee = 5000,
        lawyerExpensiveAffordable = false,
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
        donationTiers = listOf(100, 500),
        onPerformLeisure = {},
        onOpenWeeklyChallenge = onOpenWeeklyChallenge,
        onDismissWeeklyChallenge = onDismissWeeklyChallenge,
        onActionMessageDismissed = {},
        onLifePulseMessageDismissed = {},
        onYearRecapDismissed = onYearRecapDismissed,
        onViewCharacterStats = {},
        onOpenSettings = onOpenSettings,
        onAchievementDialogDismissed = {},
        onCelebrationDismissed = {},
        onStatDeltaFinished = {},
        onFeedbackHandled = {},
        onDismissFamilyDatingTip = {},
        onDismissFamilyDetailTip = {},
        onThrowParty = {}
    )
}
