package com.maisha.game.ui.moments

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
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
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
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.InterviewQuestion
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.CrimePushLuckSession
import com.maisha.game.domain.ExamFocusChallenge
import com.maisha.game.domain.ExamQuestion
import com.maisha.game.domain.MomentInput
import com.maisha.game.domain.MomentKind
import com.maisha.game.domain.NerveInput
import com.maisha.game.domain.PushLuckAction
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.CrimePushLuckSheetContent
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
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
class MomentUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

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

        val dir = File("build/screenshots/moments").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue("PNG compress failed for $fileName", bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    private fun renderMomentHost(
        moment: ActiveMoment,
        filePrefix: String,
        showTutorial: Boolean = false,
        frozenAtMs: Long = 1_100L,
        assertions: (FeedbackManager) -> Unit = {}
    ) {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaishaKitTheme.tokens.surface)
                    ) {
                        MomentHost(
                            moment = moment,
                            showTutorial = showTutorial,
                            countryCode = "US",
                            onComplete = {},
                            onAutoResolve = {},
                            onSkip = {},
                            onTutorialSeen = {},
                            frozenAtMs = frozenAtMs
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Auto-resolve").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        assertions(feedback)
        captureWindowToPng("${filePrefix}_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("${filePrefix}_dark.png")
    }

    @Test
    fun jobInterviewMoment_rendersWithTutorialLightAndDark_andDismissesTutorial() {
        val session = JobInterviewSession(
            jobId = "software_developer",
            jobTitle = "Junior Developer",
            companyName = "Savannah Systems",
            countryCode = "US",
            questions = listOf(
                InterviewQuestion(
                    id = "q_tech",
                    promptResKey = "interview_q_tech_prompt",
                    choices = listOf(
                        InterviewChoice("c1", "interview_q_tech_c1", 25, "interview_q_tech_c1_fb"),
                        InterviewChoice("c2", "interview_q_tech_c2", 10, "interview_q_tech_c2_fb"),
                        InterviewChoice("c3", "interview_q_tech_c3", -25, "interview_q_tech_c3_fb")
                    )
                ),
                InterviewQuestion(
                    id = "q_culture",
                    promptResKey = "interview_q_culture_prompt",
                    choices = listOf(
                        InterviewChoice("c1", "interview_q_culture_c1", 25, "interview_q_culture_c1_fb"),
                        InterviewChoice("c2", "interview_q_culture_c2", 10, "interview_q_culture_c2_fb"),
                        InterviewChoice("c3", "interview_q_culture_c3", -20, "interview_q_culture_c3_fb")
                    )
                )
            )
        )
        var tutorialDismissed = false
        var completedInput: MomentInput? = null
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.surface)) {
                        MomentHost(
                            moment = ActiveMoment.JobInterview(session, 42L),
                            showTutorial = true,
                            countryCode = "US",
                            onComplete = { completedInput = it },
                            onAutoResolve = {},
                            onSkip = {},
                            onTutorialSeen = { tutorialDismissed = true },
                            frozenAtMs = 1_200L
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("How this works").assertIsDisplayed()
        composeRule.onNodeWithText("Job interview").assertIsDisplayed()
        captureWindowToPng("moment_job_interview_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("moment_job_interview_dark.png")

        composeRule.onNodeWithText("Got it, start").assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(tutorialDismissed)
        assertEquals(null, completedInput)
    }

    @Test
    fun drivingTestMoment_showsHighStakesAndAccessibleButtons_lightAndDark() {
        renderMomentHost(
            moment = ActiveMoment.DrivingTest(seed = 17L),
            filePrefix = "moment_driving_test",
            frozenAtMs = 800L
        ) {
            composeRule.onNodeWithText("High stakes").assertIsDisplayed()
            composeRule.onNodeWithText("Move left").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithText("Move right").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun examSprintMoment_rendersQuestionAndOptions_lightAndDark() {
        val challenge = ExamFocusChallenge(
            examTitle = "SAT",
            subjectSummary = "Quick logic sprint",
            basePreparedness = 78,
            baseSmarts = 74,
            baseStress = 25,
            sprintQuestions = listOf(
                ExamQuestion("sq1", "What is 15% of 200?", listOf("25", "30", "35", "15"), 1, "Math"),
                ExamQuestion("sq2", "Next in 3, 6, 12, 24, ___", listOf("36", "48", "30", "42"), 1, "Logic"),
                ExamQuestion("sq3", "FIFO data structure?", listOf("Stack", "Tree", "Queue", "Set"), 2, "CS")
            )
        )
        renderMomentHost(
            moment = ActiveMoment.ExamSprint(challenge, seed = 9L),
            filePrefix = "moment_exam_sprint",
            frozenAtMs = 950L
        ) {
            composeRule.onNodeWithText("Exam sprint").assertIsDisplayed()
            composeRule.onNodeWithText("A. 25", substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun haggleMoment_rendersPatienceMeterSliderAndSteadyButton_lightAndDark() {
        renderMomentHost(
            moment = ActiveMoment.Haggle(
                catalogId = "car_new",
                itemName = "City Hatchback",
                stickerPrice = 18_500,
                seed = 77L
            ),
            filePrefix = "moment_haggle",
            frozenAtMs = 600L
        ) {
            composeRule.onNodeWithText("Seller patience").assertIsDisplayed()
            composeRule.onNodeWithText("Make offer").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithText("Offer steadily").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun datingBanterMoment_rendersPortraitChemistryAndChoices_lightAndDark() {
        val prospect = Person(
            id = "p_maya",
            name = "Maya",
            relation = RelationType.FRIEND,
            age = 26,
            relationshipLevel = 45,
            countryCode = "US"
        )
        renderMomentHost(
            moment = ActiveMoment.DatingBanter(prospect = prospect, seed = 101L),
            filePrefix = "moment_dating_banter",
            frozenAtMs = 1_100L
        ) {
            composeRule.onNodeWithText("Chatting with Maya").assertIsDisplayed()
            composeRule.onNodeWithText("Chemistry").assertIsDisplayed()
        }
    }

    @Test
    fun businessPitchMoment_buildsStackAndShowsHighStakes_lightAndDark() {
        renderMomentHost(
            moment = ActiveMoment.BusinessPitch(
                businessId = "biz_1",
                businessName = "Kibo Mobility",
                seed = 33L
            ),
            filePrefix = "moment_business_pitch",
            frozenAtMs = 1_400L
        ) { feedback ->
            composeRule.onNodeWithText("High stakes").assertIsDisplayed()
            composeRule.onAllNodesWithText("Foundation", substring = true).onFirst().performClick()
            assertNotNull(feedback.lastHapticTypeTriggered)
            composeRule.onNodeWithText("Pitch it").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun heistNervePolish_rendersCanvasGaugeTutorialHighStakesAndAutoResolve_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(true), flowOf(true))
        var darkMode by mutableStateOf(false)
        var pushedNerve: NerveInput? = null
        var autoResolved = false
        val session = CrimePushLuckSession(
            crimeType = com.maisha.game.data.model.CrimeType.FRAUD,
            stage = 2,
            maxStages = 3,
            currentLoot = 24_000,
            nextStageLoot = 43_200,
            currentBustChance = 0.28f,
            accumulatedHeat = 22
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize().background(MaishaKitTheme.tokens.surface)) {
                        SheetScaffoldContent(
                            title = stringResource(R.string.dialog_push_luck_title),
                            subtitle = stringResource(R.string.label_push_luck_stage, session.stage, session.maxStages),
                            leadingIcon = AppIcons.HeistMask,
                            tone = Tone.DANGER,
                            onDismiss = {}
                        ) {
                            CrimePushLuckSheetContent(
                                session = session,
                                countryCode = "US",
                                onAction = { _: PushLuckAction -> },
                                showTutorial = true,
                                onTutorialSeen = {},
                                onPushWithNerve = { pushedNerve = it },
                                onAutoResolve = { autoResolved = true },
                                frozenNervePos = 0.50f
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("High stakes").assertIsDisplayed()
        composeRule.onNodeWithText("How this works").assertIsDisplayed()
        composeRule.onNodeWithText("Got it, start").assertHeightIsAtLeast(48.dp).performClick()

        composeRule.onNodeWithText("Steady your nerves").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hold steady (no timing)").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Auto-resolve").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)

        captureWindowToPng("moment_heist_nerve_light.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("moment_heist_nerve_dark.png")

        composeRule.onNodeWithText("Hold steady (no timing)").performScrollTo().performClick()
        assertNotNull(pushedNerve)
        composeRule.onNodeWithText("Auto-resolve").performScrollTo().performClick()
        assertTrue(autoResolved)
    }
}
