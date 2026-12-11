package com.maisha.game.ui.main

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.AcademicDossierCard
import com.maisha.game.ui.components.CareerAdvisorPanel
import com.maisha.game.ui.components.CareerHeroCard
import com.maisha.game.ui.components.ClubProgressAndRivalPanel
import com.maisha.game.ui.components.JobOpportunityCard
import com.maisha.game.ui.components.UniversityProgressOverview
import com.maisha.game.ui.components.WorkplaceRosterSheet
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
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
class CareerRedesignUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun avatarFor(seedIdx: Int): AvatarConfig = AvatarConfig(
        skinTone = seedIdx % AvatarConfig.SKIN_TONE_COUNT,
        hairStyle = seedIdx % AvatarConfig.HAIR_STYLE_COUNT,
        hairColor = seedIdx % AvatarConfig.HAIR_COLOR_COUNT,
        outfitColor = seedIdx % AvatarConfig.OUTFIT_COLOR_COUNT,
        accessoryId = if (seedIdx % 2 == 0) seedIdx % AvatarConfig.ACCESSORY_COUNT else null
    )

    private fun testUiState(character: Character): LifeUiState = LifeUiState(
        character = character,
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf(
            "assets_markets_tip",
            "family_dating_tip",
            "family_detail_tip",
            "leisure_tip"
        )
    )

    private fun toddlerFixture(): Character = TestFixtures.character(
        name = "Amani Okafor",
        age = 4,
        countryCode = "NG",
        stats = Stats(health = 90, happiness = 88, smarts = 60, looks = 75, money = 0)
    )

    private fun studentFixture(countryCode: String = "KE"): Character = TestFixtures.character(
        name = "Zuri Kamau",
        age = 12,
        countryCode = countryCode,
        stats = Stats(health = 84, happiness = 76, smarts = 78, looks = 68, money = 500),
        education = EducationState(
            stage = SchoolStage.PRIMARY,
            schoolName = "Westlands Academy",
            currentGrade = 6,
            gpa = 3.45f,
            plannedStudyEffort = StudyEffort.NORMAL,
            schoolClub = SchoolClub.DEBATE,
            clubRank = ClubRank.OFFICER,
            clubSkill = 48,
            clubPrestige = 40,
            clubAwardsWon = 2,
            clubLetterJacket = false,
            schoolPeople = listOf(
                SchoolPerson(
                    id = "sp_1",
                    name = "Tariq Njoroge",
                    role = SchoolRole.BEST_CLASSMATE,
                    gender = Gender.MALE,
                    age = 12,
                    relationshipLevel = 80,
                    avatarConfig = avatarFor(1)
                ),
                SchoolPerson(
                    id = "sp_2",
                    name = "Ms. Patel",
                    role = SchoolRole.TEACHER,
                    gender = Gender.FEMALE,
                    age = 38,
                    relationshipLevel = 65,
                    subject = "Science",
                    avatarConfig = avatarFor(2)
                )
            )
        )
    )

    private fun universityFixture(): Character = TestFixtures.character(
        name = "Hana Sato",
        age = 20,
        countryCode = "JP",
        stats = Stats(health = 78, happiness = 74, smarts = 82, looks = 70, money = 12_000),
        education = EducationState(
            stage = SchoolStage.UNIVERSITY,
            schoolName = "Tokyo Tech Institute",
            currentGrade = 2,
            gpa = 3.55f,
            universityMajor = UniversityMajor.COMPUTER_SCIENCE,
            studentLoanBalance = 42_000,
            plannedStudyEffort = StudyEffort.HARD,
            kcpePassed = true,
            kcseGrade = "A-"
        )
    )

    private fun employedFixture(
        performance: Float = 78f,
        yearsAtCurrentJob: Int = 1,
        includeMentor: Boolean = true
    ): Character {
        val job = Job(
            id = "software_dev",
            title = "Senior Developer",
            minEducation = SchoolStage.UNIVERSITY,
            baseSalary = 128_000,
            level = 3,
            performanceScore = performance.toInt()
        )
        return TestFixtures.character(
            name = "Leo Mensah",
            age = 28,
            countryCode = "US",
            avatarConfig = avatarFor(0),
            stats = Stats(health = 79, happiness = 75, smarts = 80, looks = 69, money = 54_000),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE
            ),
            career = CareerState(
                currentJob = job,
                companyName = "Acacia Cloud Systems",
                performance = performance,
                stress = 42f,
                bossRelationship = 25,
                yearsAtCurrentJob = yearsAtCurrentJob,
                plannedWorkEffort = WorkEffort.NORMAL,
                jobHistory = listOf("Junior Developer", "Mid-Level Developer"),
                workplaceRoster = listOf(
                    WorkplacePerson(
                        id = "wp_boss",
                        name = "Evelyn Mensah",
                        role = "Engineering VP",
                        relationshipLevel = 68,
                        competence = 84,
                        strictness = 62,
                        isSupervisor = true,
                        avatarConfig = avatarFor(1)
                    ),
                    WorkplacePerson(
                        id = "wp_mentor",
                        name = "Samuel Osei",
                        role = "Principal Architect",
                        relationshipLevel = if (includeMentor) 82 else 30,
                        competence = 92,
                        strictness = 35,
                        isSupervisor = false,
                        isMentor = includeMentor,
                        avatarConfig = avatarFor(2)
                    ),
                    WorkplacePerson(
                        id = "wp_rival",
                        name = "Devon Park",
                        role = "Staff Engineer",
                        relationshipLevel = 22,
                        competence = 76,
                        strictness = 78,
                        isSupervisor = false,
                        isRival = true,
                        avatarConfig = avatarFor(3)
                    ),
                    WorkplacePerson(
                        id = "wp_peer",
                        name = "Nadia Silva",
                        role = "Product Designer",
                        relationshipLevel = 74,
                        competence = 78,
                        strictness = 40,
                        isSupervisor = false,
                        interactedThisYear = true,
                        avatarConfig = avatarFor(4)
                    )
                )
            )
        )
    }

    private fun retiredFixture(): Character = TestFixtures.character(
        name = "Grace Kimani",
        age = 68,
        countryCode = "US",
        stats = Stats(health = 70, happiness = 82, smarts = 84, looks = 58, money = 240_000),
        career = CareerState(
            isRetired = true,
            pensionAmount = 36_000,
            jobHistory = listOf("Junior Dev", "Senior Engineer", "Director of Engineering")
        )
    )

    private fun incarceratedFixture(): Character = TestFixtures.character(
        name = "Devon Reyes",
        age = 29,
        countryCode = "US",
        criminalRecord = CriminalRecord(
            currentlyIncarcerated = true,
            yearsRemaining = 4,
            totalSentenceYears = 4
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

        val dir = File("build/screenshots/career_redesign").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    private fun renderStageFixture(
        character: Character,
        prefix: String,
        eligibleJobs: List<Job> = emptyList(),
        expectedNodeText: String? = null
    ) {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    CareerScreen(
                        character = character,
                        eligibleJobs = eligibleJobs,
                        uiState = testUiState(character),
                        snackbarHostState = SnackbarHostState(),
                        onApplyForJob = {},
                        onQuitJob = {},
                        onRetire = {},
                        retirementPensionEstimate = 18_000,
                        onDropOut = {},
                        onStartBusiness = { _, _, _ -> },
                        onSellBusiness = {},
                        investmentTiers = emptyList(),
                        onLaunchCampaign = { _, _ -> },
                        onPassTaxPolicy = {},
                        onSetWorkEffort = {},
                        onSetStudyEffort = {},
                        onJoinSchoolClub = {},
                        onStartCareerTrack = {},
                        onPracticeCareerTrack = {},
                        onCareerMessageDismissed = {}
                    )
                }
            }
        }

        if (expectedNodeText != null) {
            composeRule.onAllNodesWithText(expectedNodeText, substring = true).onFirst().assertIsDisplayed()
        }
        captureWindowToPng("${prefix}_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("${prefix}_dark_f13.png")
    }

    @Test
    fun stageFixture_toddler_lightAndDark_font13() {
        renderStageFixture(toddlerFixture(), "career_stage_toddler", expectedNodeText = "Early Childhood")
    }

    @Test
    fun stageFixture_student_lightAndDark_font13() {
        renderStageFixture(studentFixture("KE"), "career_stage_student", expectedNodeText = "School")
    }

    @Test
    fun stageFixture_university_lightAndDark_font13() {
        renderStageFixture(universityFixture(), "career_stage_university", expectedNodeText = "University")
    }

    @Test
    fun stageFixture_employed_lightAndDark_font13() {
        val emp = employedFixture(performance = 71f, yearsAtCurrentJob = 1, includeMentor = true)
        renderStageFixture(
            character = emp,
            prefix = "career_stage_employed",
            eligibleJobs = listOf(emp.career.currentJob!!),
            expectedNodeText = "Senior Developer"
        )
    }

    @Test
    fun stageFixture_retired_lightAndDark_font13() {
        renderStageFixture(retiredFixture(), "career_stage_retired", expectedNodeText = "Retired")
    }

    @Test
    fun stageFixture_incarcerated_lightAndDark_font13() {
        renderStageFixture(
            character = incarceratedFixture(),
            prefix = "career_stage_incarcerated",
            expectedNodeText = "Career & School Suspended"
        )
    }

    @Test
    fun schoolDossierUniversityAndClubVisuals_countryNeutralGatesAndRings_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        var country by mutableStateOf("KE")
        val uniChar = universityFixture()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    val student = studentFixture(country)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AcademicDossierCard(
                            character = student,
                            education = student.education,
                            countryCode = country,
                            onSetStudyEffort = {}
                        )
                        UniversityProgressOverview(
                            character = uniChar,
                            progressPercent = 25,
                            programYears = 4
                        )
                        ClubProgressAndRivalPanel(
                            rank = ClubRank.OFFICER,
                            skill = 56,
                            hasLetterJacket = true,
                            rivalryDoneThisYear = false,
                            rivalMatchTitle = "Nairobi National Debate Derby",
                            onChallengeRival = {}
                        )
                    }
                }
            }
        }

        // Country neutrality: KE -> KCPE Gate, NG -> BECE Gate
        composeRule.onNodeWithText("KCPE Gate", substring = true).assertIsDisplayed()
        captureWindowToPng("career_education_club_light_f13.png")

        // Scroll to Club Progress Track + Letter Jacket + Next Rival Match
        composeRule.onNodeWithText("Rank Progress Track", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Next Rival Match", substring = true).performScrollTo().assertIsDisplayed()
        captureWindowToPng("career_club_light_f13.png")

        composeRule.runOnUiThread {
            country = "NG"
            darkMode = true
        }
        composeRule.onNodeWithText("BECE Gate", substring = true).performScrollTo().assertIsDisplayed()
        captureWindowToPng("career_education_club_dark_f13.png")
        composeRule.onNodeWithText("Rank Progress Track", substring = true).performScrollTo().assertIsDisplayed()
        captureWindowToPng("career_club_dark_f13.png")
    }

    @Test
    fun careerHeroAndAdvisor_interactiveAndAccessible_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        val emp = employedFixture(performance = 71f, yearsAtCurrentJob = 1, includeMentor = true)
        val projection = careerEngine.projectPromotionOdds(emp)
        var advisorClicks = 0

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CareerHeroCard(
                            character = emp,
                            job = emp.career.currentJob!!,
                            promoReady = false,
                            projection = projection
                        )
                        CareerAdvisorPanel(
                            projection = projection,
                            onAdvisorAction = { advisorClicks++ }
                        )
                    }
                }
            }
        }

        val advisorHeader = context.getString(R.string.career_advisor_header)
        composeRule.onNodeWithText(advisorHeader).performScrollTo().assertIsDisplayed()
        val workHardNode = composeRule.onAllNodesWithText("Work hard: odds +", substring = true).onFirst()
        workHardNode.performScrollTo().assertIsDisplayed()
        val bounds = workHardNode.getUnclippedBoundsInRoot()
        assertTrue("Advisor chip height >= 48dp", (bounds.bottom - bounds.top) >= 48.dp)
        workHardNode.performClick()
        assertEquals(1, advisorClicks)

        captureWindowToPng("career_hero_advisor_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("career_hero_advisor_dark_f13.png")
    }

    @Test
    fun workplaceOrgChart_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        val emp = employedFixture()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.canvas)) {
                        WorkplaceRosterSheet(
                            character = emp,
                            roster = emp.career.workplaceRoster,
                            onWorkplaceAction = { _, _ -> },
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Evelyn Mensah").assertIsDisplayed()
        composeRule.onNodeWithText("Samuel Osei").assertIsDisplayed()
        captureWindowToPng("career_org_chart_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("career_org_chart_dark_f13.png")
    }

    @Test
    fun jobOpportunityStamps_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var darkMode by mutableStateOf(false)
        val emp = employedFixture()
        val allJobs = JobPool.getJobsForCountry("US")
        val fastTrackJob = allJobs.firstOrNull { it.level <= 2 } ?: emp.career.currentJob!!
        val competitiveJob = fastTrackJob.copy(id = "exec_lead", title = "VP Product", level = 4, baseSalary = 220_000)
        val lockedJob = competitiveJob.copy(
            id = "locked_surgeon",
            title = "Neurosurgeon",
            minEducation = SchoolStage.UNIVERSITY,
            baseSalary = 310_000
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JobOpportunityCard(
                            character = emp,
                            job = fastTrackJob,
                            countryCode = "US",
                            isEligible = true,
                            ineligibilityReason = null,
                            onApply = {}
                        )
                        JobOpportunityCard(
                            character = emp,
                            job = competitiveJob,
                            countryCode = "US",
                            isEligible = true,
                            ineligibilityReason = null,
                            onApply = {}
                        )
                        JobOpportunityCard(
                            character = emp.copy(stats = emp.stats.copy(smarts = 30)),
                            job = lockedJob,
                            countryCode = "US",
                            isEligible = false,
                            ineligibilityReason = "Requires Medicine Degree",
                            onApply = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("FAST TRACK", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("COMPETITIVE", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("ON PROBATION", substring = true).assertIsDisplayed()
        captureWindowToPng("career_job_stamps_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("career_job_stamps_dark_f13.png")
    }
}
